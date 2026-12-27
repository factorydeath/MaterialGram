@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.materialgram.feature.chat.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Высота зоны круга/контролов записи (194 dp круга + 56 dp снизу, как в Telegram). */
internal val RecSurfaceHeight = 250.dp
private val RecCircleAreaHeight = 194.dp
private val RecCircleBottomOffset = 24.dp

private val EaseOut = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
private val EaseBoth = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private val EaseOutQuint = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

private fun flerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun clamp01(v: Float): Float = if (v.isNaN() || v < 0f) 0f else if (v > 1f) 1f else v
private fun smoothStep(a: Float, b: Float, x: Float): Float {
    val t = clamp01((x - a) / (b - a))
    return t * t * (3f - 2f * t)
}
private fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val u = t - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}
private fun circleScaleCurve(scale: Float): Float = when {
    scale <= 0.5f -> scale / 0.5f
    scale <= 0.75f -> 1f - (scale - 0.5f) / 0.25f * 0.1f
    else -> 0.9f + (scale - 0.75f) / 0.25f * 0.1f
}
private fun waveTriangle(progress: Float): Float = if (progress < 0.5f) -1f + 4f * progress else 3f - 4f * progress

/** Пульсирующая красная точка записи; при удалении/отмене превращается в корзину. */
@Composable
internal fun TelegramRecordDot(
    modifier: Modifier = Modifier,
    deleting: Boolean = false,
    trash: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = rememberReduceMotion()
    val infinite = rememberInfiniteTransition(label = "recDot")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "recDotPhase",
    )
    val deleteK by animateFloatAsState(
        targetValue = if (deleting) 1f else 0f,
        animationSpec = tween(160, easing = LinearEasing),
        label = "recDotDelete",
    )
    val trashK by animateFloatAsState(
        targetValue = if (trash) 1f else 0f,
        animationSpec = tween(240, easing = LinearEasing),
        label = "recDotTrash",
    )
    val pulse = if (reduceMotion) 1f else 0.5f + 0.5f * cos(wave * 2f * PI.toFloat())
    val dotColor = scheme.error
    val binColor = scheme.onSurfaceVariant
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        if (trashK > 0f || trash) {
            val t = trashK.coerceIn(0f, 1f)
            val dotA = 1f - smoothStep(0.25f, 0.85f, t)
            val e = EaseOut.transform(t)
            if (dotA > 0f) {
                val r0 = 5.dp.toPx() * flerp(0.85f, 1f, pulse)
                val drain = clamp01(t * 1.8f)
                drawCircle(
                    color = colorLerp(dotColor, binColor, drain).copy(alpha = dotA),
                    radius = flerp(r0, 1.5.dp.toPx(), e),
                    center = Offset(cx, cy + 2.dp.toPx() * e),
                )
            }
            val binA = smoothStep(0.05f, 0.6f, t)
            if (binA > 0f) {
                val binScale = flerp(0.45f, 1f, easeOutBack(t))
                val open = clamp01(t / 0.22f)
                val close = clamp01((t - 0.68f) / 0.32f)
                val lidFrame = if (close > 0f) 30f + 14f * close else 8f * open
                val tilt = 12f * open * (1f - clamp01(close / 0.8f))
                drawTrashBin(cx, cy, binColor.copy(alpha = binA), binScale, tilt, lidFrame / 52f)
            }
            return@Canvas
        }

        val binFade = deleteK.coerceIn(0f, 1f)
        if (binFade > 0f) {
            drawTrashBin(cx, cy, binColor.copy(alpha = binFade), 1f, 0f, 0f)
        }
        val dotK = 1f - binFade
        if (dotK > 0f) {
            val p = if (deleteK > 0f) 1f else pulse
            val r = 5.dp.toPx() * flerp(0.85f, 1f, p)
            val color = if (binFade > 0f) colorLerp(dotColor, binColor, clamp01(binFade * 2.5f)) else dotColor
            val ds = flerp(0.4f, 1f, dotK)
            drawCircle(
                color = color.copy(alpha = 0.16f * p * dotK),
                radius = r * flerp(1.35f, 1.75f, p) * ds,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = color.copy(alpha = flerp(0.6f, 1f, p) * dotK),
                radius = r * ds,
                center = Offset(cx, cy),
            )
        }
    }
}

