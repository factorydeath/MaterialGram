package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.mutableFloatStateOf
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import androidx.compose.ui.viewinterop.AndroidView
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.component.rememberMiniThumb
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.MediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/** Голосовые и кружки меньше этого размера скачиваются сами, как в официальном клиенте. */
private const val AutoDownloadLimit = 8L shl 20
private const val WaveBars = 36
private val RoundSize = 200.dp

private fun formatDuration(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** Раскладывает 5-битную волну TDLib в [bars] столбиков высотой 0..1. */
private fun decodeWaveform(data: ByteArray?, bars: Int): FloatArray {
    val total = if (data == null) 0 else data.size * 8 / 5
    if (data == null || total == 0) return FloatArray(bars) { 0.25f }
    val values = IntArray(total) { i ->
        var v = 0
        for (b in 0 until 5) {
            val bit = i * 5 + b
            if (((data[bit / 8].toInt() shr (bit % 8)) and 1) == 1) v = v or (1 shl b)
        }
        v
    }
    return FloatArray(bars) { k ->
        val from = k * total / bars
        val to = minOf(total, maxOf(from + 1, (k + 1) * total / bars))
        var max = 0
        for (j in from until to) max = maxOf(max, values[j])
        (max / 31f).coerceIn(0.12f, 1f)
    }
}

/** Голосовое сообщение: кнопка, волна с прогрессом, длительность. */
@Composable
fun VoiceNoteRow(media: MediaItem, viewModel: ChatViewModel, full: FileState) {
    val current by AudioPlayback.current.collectAsState()
    val playing by AudioPlayback.playing.collectAsState()
    val progress by AudioPlayback.progress.collectAsState()
    val isCurrent = current == media.fileId
    val active = isCurrent && playing

    LaunchedEffect(media.fileId) {
        if (media.size in 1..AutoDownloadLimit) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    LaunchedEffect(active) {
        while (active) {
            AudioPlayback.tick()
            delay(100)
        }
    }

    val bars = remember(media.waveform) { decodeWaveform(media.waveform, WaveBars) }
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val motion = MaterialTheme.motionScheme
    val iconFadeSpec: FiniteAnimationSpec<Float> = if (lowTier) tween(100) else motion.defaultEffectsSpec()
    val played = androidx.compose.material3.LocalContentColor.current
    val rest = played.copy(alpha = 0.35f)

    Column(Modifier.widthIn(max = 240.dp)) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Кнопка воспроизведения — акцентный круг.
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button) {
                    val path = full.path
                    when {
                        path != null -> AudioPlayback.toggle(media.fileId, path)
                        !full.active -> viewModel.download(media.fileId, 16)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val tint = MaterialTheme.colorScheme.onPrimary
            val state = when {
                full.active -> 0
                full.path == null -> 1
                active -> 2
                else -> 3
            }
            Crossfade(targetState = state, animationSpec = iconFadeSpec, label = "voiceIcon") { st ->
                when (st) {
                    0 -> LoadingIndicator(Modifier.size(28.dp), color = tint)
                    1 -> Icon(Icons.Filled.Download, tr("Скачать"), tint = tint)
                    2 -> Icon(Icons.Filled.Pause, tr("Пауза"), tint = tint)
                    else -> Icon(Icons.Filled.PlayArrow, tr("Воспроизвести"), tint = tint)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        val speed by AudioPlayback.speed.collectAsState()
        Column(Modifier.weight(1f)) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(media.fileId, isCurrent, full.path) {
                        detectTapGestures { offset ->
                            val path = full.path ?: return@detectTapGestures
                            val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            if (!isCurrent) AudioPlayback.toggle(media.fileId, path)
                            AudioPlayback.seekTo(frac)
                        }
                    },
            ) {
                val step = size.width / WaveBars
                val barWidth = step * 0.6f
                val shown = if (isCurrent) progress else 0f
                bars.forEachIndexed { i, level ->
                    val h = size.height * level.coerceIn(0f, 1f)
                    drawRoundRect(
                        color = if ((i + 0.5f) / WaveBars <= shown) played else rest,
                        topLeft = Offset(i * step, (size.height - h) / 2f),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val elapsed = if (isCurrent && media.duration > 0) (progress * media.duration).toInt() else media.duration
                Text(
                    formatDuration(elapsed),
                    style = MaterialTheme.typography.labelSmall,
                    color = rest.copy(alpha = 0.72f),
                )
                if (isCurrent) {
                    val speedText = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "×"
                    Text(
                        speedText,
                        style = MaterialTheme.typography.labelSmall,
                        color = played,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(played.copy(alpha = 0.12f))
                            .clickable { AudioPlayback.cycleSpeed() }
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
    // Расшифровка распознавания речи (recognizeSpeech): текст/прогресс/кнопка под волной.
    val speechText = media.speechText
    var speechRequested by remember(media.fileId, media.speechPending, speechText, media.speechFailed) {
        mutableStateOf(false)
    }
    when {
        speechText != null -> Text(
            speechText,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 62.dp, end = 8.dp, bottom = 6.dp),
        )
        media.speechPending || speechRequested -> Row(
            Modifier.padding(start = 62.dp, end = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LoadingIndicator(Modifier.size(14.dp))
            Text(
                tr("Расшифровка…"),
                style = MaterialTheme.typography.bodySmall,
                color = rest.copy(alpha = 0.72f),
            )
        }
        media.canRecognizeSpeech -> TextButton(
            onClick = {
                speechRequested = true
                viewModel.recognizeSpeech(media.sourceChatId, media.sourceMessageId)
            },
            modifier = Modifier.padding(start = 54.dp, bottom = 2.dp),
        ) {
            Text(tr(if (media.speechFailed) "Повторить расшифровку" else "Расшифровать"))
        }
    }
    }
}

/** Видеосообщение-кружок: превью, по нажатию играет прямо в круге; при отправке показывает прогресс/ошибку. */
@Composable
fun VideoNoteView(
    media: MediaItem,
    viewModel: ChatViewModel,
    full: FileState,
    timeLabel: String? = null,
    sending: Boolean = false,
    failed: Boolean = false,
    canRetry: Boolean = false,
    sendError: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.let { viewModel.download(it, 16) }
    }
    LaunchedEffect(media.fileId) {
        if (media.size in 1..AutoDownloadLimit) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    val mini = rememberMiniThumb(media.miniThumb)
    val previewBitmap = rememberFileBitmap(preview.path, 512)
    var playing by remember { mutableStateOf(false) }
    // Прогресс воспроизведения 0..1 для кольца вокруг кружка.
    var playProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) { if (!playing) playProgress = 0f }
    val shownPlayProgress by animateFloatAsState(playProgress, tween(120, easing = LinearEasing), label = "roundPlayProgress")

    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val motion = MaterialTheme.motionScheme
    val fadeSpec: FiniteAnimationSpec<Float> = if (lowTier) tween(100) else motion.defaultEffectsSpec()
    val overlayAlpha by animateFloatAsState(if (playing) 0f else 1f, fadeSpec, label = "roundOverlayAlpha")

    // При просмотре кружок плавно увеличивается почти на всю ширину экрана, после — возвращается.
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val expanded = (screenWidth * 0.75f).coerceIn(RoundSize, 320.dp)
    val sizeSpec: FiniteAnimationSpec<Dp> = if (lowTier) tween(160) else motion.defaultSpatialSpec()
    val roundSize by animateDpAsState(if (playing) expanded else RoundSize, sizeSpec, label = "roundSize")
    val uploading = sending || full.uploading
    val uploadProgress = if (full.total > 0) (full.uploaded.toFloat() / full.total).coerceIn(0f, 1f) else null

    // Время отправки — ВНЕ круга (под ним), чтобы не перекрывать видео и не обрезаться обводкой.
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(contentAlignment = Alignment.Center) {
        when {
            failed -> Box(
                Modifier
                    .size(roundSize + 12.dp)
                    .clip(CircleShape)
                    .border(3.dp, MaterialTheme.colorScheme.error, CircleShape),
            )
            uploading -> if (uploadProgress != null) {
                // Пока кружок уходит в Telegram, кольцо показывает прогресс отправки.
                app.materialgram.core.ui.component.CircularWavyProgressIndicator(
                    progress = { uploadProgress },
                    modifier = Modifier.size(roundSize + 14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp,
                    wavelength = 40.dp,
                )
            } else {
                app.materialgram.core.ui.component.CircularWavyProgressIndicator(
                    modifier = Modifier.size(roundSize + 14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp,
                    wavelength = 40.dp,
                )
            }
            playing || full.active -> {
                // Кольцо = прогресс: при воспроизведении — сколько проиграно, при загрузке — сколько скачано.
                // Пройденная часть волнистая, оставшаяся — ровная дорожка.
                app.materialgram.core.ui.component.CircularWavyProgressIndicator(
                    progress = {
                        if (playing) shownPlayProgress
                        else if (full.total > 0) full.downloaded.toFloat() / full.total else 0f
                    },
                    modifier = Modifier.size(roundSize + 14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp,
                    wavelength = 40.dp,
                )
            }
        }
        Box(
            Modifier
                .size(roundSize)
                .clip(CircleShape)
                // Кружок — это само видео, а не карточка на подложке: фон только внутри круга,
                // чтобы до загрузки превью не просвечивал чат.
                .background(Color.Black)
                .clickable(role = Role.Button, onClickLabel = tr("Смотреть кружок")) {
                    if (failed) {
                        if (canRetry) onRetry?.invoke()
                        return@clickable
                    }
                    val path = full.path
                    when {
                        playing -> playing = false
                        path != null -> {
                            AudioPlayback.stop()
                            playing = true
                        }
                        !full.active -> viewModel.download(media.fileId, 16)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            mini?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            previewBitmap?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            val path = full.path
            DisposableEffect(playing) {
                val stopCallback = { playing = false }
                if (playing) AudioPlayback.setActiveRoundStop(stopCallback)
                onDispose { AudioPlayback.clearActiveRoundStop(stopCallback) }
            }
            if (playing && path != null) {
                RoundVideoPlayer(path = path, onProgress = { playProgress = it }, onEnded = { playing = false })
            }
            // Поверх видео — только статус отправки/загрузки.
            if (failed) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (canRetry) Icons.Filled.Refresh else Icons.Filled.ErrorOutline,
                        contentDescription = sendError?.takeIf { it.isNotBlank() }?.let { tr("Ошибка отправки: {0}", it) }
                            ?: tr("Не удалось отправить"),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp),
                    )
                }
            } else if (path == null && !full.active && !uploading) {
                Box(
                    Modifier
                        .size(52.dp)
                        .graphicsLayer { alpha = overlayAlpha }
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.46f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Download, tr("Скачать"), tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
    if (timeLabel != null) {
        // Время сообщения под кружком, как у обычной плашки: внутри круга оно закрывало видео.
        Text(
            timeLabel,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    }
}

@Composable
private fun RoundVideoPlayer(path: String, onProgress: (Float) -> Unit, onEnded: () -> Unit) {
    val player = remember(path) { MediaPlayer() }
    var released by remember(player) { mutableStateOf(false) }
    var activeSurface by remember(player) { mutableStateOf<Surface?>(null) }
    var dataSourceSet by remember(player) { mutableStateOf(false) }
    DisposableEffect(player) {
        onDispose {
            released = true
            runCatching { player.setSurface(null) }
            runCatching { player.release() }
            activeSurface?.release()
            activeSurface = null
        }
    }
    // Опрашиваем позицию воспроизведения для кольца вокруг кружка.
    LaunchedEffect(player) {
        while (true) {
            kotlinx.coroutines.delay(50)
            if (released) break
            runCatching {
                if (player.isPlaying && player.duration > 0) {
                    onProgress((player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f))
                }
            }
        }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            TextureView(context).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                        if (released) return
                        try {
                            val surface = Surface(texture)
                            activeSurface?.release()
                            activeSurface = surface
                            player.setSurface(surface)
                            if (!dataSourceSet) {
                                dataSourceSet = true
                                player.setDataSource(path)
                                player.setOnPreparedListener {
                                    if (!released) it.start()
                                }
                                player.setOnCompletionListener { onEnded() }
                                player.setOnErrorListener { _, _, _ ->
                                    onEnded()
                                    true
                                }
                                player.prepareAsync()
                            }
                        } catch (e: Exception) {
                            onEnded()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        runCatching { player.setSurface(null) }
                        activeSurface?.release()
                        activeSurface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
        },
    )
}
