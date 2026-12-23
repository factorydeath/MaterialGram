package app.materialgram.core.ui

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

// Появление в списках — мягкий сдвиг и проявление без отскока и масштабирования.
private val AppearShift = 24.dp
private val AppearSpec = spring(dampingRatio = 1f, stiffness = 380f, visibilityThreshold = 0.001f)

/** [t]: 0 — элемент только входит в экран, 1 — на месте. */
private fun GraphicsLayerScope.appearTransform(t: Float, direction: Float) {
    if (t == 1f) return
    alpha = t.coerceIn(0f, 1f)
    translationY = (1f - t) * AppearShift.toPx() * direction
}

@Composable
private fun rememberAppearEnabled(): Boolean =
    rememberDeviceTier() != DeviceTier.Low && !rememberReduceMotion()

/**
 * Появление элемента ленивого списка при пролистывании: выезжает от края, с которого вошёл в экран,
 * проявляется и увеличивается. Элементы, показанные без прокрутки (открытие экрана, новое сообщение),
 * не анимируются. Анимация стартует при размещении элемента, а не при его предварительной композиции,
 * поэтому не успевает проиграться за краем экрана.
 */
@Composable
fun Modifier.lazyItemAppear(
    listState: LazyListState,
    key: Any,
    reverseLayout: Boolean = false,
): Modifier {
    val enabled = rememberAppearEnabled()
    val progress = remember(key) {
        val scrolling = Snapshot.withoutReadObservation { listState.isScrollInProgress }
        Animatable(if (enabled && scrolling) 0f else 1f)
    }
    val direction = remember(key) {
        val forward = Snapshot.withoutReadObservation { listState.lastScrolledForward }
        (if (forward) 1f else -1f) * (if (reverseLayout) -1f else 1f)
    }
    var placed by remember(key) { mutableStateOf(false) }
    LaunchedEffect(progress, placed) {
        if (placed && progress.value < 1f) progress.animateTo(1f, AppearSpec)
    }
    return this
        .onPlaced { placed = true }
        .graphicsLayer { appearTransform(progress.value, direction) }
}

/** true внутри обычной прокручиваемой колонки (настройки): там [columnItemAppear] включён. */
val LocalScrollAppear = staticCompositionLocalOf { false }

/**
 * То же появление для обычной колонки с verticalScroll, где все элементы созданы сразу:
 * момент входа определяется по положению элемента относительно экрана по вертикали.
 * Ушедший за край элемент сбрасывается и при возвращении появляется снова.
 */
@Composable
fun Modifier.columnItemAppear(): Modifier {
    if (!LocalScrollAppear.current || !rememberAppearEnabled()) return this
    val progress = remember { Animatable(1f) }
    var onScreen by remember { mutableStateOf(true) }
    var direction by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(onScreen) {
        if (onScreen) progress.animateTo(1f, AppearSpec) else progress.snapTo(0f)
    }
    // onGloballyPositioned стоит до graphicsLayer, поэтому сдвиг самой анимации на замер не влияет.
    return this
        .onGloballyPositioned { coordinates ->
            val screen = coordinates.findRootCoordinates().size.height
            val top = coordinates.positionInRoot().y
            val now = top < screen && top + coordinates.size.height > 0
            if (now != onScreen) {
                if (!now) direction = if (top >= screen) 1f else -1f
                onScreen = now
            }
        }
        .graphicsLayer { appearTransform(progress.value, direction) }
}

/**
 * Плавное появление, исчезновение и перестановка элемента ленивого списка.
 * На слабых устройствах анимация отключена, чтобы не нагружать кадры.
 */
// Фабрика модификатора живёт в области LazyItemScope (как и сам Modifier.animateItem), поэтому это не расширение Modifier.
@SuppressLint("ModifierFactoryExtensionFunction")
@Composable
fun LazyItemScope.animateItemSmooth(): Modifier =
    if (rememberDeviceTier() == DeviceTier.Low) Modifier else Modifier.animateItem()
