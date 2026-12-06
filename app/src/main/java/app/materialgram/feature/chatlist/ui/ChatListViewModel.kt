package app.materialgram.feature.chatlist.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.core.ui.component.AvatarBitmapSide
import app.materialgram.core.ui.component.preloadBitmap
import app.materialgram.feature.chat.data.ChatFolderItem
import app.materialgram.feature.chat.data.ChatItem
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.StickerItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChatListViewModel(private val repository: ChatRepository) : ViewModel() {

    val chats: StateFlow<List<ChatItem>> = repository.chats
    val archivedChats: StateFlow<List<ChatItem>> = repository.archivedChats
    val folders: StateFlow<List<ChatFolderItem>> = repository.folders

    private val _selected = MutableStateFlow<Set<Long>>(emptySet())
    /** Выбранные долгим нажатием чаты; пусто — режим выбора выключен. */
    val selected: StateFlow<Set<Long>> = _selected.asStateFlow()

    fun toggleSelected(chatId: Long) = _selected.update { if (chatId in it) it - chatId else it + chatId }

    fun clearSelection() { _selected.value = emptySet() }

    private fun selectedChats() = chats.value.filter { it.id in _selected.value }

    private fun forSelected(action: suspend (ChatItem) -> Unit) {
        val items = selectedChats()
        clearSelection()
        viewModelScope.launch {
            items.forEach { item ->
                try {
                    action(item)
                } catch (e: Exception) {
                    _error.value = e.message
                }
            }
        }
    }

    /** Если все выбранные уже без звука — включает звук, иначе выключает. */
    fun muteSelected() {
        val mute = !selectedChats().all { it.muted }
        forSelected { repository.setMuted(it.id, mute) }
    }

    fun archiveSelected() = forSelected { repository.setChatArchived(it.id, true) }

    fun deleteSelected(revoke: Boolean = false) = forSelected { repository.removeChat(it.id, revoke = revoke) }

    /** Помечает выбранные чаты непрочитанными или прочитанными (как в оригинальном Telegram). */
    fun toggleUnreadSelected() {
        val markUnread = !selectedChats().all { it.unreadCount > 0 }
        forSelected {
            if (markUnread) repository.setMarkedAsUnread(it.id, true)
            else repository.markChatsRead(listOf(it.id))
        }
    }

    /** Если все выбранные закреплены — открепляет, иначе закрепляет (в текущей папке). */
    fun pinSelected() {
        val key = _selectedFolder.value
        val pin = !selectedChats().all { (key ?: 0) in it.pinnedLists }
        forSelected { repository.setPinned(it.id, key, pin) }
    }

    suspend fun customEmoji(id: Long): StickerItem? = repository.customEmoji(id)

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    private val preloadedAvatars = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Int, Boolean>())
    private val preloadedPaths = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())
    private val preloadedEmojis = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Long, Boolean>())

    /** Предзагрузка аватарок (файл + декодированный кэш) и премиум-эмодзи для видимых и следующих чатов. */
    fun preloadWindow(items: List<ChatItem>) {
        if (items.isEmpty()) return
        val fileIds = items.mapNotNull { it.avatarFileId }.filter { it != 0 && preloadedAvatars.add(it) }
        if (fileIds.isNotEmpty()) repository.preloadAvatars(fileIds)
        val ceIds = buildList {
            for (c in items) {
                if (c.emojiStatusId != 0L && preloadedEmojis.add(c.emojiStatusId)) add(c.emojiStatusId)
                c.lastMessageEmojis.forEach { if (it.id != 0L && preloadedEmojis.add(it.id)) add(it.id) }
            }
        }
        val paths = items.mapNotNull { it.avatarPath }.filter { preloadedPaths.add(it) }
        if (paths.isEmpty() && ceIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            for (p in paths) preloadBitmap(p, AvatarBitmapSide)
            if (ceIds.isNotEmpty()) repository.preloadCustomEmojis(ceIds)
        }
    }

    /** Прочитать все непрочитанные чаты текущей вкладки («Все» или выбранной папки). */
    fun markAllRead(hiddenIds: Set<Long> = emptySet()) {
        val key = _selectedFolder.value?.takeIf { id -> folders.value.any { it.id == id } }
        val ids = chats.value
            .filter { c ->
                c.id !in hiddenIds && c.unreadCount > 0 &&
                        if (key == null) c.archiveOrder == 0L else (c.folderOrders[key] ?: 0L) != 0L
            }
            .map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.markChatsRead(ids)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    private val _selectedFolder = MutableStateFlow<Int?>(null)
    /** id выбранной папки; null — вкладка «Все». */
    val selectedFolder: StateFlow<Int?> = _selectedFolder.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Состояние подгрузки ведётся отдельно для главного списка (ключ null) и для каждой папки.
    private val loading = HashSet<Int?>()
    private val allLoaded = HashSet<Int?>()

    init {
        loadMore()
        loadArchive()
        viewModelScope.launch {
            chats.collect { list ->
                if (list.isNotEmpty()) preloadWindow(list.take(25))
            }
        }
    }

    fun loadArchive() {
        viewModelScope.launch {
            runCatching {
                repeat(5) {
                    if (!repository.loadChats(archive = true)) return@runCatching
                }
            }
        }
    }

    fun selectFolder(id: Int?) {
        clearSelection()
        _selectedFolder.value = id
        loadMore()
    }

    fun setArchived(chatId: Long, archived: Boolean) {
        viewModelScope.launch {
            try {
                repository.setChatArchived(chatId, archived)
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /** Подгружает следующую порцию текущего списка чатов; безопасно вызывать часто. */
    fun loadMore(folder: Int? = _selectedFolder.value) {
        val key = folder?.takeIf { id -> folders.value.any { it.id == id } }
        if (key in loading || key in allLoaded) return
        loading += key
        viewModelScope.launch {
            try {
                if (!repository.loadChats(folderId = key)) allLoaded += key
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                loading -= key
            }
        }
    }

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatListViewModel(repository) }
        }
    }
}