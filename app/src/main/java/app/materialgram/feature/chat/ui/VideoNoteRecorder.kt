package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.media.MediaMetadataRetriever
import android.util.Rational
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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.materialgram.core.settings.CameraApiChoice
import app.materialgram.core.settings.CameraPrefs
import app.materialgram.core.settings.VideoCameraChoice
import app.materialgram.core.ui.rememberReduceMotion
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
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
 * Запись кружка поверх текущего экрана. Это не Dialog: окно записи живёт в том же
 * composition, поэтому начатый на кнопке жест продолжает приходить сюда — удержание,
 * свайп вверх для закрепа, свайп влево для отмены и отпускание работают как в Telegram.
 * Видео обрезается до квадрата (ViewPort 1:1), так что Telegram принимает его как видеосообщение.
 * Нужны разрешения CAMERA и RECORD_AUDIO — запрашиваются снаружи до показа.
 */
@Composable
fun VideoNoteRecorderOverlay(
    onSend: (path: String, seconds: Int, length: Int) -> Unit,
    onDismiss: () -> Unit,
    autoStart: Boolean = false,
    hold: Int = HOLD_NONE,
    camera: CameraPrefs = CameraPrefs(),
    onCameraUsed: (front: Boolean) -> Unit = {},
    // Область дольше жизни окна: отправка не должна отменяться, если диалог закрыли во время склейки.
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
    var seconds by remember { mutableStateOf(0) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var sending by remember { mutableStateOf(false) }
    // Окно закрывается ровно один раз, даже если отмена и onDispose сработали одновременно.
    var closed by remember { mutableStateOf(false) }
    fun close() {
        if (!closed) {
            closed = true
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
    val spin by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "roundSpin",
    )
    // Прогресс кольца обновляется чаще секунды, чтобы дуга росла плавно, а не прыгала раз в секунду.
    var recordProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(recordingState) {
        if (!recordingState) {
            recordProgress = 0f
            return@LaunchedEffect
        }
        val started = System.currentTimeMillis()
        while (true) {
            val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(0L)
            recordProgress = (elapsed % (MAX_SECONDS * 1000L)) / (MAX_SECONDS * 1000f)
            delay(80)
        }
    }

    val handle = remember { RecordingHandle() }
    val scope = sendScope ?: rememberCoroutineScope()

    // (Пере)привязка камеры при смене объектива или API камеры.
    LaunchedEffect(front, previewView, camera.cameraApi) {
        val view = previewView ?: return@LaunchedEffect
        val provider = ProcessCameraProvider.getInstance(context)
        provider.addListener({
            // Пока камера инициализировалась, окно могли закрыть: не включаем камеру «в никуда».
            if (closed) return@addListener
            runCatching {
                val cameraProvider = provider.get()
                val preview = buildVideoNotePreview(view, useCamera2 = camera.cameraApi == CameraApiChoice.Camera2)
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(Quality.SD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)),
                    )
                    .build()
                val capture = VideoCapture.withOutput(recorder)
                val group = UseCaseGroup.Builder()
                    .setViewPort(ViewPort.Builder(Rational(1, 1), view.display?.rotation ?: android.view.Surface.ROTATION_0).build())
                    .addUseCase(preview)
                    .addUseCase(capture)
                    .build()
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, group)
                zoom = 0f
                videoCapture = capture
            }.onFailure {
                android.widget.Toast.makeText(context, tr("Не удалось включить камеру"), android.widget.Toast.LENGTH_SHORT).show()
            }
        }, executor)
    }

    LaunchedEffect(zoom, boundCamera) {
        boundCamera?.cameraControl?.setLinearZoom(zoom)
    }

    LaunchedEffect(recordingState) {
        seconds = 0
        while (recordingState) {
            delay(1000)
            seconds++
            if (seconds >= MAX_SECONDS) {
                handle.finish(send = true)
                recordingState = false
                // Превью больше не должно оставаться поверх чата, пока TDLib/медиа-трансформер
                // дописывает файл. Сам результат продолжает обрабатываться в sendScope.
                close()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            closed = true
            handle.finish(send = false)
            if (!handle.awaitingFinalize) {
                runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            }
        }
    }

    /** Склеивает куски (до/после переворота камеры) и отправляет результат не блокируя главный поток. */
    fun deliver(segments: List<File>, startedAt: Long) {
        if (handle.delivered) return
        handle.delivered = true
        sending = true
        val elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt().coerceAtLeast(1)
        fun fail() {
            segments.forEach { it.delete() }
            sending = false
            close()
        }
        val valid = segments.filter { it.exists() && it.length() > 0 }
        if (valid.isEmpty() || elapsed < 1) return fail()
        if (valid.size == 1) {
            val file = valid[0]
            scope.launch(Dispatchers.IO) {
                    val side = squareSide(file)
                    withContext(Dispatchers.Main) {
                        onSend(file.absolutePath, elapsed.coerceAtMost(MAX_SECONDS), side)
                    }
            }
            return
        }
        val out = File(context.cacheDir, "round_${System.currentTimeMillis()}_m.mp4")
        mergeSegments(context, valid, out) { ok ->
            segments.forEach { it.delete() }
            if (ok && out.length() > 0) {
                scope.launch(Dispatchers.IO) {
                    val side = squareSide(out)
                    withContext(Dispatchers.Main) {
                        onSend(out.absolutePath, elapsed.coerceAtMost(MAX_SECONDS), side)
                    }
                }
            } else {
                out.delete()
                sending = false
                android.widget.Toast.makeText(context, tr("Не удалось склеить запись"), android.widget.Toast.LENGTH_SHORT).show()
                close()
            }
        }
    }

    handle.pendingDeliver = { segs -> deliver(segs, handle.startedAt) }

    fun start() {
        if (closed || handle.finished) return
        // Камера ещё не привязана (пользователь нажал запись раньше, чем превью готово):
        // запоминаем запрос и запускаем запись, как только VideoCapture появится.
        val capture = videoCapture
        if (capture == null) { handle.pendingStart = true; return }
        handle.pendingStart = false
        if (handle.recording != null) return
        val file = File(context.cacheDir, "round_${System.currentTimeMillis()}.mp4")
        if (handle.segments.isEmpty()) handle.startedAt = System.currentTimeMillis()
        // prepareRecording/withAudioEnabled бросают IllegalStateException (камера ещё перепривязывается,
        // уже идёт запись) и SecurityException (нет RECORD_AUDIO) — раньше это роняло приложение.
        val recording = runCatching {
            capture.output
                .prepareRecording(context, FileOutputOptions.Builder(file).build())
                .withAudioEnabled()
                .start(executor) { event ->
                    if (event is VideoRecordEvent.Finalize) {
                        handle.awaitingFinalize = false
                        if (!event.hasError() && file.length() > 0) handle.segments.add(file) else file.delete()
                        if (handle.switching && !handle.finishRequested) {
                            // Переворот камеры посреди записи: кусок закрыт, переключаем объектив и продолжим.
                            handle.recording = null
                            handle.resumeAfterBind = true
                            front = !front
                            onCameraUsed(front)
                        } else {
                            handle.switching = false
                            val segs = handle.segments.toList()
                            handle.segments.clear()
                            if (handle.sendOnFinalize && !handle.delivered && segs.isNotEmpty()) {
                                deliver(segs, handle.startedAt)
                            } else {
                                segs.forEach { it.delete() }
                                // Запись не состоялась, но отправку просили — закрываем окно, иначе оно зависнет.
                                if (handle.sendOnFinalize && !handle.delivered) {
                                    handle.delivered = true
                                    close()
                                }
                            }
                            if (closed) {
                                runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                            }
                        }
                    }
                }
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
        if (autoStart && videoCapture != null && !recordingState && !handle.resumeAfterBind &&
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
                } else close()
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
    val accentA = if (cancelling) scheme.error else scheme.primary
    val accentB = if (cancelling) scheme.error else scheme.tertiary
    // Кружок слегка «втягивается», когда отмена взведена.
    val circleScale by animateFloatAsState(
        targetValue = if (cancelling) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "roundCircleScale",
    )
    val wave = if (reduceMotion) 0.5f else (kotlin.math.sin(pulse * 2f * Math.PI.toFloat()) + 1f) / 2f

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f * enter))
            .systemBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = enter
                    val sc = 0.92f + 0.08f * enter
                    scaleX = sc
                    scaleY = sc
                }
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RecorderTimerPill(
                seconds = seconds,
                recording = recordingState,
                dotAlpha = if (recordingState && !reduceMotion) 0.35f + 0.65f * pulse else 1f,
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .size(RingBox)
                    .graphicsLayer {
                        scaleX = circleScale
                        scaleY = circleScale
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val glowAlpha = if (recordingState || locked) 0.14f + 0.14f * wave else 0.07f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentA.copy(alpha = glowAlpha), Color.Transparent),
                            center = center,
                            radius = size.minDimension / 2f,
                        ),
                        radius = size.minDimension / 2f,
                        center = center,
                    )
                    val inner = (CircleSize / 2 + 8).dp.toPx()
                    drawCircle(accentA.copy(alpha = if (recordingState) 0.55f else 0.25f), inner - 3.dp.toPx(), center, style = Stroke(1.5.dp.toPx()))
                    val litTicks = if (recordingState) recordProgress * MAX_SECONDS else 0f
                    for (i in 0 until MAX_SECONDS) {
                        val lit = (litTicks - i).coerceIn(0f, 1f)
                        val angle = Math.toRadians((-90.0 + i * 360.0 / MAX_SECONDS))
                        val dx = kotlin.math.cos(angle).toFloat()
                        val dy = kotlin.math.sin(angle).toFloat()
                        val len = (7f + 6f * lit).dp.toPx()
                        val tick = androidx.compose.ui.graphics.lerp(accentA, accentB, i / (MAX_SECONDS - 1f))
                        drawLine(
                            color = tick.copy(alpha = 0.16f + 0.84f * lit),
                            start = Offset(center.x + dx * inner, center.y + dy * inner),
                            end = Offset(center.x + dx * (inner + len), center.y + dy * (inner + len)),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    if (recordingState && !reduceMotion) {
                        // Бегущая точка по кольцу.
                        val a = Math.toRadians((spin - 90f).toDouble())
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = 3.dp.toPx(),
                            center = Offset(center.x + kotlin.math.cos(a).toFloat() * (inner - 3.dp.toPx()), center.y + kotlin.math.sin(a).toFloat() * (inner - 3.dp.toPx())),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(CircleSize.dp)
                        .clip(CircleShape),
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
                }
                if (locked) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        contentColor = scheme.onPrimary,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp).size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Lock, contentDescription = tr("Запись закреплена"), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            if (advanced && camera.zoomSlider) {
                Spacer(Modifier.height(8.dp))
                val zoomState = rememberSliderState(value = zoom)
                zoomState.value = zoom
                Slider(
                    state = zoomState,
                    onValueChange = { zoom = it },
                    onValueChangeFinished = { if (!camera.staticZoom) zoom = 0f },
                    modifier = Modifier.width(220.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                when {
                    sending -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        app.materialgram.core.ui.component.LoadingIndicator(Modifier.size(28.dp))
                        Text("Отправка кружка…", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    cancelling -> Text(
                        "Отпустите, чтобы отменить",
                        color = scheme.error,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    hold == HOLD_RELEASED -> Text(
                        "Завершаем запись…",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    hold == HOLD_ACTIVE -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HintChip(Icons.Filled.KeyboardArrowUp, "закрепить")
                        HintChip(Icons.AutoMirrored.Filled.ArrowBack, "отмена")
                    }
                    locked -> Text(
                        "Запись закреплена",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    else -> Text(
                        if (recordingState) "Идёт запись" else "Нажмите на красную кнопку, чтобы записать кружок",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }
            if (!sending && hold != HOLD_ACTIVE && !cancelling && hold != HOLD_RELEASED) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(40.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Row(
                        Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RoundButton(Icons.Filled.Close, tr("Отмена"), Color.White.copy(alpha = 0.16f)) {
                            handle.finish(send = false)
                            close()
                        }
                        if (recordingState) {
                            val breath = if (reduceMotion) 1f else 1f + 0.05f * wave
                            Box(
                                Modifier.graphicsLayer {
                                    scaleX = breath
                                    scaleY = breath
                                },
                            ) {
                                RoundButton(
                                    Icons.AutoMirrored.Filled.Send, tr("Отправить"),
                                    scheme.primary, size = 76,
                                ) {
                                    recordingState = false
                                    handle.finish(send = true)
                                    // Кнопка отправки закрывает камеру сразу; финализация
                                    // записи и отправка файла продолжаются в sendScope.
                                    close()
                                }
                            }
                        } else {
                            RecordButton(description = tr("Запись")) { start() }
                        }
                        RoundButton(
                            Icons.Filled.FlipCameraAndroid, tr("Сменить камеру"),
                            Color.White.copy(alpha = 0.16f),
                        ) {
                            if (recordingState) {
                                if (!handle.switching && handle.recording != null) {
                                    handle.switching = true
                                    runCatching { handle.recording?.stop() }
                                }
                            } else {
                                front = !front
                                onCameraUsed(front)
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val CircleSize = 280
private val RingBox = 348.dp

/** Верхняя «пилюля»: точка записи, время и лимит. */
@Composable
private fun RecorderTimerPill(seconds: Int, recording: Boolean, dotAlpha: Float) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (recording) MaterialTheme.colorScheme.error.copy(alpha = dotAlpha)
                        else Color.White.copy(alpha = 0.5f),
                    ),
            )
            Text(
                "%d:%02d".format(seconds / 60, seconds % 60),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "/ %d:%02d".format(MAX_SECONDS / 60, MAX_SECONDS % 60),
                color = Color.White.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun HintChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), contentColor = Color.White) {
        Row(
            Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Кнопка начала записи: белое кольцо и красное ядро. */
@Composable
private fun RecordButton(description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(3.dp, Color.White, CircleShape)
            .clickable(onClickLabel = description, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
    }
}

@Composable
private fun RoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    color: Color,
    size: Int = 52,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, shape = CircleShape, color = color, contentColor = Color.White, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size((size * 0.45f).dp))
        }
    }
}

private class RecordingHandle {
    var recording: Recording? = null
    var sendOnFinalize: Boolean = false
    val segments = mutableListOf<File>()
    var startedAt: Long = 0L
    var switching: Boolean = false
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
            // Идёт переворот камеры: запись между кусками — завершаем сразу.
            if (switching || resumeAfterBind) {
                finishRequested = true
                switching = false
                resumeAfterBind = false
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
        recording = null
        if (switching) finishRequested = true
        awaitingFinalize = send
        if (runCatching { r.stop() }.isFailure) awaitingFinalize = false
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
