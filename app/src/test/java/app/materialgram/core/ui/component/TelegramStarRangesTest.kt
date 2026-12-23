package app.materialgram.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramStarRangesTest {

    @Test
    fun `finds plain star and star with variation selector`() {
        assertEquals(listOf(0..0), telegramStarRanges("⭐"))
        assertEquals(listOf(0..1), telegramStarRanges("⭐️"))
        assertEquals(listOf(0..0), telegramStarRanges("★"))
    }

    @Test
    fun `finds multiple stars and keeps their positions`() {
        assertEquals(listOf(0..0, 4..5), telegramStarRanges("⭐ a ⭐️"))
        assertEquals(listOf(0..0, 2..2), telegramStarRanges("★x★"))
    }

    @Test
    fun `returns empty list when there are no stars`() {
        assertTrue(telegramStarRanges("обычный текст").isEmpty())
        assertTrue(telegramStarRanges("").isEmpty())
    }
}
