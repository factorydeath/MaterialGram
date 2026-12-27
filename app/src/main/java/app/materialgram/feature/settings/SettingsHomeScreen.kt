@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.materialgram.feature.settings

import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.error.toUserError
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SystemUpdate
import app.materialgram.core.ui.component.LinearWavyProgressIndicator
import app.materialgram.ota.AppUpdater
import app.materialgram.ota.UpdateState
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.component.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialgram.BuildConfig
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.icon.PremiumStarIcon
import app.materialgram.core.ui.icon.TelegramPlaneIcon
import app.materialgram.feature.account.data.AccountManager
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.ProfileItem
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Страницы вкладки «Настройки»; [title] показывается в верхней панели подэкрана. */
enum class SettingsPage(val title: String) {
    Home("Настройки"),
    HomeLayoutEditor("Порядок вкладок"),
    Appearance("Внешний вид и чаты"),
    Music("Музыка"),
    Account("Аккаунт"),
    Privacy("Безопасность"),
    Notifications("Уведомления"),
    DataStorage("Данные и память"),
    NetworkUsage("Использование сети"),
    Stickers("Стикеры и реакции"),
    NotificationExceptions("Исключения уведомлений"),
    Archive("Архив"),
    Devices("Устройства"),
    PowerSaving("Энергосбережение"),
    Bypass("Обход блокировок"),
    CreateGroup("Создать группу"),
    CreateChannel("Создать канал"),
    Language("Язык"),
    About("О приложении"),
    Blocked("Чёрный список"),
    Websites("Авторизованные сайты"),
    Passkeys("Ключи доступа"),
    Extras("Настройки клиента"),
    Ghost("Режим призрака"),
    Spy("Шпион"),
    HiddenChats("Скрытые чаты"),
    MessageNotes("Заметки к сообщениям"),
    AutoReply("Автоответчик"),
    MessageFilters("Фильтры сообщений"),
    SharedFilters("Общие фильтры"),
    ShadowBan("Теневой бан"),
    Premium("Telegram Premium"),
    Stars("Звёзды Telegram"),
    Business("Telegram для бизнеса"),
    TelegramHub("Telegram"),
    CreateHub("Создать / Добавить"),
    SystemHub("Система"),
    Update("Обновление");

    /** Страница, на которую ведёт «Назад». */
    val parent: SettingsPage
        get() = when (this) {
            Blocked, Websites, Passkeys -> Privacy
            NotificationExceptions -> Notifications
            DataStorage, NetworkUsage, Stickers, Language, PowerSaving, Bypass -> SystemHub
            CreateGroup, CreateChannel -> CreateHub
            Ghost, Spy, MessageFilters, HiddenChats, MessageNotes, AutoReply -> Extras
            SharedFilters, ShadowBan -> MessageFilters
            Premium, Stars, Business -> TelegramHub
            Update -> Home
            else -> Home
        }
}

