package app.materialgram.feature.chat.data

import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.tr
import android.content.Context
import app.materialgram.core.di.AppContainer
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.ui.component.AvatarBitmapSide
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.LinkSpan
import app.materialgram.core.ui.component.StyleKind
import app.materialgram.core.ui.component.StyleSpan
import app.materialgram.core.ui.component.preloadBitmap
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.settings.SpyPrefs
import app.materialgram.core.telegram.TelegramClient
import app.materialgram.core.telegram.TelegramException
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.telegram.okOrNull
import app.materialgram.feature.badge.data.MaterialGramBadge
import app.materialgram.feature.badge.data.MaterialGramBanner
import app.materialgram.feature.browser.instantview.InstantViewPage
import app.materialgram.feature.browser.instantview.mapInstantView
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.AuthorizationStateClosed
import dev.g000sha256.tdl.dto.AuthorizationStateReady
import dev.g000sha256.tdl.dto.BlockListMain
import dev.g000sha256.tdl.dto.CallDiscardReasonDeclined
import dev.g000sha256.tdl.dto.CallDiscardReasonMissed
import dev.g000sha256.tdl.dto.Chat
import dev.g000sha256.tdl.dto.ChatAvailableReactions
import dev.g000sha256.tdl.dto.ChatAvailableReactionsAll
import dev.g000sha256.tdl.dto.ChatAvailableReactionsSome
import dev.g000sha256.tdl.dto.ChatListArchive
import dev.g000sha256.tdl.dto.ChatListFolder
import dev.g000sha256.tdl.dto.ChatListMain
import dev.g000sha256.tdl.dto.ChatFolder
import dev.g000sha256.tdl.dto.ChatFolderName
import dev.g000sha256.tdl.dto.ImportedContact
import dev.g000sha256.tdl.dto.ChatMemberStatus
import dev.g000sha256.tdl.dto.ChatMemberStatusAdministrator
import dev.g000sha256.tdl.dto.ChatMemberStatusBanned
import dev.g000sha256.tdl.dto.ChatMemberStatusCreator
import dev.g000sha256.tdl.dto.ChatMemberStatusLeft
import dev.g000sha256.tdl.dto.ChatMemberStatusMember
import dev.g000sha256.tdl.dto.ChatMemberStatusRestricted
import dev.g000sha256.tdl.dto.ChatNotificationSettings
import dev.g000sha256.tdl.dto.ChatPermissions
import dev.g000sha256.tdl.dto.ChatTypeBasicGroup
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.ChatTypeSecret
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.EmojiStatus
import dev.g000sha256.tdl.dto.AccentColor
import dev.g000sha256.tdl.dto.GiveawayInfo
import dev.g000sha256.tdl.dto.MessageEffect
import dev.g000sha256.tdl.dto.MessageStatistics
import dev.g000sha256.tdl.dto.PaidReactionType
import dev.g000sha256.tdl.dto.PaidReactionTypeAnonymous
import dev.g000sha256.tdl.dto.PaidReactionTypeRegular
import dev.g000sha256.tdl.dto.ProfileAccentColor
import dev.g000sha256.tdl.dto.PublicChatTypeHasUsername
import dev.g000sha256.tdl.dto.EmojiStatusTypeCustomEmoji
import dev.g000sha256.tdl.dto.EmojiStatusTypeUpgradedGift
import dev.g000sha256.tdl.dto.File as TdFile
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.UpdateChatDraftMessage
import dev.g000sha256.tdl.dto.UpdateChatEmojiStatus
import dev.g000sha256.tdl.dto.DraftMessage
import dev.g000sha256.tdl.dto.DraftMessageContentText
import dev.g000sha256.tdl.dto.UpdateChatLastMessage
import dev.g000sha256.tdl.dto.UpdateChatNotificationSettings
import dev.g000sha256.tdl.dto.UpdateChatPhoto
import dev.g000sha256.tdl.dto.UpdateChatPosition
import dev.g000sha256.tdl.dto.UpdateChatReadInbox
import dev.g000sha256.tdl.dto.UpdateChatReadOutbox
import dev.g000sha256.tdl.dto.UpdateChatUnreadMentionCount
import dev.g000sha256.tdl.dto.UpdateChatUnreadPollVoteCount
import dev.g000sha256.tdl.dto.UpdateChatUnreadReactionCount
import dev.g000sha256.tdl.dto.OptionValueString
import dev.g000sha256.tdl.dto.InputInvoiceMessage
import dev.g000sha256.tdl.dto.InputMessageLocation
import dev.g000sha256.tdl.dto.InputMessagePoll
import dev.g000sha256.tdl.dto.InputPollOption
import dev.g000sha256.tdl.dto.InputPollTypeRegular
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeCallback
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeCopyText
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeLoginUrl
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeSwitchInline
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeUrl
import dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeUser
import dev.g000sha256.tdl.dto.CallbackQueryPayloadData
import dev.g000sha256.tdl.dto.Contact
import dev.g000sha256.tdl.dto.ReplyMarkup
import dev.g000sha256.tdl.dto.ReplyMarkupInlineKeyboard
import dev.g000sha256.tdl.dto.ReplyMarkupShowKeyboard
import dev.g000sha256.tdl.dto.ReplyMarkupRemoveKeyboard
import dev.g000sha256.tdl.dto.KeyboardButtonTypeRequestLocation
import dev.g000sha256.tdl.dto.KeyboardButtonTypeRequestPhoneNumber
import dev.g000sha256.tdl.dto.KeyboardButtonTypeRequestPoll
import dev.g000sha256.tdl.dto.KeyboardButtonTypeText
import dev.g000sha256.tdl.dto.KeyboardButtonTypeWebApp
import dev.g000sha256.tdl.dto.TargetChatCurrent
import dev.g000sha256.tdl.dto.InputAnimation
import dev.g000sha256.tdl.dto.InputChatPhotoStatic
import dev.g000sha256.tdl.dto.InputDocument
import dev.g000sha256.tdl.dto.InputFileId
import dev.g000sha256.tdl.dto.InputFileLocal
import dev.g000sha256.tdl.dto.InputMessageAnimation
import dev.g000sha256.tdl.dto.InputMessageContact
import dev.g000sha256.tdl.dto.InputMessageContent
import dev.g000sha256.tdl.dto.InputMessageDocument
import dev.g000sha256.tdl.dto.InputMessagePhoto
import dev.g000sha256.tdl.dto.InputMessageReplyToMessage
import dev.g000sha256.tdl.dto.InputMessageSticker
import dev.g000sha256.tdl.dto.InputMessageText
import dev.g000sha256.tdl.dto.InputTextQuote
import dev.g000sha256.tdl.dto.InlineQueryResult
import dev.g000sha256.tdl.dto.InlineQueryResultAnimation
import dev.g000sha256.tdl.dto.InlineQueryResultArticle
import dev.g000sha256.tdl.dto.InlineQueryResultAudio
import dev.g000sha256.tdl.dto.InlineQueryResultContact
import dev.g000sha256.tdl.dto.InlineQueryResultDocument
import dev.g000sha256.tdl.dto.InlineQueryResultGame
import dev.g000sha256.tdl.dto.InlineQueryResultLocation
import dev.g000sha256.tdl.dto.InlineQueryResultPhoto
import dev.g000sha256.tdl.dto.InlineQueryResultSticker
import dev.g000sha256.tdl.dto.InlineQueryResultVenue
import dev.g000sha256.tdl.dto.InlineQueryResultVideo
import dev.g000sha256.tdl.dto.InlineQueryResultVoiceNote
import dev.g000sha256.tdl.dto.InlineQueryResultsButtonTypeStartBot
import dev.g000sha256.tdl.dto.InlineQueryResultsButtonTypeWebApp
import dev.g000sha256.tdl.dto.InputMessageVideoNote
import dev.g000sha256.tdl.dto.InputMessageVoiceNote
import dev.g000sha256.tdl.dto.InputPhoto
import dev.g000sha256.tdl.dto.InternalLinkTypeBotStart
import dev.g000sha256.tdl.dto.InternalLinkTypeChatInvite
import dev.g000sha256.tdl.dto.InternalLinkTypeMessage
import dev.g000sha256.tdl.dto.InternalLinkTypePublicChat
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageAnimation
import dev.g000sha256.tdl.dto.MessageCall
import dev.g000sha256.tdl.dto.MessageLocation
import dev.g000sha256.tdl.dto.MessageLiveLocation
import dev.g000sha256.tdl.dto.MessageRefundedUpgradedGift
import dev.g000sha256.tdl.dto.MessageUpgradedGift
import dev.g000sha256.tdl.dto.MessageUpgradedGiftPurchaseOffer
import dev.g000sha256.tdl.dto.MessageReadDateMyPrivacyRestricted
import dev.g000sha256.tdl.dto.MessageReadDateRead
import dev.g000sha256.tdl.dto.MessageReadDateTooOld
import dev.g000sha256.tdl.dto.MessageReadDateUnread
import dev.g000sha256.tdl.dto.MessageReadDateUserPrivacyRestricted
import dev.g000sha256.tdl.dto.LiveLocation
import dev.g000sha256.tdl.dto.InputMessageLiveLocation
import app.materialgram.feature.chat.location.LiveLocationSharer
import dev.g000sha256.tdl.dto.MessageVenue
import app.materialgram.feature.chat.location.LocationItem
import dev.g000sha256.tdl.dto.MessageContent
import dev.g000sha256.tdl.dto.MessageDocument
import dev.g000sha256.tdl.dto.MessageAnimatedEmoji
import dev.g000sha256.tdl.dto.MessageGift
import dev.g000sha256.tdl.dto.MessageGiveaway
import dev.g000sha256.tdl.dto.MessageGiveawayCompleted
import dev.g000sha256.tdl.dto.MessageGiveawayWinners
import dev.g000sha256.tdl.dto.GiveawayPrizePremium
import dev.g000sha256.tdl.dto.GiveawayPrizeStars
import dev.g000sha256.tdl.dto.MessageGiftedPremium
import dev.g000sha256.tdl.dto.MessageGiftedStars
import dev.g000sha256.tdl.dto.MessageInteractionInfo
import dev.g000sha256.tdl.dto.MessagePaidMedia
import dev.g000sha256.tdl.dto.MessagePhoto
import dev.g000sha256.tdl.dto.MessagePoll
import dev.g000sha256.tdl.dto.MessageReplyToMessage
import dev.g000sha256.tdl.dto.ChatAction
import dev.g000sha256.tdl.dto.ChatActionCancel
import dev.g000sha256.tdl.dto.ChatActionChoosingSticker
import dev.g000sha256.tdl.dto.ChatActionRecordingVideoNote
import dev.g000sha256.tdl.dto.ChatActionRecordingVoiceNote
import dev.g000sha256.tdl.dto.ChatActionTyping
import dev.g000sha256.tdl.dto.ForumTopicIcon
import dev.g000sha256.tdl.dto.ChatActionUploadingDocument
import dev.g000sha256.tdl.dto.ChatActionUploadingPhoto
import dev.g000sha256.tdl.dto.ChatActionUploadingVideo
import dev.g000sha256.tdl.dto.MessageSchedulingState
import dev.g000sha256.tdl.dto.MessageSchedulingStateSendAtDate
import dev.g000sha256.tdl.dto.MessageSchedulingStateSendWhenOnline
import dev.g000sha256.tdl.dto.MessageSendOptions
import dev.g000sha256.tdl.dto.MessageSendingStateFailed
import dev.g000sha256.tdl.dto.MessageSendingStatePending
import dev.g000sha256.tdl.dto.MessageSender
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.MessageSticker
import dev.g000sha256.tdl.dto.MessageText
import dev.g000sha256.tdl.dto.TextEntity
import dev.g000sha256.tdl.dto.TextEntityTypeBlockQuote
import dev.g000sha256.tdl.dto.TextEntityTypeBold
import dev.g000sha256.tdl.dto.TextEntityTypeCode
import dev.g000sha256.tdl.dto.TextEntityTypeCustomEmoji
import dev.g000sha256.tdl.dto.TextEntityTypeItalic
import dev.g000sha256.tdl.dto.TextEntityTypeMentionName
import dev.g000sha256.tdl.dto.TextEntityTypeSpoiler
import dev.g000sha256.tdl.dto.TextEntityTypeStrikethrough
import dev.g000sha256.tdl.dto.TextEntityTypeUnderline
import dev.g000sha256.tdl.dto.MessageOriginChannel
import dev.g000sha256.tdl.dto.MessageOriginChat
import dev.g000sha256.tdl.dto.MessageOriginHiddenUser
import dev.g000sha256.tdl.dto.MessageOriginUser
import dev.g000sha256.tdl.dto.MessageTopic
import dev.g000sha256.tdl.dto.MessageTopicForum
import dev.g000sha256.tdl.dto.MessageTopicSavedMessages
import dev.g000sha256.tdl.dto.SavedMessagesTopic
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeAuthorHidden
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeMyNotes
import dev.g000sha256.tdl.dto.SavedMessagesTopicTypeSavedFromChat
import dev.g000sha256.tdl.dto.MessageTopicThread
import dev.g000sha256.tdl.dto.MessageVideo
import dev.g000sha256.tdl.dto.MessageVideoNote
import dev.g000sha256.tdl.dto.MessageVoiceNote
import dev.g000sha256.tdl.dto.MessageAudio
import dev.g000sha256.tdl.dto.PaidMedia
import dev.g000sha256.tdl.dto.PaidMediaPhoto
import dev.g000sha256.tdl.dto.PaidMediaPreview
import dev.g000sha256.tdl.dto.PaidMediaVideo
import dev.g000sha256.tdl.dto.PaymentFormTypeStars
import dev.g000sha256.tdl.dto.Poll
import dev.g000sha256.tdl.dto.PollTypeQuiz
import dev.g000sha256.tdl.dto.PollVoter
import dev.g000sha256.tdl.dto.PublicForwardMessage
import dev.g000sha256.tdl.dto.PublicForwardStory
import dev.g000sha256.tdl.dto.Story
import dev.g000sha256.tdl.dto.ReactionType
import dev.g000sha256.tdl.dto.ReactionTypeCustomEmoji
import dev.g000sha256.tdl.dto.ReactionTypeEmoji
import dev.g000sha256.tdl.dto.ArchiveChatListSettings
import dev.g000sha256.tdl.dto.ReactionTypePaid
import dev.g000sha256.tdl.dto.SearchMessagesFilterAudio
import dev.g000sha256.tdl.dto.SearchMessagesFilterEmpty
import dev.g000sha256.tdl.dto.SearchMessagesFilterPinned
import dev.g000sha256.tdl.dto.SentGiftRegular
import dev.g000sha256.tdl.dto.SentGiftUpgraded
import dev.g000sha256.tdl.dto.AutosaveSettingsScopeChannelChats
import dev.g000sha256.tdl.dto.AutosaveSettingsScopeChat
import dev.g000sha256.tdl.dto.AutosaveSettingsScopeGroupChats
import dev.g000sha256.tdl.dto.AutosaveSettingsScopePrivateChats
import dev.g000sha256.tdl.dto.ScopeAutosaveSettings
import dev.g000sha256.tdl.dto.SpeechRecognitionResultError
import dev.g000sha256.tdl.dto.SpeechRecognitionResultPending
import dev.g000sha256.tdl.dto.SpeechRecognitionResultText
import dev.g000sha256.tdl.dto.Sticker as TdSticker
import dev.g000sha256.tdl.dto.StickerFullTypeCustomEmoji
import dev.g000sha256.tdl.dto.StickerTypeCustomEmoji
import dev.g000sha256.tdl.dto.StickerTypeRegular
import dev.g000sha256.tdl.dto.User
import dev.g000sha256.tdl.dto.UserStatusLastMonth
import dev.g000sha256.tdl.dto.UserStatusLastWeek
import dev.g000sha256.tdl.dto.UserStatusOffline
import dev.g000sha256.tdl.dto.UserStatusOnline
import dev.g000sha256.tdl.dto.UserStatusRecently
import dev.g000sha256.tdl.dto.UserTypeBot
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

