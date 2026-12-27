package app.materialgram.core.security

import app.materialgram.core.logging.AppLog

/**
 * Строковые секреты в SharedPreferences: значения с префиксом зашифрованы ключом
 * Android Keystore, старые значения без префикса читаются как есть и перешифровываются
 * при следующей записи. Префикс нужен, чтобы миграция не зависела от типа настройки.
 */
object SecureValue {
    private const val PREFIX = "enc:v1:"

    fun isEncrypted(stored: String?): Boolean = stored?.startsWith(PREFIX) == true

    /** Шифрует значение; null — Keystore недоступен (тогда вызывающий может сохранить как есть). */
    fun encode(plain: String): String? {
        val encrypted = KeystoreCrypto.encrypt(plain.toByteArray(Charsets.UTF_8)) ?: return null
        return PREFIX + encrypted
    }

    /**
     * Расшифровывает значение. Старый открытый текст возвращается без изменений.
     * null — значение отсутствует или ключ Keystore аннулирован.
     */
    fun decode(stored: String?): String? {
        if (stored == null) return null
        if (!isEncrypted(stored)) return stored
        val raw = KeystoreCrypto.decrypt(stored.removePrefix(PREFIX))
        if (raw == null) AppLog.w("MaterialGramSecure", "cannot decrypt stored secret; Keystore key is unavailable")
        return raw?.toString(Charsets.UTF_8)
    }
}
