package app.materialgram.core.logging

import java.util.Locale

/**
 * Убирает из строк лога то, что не должно попасть в файл для отправки:
 * телефоны, e-mail, длинные hex-значения и строки с секретами/токенами.
 * Даты и время (в том числе метки времени в начале строк) не считаются телефонами.
 */
object LogSanitizer {
    private val PHONE_CANDIDATE = Regex("(?<!\\d)\\+?\\d[\\d\\s()\\-]{7,}\\d(?!\\d)")
    private val DATE_LIKE = Regex("\\b(?:\\d{4}[-/.]\\d{2}[-/.]\\d{2}|\\d{2}[-/.]\\d{2}[-/.]\\d{4})\\b")
    private val TIME_LIKE = Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b")
    private val EMAIL = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val HEX = Regex("\\b[0-9a-fA-F]{40,}\\b")

    private val SECRET_MARKERS = listOf(
        "authentication_token",
        "authorization:",
        "authorization=",
        "bearer ",
        "nvapi-",
        "api_hash",
        "tg_api_hash",
        "password=",
        "proxy_pass",
        "proxy_password",
        "secret=",
        "token=",
        "access_token",
        "refresh_token",
    )

    /** Возвращает очищенную строку или null, если строку нельзя отдавать из-за секрета. */
    fun sanitizeLine(line: String): String? {
        val lower = line.lowercase(Locale.ROOT)
        if (SECRET_MARKERS.any { lower.contains(it) }) return null
        // Сначала hex-токены: длинные цифровые последовательности внутри них иначе примутся за телефон.
        val noHex = line.replace(HEX, "[hex скрыт]")
        val noEmail = noHex.replace(EMAIL, "[e-mail скрыт]")
        return PHONE_CANDIDATE.replace(noEmail) { match ->
            val candidate = match.value
            val digits = candidate.count { it.isDigit() }
            val looksLikeDate = DATE_LIKE.containsMatchIn(candidate) || TIME_LIKE.containsMatchIn(candidate)
            if (digits in 10..15 && !looksLikeDate) "[номер скрыт]" else candidate
        }
    }

    fun sanitizeText(text: String): String =
        text.lineSequence().mapNotNull(::sanitizeLine).joinToString("\n")
}
