package app.materialgram.feature.account.data

import app.materialgram.core.logging.AppLog
import androidx.core.content.edit


import android.content.Context
import app.materialgram.core.security.SecureValue
import android.content.Intent
import app.materialgram.feature.chat.data.draftPreferencesName
import app.materialgram.feature.notifications.ConnectionService
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AccountEntry(
    /** Имя папки TDLib: "tdlib" для основного, "account_<время>" для остальных. */
    val id: String,
    val userId: Long = 0L,
    val name: String = "",
    val phone: String = "",
    val username: String? = null,
    val avatarFileId: Int? = null,
    /** Стабилен до выхода. Повторный вход в тот же каталог получает новый идентификатор. */
    val sessionId: String = UUID.randomUUID().toString(),
) {
    /** Аккаунт ещё ни разу не входил в Telegram. */
    val isBlank: Boolean get() = userId == 0L
}

/**
 * Список аккаунтов и выбор активного. У каждого аккаунта своя база TDLib (папка [AccountEntry.id]).
 * TDLib-клиент создаётся один раз при старте процесса для активного аккаунта, поэтому любое
 * переключение или добавление сохраняет выбор и перезапускает процесс ([switchAndRestart], [addAndRestart]).
 */
class AccountManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("materialgram_accounts", Context.MODE_PRIVATE)

    // Объявлено до init и _accounts: оба вызывают loadAccounts(), который пишет в этот набор.
    private val failedPhoneDecodes = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    init {
        // Телефоны когда-то хранились открыто: перешифровываем при первом запуске новой версии.
        migratePlaintextPhones()
    }

    private fun migratePlaintextPhones() {
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return
        val needsMigration = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).any { i ->
                val phone = array.getJSONObject(i).optString("phone", "")
                phone.isNotEmpty() && !SecureValue.isEncrypted(phone)
            }
        }.getOrDefault(false)
        if (needsMigration) saveAccounts(loadAccounts())
    }

    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: StateFlow<List<AccountEntry>> = _accounts.asStateFlow()

    private val _activeAccountId = MutableStateFlow(loadActiveId(_accounts.value))
    val activeAccountId: StateFlow<String> = _activeAccountId.asStateFlow()

    val activeAccount: AccountEntry?
        get() = _accounts.value.firstOrNull { it.id == _activeAccountId.value }

    /** Пересборка приложения под выбранный аккаунт без перезапуска процесса; ставит [app.materialgram.MaterialGramApp]. */
    @Volatile
    var onReload: (() -> Unit)? = null

    private fun applyAccountChange() {
        val reload = onReload
        if (reload != null) reload() else restartApp()
    }

    /** Делает аккаунт активным (вступит в силу после перезагрузки контейнера). false — такого аккаунта нет или он уже активен. */
    fun switchAccount(id: String): Boolean {
        if (id == _activeAccountId.value || _accounts.value.none { it.id == id }) return false
        AppLog.section("Accounts", "switch active account id=$id")
        _activeAccountId.value = id
        prefs.edit(commit = true) { putString(KEY_ACTIVE_ID, id) }
        return true
    }

    /**
     * Создаёт пустой аккаунт и делает его активным; после перезапуска откроется экран входа.
     * Если уже есть аккаунт, в который так и не вошли, используется он, чтобы не плодить пустые.
     */
    fun addAccount(): String {
        val from = _accounts.value.firstOrNull { it.id == _activeAccountId.value }
        if (from != null && !from.isBlank) prefs.edit(commit = true) { putString(KEY_PREVIOUS_ID, from.id) }
        val existing = _accounts.value.firstOrNull { it.isBlank && it.id != _activeAccountId.value }
        if (existing != null) {
            switchAccount(existing.id)
            return existing.id
        }
        val id = "account_${System.currentTimeMillis()}"
        updateAccounts { it + AccountEntry(id = id, name = "Новый аккаунт") }
        switchAccount(id)
        return id
    }

    fun switchAndRestart(id: String) {
        if (switchAccount(id)) applyAccountChange()
    }

    /**
     * Отмена добавления аккаунта: возвращает на [backTo], а пустую запись, в которую так и не вошли,
     * убирает из списка. Затем приложение перезапускается.
     */
    /** Аккаунт, на который вернёт отмена добавления: тот, с которого нажали «Добавить», иначе первый со входом. */
    fun returnTargetId(): String? {
        val active = _activeAccountId.value
        val candidates = _accounts.value.filter { it.id != active && !it.isBlank }
        val saved = prefs.getString(KEY_PREVIOUS_ID, null)
        return (candidates.firstOrNull { it.id == saved } ?: candidates.firstOrNull())?.id
    }

    fun cancelAddAndRestart(backTo: String) {
        val blank = _accounts.value.firstOrNull { it.id == _activeAccountId.value && it.isBlank }
        if (_accounts.value.none { it.id == backTo }) return
        _activeAccountId.value = backTo
        prefs.edit(commit = true) {
            putString(KEY_ACTIVE_ID, backTo)
            remove(KEY_PREVIOUS_ID)
        }
        if (blank != null && blank.id != backTo) {
            updateAccounts { list -> list.filterNot { it.id == blank.id } }
            deleteData(blank.id)
        }
        applyAccountChange()
    }

    fun addAndRestart() {
        addAccount()
        applyAccountChange()
    }

    fun updateAccountDetails(
        id: String,
        userId: Long,
        name: String,
        phone: String,
        username: String?,
        avatarFileId: Int?,
    ) {
        val current = _accounts.value.firstOrNull { it.id == id } ?: return
        val resolvedName = name.ifEmpty { "Аккаунт" }
        // Частые локальные правки профиля не должны каждый раз писать JSON на диск.
        if (current.userId == userId && current.name == resolvedName && current.phone == phone &&
            current.username == username && current.avatarFileId == avatarFileId
        ) return
        updateAccounts { list ->
            list.map { acc ->
                if (acc.id == id) {
                    acc.copy(
                        userId = userId,
                        name = resolvedName,
                        phone = phone,
                        username = username,
                        avatarFileId = avatarFileId,
                    )
                } else acc
            }
        }
    }

    /** Убирает неактивный аккаунт из списка и стирает его локальные данные. Сеанс в Telegram остаётся (его можно закрыть в «Устройствах»). */
    fun removeAccount(id: String): Boolean {
        if (id == _activeAccountId.value || _accounts.value.size <= 1) return false
        AppLog.section("Accounts", "remove account id=$id")
        updateAccounts { list -> list.filterNot { it.id == id } }
        deleteData(id)
        // Неактивный аккаунт: его клиент не запущен, можно стирать сразу в фоне.
        ioScope.launch { flushPendingDeletes() }
        return true
    }

    /**
     * Удаляет локальные данные активного аккаунта (базу TDLib и файлы) и пересобирает контейнер.
     * Удаление выполняется в [flushPendingDeletes] после остановки TDLib, а не под работающим клиентом
     * и не на главном потоке.
     */
    fun wipeActiveAccountDataAndReload() {
        val current = _activeAccountId.value
        AppLog.section("Accounts", "wipe active account data id=$current")
        deleteData(current)
        updateAccounts { list ->
            list.map { if (it.id == current) AccountEntry(id = current, name = "Новый аккаунт") else it }
        }
        applyAccountChange()
    }

    /**
     * Вызывать после успешного выхода из активного аккаунта (TDLib уже удалил его базу).
     * Если есть другие аккаунты — этот убирается из списка и активным становится первый из оставшихся,
     * иначе запись остаётся пустой и после перезапуска откроется экран входа. Затем приложение перезапускается.
     */
    fun finishLogoutAndRestart() {
        val current = _activeAccountId.value
        AppLog.section("Accounts", "logout finished for active account")
        val others = _accounts.value.filterNot { it.id == current }
        if (others.isNotEmpty()) {
            updateAccounts { list -> list.filterNot { it.id == current } }
            deleteData(current)
            val next = others.first().id
            _activeAccountId.value = next
            prefs.edit(commit = true) { putString(KEY_ACTIVE_ID, next) }
        } else {
            updateAccounts { list ->
                list.map { if (it.id == current) AccountEntry(id = current, name = "Новый аккаунт") else it }
            }
        }
        applyAccountChange()
    }

    /** Перезапуск процесса: TDLib-клиент привязан к аккаунту, выбранному при старте. */
    fun restartApp() {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName) ?: run {
            AppLog.w("MaterialGramAccounts", "restart aborted: launch intent is null")
            return
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        // Запуск идёт через RestartActivity в отдельном процессе: так новая MainActivity поднимается
        // в свежем процессе, а не в том, который мы убиваем (иначе приложение «вылетает» при смене аккаунта).
        val restart = Intent(appContext, app.materialgram.RestartActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            .putExtra(app.materialgram.RestartActivity.EXTRA_INTENT, launchIntent)
        AppLog.section("Accounts", "restarting app process")
        runCatching { appContext.stopService(Intent(appContext, ConnectionService::class.java)) }
            .onFailure { AppLog.w("MaterialGramAccounts", "cannot stop connection service before restart", it) }
        flushPendingDeletes()
        runCatching { appContext.startActivity(restart) }
            .onFailure { AppLog.e("MaterialGramAccounts", "cannot launch restart activity", it) }
        // Даём фоновому писателю дописать логи перед принудительным завершением процесса.
        AppLog.flushNow(500L)
        Runtime.getRuntime().exit(0)
    }

    private val ioScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
                AppLog.e("MaterialGramAccounts", "background account task failed", e)
            },
    )
    private val pendingDeletes = ConcurrentLinkedQueue<String>()

    /**
     * Данные удаляются только после shutdown TDLib-клиента, который держал эту папку:
     * рекурсивное удаление базы — секунды, а стирать её под работающим клиентом нельзя.
     */
    private fun deleteData(id: String) {
        pendingDeletes.add(id)
    }

    /** Вызывается после остановки старого контейнера (на IO-потоке). */
    fun flushPendingDeletes() {
        while (true) {
            val id = pendingDeletes.poll() ?: break
            runCatching { File(appContext.filesDir, id).deleteRecursively() }
                .onFailure { AppLog.w("MaterialGramAccounts", "cannot delete account db dir $id", it) }
            runCatching {
                File(appContext.getExternalFilesDir(null) ?: appContext.filesDir, "${id}_files").deleteRecursively()
            }.onFailure { AppLog.w("MaterialGramAccounts", "cannot delete account files dir $id", it) }
        }
    }

    private fun updateAccounts(transform: (List<AccountEntry>) -> List<AccountEntry>) {
        val previous = _accounts.value
        val updated = transform(previous)
        _accounts.value = updated
        saveAccounts(updated)
        for (old in previous) {
            if (updated.none { it.sessionId == old.sessionId }) {
                appContext.deleteSharedPreferences(draftPreferencesName(old.sessionId))
            }
        }
    }

    private fun loadActiveId(list: List<AccountEntry>): String {
        val saved = prefs.getString(KEY_ACTIVE_ID, DEFAULT_ACCOUNT_ID) ?: DEFAULT_ACCOUNT_ID
        return if (list.any { it.id == saved }) saved else list.first().id
    }

    private fun loadAccounts(): List<AccountEntry> {
        val default = listOf(AccountEntry(id = DEFAULT_ACCOUNT_ID, name = "Основной аккаунт"))
        val raw = prefs.getString(KEY_ACCOUNTS_JSON, null)
        if (raw.isNullOrBlank()) return default.also { saveAccounts(it) }
        val decodedPhoneFailures = HashSet<String>()
        var needsSessionIds = false
        val list = runCatching {
            val array = JSONArray(raw)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                val id = obj.getString("id")
                val rawPhone = obj.optString("phone", "")
                val decoded = SecureValue.decode(rawPhone)
                if (rawPhone.isNotEmpty() && decoded == null) decodedPhoneFailures += id
                AccountEntry(
                    id = id,
                    sessionId = obj.optString("sessionId").ifBlank {
                        needsSessionIds = true
                        UUID.randomUUID().toString()
                    },
                    userId = obj.optLong("userId", 0L),
                    name = obj.optString("name", "Аккаунт"),
                    phone = decoded.orEmpty(),
                    username = obj.optString("username", "").ifEmpty { null },
                    avatarFileId = obj.optInt("avatarFileId", 0).takeIf { it != 0 },
                )
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: default
        failedPhoneDecodes.addAll(decodedPhoneFailures)
        if (needsSessionIds && list !== default) saveAccounts(list)
        return list
    }

    private fun saveAccounts(list: List<AccountEntry>) {
        // Если Keystore временно недоступен, нельзя записывать телефон открытым текстом
        // и нельзя затирать уже сохранённое значение: оставляем прежнюю запись до следующего сохранения.
        val previousPhones = runCatching {
            val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return@runCatching emptyMap<String, String>()
            val old = JSONArray(raw)
            buildMap {
                for (i in 0 until old.length()) {
                    val obj = old.getJSONObject(i)
                    put(obj.getString("id"), obj.optString("phone", ""))
                }
            }
        }.getOrDefault(emptyMap())

        val array = JSONArray()
        list.forEach { acc ->
            val phone = when {
                acc.phone.isEmpty() -> if (acc.id in failedPhoneDecodes) previousPhones[acc.id].orEmpty() else ""
                else -> {
                    failedPhoneDecodes.remove(acc.id)
                    SecureValue.encode(acc.phone) ?: previousPhones[acc.id].orEmpty()
                }
            }
            if (acc.phone.isNotEmpty() && !SecureValue.isEncrypted(phone)) {
                AppLog.w("MaterialGramAccounts", "phone for ${acc.id} kept in previous form: Keystore unavailable")
            }
            array.put(
                JSONObject().apply {
                    put("id", acc.id)
                    put("sessionId", acc.sessionId)
                    put("userId", acc.userId)
                    put("name", acc.name)
                    put("phone", phone)
                    put("username", acc.username ?: "")
                    put("avatarFileId", acc.avatarFileId ?: 0)
                },
            )
        }
        prefs.edit(commit = true) { putString(KEY_ACCOUNTS_JSON, array.toString()) }
    }

    companion object {
        const val DEFAULT_ACCOUNT_ID = "tdlib"
        private const val KEY_ACTIVE_ID = "active_account_id"
        private const val KEY_PREVIOUS_ID = "previous_account_id"
        private const val KEY_ACCOUNTS_JSON = "accounts_json"
    }
}
