package app.materialgram.feature.update

import app.materialgram.MaterialGramApp
import app.materialgram.core.logging.AppLog
import app.materialgram.ota.UpdateState
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Пока жив процесс (ConnectionService держит его в фоне), раз в [INTERVAL_MS] смотрит GitHub Releases.
 * Запросы условные (ETag), так что без новых релизов они не тратят лимит API.
 * Когда процесса нет — подстраховывает [UpdateCheckWorker].
 */
object UpdatePoller {
    private const val TAG = "UpdatePoller"
    // Фоновая проверка не должна будить сеть каждую минуту: свежие релизы всё равно приходят
    // не чаще нескольких раз в день, а WorkManager подстрахует, когда процесса нет.
    private const val INTERVAL_MS = 10 * 60_000L
    private var started = false

    fun start(app: MaterialGramApp) {
        if (started) return
        started = true
        AppLog.section("UpdatePoller", "started")
        val scope = CoroutineScope(
            SupervisorJob() + Dispatchers.IO +
                CoroutineExceptionHandler { _, e -> AppLog.e(TAG, "poller coroutine failed", e) },
        )
        scope.launch {
            while (isActive) {
                try {
                    val updater = app.container.updater
                    val info = updater.peek()
                    if (info != null) {
                        AppLog.i(TAG, "update available: ${info.versionName}")
                        // Показываем в приложении (диалог/страница обновления) и уведомлением.
                        if (updater.state.value.let { it is UpdateState.Idle || it is UpdateState.UpToDate || it is UpdateState.Error }) {
                            updater.check()
                        }
                        UpdateNotifier.notifyOnce(app, info)
                    }
                } catch (e: Throwable) {
                    AppLog.w(TAG, "update check failed", e)
                }
                delay(INTERVAL_MS)
            }
        }
    }
}
