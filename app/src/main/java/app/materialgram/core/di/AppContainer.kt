package app.materialgram.core.di

import android.content.Context
import app.materialgram.core.bypass.BypassEndpoint
import app.materialgram.core.bypass.BypassManager
import app.materialgram.core.bypass.BypassService
import app.materialgram.core.bypass.BypassState
import app.materialgram.core.logging.AppLog
import app.materialgram.core.settings.PlateRepository
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.telegram.TelegramClient
import app.materialgram.feature.account.data.AccountManager
import app.materialgram.feature.account.data.AccountRepository
import app.materialgram.feature.auth.data.AuthRepository
import app.materialgram.feature.auth.data.AuthTokenStore
import app.materialgram.feature.auth.data.PhoneAuthSettingsFactory
import app.materialgram.feature.auth.data.AuthStep
import app.materialgram.feature.calls.data.CallAudio
import app.materialgram.feature.calls.data.TgCallsEngine
import app.materialgram.feature.calls.data.CallLog
import app.materialgram.feature.calls.data.CallManager
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.SpyStore
import app.materialgram.feature.groupadmin.data.GroupAdminRepository
import app.materialgram.feature.notifications.ConnectionService
import app.materialgram.feature.notifications.NotificationCenter
import app.materialgram.feature.security.data.AppLock
import app.materialgram.feature.stories.data.StoriesRepository
import app.materialgram.feature.update.materialgramOtaConfig
import app.materialgram.ota.AppUpdater
import app.materialgram.core.i18n.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import android.widget.Toast
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Простой ручной DI-контейнер: один TDLib-клиент на активный аккаунт. При смене аккаунта создаётся новый контейнер
 * ([previous] — старый): общие объекты (настройки, блокировка, список аккаунтов) переиспользуются.
 */
class AppContainer(private val context: Context, previous: AppContainer? = null) {

    /** Номер поколения: растёт при каждой пересборке (смена аккаунта), по нему сбрасывается UI-состояние. */
    val generation: Int = (previous?.generation ?: 0) + 1

