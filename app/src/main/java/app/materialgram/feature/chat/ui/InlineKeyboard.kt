package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.i18n.tr
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.Dp
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.feature.chat.data.InlineButton
import app.materialgram.feature.chat.data.InlineButtonKind
import app.materialgram.feature.miniapp.ui.LocalOpenMiniApp
import app.materialgram.feature.miniapp.ui.MiniAppRequest
import app.materialgram.feature.chat.data.MessageItem
import kotlinx.coroutines.launch

/**
 * Inline-клавиатура бота под сообщением: ряды кнопок одинаковой ширины внутри ряда.
 *
 * [mine] — true, если пузырь принадлежит нам (фон primaryContainer), false — чужой пузырь.
 * Цвета кнопок адаптируются к фону пузыря, оставаясь синхронными с акцентным цветом темы:
 *   - своё сообщение: кнопка = onPrimaryContainer-фон + primaryContainer-текст (инверсия пузыря)
 *   - чужое сообщение: кнопка = primary-фон + onPrimary-текст (стандартный акцент)
 *   - кастомный фон пузыря: контрастный цвет поверх него
 */
@Composable
fun InlineKeyboard(
    message: MessageItem,
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier,
    mine: Boolean = false,
    customBubbleBg: Color? = null,
    bottomOuter: Dp = 18.dp,
    onSwitchInline: ((query: String, currentChat: Boolean, botUserId: Long?) -> Unit)? = null,
    onOpenUser: ((userId: Long) -> Unit)? = null,
) {
    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val openMiniApp = LocalOpenMiniApp.current
    val scope = rememberCoroutineScope()
    // Позиция кнопки, ответа на которую ждём; такая кнопка приглушена и повторно не нажимается.
    var pending by remember(message.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var alertText by remember { mutableStateOf<String?>(null) }

    fun press(row: Int, col: Int, button: InlineButton) {
        when (button.kind) {
            InlineButtonKind.URL -> button.url?.let(openLink)
            InlineButtonKind.COPY -> {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("text", button.copyText.orEmpty()))
                Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
            }
            InlineButtonKind.CALLBACK -> {
                if (pending != null) return
                val data = button.data ?: return
                pending = row to col
                scope.launch {
                    viewModel.pressButton(message.id, data)
                        .onSuccess { answer ->
                            when {
                                answer.url.isNotBlank() -> openLink(answer.url)
                                answer.text.isBlank() -> Unit
                                answer.showAlert -> alertText = answer.text
                                else -> Toast.makeText(context, answer.text, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .onFailure { e ->
                            Toast.makeText(context, e.message ?: tr("Бот не ответил"), Toast.LENGTH_SHORT).show()
                        }
                    pending = null
                }
            }
            InlineButtonKind.WEBAPP -> button.url?.let { url ->
                // Бот — отправитель сообщения; в личном чате с ботом id чата совпадает с id бота.
                openMiniApp(
                    MiniAppRequest(
                        chatId = message.chatId,
                        botUserId = message.senderUserId ?: message.chatId,
                        url = url,
                        buttonText = button.text,
                    ),
                )
            }
            InlineButtonKind.SWITCH_INLINE -> {
                if (onSwitchInline != null) {
                    onSwitchInline(button.query.orEmpty(), button.switchCurrentChat, message.senderUserId)
                } else {
                    Toast.makeText(context, tr("Переключение inline-запроса"), Toast.LENGTH_SHORT).show()
                }
            }
            InlineButtonKind.USER -> {
                val uid = button.userId
                if (uid != null && onOpenUser != null) onOpenUser(uid)
            }
            InlineButtonKind.OTHER ->
                Toast.makeText(context, tr("Эта кнопка пока не поддерживается"), Toast.LENGTH_SHORT).show()
        }
    }

    // Аккуратные тональные кнопки под пузырём (как в Telegram / M3 Expressive, без кричащих сплошных плашек).
    val scheme = MaterialTheme.colorScheme
    val (btnColor, btnContent) = when {
        customBubbleBg != null -> {
            val isLight = customBubbleBg.luminance() > 0.52f
            val fg = if (isLight) Color(0xFF1A1C1E) else Color.White
            val bg = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
            bg to fg
        }
        mine -> scheme.primaryContainer.copy(alpha = 0.85f) to scheme.onPrimaryContainer
        else -> scheme.surfaceContainerHighest to scheme.onSurface
    }

    // Сгруппированная клавиатура: верхние углы состыкованы с пузырём, нижние внешние — крупные.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        message.buttons.forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEachIndexed { colIndex, button ->
                    InlineButtonCell(
                        button = button,
                        firstRow = rowIndex == 0,
                        lastRow = rowIndex == message.buttons.lastIndex,
                        firstCol = colIndex == 0,
                        lastCol = colIndex == row.lastIndex,
                        bottomOuter = bottomOuter,
                        pending = pending == (rowIndex to colIndex),
                        compact = row.size >= 4,
                        btnColor = btnColor,
                        btnContent = btnContent,
                        modifier = Modifier.weight(1f),
                        onClick = { press(rowIndex, colIndex, button) },
                    )
                }
            }
        }
    }

    alertText?.let { text ->
        AppDialog(
            onDismissRequest = { alertText = null },
            text = { Text(text) },
            confirmButton = { DialogActionButton(text = "OK", onClick = { alertText = null }) },
        )
    }
}

