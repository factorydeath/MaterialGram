package app.materialgram.core.telegram

import dev.g000sha256.tdl.TdlClient

sealed interface TgLinkResult {
    data class OpenChat(val chatId: Long, val messageId: Long = 0L, val topicId: Int = 0) : TgLinkResult
    data class OpenProfile(val chatId: Long) : TgLinkResult
    data class OpenStory(val chatId: Long, val storyId: Int) : TgLinkResult
    data class OpenInstantView(val url: String) : TgLinkResult
    data class OpenUpgradedGift(val slug: String) : TgLinkResult
    data class OpenUrl(val url: String) : TgLinkResult
    /** Приглашение в чат, где мы ещё не состоим: перед вступлением спрашиваем пользователя. */
    data class JoinInvite(val url: String, val title: String) : TgLinkResult
    /** t.me/бот/приложение или главное приложение бота: [shortName] == null — главное. */
    data class MiniApp(
        val chatId: Long,
        val botUserId: Long,
        val botName: String,
        val shortName: String?,
        val startParameter: String,
    ) : TgLinkResult
    data object Failed : TgLinkResult
}

/** Передай сюда сам TdlClient (поле client внутри TelegramClient). */
class TgLinkHandler(private val tdl: TdlClient) {
    // t.me, telegram.me, telegram.dog и tg://: ссылки на чаты, каналы, сообщения, истории и приглашения.
    private val tme = Regex("""^(?:https?://)?(?:www\.)?(?:[a-z0-9-]+\.)?(?:t\.me|telegram\.me|telegram\.dog)/.+""", RegexOption.IGNORE_CASE)

    fun isTgLink(url: String): Boolean {
        val raw = url.trim()
        return tme.matches(raw) || raw.startsWith("tg:", ignoreCase = true)
    }

    suspend fun resolve(url: String): TgLinkResult {
        val cleaned = url.trim()
        return if (isTgLink(cleaned)) tdl.resolveInternalLink(cleaned) else TgLinkResult.OpenUrl(cleaned)
    }
}
