package app.materialgram.feature.chat.data

import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.LinkSpan
import app.materialgram.core.ui.component.StyleSpan
import app.materialgram.feature.chat.location.LocationItem

data class ChatInfo(
    val title: String,
    val canSendMessages: Boolean = true,
    val isChannel: Boolean = false,
    val isGroup: Boolean = false,
    val isBot: Boolean = false,
    /** Секретный чат: скриншоты и запись экрана запрещены. */
    val isSecret: Boolean = false,
    val avatarFileId: Int? = null,
    /** Вы не состоите в канале/группе и можете подписаться (вступить). */
    val canJoin: Boolean = false,
    /** Можно удалять историю/сообщения для обоих собеседников. */
    val canDeleteForAll: Boolean = false,
    /** Сколько звёзд стоит одно ваше сообщение в этом чате; 0 — бесплатно. */
    val paidMessageStars: Long = 0L,
    /** Премиум-эмодзи статус собеседника или канала (0 — нет). */
    val emojiStatusId: Long = 0L,
    /** Непрочитанные упоминания текущего пользователя. */
    val unreadMentions: Int = 0,
    /** Непрочитанные реакции на его сообщения. */
    val unreadReactions: Int = 0,
    /** Непрочитанные голоса в его опросах. */
    val unreadPollVotes: Int = 0,
)

/** Вид чата для уведомлений и их фильтров. */
enum class ChatKind { PRIVATE, GROUP, CHANNEL }

/** Модель чата для UI. */
data class ChatItem(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val lastMessageDate: Int,
    val unreadCount: Int,
    /** Порядок в главном списке; больше = выше. */
    val order: Long,
    /** Путь к скачанному файлу аватарки или null, если аватарки нет / она ещё грузится. */
    val avatarPath: String? = null,
    val avatarFileId: Int? = null,
    /** Порядок в папках: id папки -> позиция; 0 или отсутствие — чата в папке нет. */
    val folderOrders: Map<Int, Long> = emptyMap(),
    /** Порядок в архиве; 0 — чат не в архиве. */
    val archiveOrder: Long = 0L,
    /** Уведомления чата выключены. */
    val muted: Boolean = false,
    /** Где чат закреплён: 0 — главный список, id папки — папка. */
    val pinnedLists: Set<Int> = emptySet(),
    /** Последнее сообщение отправлено мной. */
    val lastOutgoing: Boolean = false,
    /** Последнее моё сообщение прочитано собеседником. */
    val lastRead: Boolean = false,
    /** Премиум-эмодзи в последнем сообщении для предпросмотра. */
    val lastMessageEmojis: List<CustomEmojiSpan> = emptyList(),
    /** Эмодзи-статус пользователя/канала (0 — нет). */
    val emojiStatusId: Long = 0L,
    /** Облачный черновик основного чата одной строкой; пусто — черновика нет. */
    val draftText: String = "",
    /** Непрочитанные упоминания (unreadMentionCount). */
    val unreadMentionCount: Int = 0,
    /** Непрочитанные реакции на мои сообщения (unreadReactionCount). */
    val unreadReactionCount: Int = 0,
    /** Непрочитанные голоса в моих опросах (unreadPollVoteCount). */
    val unreadPollVoteCount: Int = 0,
)

/** Папка с чатами. */
data class ChatFolderItem(val id: Int, val title: String)

/** Чат, контакт или публичный чат в результатах поиска. */
data class SearchChatHit(
    val chatId: Long,
    val title: String,
    /** @username, «Канал» или «Группа»; может быть пустым. */
    val subtitle: String,
    val avatarFileId: Int?,
)

/** Результаты поиска людей и чатов: свои чаты, контакты и публичные чаты по всему Telegram. */
data class PeopleSearch(
    val chats: List<SearchChatHit>,
    val contacts: List<SearchChatHit>,
    val global: List<SearchChatHit>,
)

/** Найденное сообщение в глобальном поиске. */
data class SearchMessageHit(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val avatarFileId: Int?,
    /** «Вы» или имя автора в группе; пусто в личных чатах и каналах. */
    val author: String,
    val text: String,
    val date: Int,
)

