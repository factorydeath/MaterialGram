package app.materialgram.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionKeyTest {

    @Test
    fun `release is newer than any beta of the same version`() {
        val release = versionKey("v1.5.1-r")!!
        val beta = versionKey("1.5.1-b7")!!
        assertTrue(versionKeyOrder.compare(release, beta) > 0)
        assertEquals(listOf(1, 5, 1, Int.MAX_VALUE), release)
        assertEquals(listOf(1, 5, 1, 7), beta)
    }

    @Test
    fun `malformed version is rejected`() {
        assertNull(versionKey("1.5"))
        assertNull(versionKey("release"))
        assertNull(versionKey("1.5.1-rc1"))
    }

    @Test
    fun `version code decides when present`() {
        val config = config(versionCode = 46)
        assertTrue(info(versionCode = 47).isNewerThan(config))
        assertFalse(info(versionCode = 46).isNewerThan(config))
    }

    @Test
    fun `tag comparison is fallback for releases without update json`() {
        val config = config(versionCode = 46, versionName = "1.5.1")
        assertTrue(info(versionCode = 0, versionName = "1.5.2").isNewerThan(config))
        assertFalse(info(versionCode = 0, versionName = "1.5.1").isNewerThan(config))
        assertFalse(info(versionCode = 0, versionName = "1.5.0").isNewerThan(config))
    }

    private fun config(versionCode: Int, versionName: String = "1.5.1") = OtaConfig(
        githubRepo = "owner/repo",
        versionCode = versionCode,
        versionName = versionName,
        isReleaseBuild = true,
    )

    private fun info(versionCode: Int, versionName: String = "1.5.2") = UpdateInfo(
        versionName = versionName,
        apkUrl = "https://github.com/owner/repo/releases/download/v1.5.2/MaterialGram.apk",
        notes = "",
        versionCode = versionCode,
    )
}
