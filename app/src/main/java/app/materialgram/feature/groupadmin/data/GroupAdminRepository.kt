package app.materialgram.feature.groupadmin.data

import app.materialgram.core.telegram.TelegramClient
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.feature.chat.data.ChatBrief
import dev.g000sha256.tdl.dto.Chat
import dev.g000sha256.tdl.dto.ChatAdministratorRights
import dev.g000sha256.tdl.dto.ChatAvailableReactions
import dev.g000sha256.tdl.dto.ChatAvailableReactionsAll
import dev.g000sha256.tdl.dto.ChatAvailableReactionsSome
import dev.g000sha256.tdl.dto.ReactionTypeEmoji
import dev.g000sha256.tdl.dto.ChatBoost
import dev.g000sha256.tdl.dto.ChatBoostSourceGiftCode
import dev.g000sha256.tdl.dto.ChatBoostSourceGiveaway
import dev.g000sha256.tdl.dto.ChatBoostSourcePremium
import dev.g000sha256.tdl.dto.ChatEvent
import dev.g000sha256.tdl.dto.ChatEventDescriptionChanged
import dev.g000sha256.tdl.dto.ChatEventInviteLinkEdited
import dev.g000sha256.tdl.dto.ChatEventInviteLinkDeleted
import dev.g000sha256.tdl.dto.ChatEventInviteLinkRevoked
import dev.g000sha256.tdl.dto.ChatEventMemberInvited
import dev.g000sha256.tdl.dto.ChatEventMemberJoined
import dev.g000sha256.tdl.dto.ChatEventMemberJoinedByInviteLink
import dev.g000sha256.tdl.dto.ChatEventMemberJoinedByRequest
import dev.g000sha256.tdl.dto.ChatEventMemberLeft
import dev.g000sha256.tdl.dto.ChatEventMemberPromoted
import dev.g000sha256.tdl.dto.ChatEventMemberRestricted
import dev.g000sha256.tdl.dto.ChatEventMessageDeleted
import dev.g000sha256.tdl.dto.ChatEventMessageEdited
import dev.g000sha256.tdl.dto.ChatEventMessagePinned
import dev.g000sha256.tdl.dto.ChatEventMessageUnpinned
import dev.g000sha256.tdl.dto.ChatEventSlowModeDelayChanged
import dev.g000sha256.tdl.dto.ChatEventTitleChanged
import dev.g000sha256.tdl.dto.ChatEventUsernameChanged
import dev.g000sha256.tdl.dto.ChatInviteLinkMember
import dev.g000sha256.tdl.dto.ChatMember
import dev.g000sha256.tdl.dto.ChatMemberStatusAdministrator
import dev.g000sha256.tdl.dto.ChatMemberStatusBanned
import dev.g000sha256.tdl.dto.ChatMemberStatusCreator
import dev.g000sha256.tdl.dto.ChatMemberStatusLeft
import dev.g000sha256.tdl.dto.ChatMemberStatusMember
import dev.g000sha256.tdl.dto.ChatMemberStatusRestricted
import dev.g000sha256.tdl.dto.ChatMembersFilter
import dev.g000sha256.tdl.dto.ChatMembersFilterAdministrators
import dev.g000sha256.tdl.dto.ChatMembersFilterBanned
import dev.g000sha256.tdl.dto.ChatMembersFilterBots
import dev.g000sha256.tdl.dto.ChatMembersFilterRestricted
import dev.g000sha256.tdl.dto.ChatPermissions
import dev.g000sha256.tdl.dto.ChatStatisticsChannel
import dev.g000sha256.tdl.dto.ChatStatisticsSupergroup
import dev.g000sha256.tdl.dto.ChatTypeBasicGroup
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.ChatTypeSupergroup
import dev.g000sha256.tdl.dto.FailedToAddMember
import dev.g000sha256.tdl.dto.MessageSenderChat
import dev.g000sha256.tdl.dto.MessageSenderUser
import dev.g000sha256.tdl.dto.SupergroupMembersFilter
import dev.g000sha256.tdl.dto.SupergroupMembersFilterAdministrators
import dev.g000sha256.tdl.dto.SupergroupMembersFilterBanned
import dev.g000sha256.tdl.dto.SupergroupMembersFilterBots
import dev.g000sha256.tdl.dto.SupergroupMembersFilterRecent
import dev.g000sha256.tdl.dto.SupergroupMembersFilterRestricted
import dev.g000sha256.tdl.dto.UserTypeBot
import dev.g000sha256.tdl.dto.UserTypeDeleted
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Что произошло в журнале действий — укрупнённые категории для значков и фильтра. */
enum class AdminEventKind { MEMBERS, MESSAGES, SETTINGS, LINKS, OTHER }

data class AdminLogEntry(
    val id: Long,
    val date: Int,
    val actor: String,
    val text: String,
    val kind: AdminEventKind,
)

data class JoinRequestItem(
    val userId: Long,
    val name: String,
    val username: String?,
    val bio: String,
    val date: Int,
)

data class InviteLinkItem(
    val link: String,
    val name: String,
    val date: Int,
    val expirationDate: Int,
    /** 0 — без ограничения. */
    val memberLimit: Int,
    val memberCount: Int,
    val pendingRequests: Int,
    val createsJoinRequest: Boolean,
    val isPrimary: Boolean,
    val isRevoked: Boolean,
)

/** Участник, вступивший в чат по пригласительной ссылке. */
data class InviteLinkMemberItem(
    val userId: Long,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
    val joinedDate: Int,
    /** Вступил(а) по ссылке из папки чатов. */
    val viaFolder: Boolean,
    /** Кто одобрил заявку; 0 — заявки не было. */
    val approverUserId: Long,
    /** Имя одобрившего; null — заявки не было. */
    val approverName: String?,
)

/**
 * Страница участников ссылки. [nextOffset] — последний элемент страницы, с которого
 * продолжается следующая; null — участники закончились.
 */
data class InviteLinkMemberPage(
    val items: List<InviteLinkMemberItem>,
    val totalCount: Int,
    val nextOffset: InviteLinkMemberItem?,
)

/** Сколько пригласительных ссылок создал администратор. Доступно только владельцу чата. */
data class AdminInviteLinkCount(
    val userId: Long,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
    val inviteLinkCount: Int,
    val revokedInviteLinkCount: Int,
)

data class StatItem(val title: String, val value: Double, val previous: Double, val growthPercent: Double)

/** Откуда взят буст канала. */
enum class BoostSource { PREMIUM, GIFT_CODE, GIVEAWAY }

