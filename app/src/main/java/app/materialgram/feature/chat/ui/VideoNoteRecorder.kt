package app.materialgram.feature.chat.ui

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.media.MediaMetadataRetriever
import android.util.Rational
import android.widget.Toast
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.settings.CameraApiChoice
import app.materialgram.core.settings.CameraPrefs
import app.materialgram.core.settings.VideoCameraChoice
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.findActivity
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(markerClass = [ExperimentalCamera2Interop::class])
private fun buildVideoNotePreview(view: PreviewView, useCamera2: Boolean): Preview {
    val builder = Preview.Builder()
    if (useCamera2) {
        Camera2Interop.Extender(builder).apply {
            setCaptureRequestOption(
                CaptureRequest.CONTROL_CAPTURE_INTENT,
                CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_RECORD,
            )
            setCaptureRequestOption(
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON,
            )
            setCaptureRequestOption(
                CaptureRequest.NOISE_REDUCTION_MODE,
                CaptureRequest.NOISE_REDUCTION_MODE_FAST,
            )
            setCaptureRequestOption(
                CaptureRequest.EDGE_MODE,
                CaptureRequest.EDGE_MODE_FAST,
            )
        }
    }
    return builder.build().also { it.surfaceProvider = view.surfaceProvider }
}

/**
 * Запись кружка через CameraX: держит камеру, режет видео на куски при перевороте
 * и склеивает их перед отправкой. UI только рисует превью и вызывает start/finish.
 */
class RoundVideoRecorder(private val context: Context) {
    private class Session(
        val scope: CoroutineScope,
        val onCameraUsed: (Boolean) -> Unit,
        val onError: (String) -> Unit,
        val onTooShort: () -> Unit,
        val onCameraNotReady: () -> Unit,
        val onSend: (path: String, seconds: Int, length: Int) -> Unit,
    ) {
        val segments = mutableListOf<File>()
        var recording: Recording? = null
        var startedAt = 0L
        var finishRequested = false
        var sendOnFinalize = false
        var finished = false
        var delivered = false
        var awaitingFinalize = false
        var pendingStart = false
        var resumeAfterBind = false
        var switching = false
        var pausing = false
        var paused = false
        var pausePending = false
        var muted = false
    }

    private val mainExecutor = ContextCompat.getMainExecutor(context)

    var front by mutableStateOf(true)
        private set
    var zoom by mutableFloatStateOf(0f)
        private set
    var torch by mutableStateOf(false)
        private set
    var hasFlash by mutableStateOf(false)
        private set
    var cameraReady by mutableStateOf(false)
        private set
    var cameraError by mutableStateOf<String?>(null)
        private set
    var recordingState by mutableStateOf(false)
        private set
    var muted by mutableStateOf(false)
        private set
    var switching by mutableStateOf(false)
        private set

    private var cameraPrefs = CameraPrefs()
    private var session: Session? = null
    private var previewView: PreviewView? = null
    private var lifecycleOwner: LifecycleOwner? = null
    private var boundCamera: Camera? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var closed = false
    private var bindGeneration = 0

    fun prepare(
        prefs: CameraPrefs,
        muted: Boolean,
        scope: CoroutineScope,
        onCameraUsed: (Boolean) -> Unit,
        onError: (String) -> Unit,
        onTooShort: () -> Unit,
        onCameraNotReady: () -> Unit,
        onSend: (path: String, seconds: Int, length: Int) -> Unit,
    ) {
        cameraPrefs = prefs
        this.muted = muted
        front = if (prefs.advanced && prefs.rememberLast) prefs.lastFront else prefs.videoCamera == VideoCameraChoice.Main
        zoom = 0f
        torch = false
        hasFlash = false
        cameraReady = false
        cameraError = null
        recordingState = false
        switching = false
        boundCamera = null
        videoCapture = null
        closed = false
        previewView = null
        lifecycleOwner = null
        bindGeneration++
        session = Session(
            scope = scope,
            onCameraUsed = onCameraUsed,
            onError = onError,
            onTooShort = onTooShort,
            onCameraNotReady = onCameraNotReady,
            onSend = onSend,
        ).also { it.muted = muted }
    }

