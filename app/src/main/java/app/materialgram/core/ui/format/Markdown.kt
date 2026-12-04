package app.materialgram.core.ui.format

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.LocalOpenLink

/**
 * Разметка списка изменений из GitHub Releases. Поддерживается тот Markdown,
 * который реально встречается в описаниях релизов: заголовки, списки, ссылки,
 * жирный/курсив/зачёркнутый текст, код, цитаты и простые таблицы.
 */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Bullet(
        val text: String,
        val depth: Int = 0,
        /** Для задач GitHub (`- [x]`): null — обычный пункт, true/false — чекбокс. */
        val checked: Boolean? = null,
    ) : MarkdownBlock
    data class Numbered(val number: String, val text: String, val depth: Int = 0) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class Code(val text: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

private val HeadingPattern = Regex("""^(#{1,6})\s+(.+?)\s*#*\s*$""")
private val BulletPattern = Regex("""^(\s*)[-*+]\s+(.*)$""")
private val NumberedPattern = Regex("""^(\s*)(\d{1,3})[.)]\s+(.*)$""")
private val TaskPattern = Regex("""^\[([ xX])]\s+(.*)$""")
private val FencePattern = Regex("""^\s*(`{3,}|~{3,})""")
private val DividerPattern = Regex("""^\s*((\*\s*){3,}|(-\s*){3,}|(_\s*){3,})$""")
private val StandaloneHtmlTag = Regex("""^</?[A-Za-z][A-Za-z0-9-]*(?:\s[^<>]*)?/?>$""")
private val BareUrl = Regex("""(?i)(?:https?://|www\.|tg://|mailto:)[^\s<>"']+""")

/** Разбирает Markdown на блоки, чтобы отрисовать его без «сырых» маркеров. */
fun parseMarkdown(source: String): List<MarkdownBlock> {
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').lines()
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = mutableListOf<String>()
    var i = 0

    fun flushParagraph() {
        if (paragraph.isEmpty()) return
        val text = paragraph.joinToString(" ").trim()
        paragraph.clear()
        if (text.isNotEmpty()) blocks += MarkdownBlock.Paragraph(text)
    }

    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        when {
            trimmed.isEmpty() -> {
                flushParagraph()
                i++
            }

            trimmed.startsWith("<!--") -> {
                flushParagraph()
                while (i < lines.size && !lines[i].contains("-->")) i++
                i++
            }

            FencePattern.containsMatchIn(trimmed) -> {
                flushParagraph()
                val fence = FencePattern.find(trimmed)?.groupValues?.get(1).orEmpty()
                val marker = fence.take(1)
                val code = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith(fence)) {
                    code += lines[i]
                    i++
                }
                if (i < lines.size) i++
                blocks += MarkdownBlock.Code(code.joinToString("\n"))
            }

            isTableStart(lines, i) -> {
                flushParagraph()
                val headers = splitTableRow(lines[i])
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val rowLine = lines[i]
                    if (rowLine.isBlank() || '|' !in rowLine) break
                    rows += splitTableRow(rowLine)
                    i++
                }
                blocks += MarkdownBlock.Table(headers, rows)
            }

            HeadingPattern.matches(trimmed) -> {
                flushParagraph()
                val match = HeadingPattern.find(trimmed)!!
                blocks += MarkdownBlock.Heading(
                    level = match.groupValues[1].length,
                    text = match.groupValues[2].trim(),
                )
                i++
            }

            DividerPattern.matches(trimmed) -> {
                flushParagraph()
                blocks += MarkdownBlock.Divider
                i++
            }

            trimmed.startsWith(">") -> {
                flushParagraph()
                val quote = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quote += lines[i].trim().removePrefix(">").trimStart()
                    i++
                }
                blocks += MarkdownBlock.Quote(quote.joinToString(" ").trim())
            }

            BulletPattern.matches(raw) -> {
                flushParagraph()
                val match = BulletPattern.find(raw)!!
                val indent = match.groupValues[1].replace("\t", "    ").length
                var text = match.groupValues[2].trim()
                var checked: Boolean? = null
                TaskPattern.find(text)?.let { task ->
                    checked = task.groupValues[1].equals("x", ignoreCase = true)
                    text = task.groupValues[2]
                }
                blocks += MarkdownBlock.Bullet(text, depth = (indent / 2).coerceAtMost(4), checked = checked)
                i++
            }

            NumberedPattern.matches(raw) -> {
                flushParagraph()
                val match = NumberedPattern.find(raw)!!
                val indent = match.groupValues[1].replace("\t", "    ").length
                blocks += MarkdownBlock.Numbered(
                    number = match.groupValues[2],
                    text = match.groupValues[3].trim(),
                    depth = (indent / 2).coerceAtMost(4),
                )
                i++
            }

            StandaloneHtmlTag.matches(trimmed) -> {
                flushParagraph()
                i++
            }

            else -> {
                paragraph += trimmed
                i++
            }
        }
    }
    flushParagraph()
    return blocks
}

