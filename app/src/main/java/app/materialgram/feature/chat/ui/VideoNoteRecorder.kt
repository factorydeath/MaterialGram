package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.media.MediaMetadataRetriever
import android.os.SystemClock
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.camera.camera2.interop.Camera2Interop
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.materialgram.core.settings.CameraApiChoice
import app.materialgram.core.settings.CameraPrefs
import app.materialgram.core.settings.VideoCameraChoice
import app.materialgram.core.ui.rememberReduceMotion
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_SECONDS = 60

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

/** Состояние зажатой кнопки записи (управляется снаружи, из ChatScreen). */
const val HOLD_NONE = 0 // обычный режим: запись стартует кнопкой в окне
const val HOLD_ACTIVE = 1 // палец зажат: идёт запись
const val HOLD_LOCKED = 2 // закреплено свайпом вверх: палец можно убрать
const val HOLD_RELEASED = 3 // палец отпущен: остановить и отправить
const val HOLD_CANCELLED = 4 // свайп влево: отмена «взведена», палец ещё на экране
const val HOLD_RELEASE_CANCEL = 5 // палец отпущен после свайпа влево: отменить запись

/**
 * Запись кружка в стиле оригинального Telegram: затемнённый экран, круглая камера по центру
 * с тонким кольцом прогресса, таймер и минимальные подсказки внизу. Удержание кнопки камеры
 * пишет видео, свайп вверх закрепляет запись (появляются удалить/пауза/отправить/сменить камеру),
 * свайп влево отменяет, отпускание отправляет. Это не Dialog: окно живёт в том же composition,
 * поэтому начатый на кнопке жест продолжает приходить сюда. Видео обрезается до квадрата
 * (ViewPort 1:1), поэтому Telegram принимает его как видеосообщение. Без разрешения на микрофон
 * запись всё равно начнётся — без звука.
 */
