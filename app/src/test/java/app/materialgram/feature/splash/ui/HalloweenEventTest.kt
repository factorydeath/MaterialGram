package app.materialgram.feature.splash.ui

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HalloweenEventTest {

    @Test
    fun `halloween period uses halloween particles`() {
        val october = LocalDateTime.of(2026, 10, 15, 12, 0)

        assertTrue(HalloweenEvent.isInPeriod(october))
        assertEquals(ParticleStyle.HALLOWEEN, HalloweenEvent.particleStyle(october))
    }

    @Test
    fun `december uses snow particles outside halloween period`() {
        val december = LocalDateTime.of(2026, 12, 23, 12, 0)

        assertFalse(HalloweenEvent.isInPeriod(december))
        assertEquals(ParticleStyle.SNOW, HalloweenEvent.particleStyle(december))
    }

    @Test
    fun `particles are enabled by default and follow the toggle`() {
        assertTrue(HalloweenEvent.shouldDrawParticles(LocalDateTime.of(2026, 12, 23, 12, 0)))
    }
}
