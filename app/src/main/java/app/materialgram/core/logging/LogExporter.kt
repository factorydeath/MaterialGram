package app.materialgram.core.logging

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.core.content.FileProvider
import app.materialgram.BuildConfig
import app.materialgram.core.util.SharedFiles
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Сбор подробного диагностического пакета для отправки разработчику:
 * фоновые логи (ротация), отчёты о падениях (включая системные ANR/нативные),
 * текущий logcat процесса и сведения об устройстве. Все строки проходят
 * через [LogSanitizer]; чужие процессы в отчёт не попадают.
 */
object LogExporter {
    private const val MAX_PERSISTENT_CHARS = 1_500_000
    private const val MAX_CRASH_CHARS = 500_000
    private const val MAX_LOGCAT_LINES = 4_000
    private const val MAX_LOGCAT_CHARS = 600_000
    private const val LOGCAT_TIMEOUT_MS = 4_000L

    private val FILE_STAMP: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US).withZone(ZoneId.systemDefault())

    /** Собирает отчёт в cache/logs и возвращает content:// Uri. null — не удалось собрать. */
    suspend fun export(context: Context, tdlibVersion: String = "—"): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            exportBlocking(context.applicationContext, tdlibVersion)
        }.onFailure {
            AppLog.e("LogExporter", "diagnostics export failed", it)
        }.getOrNull()
    }

    /** Intent для шаринга готового файла. */
    fun shareIntent(uri: Uri): Intent {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "MaterialGram diagnostics")
        intent.clipData = ClipData.newRawUri("diagnostics", uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return intent
    }

    /** Готовый chooser для запуска из Activity/контекста. */
    fun chooser(context: Context, uri: Uri): Intent =
        Intent.createChooser(shareIntent(uri), "Экспорт логов")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun exportBlocking(app: Context, tdlibVersion: String): Uri {
        AppLog.flushNow(800L)
        val dir = File(app.cacheDir, "logs").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val stamp = FILE_STAMP.format(Instant.now())
        val file = File(dir, "materialgram_diagnostics_$stamp.txt")
        file.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine("==== MaterialGram diagnostics ====")
            writer.appendLine("Generated: ${CrashReport.formatTime(System.currentTimeMillis())}")
            writer.appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), ${BuildConfig.RELEASE_TYPE}")
            writer.appendLine("TDLib: $tdlibVersion")
            writer.appendLine("Device: ${DiagnosticsInfo.deviceSummary()}")
            writer.appendLine("Process: ${DiagnosticsInfo.processName()} (pid=${Process.myPid()})")

            writer.appendLine()
            writer.appendLine("==== Persistent logs (sanitized) ====")
            val persistent = collectPersistentLogs(app)
            if (persistent.isBlank()) writer.appendLine("(логов пока нет)")
            else writeSanitized(writer, persistent, MAX_PERSISTENT_CHARS)

            writer.appendLine()
            writer.appendLine("==== Crash reports (sanitized) ====")
            val crashes = collectCrashReports(app)
            if (crashes.isBlank()) writer.appendLine("(сохранённых отчётов о падениях нет)")
            else writeSanitized(writer, crashes, MAX_CRASH_CHARS)

            writer.appendLine()
            writer.appendLine("==== logcat pid=${Process.myPid()} (sanitized) ====")
            val logcat = readLogcat(Process.myPid())
            if (logcat.isBlank()) writer.appendLine("(logcat недоступен)")
            else writeSanitized(writer, logcat, MAX_LOGCAT_CHARS)

            writer.appendLine()
            writer.appendLine("==== end of report ====")
        }
        AppLog.i("LogExporter", "diagnostics exported: ${file.name} (${file.length()} bytes)")
        return FileProvider.getUriForFile(app, SharedFiles.authority(app), file)
    }

    private fun collectPersistentLogs(app: Context): String = buildString {
        val files = DiagnosticsPaths.logFiles(app)
        for (file in files) {
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: continue
            if (text.isEmpty()) continue
            if (isNotEmpty() && !endsWith("\n")) appendLine()
            appendLine("---- ${file.name} ----")
            append(text)
            if (!text.endsWith("\n")) appendLine()
        }
    }

    private fun collectCrashReports(app: Context): String = buildString {
        val crashDir = DiagnosticsPaths.crashesDir(app)
        val reports = CrashStore(crashDir).allReports().asReversed() // от старых к новым
        for (file in reports) {
            val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: continue
            appendLine("---- ${file.name} ----")
            appendLine(text.trim())
            appendLine()
        }
        val legacy = DiagnosticsPaths.legacyCrashFile(app)
        if (legacy.isFile) {
            val text = runCatching { legacy.readText(Charsets.UTF_8) }.getOrNull()
            if (!text.isNullOrBlank()) {
                appendLine("---- crash_last.log (legacy) ----")
                appendLine(text.trim())
                appendLine()
            }
        }
    }

    private fun writeSanitized(writer: java.io.Writer, raw: String, maxChars: Int) {
        val sanitized = LogSanitizer.sanitizeText(raw)
        if (sanitized.length > maxChars) {
            writer.appendLine("(показаны последние $maxChars символов из ${sanitized.length})")
            writer.append(sanitized.takeLast(maxChars))
        } else {
            writer.append(sanitized)
        }
        if (!sanitized.endsWith("\n")) writer.appendLine()
    }

    /**
     * Читает logcat только текущего процесса. Процесс ограничен по времени и числу строк,
     * чтобы экспорт не завис и не раздул файл.
     */
    private fun readLogcat(pid: Int): String {
        val process = try {
            ProcessBuilder("logcat", "-d", "--pid=$pid", "-v", "threadtime")
                .redirectErrorStream(true)
                .start()
        } catch (e: Exception) {
            AppLog.w("LogExporter", "cannot start logcat", e)
            return ""
        }
        val lines = ArrayDeque<String>()
        // Чтение выносим в отдельный поток: readLine() на зависшем logcat не должен вешать экспорт.
        val readerThread = Thread({
            try {
                process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        synchronized(lines) {
                            lines.addLast(line)
                            if (lines.size > MAX_LOGCAT_LINES) lines.removeFirst()
                        }
                    }
                }
            } catch (_: Throwable) {
                // Процесс может быть убит по таймауту — уже прочитанные строки сохраняем.
            }
        }, "MaterialGram-LogcatReader").apply {
            isDaemon = true
            start()
        }
        try {
            readerThread.join(LOGCAT_TIMEOUT_MS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        if (readerThread.isAlive) {
            AppLog.w("LogExporter", "logcat read timed out")
            process.destroyForcibly()
            runCatching { readerThread.join(500L) }
        } else {
            try {
                if (!process.waitFor(1, TimeUnit.SECONDS)) process.destroyForcibly()
            } catch (_: Exception) {
                process.destroyForcibly()
            }
        }
        return synchronized(lines) { lines.joinToString("\n") }
    }
}