@Composable
fun VideoNoteRecorderOverlay(
    onSend: (path: String, seconds: Int, length: Int) -> Unit,
    onDismiss: () -> Unit,
    autoStart: Boolean = false,
    hold: Int = HOLD_NONE,
    slideProgress: Float = 1f,
    dragUpPx: Float = 0f,
    camera: CameraPrefs = CameraPrefs(),
    onCameraUsed: (front: Boolean) -> Unit = {},
    // Область дольше жизни окна: отправка не должна отменяться, если окно закрыли во время склейки.
    sendScope: CoroutineScope? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { ContextCompat.getMainExecutor(context) }

    val advanced = camera.advanced
    var front by remember {
        mutableStateOf(
            if (advanced && camera.rememberLast) camera.lastFront else camera.videoCamera == VideoCameraChoice.Main,
        )
    }
    var zoom by remember { mutableStateOf(0f) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var recordingState by remember { mutableStateOf(false) }
    /** Пауза в закреплённой записи: текущий кусок закрыт, сегменты сохранены до «Продолжить». */
    var paused by remember { mutableStateOf(false) }
    var pausePending by remember { mutableStateOf(false) }
    var recordedMs by remember { mutableLongStateOf(0L) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var sending by remember { mutableStateOf(false) }
    /** Ошибка камеры показывается в самой панели, а не только тостом: иначе остаётся чёрный круг. */
    var cameraError by remember { mutableStateOf<String?>(null) }
    var rebindKey by remember { mutableStateOf(0) }
    /** Микрофон недоступен (нет разрешения или занят) — пишем видео без звука. */
    var muted by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    // Окно закрывается ровно один раз, даже если отмена и onDispose сработали одновременно.
    var closed by remember { mutableStateOf(false) }
    fun close() {
        if (!closed) {
            closed = true
            // Фонарик выключаем сразу при закрытии окна, не дожидаясь финализации файла.
            torchOn = false
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            onDismiss()
        }
    }

    val reduceMotion = rememberReduceMotion()
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "roundEnter",
    )
    val pulseTransition = rememberInfiniteTransition(label = "roundPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "roundPulseValue",
    )
    val handle = remember { RecordingHandle() }
    val scope = sendScope ?: rememberCoroutineScope()

    // Плавное кольцо прогресса и авто-лимит 60 с: накапливаем записанное время, паузы в него не входят.
    LaunchedEffect(recordingState) {
        if (!recordingState) return@LaunchedEffect
        val base = recordedMs
        val started = SystemClock.elapsedRealtime()
        while (true) {
            val elapsed = base + (SystemClock.elapsedRealtime() - started)
            recordedMs = elapsed.coerceAtMost(MAX_SECONDS * 1000L)
            if (elapsed >= MAX_SECONDS * 1000L) {
                recordingState = false
                paused = false
                handle.finish(send = true)
                // Превью больше не должно оставаться поверх чата, пока медиа-трансформер дописывает файл.
                close()
                break
            }
            delay(40)
        }
    }

    // (Пере)привязка камеры при смене объектива, API камеры или после ошибки.
    LaunchedEffect(front, previewView, camera.cameraApi, rebindKey) {
        val view = previewView ?: return@LaunchedEffect
        cameraError = null
        val provider = ProcessCameraProvider.getInstance(context)
        provider.addListener({
            // Пока камера инициализировалась, окно могли закрыть: не включаем камеру «в никуда».
            if (closed) return@addListener
            torchOn = false
            runCatching {
                val cameraProvider = provider.get()
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

                /** Привязка с квадратным кропом (ViewPort 1:1); без него запись останется 16:9. */
                fun bind(withViewPort: Boolean): Pair<Camera, VideoCapture<Recorder>> {
                    val preview = buildVideoNotePreview(view, useCamera2 = camera.cameraApi == CameraApiChoice.Camera2)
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
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, group)
                    } else {
                        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    }
                    return camera to capture
                }

                cameraProvider.unbindAll()
                // Не все устройства умеют ViewPort 1:1: тогда пишем обычное видео (Telegram сам обрежет в круг).
                val bound = runCatching { bind(withViewPort = true) }.getOrElse {
                    cameraProvider.unbindAll()
                    bind(withViewPort = false)
                }
                boundCamera = bound.first
                videoCapture = bound.second
                zoom = 0f
            }.onFailure {
                boundCamera = null
                videoCapture = null
                hasFlash = false
                torchOn = false
                cameraError = tr("Не удалось включить камеру")
            }
        }, executor)
    }

    LaunchedEffect(zoom, boundCamera) {
        boundCamera?.cameraControl?.setLinearZoom(zoom)
    }

    LaunchedEffect(boundCamera) {
        val cam = boundCamera
        val flash = cam?.cameraInfo?.hasFlashUnit() == true
        hasFlash = flash
        // Новая привязка камеры (смена объектива) стартует с выключенным фонариком.
        torchOn = false
        runCatching { cam?.cameraControl?.enableTorch(false) }
    }

    val toggleTorch: () -> Unit = toggle@{
        if (!hasFlash || cameraError != null) return@toggle
        val next = !torchOn
        val control = boundCamera?.cameraControl ?: return@toggle
        val future = runCatching { control.enableTorch(next) }.getOrNull() ?: return@toggle
        torchOn = next
        // Если камера не смогла включить/выключить фонарик, возвращаем иконку в реальное состояние.
        future.addListener(Runnable {
            if (runCatching { future.get() }.isFailure && torchOn == next) torchOn = !next
        }, executor)
    }

    DisposableEffect(Unit) {
        onDispose {
            closed = true
            torchOn = false
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            handle.finish(send = false)
            if (!handle.awaitingFinalize) {
                // get() без проверки isDone мог бы заблокировать главный поток, если провайдер ещё не готов.
                val provider = ProcessCameraProvider.getInstance(context)
                if (provider.isDone) runCatching { provider.get().unbindAll() }
            }
        }
    }

    /** Склеивает куски (до/после переворота камеры) и отправляет результат не блокируя главный поток. */
    fun deliver(segments: List<File>, startedAt: Long) {
        if (handle.delivered) return
        handle.delivered = true
        sending = true
        val valid = segments.filter { it.exists() && it.length() > 0 }
        val elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
        if (valid.isEmpty()) {
            sending = false
            android.widget.Toast.makeText(context, tr("Запись не удалась"), android.widget.Toast.LENGTH_SHORT).show()
            close()
            return
        }
        fun emit(file: File) {
            scope.launch(Dispatchers.IO) {
                val side = squareSide(file)
                // Длительность берём из самого файла: секундомер включает паузы на перепривязку камеры.
                val seconds = mediaSeconds(file, fallback = elapsed).coerceIn(0, MAX_SECONDS)
                if (seconds < 1) {
                    // Случайное касание кнопки: файл короче секунды, такой кружок отправлять нельзя.
                    file.delete()
                    withContext(Dispatchers.Main) {
                        android.widget.Toast.makeText(context, tr("Слишком короткая запись"), android.widget.Toast.LENGTH_SHORT).show()
                        close()
                    }
                    return@launch
                }
                withContext(Dispatchers.Main) { onSend(file.absolutePath, seconds, side) }
            }
        }
        if (valid.size == 1) return emit(valid[0])
        val out = File(context.cacheDir, "round_${System.currentTimeMillis()}_m.mp4")
        mergeSegments(context, valid, out) { ok ->
            if (ok && out.length() > 0) {
                segments.forEach { it.delete() }
                emit(out)
            } else {
                out.delete()
                // Склейка не удалась (разное разрешение кусков) — не теряем запись целиком:
                // отправляем первый целый кусок.
                val salvage = valid.firstOrNull { it.exists() && it.length() > 0 }
                if (salvage != null) {
                    valid.filter { it != salvage }.forEach { it.delete() }
                    android.widget.Toast.makeText(context, tr("Не удалось склеить запись"), android.widget.Toast.LENGTH_SHORT).show()
                    emit(salvage)
                } else {
                    sending = false
                    android.widget.Toast.makeText(context, tr("Не удалось склеить запись"), android.widget.Toast.LENGTH_SHORT).show()
                    close()
                }
            }
        }
    }

    handle.pendingDeliver = { segs -> deliver(segs, handle.startedAt) }

    fun onRecordEvent(event: VideoRecordEvent, file: File) {
        if (event !is VideoRecordEvent.Finalize) return
        handle.awaitingFinalize = false
        if (!event.hasError() && file.length() > 0) handle.segments.add(file) else file.delete()
        if (handle.switching && !handle.finishRequested) {
            // Переворот камеры посреди записи: кусок закрыт, переключаем объектив и продолжим.
            handle.recording = null
            handle.resumeAfterBind = true
            front = !front
            onCameraUsed(front)
        } else if (handle.pausing && !handle.finishRequested) {
            // Пауза: кусок уже добавлен в segments, камеру не отвязываем — продолжим новым куском.
            handle.pausing = false
            handle.switching = false
            handle.recording = null
            pausePending = false
        } else {
            // Если Finalize пришёл для активной записи, которую мы не останавливали (ошибка камеры,
            // нехватка места и т.п.), handle.recording остался бы «живым» и окно зависло бы в записи.
            val orphaned = handle.recording != null
            handle.recording = null
            handle.switching = false
            handle.pausing = false
            paused = false
            pausePending = false
            val segs = handle.segments.toList()
            handle.segments.clear()
            if (handle.sendOnFinalize && !handle.delivered) {
                if (segs.isNotEmpty()) {
                    deliver(segs, handle.startedAt)
                } else {
                    // Запись не состоялась ни одним куском — честно сообщаем и закрываем окно.
                    handle.delivered = true
                    android.widget.Toast.makeText(context, tr("Запись не удалась"), android.widget.Toast.LENGTH_SHORT).show()
                    close()
                }
            } else {
                segs.forEach { it.delete() }
                if (orphaned && !handle.finished) {
                    handle.finished = true
                    recordingState = false
                    android.widget.Toast.makeText(context, tr("Запись не удалась"), android.widget.Toast.LENGTH_SHORT).show()
                    close()
                }
            }
            if (closed) {
                runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            }
        }
    }

    fun start() {
        if (closed || handle.finished) return
        // Камера ещё не привязана (пользователь нажал запись раньше, чем превью готово):
        // запоминаем запрос и запускаем запись, как только VideoCapture появится.
        val capture = videoCapture
        if (capture == null) { handle.pendingStart = true; return }
        handle.pendingStart = false
        if (handle.recording != null) return
        val file = File(context.cacheDir, "round_${System.currentTimeMillis()}.mp4")
        if (handle.startedAt == 0L) {
            handle.startedAt = System.currentTimeMillis()
            recordedMs = 0L
        }
        // prepareRecording/withAudioEnabled бросают IllegalStateException (камера ещё перепривязывается,
        // уже идёт запись) и SecurityException (нет RECORD_AUDIO / микрофон занят вызовом).
        // Без микрофона не отказываемся от записи: пишем видео без звука.
        val recording = runCatching {
            val pending = capture.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
            val withAudio = if (muted) {
                pending
            } else {
                runCatching { pending.withAudioEnabled() }.getOrElse {
                    muted = true
                    android.widget.Toast.makeText(context, tr("Микрофон недоступен — пишем без звука"), android.widget.Toast.LENGTH_SHORT).show()
                    pending
                }
            }
            withAudio.start(executor) { event -> onRecordEvent(event, file) }
        }.getOrElse {
            file.delete()
            recordingState = false
            android.widget.Toast.makeText(context, tr("Не удалось начать запись"), android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        handle.recording = recording
        recordingState = true
    }

    // После переворота камеры в записи — продолжаем новым куском, как только новая камера готова.
    LaunchedEffect(videoCapture) {
        if (videoCapture == null) return@LaunchedEffect
        if (handle.resumeAfterBind) {
            handle.resumeAfterBind = false
            handle.switching = false
            start()
        } else if (handle.pendingStart && !handle.finished && !closed) {
            start()
        }
    }

    // Окно закрывается ровно один раз, даже если отмена и onDispose сработали одновременно.
    // (close объявлен выше, до привязки камеры.)

    // Запись зажатием: стартуем, как только камера готова; дальше управляет состояние hold.
    LaunchedEffect(videoCapture) {
        if (autoStart && videoCapture != null && !recordingState && !paused && !pausePending &&
            !handle.resumeAfterBind && !handle.pausing && !handle.awaitingFinalize &&
            hold != HOLD_RELEASED && hold != HOLD_RELEASE_CANCEL && hold != HOLD_CANCELLED
        ) start()
    }
    LaunchedEffect(hold) {
        when (hold) {
            HOLD_RELEASED -> {
                val pending = handle.recording != null || handle.switching || handle.segments.isNotEmpty()
                if (!handle.finished && pending) {
                    handle.finish(send = true)
                    // Закрываем только UI записи. Финализация и отправка продолжаются в фоне.
                    close()
                } else {
                    // Камера ещё не успела включиться: без предупреждения закрывать нельзя,
                    // иначе выглядит так, будто запись «молча пропала».
                    if (!handle.finished && cameraError == null && autoStart &&
                        (handle.pendingStart || videoCapture == null)
                    ) {
                        handle.finished = true
                        handle.pendingStart = false
                        android.widget.Toast.makeText(
                            context,
                            tr("Камера ещё включалась: удерживайте кнопку чуть дольше"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                    close()
                }
            }
            HOLD_RELEASE_CANCEL -> {
                handle.finish(send = false)
                close()
            }
        }
    }

    BackHandler(enabled = !sending && !closed) {
        handle.finish(send = false)
        close()
    }

    val cancelling = hold == HOLD_CANCELLED || hold == HOLD_RELEASE_CANCEL
    val locked = hold == HOLD_LOCKED
    val scheme = MaterialTheme.colorScheme
    val config = LocalConfiguration.current
    val previewSize = (minOf(config.screenWidthDp, config.screenHeightDp) - 28).coerceAtLeast(120).dp
    val previewContainerSize = previewSize + 28.dp
    val progress = (recordedMs / (MAX_SECONDS * 1000f)).coerceIn(0f, 1f)
    val cancelToProgress by animateFloatAsState(
        targetValue = if (locked) 1f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "roundCancelToProgress",
    )
    val liveAmplitude = when {
        recordingState && !paused && !reduceMotion ->
            0.16f + 0.22f * (0.5f + 0.5f * kotlin.math.sin(pulse * 2f * Math.PI.toFloat()))
        recordingState && !paused -> 0.25f
        else -> 0f
    }

    // Пока открыта запись, экран не должен гаснуть: иначе кружок обрывается на середине.
    val rootView = LocalView.current
    DisposableEffect(Unit) {
        val previous = rootView.keepScreenOn
        rootView.keepScreenOn = true
        onDispose { rootView.keepScreenOn = previous }
    }

    val cameraReady = videoCapture != null
    val hasRecording = recordingState || paused || handle.segments.isNotEmpty() || handle.awaitingFinalize

    val cancelAndClose = {
        handle.finish(send = false)
        close()
    }
    val sendAndClose = {
        if (!sending) {
            recordingState = false
            paused = false
            handle.finish(send = true)
            close()
        }
    }
    val togglePause: () -> Unit = {
        if (paused) {
            if (!pausePending && !sending && !handle.finished && !handle.awaitingFinalize) {
                paused = false
                start()
            }
        } else if (recordingState && recordedMs < 59_000L && !handle.switching && !handle.pausing) {
            val r = handle.recording
            if (r != null) {
                handle.recording = null
                handle.pausing = true
                handle.awaitingFinalize = true
                recordingState = false
                paused = true
                pausePending = true
                if (runCatching { r.stop() }.isFailure) {
                    handle.pausing = false
                    handle.awaitingFinalize = false
                    handle.recording = r
                    recordingState = true
                    paused = false
                    pausePending = false
                }
            }
        }
    }
    val switchCamera: () -> Unit = switch@{
        if (sending || cameraError != null) return@switch
        if (recordingState) {
            val r = handle.recording
            if (!handle.switching && !handle.pausing && r != null) {
                handle.switching = true
                handle.awaitingFinalize = true
                if (runCatching { r.stop() }.isFailure) {
                    handle.switching = false
                    handle.awaitingFinalize = false
                }
            }
        } else if (!pausePending) {
            if (handle.switching || handle.resumeAfterBind || handle.pausing || handle.awaitingFinalize) return@switch
            front = !front
            onCameraUsed(front)
        }
    }

    val displaySeconds = (recordedMs / 1000L).toInt().coerceIn(0, MAX_SECONDS)
    val hidePause = recordedMs >= 59_000L
    val buttonsVisible = (recordingState || paused || hasRecording) && !sending && cameraError == null && !closed

    Box(
        Modifier
            .fillMaxSize()
            // Оверлей забирает касания пустых областей, чтобы они не проходили в чат под ним;
            // активный жест удержания с кнопки композера при этом продолжает приходить в свой узел.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent()
                }
            }
            .background(Color.Black.copy(alpha = 0.80f * enter)),
    ) {
        // Большое круглое превью по центру экрана с кольцом прогресса — как в Telegram.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(previewContainerSize)
                .graphicsLayer {
                    alpha = enter
                    val sc = 0.82f + 0.18f * enter
                    scaleX = sc
                    scaleY = sc
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 3.dp.toPx()
                val inset = 5.dp.toPx() + stroke / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - inset
                drawCircle(
                    color = Color.White.copy(alpha = 0.20f),
                    radius = radius,
                    center = center,
                    style = Stroke(stroke),
                )
                if (progress > 0f || recordingState || paused) {
                    val sweep = if (progress > 0f) progress * 360f else 1f
                    drawArc(
                        color = if (cancelling) scheme.error else scheme.primary,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Box(
                Modifier
                    .padding(14.dp)
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF1B1B20)),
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
                if (cancelling) {
                    Box(Modifier.fillMaxSize().background(scheme.error.copy(alpha = 0.30f)))
                }
                if (!cameraReady && !recordingState && cameraError == null) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        app.materialgram.core.ui.component.LoadingIndicator(Modifier.size(34.dp), color = Color.White)
                    }
                }
                if (cameraError != null) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.VideocamOff,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                if (muted && cameraError == null) {
                    Box(
                        Modifier.align(Alignment.Center).size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black.copy(alpha = 0.46f)))
                        Icon(
                            Icons.Filled.MicOff,
                            contentDescription = tr("Микрофон недоступен — пишем без звука"),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }

        // Зум (если включён в настройках камеры) — над нижней панелью.
        if (advanced && camera.zoomSlider && (cameraReady || recordingState || paused) && cameraError == null) {
            val zoomState = rememberSliderState(value = zoom)
            zoomState.value = zoom
            Slider(
                state = zoomState,
                onValueChange = { zoom = it },
                onValueChangeFinished = { if (!camera.staticZoom) zoom = 0f },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    // Над нижней панелью (64 dp) и стеклянной пилюлей камеры/вспышки (12 + 56 dp).
                    .padding(bottom = 64.dp + 12.dp + 56.dp + 10.dp)
                    .width(160.dp)
                    .height(24.dp),
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
        }

        // Стеклянная пилюля слева над панелью записи: смена объектива и вспышка (44×44, высота 56).
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 1.dp, bottom = 64.dp + 12.dp),
        ) {
            AnimatedVisibility(
                visible = buttonsVisible,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
            ) {
                Surface(
                    shape = RoundedCornerShape(21.dp),
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    tonalElevation = 0.dp,
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        Modifier.height(56.dp).padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { switchCamera() }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Filled.FlipCameraAndroid,
                                contentDescription = tr("Сменить камеру"),
                                tint = scheme.onSurface,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        IconButton(
                            onClick = { toggleTorch() },
                            enabled = hasFlash,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = tr("Вспышка"),
                                tint = if (hasFlash) scheme.onSurface else scheme.onSurface.copy(alpha = 0.38f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }

        if (cameraError != null) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    cameraError.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RecorderControlButton(
                        icon = Icons.Filled.Close,
                        description = tr("Закрыть"),
                        container = Color.White.copy(alpha = 0.14f),
                        content = Color.White,
                    ) { cancelAndClose() }
                    RecorderControlButton(
                        icon = Icons.Filled.Refresh,
                        description = tr("Повторить"),
                        container = scheme.primary,
                        content = scheme.onPrimary,
                        size = 56.dp,
                    ) { rebindKey++ }
                }
            }
        } else {
            // Нижняя панель с точкой, таймером и slide-to-cancel / «Отмена» (44-dp строка записи).
            val barShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.90f), barShape)
                    .border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), barShape),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 10.dp)
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.weight(1f).height(48.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TelegramRecordingPanel(
                            seconds = displaySeconds,
                            slideProgress = slideProgress,
                            cancelToProgress = cancelToProgress,
                            dotTrash = cancelling,
                            onCancelClick = { cancelAndClose() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    // Слот круга записи: та же ширина, что у кнопки композера, чтобы центр круга совпал с FAB.
                    Spacer(Modifier.size(48.dp))
                }
            }

            // Круг записи и контролы (волны, lock → pause, отправка, отмена) — общие с голосовым.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
            ) {
                TelegramRecordingSurface(
                    amplitude = liveAmplitude,
                    recording = !closed && !sending,
                    locked = locked,
                    paused = paused,
                    slideProgress = slideProgress,
                    cancelToProgress = cancelToProgress,
                    dragUpPx = dragUpPx,
                    canceledByGesture = cancelling,
                    videoMode = true,
                    hidePause = hidePause,
                    onPauseClick = togglePause,
                    onSendClick = sendAndClose,
                )
            }
        }
    }
}