class ChatRepository(
    private val telegram: TelegramClient,
    private val scope: CoroutineScope,
    private val settings: SettingsRepository,
    private val spy: SpyStore,
    private val context: Context,
    val sessionId: String,
) {
    private val client get() = telegram.client

    private data class ChatMeta(val isBot: Boolean, val isChannel: Boolean)
    private data class PendingSave(val chatId: Long, val name: String)

    private val metaCache = ConcurrentHashMap<Long, ChatMeta>()
    private val kindCache = ConcurrentHashMap<Long, ChatKind>()

    /** Кэш платных сообщений (стоимость в звёздах) по id чата: без него на каждое сообщение летит getChat/getUser. */
    private val paidStarsCache = ConcurrentHashMap<Long, Long>()

    /** Локальные черновики композера: ключ — чат + тема/ветка + фильтр «Избранного». */
    private val drafts = DraftStore(context, sessionId)
    internal val liveLocation = LiveLocationSharer(context.applicationContext, scope, this)

    /** Идентификатор каталога активного аккаунта для изоляции локальных кэшей и настроек. */
    val accountDirName: String get() = telegram.accountDirName

    /** Уже скачанные файлы: путь известен сразу после перезапуска, без повторного запроса в TDLib. */
    private val mediaPaths = MediaPathStore(context, telegram.accountDirName)

    /** Сообщения, которые пользователь удаляет сам: шпион не должен оставлять их как «удалённые». */
    private val selfDeleting = ConcurrentHashMap.newKeySet<Long>()
    private val senderCache = ConcurrentHashMap<Long, SenderInfo>()
    private val pendingSaves = ConcurrentHashMap<Int, PendingSave>()

    private val _deletions = MutableSharedFlow<DeleteEvent>(extraBufferCapacity = 64)
    val deletions: SharedFlow<DeleteEvent> = _deletions.asSharedFlow()

    /** Временный id отправляемого сообщения → настоящий id после отправки. */
    private val sentIdMap = java.util.concurrent.ConcurrentHashMap<Long, Long>()
    private val sendingIds = AtomicInteger(1)

    private fun realId(messageId: Long): Long = sentIdMap[messageId] ?: messageId

    /** Уникальный sendingId на каждую отправку: без него все pending-сообщения имеют id=0 и слипаются. */
    private fun MessageSendOptions.withUniqueSendingId(): MessageSendOptions = MessageSendOptions(
        suggestedPostInfo = suggestedPostInfo,
        disableNotification = disableNotification,
        fromBackground = fromBackground,
        protectContent = protectContent,
        allowPaidBroadcast = allowPaidBroadcast,
        paidMessageStarCount = paidMessageStarCount,
        updateOrderOfInstalledStickerSets = updateOrderOfInstalledStickerSets,
        schedulingState = schedulingState,
        effectId = effectId,
        sendingId = nextSendingId(sendingId) { sendingIds.getAndIncrement() },
        onlyPreview = onlyPreview,
    )

    private val _sendSucceeded = MutableSharedFlow<SendSucceededEvent>(extraBufferCapacity = 64)
    val sendSucceeded: SharedFlow<SendSucceededEvent> = _sendSucceeded.asSharedFlow()

    private val _sendFailed = MutableSharedFlow<SendFailedEvent>(extraBufferCapacity = 64)
    val sendFailed: SharedFlow<SendFailedEvent> = _sendFailed.asSharedFlow()
    private val _contentUpdates = MutableSharedFlow<ContentEvent>(extraBufferCapacity = 64)
    val contentUpdates: SharedFlow<ContentEvent> = _contentUpdates.asSharedFlow()

    private val _pinEvents = MutableSharedFlow<PinEvent>(extraBufferCapacity = 64)
    val pinEvents: SharedFlow<PinEvent> = _pinEvents.asSharedFlow()

    private val _readEvents = MutableSharedFlow<ReadEvent>(extraBufferCapacity = 64)
    val readEvents: SharedFlow<ReadEvent> = _readEvents.asSharedFlow()

    private val _typingEvents = MutableSharedFlow<TypingEvent>(extraBufferCapacity = 64)
    val typingEvents: SharedFlow<TypingEvent> = _typingEvents.asSharedFlow()

    private val _reactionEvents = MutableSharedFlow<ReactionEvent>(extraBufferCapacity = 64)
    val reactionEvents: SharedFlow<ReactionEvent> = _reactionEvents.asSharedFlow()

    private val _pollEvents = MutableSharedFlow<PollEvent>(extraBufferCapacity = 64)
    val pollEvents: SharedFlow<PollEvent> = _pollEvents.asSharedFlow()

    private val _replyMarkupEvents = MutableSharedFlow<ReplyMarkupEvent>(extraBufferCapacity = 64)
    val replyMarkupEvents: SharedFlow<ReplyMarkupEvent> = _replyMarkupEvents.asSharedFlow()

    private val _chatReplyKeyboardEvents = MutableSharedFlow<ChatReplyKeyboardEvent>(extraBufferCapacity = 32)
    val chatReplyKeyboardEvents: SharedFlow<ChatReplyKeyboardEvent> = _chatReplyKeyboardEvents.asSharedFlow()

    private val _materialgramUsers = MutableStateFlow<Set<Long>>(emptySet())
    /** Пользователи, у которых найдена метка MaterialGram. */
    val materialgramUsers: StateFlow<Set<Long>> = _materialgramUsers.asStateFlow()

    private val _goldUsers = MutableStateFlow<Set<Long>>(MaterialGramBadge.GOLD_USER_IDS)
    /** Пользователи с золотым значком помощника проекта. */
    val goldUsers: StateFlow<Set<Long>> = _goldUsers.asStateFlow()

    private val _creatorUsers = MutableStateFlow<Set<Long>>(setOf(MaterialGramBadge.CREATOR_USER_ID))
    /** Пользователи с синим значком создателя MaterialGram. */
    val creatorUsers: StateFlow<Set<Long>> = _creatorUsers.asStateFlow()

    private val _ownUserId = MutableStateFlow(0L)

    private val _ownPremium = MutableStateFlow<Boolean?>(null)
    /** Реальный Telegram Premium текущего пользователя из TDLib; null — статус ещё не получен. */
    val ownPremium: StateFlow<Boolean?> = _ownPremium.asStateFlow()

    /** Название чата для UI: чат с самим собой («Избранное») называется как в Telegram — «Избранное». */
    private fun dev.g000sha256.tdl.dto.Chat.displayTitle(): String {
        val me = _ownUserId.value
        return app.materialgram.core.i18n.safeForDisplay(
            if (me != 0L && (type as? ChatTypePrivate)?.userId == me) tr("Избранное") else title,
        )
    }
    /** Id текущего пользователя (0, пока не известен). */
    val ownUserId: StateFlow<Long> = _ownUserId.asStateFlow()

    private val _banners = MutableStateFlow<Map<Long, MaterialGramBanner>>(emptyMap())
    /** Баннеры профилей пользователей MaterialGram (userId -> баннер). */
    val banners: StateFlow<Map<Long, MaterialGramBanner>> = _banners.asStateFlow()

    private val _badgeStyles = MutableStateFlow<Map<Long, Int>>(emptyMap())
    /** Выбранный вид значка пользователей MaterialGram (userId -> 1..3; классический не хранится). */
    val badgeStyles: StateFlow<Map<Long, Int>> = _badgeStyles.asStateFlow()

    private val _profileAccentColors = MutableStateFlow<List<ProfileAccentColor>>(emptyList())
    /** Доступные акцентные цвета профиля (UpdateProfileAccentColors). */
    val profileAccentColors: StateFlow<List<ProfileAccentColor>> = _profileAccentColors.asStateFlow()

    private val _accentColors = MutableStateFlow<List<AccentColor>>(emptyList())
    /** Доступные акцентные цвета имени и фона (UpdateAccentColors). */
    val accentColors: StateFlow<List<AccentColor>> = _accentColors.asStateFlow()

    private val _availableMessageEffects = MutableStateFlow<List<Long>>(emptyList())
    /** Id доступных эффектов сообщений (UpdateAvailableMessageEffects). */
    val availableMessageEffects: StateFlow<List<Long>> = _availableMessageEffects.asStateFlow()

    /** Обновляет метку и баннер пользователя. Метка читается из ФАМИЛИИ (lastName), а не из bio и не из ника. */
    private fun noteBio(userId: Long, lastName: String) {
        val marked = MaterialGramBadge.hasMarker(lastName)
        val isGold = MaterialGramBadge.isGoldUser(userId, lastName)
        val isCreator = MaterialGramBadge.isCreatorUser(userId, lastName)
        _materialgramUsers.update { if (marked) it + userId else it - userId }
        _goldUsers.update { if (isGold) it + userId else it - userId }
        _creatorUsers.update { if (isCreator) it + userId else it - userId }
        val banner = if (marked) MaterialGramBadge.bannerOf(lastName) else null
        _banners.update { if (banner != null) it + (userId to banner) else it - userId }
        val style = if (marked) MaterialGramBadge.styleOf(lastName) else 0
        _badgeStyles.update { if (style != 0) it + (userId to style) else it - userId }
    }

    private val badgeChecked = ConcurrentHashMap.newKeySet<Long>()
    private val badgeLimiter = Semaphore(3)

    /** Лениво проверяет ФАМИЛИЮ пользователя на метку; результат кэшируется. */
    fun checkBadge(userId: Long) {
        if (userId <= 0L || _materialgramUsers.value.contains(userId) || !badgeChecked.add(userId)) return
        scope.launch {
            badgeLimiter.withPermit {
                val user = when (val result = client.getUser(userId = userId)) {
                    is TdlResult.Success -> result.result
                    is TdlResult.Failure -> null
                }
                if (user == null) {
                    badgeChecked.remove(userId) // не получилось — попробуем позже
                    return@withPermit
                }
                noteBio(userId, user.lastName.orEmpty())
            }
        }
    }

    /**
     * Приводит ФАМИЛИЮ текущего пользователя к нужному виду: метка MaterialGram и, если задан, баннер
     * (или ничего, если [enabled] выключен). Метка хранится в lastName, НЕ в bio и НЕ в нике.
     * Bio не трогаем. Возвращает true, если после записи Фамилия совпала с желаемым.
     */
    suspend fun syncOwnBadge(enabled: Boolean, banner: MaterialGramBanner? = null, badgeStyle: Int = 0): Boolean {
        val me = client.getMe().getOrThrow()
        _ownUserId.value = me.id
        val payload = MaterialGramBadge.payload(banner, badgeStyle)
        val desired = if (enabled) MaterialGramBadge.MARKER + payload + MaterialGramBadge.versionPayload() else ""
        val curLast = me.lastName.orEmpty()
        if (MaterialGramBadge.tail(curLast) != desired) {
            val newLast = MaterialGramBadge.strip(curLast) + desired
            if (newLast.length > NAME_LIMIT) return false
            client.setName(firstName = me.firstName.orEmpty(), lastName = newLast).getOrThrow()
        }
        val after = client.getUser(userId = me.id).getOrThrow().lastName.orEmpty()
        noteBio(me.id, after)
        return MaterialGramBadge.tail(after) == desired
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun now(): Int = (System.currentTimeMillis() / 1000).toInt()

    /**
     * Собственное состояние чата. DTO из TDLib — не data-классы (у них нет copy()),
     * поэтому храним нужные поля сами и обновляем их по апдейтам.
     */
    private data class ChatState(
        val id: Long,
        val title: String,
        val lastMessage: MessageItem?,
        val unreadCount: Int,
        /** Позиция в главном списке; 0 — чата в списке нет. */
        val order: Long,
        val avatarFileId: Int? = null,
        val avatarPath: String? = null,
        /** Позиции в папках: id папки -> order. */
        val folderOrders: Map<Int, Long> = emptyMap(),
        /** Позиция в архиве; 0 — чата в архиве нет. */
        val archiveOrder: Long = 0L,
        val muted: Boolean = false,
        /** Где закреплён: 0 — главный список, id папки — папка. */
        val pinnedLists: Set<Int> = emptySet(),
        val lastReadOutboxId: Long = 0L,
        val emojiStatusId: Long = 0L,
        val draftText: String = "",
        val unreadMentionCount: Int = 0,
        val unreadReactionCount: Int = 0,
        val unreadPollVoteCount: Int = 0,
    )

    private fun EmojiStatus?.customEmojiId(): Long = when (val t = this?.type) {
        is EmojiStatusTypeCustomEmoji -> t.customEmojiId
        is EmojiStatusTypeUpgradedGift -> t.modelCustomEmojiId
        else -> 0L
    }

    /** Ключ списка для закрепа: 0 — главный, id папки; архив и прочее не учитываем. */
    private fun pinKey(list: dev.g000sha256.tdl.dto.ChatList): Int? = when (list) {
        is ChatListMain -> 0
        is ChatListFolder -> list.chatFolderId
        else -> null
    }

    private val chatStates = MutableStateFlow<Map<Long, ChatState>>(emptyMap())

    /** Состояния файлов по отдельным потокам: обновление одного файла не будит весь список чатов/сообщений. */
    private val fileFlows = ConcurrentHashMap<Int, MutableStateFlow<FileState>>()
    /** Постоянный ключ файла для каждого fileId в текущем запуске TDLib. */
    private val fileKeys = ConcurrentHashMap<Int, String>()
    /** Текущий максимальный приоритет активной загрузки для дедупликации повторных запросов. */
    private val inFlightDownloads = ConcurrentHashMap<Int, Int>()

    private fun fileFlow(fileId: Int): MutableStateFlow<FileState> {
        // Не очищаем всё разом: иначе живые экраны потеряют свои подписки на обновления.
        if (fileFlows.size > 8192) {
            fileFlows.entries.removeAll { it.value.subscriptionCount.value == 0 }
            fileKeys.keys.removeAll { it !in fileFlows.keys }
        }
        return fileFlows.getOrPut(fileId) { MutableStateFlow(FileState()) }
    }

    /**
     * Постоянный ключ файла для кэша путей. Числовой file.id живёт только до перезапуска TDLib,
     * поэтому хранить путь по нему между запусками нельзя — иначе аватарка другого файла
     * (например, сервисного чата Telegram) подставится под новым id.
     */
    private fun fileCacheKey(file: TdFile): String? =
        file.remote.uniqueId.takeIf { it.isNotEmpty() } ?: file.remote.id.takeIf { it.isNotEmpty() }

    private inline fun <T> Flow<T>.collectSafe(tag: String, crossinline block: suspend (T) -> Unit) {
        scope.launch(updateDispatcher) {
            try {
                collect { item ->
                    try {
                        block(item)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        noteCollectorError(tag, e)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppLog.e("ChatRepository", "collector[$tag] stream failed", e)
            }
        }
    }

    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()

    private val _archivedChats = MutableStateFlow<List<ChatItem>>(emptyList())
    val archivedChats: StateFlow<List<ChatItem>> = _archivedChats.asStateFlow()

    private val _folders = MutableStateFlow<List<ChatFolderItem>>(emptyList())
    val folders: StateFlow<List<ChatFolderItem>> = _folders.asStateFlow()

    private val _newMessages = MutableSharedFlow<MessageItem>(extraBufferCapacity = 64)
    val newMessages: SharedFlow<MessageItem> = _newMessages.asSharedFlow()

    /** Подписки нужно оформить до первого запроса, поэтому вызывается из AppContainer.start(). */
    /**
     * Последовательный диспетчер для всех обновлений TDLib. Библиотека отдаёт каждый тип
     * обновлений отдельным потоком, поэтому без ограничения обработчики разных типов
     * выполнялись параллельно и гонялись за одни и те же Map. Один поток убирает гонки
     * и делает порядок применения предсказуемым.
     */
    private val updateDispatcher = Dispatchers.Default.limitedParallelism(1)

    /**
     * Обновления чатов, пришедшие раньше `updateNewChat`. Раньше такие обновления
     * молча терялись (`map[chatId] ?: return`), и чат оставался с устаревшим состоянием.
     * Обработчики сериализованы, поэтому достаточно обычного LinkedHashMap.
     */
    private val pendingChatUpdates = LinkedHashMap<Long, MutableList<suspend () -> Unit>>()

    private fun bufferChatUpdate(chatId: Long, action: suspend () -> Unit) {
        val existing = pendingChatUpdates[chatId]
        if (existing == null) {
            if (pendingChatUpdates.size >= MAX_PENDING_CHAT_UPDATES) {
                // Патологический случай: чат так и не появился. Не растим память бесконечно.
                pendingChatUpdates.remove(pendingChatUpdates.keys.first())
            }
            pendingChatUpdates[chatId] = mutableListOf(action)
        } else {
            if (existing.size >= MAX_PENDING_UPDATES_PER_CHAT) existing.removeAt(0)
            existing += action
        }
    }

    /** Проигрывает отложенные обновления после появления чата в chatStates. */
    private suspend fun replayChatUpdates(chatId: Long) {
        val actions = pendingChatUpdates.remove(chatId) ?: return
        for (action in actions) {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                AppLog.e("ChatRepository", "pending chat update failed for $chatId", e)
            }
        }
    }

    private suspend fun applyChatPhoto(update: UpdateChatPhoto) {
        val avatar = update.photo?.small
        val avatarDone = avatar?.local?.isDownloadingCompleted == true
        val avatarPath = if (avatarDone) avatar.local.path.takeIf { it.isNotEmpty() } else null
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(
                avatarFileId = avatar?.id,
                avatarPath = avatarPath,
            ))
        }
        if (avatar != null) {
            track(avatar)
            if (!avatarDone) downloadAvatar(avatar.id)
            else if (avatarPath != null) scope.launch { preloadBitmap(avatarPath, AvatarBitmapSide) }
        }
        publish()
    }

    private suspend fun applyChatEmojiStatus(update: UpdateChatEmojiStatus) {
        val id = update.emojiStatus.customEmojiId()
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(emojiStatusId = id))
        }
        if (id != 0L) scope.launch { preloadCustomEmojis(listOf(id)) }
        publish()
    }

    private suspend fun applyChatLastMessage(update: UpdateChatLastMessage) {
        val lastItem = update.lastMessage?.toItem()
        if (lastItem != null && lastItem.emojis.isNotEmpty()) {
            scope.launch { preloadCustomEmojis(lastItem.emojis.map { it.id }) }
        }
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            val order = update.positions.firstOrNull { it.list is ChatListMain }?.order ?: state.order
            val folderOrders = update.positions
                .mapNotNull { p -> (p.list as? ChatListFolder)?.let { it.chatFolderId to p.order } }
                .toMap()
            map + (update.chatId to state.copy(
                lastMessage = lastItem,
                order = order,
                folderOrders = folderOrders,
                archiveOrder = update.positions.firstOrNull { it.list is ChatListArchive }?.order ?: 0L,
                pinnedLists = update.positions.filter { it.isPinned }.mapNotNull { pinKey(it.list) }.toSet(),
            ))
        }
        publish()
        if (update.lastMessage == null) backfillLastMessage(update.chatId)
    }

    private fun applyChatPosition(update: UpdateChatPosition) {
        val list = update.position.list
        if (list !is ChatListMain && list !is ChatListFolder && list !is ChatListArchive) return
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            val key = pinKey(list)
            val pinned = if (key == null) state.pinnedLists
            else if (update.position.isPinned) state.pinnedLists + key else state.pinnedLists - key
            val new = when (list) {
                is ChatListMain -> state.copy(order = update.position.order, pinnedLists = pinned)
                is ChatListArchive -> state.copy(archiveOrder = update.position.order)
                is ChatListFolder -> state.copy(
                    folderOrders = state.folderOrders + (list.chatFolderId to update.position.order),
                    pinnedLists = pinned,
                )
            }
            map + (update.chatId to new)
        }
        publish()
    }

    private fun applyChatDraft(update: UpdateChatDraftMessage) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(draftText = update.draftMessage.previewText()))
        }
        publish()
    }

    private fun applyChatNotificationSettings(update: UpdateChatNotificationSettings) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(muted = update.notificationSettings.muteFor > 0))
        }
        publish()
    }

    private fun applyChatReadInbox(update: UpdateChatReadInbox) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(unreadCount = update.unreadCount))
        }
        publish()
    }

    private fun applyChatUnreadMention(update: UpdateChatUnreadMentionCount) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(unreadMentionCount = update.unreadMentionCount))
        }
        publish()
    }

    private fun applyChatUnreadReaction(update: UpdateChatUnreadReactionCount) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(unreadReactionCount = update.unreadReactionCount))
        }
        publish()
    }

    private fun applyChatUnreadPollVote(update: UpdateChatUnreadPollVoteCount) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(unreadPollVoteCount = update.unreadPollVoteCount))
        }
        publish()
    }

    private fun updateChatState(chatId: Long, transform: (ChatState) -> ChatState) {
        chatStates.update { map ->
            val state = map[chatId] ?: return@update map
            map + (chatId to transform(state))
        }
        publish()
    }

    private suspend fun applyChatReadOutbox(update: UpdateChatReadOutbox) {
        chatStates.update { map ->
            val state = map[update.chatId] ?: return@update map
            map + (update.chatId to state.copy(lastReadOutboxId = update.lastReadOutboxMessageId))
        }
        publish()
        val at = now()
        _readEvents.tryEmit(ReadEvent(update.chatId, update.lastReadOutboxMessageId, at))
        if (settings.spyPrefs.value.saveReadDate) {
            io { spy.markRead(update.chatId, update.lastReadOutboxMessageId, at) }
        }
    }

    /**
     * Счётчик ошибок коллекторов. Упавший обработчик оставляет chatStates в неверном
     * состоянии навсегда: следующее обновление TDLib пришлёт, только когда что-то
     * изменится. Поэтому после серии ошибок перечитываем состояние с сервера.
     */
    private val collectorErrors = AtomicInteger(0)
    private val resyncScheduled = AtomicBoolean(false)
    private val resyncRunning = AtomicBoolean(false)
    private val resyncAgain = AtomicBoolean(false)
    private val lastResyncAt = AtomicLong(0L)

    private fun noteCollectorError(tag: String, error: Throwable) {
        AppLog.e("ChatRepository", "collector[$tag] error", error)
        if (collectorErrors.incrementAndGet() < COLLECTOR_ERRORS_BEFORE_RESYNC) return
        collectorErrors.set(0)
        val now = System.currentTimeMillis()
        val previous = lastResyncAt.get()
        if (now - previous < RESYNC_COOLDOWN_MS) return
        if (!lastResyncAt.compareAndSet(previous, now)) return
        requestFullResync()
    }

    /** Планирует ресинк на том же последовательном диспетчере, что и обновления. */
    private fun requestFullResync() {
        if (!resyncScheduled.compareAndSet(false, true)) return
        scope.launch(updateDispatcher) {
            resyncScheduled.set(false)
            fullResync()
        }
    }

    /**
     * Перечитывает состояние всех известных чатов через getChat и догружает списки.
     * Единственный способ восстановить пропущенное обновление: TDLib не повторяет его.
     */
    private suspend fun fullResync() {
        if (!resyncRunning.compareAndSet(false, true)) {
            resyncAgain.set(true)
            return
        }
        AppLog.w("ChatRepository", "full resync started after collector errors")
        try {
            do {
                resyncAgain.set(false)
                // Снимок ключей: во время обхода chatStates может пополниться извне.
                val ids = chatStates.value.keys.toList()
                for (id in ids) {
                    val chat = when (val result = runCatching { client.getChat(chatId = id) }.getOrNull()) {
                        is TdlResult.Success -> result.result
                        else -> continue
                    }
                    val state = chatStateOf(chat)
                    chatStates.update { it + (id to state) }
                    applyChatAssets(chat, state.lastMessage)
                }
                val lists = buildList {
                    add(ChatListMain())
                    add(ChatListArchive())
                    _folders.value.forEach { add(ChatListFolder(chatFolderId = it.id)) }
                }
                lists.forEach { list ->
                    // 404 — список закончился, это штатный ответ TDLib.
                    runCatching { client.loadChats(chatList = list, limit = RESYNC_CHAT_LIMIT) }
                }
                publish()
                chatStates.value.values.filter { it.lastMessage == null }.forEach { backfillLastMessage(it.id) }
                AppLog.i("ChatRepository", "full resync finished chats=${ids.size}")
            } while (resyncAgain.get())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLog.e("ChatRepository", "full resync failed", e)
        } finally {
            resyncRunning.set(false)
        }
    }

    /** Собирает состояние чата из DTO: используется и updateNewChat, и полным ресинком. */
    private fun chatStateOf(chat: Chat): ChatState {
        val order = chat.positions.firstOrNull { it.list is ChatListMain }?.order ?: 0L
        val folderOrders = chat.positions
            .mapNotNull { p -> (p.list as? ChatListFolder)?.let { it.chatFolderId to p.order } }
            .toMap()
        val archiveOrder = chat.positions.firstOrNull { it.list is ChatListArchive }?.order ?: 0L
        val avatar = chat.photo?.small
        val avatarDone = avatar?.local?.isDownloadingCompleted == true
        val avatarPath = if (avatarDone) avatar.local.path.takeIf { it.isNotEmpty() } else null
        return ChatState(
            id = chat.id,
            title = chat.displayTitle(),
            lastMessage = chat.lastMessage?.toItem(),
            unreadCount = chat.unreadCount,
            order = order,
            avatarFileId = avatar?.id,
            avatarPath = avatarPath,
            folderOrders = folderOrders,
            archiveOrder = archiveOrder,
            muted = chat.notificationSettings.muteFor > 0,
            pinnedLists = chat.positions.filter { it.isPinned }.mapNotNull { pinKey(it.list) }.toSet(),
            lastReadOutboxId = chat.lastReadOutboxMessageId,
            emojiStatusId = chat.emojiStatus.customEmojiId(),
            draftText = chat.draftMessage.previewText(),
            unreadMentionCount = chat.unreadMentionCount,
            unreadReactionCount = chat.unreadReactionCount,
            unreadPollVoteCount = chat.unreadPollVoteCount,
        )
    }

    /** Побочные эффекты состояния: догрузка аватара и предзагрузка кастомных эмодзи. */
    private fun applyChatAssets(chat: Chat, lastMessage: MessageItem?) {
        val avatar = chat.photo?.small
        val avatarDone = avatar?.local?.isDownloadingCompleted == true
        val avatarPath = if (avatarDone) avatar.local.path.takeIf { it.isNotEmpty() } else null
        if (avatar != null) {
            track(avatar)
            if (!avatarDone) downloadAvatar(avatar.id)
            else if (avatarPath != null) scope.launch { preloadBitmap(avatarPath, AvatarBitmapSide) }
        }
        val ids = buildList {
            val status = chat.emojiStatus.customEmojiId()
            if (status != 0L) add(status)
            lastMessage?.emojis?.forEach { add(it.id) }
        }
        if (ids.isNotEmpty()) scope.launch { preloadCustomEmojis(ids) }
    }

    fun start() {
        AppLog.section("Chat", "repository started")
        client.userUpdates.collectSafe("userUpdates") { update ->
            val user = update.user
            if (_ownUserId.value == 0L) refreshOwnPremium()
            if (user.id == _ownUserId.value) _ownPremium.value = user.isPremium
        }
        scope.launch(updateDispatcher) {
            telegram.authState.filterNotNull().collect { state ->
                when (state) {
                    is AuthorizationStateReady -> refreshOwnPremium()
                    is AuthorizationStateClosed -> {
                        _ownUserId.value = 0L
                        _ownPremium.value = null
                    }
                    else -> Unit
                }
            }
        }
        client.savedMessagesTopicUpdates.collectSafe("savedTopics") { update ->
            savedTopicRaw[update.topic.id] = update.topic
            _savedTopicsVersion.value++
        }
        client.chatFoldersUpdates.collectSafe("chatFolders") { update ->
            _folders.value = update.chatFolders.orEmpty().filterNotNull().map {
                ChatFolderItem(id = it.id, title = it.name.text.text)
            }
        }
        client.newChatUpdates.collectSafe("newChat") { update ->
            if (_ownUserId.value == 0L) runCatching { _ownUserId.value = client.getMe().getOrThrow().id }
            val chat = update.chat
            cloudDraftOf(chat.id, chat.draftMessage)
            val state = chatStateOf(chat)
            chatStates.update { it + (chat.id to state) }
            replayChatUpdates(chat.id)
            applyChatAssets(chat, state.lastMessage)
            publish()
            if (chat.lastMessage == null) backfillLastMessage(chat.id)
        }
        client.chatPhotoUpdates.collectSafe("chatPhoto") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatPhoto(update) }
                return@collectSafe
            }
            applyChatPhoto(update)
        }
        client.chatEmojiStatusUpdates.collectSafe("chatEmojiStatus") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatEmojiStatus(update) }
                return@collectSafe
            }
            applyChatEmojiStatus(update)
        }
        // Любое обновление файла: сначала запоминаем состояние (для медиа), затем обрабатываем аватарки.
        client.fileUpdates.collectSafe("fileUpdates") { update ->
            val file = update.file
            track(file)
            if (!file.local.isDownloadingCompleted) return@collectSafe
            inFlightDownloads.remove(file.id)
            val path = file.local.path.takeIf { it.isNotEmpty() } ?: return@collectSafe
            pendingSaves.remove(file.id)?.let { copyAttachment(path, it) }
            var changed = false
            chatStates.update { map ->
                map.mapValues { (_, state) ->
                    if (state.avatarFileId == file.id && state.avatarPath != path) {
                        changed = true
                        state.copy(avatarPath = path)
                    } else state
                }
            }
            if (changed) {
                scope.launch { preloadBitmap(path, AvatarBitmapSide) }
                publish()
            }
        }
        client.chatLastMessageUpdates.collectSafe("chatLastMessage") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatLastMessage(update) }
                return@collectSafe
            }
            applyChatLastMessage(update)
        }
        client.chatPositionUpdates.collectSafe("chatPosition") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatPosition(update) }
                return@collectSafe
            }
            applyChatPosition(update)
        }
        client.chatDraftMessageUpdates.collectSafe("chatDraft") { update ->
            cloudDraftOf(update.chatId, update.draftMessage)
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatDraft(update) }
                return@collectSafe
            }
            applyChatDraft(update)
        }
        client.chatNotificationSettingsUpdates.collectSafe("chatNotifSettings") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatNotificationSettings(update) }
                return@collectSafe
            }
            applyChatNotificationSettings(update)
        }
        client.chatReadInboxUpdates.collectSafe("chatReadInbox") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatReadInbox(update) }
                return@collectSafe
            }
            applyChatReadInbox(update)
        }
        client.chatUnreadMentionCountUpdates.collectSafe("chatUnreadMention") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatUnreadMention(update) }
                return@collectSafe
            }
            applyChatUnreadMention(update)
        }
        client.chatUnreadReactionCountUpdates.collectSafe("chatUnreadReaction") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatUnreadReaction(update) }
                return@collectSafe
            }
            applyChatUnreadReaction(update)
        }
        client.chatUnreadPollVoteCountUpdates.collectSafe("chatUnreadPollVote") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatUnreadPollVote(update) }
                return@collectSafe
            }
            applyChatUnreadPollVote(update)
        }
        client.newMessageUpdates.collectSafe("newMessage") { update ->
            // Изменение цены платных сообщений приходит служебным сообщением — кэш надо сбросить.
            if (update.message.content is dev.g000sha256.tdl.dto.MessagePaidMessagePriceChanged) {
                paidStarsCache.remove(update.message.chatId)
            }
            val item = update.message.toItem()
            if (item.emojis.isNotEmpty() || item.reactions.any { it.customEmojiId != 0L }) {
                scope.launch { preloadCustomEmojisForMessages(listOf(item)) }
            }
            _newMessages.tryEmit(item)
            onSpyMessage(item)
        }
        client.messageInteractionInfoUpdates.collectSafe("interactionInfo") { update ->
            val reactions = update.interactionInfo.toReactions()
            val ceIds = reactions.mapNotNull { it.customEmojiId.takeIf { id -> id != 0L } }
            if (ceIds.isNotEmpty()) scope.launch { preloadCustomEmojis(ceIds) }
            _reactionEvents.tryEmit(
                ReactionEvent(
                    chatId = update.chatId,
                    messageId = update.messageId,
                    reactions = reactions,
                    viewCount = update.interactionInfo?.viewCount ?: 0,
                ),
            )
        }
        client.messageIsPinnedUpdates.collectSafe("messageIsPinned") { update ->
            _pinEvents.tryEmit(PinEvent(update.chatId, update.messageId, update.isPinned))
        }
        client.messageEditedUpdates.collectSafe("messageEdited") { update ->
            val markup = update.replyMarkup
            _replyMarkupEvents.tryEmit(
                ReplyMarkupEvent(
                    chatId = update.chatId,
                    messageId = update.messageId,
                    buttons = buttonsOf(markup),
                    replyKeyboard = replyKeyboardOf(markup),
                    removed = markup is ReplyMarkupRemoveKeyboard,
                ),
            )
        }
        client.chatReplyMarkupUpdates.collectSafe("chatReplyMarkup") { update ->
            val msg = update.replyMarkupMessage
            val markup = msg?.replyMarkup
            _chatReplyKeyboardEvents.tryEmit(
                ChatReplyKeyboardEvent(
                    chatId = update.chatId,
                    messageId = msg?.id ?: 0L,
                    keyboard = replyKeyboardOf(markup),
                    removed = msg == null || markup is ReplyMarkupRemoveKeyboard,
                ),
            )
        }
        client.messageSendSucceededUpdates.collectSafe("messageSendSucceeded") { update ->
            sentIdMap[update.oldMessageId] = update.message.id
            if (sentIdMap.size > 4096) sentIdMap.clear()
            val sent = update.message.toItem()
            _sendSucceeded.tryEmit(
                SendSucceededEvent(update.message.chatId, update.oldMessageId, sent),
            )
        }
        client.messageSendFailedUpdates.collectSafe("messageSendFailed") { update ->
            _sendFailed.tryEmit(
                SendFailedEvent(update.message.chatId, update.oldMessageId, update.message.toItem()),
            )
        }
        client.pollUpdates.collectSafe("pollUpdates") { update ->
            _pollEvents.tryEmit(PollEvent(update.poll.toItem()))
        }
        // Режим шпиона: удаление, правки, прочтение, онлайн.
        client.deleteMessagesUpdates.collectSafe("deleteMessages") { update ->
            if (!update.isPermanent || update.fromCache) return@collectSafe
            val ids = update.messageIds.toList()
            val own = ids.filter { selfDeleting.remove(it) }.toSet()
            val rest = ids.filterNot { it in own }
            val kept = if (settings.spyPrefs.value.saveDeleted && rest.isNotEmpty()) {
                io { spy.markDeleted(update.chatId, rest, now()) }
            } else emptySet()
            _deletions.tryEmit(DeleteEvent(update.chatId, kept, ids.toSet() - kept))
        }
        client.messageContentUpdates.collectSafe("messageContent") { update ->
            val content = update.newContent
            val text = bodyOf(content, isOutgoing = false)
            val paidAlbum = content.toPaidAlbum()
            val media = paidAlbum.firstOrNull() ?: content.toMedia()
            val locationItem = content.toLocationItem()
            val summary = (content as? MessagePoll)?.poll?.let { "📊 ${it.question.text}" }
                ?: locationItem?.let { locationSummary(it) } ?: summaryOf(text, media)
            val at = now()
            val old = io {
                spy.recordEdit(update.chatId, update.messageId, text, summary, at, settings.spyPrefs.value.saveEdits)
            }
            val newEmojis = emojisOf(content)
            if (newEmojis.isNotEmpty()) scope.launch { preloadCustomEmojis(newEmojis.map { it.id }) }
            _contentUpdates.tryEmit(
                ContentEvent(
                    update.chatId, update.messageId, text, media, mediaAlbum = paidAlbum, summary = summary, oldText = old, at = at,
                    poll = (content as? MessagePoll)?.poll?.toItem(),
                    newEmojis, linksOf(content),
                    location = locationItem,
                    styles = stylesOf(content),
                ),
            )
        }
        client.chatReadOutboxUpdates.collectSafe("chatReadOutbox") { update ->
            if (!chatStates.value.containsKey(update.chatId)) {
                bufferChatUpdate(update.chatId) { applyChatReadOutbox(update) }
                return@collectSafe
            }
            applyChatReadOutbox(update)
        }
        client.chatActionUpdates.collectSafe("chatAction") { update ->
            val userId = (update.senderId as? MessageSenderUser)?.userId ?: return@collectSafe
            if (userId == _ownUserId.value) return@collectSafe
            val allowed = when (chatKind(update.chatId)) {
                ChatKind.PRIVATE -> true
                ChatKind.GROUP -> true
                ChatKind.CHANNEL -> false
            }
            if (!allowed) return@collectSafe
            _typingEvents.tryEmit(TypingEvent(update.chatId, userId, actionLabel(update.action)))
        }
        client.userStatusUpdates.collectSafe("userStatus") { update ->
            if (!settings.spyPrefs.value.saveLastOnline) return@collectSafe
            when (val status = update.status) {
                is UserStatusOnline -> io { spy.setLastSeen(update.userId, now()) }
                is UserStatusOffline -> io { spy.setLastSeen(update.userId, status.wasOnline) }
                else -> Unit
            }
        }
        client.accentColorsUpdates.collectSafe("accentColors") { update ->
            _accentColors.value = update.colors.toList()
        }
        client.profileAccentColorsUpdates.collectSafe("profileAccentColors") { update ->
            _profileAccentColors.value = update.colors.toList()
        }
        client.availableMessageEffectsUpdates.collectSafe("messageEffects") { update ->
            _availableMessageEffects.value = (update.stickerEffectIds.toList() + update.reactionEffectIds.toList()).distinct()
        }
    }

    /** Реакция шпиона на новое сообщение: архив, «последний онлайн», сохранение вложений. */
    private suspend fun onSpyMessage(item: MessageItem) {
        val p = settings.spyPrefs.value
        val sender = item.senderUserId
        if (p.saveLastOnline && !item.isOutgoing && sender != null) {
            io { spy.setLastSeen(sender, item.date) }
        }
        archive(listOf(item))
        maybeSaveAttachment(item)
    }

    private suspend fun archive(items: List<MessageItem>) {
        val p = settings.spyPrefs.value
        if (items.isEmpty() || !(p.saveDeleted || p.saveEdits || p.saveReadDate)) return
        if (!p.saveInBots && chatMeta(items.first().chatId).isBot) return
        io { spy.upsert(items) }
    }

    /**
     * Команды ботов для подсказки по «/». В личном чате с ботом — его команды как есть;
     * в группах — команды всех ботов группы в виде «команда@бот» (так их понимает Telegram).
     */
    suspend fun botCommands(chatId: Long): List<Pair<String, String>> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        when (type) {
            is ChatTypePrivate -> {
                val user = client.getUser(userId = type.userId).getOrThrow()
                if (user.type !is UserTypeBot) return@runCatching emptyList()
                val full = client.getUserFullInfo(userId = type.userId).getOrThrow()
                full.botInfo?.commands?.map { it.command to it.description }.orEmpty()
            }
            is ChatTypeSupergroup -> {
                if (type.isChannel) return@runCatching emptyList()
                val full = client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow()
                groupBotCommands(full.botCommands.toList())
            }
            is ChatTypeBasicGroup -> {
                val full = client.getBasicGroupFullInfo(basicGroupId = type.basicGroupId).getOrThrow()
                groupBotCommands(full.botCommands.toList())
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    private suspend fun groupBotCommands(bots: List<dev.g000sha256.tdl.dto.BotCommands>): List<Pair<String, String>> =
        bots.flatMap { entry ->
            val username = (client.getUser(userId = entry.botUserId) as? TdlResult.Success)?.result
                ?.usernames?.activeUsernames?.firstOrNull() ?: return@flatMap emptyList()
            entry.commands.map { "${it.command}@$username" to it.description }
        }

    // ── Inline-боты ─────────────────────────────────────────────────────────────────────────────

    /** Вид inline-результата: нужен для иконки, когда у результата нет превью. */
    enum class InlineResultKind { ARTICLE, PHOTO, ANIMATION, VIDEO, DOCUMENT, AUDIO, VOICE, STICKER, LOCATION, VENUE, CONTACT, GAME }

    /** Один результат inline-запроса в виде, пригодном для карусели над композером. */
    data class InlineResultItem(
        val id: String,
        val title: String,
        val description: String,
        val thumbnailFileId: Int?,
        val kind: InlineResultKind,
        /** id запроса, к которому относится результат: у каждой страницы он свой. */
        val queryId: Long = 0L,
    )

    /** Кнопка под результатами: запуск бота с параметром или mini app. */
    data class InlineQueryButton(
        val text: String,
        val startParameter: String? = null,
        val webAppUrl: String? = null,
    )

    /** Страница inline-результатов; [nextOffset] пустой — продолжения нет. */
    data class InlineQueryPage(
        val queryId: Long,
        val items: List<InlineResultItem>,
        val nextOffset: String,
        val button: InlineQueryButton?,
    )

    /**
     * Username → id бота с включённым inline-режимом. null — адрес точно не такой бот (пользователь, канал,
     * несуществующий username, бот без inline-режима). Сетевые и прочие сбои пробрасываются, чтобы
     * вызывающий не запомнил временную ошибку как «не бот».
     */
    suspend fun resolveInlineBot(username: String): Long? {
        val clean = username.trim().removePrefix("@")
        if (clean.isEmpty()) return null
        val chat = when (val r = client.searchPublicChat(username = clean)) {
            is TdlResult.Success -> r.result
            // 400 USERNAME_NOT_OCCUPIED / USERNAME_INVALID: такого адреса нет — это не бот.
            is TdlResult.Failure -> if (r.code == 400) return null else throw TelegramException(r.code, r.message)
        }
        val type = chat.type as? ChatTypePrivate ?: return null
        val user = client.getUser(userId = type.userId).getOrThrow()
        val bot = user.type as? UserTypeBot ?: return null
        return type.userId.takeIf { bot.isInline }
    }

    /** Результаты inline-запроса. [offset] — значение [InlineQueryPage.nextOffset] предыдущей страницы. */
    suspend fun inlineQuery(
        botUserId: Long,
        chatId: Long,
        query: String,
        offset: String = "",
    ): InlineQueryPage {
        val result = client.getInlineQueryResults(
            botUserId = botUserId,
            chatId = chatId,
            userLocation = null,
            query = query,
            offset = offset,
        ).getOrThrow()
        val items = result.results.mapNotNull { it.toInlineItem() }
            .map { it.copy(queryId = result.inlineQueryId) }
        preloadAvatars(items.mapNotNull { it.thumbnailFileId })
        val buttonDto = result.button
        val button = when (val type = buttonDto?.type) {
            is InlineQueryResultsButtonTypeStartBot ->
                InlineQueryButton(buttonDto.text, startParameter = type.parameter)
            is InlineQueryResultsButtonTypeWebApp ->
                InlineQueryButton(buttonDto.text, webAppUrl = type.url)
            else -> null
        }
        return InlineQueryPage(
            queryId = result.inlineQueryId,
            items = items,
            nextOffset = result.nextOffset,
            button = button,
        )
    }

    private fun InlineQueryResult.toInlineItem(): InlineResultItem? = when (this) {
        is InlineQueryResultArticle -> InlineResultItem(
            id = id,
            title = title.ifBlank { description.ifBlank { tr("Статья") } },
            description = description,
            thumbnailFileId = thumbnail?.file?.id,
            kind = InlineResultKind.ARTICLE,
        )
        is InlineQueryResultPhoto -> InlineResultItem(
            id = id,
            title = title.ifBlank { tr("Фото") },
            description = description,
            thumbnailFileId = photo.sizes.minByOrNull { it.width }?.photo?.id,
            kind = InlineResultKind.PHOTO,
        )
        is InlineQueryResultAnimation -> InlineResultItem(
            id = id,
            title = title.ifBlank { tr("GIF") },
            description = "",
            thumbnailFileId = animation.thumbnail?.file?.id,
            kind = InlineResultKind.ANIMATION,
        )
        is InlineQueryResultVideo -> InlineResultItem(
            id = id,
            title = title.ifBlank { tr("Видео") },
            description = description,
            thumbnailFileId = video.thumbnail?.file?.id,
            kind = InlineResultKind.VIDEO,
        )
        is InlineQueryResultDocument -> InlineResultItem(
            id = id,
            title = title.ifBlank { document.fileName.ifBlank { tr("Документ") } },
            description = description,
            thumbnailFileId = document.thumbnail?.file?.id,
            kind = InlineResultKind.DOCUMENT,
        )
        is InlineQueryResultAudio -> InlineResultItem(
            id = id,
            title = listOf(audio.performer, audio.title).filter { it.isNotBlank() }.joinToString(" — ")
                .ifBlank { tr("Аудио") },
            description = "",
            thumbnailFileId = audio.albumCoverThumbnail?.file?.id,
            kind = InlineResultKind.AUDIO,
        )
        is InlineQueryResultVoiceNote -> InlineResultItem(
            id = id,
            title = title.ifBlank { tr("Голосовое") },
            description = "",
            thumbnailFileId = null,
            kind = InlineResultKind.VOICE,
        )
        is InlineQueryResultSticker -> InlineResultItem(
            id = id,
            title = sticker.emoji.ifBlank { tr("Стикер") },
            description = "",
            thumbnailFileId = sticker.thumbnail?.file?.id,
            kind = InlineResultKind.STICKER,
        )
        is InlineQueryResultLocation -> InlineResultItem(
            id = id,
            title = title.ifBlank { tr("Местоположение") },
            description = "",
            thumbnailFileId = thumbnail?.file?.id,
            kind = InlineResultKind.LOCATION,
        )
        is InlineQueryResultVenue -> InlineResultItem(
            id = id,
            title = venue.title.ifBlank { tr("Место") },
            description = venue.address,
            thumbnailFileId = thumbnail?.file?.id,
            kind = InlineResultKind.VENUE,
        )
        is InlineQueryResultContact -> InlineResultItem(
            id = id,
            title = "${contact.firstName} ${contact.lastName}".trim().ifBlank { contact.phoneNumber },
            description = contact.phoneNumber,
            thumbnailFileId = thumbnail?.file?.id,
            kind = InlineResultKind.CONTACT,
        )
        is InlineQueryResultGame -> InlineResultItem(
            id = id,
            title = game.title,
            description = game.description,
            thumbnailFileId = game.photo.sizes.minByOrNull { it.width }?.photo?.id,
            kind = InlineResultKind.GAME,
        )
    }

    /** Отправляет выбранный inline-результат; после успеха TDLib сам создаёт сообщение. */
    suspend fun sendInlineQueryResult(
        chatId: Long,
        queryId: Long,
        resultId: String,
        replyToId: Long? = null,
    ) {
        client.sendInlineQueryResultMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = replyToId?.let {
                InputMessageReplyToMessage(messageId = it, quote = null, checklistTaskId = 0, pollOptionId = "")
            } ?: threadReply(chatId),
            options = null,
            queryId = queryId,
            resultId = resultId,
            hideViaBot = false,
        ).getOrThrow()
    }

    /**
     * Запускает бота по кнопке inline-результатов. Если открыт личный чат этого бота — пишет
     * туда, иначе создаёт личный чат. Возвращает id чата, куда отправлен `/start`.
     */
    suspend fun startInlineBot(botUserId: Long, currentChatId: Long, parameter: String): Long {
        val current = runCatching { client.getChat(chatId = currentChatId).getOrThrow().type }.getOrNull()
        val target = if (current is ChatTypePrivate && current.userId == botUserId) {
            currentChatId
        } else {
            openPrivateChat(botUserId)
        }
        client.sendBotStartMessage(
            botUserId = botUserId,
            chatId = target,
            parameter = parameter,
        ).getOrThrow()
        return target
    }

    /** Участник чата для подсказки упоминания по «@». */
    data class MentionCandidate(val userId: Long, val name: String, val username: String?)

    /** Поиск участников группы по началу имени или username для упоминания. В личных чатах и каналах — пусто. */
    suspend fun searchMentions(chatId: Long, query: String): List<MentionCandidate> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        val isGroup = type is ChatTypeBasicGroup || (type is ChatTypeSupergroup && !type.isChannel)
        if (!isGroup) return@runCatching emptyList()
        val members = client.searchChatMembers(chatId = chatId, query = query, limit = 20, filter = null).getOrThrow()
        members.members.mapNotNull { m ->
            val userId = (m.memberId as? MessageSenderUser)?.userId ?: return@mapNotNull null
            val user = (client.getUser(userId = userId) as? TdlResult.Success)?.result ?: return@mapNotNull null
            if (user.type is dev.g000sha256.tdl.dto.UserTypeDeleted) return@mapNotNull null
            MentionCandidate(
                userId = userId,
                name = "${user.firstName} ${user.lastName}".trim().ifEmpty { user.usernames?.activeUsernames?.firstOrNull().orEmpty() },
                username = user.usernames?.activeUsernames?.firstOrNull(),
            )
        }
    }.getOrDefault(emptyList())

    private fun actionLabel(a: ChatAction): String? = when (a) {
        is ChatActionCancel -> null
        is ChatActionTyping -> tr("печатает")
        is ChatActionRecordingVoiceNote -> tr("записывает голосовое")
        is ChatActionRecordingVideoNote -> tr("записывает кружок")
        is ChatActionUploadingPhoto -> tr("отправляет фото")
        is ChatActionUploadingVideo -> tr("отправляет видео")
        is ChatActionUploadingDocument -> tr("отправляет файл")
        is ChatActionChoosingSticker -> tr("выбирает стикер")
        else -> tr("что-то делает")
    }

    /** Личный чат с ботом (для автоответчика и подобных функций). */
    suspend fun isBotChat(chatId: Long): Boolean = chatMeta(chatId).isBot

    private suspend fun chatMeta(chatId: Long): ChatMeta {
        metaCache[chatId]?.let { return it }
        val meta = runCatching {
            val type = client.getChat(chatId = chatId).getOrThrow().type
            val bot = type is ChatTypePrivate &&
                    client.getUser(userId = type.userId).getOrThrow().type is UserTypeBot
            ChatMeta(isBot = bot, isChannel = type is ChatTypeSupergroup && type.isChannel)
        }.getOrNull() ?: return ChatMeta(isBot = false, isChannel = false)
        metaCache[chatId] = meta
        return meta
    }

    private suspend fun maybeSaveAttachment(item: MessageItem) {
        val p = settings.spyPrefs.value
        val media = item.media ?: return
        if (!p.saveAttachments || item.isOutgoing) return
        if (media.size > MAX_AUTO_ATTACHMENT) return
        val limit = p.maxFolderBytes
        if (limit != null && media.size > limit) return
        val meta = chatMeta(item.chatId)
        if (meta.isBot && !p.saveInBots) return
        if (meta.isChannel && !p.attachmentsChannels) return
        // Сами ничего не качаем (иначе вложения всех чатов копятся в фоне и занимают память):
        // только запоминаем, что файл надо сохранить. Копия сделается, когда файл скачается
        // там, где сообщение реально просмотрено (автозагрузка в открытом чате или нажатие).
        if (pendingSaves.size > MAX_PENDING_SAVES) pendingSaves.clear()
        pendingSaves[media.fileId] = PendingSave(item.chatId, attachmentName(item, media))
    }

    private fun attachmentName(item: MessageItem, media: MediaItem): String {
        val ext = when (media.mimeType) {
            "image/jpeg" -> ".jpg"
            "image/png" -> ".png"
            "video/mp4" -> ".mp4"
            else -> ""
        }
        val base = media.name.ifEmpty { "${media.kind.name.lowercase()}_${item.id}$ext" }
        return "${item.id}_$base".replace(Regex("[\\\\/:*?\"<>|]"), "_")
    }

    private fun attachmentsRoot(): File {
        val folder = settings.spyPrefs.value.folderName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { SpyPrefs.DEFAULT_FOLDER }
        return File(context.getExternalFilesDir(null) ?: context.filesDir, folder)
    }

    private suspend fun copyAttachment(path: String, save: PendingSave) {
        io {
            runCatching {
                val src = File(path)
                if (!src.exists()) return@runCatching
                val root = attachmentsRoot()
                val dir = File(root, save.chatId.toString()).apply { mkdirs() }
                val dst = File(dir, save.name)
                if (!dst.exists()) src.copyTo(dst)
                pruneAttachments(root)
            }
        }
    }

    /** Если папка вложений больше лимита — удаляет самые старые файлы. */
    private fun pruneAttachments(root: File) {
        val limit = settings.spyPrefs.value.maxFolderBytes ?: return
        val files = root.walkTopDown().filter { it.isFile }.sortedBy { it.lastModified() }.toMutableList()
        var total = files.sumOf { it.length() }
        for (f in files) {
            if (total <= limit) break
            total -= f.length()
            f.delete()
        }
    }

    /** Сохранённые удалённые сообщения, правки и время прочтения чата. */
    suspend fun spySnapshot(chatId: Long): SpySnapshot = io {
        SpySnapshot(
            deleted = spy.deleted(chatId).map {
                MessageItem(
                    id = it.id,
                    chatId = it.chatId,
                    text = it.text.ifEmpty { it.summary },
                    isOutgoing = it.outgoing,
                    date = it.date,
                    summary = it.summary,
                    senderUserId = it.senderId.takeIf { id -> id != 0L },
                )
            },
            edits = spy.edits(chatId),
            readAt = spy.readTimes(chatId),
        )
    }

    @Volatile private var cachedBlockedIds: Set<Long>? = null
    @Volatile private var blockedCheckedAt = 0L

    /** Пользователи из чёрного списка (для фильтра «скрывать от пользователей в ЧС»), с кэшированием на 60 с. */
    suspend fun blockedUserIds(force: Boolean = false): Set<Long> {
        val now = System.currentTimeMillis()
        val cached = cachedBlockedIds
        if (!force && cached != null && now - blockedCheckedAt < 60_000L) return cached
        return runCatching {
            client.getBlockedMessageSenders(blockList = BlockListMain(), offset = 0, limit = 100).getOrThrow()
                .senders.mapNotNull { (it as? MessageSenderUser)?.userId }.toSet()
        }.getOrElse { cached ?: emptySet() }.also {
            cachedBlockedIds = it
            blockedCheckedAt = now
        }
    }

    suspend fun userName(userId: Long): String = runCatching {
        client.getUser(userId = userId).getOrThrow().let { "${it.firstName} ${it.lastName}".trim() }
    }.getOrNull().orEmpty().ifEmpty { "ID $userId" }

    /** Запускает фоновую загрузку аватарки; по готовности придёт updateFile. */
    private fun downloadAvatar(fileId: Int) = download(fileId, priority = 1)

    /** Предзагрузка списка аватарок чатов и историй одним проходом с дедупликацией. */
    fun preloadAvatars(fileIds: Collection<Int>) {
        if (fileIds.isEmpty()) return
        for (id in fileIds) {
            if (id != 0) download(id, priority = 2)
        }
    }

    /** Поток состояния файла (путь, прогресс) для UI: подписка изолирована по [fileId]. */
    fun fileState(fileId: Int): Flow<FileState> = fileFlow(fileId)

    suspend fun getLastReadOutboxMessageId(chatId: Long): Long = runCatching {
        client.getChat(chatId = chatId).getOrThrow().lastReadOutboxMessageId
    }.getOrDefault(0L)

    // ---- Память приложения: предупреждение и лимит автозагрузки ----

    @Volatile private var storageBytes = 0L
    @Volatile private var storageCheckedAt = 0L
    private val storageMutex = kotlinx.coroutines.sync.Mutex()
    private var warnShown = false
    private var capShown = false

    private val _storageAlert = MutableStateFlow<StorageAlert?>(null)
    val storageAlert: StateFlow<StorageAlert?> = _storageAlert.asStateFlow()

    fun dismissStorageAlert() { _storageAlert.value = null }

    /** Сколько места занимает приложение (файлы + база TDLib). Результат кэшируется на [STORAGE_TTL_MS]. */
    private suspend fun storageUsage(force: Boolean = false): Long = storageMutex.withLock {
        val nowMs = System.currentTimeMillis()
        if (force || nowMs - storageCheckedAt > STORAGE_TTL_MS) {
            val stats = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result
            if (stats != null) {
                storageBytes = stats.filesSize + stats.databaseSize
                storageCheckedAt = nowMs
                evaluateStorage(storageBytes)
            }
        }
        storageBytes
    }

    /** Показывает предупреждение один раз за превышение порога; после очистки снова становится активным. */
    private fun evaluateStorage(used: Long) {
        val prefs = settings.dataPrefs.value
        val warn = prefs.storageWarnBytes
        val cap = prefs.autoDownloadCapBytes
        val overCap = cap > 0 && used >= cap
        val overWarn = warn > 0 && used >= warn
        if (!overWarn) warnShown = false
        if (!overCap) capShown = false
        when {
            overCap && !capShown -> {
                capShown = true
                warnShown = true
                _storageAlert.value = StorageAlert(used, limitReached = true)
            }
            overWarn && !overCap && !warnShown -> {
                warnShown = true
                _storageAlert.value = StorageAlert(used, limitReached = false)
            }
        }
    }

    /** Проверить занятую память (и при необходимости показать предупреждение). */
    fun checkStorage() {
        scope.launch { storageUsage() }
    }

    /** Можно ли сейчас качать что-то само: false, если занято не меньше лимита автозагрузки. */
    private suspend fun autoDownloadAllowed(): Boolean {
        val cap = settings.dataPrefs.value.autoDownloadCapBytes
        val used = storageUsage()
        return cap <= 0 || used < cap
    }

    /** Автоматическая загрузка (без нажатия пользователя): уважает лимит памяти. Ручная — [download]. */
    fun autoDownload(fileId: Int, priority: Int = 8, size: Long = 0L) {
        // Файлы крупнее 50 МБ сами не качаются — только по нажатию пользователя.
        if (size > AUTO_DOWNLOAD_MAX_BYTES) return
        scope.launch {
            if (autoDownloadAllowed()) download(fileId, priority)
        }
    }

    /**
     * Удаляет кэшированные файлы (медиа можно скачать заново) и пересчитывает занятую память.
     * Возвращает, сколько байт освобождено (по статистике TDLib, не меньше 0).
     */
    suspend fun clearCache(categories: Set<CacheCategory> = CacheCategory.entries.toSet()): Long {
        // Выбраны все категории — полная очистка (в том числе типы вне списка: голосовые, стикеры и т.п.).
        val everything = categories.containsAll(CacheCategory.entries)
        if (categories.isEmpty()) return 0L
        val before = (client.getStorageStatisticsFast() as? TdlResult.Success)?.result?.let { it.filesSize + it.databaseSize } ?: 0L
        if (everything) {
            mediaPaths.clear()
            // Временные файлы самого приложения (черновики вложений, записи голосовых/кружков, скачанные обновления).
            // Состояние звонков (voip*) не трогаем.
            withContext(Dispatchers.IO) {
                runCatching {
                    context.cacheDir.listFiles().orEmpty()
                        .filter { !it.name.startsWith("voip") && !it.name.startsWith("spy_import") }
                        .forEach { it.deleteRecursively() }
                }
            }
        }
        client.optimizeStorage(
            size = 0L,
            ttl = 0,
            count = 0,
            immunityDelay = 0,
            // Пустой массив — все типы; иначе только выбранные категории.
            fileTypes = if (everything) emptyArray() else categories.flatMap { it.fileTypes() }.toTypedArray(),
            chatIds = longArrayOf(),
            excludeChatIds = longArrayOf(),
            returnDeletedFileStatistics = false,
            chatLimit = 0,
        ).getOrThrow()
        withContext(Dispatchers.IO) {
            if (everything) {
                fileKeys.clear()
                fileFlows.values.forEach { it.value = FileState() }
            } else {
                mediaPaths.pruneMissing()
                fileFlows.values.forEach { flow ->
                    val path = flow.value.path ?: return@forEach
                    if (!File(path).exists()) flow.value = FileState()
                }
            }
        }
        _storageAlert.value = null
        warnShown = false
        capShown = false
        val after = storageUsage(force = true)
        return (before - after).coerceAtLeast(0L)
    }

    /**
     * Сколько места занимает кэш каждой категории (по статистике TDLib).
     * Считает файлы по всем чатам сразу, поэтому может занять пару секунд.
     */
    suspend fun cacheSizes(): Map<CacheCategory, Long> {
        val stats = client.getStorageStatistics(chatLimit = 0).getOrThrow()
        val byType = stats.byChat.flatMap { chat -> chat.byFileType.map { it.fileType to it.size } }
        return CacheCategory.sizes(byType)
    }

    /** Запускает загрузку файла с дедупликацией; прогресс и путь придут через [fileState]. */
    fun download(fileId: Int, priority: Int = 8) {
        if (fileId == 0) return
        val current = fileFlow(fileId).value
        if (current.path != null) return
        val prevPriority = inFlightDownloads[fileId]
        if (prevPriority != null && prevPriority >= priority && current.active) return
        inFlightDownloads[fileId] = priority
        scope.launch {
            runCatching {
                val result = client.downloadFile(
                    fileId = fileId,
                    priority = priority,
                    offset = 0L,
                    limit = 0L,
                    synchronous = false,
                )
                if (result is TdlResult.Success) {
                    track(result.result)
                    if (result.result.local.isDownloadingCompleted) inFlightDownloads.remove(fileId)
                } else {
                    inFlightDownloads.remove(fileId)
                }
            }.onFailure {
                inFlightDownloads.remove(fileId)
            }
        }
    }

    /** Приостанавливает загрузку; скачанная часть сохраняется, [download] продолжит с неё. */
    fun pauseDownload(fileId: Int) {
        inFlightDownloads.remove(fileId)
        scope.launch {
            runCatching { client.cancelDownloadFile(fileId = fileId, onlyIfPending = false) }
        }
    }

    /** Запоминает состояние файла; не затирает уже известный путь устаревшими данными из старого сообщения. */
    private fun track(file: TdFile?) {
        if (file == null) return
        val key = fileCacheKey(file)
        val completedPath = if (file.local.isDownloadingCompleted) file.local.path.takeIf { it.isNotEmpty() } else null
        if (completedPath != null && key != null) mediaPaths.put(key, completedPath)
        // После перезапуска TDLib локальный путь берём из индекса по постоянному ключу файла.
        val path = completedPath ?: key?.let { mediaPaths.get(it) }
        val new = FileState(
            path = path,
            downloaded = file.local.downloadedSize,
            total = sizeOf(file),
            active = file.local.isDownloadingActive,
            uploaded = file.remote.uploadedSize,
            uploading = file.remote.isUploadingActive,
        )
        val flow = fileFlow(file.id)
        val old = flow.value
        val previousKey = if (key != null) fileKeys.put(file.id, key) else fileKeys[file.id]
        val sameFile = key == null || previousKey == null || previousKey == key
        // Если TDLib переиспользовал fileId под другой файл, старый путь обязательно сбрасываем.
        if (old != new && (!sameFile || new.path != null || old.path == null)) {
            flow.value = new
        }
    }

    private fun sizeOf(file: TdFile): Long = maxOf(file.size, file.expectedSize)

    /**
     * Просит TDLib подгрузить следующую порцию списка чатов (главного или папки [folderId]);
     * результаты придут через updateNewChat / updateChatPosition.
     * Возвращает false, когда все чаты списка загружены (TDLib отвечает ошибкой 404).
     */
    suspend fun loadChats(folderId: Int? = null, limit: Int = 50, archive: Boolean = false): Boolean {
        val list = when {
            archive -> ChatListArchive()
            folderId == null -> ChatListMain()
            else -> ChatListFolder(chatFolderId = folderId)
        }
        val result = client.loadChats(chatList = list, limit = limit)
        if (result is TdlResult.Failure) {
            if (result.code == 404) return false
            throw TelegramException(result.code, result.message)
        }
        // К этому моменту TDLib уже знает последние сообщения: добираем те, что пришли пустыми.
        chatStates.value.values.filter { it.lastMessage == null }.forEach { backfillLastMessage(it.id) }
        return true
    }

    suspend fun getChatTitle(chatId: Long): String =
        chatStates.value[chatId]?.title ?: client.getChat(chatId = chatId).getOrThrow().displayTitle()

    suspend fun getChatInfo(chatId: Long, viaThread: Boolean = false): ChatInfo = runCatching {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type
        val isChannel = (type as? ChatTypeSupergroup)?.isChannel == true
        val isGroup = type is ChatTypeBasicGroup || (type is ChatTypeSupergroup && !type.isChannel)
        // chat.permissions — это права «по умолчанию» для всех участников, а не ваши собственные.
        // В канале писать могут только создатель и админы с правом публикации, в группе — с учётом
        // вашего статуса (админ, ограничен, вышел, забанен).
        var notMember = false
        var paidStars = 0L
        var isBot = false
        val canSend = when (type) {
            is ChatTypeSupergroup -> {
                val sg = (client.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                val status = sg?.status
                // Админы и создатель пишут бесплатно, остальные платят за каждое сообщение.
                if (status !is ChatMemberStatusCreator && status !is ChatMemberStatusAdministrator) {
                    paidStars = sg?.paidMessageStarCount ?: 0L
                }
                notMember = isNotMember(status)
                canWriteAs(status, type.isChannel, chat.permissions.canSendBasicMessages, viaThread)
            }
            is ChatTypeBasicGroup -> {
                val status = (client.getBasicGroup(basicGroupId = type.basicGroupId) as? TdlResult.Success)?.result?.status
                notMember = isNotMember(status)
                canWriteAs(status, false, chat.permissions.canSendBasicMessages)
            }
            is ChatTypePrivate -> {
                val user = (client.getUser(userId = type.userId) as? TdlResult.Success)?.result
                isBot = user?.type is UserTypeBot
                paidStars = user?.paidMessageStarCount ?: 0L
                chat.permissions.canSendBasicMessages
            }
            else -> chat.permissions.canSendBasicMessages
        }
        val avatar = chat.photo?.small
        avatar?.let { prepareAvatar(it) }
        val statusId = chat.emojiStatus.customEmojiId()
        if (statusId != 0L) scope.launch { preloadCustomEmojis(listOf(statusId)) }
        paidStarsCache[chatId] = paidStars
        ChatInfo(
            title = chat.displayTitle(),
            canSendMessages = canSend,
            isChannel = isChannel,
            isGroup = isGroup,
            isBot = isBot,
            isSecret = type is ChatTypeSecret,
            avatarFileId = avatar?.id,
            canJoin = notMember && !canSend,
            canDeleteForAll = chat.canBeDeletedForAllUsers,
            paidMessageStars = paidStars,
            emojiStatusId = statusId,
            unreadMentions = chat.unreadMentionCount,
            unreadReactions = chat.unreadReactionCount,
            unreadPollVotes = chat.unreadPollVoteCount,
        )
    }.getOrDefault(ChatInfo(title = getChatTitle(chatId)))

    /** Вы не участник: вышли, ещё не вступали или ограничены без членства. Забаненным вступать нельзя. */
    private fun isNotMember(status: ChatMemberStatus?): Boolean = when (status) {
        is ChatMemberStatusLeft -> true
        is ChatMemberStatusRestricted -> !status.isMember
        is ChatMemberStatusCreator -> !status.isMember
        else -> false
    }

    private fun canWriteAs(status: ChatMemberStatus?, isChannel: Boolean, defaultCanSend: Boolean, viaThread: Boolean = false): Boolean = when (status) {
        null -> !isChannel && defaultCanSend
        is ChatMemberStatusCreator -> status.isMember
        is ChatMemberStatusAdministrator -> !isChannel || status.rights.canPostMessages
        is ChatMemberStatusMember -> !isChannel && defaultCanSend
        is ChatMemberStatusRestricted -> status.isMember && !isChannel && status.permissions.canSendBasicMessages
        // В комментариях к посту писать можно и не состоя в группе обсуждения.
        is ChatMemberStatusLeft -> viaThread && defaultCanSend
        is ChatMemberStatusBanned -> false
    }

    // ---------- Поиск ----------

    private suspend fun chatHit(chatId: Long): SearchChatHit? {
        val chat = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return null
        val avatar = chat.photo?.small
        avatar?.let { prepareAvatar(it) }
        val subtitle = when (val type = chat.type) {
            is ChatTypePrivate -> (client.getUser(userId = type.userId) as? TdlResult.Success)?.result
                ?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }.orEmpty()
            is ChatTypeSupergroup -> {
                val group = (client.getSupergroup(supergroupId = type.supergroupId) as? TdlResult.Success)?.result
                group?.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }
                    ?: if (type.isChannel) tr("Канал") else tr("Группа")
            }
            is ChatTypeBasicGroup -> tr("Группа")
            else -> ""
        }
        return SearchChatHit(chatId = chatId, title = chat.displayTitle(), subtitle = subtitle, avatarFileId = avatar?.id)
    }

    private suspend fun chatHits(ids: List<Long>): List<SearchChatHit> = coroutineScope {
        ids.distinct().map { id -> async { chatHit(id) } }.awaitAll().filterNotNull()
    }

    /** Быстрая часть поиска: уже известные чаты (searchChats) и контакты (searchContacts). */
    suspend fun searchPeopleLocal(query: String): PeopleSearch = coroutineScope {
        val q = query.trim()
        val chatIds = async {
            runCatching { client.searchChats(query = q, typeFilter = null, limit = 20).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        val contactIds = async {
            runCatching { client.searchContacts(query = q, limit = 20).getOrThrow().userIds.toList() }
                .getOrDefault(emptyList())
        }
        val chats = chatHits(chatIds.await())
        val contacts = chatHits(contactIds.await().mapNotNull { runCatching { openPrivateChat(it) }.getOrNull() })
        PeopleSearch(chats = chats, contacts = contacts, global = emptyList())
    }

    /** Серверная часть поиска: свои чаты через сервер (searchChatsOnServer) и публичные чаты по всему Telegram. */
    suspend fun searchPeopleRemote(query: String): PeopleSearch = coroutineScope {
        val q = query.trim()
        val serverIds = async {
            runCatching { client.searchChatsOnServer(query = q, typeFilter = null, limit = 20).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        val publicIds = async {
            runCatching { client.searchPublicChats(query = q, typeFilter = null).getOrThrow().chatIds.toList() }
                .getOrDefault(emptyList())
        }
        PeopleSearch(chats = chatHits(serverIds.await()), contacts = emptyList(), global = chatHits(publicIds.await()))
    }

    /** Поиск сообщений по всем чатам; для первой страницы передайте пустой [offset]. */
    suspend fun searchMessages(query: String, offset: String = "", limit: Int = 30): MessageSearchPage {
        val found = client.searchMessages(
            chatList = ChatListMain(),
            query = query.trim(),
            offset = offset,
            limit = limit,
            filter = SearchMessagesFilterEmpty(),
            chatTypeFilter = null,
            minDate = 0,
            maxDate = 0,
        ).getOrThrow()
        val hits = coroutineScope {
            found.messages.orEmpty().filterNotNull().map { message ->
                async {
                    val item = message.toItem()
                    val chat = (client.getChat(chatId = message.chatId) as? TdlResult.Success)?.result
                    val avatar = chat?.photo?.small
                    avatar?.let { prepareAvatar(it) }
                    val author = when {
                        item.isOutgoing -> tr("Вы")
                        message.chatId < 0 && item.senderUserId != null -> sender(item.senderUserId)?.name.orEmpty()
                        else -> ""
                    }
                    SearchMessageHit(
                        chatId = message.chatId,
                        messageId = message.id,
                        chatTitle = chat?.title.orEmpty(),
                        avatarFileId = avatar?.id,
                        author = author,
                        text = item.summary.ifEmpty { tr("Сообщение") },
                        date = message.date,
                    )
                }
            }.awaitAll()
        }
        return MessageSearchPage(hits = hits, nextOffset = found.nextOffset, total = found.totalCount)
    }

    /**
     * Поиск внутри чата (searchChatMessages): id от новых к старым. Для следующей страницы передайте
     * [fromMessageId] из [ChatSearchPage.nextFromMessageId]. TDLib может вернуть пустую порцию,
     * хотя результаты есть, поэтому пустые ответы с продолжением повторяем.
     */
    suspend fun searchInChat(chatId: Long, query: String, fromMessageId: Long = 0L, limit: Int = 50): ChatSearchPage {
        var from = fromMessageId
        var attempts = 0
        while (true) {
            val found = client.searchChatMessages(
                chatId = chatId,
                topicId = topicParam(chatId),
                query = query.trim(),
                senderId = null,
                fromMessageId = from,
                offset = 0,
                limit = limit,
                filter = SearchMessagesFilterEmpty(),
            ).getOrThrow()
            val ids = found.messages.orEmpty().filterNotNull().map { it.id }
            attempts++
            if (ids.isNotEmpty() || found.nextFromMessageId == 0L || attempts >= 3) {
                return ChatSearchPage(ids = ids, nextFromMessageId = found.nextFromMessageId, total = found.totalCount)
            }
            from = found.nextFromMessageId
        }
    }

    private data class ChatScopeEntry(
        val token: Long,
        val topicId: Int,
        val threadId: Long,
        var savedTopicId: Long,
        var savedTag: String,
    )

    private val openChatCounts = ConcurrentHashMap<Long, AtomicInteger>()
    private val scopeTokens = java.util.concurrent.atomic.AtomicLong(0L)
    private val chatScopeStacks = ConcurrentHashMap<Long, MutableList<ChatScopeEntry>>()

    private fun applyTopChatScope(chatId: Long) {
        val top = chatScopeStacks[chatId]?.lastOrNull()
        setActiveTopic(chatId, top?.topicId ?: 0)
        setActiveThread(chatId, top?.threadId ?: 0L)
        setActiveSavedTopic(chatId, top?.savedTopicId ?: 0L)
        setActiveSavedTag(chatId, top?.savedTag.orEmpty())
    }

    /** Регистрирует открытый экран чата с учётом вложенности тем/веток и открывает чат в TDLib при первой сессии. */
    fun pushChatScope(
        chatId: Long,
        topicId: Int = 0,
        threadId: Long = 0L,
        savedTopicId: Long = 0L,
        savedTag: String = "",
    ): Long {
        val token = scopeTokens.incrementAndGet()
        synchronized(chatScopeStacks) {
            val stack = chatScopeStacks.getOrPut(chatId) { mutableListOf() }
            stack.add(ChatScopeEntry(token, topicId, threadId, savedTopicId, savedTag))
            applyTopChatScope(chatId)
        }
        openChat(chatId)
        return token
    }

    fun updateSavedScope(chatId: Long, token: Long, savedTopicId: Long, savedTag: String) {
        synchronized(chatScopeStacks) {
            val stack = chatScopeStacks[chatId] ?: return
            val entry = stack.lastOrNull { it.token == token } ?: return
            entry.savedTopicId = savedTopicId
            entry.savedTag = savedTag
            if (stack.lastOrNull() === entry) applyTopChatScope(chatId)
        }
    }

    /** Снимает сессию экрана чата и возвращает фильтры предыдущей (если она ещё открыта). */
    fun popChatScope(chatId: Long, token: Long) {
        synchronized(chatScopeStacks) {
            val stack = chatScopeStacks[chatId]
            if (stack != null) {
                stack.removeAll { it.token == token }
                if (stack.isEmpty()) chatScopeStacks.remove(chatId)
                applyTopChatScope(chatId)
            }
        }
        closeChat(chatId)
    }

    /** Сообщает TDLib, что чат открыт (ускоряет синхронизацию каналов, ботов и статусов прочтения). */
    fun openChat(chatId: Long) {
        val count = openChatCounts.computeIfAbsent(chatId) { AtomicInteger(0) }.incrementAndGet()
        if (count == 1) {
            AppLog.d("ChatRepository", "openChat id=$chatId")
            scope.launch {
                runCatching { client.openChat(chatId = chatId) }
                    .onFailure { AppLog.w("ChatRepository", "openChat($chatId) failed", it) }
            }
        }
    }

    /** Сообщает TDLib, что чат закрыт, когда закрывается последний экран этого чата. */
    fun closeChat(chatId: Long) {
        val counter = openChatCounts[chatId] ?: return
        val count = counter.decrementAndGet()
        if (count <= 0) {
            openChatCounts.remove(chatId, counter)
            scope.launch {
                runCatching { client.closeChat(chatId = chatId) }
                    .onFailure { AppLog.w("ChatRepository", "closeChat($chatId) failed", it) }
            }
        }
    }

    /** Сбрасывает одноразовую reply-клавиатуру бота в чате. */
    suspend fun deleteReplyMarkup(chatId: Long, messageId: Long) {
        runCatching { client.deleteChatReplyMarkup(chatId = chatId, messageId = messageId) }
    }

    /** Быстрое локальное чтение кешированных сообщений TDLib для мгновенного открытия чата. */
    suspend fun loadLocalHistory(chatId: Long, limit: Int = 50): List<MessageItem> {
        if (topicOf(chatId) != 0 || threadOf(chatId) != 0L || savedTopicOf(chatId) != 0L || savedTagOf(chatId).isNotEmpty()) {
            return emptyList()
        }
        val page = client.getChatHistory(chatId = chatId, fromMessageId = 0L, offset = 0, limit = limit, onlyLocal = true)
        val result = (page as? TdlResult.Success)?.result?.messages.orEmpty()
            .filterNotNull()
            .map { it.toItem() }
            .sortedBy { it.id }
        if (result.isNotEmpty()) {
            archive(result)
            scope.launch { preloadHistoryAssets(result) }
        }
        return result
    }

    /** Последние сообщения чата в порядке от старых к новым. */
    suspend fun loadHistory(chatId: Long, limit: Int = 50): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = 0L, limit = limit).sortedBy { it.id }

    /** Сообщения старше [beforeMessageId] в порядке от старых к новым; пустой список — история закончилась. */
    suspend fun loadOlder(chatId: Long, beforeMessageId: Long, limit: Int = 40): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = beforeMessageId, limit = limit)
            .filter { it.id < beforeMessageId }
            .sortedBy { it.id }

    private suspend fun fetchHistory(chatId: Long, fromMessageId: Long, limit: Int): List<MessageItem> {
        // TDLib может сначала вернуть неполный локальный кусок (особенно в каналах) — повторяем, пока не наберётся нужное количество.
        // При offset = 0 сообщение fromMessageId входит в ответ, поэтому дубли отсекаем по id.
        var from = fromMessageId
        val collected = LinkedHashMap<Long, MessageItem>()
        var attempts = 0
        var emptyRetries = 0
        while (collected.size < limit && attempts < 6) {
            val pageLimit = (limit - collected.size + (if (from != 0L) 1 else 0)).coerceAtLeast(1)
            val topic = topicOf(chatId)
            val thread = threadOf(chatId)
            val savedTopic = savedTopicOf(chatId)
            val tag = savedTagOf(chatId)
            if (tag.isNotEmpty()) {
                val found = client.searchSavedMessages(
                    savedMessagesTopicId = savedTopic, tag = ReactionTypeEmoji(emoji = tag), query = "",
                    fromMessageId = from, offset = 0, limit = pageLimit,
                ).getOrThrow()
                val msgs = found.messages.orEmpty().filterNotNull()
                val news = msgs.filter { it.id != fromMessageId && !collected.containsKey(it.id) }
                if (news.isEmpty()) break
                news.forEach { collected[it.id] = it.toItem() }
                from = msgs.last().id
                attempts++
                continue
            }
            val page = when {
                thread != 0L -> client.getMessageThreadHistory(chatId = chatId, messageId = thread, fromMessageId = from, offset = 0, limit = pageLimit)
                topic != 0 -> client.getForumTopicHistory(chatId = chatId, forumTopicId = topic, fromMessageId = from, offset = 0, limit = pageLimit)
                savedTopic != 0L -> client.getSavedMessagesTopicHistory(savedMessagesTopicId = savedTopic, fromMessageId = from, offset = 0, limit = pageLimit)
                else -> client.getChatHistory(chatId = chatId, fromMessageId = from, offset = 0, limit = pageLimit, onlyLocal = false)
            }
            val batch = page.getOrThrow().messages.orEmpty().filterNotNull()
            val fresh = batch.filter { it.id != fromMessageId && !collected.containsKey(it.id) }
            if (fresh.isEmpty()) {
                // В каналах первый удалённый запрос при открытии иногда возвращает 0 до подтягивания чанков с сервера.
                if (fromMessageId == 0L && collected.isEmpty() && emptyRetries < 1) {
                    emptyRetries++
                    attempts++
                    delay(120)
                    continue
                }
                break
            }
            emptyRetries = 0
            fresh.forEach { collected[it.id] = it.toItem() }
            if (batch.size < pageLimit) break
            from = batch.last().id
            attempts++
        }
        val result = collected.values.toList()
        archive(result)
        scope.launch { preloadHistoryAssets(result) }
        return result
    }

    fun incomingFor(chatId: Long): Flow<MessageItem> = newMessages.filter {
        val thread = threadOf(chatId)
        it.chatId == chatId && when {
            thread != 0L -> it.threadId == thread || it.reply?.messageId == thread
            savedTagOf(chatId).isNotEmpty() -> false
            savedTopicOf(chatId) != 0L -> it.savedTopicId == savedTopicOf(chatId)
            else -> topicOf(chatId) == 0 || it.topicId == topicOf(chatId)
        }
    }

    // ---- Хэштеги ----

    /** Подсказки хэштегов по началу [prefix] (без «#»); пустой префикс — недавние. Теги возвращаются без «#». */
    suspend fun searchHashtags(prefix: String, limit: Int = 10): List<String> =
        client.searchHashtags(prefix = prefix, limit = limit).getOrThrow().hashtags.orEmpty().filterNotNull()

    /** Убирает хэштег из недавних. */
    suspend fun removeRecentHashtag(hashtag: String) {
        client.removeRecentHashtag(hashtag = hashtag).getOrThrow()
    }

    // ---- Instant View ----

    private val instantViewCache = ConcurrentHashMap<String, InstantViewPage>()

    /** Уже загруженная статья Instant View для [url] (без запроса). */
    fun cachedInstantView(url: String): InstantViewPage? = instantViewCache[url]

    /**
     * Instant View страницы: при [onlyLocal] только из кэша TDLib (быстро, без сети), иначе с загрузкой.
     * Возвращает null, если у страницы нет Instant View.
     */
    suspend fun loadInstantView(url: String, onlyLocal: Boolean): InstantViewPage? {
        instantViewCache[url]?.let { return it }
        val iv = client.getWebPageInstantView(url = url, onlyLocal = onlyLocal).okOrNull() ?: return null
        val page = mapInstantView(url, iv)
        if (page.blocks.isEmpty()) return null
        if (instantViewCache.size > 30) instantViewCache.clear()
        instantViewCache[url] = page
        return page
    }

    // ---- Избранное по темам ----

    private val savedTopicRaw = ConcurrentHashMap<Long, SavedMessagesTopic>()
    private val _savedTopicsVersion = MutableStateFlow(0)

    /** Растёт при каждом обновлении тем «Избранного» от TDLib. */
    val savedTopicsVersion: StateFlow<Int> = _savedTopicsVersion.asStateFlow()

    private val activeSavedTopics = ConcurrentHashMap<Long, Long>()

    /** Тема «Избранного», открытая сейчас в чате [chatId] (0 — все сообщения): из неё грузится история. */
    fun setActiveSavedTopic(chatId: Long, topicId: Long) {
        if (topicId == 0L) activeSavedTopics.remove(chatId) else activeSavedTopics[chatId] = topicId
    }

    private fun savedTopicOf(chatId: Long): Long = activeSavedTopics[chatId] ?: 0L

    private val activeSavedTags = ConcurrentHashMap<Long, String>()

    /** Тег (эмодзи), по которому фильтруется «Избранное» в чате [chatId]; пусто — без фильтра. */
    fun setActiveSavedTag(chatId: Long, emoji: String) {
        if (emoji.isEmpty()) activeSavedTags.remove(chatId) else activeSavedTags[chatId] = emoji
    }

    private fun savedTagOf(chatId: Long): String = activeSavedTags[chatId] ?: ""

    /** Теги «Избранного» (обычные эмодзи-теги; премиум-эмодзи пропускаем). */
    suspend fun savedTags(): List<SavedTagItem> =
        client.getSavedMessagesTags(savedMessagesTopicId = 0L).getOrThrow().tags.orEmpty().filterNotNull()
            .mapNotNull { t ->
                (t.tag as? ReactionTypeEmoji)?.let { SavedTagItem(it.emoji, t.label, t.count) }
            }

    suspend fun setSavedTopicPinned(topicId: Long, pinned: Boolean) {
        client.toggleSavedMessagesTopicIsPinned(savedMessagesTopicId = topicId, isPinned = pinned).getOrThrow()
    }

    /** Переименовывает тег «Избранного»; пустая подпись — сбросить название. */
    suspend fun setSavedTagLabel(emoji: String, label: String) {
        client.setSavedMessagesTagLabel(ReactionTypeEmoji(emoji), label).getOrThrow()
    }

    /** Чат [chatId] — «Избранное» (личный чат с самим собой, его id равен id пользователя). */
    suspend fun isSavedMessages(chatId: Long): Boolean {
        if (_ownUserId.value == 0L) runCatching { _ownUserId.value = client.getMe().getOrThrow().id }
        return _ownUserId.value != 0L && chatId == _ownUserId.value
    }

    /** Просит TDLib подгрузить темы «Избранного»; сами темы приходят обновлениями, см. [savedTopicsVersion]. */
    suspend fun requestSavedTopics() {
        // Когда темы закончились, TDLib отвечает ошибкой 404 — это нормальный конец цикла.
        repeat(5) {
            if (runCatching { client.loadSavedMessagesTopics(limit = 100).getOrThrow() }.isFailure) return
        }
    }

    suspend fun savedTopics(): List<SavedTopicItem> =
        savedTopicRaw.values.sortedByDescending { it.order }.map { t ->
            val last = t.lastMessage?.toItem()
            val type = t.type
            SavedTopicItem(
                id = t.id,
                kind = when (type) {
                    is SavedMessagesTopicTypeMyNotes -> SavedTopicKind.NOTES
                    is SavedMessagesTopicTypeAuthorHidden -> SavedTopicKind.HIDDEN
                    else -> SavedTopicKind.CHAT
                },
                sourceChatId = (type as? SavedMessagesTopicTypeSavedFromChat)?.chatId ?: 0L,
                title = (type as? SavedMessagesTopicTypeSavedFromChat)
                    ?.let { runCatching { getChatTitle(it.chatId) }.getOrDefault("") }.orEmpty(),
                isPinned = t.isPinned,
                order = t.order,
                lastText = last?.summary.orEmpty(),
                lastDate = last?.date ?: 0,
            )
        }

    // ---- Форумы (группы с темами) ----

    private val forumCache = java.util.concurrent.ConcurrentHashMap<Long, Boolean>()
    private val activeTopics = java.util.concurrent.ConcurrentHashMap<Long, Int>()

    /** Тема, открытая сейчас в чате [chatId] (0 — без темы): в неё идут отправка и загрузка истории. */
    fun setActiveTopic(chatId: Long, topicId: Int) {
        if (topicId == 0) activeTopics.remove(chatId) else activeTopics[chatId] = topicId
    }

    private fun topicOf(chatId: Long): Int = activeTopics[chatId] ?: 0

    private val activeThreads = ConcurrentHashMap<Long, Long>()

    /** Ветка комментариев, открытая сейчас в чате [chatId] (0 — без ветки): в неё идут отправка и загрузка истории. */
    fun setActiveThread(chatId: Long, threadId: Long) {
        if (threadId == 0L) activeThreads.remove(chatId) else activeThreads[chatId] = threadId
    }

    private fun threadOf(chatId: Long): Long = activeThreads[chatId] ?: 0L

    /** Чат обсуждения и id ветки для комментариев к посту; null — комментарии недоступны. */
    suspend fun openCommentThread(channelChatId: Long, postId: Long): Pair<Long, Long>? = runCatching {
        val info = client.getMessageThread(chatId = channelChatId, messageId = postId).getOrThrow()
        info.chatId to info.messageThreadId
    }.getOrNull()

    private fun threadReply(chatId: Long): InputMessageReplyToMessage? =
        threadOf(chatId).takeIf { it != 0L }?.let {
            InputMessageReplyToMessage(messageId = it, quote = null, checklistTaskId = 0, pollOptionId = "")
        }

    private fun topicParam(chatId: Long): MessageTopic? {
        val thread = threadOf(chatId)
        if (thread != 0L) return MessageTopicThread(messageThreadId = thread)
        return topicOf(chatId).takeIf { it != 0 }?.let { MessageTopicForum(forumTopicId = it) }
    }

    suspend fun isForum(chatId: Long): Boolean {
        forumCache[chatId]?.let { return it }
        val forum = runCatching {
            val type = client.getChat(chatId = chatId).getOrThrow().type
            type is ChatTypeSupergroup && client.getSupergroup(supergroupId = type.supergroupId).getOrThrow().isForum
        }.getOrNull() ?: return false
        forumCache[chatId] = forum
        return forum
    }

    suspend fun forumTopicName(chatId: Long, topicId: Int): String =
        runCatching { client.getForumTopic(chatId = chatId, forumTopicId = topicId).getOrThrow().info.name }.getOrDefault("")

    suspend fun loadForumTopics(chatId: Long): List<ForumTopicItem> {
        val result = client.getForumTopics(
            chatId = chatId,
            query = "",
            offsetDate = 0,
            offsetMessageId = 0L,
            offsetForumTopicId = 0,
            limit = 100,
        ).getOrThrow()
        return result.topics.orEmpty().filterNotNull().map { t ->
            val last = t.lastMessage?.toItem()
            ForumTopicItem(
                id = t.info.forumTopicId,
                name = t.info.name,
                color = t.info.icon.color,
                isGeneral = t.info.isGeneral,
                isClosed = t.info.isClosed,
                isPinned = t.isPinned,
                unread = t.unreadCount,
                lastSender = last?.senderKey?.let { runCatching { sender(it)?.name }.getOrNull() }.orEmpty(),
                lastText = last?.summary.orEmpty(),
                lastDate = last?.date ?: 0,
            )
        }
    }

    /** Можно ли создавать темы в этом форуме. */
    suspend fun canCreateForumTopics(chatId: Long): Boolean = runCatching {
        client.getChat(chatId = chatId).getOrThrow().permissions.canCreateTopics
    }.getOrDefault(false)

    /** Создаёт тему форума с названием и цветом значка; возвращает id новой темы. */
    suspend fun createForumTopic(chatId: Long, name: String, color: Int): Int =
        client.createForumTopic(
            chatId = chatId,
            name = name,
            isNameImplicit = false,
            icon = ForumTopicIcon(color = color, customEmojiId = 0L),
        ).getOrThrow().forumTopicId

    /** Переименовывает тему форума. */
    suspend fun editForumTopic(chatId: Long, topicId: Int, name: String) {
        client.editForumTopic(
            chatId = chatId,
            forumTopicId = topicId,
            name = name,
            editIconCustomEmoji = false,
            iconCustomEmojiId = 0L,
        ).getOrThrow()
    }

    /** Удаляет тему форума (кроме General). */
    suspend fun deleteForumTopic(chatId: Long, topicId: Int) {
        client.deleteForumTopic(chatId = chatId, forumTopicId = topicId).getOrThrow()
    }

    /** Закрывает или открывает тему форума для новых сообщений. */
    suspend fun setForumTopicClosed(chatId: Long, topicId: Int, closed: Boolean) {
        client.toggleForumTopicIsClosed(chatId = chatId, forumTopicId = topicId, isClosed = closed).getOrThrow()
    }

    /** Закрепляет или открепляет тему форума. */
    suspend fun setForumTopicPinned(chatId: Long, topicId: Int, pinned: Boolean) {
        client.toggleForumTopicIsPinned(chatId = chatId, forumTopicId = topicId, isPinned = pinned).getOrThrow()
    }

    /** Отправляет в чат статус «печатает…» (с учётом темы форума). */
    suspend fun sendTyping(chatId: Long, cancel: Boolean = false) {
        runCatching {
            client.sendChatAction(
                chatId = chatId,
                topicId = topicParam(chatId),
                businessConnectionId = "",
                action = if (cancel) ChatActionCancel() else ChatActionTyping(),
            ).getOrThrow()
        }.onFailure { AppLog.w("ChatRepository", "sendTyping failed chat=$chatId cancel=$cancel", it) }
    }

    suspend fun sendText(
        chatId: Long,
        rawText: String,
        replyToId: Long? = null,
        /** Упоминания людей без username: текст «@Имя» → id пользователя. */
        mentions: Map<String, Long> = emptyMap(),
        /** Премиум-эмодзи в тексте (offset/length в символах [rawText]). */
        customEmojis: List<CustomEmojiSpan> = emptyList(),
        /** Форматирование фрагментов (жирный, курсив, код, спойлер и т.д.). */
        styles: List<StyleSpan> = emptyList(),
        /** Отложенная отправка; null — отправить сразу. */
        schedule: SendSchedule? = null,
        /** Цитата фрагмента исходного сообщения. */
        replyQuote: String? = null,
        /** Отправка без звука (без уведомления собеседнику). */
        silent: Boolean = false,
        /** Эффект сообщения (id из availableMessageEffects); 0 — без эффекта. */
        effectId: Long = 0L,
    ) {
        val text = rawText
        val formatted = buildFormattedText(text, mentions, customEmojis, styles)
        val quoteObj = replyQuote?.trim()?.takeIf { it.isNotEmpty() }?.let { q ->
            InputTextQuote(text = FormattedText(text = q, entities = emptyArray()), position = 0)
        }
        val paidStars = chatPaidStars(chatId)
        val baseOptions = schedule?.toSendOptions()
        val sendOptions = if (baseOptions != null || silent || paidStars > 0L || effectId != 0L) {
            MessageSendOptions(
                suggestedPostInfo = baseOptions?.suggestedPostInfo,
                disableNotification = baseOptions?.disableNotification ?: silent,
                fromBackground = baseOptions?.fromBackground ?: false,
                protectContent = baseOptions?.protectContent ?: false,
                allowPaidBroadcast = baseOptions?.allowPaidBroadcast ?: false,
                paidMessageStarCount = if (paidStars > 0L) paidStars else (baseOptions?.paidMessageStarCount ?: 0L),
                updateOrderOfInstalledStickerSets = baseOptions?.updateOrderOfInstalledStickerSets ?: false,
                schedulingState = baseOptions?.schedulingState,
                effectId = if (effectId != 0L) effectId else (baseOptions?.effectId ?: 0L),
                sendingId = baseOptions?.sendingId ?: 0,
                onlyPreview = baseOptions?.onlyPreview ?: false,
            ).withUniqueSendingId()
        } else null
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = replyToId?.let { InputMessageReplyToMessage(messageId = it, quote = quoteObj, checklistTaskId = 0, pollOptionId = "") }
                ?: threadReply(chatId),
            options = sendOptions,
            replyMarkup = null,
            inputMessageContent = InputMessageText(
                text = formatted,
                linkPreviewOptions = null,
                clearDraft = true,
            ),
        ).getOrThrow()
    }

    private fun buildFormattedText(
        rawText: String,
        mentions: Map<String, Long>,
        customEmojis: List<CustomEmojiSpan>,
        styles: List<StyleSpan>,
    ): FormattedText {
        var finalText = rawText
        val outStyles = ArrayList(styles)
        var finalEmojis = customEmojis
        if (styles.isEmpty()) {
            val parsed = parseInlineMarkdownMapped(rawText, customEmojis)
            finalText = parsed.text
            outStyles.addAll(parsed.styles)
            finalEmojis = parsed.emojis
        }
        val base = mentionEntities(finalText, mentions)
        val emojiEntities = finalEmojis.mapNotNull { e ->
            if (e.offset >= 0 && e.length > 0 && e.offset + e.length <= finalText.length) {
                TextEntity(offset = e.offset, length = e.length, type = TextEntityTypeCustomEmoji(customEmojiId = e.id))
            } else null
        }
        val styleEntities = outStyles.mapNotNull { s ->
            if (s.offset < 0 || s.length <= 0 || s.offset + s.length > finalText.length) return@mapNotNull null
            val type = when (s.kind) {
                StyleKind.BOLD -> TextEntityTypeBold()
                StyleKind.ITALIC -> TextEntityTypeItalic()
                StyleKind.UNDERLINE -> TextEntityTypeUnderline()
                StyleKind.STRIKETHROUGH -> TextEntityTypeStrikethrough()
                StyleKind.CODE -> TextEntityTypeCode()
                StyleKind.SPOILER -> TextEntityTypeSpoiler()
                StyleKind.QUOTE -> TextEntityTypeBlockQuote()
            }
            TextEntity(offset = s.offset, length = s.length, type = type)
        }
        val entities = (base.toList() + emojiEntities + styleEntities).sortedBy { it.offset }.toTypedArray()
        return FormattedText(text = finalText, entities = entities)
    }

    private class MappedMarkdown(
        val text: String,
        val styles: List<StyleSpan>,
        val emojis: List<CustomEmojiSpan>,
    )

    private fun parseInlineMarkdownMapped(
        src: String,
        customEmojis: List<CustomEmojiSpan> = emptyList(),
    ): MappedMarkdown {
        val hasQuotes = src.startsWith("> ") || src.contains("\n> ")
        if (!hasQuotes && !src.contains("**") && !src.contains("__") && !src.contains("++") &&
            !src.contains("~~") && !src.contains("||") && !src.contains('`')
        ) {
            return MappedMarkdown(src, emptyList(), customEmojis)
        }
        val sb = StringBuilder(src.length)
        val spans = ArrayList<StyleSpan>()
        val srcToOut = IntArray(src.length + 1)
        val rules = listOf(
            "**" to StyleKind.BOLD,
            "__" to StyleKind.ITALIC,
            "++" to StyleKind.UNDERLINE,
            "~~" to StyleKind.STRIKETHROUGH,
            "||" to StyleKind.SPOILER,
        )

        fun emitMappedRange(from: Int, to: Int) {
            val lineStart = sb.length
            var isLineStart = from == 0 || src[from - 1] == '\n'
            var quoteLineStart = -1
            var i = from
            while (i < to) {
                srcToOut[i] = sb.length
                if (isLineStart) {
                    if (quoteLineStart >= 0 && sb.length > quoteLineStart) {
                        spans += StyleSpan(quoteLineStart, sb.length - quoteLineStart, StyleKind.QUOTE)
                    }
                    quoteLineStart = -1
                    if (i + 1 < to && src[i] == '>' && src[i + 1] == ' ') {
                        srcToOut[i] = sb.length
                        srcToOut[i + 1] = sb.length
                        i += 2
                        quoteLineStart = sb.length
                        isLineStart = false
                        continue
                    }
                }
                if (src[i] == '\n') {
                    if (quoteLineStart >= 0 && sb.length > quoteLineStart) {
                        spans += StyleSpan(quoteLineStart, sb.length - quoteLineStart, StyleKind.QUOTE)
                        quoteLineStart = -1
                    }
                    sb.append('\n')
                    i++
                    srcToOut[i] = sb.length
                    isLineStart = true
                    continue
                }
                isLineStart = false

                // Многострочный блок кода ```...```
                if (i + 2 < to && src.startsWith("```", i)) {
                    val close = src.indexOf("```", i + 3).takeIf { it in (i + 3) until to }
                    if (close != null) {
                        var bodyStart = i + 3
                        if (bodyStart < close && src[bodyStart] == '\n') bodyStart++
                        for (k in i until bodyStart) srcToOut[k] = sb.length
                        val startOut = sb.length
                        for (k in bodyStart until close) {
                            srcToOut[k] = sb.length
                            sb.append(src[k])
                        }
                        if (sb.length > startOut) spans += StyleSpan(startOut, sb.length - startOut, StyleKind.CODE)
                        for (k in close until close + 3) srcToOut[k] = sb.length
                        i = close + 3
                        continue
                    }
                }

                // Однострочный или многострочный `code` (без рекурсивного парсинга внутри кода).
                if (src[i] == '`') {
                    val close = src.indexOf('`', i + 1).takeIf { it in (i + 1) until to }
                    if (close != null && close > i + 1) {
                        srcToOut[i] = sb.length
                        val startOut = sb.length
                        for (k in (i + 1) until close) {
                            srcToOut[k] = sb.length
                            sb.append(src[k])
                        }
                        spans += StyleSpan(startOut, sb.length - startOut, StyleKind.CODE)
                        srcToOut[close] = sb.length
                        i = close + 1
                        continue
                    }
                }

                var matched = false
                for ((delim, kind) in rules) {
                    if (i + delim.length <= to && src.startsWith(delim, i)) {
                        val close = src.indexOf(delim, i + delim.length).takeIf { it in (i + delim.length) until to }
                        if (close != null && close > i + delim.length) {
                            for (k in i until i + delim.length) srcToOut[k] = sb.length
                            val startOut = sb.length
                            // Поддержка вложенного форматирования, кроме переноса строки-цитаты внутри inline.
                            emitMappedRange(i + delim.length, close)
                            if (sb.length > startOut) spans += StyleSpan(startOut, sb.length - startOut, kind)
                            for (k in close until close + delim.length) srcToOut[k] = sb.length
                            i = close + delim.length
                            matched = true
                            break
                        }
                    }
                }
                if (!matched) {
                    sb.append(src[i])
                    i++
                }
            }
            if (quoteLineStart >= 0 && sb.length > quoteLineStart) {
                spans += StyleSpan(quoteLineStart, sb.length - quoteLineStart, StyleKind.QUOTE)
            }
            if (to <= src.length) srcToOut[to] = sb.length
            // Сдерживаем unused warning, lineStart служит точкой отладки.
            if (lineStart < 0) sb.append("")
        }

        emitMappedRange(0, src.length)
        srcToOut[src.length] = sb.length
        val outText = sb.toString()
        val mappedEmojis = if (customEmojis.isEmpty()) emptyList() else customEmojis.mapNotNull { e ->
            val s = srcToOut[e.offset.coerceIn(0, src.length)]
            val en = srcToOut[(e.offset + e.length).coerceIn(0, src.length)]
            val len = (en - s).coerceAtLeast(if (s < outText.length) 1 else 0)
            if (len > 0 && s + len <= outText.length) CustomEmojiSpan(s, len, e.id) else null
        }
        return MappedMarkdown(outText, spans, mappedEmojis)
    }

    private fun SendSchedule.toSchedulingState(): MessageSchedulingState = when (this) {
        is SendSchedule.At -> MessageSchedulingStateSendAtDate(sendDate = epochSeconds, repeatPeriod = 0)
        SendSchedule.WhenOnline -> MessageSchedulingStateSendWhenOnline()
    }

    private fun SendSchedule.toSendOptions() = MessageSendOptions(
        suggestedPostInfo = null,
        disableNotification = false,
        fromBackground = false,
        protectContent = false,
        allowPaidBroadcast = false,
        paidMessageStarCount = 0L,
        updateOrderOfInstalledStickerSets = false,
        schedulingState = toSchedulingState(),
        effectId = 0L,
        sendingId = 0,
        onlyPreview = false,
    )

    /** Запланированные сообщения чата, ближайшие — первыми. */
    suspend fun scheduledMessages(chatId: Long): List<ScheduledItem> =
        client.getChatScheduledMessages(chatId = chatId).getOrThrow().messages.orEmpty().filterNotNull().map { m ->
            val state = m.schedulingState
            ScheduledItem(
                id = m.id,
                chatId = m.chatId,
                text = m.toItem().summary,
                sendDate = (state as? MessageSchedulingStateSendAtDate)?.sendDate ?: 0,
                whenOnline = state is MessageSchedulingStateSendWhenOnline,
            )
        }.sortedWith(compareBy({ it.whenOnline }, { it.sendDate }))

    suspend fun deleteScheduled(chatId: Long, messageId: Long) {
        client.deleteMessages(chatId = chatId, messageIds = longArrayOf(messageId), revoke = true).getOrThrow()
    }

    /** Отправить запланированное сообщение прямо сейчас. */
    suspend fun sendScheduledNow(chatId: Long, messageId: Long) {
        client.editMessageSchedulingState(chatId = chatId, messageId = messageId, schedulingState = null).getOrThrow()
    }

    suspend fun rescheduleMessage(chatId: Long, messageId: Long, schedule: SendSchedule) {
        client.editMessageSchedulingState(
            chatId = chatId,
            messageId = messageId,
            schedulingState = schedule.toSchedulingState(),
        ).getOrThrow()
    }

    /** Сущности «упоминание по id» для каждого вхождения «@Имя» из [mentions] (смещения — в UTF-16, как в TDLib). */
    private fun mentionEntities(text: String, mentions: Map<String, Long>): Array<TextEntity> {
        if (mentions.isEmpty()) return emptyArray()
        val out = mutableListOf<TextEntity>()
        for ((label, userId) in mentions) {
            var from = 0
            while (true) {
                val at = text.indexOf(label, from)
                if (at < 0) break
                val end = at + label.length
                val boundary = end >= text.length || !text[end].isLetterOrDigit()
                if (boundary) out += TextEntity(offset = at, length = label.length, type = TextEntityTypeMentionName(userId = userId))
                from = end
            }
        }
        return out.sortedBy { it.offset }.toTypedArray()
    }

    /**
     * Отметить сообщения прочитанными, когда пользователь открыл чат.
     * В режиме призрака ничего не отправляем, если только [force] (чтение при действии) не задан.
     */
    suspend fun markRead(chatId: Long, messageIds: List<Long>, force: Boolean = false) {
        if (messageIds.isEmpty()) return
        if (settings.ghost.value.enabled && !force) return
        client.viewMessages(
            chatId = chatId,
            messageIds = messageIds.toLongArray(),
            source = null,
            forceRead = true,
        )
    }

    /**
     * Отметить чаты прочитанными целиком (по последнему сообщению каждого чата).
     * Вызывается явным действием пользователя, поэтому режим призрака не мешает.
     */
    suspend fun markChatsRead(chatIds: List<Long>) {
        chatIds.forEach { id ->
            runCatching {
                val chat = client.getChat(chatId = id).getOrThrow()
                val last = chat.lastMessage?.id ?: 0L
                if (chat.unreadCount > 0 && last != 0L) {
                    client.viewMessages(
                        chatId = id,
                        messageIds = longArrayOf(last),
                        source = null,
                        forceRead = true,
                    )
                }
            }
        }
    }

    /** Отмечает все упоминания в чате прочитанными (readAllChatMentions). */
    suspend fun readAllChatMentions(chatId: Long) {
        client.readAllChatMentions(chatId = chatId).getOrThrow()
        updateChatState(chatId) { it.copy(unreadMentionCount = 0) }
    }

    /** Отмечает все реакции на сообщения пользователя прочитанными (readAllChatReactions). */
    suspend fun readAllChatReactions(chatId: Long) {
        client.readAllChatReactions(chatId = chatId).getOrThrow()
        updateChatState(chatId) { it.copy(unreadReactionCount = 0) }
    }

    /** Отмечает все голоса в опросах пользователя прочитанными (readAllChatPollVotes). */
    suspend fun readAllChatPollVotes(chatId: Long) {
        client.readAllChatPollVotes(chatId = chatId).getOrThrow()
        updateChatState(chatId) { it.copy(unreadPollVoteCount = 0) }
    }

    private fun prepareAvatar(file: TdFile) {
        track(file)
        if (!file.local.isDownloadingCompleted) download(file.id, priority = 1)
    }

    /** Автор сообщения по ключу: id пользователя (>0) или чата (<0). Результат кэшируется. */
    suspend fun sender(key: Long): SenderInfo? {
        senderCache[key]?.let { return it }
        val info = runCatching {
            if (key > 0) {
                val user = client.getUser(userId = key).getOrThrow()
                val avatar = user.profilePhoto?.small
                avatar?.let { prepareAvatar(it) }
                val uname = user.usernames?.activeUsernames?.firstOrNull()
                val display = "${user.firstName} ${user.lastName}".trim()
                    .ifEmpty { uname?.let { "@$it" } ?: tr("Пользователь") }
                SenderInfo(
                    key = key,
                    name = display,
                    username = uname,
                    avatarFileId = avatar?.id,
                )
            } else {
                val chat = client.getChat(chatId = key).getOrThrow()
                val avatar = chat.photo?.small
                avatar?.let { prepareAvatar(it) }
                val uname = (chat.type as? ChatTypeSupergroup)?.let { sg ->
                    runCatching { client.getSupergroup(supergroupId = sg.supergroupId).getOrThrow().usernames?.activeUsernames?.firstOrNull() }.getOrNull()
                }
                SenderInfo(
                    key = key,
                    name = chat.title.ifBlank { uname?.let { "@$it" } ?: tr("Канал") },
                    username = uname,
                    avatarFileId = avatar?.id,
                )
            }
        }.getOrNull() ?: return null
        senderCache[key] = info
        return info
    }

    /** Досье для личного чата [chatId]; данные берутся из TDLib и локального архива, внешних запросов нет. */
    suspend fun loadDossier(chatId: Long): UserDossier {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type as? ChatTypePrivate ?: error(tr("Досье доступно только для личных чатов"))
        val user = client.getUser(userId = type.userId).getOrThrow()
        val full = (client.getUserFullInfo(userId = type.userId) as? TdlResult.Success)?.result
        val bio = full?.bio?.text.orEmpty()
        val groupIds = runCatching {
            client.getGroupsInCommon(userId = user.id, offsetChatId = 0L, limit = 30).getOrThrow().chatIds.toList()
        }.getOrDefault(emptyList())
        val groups = groupIds.mapNotNull { id ->
            (client.getChat(chatId = id) as? TdlResult.Success)?.result?.title
        }
        return UserDossier(
            id = user.id,
            name = "${user.firstName} ${user.lastName}".trim(),
            usernames = user.usernames?.activeUsernames?.toList().orEmpty(),
            phone = user.phoneNumber.takeIf { it.isNotEmpty() }?.let { "+$it" },
            bio = MaterialGramBadge.strip(bio),
            isContact = user.isContact,
            isMutualContact = user.isMutualContact,
            isPremium = user.isPremium,
            isBot = user.type is UserTypeBot,
            isMaterialGram = MaterialGramBadge.hasMarker(user.lastName.orEmpty()),
            clientVersion = MaterialGramBadge.versionOf(bio),
            commonGroupsCount = maxOf(full?.groupInCommonCount ?: 0, groups.size),
            commonGroups = groups,
            deletedMessages = runCatching { deletedMessages(chatId).size }.getOrDefault(0),
        )
    }

    /** HTTPS-ссылка на профиль текущего пользователя (getUserLink). */
    suspend fun ownUserLink(): String = client.getUserLink().getOrThrow().url

    /** Данные для экрана профиля чата [chatId] (пользователь, группа или канал). */
    suspend fun loadProfileDetails(chatId: Long): ProfileDetails {
        // Профиль из настроек открывается по id пользователя: личного чата с ним TDLib может ещё не знать.
        val known = client.getChat(chatId = chatId)
        val chat = if (known is TdlResult.Failure && chatId > 0) {
            client.createPrivateChat(userId = chatId, force = false).getOrThrow()
        } else {
            known.getOrThrow()
        }
        val big = chat.photo?.big
        big?.let { prepareAvatar(it) }
        val base = when (val type = chat.type) {
            is ChatTypePrivate -> coroutineScope {
                val userDef = async { client.getUser(userId = type.userId).getOrThrow() }
                val fullDef = async { (client.getUserFullInfo(userId = type.userId) as? TdlResult.Success)?.result }
                val meDef = async { runCatching { client.getMe().getOrThrow().id }.getOrDefault(0L) }
                val user = userDef.await()
                val full = fullDef.await()
                val meId = meDef.await()
                val names = user.usernames?.activeUsernames?.toList().orEmpty()
                val collectibleNames = user.usernames?.collectibleUsernames?.toList().orEmpty()
                val disabledNames = user.usernames?.disabledUsernames?.toList().orEmpty()
                val phoneStr = user.phoneNumber.takeIf { it.isNotEmpty() }?.let { "+$it" }
                val bot = user.type is UserTypeBot
                if (!bot && full != null) noteBio(user.id, full.bio?.text.orEmpty())
                val self = meId != 0L && user.id == meId
                ProfileDetails(
                    kind = if (bot) ProfileKind.BOT else ProfileKind.USER,
                    chatId = chatId,
                    title = if (self) {
                        "${user.firstName} ${user.lastName}".trim()
                            .ifEmpty { names.firstOrNull()?.let { "@$it" } ?: tr("Аккаунт") }
                    } else {
                        chat.displayTitle().ifBlank { names.firstOrNull()?.let { "@$it" } ?: tr("Пользователь") }
                    },
                    subtitle = if (bot) tr("бот") else statusText(user),
                    description = MaterialGramBadge.strip(full?.bio?.text.orEmpty()),
                    phone = phoneStr,
                    username = names.firstOrNull(),
                    otherUsernames = names.drop(1),
                    collectibleUsernames = collectibleNames,
                    disabledUsernames = disabledNames,
                    link = null,
                    id = user.id,
                    avatarFileId = big?.id,
                    canEdit = self,
                    isSelf = self,
                    isContact = user.isContact,
                    isAnonymousPhone = phoneStr?.removePrefix("+")?.startsWith("888") == true,
                    rating = full?.rating?.let {
                        UserRatingInfo(
                            level = it.level,
                            rating = it.rating,
                            currentLevelRating = it.currentLevelRating,
                            nextLevelRating = it.nextLevelRating,
                            maximumLevelReached = it.isMaximumLevelReached,
                        )
                    },
                )
            }
            is ChatTypeSupergroup -> coroutineScope {
                val groupDef = async { client.getSupergroup(supergroupId = type.supergroupId).getOrThrow() }
                val fullDef = async { (client.getSupergroupFullInfo(supergroupId = type.supergroupId) as? TdlResult.Success)?.result }
                val group = groupDef.await()
                val full = fullDef.await()
                val names = group.usernames?.activeUsernames?.toList().orEmpty()
                val collectibleNames = group.usernames?.collectibleUsernames?.toList().orEmpty()
                val disabledNames = group.usernames?.disabledUsernames?.toList().orEmpty()
                val count = maxOf(full?.memberCount ?: 0, group.memberCount)
                ProfileDetails(
                    kind = if (type.isChannel) ProfileKind.CHANNEL else ProfileKind.GROUP,
                    chatId = chatId,
                    title = chat.title,
                    subtitle = membersText(count, type.isChannel),
                    description = full?.description.orEmpty(),
                    phone = null,
                    username = names.firstOrNull(),
                    otherUsernames = names.drop(1),
                    collectibleUsernames = collectibleNames,
                    disabledUsernames = disabledNames,
                    link = names.firstOrNull()?.let { "t.me/$it" }
                        ?: full?.inviteLink?.inviteLink?.removePrefix("https://"),
                    id = chatId,
                    avatarFileId = big?.id,
                    canEdit = canEditInfo(group.status),
                    canSetUsername = group.status is ChatMemberStatusCreator,
                    isCreator = group.status is ChatMemberStatusCreator,
                )
            }
            is ChatTypeBasicGroup -> coroutineScope {
                val groupDef = async { client.getBasicGroup(basicGroupId = type.basicGroupId).getOrThrow() }
                val fullDef = async { (client.getBasicGroupFullInfo(basicGroupId = type.basicGroupId) as? TdlResult.Success)?.result }
                val group = groupDef.await()
                val full = fullDef.await()
                ProfileDetails(
                    kind = ProfileKind.GROUP,
                    chatId = chatId,
                    title = chat.title,
                    subtitle = membersText(group.memberCount, false),
                    description = full?.description.orEmpty(),
                    phone = null,
                    username = null,
                    otherUsernames = emptyList(),
                    link = full?.inviteLink?.inviteLink?.removePrefix("https://"),
                    id = chatId,
                    avatarFileId = big?.id,
                    canEdit = canEditInfo(group.status),
                    isCreator = group.status is ChatMemberStatusCreator,
                )
            }
            else -> ProfileDetails(
                kind = ProfileKind.OTHER,
                chatId = chatId,
                title = chat.title,
                subtitle = "",
                description = "",
                phone = null,
                username = null,
                otherUsernames = emptyList(),
                link = null,
                id = chatId,
                avatarFileId = big?.id,
            )
        }
        val statusId = chat.emojiStatus.customEmojiId()
        if (statusId != 0L) scope.launch { preloadCustomEmojis(listOf(statusId)) }
        return base.copy(
            muted = chat.notificationSettings.muteFor > 0,
            emojiStatusId = statusId,
            accentColorId = chat.accentColorId,
            profileAccentColorId = chat.profileAccentColorId,
            backgroundCustomEmojiId = chat.backgroundCustomEmojiId,
            profileBackgroundCustomEmojiId = chat.profileBackgroundCustomEmojiId,
        )
    }

    private fun canEditInfo(status: ChatMemberStatus?): Boolean = when (status) {
        is ChatMemberStatusCreator -> true
        is ChatMemberStatusAdministrator -> status.rights.canChangeInfo
        else -> false
    }

    suspend fun loadGroupPerms(chatId: Long): GroupPerms {
        val p = client.getChat(chatId = chatId).getOrThrow().permissions
        return GroupPerms(
            sendMessages = p.canSendBasicMessages,
            sendPolls = p.canSendPolls,
            sendOther = p.canSendOtherMessages,
            linkPreviews = p.canAddLinkPreviews,
            inviteUsers = p.canInviteUsers,
            pinMessages = p.canPinMessages,
            changeInfo = p.canChangeInfo,
        )
    }

    suspend fun saveGroupPerms(chatId: Long, perms: GroupPerms) {
        val old = client.getChat(chatId = chatId).getOrThrow().permissions
        client.setChatPermissions(
            chatId = chatId,
            // У DTO TDLib нет copy(): собираем заново, остальные права берём из текущих.
            permissions = ChatPermissions(
                canSendBasicMessages = perms.sendMessages,
                canSendAudios = old.canSendAudios,
                canSendDocuments = old.canSendDocuments,
                canSendPhotos = old.canSendPhotos,
                canSendVideos = old.canSendVideos,
                canSendVideoNotes = old.canSendVideoNotes,
                canSendVoiceNotes = old.canSendVoiceNotes,
                canSendPolls = perms.sendPolls,
                canSendOtherMessages = perms.sendOther,
                canAddLinkPreviews = perms.linkPreviews,
                canChangeInfo = perms.changeInfo,
                canInviteUsers = perms.inviteUsers,
                canPinMessages = perms.pinMessages,
                canCreateTopics = old.canCreateTopics,
                canReactToMessages = old.canReactToMessages,
                canEditTag = old.canEditTag,
            ),
        ).getOrThrow()
    }

    /** Сбрасывает основную пригласительную ссылку и возвращает новую (без https://). */
    suspend fun revokeInviteLink(chatId: Long): String =
        client.replacePrimaryChatInviteLink(chatId = chatId).getOrThrow().inviteLink.removePrefix("https://")

    /** Удаляет группу или канал для всех (только создатель). */
    suspend fun deleteChatForAll(chatId: Long) {
        client.deleteChat(chatId = chatId).getOrThrow()
    }

    /** Проверяет адрес для уже существующего чата [chatId]. */
    suspend fun checkChatUsernameFor(chatId: Long, username: String): UsernameCheck =
        when (client.checkChatUsername(chatId = chatId, username = username).getOrThrow()) {
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultOk -> UsernameCheck.Ok
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameInvalid -> UsernameCheck.Invalid
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameOccupied -> UsernameCheck.Occupied
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultPublicChatsTooMany -> UsernameCheck.TooMany
            else -> UsernameCheck.Unavailable
        }

    /**
     * Сохраняет изменения группы или канала. Поля, равные null, не трогаются.
     * [username] = "" делает чат приватным. Возвращает список того, что не удалось сохранить.
     */
    suspend fun editChat(
        chatId: Long,
        title: String?,
        description: String?,
        username: String?,
        photoPath: String?,
        removePhoto: Boolean,
    ): List<String> {
        val warnings = ArrayList<String>()
        val selfId = (client.getChat(chatId = chatId).getOrThrow().type as? ChatTypePrivate)?.userId
            ?.takeIf { it == runCatching { client.getMe().getOrThrow().id }.getOrDefault(0L) }
        if (selfId != null) return editSelf(selfId, title, description, photoPath)
        if (title != null) {
            runCatching { client.setChatTitle(chatId = chatId, title = title.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить название") }
        }
        if (description != null) {
            runCatching { client.setChatDescription(chatId = chatId, description = description.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить описание") }
        }
        if (username != null) {
            runCatching {
                val chat = client.getChat(chatId = chatId).getOrThrow()
                val supergroupId = (chat.type as ChatTypeSupergroup).supergroupId
                client.setSupergroupUsername(supergroupId = supergroupId, username = username).getOrThrow()
            }.onFailure { warnings += tr("Не удалось сохранить адрес") }
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chatId, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        } else if (removePhoto) {
            runCatching { client.setChatPhoto(chatId = chatId, photo = null).getOrThrow() }
                .onFailure { warnings += tr("Не удалось убрать фото") }
        }
        return warnings
    }

    /** Правки собственного профиля: имя (первое слово — имя, остальное — фамилия), «О себе» (хвост MaterialGram сохраняется) и фото. */
    private suspend fun editSelf(userId: Long, title: String?, description: String?, photoPath: String?): List<String> {
        val warnings = ArrayList<String>()
        if (title != null) {
            val t = title.trim()
            runCatching {
                client.setName(firstName = t.substringBefore(' ').trim(), lastName = t.substringAfter(' ', "").trim()).getOrThrow()
            }.onFailure { warnings += tr("Не удалось сохранить имя") }
        }
        if (description != null) {
            runCatching {
                val bio = client.getUserFullInfo(userId = userId).getOrThrow().bio?.text.orEmpty()
                val newBio = description.trim() + MaterialGramBadge.tail(bio)
                client.setBio(bio = newBio).getOrThrow()
                noteBio(userId, newBio)
            }.onFailure { warnings += tr("Не удалось сохранить «О себе»") }
        }
        if (photoPath != null) {
            runCatching { setProfilePhoto(photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return warnings
    }

    /** Последние сообщения чата для вкладок профиля (медиа, файлы, ссылки); фильтрация — на стороне UI. */
    suspend fun sharedMessages(chatId: Long, limit: Int = 200): List<MessageItem> =
        fetchHistory(chatId, fromMessageId = 0L, limit = limit).sortedByDescending { it.id }

    /** Ставит реакцию или, если [remove], снимает свою. */
    suspend fun react(chatId: Long, messageId: Long, emoji: String, remove: Boolean = false) {
        val customId = if (emoji.startsWith("ce:")) emoji.removePrefix("ce:").toLongOrNull() else null
        val type: dev.g000sha256.tdl.dto.ReactionType = when {
            customId != null -> ReactionTypeCustomEmoji(customEmojiId = customId)
            emoji == "⭐" -> dev.g000sha256.tdl.dto.ReactionTypePaid()
            else -> ReactionTypeEmoji(emoji = emoji)
        }
        if (remove) {
            client.removeMessageReaction(chatId = chatId, messageId = messageId, reactionType = type).getOrThrow()
        } else {
            client.addMessageReaction(
                chatId = chatId,
                messageId = messageId,
                reactionType = type,
                isBig = false,
                updateRecentReactions = true,
            ).getOrThrow()
        }
    }

    /** Эмодзи-реакции (обычные и кастомные), доступные для этого сообщения. */
    suspend fun availableReactionsInfo(chatId: Long, messageId: Long): AvailableReactionsInfo = runCatching {
        val r = client.getMessageAvailableReactions(chatId = chatId, messageId = messageId, rowSize = 8).getOrThrow()
        val list = (r.topReactions.orEmpty().filterNotNull() +
                r.recentReactions.orEmpty().filterNotNull() +
                r.popularReactions.orEmpty().filterNotNull())
            .mapNotNull {
                when (val t = it.type) {
                    is ReactionTypeEmoji -> t.emoji
                    is ReactionTypeCustomEmoji -> "ce:${t.customEmojiId}"
                    else -> null
                }
            }
            .distinct()
        AvailableReactionsInfo(emojis = list, allowCustomEmoji = r.allowCustomEmoji)
    }.getOrDefault(AvailableReactionsInfo(emptyList(), false))

    /** Эмодзи-реакции, доступные для этого сообщения; пустой список — не удалось получить. */
    suspend fun availableReactions(chatId: Long, messageId: Long): List<String> =
        availableReactionsInfo(chatId, messageId).emojis

    /** Текущие настройки реакций чата (ChatAvailableReactions). */
    suspend fun loadChatReactions(chatId: Long): ChatReactionsConfig {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        return when (val available = chat.availableReactions) {
            is ChatAvailableReactionsAll -> ChatReactionsConfig(
                all = true,
                emojis = emptyList(),
                maxReactionCount = available.maxReactionCount,
            )
            is ChatAvailableReactionsSome -> {
                val raw = available.reactions.orEmpty().filterNotNull()
                ChatReactionsConfig(
                    all = false,
                    emojis = raw.mapNotNull { (it as? ReactionTypeEmoji)?.emoji },
                    maxReactionCount = available.maxReactionCount,
                    customEmojiIds = raw.mapNotNull { (it as? ReactionTypeCustomEmoji)?.customEmojiId },
                    paidReaction = raw.any { it is ReactionTypePaid },
                )
            }
        }
    }

    /** Меняет набор реакций чата (setChatAvailableReactions); пустой список при all = false отключает реакции. */
    suspend fun saveChatReactions(chatId: Long, config: ChatReactionsConfig) {
        val max = config.maxReactionCount.coerceIn(1, 11)
        val available: ChatAvailableReactions = if (config.all) {
            ChatAvailableReactionsAll(maxReactionCount = max)
        } else {
            val reactions = buildList<ReactionType> {
                if (config.paidReaction) add(ReactionTypePaid())
                config.emojis.distinct().forEach { add(ReactionTypeEmoji(emoji = it)) }
                config.customEmojiIds.distinct().forEach { add(ReactionTypeCustomEmoji(customEmojiId = it)) }
            }
            ChatAvailableReactionsSome(
                reactions = reactions.toTypedArray(),
                maxReactionCount = max,
            )
        }
        client.setChatAvailableReactions(chatId = chatId, availableReactions = available).getOrThrow()
    }

    /** Эмодзи для выбора реакций чата: активные из TDLib плюс базовый набор. */
    suspend fun availableChatReactionEmojis(chatId: Long): List<String> {
        val remote = runCatching {
            val chat = client.getChat(chatId = chatId).getOrThrow()
            val messageId = chat.lastMessage?.id ?: 0L
            if (messageId == 0L) return@runCatching emptyList()
            val result = client.getMessageAvailableReactions(chatId = chatId, messageId = messageId, rowSize = 25).getOrThrow()
            (result.topReactions.orEmpty().filterNotNull() +
                    result.recentReactions.orEmpty().filterNotNull() +
                    result.popularReactions.orEmpty().filterNotNull())
                .mapNotNull { (it.type as? ReactionTypeEmoji)?.emoji }
        }.getOrDefault(emptyList())
        return (remote + DefaultReactionEmojis).distinct()
    }

    /** Вид чата (личный, группа, канал); при ошибке считается личным. */
    suspend fun chatKind(chatId: Long): ChatKind {
        kindCache[chatId]?.let { return it }
        val kind = runCatching {
            when (val type = client.getChat(chatId = chatId).getOrThrow().type) {
                is ChatTypeBasicGroup -> ChatKind.GROUP
                is ChatTypeSupergroup -> if (type.isChannel) ChatKind.CHANNEL else ChatKind.GROUP
                else -> ChatKind.PRIVATE
            }
        }.getOrNull() ?: return ChatKind.PRIVATE
        kindCache[chatId] = kind
        return kind
    }

    /** Для уведомлений: имя автора и краткий текст сообщения. */
    suspend fun describeForNotification(message: Message): Pair<String, String> {
        val item = message.toItem()
        val name = item.senderKey?.let { sender(it)?.name }.orEmpty()
        return name to item.summary.ifEmpty { tr("Сообщение") }
    }

    /** Автор и текст оригинала для цитаты в пузыре. */
    suspend fun replyPreview(ref: ReplyRef): ReplyPreview = runCatching {
        val item = client.getMessage(chatId = ref.chatId, messageId = ref.messageId).getOrThrow().toItem()
        val author = if (item.isOutgoing) tr("Вы") else item.senderKey?.let { sender(it)?.name }.orEmpty()
        if (item.emojis.isNotEmpty()) scope.launch { preloadCustomEmojis(item.emojis.map { it.id }) }
        ReplyPreview(author, item.summary.ifEmpty { tr("Сообщение") }, item.emojis)
    }.getOrDefault(ReplyPreview("", "Сообщение недоступно"))

    suspend fun editText(
        chatId: Long,
        messageId: Long,
        text: String,
        customEmojis: List<CustomEmojiSpan> = emptyList(),
    ) {
        val finalText = text
        val effectiveEmojis = customEmojis
        val formatted = buildFormattedText(finalText, emptyMap(), effectiveEmojis, emptyList())
        retryTemporaryMessageNotFound(chatId, "editText", messageId) { targetId ->
            client.editMessageText(
                chatId = chatId,
                messageId = targetId,
                replyMarkup = null,
                inputMessageContent = InputMessageText(
                    text = formatted,
                    linkPreviewOptions = null,
                    clearDraft = false,
                ),
            ).getOrThrow()
        }
    }

    /** Меняет подпись к медиа-сообщению (фото, видео, документ, аудио, голосовое). */
    suspend fun editCaption(
        chatId: Long,
        messageId: Long,
        text: String,
        customEmojis: List<CustomEmojiSpan> = emptyList(),
    ) {
        val finalText = text
        val effectiveEmojis = customEmojis
        val formatted = buildFormattedText(finalText, emptyMap(), effectiveEmojis, emptyList())
        retryTemporaryMessageNotFound(chatId, "editCaption", messageId) { targetId ->
            client.editMessageCaption(
                chatId = chatId,
                messageId = targetId,
                replyMarkup = null,
                caption = formatted,
                showCaptionAboveMedia = false,
            ).getOrThrow()
        }
    }

    /**
     * Сразу после отправки TDLib иногда ещё не успевает синхронизировать сообщение
     * с серверной историей. В этот короткий момент правка может вернуть
     * message_not_found. Повторяем только эту временную ошибку.
     */
    private suspend fun retryTemporaryMessageNotFound(
        chatId: Long,
        operation: String,
        messageId: Long,
        action: suspend (Long) -> Unit,
    ) {
        var last: Throwable? = null
        repeat(4) { attempt ->
            val targetId = realId(messageId)
            try {
                action(targetId)
                return
            } catch (e: Throwable) {
                last = e
                AppLog.w(
                    "MaterialGramEdit",
                    "$operation failed chat=$chatId id=$messageId realId=$targetId mapped=${sentIdMap.containsKey(messageId)} attempt=$attempt: ${e.message}",
                )
                val message = e.message.orEmpty().lowercase()
                val temporaryNotFound = message.contains("message_not_found") ||
                        message.contains("message not found") ||
                        message.contains("message-not-found")
                if (!temporaryNotFound || attempt == 3) throw e
                delay(250L * (attempt + 1))
            }
        }
        throw last ?: IllegalStateException(tr("Не удалось изменить сообщение"))
    }

    /** Удаляет сообщение у себя или у всех ([revoke] = true). */
    suspend fun deleteMessage(chatId: Long, messageId: Long, revoke: Boolean = true) {
        deleteMessages(chatId, listOf(messageId), revoke = revoke)
    }

    /** Удаляет набор сообщений у себя или у всех ([revoke] = true). */
    /** Повторяет отправку сообщений, которые TDLib пометил как неудавшиеся ([MessageItem.canRetry]). */
    suspend fun resendMessages(chatId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        client.resendMessages(
            chatId = chatId,
            messageIds = messageIds.toLongArray(),
            quote = null,
            paidMessageStarCount = 0L,
        ).getOrThrow()
    }

    suspend fun deleteMessages(chatId: Long, messageIds: List<Long>, revoke: Boolean = true) {
        val realIds = messageIds.map { realId(it) }.distinct()
        if (realIds.isEmpty()) return
        selfDeleting.addAll(realIds)
        val result = client.deleteMessages(chatId = chatId, messageIds = realIds.toLongArray(), revoke = revoke)
        if (result is dev.g000sha256.tdl.TdlResult.Failure) selfDeleting.removeAll(realIds.toSet())
        result.getOrThrow()
    }

    suspend fun pinMessage(chatId: Long, messageId: Long) {
        client.pinChatMessage(
            chatId = chatId,
            messageId = realId(messageId),
            disableNotification = false,
            onlyForSelf = false,
        ).getOrThrow()
    }

    suspend fun unpinMessage(chatId: Long, messageId: Long) {
        client.unpinChatMessage(chatId = chatId, messageId = realId(messageId)).getOrThrow()
    }

    suspend fun unpinAllMessages(chatId: Long) {
        client.unpinAllChatMessages(chatId = chatId).getOrThrow()
    }

    /** Одно сообщение как элемент панели закрепа (для точечного добавления по событию закрепления). */
    suspend fun pinnedItem(chatId: Long, messageId: Long): PinnedItem? = runCatching {
        val it = client.getMessage(chatId = chatId, messageId = messageId).getOrThrow().toItem()
        if (it.emojis.isNotEmpty()) scope.launch { preloadCustomEmojis(it.emojis.map { e -> e.id }) }
        PinnedItem(it.id, it.summary.ifEmpty { tr("Сообщение") }, it.emojis)
    }.getOrNull()

    /** Все закреплённые сообщения чата, от новых к старым. */
    suspend fun loadPinned(chatId: Long): List<PinnedItem> {
        val found = client.searchChatMessages(
            chatId = chatId,
            topicId = null,
            query = "",
            senderId = null,
            fromMessageId = 0L,
            offset = 0,
            limit = 100,
            filter = SearchMessagesFilterPinned(),
        ).getOrThrow()
        val items = found.messages.orEmpty().filterNotNull().map { it.toItem() }
        val ce = items.flatMap { it.emojis }.map { it.id }
        if (ce.isNotEmpty()) scope.launch { preloadCustomEmojis(ce) }
        return items
            .map { PinnedItem(it.id, it.summary.ifEmpty { tr("Сообщение") }, it.emojis) }
            .sortedByDescending { it.id }
    }

    suspend fun messageLink(chatId: Long, messageId: Long): String? = runCatching {
        client.getMessageLink(
            chatId = chatId,
            messageId = messageId,
            mediaTimestamp = 0,
            forAlbum = false,
            inMessageThread = false,
            checklistTaskId = 0,
            pollOptionId = "",
        ).getOrThrow().link
    }.getOrNull()

    suspend fun forwardMessage(
        toChatId: Long,
        fromChatId: Long,
        messageId: Long,
        removeSender: Boolean = false,
    ) {
        forwardMessages(toChatId, fromChatId, listOf(messageId), removeSender = removeSender)
    }

    suspend fun forwardMessages(
        toChatId: Long,
        fromChatId: Long,
        messageIds: List<Long>,
        removeSender: Boolean = false,
    ) {
        val realIds = messageIds.map { realId(it) }.distinct().sorted().toLongArray()
        if (realIds.isEmpty()) return
        client.forwardMessages(
            chatId = toChatId,
            topicId = null,
            fromChatId = fromChatId,
            messageIds = realIds,
            options = null,
            sendCopy = removeSender,
            removeCaption = false,
        ).getOrThrow()
    }

    /** Информация о прочтении исходящего сообщения: в группах список прочитавших, в личке — точное время. */
    suspend fun loadMessageReadInfo(chatId: Long, messageId: Long, isGroup: Boolean): MessageReadInfo {
        val id = realId(messageId)
        if (isGroup) {
            val viewers = runCatching { client.getMessageViewers(chatId = chatId, messageId = id).getOrThrow().viewers }
                .getOrNull().orEmpty()
            if (viewers.isEmpty()) return MessageReadInfo()
            val mapped = viewers.map { v ->
                val user = (client.getUser(userId = v.userId) as? TdlResult.Success)?.result
                val fullName = listOfNotNull(
                    user?.firstName?.takeIf { it.isNotBlank() },
                    user?.lastName?.takeIf { it.isNotBlank() },
                ).joinToString(" ")
                MessageViewerInfo(
                    userId = v.userId,
                    name = fullName.ifBlank { "id${v.userId}" },
                    avatarFileId = user?.profilePhoto?.small?.id,
                    viewedAt = v.viewDate,
                )
            }
            return MessageReadInfo(viewers = mapped)
        }
        val status = runCatching { client.getMessageReadDate(chatId = chatId, messageId = id).getOrThrow() }.getOrNull()
            ?: return MessageReadInfo()
        val label = when (status) {
            is MessageReadDateRead -> {
                val at = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(status.readDate * 1000L))
                tr("Прочитано в {0}", at)
            }
            is MessageReadDateUnread -> tr("Не прочитано")
            is MessageReadDateTooOld -> null
            is MessageReadDateUserPrivacyRestricted -> tr("Время скрыто собеседником")
            is MessageReadDateMyPrivacyRestricted -> tr("Скрыто настройками приватности")
        }
        return MessageReadInfo(statusText = label)
    }

    /** Переводит текст сообщения на язык [toLanguageCode] через встроенный переводчик Telegram. */
    suspend fun translateMessage(
        text: String,
        toLanguageCode: String,
    ): String = withContext(Dispatchers.IO) {
        val lang = toLanguageCode.trim().ifBlank { "ru" }.substringBefore('-')
        client.translateText(
            text = FormattedText(text = text, entities = emptyArray()),
            toLanguageCode = lang,
            tone = "neutral",
        ).getOrThrow().text
    }

    /** Возвращает быструю реакцию по умолчанию из настроек Telegram (обычно ❤️ или 👍). */
    suspend fun defaultQuickReaction(): String = runCatching {
        val opt = (client.getOption(name = "default_reaction") as? TdlResult.Success)?.result
        (opt as? OptionValueString)?.value?.takeIf { it.isNotBlank() } ?: "❤️"
    }.getOrDefault("❤️")

    /** Отмечает чат прочитанным или непрочитанным (как в оригинальном Telegram). */
    suspend fun setMarkedAsUnread(chatId: Long, unread: Boolean) {
        client.toggleChatIsMarkedAsUnread(chatId = chatId, isMarkedAsUnread = unread).getOrThrow()
    }

    /** Подпись к медиа: пустая — без подписи. */
    private fun captionOf(text: String): FormattedText? =
        text.trim().takeIf { it.isNotEmpty() }?.let { FormattedText(text = it, entities = emptyArray()) }

    private suspend fun chatPaidStars(chatId: Long): Long {
        paidStarsCache[chatId]?.let { return it }
        return runCatching {
            when (val type = client.getChat(chatId = chatId).getOrThrow().type) {
                is ChatTypePrivate -> client.getUser(userId = type.userId).getOrThrow().paidMessageStarCount
                is ChatTypeSupergroup -> client.getSupergroup(supergroupId = type.supergroupId).getOrThrow().paidMessageStarCount
                else -> 0L
            }
        }.getOrDefault(0L).also { paidStarsCache[chatId] = it }
    }

    private suspend fun sendContent(chatId: Long, content: InputMessageContent, replyToId: Long? = null) {
        val paidStars = chatPaidStars(chatId)
        val options = if (paidStars > 0L) {
            MessageSendOptions(
                suggestedPostInfo = null,
                disableNotification = false,
                fromBackground = false,
                protectContent = false,
                allowPaidBroadcast = false,
                paidMessageStarCount = paidStars,
                updateOrderOfInstalledStickerSets = false,
                schedulingState = null,
                effectId = 0L,
                sendingId = 0,
                onlyPreview = false,
            )
        } else null
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = replyToId?.let {
                InputMessageReplyToMessage(messageId = it, quote = null, checklistTaskId = 0, pollOptionId = "")
            } ?: threadReply(chatId),
            options = options,
            replyMarkup = null,
            inputMessageContent = content,
        ).getOrThrow()
    }

    /** Отправляет GIF/MP4-анимацию как нативное animation-сообщение Telegram. */
    suspend fun sendAnimation(
        chatId: Long, path: String, width: Int = 0, height: Int = 0, duration: Int = 0, caption: String = "",
    ) = sendContent(
        chatId,
        InputMessageAnimation(
            animation = InputAnimation(
                animation = InputFileLocal(path = path),
                thumbnail = null,
                addedStickerFileIds = IntArray(0),
                duration = duration.coerceAtLeast(0),
                width = width.coerceAtLeast(0),
                height = height.coerceAtLeast(0),
            ),
            caption = captionOf(caption),
            showCaptionAboveMedia = false,
            hasSpoiler = false,
        ),
    )

    /** Отправляет видео из галереи как нативное видеосообщение (а не как «документ»). */
    suspend fun sendVideoFile(chatId: Long, path: String, caption: String = "") {
        val meta = withContext(Dispatchers.IO) {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                Triple(
                    retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                    retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                    ((retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt(),
                )
            } catch (_: Throwable) {
                Triple(0, 0, 0)
            } finally {
                runCatching { retriever.release() }
            }
        }
        val (width, height, duration) = meta
        sendContent(
            chatId,
            dev.g000sha256.tdl.dto.InputMessageVideo(
                video = dev.g000sha256.tdl.dto.InputVideo(
                    video = InputFileLocal(path = path),
                    thumbnail = null,
                    cover = null,
                    startTimestamp = 0,
                    addedStickerFileIds = IntArray(0),
                    duration = duration,
                    width = width,
                    height = height,
                    supportsStreaming = true,
                ),
                caption = captionOf(caption),
                showCaptionAboveMedia = false,
                selfDestructType = null,
                hasSpoiler = false,
            ),
        )
    }

    /** Отправляет уже известный TDLib-стикер по его file id. */
    suspend fun sendSticker(chatId: Long, fileId: Int, width: Int, height: Int, emoji: String) = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileId(id = fileId),
            thumbnail = null,
            width = width.coerceAtLeast(1),
            height = height.coerceAtLeast(1),
            emoji = emoji,
        ),
    )

    /** Отправляет локальный WEBP/PNG как нативный Telegram-стикер. */
    suspend fun sendStickerFile(chatId: Long, path: String, width: Int = 512, height: Int = 512, emoji: String = "🙂") = sendContent(
        chatId,
        InputMessageSticker(
            sticker = InputFileLocal(path = path),
            thumbnail = null,
            width = width.coerceIn(1, 512),
            height = height.coerceIn(1, 512),
            emoji = emoji,
        ),
    )

    private fun mapSticker(s: TdSticker): StickerItem {
        track(s.sticker)
        track(s.thumbnail?.file)
        val ceId = (s.fullType as? StickerFullTypeCustomEmoji)?.customEmojiId ?: 0L
        return StickerItem(
            fileId = s.sticker.id,
            width = s.width,
            height = s.height,
            emoji = s.emoji,
            thumbFileId = s.thumbnail?.file?.id,
            format = when (s.format::class.simpleName) {
                "StickerFormatTgs" -> StickerFmt.TGS
                "StickerFormatWebm" -> StickerFmt.WEBM
                else -> StickerFmt.STATIC
            },
            customEmojiId = ceId,
        )
    }

    /** Установленные наборы премиум-эмодзи пользователя (с их стикерами). */
    suspend fun loadCustomEmojiSets(): List<StickerSetFull> = withContext(Dispatchers.IO) {
        val sets = client.getInstalledStickerSets(stickerType = StickerTypeCustomEmoji()).getOrThrow()
            .sets.orEmpty().filterNotNull()
        coroutineScope {
            sets.take(16).map { info ->
                async {
                    runCatching {
                        val full = client.getStickerSet(setId = info.id).getOrThrow()
                        val mapped = full.stickers.orEmpty().filterNotNull().map(::mapSticker)
                        mapped.forEach { st -> if (st.customEmojiId != 0L) customEmojiCache[st.customEmojiId] = st }
                        StickerSetFull(
                            id = full.id,
                            title = full.title,
                            installed = full.isInstalled,
                            stickers = mapped,
                        )
                    }.getOrNull()
                }
            }.awaitAll().filterNotNull().filter { it.stickers.isNotEmpty() }
        }
    }

    /** Поиск стикеров по эмодзи/запросу. */
    suspend fun loadStickers(query: String = "", limit: Int = 100, chatId: Long = 0L): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getStickers(
            stickerType = StickerTypeRegular(),
            query = query,
            limit = limit.coerceIn(1, 100),
            chatId = chatId,
        ).getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    /** Установленные наборы стикеров пользователя. */
    suspend fun loadStickerSets(): List<StickerSetItem> = withContext(Dispatchers.IO) {
        client.getInstalledStickerSets(stickerType = StickerTypeRegular()).getOrThrow()
            .sets.orEmpty().filterNotNull().map { info ->
                StickerSetItem(
                    id = info.id,
                    title = info.title,
                    cover = info.covers.orEmpty().filterNotNull().firstOrNull()?.let(::mapSticker)
                        ?: info.thumbnail?.let { setThumb ->
                            track(setThumb.file)
                            StickerItem(
                                fileId = setThumb.file.id,
                                width = setThumb.width,
                                height = setThumb.height,
                                emoji = "",
                                thumbFileId = setThumb.file.id,
                            )
                        },
                )
            }
    }

    /** Полный набор стикеров для листа «стикерпак». */
    suspend fun loadStickerSetFull(setId: Long): StickerSetFull = withContext(Dispatchers.IO) {
        val set = client.getStickerSet(setId = setId).getOrThrow()
        StickerSetFull(
            id = set.id,
            title = set.title,
            installed = set.isInstalled,
            stickers = set.stickers.orEmpty().filterNotNull().map(::mapSticker),
        )
    }

    suspend fun setStickerSetInstalled(setId: Long, installed: Boolean) = withContext(Dispatchers.IO) {
        client.changeStickerSet(setId = setId, isInstalled = installed, isArchived = false).getOrThrow()
    }

    suspend fun loadStickerSetStickers(setId: Long): List<StickerItem> = withContext(Dispatchers.IO) {
        client.getStickerSet(setId = setId).getOrThrow().stickers.orEmpty().filterNotNull().map(::mapSticker)
    }

    /** ID превью первого стикера набора — запасной вариант, если TDLib не прислал обложку в StickerSetInfo. */
    suspend fun loadStickerSetCoverFileId(setId: Long): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val set = client.getStickerSet(setId = setId).getOrThrow()
            val first = set.stickers.orEmpty().filterNotNull().firstOrNull() ?: return@runCatching null
            first.thumbnail?.file?.id ?: first.sticker?.id
        }.getOrNull()
    }

    suspend fun loadRecentStickers(): List<StickerItem> = withContext(Dispatchers.IO) {
        val recent = client.getRecentStickers(isAttached = false).getOrThrow().stickers.orEmpty().filterNotNull()
        val favorite = runCatching { client.getFavoriteStickers().getOrThrow().stickers.orEmpty().filterNotNull() }
            .getOrDefault(emptyList())
        (favorite + recent).distinctBy { it.sticker.id }.map(::mapSticker)
    }

    /** Сохранённые GIF пользователя из Telegram. */
    suspend fun loadSavedGifs(): List<GifItem> = withContext(Dispatchers.IO) {
        client.getSavedAnimations().getOrThrow().animations.orEmpty().filterNotNull().map { a ->
            track(a.animation)
            track(a.thumbnail?.file)
            GifItem(
                fileId = a.animation.id,
                thumbFileId = a.thumbnail?.file?.id,
                width = a.width,
                height = a.height,
                duration = a.duration,
            )
        }
    }

    suspend fun sendAnimationById(chatId: Long, gif: GifItem) = sendContent(
        chatId,
        InputMessageAnimation(
            animation = InputAnimation(
                animation = InputFileId(id = gif.fileId),
                thumbnail = null,
                addedStickerFileIds = IntArray(0),
                duration = gif.duration.coerceAtLeast(0),
                width = gif.width.coerceAtLeast(0),
                height = gif.height.coerceAtLeast(0),
            ),
            caption = null,
            showCaptionAboveMedia = false,
            hasSpoiler = false,
        ),
    )

    /** Отправляет фото из локального файла. */
    suspend fun sendPhoto(chatId: Long, path: String, caption: String = "") = sendContent(
        chatId,
        InputMessagePhoto(
            photo = InputPhoto(
                photo = InputFileLocal(path = path),
                thumbnail = null,
                video = null,
                addedStickerFileIds = IntArray(0),
                width = 0,
                height = 0,
            ),
            caption = captionOf(caption),
            showCaptionAboveMedia = false,
            selfDestructType = null,
            hasSpoiler = false,
        ),
    )

    private suspend fun albumSendOptions(chatId: Long): MessageSendOptions {
        val paidStars = chatPaidStars(chatId)
        return MessageSendOptions(
            suggestedPostInfo = null,
            disableNotification = false,
            fromBackground = false,
            protectContent = false,
            allowPaidBroadcast = false,
            paidMessageStarCount = paidStars,
            updateOrderOfInstalledStickerSets = false,
            schedulingState = null,
            effectId = 0L,
            sendingId = 0,
            onlyPreview = false,
        ).withUniqueSendingId()
    }

    /** Отправляет 2–10 фото одним альбомом; подпись цепляется к первому фото. */
    suspend fun sendPhotoAlbum(chatId: Long, paths: List<String>, caption: String = "") {
        val contents: List<InputMessageContent> = paths.take(10).mapIndexed { index, path ->
            InputMessagePhoto(
                photo = InputPhoto(
                    photo = InputFileLocal(path = path),
                    thumbnail = null,
                    video = null,
                    addedStickerFileIds = IntArray(0),
                    width = 0,
                    height = 0,
                ),
                caption = if (index == 0) captionOf(caption) else null,
                showCaptionAboveMedia = false,
                selfDestructType = null,
                hasSpoiler = false,
            )
        }
        client.sendMessageAlbum(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = albumSendOptions(chatId),
            inputMessageContents = contents.toTypedArray(),
        ).getOrThrow()
    }

    /** Отправляет 2–10 файлов одним альбомом документов; подпись цепляется к первому. */
    suspend fun sendDocumentAlbum(chatId: Long, paths: List<String>, caption: String = "") {
        val contents: List<InputMessageContent> = paths.take(10).mapIndexed { index, path ->
            InputMessageDocument(
                document = InputDocument(
                    document = InputFileLocal(path = path),
                    thumbnail = null,
                    disableContentTypeDetection = false,
                ),
                caption = if (index == 0) captionOf(caption) else null,
            )
        }
        client.sendMessageAlbum(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = albumSendOptions(chatId),
            inputMessageContents = contents.toTypedArray(),
        ).getOrThrow()
    }

    /** Отправляет любой файл документом (так же уходят видео из галереи). */
    suspend fun sendDocument(chatId: Long, path: String, caption: String = "") = sendContent(
        chatId,
        InputMessageDocument(
            document = InputDocument(
                document = InputFileLocal(path = path),
                thumbnail = null,
                disableContentTypeDetection = false,
            ),
            caption = captionOf(caption),
        ),
    )

    /** Отправляет голосовое сообщение (ogg/opus) длительностью [duration] секунд. */
    suspend fun sendVoice(chatId: Long, path: String, duration: Int, replyToId: Long? = null) = sendContent(
        chatId,
        InputMessageVoiceNote(
            voiceNote = InputFileLocal(path = path),
            duration = duration,
            waveform = ByteArray(0),
            caption = null,
            selfDestructType = null,
        ),
        replyToId = replyToId,
    )

    /** Отправляет видеосообщение-кружок (квадратный mp4, [length] — диаметр в пикселях). */
    suspend fun sendVideoNote(chatId: Long, path: String, duration: Int, length: Int, replyToId: Long? = null) = sendContent(
        chatId,
        InputMessageVideoNote(
            videoNote = InputFileLocal(path = path),
            thumbnail = null,
            duration = duration,
            length = length,
            selfDestructType = null,
        ),
        replyToId = replyToId,
    )

    /** Отправляет опрос (обычный, без режима викторины). */
    suspend fun sendPoll(chatId: Long, question: String, options: List<String>, anonymous: Boolean, multiple: Boolean) =
        sendContent(
            chatId,
            InputMessagePoll(
                question = FormattedText(text = question, entities = emptyArray()),
                options = options.map {
                    InputPollOption(text = FormattedText(text = it, entities = emptyArray()), media = null)
                }.toTypedArray(),
                description = FormattedText(text = "", entities = emptyArray()),
                media = null,
                isAnonymous = anonymous,
                allowsMultipleAnswers = multiple,
                allowsRevoting = true,
                membersOnly = false,
                countryCodes = emptyArray(),
                shuffleOptions = false,
                hideResultsUntilCloses = false,
                type = InputPollTypeRegular(allowAddingOptions = false),
                openPeriod = 0,
                closeDate = 0,
                isClosed = false,
            ),
        )

    /** Отправляет геопозицию; [livePeriod] > 0 — трансляция на столько секунд. */
    suspend fun sendLocation(
        chatId: Long, latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int = 0,
    ) {
        val point = dev.g000sha256.tdl.dto.Location(latitude = latitude, longitude = longitude, horizontalAccuracy = accuracy)
        val content: InputMessageContent = if (livePeriod > 0) {
            InputMessageLiveLocation(
                location = LiveLocation(location = point, livePeriod = livePeriod, heading = 0, proximityAlertRadius = 0),
            )
        } else {
            InputMessageLocation(location = point)
        }
        sendContent(chatId, content)
    }

    /** Останавливает свою трансляцию геопозиции в сообщении. */
    suspend fun stopLiveLocation(chatId: Long, messageId: Long) {
        liveLocation.untrack(chatId, messageId)
        client.editMessageLiveLocation(
            chatId = chatId,
            messageId = messageId,
            replyMarkup = null,
            location = null,
        ).getOrThrow()
    }

    /** Обновляет координаты одной своей трансляции; [livePeriod] — её исходный период в секундах. */
    suspend fun updateLiveLocation(
        chatId: Long, messageId: Long, latitude: Double, longitude: Double, accuracy: Double, livePeriod: Int,
    ) {
        client.editMessageLiveLocation(
            chatId = chatId,
            messageId = messageId,
            replyMarkup = null,
            location = LiveLocation(
                location = dev.g000sha256.tdl.dto.Location(latitude = latitude, longitude = longitude, horizontalAccuracy = accuracy),
                livePeriod = livePeriod,
                heading = 0,
                proximityAlertRadius = 0,
            ),
        ).getOrThrow()
    }

    private fun locationSummary(l: LocationItem): String = when {
        l.title.isNotBlank() -> "📍 ${l.title}"
        l.isLive -> "📍 " + tr("Трансляция геопозиции")
        else -> "📍 " + tr("Геопозиция")
    }

    private fun MessageContent.toLocationItem(): LocationItem? {
        val now = System.currentTimeMillis() / 1000
        return when (this) {
            is MessageLocation -> LocationItem(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = location.horizontalAccuracy,
            )
            is MessageLiveLocation -> {
                val live = location
                val point = live.location
                LocationItem(
                    latitude = point.latitude,
                    longitude = point.longitude,
                    accuracy = point.horizontalAccuracy,
                    livePeriod = live.livePeriod,
                    liveUntil = if (expiresIn > 0) now + expiresIn else 0L,
                    heading = live.heading,
                )
            }
            is MessageVenue -> LocationItem(
                latitude = venue.location.latitude,
                longitude = venue.location.longitude,
                title = venue.title,
                address = venue.address,
            )
            else -> null
        }
    }

    /** Включает или выключает уведомления чата; остальные настройки уведомлений сохраняются. */
    suspend fun setMuted(chatId: Long, muted: Boolean) {
        val cur = client.getChat(chatId = chatId).getOrThrow().notificationSettings
        client.setChatNotificationSettings(
            chatId = chatId,
            notificationSettings = ChatNotificationSettings(
                useDefaultMuteFor = false,
                muteFor = if (muted) MUTE_FOREVER else 0,
                useDefaultSound = cur.useDefaultSound,
                soundId = cur.soundId,
                useDefaultShowPreview = cur.useDefaultShowPreview,
                showPreview = cur.showPreview,
                useDefaultMuteStories = cur.useDefaultMuteStories,
                muteStories = cur.muteStories,
                useDefaultStorySound = cur.useDefaultStorySound,
                storySoundId = cur.storySoundId,
                useDefaultShowStoryPoster = cur.useDefaultShowStoryPoster,
                showStoryPoster = cur.showStoryPoster,
                useDefaultDisablePinnedMessageNotifications = cur.useDefaultDisablePinnedMessageNotifications,
                disablePinnedMessageNotifications = cur.disablePinnedMessageNotifications,
                useDefaultDisableMentionNotifications = cur.useDefaultDisableMentionNotifications,
                disableMentionNotifications = cur.disableMentionNotifications,
            ),
        ).getOrThrow()
    }

    /** Удалённые в Telegram сообщения чата, сохранённые архивом шпиона (от новых к старым). */
    suspend fun deletedMessages(chatId: Long): List<MessageItem> =
        spySnapshot(chatId).deleted.sortedByDescending { it.id }

    /** Ставит новую аватарку текущему пользователю из локального файла и возвращает обновлённый профиль. */
    suspend fun setProfilePhoto(path: String): ProfileItem {
        client.setProfilePhoto(
            photo = InputChatPhotoStatic(photo = InputFileLocal(path = path)),
            isPublic = false,
        ).getOrThrow()
        return loadProfile()
    }

    /** Удаляет конкретную свою аватарку из [ownAvatarHistory] (id фото зашит в имени файла). */
    suspend fun deleteProfilePhoto(media: MediaItem) {
        val id = media.name.substringBeforeLast('.').substringAfterLast('_').toLongOrNull()
            ?: error("Не удалось определить фото")
        client.deleteProfilePhoto(profilePhotoId = id).getOrThrow()
    }

    /** Удаляет текущую (самую новую) аватарку пользователя; предыдущая становится текущей. */
    suspend fun deleteCurrentProfilePhoto() {
        val me = client.getMe().getOrThrow()
        val current = client.getUserProfilePhotos(userId = me.id, offset = 0, limit = 1).getOrThrow()
            .photos.orEmpty().filterNotNull().firstOrNull() ?: return
        client.deleteProfilePhoto(profilePhotoId = current.id).getOrThrow()
    }

    /** Подписаться на канал / вступить в группу. */
    suspend fun joinChat(chatId: Long) {
        client.joinChat(chatId = chatId).getOrThrow()
    }

    /** Выйти из группы или канала. */
    suspend fun leaveChat(chatId: Long) {
        client.leaveChat(chatId = chatId).getOrThrow()
    }

    private fun membersText(count: Int, channel: Boolean): String {
        val word = if (channel) plural(count, tr("подписчик"), tr("подписчика"), tr("подписчиков"))
        else plural(count, tr("участник"), tr("участника"), tr("участников"))
        return "%,d %s".format(count, word)
    }

    private fun plural(n: Int, one: String, few: String, many: String): String =
        app.materialgram.core.i18n.Localization.pluralForm(n, one, few, many)

    /** Все контакты пользователя. */
    suspend fun loadContacts(): List<ContactItem> {
        val ids = client.getContacts().getOrThrow().userIds.toList()
        return coroutineScope {
            ids.map { id ->
                async {
                    (client.getUser(userId = id) as? TdlResult.Success)?.result?.toContact()
                }
            }.awaitAll().filterNotNull()
        }
    }

    /** Текущий пользователь. */
    suspend fun loadProfile(): ProfileItem {
        val me = client.getMe().getOrThrow()
        _ownUserId.value = me.id
        _ownPremium.value = me.isPremium
        val avatar = me.profilePhoto?.big ?: me.profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return ProfileItem(
            id = me.id,
            name = "${me.firstName} ${me.lastName}".trim(),
            phone = if (me.phoneNumber.isEmpty()) "" else "+${me.phoneNumber}",
            username = me.usernames?.activeUsernames?.firstOrNull(),
            avatarFileId = avatar?.id,
        )
    }

    /**
     * Все аватарки чата, от новых к старым. У пользователя — вся история фото профиля,
     * у группы и канала (или если история скрыта настройками приватности) — только текущее фото.
     */
    /** Похожие публичные каналы и группы: до 10 штук, как их отдаёт TDLib. */
    suspend fun similarChats(chatId: Long): List<SimilarChatItem> = coroutineScope {
        val ids = client.getChatSimilarChats(chatId = chatId).getOrThrow().chatIds.toList()
        ids.map { id ->
            async {
                val chat = runCatching { client.getChat(chatId = id).getOrThrow() }.getOrNull()
                    ?: return@async null
                val type = chat.type as? ChatTypeSupergroup
                val group = type?.let {
                    runCatching { client.getSupergroup(supergroupId = it.supergroupId).getOrThrow() }.getOrNull()
                }
                val username = group?.usernames?.activeUsernames?.firstOrNull()
                val subtitle = username?.let { "@$it" } ?: when {
                    type?.isChannel == true -> tr("Канал")
                    type != null -> tr("Группа")
                    else -> tr("Чат")
                }
                SimilarChatItem(
                    chatId = id,
                    title = chat.title,
                    subtitle = subtitle,
                    photoFileId = chat.photo?.small?.id,
                )
            }
        }.awaitAll().filterNotNull()
    }

    suspend fun avatarHistory(chatId: Long): List<MediaItem> {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type
        if (type is ChatTypePrivate) {
            val history = userAvatarHistory(type.userId)
            if (history.isNotEmpty()) return history
        }
        val big = chat.photo?.big ?: return emptyList()
        track(big)
        return listOf(avatarMedia(big, "avatar_${chat.id}.jpg"))
    }

    /** История аватарок текущего пользователя, от новых к старым. */
    suspend fun ownAvatarHistory(): List<MediaItem> =
        userAvatarHistory(client.getMe().getOrThrow().id)

    private suspend fun userAvatarHistory(userId: Long): List<MediaItem> {
        val photos = (client.getUserProfilePhotos(userId = userId, offset = 0, limit = 100) as? TdlResult.Success)
            ?.result?.photos.orEmpty().filterNotNull()
        return photos.mapNotNull { p ->
            val sizes = p.sizes.orEmpty().filterNotNull()
            val full = sizes.maxByOrNull { it.width.toLong() * it.height } ?: return@mapNotNull null
            val preview = sizes.firstOrNull { maxOf(it.width, it.height) >= 600 } ?: full
            track(full.photo)
            track(preview.photo)
            MediaItem(
                kind = MediaKind.PHOTO,
                fileId = full.photo.id,
                previewFileId = preview.photo.id,
                width = full.width,
                height = full.height,
                name = "avatar_${userId}_${p.id}.jpg",
                mimeType = "image/jpeg",
                size = sizeOf(full.photo),
                miniThumb = p.minithumbnail?.data,
            )
        }
    }

    private fun avatarMedia(file: TdFile, name: String) = MediaItem(
        kind = MediaKind.PHOTO,
        fileId = file.id,
        previewFileId = null,
        width = 0,
        height = 0,
        name = name,
        mimeType = "image/jpeg",
        size = sizeOf(file),
        miniThumb = null,
    )

    /** Перечитывает данные текущего пользователя из TDLib и обновляет [ownPremium]. */
    suspend fun refreshOwnPremium(): Boolean? = runCatching { client.getMe().getOrThrow() }
        .onSuccess { me ->
            _ownUserId.value = me.id
            _ownPremium.value = me.isPremium
        }
        .getOrNull()
        ?.isPremium

    /** true, если у текущего пользователя подключён Telegram Premium. */
    suspend fun isPremium(): Boolean = refreshOwnPremium() ?: false

    /** Число активных сеансов («Устройства») или null, если получить не удалось. */
    suspend fun activeSessionsCount(): Int? =
        (client.getActiveSessions() as? TdlResult.Success)?.result?.sessions?.size

    /** Личный чат с поддержкой Telegram; возвращает id чата. */
    suspend fun openSupportChat(): Long =
        openPrivateChat(client.getSupportUser().getOrThrow().id)

    /** Открывает (создаёт при необходимости) личный чат и возвращает его id. */
    suspend fun openPrivateChat(userId: Long): Long =
        runCatching { client.createPrivateChat(userId = userId, force = false).getOrThrow().id }
            .getOrElse { client.createPrivateChat(userId = userId, force = true).getOrThrow().id }

    /** Создаёт группу с выбранными участниками; описание и фото ставятся следующими шагами. */
    suspend fun createGroup(title: String, description: String, userIds: List<Long>, photoPath: String?): CreatedChat {
        val created = client.createNewBasicGroupChat(
            userIds = userIds.toLongArray(),
            title = title.trim(),
            messageAutoDeleteTime = 0,
        ).getOrThrow()
        val chatId = created.chatId
        val warnings = ArrayList<String>()
        val failed = created.failedToAddMembers.failedToAddMembers.size
        if (failed > 0) warnings += tr("Не удалось добавить участников: {0}", failed)
        if (description.isNotBlank()) {
            runCatching { client.setChatDescription(chatId = chatId, description = description.trim()).getOrThrow() }
                .onFailure { warnings += tr("Не удалось сохранить описание") }
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chatId, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return CreatedChat(chatId, warnings)
    }

    /** Создаёт канал; при непустом [username] делает его публичным. */
    suspend fun createChannel(title: String, description: String, username: String?, photoPath: String?): CreatedChat {
        val chat = client.createNewSupergroupChat(
            title = title.trim(),
            isForum = false,
            isChannel = true,
            description = description.trim(),
            location = null,
            messageAutoDeleteTime = 0,
            forImport = false,
        ).getOrThrow()
        val warnings = ArrayList<String>()
        if (!username.isNullOrBlank()) {
            val supergroupId = (chat.type as? ChatTypeSupergroup)?.supergroupId
            val ok = supergroupId != null && runCatching {
                client.setSupergroupUsername(supergroupId = supergroupId, username = username).getOrThrow()
            }.isSuccess
            if (!ok) warnings += tr("Не удалось задать публичный адрес, канал остался приватным")
        }
        if (photoPath != null) {
            runCatching { setNewChatPhoto(chat.id, photoPath) }.onFailure { warnings += tr("Не удалось поставить фото") }
        }
        return CreatedChat(chat.id, warnings)
    }

    private suspend fun setNewChatPhoto(chatId: Long, path: String) {
        client.setChatPhoto(
            chatId = chatId,
            photo = InputChatPhotoStatic(photo = InputFileLocal(path = path)),
        ).getOrThrow()
    }

    /** Проверяет, свободен ли адрес для нового публичного канала. */
    suspend fun checkNewChatUsername(username: String): UsernameCheck =
        when (client.checkChatUsername(chatId = 0L, username = username).getOrThrow()) {
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultOk -> UsernameCheck.Ok
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameInvalid -> UsernameCheck.Invalid
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultUsernameOccupied -> UsernameCheck.Occupied
            is dev.g000sha256.tdl.dto.CheckChatUsernameResultPublicChatsTooMany -> UsernameCheck.TooMany
            else -> UsernameCheck.Unavailable
        }

    /** Ищет пользователя или публичный чат по @username; null — такого нет. */
    suspend fun resolveUsername(username: String): Long? =
        client.searchPublicChat(username.trim().removePrefix("@")).okOrNull()?.id

    /** Страница истории звонков. Для первой страницы передайте пустой [offset]. */
    suspend fun loadCalls(offset: String, onlyMissed: Boolean, limit: Int = 40): CallPage {
        val found = client.searchCallMessages(
            offset = offset,
            limit = limit,
            onlyMissed = onlyMissed,
        ).getOrThrow()
        val rawMsgs = found.messages.orEmpty().filterNotNull()
        val callMsgs = rawMsgs.filter { it.content is MessageCall }
        val knownStates = chatStates.value
        val chatCache = HashMap<Long, Pair<String, Int?>?>()
        val missingIds = ArrayList<Long>()
        callMsgs.map { it.chatId }.distinct().forEach { id ->
            val st = knownStates[id]
            if (st != null) chatCache[id] = st.title to st.avatarFileId
            else missingIds += id
        }
        if (missingIds.isNotEmpty()) {
            coroutineScope {
                missingIds.map { id -> async { id to callChatInfo(id) } }.awaitAll()
            }.forEach { (id, info) -> chatCache[id] = info }
        }
        val items = callMsgs.map { message ->
            val call = message.content as MessageCall
            val info = chatCache[message.chatId]
            val reason = call.discardReason
            val kind = when {
                reason is CallDiscardReasonMissed -> CallKind.MISSED
                reason is CallDiscardReasonDeclined -> CallKind.DECLINED
                message.isOutgoing -> CallKind.OUTGOING
                else -> CallKind.INCOMING
            }
            CallItem(
                messageId = message.id,
                chatId = message.chatId,
                title = info?.first.orEmpty(),
                avatarFileId = info?.second,
                isOutgoing = message.isOutgoing,
                isVideo = call.isVideo,
                kind = kind,
                duration = call.duration,
                date = message.date,
            )
        }
        return CallPage(items, found.nextOffset.orEmpty())
    }

    /** Имя и id аватарки пользователя для карточки звонка. */
    suspend fun userCardInfo(userId: Long): Pair<String, Int?> {
        val user = client.getUser(userId = userId).getOrThrow()
        val avatar = user.profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return "${user.firstName} ${user.lastName}".trim() to avatar?.id
    }

    private suspend fun callChatInfo(chatId: Long): Pair<String, Int?>? {
        val chat = (client.getChat(chatId = chatId) as? TdlResult.Success)?.result ?: return null
        val avatar = chat.photo?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        return chat.title to avatar?.id
    }

    /** Текст статуса пользователя; для скрытого статуса добавляется последний известный онлайн из архива шпиона. */
    private suspend fun statusText(user: User): String {
        val st = user.status
        val text0 = when (st) {
            is UserStatusOnline -> tr("в сети")
            is UserStatusOffline ->
                tr("был(а) ") + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    .format(Date(st.wasOnline * 1000L))
            is UserStatusRecently -> tr("был(а) недавно")
            is UserStatusLastWeek -> tr("был(а) на этой неделе")
            is UserStatusLastMonth -> tr("был(а) в этом месяце")
            else -> tr("был(а) давно")
        }
        val approx = if (settings.spyPrefs.value.saveLastOnline && st !is UserStatusOnline && st !is UserStatusOffline) {
            io { spy.lastSeen(user.id) }
        } else null
        return if (approx != null) {
            "$text0 (≈ " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(approx * 1000L)) + ")"
        } else text0
    }

    private suspend fun User.toContact(): ContactItem {
        val avatar = profilePhoto?.small
        if (avatar != null) {
            track(avatar)
            if (!avatar.local.isDownloadingCompleted) download(avatar.id, priority = 1)
        }
        val st = status
        val text = statusText(this)
        return ContactItem(
            id = id,
            name = "$firstName $lastName".trim().ifEmpty { tr("Без имени") },
            statusText = text,
            online = st is UserStatusOnline,
            avatarFileId = avatar?.id,
        )
    }

    private val backfilling = ConcurrentHashMap.newKeySet<Long>()
    private val emptyBackfilled = ConcurrentHashMap.newKeySet<Long>()
    private val backfillGate = Semaphore(4)

    /**
     * TDLib при старте часто отдаёт чат без последнего сообщения (оно ещё лежит в базе): тогда в списке
     * пропадают текст и время. Спрашиваем у TDLib актуальный чат, а если и там пусто — берём из истории.
     */
    private fun backfillLastMessage(chatId: Long) {
        if (chatId in emptyBackfilled || !backfilling.add(chatId)) return
        scope.launch {
            try {
                val last = backfillGate.withPermit {
                    runCatching { client.getChat(chatId = chatId).getOrThrow().lastMessage?.toItem() }.getOrNull()
                        ?: runCatching {
                            client.getChatHistory(chatId = chatId, fromMessageId = 0L, offset = 0, limit = 1, onlyLocal = false)
                                .getOrThrow().messages.orEmpty().filterNotNull().firstOrNull()?.toItem()
                        }.getOrNull()
                }
                if (last != null) {
                    chatStates.update { map ->
                        val s = map[chatId] ?: return@update map
                        if (s.lastMessage != null) map else map + (chatId to s.copy(lastMessage = last))
                    }
                    publish()
                } else {
                    emptyBackfilled.add(chatId)
                }
            } finally {
                backfilling.remove(chatId)
            }
        }
    }

    private fun publish() {
        val all = chatStates.value.values.map { state ->
            ChatItem(
                id = state.id,
                title = state.title,
                lastMessage = state.lastMessage?.summary.orEmpty(),
                lastMessageDate = state.lastMessage?.date ?: 0,
                unreadCount = state.unreadCount,
                order = state.order,
                avatarPath = state.avatarPath,
                avatarFileId = state.avatarFileId,
                folderOrders = state.folderOrders,
                archiveOrder = state.archiveOrder,
                muted = state.muted,
                pinnedLists = state.pinnedLists,
                lastOutgoing = state.lastMessage?.isOutgoing == true,
                lastRead = state.lastMessage?.let { it.isOutgoing && it.id <= state.lastReadOutboxId } == true,
                lastMessageEmojis = state.lastMessage?.emojis.orEmpty(),
                emojiStatusId = state.emojiStatusId,
                draftText = state.draftText,
                unreadMentionCount = state.unreadMentionCount,
                unreadReactionCount = state.unreadReactionCount,
                unreadPollVoteCount = state.unreadPollVoteCount,
            )
        }
        _chats.value = all.filter { it.order != 0L }.sortedByDescending { it.order }
        _archivedChats.value = all.filter { it.archiveOrder != 0L }.sortedByDescending { it.archiveOrder }
    }

    /** Закрепляет чат в главном списке ([folderId] = null) или в папке. */
    suspend fun setPinned(chatId: Long, folderId: Int?, pinned: Boolean) {
        val list = if (folderId == null) ChatListMain() else ChatListFolder(chatFolderId = folderId)
        client.toggleChatIsPinned(chatList = list, chatId = chatId, isPinned = pinned).getOrThrow()
    }

    /** Можно ли удалить историю/сообщения чата для всех участников. */
    suspend fun canDeleteForAll(chatId: Long): Boolean = runCatching {
        client.getChat(chatId = chatId).getOrThrow().canBeDeletedForAllUsers
    }.getOrDefault(false)

    /** Очищает историю сообщений чата (оставляя чат в списке); [revoke] = true — у обоих в ЛС. */
    suspend fun clearHistory(chatId: Long, revoke: Boolean = false) {
        client.deleteChatHistory(chatId = chatId, removeFromChatList = false, revoke = revoke).getOrThrow()
    }

    /** Убирает чат из списка: из групп и каналов выходит, переписку очищает (при [revoke] = true — у обоих). */
    suspend fun removeChat(chatId: Long, revoke: Boolean = false) {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val type = chat.type
        if (type is ChatTypeSupergroup || type is ChatTypeBasicGroup) {
            runCatching { client.leaveChat(chatId = chatId).getOrThrow() }
            runCatching {
                client.deleteChatHistory(chatId = chatId, removeFromChatList = true, revoke = false).getOrThrow()
            }
        } else {
            client.deleteChatHistory(
                chatId = chatId,
                removeFromChatList = true,
                revoke = revoke && chat.canBeDeletedForAllUsers,
            ).getOrThrow()
        }
    }

    /** Переносит чат в архив или возвращает в главный список. */
    suspend fun setChatArchived(chatId: Long, archived: Boolean) {
        val list = if (archived) ChatListArchive() else ChatListMain()
        client.addChatToList(chatId = chatId, chatList = list).getOrThrow()
    }

    private fun bodyOf(c: MessageContent, isOutgoing: Boolean): String = when (c) {
        is MessageText -> c.text.text
        is MessagePhoto -> c.caption.text
        is MessageVideo -> c.caption.text
        is MessageAnimation -> c.caption.text
        is MessageSticker -> ""
        is MessageAnimatedEmoji -> ""
        is MessageDocument -> c.caption.text
        is MessageVoiceNote -> c.caption.text
        is MessageAudio -> c.caption.text
        is MessagePaidMedia -> c.caption.text
        is MessageVideoNote -> ""
        is MessageCall -> formatCallMessage(c, isOutgoing)
        is MessageGift -> buildString {
            append("🎁 ")
            append(tr("Подарок"))
            if (c.gift.starCount > 0) append(" · ⭐ ${formatStars(c.gift.starCount)}")
            if (c.uniqueGiftNumber > 0) append(" #${c.uniqueGiftNumber}")
            if (c.text.text.isNotBlank()) append("\n${c.text.text}")
        }
        is MessageUpgradedGift -> buildString {
            append("💎 ")
            append("${c.gift.title} #${c.gift.number}")
            if (c.gift.name.isNotBlank()) append("\nhttps://t.me/nft/${c.gift.name}")
        }
        is MessageRefundedUpgradedGift -> "↩️ ${tr("Возврат коллекционного подарка")}"
        is MessageUpgradedGiftPurchaseOffer -> "💎 ${tr("Предложение о покупке подарка")}"
        is MessageGiftedStars -> "⭐ ${tr("Подарок: {0} звёзд", formatStars(c.starCount))}"
        is MessageGiftedPremium -> "✨ ${tr("Подарок: Telegram Premium ({0} мес.)", c.monthCount)}"
        is MessageGiveaway -> buildString {
            append("🎁 ")
            append(tr("Розыгрыш"))
            append(" · ")
            append(tr("Победителей: {0}", c.winnerCount))
            when (val prize = c.prize) {
                is GiveawayPrizePremium -> append(" · Telegram Premium (${prize.monthCount} мес.)")
                is GiveawayPrizeStars -> append(" · ⭐ ${formatStars(prize.starCount)}")
            }
            if (c.parameters.prizeDescription.isNotBlank()) append("\n${c.parameters.prizeDescription}")
        }
        is MessageGiveawayWinners -> buildString {
            append("🏆 ")
            append(tr("Победители розыгрыша"))
            append(" · ")
            append(tr("Победителей: {0}", c.winnerCount))
            if (c.prizeDescription.isNotBlank()) append("\n${c.prizeDescription}")
        }
        is MessageGiveawayCompleted -> buildString {
            append("🎁 ")
            append(tr("Розыгрыш завершён"))
            append(" · ")
            append(tr("Победителей: {0}", c.winnerCount))
        }
        is MessageLocation, is MessageVenue -> ""
        else -> typeLabel(c)
    }

    private fun formatCallMessage(call: MessageCall, isOutgoing: Boolean): String {
        val reason = call.discardReason
        val typeStr = if (call.isVideo) tr("видеозвонок") else tr("звонок")
        val dur = if (call.duration > 0) " (${formatCallDuration(call.duration)})" else ""
        return when {
            reason is CallDiscardReasonMissed -> tr("Пропущенный {0}", typeStr)
            reason is CallDiscardReasonDeclined -> tr("Отклонённый {0}", typeStr)
            isOutgoing -> if (call.duration > 0) tr("Исходящий {0}{1}", typeStr, dur) else tr("Исходящий {0} (без ответа)", typeStr)
            else -> tr("Входящий {0}{1}", typeStr, dur)
        }
    }

    private fun formatCallDuration(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** Человекочитаемое название типа сообщения без отдельной поддержки в UI. */
    private fun typeLabel(c: MessageContent): String {
        val name = c::class.simpleName?.removePrefix("Message") ?: return tr("[Сообщение]")
        val label = when (name) {
            "Sticker" -> tr("Стикер")
            "Audio" -> tr("Аудио")
            "Voice", "VoiceNote" -> tr("Голосовое сообщение")
            "Location" -> tr("Геопозиция")
            "Venue" -> tr("Место")
            "Contact" -> tr("Контакт")
            "Poll" -> tr("Опрос")
            "Dice" -> tr("Кубик")
            "Game" -> tr("Игра")
            "Invoice" -> tr("Счёт")
            "Story" -> tr("История")
            "Call" -> tr("Звонок")
            "PinMessage" -> tr("Сообщение закреплено")
            "ChatJoinByLink", "ChatJoinByRequest", "ChatAddMembers" -> tr("Новый участник")
            "ChatDeleteMember" -> tr("Участник вышел")
            "ChatChangeTitle" -> tr("Название изменено")
            "ChatChangePhoto" -> tr("Фото изменено")
            "ChatDeletePhoto" -> tr("Фото удалено")
            "BasicGroupChatCreate", "SupergroupChatCreate" -> tr("Чат создан")
            "ContactRegistered" -> tr("Присоединился к Telegram")
            "PaidMessagesRefunded" -> tr("Звёзды за сообщения возвращены")
            "PaidMessagePriceChanged" -> tr("Цена сообщений изменена")
            "Gift" -> tr("Подарок")
            "Giveaway" -> tr("Розыгрыш")
            "GiveawayWinners" -> tr("Победители розыгрыша")
            "GiveawayCompleted" -> tr("Розыгрыш завершён")
            "GiftedStars" -> tr("Подарок: звёзды")
            "GiftedPremium" -> tr("Подарок: Premium")
            "Unsupported" -> tr("Это сообщение не поддерживается")
            else -> tr("Сообщение")
        }
        return "[$label]"
    }

    private fun summaryOf(body: String, media: MediaItem?): String = when {
        media != null && media.locked && body.isEmpty() -> tr("⭐ {0} · Платное медиа", formatStars(media.paidStars))
        media == null || body.isNotEmpty() -> body
        media.kind == MediaKind.DOCUMENT -> media.name.ifEmpty { media.kind.label }
        media.kind == MediaKind.AUDIO -> listOf(media.artist, media.name).filter { it.isNotBlank() }.joinToString(" — ").ifEmpty { media.kind.label }
        else -> media.kind.label
    }

    private fun MessageInteractionInfo?.toReactions(): List<ReactionItem> =
        this?.reactions?.reactions.orEmpty().filterNotNull().mapNotNull { r ->
            val recent = r.recentSenderIds.orEmpty().mapNotNull { senderKey(it) }
            val paidStars = this?.reactions?.paidReactors.orEmpty().filterNotNull()
                .filter { it.senderId != null }
                .sumOf { it.starCount }
            when (val type = r.type) {
                is ReactionTypeEmoji -> ReactionItem(type.emoji, r.totalCount, r.isChosen, recentSenderKeys = recent)
                is ReactionTypeCustomEmoji ->
                    ReactionItem("ce:${type.customEmojiId}", r.totalCount, r.isChosen, type.customEmojiId, recent)
                is dev.g000sha256.tdl.dto.ReactionTypePaid ->
                    ReactionItem("⭐", r.totalCount, r.isChosen, paidStars = paidStars)
            }
        }

    private fun senderKey(sender: dev.g000sha256.tdl.dto.MessageSender): Long = when (sender) {
        is dev.g000sha256.tdl.dto.MessageSenderUser -> sender.userId
        is dev.g000sha256.tdl.dto.MessageSenderChat -> sender.chatId
    }

    /**
     * Одно «сломавшееся» сообщение (платное медиа, неизвестный тип контента) не должно ронять загрузку всей истории
     * или появление чата в списке: при ошибке разбора возвращаем простую заглушку.
     */
    private fun Message.toItem(): MessageItem = try {
        toItemUnsafe()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        AppLog.w("ChatRepository", "toItem failed for message $id in chat $chatId", e)
        MessageItem(
            id = id,
            chatId = chatId,
            text = if (paidMessageStarCount > 0) tr("⭐ {0} · Платное сообщение", formatStars(paidMessageStarCount)) else typeLabel(content),
            isOutgoing = isOutgoing,
            date = date,
            paidMessageStars = paidMessageStarCount,
        )
    }

    private fun Message.toItemUnsafe(): MessageItem {
        val c = content
        val paidAlbum = c.toPaidAlbum()
        val media = paidAlbum.firstOrNull() ?: c.toMedia(chatId, id)
        val callItem = (c as? MessageCall)?.let { call ->
            val reason = call.discardReason
            val kind = when {
                reason is CallDiscardReasonMissed -> CallKind.MISSED
                reason is CallDiscardReasonDeclined -> CallKind.DECLINED
                isOutgoing -> CallKind.OUTGOING
                else -> CallKind.INCOMING
            }
            CallItem(
                messageId = id,
                chatId = chatId,
                title = "",
                avatarFileId = null,
                isOutgoing = isOutgoing,
                isVideo = call.isVideo,
                kind = kind,
                duration = call.duration,
                date = date,
            )
        }
        val body = bodyOf(c, isOutgoing)
        val pollItem = (c as? MessagePoll)?.poll?.toItem()
        val locationItem = c.toLocationItem()
        if (isOutgoing && id != 0L && locationItem != null && locationItem.isLive && locationItem.liveUntil > System.currentTimeMillis() / 1000) {
            liveLocation.track(chatId, id, locationItem.livePeriod, locationItem.liveUntil)
        }
        return MessageItem(
            id = id,
            chatId = chatId,
            text = body,
            isOutgoing = isOutgoing,
            date = date,
            media = media,
            mediaAlbum = if (paidAlbum.size > 1) paidAlbum else emptyList(),
            call = callItem,
            summary = if (pollItem != null) "📊 ${pollItem.question}" else if (locationItem != null) locationSummary(locationItem) else summaryOf(body, media),
            senderUserId = (senderId as? MessageSenderUser)?.userId,
            senderChatId = (senderId as? MessageSenderChat)?.chatId,
            topicId = (topicId as? MessageTopicForum)?.forumTopicId ?: 0,
            reply = (replyTo as? MessageReplyToMessage)
                ?.takeIf { it.messageId != 0L }
                ?.let { ReplyRef(it.chatId, it.messageId, it.quote?.text?.text?.takeIf { q -> q.isNotBlank() }) },
            reactions = interactionInfo.toReactions(),
            commentCount = if (isChannelPost) interactionInfo?.replyInfo?.replyCount ?: 0 else 0,
            hasComments = isChannelPost && interactionInfo?.replyInfo != null,
            threadId = (topicId as? MessageTopicThread)?.messageThreadId ?: 0L,
            paidMessageStars = paidMessageStarCount,
            emojis = emojisOf(c),
            buttons = buttonsOf(this),
            replyKeyboard = replyKeyboardOf(this),
            removesKeyboard = replyMarkup is ReplyMarkupRemoveKeyboard,
            isService = c::class.simpleName?.removePrefix("Message") in ServiceContentNames,
            isChannelPost = isChannelPost,
            isGiveaway = c is MessageGiveaway || c is MessageGiveawayWinners || c is MessageGiveawayCompleted,
            poll = pollItem,
            forward = forwardInfo?.origin?.let { origin ->
                when (origin) {
                    is MessageOriginUser -> ForwardRef(key = origin.senderUserId)
                    is MessageOriginHiddenUser -> ForwardRef(hiddenName = origin.senderName)
                    is MessageOriginChat -> ForwardRef(key = origin.senderChatId, signature = origin.authorSignature)
                    is MessageOriginChannel -> ForwardRef(key = origin.chatId, signature = origin.authorSignature)
                }
            },
            links = linksOf(c),
            albumId = mediaAlbumId,
            savedTopicId = (topicId as? MessageTopicSavedMessages)?.savedMessagesTopicId ?: 0L,
            location = locationItem,
            viewCount = interactionInfo?.viewCount ?: 0,
            styles = stylesOf(c),
            // TDLib даёт ожидающим сообщениям id=0; sendingId — единственный способ их различать.
            stableKey = (sendingState as? MessageSendingStatePending)?.sendingId?.toLong() ?: 0L,
            sending = sendingState is MessageSendingStatePending,
            failed = sendingState is MessageSendingStateFailed,
            canRetry = (sendingState as? MessageSendingStateFailed)?.canRetry == true,
            sendError = (sendingState as? MessageSendingStateFailed)?.error?.message,
        )
    }

    private fun Poll.toItem(): PollItem {
        val quizType = type as? PollTypeQuiz
        val correct = quizType?.correctOptionIds?.toList().orEmpty()
        val opts = options.orEmpty().filterNotNull()
        return PollItem(
            id = id,
            question = question.text,
            options = opts.mapIndexed { index, o ->
                PollOptionItem(
                    text = o.text.text,
                    voters = o.voterCount,
                    percent = o.votePercentage,
                    chosen = o.isChosen,
                    beingChosen = o.isBeingChosen,
                    correct = index in correct,
                )
            },
            totalVoters = totalVoterCount,
            anonymous = isAnonymous,
            multiple = allowsMultipleAnswers,
            quiz = quizType != null,
            closed = isClosed,
            allowsRevoting = allowsRevoting,
            canSeeResults = canSeeResults,
        )
    }

    /** Голос в опросе: [optionIds] — позиции выбранных вариантов (с нуля); пустой список снимает голос. */
    suspend fun votePoll(chatId: Long, messageId: Long, optionIds: List<Int>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.setPollAnswer(chatId = chatId, messageId = messageId, optionIds = optionIds.toIntArray()).getOrThrow() }
                .map { }
        }

    /** Закрывает опрос (может только автор/админ). */
    suspend fun stopPoll(chatId: Long, messageId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.stopPoll(chatId = chatId, messageId = messageId, replyMarkup = null).getOrThrow() }
                .map { }
        }

    /** Проголосовавшие за вариант [optionId] (позиция с нуля); для анонимных опросов список пуст. */
    suspend fun pollVoters(
        chatId: Long,
        messageId: Long,
        optionId: Int,
        offset: Int,
        limit: Int = 50,
    ): PollVoterPage = coroutineScope {
        val result = client.getPollVoters(
            chatId = chatId,
            messageId = messageId,
            optionId = optionId,
            offset = offset,
            limit = limit,
        ).getOrThrow()
        val raw = result.voters.filterNotNull()
        val items = raw.map { voter -> async { toPollVoter(voter) } }.awaitAll().filterNotNull()
        preloadAvatars(items.mapNotNull { it.photoFileId })
        val next = offset + raw.size
        PollVoterPage(
            items = items,
            total = result.totalCount,
            nextOffset = if (raw.isNotEmpty() && next < result.totalCount) next else null,
        )
    }

    private suspend fun toPollVoter(voter: PollVoter): PollVoterItem? {
        val sender = voter.voterId
        val userId = (sender as? MessageSenderUser)?.userId
        val senderChatId = (sender as? MessageSenderChat)?.chatId
        if (userId == null && senderChatId == null) return null
        val user = userId?.let { id -> runCatching { client.getUser(userId = id).getOrThrow() }.getOrNull() }
        val chat = senderChatId?.let { id -> runCatching { client.getChat(chatId = id).getOrThrow() }.getOrNull() }
        val name = "${user?.firstName.orEmpty()} ${user?.lastName.orEmpty()}".trim()
            .ifEmpty { chat?.title ?: tr("Пользователь") }
        return PollVoterItem(
            key = userId ?: senderChatId!!,
            userId = userId,
            name = name,
            username = user?.usernames?.activeUsernames?.firstOrNull(),
            photoFileId = (user?.profilePhoto?.small ?: chat?.photo?.small)?.id,
            date = voter.date,
        )
    }

    /** Есть ли у сообщения статистика: без неё getMessagePublicForwards вернёт ошибку. */
    suspend fun canGetMessageStatistics(chatId: Long, messageId: Long): Boolean = runCatching {
        client.getMessageProperties(chatId = chatId, messageId = messageId).getOrThrow().canGetStatistics
    }.getOrDefault(false)

    /**
     * Публичные репосты поста канала: другие каналы и истории. Доступно, только если у поста
     * есть статистика (can_get_statistics); иначе TDLib вернёт ошибку.
     */
    suspend fun messagePublicForwards(
        chatId: Long,
        messageId: Long,
        offset: String = "",
        limit: Int = 20,
    ): PublicForwardPage = coroutineScope {
        val result = client.getMessagePublicForwards(
            chatId = chatId,
            messageId = messageId,
            offset = offset,
            limit = limit,
        ).getOrThrow()
        val items = result.forwards.filterNotNull().map { forward ->
            async {
                when (forward) {
                    is PublicForwardMessage -> forward.message.toPublicForwardPost()
                    is PublicForwardStory -> forward.story.toPublicForwardStory()
                }
            }
        }.awaitAll()
        preloadAvatars(items.mapNotNull { it.photoFileId })
        PublicForwardPage(total = result.totalCount, items = items, nextOffset = result.nextOffset)
    }

    private suspend fun Message.toPublicForwardPost(): PublicForwardItem.Post {
        val chat = runCatching { client.getChat(chatId = chatId).getOrThrow() }.getOrNull()
        val body = bodyOf(content, isOutgoing).trim()
        return PublicForwardItem.Post(
            chatId = chatId,
            messageId = id,
            chatTitle = chat?.title ?: tr("Канал"),
            photoFileId = chat?.photo?.small?.id,
            date = date,
            text = body.ifBlank { typeLabel(content) },
        )
    }

    private suspend fun Story.toPublicForwardStory(): PublicForwardItem.Story {
        val chat = runCatching { client.getChat(chatId = posterChatId).getOrThrow() }.getOrNull()
        return PublicForwardItem.Story(
            chatId = posterChatId,
            storyId = id,
            chatTitle = chat?.title ?: tr("Канал"),
            photoFileId = chat?.photo?.small?.id,
            date = date,
        )
    }

    private fun replyKeyboardOf(m: Message): ReplyKeyboardItem? = replyKeyboardOf(m.replyMarkup)

    private fun replyKeyboardOf(replyMarkup: ReplyMarkup?): ReplyKeyboardItem? {
        val markup = replyMarkup as? ReplyMarkupShowKeyboard ?: return null
        val rows = markup.rows.orEmpty().filterNotNull().map { row ->
            row.orEmpty().filterNotNull().map { b ->
                when (val t = b.type) {
                    is KeyboardButtonTypeText -> ReplyKey(b.text, sendable = true, kind = ReplyKeyKind.TEXT)
                    is KeyboardButtonTypeWebApp -> ReplyKey(b.text, sendable = false, webAppUrl = t.url, kind = ReplyKeyKind.WEBAPP)
                    is KeyboardButtonTypeRequestPhoneNumber -> ReplyKey(b.text, sendable = false, kind = ReplyKeyKind.CONTACT)
                    is KeyboardButtonTypeRequestLocation -> ReplyKey(b.text, sendable = false, kind = ReplyKeyKind.LOCATION)
                    is KeyboardButtonTypeRequestPoll -> ReplyKey(
                        text = b.text,
                        sendable = false,
                        kind = ReplyKeyKind.POLL,
                        forceQuizPoll = t.forceQuiz,
                        forceRegularPoll = t.forceRegular,
                    )
                    else -> ReplyKey(b.text, sendable = false, kind = ReplyKeyKind.UNSUPPORTED)
                }
            }
        }.filter { it.isNotEmpty() }
        return if (rows.isEmpty()) null else ReplyKeyboardItem(
            rows = rows,
            oneTime = markup.oneTime,
            isPersistent = markup.isPersistent,
            placeholder = markup.inputFieldPlaceholder,
        )
    }

    private fun buttonsOf(m: Message): List<List<InlineButton>> = buttonsOf(m.replyMarkup)

    private fun buttonsOf(replyMarkup: ReplyMarkup?): List<List<InlineButton>> {
        val markup = replyMarkup as? ReplyMarkupInlineKeyboard ?: return emptyList()
        return markup.rows.orEmpty().filterNotNull().map { row ->
            row.orEmpty().filterNotNull().map { b ->
                when (val t = b.type) {
                    is InlineKeyboardButtonTypeUrl -> InlineButton(b.text, InlineButtonKind.URL, url = t.url)
                    is InlineKeyboardButtonTypeLoginUrl -> InlineButton(b.text, InlineButtonKind.URL, url = t.url)
                    is InlineKeyboardButtonTypeCallback -> InlineButton(b.text, InlineButtonKind.CALLBACK, data = t.data)
                    is InlineKeyboardButtonTypeCopyText -> InlineButton(b.text, InlineButtonKind.COPY, copyText = t.text)
                    is dev.g000sha256.tdl.dto.InlineKeyboardButtonTypeWebApp -> InlineButton(b.text, InlineButtonKind.WEBAPP, url = t.url)
                    is InlineKeyboardButtonTypeSwitchInline -> InlineButton(
                        text = b.text,
                        kind = InlineButtonKind.SWITCH_INLINE,
                        query = t.query,
                        switchCurrentChat = t.targetChat is TargetChatCurrent,
                    )
                    is InlineKeyboardButtonTypeUser -> InlineButton(b.text, InlineButtonKind.USER, userId = t.userId)
                    else -> InlineButton(b.text, InlineButtonKind.OTHER)
                }
            }
        }.filter { it.isNotEmpty() }
    }

    /** Отправляет свой номер телефона боту по кнопке «Поделиться номером». */
    suspend fun sendOwnContact(chatId: Long) = withContext(Dispatchers.IO) {
        val me = client.getMe().getOrThrow()
        client.sendMessage(
            chatId = chatId,
            topicId = topicParam(chatId),
            replyTo = threadReply(chatId),
            options = null,
            replyMarkup = null,
            inputMessageContent = InputMessageContact(
                contact = Contact(
                    phoneNumber = me.phoneNumber,
                    firstName = me.firstName,
                    lastName = me.lastName,
                    vcard = "",
                    userId = me.id,
                ),
            ),
        ).getOrThrow()
        Unit
    }

    /** Основной @username бота/собеседника (без «@»), если есть. */
    suspend fun chatUsername(userId: Long): String? = runCatching {
        client.getUser(userId = userId).getOrThrow().usernames?.activeUsernames?.firstOrNull()
    }.getOrNull()

    /** Запрашивает актуальный replyMarkupMessage у TDLib для чата с ботом (если он был старше последних 50 сообщений). */
    suspend fun activeChatReplyKeyboard(chatId: Long): ChatReplyKeyboardEvent? = runCatching {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val msgId = chat.replyMarkupMessageId
        if (msgId == 0L) return@runCatching null
        val msg = client.getMessage(chatId = chatId, messageId = msgId).getOrThrow()
        val kb = replyKeyboardOf(msg.replyMarkup)
        ChatReplyKeyboardEvent(chatId, msg.id, kb, removed = kb == null)
    }.getOrNull()

    // ------------------------------------------------------------------ Мини-приложения (Telegram Web Apps)

    private fun miniAppParams(theme: dev.g000sha256.tdl.dto.ThemeParameters?) =
        dev.g000sha256.tdl.dto.WebAppOpenParameters(
            theme = theme,
            applicationName = "MaterialGram",
            mode = dev.g000sha256.tdl.dto.WebAppOpenModeFullSize(),
        )

    /** Открывает мини-приложение по готовому адресу (inline-кнопка, кнопка меню, кнопка клавиатуры). */
    suspend fun openMiniApp(
        chatId: Long,
        botUserId: Long,
        url: String,
        theme: dev.g000sha256.tdl.dto.ThemeParameters?,
    ): Result<MiniAppLaunch> = withContext(Dispatchers.IO) {
        runCatching {
            val info = client.openWebApp(
                chatId = chatId,
                botUserId = botUserId,
                url = url,
                topicId = null,
                replyTo = null,
                parameters = miniAppParams(theme),
            ).getOrThrow()
            MiniAppLaunch(info.launchId, info.url.url)
        }
    }

    /** Мини-приложение по ссылке t.me/бот/приложение ([shortName] != null) или главное приложение бота. */
    suspend fun miniAppFromLink(
        chatId: Long,
        botUserId: Long,
        shortName: String?,
        startParameter: String,
        theme: dev.g000sha256.tdl.dto.ThemeParameters?,
    ): Result<MiniAppLaunch> = withContext(Dispatchers.IO) {
        runCatching {
            val params = miniAppParams(theme)
            if (shortName.isNullOrEmpty()) {
                val main = client.getMainWebApp(
                    chatId = chatId,
                    botUserId = botUserId,
                    startParameter = startParameter,
                    parameters = params,
                ).getOrThrow()
                MiniAppLaunch(0L, main.url.url)
            } else {
                val link = client.getWebAppLinkUrl(
                    chatId = chatId,
                    botUserId = botUserId,
                    webAppShortName = shortName,
                    startParameter = startParameter,
                    allowWriteAccess = false,
                    parameters = params,
                ).getOrThrow()
                MiniAppLaunch(0L, link.url)
            }
        }
    }

    fun closeMiniApp(launchId: Long) {
        if (launchId == 0L) return
        scope.launch { runCatching { client.closeWebApp(webAppLaunchId = launchId) } }
    }

    /** Данные из мини-приложения, открытого кнопкой клавиатуры (Telegram.WebApp.sendData). */
    suspend fun sendMiniAppData(botUserId: Long, buttonText: String, data: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { client.sendWebAppData(botUserId = botUserId, buttonText = buttonText, data = data).getOrThrow() }
                .map { }
        }

    /** Разрешить боту писать пользователю (запрос requestWriteAccess из мини-приложения). */
    suspend fun allowMiniAppWrite(botUserId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { client.allowBotToSendMessages(botUserId = botUserId).getOrThrow() }.map { }
    }

    /** Свой метод бота (web_app_invoke_custom_method): параметры и ответ — JSON-строки. */
    suspend fun miniAppCustomMethod(botUserId: Long, method: String, parameters: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                client.sendWebAppCustomRequest(botUserId = botUserId, method = method, parameters = parameters)
                    .getOrThrow().result
            }
        }

    /** Кнопка меню бота в личном чате с ботом; null — чат не с ботом или у бота нет мини-приложения. */
    suspend fun botMenuButton(chatId: Long): BotMenu? = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypePrivate ?: return@runCatching null
        val user = client.getUser(userId = type.userId).getOrThrow()
        if (user.type !is UserTypeBot) return@runCatching null
        val button = client.getUserFullInfo(userId = type.userId).getOrThrow().botInfo?.menuButton
            ?: return@runCatching null
        if (button.url.isBlank()) null
        else BotMenu(type.userId, user.firstName, button.text.ifBlank { tr("Открыть") }, button.url)
    }.getOrNull()

    /** Нажатие callback-кнопки: возвращает ответ бота (текст, алерт или ссылку). */
    suspend fun pressInlineButton(chatId: Long, messageId: Long, data: ByteArray): Result<ButtonAnswer> =
        withContext(Dispatchers.IO) {
            runCatching {
                val a = client.getCallbackQueryAnswer(
                    chatId = chatId,
                    messageId = messageId,
                    payload = CallbackQueryPayloadData(data = data),
                ).getOrThrow()
                ButtonAnswer(text = a.text, showAlert = a.showAlert, url = a.url)
            }
        }

    /** Форматированный текст сообщения или подпись к медиа; null — у содержимого такого нет. */
    private fun formattedOf(c: MessageContent): FormattedText? = when (c) {
        is MessageText -> c.text
        is MessagePhoto -> c.caption
        is MessageVideo -> c.caption
        is MessageAnimation -> c.caption
        is MessageDocument -> c.caption
        is MessageVoiceNote -> c.caption
        is MessageAudio -> c.caption
        is MessagePaidMedia -> c.caption
        is MessageGift -> c.text
        else -> null
    }

    /** Премиум-эмодзи из форматированного текста или подписи; обычный текст без сущностей даёт пустой список. */
    private fun emojisOf(c: MessageContent): List<CustomEmojiSpan> =
        emojisOfFormatted(formattedOf(c))

    /** Ссылки, спрятанные за текстом (TextUrl): без них «слово со ссылкой» было бы просто словом. */
    private fun linksOf(c: MessageContent): List<LinkSpan> =
        linksOfFormatted(formattedOf(c))

    /** Сущности форматирования текста (жирный, курсив, подчёркнутый, код, спойлер, цитата). */
    private fun stylesOf(c: MessageContent): List<StyleSpan> =
        stylesOfFormatted(formattedOf(c))

    private val customEmojiCache = ConcurrentHashMap<Long, StickerItem>()
    private val customEmojiInFlight = ConcurrentHashMap<Long, CompletableDeferred<StickerItem?>>()

    /** Пакетная предзагрузка премиум-эмодзи и их файлов, чтобы не делать по одному RPC на каждый символ. */
    suspend fun preloadCustomEmojis(ids: Collection<Long>) {
        val missing = ids.filter { it != 0L && !customEmojiCache.containsKey(it) }.distinct()
        if (missing.isEmpty()) return
        withContext(Dispatchers.IO) {
            missing.chunked(80).forEach { chunk ->
                runCatching {
                    val fetched = client.getCustomEmojiStickers(customEmojiIds = chunk.toLongArray()).getOrThrow()
                        .stickers.orEmpty().filterNotNull()
                    fetched.forEach { st ->
                        val item = mapSticker(st)
                        val key = item.customEmojiId.takeIf { it != 0L }
                        if (key != null) {
                            if (customEmojiCache.size > 2048) customEmojiCache.clear()
                            customEmojiCache[key] = item
                            customEmojiInFlight.remove(key)?.complete(item)
                        }
                        if (item.thumbFileId != null) download(item.thumbFileId, priority = 16)
                        download(item.fileId, priority = 12)
                    }
                    chunk.forEach { id ->
                        if (!customEmojiCache.containsKey(id)) {
                            customEmojiInFlight.remove(id)?.complete(null)
                        }
                    }
                }.onFailure {
                    chunk.forEach { id -> customEmojiInFlight.remove(id)?.complete(null) }
                }
            }
        }
    }

    /** Фоновая предзагрузка ассетов пачки сообщений (эмодзи, превью фото/видео, стикеры). */
    suspend fun preloadHistoryAssets(items: List<MessageItem>) {
        if (items.isEmpty()) return
        preloadCustomEmojisForMessages(items)
        for (m in items.take(24)) {
            val media = m.media ?: continue
            if (media.previewFileId != null) download(media.previewFileId, priority = 12)
            if (media.kind == MediaKind.STICKER || media.kind == MediaKind.ANIMATION) {
                download(media.fileId, priority = 10)
            } else if (media.kind == MediaKind.PHOTO && media.size in 1..MAX_AUTO_ATTACHMENT) {
                download(media.fileId, priority = 8)
            }
        }
    }

    private suspend fun preloadCustomEmojisForMessages(items: List<MessageItem>) {
        val ids = HashSet<Long>()
        for (m in items) {
            m.emojis.forEach { if (it.id != 0L) ids.add(it.id) }
            m.reactions.forEach { if (it.customEmojiId != 0L) ids.add(it.customEmojiId) }
        }
        if (ids.isNotEmpty()) preloadCustomEmojis(ids)
    }

    /** Стикер премиум-эмодзи по id (с кэшем и дедупликацией параллельных запросов); null, если TDLib не нашёл. */
    suspend fun customEmoji(id: Long): StickerItem? {
        if (id == 0L) return null
        customEmojiCache[id]?.let { return it }
        val created = CompletableDeferred<StickerItem?>()
        val existing = customEmojiInFlight.putIfAbsent(id, created)
        if (existing != null) return existing.await()
        return withContext(Dispatchers.IO) {
            try {
                val sticker = runCatching {
                    client.getCustomEmojiStickers(customEmojiIds = longArrayOf(id)).getOrThrow()
                        .stickers.orEmpty().filterNotNull().firstOrNull()
                }.getOrNull()
                val mapped = sticker?.let { mapSticker(it) }?.also {
                    customEmojiCache[id] = it
                    if (it.thumbFileId != null) download(it.thumbFileId, priority = 16)
                    download(it.fileId, priority = 12)
                }
                created.complete(mapped)
                mapped
            } catch (e: Throwable) {
                created.complete(null)
                null
            } finally {
                customEmojiInFlight.remove(id, created)
            }
        }
    }

    private companion object {
        /** Сколько неизвестных чатов держим в буфере обновлений и сколько обновлений на чат. */
        const val MAX_PENDING_CHAT_UPDATES = 256
        const val MAX_PENDING_UPDATES_PER_CHAT = 8
        const val CLOUD_DRAFT_DELAY_MS = 800L

        /** После стольких ошибок обработчиков перечитываем состояние с сервера. */
        const val COLLECTOR_ERRORS_BEFORE_RESYNC = 5

        /** Не чаще одного полного ресинка в минуту, чтобы сбойный обработчик не устроил шторм запросов. */
        const val RESYNC_COOLDOWN_MS = 60_000L

        /** Сколько чатов запрашивать при догрузке списков во время ресинка. */
        const val RESYNC_CHAT_LIMIT = 200

        /** Автозагрузка и автосохранение вложений пропускают файлы крупнее 50 МБ, чтобы не съедать трафик. */
        const val MAX_AUTO_ATTACHMENT = 50L shl 20
        const val AUTO_DOWNLOAD_MAX_BYTES = 50L shl 20
        const val MAX_PENDING_SAVES = 2000
        private const val STORAGE_TTL_MS = 20_000L

        /** TDLib считает мьют на 366 дней и больше бессрочным. */
        const val MUTE_FOREVER = 400 * 24 * 3600
        /** Лимит длины имени/фамилии в Telegram. */
        const val NAME_LIMIT = 64
    }

    /** Разбирает медиа-контент и заодно запоминает состояния его файлов. */
    private fun dev.g000sha256.tdl.dto.Audio.toMediaItem(): MediaItem {
        track(audio)
        track(albumCoverThumbnail?.file)
        return MediaItem(
            kind = MediaKind.AUDIO,
            fileId = audio.id,
            previewFileId = albumCoverThumbnail?.file?.id,
            width = 0,
            height = 0,
            name = title.ifBlank { fileName },
            mimeType = mimeType,
            size = sizeOf(audio),
            miniThumb = albumCoverMinithumbnail?.data,
            duration = duration,
            artist = performer,
        )
    }

    /** Треки, добавленные в профиль пользователя (вкладка «Музыка»); для групп, каналов и при ошибке — пусто. */
    suspend fun profileAudios(chatId: Long): List<MediaItem> = runCatching {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        val userId = (type as? ChatTypePrivate)?.userId ?: return@runCatching emptyList()
        client.getUserProfileAudios(userId = userId, offset = 0, limit = 100).getOrThrow()
            .audios.orEmpty().filterNotNull().map { it.toMediaItem() }
    }.getOrDefault(emptyList())

    /**
     * Музыка Telegram для встроенного плеера: треки из профиля и аудио из «Избранного».
     * `null` — прочитать не удалось (например, нет сети): вызывающий сохраняет уже загруженный список.
     * Пустой список — музыки действительно нет.
     */
    suspend fun telegramMusic(): List<MediaItem>? = runCatching {
        val meId = _ownUserId.value.takeIf { it != 0L }
            ?: client.getMe().getOrThrow().id.also { _ownUserId.value = it }
        // У «Избранного» id чата совпадает с id пользователя.
        val profile = profileAudios(meId)
        val saved = ArrayList<MediaItem>()
        var fromId = 0L
        // Не больше трёх страниц; return@repeat лишь пропускает итерацию, поэтому выходим явным флагом.
        var hasMore = true
        repeat(3) {
            if (!hasMore) return@repeat
            val found = client.searchChatMessages(
                chatId = meId,
                topicId = null,
                query = "",
                senderId = null,
                fromMessageId = fromId,
                offset = 0,
                limit = 100,
                filter = SearchMessagesFilterAudio(),
            ).getOrThrow()
            val page = found.messages.orEmpty().filterNotNull()
            page.mapNotNullTo(saved) { m -> (m.content as? MessageAudio)?.audio?.toMediaItem() }
            if (page.isEmpty() || found.nextFromMessageId == 0L || found.nextFromMessageId == fromId) {
                hasMore = false
            } else {
                fromId = found.nextFromMessageId
            }
        }
        (profile + saved).distinctBy { it.fileId }
    }.getOrNull()

    /** Добавляет один аудиофайл в профиль текущего пользователя. */
    suspend fun addAudioToProfile(media: MediaItem) = withContext(Dispatchers.IO) {
        require(media.kind == MediaKind.AUDIO) { tr("Можно добавить только аудиофайл") }
        client.addProfileAudio(
            audio = InputFileId(id = media.fileId),
            duration = media.duration,
            title = media.name.take(64),
            performer = media.artist.take(64),
        ).getOrThrow()
        Unit
    }

    /** Удаляет трек из профиля текущего пользователя. */
    suspend fun removeAudioFromProfile(fileId: Int) = withContext(Dispatchers.IO) {
        client.removeProfileAudio(fileId = fileId).getOrThrow()
        Unit
    }

    /**
     * Импортирует музыку в профиль пользователя из ссылки на канал, группу или конкретный пост.
     * Поддерживает форматы `https://t.me/channel`, `t.me/channel/123`, `t.me/+invite` и `@username`.
     */
    suspend fun importProfileMusicFromLink(rawLink: String): ImportMusicResult = withContext(Dispatchers.IO) {
        val cleaned = rawLink.trim()
        require(cleaned.isNotEmpty()) { tr("Вставьте ссылку на канал, чат или пост") }
        val normalized = when {
            cleaned.startsWith("@") -> "https://t.me/${cleaned.removePrefix("@")}"
            cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.contains('.') || cleaned.contains('/') -> "https://$cleaned"
            else -> "https://t.me/$cleaned"
        }

        val linkType = client.getInternalLinkType(link = normalized).getOrThrow()
        var targetChatId = 0L
        var linkedMessage: Message? = null

        when (linkType) {
            is InternalLinkTypePublicChat -> {
                targetChatId = client.searchPublicChat(username = linkType.chatUsername).getOrThrow().id
            }
            is InternalLinkTypeBotStart -> {
                targetChatId = client.searchPublicChat(username = linkType.botUsername).getOrThrow().id
            }
            is InternalLinkTypeChatInvite -> {
                val info = client.checkChatInviteLink(inviteLink = normalized).getOrThrow()
                if (info.chatId == 0L) error(tr("Сначала вступите в этот чат или канал, затем импортируйте музыку"))
                targetChatId = info.chatId
            }
            is InternalLinkTypeMessage -> {
                val info = client.getMessageLinkInfo(url = normalized).getOrThrow()
                targetChatId = info.chatId
                linkedMessage = info.message
            }
            else -> error(tr("Ссылка не ведёт в чат, канал или пост"))
        }

        if (targetChatId == 0L) error(tr("Не удалось найти чат или канал по этой ссылке"))
        val sourceChat = client.getChat(chatId = targetChatId).getOrThrow()
        val sourceTitle = sourceChat.displayTitle()

        // Уже добавленные треки — чтобы не дублировать их в профиле.
        val meId = client.getMe().getOrThrow().id
        val existingAudios = runCatching {
            client.getUserProfileAudios(userId = meId, offset = 0, limit = 100).getOrThrow()
                .audios.orEmpty().filterNotNull()
        }.getOrDefault(emptyList())
        val existingUniqueIds = existingAudios.map { it.audio.remote.uniqueId }.toHashSet()
        val existingFileIds = existingAudios.map { it.audio.id }.toHashSet()

        val audiosToAdd = run {
            val msgAudio = (linkedMessage?.content as? MessageAudio)?.audio
            if (msgAudio != null) {
                return@run listOf(msgAudio)
            }
            val found = runCatching {
                client.searchChatMessages(
                    chatId = targetChatId,
                    query = "",
                    fromMessageId = 0L,
                    offset = 0,
                    limit = 30,
                    filter = SearchMessagesFilterAudio(),
                ).getOrThrow().messages.orEmpty().filterNotNull()
            }.getOrDefault(emptyList())
            val directAudios = found.mapNotNull { (it.content as? MessageAudio)?.audio }
            if (directAudios.isNotEmpty()) return@run directAudios

            // Резервный проход по последним сообщениям (на случай если индекс поиска чата ещё пуст).
            client.getChatHistory(
                chatId = targetChatId,
                fromMessageId = 0L,
                offset = 0,
                limit = 50,
                onlyLocal = false,
            ).getOrThrow().messages.orEmpty().filterNotNull()
                .mapNotNull { (it.content as? MessageAudio)?.audio }
        }

        if (audiosToAdd.isEmpty()) error(tr("В этом чате или канале не найдено аудиозаписей"))

        var added = 0
        // Идём с конца найденного списка, чтобы порядок треков в профиле совпал с каналом.
        for (audio in audiosToAdd.take(25).asReversed()) {
            val uid = audio.audio.remote.uniqueId
            if (audio.audio.id in existingFileIds || (uid.isNotEmpty() && uid in existingUniqueIds)) continue
            client.addProfileAudio(
                audio = InputFileId(id = audio.audio.id),
                duration = audio.duration,
                title = audio.title.take(64),
                performer = audio.performer.take(64),
            ).getOrThrow()
            existingFileIds.add(audio.audio.id)
            if (uid.isNotEmpty()) existingUniqueIds.add(uid)
            added++
        }
        ImportMusicResult(added = added, sourceTitle = sourceTitle)
    }

    internal fun mapTdSticker(s: TdSticker): StickerItem = mapSticker(s)

    internal suspend fun giftOwnerForChat(chatId: Long): MessageSender = ownerSenderFor(chatId)

    internal suspend fun giftSenderLabel(sender: MessageSender?): String? = senderLabel(sender)

    /** Определяет отправителя-владельца подарков для пользователя или канала. */
    private suspend fun ownerSenderFor(chatId: Long): MessageSender {
        val type = client.getChat(chatId = chatId).getOrThrow().type
        return when (type) {
            is ChatTypePrivate -> MessageSenderUser(userId = type.userId)
            is ChatTypeSecret -> MessageSenderUser(userId = type.userId)
            else -> MessageSenderChat(chatId = chatId)
        }
    }

    private suspend fun senderLabel(sender: MessageSender?): String? = when (sender) {
        is MessageSenderUser -> runCatching {
            val u = client.getUser(userId = sender.userId).getOrThrow()
            "${u.firstName} ${u.lastName}".trim()
                .ifEmpty { u.usernames?.activeUsernames?.firstOrNull()?.let { "@$it" }.orEmpty() }
                .ifEmpty { null }
        }.getOrNull()
        is MessageSenderChat -> runCatching {
            client.getChat(chatId = sender.chatId).getOrThrow().displayTitle()
        }.getOrNull()
        else -> null
    }

    private fun ScopeAutosaveSettings.toUi() = ScopeAutosaveUi(autosavePhotos, autosaveVideos, maxVideoFileSize)

    private fun dev.g000sha256.tdl.dto.AutosaveSettings.toUi() = AutosaveUi(
        privateChats = privateChatSettings.toUi(),
        groupChats = groupSettings.toUi(),
        channelChats = channelSettings.toUi(),
        exceptionChatIds = exceptions.orEmpty().filterNotNull().map { it.chatId },
    )

    /** Настройки автосохранения медиа в галерею (области + исключения по чатам). */
    suspend fun autosaveSettings(): AutosaveUi = withContext(Dispatchers.IO) {
        client.getAutosaveSettings().getOrThrow().toUi()
    }

    suspend fun setAutosaveSettings(
        scope: AutosaveScope,
        photos: Boolean,
        videos: Boolean,
        maxVideoFileSize: Long,
    ): AutosaveUi = withContext(Dispatchers.IO) {
        val tdScope = when (scope) {
            AutosaveScope.Private -> AutosaveSettingsScopePrivateChats()
            AutosaveScope.Group -> AutosaveSettingsScopeGroupChats()
            AutosaveScope.Channel -> AutosaveSettingsScopeChannelChats()
        }
        client.setAutosaveSettings(
            scope = tdScope,
            settings = ScopeAutosaveSettings(
                autosavePhotos = photos,
                autosaveVideos = videos,
                maxVideoFileSize = maxVideoFileSize,
            ),
        ).getOrThrow()
        client.getAutosaveSettings().getOrThrow().toUi()
    }

    /** Автосохранение для конкретного чата (исключение поверх облачных настроек). */
    suspend fun setChatAutosaveSettings(
        chatId: Long,
        photos: Boolean,
        videos: Boolean,
        maxVideoFileSize: Long,
    ): AutosaveUi = withContext(Dispatchers.IO) {
        client.setAutosaveSettings(
            scope = AutosaveSettingsScopeChat(chatId = chatId),
            settings = ScopeAutosaveSettings(
                autosavePhotos = photos,
                autosaveVideos = videos,
                maxVideoFileSize = maxVideoFileSize,
            ),
        ).getOrThrow()
        client.getAutosaveSettings().getOrThrow().toUi()
    }

    /** Настройки автосохранения для конкретного чата с учётом исключения и облачной области. */
    suspend fun chatAutosaveSettings(chatId: Long): ScopeAutosaveUi = withContext(Dispatchers.IO) {
        val all = client.getAutosaveSettings().getOrThrow()
        all.exceptions.orEmpty().filterNotNull().firstOrNull { it.chatId == chatId }?.settings?.toUi()
            ?: run {
                val chat = client.getChat(chatId = chatId).getOrThrow()
                val type = chat.type
                when (type) {
                    is ChatTypePrivate, is ChatTypeSecret -> all.privateChatSettings
                    is ChatTypeSupergroup -> if (type.isChannel) all.channelSettings else all.groupSettings
                    else -> all.groupSettings
                }.toUi()
            }
    }

    suspend fun clearAutosaveSettingsExceptions() = withContext(Dispatchers.IO) {
        client.clearAutosaveSettingsExceptions().getOrThrow()
        Unit
    }

    private fun calendarTopic(chatId: Long): MessageTopic? {
        val saved = savedTopicOf(chatId)
        if (saved != 0L) return MessageTopicSavedMessages(savedMessagesTopicId = saved)
        return topicParam(chatId)
    }

    /** Календарь сообщений за месяц, которому принадлежит [fromMessageId] (0 — текущий месяц). */
    suspend fun messageCalendar(chatId: Long, fromMessageId: Long): MessageCalendarUi =
        withContext(Dispatchers.IO) {
            val res = client.getChatMessageCalendar(
                chatId = chatId,
                topicId = calendarTopic(chatId),
                filter = SearchMessagesFilterEmpty(),
                fromMessageId = fromMessageId,
            ).getOrThrow()
            MessageCalendarUi(
                totalCount = res.totalCount,
                days = res.days.orEmpty().filterNotNull().mapNotNull { day ->
                    val message = day.message ?: return@mapNotNull null
                    MessageCalendarDayUi(
                        dateSec = message.date,
                        messageId = message.id,
                        count = day.totalCount,
                    )
                },
            )
        }

    /** Id ближайшего к дате [dateSec] сообщения чата или null, если сообщений нет. */
    suspend fun messageIdByDate(chatId: Long, dateSec: Int): Long? = withContext(Dispatchers.IO) {
        runCatching {
            client.getChatMessageByDate(chatId = chatId, date = dateSec).getOrThrow().id
        }.getOrNull()
    }

    /** Подарки, доступные в каталоге Telegram для отправки. */
    suspend fun availableGifts(): List<GiftCatalogItem> = withContext(Dispatchers.IO) {
        client.getAvailableGifts().getOrThrow()
            .gifts.orEmpty()
            .filterNotNull()
            .mapNotNull { item ->
                runCatching {
                    val g = item.gift
                    val limits = g.overallLimits
                    GiftCatalogItem(
                        id = g.id,
                        sticker = mapSticker(g.sticker),
                        starCount = g.starCount,
                        isPremium = g.isPremium,
                        isLimited = limits != null,
                        remainingCount = limits?.remainingCount,
                        upgradeStarCount = g.upgradeStarCount,
                        title = app.materialgram.core.i18n.safeForDisplay(item.title),
                    )
                }.getOrNull()
            }
    }

    /** Полученные подарки пользователя или канала. */
    suspend fun receivedGifts(chatId: Long): List<ReceivedGiftItem> = withContext(Dispatchers.IO) {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        if (chat.type is ChatTypeBasicGroup) return@withContext emptyList()
        if (chat.type is ChatTypeSupergroup && !(chat.type as ChatTypeSupergroup).isChannel) return@withContext emptyList()
        val owner = ownerSenderFor(chatId)
        val raw = client.getReceivedGifts(
            businessConnectionId = "",
            ownerId = owner,
            collectionId = 0,
            excludeUnsaved = false,
            excludeSaved = false,
            excludeUnlimited = false,
            excludeUpgradable = false,
            excludeNonUpgradable = false,
            excludeUpgraded = false,
            excludeWithoutColors = false,
            excludeHosted = false,
            sortByPrice = false,
            offset = "",
            limit = 60,
        ).getOrThrow().gifts.orEmpty().filterNotNull()
        raw.mapNotNull { entry ->
            runCatching {
                when (val g = entry.gift) {
                    is SentGiftRegular -> ReceivedGiftItem(
                        receivedGiftId = entry.receivedGiftId,
                        title = tr("Подарок"),
                        senderName = if (entry.isPrivate) null else senderLabel(entry.senderId),
                        text = app.materialgram.core.i18n.safeForDisplay(entry.text.text),
                        sticker = mapSticker(g.gift.sticker),
                        starCount = g.gift.starCount,
                        number = entry.uniqueGiftNumber,
                        isUpgraded = false,
                        isPrivate = entry.isPrivate,
                        date = entry.date,
                    )
                    is SentGiftUpgraded -> ReceivedGiftItem(
                        receivedGiftId = entry.receivedGiftId,
                        title = app.materialgram.core.i18n.safeForDisplay(g.gift.title),
                        senderName = if (entry.isPrivate) null else senderLabel(entry.senderId),
                        text = app.materialgram.core.i18n.safeForDisplay(entry.text.text),
                        sticker = mapSticker(g.gift.model.sticker),
                        starCount = 0L,
                        number = g.gift.number,
                        totalUpgraded = g.gift.totalUpgradedCount,
                        isUpgraded = true,
                        isPrivate = entry.isPrivate,
                        date = entry.date,
                    )
                }
            }.getOrNull()
        }
    }

    /** Отправляет подарок пользователю или каналу за Telegram Stars. */
    suspend fun sendGift(
        chatId: Long,
        giftId: Long,
        text: String = "",
        isPrivate: Boolean = false,
        payForUpgrade: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        val owner = ownerSenderFor(chatId)
        client.sendGift(
            giftId = giftId,
            ownerId = owner,
            text = FormattedText(text = text.trim(), entities = emptyArray()),
            isPrivate = isPrivate,
            payForUpgrade = payForUpgrade,
        ).getOrThrow()
        Unit
    }

    /** Черновики основного чата, лежащие в облаке Telegram: чат -> черновик. */
    private val cloudDrafts = ConcurrentHashMap<Long, ChatDraft>()
    private val draftSync = DraftSync(scope, CLOUD_DRAFT_DELAY_MS)

    private fun DraftMessage?.previewText(): String =
        ((this?.content as? DraftMessageContentText)?.text?.text).orEmpty().trim().replace('\n', ' ')

    private fun cloudDraftOf(chatId: Long, draft: DraftMessage?) {
        val text = draft?.content as? DraftMessageContentText
        if (draft == null || text == null || text.text.text.isEmpty()) {
            cloudDrafts.remove(chatId)
            return
        }
        cloudDrafts[chatId] = ChatDraft(
            text = text.text.text,
            emojis = text.text.entities.orEmpty().filterNotNull().mapNotNull { e ->
                (e.type as? TextEntityTypeCustomEmoji)?.let { DraftEmoji(e.offset, e.length, it.customEmojiId) }
            },
            replyToId = (draft.replyTo as? InputMessageReplyToMessage)?.messageId?.takeIf { it != 0L },
            updatedAt = draft.date * 1000L,
        )
    }

    /**
     * Локальный черновик или облачный, смотря какой новее. Облачный есть только у основного чата:
     * темы форумов, ветки и «Избранное» синхронизировать нечем.
     */
    fun loadDraft(key: String, cloudChatId: Long? = null): ChatDraft? {
        val local = drafts.load(key)
        val cloud = cloudChatId?.let { cloudDrafts[it] }
        return if (cloud != null && (local == null || cloud.updatedAt > local.updatedAt)) cloud else local
    }

    /** Сохраняет черновик на устройстве и, для основного чата, в облаке (с задержкой, без спама запросов). */
    fun saveDraft(key: String, draft: ChatDraft, cloudChatId: Long? = null) {
        drafts.save(key, draft)
        if (cloudChatId != null && draft.editMessageId == null) pushCloudDraft(cloudChatId, draft)
    }

    fun clearDraft(key: String, cloudChatId: Long? = null) {
        drafts.clear(key)
        if (cloudChatId == null) return
        draftSync.cancel(cloudChatId)
        if (cloudDrafts.containsKey(cloudChatId)) pushCloudDraft(cloudChatId, null)
    }

    private fun pushCloudDraft(chatId: Long, draft: ChatDraft?) {
        draftSync.cancel(chatId)
        val current = cloudDrafts[chatId]
        if (draft == null && current == null) return
        if (draft != null && current != null && current.text == draft.text &&
            current.emojis == draft.emojis && current.replyToId == draft.replyToId
        ) return
        draftSync.schedule(chatId) {
            val message = draft?.takeIf { it.text.isNotEmpty() }?.let {
                DraftMessage(
                    replyTo = it.replyToId?.let { id ->
                        InputMessageReplyToMessage(messageId = id, quote = null, checklistTaskId = 0, pollOptionId = "")
                    },
                    date = 0,
                    content = DraftMessageContentText(
                        text = FormattedText(
                            text = it.text,
                            entities = it.emojis.map { e -> TextEntity(e.offset, e.length, TextEntityTypeCustomEmoji(e.id)) }.toTypedArray(),
                        ),
                        linkPreviewOptions = null,
                    ),
                    effectId = 0L,
                    suggestedPostInfo = null,
                )
            }
            client.setChatDraftMessage(chatId, null, message).getOrThrow()
        }
    }

    /** Удаляет все черновики сообщений в Telegram и локальные копии. */
    suspend fun clearAllDrafts() = draftSync.clearAll {
        client.clearAllDraftMessages(excludeSecretChats = false).getOrThrow()
        drafts.clearAll()
        cloudDrafts.clear()
    }

    /** Удаляет пользователя из списка контактов (removeContacts). */
    suspend fun removeContact(userId: Long) {
        client.removeContacts(userIds = longArrayOf(userId)).getOrThrow()
    }

    /** Добавляет контакт по номеру телефона и открывает с ним чат, если он зарегистрирован. */
    suspend fun addContactByPhone(phone: String, firstName: String, lastName: String): Long {
        val cleanPhone = phone.trim()
        val res = client.importContacts(
            contacts = arrayOf(
                ImportedContact(
                    phoneNumber = cleanPhone,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    note = null,
                ),
            ),
        ).getOrThrow()
        val uid = res.userIds.firstOrNull { it != 0L }
            ?: runCatching { client.searchUserByPhoneNumber(phoneNumber = cleanPhone, onlyLocal = false).getOrThrow().id }.getOrNull()
            ?: throw IllegalStateException(tr("Пользователь с таким номером не найден в Telegram"))
        return openPrivateChat(uid)
    }

    suspend fun loadFolderConfig(folderId: Int): FolderConfig {
        val f = client.getChatFolder(chatFolderId = folderId).getOrThrow()
        return FolderConfig(
            id = folderId,
            title = f.name.text.text,
            includeContacts = f.includeContacts,
            includeNonContacts = f.includeNonContacts,
            includeGroups = f.includeGroups,
            includeChannels = f.includeChannels,
            includeBots = f.includeBots,
            excludeMuted = f.excludeMuted,
            excludeRead = f.excludeRead,
            excludeArchived = f.excludeArchived,
            pinnedChatIds = f.pinnedChatIds,
            includedChatIds = f.includedChatIds,
            excludedChatIds = f.excludedChatIds,
        )
    }

    suspend fun saveFolderConfig(config: FolderConfig) {
        val title = config.title.trim().take(12)
        require(title.isNotEmpty()) { tr("Введите название папки") }
        val tdFolder = ChatFolder(
            name = ChatFolderName(text = FormattedText(text = title, entities = emptyArray()), animateCustomEmoji = true),
            icon = null,
            colorId = -1,
            isShareable = false,
            pinnedChatIds = config.pinnedChatIds,
            includedChatIds = config.includedChatIds,
            excludedChatIds = config.excludedChatIds,
            excludeMuted = config.excludeMuted,
            excludeRead = config.excludeRead,
            excludeArchived = config.excludeArchived,
            includeContacts = config.includeContacts,
            includeNonContacts = config.includeNonContacts,
            includeBots = config.includeBots,
            includeGroups = config.includeGroups,
            includeChannels = config.includeChannels,
        )
        if (config.id > 0) client.editChatFolder(chatFolderId = config.id, folder = tdFolder).getOrThrow()
        else client.createChatFolder(folder = tdFolder).getOrThrow()
    }

    suspend fun deleteFolder(folderId: Int) {
        client.deleteChatFolder(chatFolderId = folderId, leaveChatIds = LongArray(0)).getOrThrow()
    }

    suspend fun startSecretChat(userId: Long): Long =
        client.createNewSecretChat(userId = userId).getOrThrow().id

    suspend fun setChatAutoDelete(chatId: Long, seconds: Int) {
        client.setChatMessageAutoDeleteTime(chatId = chatId, messageAutoDeleteTime = seconds).getOrThrow()
    }

    suspend fun setOwnEmojiStatus(customEmojiId: Long?) {
        val status = customEmojiId?.takeIf { it != 0L }?.let {
            EmojiStatus(type = EmojiStatusTypeCustomEmoji(customEmojiId = it), expirationDate = 0)
        }
        client.setEmojiStatus(emojiStatus = status).getOrThrow()
    }

    /** Пересылает сообщения в «Избранное» (личный чат с самим собой). */
    suspend fun forwardToSaved(fromChatId: Long, messageIds: List<Long>) {
        val me = client.getMe().getOrThrow().id
        val savedChatId = openPrivateChat(me)
        forwardMessages(toChatId = savedChatId, fromChatId = fromChatId, messageIds = messageIds)
    }

    /** Сообщает TDLib о тапе по анимированному эмодзи-сообщению (анимация и статистика). */
    suspend fun clickAnimatedEmojiMessage(chatId: Long, messageId: Long) = withContext(Dispatchers.IO) {
        client.clickAnimatedEmojiMessage(chatId = chatId, messageId = messageId).getOrThrow()
        Unit
    }

    /** Запрашивает расшифровку голосового; результат придёт обновлением содержимого сообщения. */
    suspend fun recognizeSpeech(chatId: Long, messageId: Long) = withContext(Dispatchers.IO) {
        client.recognizeSpeech(chatId = chatId, messageId = messageId).getOrThrow()
        Unit
    }

    /**
     * Покупка доступа к платному медиа за звёзды Telegram: получает счёт и сразу проводит платёж.
     * Вызывать только после явного подтверждения пользователем.
     */
    suspend fun buyPaidMedia(chatId: Long, messageId: Long) = withContext(Dispatchers.IO) {
        val invoice = InputInvoiceMessage(chatId = chatId, messageId = realId(messageId))
        val form = client.getPaymentForm(inputInvoice = invoice, theme = null).getOrThrow()
        val stars = (form.type as? PaymentFormTypeStars)?.starCount
            ?: throw IllegalStateException(tr("Этот платёж можно завершить только в официальном клиенте Telegram"))
        if (stars < 0) throw IllegalStateException(tr("Не удалось получить цену"))
        val result = client.sendPaymentForm(
            inputInvoice = invoice,
            paymentFormId = form.id,
            orderInfoId = "",
            shippingOptionId = "",
            credentials = null,
            tipAmount = 0,
        ).getOrThrow()
        if (!result.success) throw IllegalStateException(tr("Платёж не прошёл. Попробуйте ещё раз."))
        Unit
    }

    /** Свежее состояние одного сообщения: после покупки платного медиа контент меняется. */
    suspend fun freshMessage(chatId: Long, messageId: Long): MessageItem? = withContext(Dispatchers.IO) {
        runCatching { client.getMessage(chatId = chatId, messageId = realId(messageId)).getOrThrow().toItem() }.getOrNull()
    }

    /** Отправляет жалобу на сообщение в Telegram. */
    suspend fun reportMessage(chatId: Long, messageId: Long) {
        client.reportChat(
            chatId = chatId,
            optionId = byteArrayOf(),
            messageIds = longArrayOf(realId(messageId)),
            text = "Spam or inappropriate content",
        ).getOrThrow()
    }

    /** Блокирует или разблокирует пользователя. */
    suspend fun setUserBlocked(userId: Long, blocked: Boolean) {
        client.setMessageSenderBlockList(
            senderId = MessageSenderUser(userId = userId),
            blockList = if (blocked) BlockListMain() else null,
        ).getOrThrow()
        cachedBlockedIds = cachedBlockedIds?.let { cur -> if (blocked) cur + userId else cur - userId }
    }

    /** Все элементы платного медиа; у обычных сообщений список пуст. */
    private fun MessageContent.toPaidAlbum(): List<MediaItem> = when (this) {
        is MessagePaidMedia -> media.orEmpty().filterNotNull().mapNotNull { it.toMediaItem(starCount) }
        else -> emptyList()
    }

    private fun PaidMedia.toMediaItem(starCount: Long): MediaItem? = when (this) {
        // Уже открытое платное медиа показываем как обычное фото/видео.
        is PaidMediaPhoto -> {
            val sizes = photo.sizes.orEmpty().filterNotNull()
            val full = sizes.maxByOrNull { it.width.toLong() * it.height }
            val preview = sizes.firstOrNull { maxOf(it.width, it.height) >= 600 } ?: full
            if (full == null) null else {
                track(full.photo)
                track(preview?.photo)
                MediaItem(
                    kind = MediaKind.PHOTO,
                    fileId = full.photo.id,
                    previewFileId = preview?.photo?.id,
                    width = full.width,
                    height = full.height,
                    name = "",
                    mimeType = "image/jpeg",
                    size = sizeOf(full.photo),
                    miniThumb = photo.minithumbnail?.data,
                    paidStars = starCount,
                )
            }
        }
        is PaidMediaVideo -> {
            track(video.video)
            track(video.thumbnail?.file)
            MediaItem(
                kind = MediaKind.VIDEO,
                fileId = video.video.id,
                previewFileId = video.thumbnail?.file?.id,
                width = video.width,
                height = video.height,
                name = video.fileName,
                mimeType = video.mimeType,
                size = sizeOf(video.video),
                miniThumb = video.minithumbnail?.data,
                paidStars = starCount,
            )
        }
        // Ещё не куплено: от медиа есть только размеры и крошечная заглушка.
        is PaidMediaPreview -> MediaItem(
            kind = if (duration > 0) MediaKind.VIDEO else MediaKind.PHOTO,
            fileId = 0,
            previewFileId = null,
            width = width,
            height = height,
            name = "",
            mimeType = "",
            size = 0L,
            miniThumb = minithumbnail?.data,
            duration = duration,
            locked = true,
            paidStars = starCount,
        )
        else -> null
    }

    /** Стикер вложения: обычный MessageSticker и стикеры подарков в gift-сообщениях. */
    private fun TdSticker.toStickerMedia(): MediaItem {
        track(sticker)
        track(thumbnail?.file)
        return MediaItem(
            kind = MediaKind.STICKER,
            fileId = sticker.id,
            previewFileId = thumbnail?.file?.id ?: sticker.id,
            width = width,
            height = height,
            name = "sticker",
            mimeType = when (format::class.simpleName) {
                "StickerFormatTgs" -> "application/x-tgsticker"
                "StickerFormatWebm" -> "video/webm"
                else -> "image/webp"
            },
            size = sizeOf(sticker),
            miniThumb = null,
            stickerSetId = setId,
        )
    }

    private fun MessageContent.toMedia(sourceChatId: Long = 0L, sourceMessageId: Long = 0L): MediaItem? = when (this) {
        is MessagePhoto -> {
            val sizes = photo.sizes.orEmpty().filterNotNull()
            val full = sizes.maxByOrNull { it.width.toLong() * it.height }
            val preview = sizes.firstOrNull { maxOf(it.width, it.height) >= 600 } ?: full
            if (full == null) null else {
                track(full.photo)
                track(preview?.photo)
                MediaItem(
                    kind = MediaKind.PHOTO,
                    fileId = full.photo.id,
                    previewFileId = preview?.photo?.id,
                    width = full.width,
                    height = full.height,
                    name = "",
                    mimeType = "image/jpeg",
                    size = sizeOf(full.photo),
                    miniThumb = photo.minithumbnail?.data,
                )
            }
        }
        is MessageVideo -> {
            track(video.video)
            track(video.thumbnail?.file)
            MediaItem(
                kind = MediaKind.VIDEO,
                fileId = video.video.id,
                previewFileId = video.thumbnail?.file?.id,
                width = video.width,
                height = video.height,
                name = video.fileName,
                mimeType = video.mimeType,
                size = sizeOf(video.video),
                miniThumb = video.minithumbnail?.data,
            )
        }
        is MessageAnimation -> {
            track(animation.animation)
            track(animation.thumbnail?.file)
            MediaItem(
                kind = MediaKind.ANIMATION,
                fileId = animation.animation.id,
                previewFileId = animation.thumbnail?.file?.id,
                width = animation.width,
                height = animation.height,
                name = animation.fileName,
                mimeType = animation.mimeType,
                size = sizeOf(animation.animation),
                miniThumb = animation.minithumbnail?.data,
            )
        }
        is MessageSticker -> sticker.toStickerMedia()
        is MessageAnimatedEmoji -> animatedEmoji.sticker?.toStickerMedia()?.copy(
            animatedEmojiMessage = true,
            sourceChatId = sourceChatId,
            sourceMessageId = sourceMessageId,
        )
        // Подарочные сообщения без стикера выглядели как голый текст «🎁 Подарок»:
        // у каждого типа есть свой стикер, показываем его над подписью.
        is MessageGift -> gift.sticker.toStickerMedia()
        is MessageUpgradedGift -> gift.model.sticker.toStickerMedia()
        is MessageGiftedStars -> sticker?.toStickerMedia()
        is MessageGiftedPremium -> sticker?.toStickerMedia()
        is MessagePaidMedia -> toPaidAlbum().firstOrNull()
        is MessageDocument -> {
            track(document.document)
            MediaItem(
                kind = MediaKind.DOCUMENT,
                fileId = document.document.id,
                previewFileId = null,
                width = 0,
                height = 0,
                name = document.fileName,
                mimeType = document.mimeType,
                size = sizeOf(document.document),
                miniThumb = null,
            )
        }
        is MessageAudio -> audio.toMediaItem()
        is MessageVoiceNote -> {
            track(voiceNote.voice)
            MediaItem(
                kind = MediaKind.VOICE,
                fileId = voiceNote.voice.id,
                previewFileId = null,
                width = 0,
                height = 0,
                name = "",
                mimeType = voiceNote.mimeType,
                size = sizeOf(voiceNote.voice),
                miniThumb = null,
                duration = voiceNote.duration,
                waveform = voiceNote.waveform,
                sourceChatId = sourceChatId,
                sourceMessageId = sourceMessageId,
                speechText = when (val r = voiceNote.speechRecognitionResult) {
                    is SpeechRecognitionResultText -> r.text
                    is SpeechRecognitionResultPending -> r.partialText.takeIf { it.isNotBlank() }
                    else -> null
                },
                // В DTO 13.0.0 нет canRecognizeSpeech: распознавание доступно, пока результата нет
                // или последняя попытка завершилась ошибкой.
                canRecognizeSpeech = voiceNote.speechRecognitionResult == null ||
                    voiceNote.speechRecognitionResult is SpeechRecognitionResultError,
                speechPending = voiceNote.speechRecognitionResult is SpeechRecognitionResultPending,
                speechFailed = voiceNote.speechRecognitionResult is SpeechRecognitionResultError,
            )
        }
        is MessageVideoNote -> {
            track(videoNote.video)
            track(videoNote.thumbnail?.file)
            MediaItem(
                kind = MediaKind.VIDEO_NOTE,
                fileId = videoNote.video.id,
                previewFileId = videoNote.thumbnail?.file?.id,
                width = videoNote.length,
                height = videoNote.length,
                name = "",
                mimeType = "video/mp4",
                size = sizeOf(videoNote.video),
                miniThumb = videoNote.minithumbnail?.data,
                duration = videoNote.duration,
            )
        }
        else -> null
    }

    // ---------- Акцентные цвета, эффекты сообщений, платные реакции, розыгрыши и статистика ----------

    /** Список поставивших реакцию [emoji] на сообщение (getMessageAddedReactions). */
    suspend fun addedReactions(
        chatId: Long,
        messageId: Long,
        emoji: String,
        offset: String = "",
        limit: Int = 50,
    ): ReactionPeoplePage = coroutineScope {
        val type: ReactionType = when {
            emoji.startsWith("ce:") -> ReactionTypeCustomEmoji(emoji.removePrefix("ce:").toLongOrNull() ?: 0L)
            emoji == "paid" -> ReactionTypePaid()
            else -> ReactionTypeEmoji(emoji)
        }
        val res = client.getMessageAddedReactions(
            chatId = chatId,
            messageId = messageId,
            reactionType = type,
            offset = offset,
            limit = limit,
        ).getOrThrow()
        val items = res.reactions.orEmpty().filterNotNull().map { r ->
            val key = senderKey(r.senderId)
            val info = runCatching { sender(key) }.getOrNull()
            ReactionPerson(
                name = info?.name ?: tr("Пользователь"),
                avatarFileId = info?.avatarFileId,
                isOutgoing = r.isOutgoing,
                date = r.date,
            )
        }
        ReactionPeoplePage(res.totalCount, items, res.nextOffset)
    }

    /** Настройки архива чатов. */
    suspend fun archiveSettings(): ArchiveChatListSettings = client.getArchiveChatListSettings().getOrThrow()

    suspend fun setArchiveSettings(settings: ArchiveChatListSettings) {
        client.setArchiveChatListSettings(settings).getOrThrow()
    }

    /** Добавляет пользователя в контакты (без обмена номером телефона). */
    suspend fun addContact(userId: Long) {
        val user = client.getUser(userId = userId).getOrThrow()
        client.addContact(
            userId = userId,
            contact = ImportedContact(
                phoneNumber = "",
                firstName = user.firstName,
                lastName = user.lastName,
                note = FormattedText(text = "", entities = emptyArray()),
            ),
            sharePhoneNumber = false,
        ).getOrThrow()
    }

    /** Меняет акцентный цвет профиля; [colorId] = -1 — сбросить, [backgroundCustomEmojiId] — эмодзи-фон. */
    suspend fun setProfileAccentColor(colorId: Int, backgroundCustomEmojiId: Long = 0L) = withContext(Dispatchers.IO) {
        client.setProfileAccentColor(colorId, backgroundCustomEmojiId).getOrThrow()
    }

    /** Меняет акцентный цвет имени и фона во всех чатах. */
    suspend fun setAccentColor(colorId: Int, backgroundCustomEmojiId: Long = 0L) = withContext(Dispatchers.IO) {
        client.setAccentColor(colorId, backgroundCustomEmojiId).getOrThrow()
    }

    /** Меняет акцентный цвет профиля в конкретном чате; [colorId] = -1 — сбросить. */
    suspend fun setChatProfileAccentColor(chatId: Long, colorId: Int, backgroundCustomEmojiId: Long = 0L) = withContext(Dispatchers.IO) {
        client.setChatProfileAccentColor(chatId, colorId, backgroundCustomEmojiId).getOrThrow()
    }

    /** Загружает описание эффекта сообщения (эмодзи и анимацию). */
    suspend fun loadMessageEffect(effectId: Long): MessageEffect? = withContext(Dispatchers.IO) {
        (client.getMessageEffect(effectId) as? TdlResult.Success)?.result
    }

    /** Отправляет платную реакцию на сообщение: добавляет и сразу подтверждает. */
    suspend fun sendPaidReaction(chatId: Long, messageId: Long, starCount: Long, anonymous: Boolean = false) = withContext(Dispatchers.IO) {
        val type: PaidReactionType = if (anonymous) PaidReactionTypeAnonymous() else PaidReactionTypeRegular()
        client.addPendingPaidMessageReaction(chatId, messageId, starCount, type).getOrThrow()
        try {
            client.commitPendingPaidMessageReactions(chatId, messageId).getOrThrow()
        } catch (e: Throwable) {
            runCatching { client.removePendingPaidMessageReactions(chatId, messageId) }
            throw e
        }
    }

    /** Информация о розыгрыше в сообщении канала; null — сообщение не розыгрыш или данных нет. */
    suspend fun giveawayInfo(chatId: Long, messageId: Long): GiveawayInfo? = withContext(Dispatchers.IO) {
        (client.getGiveawayInfo(chatId, messageId) as? TdlResult.Success)?.result
    }

    /** Статистика поста канала (графики взаимодействий и реакций). */
    suspend fun messageStatistics(chatId: Long, messageId: Long): MessageStatistics? = withContext(Dispatchers.IO) {
        (client.getMessageStatistics(chatId, messageId, false) as? TdlResult.Success)?.result
    }

    /** Чаты, которые можно назначить группой обсуждения канала. */
    suspend fun suitableDiscussionChats(): List<ChatBrief> = withContext(Dispatchers.IO) {
        val chats = (client.getSuitableDiscussionChats() as? TdlResult.Success)?.result ?: return@withContext emptyList()
        chats.chatIds.toList().mapNotNull { id -> runCatching { client.getChat(id).getOrThrow() }.getOrNull()?.let { chatBrief(it) } }
    }

    /** Назначает каналу группу обсуждения; [discussionChatId] = 0 — снять. */
    suspend fun setDiscussionGroup(chatId: Long, discussionChatId: Long) = withContext(Dispatchers.IO) {
        client.setChatDiscussionGroup(chatId, discussionChatId).getOrThrow()
    }

    /** Публичные каналы и группы, которыми владеет пользователь. */
    suspend fun createdPublicChats(): List<ChatBrief> = withContext(Dispatchers.IO) {
        val chats = (client.getCreatedPublicChats(PublicChatTypeHasUsername()) as? TdlResult.Success)?.result ?: return@withContext emptyList()
        chats.chatIds.toList().mapNotNull { id -> runCatching { client.getChat(id).getOrThrow() }.getOrNull()?.let { chatBrief(it) } }
    }

    private fun chatBrief(chat: Chat): ChatBrief = ChatBrief(
        chatId = chat.id,
        title = chat.title,
        photoFileId = chat.photo?.small?.id,
    )
}

private val ServiceContentNames = setOf(
    "ChatJoinByLink", "ChatJoinByRequest", "ChatAddMembers", "ChatDeleteMember",
    "ChatChangeTitle", "ChatChangePhoto", "ChatDeletePhoto",
    "BasicGroupChatCreate", "SupergroupChatCreate", "PinMessage", "ContactRegistered",
)
