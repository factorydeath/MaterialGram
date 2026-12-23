package app.materialgram.feature.settings.extras

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.plugin.PluginPermission
import app.materialgram.plugin.ScanReport
import java.io.File

/** Пакет, который проверка сочла подозрительным и ждёт решения пользователя. */
class PendingPlugin(val file: File, val report: ScanReport)

/** Человеческое описание разрешений: по ним видно, что плагин сможет делать через мост. */
private val PERMISSION_LABELS = mapOf(
    PluginPermission.CHAT_READ to "Читать чаты, сообщения и профили",
    PluginPermission.CHAT_SEND to "Отправлять сообщения и медиа",
    PluginPermission.CHAT_MODIFY to "Редактировать, удалять и закреплять сообщения",
    PluginPermission.NETWORK to "Ходить в интернет",
    PluginPermission.HOOKS to "Перехватывать отправку и правку сообщений",
    PluginPermission.UI to "Добавлять кнопки и пункты меню",
    PluginPermission.IPC to "Обмениваться данными с другими плагинами",
    PluginPermission.TDLIB_RAW to "Вызывать любые методы TDLib в обход экранов",
)

@Composable
fun PluginScanDialog(pending: PendingPlugin, onInstall: () -> Unit, onCancel: () -> Unit) {
    AppDialog(
        onDismissRequest = onCancel,
        title = { Text("Плагин требует внимания") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Проверка нашла признаки, требующие внимания:")
                Spacer(Modifier.height(8.dp))
                Text(pending.report.details(), style = MaterialTheme.typography.bodySmall)

                if (pending.report.permissions.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Запрошенные разрешения:", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    pending.report.permissions.forEach { permission ->
                        Text(
                            "• " + (PERMISSION_LABELS[permission] ?: permission),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "Плагин — это нативный код. Разрешения проверяет только мост MaterialGram; сама " +
                        "библиотека может обращаться к сети и файлам напрямую. Устанавливайте только " +
                        "плагины, которым доверяете.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text("SHA-256: ${pending.report.sha256}", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { DialogActionButton(text = "Не устанавливать", onClick = onCancel) },
        dismissButton = { DialogActionButton(text = "Установить с риском", onClick = onInstall, primary = false, destructive = true) },
    )
}