/** Один буст (или несколько бустов одного источника) в списке администраторов. */
data class ChatBoostItem(
    val id: String,
    /** Сколько бустов пришло из этого источника. */
    val count: Int,
    val source: BoostSource,
    val userId: Long?,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
    val startDate: Int,
    val expirationDate: Int,
    /** Розыгрыш, приз которого ещё не получен. */
    val unclaimed: Boolean,
)

data class ChatBoostsPage(
    val items: List<ChatBoostItem>,
    val totalCount: Int,
    val nextOffset: String,
)

data class BoostInfo(
    val level: Int,
    val boosts: Int,
    val currentLevelBoosts: Int,
    /** 0 — достигнут максимальный уровень. */
    val nextLevelBoosts: Int,
    val url: String,
)

/** Статистика и бусты; каждая часть может быть недоступна (нужны права админа, мало подписчиков). */
data class ChatStatsResult(val items: List<StatItem>, val boost: BoostInfo?)

/** Срок действия новой ссылки. */
enum class LinkLifetime(val label: String, val seconds: Int) {
    FOREVER("Бессрочно", 0),
    HOUR("1 час", 3600),
    DAY("1 день", 86_400),
    WEEK("1 неделя", 604_800),
}

/** Тип чата, от которого зависят доступные действия с участниками. */
enum class ManagedChatKind { BASIC_GROUP, SUPERGROUP, CHANNEL, OTHER }

/** Фильтр списка участников; набор доступных фильтров зависит от типа чата. */
enum class MemberFilter(val title: String) {
    RECENT("Все"),
    ADMINS("Админы"),
    BANNED("Забаненные"),
    RESTRICTED("Ограниченные"),
    BOTS("Боты"),
}

/** Статус участника; [rank] задаёт порядок владелец → админ → участник. */
enum class MemberStatusKind(val label: String, val rank: Int) {
    OWNER("Владелец", 0),
    ADMIN("Администратор", 1),
    MEMBER("Участник", 2),
    RESTRICTED("Ограничен", 3),
    BANNED("Забанен", 4),
    LEFT("Не в чате", 5),
}

/**
 * Права администратора в виде, не зависящем от DTO TDLib: диалог повышения редактирует их,
 * а репозиторий маскирует недоступные для типа чата флаги перед отправкой.
 */
data class AdminRightsState(
    val canManageChat: Boolean = false,
    val canChangeInfo: Boolean = false,
    val canPostMessages: Boolean = false,
    val canEditMessages: Boolean = false,
    val canDeleteMessages: Boolean = false,
    val canInviteUsers: Boolean = false,
    val canRestrictMembers: Boolean = false,
    val canPinMessages: Boolean = false,
    val canManageTopics: Boolean = false,
    val canPromoteMembers: Boolean = false,
    val canManageVideoChats: Boolean = false,
    val canPostStories: Boolean = false,
    val canEditStories: Boolean = false,
    val canDeleteStories: Boolean = false,
    val canManageDirectMessages: Boolean = false,
    val canManageTags: Boolean = false,
    val isAnonymous: Boolean = false,
) {
    /** Есть ли хотя бы одно право: администратор без прав невозможен. */
    val hasAnyRight: Boolean
        get() = canManageChat || canChangeInfo || canPostMessages || canEditMessages ||
            canDeleteMessages || canInviteUsers || canRestrictMembers || canPinMessages ||
            canManageTopics || canPromoteMembers || canManageVideoChats || canPostStories ||
            canEditStories || canDeleteStories || canManageDirectMessages || canManageTags

    /** Убирает права, которые не поддерживаются типом чата (TDLib отвергает часть комбинаций). */
    fun maskedFor(kind: ManagedChatKind): AdminRightsState = when (kind) {
        ManagedChatKind.BASIC_GROUP -> copy(
            canManageChat = false,
            canPostMessages = false,
            canEditMessages = false,
            canManageTopics = false,
            canPromoteMembers = false,
            canManageVideoChats = false,
            canPostStories = false,
            canEditStories = false,
            canDeleteStories = false,
            canManageDirectMessages = false,
            isAnonymous = false,
        )
        ManagedChatKind.SUPERGROUP -> copy(
            canPostMessages = false,
            canEditMessages = false,
            canManageDirectMessages = false,
        )
        ManagedChatKind.CHANNEL -> copy(
            canPinMessages = false,
            canManageTopics = false,
            canManageTags = false,
            isAnonymous = false,
        )
        ManagedChatKind.OTHER -> this
    }

    fun toDto(kind: ManagedChatKind): ChatAdministratorRights {
        val r = maskedFor(kind)
        return ChatAdministratorRights(
            // TDLib считает can_manage_chat производным от любого другого права.
            canManageChat = r.canManageChat || r.hasAnyRight,
            canChangeInfo = r.canChangeInfo,
            canPostMessages = r.canPostMessages,
            canEditMessages = r.canEditMessages,
            canDeleteMessages = r.canDeleteMessages,
            canInviteUsers = r.canInviteUsers,
            canRestrictMembers = r.canRestrictMembers,
            canPinMessages = r.canPinMessages,
            canManageTopics = r.canManageTopics,
            canPromoteMembers = r.canPromoteMembers,
            canManageVideoChats = r.canManageVideoChats,
            canPostStories = r.canPostStories,
            canEditStories = r.canEditStories,
            canDeleteStories = r.canDeleteStories,
            canManageDirectMessages = r.canManageDirectMessages,
            canManageTags = r.canManageTags,
            isAnonymous = r.isAnonymous,
        )
    }

    companion object {
        /** Разумный набор для нового администратора: всё полезное, кроме выдачи прав другим. */
        fun defaults(kind: ManagedChatKind): AdminRightsState = when (kind) {
            ManagedChatKind.BASIC_GROUP -> AdminRightsState(
                canChangeInfo = true,
                canDeleteMessages = true,
                canInviteUsers = true,
                canRestrictMembers = true,
                canPinMessages = true,
                canManageTags = true,
            )
            ManagedChatKind.SUPERGROUP -> AdminRightsState(
                canManageChat = true,
                canChangeInfo = true,
                canDeleteMessages = true,
                canInviteUsers = true,
                canRestrictMembers = true,
                canPinMessages = true,
                canManageTopics = true,
                canManageVideoChats = true,
                canPostStories = true,
                canEditStories = true,
                canDeleteStories = true,
                canManageTags = true,
            )
            ManagedChatKind.CHANNEL -> AdminRightsState(
                canManageChat = true,
                canChangeInfo = true,
                canPostMessages = true,
                canEditMessages = true,
                canDeleteMessages = true,
                canInviteUsers = true,
                canRestrictMembers = true,
                canManageVideoChats = true,
                canPostStories = true,
                canEditStories = true,
                canDeleteStories = true,
                canManageDirectMessages = true,
            )
            ManagedChatKind.OTHER -> AdminRightsState()
        }
    }
}

