package app.materialgram.plugin

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginScannerTest {

    private val dirs = mutableListOf<File>()

    @After
    fun cleanup() {
        dirs.forEach { it.deleteRecursively() }
    }

    @Test
    fun `clean plugin with correct abi and entry point is allowed`() {
        val root = tempDir()
        val so = file(root, "lib/arm64-v8a/libplugin.so", elf(183, "materialgram_plugin_entry\u0000"))
        val manifest = manifest()

        val report = PluginScanner.scan(root, manifest, PluginScanner.sha256(so))

        assertEquals(ScanVerdict.CLEAN, report.verdict)
        assertEquals(64, report.sha256.length)
    }

    @Test
    fun `hook or injection markers make plugin malicious`() {
        val root = tempDir()
        file(root, "lib/arm64-v8a/libplugin.so", elf(183, "materialgram_plugin_entry\u0000frida\u0000"))

        val report = PluginScanner.scan(root, manifest(), "0".repeat(64))

        assertEquals(ScanVerdict.MALICIOUS, report.verdict)
        assertTrue(report.details().contains("frida", ignoreCase = true))
    }

    @Test
    fun `dex file is rejected`() {
        val root = tempDir()
        file(root, "classes.dex", "dex\n035\u0000".toByteArray())

        val report = PluginScanner.scan(root, manifest(), "0".repeat(64))

        assertEquals(ScanVerdict.MALICIOUS, report.verdict)
    }

    @Test
    fun `library in wrong abi directory is rejected`() {
        val root = tempDir()
        // arm64-библиотека лежит в каталоге armeabi-v7a — попытка обойти проверку ABI.
        file(root, "lib/armeabi-v7a/libplugin.so", elf(183, "materialgram_plugin_entry\u0000"))

        val report = PluginScanner.scan(root, manifest(), "0".repeat(64))

        assertEquals(ScanVerdict.MALICIOUS, report.verdict)
    }

    private fun manifest() = PluginManifest(
        id = "test.plugin",
        name = "Test",
        version = "1.0.0",
        entry = "libplugin.so",
    )

    private fun tempDir(): File =
        Files.createTempDirectory("materialgram-plugin-test").toFile().also { dirs += it }

    private fun file(root: File, path: String, bytes: ByteArray): File =
        File(root, path).apply {
            parentFile?.mkdirs()
            writeBytes(bytes)
        }

    /** Минимальный ELF64-заголовок: magic, ET_DYN, нужная e_machine, дальше — полезная нагрузка. */
    private fun elf(machine: Int, payload: String): ByteArray {
        val head = ByteArray(64)
        head[0] = 0x7f
        head[1] = 'E'.code.toByte()
        head[2] = 'L'.code.toByte()
        head[3] = 'F'.code.toByte()
        head[4] = 2 // ELFCLASS64
        head[5] = 1 // little-endian
        head[16] = 3 // ET_DYN
        head[18] = (machine and 0xff).toByte()
        head[19] = ((machine shr 8) and 0xff).toByte()
        return head + payload.toByteArray(Charsets.ISO_8859_1)
    }
}