private val KeyTop = 6.dp
private val KeyInner = 4.dp

@Composable
private fun InlineButtonCell(
    button: InlineButton,
    firstRow: Boolean,
    lastRow: Boolean,
    firstCol: Boolean,
    lastCol: Boolean,
    bottomOuter: Dp = 18.dp,
    pending: Boolean,
    /** Много кнопок в ряду: уменьшаем боковые отступы, чтобы подписи не обрезались раньше времени. */
    compact: Boolean,
    btnColor: Color,
    btnContent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cornerSpec: FiniteAnimationSpec<Dp> = if (lowTier) snap() else MaterialTheme.motionScheme.fastSpatialSpec()
    // При нажатии внутренние углы мягко скругляются.
    val inner by animateDpAsState(if (pressed) bottomOuter.coerceAtMost(12.dp) else KeyInner, cornerSpec, label = "keyInner")
    val i = inner.coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(
        topStart = if (firstRow && firstCol) KeyTop else i,
        topEnd = if (firstRow && lastCol) KeyTop else i,
        bottomStart = if (lastRow && firstCol) bottomOuter else i,
        bottomEnd = if (lastRow && lastCol) bottomOuter else i,
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (pending) 0.55f else 1f),
        shape = shape,
        color = btnColor,
        contentColor = btnContent,
        interactionSource = interaction,
        enabled = !pending,
        onClick = onClick,
    ) {
        val badge = when (button.kind) {
            InlineButtonKind.URL -> Icons.Filled.NorthEast
            InlineButtonKind.WEBAPP -> Icons.Filled.RocketLaunch
            InlineButtonKind.COPY -> Icons.Filled.ContentCopy
            InlineButtonKind.SWITCH_INLINE -> Icons.AutoMirrored.Filled.Reply
            InlineButtonKind.USER -> Icons.Filled.Person
            else -> null
        }
        Box(Modifier.fillMaxWidth()) {
            Text(
                button.text,
                // Как в Telegram: одна строка, длинная подпись аккуратно обрезается.
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(
                        start = if (badge != null) (if (compact) 10.dp else 14.dp) else (if (compact) 4.dp else 10.dp),
                        end = if (badge != null) (if (compact) 14.dp else 20.dp) else (if (compact) 4.dp else 10.dp),
                        top = 6.dp,
                        bottom = 6.dp,
                    ),
            )
            if (badge != null) {
                Icon(
                    badge,
                    contentDescription = null,
                    tint = btnContent.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = if (compact) 4.dp else 7.dp)
                        .size(if (compact) 10.dp else 12.dp),
                )
            }
        }
    }
}