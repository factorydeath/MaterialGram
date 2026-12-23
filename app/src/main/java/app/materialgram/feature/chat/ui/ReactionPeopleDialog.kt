package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.feature.chat.data.FileState
import kotlinx.coroutines.flow.Flow

/** Список поставивших реакцию: аватары, имена и догрузка страниц. */
@Composable
fun ReactionPeopleDialog(
    state: ReactionPeopleUi,
    fileState: (Int) -> Flow<FileState>,
    onLoadMore: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (state.total > 0) tr("Реакции · {0}", state.total) else tr("Кто поставил реакцию"))
        },
        text = {
            when {
                state.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Загружаем…")
                }
                state.error != null && state.items.isEmpty() -> Text(
                    state.error,
                    color = MaterialTheme.colorScheme.error,
                )
                state.items.isEmpty() -> Text(
                    "Пока никто не поставил реакцию",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.items.forEach { person ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FileAvatar(
                                title = person.name,
                                fileId = person.avatarFileId,
                                fileState = fileState,
                                size = 36.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                person.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (state.nextOffset.isNotEmpty()) {
                        TextButton(onClick = onLoadMore, enabled = !state.loadingMore) {
                            Text(if (state.loadingMore) "Загружаем…" else "Показать ещё")
                        }
                    }
                    state.error?.let { error ->
                        Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { DialogActionButton(text = "Закрыть", onClick = onDismiss) },
    )
}
