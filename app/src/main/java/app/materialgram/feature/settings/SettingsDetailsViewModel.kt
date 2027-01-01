package app.materialgram.feature.settings

import androidx.lifecycle.ViewModel
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.feature.account.data.AccountInfo
import app.materialgram.feature.account.data.AccountRepository
import app.materialgram.feature.account.data.BirthdateInfo
import app.materialgram.feature.account.data.BlockedItem
import app.materialgram.feature.account.data.PasskeyAttestation
import app.materialgram.feature.account.data.PasskeyCancelled
import app.materialgram.feature.account.data.PasskeyItem
import app.materialgram.feature.account.data.PersonalChatOption
import app.materialgram.feature.account.data.PrivacyDetail
import app.materialgram.feature.account.data.PrivacyKey
import app.materialgram.feature.account.data.PrivacyLevel
import app.materialgram.feature.account.data.SecurityInfo
import app.materialgram.feature.account.data.SessionItem
import app.materialgram.feature.account.data.StorageInfo
import app.materialgram.feature.account.data.WebsiteItem
import app.materialgram.feature.badge.data.MaterialGramBadge
import app.materialgram.feature.chat.data.CacheCategory
import app.materialgram.feature.chat.data.ChatFolderItem
import app.materialgram.feature.chat.data.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import app.materialgram.feature.chat.data.FileState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailsState(
    val account: AccountInfo? = null,
    /** null — ещё не загружено. */
    val sessions: List<SessionItem>? = null,
    /** Записи чёрного списка, для которых идёт запрос на разблокировку. */
    val unblocking: Set<BlockedItem> = emptySet(),
    val privacy: Map<PrivacyKey, PrivacyLevel> = emptyMap(),
    val privacyDetail: Map<PrivacyKey, PrivacyDetail> = emptyMap(),
    val privacyErrors: Set<PrivacyKey> = emptySet(),
    val security: SecurityInfo = SecurityInfo(),
    /** null — ещё не загружено. */
    val blocked: List<BlockedItem>? = null,
    val websites: List<WebsiteItem>? = null,
    /** null — ещё не загружено. */
    val passkeys: List<PasskeyItem>? = null,
    /** Идёт создание ключа доступа или удаление ключа с этим id. */
    val passkeyBusy: Boolean = false,
    val removingPasskey: String? = null,
    /** Код для смены почты отправлен, ждём ввод. */
    val emailCodeSent: Boolean = false,
    val storage: StorageInfo? = null,
    /** Размер кэша по категориям; null — ещё считается. */
    val cacheSizes: Map<CacheCategory, Long>? = null,
    /** Каналы, которые можно выбрать личным; null — ещё не загружено. */
    val personalChats: List<PersonalChatOption>? = null,
    /** Код для смены номера отправлен, ждём ввод. */
    val phoneCodeSent: Boolean = false,
    /** Есть ли у профиля аватарка (для кнопки «Удалить фото профиля»). */
    val hasAvatar: Boolean = false,
    /** Настройки автосохранения медиа (TDLib); null — ещё не загружено. */
    val autosave: app.materialgram.feature.chat.data.AutosaveUi? = null,
    val error: String? = null,
    /** Короткое сообщение об успехе (показывается тостом и сбрасывается). */
    val notice: String? = null,
)

