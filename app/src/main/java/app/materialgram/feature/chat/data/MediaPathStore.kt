package app.materialgram.feature.chat.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Индекс уже скачанных файлов TDLib. Сами файлы лежат в кэше TDLib, но после перезапуска
 * приложения UI не знает локальный путь, пока снова не попросит файл. Индекс убирает
 * мигание «скачать» и лишние запросы для гифок, стикеров, фото и видео.
 *
 * Ключ — постоянный идентификатор файла TDLib (`remote.uniqueId` / `remote.id`), а не
 * числовой `file.id`: он уникален только в пределах запуска TDLib и после перезапуска
 * может достаться другому файлу. Хранилище создаётся с именем каталога аккаунта.
 */
internal class MediaPathStore(context: Context, accountDir: String) {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences("materialgram_media_paths_$accountDir", Context.MODE_PRIVATE)
    private val paths = ConcurrentHashMap<String, String>()

    init {
        val stored = prefs.all
        var dirty = false
        for ((rawKey, value) in stored) {
            // Старые записи по числовому fileId больше нельзя использовать: file.id меняется между запусками.
            if (!rawKey.startsWith(KEY_PREFIX)) {
                dirty = true
                continue
            }
            val key = rawKey.removePrefix(KEY_PREFIX)
            val path = (value as? String)?.takeIf { it.isNotEmpty() && File(it).exists() }
            if (key.isNotEmpty() && path != null) paths[key] = path else dirty = true
        }
        if (dirty || stored.size != paths.size) persist()
    }

    /** Путь к уже скачанному файлу; null, если файл удалён очисткой кэша. */
    fun get(fileKey: String): String? = paths[fileKey]?.takeIf { File(it).exists() }

    fun put(fileKey: String, path: String) {
        if (fileKey.isEmpty() || path.isEmpty()) return
        val previous = paths.put(fileKey, path)
        if (previous == path) return
        if (paths.size > MAX_ENTRIES) {
            // Самые старые записи не нужны: TDLib всё равно отдаст файл по запросу.
            paths.keys.take(paths.size - MAX_ENTRIES).forEach { paths.remove(it) }
            persist()
        } else {
            prefs.edit { putString(KEY_PREFIX + fileKey, path) }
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
            paths.forEach { (key, path) -> putString(KEY_PREFIX + key, path) }
        }
    }

    private companion object {
        const val KEY_PREFIX = "uid:"
        const val MAX_ENTRIES = 2_000
    }
}
