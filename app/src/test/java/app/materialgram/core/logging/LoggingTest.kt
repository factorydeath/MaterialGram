package app.materialgram.core.logging

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoggingTest {

    @Test
    fun `sanitizer hides phone numbers and emails but keeps timestamps`() {
        val timestamp = "2026-12-27 12:34:56.789 [I] [main] Auth: wait +7 (999) 123-45-67 user@example.com"
        val sanitized = LogSanitizer.sanitizeLine(timestamp)

        assertNotNull(sanitized)
        assertTrue(sanitized!!.startsWith("2026-12-27 12:34:56.789"))
        assertTrue(sanitized.contains("[номер скрыт]"))
        assertTrue(sanitized.contains("[e-mail скрыт]"))
        assertFalse(sanitized.contains("123-45-67"))
        assertFalse(sanitized.contains("user@example.com"))
    }

    @Test
    fun `sanitizer keeps pure date and time lines intact`() {
        val line = "2026-12-27 12:34:56.789 [I] [main] AppLog: session started"
        assertEquals(line, LogSanitizer.sanitizeLine(line))
    }

    @Test
    fun `sanitizer hides long hex values`() {
        val value = "a".repeat(40) + "0123456789abcdef0123456789abcdef01234567"
        val sanitized = LogSanitizer.sanitizeLine("request id=$value done")

        assertEquals("request id=[hex скрыт] done", sanitized)
    }

    @Test
    fun `sanitizer drops lines with secret markers`() {
        assertNull(LogSanitizer.sanitizeLine("api_hash=deadbeef"))
        assertNull(LogSanitizer.sanitizeLine("Authorization: Bearer abc"))
        assertNull(LogSanitizer.sanitizeLine("proxy_password=secret"))
        val text = LogSanitizer.sanitizeText("ok line\ntoken=hidden\nlast line")
        assertEquals("ok line\nlast line", text)
    }

    @Test
    fun `log store writes and tails current file`() {
        val dir = tempDir()
        val store = LogStore(dir)
        assertTrue(store.appendBatch(listOf("first", "second")))
        assertTrue(store.appendNow("third"))

        assertEquals(listOf("app.log"), store.filesInOrder().map { it.name })
        assertEquals("first\nsecond\nthird\n", File(dir, "app.log").readText())
        assertEquals("ond\nthird\n", store.tail(10))
        assertEquals("", store.tail(0))
    }

    @Test
    fun `log store rotates files and keeps chronological order`() {
        val dir = tempDir()
        val store = LogStore(dir, maxFileBytes = 8, maxFiles = 3)
        store.appendBatch(listOf("1111"))
        store.appendBatch(listOf("2222")) // 5 + 5 > 8 -> rotate
        store.appendBatch(listOf("3333")) // rotate again
        store.appendBatch(listOf("4444")) // rotate again, drop oldest

        assertEquals(
            listOf("app.2.log", "app.1.log", "app.log"),
            store.filesInOrder().map { it.name },
        )
        assertEquals("2222\n", File(dir, "app.2.log").readText())
        assertEquals("3333\n", File(dir, "app.1.log").readText())
        assertEquals("4444\n", File(dir, "app.log").readText())
        assertEquals("3333\n4444\n", store.tail(10))
    }

    @Test
    fun `log store with single file clears on rotation`() {
        val dir = tempDir()
        val store = LogStore(dir, maxFileBytes = 5, maxFiles = 1)
        store.appendBatch(listOf("1234"))
        store.appendBatch(listOf("5678"))

        assertEquals(listOf("app.log"), store.filesInOrder().map { it.name })
        assertEquals("5678\n", File(dir, "app.log").readText())
    }

    @Test
    fun `log store uses custom process prefix without touching other files`() {
        val dir = tempDir()
        File(dir, "app.log").writeText("main\n")
        val store = LogStore(dir, maxFileBytes = 8, maxFiles = 2, filePrefix = "app_restart")
        store.appendBatch(listOf("1111"))
        store.appendBatch(listOf("2222"))

        assertEquals(listOf("app_restart.1.log", "app_restart.log"), store.filesInOrder().map { it.name })
        assertEquals("main\n", File(dir, "app.log").readText())
        assertEquals("1111\n", File(dir, "app_restart.1.log").readText())
        assertEquals("2222\n", File(dir, "app_restart.log").readText())
        assertFalse(store.filesInOrder().any { it.name == "app.log" })
    }

    @Test
    fun `invalid log store parameters are rejected`() {
        val dir = tempDir()
        runCatching { LogStore(dir, maxFiles = 0) }.let { assertTrue(it.isFailure) }
        runCatching { LogStore(dir, filePrefix = "../bad") }.let { assertTrue(it.isFailure) }
    }

    @Test
    fun `crash report header round trips`() {
        val report = CrashReport.format(
            timeMillis = 1_700_000_000_000L,
            kind = CrashReport.KIND_ANR,
            threadName = "main",
            summary = "ANR in app",
            stackTrace = "at Foo.bar(Foo.kt:1)",
            recentLogs = "line",
            processName = "app.materialgram",
            appVersion = "1.5.17-r",
            versionCode = 62,
            device = "Test device",
        )
        val header = CrashReport.parseHeader(report)

        assertEquals(1_700_000_000_000L, header.timeMillis)
        assertEquals(CrashReport.KIND_ANR, header.kind)
        assertEquals("ANR in app", header.summary)
        assertTrue(report.contains("App: 1.5.17-r (62)"))
    }

    @Test
    fun `crash report parser tolerates malformed content`() {
        val header = CrashReport.parseHeader("garbage\nTimeMillis: nope\nKind: uncaught")
        assertEquals(0L, header.timeMillis)
        assertEquals(CrashReport.KIND_UNCAUGHT, header.kind)
        assertEquals("", header.summary)
        assertEquals("unknown", CrashReport.parseHeader("").kind)
    }

    @Test
    fun `crash store persists pending reports and marks seen`() {
        val dir = tempDir()
        val store = CrashStore(dir, maxFiles = 3)
        val first = store.write("first", 1_000L)
        val second = store.write("second", 2_000L)
        val duplicate = store.write("duplicate", 2_000L)
        assertNotNull(first)
        assertNotNull(second)
        assertNotNull(duplicate)
        assertEquals(
            listOf(duplicate!!.name, second!!.name, first!!.name),
            store.allReports().map { it.name },
        )
        assertEquals(3, store.pendingReports().size)

        store.markSeen(second)
        assertFalse(store.pendingReports().any { it.name == second.name })
        assertTrue(File(dir, "${second.name}.seen").isFile)

        val third = store.write("third", 3_000L)
        val fourth = store.write("fourth", 4_000L) // maxFiles=3 -> первый отчёт удалён
        assertNotNull(third)
        assertNotNull(fourth)
        assertEquals(3, store.allReports().size)
        assertFalse(File(dir, first.name).isFile)
        assertFalse(File(dir, "${first.name}.seen").isFile)

        store.markAllSeen()
        assertTrue(store.pendingReports().isEmpty())
    }

    private fun tempDir(): File = Files.createTempDirectory("materialgram-log-test").toFile().apply {
        deleteOnExit()
    }
}