private fun isTableStart(lines: List<String>, index: Int): Boolean {
    if (index + 1 >= lines.size) return false
    val header = lines[index]
    val separator = lines[index + 1]
    if ('|' !in header || '|' !in separator) return false
    val cells = separator.trim().trim('|').split('|')
    return cells.isNotEmpty() && cells.all { cell ->
        val c = cell.trim()
        c.isNotEmpty() && '-' in c && c.all { it == '-' || it == ':' || it.isWhitespace() }
    }
}

private fun splitTableRow(line: String): List<String> =
    line.trim().trim('|').split('|').map { it.trim() }

/**
 * Отрисовывает список изменений с форматированием. Ссылки открываются через
 * [LocalOpenLink], поэтому работают и во встроенном браузере приложения.
 */
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    bodyStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val quoteColor = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val onOpenLink = LocalOpenLink.current

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (block in blocks) {
            when (block) {
                is MarkdownBlock.Heading -> {
                    if (block.text.isBlank()) continue
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    InlineMarkdown(
                        text = block.text,
                        style = style,
                        fontWeight = FontWeight.SemiBold,
                        linkColor = linkColor,
                        codeBackground = codeBackground,
                        onOpenLink = onOpenLink,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    if (block.text.isBlank()) continue
                    InlineMarkdown(
                        text = block.text,
                        style = bodyStyle,
                        linkColor = linkColor,
                        codeBackground = codeBackground,
                        onOpenLink = onOpenLink,
                    )
                }

                is MarkdownBlock.Bullet -> {
                    if (block.text.isBlank()) continue
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = (block.depth * 16).dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            when (block.checked) {
                                true -> "☑"
                                false -> "☐"
                                null -> "•"
                            },
                            style = bodyStyle,
                            color = if (block.checked == null) linkColor else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(18.dp),
                        )
                        InlineMarkdown(
                            text = block.text,
                            style = bodyStyle,
                            linkColor = linkColor,
                            codeBackground = codeBackground,
                            onOpenLink = onOpenLink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Numbered -> {
                    if (block.text.isBlank()) continue
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = (block.depth * 16).dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            "${block.number}.",
                            style = bodyStyle,
                            color = linkColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(24.dp),
                        )
                        InlineMarkdown(
                            text = block.text,
                            style = bodyStyle,
                            linkColor = linkColor,
                            codeBackground = codeBackground,
                            onOpenLink = onOpenLink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Quote -> {
                    if (block.text.isBlank()) continue
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(quoteColor.copy(alpha = 0.45f), RoundedCornerShape(2.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        InlineMarkdown(
                            text = block.text,
                            style = bodyStyle,
                            color = muted,
                            linkColor = linkColor,
                            codeBackground = codeBackground,
                            onOpenLink = onOpenLink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Code -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = codeBackground,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                block.text,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            )
                        }
                    }
                }

                MarkdownBlock.Divider -> HorizontalDivider(
                    Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                is MarkdownBlock.Table -> {
                    if (block.headers.isEmpty() && block.rows.isEmpty()) continue
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (block.headers.isNotEmpty()) {
                                TableRow(block.headers, bodyStyle, header = true, linkColor, codeBackground, onOpenLink)
                            }
                            block.rows.forEach { row ->
                                TableRow(row, bodyStyle, header = false, linkColor, codeBackground, onOpenLink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    style: TextStyle,
    header: Boolean,
    linkColor: Color,
    codeBackground: Color,
    onOpenLink: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.forEachIndexed { index, cell ->
            if (cell.isBlank()) {
                Spacer(Modifier.weight(1f))
            } else {
                InlineMarkdown(
                    text = cell,
                    style = style,
                    fontWeight = if (header) FontWeight.SemiBold else null,
                    linkColor = linkColor,
                    codeBackground = codeBackground,
                    onOpenLink = onOpenLink,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun InlineMarkdown(
    text: String,
    style: TextStyle,
    linkColor: Color,
    codeBackground: Color,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
) {
    val annotated = remember(text, linkColor, codeBackground, onOpenLink) {
        buildMarkdownAnnotated(text, linkColor, codeBackground, onOpenLink)
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
    )
}

private fun buildMarkdownAnnotated(
    text: String,
    linkColor: Color,
    codeBackground: Color,
    onOpenLink: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    appendInlineMarkdown(
        text = text,
        base = SpanStyle(),
        linkColor = linkColor,
        codeBackground = codeBackground,
        onOpenLink = onOpenLink,
        allowLinks = true,
    )
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    base: SpanStyle,
    linkColor: Color,
    codeBackground: Color,
    onOpenLink: (String) -> Unit,
    allowLinks: Boolean,
) {
    var i = 0
    val plain = StringBuilder()

    fun flush() {
        if (plain.isEmpty()) return
        withStyle(base) { append(plain.toString()) }
        plain.clear()
    }

    fun appendStyled(value: String, extra: SpanStyle) {
        flush()
        withStyle(base + extra) { append(value) }
    }

    fun appendLink(label: String, rawUrl: String) {
        flush()
        val url = normalizeMarkdownUrl(rawUrl)
        val shown = label.ifBlank { rawUrl }
        if (url.isBlank()) {
            withStyle(base) { append(shown) }
            return
        }
        withLink(
            LinkAnnotation.Clickable(
                tag = url,
                styles = TextLinkStyles(
                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                ),
                linkInteractionListener = { onOpenLink(url) },
            ),
        ) {
            withStyle(base) { append(shown) }
        }
    }

    while (i < text.length) {
        val ch = text[i]
        val next = text.getOrNull(i + 1)

        // Экранированные символы: \[, \*, \_ и т. п.
        if (ch == '\\' && next != null && next in "\\`*_{}[]()#+-.!~|>") {
            plain.append(next)
            i += 2
            continue
        }

        // Код в обратных кавычках.
        if (ch == '`') {
            var ticks = 1
            while (text.getOrNull(i + ticks) == '`') ticks++
            val marker = "`".repeat(ticks)
            val close = text.indexOf(marker, startIndex = i + ticks)
            if (close > i + ticks) {
                appendStyled(
                    text.substring(i + ticks, close).trim(),
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground),
                )
                i = close + ticks
                continue
            }
        }

        // Картинка: !alt(url) — показываем alt как ссылку, сами изображения в списке изменений не грузим.
        if (ch == '!' && next == '[' && allowLinks) {
            val link = parseInlineLink(text, i + 1)
            if (link != null) {
                appendLink(link.label.ifBlank { link.url }, link.url)
                i = link.end
                continue
            }
        }

        // Обычная ссылка [текст](адрес).
        if (ch == '[' && allowLinks) {
            val link = parseInlineLink(text, i)
            if (link != null) {
                appendLink(link.label, link.url)
                i = link.end
                continue
            }
        }

        // Автоссылка <https://…> или <user@example.com>.
        if (ch == '<') {
            val close = text.indexOf('>', i + 1)
            if (close > i) {
                val inner = text.substring(i + 1, close)
                when {
                    inner.startsWith("http://", true) || inner.startsWith("https://", true) ||
                        inner.startsWith("tg://", true) -> {
                        appendLink(inner, inner)
                        i = close + 1
                        continue
                    }
                    inner.startsWith("mailto:", true) -> {
                        appendLink(inner.removePrefix("mailto:").removePrefix("MAILTO:"), "mailto:${inner.substringAfter(':')}")
                        i = close + 1
                        continue
                    }
                    inner.contains('@') && ' ' !in inner -> {
                        appendLink(inner, "mailto:$inner")
                        i = close + 1
                        continue
                    }
                    inner == "br" || inner == "br/" || inner == "br /" -> {
                        flush()
                        append('\n')
                        i = close + 1
                        continue
                    }
                    Regex("""/?[A-Za-z][A-Za-z0-9-]*(?:\s[^<>]*)?/?""").matches(inner) -> {
                        // HTML-тег: не показываем как текст. <br> обработан выше.
                        i = close + 1
                        continue
                    }
                }
            }
        }

        // Жирный **текст** и __текст__.
        if ((ch == '*' || ch == '_') && next == ch) {
            if (ch == '_' && i > 0 && text[i - 1].isLetterOrDigit()) {
                plain.append(ch)
                i++
                continue
            }
            val marker = "$ch$ch"
            val close = text.indexOf(marker, i + 2)
            if (close > i + 2) {
                val inner = text.substring(i + 2, close)
                if (inner.isNotBlank()) {
                    flush()
                    appendInlineMarkdown(
                        inner,
                        base + SpanStyle(fontWeight = FontWeight.Bold),
                        linkColor,
                        codeBackground,
                        onOpenLink,
                        allowLinks,
                    )
                    i = close + 2
                    continue
                }
            }
        }

        // Зачёркнутый ~~текст~~.
        if (ch == '~' && next == '~') {
            val close = text.indexOf("~~", i + 2)
            if (close > i + 2) {
                val inner = text.substring(i + 2, close)
                if (inner.isNotBlank()) {
                    flush()
                    appendInlineMarkdown(
                        inner,
                        base + SpanStyle(textDecoration = TextDecoration.LineThrough),
                        linkColor,
                        codeBackground,
                        onOpenLink,
                        allowLinks,
                    )
                    i = close + 2
                    continue
                }
            }
        }

        // Курсив *текст* и _текст_.
        if (ch == '*' || ch == '_') {
            if (ch == '_' && i > 0 && text[i - 1].isLetterOrDigit()) {
                plain.append(ch)
                i++
                continue
            }
            val close = findItalicClose(text, i + 1, ch)
            if (close > i + 1) {
                val inner = text.substring(i + 1, close)
                if (inner.isNotBlank() && !inner.first().isWhitespace() && !inner.last().isWhitespace()) {
                    flush()
                    appendInlineMarkdown(
                        inner,
                        base + SpanStyle(fontStyle = FontStyle.Italic),
                        linkColor,
                        codeBackground,
                        onOpenLink,
                        allowLinks,
                    )
                    i = close + 1
                    continue
                }
            }
        }

        // Голый URL.
        if (ch == 'h' || ch == 'H' || ch == 'w' || ch == 'W' || ch == 't' || ch == 'T' || ch == 'm' || ch == 'M') {
            val match = BareUrl.matchAt(text, i)
            if (match != null) {
                val rawUrl = trimBareUrlEnd(match.value)
                if (rawUrl.length > 4) {
                    appendLink(rawUrl, rawUrl)
                    i += rawUrl.length
                    continue
                }
            }
        }

        // HTML-сущности &amp; и т. п.
        if (ch == '&') {
            val semicolon = text.indexOf(';', i + 1)
            if (semicolon in (i + 2)..(i + 12)) {
                val entity = text.substring(i, semicolon + 1)
                val decoded = decodeHtmlEntity(entity)
                if (decoded != null) {
                    plain.append(decoded)
                    i = semicolon + 1
                    continue
                }
            }
        }

        plain.append(ch)
        i++
    }
    flush()
}

private data class InlineLink(val label: String, val url: String, val end: Int)

/** Разбирает `[текст](адрес "заголовок")`, корректно пропуская вложенные скобки. */
private fun parseInlineLink(text: String, start: Int): InlineLink? {
    if (text.getOrNull(start) != '[') return null
    var i = start + 1
    var depth = 0
    while (i < text.length) {
        when (text[i]) {
            '\\' -> i += 2
            '[' -> { depth++; i++ }
            ']' -> {
                if (depth == 0) break
                depth--
                i++
            }
            else -> i++
        }
    }
    if (text.getOrNull(i) != ']') return null
    val label = text.substring(start + 1, i)
    if (text.getOrNull(i + 1) != '(') return null
    var j = i + 2
    var parens = 0
    while (j < text.length) {
        when (text[j]) {
            '\\' -> j += 2
            '(' -> { parens++; j++ }
            ')' -> {
                if (parens == 0) break
                parens--
                j++
            }
            else -> j++
        }
    }
    if (j >= text.length) return null
    var url = text.substring(i + 2, j).trim()
    // Необязательный title: url "title" или url 'title'.
    val title = Regex("""^(\S+)\s+["'].*["']$""").find(url)
    if (title != null) url = title.groupValues[1]
    url = url.removeSurrounding("<", ">")
    return InlineLink(label, url, j + 1)
}

private fun findItalicClose(text: String, start: Int, marker: Char): Int {
    var i = start
    while (i < text.length) {
        when (text[i]) {
            '\\' -> i += 2
            marker -> {
                if (text.getOrNull(i + 1) != marker && text.getOrNull(i - 1)?.isWhitespace() != true) return i
                i++
            }
            else -> i++
        }
    }
    return -1
}

private fun normalizeMarkdownUrl(raw: String): String {
    var url = raw.trim().removeSurrounding("<", ">")
    if (url.isEmpty() || url.startsWith("#")) return ""
    url = url.replace("\\(", "(").replace("\\)", ")")
    return when {
        url.startsWith("http://", true) || url.startsWith("https://", true) ||
            url.startsWith("tg://", true) || url.startsWith("mailto:", true) ||
            url.startsWith("tel:", true) -> url
        url.startsWith("www.", true) -> "https://$url"
        else -> ""
    }
}

private fun trimBareUrlEnd(raw: String): String {
    var url = raw
    while (url.isNotEmpty() && url.last() in ".,;:!?)]}»…*~") {
        if (url.last() == ')' && url.count { it == '(' } >= url.count { it == ')' }) break
        url = url.dropLast(1)
    }
    return url
}

private fun decodeHtmlEntity(entity: String): String? {
    if (!entity.startsWith("&") || !entity.endsWith(";")) return null
    val body = entity.substring(1, entity.length - 1)
    return when {
        body.equals("amp", true) -> "&"
        body.equals("lt", true) -> "<"
        body.equals("gt", true) -> ">"
        body.equals("quot", true) -> "\""
        body.equals("apos", true) -> "'"
        body.equals("nbsp", true) -> " "
        body.startsWith("#x", true) -> body.drop(2).toIntOrNull(16)?.toSafeChar()
        body.startsWith("#") -> body.drop(1).toIntOrNull()?.toSafeChar()
        else -> null
    }
}

private fun Int.toSafeChar(): String? =
    if (this in 1..0x10FFFF) runCatching { String(Character.toChars(this)) }.getOrNull() else null

private fun stripInlineMarkdown(text: String): String {
    var s = text
    s = s.replace(Regex("""!\[([^\]]*)]\([^)]*\)""")) { it.groupValues[1] }
    s = s.replace(Regex("""\[([^\]]*)]\((?:[^()]|\([^)]*\))*\)""")) { it.groupValues[1] }
    s = s.replace(Regex("""<((?:https?|tg|mailto):[^>]+)>""")) { it.groupValues[1] }
    s = s.replace(Regex("""(\*\*|__)(.+?)\1""")) { it.groupValues[2] }
    s = s.replace(Regex("""~~(.+?)~~""")) { it.groupValues[1] }
    s = s.replace(Regex("""`([^`]+)`""")) { it.groupValues[1] }
    s = s.replace(Regex("""\*([^*\n]+)\*""")) { it.groupValues[1] }
    s = s.replace(Regex("""(?<![\p{L}\p{N}_])_([^_\n]+)_(?![\p{L}\p{N}_])""")) { it.groupValues[1] }
    s = s.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
    s = s.replace(Regex("""<[^>]+>"""), "")
    s = s.replace(Regex("""\\([\\`*_{}\[\]()#+\-.!~|>])""")) { it.groupValues[1] }
    s = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&apos;", "'").replace("&nbsp;", " ")
    return s
}

/**
 * Текст релиза без разметки — для уведомлений и мест, где форматирование
 * недоступно. Сохраняет структуру абзацев и списков.
 */
fun String.markdownToPlainText(): String {
    if (isBlank()) return ""
    val out = StringBuilder()
    for (block in parseMarkdown(this)) {
        val text = when (block) {
            is MarkdownBlock.Heading -> stripInlineMarkdown(block.text)
            is MarkdownBlock.Paragraph -> stripInlineMarkdown(block.text)
            is MarkdownBlock.Bullet -> "• " + stripInlineMarkdown(block.text)
            is MarkdownBlock.Numbered -> "${block.number}. " + stripInlineMarkdown(block.text)
            is MarkdownBlock.Quote -> stripInlineMarkdown(block.text)
            is MarkdownBlock.Code -> block.text
            is MarkdownBlock.Table -> {
                val header = block.headers.map(::stripInlineMarkdown).filter { it.isNotBlank() }
                val rows = block.rows.map { row -> row.map(::stripInlineMarkdown).filter { it.isNotBlank() }.joinToString(" · ") }
                (listOf(header.joinToString(" · ")) + rows).filter { it.isNotBlank() }.joinToString("\n")
            }
            MarkdownBlock.Divider -> ""
        }.trim()
        if (text.isNotEmpty()) {
            if (out.isNotEmpty()) out.append('\n')
            out.append(text)
        }
    }
    return out.toString().replace(Regex("\n{3,}"), "\n\n").trim()
}
