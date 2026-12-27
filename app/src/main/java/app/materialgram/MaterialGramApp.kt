package app.materialgram

import android.app.Application
import android.os.Build
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.materialgram.core.di.AppContainer
import app.materialgram.core.logging.AppLog
import app.materialgram.core.logging.CrashCenter
import app.materialgram.core.logging.DiagnosticsInfo
import app.materialgram.core.ui.component.trimBitmapCache
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MaterialGramApp : Application() {

    private lateinit var mutableContainer: MutableStateFlow<AppContainer>

    /** Текущий контейнер активного аккаунта; меняется на лету при смене аккаунта, без перезапуска процесса и Activity. */
    lateinit var containerState: StateFlow<AppContainer>
        private set

    val container: AppContainer get() = mutableContainer.value

    private val reloadScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, e -> AppLog.e("MaterialGramApp", "reload container failed", e) },
    )
    private val reloadMutex = Mutex()

    override fun onCreate() {
        super.onCreate()
        // Логи и перехват падений ставим первыми: ошибки на любом следующем шаге уже попадут в отчёт.
        AppLog.init(this)
        CrashCenter.init(this)
        CrashCenter.installUncaughtHandler()
        AppLog.i("MaterialGramApp", "Application.onCreate")
        // Нативный tgcalls читает контекст из этого поля.
        org.telegram.messenger.ApplicationLoader.applicationContext = applicationContext
        app.materialgram.core.i18n.Localization.init(this)
        // Служебный процесс перезапуска не должен поднимать TDLib: база аккаунта занята основным процессом.
        if (DiagnosticsInfo.processName().endsWith(":restart")) {
            AppLog.i("MaterialGramApp", "service restart process: skip container init")
            return
        }
        app.materialgram.feature.splash.ui.HalloweenEvent.init(this)
        val first = AppContainer(this)
        mutableContainer = MutableStateFlow(first)
        containerState = mutableContainer.asStateFlow()
        first.accountManager.onReload = ::reloadContainer
        first.start()
        installProcessLifecycle()
        app.materialgram.feature.update.UpdateCheckWorker.schedule(this)
        app.materialgram.feature.update.UpdatePoller.start(this)
        AppLog.i("MaterialGramApp", "startup complete, generation=${first.generation}")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppLog.d("MaterialGramApp", "onTrimMemory level=$level")
        // Общий кэш картинок не должен переживать давление памяти: освобождаем его раньше системного убийства.
        trimBitmapCache(level)
    }

    /**
     * Фон определяется для всего процесса, а не для Activity: поворот экрана и multi-window
     * не должны блокировать приложение, а уход в фон — должны. ProcessLifecycleOwner даёт
     * ровно это поведение (событие ON_STOP приходит, когда ни одна Activity не видна).
     */
    private fun installProcessLifecycle() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        AppLog.i("Lifecycle", "app foreground")
                        container.notificationCenter.appVisible = true
                        container.appLock.onForeground()
                    }
                    Lifecycle.Event.ON_STOP -> {
                        AppLog.i("Lifecycle", "app background")
                        container.notificationCenter.appVisible = false
                        container.appLock.onBackground()
                    }
                    else -> Unit
                }
            }
        })
    }

    /**
     * Пересобирает всё, что привязано к аккаунту (TDLib-клиент, репозитории, уведомления, звонки),
     * под аккаунт, выбранный в [app.materialgram.feature.account.data.AccountManager]. Процесс и Activity остаются.
     */
    fun reloadContainer() {
        reloadScope.launch {
            reloadMutex.withLock {
                AppLog.i("MaterialGramApp", "reload container requested")
                val old = mutableContainer.value
                // Сначала останавливаем старый контейнер и его TDLib, чтобы новый не перетирал его состояние.
                old.shutdown()
                old.accountManager.flushPendingDeletes()
                val fresh = AppContainer(this@MaterialGramApp, old)
                mutableContainer.value = fresh
                fresh.start()
                AppLog.i("MaterialGramApp", "container reloaded, generation=${fresh.generation}")
            }
        }
    }
}