/** Страница глобального поиска сообщений; пустой [nextOffset] — результатов больше нет. */
data class MessageSearchPage(val hits: List<SearchMessageHit>, val nextOffset: String, val total: Int)

/** Страница поиска внутри чата: id сообщений от новых к старым; [nextFromMessageId] == 0 — конец. */
data class ChatSearchPage(val ids: List<Long>, val nextFromMessageId: Long, val total: Int)

/** Предупреждение о занятой памяти: [limitReached] — достигнут лимит, автозагрузка отключена. */
data class StorageAlert(val usedBytes: Long, val limitReached: Boolean)

enum class MediaKind(val label: String) {
    PHOTO("Фото"),
    VIDEO("Видео"),
    ANIMATION("GIF"),
    STICKER("Стикер"),
    DOCUMENT("Файл"),
    VOICE("Голосовое сообщение"),
    AUDIO("Аудио"),
    VIDEO_NOTE("Видеосообщение"),
}

/** Описание медиа в сообщении. Пути к файлам берутся отдельно через [ChatRepository.fileState]. */
data class MediaItem(
    val kind: MediaKind,
    /** Основной файл (для фото — самый большой размер). */
    val fileId: Int,
    /** Файл превью (размер фото / thumbnail видео) или null. */
    val previewFileId: Int?,
    val width: Int,
    val height: Int,
    val name: String,
    val mimeType: String,
    val size: Long,
    /** Крошечный JPEG для размытой заглушки, пока превью не скачалось. */
    val miniThumb: ByteArray?,
    /** Длительность в секундах (голосовые и кружки). */
    val duration: Int = 0,
    /** Сжатая форма волны голосового (5 бит на отсчёт) или null. */
    val waveform: ByteArray? = null,
    /** Исполнитель музыкального файла (для [MediaKind.AUDIO]); название — в [name]. */
    val artist: String = "",
    /** Платное медиа, которое ещё не куплено: файла нет, есть только размытая заглушка. */
    val locked: Boolean = false,
    /** Сколько звёзд стоит платное медиа (для заблокированного — цена открытия). */
    val paidStars: Long = 0L,
    /** Набор, которому принадлежит стикер (0 — не стикер или набор неизвестен). */
    val stickerSetId: Long = 0L,
    /** Чат и id сообщения-источника (для действий над вложением, напр. расшифровки голосового). */
    val sourceChatId: Long = 0L,
    val sourceMessageId: Long = 0L,
    /** Текст расшифровки голосового, если готов. */
    val speechText: String? = null,
    /** Голосовое можно расшифровать через recognizeSpeech. */
    val canRecognizeSpeech: Boolean = false,
    /** Расшифровка голосового выполняется. */
    val speechPending: Boolean = false,
    /** Последняя попытка расшифровки завершилась ошибкой. */
    val speechFailed: Boolean = false,
    /** Это анимированное эмодзи-сообщение: тап должен звать clickAnimatedEmojiMessage. */
    val animatedEmojiMessage: Boolean = false,
)

/** Стикер для панели выбора: файл TDLib уже можно скачать и отправить обратно по id. */
enum class StickerFmt { STATIC, TGS, WEBM }

data class StickerItem(
    val fileId: Int,
    val width: Int,
    val height: Int,
    val emoji: String,
    val thumbFileId: Int? = null,
    val format: StickerFmt = StickerFmt.STATIC,
    val customEmojiId: Long = 0L,
)

/** Тип кнопки inline-клавиатуры бота. */
enum class InlineButtonKind { URL, CALLBACK, COPY, WEBAPP, SWITCH_INLINE, USER, OTHER }

data class InlineButton(
    val text: String,
    val kind: InlineButtonKind,
    val url: String? = null,
    val data: ByteArray? = null,
    val copyText: String? = null,
    val query: String? = null,
    val switchCurrentChat: Boolean = false,
    val userId: Long? = null,
)

enum class ReplyKeyKind { TEXT, WEBAPP, CONTACT, LOCATION, POLL, UNSUPPORTED }

