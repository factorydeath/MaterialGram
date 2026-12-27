package app.materialgram.core.logging

import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Хранилище сохранённых отчётов о падениях. Файлы переживают перезапуск процесса,
 * старые отчёты удаляются по кольцу. Отметка «показан пользователю» — отдельный
 * файл `.seen`, чтобы сам отчёт не терялся и всегда попадал в экспорт.
 */
internal class CrashStore(
    private val dir: File,
    private val maxFiles: Int = 12,
) {
    private val lock = Any()

    init {
        require(maxFiles >= 1) { "maxFiles must be >= 1" }
    }

    fun ensureDir(): Boolean = dir.isDirectory || dir.mkdirs()

    /** Синхронно пишет отчёт: вызывается в том числе из обработчика необработанных исключений. */
    fun write(report: String, timeMillis: Long = System.currentTimeMillis()): File? = synchronized(lock) {
        try {
            if (!ensureDir()) return null
            val stamp = STAMP_FORMAT.format(Instant.ofEpochMilli(timeMillis))
            var file = File(dir, "crash_$stamp.log")
            var suffix = 1
            while (file.exists()) {
                file = File(dir, "crash_${stamp}_${suffix++}.log")
            }
            file.writeText(report, Charsets.UTF_8)
            pruneLocked()
            file
        } catch (_: Throwable) {
            null
        }
    }

    /** Все отчёты, от новых к старым (имя содержит метку времени). */
    fun allReports(): List<File> = synchronized(lock) {
        dir.listFiles { f -> f.isFile && isReport(f) }
            ?.sortedByDescending { it.name }
            ?: emptyList()
    }

    /** Отчёты, которые пользователь ещё не видел в диалоге после запуска. */
    fun pendingReports(): List<File> = synchronized(lock) {
        allReports().filterNot { seenFile(it).isFile }
    }

    fun markSeen(file: File) = synchronized(lock) {
        runCatching { ensureDir(); seenFile(file).writeText("1") }
    }

    fun markAllSeen() = synchronized(lock) {
        allReports().forEach { markSeen(it) }
    }

    private fun seenFile(file: File): File = File(dir, file.name + ".seen")

    private fun isReport(file: File): Boolean =
        file.name.startsWith("crash_") && file.name.endsWith(".log")

    private fun pruneLocked() {
        val reports = allReports()
        reports.drop(maxFiles).forEach { old ->
            old.delete()
            seenFile(old).delete()
        }
        // Убираем осиротевшие .seen, чтобы каталог не накапливал мусор.
        val liveSeen = reports.take(maxFiles).map { seenFile(it).name }.toSet()
        dir.listFiles { f -> f.isFile && f.name.endsWith(".seen") && f.name !in liveSeen }
            ?.forEach { it.delete() }
    }

    private companion object {
        val STAMP_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.US).withZone(ZoneId.systemDefault())
    }
}
