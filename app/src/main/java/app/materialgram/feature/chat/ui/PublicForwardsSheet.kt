package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.component.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.PublicForwardItem
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import app.materialgram.core.ui.animateItemSmooth

/**
 * Лист «Публикации»: публичные репосты поста канала в другие каналы и истории.
 * Список подгружается страницами через offset; тап по посту открывает его в исходном канале.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicForwardsSheet(
    state: PublicForwardsUiState,
    fileState: (Int) -> Flow<FileState>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenPost: (chatId: Long, messageId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    tr("Публикации"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (!state.loading && state.total > 0) {
                    Text(
                        state.total.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
                }
            }
            when {
                state.loading -> Box(
                    Modifier.fillMaxWidth().height(180.dp),
                    contentAlignment = Alignment.Center,
                ) { LoadingIndicator() }

                state.error != null && state.items.isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        state.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) { Text(tr("Повторить")) }
                }

                state.items.isEmpty() -> Text(
                    tr("Этот пост ещё не публиковали другие каналы"),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                else -> LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(
                        state.items,
                        key = { item ->
                            when (item) {
                                is PublicForwardItem.Post -> "p:${item.chatId}:${item.messageId}"
                                is PublicForwardItem.Story -> "s:${item.chatId}:${item.storyId}"
                            }
                        },
                        contentType = { "public-forward" },
                    ) { item ->
                        Box(animateItemSmooth()) {
                            PublicForwardRow(
                                item = item,
                                fileState = fileState,
                                onClick = (item as? PublicForwardItem.Post)?.let { post ->
                                    ({ onOpenPost(post.chatId, post.messageId) })
                                },
                            )
                        }
                    }
                    if (state.error != null) {
                        item("error") {
                            Text(
                                state.error,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (state.nextOffset.isNotEmpty()) {
                        item("more") {
                            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                if (state.loadingMore) {
                                    LoadingIndicator()
                                } else {
                                    TextButton(onClick = onLoadMore) { Text(tr("Показать ещё")) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicForwardRow(
    item: PublicForwardItem,
    fileState: (Int) -> Flow<FileState>,
    onClick: (() -> Unit)?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileAvatar(
            title = item.chatTitle,
            fileId = item.photoFileId,
            fileState = fileState,
            size = 44.dp,
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.chatTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatForwardDate(item.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TelegramStarText(
                when (item) {
                    is PublicForwardItem.Post -> item.text
                    is PublicForwardItem.Story -> tr("История")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatForwardDate(date: Int): String {
    if (date <= 0) return ""
    return SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(date * 1000L))
}
