package app.materialgram.core.ui.component

/** Диапазоны эмодзи ⭐/★ (включая variation selector) для замены на оригинальную звезду Telegram. */
internal fun telegramStarRanges(text: String): List<IntRange> {
    if (text.none { it == '⭐' || it == '★' }) return emptyList()
    val ranges = ArrayList<IntRange>()
    var i = 0
    while (i < text.length) {
        when (text[i]) {
            '⭐' -> {
                val end = if (i + 1 < text.length && text[i + 1] == '\uFE0F') i + 1 else i
                ranges += i..end
                i = end + 1
            }
            '★' -> {
                ranges += i..i
                i++
            }
            else -> i++
        }
    }
    return ranges
}
