package app.materialgram.feature.gift.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class GiftMarketPriceTest {

    @Test
    fun `stars are shown with grouping`() {
        assertEquals("⭐ 300.000", formatMarketPrice("XTR", 300_000L))
    }

    @Test
    fun `ton is converted from nanotons`() {
        assertEquals("1.5 TON", formatMarketPrice("TON", 1_500_000_000L))
        assertEquals("1 TON", formatMarketPrice("TON", 1_000_000_000L))
    }

    @Test
    fun `missing price is a dash`() {
        assertEquals("—", formatMarketPrice("XTR", 0L))
    }
}