/** Контурная корзина удаления (аналог outline-Lottie из Telegram). */
private fun DrawScope.drawTrashBin(
    cx: Float,
    cy: Float,
    color: Color,
    scale: Float,
    tiltDeg: Float,
    frame: Float,
) {
    val dp = 1.dp.toPx()
    val stroke = 1.5f * dp
    val open = if (frame < 8f / 52f) frame * 52f / 8f else if (frame <= 30f / 52f) 1f else 1f - (frame - 30f / 52f) * 52f / 14f
    val close = if (frame > 30f / 52f) (frame - 30f / 52f) * 52f / 14f else 0f
    withTransform({
        scale(scale, scale, pivot = Offset(cx, cy + 2f * dp))
        rotate(tiltDeg, pivot = Offset(cx, cy + 12f * dp))
    }) {
        val body = Path().apply {
            moveTo(cx - 5.2f * dp, cy - 1.2f * dp)
            lineTo(cx - 4.4f * dp, cy + 7.8f * dp)
            quadraticTo(cx - 4.2f * dp, cy + 9.2f * dp, cx - 2.8f * dp, cy + 9.2f * dp)
            lineTo(cx + 2.8f * dp, cy + 9.2f * dp)
            quadraticTo(cx + 4.2f * dp, cy + 9.2f * dp, cx + 4.4f * dp, cy + 7.8f * dp)
            lineTo(cx + 5.2f * dp, cy - 1.2f * dp)
        }
        drawPath(body, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val lidLift = flerp(0f, 3.2f * dp, open) * (1f - 0.45f * close)
        val lidTilt = flerp(0f, -16f, open) * (1f - 0.4f * close)
        withTransform({ rotate(lidTilt, pivot = Offset(cx - 5f * dp, cy - 3.2f * dp - lidLift)) }) {
            drawLine(
                color,
                Offset(cx - 6.8f * dp, cy - 3.2f * dp - lidLift),
                Offset(cx + 6.8f * dp, cy - 3.2f * dp - lidLift),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            val handle = Path().apply {
                moveTo(cx - 2.4f * dp, cy - 4.6f * dp - lidLift)
                quadraticTo(cx - 2.4f * dp, cy - 6.4f * dp - lidLift, cx, cy - 6.4f * dp - lidLift)
                quadraticTo(cx + 2.4f * dp, cy - 6.4f * dp - lidLift, cx + 2.4f * dp, cy - 4.6f * dp - lidLift)
            }
            drawPath(handle, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val slits = color.copy(alpha = color.alpha * (1f - 0.55f * open))
        listOf(-2.2f, 0f, 2.2f).forEach { x ->
            drawLine(
                slits,
                Offset(cx + x * dp, cy + 1.2f * dp),
                Offset(cx + x * dp, cy + 5.5f * dp),
                strokeWidth = 1.2f * dp,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Таймер записи 14 sp bold с tnum и прокруткой изменившихся цифр на 15 dp / 116 мс. */
@Composable
internal fun TelegramTimer(
    seconds: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val safe = seconds.coerceAtLeast(0)
    val text = "%d:%02d".format(safe / 60, safe % 60)
    val style = LocalTextStyle.current.copy(
        fontSize = 14.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        color = color,
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { index, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    slideInVertically(tween(116, easing = LinearEasing)) { it } togetherWith
                        slideOutVertically(tween(116, easing = LinearEasing)) { -it }
                },
                label = "recTimerChar$index",
            ) { value ->
                Text(value.toString(), style = style, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Строка "‹ Сдвиньте для отмены" с переходом в кликабельную "Отмена" (как SlideTextView в Telegram). */
@Composable
private fun SlideToCancelView(
    modifier: Modifier,
    slideProgress: Float,
    cancelToProgress: Float,
    clipStartPx: Float,
    onCancelClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val small = LocalConfiguration.current.screenWidthDp <= 320
    val slideText = tr("Сдвиньте для отмены")
    val cancelText = tr("Отмена")
    val textMeasurer = rememberTextMeasurer()
    val slideSize = if (small) 13.sp else 15.sp
    val slideColor = scheme.onSurfaceVariant
    val cancelColor = scheme.primary
    val slideStyle = TextStyle(
        fontSize = slideSize,
        fontWeight = FontWeight.Normal,
        color = slideColor,
        letterSpacing = 0.sp,
    )
    val cancelStyle = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = cancelColor,
        letterSpacing = 0.sp,
    )
    val slideLayout = remember(slideText, slideStyle, density, textMeasurer) {
        textMeasurer.measure(
            AnnotatedString(slideText),
            style = slideStyle,
            maxLines = 1,
            softWrap = false,
        )
    }
    val cancelLayout = remember(cancelText, cancelStyle, density, textMeasurer) {
        textMeasurer.measure(
            AnnotatedString(cancelText),
            style = cancelStyle,
            maxLines = 1,
            softWrap = false,
        )
    }
    val infinite = rememberInfiniteTransition(label = "slideHintWave")
    val hintWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "slideHintPhase",
    )
    var pressed by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    val currentCancelProgress by rememberUpdatedState(cancelToProgress)
    val currentOnCancel by rememberUpdatedState(onCancelClick)
    val densityValue = LocalDensity.current
    val cancelSize = cancelLayout.size

    val clickModifier = if (cancelToProgress >= 0.999f) {
        Modifier.pointerInput(cancelText) {
            detectTapGestures(
                onPress = { down ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val xi = (w - cancelSize.width) / 2f
                    val yi = (h - cancelSize.height) / 2f
                    val inset = with(densityValue) { 16.dp.toPx() }
                    val hit = down.x >= xi - inset && down.x <= xi + cancelSize.width + inset &&
                        down.y >= yi - inset && down.y <= yi + cancelSize.height + inset
                    if (hit && currentCancelProgress >= 0.999f) {
                        pressed = true
                        val released = tryAwaitRelease()
                        pressed = false
                        if (released) currentOnCancel()
                    }
                },
            )
        }
    } else Modifier

    Canvas(
        modifier
            .clipToBounds()
            .onSizeChanged { widthPx = it.width.toFloat() }
            .then(clickModifier),
    ) {
        if (widthPx <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val cancelProgress = cancelToProgress.coerceIn(0f, 1f)
        val slideP = slideProgress.coerceIn(0f, 1f)
        val slideW = slideLayout.size.width.toFloat()
        val cancelW = cancelLayout.size.width.toFloat()
        val slideH = slideLayout.size.height.toFloat()
        val cancelH = cancelLayout.size.height.toFloat()

        val cancelOffset = slideText.lowercase().indexOf(cancelText.lowercase())
        val charOffset = if (cancelOffset >= 0 && cancelOffset < slideText.length) {
            slideLayout.getBoundingBox(cancelOffset).left
        } else 0f
        val slideX = (w - slideW) / 2f + 5.dp.toPx()
        val cancelX = (w - cancelW) / 2f
        val cancelDiff = slideX + charOffset - cancelX
        val xOffset = if (small) {
            16.dp.toPx()
        } else if (cancelProgress == 0f && slideP > 0.8f && !reduceMotion) {
            -6.dp.toPx() * waveTriangle(hintWave)
        } else 0f
        val x = slideX + xOffset * (1f - cancelProgress) * slideP - cancelDiff * cancelProgress + 16.dp.toPx()
        val slideDelta = -w / 4f * (1f - slideP)

        // Slide / arrow: обрезаются по правому краю таймера + 4 dp.
        if (cancelProgress < 1f) {
            val slideAlpha = (1f - cancelProgress) * slideP
            val arrowColor = slideColor.copy(alpha = slideColor.alpha * slideAlpha)
            clipRect(left = clipStartPx, top = 0f, right = w, bottom = h) {
                withTransform({ translate(left = slideDelta, top = 0f) }) {
                    val ax = x - (if (small) 7.dp.toPx() else 10.dp.toPx())
                    val cy = h / 2f
                    val aw = if (small) 2.5.dp.toPx() else 4.dp.toPx()
                    val ah = if (small) 3.12.dp.toPx() else 5.dp.toPx()
                    val arrow = Path().apply {
                        moveTo(ax + aw, cy - ah)
                        lineTo(ax, cy)
                        lineTo(ax + aw, cy + ah)
                    }
                    drawPath(
                        arrow,
                        arrowColor,
                        style = Stroke(
                            width = if (small) 1.dp.toPx() else 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    val ty = (h - slideH) / 2f
                    drawText(
                        textLayoutResult = slideLayout,
                        topLeft = Offset(x, ty),
                        alpha = slideAlpha,
                    )
                }
            }
        }

        val xi = x + charOffset - 16.dp.toPx() * cancelProgress
        // Если в строке нет подстроки "Cancel" (некоторые локали), плавно центрируем.
        val cancelFinalX = if (cancelOffset >= 0) xi else cancelX
        val cancelRect = Rect(
            left = cancelFinalX - 16.dp.toPx(),
            top = (h - cancelH) / 2f - 16.dp.toPx(),
            right = cancelFinalX + cancelW + 16.dp.toPx(),
            bottom = (h + cancelH) / 2f + 16.dp.toPx(),
        )
        if (cancelProgress > 0f) {
            if (pressed) {
                drawCircle(
                    color = cancelColor.copy(alpha = 26f / 255f),
                    radius = 60.dp.toPx(),
                    center = Offset(w / 2f, h / 2f),
                )
            }
            drawText(
                textLayoutResult = cancelLayout,
                topLeft = Offset(cancelFinalX, (h - cancelH) / 2f),
                alpha = cancelProgress,
            )
        }
        // Небольшая страховка: cancelRect читается только для отладки компилятором.
        if (cancelRect.isEmpty) return@Canvas
    }
}

/**
 * 44-dp строка записи в композере: точка, таймер и slide-to-cancel/cancel.
 * Точка превращается в корзину через [dotDeleting]/[dotTrash].
 */
@Composable
internal fun TelegramRecordingPanel(
    seconds: Int,
    slideProgress: Float,
    cancelToProgress: Float,
    modifier: Modifier = Modifier,
    dotDeleting: Boolean = false,
    dotTrash: Boolean = false,
    onCancelClick: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().height(44.dp)) {
        Row(
            Modifier.align(Alignment.CenterStart).padding(start = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelegramRecordDot(
                modifier = Modifier.size(28.dp),
                deleting = dotDeleting,
                trash = dotTrash,
            )
            Spacer(Modifier.width(6.dp))
            TelegramTimer(
                seconds = seconds,
                modifier = Modifier.width(34.dp),
                color = scheme.onSurface,
            )
        }
        // SlideTextView в Telegram имеет leftMargin 45 dp и занимает остаток строки.
        val density = LocalDensity.current
        val startPx = with(density) { 45.dp.toPx() }
        val clipStart = with(density) { (13 + 28 + 6 + 34 + 4).dp.toPx() - startPx }
        SlideToCancelView(
            modifier = Modifier.matchParentSize().padding(start = 45.dp),
            slideProgress = slideProgress,
            cancelToProgress = cancelToProgress,
            clipStartPx = clipStart,
            onCancelClick = onCancelClick,
        )
    }
}

/**
 * Полная зона записи (250 dp): волны/круг с иконкой, lock→pause пилюля, chevron, tooltip
 * и обработка нажатий по закреплённой пилюле (пауза/продолжить) и кругу (отправка).
 *
 * Все координаты/анимации повторяют RecordCircle + ControlsView из Telegram, цвета —
 * из MD3 colorScheme; [dragUpPx] — положительное смещение пальца вверх в пикселях.
 */
@Composable
internal fun TelegramRecordingSurface(
    modifier: Modifier = Modifier,
    amplitude: Float,
    recording: Boolean,
    locked: Boolean,
    paused: Boolean,
    slideProgress: Float,
    cancelToProgress: Float,
    dragUpPx: Float,
    circleScale: Float = 1f,
    exitProgress: Float = 0f,
    canceledByGesture: Boolean = false,
    videoMode: Boolean = false,
    hidePause: Boolean = false,
    centerFromEnd: Dp = 30.dp,
    onPauseClick: () -> Unit = {},
    onSendClick: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val circlePrimary = scheme.primary
    val onCircle = scheme.onPrimary
    val surfacePill = scheme.surfaceContainerHigh
    val lockColor = scheme.onSurfaceVariant
    val tooltipBg = scheme.inverseSurface
    val tooltipFg = scheme.inverseOnSurface
    val textMeasurer = rememberTextMeasurer()

    val densityValue = density.density
    val centerEndPx = with(density) { centerFromEnd.toPx() }
    val bottomOffsetPx = with(density) { RecCircleBottomOffset.toPx() }
    val circleAreaPx = with(density) { RecCircleAreaHeight.toPx() }

    // Плавное сглаживание амплитуды и кадровый тик для волн.
    val currentAmp by rememberUpdatedState(amplitude.coerceIn(0f, 1f))
    var smoothAmp by remember { mutableFloatStateOf(0f) }
    var frameNs by remember { mutableLongStateOf(0L) }
    var lastNs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 16f else ((ns - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                lastNs = ns
                val target = currentAmp
                val k = (dt / 300f).coerceIn(0f, 1f)
                smoothAmp += (target - smoothAmp) * k
                frameNs = ns
            }
        }
    }

    val hintInfinite = rememberInfiniteTransition(label = "recHint")
    val hintPhase by hintInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "recHintPhase",
    )

    val sendK by animateFloatAsState(
        targetValue = if (locked) 1f else 0f,
        animationSpec = tween(150, easing = LinearEasing),
        label = "recSendMorph",
    )

    val exitStep1 = EaseBoth.transform((exitProgress / 0.6f).coerceIn(0f, 1f))
    val exitStep2 = if (exitProgress <= 0.6f) 0f else EaseBoth.transform(((exitProgress - 0.6f) / 0.4f).coerceIn(0f, 1f))

    val slideP = slideProgress.coerceIn(0f, 1f)
    val slideP1 = if (slideP > 0.7f) 1f else slideP / 0.7f
    val wavesVisible = !canceledByGesture && slideP > 0.0001f && exitStep2 < 0.4f
    val waveEnter by animateFloatAsState(
        targetValue = if (wavesVisible) 1f else 0f,
        animationSpec = tween(420, easing = LinearEasing),
        label = "recWaveEnter",
    )

    // Lock-контролы: анимация возврата при закреплении, snap 250 мс, lockHide 240 мс.
    val animUp = remember { androidx.compose.animation.core.Animatable(0f) }
    val animSnap = remember { androidx.compose.animation.core.Animatable(0f) }
    var lockHideWant by remember { mutableStateOf(true) }
    LaunchedEffect(canceledByGesture, slideP) {
        if (canceledByGesture || slideP < 0.65f) lockHideWant = false
        else if (slideP > 0.75f) lockHideWant = true
    }
    val lockHide by animateFloatAsState(
        targetValue = if (lockHideWant && !canceledByGesture) 1f else 0f,
        animationSpec = tween(240, easing = LinearEasing),
        label = "recLockHide",
    )
    val lockHideSmooth = lockHide * lockHide * (3f - 2f * lockHide)

    // Закрепление свайпом: если запись началась уже закреплённой (тап-режим),
    // не проигрываем анимацию снизу вверх.
    var sawUnlocked by remember { mutableStateOf(false) }
    LaunchedEffect(recording, locked) {
        if (!recording) {
            sawUnlocked = false
            animUp.snapTo(0f)
            animSnap.snapTo(0f)
            return@LaunchedEffect
        }
        if (!locked) {
            sawUnlocked = true
            animUp.snapTo(0f)
            animSnap.snapTo(0f)
            return@LaunchedEffect
        }
        if (!sawUnlocked) {
            animUp.snapTo(0f)
            animSnap.snapTo(0f)
            return@LaunchedEffect
        }
        val fullTravel = with(density) { 57.dp.toPx() }
        animUp.snapTo(fullTravel)
        animSnap.snapTo(0f)
        kotlinx.coroutines.coroutineScope {
            launch { animSnap.animateTo(1f, tween(250, easing = EaseOutQuint)) }
            launch { animUp.animateTo(0f, tween(350, delayMillis = 100, easing = FastOutSlowInEasing)) }
        }
    }

    val hidePauseK by animateFloatAsState(
        targetValue = if (hidePause) 1f else 0f,
        animationSpec = tween(350, easing = EaseOutQuint),
        label = "recHidePause",
    )

    // Tooltip "Slide up to lock": первые 3 записи, показывается через 200 мс, скрывается при движении вверх.
    val prefs = remember(context) { context.getSharedPreferences("materialgram_recording", Context.MODE_PRIVATE) }
    var tooltipArmed by remember { mutableStateOf(false) }
    var tooltipCounted by remember { mutableStateOf(false) }
    LaunchedEffect(recording) {
        if (!recording) {
            tooltipArmed = false
            tooltipCounted = false
            return@LaunchedEffect
        }
        if (prefs.getInt("lock_hint_shown", 0) < 3) {
            delay(200)
            tooltipArmed = true
        }
    }
    val rawUpPx = if (locked) animUp.value else dragUpPx.coerceIn(0f, with(density) { 57.dp.toPx() })
    val deadZone = with(density) { 5.dp.toPx() }
    val fullTravel = with(density) { 57.dp.toPx() }
    val yAdd = if (rawUpPx <= deadZone) {
        0f
    } else {
        ((rawUpPx - deadZone) * fullTravel / (fullTravel - deadZone)).roundToInt().toFloat().coerceAtMost(fullTravel)
    }
    val moveProgress = 1f - yAdd / fullTravel
    val tooltipVisible = recording && tooltipArmed && !locked && !canceledByGesture && exitProgress == 0f &&
        moveProgress >= 0.8f && hidePauseK < 0.05f && !paused
    val tooltipAlpha by animateFloatAsState(
        targetValue = if (tooltipVisible) 1f else 0f,
        animationSpec = tween(150, easing = LinearEasing),
        label = "recTooltipAlpha",
    )
    LaunchedEffect(tooltipAlpha, tooltipVisible) {
        if (tooltipVisible && tooltipAlpha >= 0.999f && !tooltipCounted) {
            tooltipCounted = true
            prefs.edit().putInt("lock_hint_shown", prefs.getInt("lock_hint_shown", 0) + 1).apply()
        }
    }
    val tooltipText = tr("Сдвиньте вверх, чтобы закрепить запись")
    val tooltipStyle = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = tooltipFg,
        fontWeight = FontWeight.Normal,
    )
    val tooltipLayout = remember(tooltipText, tooltipStyle, density, textMeasurer) {
        textMeasurer.measure(
            AnnotatedString(tooltipText),
            style = tooltipStyle,
            maxLines = 2,
            constraints = Constraints(maxWidth = with(density) { 220.dp.roundToPx() }),
        )
    }
    val tooltipW = tooltipLayout.size.width.toFloat()
    val tooltipH = tooltipLayout.size.height.toFloat()

    val currentLocked by rememberUpdatedState(locked)
    val currentExiting by rememberUpdatedState(exitProgress > 0f)
    val currentOnPause by rememberUpdatedState(onPauseClick)
    val currentOnSend by rememberUpdatedState(onSendClick)
    val tapModifier = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val cx = size.width - centerEndPx
            val circleY = size.height - bottomOffsetPx
            // Зона нажатия 140×170 dp прижата к низу поверхности (250 dp):
            // центр pause-пилюли (148 dp от верха) → 68 dp от верха зоны.
            val pauseY = with(densityValue) { 68.dp.toPx() }
            val pauseHalf = with(densityValue) { 28.dp.toPx() }
            val sendRadius = with(densityValue) { 54.dp.toPx() }
            val active = currentLocked && !currentExiting
            val pauseHit = active && kotlin.math.abs(down.position.x - cx) <= pauseHalf &&
                kotlin.math.abs(down.position.y - pauseY) <= pauseHalf
            val sendHit = active && hypot(down.position.x - cx, down.position.y - circleY) <= sendRadius
            if (pauseHit || sendHit) {
                down.consume()
                var totalMove = 0f
                var last = down.position
                var handled = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    totalMove += hypot(change.position.x - last.x, change.position.y - last.y)
                    last = change.position
                    if (!change.pressed) {
                        if (!handled && totalMove <= with(densityValue) { 24.dp.toPx() }) {
                            val insidePause = kotlin.math.abs(last.x - cx) <= pauseHalf &&
                                kotlin.math.abs(last.y - pauseY) <= pauseHalf
                            val insideSend = hypot(last.x - cx, last.y - circleY) <= sendRadius
                            if (pauseHit && insidePause) {
                                handled = true
                                change.consume()
                                currentOnPause()
                            } else if (sendHit && insideSend) {
                                handled = true
                                change.consume()
                                currentOnSend()
                            }
                        }
                        break
                    }
                    change.consume()
                }
            } else {
                // Не перехватываем чужие жесты: просто ждём поднятия пальца.
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(RecSurfaceHeight),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val slideDeltaPx = -min(widthPx * 0.35f, with(density) { 140.dp.toPx() }) * (1f - slideP)
        val circleCx = widthPx - centerEndPx
        val circleCy = constraints.maxHeight.toFloat() - bottomOffsetPx
        val circleSc = circleScaleCurve(circleScale)
        val slideScale = if (canceledByGesture) {
            0.7f * EaseOut.transform(1f - slideP)
        } else {
            0.7f + slideP * 0.3f
        }
        var radius = (with(density) { 41.dp.toPx() } + with(density) { 30.dp.toPx() } * smoothAmp) * circleSc * slideScale
        if (exitProgress > 0f) {
            radius = (radius + with(density) { 16.dp.toPx() } * exitStep1) * (1f - exitStep2)
        }
        if (canceledByGesture && slideP < 1f) {
            radius = maxOf(radius, with(density) { 19.dp.toPx() })
        }
        val circleAlpha = if (exitProgress > 0.6f) (1f - (exitProgress - 0.6f) / 0.4f).coerceIn(0f, 1f) else 1f
        val bigScale = circleScale * slideP1 * EaseOut.transform(waveEnter) * (0.878f + 1.4f * smoothAmp)
        val smallScale = circleScale * slideP1 * EaseOut.transform(waveEnter) * (0.926f + 1.4f * smoothAmp)
        val bigMin = with(density) { 50.dp.toPx() }
        val bigRange = with(density) { 12.dp.toPx() * 0.6f }
        val smallMin = with(density) { 47.dp.toPx() }
        val smallRange = with(density) { 15.dp.toPx() * 0.6f }
        val iconX = circleCx + slideDeltaPx - with(density) { 12.dp.toPx() }
        val iconY = circleCy - with(density) { 12.dp.toPx() }
        val iconAlpha = (1f - exitStep2) * if (canceledByGesture) (1f - slideP).coerceIn(0f, 1f) else 1f
        val sendBigK = clamp01((radius - with(density) { 19.dp.toPx() }) / with(density) { 22.dp.toPx() })
        val iconSize = 24.dp

        // Волны и круг.
        Canvas(Modifier.fillMaxSize()) {
            // Прочитать frameNs, чтобы перерисовывать волны на каждом кадре.
            val frameTimeNs = frameNs
            if (wavesVisible && smoothAmp >= 0f) {
                val phase = frameTimeNs / 1_000_000_000f
                drawBlob(
                    cx = circleCx + slideDeltaPx,
                    cy = circleCy,
                    baseRadius = bigMin,
                    radiusRange = bigRange,
                    scale = bigScale,
                    amp = smoothAmp,
                    time = phase,
                    points = 12,
                    seed = 1.7f,
                    color = circlePrimary.copy(alpha = 0.30f),
                )
                drawBlob(
                    cx = circleCx + slideDeltaPx,
                    cy = circleCy,
                    baseRadius = smallMin,
                    radiusRange = smallRange,
                    scale = smallScale,
                    amp = smoothAmp,
                    time = phase,
                    points = 11,
                    seed = 4.1f,
                    color = circlePrimary.copy(alpha = 0.15f),
                )
            }
            if (radius > 0f) {
                drawCircle(
                    color = circlePrimary.copy(alpha = circleAlpha),
                    radius = radius,
                    center = Offset(circleCx + slideDeltaPx, circleCy),
                )
            }
        }

        // Иконка микрофона/камеры ↔ самолётика (send), с cross-fade и +10% размера самолётика.
        if (iconAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(iconX.roundToInt(), iconY.roundToInt()) }
                    .size(iconSize)
                    .graphicsLayer {
                        alpha = iconAlpha
                        scaleX = if (sendK > 0f) 1f + 0.10f * sendBigK else 1f
                        scaleY = if (sendK > 0f) 1f + 0.10f * sendBigK else 1f
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (sendK < 1f) {
                    val sc = if (sendK > 0f) (1f - sendK).coerceAtLeast(0.001f) else 1f
                    Icon(
                        imageVector = if (videoMode) Icons.Filled.Videocam else Icons.Filled.Mic,
                        contentDescription = null,
                        tint = onCircle.copy(alpha = (1f - sendK)),
                        modifier = Modifier.size(iconSize).graphicsLayer {
                            scaleX = sc
                            scaleY = sc
                        },
                    )
                }
                if (sendK > 0f) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = tr("Отправить"),
                        tint = onCircle.copy(alpha = sendK),
                        modifier = Modifier.size(iconSize).graphicsLayer {
                            scaleX = sendK
                            scaleY = sendK
                        },
                    )
                }
            }
        }

        // ControlsView: lock/pause пилюля, шеврон, tooltip.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w - centerEndPx
            val offset = h - circleAreaPx
            val sc = circleScaleCurve(circleScale)
            val snap = animSnap.value
            val hiddenPause = hidePauseK

            var lockSize: Float
            var lockY: Float
            var lockMiddleY: Float
            var lockRotation: Float
            val transformToPause: Float
            if (locked) {
                lockSize = with(density) { 36.dp.toPx() }
                lockY = with(density) { 60.dp.toPx() } + offset + with(density) { 30.dp.toPx() } * (1f - sc) - yAdd +
                    with(density) { 14.dp.toPx() } * moveProgress
                lockMiddleY = lockY + lockSize / 2f - with(density) { 8.dp.toPx() } + with(density) { 2.dp.toPx() }
                val snapRotateBack = if (moveProgress > 0.4f) 1f else moveProgress / 0.4f
                lockRotation = 9f * (1f - moveProgress) * (1f - snap) - 15f * snap * (1f - snapRotateBack)
                transformToPause = moveProgress
            } else {
                lockSize = with(density) { 36.dp.toPx() } + with(density) { 28.dp.toPx() } * moveProgress
                lockY = with(density) { 60.dp.toPx() } - with(density) { 14.dp.toPx() } * moveProgress + offset +
                    with(density) { 30.dp.toPx() } * (1f - sc) - yAdd
                lockMiddleY = lockY + lockSize / 2f - with(density) { 8.dp.toPx() } + with(density) { 2.dp.toPx() } +
                    with(density) { 2.dp.toPx() } * moveProgress - with(density) { 10.dp.toPx() } * moveProgress
                lockRotation = 9f * (1f - moveProgress)
                transformToPause = 0f
            }

            // Tooltip.
            if (tooltipAlpha > 0.01f) {
                val tx = w - tooltipW - with(density) { 44.dp.toPx() }
                val ty = offset + with(density) { 16.dp.toPx() }
                val a = tooltipAlpha
                drawRoundRect(
                    color = tooltipBg.copy(alpha = a),
                    topLeft = Offset(tx - with(density) { 8.dp.toPx() }, ty - with(density) { 2.dp.toPx() }),
                    size = Size(tooltipW + with(density) { 44.dp.toPx() }, tooltipH + with(density) { 6.dp.toPx() }),
                    cornerRadius = CornerRadius(with(density) { 5.dp.toPx() }),
                )
                drawText(
                    textLayoutResult = tooltipLayout,
                    topLeft = Offset(tx, ty),
                    alpha = a,
                )
                // Маленький анимированный шеврон вверх у правого края подсказки.
                val idle = 0.5f + 0.5f * cos(hintPhase * 2f * PI.toFloat())
                val ax = w - centerFromEnd.toPx()
                val ay = offset + with(density) { 17.dp.toPx() } + tooltipH / 2f - idle * with(density) { 3.dp.toPx() }
                val arrow = Path().apply {
                    moveTo(ax - with(density) { 5.dp.toPx() }, ay + with(density) { 4.dp.toPx() })
                    lineTo(ax, ay)
                    lineTo(ax + with(density) { 5.dp.toPx() }, ay + with(density) { 4.dp.toPx() })
                }
                drawPath(
                    arrow,
                    tooltipFg.copy(alpha = a),
                    style = Stroke(
                        width = with(density) { 1.5.dp.toPx() },
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            val translation = if (1f - circleScale != 0f) 1f - circleScale else if (exitStep2 != 0f) exitStep2 else 0f
            var dy = with(density) { 72.dp.toPx() } * translation +
                with(density) { 72.dp.toPx() } * (1f - lockHideSmooth)
            dy = dy.coerceAtMost(with(density) { 72.dp.toPx() })
            val s = (1f - hiddenPause) * circleScale * (1f - exitStep2) * lockHideSmooth
            if (s <= 0.001f) return@Canvas

            scale(s, s, pivot = Offset(cx, lockMiddleY + dy)) {
                val pillLeft = cx - with(density) { 18.dp.toPx() }
                val pillRight = cx + with(density) { 18.dp.toPx() }
                val pillTop = lockY + dy
                val pillBottom = pillTop + lockSize
                // Лёгкая тень + фон пилюли.
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.16f * circleScale),
                    topLeft = Offset(pillLeft, pillTop + with(density) { 2.dp.toPx() }),
                    size = Size(pillRight - pillLeft, lockSize),
                    cornerRadius = CornerRadius(with(density) { 18.dp.toPx() }),
                )
                drawRoundRect(
                    color = surfacePill.copy(alpha = 0.97f),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillRight - pillLeft, lockSize),
                    cornerRadius = CornerRadius(with(density) { 18.dp.toPx() }),
                )
                drawRoundRect(
                    color = scheme.outlineVariant.copy(alpha = 0.45f),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillRight - pillLeft, lockSize),
                    cornerRadius = CornerRadius(with(density) { 18.dp.toPx() }),
                    style = Stroke(with(density) { 1.dp.toPx() }),
                )

                val bodyLeft = cx - with(density) { 6.dp.toPx() } - with(density) { 2.dp.toPx() } * (1f - transformToPause)
                val bodyTop = lockMiddleY + dy - with(density) { 2.dp.toPx() } * (1f - transformToPause)
                val bodyRight = cx + with(density) { 6.dp.toPx() } + with(density) { 2.dp.toPx() } * (1f - transformToPause)
                val bodyBottom = lockMiddleY + dy + with(density) { 12.dp.toPx() } + with(density) { 2.dp.toPx() } * (1f - transformToPause)
                val bodyRect = Rect(bodyLeft, bodyTop, bodyRight, bodyBottom)
                val locCx = bodyRect.center.x
                val locCy = bodyRect.center.y

                // Плавный переход lock ↔ pause.
                val morph = EaseBoth.transform(clamp01(transformToPause))
                val keyholeT = clamp01(morph / 0.4f)
                val splitT = EaseOut.transform(clamp01((morph - 0.3f) / 0.7f))
                val shackleAlpha = 1f - clamp01((morph - 0.15f) / 0.7f)

                val resumeK = if (paused) 1f else 0f
                val glyphAlpha = 1f - resumeK

                if (glyphAlpha > 0.001f) {
                    withTransform({
                        translate(left = 0f, top = with(density) { 2.dp.toPx() } * (1f - moveProgress))
                        rotate(lockRotation, pivot = Offset(locCx, locCy))
                    }) {
                        if (morph < 1f && shackleAlpha > 0f) {
                            val strokeW = with(density) { 1.7.dp.toPx() }
                            val shackleColor = lockColor.copy(alpha = shackleAlpha * glyphAlpha)
                            val clipBottom = dy + bodyBottom + with(density) { 2.dp.toPx() } * (1f - moveProgress)
                            clipRect(
                                left = 0f,
                                top = 0f,
                                right = w,
                                bottom = if (transformToPause > 0f) minOf(clipBottom, bodyRect.top + with(density) { 0.5.dp.toPx() }) else clipBottom,
                            ) {
                                val sx = cx - with(density) { 4.dp.toPx() }
                                val sy = bodyRect.top - with(density) { 6.dp.toPx() } -
                                    flerp(with(density) { 2.dp.toPx() }, with(density) { 1.5.dp.toPx() }, moveProgress) +
                                    with(density) { 11.dp.toPx() } * morph +
                                    with(density) { 2.dp.toPx() } * snap
                                val unit = with(density) { 1.dp.toPx() }
                                withTransform({
                                    translate(left = sx, top = sy)
                                    if (lockRotation > 0f) rotate(lockRotation, pivot = Offset(8f * unit, 8f * unit))
                                }) {
                                    drawLine(
                                        shackleColor,
                                        Offset(8f * unit, 4f * unit),
                                        Offset(8f * unit, (6f + 4f * (1f - morph)) * unit),
                                        strokeWidth = strokeW,
                                        cap = StrokeCap.Round,
                                    )
                                    val shackleArc = Path().apply {
                                        moveTo(0f, 4f * unit)
                                        cubicTo(
                                            0f, 1.79f * unit,
                                            1.79f * unit, 0f,
                                            4f * unit, 0f,
                                        )
                                        cubicTo(
                                            6.21f * unit, 0f,
                                            8f * unit, 1.79f * unit,
                                            8f * unit, 4f * unit,
                                        )
                                    }
                                    drawPath(
                                        shackleArc,
                                        shackleColor,
                                        style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )
                                    drawLine(
                                        shackleColor,
                                        Offset(0f, 4f * unit),
                                        Offset(0f, (4f + 4f * snap * (1f - moveProgress)) * unit),
                                        strokeWidth = strokeW,
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        }

                        val glyphColor = lockColor.copy(alpha = glyphAlpha)
                        if (transformToPause > 0f) {
                            val gapHalf = with(density) { 1.66.dp.toPx() } * splitT
                            val outerR = flerp(with(density) { 3.dp.toPx() }, with(density) { 1.5.dp.toPx() }, morph)
                            val innerR = with(density) { 1.5.dp.toPx() } * splitT
                            val leftRect = Rect(bodyRect.left, bodyRect.top, bodyRect.center.x - gapHalf, bodyRect.bottom)
                            val rightRect = Rect(bodyRect.center.x + gapHalf, bodyRect.top, bodyRect.right, bodyRect.bottom)
                            val leftPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = leftRect.left,
                                        top = leftRect.top,
                                        right = leftRect.right,
                                        bottom = leftRect.bottom,
                                        topLeftCornerRadius = CornerRadius(outerR),
                                        topRightCornerRadius = CornerRadius(innerR),
                                        bottomRightCornerRadius = CornerRadius(innerR),
                                        bottomLeftCornerRadius = CornerRadius(outerR),
                                    ),
                                )
                            }
                            val rightPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = rightRect.left,
                                        top = rightRect.top,
                                        right = rightRect.right,
                                        bottom = rightRect.bottom,
                                        topLeftCornerRadius = CornerRadius(innerR),
                                        topRightCornerRadius = CornerRadius(outerR),
                                        bottomRightCornerRadius = CornerRadius(outerR),
                                        bottomLeftCornerRadius = CornerRadius(innerR),
                                    ),
                                )
                            }
                            drawPath(leftPath, glyphColor)
                            drawPath(rightPath, glyphColor)
                        } else {
                            drawRoundRect(
                                color = glyphColor,
                                topLeft = Offset(bodyRect.left, bodyRect.top),
                                size = Size(bodyRect.width, bodyRect.height),
                                cornerRadius = CornerRadius(with(density) { 3.dp.toPx() }),
                            )
                        }
                        if (keyholeT < 1f) {
                            drawCircle(
                                color = surfacePill.copy(alpha = (1f - keyholeT) * glyphAlpha),
                                radius = with(density) { 2.dp.toPx() } * (1f - keyholeT),
                                center = Offset(bodyRect.center.x, bodyRect.center.y),
                            )
                        }
                    }
                }

                // Продолжение записи: микрофон/камера в пилюле вместо замка/паузы.
                if (resumeK > 0.001f) {
                    val center = Offset(bodyRect.center.x, bodyRect.center.y)
                    drawResumeGlyph(center, videoMode, lockColor.copy(alpha = resumeK), with(density) { 1.dp.toPx() })
                }

                // Шеврон ^ в нижней части пилюли (подсказка «вверх — закрепить»).
                val showChevron = !locked && !canceledByGesture && recording && moveProgress > 0.55f &&
                    transformToPause == 0f && exitProgress == 0f
                if (showChevron) {
                    val vis = clamp01((moveProgress - 0.55f) / 0.45f)
                    if (vis > 0.01f) {
                        val baseY = pillTop + lockSize - with(density) { 17.dp.toPx() }
                        val wy = baseY - with(density) { 2.5.dp.toPx() } * waveTriangle(hintPhase)
                        val path = Path().apply {
                            moveTo(cx - with(density) { 5.dp.toPx() }, wy + with(density) { 4.dp.toPx() })
                            lineTo(cx, wy)
                            lineTo(cx + with(density) { 5.dp.toPx() }, wy + with(density) { 4.dp.toPx() })
                        }
                        drawPath(
                            path,
                            lockColor.copy(alpha = vis),
                            style = Stroke(
                                width = with(density) { 1.6.dp.toPx() },
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }

        // Интерактивная зона только справа внизу (круг отправки и pause-пилюля), чтобы не
        // перехватывать нажатие «Отмена» в строке записи под этим оверлеем.
        if (locked && exitProgress == 0f) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .width(100.dp)
                    .height(170.dp)
                    .then(tapModifier),
            )
        }
    }
}

private fun DrawScope.drawBlob(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    radiusRange: Float,
    scale: Float,
    amp: Float,
    time: Float,
    points: Int,
    seed: Float,
    color: Color,
) {
    if (scale <= 0.001f) return
    val path = Path()
    val step = (2.0 * PI / points).toFloat()
    val xs = FloatArray(points)
    val ys = FloatArray(points)
    for (i in 0 until points) {
        val angle = i * step - PI.toFloat() / 2f
        val w1 = sin(time * 2.1f + i * 1.83f + seed)
        val w2 = sin(time * 3.4f + i * 2.71f - seed * 1.3f)
        val shape = 0.5f + 0.5f * (w1 * 0.65f + w2 * 0.35f)
        val r = (baseRadius + radiusRange * shape) * scale * (1f + 0.06f * amp * w1)
        xs[i] = cx + cos(angle) * r
        ys[i] = cy + sin(angle) * r
    }
    fun midpoint(i: Int, j: Int): Offset = Offset((xs[i] + xs[j]) / 2f, (ys[i] + ys[j]) / 2f)
    val first = midpoint(points - 1, 0)
    path.moveTo(first.x, first.y)
    for (i in 0 until points) {
        val cur = i
        val next = (i + 1) % points
        val mid = midpoint(cur, next)
        path.quadraticTo(xs[cur], ys[cur], mid.x, mid.y)
    }
    path.close()
    drawPath(path, color)
}

/** Мини-иконка микрофона/камеры внутри pause-пилюли в состоянии "продолжить". */
private fun DrawScope.drawResumeGlyph(center: Offset, videoMode: Boolean, color: Color, unit: Float) {
    val stroke = 1.7f * unit
    if (videoMode) {
        val w = 9f * unit
        val h = 7f * unit
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - w, center.y - h / 2f),
            size = Size(w * 0.72f + w * 0.4f, h),
            cornerRadius = CornerRadius(1.8f * unit),
            style = Stroke(stroke),
        )
        val lens = Path().apply {
            moveTo(center.x + w * 0.28f, center.y - h * 0.22f)
            lineTo(center.x + w * 0.72f, center.y - h * 0.42f)
            lineTo(center.x + w * 0.72f, center.y + h * 0.42f)
            lineTo(center.x + w * 0.28f, center.y + h * 0.22f)
        }
        drawPath(lens, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    } else {
        val capW = 4.6f * unit
        val capH = 7.4f * unit
        drawRoundRect(
            color = color,
            topLeft = Offset(center.x - capW / 2f, center.y - 7.3f * unit),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(capW / 2f),
            style = Stroke(stroke),
        )
        val cradle = Path().apply {
            moveTo(center.x - 4.4f * unit, center.y - 2.4f * unit)
            lineTo(center.x - 4.4f * unit, center.y + 0.6f * unit)
            quadraticTo(center.x - 4.4f * unit, center.y + 3.4f * unit, center.x, center.y + 3.4f * unit)
            quadraticTo(center.x + 4.4f * unit, center.y + 3.4f * unit, center.x + 4.4f * unit, center.y + 0.6f * unit)
            lineTo(center.x + 4.4f * unit, center.y - 2.4f * unit)
        }
        drawPath(cradle, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color,
            Offset(center.x, center.y + 3.4f * unit),
            Offset(center.x, center.y + 6.2f * unit),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(center.x - 2.8f * unit, center.y + 6.2f * unit),
            Offset(center.x + 2.8f * unit, center.y + 6.2f * unit),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
