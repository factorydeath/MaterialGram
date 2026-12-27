package app.materialgram.core.bypass

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import app.materialgram.core.logging.AppLog
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.materialgram.MainActivity
import app.materialgram.MaterialGramApp
import app.materialgram.core.i18n.tr
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Служба переднего плана для встроенного обхода: держит процесс и локальный прокси живыми в фоне
 * и показывает постоянное уведомление со статусом, трафиком и кнопкой выключения.
 */
class BypassService : Service() {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, e -> AppLog.e(TAG, "bypass service coroutine failed", e) },
    )
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastText: String? = null
    private var lastNotifyAt = 0L
    private var pendingText: String? = null
    private var updateJob: Job? = null

    private val container get() = (application as MaterialGramApp).container

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AppLog.section("BypassService", "onCreate")
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, tr("Обход блокировок"), NotificationManager.IMPORTANCE_LOW),
        )
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: "start"
        AppLog.section("BypassService", "onStartCommand action=$action startId=$startId")
        if (intent?.action == ACTION_DISABLE) {
            AppLog.i(TAG, "bypass disabled from notification")
            container.settings.updateBypass { it.copy(enabled = false) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!promote(statusText(container.bypass.state.value))) {
            AppLog.w(TAG, "foreground promotion failed, stopping service")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (job?.isActive != true) {
            scope.launch {
                while (true) {
                    kotlinx.coroutines.delay(WAKELOCK_REFRESH_MS)
                    syncWakeLock(container.bypass.state.value is BypassState.Running)
                }
            }
            job = scope.launch {
                (application as MaterialGramApp).containerState.flatMapLatest { c ->
                    c.settings.bypass.map { it.enabled }.distinctUntilChanged().flatMapLatest { enabled ->
                        if (enabled) c.bypass.state else kotlinx.coroutines.flow.flowOf(null)
                    }
                }.collect { state ->
                    if (state == null) {
                        AppLog.section("BypassService", "bypass disabled, stopping service")
                        releaseWakeLock()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        AppLog.i(TAG, "state=${state::class.simpleName}")
                        syncWakeLock(state is BypassState.Running)
                        update(statusText(state))
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun statusText(state: BypassState): String = when (state) {
        is BypassState.Running ->
            tr("Работает · ↑ {0} ↓ {1} · подключений: {2}", state.stats.up, state.stats.down, state.stats.activeConnections)
        BypassState.Starting -> tr("Запуск…")
        is BypassState.Failed -> state.message
        is BypassState.Off -> when (state.reason) {
            BypassOffReason.Vpn -> tr("Приостановлен: включён VPN")
            BypassOffReason.ManualProxy -> tr("Приостановлен: используется ваш прокси")
            BypassOffReason.Disabled -> tr("Выключен")
        }
    }

    private fun build(text: String) = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_upload_done)
        .setContentTitle(tr("Обход блокировок"))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        .addAction(
            0, tr("Выключить"),
            PendingIntent.getService(
                this, 1,
                Intent(this, BypassService::class.java).setAction(ACTION_DISABLE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        .build()

    private fun promote(text: String): Boolean = try {
        lastText = text
        lastNotifyAt = SystemClock.elapsedRealtime()
        val notification = build(text)
        try {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } catch (e: Exception) {
            // Некоторые оболочки отклоняют явный тип: повторяем без него, тип берётся из манифеста.
            AppLog.w(TAG, "startForeground(specialUse) failed, retry without type", e)
            startForeground(NOTIFICATION_ID, notification)
        }
        true
    } catch (e: Exception) {
        AppLog.w(TAG, "startForeground failed", e)
        false
    }

    /**
     * Статус обхода обновляется часто (статистика трафика раз в 2 с), но перерисовывать уведомление
     * так часто нельзя: это будит систему и расходует батарею. Промежуточные значения копим и
     * публикуем не чаще раза в [NOTIFY_MIN_INTERVAL_MS], а последнее — обязательно.
     */
    private fun update(text: String) {
        if (text == lastText) {
            pendingText = null
            return
        }
        pendingText = text
        val now = SystemClock.elapsedRealtime()
        if (lastText == null || now - lastNotifyAt >= NOTIFY_MIN_INTERVAL_MS) {
            publish(text)
            return
        }
        if (updateJob?.isActive == true) return
        updateJob = scope.launch {
            delay((NOTIFY_MIN_INTERVAL_MS - (SystemClock.elapsedRealtime() - lastNotifyAt)).coerceAtLeast(1L))
            val next = pendingText ?: return@launch
            pendingText = null
            if (next != lastText) publish(next)
        }
    }

    private fun publish(text: String) {
        lastText = text
        lastNotifyAt = SystemClock.elapsedRealtime()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, build(text))
    }

    /** Частичная блокировка сна нужна, пока прокси реально гоняет трафик, чтобы соединения не рвались в Doze. */
    private fun syncWakeLock(running: Boolean) {
        if (!running) {
            releaseWakeLock()
            return
        }
        try {
            val lock = wakeLock ?: getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MaterialGram:Bypass")
                .also { wakeLock = it }
            // Повторный acquire с таймаутом продлевает срок жизни уже взятой блокировки.
            lock.acquire(WAKELOCK_MS)
        } catch (e: Exception) {
            AppLog.w(TAG, "cannot acquire wake lock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.takeIf { it.isHeld }?.release()
        } catch (e: Exception) {
            AppLog.w(TAG, "cannot release wake lock", e)
        }
        wakeLock = null
    }

    override fun onDestroy() {
        AppLog.section("BypassService", "onDestroy")
        job = null
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "BypassService"
        private const val NOTIFICATION_ID = 4103
        private const val CHANNEL = "bypass"
        private const val ACTION_DISABLE = "app.materialgram.bypass.DISABLE"
        private const val WAKELOCK_MS = 30 * 60 * 1000L
        private const val WAKELOCK_REFRESH_MS = 20 * 60 * 1000L
        private const val NOTIFY_MIN_INTERVAL_MS = 15_000L

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, BypassService::class.java))
            } catch (e: Exception) {
                // Из фона запуск может быть запрещён системой: служба поднимется при следующем открытии приложения.
                AppLog.w(TAG, "cannot start bypass service", e)
            }
        }
    }
}