    fun attach(view: PreviewView, owner: LifecycleOwner) {
        if (closed) return
        if (previewView === view && lifecycleOwner === owner && (cameraReady || cameraError != null)) return
        previewView = view
        lifecycleOwner = owner
        bindCamera()
    }

    fun detach(view: PreviewView) {
        if (previewView !== view) return
        previewView = null
        val current = session
        if (current != null && !current.finished && hasPendingWork(current)) {
            finish(send = false)
        }
        if (current == null || !current.awaitingFinalize) unbindAll()
    }

    private fun hasPendingWork(current: Session): Boolean =
        current.recording != null ||
            recordingState ||
            current.pendingStart ||
            current.pausing ||
            current.paused ||
            current.pausePending ||
            current.segments.isNotEmpty()

    fun start(): Boolean {
        val current = session ?: return false
        if (closed || current.finished || current.paused || current.pausing || current.pausePending) return false
        val capture = videoCapture
        if (capture == null) {
            current.pendingStart = true
            return false
        }
        current.pendingStart = false
        if (current.recording != null) return true
        val cameraGranted = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!cameraGranted) {
            current.onError(tr("Нет доступа к камере"))
            return false
        }
        val file = File(context.cacheDir, "round_${System.currentTimeMillis()}.mp4")
        if (current.segments.isEmpty()) current.startedAt = System.currentTimeMillis()
        val started = runCatching {
            val pending = capture.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
            val withAudio = if (current.muted) {
                pending
            } else {
                runCatching { pending.withAudioEnabled() }.getOrElse {
                    current.muted = true
                    muted = true
                    Toast.makeText(context, tr("Микрофон недоступен — пишем без звука"), Toast.LENGTH_SHORT).show()
                    pending
                }
            }
            withAudio.start(mainExecutor) { event -> onRecordEvent(event, file, current) }
        }.getOrElse {
            file.delete()
            recordingState = false
            current.onError(tr("Не удалось начать запись"))
            return false
        }
        current.recording = started
        recordingState = true
        return true
    }

    /** Пауза: закрываем текущий кусок, сохраняя уже записанные сегменты до продолжения. */
    fun pause(): Boolean {
        val current = session ?: return false
        if (closed || current.finished || current.paused || current.pausing) return false
        if (!recordingState || current.switching || current.awaitingFinalize) return false
        val active = current.recording ?: return false
        current.recording = null
        current.pausing = true
        current.pausePending = true
        current.awaitingFinalize = true
        current.paused = true
        recordingState = false
        if (runCatching { active.stop() }.isFailure) {
            current.recording = active
            current.pausing = false
            current.pausePending = false
            current.awaitingFinalize = false
            current.paused = false
            recordingState = true
            return false
        }
        return true
    }

    /** Продолжение после паузы: стартует новый сегмент, прошлые сохраняются для склейки. */
    fun resume(): Boolean {
        val current = session ?: return false
        if (closed || current.finished || !current.paused) return false
        if (current.pausing || current.pausePending || current.awaitingFinalize ||
            current.switching || current.resumeAfterBind
        ) return false
        if (videoCapture == null) return false
        current.paused = false
        if (!start()) {
            if (!current.finished) current.paused = true
            return false
        }
        return true
    }

    fun finish(send: Boolean) {
        val current = session ?: return
        if (current.finished) return
        current.finished = true
        current.sendOnFinalize = send
        val active = current.recording
        if (active == null) {
            // Остановка уже запрошена (переворот камеры, пауза) и ждём Finalize:
            // последний кусок ещё не в segments, поэтому отдаём результат только после Finalize.
            if (current.switching || current.resumeAfterBind || current.pausing || current.awaitingFinalize) {
                current.finishRequested = true
                current.switching = false
                switching = false
                current.resumeAfterBind = false
                current.pausing = false
                current.pausePending = false
                current.paused = false
                recordingState = false
                if (current.awaitingFinalize) return
                val segs = current.segments.toList()
                current.segments.clear()
                if (send && segs.isNotEmpty()) {
                    deliver(current, segs, current.startedAt)
                } else {
                    segs.forEach { it.delete() }
                    if (send) current.onTooShort()
                }
                if (previewView == null) unbindAll()
                return
            }
            if (current.pendingStart) {
                current.pendingStart = false
                recordingState = false
                val segs = current.segments.toList()
                current.segments.clear()
                segs.forEach { it.delete() }
                if (send) current.onCameraNotReady()
                if (previewView == null) unbindAll()
                return
            }
            val segs = current.segments.toList()
            current.segments.clear()
            recordingState = false
            current.paused = false
            current.pausing = false
            current.pausePending = false
            if (send && segs.isNotEmpty()) {
                deliver(current, segs, current.startedAt)
            } else {
                segs.forEach { it.delete() }
                if (send) current.onTooShort()
            }
            if (previewView == null) unbindAll()
            return
        }
        if (current.switching || current.pausing) {
            // stop() уже вызывался для смены камеры/паузы — не зовём его повторно.
            current.recording = null
            current.finishRequested = true
            current.switching = false
            switching = false
            current.resumeAfterBind = false
            current.pausing = false
            current.pausePending = false
            current.paused = false
            current.awaitingFinalize = true
            recordingState = false
            return
        }
        current.recording = null
        current.finishRequested = true
        current.awaitingFinalize = true
        current.pausing = false
        current.pausePending = false
        current.paused = false
        recordingState = false
        if (runCatching { active.stop() }.isFailure) {
            current.awaitingFinalize = false
            val segs = current.segments.toList()
            current.segments.clear()
            if (send && segs.isNotEmpty()) {
                deliver(current, segs, current.startedAt)
            } else {
                segs.forEach { it.delete() }
                if (send) current.onError(tr("Запись не удалась"))
            }
        }
        if (previewView == null && !current.awaitingFinalize) unbindAll()
    }

    fun release() {
        closed = true
        val current = session
        if (current != null && !current.finished && hasPendingWork(current)) {
            finish(send = false)
        }
        if (current == null || !current.awaitingFinalize) unbindAll()
        previewView = null
        lifecycleOwner = null
        bindGeneration++
    }

    fun flipCamera() {
        if (!cameraReady) return
        val current = session
        if (recordingState && current?.recording != null && !current.switching && !current.pausing) {
            current.switching = true
            current.awaitingFinalize = true
            switching = true
            if (runCatching { current.recording?.stop() }.isFailure) {
                current.switching = false
                current.awaitingFinalize = false
                switching = false
            }
        } else if (!recordingState) {
            if (current != null && (current.pausing || current.pausePending || current.awaitingFinalize ||
                    current.switching || current.resumeAfterBind)
            ) return
            front = !front
            current?.onCameraUsed?.invoke(front)
            bindCamera()
        }
    }

    fun toggleTorch() {
        if (!hasFlash) return
        torch = !torch
        boundCamera?.cameraControl?.enableTorch(torch)
    }

    fun setZoomLevel(value: Float) {
        zoom = value.coerceIn(0f, 1f)
        boundCamera?.cameraControl?.setLinearZoom(zoom)
    }

    fun retry() {
        cameraError = null
        bindCamera()
    }

    private fun bindCamera() {
        val view = previewView ?: return
        val owner = lifecycleOwner ?: return
        if (closed) return
        val generation = ++bindGeneration
        cameraError = null
        cameraReady = false
        videoCapture = null
        boundCamera = null
        hasFlash = false
        torch = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (closed || generation != bindGeneration || previewView !== view) return@addListener
            runCatching {
                val cameraProvider = providerFuture.get()
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

                fun bind(withViewPort: Boolean): Pair<Camera, VideoCapture<Recorder>> {
                    val preview = buildVideoNotePreview(view, useCamera2 = cameraPrefs.cameraApi == CameraApiChoice.Camera2)
                    val capture = VideoCapture.withOutput(
                        Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.from(Quality.SD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)),
                            )
                            .build(),
                    )
                    val camera = if (withViewPort) {
                        val group = UseCaseGroup.Builder()
                            .setViewPort(
                                ViewPort.Builder(
                                    Rational(1, 1),
                                    view.display?.rotation ?: android.view.Surface.ROTATION_0,
                                ).build(),
                            )
                            .addUseCase(preview)
                            .addUseCase(capture)
                            .build()
                        cameraProvider.bindToLifecycle(owner, selector, group)
                    } else {
                        cameraProvider.bindToLifecycle(owner, selector, preview, capture)
                    }
                    return camera to capture
                }

                cameraProvider.unbindAll()
                val bound = runCatching { bind(withViewPort = true) }.getOrElse {
                    cameraProvider.unbindAll()
                    bind(withViewPort = false)
                }
                boundCamera = bound.first
                videoCapture = bound.second
                cameraReady = true
                hasFlash = bound.first.cameraInfo.hasFlashUnit()
                zoom = 0f
                torch = false
                bound.first.cameraControl.setLinearZoom(0f)
                val current = session
                if (current != null && !current.finished) {
                    if (current.resumeAfterBind) {
                        current.resumeAfterBind = false
                        current.switching = false
                        switching = false
                        start()
                    } else if (current.pendingStart) {
                        start()
                    }
                }
            }.onFailure {
                if (generation != bindGeneration) return@onFailure
                cameraReady = false
                videoCapture = null
                boundCamera = null
                hasFlash = false
                torch = false
                recordingState = false
                val message = tr("Не удалось включить камеру")
                cameraError = message
                val current = session
                if (current != null && !current.finished) {
                    finish(send = false)
                    current.onError(message)
                }
            }
        }, mainExecutor)
    }

    private fun unbindAll() {
        val provider = runCatching { ProcessCameraProvider.getInstance(context).get() }.getOrNull()
        runCatching { provider?.unbindAll() }
        cameraReady = false
        videoCapture = null
        boundCamera = null
        hasFlash = false
        torch = false
    }

    private fun onRecordEvent(event: VideoRecordEvent, file: File, current: Session) {
        if (event !is VideoRecordEvent.Finalize) return
        if (current !== session) {
            if (!event.hasError() && file.length() > 0) current.segments.add(file) else file.delete()
            if (current.sendOnFinalize && !current.delivered) {
                val segs = current.segments.toList()
                current.segments.clear()
                if (segs.isNotEmpty()) {
                    deliver(current, segs, current.startedAt)
                } else {
                    current.delivered = true
                    current.onError(tr("Запись не удалась"))
                }
            } else {
                current.segments.forEach { it.delete() }
                current.segments.clear()
            }
            return
        }
        current.awaitingFinalize = false
        if (!event.hasError() && file.length() > 0) current.segments.add(file) else file.delete()
        when {
            current.finishRequested -> {
                current.recording = null
                current.switching = false
                switching = false
                current.resumeAfterBind = false
                current.pausing = false
                current.pausePending = false
                current.paused = false
                recordingState = false
                val segs = current.segments.toList()
                current.segments.clear()
                if (current.sendOnFinalize && !current.delivered) {
                    if (segs.isNotEmpty()) {
                        deliver(current, segs, current.startedAt)
                    } else {
                        current.delivered = true
                        current.onError(tr("Запись не удалась"))
                    }
                } else {
                    segs.forEach { it.delete() }
                }
            }
            current.switching -> {
                current.recording = null
                current.resumeAfterBind = true
                front = !front
                current.onCameraUsed(front)
                bindCamera()
            }
            current.pausing -> {
                current.recording = null
                current.pausing = false
                current.pausePending = false
                current.paused = true
            }
            else -> {
                val orphaned = current.recording != null
                current.recording = null
                current.switching = false
                switching = false
                current.resumeAfterBind = false
                current.pausing = false
                current.pausePending = false
                current.paused = false
                recordingState = false
                val segs = current.segments.toList()
                current.segments.clear()
                segs.forEach { it.delete() }
                if (orphaned && !current.finished) {
                    current.finished = true
                    current.onError(tr("Запись не удалась"))
                }
            }
        }
        if (previewView == null || closed) unbindAll()
    }

    private fun deliver(current: Session, segments: List<File>, startedAt: Long) {
        if (current.delivered) return
        current.delivered = true
        val valid = segments.filter { it.exists() && it.length() > 0 }
        val elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        if (valid.isEmpty()) {
            current.onError(tr("Запись не удалась"))
            return
        }
        if (valid.size == 1) {
            current.scope.launch(Dispatchers.IO) { emit(current, valid[0], elapsed) }
            return
        }
        val out = File(context.cacheDir, "round_${System.currentTimeMillis()}_m.mp4")
        mergeSegments(context, valid, out) { ok ->
            if (ok && out.length() > 0) {
                valid.forEach { it.delete() }
                current.scope.launch(Dispatchers.IO) { emit(current, out, elapsed) }
            } else {
                out.delete()
                val salvage = valid.firstOrNull { it.exists() && it.length() > 0 }
                if (salvage != null) {
                    valid.filter { it != salvage }.forEach { it.delete() }
                    Toast.makeText(context, tr("Не удалось склеить запись"), Toast.LENGTH_SHORT).show()
                    current.scope.launch(Dispatchers.IO) { emit(current, salvage, elapsed) }
                } else {
                    current.onError(tr("Не удалось склеить запись"))
                }
            }
        }
    }

    private suspend fun emit(current: Session, file: File, elapsed: Int) {
        val side = squareSide(file)
        val seconds = mediaSeconds(file, fallback = elapsed).coerceIn(0, 60)
        if (seconds < 1) {
            file.delete()
            withContext(Dispatchers.Main) { current.onTooShort() }
            return
        }
        withContext(Dispatchers.Main) { current.onSend(file.absolutePath, seconds, side) }
    }
}

