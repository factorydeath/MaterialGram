package app.materialgram.core.ui.error

import android.os.SystemClock
import app.materialgram.core.logging.AppLog
import app.materialgram.core.i18n.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Ошибка вместе с действием, которое можно повторить. */
data class ReportedError(
    val error: UserError,
    val retry: (() -> Unit)? = null,
)

/**
 * Единая точка показа ошибок действий. Экраны сообщают сюда, а глобальный
 * [app.materialgram.core.ui.component.GlobalErrorHost] показывает один диалог с
 * объяснением, техническими подробностями и повтором.
 *
 * Одинаковые ошибки, прилетевшие почти одновременно от нескольких параллельных
 * запросов, схлопываются, чтобы не показывать один и тот же диалог несколько раз.
 */
object UiErrorReporter {
    private const val DEDUPE_WINDOW_MS = 2_500L

    private val _events = MutableSharedFlow<ReportedError>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<ReportedError> = _events.asSharedFlow()

    private var lastKey: String? = null
    private var lastAt: Long = 0L

    /** Сбрасывает окно дедупликации после закрытия диалога, чтобы повторная ошибка не терялась. */
    fun clearRecent() {
        lastKey = null
        lastAt = 0L
    }

    fun report(error: UserError, retry: (() -> Unit)? = null) {
        val key = buildString {
            append(error.title).append('\u0000')
            append(error.message).append('\u0000')
            append(error.details.orEmpty())
        }
        val now = SystemClock.elapsedRealtime()
        if (key == lastKey && now - lastAt < DEDUPE_WINDOW_MS) return
        lastKey = key
        lastAt = now
        AppLog.e(
            "UiError",
            "shown: ${error.title} | ${error.message} | details=${error.details.orEmpty()} retryable=${error.retryable}",
        )
        _events.tryEmit(ReportedError(error, retry))
    }

    /**
     * Показывает исключение пользователю. [CancellationException] не считается
     * ошибкой: отмена корутины происходит при уходе с экрана.
     */
    fun report(
        throwable: Throwable,
        title: String = tr("Не удалось выполнить действие"),
        retry: (() -> Unit)? = null,
    ) {
        if (throwable is CancellationException) return
        AppLog.e("UiError", "action failed: $title", throwable)
        report(throwable.toUserError(title), retry)
    }
}
