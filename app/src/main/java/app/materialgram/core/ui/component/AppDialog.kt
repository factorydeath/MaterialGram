package app.materialgram.core.ui.component

import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.rememberReduceMotion
import kotlinx.coroutines.launch

/** Радиус карточки диалога: крупное скругление Material 3 Expressive. */
private val DialogCorner = 28.dp

/** Максимальная ширина карточки на планшетах и в ландшафте. */
private val DialogMaxWidth = 420.dp

/** Затемнение фона под диалогом. */
private const val DialogScrimAlpha = 0.34f

/**
 * Управляет плавным закрытием диалога: сначала проигрывается анимация исчезновения,
 * затем вызывается действие. Доступен кнопкам внутри [AppDialog].
 */
class AppDialogDismiss internal constructor(private val onDismiss: (after: () -> Unit) -> Unit) {
    /** Закрыть диалог с анимацией. */
    fun dismiss() = onDismiss {}

    /** Закрыть диалог с анимацией и выполнить [action] после неё. */
    fun dismissThen(action: () -> Unit) = onDismiss(action)
}

/** Контроллер закрытия текущего [AppDialog]; null вне диалога. */
val LocalAppDialogDismiss = staticCompositionLocalOf<AppDialogDismiss?> { null }

/**
 * Единый диалог приложения в стиле Material 3 Expressive: крупная скруглённая карточка
 * на тональной подложке, иконка в цветном круге, пружинное появление и плавное исчезновение.
 * API совместим с Material [androidx.compose.material3.AlertDialog], поэтому заменяет его один в один.
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()
    val progress = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    val alive = remember { booleanArrayOf(true) }
    DisposableEffect(Unit) { onDispose { alive[0] = false } }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = if (reduceMotion) {
                tween(durationMillis = 140)
            } else {
                spring(
                    dampingRatio = 0.74f,
                    stiffness = 380f,
                    visibilityThreshold = 0.001f,
                )
            },
        )
    }

    val controller = remember(scope, progress) {
        AppDialogDismiss { after ->
            if (closing) return@AppDialogDismiss
            closing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 100 else 150,
                        easing = FastOutLinearInEasing,
                    ),
                )
                latestDismiss()
                after()
                // Если родитель оставил диалог в композиции (например, идёт загрузка и закрытие запрещено),
                // возвращаем карточку на место, чтобы окно не осталось невидимым.
                withFrameNanos { }
                if (alive[0]) {
                    closing = false
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = if (reduceMotion) {
                            tween(durationMillis = 140)
                        } else {
                            spring(dampingRatio = 0.74f, stiffness = 380f, visibilityThreshold = 0.001f)
                        },
                    )
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { controller.dismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                val attrs = window.attributes
                attrs.dimAmount = 0f
                window.attributes = attrs
            }
            onDispose {}
        }

        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = DialogScrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { controller.dismiss() },
                    ),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = modifier
                        .widthIn(max = DialogMaxWidth)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = progress.value
                            val clamped = p.coerceIn(0f, 1f)
                            alpha = clamped
                            val scale = if (reduceMotion) 0.96f + 0.04f * clamped else 0.86f + 0.14f * p
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - clamped) * 28.dp.toPx()
                        }
                        .pointerInput(Unit) { detectTapGestures { } },
                    shape = RoundedCornerShape(DialogCorner),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    CompositionLocalProvider(LocalAppDialogDismiss provides controller) {
                        Column(Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
                            if (icon != null) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CompositionLocalProvider(
                                            LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer,
                                        ) {
                                            icon()
                                        }
                                    }
                                }
                            }
                            if (title != null) {
                                CompositionLocalProvider(
                                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                                ) {
                                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                                }
                                if (text != null) Spacer(Modifier.height(12.dp))
                            }
                            if (text != null) {
                                CompositionLocalProvider(
                                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                                ) {
                                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                                }
                            }
                            if (dismissButton != null || confirmButton != null) {
                                Spacer(Modifier.height(24.dp))
                                FlowRow(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    dismissButton?.invoke()
                                    confirmButton?.invoke()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Кнопка действия диалога: основная — заполненная, второстепенная — текстовая.
 * Сама проигрывает анимацию закрытия [AppDialog] и только потом выполняет [onClick].
 */
@Composable
fun DialogActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    destructive: Boolean = false,
) {
    val controller = LocalAppDialogDismiss.current
    val handleClick = {
        if (controller != null) controller.dismissThen(onClick) else onClick()
    }
    if (primary) {
        Button(
            onClick = handleClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (destructive) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                )
            } else {
                ButtonDefaults.buttonColors()
            },
        ) { Text(text) }
    } else {
        TextButton(
            onClick = handleClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (destructive) {
                ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            } else {
                ButtonDefaults.textButtonColors()
            },
        ) { Text(text) }
    }
}

/** Мягкое появление полноэкранного диалога: прозрачность 0 → 1. */
@Composable
fun Modifier.dialogFadeIn(durationMillis: Int = 200): Modifier {
    val reduceMotion = rememberReduceMotion()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = if (reduceMotion) 120 else durationMillis))
    }
    return graphicsLayer { alpha = progress.value }
}
