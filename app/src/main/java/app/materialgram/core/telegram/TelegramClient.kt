package app.materialgram.core.telegram

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import app.materialgram.BuildConfig
import android.util.Log
import app.materialgram.core.i18n.tr
import app.materialgram.core.security.DatabaseKeyStore
import app.materialgram.core.settings.DataPrefs
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import app.materialgram.core.bypass.BypassEndpoint
import dev.g000sha256.tdl.dto.AddedProxy
import dev.g000sha256.tdl.dto.AuthorizationState
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateWaitTdlibParameters
import dev.g000sha256.tdl.dto.ConnectionState
import dev.g000sha256.tdl.dto.ConnectionStateConnecting
import dev.g000sha256.tdl.dto.ConnectionStateConnectingToProxy
import dev.g000sha256.tdl.dto.ConnectionStateReady
import dev.g000sha256.tdl.dto.ConnectionStateUpdating
import dev.g000sha256.tdl.dto.ConnectionStateWaitingForNetwork
import dev.g000sha256.tdl.dto.NetworkType
import dev.g000sha256.tdl.dto.NetworkTypeMobile
import dev.g000sha256.tdl.dto.NetworkTypeMobileRoaming
import dev.g000sha256.tdl.dto.NetworkTypeNone
import dev.g000sha256.tdl.dto.NetworkTypeOther
import dev.g000sha256.tdl.dto.NetworkTypeWiFi
import dev.g000sha256.tdl.dto.OptionValueInteger
import dev.g000sha256.tdl.dto.OptionValueString
import dev.g000sha256.tdl.dto.Proxy as TdProxy
import dev.g000sha256.tdl.dto.ProxyTypeHttp
import dev.g000sha256.tdl.dto.ProxyTypeMtproto
import dev.g000sha256.tdl.dto.ProxyTypeSocks5
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class ConnectionStatus {
    Connecting,
    ConnectingToProxy,
    WaitingForNetwork,
    Updating,
    Ready,
}

/**
 * Единственная точка контакта с TDLib. Всё остальное приложение работает через
 * репозитории и не знает про generated-классы библиотеки — если API TDLib
 * поменяется в новой версии, править придётся только этот слой.
 */
