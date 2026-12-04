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

    @Test(expected = CancellationException::class)
    fun `cancellation is rethrown instead of shown`() {
        CancellationException("left screen").toUserError()
    }
}