private fun ChatAdministratorRights.toState(): AdminRightsState = AdminRightsState(
    canManageChat = canManageChat,
    canChangeInfo = canChangeInfo,
    canPostMessages = canPostMessages,
    canEditMessages = canEditMessages,
    canDeleteMessages = canDeleteMessages,
    canInviteUsers = canInviteUsers,
    canRestrictMembers = canRestrictMembers,
    canPinMessages = canPinMessages,
    canManageTopics = canManageTopics,
    canPromoteMembers = canPromoteMembers,
    canManageVideoChats = canManageVideoChats,
    canPostStories = canPostStories,
    canEditStories = canEditStories,
    canDeleteStories = canDeleteStories,
    canManageDirectMessages = canManageDirectMessages,
    canManageTags = canManageTags,
    isAnonymous = isAnonymous,
)

/** Участник группы/канала в виде, пригодном для списка и листа действий. */
data class GroupMemberItem(
    /** id пользователя (> 0) или чата (< 0): используется как ключ списка. */
    val memberKey: Long,
    val userId: Long?,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
    val statusKind: MemberStatusKind,
    val statusLabel: String,
    val tag: String,
    val joinedDate: Int,
    val isBot: Boolean,
    /** Текущий пользователь может менять права этого администратора. */
    val canBeEdited: Boolean,
    val rights: AdminRightsState?,
) {
    val isOwner: Boolean get() = statusKind == MemberStatusKind.OWNER
    val isAdmin: Boolean get() = statusKind == MemberStatusKind.ADMIN
    val isBanned: Boolean get() = statusKind == MemberStatusKind.BANNED
    val isRestricted: Boolean get() = statusKind == MemberStatusKind.RESTRICTED
}

/** Что текущий пользователь может делать с участниками этого чата. */
data class MemberPermissions(
    val kind: ManagedChatKind,
    val ownUserId: Long,
    val isOwner: Boolean,
    val isAdmin: Boolean,
    val canInvite: Boolean,
    val canRestrict: Boolean,
    val canPromote: Boolean,
    val canManageTags: Boolean,
    val canGetMembers: Boolean,
    val isForum: Boolean,
) {
    val availableFilters: List<MemberFilter>
        get() = when (kind) {
            ManagedChatKind.BASIC_GROUP -> listOf(MemberFilter.RECENT, MemberFilter.ADMINS, MemberFilter.BOTS)
            ManagedChatKind.CHANNEL ->
                listOf(MemberFilter.RECENT, MemberFilter.ADMINS, MemberFilter.BANNED, MemberFilter.BOTS)
            ManagedChatKind.SUPERGROUP -> MemberFilter.entries
            ManagedChatKind.OTHER -> listOf(MemberFilter.RECENT)
        }
}

/** Пользователь, которого можно пригласить в чат. */
data class UserCandidate(
    val userId: Long,
    val name: String,
    val username: String?,
    val photoFileId: Int?,
)

/** Страница участников; [nextOffset] == null — больше страниц нет. */
data class MemberPage(
    val items: List<GroupMemberItem>,
    val totalCount: Int,
    val nextOffset: Int?,
)

/** Почему пользователя не удалось добавить в чат. */
data class AddMemberFailure(val userId: Long, val name: String, val reason: String)

/**
 * Управление группой или каналом: журнал действий админов, заявки на вступление, пригласительные ссылки
 * и медленный режим. Порт ChannelAdminLogActivity, MemberRequestsActivity, ManageLinksActivity и
 * части ChatEditActivity из Telegram для Android.
 */
class GroupAdminRepository(private val telegram: TelegramClient) {
    private val client get() = telegram.client

    /** Допустимые задержки медленного режима, сек (как в Telegram). */
    val slowModeSteps: List<Int> = listOf(0, 10, 30, 60, 300, 900, 3600)

    private val nameCache = java.util.concurrent.ConcurrentHashMap<Long, String>()

    /** Имя пользователя; неудачный запрос в кэш не попадает, чтобы заглушка не прилипла навсегда. */
    private suspend fun userName(userId: Long): String {
        nameCache[userId]?.let { return it }
        val user = try {
            client.getUser(userId = userId).getOrThrow()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return "Пользователь"
        }
        val name = "${user.firstName} ${user.lastName}".trim().ifEmpty { "Пользователь" }
        nameCache[userId] = name
        return name
    }

    private suspend fun senderName(sender: Any?): String = when (sender) {
        is MessageSenderUser -> userName(sender.userId)
        is MessageSenderChat -> runCatching { client.getChat(chatId = sender.chatId).getOrThrow().title }
            .getOrDefault("Чат")
        else -> "Кто-то"
    }

    // ── Журнал действий ──────────────────────────────────────────────────────────────────────────

    /** Страница журнала: события новее [fromEventId] не включаются, 0 — с самых свежих. */
    suspend fun adminLog(chatId: Long, fromEventId: Long = 0L, query: String = ""): List<AdminLogEntry> {
        val events = client.getChatEventLog(
            chatId = chatId,
            query = query,
            fromEventId = fromEventId,
            limit = 50,
            filters = null,
            userIds = longArrayOf(),
        ).getOrThrow().events.toList()
        return events.map { toEntry(it) }
    }

    private suspend fun toEntry(event: ChatEvent): AdminLogEntry {
        val actor = senderName(event.memberId)
        val (text, kind) = when (val a = event.action) {
            is ChatEventMessageDeleted -> "удалил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessageEdited -> "изменил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessagePinned -> "закрепил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMessageUnpinned -> "открепил(а) сообщение" to AdminEventKind.MESSAGES
            is ChatEventMemberJoined -> "вступил(а) в чат" to AdminEventKind.MEMBERS
            is ChatEventMemberJoinedByInviteLink -> "вступил(а) по ссылке" to AdminEventKind.MEMBERS
            is ChatEventMemberJoinedByRequest -> "принят(а) по заявке" to AdminEventKind.MEMBERS
            is ChatEventMemberLeft -> "покинул(а) чат" to AdminEventKind.MEMBERS
            is ChatEventMemberInvited -> "пригласил(а) ${userName(a.userId)}" to AdminEventKind.MEMBERS
            is ChatEventMemberPromoted -> "изменил(а) права ${userName(a.userId)}" to AdminEventKind.MEMBERS
            is ChatEventMemberRestricted -> "изменил(а) ограничения для ${senderName(a.memberId)}" to AdminEventKind.MEMBERS
            is ChatEventTitleChanged -> "переименовал(а) чат: «${a.newTitle}»" to AdminEventKind.SETTINGS
            is ChatEventDescriptionChanged -> "изменил(а) описание" to AdminEventKind.SETTINGS
            is ChatEventUsernameChanged -> "изменил(а) адрес чата" to AdminEventKind.SETTINGS
            is ChatEventSlowModeDelayChanged ->
                (if (a.newSlowModeDelay == 0) "выключил(а) медленный режим"
                else "включил(а) медленный режим: ${formatDelay(a.newSlowModeDelay)}") to AdminEventKind.SETTINGS
            is ChatEventInviteLinkEdited -> "изменил(а) пригласительную ссылку" to AdminEventKind.LINKS
            is ChatEventInviteLinkRevoked -> "отозвал(а) пригласительную ссылку" to AdminEventKind.LINKS
            is ChatEventInviteLinkDeleted -> "удалил(а) пригласительную ссылку" to AdminEventKind.LINKS
            else -> "выполнил(а) действие (${a.javaClass.simpleName.removePrefix("ChatEvent")})" to AdminEventKind.OTHER
        }
        return AdminLogEntry(event.id, event.date, actor, text, kind)
    }

