package app.materialgram.feature.chat.ui

import app.materialgram.feature.chat.data.ChatRepository.InlineQueryButton
import app.materialgram.feature.chat.data.ChatRepository.InlineResultItem
import app.materialgram.feature.chat.data.EditRecord
import app.materialgram.feature.chat.data.MessageItem
import app.materialgram.feature.chat.data.PinnedItem
import app.materialgram.feature.chat.data.PublicForwardItem

data class ChatUiState(
    val title: String = "",
    val subtitle: String = "",
    /** «печатает…» / «Имя печатает…», пока собеседник что-то делает; иначе null. */
    val typing: String? = null,
    /** Команды бота (команда без «/», описание); пусто, если чат не с ботом. */
    val botCommands: List<Pair<String, String>> = emptyList(),
    val botMenu: app.materialgram.feature.chat.data.BotMenu? = null,
    val isOnline: Boolean = false,
    /** Порядок: новые сообщения в начале списка (для LazyColumn с reverseLayout). */
    val messages: List<MessageItem> = emptyList(),
    val loading: Boolean = true,
    val loadingOlder: Boolean = false,
    /** Ошибка действия: показывается диалогом с подробностями и повтором. */
    val error: String? = null,
    /** Короткое подтверждение успешного действия; показывается snackbar и сразу сбрасывается. */
    val notice: String? = null,
    val canSendMessages: Boolean = true,
    val isChannel: Boolean = false,
    val isGroup: Boolean = false,
    val isBot: Boolean = false,
    val isSecret: Boolean = false,
    val avatarFileId: Int? = null,
    /** Можно подписаться на канал / вступить в группу. */
    val canJoin: Boolean = false,
    /** Можно удалять историю/сообщения для обоих собеседников. */
    val canDeleteForAll: Boolean = false,
    /** Цена одного вашего сообщения в звёздах; 0 — бесплатно. */
    val paidMessageStars: Long = 0L,
    /** Непрочитанные упоминания в этом чате. */
    val unreadMentions: Int = 0,
    /** Непрочитанные реакции на сообщения пользователя. */
    val unreadReactions: Int = 0,
    /** Непрочитанные голоса в опросах пользователя. */
    val unreadPollVotes: Int = 0,
    val joining: Boolean = false,
    /** Сообщения, удалённые в Telegram, но сохранённые режимом шпиона. */
    val deletedIds: Set<Long> = emptySet(),
    /** Сообщения, которые прямо сейчас «растворяются» перед удалением (анимация). */
    val vanishingIds: Set<Long> = emptySet(),
    /** История правок: id сообщения -> прежние версии текста (от старых к новым). */
    val edits: Map<Long, List<EditRecord>> = emptyMap(),
    /** Когда собеседник прочитал исходящее сообщение (unix, сек). */
    val readAt: Map<Long, Int> = emptyMap(),
    /** Пользователи из чёрного списка — нужны фильтру «скрывать от ЧС». */
    val blockedUserIds: Set<Long> = emptySet(),
    /** Закреплённые сообщения, от новых к старым. */
    val pinned: List<PinnedItem> = emptyList(),
    /** Премиум эмодзи-статус собеседника или канала (0 — нет). */
    val emojiStatusId: Long = 0L,
    /** Быстрая реакция по двойному тапу. */
    val quickReaction: String = "❤️",
    /** Переводы сообщений по messageId. */
    val translations: Map<Long, String> = emptyMap(),
    /** Сообщения, для которых перевод сейчас выполняется. */
    val translatingIds: Set<Long> = emptySet(),
)

/** Состояние листа «Публикации»: куда разошёлся пост канала. */
data class PublicForwardsUiState(
    val messageId: Long = 0L,
    val loading: Boolean = true,
    val total: Int = 0,
    val items: List<PublicForwardItem> = emptyList(),
    val nextOffset: String = "",
    val loadingMore: Boolean = false,
    val error: String? = null,
)

/** Состояние inline-запроса боту: карусель результатов над композером. */
data class InlineQueryUiState(
    val username: String = "",
    val query: String = "",
    val botUserId: Long? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val sending: Boolean = false,
    val queryId: Long = 0L,
    val items: List<InlineResultItem> = emptyList(),
    val nextOffset: String = "",
    val button: InlineQueryButton? = null,
    val error: String? = null,
)

/** Состояние поиска внутри чата. */
data class ChatSearchState(
    val query: String = "",
    /** Найденные сообщения: от новых к старым. */
    val ids: List<Long> = emptyList(),
    val total: Int = 0,
    /** Позиция текущего результата в [ids]; -1, если результата нет. */
    val index: Int = -1,
    val loading: Boolean = false,
    val notFound: Boolean = false,
    val nextFrom: Long = 0L,
)
