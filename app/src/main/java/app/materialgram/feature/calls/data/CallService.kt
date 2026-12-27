package app.materialgram.feature.calls.data

import android.annotation.SuppressLint

import app.materialgram.core.i18n.tr
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import app.materialgram.core.logging.AppLog
import androidx.core.content.ContextCompat
import app.materialgram.MainActivity
import app.materialgram.MaterialGramApp
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Служба на время звонка: держит процесс живым в фоне, показывает уведомление звонка
 * (с кнопками «Принять/Отклонить/Завершить»), играет рингтон входящего и гасит экран у уха.
 */
class CallService : Service() {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate +
            CoroutineExceptionHandler { _, e -> AppLog.e(TAG, "call service coroutine failed", e) },
    )
    private var job: Job? = null
    private var ringtone: Ringtone? = null
    private var ringing = false
    private var proximity: PowerManager.WakeLock? = null

    private val manager get() = (application as MaterialGramApp).container.callManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AppLog.section("CallService", "onCreate")
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_INCOMING, tr("Входящие звонки"), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ONGOING, tr("Текущий звонок"), NotificationManager.IMPORTANCE_LOW),
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: "start"
        AppLog.section("CallService", "onStartCommand action=$action startId=$startId")
        when (intent?.action) {
            ACTION_ACCEPT -> { AppLog.i(TAG, "action: accept"); manager.accept() }
            ACTION_DECLINE -> { AppLog.i(TAG, "action: decline"); manager.hangUp() }
            ACTION_HANGUP -> { AppLog.i(TAG, "action: hangup"); manager.hangUp() }
        }
        // startForeground нужно вызвать сразу, иначе система убьёт процесс.
        if (!promote(manager.call.value)) {
            AppLog.w(TAG, "foreground promotion failed, stopping call service")
            stopSelf()
            return START_NOT_STICKY
        }
        if (job == null) {
            job = scope.launch {
                combine(manager.call, manager.route) { call, route -> call to route }
                    .collect { (call, route) -> render(call, route) }
            }
        }
        return START_NOT_STICKY
    }

    private fun render(call: ActiveCall?, route: AudioRoute) {
        if (call == null) {
            AppLog.section("CallService", "call ended, stopping service")
            stopRinger()
            setProximity(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        AppLog.d(TAG, "render id=${call.id} phase=${call.phase} video=${call.isVideo} route=$route")
        promote(call)
        val incoming = !call.isOutgoing && call.phase == CallPhase.RINGING
        if (incoming) startRinger() else stopRinger()
        setProximity(call.phase == CallPhase.ACTIVE && !call.isVideo && route == AudioRoute.EARPIECE)
    }

    private fun promote(call: ActiveCall?): Boolean {
        val notification = buildNotification(call)
        val phone = ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
        val withMic = phone or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        val withCamera = withMic or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        val isVideo = call?.isVideo == true && hasCamera()
        val attempts = when {
            isVideo -> listOf(withCamera, withMic, phone, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            hasMic() -> listOf(withMic, phone, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else -> listOf(phone, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        }
        for (type in attempts) {
            try {
                startForeground(NOTIFICATION_ID, notification, type)
                return true
            } catch (e: Exception) {
                AppLog.w(TAG, "startForeground($type) failed", e)
            }
        }
        return false
    }

    private fun hasCamera() = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun buildNotification(call: ActiveCall?): Notification {
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val incoming = call != null && !call.isOutgoing && call.phase == CallPhase.RINGING
        val builder = Notification.Builder(this, if (incoming) CHANNEL_INCOMING else CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        if (call == null) return builder.setContentTitle(tr("Звонок")).build()

        val title = call.title.ifEmpty { tr("Звонок") }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val person = Person.Builder().setName(title).setImportant(true).build()
            if (incoming) {
                // Без доступа к микрофону принять из шторки нельзя: открываем приложение, там запросим разрешение.
                val answer = if (hasMic()) servicePi(ACTION_ACCEPT) else open
                builder.setStyle(Notification.CallStyle.forIncomingCall(person, servicePi(ACTION_DECLINE), answer))
                // Android 14+ может запретить full-screen intent приложениям не из категории звонков.
                // Тогда остаётся heads-up уведомление — не роняем службу из-за SecurityException.
                if (canUseFullScreenIntent()) builder.setFullScreenIntent(open, true)
            } else {
                builder.setStyle(Notification.CallStyle.forOngoingCall(person, servicePi(ACTION_HANGUP)))
                val started = call.startedAtMillis
                if (call.phase == CallPhase.ACTIVE && started != null) {
                    builder.setWhen(started).setShowWhen(true).setUsesChronometer(true)
                } else {
                    builder.setContentText(call.message ?: tr("Соединение…"))
                }
            }
        } else {
            builder.setContentTitle(title)
            if (incoming) {
                val answer = if (hasMic()) servicePi(ACTION_ACCEPT) else open
                builder.setContentText(if (call.isVideo) tr("Входящий видеозвонок") else tr("Входящий звонок"))
                    .addAction(Notification.Action.Builder(null, tr("Отклонить"), servicePi(ACTION_DECLINE)).build())
                    .addAction(Notification.Action.Builder(null, tr("Принять"), answer).build())
                if (canUseFullScreenIntent()) builder.setFullScreenIntent(open, true)
            } else {
                val started = call.startedAtMillis
                if (call.phase == CallPhase.ACTIVE && started != null) {
                    builder.setWhen(started).setShowWhen(true).setUsesChronometer(true)
                } else {
                    builder.setContentText(call.message ?: tr("Соединение…"))
                }
                builder.addAction(Notification.Action.Builder(null, tr("Завершить"), servicePi(ACTION_HANGUP)).build())
            }
        }
        return builder.build()
    }

    private fun servicePi(action: String): PendingIntent = PendingIntent.getService(
        this, action.hashCode(),
        Intent(this, CallService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun hasMic() = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** На Android 14+ full-screen intent может быть запрещён пользователем или политикой. */
    private fun canUseFullScreenIntent(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    private fun startRinger() {
        if (ringing) return
        ringing = true
        try {
            val audio = getSystemService(AudioManager::class.java)
            if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    isLooping = true
                    play()
                }
            }
            if (audio.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                vibrator()?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 1000), 0))
            }
        } catch (e: Exception) {
            AppLog.w(TAG, "cannot start incoming call ringer", e)
        }
    }

    private fun stopRinger() {
        if (!ringing) return
        ringing = false
        runCatching { ringtone?.stop() }.onFailure { AppLog.w(TAG, "cannot stop ringtone", it) }
        ringtone = null
        runCatching { vibrator()?.cancel() }.onFailure { AppLog.w(TAG, "cannot cancel vibration", it) }
    }

    @Suppress("DEPRECATION")
    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            getSystemService(Vibrator::class.java)
        }

    /**
     * Экран гаснет, когда телефон у уха (только обычный разговор через разговорный динамик).
     * PROXIMITY_SCREEN_OFF держится весь звонок и снимается в [onDestroy] вместе с сервисом.
     */
    @SuppressLint("Wakelock", "WakelockTimeout")
    private fun setProximity(enabled: Boolean) {
        try {
            val pm = getSystemService(PowerManager::class.java)
            if (enabled) {
                if (proximity == null && pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    proximity = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "materialgram:call").apply {
                        setReferenceCounted(false)
                    }
                }
                proximity?.takeIf { !it.isHeld }?.acquire()
            } else {
                proximity?.takeIf { it.isHeld }?.release()
            }
        } catch (e: Exception) {
            AppLog.w(TAG, "cannot change proximity wake lock", e)
        }
    }

    override fun onDestroy() {
        AppLog.section("CallService", "onDestroy")
        stopRinger()
        setProximity(false)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "CallService"
        private const val NOTIFICATION_ID = 4101
        private const val CHANNEL_INCOMING = "calls_incoming"
        private const val CHANNEL_ONGOING = "calls_ongoing"
        private const val ACTION_ACCEPT = "app.materialgram.call.ACCEPT"
        private const val ACTION_DECLINE = "app.materialgram.call.DECLINE"
        private const val ACTION_HANGUP = "app.materialgram.call.HANGUP"

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, CallService::class.java))
            } catch (e: Exception) {
                // Из фона запуск службы может быть запрещён системой: звонок тогда работает без неё.
                AppLog.w(TAG, "cannot start call service", e)
            }
        }
    }
}
