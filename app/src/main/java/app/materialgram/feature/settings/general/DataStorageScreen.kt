package app.materialgram.feature.settings.general

import app.materialgram.core.i18n.tr
import android.net.TrafficStats
import android.os.Process
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.feature.chat.data.AutosaveScope
import app.materialgram.feature.chat.data.ScopeAutosaveUi
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.materialgram.core.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import app.materialgram.feature.auth.ui.ProxyManagerDialog
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.component.ChoiceDialog
import app.materialgram.feature.settings.component.ConfirmDialog
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.component.SwitchRow

private val CallsSavingOptions = listOf("Никогда", "Только в роуминге", "Всегда")

private enum class DataDialog { ClearCache, ResetAutoDownload, CallsSaving, Proxy, Drafts, StorageWarn, StorageCap, AutosavePrivate, AutosaveGroup, AutosaveChannel, AutosaveExceptions }

/** Человекочитаемый размер для лимита видео автосейва. */
private fun autosaveSizeLabel(bytes: Long): String = when {
    bytes <= 0L -> tr("без лимита")
    bytes % GB == 0L -> tr("{0} ГБ", bytes / GB)
    else -> tr("{0} МБ", bytes / (1024L * 1024L))
}

private fun autosaveSummary(s: ScopeAutosaveUi?): String {
    if (s == null) return "…"
    val parts = mutableListOf<String>()
    parts += if (s.photos) tr("Фото") else tr("Без фото")
    parts += if (s.videos) tr("Видео до {0}", autosaveSizeLabel(s.maxVideoFileSize)) else tr("Без видео")
    return parts.joinToString(" · ")
}

/** Диалог серверных настроек автосохранения для одной области (личные/группы/каналы). */
@Composable
private fun AutosaveScopeDialog(
    title: String,
    initial: ScopeAutosaveUi?,
    onDismiss: () -> Unit,
    onSave: (photos: Boolean, videos: Boolean, maxVideoFileSize: Long) -> Unit,
) {
    var photos by remember(initial) { mutableStateOf(initial?.photos ?: true) }
    var videos by remember(initial) { mutableStateOf(initial?.videos ?: true) }
    var maxSize by remember(initial) { mutableLongStateOf(initial?.maxVideoFileSize ?: 0L) }
    val presets = listOf(0L, 100L shl 20, 500L shl 20, 1L shl 30, 2L shl 30)
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SwitchRow(tr("Сохранять фото"), photos, { photos = it })
                SwitchRow(tr("Сохранять видео"), videos, { videos = it })
                Text(tr("Макс. размер видео"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = maxSize == preset,
                            onClick = { maxSize = preset },
                            label = { Text(autosaveSizeLabel(preset)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = tr("Сохранить"),
                onClick = { onSave(photos, videos, maxSize) },
                enabled = initial != null,
            )
        },
        dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = onDismiss, primary = false) },
    )
}

private const val GB = 1L shl 30

/** Варианты порога предупреждения, байт (0 — не предупреждать). */
private val WarnOptions = listOf(0L, 1 * GB, 2 * GB, 3 * GB, 5 * GB, 10 * GB, 20 * GB)

/** Варианты лимита автозагрузки, байт (0 — без лимита). */
private val CapOptions = listOf(0L, 2 * GB, 5 * GB, 10 * GB, 20 * GB, 50 * GB)

private fun gbLabel(bytes: Long, zero: String) = if (bytes <= 0L) zero else tr("{0} ГБ", bytes / GB)

private fun yesNo(value: Boolean) = if (value) "Да" else "Нет"

private fun appTrafficBytes(): Long {
    val rx = TrafficStats.getUidRxBytes(Process.myUid())
    val tx = TrafficStats.getUidTxBytes(Process.myUid())
    val unsupported = TrafficStats.UNSUPPORTED.toLong()
    return (if (rx == unsupported) 0L else rx) + (if (tx == unsupported) 0L else tx)
}

