package app.materialgram.core.telegram

import androidx.core.net.toUri

import android.net.Uri
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.ChatTypePrivate
import dev.g000sha256.tdl.dto.InternalLinkTypeBotAddToChannel
import dev.g000sha256.tdl.dto.InternalLinkTypeBotStart
import dev.g000sha256.tdl.dto.InternalLinkTypeBotStartInGroup
import dev.g000sha256.tdl.dto.InternalLinkTypeChatInvite
import dev.g000sha256.tdl.dto.InternalLinkTypeGame
import dev.g000sha256.tdl.dto.InternalLinkTypeInstantView
import dev.g000sha256.tdl.dto.InternalLinkTypeMainWebApp
import dev.g000sha256.tdl.dto.InternalLinkTypeMessage
import dev.g000sha256.tdl.dto.InternalLinkTypePublicChat
import dev.g000sha256.tdl.dto.InternalLinkTypeSavedMessages
import dev.g000sha256.tdl.dto.InternalLinkTypeStory
import dev.g000sha256.tdl.dto.InternalLinkTypeUnknownDeepLink
import dev.g000sha256.tdl.dto.InternalLinkTypeUpgradedGift
import dev.g000sha256.tdl.dto.InternalLinkTypeUserPhoneNumber
import dev.g000sha256.tdl.dto.InternalLinkTypeWebApp
import dev.g000sha256.tdl.dto.MessageTopicForum

internal fun <T> TdlResult<T>.okOrNull(): T? = (this as? TdlResult.Success<T>)?.result

/** Вызывать на самом TdlClient, а не на обёртке TelegramClient. */
suspend fun TdlClient.resolveInternalLink(rawUrl: String): TgLinkResult {
    val url = rawUrl.trim()
    // tg://user?id=12345 — открываем личный чат/профиль пользователя напрямую.
    val parsed = runCatching { url.toUri() }.getOrNull()
    if (parsed != null && parsed.scheme.equals("tg", ignoreCase = true) && parsed.host.equals("user", ignoreCase = true)) {
        val uid = parsed.getQueryParameter("id")?.toLongOrNull()
        if (uid != null && uid > 0L) {
            val chat = createPrivateChat(userId = uid, force = false).okOrNull()
            return if (chat != null) TgLinkResult.OpenProfile(chat.id) else TgLinkResult.Failed
        }
    }

    val type = getInternalLinkType(url).okOrNull() ?: return fallbackPublicChat(url)
    return when (type) {
        is InternalLinkTypePublicChat -> {
            val chat = searchPublicChat(type.chatUsername).okOrNull() ?: return TgLinkResult.Failed
            if (type.openProfile && chat.type is ChatTypePrivate) TgLinkResult.OpenProfile(chat.id)
            else TgLinkResult.OpenChat(chat.id)
        }
        is InternalLinkTypeBotStart -> {
            val chat = searchPublicChat(type.botUsername).okOrNull() ?: return TgLinkResult.Failed
            if (type.autostart && type.startParameter.isNotEmpty()) {
                runCatching {
                    sendBotStartMessage(botUserId = chat.id, chatId = chat.id, parameter = type.startParameter)
                }
            }
            TgLinkResult.OpenChat(chat.id)
        }
        is InternalLinkTypeBotStartInGroup ->
            searchPublicChat(type.botUsername).okOrNull()?.let { TgLinkResult.OpenChat(it.id) } ?: TgLinkResult.Failed
        is InternalLinkTypeBotAddToChannel ->
            searchPublicChat(type.botUsername).okOrNull()?.let { TgLinkResult.OpenChat(it.id) } ?: TgLinkResult.Failed
        is InternalLinkTypeChatInvite -> {
            val info = checkChatInviteLink(url).okOrNull() ?: return TgLinkResult.Failed
            if (info.chatId != 0L) TgLinkResult.OpenChat(info.chatId) else TgLinkResult.JoinInvite(url, info.title)
        }
        is InternalLinkTypeMessage -> {
            val info = getMessageLinkInfo(url).okOrNull() ?: return TgLinkResult.Failed
            if (info.chatId == 0L) TgLinkResult.Failed
            else {
                val topicId = (info.topicId as? MessageTopicForum)?.forumTopicId ?: 0
                TgLinkResult.OpenChat(info.chatId, info.message?.id ?: 0L, topicId)
            }
        }
        is InternalLinkTypeUserPhoneNumber -> {
            val user = searchUserByPhoneNumber(type.phoneNumber, false).okOrNull() ?: return TgLinkResult.Failed
            val chat = createPrivateChat(userId = user.id, force = false).okOrNull() ?: return TgLinkResult.Failed
            if (type.openProfile) TgLinkResult.OpenProfile(chat.id) else TgLinkResult.OpenChat(chat.id)
        }
        is InternalLinkTypeStory -> {
            val chat = searchPublicChat(type.storyPosterUsername).okOrNull() ?: return TgLinkResult.Failed
            TgLinkResult.OpenStory(chat.id, type.storyId)
        }
        is InternalLinkTypeInstantView -> {
            val iv = type.url.ifBlank { type.fallbackUrl }
            if (iv.isNotBlank()) TgLinkResult.OpenInstantView(iv) else TgLinkResult.Failed
        }
        is InternalLinkTypeSavedMessages -> {
            val me = getMe().okOrNull() ?: return TgLinkResult.Failed
            val chat = createPrivateChat(userId = me.id, force = false).okOrNull() ?: return TgLinkResult.Failed
            TgLinkResult.OpenChat(chat.id)
        }
        is InternalLinkTypeGame ->
            searchPublicChat(type.botUsername).okOrNull()?.let { TgLinkResult.OpenChat(it.id) } ?: TgLinkResult.Failed
        is InternalLinkTypeUpgradedGift ->
            if (type.name.isNotBlank()) TgLinkResult.OpenUpgradedGift(type.name) else TgLinkResult.Failed
        is InternalLinkTypeWebApp -> miniAppLink(type.botUsername, type.webAppShortName, type.startParameter)
        is InternalLinkTypeMainWebApp -> miniAppLink(type.botUsername, null, type.startParameter)
        is InternalLinkTypeUnknownDeepLink -> fallbackPublicChat(url)
        else -> fallbackPublicChat(url).takeIf { it !is TgLinkResult.Failed } ?: TgLinkResult.OpenUrl(url)
    }
}

