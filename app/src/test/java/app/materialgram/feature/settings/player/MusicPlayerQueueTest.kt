package app.materialgram.feature.settings.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MusicPlayerQueueTest {

    @Test
    fun `shuffle with repeat OFF ends queue once all tracks have played`() {
        val step = resolveNextQueueStep(
            total = 3,
            currentIndex = 1,
            auto = true,
            repeat = RepeatMode.OFF,
            shuffle = true,
            unplayedShuffleIndices = emptyList(),
        )
        assertEquals(QueueStep.EndOfQueue, step)
    }

    @Test
    fun `shuffle with repeat OFF picks only from remaining unplayed indices`() {
        val picked = resolveNextQueueStep(
            total = 4,
            currentIndex = 1,
            auto = true,
            repeat = RepeatMode.OFF,
            shuffle = true,
            unplayedShuffleIndices = listOf(1, 3),
            pickIndex = { it.first() },
        )
        assertEquals(QueueStep.Play(3), picked)
    }

    @Test
    fun `shuffle with repeat ALL restarts cycle without repeating current index`() {
        val step = resolveNextQueueStep(
            total = 3,
            currentIndex = 2,
            auto = true,
            repeat = RepeatMode.ALL,
            shuffle = true,
            unplayedShuffleIndices = emptyList(),
            pickIndex = { candidates ->
                assertNotEquals(listOf(2), candidates)
                candidates.first()
            },
        )
        assertEquals(QueueStep.Play(0), step)
    }

    @Test
    fun `repeat ONE keeps current index on auto advance even with shuffle`() {
        val step = resolveNextQueueStep(
            total = 3,
            currentIndex = 1,
            auto = true,
            repeat = RepeatMode.ONE,
            shuffle = true,
            unplayedShuffleIndices = listOf(0, 2),
        )
        assertEquals(QueueStep.Play(1), step)
    }

    @Test
    fun `sequential playback respects repeat OFF and wraps on manual next or repeat ALL`() {
        assertEquals(
            QueueStep.EndOfQueue,
            resolveNextQueueStep(2, currentIndex = 1, auto = true, repeat = RepeatMode.OFF, shuffle = false, emptyList()),
        )
        assertEquals(
            QueueStep.Play(0),
            resolveNextQueueStep(2, currentIndex = 1, auto = false, repeat = RepeatMode.OFF, shuffle = false, emptyList()),
        )
        assertEquals(
            QueueStep.Play(0),
            resolveNextQueueStep(2, currentIndex = 1, auto = true, repeat = RepeatMode.ALL, shuffle = false, emptyList()),
        )
    }

    @Test
    fun `stable track key ignores telegram fileId changes while preserving metadata identity`() {
        val t1 = MusicTrack(
            id = "tg:100",
            source = MusicSource.TELEGRAM,
            title = "Song",
            artist = "Artist",
            durationMs = 180_000,
            fileId = 100,
            size = 4_000_000L,
        )
        val t2 = t1.copy(id = "tg:999", fileId = 999)
        assertEquals(t1.key, t2.key)
    }
}
