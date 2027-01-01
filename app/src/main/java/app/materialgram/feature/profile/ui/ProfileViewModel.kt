package app.materialgram.feature.profile.ui

import app.materialgram.core.logging.AppLog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import app.materialgram.feature.chat.data.ChatBrief
import app.materialgram.feature.chat.data.ChatReactionsConfig
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.GiftCatalogItem
import app.materialgram.feature.chat.data.GroupPerms
import app.materialgram.feature.chat.data.ImportMusicResult
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MessageItem
import app.materialgram.feature.chat.data.ProfileDetails
import app.materialgram.feature.chat.data.ProfileKind
import app.materialgram.feature.chat.data.SimilarChatItem
import app.materialgram.feature.chat.data.StickerSetFull
import app.materialgram.feature.chat.data.UserDossier
import app.materialgram.feature.chat.data.UsernameCheck
import app.materialgram.feature.gift.data.CollectibleDetails
import app.materialgram.feature.gift.data.GiftCollectionUi
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.data.ProfileGiftUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loading: Boolean = true,
    val details: ProfileDetails? = null,
    /** Последние сообщения чата, из них собираются вкладки «Медиа», «Файлы», «Ссылки». */
    val shared: List<MessageItem> = emptyList(),
    /** Треки из профиля пользователя (без аудио из переписки). */
    val profileMusic: List<MediaItem> = emptyList(),
    /** Музыка профиля ещё грузится: на вкладке «Музыка» показываем спиннер, а не «пусто». */
    val musicLoading: Boolean = true,
    val gifts: List<ProfileGiftUi> = emptyList(),
    val giftCollections: List<GiftCollectionUi> = emptyList(),
    val selectedGiftCollectionId: Int = 0,
    val sortGiftsByPrice: Boolean = false,
    val onlyNftGifts: Boolean = false,
    val giftsLoading: Boolean = true,
    val giftsError: String? = null,
    val availableGifts: List<GiftCatalogItem> = emptyList(),
    val catalogLoading: Boolean = false,
    val catalogError: String? = null,
    val importingMusic: Boolean = false,
    val sendingGift: Boolean = false,
    val sharedLoading: Boolean = true,
    val deleted: List<MessageItem> = emptyList(),
    /** Все аватарки профиля (от новых к старым) для просмотра и скачивания. */
    val avatars: List<MediaItem> = emptyList(),
    val emojiSets: List<StickerSetFull> = emptyList(),
    val isBlocked: Boolean = false,
    val error: String? = null,
    val left: Boolean = false,
    /** Похожие каналы/группы; null — ещё не загружены. */
    val similar: List<SimilarChatItem>? = null,
    /** Публичные каналы и группы пользователя; null — ещё не загружены. */
    val publicChats: List<ChatBrief>? = null,
    val publicChatsLoading: Boolean = false,
    /** Автосохранение медиа для этого чата; null — ещё не загружено. */
    val chatAutosave: app.materialgram.feature.chat.data.ScopeAutosaveUi? = null,
)