class TelegramClient(
    private val context: Context,
    private val scope: CoroutineScope,
    val accountDirName: String = "tdlib",
    private val customApiCredentials: () -> Pair<Int, String> = { 0 to "" },
) {
    val client: TdlClient = TdlClient.create()

    private val _authState = MutableStateFlow<AuthorizationState?>(null)
    val authState: StateFlow<AuthorizationState?> = _authState.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.Connecting)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    /** true, если в сборке нет встроенных TG_API_ID / TG_API_HASH и пользователь их ещё не ввёл. */
    private val _credentialsMissing = MutableStateFlow(false)
    val credentialsMissing: StateFlow<Boolean> = _credentialsMissing.asStateFlow()

    /** Ошибка запуска TDLib (setTdlibParameters / getAuthorizationState); null — ошибки нет. */
    private val _startupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = _startupError.asStateFlow()

    /** Ошибка применения прокси; null — прокси включён/выключен успешно. */
    private val _proxyError = MutableStateFlow<String?>(null)
    val proxyError: StateFlow<String?> = _proxyError.asStateFlow()

    /**
     * Параметры TDLib можно отправить только один раз за сессию: повторный вызов TDLib
     * отвергает. Mutex защищает от одновременной отправки из коллектора обновлений и
     * из getAuthorizationState(), которые стартуют параллельно.
     */
    private val parametersMutex = Mutex()
    private var parametersRequested = false

    /** Прокси применяются последовательно: параллельный add/remove оставил бы дубли. */
    private val proxyMutex = Mutex()

    /** Ключ шифрования базы TDLib (в Keystore), свой для каждого каталога аккаунта. */
    private val databaseKeys = DatabaseKeyStore(context.applicationContext)

    /** Защита от параллельного запуска миграции ключа базы. */
    private val keyMigrationStarted = AtomicBoolean(false)

    /**
     * TDLib сам не видит смену сети на Android: без setNetworkType после перехода Wi-Fi/моб. сеть или выхода из
     * режима сна соединение может «зависнуть», и новые сообщения (а с ними и уведомления) не приходят.
     */
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun registerNetworkMonitor() {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        fun push(type: NetworkType) {
            scope.launch { runCatching { client.setNetworkType(type = type) } }
        }
        runCatching {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    push(
                        when {
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTypeWiFi()
                            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                                if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)) NetworkTypeMobile()
                                else NetworkTypeMobileRoaming()
                            else -> NetworkTypeOther()
                        },
                    )
                }

                override fun onLost(network: Network) {
                    push(NetworkTypeNone())
                }
            }
            networkCallback = callback
            cm.registerDefaultNetworkCallback(callback)
        }
    }

    private fun unregisterNetworkMonitor() {
        val callback = networkCallback ?: return
        networkCallback = null
        runCatching { context.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback) }
    }

    /** Закрывает TDLib-клиент (при смене аккаунта) и ждёт, пока он освободит базу. */
    suspend fun close() {
        closeExpected = true
        unregisterNetworkMonitor()
        // После logOut TDLib уже в состоянии Closed, но нативный клиент при этом ещё жив:
        // без client.close() он держит базу и ~10 потоков, а следующая сессия открывает ту же папку.
        if (_authState.value is AuthorizationStateClosed) {
            runCatching { client.close() }
            return
        }
        coroutineScope {
            val closed = async(start = CoroutineStart.UNDISPATCHED) {
                client.authorizationStateUpdates.first { it.authorizationState is AuthorizationStateClosed }
            }
            runCatching { client.close() }
            withTimeoutOrNull(5_000) { closed.await() }
            closed.cancel()
        }
    }

    /**
     * true, если закрытие клиента запросили мы (смена аккаунта, выход пользователя). Если TDLib перешёл
     * в Closed без этого, сервер завершил сеанс (отозван вручную, AUTH_KEY_DUPLICATED и т.п.).
     */
    @Volatile
    var closeExpected = false

    /** Тип последнего служебного уведомления сервера (например, AUTH_KEY_DROP_DUPLICATE); нужен, чтобы объяснить завершение сеанса. */
    @Volatile
    var lastServiceNotificationType = ""

    /**
     * Получатель токенов авторизации, которые TDLib присылает при выходе из аккаунта
     * (`updateOption("authentication_token")`); их надо передать в настройках следующего входа.
     */
    @Volatile
    var onAuthenticationToken: ((String) -> Unit)? = null

    fun start() {
        registerNetworkMonitor()
        scope.launch {
            client.connectionStateUpdates.collect { update ->
                _connectionStatus.value = when (update.state) {
                    is ConnectionStateConnecting -> ConnectionStatus.Connecting
                    is ConnectionStateConnectingToProxy -> ConnectionStatus.ConnectingToProxy
                    is ConnectionStateWaitingForNetwork -> ConnectionStatus.WaitingForNetwork
                    is ConnectionStateUpdating -> ConnectionStatus.Updating
                    is ConnectionStateReady -> ConnectionStatus.Ready
                }
            }
        }
        scope.launch {
            client.optionUpdates.collect { update ->
                if (update.name == AUTHENTICATION_TOKEN_OPTION) {
                    (update.value as? OptionValueString)?.value?.let { onAuthenticationToken?.invoke(it) }
                }
            }
        }
        scope.launch {
            client.serviceNotificationUpdates.collect { update ->
                // Текст уведомления не логируем: он может содержать личные данные.
                lastServiceNotificationType = update.type
                Log.w("TelegramClient", "service notification: ${update.type}")
            }
        }
        // ВАЖНО: подписка на обновления должна начаться до первого запроса.
        scope.launch {
            client.authorizationStateUpdates.collect { update ->
                _authState.value = update.authorizationState
                if (update.authorizationState is AuthorizationStateWaitTdlibParameters) {
                    sendTdlibParameters()
                }
            }
        }
        scope.launch {
            // Запрашиваем текущее состояние, чтобы запустить цепочку авторизации.
            refreshAuthorizationState()
        }
    }

    /**
     * Читает текущее состояние авторизации. Ошибку нельзя молча игнорировать:
     * иначе экран входа навсегда остаётся на спиннере.
     */
    private suspend fun refreshAuthorizationState() {
        _startupError.value = null
        val result = try {
            client.getAuthorizationState()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _startupError.value = e.message ?: e::class.simpleName.orEmpty()
            return
        }
        when (result) {
            is TdlResult.Success -> {
                _authState.value = result.result
                if (result.result is AuthorizationStateWaitTdlibParameters) sendTdlibParameters()
            }
            is TdlResult.Failure -> _startupError.value = result.message
        }
    }

    /**
     * Применяет прокси из настроек. Сначала добавляет новый прокси и только после успеха
     * удаляет старые: при неверных данных пользователь остаётся с рабочим соединением.
     * Ручной прокси из [prefs] важнее встроенного [bypass]; без обоих прокси выключается.
     */
    suspend fun applyProxy(prefs: DataPrefs, bypass: BypassEndpoint? = null) {
        // До setTdlibParameters TDLib не принимает запросы.
        authState.filterNotNull().first { it !is AuthorizationStateWaitTdlibParameters }
        proxyMutex.withLock {
            _proxyError.value = null
            try {
                val known = when (val result = client.getProxies()) {
                    is TdlResult.Success -> result.result.proxies.toList()
                    is TdlResult.Failure -> {
                        failProxy(tr("Не удалось прочитать список прокси: {0}", result.message))
                        return@withLock
                    }
                }
                val server = prefs.proxyServer.trim()
                val port = prefs.proxyPort.toIntOrNull()
                if ((server.isEmpty() || port == null) && bypass == null) {
                    when (val result = client.disableProxy()) {
                        is TdlResult.Success -> {
                            removeProxies(known)
                            _proxyError.value = null
                        }
                        is TdlResult.Failure ->
                            failProxy(tr("Не удалось выключить прокси: {0}", result.message))
                    }
                    return@withLock
                }
                val target = if (server.isNotEmpty() && port != null) {
                    val type = when (prefs.proxyType) {
                        "mtproto" -> ProxyTypeMtproto(secret = prefs.proxyPass)
                        "http" -> ProxyTypeHttp(username = prefs.proxyUser, password = prefs.proxyPass, httpOnly = false)
                        else -> ProxyTypeSocks5(username = prefs.proxyUser, password = prefs.proxyPass)
                    }
                    TdProxy(server = server, port = port, type = type)
                } else {
                    val local = checkNotNull(bypass)
                    TdProxy(server = local.host, port = local.port, type = ProxyTypeMtproto(secret = local.secret))
                }
                val added = when (val result = client.addProxy(
                    proxy = target,
                    enable = true,
                    comment = "",
                )) {
                    is TdlResult.Success -> result.result
                    is TdlResult.Failure -> {
                        failProxy(tr("Не удалось включить прокси {0}:{1}: {2}", target.server, target.port, result.message))
                        return@withLock
                    }
                }
                // Новый прокси уже активен: старые записи больше не нужны.
                removeProxies(known.filter { it.id != added.id })
                _proxyError.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                failProxy(tr("Не удалось применить прокси: {0}", e.message ?: e::class.simpleName.orEmpty()))
            }
        }
    }

    /** Сбрасывает ошибку прокси, когда пользователь закрыл диалог настроек. */
    fun clearProxyError() {
        _proxyError.value = null
    }

    private fun failProxy(message: String) {
        _proxyError.value = message
        android.util.Log.w("MaterialGramTdlib", "proxy: $message")
    }

    /** Удаляет старые записи; ошибка удаления не влияет на только что включённый прокси. */
    private suspend fun removeProxies(proxies: Collection<AddedProxy>) {
        proxies.forEach { proxy ->
            val result = client.removeProxy(proxyId = proxy.id)
            if (result is TdlResult.Failure) {
                android.util.Log.w("MaterialGramTdlib", "removeProxy(${proxy.id}) failed: ${result.message}")
            }
        }
    }

    /** Повторно отправляет параметры TDLib после ввода или обновления ключей API в интерфейсе. */
    suspend fun retryTdlibParameters() {
        _credentialsMissing.value = false
        _startupError.value = null
        parametersMutex.withLock { parametersRequested = false }
        sendTdlibParameters()
    }

    /** Повторный запуск после ошибки setTdlibParameters/getAuthorizationState (кнопка «Повторить»). */
    suspend fun retryStartup() {
        _startupError.value = null
        parametersMutex.withLock { parametersRequested = false }
        refreshAuthorizationState()
    }

    private suspend fun sendTdlibParameters() {
        // Ошибка сохранения ключа базы или самого setTdlibParameters не должна теряться в корутине:
        // показываем её на экране входа с кнопкой «Повторить».
        try {
            sendTdlibParametersOrThrow()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _startupError.value = e.message ?: e::class.simpleName.orEmpty()
        }
    }

    private suspend fun sendTdlibParametersOrThrow() {
        var migrationKey: ByteArray? = null
        parametersMutex.withLock {
            if (parametersRequested) return
            val (customId, customHash) = customApiCredentials()
            val apiId = if (BuildConfig.TG_API_ID != 0) BuildConfig.TG_API_ID else customId
            val apiHash = BuildConfig.TG_API_HASH.ifBlank { customHash.trim() }
            if (apiId == 0 || apiHash.isEmpty()) {
                // Не роняем приложение: экран входа даст ввести ключи прямо в приложении.
                _credentialsMissing.value = true
                return
            }
            _credentialsMissing.value = false
            parametersRequested = true

            val dbDirFile = File(context.filesDir, accountDirName)
            // Проверяем до mkdirs: пустой каталог означает первую установку, а не миграцию.
            val dbExists = dbDirFile.listFiles()?.isNotEmpty() == true
            val active = databaseKeys.activeKey(accountDirName)
            val pending = databaseKeys.pendingKey(accountDirName)
            // Ключ новой базы сохраняем ДО первого использования: иначе сбой Keystore
            // оставит базу зашифрованной ключом, которого нет на диске.
            val fresh = if (active == null && pending == null && !dbExists) {
                databaseKeys.newKey().also { databaseKeys.markActive(accountDirName, it) }
            } else null

            // Порядок важен: сначала родной ключ, затем незавершённая миграция, затем
            // старая незашифрованная база. Неверный ключ TDLib отвергает, и мы пробуем следующий.
            val candidates: List<ByteArray> = when {
                active != null -> listOfNotNull(active, pending)
                pending != null -> listOf(pending, ByteArray(0))
                dbExists -> listOf(ByteArray(0))
                else -> listOf(requireNotNull(fresh))
            }

            // Каталоги базы и файлов создаём вне главного потока: mkdirs на медленном хранилище
            // может занять заметное время.
            val dirs = withContext(Dispatchers.IO) {
                val dbDir = dbDirFile.apply { mkdirs() }
                val filesDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "${accountDirName}_files")
                    .apply { mkdirs() }
                dbDir.absolutePath to filesDir.absolutePath
            }

            var selected: ByteArray? = null
            var failure: TdlResult.Failure? = null
            for (candidate in candidates) {
                val result = client.setTdlibParameters(
                    useTestDc = false,
                    databaseDirectory = dirs.first,
                    filesDirectory = dirs.second,
                    databaseEncryptionKey = candidate,
                    useFileDatabase = true,
                    useChatInfoDatabase = true,
                    useMessageDatabase = true,
                    useSecretChats = true,
                    apiId = apiId,
                    apiHash = apiHash,
                    systemLanguageCode = Locale.getDefault().language.ifEmpty { "en" },
                    deviceModel = Build.MODEL,
                    systemVersion = Build.VERSION.RELEASE,
                    applicationVersion = BuildConfig.VERSION_NAME,
                )
                if (result is TdlResult.Success) {
                    selected = candidate
                    break
                }
                if (result is TdlResult.Failure) failure = result
            }
            if (selected == null) {
                _startupError.value = failure?.message ?: "TDLib не принял параметры базы"
                // parametersRequested остаётся true: повтор — только по явной кнопке,
                // иначе два стартовых триггера удвоят запрос.
                return
            }
            _startupError.value = null

            when {
                // Ключ первой установки уже сохранён выше, до setTdlibParameters.
                fresh != null -> Unit
                // Предыдущая миграция успела зашифровать базу, но приложение закрылось до сохранения ключа.
                pending != null && selected.contentEquals(pending) &&
                    (active == null || !selected.contentEquals(active)) ->
                    databaseKeys.markActive(accountDirName, pending)
                // Старая незашифрованная база: шифруем после открытия, не теряя историю.
                active == null && selected.isEmpty() -> {
                    val key = pending ?: databaseKeys.newKey().also { databaseKeys.markPending(accountDirName, it) }
                    migrationKey = key
                }
            }

            // Ошибки необязательных опций только логируем: они не мешают работе.
            listOf(
                "notification_group_count_max" to OptionValueInteger(value = 25L),
                "notification_group_size_max" to OptionValueInteger(value = 10L),
            ).forEach { (name, value) ->
                val option = client.setOption(name = name, value = value)
                if (option is TdlResult.Failure) {
                    android.util.Log.w("MaterialGramTdlib", "setOption($name) failed: ${option.message}")
                }
            }
        }
        migrationKey?.let { startDatabaseKeyMigration(it) }
    }

    /**
     * Включает шифрование уже существующей базы. Ожидающий ключ сохранён заранее:
     * если процесс умрёт между сменой ключа и переводом его в рабочий, следующий
     * запуск попробует ожидающий ключ, а при неудаче — старый пустой.
     */
    private fun startDatabaseKeyMigration(key: ByteArray) {
        if (!keyMigrationStarted.compareAndSet(false, true)) return
        scope.launch {
            try {
                // Ждём, пока TDLib откроет базу (любое состояние кроме WaitTdlibParameters).
                val opened = withTimeoutOrNull(120_000) {
                    authState.first { it != null && it !is AuthorizationStateWaitTdlibParameters }
                }
                if (opened == null) return@launch
                when (val result = client.setDatabaseEncryptionKey(key)) {
                    is TdlResult.Success -> {
                        databaseKeys.markActive(accountDirName, key)
                        android.util.Log.i("MaterialGramTdlib", "database encryption enabled")
                    }
                    is TdlResult.Failure -> {
                        // Оставляем pending: следующая попытка будет при следующем запуске.
                        android.util.Log.w("MaterialGramTdlib", "setDatabaseEncryptionKey failed: ${result.message}")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.w("MaterialGramTdlib", "database encryption failed", e)
            } finally {
                keyMigrationStarted.set(false)
            }
        }
    }
}

private const val AUTHENTICATION_TOKEN_OPTION = "authentication_token"

/** Разворачивает TdlResult: успех -> значение, ошибка -> исключение с текстом от Telegram. */
fun <T> TdlResult<T>.getOrThrow(): T = when (this) {
    is TdlResult.Success -> result
    is TdlResult.Failure -> throw TelegramException(code, message)
}

class TelegramException(val code: Int, override val message: String) : Exception(message)