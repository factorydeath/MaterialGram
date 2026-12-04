package app.materialgram.core.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Файлы для других приложений (просмотр, «Поделиться», установщик APK).
 *
 * FileProvider открывает только каталоги `cache/shared`, `cache/logs` и `cache/updates`
 * (см. res/xml/file_paths.xml), поэтому файл TDLib нельзя отдать по его исходному пути:
 * сначала копируем его в `cache/shared`. Копия живёт ограниченное время и не попадает
 * в резервные копии (allowBackup=false).
 */
object SharedFiles {
    private const val DIR = "shared"
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000
    private const val MAX_TOTAL_BYTES = 256L * 1024 * 1024

    /** Authority провайдера из AndroidManifest.xml. */
    fun authority(context: Context): String = "${context.packageName}.files"

    /** Копирует [source] в общий каталог и возвращает content:// Uri для шаринга. */
    suspend fun uri(context: Context, source: File, displayName: String? = null): Uri =
        withContext(Dispatchers.IO) {
            require(source.isFile) { "Файл не найден: ${source.path}" }
            val dir = File(context.cacheDir, DIR).apply { mkdirs() }
            prune(dir)
            val target = File(dir, "${System.nanoTime()}-${safeName(displayName ?: source.name)}")
            source.copyTo(target, overwrite = true)
            FileProvider.getUriForFile(context, authority(context), target)
        }

    /** Сохраняет текст (например, экспорт логов) в общий каталог. */
    suspend fun text(context: Context, name: String, content: String): Uri =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, DIR).apply { mkdirs() }
            prune(dir)
            val target = File(dir, "${System.nanoTime()}-${safeName(name)}")
            target.writeText(content)
            FileProvider.getUriForFile(context, authority(context), target)
        }

    private fun safeName(name: String): String {
        val cleaned = name.map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '-' || ch == '_') ch else '_'
        }.joinToString("").trim('.', '_').take(80)
        return cleaned.ifEmpty { "file" }
    }

    /** Удаляет старые и лишние копии: каталог не должен расти бесконечно. */
    private fun prune(dir: File) {
        val now = System.currentTimeMillis()
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: return
        var total = 0L
        files.forEach { file ->
            val size = file.length()
            total += size
            if (now - file.lastModified() > MAX_AGE_MS || total > MAX_TOTAL_BYTES) {
                if (file.delete()) total -= size
            }
        }
    }
}