/**
 * Полноэкранный слой записи кружка, как в Telegram: круглое превью по центру,
 * кольцо прогресса, переворот камеры и вспышка слева внизу, зум справа.
 * Нижняя панель с таймером и кнопкой записи остаётся поверх этого слоя.
 */
@Composable
fun RoundCameraLayer(
    recorder: RoundVideoRecorder,
    cameraPrefs: CameraPrefs,
    topInset: Dp,
    bottomInset: Dp,
    elapsedMs: () -> Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scheme = MaterialTheme.colorScheme
    val rootView = LocalView.current
    val density = LocalDensity.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(180, easing = RecordEnterEasing),
        label = "roundCameraEnter",
    )

    DisposableEffect(Unit) {
        val previousKeep = rootView.keepScreenOn
        rootView.keepScreenOn = true
        val window = rootView.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, rootView) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            rootView.keepScreenOn = previousKeep
            if (controller != null) {
                if (previousStatus != null) controller.isAppearanceLightStatusBars = previousStatus
                if (previousNav != null) controller.isAppearanceLightNavigationBars = previousNav
            }
        }
    }

    DisposableEffect(previewView) {
        val view = previewView
        if (view != null) recorder.attach(view, lifecycleOwner)
        onDispose { if (view != null) recorder.detach(view) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = enter }
                .background(Color.Black.copy(alpha = 0.86f)),
        )
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(top = topInset, bottom = bottomInset),
            contentAlignment = Alignment.Center,
        ) {
            val previewSize = minOf(maxWidth * 0.68f, maxHeight * 0.62f, 300.dp).coerceAtLeast(160.dp)
            val halfHeightPx = with(density) { maxHeight.toPx() / 2f }
            Box(
                Modifier
                    .size(previewSize + 28.dp)
                    .graphicsLayer {
                        val s = 0.1f + 0.9f * enter
                        scaleX = s
                        scaleY = s
                        alpha = enter
                        translationY = (1f - enter) * halfHeightPx
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = previewSize.toPx() / 2f + 5.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.20f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    val progress = (elapsedMs() / RecordMaxMs.toFloat()).coerceIn(0f, 1f)
                    if (progress > 0.001f) {
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                Box(
                    Modifier.size(previewSize).clip(CircleShape).background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewView = this
                            }
                        },
                    )
                    if (!recorder.cameraReady && recorder.cameraError == null) {
                        LoadingIndicator(Modifier.size(32.dp), color = Color.White)
                    }
                    recorder.cameraError?.let { error ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = error,
                                tint = scheme.error,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                error,
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            FilledTonalButton(onClick = { recorder.retry() }) {
                                Text(tr("Повторить"))
                            }
                        }
                    }
                    if (recorder.muted) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.MicOff,
                                contentDescription = tr("Микрофон недоступен — пишем без звука"),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = bottomInset + 16.dp)
                .graphicsLayer { alpha = enter },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
            ) {
                Row {
                    IconButton(
                        onClick = { recorder.flipCamera() },
                        enabled = recorder.cameraReady && !recorder.switching,
                    ) {
                        Icon(Icons.Filled.FlipCameraAndroid, contentDescription = tr("Сменить камеру"))
                    }
                    if (recorder.hasFlash) {
                        IconButton(
                            onClick = { recorder.toggleTorch() },
                            enabled = recorder.cameraReady,
                        ) {
                            Icon(
                                if (recorder.torch) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (recorder.torch) tr("Выключить вспышку") else tr("Включить вспышку"),
                            )
                        }
                    }
                }
            }
        }

        if (cameraPrefs.advanced && cameraPrefs.zoomSlider && recorder.cameraReady) {
            VerticalZoomSlider(
                zoom = recorder.zoom,
                onZoom = { recorder.setZoomLevel(it) },
                onZoomEnd = { if (!cameraPrefs.staticZoom) recorder.setZoomLevel(0f) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .graphicsLayer { alpha = enter },
            )
        }
    }
}

