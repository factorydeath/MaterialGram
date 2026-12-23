package app.materialgram.feature.settings.privacy

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.tr
import app.materialgram.feature.account.data.PrivacyExceptions
import app.materialgram.feature.account.data.PrivacyKey
import app.materialgram.feature.chat.data.ChatItem
import app.materialgram.feature.chat.data.ContactItem
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingsFootnote

private enum class ExcScope { Users, Chats }

/** Редактор исключений приватности: «всегда разрешать» / «всегда запрещать» для выбранных пользователей и чатов. */
@Composable
fun PrivacyExceptionsDialog(
    key: PrivacyKey,
    initial: PrivacyExceptions,
    contacts: List<ContactItem>,
    chats: List<ChatItem>,
    onSave: (PrivacyExceptions) -> Unit,
    onDismiss: () -> Unit,
) {
    var allowUsers by remember(initial) { mutableStateOf(initial.allowUsers) }
    var restrictUsers by remember(initial) { mutableStateOf(initial.restrictUsers) }
    var allowChats by remember(initial) { mutableStateOf(initial.allowChats) }
    var restrictChats by remember(initial) { mutableStateOf(initial.restrictChats) }
    var scope by remember { mutableStateOf(ExcScope.Users) }
    var query by remember { mutableStateOf("") }

    val q = query.trim().lowercase()
    val userRows = remember(contacts, q) {
        contacts.filter { it.name.lowercase().contains(q) || it.statusText.lowercase().contains(q) }
            .sortedBy { it.name.lowercase() }
    }
    // Исключения для чатов Telegram применяются к участникам групп/каналов.
    val chatRows = remember(chats, q) {
        chats.filter { it.title.lowercase().contains(q) }
            .sortedBy { it.title.lowercase() }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(key.title) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ExcScope.entries.forEachIndexed { i, s ->
                        SegmentedButton(
                            selected = scope == s,
                            onClick = { scope = s },
                            shape = SegmentedButtonDefaults.itemShape(i, ExcScope.entries.size),
                        ) { Text(if (s == ExcScope.Users) tr("Пользователи") else tr("Чаты")) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(tr("Поиск")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                SettingsFootnote(tr("Нажмите один раз — всегда разрешать, дважды — всегда запрещать, трижды — убрать."))

                when (scope) {
                    ExcScope.Users -> {
                        SectionLabel(tr("Всегда разрешать"))
                        SelectedChips(allowUsers, userName(contacts), onRemove = { allowUsers -= it; restrictUsers -= it })
                        SectionLabel(tr("Всегда запрещать"))
                        SelectedChips(restrictUsers, userName(contacts), onRemove = { restrictUsers -= it; allowUsers -= it })
                        SectionLabel(tr("Все пользователи"))
                        userRows.forEach { c ->
                            TriRow(
                                name = c.name.ifEmpty { tr("—") },
                                icon = Icons.Filled.Person,
                                state = when {
                                    c.id in allowUsers -> ToggleableState.On
                                    c.id in restrictUsers -> ToggleableState.Indeterminate
                                    else -> ToggleableState.Off
                                },
                                allowLabel = tr("Разрешить"), restrictLabel = tr("Запретить"),
                            ) {
                                val (a, r) = cycle(c.id, allowUsers, restrictUsers)
                                allowUsers = a; restrictUsers = r
                            }
                        }
                    }
                    ExcScope.Chats -> {
                        SectionLabel(tr("Всегда разрешать участникам"))
                        SelectedChips(allowChats, chatName(chats), onRemove = { allowChats -= it; restrictChats -= it })
                        SectionLabel(tr("Всегда запрещать участникам"))
                        SelectedChips(restrictChats, chatName(chats), onRemove = { restrictChats -= it; allowChats -= it })
                        SectionLabel(tr("Группы и каналы"))
                        chatRows.forEach { c ->
                            TriRow(
                                name = c.title.ifEmpty { tr("—") },
                                icon = Icons.Filled.Groups,
                                state = when {
                                    c.id in allowChats -> ToggleableState.On
                                    c.id in restrictChats -> ToggleableState.Indeterminate
                                    else -> ToggleableState.Off
                                },
                                allowLabel = tr("Разрешить"), restrictLabel = tr("Запретить"),
                            ) {
                                val (a, r) = cycle(c.id, allowChats, restrictChats)
                                allowChats = a; restrictChats = r
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = tr("Сохранить"),
                onClick = {
                    onSave(
                        PrivacyExceptions(
                            allowUsers = allowUsers, restrictUsers = restrictUsers,
                            allowChats = allowChats, restrictChats = restrictChats,
                        ),
                    )
                },
            )
        },
        dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = onDismiss, primary = false) },
    )
}

/** Off → On (разрешить) → Indeterminate (запретить) → Off. */
private fun cycle(id: Long, allow: Set<Long>, restrict: Set<Long>): Pair<Set<Long>, Set<Long>> = when {
    id in allow -> (allow - id) to (restrict + id)
    id in restrict -> allow to (restrict - id)
    else -> (allow + id) to restrict
}

private fun userName(contacts: List<ContactItem>): (Long) -> String = { id -> contacts.firstOrNull { it.id == id }?.name.orEmpty().ifEmpty { "#$id" } }
private fun chatName(chats: List<ChatItem>): (Long) -> String = { id -> chats.firstOrNull { it.id == id }?.title.orEmpty().ifEmpty { "#$id" } }

@Composable
private fun SelectedChips(ids: Set<Long>, name: (Long) -> String, onRemove: (Long) -> Unit) {
    if (ids.isEmpty()) return
    Column {
        ids.sorted().forEach { id ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name(id), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { onRemove(id) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, tr("Убрать"), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TriRow(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, state: ToggleableState, allowLabel: String, restrictLabel: String, onCycle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TriStateCheckbox(state = state, onClick = onCycle)
        Spacer(Modifier.width(4.dp))
        Icon(icon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (state) {
                    ToggleableState.On -> allowLabel
                    ToggleableState.Indeterminate -> restrictLabel
                    ToggleableState.Off -> tr("По общему правилу")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
