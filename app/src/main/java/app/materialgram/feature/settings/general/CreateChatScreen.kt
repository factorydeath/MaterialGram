@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.materialgram.feature.settings.general

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.glass.plateColor
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import app.materialgram.core.i18n.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.Avatar
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.ContactItem
import app.materialgram.feature.chat.data.UsernameCheck
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val UsernameRegex = Regex("^[A-Za-z][A-Za-z0-9_]{4,31}$")
private const val UsernameHint = "От 5 до 32 символов: латиница, цифры и «_», первая — буква"

/** Поле Material 3 без собственного фона и линии: фон даёт сегмент группы. */
@Composable
private fun flatFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
)

/** Создание группы (название, фото, описание, участники) или канала (название, фото, описание, тип и адрес). */
@Composable
fun CreateChatScreen(
    channel: Boolean,
    repository: ChatRepository,
    contentPadding: PaddingValues,
    onCreated: (Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    var isPublic by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var usernameCheck by remember { mutableStateOf<UsernameCheck?>(null) }

    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }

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
            } else {
                Toast.makeText(context, tr("Не удалось прочитать изображение"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(channel) {
        if (!channel) {
            contacts = runCatching { repository.loadContacts().sortedBy { it.name.lowercase() } }
                .getOrDefault(emptyList())
        }
    }

    val usernameValid = UsernameRegex.matches(username)
    LaunchedEffect(username, isPublic) {
        usernameCheck = null
        if (channel && isPublic && usernameValid) {
            delay(500)
            usernameCheck = runCatching { repository.checkNewChatUsername(username) }.getOrNull()
        }
    }

    val canCreate = title.isNotBlank() && !busy &&
        (!channel || !isPublic || usernameCheck == UsernameCheck.Ok)

    val scheme = MaterialTheme.colorScheme
    val cookie = MaterialShapes.Cookie9Sided.toShape()

    val fieldShape = RoundedCornerShape(18.dp)
    val bottomInset = contentPadding.calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = contentPadding.calculateTopPadding())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Шапка: фото-«печенька» слева, название справа, описание ниже, всё в одной плашке.
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = plateColor(PlateArea.Settings),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(88.dp)) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(cookie)
                                    .background(scheme.primaryContainer)
                                    .clickable {
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (photoPath != null) {
                                    Avatar(
                                        title = title.ifBlank { if (channel) "Канал" else "Группа" },
                                        path = photoPath,
                                        size = 88.dp,
                                        shape = cookie,
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.CameraAlt,
                                        contentDescription = tr("Выбрать фото"),
                                        modifier = Modifier.size(32.dp),
                                        tint = scheme.onPrimaryContainer,
                                    )
                                }
                            }
                            if (photoPath != null) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(scheme.secondaryContainer)
                                        .clickable {
                                            photoPath?.let { File(it).delete() }
                                            photoPath = null
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = tr("Убрать фото"),
                                        modifier = Modifier.size(18.dp),
                                        tint = scheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 128) title = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = fieldShape,
                            label = { Text(if (channel) "Название канала" else "Название группы") },
                        )
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 255) description = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 5,
                        shape = fieldShape,
                        label = { Text("Описание (необязательно)") },
                        supportingText = { Text("${description.length}/255") },
                    )
                }
            }

            if (channel) {
                SectionLabel("Тип канала")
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
                        username.isEmpty() || !usernameValid -> UsernameHint
                        usernameCheck == null -> "Проверяем адрес…"
                        usernameCheck == UsernameCheck.Ok -> "Адрес свободен"
                        usernameCheck == UsernameCheck.Occupied -> "Адрес уже занят"
                        usernameCheck == UsernameCheck.Invalid -> "Недопустимый адрес"
                        usernameCheck == UsernameCheck.TooMany -> "Слишком много публичных чатов, сделайте канал приватным"
                        else -> "Этот адрес сейчас недоступен"
                    }
                    val bad = username.isNotEmpty() &&
                        (!usernameValid || (usernameCheck != null && usernameCheck != UsernameCheck.Ok))
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = plateColor(PlateArea.Settings),
                    ) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { v ->
                                username = v.filter { (it.isLetterOrDigit() && it.code < 128) || it == '_' }.take(32)
                            },
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            singleLine = true,
                            shape = fieldShape,
                            prefix = { Text("t.me/") },
                            label = { Text("Адрес канала") },
                            isError = bad,
                            supportingText = { Text(status) },
                        )
                    }
                } else {
                    SettingsFootnote("В приватный канал можно вступить только по пригласительной ссылке.")
                }
            } else {
                SectionLabel(tr("Участники") + if (selected.isNotEmpty()) " · ${selected.size}" else "")
                val chosen = remember(contacts, selected) { contacts.filter { it.id in selected } }
                if (chosen.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        chosen.forEach { c ->
                            InputChip(
                                selected = true,
                                onClick = { selected = selected - c.id },
                                label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp)) },
                                avatar = {
                                    FileAvatar(title = c.name, fileId = c.avatarFileId, fileState = repository::fileState, size = 24.dp)
                                },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = tr("Убрать"), modifier = Modifier.size(16.dp))
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = { Text("Поиск по контактам") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                )
                val shown = remember(contacts, query) {
                    contacts.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
                }
                if (shown.isNotEmpty()) {
                    SettingGroup {
                        shown.take(60).forEach { c ->
                            item {
                                val checked = c.id in selected
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = checked,
                                            role = Role.Checkbox,
                                            onValueChange = { selected = if (it) selected + c.id else selected - c.id },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FileAvatar(title = c.name, fileId = c.avatarFileId, fileState = repository::fileState, size = 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        c.name,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    ExpressiveCheckbox(checked = checked, onCheckedChange = null)
                                }
                            }
                        }
                    }
                }
                when {
                    shown.size > 60 -> SettingsFootnote("Показаны первые 60 контактов, уточните поиск")
                    contacts.isEmpty() -> SettingsFootnote("Контактов пока нет, участников можно добавить позже.")
                }
            }
            // Запас под закреплённую кнопку, чтобы последний контакт не прятался за ней.
            Spacer(Modifier.height(88.dp + bottomInset))
        }

        Button(
            onClick = {
                busy = true
                scope.launch {
                    try {
                        val res = if (channel) {
                            repository.createChannel(title, description, if (isPublic) username else null, photoPath)
                        } else {
                            repository.createGroup(title, description, selected.toList(), photoPath)
                        }
                        photoPath?.let { File(it).delete() }
                        if (res.warnings.isNotEmpty()) {
                            Toast.makeText(context, res.warnings.joinToString("\n"), Toast.LENGTH_LONG).show()
                        }
                        onCreated(res.chatId)
                    } catch (e: Exception) {
                        Toast.makeText(context, e.message ?: tr("Не удалось создать"), Toast.LENGTH_LONG).show()
                        busy = false
                    }
                }
            },
            enabled = canCreate,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = bottomInset + 12.dp)
                .height(56.dp),
        ) {
            if (busy) {
                LoadingIndicator(Modifier.size(24.dp), color = scheme.onPrimary)
            } else {
                Text(
                    when {
                        channel -> "Создать канал"
                        selected.isNotEmpty() -> tr("Создать группу ({0})", selected.size)
                        else -> "Создать группу"
                    },
                )
            }
        }
    }
}
