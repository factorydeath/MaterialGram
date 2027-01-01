package app.materialgram.feature.chat.data

import androidx.core.content.edit

import android.content.Context
import app.materialgram.core.security.SecureValue
import org.json.JSONArray
import org.json.JSONObject

/** Кастомный эмодзи в черновике: позиция в тексте и id стикера. */
data class DraftEmoji(val offset: Int, val length: Int, val id: Long)

/**
 * Черновик композера. В отличие от состояния Compose, переживает смерть процесса:
 * хранится в SharedPreferences в зашифрованном виде (в тексте бывают личные данные).
 */
data class ChatDraft(
    val text: String,
    val emojis: List<DraftEmoji> = emptyList(),
    val replyToId: Long? = null,
    val replyQuote: String? = null,
    val editMessageId: Long? = null,
    val updatedAt: Long = 0L,
)

// У старого общего файла materialgram_drafts нет сведений о владельцах записей.
internal fun draftPreferencesName(sessionId: String) = "materialgram_drafts_$sessionId"

/**
 * Черновики по ключу «чат + тема/ветка + фильтр Избранного». Один ключ — один композер.
 * Ключи не перечисляются в UI: запись удаляется, когда черновик очищен.
 */
class DraftStore(context: Context, sessionId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(draftPreferencesName(sessionId), Context.MODE_PRIVATE)
    private val lock = Any()

    fun load(key: String): ChatDraft? = synchronized(lock) {
        val raw = prefs.getString(key, null) ?: return null
        val json = SecureValue.decode(raw) ?: return null
        runCatching { fromJson(JSONObject(json)) }.getOrNull()
    }

    fun save(key: String, draft: ChatDraft) = synchronized(lock) {
        val json = toJson(draft.copy(updatedAt = System.currentTimeMillis())).toString()
        prefs.edit { putString(key, SecureValue.encode(json) ?: json) }
        trim()
    }

    fun clear(key: String) = synchronized(lock) {
        prefs.edit { remove(key) }
    }

    fun clearAll() = synchronized(lock) {
        prefs.edit { clear() }
    }

    /**
     * Держим не больше [MAX_DRAFTS] самых свежих записей. Без этого брошенные черновики
     * в каналах и тысячах чатов копились бы бесконечно.
     */
    private fun trim() {
        val all = prefs.all
        if (all.size <= MAX_DRAFTS) return
        val entries = all.mapNotNull { (key, value) ->
            val raw = value as? String ?: return@mapNotNull null
            val updated = runCatching {
                val json = SecureValue.decode(raw) ?: return@runCatching 0L
                fromJson(JSONObject(json)).updatedAt
            }.getOrDefault(0L)
            key to updated
        }.sortedByDescending { it.second }
        prefs.edit {
            entries.drop(MAX_DRAFTS).forEach { remove(it.first) }
        }
    }

    private fun toJson(draft: ChatDraft) = JSONObject().apply {
        put("text", draft.text)
        put("updatedAt", draft.updatedAt)
        draft.replyToId?.let { put("replyToId", it) }
        draft.replyQuote?.let { put("replyQuote", it) }
        draft.editMessageId?.let { put("editMessageId", it) }
        put("emojis", JSONArray().apply {
            draft.emojis.forEach { emoji ->
                put(
                    JSONObject()
                        .put("offset", emoji.offset)
                        .put("length", emoji.length)
                        .put("id", emoji.id),
                )
            }
        })
    }

    private fun fromJson(json: JSONObject): ChatDraft {
        val array = json.optJSONArray("emojis")
        val emojis = buildList {
            if (array != null) {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        DraftEmoji(
                            offset = item.optInt("offset"),
                            length = item.optInt("length"),
                            id = item.optLong("id"),
                        ),
                    )
                }
            }
        }
        return ChatDraft(
            text = json.optString("text"),
            emojis = emojis,
            replyToId = if (json.has("replyToId")) json.optLong("replyToId") else null,
            replyQuote = if (json.has("replyQuote")) json.optString("replyQuote") else null,
            editMessageId = if (json.has("editMessageId")) json.optLong("editMessageId") else null,
            updatedAt = json.optLong("updatedAt"),
        )
    }

    private companion object {
        const val MAX_DRAFTS = 500
    }
}