class ProfileViewModel(
    val chatRepository: ChatRepository,
    val giftRepository: GiftRepository,
    val chatId: Long,
) : ViewModel() {

    private val repository get() = chatRepository

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            reloadBlocking()
            launch {
                val items = runCatching { repository.deletedMessages(chatId) }.getOrDefault(emptyList())
                _state.update { it.copy(deleted = items) }
            }
            launch {
                val avatars = runCatching { repository.avatarHistory(chatId) }.getOrDefault(emptyList())
                _state.update { it.copy(avatars = avatars) }
            }
            launch {
                val music = repository.profileAudios(chatId)
                _state.update { it.copy(profileMusic = music, musicLoading = false) }
            }
            launch {
                loadGifts()
            }
            launch {
                val items = runCatching { repository.sharedMessages(chatId, limit = 100) }.getOrDefault(emptyList())
                _state.update { it.copy(shared = items, sharedLoading = false) }
            }
        }
    }

    fun reloadProfileMusic() {
        viewModelScope.launch {
            _state.update { it.copy(musicLoading = true) }
            val music = repository.profileAudios(chatId)
            _state.update { it.copy(profileMusic = music, musicLoading = false) }
        }
    }

    suspend fun importMusicFromLink(link: String): ImportMusicResult {
        _state.update { it.copy(importingMusic = true) }
        return try {
            val res = repository.importProfileMusicFromLink(link)
            val music = repository.profileAudios(chatId)
            _state.update { it.copy(profileMusic = music, importingMusic = false) }
            res
        } catch (e: Exception) {
            _state.update { it.copy(importingMusic = false) }
            throw e
        }
    }

    fun addTrackToProfile(media: MediaItem, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                repository.addAudioToProfile(media)
                val music = repository.profileAudios(chatId)
                _state.update { it.copy(profileMusic = music) }
                onDone(true, null)
            } catch (e: Exception) {
                onDone(false, e.message)
            }
        }
    }

    fun removeTrackFromProfile(fileId: Int, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                repository.removeAudioFromProfile(fileId)
                _state.update { s -> s.copy(profileMusic = s.profileMusic.filterNot { it.fileId == fileId }) }
                onDone(true, null)
            } catch (e: Exception) {
                onDone(false, e.message)
            }
        }
    }

    private var giftsJob: Job? = null
    private var collectionsJob: Job? = null

    /**
     * Загружает подарки выбранной коллекции постранично. Предыдущая загрузка отменяется:
     * иначе быстрое переключение папок давало гонку, и в сетке оставались подарки не той папки.
     */
    fun loadGifts() {
        val s = _state.value
        val collection = s.selectedGiftCollectionId
        giftsJob?.cancel()
        giftsJob = viewModelScope.launch {
            _state.update { it.copy(giftsLoading = true, giftsError = null, gifts = emptyList()) }
            try {
                giftRepository.profileGiftsFlow(chatId, collection, s.sortGiftsByPrice).collect { page ->
                    _state.update { it.copy(gifts = page, giftsLoading = false) }
                }
                _state.update { it.copy(giftsLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(giftsLoading = false, giftsError = e.toUserError(tr("Не удалось загрузить подарки")).message) }
            }
        }
        loadGiftCollections()
    }

    /** Папки подарков грузятся отдельно от самих подарков: ошибка одной части не прячет другую. */
    private fun loadGiftCollections() {
        collectionsJob?.cancel()
        collectionsJob = viewModelScope.launch {
            try {
                val cols = giftRepository.collections(chatId)
                var resetToAll = false
                _state.update { cur ->
                    val keptId = cur.selectedGiftCollectionId.takeIf { id -> id == 0 || cols.any { it.id == id } }
                    resetToAll = keptId == null && cur.selectedGiftCollectionId != 0
                    cur.copy(
                        giftCollections = cols,
                        selectedGiftCollectionId = keptId ?: 0,
                    )
                }
                // Выбранная коллекция исчезла с сервера: без перезагрузки в сетке
                // остались бы её подарки под подсвеченным фильтром «Все».
                if (resetToAll) loadGifts()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w("ProfileViewModel", "gift collections failed", e)
            }
        }
    }

    fun selectGiftCollection(collectionId: Int) {
        _state.update { it.copy(selectedGiftCollectionId = collectionId) }
        loadGifts()
    }

    fun toggleGiftSortByPrice() {
        _state.update { it.copy(sortGiftsByPrice = !it.sortGiftsByPrice) }
        loadGifts()
    }

    /** Фильтр по NFT применяется к уже загруженному списку: заново дёргать TDLib не нужно. */
    fun toggleOnlyNftGifts() {
        _state.update { it.copy(onlyNftGifts = !it.onlyNftGifts) }
    }

    /** Все подарки профиля без фильтра коллекций — для диалогов управления коллекциями. */
    suspend fun loadAllGiftsForCollections(): List<app.materialgram.feature.gift.data.ProfileGiftUi> =
        giftRepository.profileGifts(chatId, 0, _state.value.sortGiftsByPrice)

    /** Подарки коллекции в серверном порядке коллекции — для диалога переупорядочивания. */
    suspend fun loadCollectionGiftsInOrder(collectionId: Int): List<app.materialgram.feature.gift.data.ProfileGiftUi> =
        giftRepository.profileGifts(chatId, collectionId, false)

    private fun giftCollectionAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess {
                    loadGifts()
                    loadGiftCollections()
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.update {
                        it.copy(error = e.toUserError(tr("Не удалось выполнить действие с коллекцией")).message)
                    }
                }
        }
    }

    fun createGiftCollection(name: String) =
        giftCollectionAction { giftRepository.createCollection(chatId, name) }

    fun renameGiftCollection(collectionId: Int, name: String) =
        giftCollectionAction { giftRepository.renameCollection(chatId, collectionId, name) }

    fun deleteGiftCollection(collectionId: Int) {
        if (_state.value.selectedGiftCollectionId == collectionId) {
            _state.update { it.copy(selectedGiftCollectionId = 0) }
        }
        giftCollectionAction { giftRepository.deleteCollection(chatId, collectionId) }
    }

    fun addGiftsToCollection(collectionId: Int, receivedGiftIds: List<String>) =
        giftCollectionAction { giftRepository.addGiftsToCollection(chatId, collectionId, receivedGiftIds) }

    fun removeGiftsFromCollection(collectionId: Int, receivedGiftIds: List<String>) =
        giftCollectionAction { giftRepository.removeGiftsFromCollection(chatId, collectionId, receivedGiftIds) }

    fun reorderGiftsInCollection(collectionId: Int, orderedReceivedGiftIds: List<String>) =
        giftCollectionAction { giftRepository.reorderCollectionGifts(chatId, collectionId, orderedReceivedGiftIds) }

    fun reorderGiftCollections(orderedCollectionIds: List<Int>) =
        giftCollectionAction { giftRepository.reorderCollections(chatId, orderedCollectionIds) }

    /** Сохраняет автосохранение для этого чата (исключение поверх облачных настроек). */
    fun setChatAutosave(photos: Boolean, videos: Boolean, maxVideoFileSize: Long) {
        viewModelScope.launch {
            runCatching { repository.setChatAutosaveSettings(chatId, photos, videos, maxVideoFileSize) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            chatAutosave = app.materialgram.feature.chat.data.ScopeAutosaveUi(
                                photos,
                                videos,
                                maxVideoFileSize,
                            ),
                        )
                    }
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.update {
                        it.copy(error = e.toUserError(tr("Не удалось сохранить настройки автосохранения")).message)
                    }
                }
        }
    }

    suspend fun loadCollectibleUsername(username: String): CollectibleDetails =
        giftRepository.collectibleUsernameInfo(username)

    suspend fun loadCollectiblePhone(phone: String): CollectibleDetails =
        giftRepository.collectiblePhoneInfo(phone)

    fun loadAvailableGifts() {
        if (_state.value.catalogLoading) return
        viewModelScope.launch {
            _state.update { it.copy(catalogLoading = true, catalogError = null) }
            try {
                val catalog = repository.availableGifts()
                _state.update { it.copy(availableGifts = catalog, catalogLoading = false, catalogError = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        catalogLoading = false,
                        catalogError = e.toUserError(tr("Не удалось загрузить доступные подарки")).message,
                    )
                }
            }
        }
    }

    suspend fun sendGift(giftId: Long, text: String, isPrivate: Boolean, payForUpgrade: Boolean) {
        val catalogItem = _state.value.availableGifts.firstOrNull { it.id == giftId }
        if (catalogItem?.remainingCount == 0) {
            error(tr("Подарок распродан"))
        }
        _state.update { it.copy(sendingGift = true) }
        try {
            repository.sendGift(chatId, giftId, text, isPrivate, payForUpgrade)
            val s = _state.value
            val gifts = runCatching {
                giftRepository.profileGifts(chatId, s.selectedGiftCollectionId, s.sortGiftsByPrice)
            }.getOrNull()
            _state.update { cur ->
                cur.copy(
                    sendingGift = false,
                    gifts = gifts ?: cur.gifts,
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(sendingGift = false) }
            throw e
        }
    }

    fun reload() {
        viewModelScope.launch { reloadBlocking() }
    }

    private suspend fun reloadBlocking() {
        try {
            coroutineScope {
                val detailsDef = async { repository.loadProfileDetails(chatId) }
                val blockedDef = async { runCatching { repository.blockedUserIds() }.getOrDefault(emptySet()) }
                val details = detailsDef.await()
                val blockedIds = blockedDef.await()
                val isBlocked = details.kind == ProfileKind.USER && !details.isSelf && details.id in blockedIds
                _state.update { it.copy(loading = false, details = details, isBlocked = isBlocked) }
                launch {
                    runCatching { repository.chatAutosaveSettings(chatId) }
                        .onSuccess { autosave -> _state.update { it.copy(chatAutosave = autosave) } }
                        .onFailure { e -> AppLog.w("ProfileViewModel", "chat autosave load failed", e) }
                }
                if (details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL) {
                    launch {
                        val similar = runCatching { repository.similarChats(chatId) }.getOrDefault(emptyList())
                        _state.update { it.copy(similar = similar) }
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.w("ProfileVM", "reload failed", e)
            _state.update { it.copy(loading = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
        }
    }

    suspend fun checkUsername(username: String): UsernameCheck =
        runCatching { repository.checkChatUsernameFor(chatId, username) }.getOrDefault(UsernameCheck.Unavailable)

    /** Ссылка на собственный профиль для отправки; null — получить не удалось. */
    suspend fun ownUserLink(): String? = runCatching { repository.ownUserLink() }.getOrNull()

    /** Сохраняет правки; возвращает предупреждения или бросает исключение. */
    suspend fun saveEdit(
        title: String?,
        description: String?,
        username: String?,
        photoPath: String?,
        removePhoto: Boolean,
    ): List<String> {
        val warnings = repository.editChat(chatId, title, description, username, photoPath, removePhoto)
        reload()
        return warnings
    }

    suspend fun loadPerms(): GroupPerms? = runCatching { repository.loadGroupPerms(chatId) }.getOrNull()

    suspend fun savePerms(perms: GroupPerms) = repository.saveGroupPerms(chatId, perms)

    suspend fun loadChatReactions(): ChatReactionsConfig? =
        runCatching { repository.loadChatReactions(chatId) }.getOrNull()

    suspend fun saveChatReactions(config: ChatReactionsConfig) = repository.saveChatReactions(chatId, config)

    suspend fun availableChatReactionEmojis(): List<String> = repository.availableChatReactionEmojis(chatId)

    suspend fun revokeLink(): String = repository.revokeInviteLink(chatId).also { reload() }

    fun deleteChat() {
        viewModelScope.launch {
            try {
                repository.deleteChatForAll(chatId)
                _state.update { it.copy(left = true) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    private val _dossier = MutableStateFlow<UserDossier?>(null)
    val dossier: StateFlow<UserDossier?> = _dossier.asStateFlow()
    private val _dossierLoading = MutableStateFlow(false)
    val dossierLoading: StateFlow<Boolean> = _dossierLoading.asStateFlow()

    fun loadDossier() {
        if (_dossierLoading.value) return
        _dossierLoading.value = true
        viewModelScope.launch {
            try {
                _dossier.value = repository.loadDossier(chatId)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            } finally {
                _dossierLoading.value = false
            }
        }
    }

    fun toggleMute() {
        val current = _state.value.details ?: return
        val target = !current.muted
        _state.update { it.copy(details = current.copy(muted = target)) }
        viewModelScope.launch {
            try {
                repository.setMuted(chatId, target)
            } catch (e: Exception) {
                _state.update { it.copy(details = current, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun leave() {
        viewModelScope.launch {
            try {
                repository.leaveChat(chatId)
                _state.update { it.copy(left = true) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    suspend fun customEmoji(id: Long) = repository.customEmoji(id)

    fun loadEmojiSets() {
        viewModelScope.launch {
            val sets = runCatching { repository.loadCustomEmojiSets() }.getOrDefault(emptyList())
            _state.update { it.copy(emojiSets = sets) }
        }
    }

    /** Добавляет пользователя в контакты и обновляет профиль. */
    fun addContact() {
        val userId = _state.value.details?.id ?: return
        viewModelScope.launch {
            try {
                repository.addContact(userId)
                reload()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    /** Меняет акцентный цвет профиля (цвет имени и фона). */
    fun setProfileAccentColor(colorId: Int) {
        viewModelScope.launch {
            try {
                repository.setProfileAccentColor(colorId)
                reload()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    /** Меняет акцентный цвет имени и фона во всех чатах. */
    fun setAccentColor(colorId: Int) {
        viewModelScope.launch {
            try {
                repository.setAccentColor(colorId)
                reload()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    /** Загружает публичные каналы и группы, которыми владеет пользователь. */
    fun loadPublicChats() {
        if (_state.value.publicChatsLoading) return
        _state.update { it.copy(publicChatsLoading = true) }
        viewModelScope.launch {
            try {
                val chats = repository.createdPublicChats()
                _state.update { it.copy(publicChats = chats, publicChatsLoading = false) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(publicChats = emptyList(), publicChatsLoading = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun setOwnEmojiStatus(customEmojiId: Long?) {
        viewModelScope.launch {
            try {
                repository.setOwnEmojiStatus(customEmojiId)
                reload()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun startSecretChat(onOpened: (Long) -> Unit) {
        val userId = _state.value.details?.id ?: return
        viewModelScope.launch {
            try {
                val id = repository.startSecretChat(userId)
                onOpened(id)
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun setBlocked(blocked: Boolean) {
        val userId = _state.value.details?.id ?: return
        viewModelScope.launch {
            try {
                repository.setUserBlocked(userId, blocked)
                _state.update { it.copy(isBlocked = blocked) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun setAutoDelete(seconds: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.setChatAutoDelete(chatId, seconds)
                onDone()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    companion object {
        fun factory(repository: ChatRepository, giftRepository: GiftRepository, chatId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(repository, giftRepository, chatId) }
        }
    }
}