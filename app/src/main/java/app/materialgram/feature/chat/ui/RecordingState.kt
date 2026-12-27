package app.materialgram.feature.chat.ui

import kotlin.math.min

/** Что именно записывает композер: голосовое сообщение или видеосообщение-кружок. */
internal enum class RecordKind { Voice, Round }

/** Состояние записи, которое рисует композер и круглая кнопка записи. */
internal data class RecordingUi(
    val kind: RecordKind,
    val locked: Boolean = false,
    val cancelled: Boolean = false,
    val paused: Boolean = false,
    val slideProgress: Float = 1f,
    val lockProgress: Float = 0f,
)

internal const val RecordMaxMs = 60_000L
internal const val RecordHoldDelayMs = 150L
internal const val RecordLockDp = 57f
internal const val RecordCancelDistanceDp = 140f
internal const val RecordCancelFraction = 0.45f

/** Дистанция свайпа влево до полной отмены: 35% ширины экрана, но не больше 140 dp. */
internal fun recordCancelDistancePx(widthPx: Float, density: Float): Float =
    min(widthPx * 0.35f, RecordCancelDistanceDp * density).coerceAtLeast(1f)

internal data class RecordDragResult(
    val slideProgress: Float,
    val lockProgress: Float,
    val locked: Boolean,
    val cancelled: Boolean,
    val cancelNow: Boolean,
    val lockJustReached: Boolean,
    val cancelJustArmed: Boolean,
    val cancelJustDisarmed: Boolean,
)

/**
 * Пересчитывает жест записи по накопленному смещению от точки нажатия.
 * Вверх на 57 dp — закрепление, влево на 55% дистанции — отмена «взведена»,
 * на всю дистанцию — мгновенная отмена, как в Telegram.
 */
internal fun updateRecordDrag(
    current: RecordingUi,
    dx: Float,
    dy: Float,
    widthPx: Float,
    density: Float,
): RecordDragResult {
    if (current.locked) {
        return RecordDragResult(
            slideProgress = current.slideProgress,
            lockProgress = 1f,
            locked = true,
            cancelled = false,
            cancelNow = false,
            lockJustReached = false,
            cancelJustArmed = false,
            cancelJustDisarmed = false,
        )
    }
    val cancelDistance = recordCancelDistancePx(widthPx, density)
    val alpha = (1f + dx / cancelDistance).coerceIn(0f, 1f)
    val lock = (-dy / (RecordLockDp * density)).coerceIn(0f, 1f)
    val armed = alpha < RecordCancelFraction
    val cancelNow = alpha <= 0f
    // Как в Telegram: закреп не срабатывает, если палец одновременно уведён влево (progress < 0.7).
    val lockJustReached = !armed && lock >= 1f && alpha >= 0.7f
    return RecordDragResult(
        slideProgress = alpha,
        lockProgress = lock,
        locked = lockJustReached,
        cancelled = armed && !cancelNow,
        cancelNow = cancelNow,
        lockJustReached = lockJustReached,
        cancelJustArmed = armed && !current.cancelled,
        cancelJustDisarmed = !armed && current.cancelled,
    )
}

internal fun formatRecordTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
