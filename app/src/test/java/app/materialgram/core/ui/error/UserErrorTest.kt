package app.materialgram.core.ui.error

import app.materialgram.core.telegram.TelegramException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserErrorTest {

    @Test
    fun `network failure explains the reason and keeps technical details`() {
        val error = UnknownHostException("api.telegram.org").toUserError("Не удалось отправить")

        assertEquals("Не удалось отправить", error.title)
        assertTrue(error.message.contains("интернет", ignoreCase = true))
        assertTrue(error.details.orEmpty().contains("UnknownHostException"))
        assertTrue(error.retryable)
    }

    @Test
    fun `flood wait becomes a readable delay`() {
        val error = TelegramException(429, "Too Many Requests: FLOOD_WAIT_42").toUserError()

        assertTrue(error.message.contains("42"))
        assertTrue(error.details.orEmpty().contains("429"))
        assertTrue(error.retryable)
    }

    @Test
    fun `auth key failure is not retryable`() {
        val error = TelegramException(401, "AUTH_KEY_UNREGISTERED").toUserError()

        assertFalse(error.retryable)
        assertTrue(error.message.contains("Войдите", ignoreCase = true))
    }

    @Test
    fun `raw flood wait string is mapped without an exception`() {
        val error = "FLOOD_WAIT_15".toUserError("Не удалось выполнить")

        assertTrue(error.message.contains("15"))
        assertTrue(error.details == null)
    }

    @Test
    fun `user facing validation message is shown as is`() {
        val error = IllegalStateException("Сначала выберите чат").toUserError()

        assertEquals("Сначала выберите чат", error.message)
    }

    @Test
    fun `internal exception message with underscore is hidden`() {
        val error = IllegalStateException("CursorWindow_invalid_state").toUserError()

        assertFalse(error.message.contains("CursorWindow"))
    }

    @Test
    fun `already user facing state error is not replaced with generic text`() {
        val error = "Не удалось загрузить историю".toUserError("Не удалось выполнить действие")

        assertEquals("Не удалось загрузить историю", error.message)
        assertFalse(error.message.contains("Повторите попытку"))
    }

    @Test
    fun `raw tdlib write forbidden is explained`() {
        val error = "Bad Request: CHAT_WRITE_FORBIDDEN".toUserError()

        assertTrue(error.message.contains("запрещено", ignoreCase = true))
        assertFalse(error.retryable)
    }

    @Test
    fun `raw tdlib message too long is explained`() {
        val error = "Bad Request: MESSAGE_TOO_LONG".toUserError()

        assertTrue(error.message.contains("длинн", ignoreCase = true))
    }

    @Test
    fun `raw tdlib chat not found is explained`() {
        val error = "Bad Request: CHAT_NOT_FOUND".toUserError()

        assertTrue(error.message.contains("не найден", ignoreCase = true))
        assertFalse(error.retryable)
    }

    @Test
    fun `raw tdlib sold out gift is explained`() {
        val error = "Bad Request: STARGIFT_SOLD_OUT".toUserError()

        assertTrue(error.message.contains("распродан", ignoreCase = true))
        assertFalse(error.retryable)
    }

    @Test
    fun `raw tdlib insufficient stars is explained`() {
        val error = "Bad Request: STARGIFT_NOT_ENOUGH_STARS".toUserError()

        assertTrue(error.message.contains("звёзд", ignoreCase = true))
    }

    @Test
    fun `raw tdlib admin required is explained`() {
        val error = "Forbidden: CHAT_ADMIN_REQUIRED".toUserError()

        assertTrue(error.message.contains("администратор", ignoreCase = true))
        assertFalse(error.retryable)
    }

    @Test
    fun `raw tdlib privacy restriction is explained`() {
        val error = "Bad Request: USER_PRIVACY_RESTRICTED".toUserError()

        assertTrue(error.message.contains("приватност", ignoreCase = true))
    }

    @Test
    fun `raw tdlib blocked user is explained`() {
        val error = "Bad Request: USER_IS_BLOCKED".toUserError()

        assertTrue(error.message.contains("заблокировал", ignoreCase = true))
    }

    @Test
    fun `raw tdlib auction bid too low is explained`() {
        val error = "Bad Request: AUCTION_BID_TOO_LOW".toUserError()

        assertTrue(error.message.contains("низк", ignoreCase = true))
    }

    @Test
    fun `raw tdlib giveaway country restriction is explained`() {
        val error = "Bad Request: GIVEAWAY_DISALLOWED_COUNTRY".toUserError()

        assertTrue(error.message.contains("стране", ignoreCase = true))
    }

    @Test
    fun `raw tdlib slow mode wait is explained`() {
        val error = "Bad Request: SLOWMODE_WAIT_10".toUserError()

        assertTrue(error.message.contains("10"))
    }

    @Test
    fun `raw internal server error is explained`() {
        val error = "Internal Server Error".toUserError()

        assertTrue(error.message.contains("недоступны", ignoreCase = true))
    }

    @Test
    fun `raw webview error is explained`() {
        val error = "net::ERR_NAME_NOT_RESOLVED".toUserError("Не удалось загрузить страницу")

        assertTrue(error.message.contains("сайт", ignoreCase = true))
    }

    @Test(expected = CancellationException::class)
    fun `cancellation is rethrown instead of shown`() {
        CancellationException("left screen").toUserError()
    }
}