@Composable
private fun VerticalZoomSlider(
    zoom: Float,
    onZoom: (Float) -> Unit,
    onZoomEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val currentZoom by rememberUpdatedState(zoom)
    val currentOnZoom by rememberUpdatedState(onZoom)
    val currentOnZoomEnd by rememberUpdatedState(onZoomEnd)
    var heightPx by remember { mutableFloatStateOf(1f) }
    Box(
        modifier = modifier
            .width(32.dp)
            .height(150.dp)
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val startY = down.position.y
                    currentOnZoom((1f - startY / heightPx).coerceIn(0f, 1f))
                    var lastY = startY
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val y = change.position.y
                        val delta = y - lastY
                        lastY = y
                        currentOnZoom((currentZoom - delta / heightPx).coerceIn(0f, 1f))
                        change.consume()
                    }
                    currentOnZoomEnd()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val top = 8.dp.toPx()
            val bottom = size.height - 8.dp.toPx()
            val trackWidth = 4.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(cx - trackWidth / 2f, top),
                size = Size(trackWidth, bottom - top),
                cornerRadius = CornerRadius(trackWidth / 2f),
            )
            val thumbY = bottom - (bottom - top) * currentZoom.coerceIn(0f, 1f)
            drawCircle(color = Color.White, radius = 8.dp.toPx(), center = Offset(cx, thumbY))
            drawCircle(color = scheme.primary, radius = 4.dp.toPx(), center = Offset(cx, thumbY))
        }
    }
}

