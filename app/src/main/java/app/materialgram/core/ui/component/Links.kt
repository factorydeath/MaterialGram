package app.materialgram.core.ui.component

import androidx.core.net.toUri

import app.materialgram.core.i18n.tr
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

/** Открывает ссылку так, как выбрано в настройках: во встроенном браузере или во внешнем приложении. */
val LocalOpenLink = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Открывает профиль по @username (без «@»): ищет пользователя или публичный чат в Telegram. */
val LocalOpenUsername = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Нажатие на #хэштег в тексте: получает тег вместе с «#» и открывает поиск по нему. */
val LocalOpenHashtag = staticCompositionLocalOf<(String) -> Unit> { {} }

private val UrlPattern = Regex(
    """(?<![\p{L}\p{N}_@./-])(?:https?://|www\.|tg://|tg:(?=[a-z_]+\?)|(?:t|telegram)\.me/)[^\s<>"']+""",
    RegexOption.IGNORE_CASE,
)
// Адрес без схемы и без www: example.com, site.ru/path, shop.com.ua?x=1. Домены только с известной зоной,
// чтобы не превращать в ссылки имена файлов и опечатки без пробела («конец.Начало»).
private val BareDomainPattern = Regex(
    """(?<![\p{L}\p{N}_@./:%-])(?:[\p{L}\p{N}](?:[\p{L}\p{N}-]{0,61}[\p{L}\p{N}])?\.)+""" +
        """(?:com|org|net|edu|gov|info|biz|io|me|app|dev|co|ru|ua|by|kz|su|рф|укр|xyz|online|site|tech|store|shop|club|top|pro|ai|tv|fm|gg|ly|cc|uk|de|fr|eu|cn|jp|link|live|news|blog|cloud|space|website|page|wiki|dog)""" +
        """(?![\p{L}\p{N}-])(?::\d{1,5})?(?:[/?#][^\s<>"']*)?""",
    RegexOption.IGNORE_CASE,
)
private val EmailPattern = Regex(
    """(?<![\p{L}\p{N}_.@+%-])[A-Za-z0-9._%+-]+@(?:[A-Za-z0-9-]+\.)+[A-Za-z]{2,}(?![\p{L}\p{N}@-])""",
)
// @username: 5–32 символа, начинается с буквы. Не трогаем адреса почты (user@host) и куски ссылок.
private val MentionPattern = Regex("""(?<![\p{L}\p{N}_@./])@([A-Za-z][A-Za-z0-9_]{3,31})(?![A-Za-z0-9_])""")
// #тег: буквы, цифры и «_», не чисто из цифр; не трогаем якоря внутри ссылок (…/page#top) и слова вида a#b.
private val HashtagPattern = Regex("""(?<![\p{L}\p{N}_&/#])#([\p{L}\p{N}_]{1,64})(?![\p{L}\p{N}_])""")
// /команда или /команда@bot в сообщениях ботов и групп.
private val BotCommandPattern = Regex("""(?<![\p{L}\p{N}_/:-])(/[A-Za-z][A-Za-z0-9_]{0,63}(?:@[A-Za-z][A-Za-z0-9_]{3,31})?)(?![\p{L}\p{N}_/])""")
private val SchemePattern = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
private const val TrailingPunctuation = ".,;:!?)]}»\u2026"

/** Убирает знаки препинания в конце ссылки; закрывающую скобку — только если она без пары (иначе ломаются ссылки вида …/Foo_(bar)). */
private fun trimUrlEnd(raw: String): String {
    var url = raw
    while (url.isNotEmpty() && url.last() in TrailingPunctuation) {
        if (url.last() == ')' && url.count { it == '(' } >= url.count { it == ')' }) break
        url = url.dropLast(1)
    }
    return url
}

/** Ссылка, спрятанная за текстом сообщения (TextUrl из Telegram): диапазон символов и адрес. */
data class LinkSpan(val offset: Int, val length: Int, val url: String)

enum class StyleKind { BOLD, ITALIC, UNDERLINE, STRIKETHROUGH, CODE, SPOILER, QUOTE }