    // Без обработчика любое необработанное исключение в корутинах приложения (в т.ч. при разборе потока
    // обновлений TDLib сразу после входа) роняет весь процесс. Логируем и продолжаем работу.
    private val errorHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
        AppLog.e("AppContainer", "uncaught coroutine error", e)
    }

    /** Живёт весь процесс: для общих объектов, переживающих смену аккаунта. */
    private val processScope: CoroutineScope =
        previous?.processScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Default + errorHandler)

    /** Только для активного аккаунта: отменяется в [shutdown]. */
    private val appScope = CoroutineScope(
        SupervisorJob(processScope.coroutineContext[Job]) + Dispatchers.Default + errorHandler,
    )

    // Общие для всех аккаунтов объекты.
    val settings: SettingsRepository = previous?.settings ?: SettingsRepository(context.applicationContext)
    /** Встроенный обход блокировок живёт весь процесс и переживает смену аккаунта. */
    val bypass: BypassManager = previous?.bypass ?: BypassManager(context.applicationContext, settings, processScope)
    val plates: PlateRepository = previous?.plates ?: PlateRepository(context.applicationContext)
    val appLock: AppLock = previous?.appLock ?: AppLock(context.applicationContext)
    val accountManager: AccountManager = previous?.accountManager ?: AccountManager(context.applicationContext)
    private val account = checkNotNull(accountManager.activeAccount)
    val appVisible: MutableStateFlow<Boolean> = previous?.appVisible ?: MutableStateFlow(false)
    val authTokens: AuthTokenStore = previous?.authTokens ?: AuthTokenStore(context.applicationContext)
    val spy: SpyStore = previous?.spy ?: SpyStore(context.applicationContext)
    val updater: AppUpdater = previous?.updater ?: AppUpdater(context.applicationContext, processScope, materialgramOtaConfig())

    // Всё ниже привязано к аккаунту и пересоздаётся при его смене.
    val telegram = TelegramClient(
        context.applicationContext,
        appScope,
        account.id,
        customApiCredentials = settings::getCustomApiCredentials,
    ).also { it.onAuthenticationToken = authTokens::add }
    val authRepository = AuthRepository(
        telegram,
        PhoneAuthSettingsFactory(context.applicationContext, authTokens) { accountManager.accounts.value.any { !it.isBlank } },
        accountManager,
    )
    val stories = StoriesRepository(telegram, appScope)
    val groupAdmin = GroupAdminRepository(telegram)
    val chatRepository = ChatRepository(telegram, appScope, settings, spy, context.applicationContext, account.sessionId)
    val giftRepository = app.materialgram.feature.gift.data.GiftRepository(telegram, appScope, chatRepository)
    val wallpaperSync = app.materialgram.feature.chat.data.WallpaperSync(telegram, appScope, settings, context.applicationContext)
    val autoReply = app.materialgram.feature.extras.AutoReplyManager(context.applicationContext, appScope, chatRepository)

    val accountRepository = AccountRepository(telegram, accountManager)
    val callAudio = CallAudio(context.applicationContext)
    val notificationCenter = NotificationCenter(
        context.applicationContext, telegram, appScope, chatRepository, settings, appVisible,
    ) { accountManager.activeAccount?.sessionId }
    val callManager = CallManager(telegram, appScope, chatRepository, context.applicationContext, callAudio)
        .also { it.engine = TgCallsEngine(context.applicationContext) }

    /** Чат, который нужно открыть по тапу на уведомление; навигация сбрасывает значение после открытия. */
    val pendingOpenChat = MutableStateFlow<Long?>(null)

    /** Открыть раздел «Музыка» по тапу на медиауведомление; MainScreen сбрасывает значение. */
    val pendingOpenMusic = MutableStateFlow(false)

    /** Ссылка t.me / tg://, пришедшая снаружи (из браузера или другого приложения); навигация сбрасывает значение. */
    val pendingOpenUrl = MutableStateFlow<String?>(null)

    /** Ошибка необязательного шага запуска (прокси, данные аккаунта): показывается с кнопкой «Повторить». */
    private val _startupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = _startupError.asStateFlow()

    /** Повторяет шаги, которые не удались при старте, не пересоздавая контейнер. */
    @Volatile
    private var accountLoadPending = false

    fun retryStartup() {
        AppLog.i("Startup", "retry requested (accountLoadPending=$accountLoadPending)")
        _startupError.value = null
        appScope.launch { applyProxySafely() }
        if (accountLoadPending) appScope.launch { loadAccountSafely() }
    }

    private fun currentBypassEndpoint(): BypassEndpoint? = (bypass.state.value as? BypassState.Running)?.endpoint

    private suspend fun applyProxySafely() {
        try {
            telegram.applyProxy(settings.dataPrefs.value, currentBypassEndpoint())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLog.e("Startup", "apply proxy failed", e)
            _startupError.value = tr(
                "Не удалось применить прокси: {0}",
                e.message ?: e::class.simpleName.orEmpty(),
            )
        }
    }

    private suspend fun loadAccountSafely() {
        try {
            accountRepository.loadAccount()
            accountLoadPending = false
            AppLog.i("Startup", "account data loaded")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            accountLoadPending = true
            AppLog.e("Startup", "load account failed", e)
            _startupError.value = tr(
                "Не удалось загрузить данные аккаунта: {0}",
                e.message ?: e::class.simpleName.orEmpty(),
            )
        }
    }

    fun start() {
        AppLog.section("Startup", "container start generation=$generation account=${accountManager.activeAccountId.value}")
        CallLog.init(context.applicationContext)
        bypass.start()
        // Служба с уведомлением нужна, пока обход включён: она же держит процесс живым в фоне.
        appScope.launch {
            settings.bypass.map { it.enabled }.distinctUntilChanged().collect { enabled ->
                AppLog.i("Startup", "bypass enabled=$enabled")
                if (enabled) BypassService.start(context.applicationContext)
            }
        }
        telegram.start()
        // Сервер завершил сеанс (отозван в «Устройствах», AUTH_KEY_DUPLICATED): TDLib закрылся сам, база удалена.
        // Без этого пользователь застревал на экране «способ входа не поддерживается».
        appScope.launch {
            telegram.authState.first { it is AuthorizationStateClosed }
            if (telegram.closeExpected) return@launch
            val reason = telegram.lastServiceNotificationType
            AppLog.w("Startup", "session closed by server, reason=$reason")
            withContext(Dispatchers.Main.immediate) {
                Toast.makeText(
                    context.applicationContext,
                    if (reason.startsWith("AUTH_KEY_DROP")) {
                        tr("Сеанс завершён: этот аккаунт одновременно использовался на другом устройстве или копии приложения. Войдите заново.")
                    } else {
                        tr("Сеанс завершён сервером Telegram. Войдите заново.")
                    },
                    Toast.LENGTH_LONG,
                ).show()
            }
            accountManager.finishLogoutAndRestart()
        }
        // Прокси из настроек (в том числе заданный на экране входа) передаём в TDLib при каждом изменении.
        appScope.launch {
            combine(
                settings.dataPrefs.map { listOf(it.proxyType, it.proxyServer, it.proxyPort, it.proxyUser, it.proxyPass) },
                bypass.endpoint,
            ) { manual, local -> manual to local }
                .distinctUntilChanged()
                // Ошибку показываем пользователю; runCatching здесь ещё и глотал отмену корутины.
                .collect { applyProxySafely() }
        }
        chatRepository.start()
        giftRepository.start()
        autoReply.start()
        wallpaperSync.start()
        notificationCenter.start()
        callManager.start()
        // После входа записываем имя, телефон и аватарку в список аккаунтов, чтобы переключатель их показывал.
        appScope.launch {
            authRepository.step.first { it == AuthStep.Ready }
            AppLog.i("Startup", "auth ready, loading account data")
            loadAccountSafely()
            withContext(Dispatchers.Main.immediate) {
                app.materialgram.feature.settings.player.MusicPlayer.attach(context.applicationContext, chatRepository)
            }
            // Соединение поднимаем здесь, а не только из Activity: так оно работает и после перезапуска процесса системой.
            if (settings.notifications.value.backgroundConnection) {
                AppLog.i("Startup", "starting background connection service")
                ConnectionService.start(context.applicationContext)
            }
        }
        AppLog.section("Startup", "container started generation=$generation")
    }

    /** Останавливает всё, что связано с аккаунтом контейнера: звонок, TDLib-клиент и корутины. Общие объекты не трогает. */
    suspend fun shutdown() {
        AppLog.section("Startup", "container shutdown generation=$generation")
        notificationCenter.close()
        chatRepository.liveLocation.close()
        runCatching {
            withContext(Dispatchers.Main.immediate) {
                app.materialgram.feature.settings.player.MusicPlayer.detach(chatRepository)
            }
        }.onFailure { AppLog.w("AppContainer", "music detach failed", it) }
        runCatching { callManager.hangUp() }.onFailure { AppLog.w("AppContainer", "call hangup failed", it) }
        runCatching { callAudio.stop() }.onFailure { AppLog.w("AppContainer", "call audio stop failed", it) }
        runCatching { telegram.close() }.onFailure { AppLog.w("AppContainer", "telegram close failed", it) }
        appScope.cancel()
    }
}