/** Склейка кусков записи в один mp4 (Media3 Transformer сам выравнивает поворот и размер). */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun mergeSegments(context: Context, files: List<File>, out: File, onDone: (Boolean) -> Unit) {
    runCatching {
        val sequence = androidx.media3.transformer.EditedMediaItemSequence.Builder().apply {
            files.forEach {
                addItem(
                    androidx.media3.transformer.EditedMediaItem.Builder(
                        androidx.media3.common.MediaItem.fromUri(android.net.Uri.fromFile(it)),
                    ).build(),
                )
            }
        }.build()
        val composition = androidx.media3.transformer.Composition.Builder(sequence).build()
        androidx.media3.transformer.Transformer.Builder(context)
            .addListener(object : androidx.media3.transformer.Transformer.Listener {
                override fun onCompleted(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult,
                ) = onDone(true)

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult,
                    exportException: androidx.media3.transformer.ExportException,
                ) = onDone(false)
            })
            .build()
            .start(composition, out.absolutePath)
    }.onFailure { onDone(false) }
}

/** Длительность файла в секундах — для метаданных сообщения. */
private fun mediaSeconds(file: File, fallback: Int): Int {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(file.absolutePath)
        val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        if (ms > 0) ((ms + 500) / 1000).toInt() else fallback
    } catch (_: Exception) {
        fallback
    } finally {
        runCatching { r.release() }
    }
}

/** Реальная сторона квадрата готового ролика (после обрезки). */
private fun squareSide(file: File): Int {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(file.absolutePath)
        val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 480
        val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 480
        minOf(w, h).coerceIn(240, 640)
    } catch (_: Exception) {
        480
    } finally {
        runCatching { r.release() }
    }
}
