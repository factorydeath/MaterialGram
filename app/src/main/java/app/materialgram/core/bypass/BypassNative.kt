package app.materialgram.core.bypass

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer

/** C-интерфейс libtgwsproxy.so (исходники в tgwsproxy-native/). Имена методов должны совпадать с экспортами библиотеки. */
@Suppress("FunctionName")
internal interface TgWsProxyLib : Library {
    fun StartProxy(host: String, port: Int, dcIps: String, secret: String, verbose: Int): Int
    fun StopProxy(): Int
    fun SetPoolSize(size: Int)
    fun SetCfProxyCacheDir(cacheDir: String)
    fun SetCfProxyConfig(enabled: Int, priority: Int, userDomain: String)
    fun GetSecretWithPrefix(): Pointer?
    fun GetStats(): Pointer?
    fun FreeString(p: Pointer)
}

/** Тонкая обёртка над нативным прокси. Вызовы блокирующие: звать с Dispatchers.IO. */
internal object BypassNative {
    const val OK = 0
    const val ALREADY_RUNNING = -1
    const val BIND_FAILED = -3

    private val lib: TgWsProxyLib by lazy { Native.load("tgwsproxy", TgWsProxyLib::class.java) }

    fun start(host: String, port: Int, secret: String): Int = lib.StartProxy(host, port, "", secret, 0)

    fun stop(): Int = lib.StopProxy()

    fun configure(poolSize: Int, cacheDir: String, cloudflare: Boolean) {
        lib.SetPoolSize(poolSize)
        lib.SetCfProxyCacheDir(cacheDir)
        lib.SetCfProxyConfig(if (cloudflare) 1 else 0, 1, "")
    }

    /** Полный секрет для Telegram (с префиксом dd), либо null, если библиотека его не вернула. */
    fun secretWithPrefix(): String? = takeString(lib.GetSecretWithPrefix())

    /** Строка статистики вида `total=… active=… up=… down=…`. */
    fun stats(): String? = takeString(lib.GetStats())

    private fun takeString(ptr: Pointer?): String? {
        ptr ?: return null
        return try {
            ptr.getString(0)
        } finally {
            lib.FreeString(ptr)
        }
    }
}
