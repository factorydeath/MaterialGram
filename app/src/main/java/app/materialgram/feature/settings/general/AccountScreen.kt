package app.materialgram.feature.settings.general

import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import app.materialgram.feature.gift.data.CollectibleDetails
import app.materialgram.feature.gift.data.GiftRepository
import app.materialgram.feature.gift.ui.CollectibleInfoDialog
import app.materialgram.feature.gift.ui.ManageUsernamesDialog
import app.materialgram.feature.gift.ui.copyClip
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.formatAnonymousPhone
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import app.materialgram.feature.account.data.AccountManager
import app.materialgram.feature.account.data.BIO_MAX_LENGTH
import app.materialgram.feature.account.data.BirthdateInfo
import app.materialgram.feature.account.data.PersonalChatOption
import app.materialgram.feature.account.data.PrivacyKey
import app.materialgram.feature.account.data.PrivacyLevel
import app.materialgram.feature.badge.data.MaterialGramBadge
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.component.ChoiceDialog
import app.materialgram.feature.settings.component.ConfirmDialog
import app.materialgram.feature.settings.component.EditDialog
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AccountDialog { Username, Usernames, Phone, Birthdate, Channels, AddAccount, Logout, DeleteAvatar, DeleteAccount, DeleteAccountForm }

@Composable
fun AccountScreen(
    viewModel: SettingsDetailsViewModel,
    accountManager: AccountManager,
    contentPadding: PaddingValues,
    giftRepository: GiftRepository? = null,
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var collectibleDetails by remember { mutableStateOf<CollectibleDetails?>(null) }
    var collectibleLoading by remember { mutableStateOf(false) }
    var collectibleError by remember { mutableStateOf<String?>(null) }
    var showCollectibleDialog by remember { mutableStateOf(false) }
    fun inspectCollectible(uname: String? = null, phone: String? = null) {
        val repo = giftRepository ?: return
        showCollectibleDialog = true
        collectibleLoading = true
        collectibleError = null
        collectibleDetails = null
        scope.launch {
            runCatching {
                if (uname != null) repo.collectibleUsernameInfo(uname)
                else repo.collectiblePhoneInfo(phone.orEmpty())
            }.onSuccess {
                collectibleDetails = it
                collectibleLoading = false
            }.onFailure { e ->
                collectibleError = e.toUserError(tr("Не удалось получить данные с Fragment")).message
                collectibleLoading = false
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.loadAccount()
        viewModel.loadAvatarState()
        viewModel.loadPrivacy(listOf(PrivacyKey.Birthdate, PrivacyKey.Bio))
    }
    var dialog by remember { mutableStateOf<AccountDialog?>(null) }
    var privacyEdit by remember { mutableStateOf<PrivacyKey?>(null) }
    val account = state.account

    // Локальные копии полей: правятся прямо в карточках, сохраняются при уходе из поля и с экрана.
    var first by remember(account?.firstName) { mutableStateOf(account?.firstName.orEmpty()) }
    var last by remember(account?.lastName) { mutableStateOf(account?.lastName.orEmpty()) }
    // Метка и баннер MaterialGram лежат в конце bio невидимыми символами: в поле их не показываем и при сохранении возвращаем.
    val bioTail = MaterialGramBadge.tail(account?.bio.orEmpty())
    var bio by remember(account?.bio) { mutableStateOf(MaterialGramBadge.strip(account?.bio.orEmpty())) }

    val flush by rememberUpdatedState {
        val a = account
        if (a != null) {
            if (first.isNotBlank() && (first.trim() != a.firstName || last.trim() != a.lastName)) {
                viewModel.saveName(first, last)
            }
            if (bio.trim() != MaterialGramBadge.strip(a.bio)) viewModel.saveBio(bio)
        }
    }
    DisposableEffect(Unit) { onDispose { flush() } }

    val birthdateFootnote = when (state.privacy[PrivacyKey.Birthdate]) {
        PrivacyLevel.Everybody -> "Ваш день рождения могут видеть все. "
        PrivacyLevel.Contacts -> "Ваш день рождения могут видеть только контакты. "
        PrivacyLevel.Nobody -> "Ваш день рождения никто не видит. "
        null -> "Ваш день рождения могут видеть выбранные вами пользователи. "
    }

    val hideOwn = app.materialgram.core.ui.rememberOwnContactsHidden()
    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SettingRow(
                    when {
                        hideOwn -> app.materialgram.core.ui.OWN_PHONE_MASK
                        account?.isAnonymousPhone == true -> formatAnonymousPhone(account.phone)
                        else -> account?.phone?.ifEmpty { "—" } ?: "…"
                    },
                    subtitle = when {
                        hideOwn -> "Номер скрыт"
                        account?.isAnonymousPhone == true -> "Анонимный номер · NFT из Fragment · нажмите для сведений"
                        else -> "Нажмите, чтобы изменить номер телефона"
                    },
                    icon = if (account?.isAnonymousPhone == true && !hideOwn) Icons.Filled.Diamond else Icons.Filled.Phone,
                    onClick = if (hideOwn) null else ({
                        val p = account?.phone.orEmpty()
                        if (account?.isAnonymousPhone == true && giftRepository != null) inspectCollectible(phone = p)
                        else if (account != null) dialog = AccountDialog.Phone
                    }),
                    trailing = if (hideOwn) null else ({
                        IconButton(onClick = { account?.phone?.takeIf { it.isNotBlank() }?.let { copyClip(context, it) } }) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = tr("Копировать номер"),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }),
                )
            }
            item {
                val multiCount = (account?.activeUsernames.orEmpty().size + account?.disabledUsernames.orEmpty().size + account?.collectibleUsernames.orEmpty().size)
                val hasExtras = account?.collectibleUsernames?.isNotEmpty() == true || multiCount > 1
                SettingRow(
                    if (hideOwn) app.materialgram.core.ui.OWN_USERNAME_MASK else account?.username?.let { "@$it" } ?: "Не задано",
                    subtitle = when {
                        hideOwn -> "Имя пользователя"
                        account?.collectibleUsernames?.isNotEmpty() == true ->
                            "Имя пользователя · коллекционные NFT (${account.collectibleUsernames.size})"
                        else -> "Имя пользователя"
                    },
                    icon = Icons.Filled.AlternateEmail,
                    onClick = if (hideOwn) null else ({
                        if (account != null) {
                            dialog = if (hasExtras) AccountDialog.Usernames else AccountDialog.Username
                        }
                    }),
                    trailing = if (hideOwn) null else ({
                        IconButton(onClick = { account?.username?.takeIf { it.isNotBlank() }?.let { copyClip(context, "@$it") } }) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = tr("Копировать username"),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }),
                )
            }
            item {
                SettingRow(
                    account?.birthdate?.format() ?: "Не указан",
                    subtitle = "День рождения",
                    icon = Icons.Filled.Cake,
                    onClick = { if (account != null) dialog = AccountDialog.Birthdate },
                )
            }
        }
        LinkFootnote(
            text = birthdateFootnote,
            link = "Изменить ›",
            suffix = "",
            onClick = { privacyEdit = PrivacyKey.Birthdate },
        )

        SectionLabel("Ваше имя")
        SettingGroup {
            item {
                InlineField(
                    value = first,
                    onValueChange = { first = it },
                    placeholder = "Имя",
                    onFocusLost = { flush() },
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    singleLine = true,
                )
            }
            item {
                InlineField(
                    value = last,
                    onValueChange = { last = it },
                    placeholder = "Фамилия",
                    onFocusLost = { flush() },
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    singleLine = true,
                )
            }
        }

        SectionLabel("О себе")
        SettingGroup {
            item {
                InlineField(
                    value = bio,
                    onValueChange = { if (it.length <= BIO_MAX_LENGTH - bioTail.length) bio = it },
                    placeholder = "Расскажите о себе",
                    onFocusLost = { flush() },
                    singleLine = false,
                    counter = BIO_MAX_LENGTH - bioTail.length - bio.length,
                )
            }
        }
        LinkFootnote(
            text = "Вы можете добавить несколько строк о себе. В ",
            link = "настройках",
            suffix = " можно выбрать, кому они будут видны.",
            onClick = { privacyEdit = PrivacyKey.Bio },
        )

        SettingGroup {
            item {
                if (account?.personalChatTitle != null) {
                    SettingRow(
                        "Личный канал",
                        subtitle = account.personalChatTitle,
                        icon = Icons.Filled.Campaign,
                        onClick = { openChannels(viewModel) { dialog = AccountDialog.Channels } },
                    )
                } else {
                    ActionRow(
                        "Добавить личный канал",
                        Icons.Filled.Campaign,
                        MaterialTheme.colorScheme.primary,
                    ) { if (account != null) openChannels(viewModel) { dialog = AccountDialog.Channels } }
                }
            }
        }

        if (state.hasAvatar) {
            SettingGroup {
                item {
                    ActionRow("Удалить фото профиля", Icons.Filled.Delete, MaterialTheme.colorScheme.error) {
                        dialog = AccountDialog.DeleteAvatar
                    }
                }
            }
        }

        SettingGroup {
            item {
                ActionRow("Добавить аккаунт", Icons.Filled.PersonAdd, MaterialTheme.colorScheme.primary) {
                    dialog = AccountDialog.AddAccount
                }
            }
            item {
                ActionRow("Выход", Icons.AutoMirrored.Filled.Logout, MaterialTheme.colorScheme.error) {
                    dialog = AccountDialog.Logout
                }
            }
            item {
                ActionRow("Удалить аккаунт", Icons.Filled.DeleteForever, MaterialTheme.colorScheme.error) {
                    dialog = AccountDialog.DeleteAccount
                }
            }
        }
    }

    when (dialog) {
        AccountDialog.Username -> EditDialog(
            title = "Имя пользователя",
            labels = listOf("Ник (a–z, 0–9, _, от 5 символов)"),
            initial = listOf(account?.editableUsername ?: account?.username.orEmpty()),
            onConfirm = { values ->
                viewModel.saveUsername(values[0].trim().removePrefix("@"))
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Usernames -> ManageUsernamesDialog(
            active = account?.activeUsernames.orEmpty(),
            disabled = account?.disabledUsernames.orEmpty(),
            collectible = account?.collectibleUsernames.orEmpty(),
            editable = account?.editableUsername,
            onToggle = { uname, enable -> viewModel.toggleUsernameActive(uname, enable) },
            onMoveUp = { uname -> viewModel.moveUsernameUp(uname) },
            onCollectibleInfo = { uname -> inspectCollectible(uname = uname) },
            onEditPrimary = { dialog = AccountDialog.Username },
            onDismiss = { dialog = null },
        )
        AccountDialog.Phone -> EditDialog(
            title = "Новый номер телефона",
            labels = listOf("Номер телефона"),
            initial = listOf("+"),
            onConfirm = { values ->
                viewModel.requestPhoneChange(values[0])
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Birthdate -> BirthdateDialog(
            initial = account?.birthdate,
            onSave = { value ->
                viewModel.saveBirthdate(value)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Channels -> {
            val chats = state.personalChats
            if (chats == null) {
                ConfirmDialog(
                    title = "Личный канал",
                    text = state.error ?: "Загрузка списка каналов…",
                    confirmLabel = "Закрыть",
                    onConfirm = { dialog = null },
                    onDismiss = { dialog = null },
                )
            } else {
                if (chats.isEmpty()) {
                    ConfirmDialog(
                        title = "Личный канал",
                        text = "Нет каналов, которые можно выбрать. Создайте канал в Telegram и вернитесь сюда.",
                        confirmLabel = "OK",
                        onConfirm = { dialog = null },
                        onDismiss = { dialog = null },
                    )
                } else {
                    val none = PersonalChatOption(0L, "Не показывать")
                    val options = if (account?.personalChatId != 0L) listOf(none) + chats else chats
                    ChoiceDialog(
                        title = "Личный канал",
                        options = options,
                        selected = options.firstOrNull { it.id == account?.personalChatId },
                        label = { it.title },
                        onSelect = { option ->
                            viewModel.setPersonalChat(option.id)
                            dialog = null
                        },
                        onDismiss = { dialog = null },
                    )
                }
            }
        }
        AccountDialog.AddAccount -> ConfirmDialog(
            title = "Добавить аккаунт",
            text = "Приложение перезапустится и откроет экран входа. Текущий аккаунт останется в списке, переключаться между аккаунтами можно в настройках.",
            confirmLabel = "Добавить",
            onConfirm = {
                dialog = null
                accountManager.addAndRestart()
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.DeleteAvatar -> ConfirmDialog(
            title = "Удалить аватарку?",
            text = "Текущее фото профиля будет удалено. Предыдущее станет текущим.",
            confirmLabel = "Удалить",
            onConfirm = {
                dialog = null
                viewModel.deleteAvatar()
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.DeleteAccount -> ConfirmDialog(
            title = "Удалить аккаунт навсегда?",
            text = "Аккаунт, все сообщения, медиа и контакты будут безвозвратно удалены с серверов Telegram. Восстановить аккаунт будет невозможно.",
            confirmLabel = "Продолжить",
            onConfirm = { dialog = AccountDialog.DeleteAccountForm },
            onDismiss = { dialog = null },
        )
        AccountDialog.DeleteAccountForm -> EditDialog(
            title = "Удалить аккаунт",
            labels = listOf("Облачный пароль (если задан)", "Причина удаления (необязательно)"),
            initial = listOf("", ""),
            secretIndices = setOf(0),
            onConfirm = { values ->
                dialog = null
                viewModel.deleteAccount(values[0], values[1].trim()) {
                    accountManager.finishLogoutAndRestart()
                }
            },
            onDismiss = { dialog = null },
        )
        AccountDialog.Logout -> ConfirmDialog(
            title = "Выход",
            text = "Вы выйдете из аккаунта на этом устройстве. Локальные данные будут удалены.",
            confirmLabel = "Выйти",
            onConfirm = {
                dialog = null
                viewModel.logOut { accountManager.finishLogoutAndRestart() }
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    if (showCollectibleDialog) {
        CollectibleInfoDialog(
            details = collectibleDetails,
            loading = collectibleLoading,
            error = collectibleError,
            onDismiss = { showCollectibleDialog = false },
        )
    }

    if (state.phoneCodeSent) {
        EditDialog(
            title = "Код подтверждения",
            labels = listOf("Код из Telegram"),
            initial = listOf(""),
            onConfirm = { values -> viewModel.confirmPhoneChange(values[0]) },
            onDismiss = viewModel::cancelPhoneChange,
        )
    }

    privacyEdit?.let { key ->
        ChoiceDialog(
            title = key.title,
            options = PrivacyLevel.entries,
            selected = state.privacy[key],
            label = { it.label },
            onSelect = { level ->
                viewModel.setPrivacy(key, level)
                privacyEdit = null
            },
            onDismiss = { privacyEdit = null },
        )
    }
}

private fun openChannels(viewModel: SettingsDetailsViewModel, show: () -> Unit) {
    viewModel.clearPersonalChats()
    viewModel.loadPersonalChats()
    show()
}

private fun BirthdateInfo.format(): String {
    val hasYear = year > 0
    val date = LocalDate.of(if (hasYear) year else 2000, month, day)
    return date.format(
        DateTimeFormatter.ofPattern(if (hasYear) "d MMMM yyyy" else "d MMMM", Locale.forLanguageTag("ru")),
    )
}

/** Поле прямо в карточке группы: без рамки, необязательный счётчик оставшихся символов справа. */
@Composable
private fun InlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onFocusLost: () -> Unit,
    singleLine: Boolean,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    counter: Int? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        trailingIcon = counter?.let {
            { Text(it.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
        keyboardActions = keyboardActions,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { if (!it.isFocused) onFocusLost() },
    )
}

/** Строка-действие без плитки: иконка и текст одного цвета. */
@Composable
private fun ActionRow(title: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = color)
    }
}

/** Пояснение со ссылкой посередине: [text] + [link] + [suffix]. */
@Composable
private fun LinkFootnote(text: String, link: String, suffix: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Text(
        buildAnnotatedString {
            append(text)
            withLink(
                LinkAnnotation.Clickable(
                    tag = "link",
                    styles = TextLinkStyles(SpanStyle(color = primary, fontWeight = FontWeight.Medium)),
                    linkInteractionListener = { onClick() },
                ),
            ) { append(link) }
            append(suffix)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthdateDialog(
    initial: BirthdateInfo?,
    onSave: (BirthdateInfo?) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = remember {
        LocalDate.of(
            initial?.year?.takeIf { it > 0 } ?: 2000,
            initial?.month ?: 1,
            initial?.day ?: 1,
        ).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = 1900..LocalDate.now().year,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = picker.selectedDateMillis
                if (millis == null) {
                    onDismiss()
                } else {
                    val d = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    onSave(BirthdateInfo(day = d.dayOfMonth, month = d.monthValue, year = d.year))
                }
            }) { Text("Сохранить") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = { onSave(null) }) { Text("Удалить") }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        },
    ) { DatePicker(state = picker) }
}