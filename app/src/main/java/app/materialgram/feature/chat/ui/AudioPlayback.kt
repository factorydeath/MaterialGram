package app.materialgram.feature.chat.ui

import android.media.MediaPlayer
import app.materialgram.feature.settings.player.MusicPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Один общий плеер для голосовых: одновременно звучит только одно сообщение. */
object AudioPlayback {
    private var player: MediaPlayer? = null
    private var prepared: Boolean = false
    private var pendingSeek: Float? = null
    private var stopActiveRound: (() -> Unit)? = null

    internal fun setActiveRoundStop(stop: (() -> Unit)?) {
        stopActiveRound = stop
    }

    internal fun clearActiveRoundStop(stop: () -> Unit) {
        if (stopActiveRound === stop) stopActiveRound = null
    }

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
        val f = fraction.coerceIn(0f, 1f)
        val p = player ?: return
        if (!prepared) {
            pendingSeek = f
            _progress.value = f
            return
        }
        val total = runCatching { p.duration }.getOrDefault(0)
        if (total <= 0) return
        runCatching { p.seekTo((f * total).toInt()) }
        _progress.value = f
    }

    fun toggle(fileId: Int, path: String) {
        val active = player
        if (_current.value == fileId && active != null) {
            if (!prepared) return
            if (active.isPlaying) {
                active.pause()
                _playing.value = false
            } else {
                // Музыка из настроек, кружки и голосовые не звучат одновременно.
                MusicPlayer.pause()
                stopActiveRound?.invoke()
                active.start()
                applySpeed(active)
                _playing.value = true
            }
            return
        }
        stop()
        // Музыка из настроек, кружки и голосовые не звучат одновременно.
        MusicPlayer.pause()
        stopActiveRound?.invoke()
        val p = MediaPlayer()
        player = p
        prepared = false
        pendingSeek = null
        _current.value = fileId
        _playing.value = false
        _progress.value = 0f
        try {
            p.setDataSource(path)
            p.setOnCompletionListener { stop() }
            p.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            // prepare() читает файл с диска/сети — на главном потоке это фризы вплоть до ANR.
            p.setOnPreparedListener { mp ->
                if (player !== mp) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                prepared = true
                val seekFrac = pendingSeek
                pendingSeek = null
                val dur = runCatching { mp.duration }.getOrDefault(0)
                if (seekFrac != null && dur > 0) {
                    runCatching { mp.seekTo((seekFrac * dur).toInt()) }
                    _progress.value = seekFrac
                }
                mp.start()
                applySpeed(mp)
                _playing.value = true
            }
            p.prepareAsync()
        } catch (e: Exception) {
            runCatching { p.release() }
            if (player === p) stop()
        }
    }

    /** Обновляет прогресс; вызывается из UI, пока сообщение играет. */
    fun tick() {
        val p = player ?: return
        val total = runCatching { p.duration }.getOrDefault(0)
        if (total > 0) _progress.value = (p.currentPosition.toFloat() / total).coerceIn(0f, 1f)
    }

    fun stop() {
        // Кружок тоже должен замолчать: stop() вызывается и при запуске музыки/другого голосового.
        stopActiveRound?.invoke()
        runCatching { player?.release() }
        player = null
        prepared = false
        pendingSeek = null
        _current.value = null
        _playing.value = false
        _progress.value = 0f
    }
}