    // ── Заявки на вступление ─────────────────────────────────────────────────────────────────────

    suspend fun joinRequests(chatId: Long): List<JoinRequestItem> {
        val requests = client.getChatJoinRequests(
            chatId = chatId,
            inviteLink = "",
            query = "",
            limit = 100,
        ).getOrThrow().requests.toList()
        return requests.map { r ->
            val user = runCatching { client.getUser(userId = r.userId).getOrThrow() }.getOrNull()
            JoinRequestItem(
                userId = r.userId,
                name = user?.let { "${it.firstName} ${it.lastName}".trim() } ?: "Пользователь",
                username = user?.usernames?.activeUsernames?.firstOrNull(),
                bio = r.bio,
                date = r.date,
            )
        }
    }

    suspend fun processJoinRequest(chatId: Long, userId: Long, approve: Boolean) {
        client.processChatJoinRequest(chatId = chatId, userId = userId, approve = approve).getOrThrow()
    }

    // ── Пригласительные ссылки ───────────────────────────────────────────────────────────────────

    suspend fun inviteLinks(chatId: Long, revoked: Boolean): List<InviteLinkItem> {
        val me = client.getMe().getOrThrow().id
        return client.getChatInviteLinks(
            chatId = chatId,
            creatorUserId = me,
            isRevoked = revoked,
            offsetDate = 0,
            offsetInviteLink = "",
            limit = 100,
        ).getOrThrow().inviteLinks.toList().map { l ->
            InviteLinkItem(
                link = l.inviteLink,
                name = l.name,
                date = l.date,
                expirationDate = l.expirationDate,
                memberLimit = l.memberLimit,
                memberCount = l.memberCount,
                pendingRequests = l.pendingJoinRequestCount,
                createsJoinRequest = l.createsJoinRequest,
                isPrimary = l.isPrimary,
                isRevoked = l.isRevoked,
            )
        }
    }

    suspend fun createInviteLink(
        chatId: Long,
        name: String,
        lifetime: LinkLifetime,
        memberLimit: Int,
        createsJoinRequest: Boolean,
    ) {
        val expiration = if (lifetime.seconds == 0) 0 else (System.currentTimeMillis() / 1000).toInt() + lifetime.seconds
        client.createChatInviteLink(
            chatId = chatId,
            name = name,
            expirationDate = expiration,
            memberLimit = if (createsJoinRequest) 0 else memberLimit,
            createsJoinRequest = createsJoinRequest,
        ).getOrThrow()
    }

    suspend fun revokeInviteLink(chatId: Long, link: String) {
        client.revokeChatInviteLink(chatId = chatId, inviteLink = link).getOrThrow()
    }

    suspend fun deleteRevokedInviteLink(chatId: Long, link: String) {
        client.deleteRevokedChatInviteLink(chatId = chatId, inviteLink = link).getOrThrow()
    }

    /**
     * Участники, вступившие по ссылке (getChatInviteLinkMembers). [after] — последний
     * элемент предыдущей страницы; для первой страницы передаётся null. Работает и для
     * отозванных ссылок, поэтому история вступлений остаётся доступной.
     */
    suspend fun inviteLinkMembers(
        chatId: Long,
        link: String,
        after: InviteLinkMemberItem? = null,
        limit: Int = 50,
    ): InviteLinkMemberPage = coroutineScope {
        val result = client.getChatInviteLinkMembers(
            chatId,
            link,
            false,
            after?.let { ChatInviteLinkMember(it.userId, it.joinedDate, it.viaFolder, it.approverUserId) },
            limit,
        ).getOrThrow()
        val members = result.members.toList()
        val items = members.map { member -> async { toInviteLinkMember(member) } }.awaitAll()
        InviteLinkMemberPage(
            items = items,
            totalCount = result.totalCount,
            nextOffset = items.lastOrNull()?.takeIf { members.size >= limit },
        )
    }