/** Состояние подэкранов настроек, которым нужен TDLib: аккаунт, устройства, конфиденциальность, память. */
class SettingsDetailsViewModel(
    private val account: AccountRepository,
    private val chats: ChatRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailsState())
    val state: StateFlow<DetailsState> = _state.asStateFlow()

    val folders: StateFlow<List<ChatFolderItem>> = chats.folders

    private fun launchCatching(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    /**
     * Меняет профиль локально после успешного ответа TDLib и обновляет кэш аккаунтов.
     * Так экран не делает по 6+ запросов getMe/getUserFullInfo после каждого переключателя.
     */
    private fun mutateAccount(transform: (AccountInfo) -> AccountInfo) {
        val current = _state.value
        val info = current.account ?: return
        val next = transform(info)
        _state.value = current.copy(account = next)
        account.updateAccountCache(next)
    }

    private fun sizeText(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.1f GB".format(bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> "%.1f MB".format(bytes / (1L shl 20).toDouble())
        else -> "%d KB".format(bytes / 1024)
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    fun loadAvatarState() = launchCatching {
        val history = chats.ownAvatarHistory()
        _state.update { it.copy(hasAvatar = history.isNotEmpty()) }
    }

    /** Удаляет текущую аватарку; предыдущая (если есть) становится текущей. */
    fun deleteAvatar() = launchCatching {
        chats.deleteCurrentProfilePhoto()
        val history = chats.ownAvatarHistory()
        _state.update { it.copy(hasAvatar = history.isNotEmpty()) }
    }

    fun loadAccount() = launchCatching {
        val info = account.loadAccount()
        _state.update { it.copy(account = info) }
    }

    fun saveName(firstName: String, lastName: String) = launchCatching {
        val first = firstName.trim()
        val last = lastName.trim()
        account.setName(first, last)
        mutateAccount { it.copy(firstName = first, lastName = last) }
    }

    fun saveUsername(username: String) = launchCatching {
        val name = username.trim().removePrefix("@")
        account.setUsername(name)
        mutateAccount { info ->
            val active = if (name.isEmpty()) {
                info.activeUsernames.filterNot { it.equals(info.editableUsername, ignoreCase = true) }
            } else {
                (listOf(name) + info.activeUsernames.filterNot { it.equals(name, ignoreCase = true) }).distinct()
            }
            info.copy(
                username = active.firstOrNull(),
                activeUsernames = active,
                editableUsername = name.ifEmpty { null },
            )
        }
    }

    fun toggleUsernameActive(username: String, active: Boolean) = launchCatching {
        account.toggleUsernameActive(username, active)
        mutateAccount { info ->
            val activeNames = if (active) {
                (info.activeUsernames + username).distinct()
            } else {
                info.activeUsernames.filterNot { it == username }
            }
            val disabled = if (active) {
                info.disabledUsernames.filterNot { it == username }
            } else {
                (info.disabledUsernames + username).distinct()
            }
            info.copy(
                username = activeNames.firstOrNull(),
                activeUsernames = activeNames,
                disabledUsernames = disabled,
            )
        }
    }

    fun moveUsernameUp(username: String) = launchCatching {
        val cur = _state.value.account?.activeUsernames.orEmpty()
        val idx = cur.indexOf(username)
        if (idx > 0) {
            val mutable = cur.toMutableList()
            mutable.removeAt(idx)
            mutable.add(idx - 1, username)
            account.reorderActiveUsernames(mutable)
            mutateAccount { it.copy(username = mutable.firstOrNull(), activeUsernames = mutable) }
        }
    }

    fun saveBio(bio: String) = launchCatching {
        val current = _state.value.account?.bio.orEmpty()
        // Текущий хвост (метка и баннер MaterialGram) берём из уже загруженного профиля.
        val tail = MaterialGramBadge.tail(current)
        val value = bio.trim() + tail
        account.setBio(value)
        mutateAccount { it.copy(bio = value) }
    }

    fun saveBirthdate(value: BirthdateInfo?) = launchCatching {
        account.setBirthdate(value)
        mutateAccount { it.copy(birthdate = value) }
    }

    fun requestPhoneChange(phone: String) = launchCatching {
        account.requestPhoneChange(phone)
        _state.update { it.copy(phoneCodeSent = true) }
    }

    fun confirmPhoneChange(code: String) = launchCatching {
        account.confirmPhoneChange(code)
        _state.update { it.copy(phoneCodeSent = false, account = account.loadAccount()) }
    }

    fun cancelPhoneChange() = _state.update { it.copy(phoneCodeSent = false) }

    fun loadPersonalChats() = launchCatching {
        val list = account.loadPersonalChats()
        _state.update { it.copy(personalChats = list) }
    }

    fun clearPersonalChats() = _state.update { it.copy(personalChats = null) }

    fun setPersonalChat(chatId: Long) = launchCatching {
        account.setPersonalChat(chatId)
        val title = if (chatId == 0L) null else runCatching { chats.getChatTitle(chatId) }.getOrNull()
        mutateAccount { it.copy(personalChatId = chatId, personalChatTitle = title) }
    }

    /** После выхода TDLib закрыт и пересоздать клиент нельзя — [onDone] перезапускает приложение. */
    fun logOut(onDone: () -> Unit) = launchCatching {
        check(account.logOut()) {
            "TDLib не подтвердил выход из аккаунта. Проверьте соединение и попробуйте ещё раз"
        }
        onDone()
    }

    /** Удаляет аккаунт на сервере; после подтверждённого закрытия зовёт [onDone] (перезапуск/выход). */
    fun deleteAccount(password: String, reason: String, onDone: () -> Unit) = launchCatching {
        check(account.deleteAccount(password, reason)) {
            "TDLib не подтвердил удаление аккаунта. Проверьте пароль и соединение и попробуйте ещё раз"
        }
        onDone()
    }

    fun loadSessions() = launchCatching {
        val list = account.loadSessions()
        _state.update { it.copy(sessions = list) }
    }

    fun linkDevice(link: String) = launchCatching {
        account.confirmQrLogin(link)
        _state.update { it.copy(sessions = account.loadSessions()) }
    }

    fun terminateSession(id: Long) = launchCatching {
        account.terminateSession(id)
        _state.update { it.copy(sessions = account.loadSessions()) }
    }

    fun terminateOtherSessions() = launchCatching {
        account.terminateOtherSessions()
        _state.update { it.copy(sessions = account.loadSessions()) }
    }

    fun loadPrivacy(keys: List<PrivacyKey> = PrivacyKey.entries) {
        keys.forEach { key ->
            viewModelScope.launch {
                try {
                    val detail = account.loadPrivacy(key)
                    _state.update {
                        it.copy(
                            privacy = it.privacy + (key to detail.level),
                            privacyDetail = it.privacyDetail + (key to detail),
                            privacyErrors = it.privacyErrors - key,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    _state.update { it.copy(privacyErrors = it.privacyErrors + key) }
                }
            }
        }
    }

    fun setPrivacy(key: PrivacyKey, level: PrivacyLevel) = launchCatching {
        account.setPrivacy(key, level)
        val detail = account.loadPrivacy(key)
        _state.update {
            it.copy(
                privacy = it.privacy + (key to detail.level),
                privacyDetail = it.privacyDetail + (key to detail),
            )
        }
    }

    fun loadPrivacyExceptions(key: PrivacyKey, onResult: (app.materialgram.feature.account.data.PrivacyExceptions) -> Unit) =
        launchCatching { onResult(account.loadPrivacyExceptions(key)) }

    fun setPrivacyExceptions(key: PrivacyKey, exceptions: app.materialgram.feature.account.data.PrivacyExceptions) = launchCatching {
        account.setPrivacyExceptions(key, exceptions)
        val detail = account.loadPrivacy(key)
        _state.update { it.copy(privacyDetail = it.privacyDetail + (key to detail)) }
    }

    fun loadContacts(onResult: (List<app.materialgram.feature.chat.data.ContactItem>) -> Unit) = launchCatching {
        onResult(chats.loadContacts())
    }

    val chatList = chats.chats

    fun loadSecurity() = launchCatching {
        val info = account.loadSecurity()
        _state.update { it.copy(security = info) }
    }

    fun setCloudPassword(old: String, new: String, hint: String) = launchCatching {
        account.setCloudPassword(old, new, hint)
        _state.update { it.copy(security = account.loadSecurity()) }
    }

    fun setAutoDelete(seconds: Int) = launchCatching {
        account.setAutoDelete(seconds)
        _state.update { it.copy(security = it.security.copy(autoDeleteSeconds = seconds)) }
    }

    fun setAccountTtl(days: Int) = launchCatching {
        account.setAccountTtl(days)
        _state.update { it.copy(security = it.security.copy(ttlDays = days)) }
    }

    fun requestLoginEmail(email: String) = launchCatching {
        account.requestLoginEmail(email)
        _state.update { it.copy(emailCodeSent = true) }
    }

    fun confirmLoginEmail(code: String) = launchCatching {
        account.confirmLoginEmail(code)
        _state.update { it.copy(emailCodeSent = false, security = account.loadSecurity()) }
    }

    fun cancelLoginEmail() = _state.update { it.copy(emailCodeSent = false) }

    fun setTopChats(enabled: Boolean) = launchCatching {
        _state.update { it.copy(security = it.security.copy(topChats = enabled)) }
        account.setTopChats(enabled)
    }

    fun clearPaymentData(onDone: () -> Unit) = launchCatching {
        account.clearPaymentData()
        onDone()
    }

    fun clearImportedContacts(onDone: () -> Unit) = launchCatching {
        account.clearImportedContacts()
        onDone()
    }

    fun clearAllDrafts(onDone: () -> Unit) = launchCatching {
        chats.clearAllDrafts()
        _state.update { it.copy(notice = app.materialgram.core.i18n.tr("Все черновики удалены")) }
        onDone()
    }

    suspend fun loadFolder(folderId: Int) = chats.loadFolderConfig(folderId)

    fun saveFolder(config: app.materialgram.feature.chat.data.FolderConfig, onDone: () -> Unit) = launchCatching {
        chats.saveFolderConfig(config)
        onDone()
    }

    fun deleteFolder(folderId: Int, onDone: () -> Unit) = launchCatching {
        chats.deleteFolder(folderId)
        onDone()
    }

    fun loadBlocked() = launchCatching {
        val list = account.loadBlocked()
        _state.update { it.copy(blocked = list) }
    }

    fun unblock(item: BlockedItem) {
        if (item in _state.value.unblocking) return
        _state.update { it.copy(unblocking = it.unblocking + item) }
        viewModelScope.launch {
            try {
                account.unblock(item)
                // Убираем строку сразу, не дожидаясь перезагрузки всего списка.
                _state.update { s ->
                    val list = s.blocked?.filterNot { it.userId == item.userId && it.chatId == item.chatId }
                    s.copy(blocked = list, security = s.security.copy(blocked = list?.size ?: s.security.blocked))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            } finally {
                _state.update { it.copy(unblocking = it.unblocking - item) }
            }
        }
    }

    fun avatarState(fileId: Int): Flow<FileState> {
        chats.download(fileId, priority = 1)
        return chats.fileState(fileId)
    }

    fun loadPasskeys() = launchCatching {
        val list = account.loadPasskeys()
        _state.update { it.copy(passkeys = list, security = it.security.copy(passkeys = list.size)) }
    }

    /**
     * Создаёт ключ доступа: [create] получает JSON параметров от Telegram и возвращает результат системного
     * Credential Manager (или бросает PasskeyFailure / PasskeyCancelled).
     */
    fun addPasskey(create: suspend (String) -> PasskeyAttestation) {
        if (_state.value.passkeyBusy) return
        _state.update { it.copy(passkeyBusy = true) }
        viewModelScope.launch {
            try {
                val options = account.passkeyParameters()
                val result = create(options)
                account.addPasskey(result.clientDataJson, result.attestationObject)
                val list = account.loadPasskeys()
                _state.update {
                    it.copy(
                        passkeys = list,
                        security = it.security.copy(passkeys = list.size),
                        notice = app.materialgram.core.i18n.tr("Ключ доступа добавлен"),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: PasskeyCancelled) {
                // Пользователь закрыл системный диалог: это не ошибка.
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            } finally {
                _state.update { it.copy(passkeyBusy = false) }
            }
        }
    }

    fun removePasskey(id: String) {
        if (_state.value.removingPasskey != null) return
        _state.update { it.copy(removingPasskey = id) }
        viewModelScope.launch {
            try {
                account.removePasskey(id)
                _state.update { s ->
                    val list = s.passkeys?.filterNot { it.id == id }
                    s.copy(passkeys = list, security = s.security.copy(passkeys = list?.size ?: s.security.passkeys))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            } finally {
                _state.update { it.copy(removingPasskey = null) }
            }
        }
    }

    fun loadWebsites() = launchCatching {
        val list = account.loadWebsites()
        _state.update { it.copy(websites = list) }
    }

    fun disconnectWebsite(id: Long) = launchCatching {
        account.disconnectWebsite(id)
        _state.update { it.copy(websites = account.loadWebsites()) }
    }

    fun disconnectAllWebsites() = launchCatching {
        account.disconnectAllWebsites()
        _state.update { it.copy(websites = emptyList()) }
    }

    fun loadStorage() = launchCatching {
        val info = account.loadStorage()
        _state.update { it.copy(storage = info) }
    }

    /** Загружает серверные настройки автосохранения медиа в галерею. */
    fun loadAutosave() = launchCatching {
        val autosave = chats.autosaveSettings()
        _state.update { it.copy(autosave = autosave) }
    }

    fun setAutosave(
        scope: app.materialgram.feature.chat.data.AutosaveScope,
        photos: Boolean,
        videos: Boolean,
        maxVideoFileSize: Long,
    ) = launchCatching {
        val autosave = chats.setAutosaveSettings(scope, photos, videos, maxVideoFileSize)
        _state.update { it.copy(autosave = autosave) }
    }

    fun clearAutosaveExceptions() = launchCatching {
        chats.clearAutosaveSettingsExceptions()
        _state.update { it.copy(autosave = chats.autosaveSettings()) }
    }

    /** Считает, сколько занимает кэш каждой категории (для диалога очистки). */
    fun loadCacheSizes() {
        sizesJob?.cancel()
        _state.update { it.copy(cacheSizes = null) }
        sizesJob = viewModelScope.launch {
            // Размеры нужны только для подписей в диалоге: при сбое ошибку не показываем, а ставим прочерки.
            val sizes = try {
                chats.cacheSizes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyMap()
            }
            _state.update { it.copy(cacheSizes = sizes) }
        }
    }

    private var sizesJob: Job? = null

    /** Очищает выбранные категории; по умолчанию — всё. */
    fun clearCache(categories: Set<CacheCategory> = CacheCategory.entries.toSet()) = launchCatching {
        // TDLib обрывает запрос («Request aborted»), если рядом идёт другой подсчёт статистики, поэтому ждём его конца.
        sizesJob?.join()
        // Через ChatRepository: заодно сбрасывает предупреждение о заполненной памяти и чистит кэш самого приложения.
        val freed = try {
            chats.clearCache(categories)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.message?.contains("aborted", ignoreCase = true) != true) throw e
            // Запрос оборвали параллельным подсчётом — повторяем один раз.
            delay(500)
            chats.clearCache(categories)
        }
        _state.update {
            it.copy(
                storage = account.loadStorage(),
                cacheSizes = null,
                notice = app.materialgram.core.i18n.tr("Кэш очищен, освобождено {0}", sizeText(freed)),
            )
        }
    }

    companion object {
        fun factory(account: AccountRepository, chats: ChatRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { SettingsDetailsViewModel(account, chats) } }
    }
}