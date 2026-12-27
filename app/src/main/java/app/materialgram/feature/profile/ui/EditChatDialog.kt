@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.materialgram.feature.profile.ui

import app.materialgram.core.ui.component.dialogFadeIn
import app.materialgram.core.ui.component.DialogActionButton
import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.materialgram.core.ui.component.Avatar
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TextButton
import app.materialgram.feature.chat.data.ChatReactionsConfig
import app.materialgram.feature.chat.data.DefaultReactionEmojis
import app.materialgram.feature.chat.data.GroupPerms
import app.materialgram.feature.chat.data.ProfileDetails
import app.materialgram.feature.chat.data.ProfileKind
import app.materialgram.feature.chat.data.UsernameCheck
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.materialgram.core.ui.error.UiErrorReporter

private val EditUsernameRegex = Regex("^[A-Za-z][A-Za-z0-9_]{4,31}$")
private const val EditUsernameHint = "От 5 до 32 символов: латиница, цифры и «_», первая — буква"

@Composable
private fun editFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
)

/** Редактирование группы или канала: название, описание, фото и (для создателя) публичный адрес. */
@Composable
fun EditChatDialog(
    details: ProfileDetails,
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val channel = details.kind == ProfileKind.CHANNEL
    val self = details.isSelf
    val descriptionLimit = if (self) 55 else 255
    val scheme = MaterialTheme.colorScheme

    var title by remember { mutableStateOf(details.title) }
    var description by remember { mutableStateOf(details.description) }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var removePhoto by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val originalUsername = details.username.orEmpty()
    var isPublic by remember { mutableStateOf(originalUsername.isNotEmpty()) }
    var username by remember { mutableStateOf(originalUsername) }
    var usernameCheck by remember { mutableStateOf<UsernameCheck?>(null) }

    var perms by remember { mutableStateOf<GroupPerms?>(null) }
    var origPerms by remember { mutableStateOf<GroupPerms?>(null) }
    var link by remember { mutableStateOf(details.link) }
    var confirmDelete by remember { mutableStateOf(false) }
    var reactions by remember { mutableStateOf<ChatReactionsConfig?>(null) }
    var origReactions by remember { mutableStateOf<ChatReactionsConfig?>(null) }
    var showReactions by remember { mutableStateOf(false) }
    var reactionEmojis by remember { mutableStateOf(DefaultReactionEmojis) }
    val isGroup = details.kind == ProfileKind.GROUP
    val isSupergroupOrChannel = details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL
    LaunchedEffect(Unit) {
        if (isGroup) viewModel.loadPerms()?.let { perms = it; origPerms = it }
        if (isSupergroupOrChannel && details.canEdit) {
            viewModel.loadChatReactions()?.let { reactions = it; origReactions = it }
        }
    }
    LaunchedEffect(showReactions) {
        if (showReactions) {
            reactionEmojis = runCatching { viewModel.availableChatReactionEmojis() }.getOrDefault(DefaultReactionEmojis)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val file = File(context.cacheDir, "chat_photo_${System.currentTimeMillis()}.jpg")
            val ok = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { input.copyTo(it) }
                } != null
            }.getOrDefault(false)
            if (ok) {
                photoPath?.let { File(it).delete() }
                photoPath = file.absolutePath
                removePhoto = false
            } else {
                Toast.makeText(context, tr("Не удалось прочитать изображение"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val effectiveUsername = if (isPublic) username else ""
    val usernameChanged = details.canSetUsername && effectiveUsername != originalUsername
    val usernameValid = EditUsernameRegex.matches(username)
    LaunchedEffect(username, isPublic) {
        usernameCheck = null
        if (details.canSetUsername && isPublic && username != originalUsername && usernameValid) {
            delay(500)
            usernameCheck = viewModel.checkUsername(username)
        }
    }

    val usernameOk = !details.canSetUsername || !isPublic || username == originalUsername ||
            usernameCheck == UsernameCheck.Ok
    val permsChanged = perms != origPerms
    val reactionsChanged = reactions != null && reactions != origReactions
    val changed = permsChanged || reactionsChanged || title.trim() != details.title ||
            description.trim() != details.description || photoPath != null || removePhoto || usernameChanged
    val canSave = title.isNotBlank() && !busy && changed && usernameOk &&
            !(details.canSetUsername && isPublic && !usernameValid)

    val close = {
        photoPath?.let { File(it).delete() }
        onDismiss()
    }

    if (confirmDelete) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (channel) "Удалить канал?" else "Удалить группу?") },
            text = { Text("Чат и вся переписка будут удалены для всех участников. Это нельзя отменить.") },
            confirmButton = {
                DialogActionButton(text = "Удалить", destructive = true, onClick = {
                    confirmDelete = false
                    viewModel.deleteChat()
                    onDismiss()
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmDelete = false }, primary = false) },
        )
    }

    if (showReactions) {
        reactions?.let { current ->
            ChatReactionsDialog(
                initial = current,
                emojis = reactionEmojis,
                onSave = {
                    reactions = it
                    showReactions = false
                },
                onDismiss = { showReactions = false },
            )
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Surface(Modifier.fillMaxSize().dialogFadeIn(), color = scheme.background) {
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = top, start = 4.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { if (!busy) close() }) {
                        Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"))
                    }
                    Text(
                        if (self) "Изменить профиль" else if (channel) "Изменить канал" else "Изменить группу",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(120.dp)) {
                            Box(
                                Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primaryContainer)
                                    .clickable {
                                        picker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    photoPath != null -> Avatar(title = title, path = photoPath, size = 120.dp, shape = CircleShape)
                                    !removePhoto && details.avatarFileId != null -> FileAvatar(
                                        title = title,
                                        fileId = details.avatarFileId,
                                        fileState = viewModel::fileState,
                                        size = 120.dp,
                                        shape = CircleShape,
                                    )
                                    else -> Icon(
                                        Icons.Filled.CameraAlt,
                                        contentDescription = tr("Выбрать фото"),
                                        modifier = Modifier.size(40.dp),
                                        tint = scheme.onPrimaryContainer,
                                    )
                                }
                            }
                            val hasPhoto = photoPath != null || (!removePhoto && details.avatarFileId != null)
                            if (hasPhoto && !self) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(scheme.secondaryContainer)
                                        .clickable {
                                            photoPath?.let { File(it).delete() }
                                            photoPath = null
                                            removePhoto = true
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = tr("Убрать фото"),
                                        modifier = Modifier.size(20.dp),
                                        tint = scheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    SettingGroup {
                        item {
                            TextField(
                                value = title,
                                onValueChange = { if (it.length <= 128) title = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                label = { Text(if (self) "Имя и фамилия" else if (channel) "Название канала" else "Название группы") },
                                colors = editFieldColors(),
                            )
                        }
                        item {
                            TextField(
                                value = description,
                                onValueChange = { if (it.length <= descriptionLimit) description = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 5,
                                shape = RoundedCornerShape(16.dp),
                                label = { Text(if (self) "О себе" else "Описание") },
                                supportingText = { Text("${description.length}/$descriptionLimit") },
                                colors = editFieldColors(),
                            )
                        }
                    }

                    if (details.canSetUsername) {
                        SectionLabel(if (channel) "Тип канала" else "Тип группы")
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !isPublic,
                                onClick = { isPublic = false },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            ) { Text("Приватный") }
                            SegmentedButton(
                                selected = isPublic,
                                onClick = { isPublic = true },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            ) { Text("Публичный") }
                        }
                        if (isPublic) {
                            val status = when {
                                username.isEmpty() || !usernameValid -> EditUsernameHint
                                username == originalUsername -> "Текущий адрес"
                                usernameCheck == null -> "Проверяем адрес…"
                                usernameCheck == UsernameCheck.Ok -> "Адрес свободен"
                                usernameCheck == UsernameCheck.Occupied -> "Адрес уже занят"
                                usernameCheck == UsernameCheck.Invalid -> "Недопустимый адрес"
                                usernameCheck == UsernameCheck.TooMany ->
                                    "Слишком много публичных чатов, сделайте чат приватным"
                                else -> "Этот адрес сейчас недоступен"
                            }
                            val bad = username.isNotEmpty() && username != originalUsername &&
                                    (!usernameValid || (usernameCheck != null && usernameCheck != UsernameCheck.Ok))
                            SettingGroup {
                                item {
                                    TextField(
                                        value = username,
                                        onValueChange = { v ->
                                            username = v
                                                .filter { (it.isLetterOrDigit() && it.code < 128) || it == '_' }
                                                .take(32)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        prefix = { Text("t.me/") },
                                        label = { Text("Адрес") },
                                        isError = bad,
                                        supportingText = { Text(status) },
                                        colors = editFieldColors(),
                                    )
                                }
                            }
                        }
                    }
                    perms?.let { p ->
                        SectionLabel("Что разрешено участникам")
                        SettingGroup {
                            item { PermRow("Отправлять сообщения", p.sendMessages) { perms = p.copy(sendMessages = it) } }
                            item { PermRow("Отправлять опросы", p.sendPolls) { perms = p.copy(sendPolls = it) } }
                            item { PermRow("Стикеры, GIF и боты", p.sendOther) { perms = p.copy(sendOther = it) } }
                            item { PermRow("Превью ссылок", p.linkPreviews) { perms = p.copy(linkPreviews = it) } }
                            item { PermRow("Добавлять участников", p.inviteUsers) { perms = p.copy(inviteUsers = it) } }
                            item { PermRow("Закреплять сообщения", p.pinMessages) { perms = p.copy(pinMessages = it) } }
                            item { PermRow("Менять информацию", p.changeInfo) { perms = p.copy(changeInfo = it) } }
                        }
                    }

                    reactions?.let { r ->
                        SectionLabel("Реакции")
                        SettingGroup {
                            item {
                                SettingRow(
                                    "Реакции в чате",
                                    subtitle = reactionsSummary(r),
                                    onClick = { showReactions = true },
                                )
                            }
                        }
                    }

                    link?.let { l ->
                        SectionLabel("Пригласительная ссылка")
                        SettingGroup {
                            item {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text("https://$l", style = MaterialTheme.typography.bodyLarge)
                                    Row {
                                        TextButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("link", "https://$l"))
                                            Toast.makeText(context, tr("Ссылка скопирована"), Toast.LENGTH_SHORT).show()
                                        }) { Text("Копировать") }
                                        if (details.username == null) {
                                            TextButton(onClick = {
                                                scope.launch {
                                                    runCatching { viewModel.revokeLink() }
                                                        .onSuccess { link = it }
                                                        .onFailure { e ->
                                                            UiErrorReporter.report(e, tr("Не удалось обновить ссылку"))
                                                        }
                                                }
                                            }) { Text("Сбросить") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.isCreator) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (channel) "Удалить канал" else "Удалить группу", color = scheme.error) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val newPerms = perms
                                if (permsChanged && newPerms != null) {
                                    val permResult = runCatching { viewModel.savePerms(newPerms) }
                                    if (permResult.isFailure) {
                                        UiErrorReporter.report(permResult.exceptionOrNull()!!, tr("Не удалось сохранить права"))
                                        busy = false
                                        return@launch
                                    }
                                }
                                val newReactions = reactions
                                if (reactionsChanged && newReactions != null) {
                                    val reactionOk = runCatching { viewModel.saveChatReactions(newReactions) }.isSuccess
                                    if (!reactionOk) {
                                        Toast.makeText(context, tr("Не удалось сохранить реакции"), Toast.LENGTH_SHORT).show()
                                        busy = false
                                        return@launch
                                    }
                                }
                                val warnings = viewModel.saveEdit(
                                    title = title.trim().takeIf { it != details.title },
                                    description = description.trim().takeIf { it != details.description },
                                    username = if (usernameChanged) effectiveUsername else null,
                                    photoPath = photoPath,
                                    removePhoto = removePhoto,
                                )
                                if (warnings.isNotEmpty()) {
                                    Toast.makeText(context, warnings.joinToString("\n"), Toast.LENGTH_LONG).show()
                                }
                                photoPath?.let { File(it).delete() }
                                onDismiss()
                            } catch (e: Exception) {
                                UiErrorReporter.report(e, tr("Не удалось сохранить"))
                                busy = false
                            }
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottom + 12.dp)
                        .height(56.dp),
                ) {
                    if (busy) {
                        LoadingIndicator(Modifier.size(24.dp), color = scheme.onPrimary)
                    } else {
                        Text("Сохранить")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun reactionsSummary(config: ChatReactionsConfig): String = when {
    config.all -> "Все реакции"
    config.emojis.isEmpty() && config.customEmojiIds.isEmpty() && !config.paidReaction -> "Отключены"
    else -> buildString {
        if (config.emojis.isNotEmpty()) {
            append(config.emojis.take(12).joinToString(" "))
            if (config.emojis.size > 12) append("…")
        }
        if (config.customEmojiIds.isNotEmpty()) append(" +${config.customEmojiIds.size} эмодзи")
        if (config.paidReaction) append(" +⭐")
    }.trim()
}

private enum class ChatReactionMode(val label: String) {
    All("Все"),
    Some("Выбранные"),
    None("Выкл."),
}

@Composable
private fun ChatReactionsDialog(
    initial: ChatReactionsConfig,
    emojis: List<String>,
    onSave: (ChatReactionsConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember(initial) {
        mutableStateOf(
            when {
                initial.all -> ChatReactionMode.All
                initial.emojis.isEmpty() -> ChatReactionMode.None
                else -> ChatReactionMode.Some
            },
        )
    }
    var selected by remember(initial) { mutableStateOf(initial.emojis.toSet()) }
    val scheme = MaterialTheme.colorScheme
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("Реакции в чате") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ChatReactionMode.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = mode == item,
                            onClick = { mode = item },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ChatReactionMode.entries.size),
                        ) { Text(item.label) }
                    }
                }
                when (mode) {
                    ChatReactionMode.All -> Text(
                        "Участники смогут ставить любые реакции Telegram.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    ChatReactionMode.None -> Text(
                        "Реакции в этом чате будут отключены.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    ChatReactionMode.Some -> {
                        Text(
                            "Выберите реакции, которые можно ставить в чате.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        emojis.chunked(5).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                            ) {
                                row.forEach { emoji ->
                                    val on = emoji in selected
                                    Surface(
                                        onClick = {
                                            selected = if (on) selected - emoji else selected + emoji
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (on) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                        contentColor = if (on) scheme.onPrimaryContainer else scheme.onSurface,
                                        modifier = Modifier.weight(1f).height(40.dp),
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(emoji, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val keepsStoredReactions = initial.customEmojiIds.isNotEmpty() || initial.paidReaction
            DialogActionButton(
                text = "Сохранить",
                onClick = {
                    val result = when (mode) {
                        ChatReactionMode.All -> initial.copy(
                            all = true,
                            emojis = emptyList(),
                            customEmojiIds = emptyList(),
                            paidReaction = false,
                        )
                        ChatReactionMode.None -> initial.copy(
                            all = false,
                            emojis = emptyList(),
                            customEmojiIds = emptyList(),
                            paidReaction = false,
                        )
                        ChatReactionMode.Some -> initial.copy(
                            all = false,
                            emojis = emojis.filter { it in selected },
                        )
                    }
                    onSave(result)
                },
                enabled = mode != ChatReactionMode.Some || selected.isNotEmpty() || keepsStoredReactions,
            )
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}
