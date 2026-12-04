package app.materialgram.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

/** Визуальный размер чекбокса; зона нажатия остаётся 48 dp. */
private val CheckboxVisualSize = 24.dp

/** Небольшое, аккуратное скругление вместо грубых прямых углов. */
private val CheckboxShape = RoundedCornerShape(7.dp)

/**
 * Чекбокс Material 3 Expressive: мягкое скругление, анимированная галочка
 * и пружинное сжатие при нажатии. [onCheckedChange] = null — визуальная
 * отметка для строки, которая обрабатывает нажатие сама.
 */
@Composable
fun ExpressiveCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onCheckedChange != null && enabled) {
        Modifier.toggleable(
            value = checked,
            interactionSource = interaction,
            indication = LocalIndication.current,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }
    CheckboxBody(
        checked = checked,
        indeterminate = false,
        interaction = interaction,
        enabled = enabled,
        modifier = modifier.then(clickable),
    )
}

/** Трёхсостоянийный вариант для списков «выбрать всё». */
@Composable
fun ExpressiveTriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null && enabled) {
        Modifier.triStateToggleable(
            state = state,
            interactionSource = interaction,
            indication = LocalIndication.current,
            role = Role.Checkbox,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    CheckboxBody(
        checked = state == ToggleableState.On,
        indeterminate = state == ToggleableState.Indeterminate,
        interaction = interaction,
        enabled = enabled,
        modifier = modifier.then(clickable),
    )
}

@Composable
private fun CheckboxBody(
    checked: Boolean,
    indeterminate: Boolean,
    interaction: MutableInteractionSource,
    enabled: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val active = checked || indeterminate
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> scheme.onSurface.copy(alpha = 0.12f)
            active -> scheme.primary
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 160),
        label = "checkboxContainer",
    )
    val border by animateColorAsState(
        targetValue = when {
            !enabled -> scheme.onSurface.copy(alpha = 0.26f)
            active -> scheme.primary
            else -> scheme.outline
        },
        animationSpec = tween(durationMillis = 160),
        label = "checkboxBorder",
    )
    val markColor = when {
        !enabled -> scheme.surface.copy(alpha = 0.72f)
        else -> scheme.onPrimary
    }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "checkboxScale",
    )
    val markProgress by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = if (active) 180 else 110),
        label = "checkboxMark",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(12.dp)
            .size(CheckboxVisualSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CheckboxShape)
            .background(container)
            .border(2.dp, border, CheckboxShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (indeterminate) Icons.Filled.Remove else Icons.Filled.Check,
            contentDescription = null,
            tint = markColor,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    alpha = markProgress
                    val markScale = 0.62f + 0.38f * markProgress
                    scaleX = markScale
                    scaleY = markScale
                },
        )
    }
}
