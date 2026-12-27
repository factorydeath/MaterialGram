package app.materialgram.core.bypass

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.tr
import app.materialgram.core.settings.BypassPrefs
import app.materialgram.core.settings.DataPrefs
import app.materialgram.core.settings.SettingsRepository
import java.net.InetAddress
import java.net.ServerSocket
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Адрес локального прокси, который нужно передать в TDLib. */
data class BypassEndpoint(val host: String, val port: Int, val secret: String)

/** Причина, по которой обход сейчас не работает. */
enum class BypassOffReason { Disabled, Vpn, ManualProxy }

sealed interface BypassState {
    /** Обход выключен или временно не нужен. */
    data class Off(val reason: BypassOffReason) : BypassState
    data object Starting : BypassState
    data class Running(val endpoint: BypassEndpoint, val stats: BypassStats = BypassStats()) : BypassState
    data class Failed(val message: String) : BypassState
}

data class BypassStats(val activeConnections: Int = 0, val totalConnections: Int = 0, val up: String = "0.0B", val down: String = "0.0B")

/**
 * Жизненный цикл встроенного прокси. Живёт весь процесс: сам включает и выключает нативный движок
 * по настройкам, VPN и ручному прокси пользователя. Остальной код только читает [state].
 */
class BypassManager(
    private val context: Context,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<BypassState>(BypassState.Off(BypassOffReason.Disabled))
    val state: StateFlow<BypassState> = _state.asStateFlow()

    /** Не null только пока движок реально слушает порт. */
    val endpoint: Flow<BypassEndpoint?> = _state.map { (it as? BypassState.Running)?.endpoint }.distinctUntilChanged()

    private val engineMutex = Mutex()

    /** Нативный движок запущен нами и ещё не остановлен; меняется только под [engineMutex]. */
    private var engineUp = false
    private var started = false

    @Synchronized
    fun start() {
        if (started) return
        started = true
        AppLog.section("Bypass", "manager started")
        scope.launch(Dispatchers.Default) {
            combine(settings.bypass, vpnActive(), manualProxy(), restartTick) { prefs, vpn, manual, tick ->
                Desired.of(prefs, vpn, manual, tick)
            }
                .distinctUntilChanged()
                .collectLatest { applyDesired(it) }
        }
    }

    /** Перезапускает движок (кнопка «Повторить» после ошибки). */
    fun restart() {
        AppLog.i(TAG, "restart requested")
        restartTick.update { it + 1 }
    }

    private data class Desired(val off: BypassOffReason?, val cloudflare: Boolean, val tick: Int) {
        companion object {
            fun of(prefs: BypassPrefs, vpn: Boolean, manual: Boolean, tick: Int): Desired {
                val off = when {
                    !prefs.enabled -> BypassOffReason.Disabled
                    manual -> BypassOffReason.ManualProxy
                    prefs.pauseOnVpn && vpn -> BypassOffReason.Vpn
                    else -> null
                }
                return Desired(off, prefs.cloudflare, tick)
            }
        }
    }

    private val vpn = MutableStateFlow(false)
    private val restartTick = MutableStateFlow(0)

    private suspend fun applyDesired(desired: Desired) {
        if (desired.off != null) {
            AppLog.i(TAG, "bypass off: ${desired.off}")
            // Сначала сообщаем, что прокси больше нет: TDLib переключится на прямое соединение до остановки движка.
            _state.value = BypassState.Off(desired.off)
            engineMutex.withLock { withContext(NonCancellable) { stopEngine() } }
            return
        }
        AppLog.i(TAG, "bypass starting cloudflare=${desired.cloudflare}")
        // Смена настройки Cloudflare требует перезапуска движка, поэтому сначала останавливаем.
        _state.value = BypassState.Starting
        engineMutex.withLock {
            withContext(NonCancellable) { stopEngine() }
            val result = startEngine(desired.cloudflare)
            _state.value = result
        }
        if (_state.value is BypassState.Running) AppLog.i(TAG, "bypass running")
        val running = _state.value as? BypassState.Running ?: return
        pollStats(running)
    }

    private suspend fun startEngine(cloudflare: Boolean): BypassState = withContext(Dispatchers.IO) {
        try {
            val secret = settings.bypassSecret()
            BypassNative.configure(POOL_SIZE, context.cacheDir.absolutePath, cloudflare)
            // Порт выбираем у системы: фиксированный мог бы быть занят другим приложением.
            var lastCode = BypassNative.BIND_FAILED
            repeat(PORT_ATTEMPTS) {
                val port = freePort()
                var code = BypassNative.start(LOOPBACK, port, secret)
                if (code == BypassNative.ALREADY_RUNNING) {
                    // Остаток прошлого запуска (например, отменённый на середине): сбрасываем и пробуем снова.
                    BypassNative.stop()
                    code = BypassNative.start(LOOPBACK, port, secret)
                }
                lastCode = code
                if (code == BypassNative.OK) {
                    engineUp = true
                    val full = BypassNative.secretWithPrefix()
                        ?: return@withContext fail("библиотека не вернула секрет")
                    return@withContext BypassState.Running(BypassEndpoint(LOOPBACK, port, full))
                }
                if (code != BypassNative.BIND_FAILED) return@withContext fail("код $code")
            }
            fail("не удалось занять порт (код $lastCode)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLog.e(TAG, "native proxy failed to start", e)
            fail(e.message ?: e::class.simpleName.orEmpty())
        }
    }

    private fun fail(reason: String): BypassState.Failed {
        AppLog.w(TAG, "bypass start failed: $reason")
        return BypassState.Failed(tr("Не удалось запустить обход: {0}", reason))
    }

    private fun stopEngine() {
        if (!engineUp) return
        engineUp = false
        try {
            val code = BypassNative.stop()
            if (code != BypassNative.OK) AppLog.w(TAG, "StopProxy returned $code")
        } catch (e: Throwable) {
            AppLog.e(TAG, "native proxy failed to stop", e)
        }
    }

    private suspend fun pollStats(running: BypassState.Running) {
        while (scope.isActive) {
            delay(STATS_PERIOD_MS)
            val raw = withContext(Dispatchers.IO) {
                runCatching { BypassNative.stats() }.onFailure { AppLog.w(TAG, "stats read failed", it) }.getOrNull()
            } ?: continue
            val stats = parseStats(raw)
            if (_state.value !is BypassState.Running) return
            _state.value = running.copy(stats = stats)
        }
    }

    /** Есть ли сейчас активная VPN-сеть. */
    private fun vpnActive(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val networks = HashSet<Network>()
        fun publish() {
            val active = synchronized(networks) { networks.isNotEmpty() }
            vpn.value = active
            trySend(active)
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                synchronized(networks) { networks.add(network) }
                publish()
            }

            override fun onLost(network: Network) {
                synchronized(networks) { networks.remove(network) }
                publish()
            }
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        trySend(false)
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            AppLog.w(TAG, "cannot watch VPN state", e)
        }
        awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
    }.conflate().distinctUntilChanged()

    private fun hasManualProxy(d: DataPrefs) = d.proxyServer.isNotBlank() && d.proxyPort.toIntOrNull() != null

    /** Ручной прокси пользователя имеет приоритет: тогда встроенный не нужен. */
    private fun manualProxy(): Flow<Boolean> = settings.dataPrefs.map(::hasManualProxy).distinctUntilChanged()

    private fun freePort(): Int = ServerSocket(0, 1, InetAddress.getByName(LOOPBACK)).use { it.localPort }

    companion object {
        private const val TAG = "BypassManager"
        private const val LOOPBACK = "127.0.0.1"
        private const val POOL_SIZE = 4
        private const val PORT_ATTEMPTS = 3
        private const val STATS_PERIOD_MS = 2_000L

        /** Разбор строки `total=1 active=2 … up=1.0KB down=2.0MB`. */
        internal fun parseStats(raw: String): BypassStats {
            val fields = raw.trim().split(' ').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else part.substring(0, i) to part.substring(i + 1)
            }.toMap()
            return BypassStats(
                activeConnections = fields["active"]?.toIntOrNull() ?: 0,
                totalConnections = fields["total"]?.toIntOrNull() ?: 0,
                up = fields["up"] ?: "0.0B",
                down = fields["down"] ?: "0.0B",
            )
        }
    }
}
