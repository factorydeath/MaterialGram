package app.materialgram.core.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class NumberFormatTest {

    @Test
    fun `groups thousands with dots`() {
        assertEquals("300.000", formatStars(300_000L))
        assertEquals("1.000.000", formatStars(1_000_000L))
    }

    @Test
    fun `keeps short values unchanged`() {
        assertEquals("0", formatStars(0L))
        assertEquals("999", formatStars(999L))
    }

    @Test
    fun `handles negative values`() {
        assertEquals("-1.500", formatStars(-1_500L))
    }
}
