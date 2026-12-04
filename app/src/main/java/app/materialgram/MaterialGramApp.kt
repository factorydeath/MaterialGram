package app.materialgram

import android.app.Application
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import app.materialgram.core.di.AppContainer
import app.materialgram.core.ui.component.trimBitmapCache
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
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
            CoroutineExceptionHandler { _, e -> Log.e("MaterialGramApp", "reload error", e) },
    )
    private val reloadMutex = Mutex()

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        // Нативный tgcalls читает контекст из этого поля.
        org.telegram.messenger.ApplicationLoader.applicationContext = applicationContext
        app.materialgram.core.i18n.Localization.init(this)
        // Служебный процесс перезапуска не должен поднимать TDLib: база аккаунта занята основным процессом.
        if (getProcessName().endsWith(":restart")) return
        app.materialgram.feature.splash.ui.HalloweenEvent.init(this)
        val first = AppContainer(this)
        mutableContainer = MutableStateFlow(first)
        containerState = mutableContainer.asStateFlow()
        first.accountManager.onReload = ::reloadContainer
        first.start()
        installProcessLifecycle()
        app.materialgram.feature.update.UpdateCheckWorker.schedule(this)
        app.materialgram.feature.update.UpdatePoller.start(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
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
                        container.notificationCenter.appVisible = true
                        container.appLock.onForeground()
                    }
                    Lifecycle.Event.ON_STOP -> {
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
                val old = mutableContainer.value
                val sameDir = old.telegram.accountDirName == old.accountManager.activeAccountId.value
                // Та же папка TDLib (выход из единственного аккаунта) — старый клиент должен закрыться раньше нового.
                if (sameDir) {
                    old.shutdown()
                    old.accountManager.flushPendingDeletes()
                }
                // Сборка контейнера грузит плагины (dlopen), открывает базу и сеть: только не на главном потоке.
                val fresh = AppContainer(this@MaterialGramApp, old)
                fresh.start()
                mutableContainer.value = fresh
                if (!sameDir) {
                    old.shutdown()
                    old.accountManager.flushPendingDeletes()
                }
            }
        }
    }

    private fun installCrashHandler() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val msg = "thread=${thread.name}\n$sw"
                Log.e("MaterialGramCrash", msg)
                File(filesDir, "crash_last.log").writeText(msg)
            }
            prev?.uncaughtException(thread, throwable)
        }
    }
}