/** Форматирование фрагмента текста из Telegram (жирный, курсив, код, спойлер и др.). */
data class StyleSpan(val offset: Int, val length: Int, val kind: StyleKind)

fun normalizeUrl(raw: String): String {
    val t = raw.trim()
    return if (SchemePattern.containsMatchIn(t)) t else "https://$t"
}

fun isWebUrl(url: String): Boolean =
    url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

/** Ссылки Telegram (t.me, telegram.me, telegram.dog, tg://) разбираются и открываются прямо внутри MaterialGram. */
fun isTelegramUrl(url: String): Boolean {
    val raw = url.trim()
    if (raw.startsWith("tg:", ignoreCase = true)) return true
    val normalized = if (SchemePattern.containsMatchIn(raw)) raw else "https://$raw"
    val host = runCatching { normalized.toUri().host }.getOrNull()?.lowercase() ?: return false
    return host == "t.me" || host.endsWith(".t.me") ||
        host == "telegram.me" || host.endsWith(".telegram.me") ||
        host == "telegram.dog" || host.endsWith(".telegram.dog")
}

/** HTTP без шифрования Android 9+ всё равно блокирует, поэтому поднимаем до HTTPS. */
fun httpsOnly(url: String): String =
    if (url.startsWith("http://", ignoreCase = true)) "https://" + url.substring(7) else url

/** Схемы, которые разрешено передавать внешним приложениям. Всё остальное (intent:, file:, content: и т.п.) блокируется. */
private val AllowedExternalSchemes = setOf("https", "tel", "mailto", "geo", "tg")

/** Проверка ссылки перед startActivity: защищает от intent-redirect и произвольных схем. */
fun isAllowedExternalUrl(url: String): Boolean {
    val uri = runCatching { url.trim().toUri() }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT) ?: return false
    if (scheme !in AllowedExternalSchemes) return false
    return when (scheme) {
        "https" -> !uri.host.isNullOrBlank()
        // У специальных схем адрес лежит в schemeSpecificPart, host обычно пуст.
        "tel", "mailto", "geo" -> !uri.schemeSpecificPart.isNullOrBlank()
        "tg" -> !uri.schemeSpecificPart.isNullOrBlank() || !uri.host.isNullOrBlank()
        else -> false
    }
}

/**
 * Открывает ссылку во внешнем приложении. Разрешены только известные безопасные схемы:
 * https, tel, mailto, geo и tg. Ссылки с другими схемами не запускаются.
 */
fun openExternally(context: Context, url: String) {
    val clean = url.trim()
    if (!isAllowedExternalUrl(clean)) {
        Toast.makeText(context, tr("Ссылка заблокирована: недопустимая схема"), Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, clean.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, tr("Нет приложения для открытия ссылки"), Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, tr("Нет приложения для открытия ссылки"), Toast.LENGTH_SHORT).show()
    }
}

private class LinkToken(
    val start: Int,
    val end: Int,
    val value: String,
    val mention: Boolean,
    val emojiId: Long = 0L,
    val hashtag: Boolean = false,
    val command: Boolean = false,
)

private fun overlaps(tokens: List<LinkToken>, from: Int, to: Int, start: Int, end: Int): Boolean =
    (from until to).any { start < tokens[it].end && end > tokens[it].start }

private data class TokenKey(val text: String, val emojis: List<CustomEmojiSpan>, val links: List<LinkSpan>)

// Разбор текста — три-четыре regex по всему сообщению; на прокрутке повторять его для уже виденных
// сообщений незачем.
private val tokenCache = android.util.LruCache<TokenKey, List<LinkToken>>(512)

