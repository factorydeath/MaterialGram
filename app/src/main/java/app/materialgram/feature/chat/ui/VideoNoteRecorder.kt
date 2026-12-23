package app.materialgram.feature.chat.ui

import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.media.MediaMetadataRetriever
import android.util.Rational
import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.settings.CameraApiChoice
import app.materialgram.core.settings.CameraPrefs
import app.materialgram.core.settings.VideoCameraChoice
import app.materialgram.core.ui.findActivity
import app.materialgram.core.ui.rememberReduceMotion
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_SECONDS = 60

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

/** Состояние зажатой кнопки записи (управляется снаружи, из ChatScreen). */
const val HOLD_NONE = 0 // обычный режим: запись стартует кнопкой в окне
const val HOLD_ACTIVE = 1 // палец зажат: идёт запись
const val HOLD_LOCKED = 2 // закреплено свайпом вверх: палец можно убрать
const val HOLD_RELEASED = 3 // палец отпущен: остановить и отправить
const val HOLD_CANCELLED = 4 // свайп влево: отмена «взведена», палец ещё на экране
const val HOLD_RELEASE_CANCEL = 5 // палец отпущен после свайпа влево: отменить запись

/**
 * Компактная панель записи кружка поверх затемнённого чата: небольшое круглое превью с кольцом прогресса,
 * таймер, переключатель на голосовое и компактные кнопки съёмки, отмены и смены камеры.
 * Это не Dialog: панель живёт в том же composition, поэтому начатый на кнопке жест продолжает
 * приходить сюда — удержание, свайп вверх для закрепа, свайп влево для отмены и отпускание
 * работают как в Telegram. Видео обрезается до квадрата (ViewPort 1:1), поэтому Telegram
 * принимает его как видеосообщение. Разрешения CAMERA и RECORD_AUDIO запрашиваются снаружи.
 * Без разрешения на микрофон запись всё равно начнётся — без звука.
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
    // Переключение обратно на голосовое; null — переключатель не показывать.
    onSwitchToVoice: (() -> Unit)? = null,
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
    /** Ошибка камеры показывается в самой панели, а не только тостом: иначе остаётся чёрный круг. */
    var cameraError by remember { mutableStateOf<String?>(null) }
    var rebindKey by remember { mutableStateOf(0) }
    /** Микрофон недоступен (нет разрешения или занят) — пишем видео без звука. */
    var muted by remember { mutableStateOf(false) }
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
        animationSpec = tween(if (reduceMotion) 0 else 180),
        label = "roundEnter",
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

    // (Пере)привязка камеры при смене объектива, API камеры или после ошибки.
    LaunchedEffect(front, previewView, camera.cameraApi, rebindKey) {
        val view = previewView ?: return@LaunchedEffect
        cameraError = null
        val provider = ProcessCameraProvider.getInstance(context)
        provider.addListener({
            // Пока камера инициализировалась, окно могли закрыть: не включаем камеру «в никуда».
            if (closed) return@addListener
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
                videoCapture = null
                cameraError = tr("Не удалось включить камеру")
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
        } else {
            handle.switching = false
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
        // prepareRecording требует разрешений на камеру и микрофон: без них вызов бросает SecurityException.
        val cameraGranted = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!cameraGranted) {
            android.widget.Toast.makeText(context, tr("Нет доступа к камере"), android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val file = File(context.cacheDir, "round_${System.currentTimeMillis()}.mp4")
        if (handle.segments.isEmpty()) handle.startedAt = System.currentTimeMillis()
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
                } else {
                    // Камера ещё не успела включиться: без предупреждения закрывать нельзя,
                    // иначе выглядит так, будто запись «молча пропала».
                    if (handle.pendingStart && !handle.finished) {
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
    // Кружок слегка «втягивается», когда отмена взведена.
    val circleScale by animateFloatAsState(
        targetValue = if (cancelling) 0.95f else 1f,
        animationSpec = tween(120),
        label = "roundCircleScale",
    )

    // Пока открыта запись, экран не должен гаснуть: иначе кружок обрывается на середине.
    val rootView = LocalView.current
    DisposableEffect(Unit) {
        val previous = rootView.keepScreenOn
        rootView.keepScreenOn = true
        onDispose { rootView.keepScreenOn = previous }
    }

    // Экран всегда тёмный: в светлой теме возвращаем светлые иконки системных панелей и восстанавливаем их при закрытии.
    DisposableEffect(rootView) {
        val window = rootView.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, rootView) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                if (prevStatus != null) controller.isAppearanceLightStatusBars = prevStatus
                if (prevNav != null) controller.isAppearanceLightNavigationBars = prevNav
            }
        }
    }

    val cameraReady = videoCapture != null
    // Тап мимо панели закрывает окно, пока запись не идёт.
    val dismissIfIdle = {
        if (!recordingState && !sending && cameraError == null) {
            handle.finish(send = false)
            close()
        }
    }
    val cancelRecording = {
        if (!sending) {
            recordingState = false
            handle.finish(send = false)
            close()
        }
    }
    val sendRecording = {
        if (!sending) {
            recordingState = false
            handle.finish(send = true)
            // Кнопка отправки закрывает камеру сразу; финализация
            // записи и отправка файла продолжаются в sendScope.
            close()
        }
    }

    val circleSize = (LocalConfiguration.current.screenWidthDp * 0.40f).coerceIn(112f, 164f).dp
    val panelTint = Color(0xFF15151A)

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f * enter))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissIfIdle() },
                ),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * 24.dp.toPx()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(28.dp),
            color = panelTint,
            contentColor = Color.White,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = cancelRecording,
                        enabled = !sending,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = tr("Закрыть"),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (recordingState) scheme.error else Color.White.copy(alpha = 0.35f)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "%d:%02d".format(seconds / 60, seconds % 60),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.widthIn(min = 40.dp),
                        )
                        Text(
                            " / %d:%02d".format(MAX_SECONDS / 60, MAX_SECONDS % 60),
                            color = Color.White.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (!recordingState && !sending && !cancelling && hold != HOLD_RELEASED &&
                        cameraError == null && onSwitchToVoice != null
                    ) {
                        Surface(
                            onClick = {
                                handle.finish(send = false)
                                onSwitchToVoice()
                            },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.10f),
                            contentColor = Color.White,
                        ) {
                            Row(
                                Modifier.height(36.dp).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    tr("Голосовое"),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                }

                Spacer(Modifier.height(4.dp))

                Box(Modifier.size(circleSize + 18.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = circleSize.toPx() / 2f + 5.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        val sweep = if (recordingState) recordProgress * 360f else 0f
                        if (sweep > 0.5f) {
                            drawArc(
                                color = if (cancelling) scheme.error else scheme.primary,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2f, radius * 2f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(circleSize)
                            .clip(CircleShape)
                            .graphicsLayer {
                                scaleX = circleScale
                                scaleY = circleScale
                            },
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
                        if (!cameraReady && !recordingState && cameraError == null) {
                            Box(
                                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                app.materialgram.core.ui.component.LoadingIndicator(Modifier.size(28.dp))
                            }
                        }
                        if (cameraError != null) {
                            Box(
                                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.75f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.ErrorOutline,
                                    contentDescription = cameraError,
                                    tint = scheme.error,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                }

                if (advanced && camera.zoomSlider && (cameraReady || recordingState)) {
                    val zoomState = rememberSliderState(value = zoom)
                    zoomState.value = zoom
                    Slider(
                        state = zoomState,
                        onValueChange = { zoom = it },
                        onValueChangeFinished = { if (!camera.staticZoom) zoom = 0f },
                        modifier = Modifier.widthIn(max = 200.dp).fillMaxWidth().height(28.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White.copy(alpha = 0.85f),
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                    )
                }

                Box(
                    Modifier.fillMaxWidth().heightIn(min = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        sending -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            app.materialgram.core.ui.component.LoadingIndicator(Modifier.size(18.dp))
                            Text(tr("Отправка кружка…"), color = Color.White, style = MaterialTheme.typography.titleSmall)
                        }
                        cancelling -> Text(
                            tr("Отпустите, чтобы отменить"),
                            color = scheme.error,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        hold == HOLD_RELEASED -> Text(
                            tr("Завершаем запись…"),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        cameraError != null -> Text(
                            cameraError.orEmpty(),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                        !cameraReady && !recordingState -> Text(
                            tr("Включаем камеру…"),
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        hold == HOLD_ACTIVE && !locked -> Text(
                            "Отпустите — отправить · вверх — закрепить · влево — отмена",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                        locked -> Text(
                            tr("Запись закреплена"),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        recordingState -> Text(
                            tr("Запись идёт · отправьте или отмените"),
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        else -> Text(
                            tr("Нажмите на красную кнопку, чтобы записать кружок"),
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                if (!sending) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (recordingState && (locked || hold == HOLD_NONE)) {
                                CircleControlButton(
                                    icon = Icons.Filled.Close,
                                    description = tr("Отменить запись"),
                                    onClick = cancelRecording,
                                    tint = scheme.error,
                                )
                            } else {
                                Spacer(Modifier.size(44.dp))
                            }
                        }
                        when {
                            recordingState -> {
                                val canTap = locked || hold == HOLD_NONE
                                RecordControlButton(
                                    description = if (cancelling) tr("Отменить запись") else tr("Отправить кружок"),
                                    enabled = canTap || cancelling,
                                    onClick = { if (cancelling) cancelRecording() else sendRecording() },
                                    icon = if (cancelling) Icons.Filled.Close else Icons.AutoMirrored.Filled.Send,
                                    container = if (cancelling) scheme.error else scheme.primary,
                                    content = if (cancelling) scheme.onError else scheme.onPrimary,
                                    ring = Color.White.copy(alpha = 0.9f),
                                )
                            }
                            cameraError != null -> RecordControlButton(
                                description = tr("Повторить"),
                                enabled = true,
                                onClick = { rebindKey++ },
                                icon = Icons.Filled.Refresh,
                                container = Color.White.copy(alpha = 0.12f),
                                ring = Color.Transparent,
                            )
                            else -> RecordControlButton(
                                description = tr("Запись"),
                                enabled = cameraReady && !sending,
                                onClick = { start() },
                                icon = null,
                                container = RecordRed,
                                ring = Color.White,
                                dimmed = !cameraReady,
                            )
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CircleControlButton(
                                icon = Icons.Filled.FlipCameraAndroid,
                                description = tr("Сменить камеру"),
                                onClick = {
                                    if (recordingState) {
                                        if (!handle.switching && handle.recording != null) {
                                            handle.switching = true
                                            runCatching { handle.recording?.stop() }
                                        }
                                    } else {
                                        front = !front
                                        onCameraUsed(front)
                                    }
                                },
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(64.dp))
                }
            }
        }
    }
}

private val RecordRed = Color(0xFFE53935)

/** Круглая кнопка записи: белое кольцо и цветное ядро. */
@Composable
private fun RecordControlButton(
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color,
    content: Color = Color.White,
    ring: Color = Color.White,
    icon: ImageVector? = null,
    dimmed: Boolean = false,
) {
    Box(
        modifier
            .size(68.dp)
            .graphicsLayer { alpha = if (dimmed) 0.45f else 1f }
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxSize().border(3.dp, ring, CircleShape))
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Круглая полупрозрачная кнопка: закрыть, сменить камеру, голосовое. */
@Composable
private fun CircleControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    enabled: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(44.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Color.White.copy(alpha = 0.10f),
            contentColor = tint,
            disabledContainerColor = Color.White.copy(alpha = 0.06f),
            disabledContentColor = Color.White.copy(alpha = 0.4f),
        ),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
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
