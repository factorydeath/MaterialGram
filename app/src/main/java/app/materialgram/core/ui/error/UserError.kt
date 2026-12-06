package app.materialgram.core.ui.error

import app.materialgram.core.i18n.tr
import app.materialgram.core.telegram.TelegramException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException

/**
 * Ошибка, которую можно показать пользователю: короткое объяснение, необязательные
 * технические подробности и признак того, имеет ли смысл повторять действие.
 */
data class UserError(
    val title: String,
    val message: String,
    val details: String? = null,
    val retryable: Boolean = true,
)

private val floodWait = Regex("FLOOD_WAIT[_ ](\\d+)", RegexOption.IGNORE_CASE)

/**
 * Превращает исключение в понятное сообщение, не теряя исходную причину.
 * [CancellationException] пробрасывается: отмена корутины — не ошибка UI.
 */
fun Throwable.toUserError(title: String = tr("Не удалось выполнить действие")): UserError {
    if (this is CancellationException) throw this
    val technical = technicalDetails()
    return when (this) {
        is TelegramException -> telegramError(title, technical)
        is UnknownHostException -> UserError(
            title = title,
            message = tr("Нет подключения к интернету. Проверьте сеть и повторите попытку."),
            details = technical,
        )
        is SocketTimeoutException -> UserError(
            title = title,
            message = tr("Telegram не ответил вовремя. Попробуйте ещё раз."),
            details = technical,
        )
        is ConnectException -> UserError(
            title = title,
            message = tr("Не удалось подключиться к Telegram. Проверьте соединение и повторите попытку."),
            details = technical,
        )
        is SSLException -> UserError(
            title = title,
            message = tr("Безопасное соединение не установлено. Попробуйте другую сеть."),
            details = technical,
        )
        is IOException -> UserError(
            title = title,
            message = tr("Проблема с соединением. Проверьте сеть и повторите попытку."),
            details = technical,
        )
        is SecurityException -> UserError(
            title = title,
            message = tr("Приложению не хватает разрешения для этого действия."),
            details = technical,
            retryable = false,
        )
        is IllegalArgumentException, is IllegalStateException -> {
            val clean = message.orEmpty().trim()
            if (clean.isUserFacing()) {
                UserError(title = title, message = clean, details = technical)
            } else {
                unknownError(title, technical)
            }
        }
        else -> unknownError(title, technical)
    }
}

/**
 * Ошибка из сырого текста (например, строка, сохранённая в ViewModel).
 * Позволяет показать понятное объяснение без исходного исключения и распознать
 * типовые ответы TDLib: лимит запросов, истёкшую сессию, проблемы с оплатой.
 */
fun String.toUserError(title: String = tr("Не удалось выполнить действие")): UserError =
    rawMessageError(trim(), title, technical = null, code = null)

private fun TelegramException.telegramError(title: String, technical: String?): UserError =
    rawMessageError(message.orEmpty().trim(), title, technical, code)

private fun rawMessageError(
    raw: String,
    title: String,
    technical: String?,
    code: Int?,
): UserError {
    return when {
        code == 429 || raw.contains("FLOOD_WAIT", ignoreCase = true) -> {
            val seconds = floodWait.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val wait = if (seconds != null) {
                tr("Повторите через {0} с.", seconds)
            } else {
                tr("Подождите немного и повторите.")
            }
            UserError(title, tr("Telegram ограничил частоту запросов. {0}", wait), technical)
        }
        code == 401 || raw.contains("AUTH_KEY", ignoreCase = true) -> UserError(
            title,
            tr("Сессия Telegram больше недействительна. Войдите в аккаунт заново."),
            technical,
            retryable = false,
        )
        raw.contains("FRESH_RESET_AUTHORISATION_FORBIDDEN", ignoreCase = true) ||
            raw.contains("FRESH_CHANGE_", ignoreCase = true) -> UserError(
            title,
            tr("Telegram не разрешает менять настройки входа в только что созданной сессии. Повторите через 24 часа после входа."),
            technical,
            retryable = false,
        )
        code == 420 || raw.contains("FROZEN", ignoreCase = true) -> UserError(
            title,
            tr("Аккаунт временно ограничен Telegram. Повторное действие сейчас недоступно."),
            technical,
            retryable = false,
        )
        code != null && code in 500..599 -> UserError(
            title,
            tr("Серверы Telegram временно недоступны. Повторите попытку позже."),
            technical,
        )
        raw.contains("STARGIFT", ignoreCase = true) || raw.contains("GIFT", ignoreCase = true) -> UserError(
            title,
            tr("Telegram отклонил операцию с подарком. Возможно, он уже продан или условия изменились."),
            technical,
        )
        raw.contains("PAYMENT", ignoreCase = true) || raw.contains("STARS", ignoreCase = true) -> UserError(
            title,
            tr("Telegram отклонил платёж. Проверьте баланс и повторите попытку."),
            technical,
        )
        raw.contains("PREMIUM", ignoreCase = true) -> UserError(
            title,
            tr("Действие требует активной подписки Telegram Premium."),
            technical,
            retryable = false,
        )
        raw.contains("USERNAME", ignoreCase = true) -> UserError(
            title,
            tr("Это имя пользователя сейчас недоступно."),
            technical,
        )
        raw.contains("PHONE", ignoreCase = true) -> UserError(
            title,
            tr("Telegram отклонил операцию с номером телефона."),
            technical,
        )
        code == 400 -> UserError(
            title,
            tr("Telegram отклонил запрос. Проверьте данные и повторите попытку."),
            technical,
        )
        else -> unknownError(title, technical)
    }
}

private fun unknownError(title: String, technical: String?): UserError = UserError(
    title = title,
    message = tr("Не удалось выполнить действие. Повторите попытку; если ошибка повторяется, откройте подробности."),
    details = technical,
)

/** Сообщения наших собственных проверок уже написаны для пользователя — их не нужно прятать. */
private fun String.isUserFacing(): Boolean =
    isNotEmpty() && length <= 240 && '_' !in this &&
        !contains("Exception", ignoreCase = true) &&
        (any(Char::isWhitespace) || any { it in 'А'..'я' })

private fun Throwable.technicalDetails(): String? {
    val text = buildString {
        append(this@technicalDetails::class.java.simpleName.ifBlank { "Error" })
        if (this@technicalDetails is TelegramException) {
            append(" · код ").append(code)
        }
        message?.trim()?.takeIf { it.isNotEmpty() }?.let {
            append(" · ").append(it)
        }
        cause?.takeIf { it !== this@technicalDetails }?.let { c ->
            append("\nПричина: ").append(c::class.java.simpleName)
            c.message?.trim()?.takeIf { it.isNotEmpty() }?.let { append(" · ").append(it) }
        }
    }
    return text.take(1200)
}
