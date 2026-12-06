package app.materialgram.feature.assistant.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject

/** Реплика диалога для запроса к облачной модели. */
data class AiTurn(val role: Role, val text: String) {
    enum class Role { USER, ASSISTANT }
}

/**
 * Облачная модель через OpenAI-совместимый API NVIDIA.
 * Ответ читается потоком SSE: каждое значение — накопленный текст на текущий момент.
 * Соединение живёт только на время запроса; [cancel] рвёт его при «Стоп».
 */
class AiCloudEngine(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
) {
    private val active = AtomicReference<HttpURLConnection?>(null)

    fun stream(system: String, history: List<AiTurn>): Flow<String> = flow {
        val url = URL(baseUrl.trimEnd('/') + "/chat/completions")
        val messages = JSONArray().apply {
            if (system.isNotBlank()) put(JSONObject().put("role", "system").put("content", system))
            history.forEach { turn ->
                put(
                    JSONObject()
                        .put("role", if (turn.role == AiTurn.Role.USER) "user" else "assistant")
                        .put("content", turn.text),
                )
            }
        }
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("stream", true)
            .put("temperature", 0.5)
            // Nemotron — reasoning-модель: часть лимита уходит на размышление, поэтому берём с запасом.
            .put("max_tokens", 4096)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 180_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("User-Agent", "MaterialGram")
            setFixedLengthStreamingMode(body.size)
        }
        active.set(conn)
        try {
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val raw = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val detail = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                        ?: JSONObject(raw).optString("message")
                }.getOrNull().orEmpty().ifBlank { raw.take(300) }
                throw IOException("NVIDIA API: HTTP $code" + if (detail.isBlank()) "" else " — $detail")
            }
            val acc = StringBuilder()
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload == "[DONE]") break
                    if (payload.isEmpty()) continue
                    val chunk = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                    val deltaObj = chunk.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("delta")
                    val delta = if (deltaObj != null && !deltaObj.isNull("content")) {
                        deltaObj.optString("content", "")
                    } else {
                        ""
                    }
                    if (delta.isNotEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
        } finally {
            if (active.compareAndSet(conn, null)) conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    /** Прерывает текущий запрос, не ломая движок для следующего сообщения. */
    fun cancel() {
        active.getAndSet(null)?.disconnect()
    }
}