/** Открыть менеджер аккаунтов: сама панель рисуется в MainScreen, чтобы размывать фон под собой. */
val LocalOpenAccountManager = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun SettingsHomeScreen(
    viewModel: SettingsHomeViewModel,
    accountManager: AccountManager,
    settings: SettingsRepository,
    updater: AppUpdater,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenProfile: (Long) -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val ownPremium by viewModel.ownPremium.collectAsState()
    val update by updater.state.collectAsState()
    LaunchedEffect(Unit) { updater.check() }
    val context = LocalContext.current
    val openAccountManager = LocalOpenAccountManager.current

    ReportErrorEffect(
        error = state.error,
        onDismiss = viewModel::dismissError,
        title = tr("Не удалось выполнить действие"),
    )
    val locale = LocalConfiguration.current.locales[0]
    val language = locale.getDisplayLanguage(locale).replaceFirstChar { it.uppercase() }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                val file = java.io.File(context.cacheDir, "avatar_${System.currentTimeMillis()}.jpg")
                val ok = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    } != null
                }.getOrDefault(false)
                if (ok) viewModel.setAvatar(file.absolutePath)
                else Toast.makeText(context, tr("Не удалось прочитать изображение"), Toast.LENGTH_SHORT).show()
            }
        }
        var showAvatars by remember { mutableStateOf(false) }
        val changeAvatar = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        if (showAvatars && state.avatars.isNotEmpty()) {
            app.materialgram.feature.chat.ui.PhotoViewer(
                items = state.avatars,
                startIndex = 0,
                fileState = { viewModel.fileState(it) },
                download = { id, priority -> viewModel.download(id, priority) },
                onDismiss = { showAvatars = false },
                allowSave = true,
                onDelete = { viewModel.deleteAvatar(it) },
            )
        }
        ProfileHeader(
            state = state,
            viewModel = viewModel,
            accountManager = accountManager,
            settings = settings,
            ownPremium = ownPremium,
            // Тап по аватару — просмотр (если фото нет, сразу выбор нового), значок камеры — смена.
            onOpenAvatar = { if (state.avatars.isNotEmpty()) showAvatars = true else changeAvatar() },
            onChangeAvatar = changeAvatar,
            onEditProfile = { onNavigate(SettingsPage.Account) },
            onOpenAccountManager = openAccountManager,
            onOpenProfile = { state.profile?.id?.let(onOpenProfile) },
        )

        // «О приложении» и обновление — сразу под профилем, в одной группе.
        SectionLabel("Обновление")
        val openUpdate = { onNavigate(SettingsPage.Update) }
        SettingGroup {
            item { SettingRow("О приложении", subtitle = "Версия, баннер, информация", icon = Icons.Filled.Info, onClick = { onNavigate(SettingsPage.About) }) }
            item {
                when (val u = update) {
                    UpdateState.Idle, UpdateState.Checking -> SettingRow(
                        title = "Проверка обновлений…", icon = Icons.Filled.SystemUpdate,
                        onClick = openUpdate,
                    )
                    UpdateState.UpToDate -> SettingRow(
                        title = "Обновления", icon = Icons.Filled.SystemUpdate,
                        value = "Открыть", onClick = openUpdate,
                    )
                    is UpdateState.Available -> SettingRow(
                        title = tr("Доступна версия {0}", u.info.versionName),
                        subtitle = "Нажмите, чтобы посмотреть изменения",
                        icon = Icons.Filled.SystemUpdate,
                        value = "Открыть", onClick = openUpdate,
                    )
                    is UpdateState.Downloading -> SettingRow(
                        title = tr("Загрузка {0}%", (u.progress * 100).toInt()), icon = Icons.Filled.SystemUpdate,
                        onClick = openUpdate,
                        below = {
                            LinearWavyProgressIndicator(progress = { u.progress }, modifier = Modifier.fillMaxWidth())
                        },
                    )
                    is UpdateState.Ready -> SettingRow(
                        title = tr("Версия {0} скачана", u.info.versionName),
                        subtitle = "Нажмите, чтобы установить",
                        icon = Icons.Filled.SystemUpdate,
                        value = "Установить", onClick = openUpdate,
                    )
                    is UpdateState.Error -> SettingRow(
                        title = u.message, icon = Icons.Filled.SystemUpdate,
                        value = "Открыть", onClick = openUpdate,
                    )
                }
            }
        }

        val all = homeEntries(state.devices?.toString(), language)
        val byId = all.associateBy { it.id }
        val savedLayout by settings.homeLayout.collectAsState()
        val layout = remember(savedLayout) { HomeLayout.normalize(HomeLayout.parse(savedLayout), all.map { it.id }) }

        layout.forEach { section ->
            if (section.entries.isNotEmpty()) {
                SectionLabel(section.title)
                SettingGroup {
                    section.entries.forEach { id ->
                        val e = byId[id] ?: return@forEach
                        item { HomeEntryRow(e, onNavigate) }
                    }
                }
            }
        }

        Text(
            "MaterialGram ${BuildConfig.VERSION_NAME}",
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onNavigate(SettingsPage.About) }
                .heightIn(min = 48.dp)
                .padding(vertical = 12.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal class HomeEntry(
    val id: String,
    val title: String,
    val subtitle: String?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val value: String?,
    val page: SettingsPage,
)

/** Все вкладки главного экрана настроек; [devices] и [language] — значения справа у «Устройства» и «Язык». */
internal fun homeEntries(devices: String?, language: String?): List<HomeEntry> = listOf(
    HomeEntry("appearance", "Внешний вид и чаты", "Тема, панели, настройки чатов, папки", Icons.Filled.Tune, null, SettingsPage.Appearance),
    HomeEntry("music", "Музыка", "Плеер, плейлисты и файлы на устройстве", Icons.Filled.MusicNote, null, SettingsPage.Music),
    HomeEntry("client", "Настройки клиента", "Призрак, шпион, фильтры и др.", Icons.Filled.VisibilityOff, null, SettingsPage.Extras),
    HomeEntry("account", "Аккаунт", "Номер телефона, имя пользователя", Icons.Filled.Person, null, SettingsPage.Account),
    HomeEntry("security", "Безопасность", "Пин-код, отпечаток, кто видит ваши данные", Icons.Filled.Lock, null, SettingsPage.Privacy),
    HomeEntry("devices", "Устройства", "Активные сеансы", Icons.Filled.Laptop, devices, SettingsPage.Devices),
    HomeEntry("create", "Создать / Добавить", "Группа, канал, аккаунт", Icons.Filled.Add, null, SettingsPage.CreateHub),
    HomeEntry("archive", "Архивы", "Архивные чаты", Icons.Filled.Archive, null, SettingsPage.Archive),
    HomeEntry("notifications", "Уведомления", "Звуки, сигналы, бейджи", Icons.Filled.Notifications, null, SettingsPage.Notifications),
    HomeEntry("system", "Система", "Данные и память, язык, энергосбережение", Icons.Filled.Settings, language, SettingsPage.SystemHub),
    HomeEntry("telegram", "Telegram", "Premium, Звёзды, Бизнес, подарки, помощь", TelegramPlaneIcon, null, SettingsPage.TelegramHub),
)

@Composable
private fun HomeEntryRow(e: HomeEntry, onNavigate: (SettingsPage) -> Unit) {
    SettingRow(e.title, subtitle = e.subtitle, icon = e.icon, value = e.value, onClick = { onNavigate(e.page) })
}

/** Карточка профиля: аватар в «цветочном» ореоле, имя крупно, кнопка аккаунтов — акцентное пятно. */
@Composable
private fun ProfileHeader(
    state: SettingsHomeState,
    viewModel: SettingsHomeViewModel,
    accountManager: AccountManager,
    settings: SettingsRepository,
    ownPremium: Boolean?,
    onOpenAvatar: () -> Unit,
    onChangeAvatar: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenAccountManager: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val profile = state.profile
    val accounts by accountManager.accounts.collectAsState()
    val demoPremium by settings.localPremium.collectAsState()
    val realPremium = ownPremium == true
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
    ) {
        Box {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Родитель не обрезаем: иначе бейдж камеры в углу срезается формой аватара.
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Открыть аватар", onClick = onOpenAvatar),
                    ) {
                        FileAvatar(
                            title = profile?.name.orEmpty(),
                            fileId = profile?.avatarFileId,
                            fileState = viewModel::fileState,
                            size = 104.dp,
                            shape = CircleShape,
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-2).dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(scheme.primary)
                            .clickable(role = Role.Button, onClickLabel = "Изменить аватар", onClick = onChangeAvatar),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.avatarUpdating) {
                            LoadingIndicator(Modifier.size(18.dp), color = scheme.onPrimary)
                        } else {
                            Icon(Icons.Filled.CameraAlt, contentDescription = tr("Изменить аватар"), tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            profile?.name.orEmpty(),
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable(role = Role.Button, onClickLabel = "Открыть профиль", onClick = onOpenProfile),
                        )
                        if (realPremium || demoPremium) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                PremiumStarIcon,
                                contentDescription = if (realPremium) tr("Telegram Premium") else tr("Демо-значок Premium"),
                                tint = androidx.compose.ui.graphics.Color.Unspecified,
                                modifier = Modifier.size(22.dp),
                            )
                            if (!realPremium) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Демо",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onPrimaryContainer.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                    val hideOwn = app.materialgram.core.ui.rememberOwnContactsHidden()
                    val phone = profile?.phone?.takeIf { it.isNotEmpty() }?.let { if (hideOwn) app.materialgram.core.ui.OWN_PHONE_MASK else it }
                    val username = profile?.username?.let { if (hideOwn) app.materialgram.core.ui.OWN_USERNAME_MASK else "@$it" }
                    val contacts = listOfNotNull(phone, username).joinToString(" • ")
                    if (contacts.isNotEmpty()) {
                        Text(
                            contacts,
                            modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Открыть профиль", onClick = onOpenProfile),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Две тональные кнопки Material You: аккаунты и быстрый вход в редактирование профиля.
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenAccountManager,
                            modifier = Modifier.weight(1f, fill = false),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                        ) {
                            Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tr("Аккаунты ({0})", accounts.size),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onEditProfile,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = tr("Изменить профиль"), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

data class SettingsHomeState(
    val profile: ProfileItem? = null,
    val devices: Int? = null,
    val avatarUpdating: Boolean = false,
    /** Мои аватарки (от новых к старым) для просмотра и скачивания. */
    val avatars: List<app.materialgram.feature.chat.data.MediaItem> = emptyList(),
    val error: String? = null,
)

class SettingsHomeViewModel(private val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(SettingsHomeState())
    val state: StateFlow<SettingsHomeState> = _state.asStateFlow()

    /** Реальный Telegram Premium текущего пользователя (обновляется из TDLib). */
    val ownPremium: StateFlow<Boolean?> = repository.ownPremium

    init {
        viewModelScope.launch {
            try {
                val profile = repository.loadProfile()
                _state.update { it.copy(profile = profile) }
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
        refreshAvatars()
        viewModelScope.launch {
            val count = repository.activeSessionsCount()
            _state.update { it.copy(devices = count) }
        }
    }

    fun setAvatar(path: String) {
        viewModelScope.launch {
            _state.update { it.copy(avatarUpdating = true) }
            try {
                val profile = repository.setProfilePhoto(path)
                _state.update { it.copy(profile = profile, avatarUpdating = false) }
                refreshAvatars()
            } catch (e: Exception) {
                _state.update { it.copy(avatarUpdating = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            } finally {
                java.io.File(path).delete()
            }
        }
    }

    fun deleteAvatar(item: app.materialgram.feature.chat.data.MediaItem? = null) {
        viewModelScope.launch {
            _state.update { it.copy(avatarUpdating = true) }
            try {
                if (item != null) repository.deleteProfilePhoto(item) else repository.deleteCurrentProfilePhoto()
                val history = repository.ownAvatarHistory()
                _state.update { st ->
                    st.copy(
                        avatars = history,
                        // Пустая история — аватарки нет; иначе показываем следующую по очереди.
                        profile = st.profile?.copy(avatarFileId = history.firstOrNull()?.fileId),
                        avatarUpdating = false,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(avatarUpdating = false, error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun openSupport(onResult: (Long) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(repository.openSupportChat())
            } catch (e: Exception) {
                _state.update { it.copy(error = e.toUserError(tr("Не удалось выполнить действие")).message) }
            }
        }
    }

    fun fileState(fileId: Int): Flow<FileState> = repository.fileState(fileId)

    fun download(fileId: Int, priority: Int = 8) = repository.download(fileId, priority)

    private fun refreshAvatars() {
        viewModelScope.launch {
            val list = runCatching { repository.ownAvatarHistory() }.getOrDefault(emptyList())
            _state.update { it.copy(avatars = list) }
        }
    }

    companion object {
        fun factory(repository: ChatRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsHomeViewModel(repository) }
        }
    }
}