@Composable
private fun DangerRow(title: String, onClick: () -> Unit) {
    Text(
        title,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
fun DataStorageScreen(
    viewModel: SettingsDetailsViewModel,
    settings: SettingsRepository,
    proxyError: StateFlow<String?>,
    onClearProxyError: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val prefs by settings.dataPrefs.collectAsState()
    val proxies by settings.proxies.collectAsState()
    val activeProxyId by settings.activeProxyId.collectAsState()
    val proxyErrorText by proxyError.collectAsState()
    var traffic by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        viewModel.loadStorage()
        viewModel.loadAutosave()
        traffic = appTrafficBytes()
    }
    var dialog by remember { mutableStateOf<DataDialog?>(null) }
    val storage = state.storage
    fun size(bytes: Long) = Formatter.formatFileSize(context, bytes)

    SettingsPageColumn(contentPadding) {
        SectionLabel("Использование сети и кэша")
        SettingGroup {
            item { SettingRow("Использование памяти", icon = Icons.Filled.Storage, value = storage?.let { size(it.filesBytes + it.databaseBytes) } ?: "…") }
            item { SettingRow("Использование трафика", icon = Icons.Filled.BarChart, value = size(traffic)) }
            item { SettingRow("Очистить кэш", subtitle = "Файлы можно скачать заново", icon = Icons.Filled.Delete, onClick = { viewModel.loadCacheSizes(); dialog = DataDialog.ClearCache }) }
        }

        SectionLabel("Лимиты памяти")
        SettingGroup {
            item {
                SettingRow(
                    "Предупреждать при занятой памяти",
                    subtitle = "Покажем уведомление с кнопкой очистки кэша",
                    value = gbLabel(prefs.storageWarnBytes, "Выкл."),
                    onClick = { dialog = DataDialog.StorageWarn },
                )
            }
            item {
                SettingRow(
                    "Лимит автозагрузки",
                    subtitle = "Выше этого объёма ничего не скачивается само",
                    value = gbLabel(prefs.autoDownloadCapBytes, "Без лимита"),
                    onClick = { dialog = DataDialog.StorageCap },
                )
            }
        }
        SettingsFootnote("Считается вся память приложения: скачанные файлы и база. Фото, видео и файлы выше лимита по-прежнему можно скачать вручную — нажатием на сообщение. Превью, стикеры и аватарки загружаются всегда, они маленькие.")

        SectionLabel("Автозагрузка медиа")
        SettingGroup {
            item { SwitchRow("Через мобильную сеть", prefs.autoMobile, { v -> settings.updateDataPrefs { it.copy(autoMobile = v) } }, subtitle = "Фото, Видео (10 MB), Файлы (1 MB)") }
            item { SwitchRow("Через сети Wi-Fi", prefs.autoWifi, { v -> settings.updateDataPrefs { it.copy(autoWifi = v) } }, subtitle = "Фото, Видео (15 MB), Файлы (3 MB)") }
            item { SwitchRow("В роуминге", prefs.autoRoaming, { v -> settings.updateDataPrefs { it.copy(autoRoaming = v) } }, subtitle = "Фото") }
            item { DangerRow("Сбросить настройки") { dialog = DataDialog.ResetAutoDownload } }
        }

        SectionLabel("Сохранять в галерее")
        SettingGroup {
            item { SwitchRow("Личные чаты", prefs.saveToGalleryPrivate, { v -> settings.updateDataPrefs { it.copy(saveToGalleryPrivate = v) } }, subtitle = yesNo(prefs.saveToGalleryPrivate)) }
            item { SwitchRow("Группы", prefs.saveToGalleryGroups, { v -> settings.updateDataPrefs { it.copy(saveToGalleryGroups = v) } }, subtitle = yesNo(prefs.saveToGalleryGroups)) }
            item { SwitchRow("Каналы", prefs.saveToGalleryChannels, { v -> settings.updateDataPrefs { it.copy(saveToGalleryChannels = v) } }, subtitle = yesNo(prefs.saveToGalleryChannels)) }
        }

        SectionLabel("Автосохранение (Telegram)")
        SettingGroup {
            item {
                SettingRow(
                    "Личные чаты",
                    value = autosaveSummary(state.autosave?.privateChats),
                    onClick = { dialog = DataDialog.AutosavePrivate },
                )
            }
            item {
                SettingRow(
                    "Группы",
                    value = autosaveSummary(state.autosave?.groupChats),
                    onClick = { dialog = DataDialog.AutosaveGroup },
                )
            }
            item {
                SettingRow(
                    "Каналы",
                    value = autosaveSummary(state.autosave?.channelChats),
                    onClick = { dialog = DataDialog.AutosaveChannel },
                )
            }
            val exceptionsCount = state.autosave?.exceptionChatIds?.size ?: 0
            item {
                SettingRow(
                    "Исключения по чатам",
                    value = if (state.autosave == null) "…" else if (exceptionsCount == 0) tr("Нет") else tr("{0} чат(ов)", exceptionsCount),
                    onClick = if (exceptionsCount > 0) ({ dialog = DataDialog.AutosaveExceptions }) else null,
                )
            }
        }
        SettingsFootnote("Серверные настройки Telegram: медиа из этих чатов сохраняются в галерею автоматически. Для отдельного чата настройка меняется в его профиле.")

        SectionLabel("Стриминг")
        SettingGroup {
            item { SwitchRow("Стриминг аудиофайлов и видео", prefs.streamMedia, { v -> settings.updateDataPrefs { it.copy(streamMedia = v) } }) }
            item { SwitchRow("Stream MKV Videos β", prefs.streamMkv, { v -> settings.updateDataPrefs { it.copy(streamMkv = v) } }) }
            item { SwitchRow("Stream ALL Videos β", prefs.streamAll, { v -> settings.updateDataPrefs { it.copy(streamAll = v) } }) }
        }
        SettingsFootnote("Когда это возможно, приложение будет воспроизводить видеозаписи и музыку, не дожидаясь завершения загрузки.")

        SectionLabel("Звонки")
        SettingGroup {
            item {
                SettingRow(
                    "Экономия трафика",
                    value = CallsSavingOptions.getOrElse(prefs.callsDataSaving) { CallsSavingOptions[1] },
                    onClick = { dialog = DataDialog.CallsSaving },
                )
            }
        }

        SectionLabel("Прокси")
        SettingGroup {
            item {
                SettingRow(
                    "Прокси-серверы",
                    value = proxies.firstOrNull { it.id == activeProxyId }?.title
                        ?: if (proxies.isEmpty()) null else tr("Выключен · сохранено: {0}", proxies.size),
                    onClick = { dialog = DataDialog.Proxy },
                )
            }
        }

        SectionLabel("Черновики")
        SettingGroup {
            item { SettingRow("Удалить черновики", onClick = { dialog = DataDialog.Drafts }) }
        }
        if (proxyErrorText != null) {
            Text(
                proxyErrorText.orEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    when (dialog) {
        DataDialog.ClearCache -> ClearCacheDialog(
            sizes = state.cacheSizes,
            formatSize = { size(it) },
            onConfirm = { categories ->
                viewModel.clearCache(categories)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.StorageWarn -> ChoiceDialog(
            title = "Предупреждать при",
            options = WarnOptions,
            selected = prefs.storageWarnBytes,
            label = { gbLabel(it, "Не предупреждать") },
            onSelect = { v ->
                settings.updateDataPrefs { it.copy(storageWarnBytes = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.StorageCap -> ChoiceDialog(
            title = "Лимит автозагрузки",
            options = CapOptions,
            selected = prefs.autoDownloadCapBytes,
            label = { gbLabel(it, "Без лимита") },
            onSelect = { v ->
                settings.updateDataPrefs { it.copy(autoDownloadCapBytes = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.AutosavePrivate -> AutosaveScopeDialog(
            title = tr("Автосохранение: личные чаты"),
            initial = state.autosave?.privateChats,
            onDismiss = { dialog = null },
            onSave = { photos, videos, maxSize ->
                viewModel.setAutosave(AutosaveScope.Private, photos, videos, maxSize)
                dialog = null
            },
        )
        DataDialog.AutosaveGroup -> AutosaveScopeDialog(
            title = tr("Автосохранение: группы"),
            initial = state.autosave?.groupChats,
            onDismiss = { dialog = null },
            onSave = { photos, videos, maxSize ->
                viewModel.setAutosave(AutosaveScope.Group, photos, videos, maxSize)
                dialog = null
            },
        )
        DataDialog.AutosaveChannel -> AutosaveScopeDialog(
            title = tr("Автосохранение: каналы"),
            initial = state.autosave?.channelChats,
            onDismiss = { dialog = null },
            onSave = { photos, videos, maxSize ->
                viewModel.setAutosave(AutosaveScope.Channel, photos, videos, maxSize)
                dialog = null
            },
        )
        DataDialog.AutosaveExceptions -> ConfirmDialog(
            title = tr("Исключения автосохранения"),
            text = tr("Для отдельных чатов действуют собственные настройки. Очистить все исключения?"),
            confirmLabel = tr("Очистить"),
            onConfirm = {
                viewModel.clearAutosaveExceptions()
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.ResetAutoDownload -> ConfirmDialog(
            title = "Сбросить настройки?",
            text = "Параметры автозагрузки медиа вернутся к значениям по умолчанию.",
            confirmLabel = "Сбросить",
            onConfirm = {
                settings.updateDataPrefs { it.copy(autoMobile = true, autoWifi = true, autoRoaming = true, storageWarnBytes = 5L shl 30, autoDownloadCapBytes = 10L shl 30) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.CallsSaving -> ChoiceDialog(
            title = "Экономия трафика",
            options = CallsSavingOptions.indices.toList(),
            selected = prefs.callsDataSaving,
            label = { CallsSavingOptions[it] },
            onSelect = { v ->
                settings.updateDataPrefs { it.copy(callsDataSaving = v) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        DataDialog.Proxy -> ProxyManagerDialog(
            proxies = proxies,
            activeId = activeProxyId,
            onSelect = settings::selectProxy,
            onSave = settings::saveProxy,
            onDelete = settings::deleteProxy,
            error = proxyErrorText,
            onDismiss = {
                dialog = null
                onClearProxyError()
            },
        )
        DataDialog.Drafts -> ConfirmDialog(
            title = "Удалить черновики?",
            text = "Все несохранённые черновики сообщений во всех чатах будут удалены.",
            confirmLabel = "Удалить",
            onConfirm = {
                viewModel.clearAllDrafts { dialog = null }
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}