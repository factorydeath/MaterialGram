package app.materialgram.feature.chat.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingStateTest {
    private val voice = RecordingUi(RecordKind.Voice)

    @Test
    fun formatRecordTimeShowsMinutesAndSeconds() {
        assertEquals("0:00", formatRecordTime(0))
        assertEquals("0:00", formatRecordTime(999))
        assertEquals("0:01", formatRecordTime(1_000))
        assertEquals("0:59", formatRecordTime(59_999))
        assertEquals("1:00", formatRecordTime(60_000))
    }

    @Test
    fun cancelDistanceIsCappedAt140Dp() {
        assertEquals(140f, recordCancelDistancePx(widthPx = 1_000f, density = 1f), 0.001f)
        assertEquals(105f, recordCancelDistancePx(widthPx = 300f, density = 1f), 0.001f)
        assertEquals(280f, recordCancelDistancePx(widthPx = 1_000f, density = 2f), 0.001f)
    }

    @Test
    fun slideUpLocksAt57Dp() {
        val almost = updateRecordDrag(voice, dx = 0f, dy = -56f, widthPx = 1_000f, density = 1f)
        assertFalse(almost.locked)
        assertEquals(56f / 57f, almost.lockProgress, 0.001f)

        val locked = updateRecordDrag(voice, dx = 0f, dy = -57f, widthPx = 1_000f, density = 1f)
        assertTrue(locked.locked)
        assertTrue(locked.lockJustReached)
        assertFalse(locked.cancelled)
        assertEquals(1f, locked.lockProgress, 0.001f)
    }

    @Test
    fun slideUpDoesNotLockWhenSwipedLeftBelow70Percent() {
        val tooFarLeft = updateRecordDrag(voice, dx = -56f, dy = -57f, widthPx = 1_000f, density = 1f)
        assertFalse(tooFarLeft.locked)
        assertFalse(tooFarLeft.lockJustReached)
        assertFalse(tooFarLeft.cancelled)
        assertEquals(0.6f, tooFarLeft.slideProgress, 0.001f)

        val atThreshold = updateRecordDrag(voice, dx = -42f, dy = -57f, widthPx = 1_000f, density = 1f)
        assertTrue(atThreshold.locked)
        assertTrue(atThreshold.lockJustReached)
        assertEquals(0.7f, atThreshold.slideProgress, 0.001f)
    }

    @Test
    fun slideLeftArmsAndThenCancels() {
        val armed = updateRecordDrag(voice, dx = -80f, dy = 0f, widthPx = 1_000f, density = 1f)
        assertTrue(armed.cancelled)
        assertTrue(armed.cancelJustArmed)
        assertFalse(armed.cancelNow)
        assertEquals(1f - 80f / 140f, armed.slideProgress, 0.001f)

        val full = updateRecordDrag(voice, dx = -140f, dy = 0f, widthPx = 1_000f, density = 1f)
        assertTrue(full.cancelNow)
        assertEquals(0f, full.slideProgress, 0.001f)
    }

    @Test
    fun slidingBackDisarmsCancel() {
        val armed = updateRecordDrag(voice, dx = -80f, dy = 0f, widthPx = 1_000f, density = 1f)
        val back = updateRecordDrag(
            voice.copy(cancelled = armed.cancelled, slideProgress = armed.slideProgress),
            dx = -20f,
            dy = 0f,
            widthPx = 1_000f,
            density = 1f,
        )
        assertFalse(back.cancelled)
        assertTrue(back.cancelJustDisarmed)
    }

    @Test
    fun lockedRecordingIgnoresFurtherDrags() {
        val locked = voice.copy(locked = true, lockProgress = 1f)
        val result = updateRecordDrag(locked, dx = -200f, dy = 100f, widthPx = 1_000f, density = 1f)
        assertTrue(result.locked)
        assertFalse(result.cancelled)
        assertFalse(result.cancelNow)
        assertEquals(1f, result.lockProgress, 0.001f)
    }
}
