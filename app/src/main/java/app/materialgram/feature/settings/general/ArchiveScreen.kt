package app.materialgram.feature.settings.general

import app.materialgram.core.i18n.tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.Avatar
import app.materialgram.feature.chat.data.ChatRepository
import dev.g000sha256.tdl.dto.ArchiveChatListSettings
import app.materialgram.feature.settings.component.CheckSwitch
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import kotlinx.coroutines.launch

/** Архив чатов теперь живёт в настройках, а не в списке чатов. */
@Composable
fun ArchiveScreen(
    chats: ChatRepository,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
) {
    val archived by chats.archivedChats.collectAsState()
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf<ArchiveChatListSettings?>(null) }

    // Подгружаем весь архив порциями, пока TDLib не скажет, что чатов больше нет.
    LaunchedEffect(Unit) {
        repeat(20) {
            val more = runCatching { chats.loadChats(archive = true) }.getOrDefault(false)
            if (!more) return@LaunchedEffect
        }
    }
    LaunchedEffect(Unit) {
        settings = runCatching { chats.archiveSettings() }.getOrNull()
    }

    fun update(transform: (ArchiveChatListSettings) -> ArchiveChatListSettings) {
        val current = settings ?: return
        val next = transform(current)
        settings = next
        scope.launch {
            runCatching { chats.setArchiveSettings(next) }
                .onFailure { settings = current }
        }
    }

    SettingsPageColumn(contentPadding) {
        settings?.let { s ->
            SectionLabel(tr("Настройки архива"))
            SettingGroup {
                item {
                    SettingRow(
                        title = "Оставлять архивными чаты с уведомлениями",
                        subtitle = "Чаты с включёнными уведомлениями не будут возвращаться из архива при новых сообщениях.",
                        trailing = {
                            CheckSwitch(s.keepUnmutedChatsArchived) { v ->
                                update {
                                    ArchiveChatListSettings(
                                        archiveAndMuteNewChatsFromUnknownUsers = it.archiveAndMuteNewChatsFromUnknownUsers,
                                        keepUnmutedChatsArchived = v,
                                        keepChatsFromFoldersArchived = it.keepChatsFromFoldersArchived,
                                    )
                                }
                            }
                        },
                    )
                }
                item {
                    SettingRow(
                        title = "Оставлять архивными чаты из папок",
                        subtitle = "Чаты, добавленные в папки, остаются в архиве при новых сообщениях.",
                        trailing = {
                            CheckSwitch(s.keepChatsFromFoldersArchived) { v ->
                                update {
                                    ArchiveChatListSettings(
                                        archiveAndMuteNewChatsFromUnknownUsers = it.archiveAndMuteNewChatsFromUnknownUsers,
                                        keepUnmutedChatsArchived = it.keepUnmutedChatsArchived,
                                        keepChatsFromFoldersArchived = v,
                                    )
                                }
                            }
                        },
                    )
                }
                item {
                    SettingRow(
                        title = "Архивировать неизвестные чаты",
                        subtitle = "Новые чаты от неизвестных пользователей сразу попадают в архив без уведомлений.",
                        trailing = {
                            CheckSwitch(s.archiveAndMuteNewChatsFromUnknownUsers) { v ->
                                update {
                                    ArchiveChatListSettings(
                                        archiveAndMuteNewChatsFromUnknownUsers = v,
                                        keepUnmutedChatsArchived = it.keepUnmutedChatsArchived,
                                        keepChatsFromFoldersArchived = it.keepChatsFromFoldersArchived,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
        if (archived.isEmpty()) {
            SettingsFootnote("Архив пуст. Чат можно отправить в архив долгим нажатием в списке чатов.")
        } else {
            SectionLabel(tr("Архивные чаты ({0})", archived.size))
            SettingGroup {
                archived.forEach { chat ->
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(chat.id) }
                                .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(title = chat.title, path = chat.avatarPath)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(chat.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    chat.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (chat.unreadCount > 0) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.outline) {
                                    Text(
                                        chat.unreadCount.toString(),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.surface,
                                    )
                                }
                            }
                            IconButton(onClick = { scope.launch { runCatching { chats.setChatArchived(chat.id, false) } } }) {
                                Icon(Icons.Filled.Unarchive, contentDescription = tr("Вернуть из архива"))
                            }
                        }
                    }
                }
            }
            SettingsFootnote("Нажмите на чат, чтобы открыть его, или на значок справа, чтобы вернуть в список чатов.")
        }
    }
}
