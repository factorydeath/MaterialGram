package app.materialgram.feature.extras

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.tr

/** Диалог личной заметки к сообщению: видна только вам, в Telegram не отправляется. */
@Composable
fun MessageNoteDialog(
    messagePreview: String,
    initial: String,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Заметка к сообщению")) },
        text = {
            Column {
                if (messagePreview.isNotBlank()) {
                    Text(
                        messagePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(tr("Ваша заметка")) },
                    minLines = 3,
                    maxLines = 8,
                    shape = MaterialTheme.shapes.large,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Видна только вам и хранится на этом устройстве."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { DialogActionButton(text = tr("Сохранить"), onClick = { onSave(text) }) },
        dismissButton = {
            if (onDelete != null) {
                DialogActionButton(text = tr("Удалить"), onClick = onDelete, primary = false, destructive = true)
            }
            DialogActionButton(text = tr("Отмена"), onClick = onDismiss, primary = false)
        },
    )
}