/** Кнопка reply-клавиатуры бота (панель под полем ввода). */
data class ReplyKey(
    val text: String,
    val sendable: Boolean,
    val webAppUrl: String? = null,
    val kind: ReplyKeyKind = if (webAppUrl != null) ReplyKeyKind.WEBAPP else if (sendable) ReplyKeyKind.TEXT else ReplyKeyKind.UNSUPPORTED,
    val forceQuizPoll: Boolean = false,
    val forceRegularPoll: Boolean = false,
)

data class ReplyKeyboardItem(
    val rows: List<List<ReplyKey>>,
    val oneTime: Boolean,
    val isPersistent: Boolean = false,
    val placeholder: String = "",
)

/** Обновление inline-разметки или reply-клавиатуры существующего сообщения от бота. */
data class ReplyMarkupEvent(
    val chatId: Long,
    val messageId: Long,
    val buttons: List<List<InlineButton>>,
    val replyKeyboard: ReplyKeyboardItem?,
    val removed: Boolean,
)

/** Изменение активной reply-клавиатуры чата по событию TDLib updateChatReplyMarkup. */
data class ChatReplyKeyboardEvent(
    val chatId: Long,
    val messageId: Long,
    val keyboard: ReplyKeyboardItem?,
    val removed: Boolean,
)

/** Ответ бота на нажатие callback-кнопки. */
data class ButtonAnswer(val text: String, val showAlert: Boolean, val url: String)

/** Запущенное мини-приложение: [launchId] — для closeWebApp (0 — запуск по ссылке без идентификатора). */
data class MiniAppLaunch(val launchId: Long, val url: String)

/** Кнопка меню бота («Открыть»), которая запускает его мини-приложение. */
data class BotMenu(val botUserId: Long, val botName: String, val text: String, val url: String)

data class StickerSetItem(val id: Long, val title: String, val cover: StickerItem?)

data class StickerSetFull(val id: Long, val title: String, val installed: Boolean, val stickers: List<StickerItem>)

data class GifItem(val fileId: Int, val thumbFileId: Int?, val width: Int, val height: Int, val duration: Int)

