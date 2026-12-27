package app.materialgram.core.i18n

import java.util.Locale

/**
 * Безопасный текст для отображения. Длина строки в UTF-16 сохраняется: это важно для
 * сущностей Telegram (ссылки, стили, премиум-эмодзи), смещения которых привязаны к исходному
 * тексту. Битые суррогаты заменяются на U+FFFD, а лишние комбинируемые символы («zalgo»)
 * на невидимые разделители U+200B, чтобы не перегружать и не ронять раскладку текста.
 */
private const val MAX_COMBINING_MARKS = 6
private const val ZWSP = '\u200B'

private fun isCombiningMark(cp: Int): Boolean = when (Character.getType(cp)) {
    Character.NON_SPACING_MARK.toInt(),
    Character.COMBINING_SPACING_MARK.toInt(),
    Character.ENCLOSING_MARK.toInt(),
    -> true
    else -> false
}

fun safeForDisplay(text: String): String {
    if (text.isEmpty()) return text
    var out: StringBuilder? = null
    var i = 0
    var marks = 0
    while (i < text.length) {
        val ch = text[i]
        val cp: Int
        val units: Int
        if (Character.isHighSurrogate(ch)) {
            if (i + 1 < text.length && Character.isLowSurrogate(text[i + 1])) {
                cp = Character.toCodePoint(ch, text[i + 1])
                units = 2
            } else {
                if (out == null) out = StringBuilder(text.length).append(text, 0, i)
                out.append('\uFFFD')
                i++
                marks = 0
                continue
            }
        } else if (Character.isLowSurrogate(ch)) {
            if (out == null) out = StringBuilder(text.length).append(text, 0, i)
            out.append('\uFFFD')
            i++
            marks = 0
            continue
        } else {
            cp = ch.code
            units = 1
        }

        if (isCombiningMark(cp)) {
            marks++
            if (marks > MAX_COMBINING_MARKS) {
                if (out == null) out = StringBuilder(text.length).append(text, 0, i)
                repeat(units) { out.append(ZWSP) }
                i += units
                continue
            }
        } else {
            marks = 0
        }

        if (out != null) out.append(text, i, i + units)
        i += units
    }
    return out?.toString() ?: text
}

/**
 * Первая видимая буква для аватарки: корректно берёт суррогатную пару (эмодзи) целиком,
 * пропускает ведущие пробелы и комбинируемые символы и не падает на пустой/битой строке.
 */
fun safeInitial(title: String): String {
    if (title.isBlank()) return ""
    val clean = safeForDisplay(title)
    var i = 0
    while (i < clean.length) {
        val cp = clean.codePointAt(i)
        if (!Character.isWhitespace(cp) && !Character.isISOControl(cp) && !isCombiningMark(cp)) {
            val single = String(Character.toChars(cp))
            val upper = single.uppercase(Locale.getDefault())
            if (upper.isEmpty()) return single
            return String(Character.toChars(upper.codePointAt(0)))
        }
        i += Character.charCount(cp)
    }
    return ""
}
