package app.materialgram.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class BitmapSamplingTest {

    @Test
    fun `image larger than target is downsampled`() {
        assertEquals(8, bitmapSampleSize(4096, 3072, 512))
        assertEquals(4, bitmapSampleSize(2048, 1024, 512))
    }

    @Test
    fun `image near target keeps original size`() {
        assertEquals(1, bitmapSampleSize(1000, 1000, 512))
        assertEquals(1, bitmapSampleSize(1023, 512, 512))
    }

    @Test
    fun `panorama is limited by its larger side`() {
        assertEquals(16, bitmapSampleSize(8192, 512, 512))
    }

    @Test
    fun `invalid dimensions do not loop`() {
        assertEquals(1, bitmapSampleSize(0, 0, 512))
    }
}
