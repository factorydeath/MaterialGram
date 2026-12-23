package app.materialgram.feature.chat.data

import androidx.core.content.edit

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Индекс уже скачанных файлов TDLib. Сами файлы лежат в кэше TDLib, но после перезапуска
 * приложения UI не знает локальный путь, пока снова не попросит файл. Индекс убирает
 * мигание «скачать» и лишние запросы для гифок, стикеров, фото и видео.
 *
 * Ключ — fileId в рамках аккаунта: у разных аккаунтов TDLib нумерация независима,
 * поэтому хранилище создаётся с именем каталога аккаунта.
 */
internal class MediaPathStore(context: Context, accountDir: String) {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences("materialgram_media_paths_$accountDir", Context.MODE_PRIVATE)
    private val paths = ConcurrentHashMap<Int, String>()

    init {
        val stored = prefs.all
        var dirty = false
        for ((key, value) in stored) {
            val id = key.toIntOrNull() ?: continue
            val path = (value as? String)?.takeIf { it.isNotEmpty() && File(it).exists() }
            if (path != null) paths[id] = path else dirty = true
        }
        if (dirty || stored.size != paths.size) persist()
    }

    /** Путь к уже скачанному файлу; null, если файл удалён очисткой кэша. */
    fun get(fileId: Int): String? = paths[fileId]?.takeIf { File(it).exists() }

    fun put(fileId: Int, path: String) {
        if (fileId == 0 || path.isEmpty()) return
        val previous = paths.put(fileId, path)
        if (previous == path) return
        if (paths.size > MAX_ENTRIES) {
            // Самые старые записи не нужны: TDLib всё равно отдаст файл по запросу.
            paths.keys.take(paths.size - MAX_ENTRIES).forEach { paths.remove(it) }
            persist()
        } else {
            prefs.edit { putString(fileId.toString(), path) }
        }
    }

    fun pruneMissing() {
        val stale = paths.entries.filter { !File(it.value).exists() }.map { it.key }
        if (stale.isEmpty()) return
        stale.forEach { paths.remove(it) }
        persist()
    }

    fun clear() {
        paths.clear()
        prefs.edit { clear() }
    }

    @Synchronized
    private fun persist() {
        prefs.edit {
            clear()
            paths.forEach { (id, path) -> putString(id.toString(), path) }
        }
    }

    private companion object {
        const val MAX_ENTRIES = 2_000
    }
}
