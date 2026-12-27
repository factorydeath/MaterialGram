package app.materialgram.feature.settings.general

import app.materialgram.core.i18n.tr
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.materialgram.core.settings.NotificationPrefs
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.telegram.okOrNull
import dev.g000sha256.tdl.dto.ScopeNotificationSettings
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.NotificationSettingsScope
import dev.g000sha256.tdl.dto.NotificationSettingsScopeChannelChats
import dev.g000sha256.tdl.dto.NotificationSettingsScopeGroupChats
import dev.g000sha256.tdl.dto.NotificationSettingsScopePrivateChats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.feature.settings.component.ChoiceDialog
import app.materialgram.feature.settings.component.ConfirmDialog
import androidx.compose.material.icons.filled.NotificationsOff
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.component.SwitchRow
import app.materialgram.core.ui.error.UiErrorReporter

private val CallVibrationOptions = listOf("По умолчанию", "Выключено", "Короткий", "Длинный")
private val RingtoneOptions = listOf("По умолчанию", "Без звука")
private val RepeatOptions = listOf(0, 5, 10, 30, 60, 120, 240)

private fun repeatLabel(minutes: Int): String = when {
    minutes == 0 -> "Никогда"
    minutes < 60 -> tr("{0} мин", minutes)
    minutes == 60 -> "1 час"
    else -> tr("{0} ч", minutes / 60)
}

private fun enabledLabel(enabled: Boolean) = if (enabled) "Включены" else "Отключены"

private enum class NotificationDialog { CallVibration, Ringtone, Repeat, Reset }

private enum class NotificationScope {
    PrivateChats, Groups, Channels;

    fun scope(): NotificationSettingsScope = when (this) {
        PrivateChats -> NotificationSettingsScopePrivateChats()
        Groups -> NotificationSettingsScopeGroupChats()
        Channels -> NotificationSettingsScopeChannelChats()
    }

    fun write(prefs: NotificationPrefs, enabled: Boolean): NotificationPrefs = when (this) {
        PrivateChats -> prefs.copy(privateChats = enabled)
        Groups -> prefs.copy(groups = enabled)
        Channels -> prefs.copy(channels = enabled)
    }
}