/** Состояние панели вложений. */
data class StickerPanelState(
    val items: List<StickerItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

/** Состояние скачивания/отправки файла TDLib. */
data class FileState(
    val path: String? = null,
    val downloaded: Long = 0L,
    val total: Long = 0L,
    val active: Boolean = false,
    val uploaded: Long = 0L,
    val uploading: Boolean = false,
)

/** Ссылка на сообщение, на которое отвечают. */
data class ReplyRef(val chatId: Long, val messageId: Long, val quote: String? = null)

/**
 * Откуда переслано сообщение. [key] — id пользователя (>0) или чата/канала (<0), как у [SenderInfo.key];
 * у скрытых отправителей id нет, есть только [hiddenName]. [signature] — подпись автора поста в канале.
 */
data class ForwardRef(val key: Long? = null, val hiddenName: String = "", val signature: String = "")

/** Превью оригинала для цитаты в пузыре. */
data class ReplyPreview(val author: String, val text: String, val emojis: List<CustomEmojiSpan> = emptyList())

/** Реакция под сообщением: сколько поставили и ставил ли я. */
data class ReactionItem(
    val emoji: String,
    val count: Int,
    val chosen: Boolean,
    /** Не 0 — реакция премиум-эмодзи; тогда [emoji] имеет вид «ce:<id>». */
    val customEmojiId: Long = 0L,
    /** Несколько последних отправителей реакции, как в официальном клиенте. */
    val recentSenderKeys: List<Long> = emptyList(),
    /** Сумма Telegram Stars для платной реакции этой группы. */
    val paidStars: Long = 0L,
)

/** Реакции / просмотры сообщения изменились (updateMessageInteractionInfo). */
data class ReactionEvent(
    val chatId: Long,
    val messageId: Long,
    val reactions: List<ReactionItem>,
    val viewCount: Int = 0,
)

/** Доступные реакции для сообщения и разрешение на кастомные эмодзи-реакции. */
data class AvailableReactionsInfo(
    val emojis: List<String>,
    val allowCustomEmoji: Boolean,
)

/** Настройки реакций чата (ChatAvailableReactions). */
data class ChatReactionsConfig(
    /** Разрешены все реакции Telegram. */
    val all: Boolean,
    /** Эмодзи, доступные при [all] = false; пусто — реакции в чате отключены. */
    val emojis: List<String>,
    /** Максимум реакций на сообщение, 1..11. */
    val maxReactionCount: Int,
    /** Кастомные эмодзи-реакции, которые сохраняем при редактировании набора. */
    val customEmojiIds: List<Long> = emptyList(),
    /** Платная реакция звёздами (для каналов). */
    val paidReaction: Boolean = false,
)

/** Базовый набор эмодзи для выбора реакций чата, если TDLib не отдал активные. */
val DefaultReactionEmojis: List<String> = listOf(
    "❤️", "👍", "👎", "🔥", "🥰", "👏", "😁", "🤔", "🤯", "😱", "😢", "🎉",
    "🤩", "😍", "🐳", "🌚", "🌭", "💩", "🤣", "⚡", "🍾", "💯",
    "🤷‍♂️", "🤷‍♀️", "🤷", "🥴", "🥳", "😭", "😡", "😈", "😇", "🎃",
    "👻", "👀", "🤝", "🙏", "💅", "🤌", "🎅", "🎄", "☃️", "🥹", "🥲",
    "😅", "😆", "🤗", "🤭", "🫡", "🫠", "🧐", "🤓", "😎", "🥸", "🤡",
)

/** Вариант ответа опроса. */
data class PollOptionItem(
    val text: String,
    val voters: Int,
    /** Доля голосов, 0..100. */
    val percent: Int,
    val chosen: Boolean,
    /** Голос за этот вариант отправляется, ответ ещё не пришёл. */
    val beingChosen: Boolean,
    /** Для викторины: этот вариант правильный (известно только после ответа или закрытия). */
    val correct: Boolean = false,
)

/** Опрос в сообщении. */
data class PollItem(
    val id: Long,
    val question: String,
    val options: List<PollOptionItem>,
    val totalVoters: Int,
    val anonymous: Boolean,
    val multiple: Boolean,
    val quiz: Boolean,
    val closed: Boolean,
    val allowsRevoting: Boolean,
    /** Результаты можно показывать (в опросах со скрытыми результатами — только после закрытия/голоса). */
    val canSeeResults: Boolean,
) {
    val voted: Boolean get() = options.any { it.chosen }
}

/** Опрос изменился (updatePoll): TDLib присылает его без привязки к сообщению, только по [PollItem.id]. */
data class PollEvent(val poll: PollItem)

/** Проголосовавший в опросе: пользователь или чат (для анонимных опросов TDLib не отдаёт список). */
data class PollVoterItem(
    val key: Long,
    val userId: Long?,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
    val date: Int,
)

/** Страница списка проголосовавших; [nextOffset] == null — продолжения нет. */
data class PollVoterPage(
    val items: List<PollVoterItem>,
    val total: Int,
    val nextOffset: Int?,
)

/** Публичный репост поста канала: сообщение в другом канале или история. */
sealed interface PublicForwardItem {
    val chatId: Long
    val chatTitle: String
    val photoFileId: Int?
    val date: Int

    /** Пост в публичном канале. */
    data class Post(
        override val chatId: Long,
        val messageId: Long,
        override val chatTitle: String,
        override val photoFileId: Int?,
        override val date: Int,
        val text: String,
    ) : PublicForwardItem

    /** Репост в историю. */
    data class Story(
        override val chatId: Long,
        val storyId: Int,
        override val chatTitle: String,
        override val photoFileId: Int?,
        override val date: Int,
    ) : PublicForwardItem
}

/** Страница публичных репостов поста; [nextOffset] пустой — продолжения нет. */
data class PublicForwardPage(
    val total: Int,
    val items: List<PublicForwardItem>,
    val nextOffset: String,
)

/**
 * Явно заданный sendingId сохраняется (например, при повторной отправке), нулевой — заменяется
 * новым уникальным. Вынесено из репозитория, чтобы правило покрывалось JVM-тестом.
 */
internal fun nextSendingId(current: Int, allocate: () -> Int): Int =
    if (current != 0) current else allocate()

/** Модель сообщения для UI. */
data class MessageItem(
    val id: Long,
    val chatId: Long,
    /** Текст сообщения или подпись к медиа. */
    val text: String,
    val isOutgoing: Boolean,
    val date: Int,
    val media: MediaItem? = null,
    /** Все медиа одного сообщения, когда TDLib присылает их списком (платный альбом). */
    val mediaAlbum: List<MediaItem> = emptyList(),
    val call: CallItem? = null,
    /** Краткое описание для списка чатов: текст, а для медиа без подписи — тип. */
    val summary: String = text,
    /** Автор-пользователь (для фильтров и теневого бана); null — канал/анонимный админ. */
    val senderUserId: Long? = null,
    /** Автор-чат (канал или анонимный админ группы); null — автор пользователь. */
    val senderChatId: Long? = null,
    /** Тема форума, в которой написано сообщение; 0 — вне тем. */
    val topicId: Int = 0,
    /** Сообщение, на которое это — ответ; null, если не ответ. */
    val reply: ReplyRef? = null,
    /** Реакции под сообщением. */
    val reactions: List<ReactionItem> = emptyList(),
    /** Количество комментариев/ответов в discussion thread. */
    val commentCount: Int = 0,
    /** Для сообщения существует discussion thread, доступный для комментариев. */
    val hasComments: Boolean = false,
    /** Ветка комментариев, в которой написано сообщение; 0 — вне ветки. */
    val threadId: Long = 0L,
    /** Сколько звёзд отправитель заплатил за это сообщение (платные сообщения); 0 — обычное. */
    val paidMessageStars: Long = 0L,
    /** Премиум-эмодзи в тексте (offset/length в символах [text]). */
    val emojis: List<CustomEmojiSpan> = emptyList(),
    /** Inline-клавиатура бота под сообщением: ряды кнопок. */
    val buttons: List<List<InlineButton>> = emptyList(),
    /** Reply-клавиатура, которую это сообщение бота показывает. */
    val replyKeyboard: ReplyKeyboardItem? = null,
    /** Сообщение бота убирает reply-клавиатуру. */
    val removesKeyboard: Boolean = false,
    /** Служебное сообщение («участник вошёл», «чат создан»…): рисуется по центру без автора. */
    val isService: Boolean = false,
    /** Пост в канале (не сообщение обсуждения): у него есть статистика и публичные репосты. */
    val isChannelPost: Boolean = false,
    /** Сообщение — розыгрыш (Giveaway / GiveawayWinners / GiveawayCompleted). */
    val isGiveaway: Boolean = false,
    /** Опрос, если сообщение — опрос. */
    val poll: PollItem? = null,
    /** Источник пересылки; null — сообщение не пересланное. */
    val forward: ForwardRef? = null,
    /** Ссылки, спрятанные за словами текста («нажмите здесь»), с позициями в [text]. */
    val links: List<LinkSpan> = emptyList(),
    /** Id альбома (несколько фото/видео одним сообщением); 0 — не альбом. */
    val albumId: Long = 0L,
    /** Тема «Избранного», к которой относится сообщение; 0 — вне тем. */
    val savedTopicId: Long = 0L,
    /** Геопозиция, место или трансляция геопозиции; null — обычное сообщение. */
    val location: LocationItem? = null,
    /** Число просмотров (для постов в каналах и пересланных постов). */
    val viewCount: Int = 0,
    /** Форматирование фрагментов (жирный, курсив, код, спойлер, цитата). */
    val styles: List<StyleSpan> = emptyList(),
    /** Неизменный ключ элемента списка при замене временного id отправки на серверный id. */
    val stableKey: Long = 0L,
    /** Сообщение ещё в очереди отправки (TDLib: sendingStatePending). */
    val sending: Boolean = false,
    /** Отправка не удалась (TDLib: sendingStateFailed). */
    val failed: Boolean = false,
    /** TDLib разрешает повторить неудачную отправку через resendMessages. */
    val canRetry: Boolean = false,
    /** Причина неудачной отправки; null — сообщение отправлено или ещё отправляется. */
    val sendError: String? = null,
) {
    /** Ключ автора: id пользователя (>0) или id чата (<0). */
    val senderKey: Long? get() = senderUserId ?: senderChatId

    val itemKey: Long get() = if (stableKey != 0L) stableKey else id
}

/** Тема форума для списка тем. */
data class ForumTopicItem(
    val id: Int,
    val name: String,
    /** Цвет значка темы (RGB). */
    val color: Int,
    val isGeneral: Boolean,
    val isClosed: Boolean,
    val isPinned: Boolean,
    val unread: Int,
    val lastSender: String,
    val lastText: String,
    val lastDate: Int,
)

/** Тег сохранённого сообщения (реакция-тег) с подписью и числом сообщений. */
data class SavedTagItem(val emoji: String, val label: String, val count: Int)

/** Человек, поставивший реакцию на сообщение (getMessageAddedReactions). */
data class ReactionPerson(
    val name: String,
    val avatarFileId: Int?,
    val isOutgoing: Boolean,
    val date: Int,
)

/** Страница списка поставивших реакцию. */
data class ReactionPeoplePage(
    val totalCount: Int,
    val items: List<ReactionPerson>,
    val nextOffset: String,
)

enum class SavedTopicKind { NOTES, HIDDEN, CHAT }

/** Тема «Избранного»: заметки без источника, скрытый автор или чат-источник пересылки. */
data class SavedTopicItem(
    val id: Long,
    val kind: SavedTopicKind,
    /** Чат-источник (для [SavedTopicKind.CHAT]); иначе 0. */
    val sourceChatId: Long,
    /** Название источника; для NOTES и HIDDEN пусто — подпись выбирает экран. */
    val title: String,
    val isPinned: Boolean,
    val order: Long,
    val lastText: String,
    val lastDate: Int,
)

/** Автор сообщения для шапки в группах. */
data class SenderInfo(val key: Long, val name: String, val username: String?, val avatarFileId: Int?)

enum class ProfileKind { USER, BOT, GROUP, CHANNEL, OTHER }

/** Данные экрана профиля пользователя, группы или канала. */
data class ProfileDetails(
    val kind: ProfileKind,
    val chatId: Long,
    val title: String,
    val subtitle: String,
    val description: String,
    val phone: String?,
    /** Основной username без @. */
    val username: String?,
    val otherUsernames: List<String>,
    val collectibleUsernames: List<String> = emptyList(),
    val disabledUsernames: List<String> = emptyList(),
    /** Ссылка вида t.me/... для групп и каналов. */
    val link: String?,
    val id: Long,
    val avatarFileId: Int?,
    val muted: Boolean = false,
    val isAnonymousPhone: Boolean = false,
    /** Можно менять название, описание и фото. */
    val canEdit: Boolean = false,
    /** Можно менять публичный адрес (создатель супергруппы или канала). */
    val canSetUsername: Boolean = false,
    val isCreator: Boolean = false,
    /** Это профиль самого пользователя: можно менять имя, «О себе» и фото. */
    val isSelf: Boolean = false,
    /** Пользователь уже в списке контактов. */
    val isContact: Boolean = false,
    /** Премиум-эмодзи статус (0 — нет). */
    val emojiStatusId: Long = 0L,
    /** Рейтинг Telegram (уровень и очки), если сервер его отдаёт. */
    val rating: UserRatingInfo? = null,
    /** Акцентный цвет имени и фона (0 — по умолчанию). */
    val accentColorId: Int = 0,
    /** Акцентный цвет профиля (-1 — не выбран). */
    val profileAccentColorId: Int = -1,
    /** Эмодзи-фон имени; 0 — нет. */
    val backgroundCustomEmojiId: Long = 0L,
    /** Эмодзи-фон профиля; 0 — нет. */
    val profileBackgroundCustomEmojiId: Long = 0L,
)

/** Рейтинг пользователя из UserFullInfo.rating. */
data class UserRatingInfo(
    val level: Int,
    val rating: Long,
    val currentLevelRating: Long,
    /** 0 — достигнут максимальный уровень. */
    val nextLevelRating: Long,
    val maximumLevelReached: Boolean,
)

/** Похожий канал или группа из getChatSimilarChats. */
data class SimilarChatItem(
    val chatId: Long,
    val title: String,
    val subtitle: String,
    val photoFileId: Int?,
)

/** Краткая карточка чата: id, название и аватар (для списков каналов и групп обсуждения). */
data class ChatBrief(
    val chatId: Long,
    val title: String,
    val photoFileId: Int?,
)

/** Подарок из каталога Telegram для отправки пользователю или каналу. */
data class GiftCatalogItem(
    val id: Long,
    val sticker: StickerItem,
    val starCount: Long,
    val isPremium: Boolean = false,
    val isLimited: Boolean = false,
    val remainingCount: Int? = null,
    val upgradeStarCount: Long = 0L,
    val title: String = "",
)

/** Полученный подарок, отображаемый в профиле. */
data class ReceivedGiftItem(
    val receivedGiftId: String,
    val title: String,
    val senderName: String?,
    val text: String,
    val sticker: StickerItem,
    val starCount: Long,
    val number: Int = 0,
    val totalUpgraded: Int = 0,
    val isUpgraded: Boolean = false,
    val isPrivate: Boolean = false,
    val date: Int = 0,
)

/** Область автосохранения медиа в галерею (TDLib autosaveSettings). */
enum class AutosaveScope { Private, Group, Channel }

/** Настройки автосохранения для одной области: фото, видео и лимит размера видео (0 — без лимита). */
data class ScopeAutosaveUi(
    val photos: Boolean,
    val videos: Boolean,
    val maxVideoFileSize: Long,
)

/** Полное состояние автосохранения: три области и исключения по чатам. */
data class AutosaveUi(
    val privateChats: ScopeAutosaveUi,
    val groupChats: ScopeAutosaveUi,
    val channelChats: ScopeAutosaveUi,
    val exceptionChatIds: List<Long>,
)

/** Один день календаря сообщений: дата (сек, начало дня в UTC из сообщения), первое сообщение дня и число сообщений. */
data class MessageCalendarDayUi(
    val dateSec: Int,
    val messageId: Long,
    val count: Int,
)

/** Календарь сообщений за месяц (getChatMessageCalendar) для перехода к дате. */
data class MessageCalendarUi(
    val totalCount: Int,
    val days: List<MessageCalendarDayUi>,
)

/** Результат импорта музыки в профиль из ссылки на чат, канал или пост. */
data class ImportMusicResult(
    val added: Int,
    val sourceTitle: String,
)

/** Параметры папки чатов для создания и редактирования в настройках. */
data class FolderConfig(
    val id: Int = 0,
    val title: String = "",
    val includeContacts: Boolean = true,
    val includeNonContacts: Boolean = false,
    val includeGroups: Boolean = false,
    val includeChannels: Boolean = false,
    val includeBots: Boolean = false,
    val excludeMuted: Boolean = false,
    val excludeRead: Boolean = false,
    val excludeArchived: Boolean = true,
    val pinnedChatIds: LongArray = LongArray(0),
    val includedChatIds: LongArray = LongArray(0),
    val excludedChatIds: LongArray = LongArray(0),
)

/** Права участников группы по умолчанию. */
data class GroupPerms(
    val sendMessages: Boolean,
    val sendPolls: Boolean,
    val sendOther: Boolean,
    val linkPreviews: Boolean,
    val inviteUsers: Boolean,
    val pinMessages: Boolean,
    val changeInfo: Boolean,
)

/** Досье на пользователя: только то, что Telegram и так отдаёт клиенту о собеседнике. */
data class UserDossier(
    val id: Long,
    val name: String,
    val usernames: List<String>,
    val phone: String?,
    val bio: String,
    val isContact: Boolean,
    val isMutualContact: Boolean,
    val isPremium: Boolean,
    val isBot: Boolean,
    val isMaterialGram: Boolean,
    val clientVersion: String?,
    val commonGroupsCount: Int,
    val commonGroups: List<String>,
    val deletedMessages: Int,
)

/** Контакт для UI. Аватарка берётся по [avatarFileId] через [ChatRepository.fileState]. */
data class ContactItem(
    val id: Long,
    val name: String,
    val statusText: String,
    val online: Boolean,
    val avatarFileId: Int?,
)

/** Результат проверки адреса (@username) нового канала. */
enum class UsernameCheck { Ok, Invalid, Occupied, TooMany, Unavailable }

/** Созданный чат; [warnings] — что не удалось сделать после создания (фото, описание, адрес, участники). */
data class CreatedChat(val chatId: Long, val warnings: List<String>)

/** Профиль текущего пользователя для шапки настроек. */
data class ProfileItem(
    val id: Long,
    val name: String,
    val phone: String,
    val username: String?,
    val avatarFileId: Int?,
)

enum class CallKind { OUTGOING, INCOMING, MISSED, DECLINED }

data class CallItem(
    val messageId: Long,
    val chatId: Long,
    val title: String,
    val avatarFileId: Int?,
    val isOutgoing: Boolean,
    val isVideo: Boolean,
    val kind: CallKind,
    /** Длительность в секундах; 0 — звонок не состоялся. */
    val duration: Int,
    val date: Int,
)

/** Страница истории звонков; пустой [nextOffset] — больше страниц нет. */
data class CallPage(val items: List<CallItem>, val nextOffset: String)

/** Сообщения удалены: [keptIds] сохранены в архиве шпиона, [removedIds] нужно убрать из списка. */
data class DeleteEvent(val chatId: Long, val keptIds: Set<Long>, val removedIds: Set<Long>)

/** Содержимое сообщения изменилось; [oldText] не null, если прежний текст добавлен в историю правок. */
/** Отправка завершена: временный id сообщения заменён настоящим. */
data class SendSucceededEvent(val chatId: Long, val oldMessageId: Long, val message: MessageItem)

/** Отправка не удалась: заменяем временное сообщение версией с причиной и кнопкой повтора. */
data class SendFailedEvent(val chatId: Long, val oldMessageId: Long, val message: MessageItem)

/** Сообщение закреплено или откреплено в чате. */
data class PinEvent(val chatId: Long, val messageId: Long, val isPinned: Boolean)

/** Закреплённое сообщение для панели над чатом: краткий текст (или тип медиа). */
data class PinnedItem(val id: Long, val text: String, val emojis: List<CustomEmojiSpan> = emptyList())

data class MessageViewerInfo(val userId: Long, val name: String, val avatarFileId: Int?, val viewedAt: Int)

data class MessageReadInfo(
    val statusText: String? = null,
    val viewers: List<MessageViewerInfo> = emptyList(),
)

data class ContentEvent(
    val chatId: Long,
    val messageId: Long,
    val text: String,
    val media: MediaItem?,
    val mediaAlbum: List<MediaItem> = emptyList(),
    val summary: String,
    val oldText: String?,
    val at: Int,
    val poll: PollItem? = null,
    /** Позиции эмодзи и скрытых ссылок нового текста: после правки старые смещения уже не подходят. */
    val emojis: List<CustomEmojiSpan> = emptyList(),
    val links: List<LinkSpan> = emptyList(),
    val location: LocationItem? = null,
    val styles: List<StyleSpan> = emptyList(),
)

/** Собеседник прочитал исходящие сообщения до [lastMessageId] включительно. */
data class ReadEvent(val chatId: Long, val lastMessageId: Long, val at: Int)

/** Действие собеседника в чате; [label] == null — действие закончилось. */
data class TypingEvent(val chatId: Long, val userId: Long, val label: String?)

/** Данные архива шпиона для открытого чата. */
data class SpySnapshot(
    val deleted: List<MessageItem>,
    val edits: Map<Long, List<EditRecord>>,
    val readAt: Map<Long, Int>,
)
