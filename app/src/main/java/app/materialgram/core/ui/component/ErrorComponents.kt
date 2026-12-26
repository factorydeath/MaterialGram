package app.materialgram.core.ui.component

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import app.materialgram.core.ui.component.AppDialog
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.ReportedError
import app.materialgram.core.ui.error.UiErrorReporter
import app.materialgram.core.ui.error.UserError
import app.materialgram.core.ui.error.toUserError

/**
 * Диалог ошибки действия: человеческое объяснение, необязательные технические
 * подробности и повтор. Успешные операции остаются короткими уведомлениями,
 * а ошибки больше не теряются в тостах.
 */
@Composable
fun ErrorDialog(
    error: UserError?,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    val current = error ?: return
    var expanded by remember(current) { mutableStateOf(false) }
    val details = current.details
    AppDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp),
            )
        },
        title = { Text(current.title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelegramStarText(
                    current.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!details.isNullOrBlank()) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) {
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (expanded) tr("Скрыть подробности") else tr("Показать подробности"))
                    }
                    AnimatedVisibility(visible = expanded) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Text(
                                    details,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onRetry != null && current.retryable) {
                DialogActionButton(
                    text = tr("Повторить"),
                    onClick = { onRetry() },
                    leadingIcon = {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                )
            }
        },
        dismissButton = {
            DialogActionButton(text = tr("Закрыть"), onClick = onDismiss, primary = false)
        },
    )
}

/**
 * Компактная ошибка внутри экрана: для загрузок, которым не нужен модальный диалог.
 * Всегда содержит повтор, чтобы пользователь не оставался с пустым блоком.
 */
@Composable
fun InlineErrorCard(
    error: UserError,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(error) { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    error.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            TelegramStarText(error.message, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!error.details.isNullOrBlank()) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(if (expanded) tr("Скрыть подробности") else tr("Подробности"))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (onRetry != null) {
                    TextButton(
                        onClick = onRetry,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Повторить"))
                    }
                }
            }
            AnimatedVisibility(visible = expanded) {
                SelectionContainer {
                    Text(
                        error.details.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

/**
 * Показывает ошибку, которая хранится строкой в состоянии экрана, через общий
 * диалог: понятное объяснение, технические подробности и повтор. Сразу сбрасывает
 * состояние, чтобы при рекомпозиции ошибка не всплыла второй раз.
 */
@Composable
fun ReportErrorEffect(
    error: String?,
    onDismiss: () -> Unit,
    title: String = tr("Не удалось выполнить действие"),
    retry: (() -> Unit)? = null,
) {
    LaunchedEffect(error) {
        val text = error ?: return@LaunchedEffect
        UiErrorReporter.report(text.toUserError(title), retry)
        onDismiss()
    }
}

/**
 * Глобальный показ ошибок для всей Activity. Подключается один раз в корне
 * композиции: ошибки из любых экранов показываются по очереди и не теряются,
 * если пользователь как раз закрывает предыдущую.
 */
@Composable
fun GlobalErrorHost() {
    val queue = remember { ArrayDeque<ReportedError>() }
    var current by remember { mutableStateOf<ReportedError?>(null) }

    LaunchedEffect(Unit) {
        UiErrorReporter.events.collect { event ->
            val shown = current
            if (shown == null) {
                current = event
            } else if (shown.error != event.error) {
                queue.addLast(event)
            }
        }
    }

    val shown = current ?: return
    ErrorDialog(
        error = shown.error,
        onDismiss = {
            UiErrorReporter.clearRecent()
            current = queue.removeFirstOrNull()
        },
        onRetry = shown.retry,
    )
}
