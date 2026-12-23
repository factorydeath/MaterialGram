package app.materialgram.core.ui.component

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Общие части нижней панели ввода для всех экранов-чатов (основной чат, комментарии, ассистент):
 * тёмное поле-«таблетка» и круглая кнопка отправки справа. Сама панель — на всю ширину, скруглена сверху
 * (BottomBarShape + barTint() из core.ui.glass).
 */

/** Цвет поля ввода и круглых кнопок слева: чёрный, 50% непрозрачности. */
val ChatBarFieldColor: Color = Color.Black.copy(alpha = 0.5f)

/** Скругление поля ввода. */
val ChatBarFieldCorner = 28.dp

/** Цвет текста и подсказки в поле ввода. */
val ChatBarTextColor: Color = Color.White
val ChatBarHintColor: Color = Color.White.copy(alpha = 0.6f)

/** Цвета Material TextField для поля ввода панели. */
@Composable
fun chatBarTextFieldColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = ChatBarFieldColor,
    unfocusedContainerColor = ChatBarFieldColor,
    focusedTextColor = ChatBarTextColor,
    unfocusedTextColor = ChatBarTextColor,
    focusedPlaceholderColor = ChatBarHintColor,
    unfocusedPlaceholderColor = ChatBarHintColor,
    focusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
    unfocusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
)

/** Круглая кнопка отправки справа от поля ввода. */
@Composable
fun CircleSendButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.size(size),
        enabled = enabled,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            disabledContainerColor = scheme.primary,
            disabledContentColor = scheme.onPrimary.copy(alpha = 0.6f),
        ),
        content = content,
    )
}
