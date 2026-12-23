package app.materialgram.feature.settings.general

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.feature.chat.data.FolderConfig
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import kotlinx.coroutines.launch

@Composable
fun FoldersScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val folders by viewModel.folders.collectAsState()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<FolderConfig?>(null) }

    SettingsPageColumn(contentPadding) {
        SectionLabel("Ваши папки")
        SettingGroup {
            folders.forEach { folder ->
                item {
                    SettingRow(
                        folder.title,
                        icon = Icons.Filled.Folder,
                        onClick = {
                            scope.launch {
                                editing = runCatching { viewModel.loadFolder(folder.id) }
                                    .getOrDefault(FolderConfig(id = folder.id, title = folder.title))
                            }
                        },
                        trailing = {
                            IconButton(onClick = { viewModel.deleteFolder(folder.id) {} }) {
                                Icon(Icons.Filled.Delete, contentDescription = tr("Удалить"), tint = MaterialTheme.colorScheme.error)
                            }
                        },
                    )
                }
            }
            item {
                SettingRow(
                    "Создать папку",
                    icon = Icons.Filled.Add,
                    onClick = { editing = FolderConfig() },
                )
            }
        }
        SettingsFootnote("Папки отображаются вкладками над списком чатов. Нажмите на папку, чтобы изменить её фильтры.")
    }

    editing?.let { initial ->
        var cfg by remember(initial) { mutableStateOf(initial) }
        AppDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (cfg.id > 0) tr("Изменить папку") else tr("Новая папка")) },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = cfg.title,
                        onValueChange = { cfg = cfg.copy(title = it.take(12)) },
                        label = { Text("Название (до 12 символов)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FolderCheckRow("Контакты", cfg.includeContacts) { cfg = cfg.copy(includeContacts = it) }
                    FolderCheckRow("Не контакты", cfg.includeNonContacts) { cfg = cfg.copy(includeNonContacts = it) }
                    FolderCheckRow("Группы", cfg.includeGroups) { cfg = cfg.copy(includeGroups = it) }
                    FolderCheckRow("Каналы", cfg.includeChannels) { cfg = cfg.copy(includeChannels = it) }
                    FolderCheckRow("Боты", cfg.includeBots) { cfg = cfg.copy(includeBots = it) }
                    FolderCheckRow("Исключить без звука", cfg.excludeMuted) { cfg = cfg.copy(excludeMuted = it) }
                    FolderCheckRow("Исключить прочитанные", cfg.excludeRead) { cfg = cfg.copy(excludeRead = it) }
                    FolderCheckRow("Исключить архив", cfg.excludeArchived) { cfg = cfg.copy(excludeArchived = it) }
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = "Сохранить",
                    enabled = cfg.title.isNotBlank(),
                    onClick = { viewModel.saveFolder(cfg) { editing = null } },
                )
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { editing = null }, primary = false) },
        )
    }
}

@Composable
private fun FolderCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveCheckbox(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.padding(horizontal = 2.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}