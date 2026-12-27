package app.materialgram.core.logging

import java.io.File
import java.io.FileOutputStream

/**
 * Кольцевое файловое хранилище фоновых логов. Все операции синхронизированы:
 * писатель работает в одном потоке, а аварийная запись может прийти из любого.
 */
internal class LogStore(
    private val dir: File,
    private val maxFileBytes: Long = 2L * 1024 * 1024,
    private val maxFiles: Int = 4,
    private val filePrefix: String = "app",
) {
    private val lock = Any()

    init {
        require(maxFiles >= 1) { "maxFiles must be >= 1" }
        require(filePrefix.matches(Regex("[A-Za-z0-9_]+"))) { "invalid log file prefix" }
    }

    fun ensureDir(): Boolean = dir.isDirectory || dir.mkdirs()

    private fun currentFile(): File = File(dir, "$filePrefix.log")

    private fun rotatedFile(index: Int): File = File(dir, "$filePrefix.$index.log")

    /** Дописывает пачку строк; false — диск недоступен или запись не удалась. */
    fun appendBatch(lines: Collection<String>): Boolean {
        if (lines.isEmpty()) return true
        synchronized(lock) {
            return try {
                if (!ensureDir()) return false
                val text = buildString {
                    lines.forEach { append(it); append('\n') }
                }
                val bytes = text.toByteArray(Charsets.UTF_8)
                val current = currentFile()
                if (current.isFile && current.length() > 0 && current.length() + bytes.size > maxFileBytes) {
                    rotateLocked()
                }
                FileOutputStream(currentFile(), true).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun appendNow(line: String): Boolean = appendBatch(listOf(line))

    private fun rotateLocked() {
        if (maxFiles == 1) {
            currentFile().delete()
            return
        }
        rotatedFile(maxFiles - 1).delete()
        for (i in maxFiles - 2 downTo 1) {
            val src = rotatedFile(i)
            if (src.isFile) {
                val dst = rotatedFile(i + 1)
                dst.delete()
                src.renameTo(dst)
            }
        }
        val current = currentFile()
        if (current.isFile) {
            val dst = rotatedFile(1)
            dst.delete()
            current.renameTo(dst)
        }
    }

    /** Файлы в хронологическом порядке: от самого старого ротированного к текущему. */
    fun filesInOrder(): List<File> = synchronized(lock) {
        val files = ArrayList<File>(maxFiles)
        for (i in maxFiles - 1 downTo 1) {
            val f = rotatedFile(i)
            if (f.isFile && f.length() > 0) files += f
        }
        val current = currentFile()
        if (current.isFile) files += current
        files
    }

    /** Последние [maxChars] символов логов — для отчёта о краше. */
    fun tail(maxChars: Int): String = synchronized(lock) {
        if (maxChars <= 0) return ""
        val text = StringBuilder()
        val files = ArrayList<File>()
        for (i in maxFiles - 1 downTo 1) {
            val f = rotatedFile(i)
            if (f.isFile && f.length() > 0) files += f
        }
        val current = currentFile()
        if (current.isFile && current.length() > 0) files += current
        for (f in files.asReversed()) {
            val part = runCatching { f.readText(Charsets.UTF_8) }.getOrElse { continue }
            text.insert(0, part)
            if (text.length >= maxChars) break
        }
        if (text.length > maxChars) text.substring(text.length - maxChars) else text.toString()
    }
}
