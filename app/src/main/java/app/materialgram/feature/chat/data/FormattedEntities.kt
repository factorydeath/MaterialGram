package app.materialgram.feature.chat.data

import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.LinkSpan
import app.materialgram.core.ui.component.StyleKind
import app.materialgram.core.ui.component.StyleSpan
import dev.g000sha256.tdl.dto.FormattedText
import dev.g000sha256.tdl.dto.TextEntityTypeBlockQuote
import dev.g000sha256.tdl.dto.TextEntityTypeBold
import dev.g000sha256.tdl.dto.TextEntityTypeCode
import dev.g000sha256.tdl.dto.TextEntityTypeCustomEmoji
import dev.g000sha256.tdl.dto.TextEntityTypeExpandableBlockQuote
import dev.g000sha256.tdl.dto.TextEntityTypeItalic
import dev.g000sha256.tdl.dto.TextEntityTypePre
import dev.g000sha256.tdl.dto.TextEntityTypePreCode
import dev.g000sha256.tdl.dto.TextEntityTypeSpoiler
import dev.g000sha256.tdl.dto.TextEntityTypeStrikethrough
import dev.g000sha256.tdl.dto.TextEntityTypeTextUrl
import dev.g000sha256.tdl.dto.TextEntityTypeUnderline

/** Форматирование из FormattedText в общий для всего UI вид. */
fun stylesOfFormatted(formatted: FormattedText?): List<StyleSpan> =
    formatted?.entities.orEmpty().filterNotNull().mapNotNull { e ->
        val kind = when (e.type) {
            is TextEntityTypeBold -> StyleKind.BOLD
            is TextEntityTypeItalic -> StyleKind.ITALIC
            is TextEntityTypeUnderline -> StyleKind.UNDERLINE
            is TextEntityTypeStrikethrough -> StyleKind.STRIKETHROUGH
            is TextEntityTypeCode, is TextEntityTypePre, is TextEntityTypePreCode -> StyleKind.CODE
            is TextEntityTypeSpoiler -> StyleKind.SPOILER
            is TextEntityTypeBlockQuote, is TextEntityTypeExpandableBlockQuote -> StyleKind.QUOTE
            else -> null
        } ?: return@mapNotNull null
        StyleSpan(e.offset, e.length, kind)
    }

/** Премиум-эмодзи из FormattedText. */
fun emojisOfFormatted(formatted: FormattedText?): List<CustomEmojiSpan> =
    formatted?.entities.orEmpty().filterNotNull().mapNotNull { e ->
        (e.type as? TextEntityTypeCustomEmoji)?.let { CustomEmojiSpan(e.offset, e.length, it.customEmojiId) }
    }

/** Ссылки, спрятанные за текстом (TextUrl). */
fun linksOfFormatted(formatted: FormattedText?): List<LinkSpan> =
    formatted?.entities.orEmpty().filterNotNull().mapNotNull { e ->
        (e.type as? TextEntityTypeTextUrl)?.let { LinkSpan(e.offset, e.length, it.url) }
    }
