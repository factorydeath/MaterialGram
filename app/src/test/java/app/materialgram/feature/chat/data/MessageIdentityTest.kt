package app.materialgram.feature.chat.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageIdentityTest {

    @Test
    fun `pending message keeps stable key instead of zero id`() {
        val pending = MessageItem(
            id = 0L,
            chatId = 10L,
            text = "hello",
            isOutgoing = true,
            date = 1,
            stableKey = 42L,
        )
        assertEquals(42L, pending.itemKey)
    }

    @Test
    fun `confirmed message uses server id`() {
        val confirmed = MessageItem(
            id = 7L,
            chatId = 10L,
            text = "hello",
            isOutgoing = true,
            date = 1,
            stableKey = 0L,
        )
        assertEquals(7L, confirmed.itemKey)
    }

    @Test
    fun `explicit sending id is preserved`() {
        assertEquals(5, nextSendingId(5) { error("must not allocate") })
    }

    @Test
    fun `zero sending id is allocated`() {
        assertEquals(99, nextSendingId(0) { 99 })
    }
}