private suspend fun TdlClient.fallbackPublicChat(url: String): TgLinkResult {
    val parsed = runCatching { url.toUri() }.getOrNull() ?: return TgLinkResult.Failed
    // t.me/nft/<slug>
    val segs = parsed.pathSegments.orEmpty()
    if (segs.size >= 2 && segs[0].equals("nft", ignoreCase = true) && segs[1].isNotBlank()) {
        return TgLinkResult.OpenUpgradedGift(segs[1].trim())
    }
    val username = when {
        parsed.scheme.equals("tg", ignoreCase = true) && parsed.host.equals("resolve", ignoreCase = true) ->
            parsed.getQueryParameter("domain")?.trim()
        parsed.scheme.equals("tg", ignoreCase = true) && parsed.host.equals("nft", ignoreCase = true) ->
            parsed.getQueryParameter("slug")?.trim()?.takeIf { it.isNotEmpty() }?.let { return TgLinkResult.OpenUpgradedGift(it) }
        else -> {
            val seg = parsed.pathSegments?.firstOrNull()?.trim().orEmpty()
            val reserved = setOf(
                "joinchat", "c", "s", "socks", "proxy", "addstickers", "addemoji", "addtheme",
                "addlist", "share", "setlanguage", "bg", "boost", "giftcode", "confirmphone",
                "iv", "login", "invoice", "nft", "m",
            )
            seg.takeIf { it.isNotEmpty() && !it.startsWith("+") && it.lowercase() !in reserved }
        }
    }?.removePrefix("@") ?: return TgLinkResult.Failed
    if (username.isEmpty() || username.length < 3 || !username.all { it.isLetterOrDigit() || it == '_' }) {
        return TgLinkResult.Failed
    }
    return searchPublicChat(username).okOrNull()?.let { TgLinkResult.OpenChat(it.id) } ?: TgLinkResult.Failed
}

private suspend fun TdlClient.miniAppLink(botUsername: String, shortName: String?, startParameter: String): TgLinkResult {
    val chat = searchPublicChat(botUsername).okOrNull() ?: return TgLinkResult.Failed
    val botId = (chat.type as? ChatTypePrivate)?.userId ?: return TgLinkResult.Failed
    return TgLinkResult.MiniApp(chat.id, botId, chat.title, shortName, startParameter)
}

/** Вступает в чат по приглашению и возвращает его id (или null, если не вышло). */
suspend fun TdlClient.joinByInvite(url: String): Long? {
    joinChatByInviteLink(url).okOrNull() ?: return null
    return checkChatInviteLink(url).okOrNull()?.chatId?.takeIf { it != 0L }
}