@Composable
private fun RecorderControlButton(
    icon: ImageVector,
    description: String,
    container: Color,
    content: Color,
    size: Dp = 50.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) container else container.copy(alpha = 0.4f),
        contentColor = if (enabled) content else content.copy(alpha = 0.5f),
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(size * 0.44f))
        }
    }
}

private class RecordingHandle {
    var recording: Recording? = null
    var sendOnFinalize: Boolean = false
    val segments = mutableListOf<File>()
    var startedAt: Long = 0L
    var switching: Boolean = false
    var pausing: Boolean = false
    var finishRequested: Boolean = false
    var resumeAfterBind: Boolean = false
    /** Завершение записи уже запрошено: повторные вызовы (onDispose, кнопки) ничего не ломают. */
    var finished: Boolean = false
    /** Результат уже передан в отправку: не отправляем один и тот же ролик дважды. */
    var delivered: Boolean = false
    /** Ожидается Finalize от Recorder: камеру нельзя unbind-ить в onDispose до завершения записи файла. */
    var awaitingFinalize: Boolean = false
    /** Запись запрошена до готовности камеры: стартуем, когда VideoCapture появится. */
    var pendingStart: Boolean = false

    fun finish(send: Boolean) {
        if (finished) return
        finished = true
        sendOnFinalize = send
        val r = recording
        if (r == null) {
            // Переворот камеры, пауза или остановка, Finalize которой ещё не пришёл.
            if (switching || resumeAfterBind || pausing || awaitingFinalize) {
                finishRequested = true
                switching = false
                resumeAfterBind = false
                pausing = false
                // Если Recorder уже останавливается, дождёмся Finalize: последний кусок ещё не в segments.
                if (awaitingFinalize) return
                val segs = segments.toList()
                segments.clear()
                if (!send) segs.forEach { it.delete() } else pendingDeliver?.invoke(segs)
                return
            }
            // Запись уже остановлена (лимит 60 с, перепривязка камеры, повторное нажатие):
            // результат всё равно нужно отдать, иначе окно навсегда залипает в «Отправке».
            val segs = segments.toList()
            segments.clear()
            if (send) pendingDeliver?.invoke(segs) else segs.forEach { it.delete() }
            return
        }
        if (switching || pausing) {
            // Остановка уже запрошена (переворот камеры или пауза): не зовём stop() повторно,
            // а дожидаемся Finalize, чтобы последний кусок не потерялся при отправке.
            recording = null
            finishRequested = true
            switching = false
            resumeAfterBind = false
            pausing = false
            awaitingFinalize = send
            return
        }
        recording = null
        awaitingFinalize = send
        if (runCatching { r.stop() }.isFailure) {
            awaitingFinalize = false
            val segs = segments.toList()
            segments.clear()
            if (send) pendingDeliver?.invoke(segs) else segs.forEach { it.delete() }
        }
    }

    var pendingDeliver: ((List<File>) -> Unit)? = null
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
