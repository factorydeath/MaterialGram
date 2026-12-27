package app.materialgram.feature.chat.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Плавное замедление в конце, как у DecelerateInterpolator в Telegram. */
internal val RecordEnterEasing = CubicBezierEasing(0f, 0f, 0.2f, 1f)

/** Панель записи вместо поля ввода: красная точка, таймер и подсказка/отмена. */
@Composable
internal fun RecordPanel(
    recording: RecordingUi,
    elapsedMs: () -> Long,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val pulse by rememberInfiniteTransition(label = "recordDot").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(760, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "recordDotPulse",
    )
    val dotColor = when {
        recording.cancelled -> scheme.error
        recording.paused -> scheme.primary
        else -> Color(0xFFE53935)
    }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(150, easing = RecordEnterEasing),
        label = "recordPanelEnter",
    )
    Surface(
        modifier = modifier.height(ComposerHeight),
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.5f),
        contentColor = Color.White,
    ) {
        Box(Modifier.fillMaxSize().padding(start = 12.dp, end = 32.dp)) {
            Row(
                Modifier
                    .align(Alignment.CenterStart)
                    .graphicsLayer {
                        alpha = enter
                        translationX = (1f - enter) * 20.dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .graphicsLayer {
                            scaleX = enter
                            scaleY = enter
                            alpha = enter * if (recording.cancelled || recording.paused) 1f else pulse
                        }
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    formatRecordTime(elapsedMs()),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = 64.dp)
                    .graphicsLayer {
                        alpha = enter
                        translationX = (1f - enter) * 20.dp.toPx()
                    },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    recording.cancelled -> Text(
                        tr("Отпустите, чтобы отменить"),
                        color = scheme.error,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    recording.paused -> Text(
                        tr("Пауза"),
                        color = scheme.primary,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    recording.locked -> Text(
                        tr("Отмена"),
                        color = scheme.primary,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onCancel)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.graphicsLayer {
                            val progress = recording.slideProgress.coerceIn(0f, 1f)
                            alpha = progress
                            translationX = -(1f - progress) * 24.dp.toPx()
                        },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            tr("Сдвиньте для отмены"),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Круглая кнопка записи поверх композера: волны, иконка, замок/пауза и подсказка. */
@Composable
internal fun RecordCircleOverlay(
    recording: RecordingUi,
    amplitude: () -> Float,
    centerInRoot: Offset,
    rootOrigin: Offset,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onTogglePause: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val size = 132.dp
    val containerSize = 160.dp
    val containerPx = with(density) { containerSize.toPx() }
    val x = centerInRoot.x - rootOrigin.x - containerPx / 2f
    val y = centerInRoot.y - rootOrigin.y - containerPx / 2f
    var showLockHint by remember { mutableStateOf(true) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appeared = true
        delay(2600)
        showLockHint = false
    }
    LaunchedEffect(recording.locked, recording.cancelled, recording.paused) {
        if (recording.locked || recording.cancelled || recording.paused) showLockHint = false
    }
    val controlsEnter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(300, easing = RecordEnterEasing),
        label = "recordControlsEnter",
    )
    Box(
        modifier = modifier
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .size(containerSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(recording.locked, recording.cancelled) {
                    detectTapGestures {
                        if (recording.cancelled) onCancel() else if (recording.locked) onSend()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            RecordCircle(recording = recording, amplitude = amplitude, modifier = Modifier.fillMaxSize())
        }
        if (recording.locked && !recording.cancelled) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = controlsEnter
                        scaleY = controlsEnter
                        alpha = controlsEnter
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (recording.paused) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.5f),
                    )
                    .clickable(role = Role.Button, onClick = onTogglePause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (recording.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (recording.paused) tr("Продолжить") else tr("Пауза"),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else if (!recording.cancelled) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 10.dp * (1f - recording.lockProgress.coerceIn(0f, 1f)))
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = controlsEnter
                        scaleY = controlsEnter
                        alpha = controlsEnter
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.LockOpen,
                    contentDescription = tr("Закрепить запись"),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = showLockHint && !recording.locked && !recording.cancelled && !recording.paused,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-34).dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color.White,
            ) {
                Text(
                    tr("Вверх — закрепить"),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RecordCircle(
    recording: RecordingUi,
    amplitude: () -> Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val phase by rememberInfiniteTransition(label = "recordWave").animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "recordWavePhase",
    )
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val appear by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(300, easing = RecordEnterEasing),
        label = "recordCircleAppear",
    )
    val wavesEnter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(400, easing = RecordEnterEasing),
        label = "recordWavesEnter",
    )
    val color = if (recording.cancelled) scheme.error else scheme.primary
    val slide = recording.slideProgress.coerceIn(0f, 1f)
    val scale = appear * (if (recording.cancelled) 0.7f else 0.7f + 0.3f * slide)
    val waveScale = scale * wavesEnter
    val iconState = when {
        recording.cancelled -> 2
        recording.locked -> 1
        recording.kind == RecordKind.Round -> 3
        else -> 0
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = 41.dp.toPx()
            val level = amplitude().coerceIn(0f, 1f)
            val waveAlpha = (
                when {
                    recording.cancelled -> slide
                    recording.paused -> 0f
                    else -> 1f
                }
                ) * wavesEnter
            if (waveAlpha > 0.01f) {
                drawBlob(
                    center = center,
                    radius = (47.dp.toPx() + 8.dp.toPx() * level) * waveScale,
                    phase = phase,
                    color = color.copy(alpha = 0.22f * waveAlpha),
                )
                drawBlob(
                    center = center,
                    radius = (50.dp.toPx() + 6.dp.toPx() * level) * waveScale,
                    phase = phase + 1.7f,
                    color = color.copy(alpha = 0.14f * waveAlpha),
                )
            }
            drawCircle(
                color = color.copy(alpha = 0.95f * appear),
                radius = baseRadius * scale,
                center = center,
            )
        }
        AnimatedContent(
            targetState = iconState,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.4f))
                    .togetherWith(fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.4f))
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "recordIcon",
        ) { state ->
            val icon = when (state) {
                1 -> Icons.AutoMirrored.Filled.Send
                2 -> Icons.Filled.Close
                3 -> Icons.Filled.Videocam
                else -> Icons.Filled.Mic
            }
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(if (state == 1) 26.dp else 28.dp)
                    .graphicsLayer { alpha = appear },
            )
        }
    }
}

private fun DrawScope.drawBlob(
    center: Offset,
    radius: Float,
    phase: Float,
    color: Color,
) {
    if (radius <= 0f) return
    val points = 18
    val coords = ArrayList<Offset>(points)
    for (i in 0 until points) {
        val angle = i * (2.0 * Math.PI / points).toFloat()
        val wobble = 1f + 0.07f * sin(angle * 3f + phase) + 0.04f * sin(angle * 5f - phase * 1.3f)
        val r = radius * wobble
        coords += Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
    }
    val path = Path()
    val first = coords[0]
    val last = coords[points - 1]
    path.moveTo((last.x + first.x) / 2f, (last.y + first.y) / 2f)
    for (i in 0 until points) {
        val p = coords[i]
        val next = coords[(i + 1) % points]
        path.quadraticTo(p.x, p.y, (p.x + next.x) / 2f, (p.y + next.y) / 2f)
    }
    path.close()
    drawPath(path, color)
}