    private suspend fun toInviteLinkMember(member: ChatInviteLinkMember): InviteLinkMemberItem {
        val user = try {
            client.getUser(userId = member.userId).getOrThrow()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val username = user?.usernames?.activeUsernames?.firstOrNull()
        val name = "${user?.firstName.orEmpty()} ${user?.lastName.orEmpty()}".trim()
            .ifEmpty { username ?: "ID ${member.userId}" }
        return InviteLinkMemberItem(
            userId = member.userId,
            name = name,
            username = username,
            photoFileId = user?.profilePhoto?.small?.id,
            joinedDate = member.joinedChatDate,
            viaFolder = member.viaChatFolderInviteLink,
            approverUserId = member.approverUserId,
            approverName = member.approverUserId.takeIf { it > 0 }?.let { userName(it) },
        )
    }

    /**
     * Сводка по ссылкам администраторов (getChatInviteLinkCounts). Доступна только владельцу:
     * для остальных TDLib вернёт ошибку, и вызывающий оставляет секцию скрытой.
     */
    suspend fun inviteLinkCounts(chatId: Long): List<AdminInviteLinkCount> = coroutineScope {
        val counts = client.getChatInviteLinkCounts(chatId = chatId).getOrThrow().inviteLinkCounts.toList()
        counts.map { count -> async { toAdminInviteLinkCount(count.userId, count.inviteLinkCount, count.revokedInviteLinkCount) } }
            .awaitAll()
    }

    private suspend fun toAdminInviteLinkCount(
        userId: Long,
        inviteLinkCount: Int,
        revokedInviteLinkCount: Int,
    ): AdminInviteLinkCount {
        val user = runCatching { client.getUser(userId = userId).getOrThrow() }.getOrNull()
        val username = user?.usernames?.activeUsernames?.firstOrNull()
        val name = "${user?.firstName.orEmpty()} ${user?.lastName.orEmpty()}".trim()
            .ifEmpty { username ?: "ID $userId" }
        return AdminInviteLinkCount(
            userId = userId,
            name = name,
            username = username,
            photoFileId = user?.profilePhoto?.small?.id,
            inviteLinkCount = inviteLinkCount,
            revokedInviteLinkCount = revokedInviteLinkCount,
        )
    }

    // ── Медленный режим ──────────────────────────────────────────────────────────────────────────

    /** Текущая задержка медленного режима; для не-супергрупп — null (режим недоступен). */
    suspend fun slowModeDelay(chatId: Long): Int? {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return null
        if (type.isChannel) return null
        return client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow().slowModeDelay
    }

    suspend fun setSlowModeDelay(chatId: Long, seconds: Int) {
        client.setChatSlowModeDelay(chatId = chatId, slowModeDelay = seconds).getOrThrow()
    }

    // ── Группа обсуждения канала ──────────────────────────────────────────────────────────────────

    /** Текущая группа обсуждения канала; null — не привязана или чат не канал. */
    suspend fun linkedDiscussionChatId(chatId: Long): Long? {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return null
        if (!type.isChannel) return null
        val full = client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow()
        return full.linkedChatId.takeIf { it != 0L }
    }

    /** Краткие данные чата для списка групп обсуждения. */
    suspend fun chatBrief(chatId: Long): ChatBrief? = runCatching {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        ChatBrief(chatId = chat.id, title = chat.title, photoFileId = chat.photo?.small?.id)
    }.getOrNull()

    /** Чаты, которые можно назначить группой обсуждения канала. */
    suspend fun suitableDiscussionChats(): List<ChatBrief> = coroutineScope {
        val ids = client.getSuitableDiscussionChats().getOrThrow().chatIds.toList()
        ids.map { id -> async { chatBrief(id) } }.awaitAll().filterNotNull()
    }

    /** Назначает каналу группу обсуждения; [discussionChatId] = 0 — отвязать. */
    suspend fun setDiscussionGroup(chatId: Long, discussionChatId: Long) {
        client.setChatDiscussionGroup(chatId = chatId, discussionChatId = discussionChatId).getOrThrow()
    }

    // ── Платные сообщения и форум ────────────────────────────────────────────────────────────────

    /** Цена платного сообщения в супергруппе/канале (0 — выключено) и можно ли её менять. */
    suspend fun paidMessagePrice(chatId: Long): Pair<Long, Boolean> {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return 0L to false
        val sg = client.getSupergroup(supergroupId = type.supergroupId).getOrThrow()
        val full = runCatching { client.getSupergroupFullInfo(supergroupId = type.supergroupId).getOrThrow() }.getOrNull()
        return sg.paidMessageStarCount to (full?.canEnablePaidMessages == true)
    }

    /** Меняет цену платного сообщения; 0 — выключить. */
    suspend fun setPaidMessagePrice(chatId: Long, stars: Long) {
        client.setChatPaidMessageStarCount(chatId = chatId, paidMessageStarCount = stars).getOrThrow()
    }

    /** Состояние форума супергруппы: null — не супергруппа или канал. */
    suspend fun forumState(chatId: Long): Boolean? {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return null
        if (type.isChannel) return null
        return client.getSupergroup(supergroupId = type.supergroupId).getOrThrow().isForum
    }

    /** Включает или выключает режим форума (темы) в супергруппе. */
    suspend fun setForum(chatId: Long, enabled: Boolean) {
        val type = client.getChat(chatId = chatId).getOrThrow().type as? ChatTypeSupergroup ?: return
        client.toggleSupergroupIsForum(type.supergroupId, enabled, enabled).getOrThrow()
    }

    // ── Реакции чата ──────────────────────────────────────────────────────────────────────────────

    /** Текущие настройки реакций: null в списке — разрешены все реакции; иначе только перечисленные эмодзи. */
    suspend fun chatReactions(chatId: Long): Pair<List<String>?, Int> {
        val ar = client.getChat(chatId = chatId).getOrThrow().availableReactions
        val max = when (ar) {
            is ChatAvailableReactionsAll -> ar.maxReactionCount
            is ChatAvailableReactionsSome -> ar.maxReactionCount
        }.coerceIn(1, 11)
        val emojis = (ar as? ChatAvailableReactionsSome)?.reactions?.toList()?.mapNotNull { r ->
            (r as? ReactionTypeEmoji)?.emoji
        }
        return emojis to max
    }

    /** Меняет доступные в чате реакции: [emojis] = null — все реакции, иначе только перечисленные. */
    suspend fun setChatReactions(chatId: Long, emojis: List<String>?, maxReactionCount: Int) {
        val max = maxReactionCount.coerceIn(1, 11)
        val value: ChatAvailableReactions = if (emojis == null) {
            ChatAvailableReactionsAll(max)
        } else {
            ChatAvailableReactionsSome(emojis.map { ReactionTypeEmoji(it) }.toTypedArray(), max)
        }
        client.setChatAvailableReactions(chatId = chatId, availableReactions = value).getOrThrow()
    }

    // ── Статистика и бусты ───────────────────────────────────────────────────────────────────────

    /** Числовая статистика и статус бустов. Графики (асинхронные токены TDLib) пока не переносились. */
    suspend fun stats(chatId: Long): ChatStatsResult {
        var firstError: Exception? = null
        val items = try {
            when (val st = client.getChatStatistics(chatId = chatId, isDark = false).getOrThrow()) {
                is ChatStatisticsChannel -> listOf(
                    StatItem("Подписчики", st.memberCount.value, st.memberCount.previousValue, st.memberCount.growthRatePercentage),
                    StatItem("Просмотры сообщения (в среднем)", st.meanMessageViewCount.value, st.meanMessageViewCount.previousValue, st.meanMessageViewCount.growthRatePercentage),
                    StatItem("Репосты сообщения (в среднем)", st.meanMessageShareCount.value, st.meanMessageShareCount.previousValue, st.meanMessageShareCount.growthRatePercentage),
                    StatItem("Включённые уведомления, %", st.enabledNotificationsPercentage, 0.0, 0.0),
                )
                is ChatStatisticsSupergroup -> listOf(
                    StatItem("Участники", st.memberCount.value, st.memberCount.previousValue, st.memberCount.growthRatePercentage),
                    StatItem("Сообщения", st.messageCount.value, st.messageCount.previousValue, st.messageCount.growthRatePercentage),
                    StatItem("Читатели", st.viewerCount.value, st.viewerCount.previousValue, st.viewerCount.growthRatePercentage),
                    StatItem("Авторы", st.senderCount.value, st.senderCount.previousValue, st.senderCount.growthRatePercentage),
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            firstError = e
            emptyList()
        }
        val boost = try {
            val b = client.getChatBoostStatus(chatId = chatId).getOrThrow()
            BoostInfo(b.level, b.boostCount, b.currentLevelBoostCount, b.nextLevelBoostCount, b.boostUrl)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (items.isEmpty()) throw firstError ?: e
            null
        }
        if (items.isEmpty() && boost == null) throw firstError ?: IllegalStateException("Статистика недоступна")
        return ChatStatsResult(items, boost)
    }

    /**
     * Список бустов канала (getChatBoosts); требуется право администратора. TDLib может
     * вернуть меньше [limit] записей, поэтому продолжение определяется по [ChatBoostsPage.nextOffset].
     */
    /** Свободные премиум-слоты для буста (slotId), доступные текущему пользователю. */
    suspend fun availableBoostSlotIds(): List<Int> =
        client.getAvailableChatBoostSlots().getOrThrow()
            .slots.orEmpty().filterNotNull()
            .filter { it.currentlyBoostedChatId == 0L }
            .map { it.slotId }

    /** Бустит чат [chatId] указанными свободными слотами. */
    suspend fun boostChat(chatId: Long, slotIds: List<Int>) {
        client.boostChat(chatId = chatId, slotIds = slotIds.toIntArray()).getOrThrow()
    }

    suspend fun chatBoosts(chatId: Long, offset: String = "", limit: Int = 100): ChatBoostsPage = coroutineScope {
        val result = client.getChatBoosts(
            chatId,
            false,
            offset,
            limit,
        ).getOrThrow()
        val boosts = result.boosts.toList()
        val items = boosts.map { boost -> async { toChatBoost(boost) } }.awaitAll()
        ChatBoostsPage(items, result.totalCount, result.nextOffset)
    }

    private suspend fun toChatBoost(boost: ChatBoost): ChatBoostItem {
        val (userId, source, unclaimed) = when (val s = boost.source) {
            is ChatBoostSourcePremium -> Triple(s.userId, BoostSource.PREMIUM, false)
            is ChatBoostSourceGiftCode -> Triple(s.userId, BoostSource.GIFT_CODE, false)
            is ChatBoostSourceGiveaway -> Triple(s.userId.takeIf { it > 0 }, BoostSource.GIVEAWAY, s.isUnclaimed)
        }
        val user = userId?.let { id ->
            try {
                client.getUser(userId = id).getOrThrow()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        val username = user?.usernames?.activeUsernames?.firstOrNull()
        val name = "${user?.firstName.orEmpty()} ${user?.lastName.orEmpty()}".trim()
            .ifEmpty { username ?: if (userId != null) "ID $userId" else "Розыгрыш" }
        return ChatBoostItem(
            id = boost.id,
            count = boost.count,
            source = source,
            userId = userId,
            name = name,
            username = username,
            photoFileId = user?.profilePhoto?.small?.id,
            startDate = boost.startDate,
            expirationDate = boost.expirationDate,
            unclaimed = unclaimed,
        )
    }

    // ── Автоудаление сообщений ───────────────────────────────────────────────────────────────────

    /** Допустимые сроки автоудаления, сек (0 — выкл.; как в Telegram: сутки, неделя, месяц). */
    val autoDeleteSteps: List<Int> = listOf(0, 86_400, 604_800, 2_678_400)

    suspend fun autoDeleteTime(chatId: Long): Int = client.getChat(chatId = chatId).getOrThrow().messageAutoDeleteTime

    suspend fun setAutoDeleteTime(chatId: Long, seconds: Int) {
        client.setChatMessageAutoDeleteTime(chatId = chatId, messageAutoDeleteTime = seconds).getOrThrow()
    }

    // ── Участники ────────────────────────────────────────────────────────────────────────────────

    private val mutedPermissions = ChatPermissions(
        canSendBasicMessages = false,
        canSendAudios = false,
        canSendDocuments = false,
        canSendPhotos = false,
        canSendVideos = false,
        canSendVideoNotes = false,
        canSendVoiceNotes = false,
        canSendPolls = false,
        canSendOtherMessages = false,
        canAddLinkPreviews = false,
        canReactToMessages = false,
        canEditTag = false,
        canChangeInfo = false,
        canInviteUsers = false,
        canPinMessages = false,
        canCreateTopics = false,
    )

    private fun Chat.typeKind(): ManagedChatKind = when (val chatType = type) {
        is ChatTypeBasicGroup -> ManagedChatKind.BASIC_GROUP
        is ChatTypeSupergroup -> if (chatType.isChannel) ManagedChatKind.CHANNEL else ManagedChatKind.SUPERGROUP
        else -> ManagedChatKind.OTHER
    }

    /** Права текущего пользователя в чате и доступность списка участников. */
    suspend fun permissions(chatId: Long): MemberPermissions {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val kind = chat.typeKind()
        val me = client.getMe().getOrThrow().id
        val status = runCatching {
            client.getChatMember(chatId = chatId, memberId = MessageSenderUser(me)).getOrThrow().status
        }.getOrNull()
        val rights = (status as? ChatMemberStatusAdministrator)?.rights
        val isOwner = status is ChatMemberStatusCreator
        var canGetMembers = kind == ManagedChatKind.BASIC_GROUP
        var isForum = false
        val chatType = chat.type
        if (chatType is ChatTypeSupergroup) {
            val supergroupId = chatType.supergroupId
            val supergroup = runCatching { client.getSupergroup(supergroupId = supergroupId).getOrThrow() }.getOrNull()
            isForum = supergroup?.isForum == true
            val full = runCatching { client.getSupergroupFullInfo(supergroupId = supergroupId).getOrThrow() }.getOrNull()
            canGetMembers = full?.canGetMembers ?: false
        }
        return MemberPermissions(
            kind = kind,
            ownUserId = me,
            isOwner = isOwner,
            isAdmin = rights != null,
            canInvite = isOwner || rights?.canInviteUsers == true,
            canRestrict = isOwner || rights?.canRestrictMembers == true,
            canPromote = isOwner || rights?.canPromoteMembers == true,
            canManageTags = isOwner || rights?.canManageTags == true,
            canGetMembers = canGetMembers,
            isForum = isForum,
        )
    }

    /** Страница участников с учётом фильтра и поиска. Для поиска TDLib не поддерживает offset. */
    suspend fun members(
        chatId: Long,
        filter: MemberFilter,
        query: String,
        offset: Int,
        limit: Int,
    ): MemberPage {
        val chat = client.getChat(chatId = chatId).getOrThrow()
        val q = query.trim()
        return when (val type = chat.type) {
            is ChatTypeBasicGroup -> basicGroupMembers(type, filter, q, offset, limit)
            is ChatTypeSupergroup -> supergroupMembers(chatId, type, filter, q, offset, limit)
            else -> MemberPage(emptyList(), 0, null)
        }
    }

    private suspend fun supergroupMembers(
        chatId: Long,
        type: ChatTypeSupergroup,
        filter: MemberFilter,
        query: String,
        offset: Int,
        limit: Int,
    ): MemberPage {
        if (query.isNotEmpty()) {
            val result = client.searchChatMembers(
                chatId = chatId,
                query = query,
                limit = limit.coerceIn(1, 200),
                filter = filter.toChatMembersFilter(),
            ).getOrThrow()
            return MemberPage(mapMembers(result.members.filterNotNull()), result.totalCount, null)
        }
        val result = client.getSupergroupMembers(
            supergroupId = type.supergroupId,
            filter = filter.toSupergroupFilter(query),
            offset = offset,
            limit = limit,
        ).getOrThrow()
        val items = mapMembers(result.members.filterNotNull())
        val next = offset + result.members.size
        return MemberPage(
            items = items,
            totalCount = result.totalCount,
            nextOffset = if (items.isNotEmpty() && next < result.totalCount) next else null,
        )
    }

    private suspend fun basicGroupMembers(
        type: ChatTypeBasicGroup,
        filter: MemberFilter,
        query: String,
        offset: Int,
        limit: Int,
    ): MemberPage {
        val full = client.getBasicGroupFullInfo(basicGroupId = type.basicGroupId).getOrThrow()
        var items = mapMembers(full.members.filterNotNull())
        items = when (filter) {
            MemberFilter.RECENT -> items
            MemberFilter.ADMINS -> items.filter { it.isOwner || it.isAdmin }
            MemberFilter.BANNED, MemberFilter.RESTRICTED -> emptyList()
            MemberFilter.BOTS -> items.filter { it.isBot }
        }
        if (query.isNotEmpty()) {
            val needle = query.lowercase()
            items = items.filter {
                it.name.lowercase().contains(needle) || it.username?.lowercase()?.contains(needle) == true
            }
        }
        val sorted = items.sortedWith(compareBy({ it.statusKind.rank }, { it.name.lowercase() }))
        val page = sorted.drop(offset).take(limit)
        val next = offset + page.size
        return MemberPage(
            items = page,
            totalCount = sorted.size,
            nextOffset = if (page.isNotEmpty() && next < sorted.size) next else null,
        )
    }

    private fun MemberFilter.toSupergroupFilter(query: String): SupergroupMembersFilter = when (this) {
        MemberFilter.RECENT -> SupergroupMembersFilterRecent()
        MemberFilter.ADMINS -> SupergroupMembersFilterAdministrators()
        MemberFilter.BANNED -> SupergroupMembersFilterBanned(query)
        MemberFilter.RESTRICTED -> SupergroupMembersFilterRestricted(query)
        MemberFilter.BOTS -> SupergroupMembersFilterBots()
    }

    private fun MemberFilter.toChatMembersFilter(): ChatMembersFilter? = when (this) {
        MemberFilter.RECENT -> null
        MemberFilter.ADMINS -> ChatMembersFilterAdministrators()
        MemberFilter.BANNED -> ChatMembersFilterBanned()
        MemberFilter.RESTRICTED -> ChatMembersFilterRestricted()
        MemberFilter.BOTS -> ChatMembersFilterBots()
    }

    private suspend fun mapMembers(members: List<ChatMember>): List<GroupMemberItem> = coroutineScope {
        members.map { member -> async { toMemberItem(member) } }.awaitAll().filterNotNull()
    }

    private suspend fun toMemberItem(member: ChatMember): GroupMemberItem? {
        val sender = member.memberId
        val userId = (sender as? MessageSenderUser)?.userId
        val senderChatId = (sender as? MessageSenderChat)?.chatId
        if (userId == null && senderChatId == null) return null
        val user = userId?.let { id -> runCatching { client.getUser(userId = id).getOrThrow() }.getOrNull() }
        val senderChat = senderChatId?.let { id -> runCatching { client.getChat(chatId = id).getOrThrow() }.getOrNull() }
        val name = user?.let { "${it.firstName} ${it.lastName}".trim() }.orEmpty()
            .ifEmpty { senderChat?.title ?: "Участник" }
        val statusKind = when (val status = member.status) {
            is ChatMemberStatusCreator -> MemberStatusKind.OWNER
            is ChatMemberStatusAdministrator -> MemberStatusKind.ADMIN
            is ChatMemberStatusMember -> MemberStatusKind.MEMBER
            is ChatMemberStatusRestricted -> if (status.isMember) MemberStatusKind.RESTRICTED else MemberStatusKind.LEFT
            is ChatMemberStatusBanned -> MemberStatusKind.BANNED
            is ChatMemberStatusLeft -> MemberStatusKind.LEFT
        }
        val admin = member.status as? ChatMemberStatusAdministrator
        return GroupMemberItem(
            memberKey = userId ?: senderChatId!!,
            userId = userId,
            name = name,
            username = user?.usernames?.activeUsernames?.firstOrNull(),
            photoFileId = (user?.profilePhoto?.small ?: senderChat?.photo?.small)?.id,
            statusKind = statusKind,
            statusLabel = if (statusKind == MemberStatusKind.ADMIN) member.tag.ifBlank { statusKind.label } else statusKind.label,
            tag = member.tag,
            joinedDate = member.joinedChatDate,
            isBot = user?.type is UserTypeBot,
            canBeEdited = admin?.canBeEdited == true,
            rights = admin?.rights?.toState(),
        )
    }

    /** Контакты и результаты поиска, которых ещё нет в чате; при неопределённом статусе кандидат остаётся. */
    suspend fun addCandidates(chatId: Long, query: String): List<UserCandidate> = coroutineScope {
        val q = query.trim().removePrefix("@")
        val me = runCatching { client.getMe().getOrThrow().id }.getOrDefault(0L)
        val ids = LinkedHashSet<Long>()
        if (q.isEmpty()) {
            runCatching { client.getContacts().getOrThrow().userIds.toList() }
                .getOrDefault(emptyList())
                .forEach { ids += it }
        } else {
            val contactIds = async {
                runCatching { client.searchContacts(query = q, limit = 20).getOrThrow().userIds.toList() }
                    .getOrDefault(emptyList())
            }
            val chatIds = async {
                runCatching { client.searchChats(query = q, typeFilter = null, limit = 20).getOrThrow().chatIds.toList() }
                    .getOrDefault(emptyList())
            }
            val publicIds = async {
                runCatching { client.searchPublicChats(query = q, typeFilter = null).getOrThrow().chatIds.toList() }
                    .getOrDefault(emptyList())
            }
            contactIds.await().forEach { ids += it }
            (chatIds.await() + publicIds.await()).forEach { id ->
                val type = runCatching { client.getChat(chatId = id).getOrThrow().type }.getOrNull()
                if (type is ChatTypePrivate) ids += type.userId
            }
        }
        ids.remove(me)
        val candidates = ids.map { id -> async { toUserCandidate(id) } }.awaitAll().filterNotNull()
        candidates.map { candidate ->
            async {
                val status = runCatching {
                    client.getChatMember(chatId = chatId, memberId = MessageSenderUser(candidate.userId)).getOrThrow().status
                }.getOrNull()
                // null — нет доступа к статусу (например, скрытые участники): решает сервер при добавлении.
                if (status == null || status is ChatMemberStatusLeft) candidate else null
            }
        }.awaitAll().filterNotNull().take(50)
    }

    private suspend fun toUserCandidate(userId: Long): UserCandidate? {
        val user = runCatching { client.getUser(userId = userId).getOrThrow() }.getOrNull() ?: return null
        if (user.type is UserTypeDeleted) return null
        val username = user.usernames?.activeUsernames?.firstOrNull()
        val name = "${user.firstName} ${user.lastName}".trim().ifEmpty { username ?: "Пользователь" }
        return UserCandidate(userId, name, username, user.profilePhoto?.small?.id)
    }

    /** Добавляет пользователей и возвращает тех, кого добавить не удалось. */
    suspend fun addMembers(chatId: Long, userIds: List<Long>): List<AddMemberFailure> {
        if (userIds.isEmpty()) return emptyList()
        val kind = client.getChat(chatId = chatId).getOrThrow().typeKind()
        val failures = mutableListOf<AddMemberFailure>()
        if ((kind == ManagedChatKind.SUPERGROUP || kind == ManagedChatKind.CHANNEL) && userIds.size > 1) {
            val result = client.addChatMembers(chatId = chatId, userIds = userIds.toLongArray()).getOrThrow()
            result.failedToAddMembers.forEach { failure ->
                failures += AddMemberFailure(failure.userId, userName(failure.userId), failureReason(failure))
            }
        } else {
            for (id in userIds) {
                try {
                    val result = client.addChatMember(chatId = chatId, userId = id, forwardLimit = 0).getOrThrow()
                    result.failedToAddMembers.forEach { failure ->
                        failures += AddMemberFailure(failure.userId, userName(failure.userId), failureReason(failure))
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures += AddMemberFailure(id, userName(id), friendlyAddError(e.message))
                }
            }
        }
        return failures
    }

    private fun failureReason(failure: FailedToAddMember): String = when {
        failure.premiumWouldAllowInvite -> "Нужен Telegram Premium, чтобы пригласить"
        failure.premiumRequiredToSendMessages -> "Пользователь принимает сообщения только с Premium"
        else -> "Не удалось добавить"
    }

    private fun friendlyAddError(message: String?): String = when {
        message == null -> "Не удалось добавить"
        message.contains("already", ignoreCase = true) -> "Уже состоит в чате"
        message.contains("privacy", ignoreCase = true) -> "Пользователь запретил добавлять себя в группы"
        else -> message
    }

    suspend fun banMember(chatId: Long, userId: Long, bannedUntilDate: Int, revokeMessages: Boolean) {
        client.banChatMember(
            chatId = chatId,
            memberId = MessageSenderUser(userId),
            bannedUntilDate = bannedUntilDate,
            revokeMessages = revokeMessages,
        ).getOrThrow()
    }

    /** Разбан: снятие статуса Banned переводит пользователя в Left. */
    suspend fun unbanMember(chatId: Long, userId: Long) {
        client.setChatMemberStatus(
            chatId = chatId,
            memberId = MessageSenderUser(userId),
            status = ChatMemberStatusLeft(),
        ).getOrThrow()
    }

    suspend fun setAdministrator(chatId: Long, userId: Long, rights: AdminRightsState) {
        val kind = client.getChat(chatId = chatId).getOrThrow().typeKind()
        client.setChatMemberStatus(
            chatId = chatId,
            memberId = MessageSenderUser(userId),
            status = ChatMemberStatusAdministrator(canBeEdited = true, rights = rights.toDto(kind)),
        ).getOrThrow()
    }

    suspend fun demoteMember(chatId: Long, userId: Long) {
        client.setChatMemberStatus(
            chatId = chatId,
            memberId = MessageSenderUser(userId),
            status = ChatMemberStatusMember(memberUntilDate = 0),
        ).getOrThrow()
    }

    /** Удаляет все сообщения участника [userId] в этом чате (право администратора). */
    suspend fun deleteMessagesBySender(chatId: Long, userId: Long) {
        client.deleteChatMessagesBySender(
            chatId = chatId,
            senderId = MessageSenderUser(userId),
        ).getOrThrow()
    }

    /** Передаёт владение чатом другому пользователю; [password] — облачный пароль (пусто, если не задан). */
    suspend fun transferOwnership(chatId: Long, userId: Long, password: String) {
        client.transferChatOwnership(chatId = chatId, userId = userId, password = password).getOrThrow()
    }

    /** Преобразует базовую группу в супергруппу (необратимо, требуется владение). */
    suspend fun upgradeBasicGroupToSupergroup(chatId: Long) {
        client.upgradeBasicGroupChatToSupergroupChat(chatId = chatId).getOrThrow()
    }

    /** Мут в супергруппе: Restricted со всеми запрещёнными правами; снятие — обычный Member. */
    suspend fun setMuted(chatId: Long, userId: Long, muted: Boolean) {
        val status = if (muted) {
            ChatMemberStatusRestricted(
                isMember = true,
                restrictedUntilDate = 0,
                permissions = mutedPermissions,
            )
        } else {
            ChatMemberStatusMember(memberUntilDate = 0)
        }
        client.setChatMemberStatus(
            chatId = chatId,
            memberId = MessageSenderUser(userId),
            status = status,
        ).getOrThrow()
    }

    companion object {
        fun formatAutoDelete(seconds: Int): String = when {
            seconds <= 0 -> "Выкл."
            seconds < 604_800 -> "1 день"
            seconds < 2_678_400 -> "1 нед."
            else -> "1 мес."
        }

        fun formatDelay(seconds: Int): String = when {
            seconds <= 0 -> "Выкл."
            seconds < 60 -> "$seconds с"
            seconds < 3600 -> "${seconds / 60} мин"
            else -> "${seconds / 3600} ч"
        }
    }
}
