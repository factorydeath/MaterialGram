package app.materialgram.feature.groupadmin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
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
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TextButton
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.groupadmin.data.InviteLinkMemberItem
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.Flow
import app.materialgram.core.ui.animateItemSmooth

/**
 * Шторка «Кто вступил по ссылке»: список участников с пагинацией. Доступна и для
 * отозванных ссылок — TDLib хранит историю вступлений по ним.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteLinkMembersSheet(
    state: InviteLinkMembersState,
    fileState: (Int) -> Flow<FileState>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenProfile: ((Long) -> Unit)?,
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
                    Icons.Filled.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        tr("Участники ссылки"),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        state.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!state.loading && state.totalCount > 0) {
                    Text(
                        state.totalCount.toString(),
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

                state.items.isEmpty() && state.error != null -> Column(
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
                    tr("По этой ссылке ещё никто не вступил"),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                else -> LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(state.items, key = { it.userId }, contentType = { "invite-member" }) { member ->
                        Box(animateItemSmooth()) {
                            InviteLinkMemberRow(
                                member = member,
                                fileState = fileState,
                                onClick = onOpenProfile?.let { open -> { open(member.userId) } },
                            )
                        }
                    }
                    if (state.error != null) {
                        item("error") {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                                Text(
                                    state.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                TextButton(onClick = onRetry) { Text(tr("Повторить")) }
                            }
                        }
                    }
                    if (!state.end && state.error == null) {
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
private fun InviteLinkMemberRow(
    member: InviteLinkMemberItem,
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
            title = member.name,
            fileId = member.photoFileId,
            fileState = fileState,
            size = 44.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                member.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            member.username?.takeIf { it.isNotBlank() }?.let { username ->
                Text(
                    "@$username",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            if (member.joinedDate > 0) {
                Text(
                    tr("Вступил(а) {0}", formatMemberDate(member.joinedDate)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (member.viaFolder) {
                Text(
                    tr("По ссылке из папки"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            member.approverName?.let { approver ->
                Text(
                    tr("Одобрил(а): {0}", approver),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatMemberDate(seconds: Int): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(seconds * 1000L))
