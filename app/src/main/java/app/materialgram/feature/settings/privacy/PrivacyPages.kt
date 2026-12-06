package app.materialgram.feature.settings.privacy

import app.materialgram.core.ui.component.LoadingIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextOverflow
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.FilledTonalButton
import app.materialgram.feature.chat.data.FileState
import kotlinx.coroutines.flow.Flow
import app.materialgram.feature.account.data.BlockedItem
import app.materialgram.feature.account.data.WebsiteItem
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.component.ConfirmDialog
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn

/** Чёрный список: у каждой записи своя кнопка «Разблокировать» справа, без лишних диалогов. */
@Composable
fun BlockedScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadBlocked() }
    val list = state.blocked

    SettingsPageColumn(contentPadding) {
        when {
            list == null -> LoadingBox()
            list.isEmpty() -> SettingsFootnote("Чёрный список пуст.")
            else -> {
                SettingGroup {
                    list.forEach { entry ->
                        item {
                            BlockedRow(
                                entry = entry,
                                busy = entry in state.unblocking,
                                avatarState = viewModel::avatarState,
                                onUnblock = { viewModel.unblock(entry) },
                            )
                        }
                    }
                }
                SettingsFootnote("Заблокированные не могут писать вам, звонить и видеть ваш статус.")
            }
        }
    }
}

@Composable
private fun BlockedRow(
    entry: BlockedItem,
    busy: Boolean,
    avatarState: (Int) -> Flow<FileState>,
    onUnblock: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileAvatar(
            title = entry.title,
            fileId = entry.avatarFileId,
            fileState = avatarState,
            size = 44.dp,
            enablePressScale = false,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            entry.subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onUnblock,
            enabled = !busy,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (busy) {
                LoadingIndicator(Modifier.size(20.dp))
            } else {
                Text("Разблокировать", maxLines = 1, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Сайты, где вход выполнен через Telegram: можно отключить один или все. */
@Composable
fun WebsitesScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadWebsites() }
    var confirmAll by remember { mutableStateOf(false) }
    val list = state.websites

    SettingsPageColumn(contentPadding) {
        when {
            list == null -> LoadingBox()
            list.isEmpty() -> SettingsFootnote("Вы не авторизовались ни на одном сайте через Telegram.")
            else -> {
                SettingGroup {
                    list.forEach { site ->
                        item { WebsiteRow(site, onDisconnect = { viewModel.disconnectWebsite(site.id) }) }
                    }
                }
                SettingGroup {
                    item { SettingRow("Отключить все сайты", icon = Icons.Filled.Delete, onClick = { confirmAll = true }) }
                }
                SettingsFootnote("Вход через Telegram на этих сайтах можно отключить кнопкой справа.")
            }
        }
    }

    if (confirmAll) {
        ConfirmDialog(
            title = "Отключить все сайты?",
            text = "Вход через Telegram на этих сайтах будет отключён.",
            confirmLabel = "Отключить",
            onConfirm = {
                viewModel.disconnectAllWebsites()
                confirmAll = false
            },
            onDismiss = { confirmAll = false },
        )
    }
}

@Composable
private fun WebsiteRow(site: WebsiteItem, onDisconnect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(site.domain, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (site.subtitle.isNotEmpty()) {
                Text(
                    site.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onDisconnect,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) { Text("Отключить", maxLines = 1, style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        LoadingIndicator(contained = true)
    }
}