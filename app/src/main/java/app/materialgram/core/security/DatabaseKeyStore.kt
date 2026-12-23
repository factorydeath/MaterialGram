package app.materialgram.core.security

import androidx.core.content.edit


import app.materialgram.core.util.commitSync

import android.annotation.SuppressLint
import android.content.Context
import java.security.SecureRandom

/**
 * Ключ шифрования базы TDLib. Ключ генерируется на устройстве и хранится
 * зашифрованным ключом Android Keystore; в открытом виде на диск не попадает.
 *
 * Ключи раздельные для каждого каталога аккаунта: иначе миграция базы одного
 * аккаунта могла бы «подменить» ключ другому.
 */
class DatabaseKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun activeKey(account: String): ByteArray? = read(key(account))

    fun pendingKey(account: String): ByteArray? = read(pending(account))

    fun newKey(): ByteArray = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }

    /** Сохраняет рабочий ключ и убирает ожидающий: миграция завершена. */
    fun markActive(account: String, key: ByteArray) {
        write(key(account), key)
        prefs.edit(commit = true) { remove(pending(account)) }
    }

    fun markPending(account: String, key: ByteArray) {
        write(pending(account), key)
    }

    /** Переводит ожидающий ключ в рабочий. */
    fun promotePending(account: String): ByteArray? {
        val pending = pendingKey(account) ?: return null
        markActive(account, pending)
        return pending
    }

    private fun key(account: String) = "db_key_active_$account"

    private fun pending(account: String) = "db_key_pending_$account"

    private fun read(name: String): ByteArray? {
        val encoded = prefs.getString(name, null) ?: return null
        return KeystoreCrypto.decrypt(encoded)
    }

    /**
     * Ключ обязан попасть на диск: если запись не удалась, TDLib нельзя открывать этим ключом,
     * иначе после перезапуска база окажется зашифрованной потерянным ключом. Поэтому — исключение,
     * а не молчаливый `return`.
     */
    private fun write(name: String, key: ByteArray) {
        val encoded = KeystoreCrypto.encrypt(key)
            ?: throw IllegalStateException("Не удалось зашифровать ключ базы данных (Keystore недоступен)")
        // Здесь важен именно результат записи, поэтому используется Editor, а не edit {} из KTX.
        @SuppressLint("UseKtx")
        val saved = prefs.edit().putString(name, encoded).commitSync()
        if (!saved) throw IllegalStateException("Не удалось сохранить ключ базы данных")
    }

    private companion object {
        const val PREFS = "materialgram_secure"
        const val KEY_BYTES = 32
    }
}
