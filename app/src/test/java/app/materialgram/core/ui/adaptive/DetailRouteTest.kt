package app.materialgram.core.ui.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailRouteTest {
    @Test
    fun roundTripPreservesChatProfileAndSettings() {
        val stack = listOf(
            DetailRoute.Chat(chatId = 42L, messageId = 7L, topicId = 3),
            DetailRoute.Profile(chatId = -100123L),
            DetailRoute.Settings("Privacy"),
        )
        assertEquals(stack, decodeDetail(stack.encodeDetail()))
    }

    @Test
    fun chatWithoutExtrasRoundTrips() {
        val stack = listOf(DetailRoute.Chat(chatId = 5L))
        assertEquals(stack, decodeDetail(stack.encodeDetail()))
    }

    @Test
    fun emptyStringDecodesToEmptyList() {
        assertTrue(decodeDetail("").isEmpty())
    }

    @Test
    fun malformedPartsAreSkipped() {
        val decoded = decodeDetail("c:notanumber:1;x:1;c:10:20:30;p:bad;s:Home")
        assertEquals(
            listOf(DetailRoute.Chat(chatId = 10L, messageId = 20L, topicId = 30), DetailRoute.Settings("Home")),
            decoded,
        )
    }
}
