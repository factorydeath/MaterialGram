package app.materialgram.feature.chat.ui

/** Разобранный inline-запрос: `@username` и текст после него. */
internal data class ParsedInlineQuery(val username: String, val query: String)

/**
 * Разбирает черновик вида `@bot запрос`. Inline-режим включается только когда username стоит
 * в самом начале и отделён пробельным символом; запрос может быть пустым.
 */
internal fun parseInlineQuery(text: String): ParsedInlineQuery? {
    val match = INLINE_QUERY_PATTERN.matchEntire(text) ?: return null
    return ParsedInlineQuery(
        username = match.groupValues[1],
        query = match.groupValues[2],
    )
}

private val INLINE_QUERY_PATTERN = Regex("^@([A-Za-z][A-Za-z0-9_]{2,31})\\s([\\s\\S]*)$")
