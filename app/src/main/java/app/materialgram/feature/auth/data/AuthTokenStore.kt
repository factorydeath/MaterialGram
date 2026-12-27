package app.materialgram.feature.auth.data

import app.materialgram.core.logging.AppLog
import androidx.core.content.edit

import android.content.Context
import app.materialgram.core.security.SecureValue
import org.json.JSONArray

/**
 * Порт `AuthTokensHelper` из официального Telegram (org.telegram.messenger).
 *
 * При выходе из аккаунта TDLib присылает `updateOption("authentication_token")`. Эти токены нужно
 * передать в настройках следующего входа ([PhoneAuthSettingsFactory]): сервер узнаёт прежнее устройство
 * и может не слать код заново.
 *
 * Хранилище общее для всех аккаунтов приложения (как и в оригинале): токен, полученный при выходе из
 * одного аккаунта, отправляется при любом следующем входе. Максимум [MAX_TOKENS] штук (лимит TDLib).
 * В оригинале новые токены дописываются в конец и берутся первые 20; здесь новые идут первыми, чтобы
 * при переполнении отбрасывались самые старые.
 */
class AuthTokenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("materialgram_auth_tokens", Context.MODE_PRIVATE)
    private val lock = Any()

    init {
        // Старые токены лежали открытым текстом — перешифровываем при первом чтении после обновления.
        val raw = prefs.getString(KEY_TOKENS, null)
        if (raw != null && !SecureValue.isEncrypted(raw)) {
            SecureValue.encode(raw)?.let { prefs.edit { putString(KEY_TOKENS, it) } }
        }
    }

    fun all(): List<String> = synchronized(lock) { read() }

    fun add(token: String) {
        if (token.isBlank()) return
        synchronized(lock) {
            val list = read().toMutableList()
            list.remove(token)
            list.add(0, token)
            write(list.take(MAX_TOKENS))
        }
    }

    fun clear() = synchronized(lock) { prefs.edit { remove(KEY_TOKENS) } }

    private fun read(): List<String> = runCatching {
        val stored = SecureValue.decode(prefs.getString(KEY_TOKENS, null)) ?: "[]"
        val array = JSONArray(stored)
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())

    private fun write(tokens: List<String>) {
        val json = JSONArray(tokens).toString()
        // Токены дают вход без кода из SMS — на диск только в зашифрованном виде.
        val encoded = SecureValue.encode(json)
        if (encoded == null) {
            AppLog.w("MaterialGramAuth", "AuthTokenStore: Keystore unavailable, skipping plaintext write")
            return
        }
        prefs.edit { putString(KEY_TOKENS, encoded) }
    }

    private companion object {
        const val KEY_TOKENS = "tokens"
        const val MAX_TOKENS = 20
    }
}
