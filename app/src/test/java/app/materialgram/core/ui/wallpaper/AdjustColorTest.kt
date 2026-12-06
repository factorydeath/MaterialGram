package app.materialgram.core.ui.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Test

class AdjustColorTest {
    @Test
    fun neutralSettingsKeepColor() {
        assertEquals(0xFF336699.toInt(), adjustColor(0xFF336699.toInt(), 1f, 1f))
    }

    @Test
    fun zeroSaturationGivesGray() {
        val c = adjustColor(0xFFFF0000.toInt(), 0f, 1f)
        val r = c shr 16 and 0xFF
        val g = c shr 8 and 0xFF
        val b = c and 0xFF
        assertEquals(r, g)
        assertEquals(g, b)
    }

    @Test
    fun brightnessScalesAndClamps() {
        assertEquals(0xFF000000.toInt(), adjustColor(0xFF000000.toInt(), 1f, 1.7f))
        val darker = adjustColor(0xFF808080.toInt(), 1f, 0.5f) and 0xFF
        assertEquals(64, darker)
        assertEquals(0xFFFFFFFF.toInt(), adjustColor(0xFFFFFFFF.toInt(), 1f, 1.7f))
    }
}
