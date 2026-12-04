package app.materialgram.core.ui.format

/**
 * Группирует целое число точками независимо от локали: 300000 -> 300.000.
 * Единый формат нужен для звёзд, рейтинга и счётчиков, чтобы длинные числа
 * читались одинаково на любом устройстве.
 */
fun formatThousands(value: Long): String {
    val raw = value.toString()
    val sign = if (raw.startsWith('-')) "-" else ""
    val digits = raw.removePrefix("-")
    val grouped = buildString(digits.length + digits.length / 3) {
        digits.forEachIndexed { index, ch ->
            if (index > 0 && (digits.length - index) % 3 == 0) append('.')
            append(ch)
        }
    }
    return sign + grouped
}

/** Количество звёзд в читаемом виде: 300000 -> 300.000. */
fun formatStars(value: Long): String = formatThousands(value)