private fun tokenize(text: String, emojis: List<CustomEmojiSpan>, links: List<LinkSpan>): List<LinkToken> {
    val key = TokenKey(text, emojis, links)
    tokenCache.get(key)?.let { return it }
    // Без этих символов ссылок, почты и @юзернеймов в тексте быть не может — тяжёлые regex пропускаем.
    val hasDot = text.indexOf('.') >= 0
    val hasColon = text.indexOf(':') >= 0
    val hasAt = text.indexOf('@') >= 0
    val tokens = ArrayList<LinkToken>()
    // Ссылки, заданные самим Telegram («слово» со спрятанным адресом), важнее всего найденного по тексту.
    for (l in links) {
        val end = l.offset + l.length
        if (l.length <= 0 || l.offset < 0 || end > text.length || l.url.isBlank()) continue
        if (overlaps(tokens, 0, tokens.size, l.offset, end)) continue
        tokens += LinkToken(l.offset, end, l.url, mention = false)
    }
    val explicitCount = tokens.size
    // Адреса в тексте: с схемой/www, затем почта, затем домены без схемы.
    if (hasColon || hasDot) for (match in UrlPattern.findAll(text)) {
        val url = trimUrlEnd(match.value)
        if (url.length < 4) continue
        val start = match.range.first
        if (overlaps(tokens, 0, tokens.size, start, start + url.length)) continue
        tokens += LinkToken(start, start + url.length, url, mention = false)
    }
    if (hasAt) for (match in EmailPattern.findAll(text)) {
        val start = match.range.first
        val end = match.range.last + 1
        if (overlaps(tokens, 0, tokens.size, start, end)) continue
        tokens += LinkToken(start, end, "mailto:" + match.value, mention = false)
    }
    if (hasDot) for (match in BareDomainPattern.findAll(text)) {
        val url = trimUrlEnd(match.value)
        if (url.length < 4) continue
        val start = match.range.first
        if (overlaps(tokens, 0, tokens.size, start, start + url.length)) continue
        tokens += LinkToken(start, start + url.length, url, mention = false)
    }
    val urlCount = tokens.size
    if (hasAt) for (match in MentionPattern.findAll(text)) {
        val start = match.range.first
        // @ внутри ссылки (например, t.me/@name) — это часть ссылки, не отдельный юзернейм.
        if (overlaps(tokens, 0, urlCount, start, start + 1)) continue
        tokens += LinkToken(start, match.range.last + 1, match.groupValues[1], mention = true)
    }
    if (text.indexOf('#') >= 0) for (match in HashtagPattern.findAll(text)) {
        val start = match.range.first
        val end = match.range.last + 1
        if (match.groupValues[1].all { it.isDigit() }) continue
        if (overlaps(tokens, 0, tokens.size, start, end)) continue
        tokens += LinkToken(start, end, match.value, mention = false, hashtag = true)
    }
    if (text.indexOf('/') >= 0) for (match in BotCommandPattern.findAll(text)) {
        val start = match.range.first
        val end = match.range.last + 1
        if (overlaps(tokens, 0, tokens.size, start, end)) continue
        tokens += LinkToken(start, end, match.groupValues[1], mention = false, command = true)
    }
    val textTokens = tokens.size
    for (e in emojis) {
        val end = e.offset + e.length
        if (e.length <= 0 || e.offset < 0 || end > text.length) continue
        if (overlaps(tokens, 0, textTokens, e.offset, end)) continue
        tokens += LinkToken(e.offset, end, "", mention = false, emojiId = e.id)
    }
    tokens.sortBy { it.start }
    tokenCache.put(key, tokens)
    return tokens
}

