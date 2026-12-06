package app.materialgram.feature.settings.player

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

/**
 * Foreground-сервис музыки: держит процесс и медиауведомление живыми, пока в [MusicPlayer] есть трек.
 *
 * Без него система могла убить процесс при уходе в фон, и плеер замолкал вместе с уведомлением.
 * Сервис сам не управляет воспроизведением — он показывает уведомление из [MusicNotification]
 * и передаёт действия кнопок в [MusicPlayer]. Тип `mediaPlayback` объявлен в манифесте.
 */
class MusicPlaybackService : Service() {
    companion object {
        const val ACTION_START = "app.materialgram.music.START"
        const val ACTION_PREV = "app.materialgram.music.PREV"
        const val ACTION_TOGGLE = "app.materialgram.music.TOGGLE"
        const val ACTION_NEXT = "app.materialgram.music.NEXT"
        const val ACTION_STOP = "app.materialgram.music.STOP"

        /** Открыть раздел «Музыка» по тапу на уведомление. */
        const val EXTRA_OPEN_MUSIC = "app.materialgram.music.OPEN_MUSIC"

        /** Поднимает сервис и сразу переводит его в foreground с текущим (или временным) уведомлением. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MusicPlaybackService::class.java).setAction(ACTION_START),
            )
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foreground = false
    private var started = false

    override fun onCreate() {
        super.onCreate()
        MusicNotification.init(this)
        // Уведомление обновляется на каждый трек/паузу/обложку; сервис держит его как foreground.
        scope.launch {
            MusicNotification.notification.collect { n ->
                if (n == null) {
                    // Начальное значение StateFlow равно null и приходит до onStartCommand.
                    // Игнорируем только этот стартовый emission, но штатную очистку после
                    // stop() по-прежнему обрабатываем.
                    if (started && MusicPlayer.current.value == null) {
                        stopForegroundNow()
                        stopSelf()
                    }
                } else {
                    promote(n)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        started = true
        // startForeground обязателен сразу после startForegroundService, даже если трек ещё грузится.
        promote(MusicNotification.notification.value ?: MusicNotification.placeholder())

        when (intent?.action) {
            ACTION_PREV -> MusicPlayer.prev()
            ACTION_TOGGLE -> MusicPlayer.toggle()
            ACTION_NEXT -> MusicPlayer.next()
            ACTION_STOP -> MusicPlayer.stop()
            ACTION_START -> Unit
        }

        // Действие пришло, когда играть уже нечего: не оставляем пустой foreground-сервис.
        if (MusicPlayer.current.value == null) {
            stopForegroundNow()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        stopForegroundNow()
        // Если трек остался, состояние уведомления сохраняем: сервис может быть поднят заново.
        if (MusicPlayer.current.value == null) {
            MusicNotification.clear()
            MusicNotification.release()
        }
        super.onDestroy()
    }

    private fun promote(n: Notification) {
        startForeground(MusicNotification.NOTIFY_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        foreground = true
    }

    private fun stopForegroundNow() {
        if (!foreground) return
        stopForeground(STOP_FOREGROUND_REMOVE)
        foreground = false
    }
}
