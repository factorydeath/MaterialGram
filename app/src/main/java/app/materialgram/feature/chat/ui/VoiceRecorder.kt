package app.materialgram.feature.chat.ui

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File
import kotlin.math.sqrt

/** Запись голосового в ogg/opus — формат, который Telegram принимает как голосовое сообщение. */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L
    private var pausedAt = 0L
    private var pausedTotal = 0L

    val isRecording: Boolean get() = recorder != null
    val isPaused: Boolean get() = pausedAt > 0L

    /** Активное время записи без учёта пауз. */
    fun activeMs(): Long {
        if (recorder == null || startedAt == 0L) return 0L
        val end = if (pausedAt > 0L) pausedAt else SystemClock.elapsedRealtime()
        return (end - startedAt - pausedTotal).coerceAtLeast(0L)
    }

    /** Текущая громкость записи 0..1 — для живой волны в интерфейсе. */
    fun amplitude(): Float {
        if (pausedAt > 0L) return 0f
        val r = recorder ?: return 0f
        val raw = runCatching { r.maxAmplitude }.getOrDefault(0) / 32767f
        return sqrt(raw.coerceIn(0f, 1f))
    }

    fun start(): Boolean {
        if (recorder != null) return true
        val target = File(context.cacheDir, "voice_${System.currentTimeMillis()}.ogg")
        // Конструктор с контекстом появился в Android 12; до него используется пустой.
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.OGG)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(48000)
            r.setAudioEncodingBitRate(32000)
            r.setOutputFile(target.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = target
            startedAt = SystemClock.elapsedRealtime()
            pausedAt = 0L
            pausedTotal = 0L
            true
        } catch (e: Exception) {
            runCatching { r.release() }
            target.delete()
            false
        }
    }

    /** Ставит запись на паузу (MediaRecorder.pause доступен с API 24, minSdk 29). */
    fun pause(): Boolean {
        val r = recorder ?: return false
        if (pausedAt > 0L) return true
        if (runCatching { r.pause() }.isFailure) return false
        pausedAt = SystemClock.elapsedRealtime()
        return true
    }

    /** Продолжает запись после паузы; время паузы не входит в длительность. */
    fun resume(): Boolean {
        val r = recorder ?: return false
        val p = pausedAt
        if (p == 0L) return true
        if (runCatching { r.resume() }.isFailure) return false
        pausedTotal += (SystemClock.elapsedRealtime() - p).coerceAtLeast(0L)
        pausedAt = 0L
        return true
    }

    /** Останавливает запись; возвращает путь и длительность в секундах или null, если запись слишком короткая. */
    fun stop(): Pair<String, Int>? {
        val r = recorder ?: return null
        val f = file
        val active = activeMs()
        val wasPaused = pausedAt > 0L
        recorder = null
        file = null
        pausedAt = 0L
        pausedTotal = 0L
        startedAt = 0L
        val seconds = ((active + 500L) / 1000L).toInt()
        if (wasPaused) runCatching { r.resume() }
        val ok = runCatching { r.stop() }.isSuccess
        runCatching { r.release() }
        if (!ok || f == null || active < 1000L || seconds < 1) {
            f?.delete()
            return null
        }
        return f.absolutePath to seconds
    }

    fun cancel() {
        val r = recorder ?: return
        val wasPaused = pausedAt > 0L
        recorder = null
        startedAt = 0L
        pausedAt = 0L
        pausedTotal = 0L
        if (wasPaused) runCatching { r.resume() }
        runCatching { r.stop() }
        runCatching { r.release() }
        file?.delete()
        file = null
    }
}
