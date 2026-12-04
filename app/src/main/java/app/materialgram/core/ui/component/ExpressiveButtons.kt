package app.materialgram.core.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.FilledTonalButton as M3FilledTonalButton

/*
 * Кнопки Material 3 Expressive: форма «перетекает» при нажатии, корпус мягко
 * сжимается, а минимальная высота 48 dp делает их удобными для пальца.
 * Поддерживаются оба API Material 3: классическая [shape] и Expressive [shapes].
 */

/** Минимальная высота любой кнопки: соответствует рекомендациям Material для touch-целей. */
private val ButtonMinHeight = 48.dp

/** Комфортные внутренние отступы для заполненных и контурных кнопок. */
private val FilledContentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

/** Чуть компактнее по горизонтали, но с той же удобной высотой. */
private val TextContentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

private const val PRESSED_CORNER_PERCENT = 22

/**
 * Форма кнопки по умолчанию («таблетка»): при нажатии скругление углов на мгновение уменьшается
 * и плавно возвращается после отпускания.
 */
@Composable
private fun pressShape(source: MutableInteractionSource): Shape {
    val pressed by source.collectIsPressedAsState()
    val percent by androidx.compose.animation.core.animateIntAsState(
        targetValue = if (pressed) PRESSED_CORNER_PERCENT else 50,
        animationSpec = tween(durationMillis = if (pressed) 60 else 160),
        label = "buttonCorner",
    )
    return RoundedCornerShape(percent)
}

/** Лёгкое сжатие корпуса при нажатии — так кнопка ощущается «живой». */
@Composable
private fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "buttonScale",
    ).value
}

private fun Modifier.buttonBody(scale: Float): Modifier =
    defaultMinSize(minHeight = ButtonMinHeight).graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = FilledContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val internalSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: internalSource
    val pressedShape = pressShape(source)
    val scale = pressScale(source)
    val body = modifier.buttonBody(scale)
    if (shapes != null && shape == null) {
        M3Button(
            onClick = onClick,
            shapes = shapes,
            modifier = body,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    } else {
        M3Button(
            onClick = onClick,
            modifier = body,
            enabled = enabled,
            shape = shape ?: pressedShape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    }
}

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
    contentPadding: PaddingValues = FilledContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val internalSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: internalSource
    val pressedShape = pressShape(source)
    val scale = pressScale(source)
    val body = modifier.buttonBody(scale)
    if (shapes != null && shape == null) {
        M3OutlinedButton(
            onClick = onClick,
            shapes = shapes,
            modifier = body,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    } else {
        M3OutlinedButton(
            onClick = onClick,
            modifier = body,
            enabled = enabled,
            shape = shape ?: pressedShape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = TextContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val internalSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: internalSource
    val pressedShape = pressShape(source)
    val scale = pressScale(source)
    val body = modifier.buttonBody(scale)
    if (shapes != null && shape == null) {
        M3TextButton(
            onClick = onClick,
            shapes = shapes,
            modifier = body,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    } else {
        M3TextButton(
            onClick = onClick,
            modifier = body,
            enabled = enabled,
            shape = shape ?: pressedShape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    }
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = FilledContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val internalSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: internalSource
    val pressedShape = pressShape(source)
    val scale = pressScale(source)
    val body = modifier.buttonBody(scale)
    if (shapes != null && shape == null) {
        M3FilledTonalButton(
            onClick = onClick,
            shapes = shapes,
            modifier = body,
            enabled = enabled,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    } else {
        M3FilledTonalButton(
            onClick = onClick,
            modifier = body,
            enabled = enabled,
            shape = shape ?: pressedShape,
            colors = colors,
            elevation = elevation,
            border = border,
            contentPadding = contentPadding,
            interactionSource = source,
            content = content,
        )
    }
}

/**
 * Иконочная кнопка Expressive. Даже если экран задаёт компактный визуальный размер,
 * зона нажатия остаётся не меньше 48 dp.
 */
@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        enabled = enabled,
        colors = colors,
        content = content,
    )
}
