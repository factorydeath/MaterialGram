package app.materialgram.core.logging

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.DialogActionButton
import kotlinx.coroutines.launch

/**
 * Показывает один диалог после аварийного завершения прошлого запуска.
 * Пользователь может сразу отправить диагностический пакет или закрыть уведомление;
 * отчёт при этом остаётся в хранилище и попадёт в экспорт из настроек.
 */
@Composable
fun CrashNoticeHost() {
    val notice by CrashCenter.pendingNotice.collectAsState()
    val current = notice ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember(current.id) { mutableStateOf(false) }
    val time = if (current.timeMillis > 0L) CrashReport.formatTime(current.timeMillis) else ""
    val detail = current.detail.take(300)
    AppDialog(
        onDismissRequest = { CrashCenter.dismissPending() },
        icon = {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp),
            )
        },
        title = { Text(current.title) },
        text = {
            Text(
                buildString {
                    append("Прошлый запуск завершился аварийно: ")
                    append(current.summary)
                    if (time.isNotEmpty()) append(" (").append(time).append(')')
                    append('.')
                    if (detail.isNotBlank()) {
                        append("\n\n").append(detail)
                    }
                    append("\n\nОтчёт сохранён в памяти приложения. Отправьте его разработчику, ")
                    append("чтобы помочь найти и исправить причину.")
                },
            )
        },
        confirmButton = {
            DialogActionButton(
                text = if (exporting) "Сбор логов…" else "Отправить лог",
                enabled = !exporting,
                onClick = {
                    if (!exporting) {
                        exporting = true
                        scope.launch {
                            val uri = LogExporter.export(context)
                            if (uri == null) {
                                Toast.makeText(context, "Не удалось собрать логи", Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching { context.startActivity(LogExporter.chooser(context, uri)) }
                                    .onFailure { AppLog.w("CrashNotice", "cannot open share sheet", it) }
                            }
                            CrashCenter.dismissPending()
                            exporting = false
                        }
                    }
                },
            )
        },
        dismissButton = {
            DialogActionButton(
                text = "Позже",
                primary = false,
                onClick = { CrashCenter.dismissPending() },
            )
        },
    )
}