@Composable
fun NotificationsScreen(
    settings: SettingsRepository,
    client: TdlClient,
    contentPadding: PaddingValues,
    onNavigate: (app.materialgram.feature.settings.SettingsPage) -> Unit = {},
) {
    val n by settings.notifications.collectAsState()
    var dialog by remember { mutableStateOf<NotificationDialog?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Переключатели личных чатов, групп и каналов хранятся в Telegram: на других устройствах они те же.
    suspend fun refreshScopes() {
        for (target in NotificationScope.entries) {
            val remote = client.getScopeNotificationSettings(target.scope()).okOrNull() ?: continue
            settings.updateNotifications { target.write(it, remote.muteFor == 0) }
        }
    }
    LaunchedEffect(Unit) { refreshScopes() }
    fun syncScope(target: NotificationScope, enabled: Boolean) {
        settings.updateNotifications { target.write(it, enabled) }
        scope.launch {
            val failure = runCatching {
                val current = client.getScopeNotificationSettings(target.scope()).getOrThrow()
                client.setScopeNotificationSettings(
                    target.scope(),
                    ScopeNotificationSettings(
                        muteFor = if (enabled) 0 else Int.MAX_VALUE,
                        soundId = current.soundId,
                        showPreview = current.showPreview,
                        useDefaultMuteStories = current.useDefaultMuteStories,
                        muteStories = current.muteStories,
                        storySoundId = current.storySoundId,
                        showStoryPoster = current.showStoryPoster,
                        disablePinnedMessageNotifications = current.disablePinnedMessageNotifications,
                        disableMentionNotifications = current.disableMentionNotifications,
                    ),
                ).getOrThrow()
            }.exceptionOrNull() ?: return@launch
            if (failure is CancellationException) throw failure
            settings.updateNotifications { target.write(it, !enabled) }
            UiErrorReporter.report(failure, tr("Не удалось сохранить настройку"))
        }
    }

    SettingsPageColumn(contentPadding) {
        SectionLabel("Уведомления из чатов")
        SettingGroup {
            item { SwitchRow("Личные чаты", n.privateChats, { v -> syncScope(NotificationScope.PrivateChats, v) }, subtitle = enabledLabel(n.privateChats), icon = Icons.Filled.Person) }
            item { SwitchRow("Группы", n.groups, { v -> syncScope(NotificationScope.Groups, v) }, subtitle = enabledLabel(n.groups), icon = Icons.Filled.Group) }
            item { SwitchRow("Каналы", n.channels, { v -> syncScope(NotificationScope.Channels, v) }, subtitle = enabledLabel(n.channels), icon = Icons.Filled.Campaign) }
            item { SwitchRow("Истории", n.stories, { v -> settings.updateNotifications { it.copy(stories = v) } }, subtitle = enabledLabel(n.stories), icon = Icons.Filled.AutoStories) }
            item { SwitchRow("Реакции", n.reactions, { v -> settings.updateNotifications { it.copy(reactions = v) } }, subtitle = enabledLabel(n.reactions), icon = Icons.Filled.Favorite) }
        }

        SectionLabel("Исключения")
        SettingGroup {
            item {
                app.materialgram.feature.settings.component.SettingRow(
                    "Исключения уведомлений",
                    subtitle = "Чаты с особыми настройками: личные, группы, каналы",
                    icon = Icons.Filled.NotificationsOff,
                    onClick = { onNavigate(app.materialgram.feature.settings.SettingsPage.NotificationExceptions) },
                )
            }
        }

        SectionLabel("Звонки")
        SettingGroup {
            item { SettingRow("Вибросигнал", value = CallVibrationOptions.getOrElse(n.callVibration) { CallVibrationOptions[0] }, onClick = { dialog = NotificationDialog.CallVibration }) }
            item { SettingRow("Рингтон", value = RingtoneOptions.getOrElse(n.ringtone) { RingtoneOptions[0] }, onClick = { dialog = NotificationDialog.Ringtone }) }
        }

        SectionLabel("Счётчик сообщений")
        SettingGroup {
            item { SwitchRow("Показывать счётчик", n.showCounter, { v -> settings.updateNotifications { it.copy(showCounter = v) } }) }
            item { SwitchRow("Чаты без уведомлений", n.countMuted, { v -> settings.updateNotifications { it.copy(countMuted = v) } }) }
            item { SwitchRow("Число сообщений", n.countMessages, { v -> settings.updateNotifications { it.copy(countMessages = v) } }) }
        }

        SectionLabel("В приложении")
        SettingGroup {
            item { SwitchRow("Звук", n.sound, { v -> settings.updateNotifications { it.copy(sound = v) } }) }
            item { SwitchRow("Вибросигнал", n.vibration, { v -> settings.updateNotifications { it.copy(vibration = v) } }) }
            item { SwitchRow("Показывать текст", n.preview, { v -> settings.updateNotifications { it.copy(preview = v) } }) }
            item { SwitchRow("Звук в чате", n.chatSound, { v -> settings.updateNotifications { it.copy(chatSound = v) } }) }
            item { SwitchRow("Всплывающие окна", n.popups, { v -> settings.updateNotifications { it.copy(popups = v) } }, subtitle = "Показывать всплывающие окна, когда приложение открыто.") }
        }

        SectionLabel("События")
        SettingGroup {
            item { SwitchRow("Контакт присоединился к Telegram", n.contactJoined, { v -> settings.updateNotifications { it.copy(contactJoined = v) } }) }
            item { SwitchRow("Закреплённые сообщения", n.pinnedMessages, { v -> settings.updateNotifications { it.copy(pinnedMessages = v) } }) }
        }

        SectionLabel("Другое")
        SettingGroup {
            item { SwitchRow("Перезапуск при закрытии", n.restartOnClose, { v -> settings.updateNotifications { it.copy(restartOnClose = v) } }, subtitle = "Перезапускать приложение, если оно закрыто. Обеспечивает надёжность уведомлений.") }
            item { SwitchRow("Фоновое соединение", n.backgroundConnection, { v -> settings.updateNotifications { it.copy(backgroundConnection = v) } }, subtitle = "Поддерживать минимальное фоновое соединение с Telegram, чтобы получать уведомления. Обеспечивает надёжность уведомлений.") }
            item { SettingRow("Повтор уведомлений", value = repeatLabel(n.repeatMinutes), onClick = { dialog = NotificationDialog.Repeat }) }
        }

        SectionLabel("Сброс")
        SettingGroup {
            item { SettingRow("Сбросить настройки уведомлений", subtitle = "Сбросить все особые настройки уведомлений для отдельных контактов, групп и каналов.", onClick = { dialog = NotificationDialog.Reset }) }
        }
    }

    when (dialog) {
        NotificationDialog.CallVibration -> ChoiceDialog(
            title = "Вибросигнал",
            options = CallVibrationOptions.indices.toList(),
            selected = n.callVibration,
            label = { CallVibrationOptions[it] },
            onSelect = { v -> settings.updateNotifications { it.copy(callVibration = v) }; dialog = null },
            onDismiss = { dialog = null },
        )
        NotificationDialog.Ringtone -> ChoiceDialog(
            title = "Рингтон",
            options = RingtoneOptions.indices.toList(),
            selected = n.ringtone,
            label = { RingtoneOptions[it] },
            onSelect = { v -> settings.updateNotifications { it.copy(ringtone = v) }; dialog = null },
            onDismiss = { dialog = null },
        )
        NotificationDialog.Repeat -> ChoiceDialog(
            title = "Повтор уведомлений",
            options = RepeatOptions,
            selected = n.repeatMinutes,
            label = ::repeatLabel,
            onSelect = { v -> settings.updateNotifications { it.copy(repeatMinutes = v) }; dialog = null },
            onDismiss = { dialog = null },
        )
        NotificationDialog.Reset -> ConfirmDialog(
            title = "Сбросить настройки?",
            text = "Все настройки уведомлений в Telegram и приложении вернутся к значениям по умолчанию, включая особые настройки для отдельных чатов.",
            confirmLabel = "Сбросить",
            onConfirm = {
                dialog = null
                scope.launch {
                    val failure = runCatching { client.resetAllNotificationSettings().getOrThrow() }.exceptionOrNull()
                    if (failure is CancellationException) throw failure
                    if (failure != null) {
                        Toast.makeText(
                            context,
                            failure.message ?: tr("Не удалось сбросить настройки"),
                            Toast.LENGTH_SHORT,
                        ).show()
                        return@launch
                    }
                    settings.resetNotifications()
                    refreshScopes()
                    Toast.makeText(context, tr("Настройки уведомлений сброшены"), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}
