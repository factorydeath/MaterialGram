package app.materialgram.feature.badge

import app.materialgram.feature.badge.data.MaterialGramBanner
import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeStyleTest {
    private fun roundTrip(style: Int, banner: MaterialGramBanner = MaterialGramBanner(3, 2, 1)): Int {
        val tail = banner.encode(style)
        return MaterialGramBanner.styleAt(tail, 0)
    }

    @Test
    fun pinStylesSurviveEncoding() {
        for (style in 4..9) assertEquals(style, roundTrip(style))
    }

    @Test
    fun classicAndRemovedStylesFallBackToClassic() {
        for (style in listOf(0, 1, 2, 3, 10, 15)) assertEquals(0, roundTrip(style))
    }

    @Test
    fun styleDoesNotChangeBanner() {
        val banner = MaterialGramBanner(palette = 9, pattern = 4, shape = 2)
        assertEquals(banner, MaterialGramBanner.decode(banner.encode(7), 0))
    }
}
