package app.materialgram.feature.badge.data

/**
 * Баннер профиля, который рисуют только клиенты MaterialGram.
 *
 * Хранится в bio сразу после [MaterialGramBadge.MARKER] как [PAYLOAD_LENGTH] невидимых символов
 * (по 2 бита на символ): палитра, узор и форма градиента. Обычные клиенты Telegram видят в bio
 * только свой текст, поэтому баннер для них не существует.
 */
data class MaterialGramBanner(
    val palette: Int = 0,
    val pattern: Int = 0,
    val shape: Int = 0,
) {
    /**
     * [badgeStyle] (0, 4..9) — вид значка рядом с именем: пишется в битах 10..13 поля формы,
     * которые старые клиенты игнорируют (форма у них берётся по модулю [SHAPES]).
     */
    fun encode(badgeStyle: Int = 0): String {
        val bits = (palette and 15) or ((pattern and 15) shl 4) or ((shape and 3) shl 8) or ((badgeStyle and 15) shl 10)
        return buildString {
            for (i in 0 until PAYLOAD_LENGTH) append(ALPHABET[(bits shr (2 * i)) and 3])
        }
    }

    companion object {
        const val PAYLOAD_LENGTH = 7
        const val PALETTES = 16
        const val PATTERNS = 6
        const val SHAPES = 4

        /** Невидимые символы из того же блока, что и метка MaterialGram. */
        internal const val ALPHABET = "\u2061\u2062\u2063\u2064"

        fun hasPayloadAt(text: String, start: Int): Boolean {
            if (start < 0 || start + PAYLOAD_LENGTH > text.length) return false
            for (i in start until start + PAYLOAD_LENGTH) if (ALPHABET.indexOf(text[i]) < 0) return false
            return true
        }

        /** Вид значка, записанный в хвосте: 4..9 — Pin 1..6, всё остальное (в т.ч. убранные виды 1..3) — классический. */
        fun styleAt(text: String, start: Int): Int {
            if (!hasPayloadAt(text, start)) return 0
            var bits = 0
            for (i in 0 until PAYLOAD_LENGTH) bits = bits or (ALPHABET.indexOf(text[start + i]) shl (2 * i))
            return ((bits shr 10) and 15).takeIf { it in 4..9 } ?: 0
        }

        fun decode(text: String, start: Int): MaterialGramBanner? {
            if (!hasPayloadAt(text, start)) return null
            var bits = 0
            for (i in 0 until PAYLOAD_LENGTH) bits = bits or (ALPHABET.indexOf(text[start + i]) shl (2 * i))
            // Поле узора = 15 означает «баннера нет» (в хвосте только версия клиента).
            if (((bits shr 4) and 15) == 15) return null
            return MaterialGramBanner(
                palette = (bits and 15) % PALETTES,
                pattern = ((bits shr 4) and 15) % PATTERNS,
                shape = ((bits shr 8) and 3) % SHAPES,
            )
        }
    }
}