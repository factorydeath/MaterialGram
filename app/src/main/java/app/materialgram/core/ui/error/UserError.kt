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

private val floodWait = Regex("(?:FLOOD_(?:PREMIUM_)?WAIT|SLOWMODE_WAIT)[_ ](\\d+)", RegexOption.IGNORE_CASE)
private val retryAfter = Regex("retry after (\\d+)", RegexOption.IGNORE_CASE)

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
                rawMessageError(clean, title, technical, code = null)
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
fun String.toUserError(title: String = tr("Не удалось выполнить действие")): UserError {
    val clean = trim()
    if (clean.isEmpty()) return unknownError(title, null)
    if (clean.isUserFacing()) return UserError(title = title, message = clean, details = null)
    return rawMessageError(clean, title, technical = null, code = null)
}

private fun TelegramException.telegramError(title: String, technical: String?): UserError =
    rawMessageError(message.orEmpty().trim(), title, technical, code)

private fun rawMessageError(
    raw: String,
    title: String,
    technical: String?,
    code: Int?,
): UserError {
    val upper = raw.uppercase()
    fun has(vararg keys: String): Boolean = keys.any { upper.contains(it) }
    val waitSeconds = floodWait.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()
        ?: retryAfter.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()

    return when {
        code == 429 || has("FLOOD_WAIT", "SLOWMODE_WAIT", "TOO MANY REQUESTS") -> {
            val wait = if (waitSeconds != null) {
                tr("Повторите через {0} с.", waitSeconds)
            } else {
                tr("Подождите немного и повторите.")
            }
            UserError(title, tr("Telegram ограничил частоту запросов. {0}", wait), technical)
        }
        code == 401 || has("AUTH_KEY", "SESSION_REVOKED", "SESSION_EXPIRED", "UNAUTHORIZED") -> UserError(
            title,
            tr("Сессия Telegram больше недействительна. Войдите в аккаунт заново."),
            technical,
            retryable = false,
        )
        has("FRESH_RESET_AUTHORISATION_FORBIDDEN", "FRESH_CHANGE_") -> UserError(
            title,
            tr("Telegram не разрешает менять настройки входа в только что созданной сессии. Повторите через 24 часа после входа."),
            technical,
            retryable = false,
        )
        code == 420 || has("FROZEN") -> UserError(
            title,
            tr("Аккаунт временно ограничен Telegram. Повторное действие сейчас недоступно."),
            technical,
            retryable = false,
        )
        (code != null && code in 500..599) ||
            has("INTERNAL SERVER ERROR", "SERVICE UNAVAILABLE", "BAD GATEWAY", "GATEWAY TIMEOUT") -> UserError(
            title,
            tr("Серверы Telegram временно недоступны. Повторите попытку позже."),
            technical,
        )
        has("STARGIFT_NOT_ENOUGH_STARS", "STARS_INSUFFICIENT_BALANCE", "BALANCE_TOO_LOW", "NOT_ENOUGH_STARS") -> UserError(
            title,
            tr("Недостаточно звёзд на балансе."),
            technical,
        )
        has("STARGIFT_SOLD_OUT") -> UserError(
            title,
            tr("Подарок распродан"),
            technical,
            retryable = false,
        )
        has("STARGIFT_TRANSFER_TOO_NEW") -> UserError(
            title,
            tr("Сеанс слишком новый для передачи NFT. Повторите позже."),
            technical,
            retryable = false,
        )
        has("STARGIFT_", "STARGIFT") -> UserError(
            title,
            tr("Telegram отклонил операцию с подарком. Возможно, он уже продан или условия изменились."),
            technical,
        )
        has("AUCTION_BID_TOO_LOW", "BID_TOO_LOW") -> UserError(
            title,
            tr("Ставка слишком низкая."),
            technical,
        )
        has("AUCTION_ALREADY_FINISHED", "AUCTION_FINISHED") -> UserError(
            title,
            tr("Аукцион уже завершён."),
            technical,
            retryable = false,
        )
        has("AUCTION_") -> UserError(title, tr("Не удалось сделать ставку"), technical)
        has("GIVEAWAY_DISALLOWED_COUNTRY") -> UserError(
            title,
            tr("Розыгрыш недоступен в вашей стране"),
            technical,
            retryable = false,
        )
        has("GIVEAWAY_") -> UserError(title, tr("Информация о розыгрыше недоступна"), technical)
        has("PAYMENT_", "STARS_") -> UserError(
            title,
            tr("Telegram отклонил платёж. Проверьте баланс и повторите попытку."),
            technical,
        )
        has("PREMIUM_") -> UserError(
            title,
            tr("Действие требует активной подписки Telegram Premium."),
            technical,
            retryable = false,
        )
        has("USERNAME_OCCUPIED", "USERNAME_INVALID", "USERNAME_PURCHASE_AVAILABLE", "USERNAME_") -> UserError(
            title,
            tr("Это имя пользователя сейчас недоступно."),
            technical,
        )
        has("PHONE_NOT_OCCUPIED", "PHONE_INVALID", "PHONE_") -> UserError(
            title,
            tr("Telegram отклонил операцию с номером телефона."),
            technical,
        )
        has("CHAT_WRITE_FORBIDDEN", "CHAT_RESTRICTED", "CHAT_SEND_", "CHAT_GUEST_SEND_FORBIDDEN", "CHAT_FORBIDDEN") -> UserError(
            title,
            tr("Вам запрещено писать здесь"),
            technical,
            retryable = false,
        )
        has("USER_BANNED_IN_CHANNEL", "CHANNEL_BANNED") -> UserError(
            title,
            tr("В этом канале нельзя писать"),
            technical,
            retryable = false,
        )
        has("CHAT_ADMIN_REQUIRED", "CHAT_ADMIN_RIGHTS_REQUIRED") -> UserError(
            title,
            tr("Для этого действия нужны права администратора."),
            technical,
            retryable = false,
        )
        has("CHAT_MEMBER_REQUIRED", "CHAT_JOIN_REQUEST_REQUIRED") -> UserError(
            title,
            tr("Сначала вступите в этот чат или канал."),
            technical,
            retryable = false,
        )
        has("PRIVACY_RESTRICTED", "USER_PRIVACY_RESTRICTED", "CHAT_PRIVACY_RESTRICTED") -> UserError(
            title,
            tr("Действие недоступно из-за настроек приватности."),
            technical,
            retryable = false,
        )
        has("USER_IS_BLOCKED") -> UserError(
            title,
            tr("Пользователь заблокировал вас."),
            technical,
            retryable = false,
        )
        has("YOU_BLOCKED_USER") -> UserError(
            title,
            tr("Вы заблокировали этого пользователя."),
            technical,
            retryable = false,
        )
        has("CHANNEL_PRIVATE") -> UserError(
            title,
            tr("В приватный канал можно вступить только по пригласительной ссылке."),
            technical,
            retryable = false,
        )
        has("INVITE_HASH_EXPIRED", "INVITE_HASH_INVALID", "INVITE_HASH_") -> UserError(
            title,
            tr("Ссылка недоступна"),
            technical,
            retryable = false,
        )
        has("CHAT_NOT_FOUND", "USER_NOT_FOUND", "PEER_ID_INVALID", "CHAT_ID_INVALID") -> UserError(
            title,
            tr("Чат, канал или ссылка не найдены"),
            technical,
            retryable = false,
        )
        has("MESSAGE_NOT_FOUND", "MESSAGE_ID_INVALID") -> UserError(
            title,
            tr("Сообщение не найдено в истории"),
            technical,
            retryable = false,
        )
        has("REPLY_MESSAGE_NOT_FOUND") -> UserError(
            title,
            tr("Исходное сообщение не загружено"),
            technical,
        )
        has("MESSAGE_TOO_LONG") -> UserError(title, tr("Сообщение слишком длинное."), technical)
        has("MESSAGE_EMPTY") -> UserError(title, tr("Сообщение не может быть пустым."), technical)
        has("MESSAGE_EDIT_TIME_EXPIRED") -> UserError(
            title,
            tr("Время редактирования сообщения истекло."),
            technical,
            retryable = false,
        )
        has("MESSAGE_DELETE_FORBIDDEN") -> UserError(
            title,
            tr("Нельзя удалить это сообщение."),
            technical,
            retryable = false,
        )
        has("MESSAGE_CANT_BE_EDITED") -> UserError(
            title,
            tr("Это сообщение нельзя изменить."),
            technical,
            retryable = false,
        )
        has("MESSAGE_CANT_BE_FORWARDED") -> UserError(
            title,
            tr("Это сообщение нельзя переслать."),
            technical,
            retryable = false,
        )
        has("MESSAGE_CANT_BE_REPLIED") -> UserError(
            title,
            tr("На это сообщение нельзя ответить."),
            technical,
            retryable = false,
        )
        has("STICKER_INVALID", "STICKER_NOT_FOUND", "STICKER_EMOJI_INVALID") -> UserError(
            title,
            tr("Не удалось прочитать стикер"),
            technical,
        )
        has("REACTION_INVALID", "REACTION_NOT_FOUND") -> UserError(
            title,
            tr("Не удалось поставить реакцию"),
            technical,
        )
        has("CHAT_TOO_MANY_MEMBERS") -> UserError(
            title,
            tr("Слишком много участников в чате."),
            technical,
        )
        has("CHANNELS_TOO_MUCH") -> UserError(
            title,
            tr("Слишком много публичных чатов, сделайте канал приватным"),
            technical,
        )
        has("ERR_NAME_NOT_RESOLVED", "ERR_ADDRESS_UNREACHABLE") -> UserError(
            title,
            tr("Не удалось найти сайт. Проверьте адрес и подключение к интернету."),
            technical,
        )
        has("ERR_INTERNET_DISCONNECTED") -> UserError(
            title,
            tr("Нет подключения к интернету. Проверьте сеть и повторите попытку."),
            technical,
        )
        has("ERR_CONNECTION", "ERR_TIMED_OUT") -> UserError(
            title,
            tr("Не удалось подключиться к сайту. Проверьте соединение и повторите попытку."),
            technical,
        )
        has("ERR_CERT", "ERR_SSL") -> UserError(
            title,
            tr("Безопасное соединение не установлено. Попробуйте другую сеть."),
            technical,
        )
        code == 403 || has("FORBIDDEN") -> UserError(
            title,
            tr("У вас нет прав на это действие."),
            technical,
            retryable = false,
        )
        code == 404 || has("NOT FOUND") -> UserError(
            title,
            tr("Запрошенные данные не найдены."),
            technical,
            retryable = false,
        )
        (code != null && code in 400..499) || has("BAD REQUEST", "CONFLICT") -> UserError(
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

private val technicalMarkers = listOf(
    "Bad Request", "Too Many Requests", "Internal Server Error", "Unauthorized", "Forbidden", "Not Found", "Conflict",
    "FLOOD_WAIT", "SLOWMODE_WAIT", "AUTH_KEY", "FRESH_", "FROZEN", "TDLib", "Exception", "Error:", "HTTP ",
    "retry after", "Can't parse", "Unknown error", "Connection refused", "SocketTimeout", "UnknownHost",
    "SSLHandshake", "failed to", "Unable to", "java.", "kotlin.", "android.", "org.json", "JSONException",
    "ERR_", "net::", "WebView", "Request aborted",
)

/** Сообщения наших собственных проверок уже написаны для пользователя — их не нужно прятать. */
private fun String.isUserFacing(): Boolean {
    if (isEmpty() || length > 240 || '_' in this) return false
    if (contains("Exception", ignoreCase = true)) return false
    if (technicalMarkers.any { contains(it, ignoreCase = true) }) return false
    if (all { it.isUpperCase() || it.isWhitespace() || it.isDigit() || it in ":-_." }) return false
    return any(Char::isWhitespace) || any { it in 'А'..'я' } || any { it in 'Ё'..'ё' }
}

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
