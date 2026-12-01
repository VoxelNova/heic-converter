package com.voxelnova.heicconverter

import org.junit.Assert.assertEquals
import org.junit.Test

class FileNamesTest {

    @Test
    fun replacesExtension() {
        assertEquals("IMG_1234.jpg", FileNames.toJpgName("IMG_1234.HEIC"))
        assertEquals("photo.v2.jpg", FileNames.toJpgName("photo.v2.heif"))
    }

    @Test
    fun handlesMissingOrBadNames() {
        assertEquals("image_3.jpg", FileNames.toJpgName(null, 3))
        assertEquals("image_1.jpg", FileNames.toJpgName("   "))
        assertEquals("a_b_c.jpg", FileNames.toJpgName("a/b:c.heic"))
        assertEquals("noext.jpg", FileNames.toJpgName("noext"))
    }

    @Test
    fun clampsQuality() {
        assertEquals(50, FileNames.clampQuality(10))
        assertEquals(100, FileNames.clampQuality(150))
        assertEquals(90, FileNames.clampQuality(90))
    }

    @Test
    fun downsamplesHugeImagesOnly() {
        assertEquals(1, FileNames.sampleSizeFor(4032, 3024)) // 12 MP iPhone
        assertEquals(1, FileNames.sampleSizeFor(8064, 6048)) // 48 MP
        assertEquals(2, FileNames.sampleSizeFor(16000, 12000)) // 192 MP
    }
}