/** Текст сообщения, в котором ссылки, @юзернеймы, команды, спойлеры и форматирование кликабельны и стилизованы. */
@Composable
fun rememberLinkified(
    text: String,
    linkColor: Color,
    onOpen: (String) -> Unit,
    onMention: (String) -> Unit = {},
    onHashtag: (String) -> Unit = LocalOpenHashtag.current,
    onCommand: (String) -> Unit = {},
    emojis: List<CustomEmojiSpan> = emptyList(),
    links: List<LinkSpan> = emptyList(),
    styles: List<StyleSpan> = emptyList(),
    spoilerRevealed: Boolean = false,
    onToggleSpoiler: () -> Unit = {},
    textColor: Color = Color.Unspecified,
): AnnotatedString {
    val currentOpen by rememberUpdatedState(onOpen)
    val currentMention by rememberUpdatedState(onMention)
    val currentHashtag by rememberUpdatedState(onHashtag)
    val currentCommand by rememberUpdatedState(onCommand)
    val currentToggleSpoiler by rememberUpdatedState(onToggleSpoiler)
    val tokens = remember(text, emojis, links) { tokenize(text, emojis, links) }
    val toneBase = if (textColor != Color.Unspecified) textColor else linkColor
    return remember(text, linkColor, toneBase, tokens, styles, spoilerRevealed) {
        val spoilerRanges = if (!spoilerRevealed) {
            styles.asSequence()
                .filter { it.kind == StyleKind.SPOILER }
                .map { s ->
                    val start = s.offset.coerceIn(0, text.length)
                    val end = (s.offset + s.length).coerceIn(start, text.length)
                    start to end
                }
                .filter { (a, b) -> a < b }
                .toList()
        } else emptyList()

        fun hiddenBySpoiler(start: Int, end: Int): Boolean =
            spoilerRanges.any { (a, b) -> start < b && end > a }

        buildAnnotatedString {
            var cursor = 0
            for (t in tokens) {
                if (t.start < cursor) continue
                append(text.substring(cursor, t.start))
                val masked = !spoilerRevealed && t.emojiId == 0L && hiddenBySpoiler(t.start, t.end)
                if (t.emojiId != 0L) {
                    appendInlineContent(customEmojiKey(t.emojiId), text.substring(t.start, t.end))
                } else if (masked) {
                    // Ссылка/упоминание внутри закрытого спойлера: не светим цветом и при тапе открываем спойлер.
                    append(text.substring(t.start, t.end))
                } else if (t.command) {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "command",
                            styles = TextLinkStyles(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium)),
                            linkInteractionListener = { currentCommand(t.value) },
                        ),
                    ) { append(text.substring(t.start, t.end)) }
                } else if (t.hashtag) {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "hashtag",
                            styles = TextLinkStyles(SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold)),
                            linkInteractionListener = { currentHashtag(t.value) },
                        ),
                    ) { append(text.substring(t.start, t.end)) }
                } else if (t.mention) {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "mention",
                            styles = TextLinkStyles(SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold)),
                            linkInteractionListener = { currentMention(t.value) },
                        ),
                    ) { append(text.substring(t.start, t.end)) }
                } else {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "url",
                            styles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                            linkInteractionListener = { currentOpen(t.value) },
                        ),
                    ) { append(text.substring(t.start, t.end)) }
                }
                cursor = t.end
            }
            append(text.substring(cursor))
            for (s in styles) {
                val start = s.offset.coerceIn(0, text.length)
                val end = (s.offset + s.length).coerceIn(start, text.length)
                if (start >= end) continue
                when (s.kind) {
                    StyleKind.BOLD -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
                    StyleKind.ITALIC -> addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, end)
                    StyleKind.UNDERLINE -> addStyle(SpanStyle(textDecoration = TextDecoration.Underline), start, end)
                    StyleKind.STRIKETHROUGH -> addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, end)
                    StyleKind.CODE -> addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = toneBase.copy(alpha = 0.12f),
                        ),
                        start,
                        end,
                    )
                    StyleKind.QUOTE -> addStyle(
                        SpanStyle(background = toneBase.copy(alpha = 0.08f)),
                        start,
                        end,
                    )
                    StyleKind.SPOILER -> {
                        if (!spoilerRevealed) {
                            addStyle(
                                SpanStyle(color = Color.Transparent, background = toneBase.copy(alpha = 0.24f)),
                                start,
                                end,
                            )
                        } else {
                            addStyle(SpanStyle(background = toneBase.copy(alpha = 0.09f)), start, end)
                        }
                        addLink(
                            LinkAnnotation.Clickable(
                                tag = "spoiler",
                                linkInteractionListener = { currentToggleSpoiler() },
                            ),
                            start,
                            end,
                        )
                    }
                }
            }
        }
    }
}
