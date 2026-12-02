package app.yougram.feature.chat.ui

import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Один общий плеер для голосовых: одновременно звучит только одно сообщение. */
object AudioPlayback {
    private var player: MediaPlayer? = null

    private val Speeds = listOf(1f, 1.5f, 2f)
    private val _current = MutableStateFlow<Int?>(null)

    /** id файла, который сейчас загружен в плеер (играет или на паузе). */
    val current: StateFlow<Int?> = _current.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private fun applySpeed(p: MediaPlayer) {
        val s = _speed.value
        runCatching {
            val playingNow = p.isPlaying
            p.playbackParams = p.playbackParams.setSpeed(s)
            if (!playingNow && p.isPlaying) p.pause()
        }
    }

    fun cycleSpeed() {
        val idx = Speeds.indexOfFirst { kotlin.math.abs(it - _speed.value) < 0.05f }
        _speed.value = Speeds[(idx + 1) % Speeds.size]
        player?.let { if (_playing.value) applySpeed(it) }
    }

    fun seekTo(fraction: Float) {
        val p = player ?: return
        val total = runCatching { p.duration }.getOrDefault(0)
        if (total <= 0) return
        val f = fraction.coerceIn(0f, 1f)
        runCatching { p.seekTo((f * total).toInt()) }
        _progress.value = f
    }

    fun toggle(fileId: Int, path: String) {
        val active = player
        if (_current.value == fileId && active != null) {
            if (active.isPlaying) {
                active.pause()
                _playing.value = false
            } else {
                active.start()
                applySpeed(active)
                _playing.value = true
            }
            return
        }
        stop()
        val p = MediaPlayer()
        try {
            p.setDataSource(path)
            p.setOnCompletionListener { stop() }
            p.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            p.prepare()
            p.start()
            applySpeed(p)
        } catch (e: Exception) {
            runCatching { p.release() }
            return
        }
        player = p
        _current.value = fileId
        _playing.value = true
    }

    /** Обновляет прогресс; вызывается из UI, пока сообщение играет. */
    fun tick() {
        val p = player ?: return
        val total = runCatching { p.duration }.getOrDefault(0)
        if (total > 0) _progress.value = (p.currentPosition.toFloat() / total).coerceIn(0f, 1f)
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        _current.value = null
        _playing.value = false
        _progress.value = 0f
    }
}
