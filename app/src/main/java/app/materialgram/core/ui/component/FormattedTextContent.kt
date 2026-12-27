package app.materialgram.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.safeForDisplay

/**
 * Текст сообщения с форматированием Telegram.
 *
 * Цитаты — это блочные сущности: их нельзя нарисовать одной полоской через SpanStyle.
 * Поэтому текст делится на строки/блоки, и каждый блок цитаты получает слева вертикальную
 * полосу и лёгкую подложку, как в Telegram. Внутри блоков сохраняются жирный, курсив,
 * подчёркивание, зачёркивание, код, спойлеры, ссылки и премиум-эмодзи.
 */
@Composable
fun FormattedTextContent(
    text: String,
    linkColor: Color,
    onOpen: (String) -> Unit,
    onMention: (String) -> Unit,
    style: TextStyle,
    modifier: Modifier = Modifier,
    onHashtag: (String) -> Unit = LocalOpenHashtag.current,
    onCommand: (String) -> Unit = {},
    emojis: List<CustomEmojiSpan> = emptyList(),
    links: List<LinkSpan> = emptyList(),
    styles: List<StyleSpan> = emptyList(),
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    spoilerRevealed: Boolean = false,
    onToggleSpoiler: () -> Unit = {},
    textColor: Color = Color.Unspecified,
) {
    if (text.isEmpty()) return
    // Чиним битые суррогаты и чрезмерный «zalgo» без изменения длины: смещения сущностей остаются валидными.
    val safeText = remember(text) { safeForDisplay(text) }
    val blocks = remember(safeText, styles) { splitQuoteBlocks(safeText, styles) }
    val quoteColor = if (textColor != Color.Unspecified) textColor else linkColor
    val starInline = rememberTelegramStarInlineMap()
    val allInline = remember(inlineContent, starInline) { inlineContent + starInline }
    Column(modifier) {
        blocks.forEach { block ->
            key(block.start, block.end, block.quoted) {
                val slice = remember(block.start, block.end, safeText) { safeText.substring(block.start, block.end) }
                val blockStyles = remember(block.start, block.end, styles) {
                    styles.sliceStyles(block.start, block.end).filter { it.kind != StyleKind.QUOTE }
                }
                val blockEmojis = remember(block.start, block.end, emojis) {
                    emojis.sliceEmojis(block.start, block.end)
                }
                val blockLinks = remember(block.start, block.end, links) {
                    links.sliceLinks(block.start, block.end)
                }
                val annotated = rememberLinkified(
                    text = slice,
                    linkColor = linkColor,
                    onOpen = onOpen,
                    onMention = onMention,
                    onHashtag = onHashtag,
                    onCommand = onCommand,
                    emojis = blockEmojis,
                    links = blockLinks,
                    styles = blockStyles,
                    spoilerRevealed = spoilerRevealed,
                    onToggleSpoiler = onToggleSpoiler,
                    textColor = textColor,
                )
                val starAnnotated = remember(annotated) { annotated.withTelegramStars() }
                if (block.quoted) {
                    Box(
                        Modifier
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(quoteColor.copy(alpha = 0.06f))
                            .drawBehind {
                                val bar = 3.dp.toPx()
                                drawRoundRect(
                                    color = quoteColor.copy(alpha = 0.55f),
                                    topLeft = Offset.Zero,
                                    size = Size(bar, size.height),
                                    cornerRadius = CornerRadius(bar / 2f),
                                )
                            }
                            .padding(start = 10.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                    ) {
                        BasicText(
                            text = starAnnotated,
                            style = style,
                            inlineContent = allInline,
                        )
                    }
                } else {
                    BasicText(
                        text = starAnnotated,
                        style = style,
                        inlineContent = allInline,
                    )
                }
            }
        }
    }
}

private data class QuoteBlock(val start: Int, val end: Int, val quoted: Boolean)

/**
 * Делит текст на обычные и цитируемые блоки. Границы блоков — по строкам, поэтому
 * многострочная цитата получает одну непрерывную полосу, а не полосу на каждой строке.
 */
private fun splitQuoteBlocks(text: String, styles: List<StyleSpan>): List<QuoteBlock> {
    if (text.isEmpty()) return emptyList()
    val quoteRanges = styles.asSequence()
        .filter { it.kind == StyleKind.QUOTE && it.length > 0 }
        .map { s ->
            val a = s.offset.coerceIn(0, text.length)
            val b = (s.offset + s.length).coerceIn(a, text.length)
            a to b
        }
        .filter { (a, b) -> a < b }
        .toList()
    if (quoteRanges.isEmpty()) return listOf(QuoteBlock(0, text.length, false))

    val blocks = ArrayList<QuoteBlock>()
    var lineStart = 0
    var lineEnd = 0
    var blockStart = 0
    var blockEnd = 0
    var currentQuoted: Boolean? = null

    fun flush() {
        val quoted = currentQuoted ?: return
        if (blockStart < blockEnd) blocks += QuoteBlock(blockStart, blockEnd, quoted)
    }

    var i = 0
    while (i <= text.length) {
        if (i == text.length || text[i] == '\n') {
            lineEnd = i
            val quoted = quoteRanges.any { (a, b) ->
                (a < lineEnd && b > lineStart) || (lineEnd == lineStart && a <= lineStart && b > lineStart)
            }
            if (currentQuoted == null) {
                currentQuoted = quoted
                blockStart = lineStart
                blockEnd = lineEnd
            } else if (quoted != currentQuoted) {
                flush()
                currentQuoted = quoted
                blockStart = lineStart
                blockEnd = lineEnd
            } else {
                blockEnd = lineEnd
            }
            lineStart = i + 1
        }
        i++
    }
    flush()
    return blocks.ifEmpty { listOf(QuoteBlock(0, text.length, false)) }
}

private fun List<StyleSpan>.sliceStyles(start: Int, end: Int): List<StyleSpan> = mapNotNull { s ->
    val a = maxOf(s.offset, start)
    val b = minOf(s.offset + s.length, end)
    if (a < b) StyleSpan(a - start, b - a, s.kind) else null
}

private fun List<CustomEmojiSpan>.sliceEmojis(start: Int, end: Int): List<CustomEmojiSpan> = mapNotNull { e ->
    val a = maxOf(e.offset, start)
    val b = minOf(e.offset + e.length, end)
    if (a < b) CustomEmojiSpan(a - start, b - a, e.id) else null
}

private fun List<LinkSpan>.sliceLinks(start: Int, end: Int): List<LinkSpan> = mapNotNull { l ->
    val a = maxOf(l.offset, start)
    val b = minOf(l.offset + l.length, end)
    if (a < b) LinkSpan(a - start, b - a, l.url) else null
}
