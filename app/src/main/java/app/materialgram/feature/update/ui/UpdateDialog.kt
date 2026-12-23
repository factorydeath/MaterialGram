package app.materialgram.feature.update.ui

import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.format.MarkdownContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialgram.BuildConfig
import app.materialgram.ota.AppUpdater
import app.materialgram.ota.UpdateState

/**
 * Диалог «Обновление vX» при входе в приложение: список изменений, «Обновить» / «Позже».
 * «Обновить» запускает скачивание и открывает страницу обновления с прогрессом.
 */
@Composable
fun UpdateAvailableDialog(
    updater: AppUpdater,
    onOpenUpdatePage: () -> Unit,
) {
    val state by updater.state.collectAsState()
    val postponed by updater.postponedVersion.collectAsState()

    val info = when (val s = state) {
        is UpdateState.Available -> s.info
        is UpdateState.Ready -> s.info
        else -> return
    }
    if (postponed == info.versionName) return

    AppDialog(
        onDismissRequest = { updater.postpone() },
        title = { Text(tr("Обновление {0}", info.versionName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr("Сейчас установлена v{0}", BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Что изменилось:", style = MaterialTheme.typography.titleSmall)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (info.notes.isBlank()) {
                        Text("Список изменений не указан.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        MarkdownContent(
                            markdown = info.notes,
                            bodyStyle = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(text = if (state is UpdateState.Ready) "Установить" else "Обновить", onClick = {
                if (state is UpdateState.Available) updater.download()
                onOpenUpdatePage()
            })
        },
        dismissButton = { DialogActionButton(text = "Позже", onClick = { updater.postpone() }, primary = false) },
    )
}
