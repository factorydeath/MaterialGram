package app.materialgram.feature.chat.comments.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.materialgram.feature.chat.comments.data.CommentsRepository
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.MessageThreadInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SenderInfo(val name: String, val avatarPath: String?)

data class CommentsState(
    val loading: Boolean = true,
    val comments: List<Message> = emptyList(),
    /** Всего комментариев по данным ветки, а не только загруженная страница. */
    val totalCount: Int = 0,
    val loadingMore: Boolean = false,
    val canLoadMore: Boolean = true,
    val error: Boolean = false,
    val senders: Map<String, SenderInfo> = emptyMap(),
)

fun senderKey(m: Message): String = when (val s = m.senderId) {
    is MessageSenderUser -> "u${s.userId}"
    is MessageSenderChat -> "c${s.chatId}"
}

class CommentsViewModel(
    private val repo: CommentsRepository,
    private val channelChatId: Long,
    private val postId: Long,
    /** Имя и аватарка автора комментария. */
    private val resolve: suspend (Message) -> SenderInfo,
) : ViewModel() {

    private val _state = MutableStateFlow(CommentsState())
    val state: StateFlow<CommentsState> = _state.asStateFlow()
    private var info: MessageThreadInfo? = null

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = false) }
            val i = repo.openThread(channelChatId, postId)
            if (i == null) {
                _state.update { it.copy(loading = false, error = true) }
                return@launch
            }
            info = i
            loadFirstPage(i)
        }
    }

    /** Подгружает более старые комментарии и сохраняет уже загруженные. */
    fun loadMore() {
        val i = info ?: return
        val current = _state.value
        if (current.loading || current.loadingMore || !current.canLoadMore) return
        val oldest = current.comments.firstOrNull()?.id ?: return
        viewModelScope.launch {
            if (!_state.compareAndSet(current, current.copy(loadingMore = true))) return@launch
            val page = runCatching { repo.loadComments(i, fromMessageId = oldest, limit = PAGE_SIZE) }
                .getOrDefault(emptyList())
            val known = _state.value.senders.toMutableMap()
            val fresh = page.asReversed().filter { m -> _state.value.comments.none { it.id == m.id } }
            fresh.map(::senderKey).distinct().forEach { key ->
                if (key !in known) known[key] = runCatching { resolve(fresh.first { senderKey(it) == key }) }
                    .getOrDefault(SenderInfo("", null))
            }
            _state.update {
                it.copy(
                    comments = fresh + it.comments,
                    senders = known,
                    loadingMore = false,
                    canLoadMore = page.size >= PAGE_SIZE,
                    totalCount = maxOf(it.totalCount, i.replyInfo?.replyCount ?: 0),
                )
            }
        }
    }

    fun send(text: String) {
        val i = info ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            val sent = repo.sendComment(i, text.trim()) ?: return@launch
            // Не перезагружаем первую страницу: иначе только что отправленный комментарий
            // может исчезнуть, если в ветке уже больше PAGE_SIZE сообщений.
            val sender = runCatching { resolve(sent) }.getOrDefault(SenderInfo("", null))
            _state.update { s ->
                if (s.comments.any { it.id == sent.id }) s
                else s.copy(
                    comments = s.comments + sent,
                    senders = s.senders + (senderKey(sent) to sender),
                    totalCount = maxOf(s.totalCount + 1, i.replyInfo?.replyCount ?: 0),
                    error = false,
                )
            }
        }
    }

    private suspend fun loadFirstPage(i: MessageThreadInfo) {
        val list = repo.loadComments(i).reversed()
        val known = _state.value.senders.toMutableMap()
        list.distinctBy(::senderKey).forEach { m ->
            val key = senderKey(m)
            if (key !in known) known[key] = runCatching { resolve(m) }.getOrDefault(SenderInfo("", null))
        }
        _state.value = CommentsState(
            loading = false,
            comments = list,
            totalCount = maxOf(i.replyInfo?.replyCount ?: 0, list.size),
            canLoadMore = list.size >= PAGE_SIZE,
            senders = known,
        )
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
