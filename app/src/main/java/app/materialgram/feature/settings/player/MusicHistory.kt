package app.materialgram.feature.settings.player

import androidx.core.content.edit

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Что открывали в разделе «Музыка». */
enum class ViewedKind { PLAYLIST, ALBUM }

/** Запись «Просмотренных»: [id] — id плейлиста ([FAVORITES_ID] для «Понравившихся») или ключ альбома. */
data class ViewedItem(val kind: ViewedKind, val id: String, val name: String)

/**
 * История раздела «Музыка»: «Прослушанные» (треки, которые запускали) и «Просмотренные»
 * (плейлисты и альбомы, которые открывали). Свежие записи — в начале списка. Хранится на устройстве.
 */
object MusicHistory {
    private const val LEGACY_PREFS = "materialgram_music_history"
    private const val PREFS_PREFIX = "materialgram_music_history_"
    private const val KEY_LISTENED = "listened"
    private const val KEY_VIEWED = "viewed"
    private const val KEY_MIGRATED = "migrated_legacy_v1"
    private const val MAX_LISTENED = 200
    private const val MAX_VIEWED = 60

    private var appContext: Context? = null
    private var accountDir: String = "tdlib"

    private fun prefsName(): String = "$PREFS_PREFIX$accountDir"

    private val _listened = MutableStateFlow<List<PlaylistEntry>>(emptyList())
    val listened: StateFlow<List<PlaylistEntry>> = _listened.asStateFlow()

    private val _viewed = MutableStateFlow<List<ViewedItem>>(emptyList())
    val viewed: StateFlow<List<ViewedItem>> = _viewed.asStateFlow()

    fun init(context: Context, account: String = "tdlib") {
        val app = context.applicationContext
        if (appContext != null && accountDir == account) return
        appContext = app
        accountDir = account
        val p = app.getSharedPreferences(prefsName(), Context.MODE_PRIVATE)
        if (!p.contains(KEY_LISTENED) && !p.contains(KEY_VIEWED)) {
            val legacy = app.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            if (!legacy.getBoolean(KEY_MIGRATED, false) &&
                (legacy.contains(KEY_LISTENED) || legacy.contains(KEY_VIEWED))
            ) {
                p.edit(false) {
                    putString(KEY_LISTENED, legacy.getString(KEY_LISTENED, "[]"))
                    putString(KEY_VIEWED, legacy.getString(KEY_VIEWED, "[]"))
                }
                legacy.edit { putBoolean(KEY_MIGRATED, true) }
            }
        }
        _listened.value = runCatching {
            val arr = JSONArray(p.getString(KEY_LISTENED, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                PlaylistEntry(o.getString("key"), o.optString("title"), o.optString("artist"))
            }
        }.getOrDefault(emptyList())
        _viewed.value = runCatching {
            val arr = JSONArray(p.getString(KEY_VIEWED, "[]"))
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ViewedItem(ViewedKind.valueOf(o.getString("kind")), o.getString("id"), o.optString("name"))
            }
        }.getOrDefault(emptyList())
    }

    /** Трек запущен: поднимаем его наверх списка, дубликаты схлопываются. */
    fun trackPlayed(t: MusicTrack) {
        val entry = PlaylistEntry(t.key, t.title, t.artist)
        if (_listened.value.firstOrNull()?.key == entry.key) return
        _listened.value = (listOf(entry) + _listened.value.filterNot { it.key == entry.key }).take(MAX_LISTENED)
        saveListened()
    }

    /** Плейлист или альбом открыт. */
    fun opened(kind: ViewedKind, id: String, name: String) {
        val item = ViewedItem(kind, id, name)
        if (_viewed.value.firstOrNull()?.let { it.kind == kind && it.id == id && it.name == name } == true) return
        _viewed.value = (listOf(item) + _viewed.value.filterNot { it.kind == kind && it.id == id }).take(MAX_VIEWED)
        saveViewed()
    }

    fun clearListened() {
        _listened.value = emptyList()
        saveListened()
    }

    fun clearViewed() {
        _viewed.value = emptyList()
        saveViewed()
    }

    private fun saveListened() {
        val arr = JSONArray()
        _listened.value.forEach { arr.put(JSONObject().put("key", it.key).put("title", it.title).put("artist", it.artist)) }
        appContext?.getSharedPreferences(prefsName(), Context.MODE_PRIVATE)?.edit { putString(KEY_LISTENED, arr.toString()) }
    }

    private fun saveViewed() {
        val arr = JSONArray()
        _viewed.value.forEach { arr.put(JSONObject().put("kind", it.kind.name).put("id", it.id).put("name", it.name)) }
        appContext?.getSharedPreferences(prefsName(), Context.MODE_PRIVATE)?.edit { putString(KEY_VIEWED, arr.toString()) }
    }
}
