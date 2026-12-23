package app.materialgram.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import app.materialgram.R

/** Ключ inline-контента для звезды Telegram в тексте. */
const val TelegramStarInlineKey = "tg_star"

private const val InlineContentTag = "androidx.compose.foundation.text.inlineContent"

/** Оригинальная звезда Telegram Stars (золотой градиент из ресурсов Telegram). */
@Composable
fun TelegramStar(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    reaction: Boolean = false,
) {
    Image(
        painter = painterResource(if (reaction) R.drawable.ic_telegram_star_reaction else R.drawable.ic_telegram_star),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

/** Inline-звезда для текста: заменяет эмодзи ⭐/★ на оригинальную иконку Telegram. */
@Composable
fun rememberTelegramStarInlineContent(size: TextUnit = 1.05.em): InlineTextContent {
    return remember(size) {
        InlineTextContent(
            Placeholder(
                width = size,
                height = size,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            ),
        ) {
            TelegramStar(Modifier.fillMaxSize())
        }
    }
}

@Composable
fun rememberTelegramStarInlineMap(): Map<String, InlineTextContent> {
    val star = rememberTelegramStarInlineContent()
    return remember(star) { mapOf(TelegramStarInlineKey to star) }
}

/** Размечает ⭐/⭐️/★ как inline-контент, не меняя длину строки и диапазоны стилей. */
fun AnnotatedString.withTelegramStars(): AnnotatedString {
    val ranges = telegramStarRanges(text)
    if (ranges.isEmpty()) return this
    val builder = AnnotatedString.Builder(this)
    ranges.forEach { range ->
        builder.addStringAnnotation(InlineContentTag, TelegramStarInlineKey, range.first, range.last + 1)
    }
    return builder.toAnnotatedString()
}

fun String.withTelegramStars(): AnnotatedString = buildAnnotatedString {
    append(this@withTelegramStars)
    telegramStarRanges(this@withTelegramStars).forEach { range ->
        addStringAnnotation(InlineContentTag, TelegramStarInlineKey, range.first, range.last + 1)
    }
}

/** Текст, в котором ⭐/★ рисуются оригинальной звездой Telegram вместо системного эмодзи. */
@Composable
fun TelegramStarText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    val annotated = remember(text) { text.withTelegramStars() }
    val inline = rememberTelegramStarInlineMap()
    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        style = style,
        fontWeight = fontWeight,
        fontSize = fontSize,
        inlineContent = inline,
    )
}


