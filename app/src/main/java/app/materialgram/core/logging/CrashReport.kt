package app.materialgram.core.logging

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Формат текстового отчёта о падении и разбор его заголовка. Не зависит от Android. */
object CrashReport {
    const val KIND_UNCAUGHT = "uncaught"
    const val KIND_NATIVE = "native"
    const val KIND_ANR = "anr"
    const val KIND_INIT = "init"

    private const val KEY_TIME_MS = "TimeMillis"
    private const val KEY_KIND = "Kind"
    private const val KEY_SUMMARY = "Summary"

    private val TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).withZone(ZoneId.systemDefault())

    fun formatTime(timeMillis: Long): String = TIME_FORMAT.format(Instant.ofEpochMilli(timeMillis))

    fun kindTitle(kind: String): String = when (kind) {
        KIND_UNCAUGHT -> "сбой в коде приложения"
        KIND_NATIVE -> "нативный сбой"
        KIND_ANR -> "зависание приложения (ANR)"
        KIND_INIT -> "ошибка инициализации"
        else -> "аварийное завершение"
    }

    fun format(
        timeMillis: Long,
        kind: String,
        threadName: String?,
        summary: String,
        stackTrace: String,
        recentLogs: String,
        processName: String,
        appVersion: String,
        versionCode: Int,
        device: String,
    ): String = buildString {
        appendLine("==== MaterialGram crash report ====")
        appendLine("Time: ${formatTime(timeMillis)}")
        appendLine("$KEY_TIME_MS: $timeMillis")
        appendLine("$KEY_KIND: $kind")
        appendLine("$KEY_SUMMARY: ${summary.replace('\n', ' ').take(500)}")
        appendLine("Process: $processName")
        appendLine("App: $appVersion ($versionCode)")
        appendLine("Device: $device")
        if (!threadName.isNullOrBlank()) appendLine("Thread: $threadName")
        appendLine("---- Stack trace ----")
        appendLine(stackTrace.trim().ifBlank { "(стек-трейс недоступен)" })
        appendLine("---- Recent app log (tail) ----")
        appendLine(recentLogs.trim().ifBlank { "(лог пуст)" })
    }

    data class Header(
        val timeMillis: Long,
        val kind: String,
        val summary: String,
    )

    /** Читает заголовок отчёта; безопасно возвращает значения по умолчанию для повреждённых файлов. */
    fun parseHeader(text: String): Header {
        var time = 0L
        var kind = "unknown"
        var summary = ""
        for (line in text.lineSequence().take(12)) {
            when {
                line.startsWith("$KEY_TIME_MS: ") -> time = line.removePrefix("$KEY_TIME_MS: ").trim().toLongOrNull() ?: 0L
                line.startsWith("$KEY_KIND: ") -> kind = line.removePrefix("$KEY_KIND: ").trim()
                line.startsWith("$KEY_SUMMARY: ") -> summary = line.removePrefix("$KEY_SUMMARY: ").trim()
            }
        }
        return Header(time, kind, summary)
    }
}
