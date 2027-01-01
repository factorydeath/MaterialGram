@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.materialgram.feature.profile.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.core.net.toUri

import app.materialgram.core.i18n.tr
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Videocam
import app.materialgram.core.ui.formatAnonymousPhone
import app.materialgram.feature.gift.data.CollectibleDetails
import app.materialgram.feature.gift.ui.CollectibleInfoDialog
import app.materialgram.feature.gift.ui.GiftDetailsFullDialog
import app.materialgram.feature.gift.ui.GiftMarketplaceSheet
import app.materialgram.feature.gift.ui.ProfileGiftGridCard
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.TextButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.ui.component.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateListOf
import app.materialgram.feature.gift.data.ProfileGiftUi
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.core.ui.component.CustomBannerImage
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.error.UiErrorReporter
import app.materialgram.core.ui.error.toUserError
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.core.ui.component.LocalOwnCustomBanner
import app.materialgram.core.ui.component.ProfileBanner
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.component.rememberMiniThumb
import app.materialgram.core.ui.glass.SystemBarsGlass
import app.materialgram.feature.account.data.AccountManager
import app.materialgram.feature.badge.ui.LocalMaterialGramBanners
import app.materialgram.feature.badge.ui.MaterialGramBadge
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MediaKind
import app.materialgram.feature.chat.data.MessageItem
import app.materialgram.feature.chat.data.ProfileDetails
import app.materialgram.feature.chat.data.ProfileKind
import app.materialgram.feature.chat.data.SimilarChatItem
import app.materialgram.feature.settings.AccountSwitcherSheet
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import app.materialgram.feature.chat.ui.saveToGallery

private enum class ProfileTab(val label: String) {
    MEDIA("Медиа"),
    FILES("Файлы"),
    MUSIC("Музыка"),
    LINKS("Ссылки"),
    GIFTS("Подарки"),
    DELETED("Удалённые"),
}

private val UrlRegex = Regex("""(https?://|t\.me/)\S+""", RegexOption.IGNORE_CASE)

private val MediaKinds = setOf(MediaKind.PHOTO, MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE)

private class ProfileAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onLeft: () -> Unit,
    onCall: (userId: Long, video: Boolean) -> Unit,
    /** Открыть управление группой/каналом (журнал, заявки, ссылки, медленный режим); null — недоступно. */
    onOpenAdmin: ((chatId: Long) -> Unit)? = null,
    /** Открыть чат по id (например, только что созданный секретный чат). */
    onOpenChatId: ((chatId: Long) -> Unit)? = null,
    settings: SettingsRepository? = null,
    accountManager: AccountManager? = null,
) {
    val state by viewModel.state.collectAsState()
    val chatPrefs = settings?.chatPrefs?.collectAsState()?.value
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Долгое нажатие на аватар: сразу сохранить текущую (самую новую) аватарку в галерею.
    val saveAvatar: () -> Unit = save@{
        val media = state.avatars.firstOrNull() ?: return@save
        scope.launch {
            val path = viewModel.fileState(media.fileId).first().path
            if (path == null) {
                viewModel.download(media.fileId, 32)
                Toast.makeText(context, tr("Фото ещё загружается, попробуйте позже"), Toast.LENGTH_SHORT).show()
            } else {
                val ok = saveToGallery(context, path, media.name, media.mimeType, media.kind)
                Toast.makeText(context, if (ok) tr("Сохранено в галерею") else tr("Не удалось сохранить"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    var tab by remember { mutableStateOf(ProfileTab.MEDIA) }
    var confirmLeave by remember { mutableStateOf(false) }
    var showDossier by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showImportMusic by remember { mutableStateOf(false) }
    var showSendGift by remember { mutableStateOf(false) }
    var showGiftMarket by remember { mutableStateOf(false) }
    var showEmojiStatus by remember { mutableStateOf(false) }
    var showAccentColors by remember { mutableStateOf(false) }
    var showPublicChats by remember { mutableStateOf(false) }
    var showAutoDelete by remember { mutableStateOf(false) }
    var showChatAutosave by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var renameCollectionId by remember { mutableStateOf<Int?>(null) }
    var deleteCollectionId by remember { mutableStateOf<Int?>(null) }
    var manageCollectionMode by remember { mutableStateOf<String?>(null) }
    var showReorderGifts by remember { mutableStateOf(false) }
    var showReorderCollections by remember { mutableStateOf(false) }
    var showAccounts by remember { mutableStateOf(false) }
    var selectedGiftId by remember { mutableStateOf<String?>(null) }
    var collectibleDetails by remember { mutableStateOf<CollectibleDetails?>(null) }
    var collectibleLoading by remember { mutableStateOf(false) }
    var collectibleError by remember { mutableStateOf<String?>(null) }
    var showCollectibleDialog by remember { mutableStateOf(false) }
    val openCollectible: (username: String?, phone: String?) -> Unit = { uname, phone ->
        showCollectibleDialog = true
        collectibleLoading = true
        collectibleError = null
        collectibleDetails = null
        scope.launch {
            runCatching {
                when {
                    uname != null -> viewModel.loadCollectibleUsername(uname)
                    phone != null -> viewModel.loadCollectiblePhone(phone)
                    else -> error(tr("Нет данных"))
                }
            }.onSuccess {
                collectibleDetails = it
                collectibleLoading = false
            }.onFailure { e ->
                collectibleError = e.message ?: tr("Не удалось загрузить информацию о коллекционном объекте")
                collectibleLoading = false
            }
        }
    }
    var photoViewer by remember { mutableStateOf<MediaItem?>(null) }
    var videoViewer by remember { mutableStateOf<MediaItem?>(null) }
    var showAvatars by remember { mutableStateOf(false) }
    var pendingVideo by remember { mutableStateOf(false) }
    var confirmCallVideo by remember { mutableStateOf<Boolean?>(null) }
    var confirmBlockUser by remember { mutableStateOf(false) }
    val callPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val userId = state.details?.id
        if (userId != null && result[Manifest.permission.RECORD_AUDIO] != false) onCall(userId, pendingVideo)
        else Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
    }
    val proceedCall: (Boolean) -> Unit = { video ->
        val userId = state.details?.id
        if (userId != null) {
            val needed = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (video) add(Manifest.permission.CAMERA)
            }.toTypedArray()
            if (needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
                onCall(userId, video)
            } else {
                pendingVideo = video
                callPermissions.launch(needed)
            }
        }
    }
    val startCall: (Boolean) -> Unit = { video ->
        if (chatPrefs?.confirmCalls == true) confirmCallVideo = video
        else proceedCall(video)
    }

    LaunchedEffect(state.left) { if (state.left) onLeft() }
    // Плеер общий для приложения: трек продолжает играть при выходе из профиля и смене экрана.
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val details = state.details
    // Ошибку первичной загрузки показываем прямо на экране с кнопкой «Повторить»,
    // ошибки действий — общим диалогом с подробностями.
    if (details != null) {
        ReportErrorEffect(
            error = state.error,
            onDismiss = viewModel::dismissError,
            title = tr("Не удалось выполнить действие"),
        )
    }
    val listState = rememberLazyListState()

    photoViewer?.let { opened ->
        val gallery = remember(state.shared) {
            state.shared.mapNotNull { it.media }.filter { it.kind == MediaKind.PHOTO && !it.locked }
        }
        val start = gallery.indexOfFirst { it.fileId == opened.fileId }
        app.materialgram.feature.chat.ui.PhotoViewer(
            items = if (start >= 0) gallery else listOf(opened),
            startIndex = start.coerceAtLeast(0),
            fileState = { viewModel.fileState(it) },
            download = { id, priority -> viewModel.download(id, priority) },
            onDismiss = { photoViewer = null },
        )
    }
    videoViewer?.let { opened ->
        ProfileVideoDialog(opened, viewModel) { videoViewer = null }
    }
    if (showAvatars && state.avatars.isNotEmpty()) {
        app.materialgram.feature.chat.ui.PhotoViewer(
            items = state.avatars,
            startIndex = 0,
            fileState = { viewModel.fileState(it) },
            download = { id, priority -> viewModel.download(id, priority) },
            onDismiss = { showAvatars = false },
            allowSave = true,
        )
    }

    SystemBarsGlass(Modifier.fillMaxSize()) {
        if (details == null) {
            if (state.loading) {
                LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
            } else {
                Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InlineErrorCard(
                        error = (state.error ?: tr("Не удалось загрузить профиль"))
                            .toUserError(tr("Не удалось загрузить профиль")),
                        onRetry = viewModel::reload,
                    )
                    OutlinedButton(onClick = onBack) { Text(tr("Назад")) }
                }
            }
        } else {
            val actions = actionsFor(
                details = details,
                context = context,
                onOpenChat = onOpenChat,
                onCall = startCall,
                onToggleMute = viewModel::toggleMute,
                onEdit = { showEdit = true },
                onGift = {
                    viewModel.loadAvailableGifts()
                    showSendGift = true
                },
                onEmojiStatus = if (details.isSelf) ({
                    viewModel.loadEmojiSets()
                    showEmojiStatus = true
                }) else null,
                onAddContact = if (details.kind == ProfileKind.USER && !details.isSelf && !details.isContact) ({
                    viewModel.addContact()
                }) else null,
                onAccentColor = if (details.isSelf) ({ showAccentColors = true }) else null,
                onPublicChats = if (details.isSelf) ({
                    viewModel.loadPublicChats()
                    showPublicChats = true
                }) else null,
                onSecretChat = if (details.kind == ProfileKind.USER && !details.isSelf && onOpenChatId != null) ({
                    viewModel.startSecretChat { id -> onOpenChatId(id) }
                }) else null,
                onAutoDelete = if (details.kind == ProfileKind.USER && !details.isSelf) ({
                    showAutoDelete = true
                }) else null,
                onToggleBlock = if (details.kind == ProfileKind.USER && !details.isSelf) ({
                    if (state.isBlocked) {
                        viewModel.setBlocked(false)
                        Toast.makeText(context, tr("Пользователь разблокирован"), Toast.LENGTH_SHORT).show()
                    } else {
                        confirmBlockUser = true
                    }
                }) else null,
                blocked = state.isBlocked,
                onAdmin = onOpenAdmin?.let { open -> { open(details.chatId) } },
                onShareOwn = if (details.isSelf) ({
                    scope.launch {
                        val url = viewModel.ownUserLink()
                        if (url == null) {
                            Toast.makeText(context, tr("Не удалось получить ссылку"), Toast.LENGTH_SHORT).show()
                        } else {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, url)
                            context.startActivity(Intent.createChooser(send, null))
                        }
                    }
                }) else null,
                onLeave = { confirmLeave = true },
            )
            val media = remember(state.shared) { state.shared.filter { it.media?.kind in MediaKinds } }
            val files = remember(state.shared) { state.shared.filter { it.media?.kind == MediaKind.DOCUMENT } }
            val profileTrackIds = remember(state.profileMusic) { state.profileMusic.map { it.fileId }.toSet() }
            // Полоска над вкладками показывает первый закреплённый трек профиля; во вкладке «Музыка» доступны все.
            val pinnedTrack = state.profileMusic.firstOrNull()
            val music = remember(state.shared, state.profileMusic) {
                (state.profileMusic + state.shared.mapNotNull { m -> m.media?.takeIf { it.kind == MediaKind.AUDIO } })
                    .distinctBy { it.fileId }
            }
            val links = remember(state.shared) { state.shared.filter { UrlRegex.containsMatchIn(it.text) } }
            val nftCount = remember(state.gifts) { state.gifts.count { it.isUpgraded } }
            val shownGifts = remember(state.gifts, state.onlyNftGifts) {
                if (state.onlyNftGifts) state.gifts.filter { it.isUpgraded } else state.gifts
            }
            val supportsGifts = details.kind == ProfileKind.USER || details.kind == ProfileKind.CHANNEL
            val visibleTabs = remember(supportsGifts) {
                ProfileTab.entries.filter { it != ProfileTab.GIFTS || supportsGifts }
            }

            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = topInset + 48.dp,
                    bottom = bottomInset + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item { ProfileHeader(details, viewModel, onAvatarClick = { if (state.avatars.isNotEmpty()) showAvatars = true }, onAvatarLongClick = saveAvatar) }
                if (details.isSelf && accountManager != null) {
                    item(key = "accounts") {
                        AccountSwitcherCard(
                            accountManager = accountManager,
                            onClick = { showAccounts = true },
                        )
                    }
                }
                item { ActionsGroup(actions) }
                if (pinnedTrack != null) {
                    item(key = "pinned-music") {
                        ProfileMusicStrip(pinnedTrack, viewModel, onOpenAll = { tab = ProfileTab.MUSIC })
                    }
                }
                item {
                    InfoGroup(
                        details = details,
                        context = context,
                        showId = chatPrefs?.showProfileIds ?: true,
                        onDossier = { viewModel.loadDossier(); showDossier = true },
                        onCollectibleUsername = { uname -> openCollectible(uname, null) },
                        onCollectiblePhone = { phone -> openCollectible(null, phone) },
                    )
                }
                item(key = "chat-autosave") {
                    val autosave = state.chatAutosave
                    SettingGroup {
                        item {
                            SettingRow(
                                title = tr("Автосохранение"),
                                subtitle = autosave?.let {
                                    listOf(
                                        if (it.photos) tr("Фото") else tr("Без фото"),
                                        if (it.videos) {
                                            val size = when {
                                                it.maxVideoFileSize <= 0L -> tr("без лимита")
                                                it.maxVideoFileSize % (1L shl 30) == 0L ->
                                                    tr("{0} ГБ", it.maxVideoFileSize / (1L shl 30))
                                                else -> tr("{0} МБ", it.maxVideoFileSize / (1024L * 1024L))
                                            }
                                            tr("Видео до {0}", size)
                                        } else tr("Без видео"),
                                    ).joinToString(" · ")
                                },
                                icon = Icons.Filled.Download,
                                onClick = { showChatAutosave = true },
                            )
                        }
                    }
                }
                val similar = state.similar
                if (!similar.isNullOrEmpty() && onOpenChatId != null &&
                    (details.kind == ProfileKind.GROUP || details.kind == ProfileKind.CHANNEL)
                ) {
                    item(key = "similar") {
                        SimilarChatsSection(
                            items = similar,
                            viewModel = viewModel,
                            onOpenChatId = onOpenChatId,
                        )
                    }
                }
                item { TabSwitcher(visibleTabs, tab) { tab = it } }
                when {
                        // Вкладка «Музыка» грузится отдельно (profileMusic), общий список её не блокирует.
                        state.sharedLoading && tab != ProfileTab.DELETED && tab != ProfileTab.GIFTS &&
                                tab != ProfileTab.MUSIC -> item(key = "loading") {
                            Box(Modifier.animateItem().fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                LoadingIndicator(Modifier.size(28.dp))
                            }
                        }
                        tab == ProfileTab.MEDIA -> {
                            if (media.isEmpty()) item(key = "empty") { EmptyHint(Modifier.animateItem()) }
                            items3(media) { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    row.forEach { message ->
                                        val item = message.media!!
                                        MediaThumb(
                                            item,
                                            viewModel,
                                            Modifier.weight(1f).aspectRatio(1f),
                                            onClick = { if (item.kind == MediaKind.PHOTO) photoViewer = item else videoViewer = item },
                                        )
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                        tab == ProfileTab.FILES -> {
                            if (files.isEmpty()) item(key = "empty") { EmptyHint(Modifier.animateItem()) }
                            files.forEach { message -> item(key = "f${message.id}") { Box(Modifier.animateItem()) { FileRow(message.media!!, context, viewModel) } } }
                        }
                        tab == ProfileTab.MUSIC -> {
                            if (details.isSelf) {
                                item(key = "music-import") {
                                    SettingGroup {
                                        item {
                                            SettingRow(
                                                title = "Добавить из канала или чата",
                                                subtitle = "Вставьте ссылку на канал, группу или пост",
                                                icon = Icons.Filled.Link,
                                                onClick = { showImportMusic = true },
                                            )
                                        }
                                    }
                                }
                            }
                            if (state.musicLoading) {
                                item(key = "music-loading") {
                                    Box(Modifier.animateItem().fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                        LoadingIndicator(Modifier.size(28.dp))
                                    }
                                }
                            } else if (music.isEmpty()) {
                                item(key = "empty") { EmptyHint(Modifier.animateItem()) }
                            }
                            music.forEach { track ->
                                val inProfile = track.fileId in profileTrackIds
                                item(key = "m${track.fileId}") {
                                    Box(Modifier.animateItem()) {
                                        MusicRow(
                                            media = track,
                                            queue = music,
                                            viewModel = viewModel,
                                            isSelfProfile = details.isSelf,
                                            canAddToProfile = !inProfile,
                                            canRemoveFromProfile = details.isSelf && inProfile,
                                            onAdd = {
                                                viewModel.addTrackToProfile(track) { ok, err ->
                                                    if (ok) {
                                                        Toast.makeText(context, tr("Добавлено в музыку профиля"), Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        UiErrorReporter.report(
                                                            (err ?: tr("Не удалось добавить трек")).toUserError(tr("Не удалось добавить трек")),
                                                        )
                                                    }
                                                }
                                            },
                                            onRemove = {
                                                viewModel.removeTrackFromProfile(track.fileId) { ok, err ->
                                                    if (ok) {
                                                        Toast.makeText(context, tr("Убрано из профиля"), Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        UiErrorReporter.report(
                                                            (err ?: tr("Не удалось удалить трек")).toUserError(tr("Не удалось удалить трек")),
                                                        )
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        tab == ProfileTab.LINKS -> {
                            if (links.isEmpty()) item(key = "empty") { EmptyHint(Modifier.animateItem()) }
                            links.forEach { message -> item(key = "l${message.id}") { Box(Modifier.animateItem()) { LinkRow(message, context) } } }
                        }
                        tab == ProfileTab.GIFTS -> {
                            item(key = "gift-send") {
                                SettingGroup {
                                    item {
                                        SettingRow(
                                            title = if (details.isSelf) "Отправить подарок себе" else "Отправить подарок",
                                            subtitle = "Выбрать подарок за Telegram Stars",
                                            icon = Icons.Filled.CardGiftcard,
                                            onClick = {
                                                viewModel.loadAvailableGifts()
                                                showSendGift = true
                                            },
                                        )
                                    }
                                    item {
                                        SettingRow(
                                            title = "Маркет подарков и NFT",
                                            subtitle = "Поиск по моделям, узорам, фонам и покупка с маркета",
                                            icon = Icons.Filled.Storefront,
                                            onClick = { showGiftMarket = true },
                                        )
                                    }
                                }
                            }
                            if (state.giftCollections.isNotEmpty() || state.gifts.size > 1 || details.isSelf) {
                                item(key = "gift-filters") {
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        FilterChip(
                                            modifier = Modifier.heightIn(min = 40.dp),
                                            selected = state.selectedGiftCollectionId == 0,
                                            onClick = { viewModel.selectGiftCollection(0) },
                                            label = {
                                                Text(
                                                    if (state.selectedGiftCollectionId == 0 && state.gifts.isNotEmpty()) {
                                                        tr("Все ({0})", state.gifts.size)
                                                    } else {
                                                        tr("Все")
                                                    },
                                                )
                                            },
                                        )
                                        state.giftCollections.forEach { col ->
                                            FilterChip(
                                                modifier = Modifier.heightIn(min = 40.dp),
                                                selected = state.selectedGiftCollectionId == col.id,
                                                onClick = { viewModel.selectGiftCollection(col.id) },
                                                label = { Text("${col.name} (${col.giftCount})") },
                                            )
                                        }
                                        FilterChip(
                                            modifier = Modifier.heightIn(min = 40.dp),
                                            selected = state.sortGiftsByPrice,
                                            onClick = { viewModel.toggleGiftSortByPrice() },
                                            label = { Text("Сначала дорогие") },
                                        )
                                        if (nftCount > 0) {
                                            FilterChip(
                                                modifier = Modifier.heightIn(min = 40.dp),
                                                selected = state.onlyNftGifts,
                                                onClick = { viewModel.toggleOnlyNftGifts() },
                                                label = { Text("Только NFT ($nftCount)") },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                                                },
                                            )
                                        }
                                        if (details.isSelf) {
                                            FilterChip(
                                                modifier = Modifier.heightIn(min = 40.dp),
                                                selected = false,
                                                onClick = { showCreateCollection = true },
                                                label = { Text(tr("+ Коллекция")) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            if (details.isSelf &&
                                (state.selectedGiftCollectionId != 0 || state.giftCollections.size > 1)
                            ) {
                                item(key = "gift-collection-actions") {
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (state.selectedGiftCollectionId != 0) {
                                            TextButton(onClick = { renameCollectionId = state.selectedGiftCollectionId }) {
                                                Text(tr("Переименовать"))
                                            }
                                            TextButton(onClick = { manageCollectionMode = "add" }) {
                                                Text(tr("Добавить подарки"))
                                            }
                                            TextButton(onClick = { manageCollectionMode = "remove" }) {
                                                Text(tr("Убрать подарки"))
                                            }
                                            TextButton(onClick = { showReorderGifts = true }) {
                                                Text(tr("Порядок подарков"))
                                            }
                                            TextButton(onClick = { deleteCollectionId = state.selectedGiftCollectionId }) {
                                                Text(tr("Удалить"), color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        if (state.giftCollections.size > 1) {
                                            TextButton(onClick = { showReorderCollections = true }) {
                                                Text(tr("Порядок коллекций"))
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.giftsLoading) {
                                item(key = "gifts-loading") {
                                    Box(Modifier.animateItem().fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                        LoadingIndicator(Modifier.size(28.dp))
                                    }
                                }
                            } else if (state.giftsError != null && state.gifts.isEmpty()) {
                                item(key = "gifts-error") {
                                    InlineErrorCard(
                                        error = state.giftsError.orEmpty().toUserError(tr("Не удалось загрузить подарки")),
                                        onRetry = { viewModel.loadGifts() },
                                        modifier = Modifier.animateItem().padding(24.dp),
                                    )
                                }
                            } else if (shownGifts.isEmpty()) {
                                item(key = "empty-gifts") {
                                    EmptyHint(
                                        Modifier.animateItem(),
                                        title = if (state.onlyNftGifts) "Нет NFT-подарков" else "Пока ничего нет",
                                    )
                                }
                            } else {
                                val giftRows = shownGifts.chunked(3)
                                items(giftRows.size, key = { "gr$it" }, contentType = { "gift-row" }) { rowIdx ->
                                    val row = giftRows[rowIdx]
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { gift ->
                                            ProfileGiftGridCard(
                                                gift = gift,
                                                fileState = viewModel::fileState,
                                                download = viewModel::download,
                                                modifier = Modifier.weight(1f),
                                                onClick = { selectedGiftId = gift.receivedGiftId },
                                            )
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (state.deleted.isEmpty()) item(key = "empty") { EmptyHint(Modifier.animateItem()) }
                            else item(key = "deleted") { Box(Modifier.animateItem()) { DeletedGroup(state.deleted) } }
                        }
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(top = topInset, start = 4.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
        }
    }

    if (showAccounts && accountManager != null) {
        AccountSwitcherSheet(
            accountManager = accountManager,
            fileState = viewModel.chatRepository::fileState,
            onDismiss = { showAccounts = false },
        )
    }

    if (showEdit) {
        state.details?.let { EditChatDialog(it, viewModel) { showEdit = false } }
    }

    if (showDossier) {
        DossierSheet(viewModel, onDismiss = { showDossier = false })
    }

    if (showImportMusic) {
        ImportMusicDialog(
            busy = state.importingMusic,
            onImport = { link ->
                scope.launch {
                    try {
                        val res = viewModel.importMusicFromLink(link)
                        val msg = if (res.added > 0) {
                            tr("Добавлено треков: {0} ({1})", res.added, res.sourceTitle)
                        } else {
                            tr("Новых треков не найдено — возможно, они уже в профиле")
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        showImportMusic = false
                    } catch (e: Exception) {
                        // Диалог импорта остаётся открытым: пользователь видит причину и может повторить.
                        UiErrorReporter.report(e, tr("Не удалось импортировать музыку"))
                    }
                }
            },
            onDismiss = { showImportMusic = false },
        )
    }

    if (showSendGift) {
        app.materialgram.feature.gift.ui.SendGiftSheet(
            recipientTitle = state.details?.title.orEmpty(),
            catalog = state.availableGifts,
            loading = state.catalogLoading,
            sending = state.sendingGift,
            chatRepository = viewModel.chatRepository,
            giftRepository = viewModel.giftRepository,
            onRetry = { viewModel.loadAvailableGifts() },
            error = state.catalogError?.toUserError(tr("Не удалось загрузить доступные подарки")),
            onSend = { gift, note, hideName, payUpgrade ->
                scope.launch {
                    try {
                        viewModel.sendGift(gift.id, note, hideName, payUpgrade)
                        Toast.makeText(context, tr("Подарок отправлен"), Toast.LENGTH_SHORT).show()
                        showSendGift = false
                    } catch (e: Exception) {
                        UiErrorReporter.report(e, tr("Не удалось отправить подарок"))
                    }
                }
            },
            onDismiss = { showSendGift = false },
        )
    }

    if (showChatAutosave) {
        val current = state.chatAutosave
        var photos by remember(current) { mutableStateOf(current?.photos ?: true) }
        var videos by remember(current) { mutableStateOf(current?.videos ?: true) }
        var maxSize by remember(current) { mutableLongStateOf(current?.maxVideoFileSize ?: 0L) }
        val presets = listOf(0L, 100L shl 20, 500L shl 20, 1L shl 30, 2L shl 30)
        AppDialog(
            onDismissRequest = { showChatAutosave = false },
            title = { Text(tr("Автосохранение в этом чате")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tr("Сохранять фото"))
                        Switch(checked = photos, onCheckedChange = { photos = it })
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tr("Сохранять видео"))
                        Switch(checked = videos, onCheckedChange = { videos = it })
                    }
                    Text(tr("Макс. размер видео"), style = MaterialTheme.typography.labelMedium)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = maxSize == preset,
                                onClick = { maxSize = preset },
                                label = {
                                    Text(
                                        when {
                                            preset <= 0L -> tr("без лимита")
                                            preset % (1L shl 30) == 0L -> tr("{0} ГБ", preset / (1L shl 30))
                                            else -> tr("{0} МБ", preset / (1024L * 1024L))
                                        },
                                    )
                                },
                            )
                        }
                    }
                    Text(
                        tr("Настройка применяется только к этому чату и сохраняется в Telegram."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Сохранить"),
                    onClick = {
                        viewModel.setChatAutosave(photos, videos, maxSize)
                        showChatAutosave = false
                    },
                    enabled = current != null,
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showChatAutosave = false }, primary = false) },
        )
    }

    if (showCreateCollection) {
        var name by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { showCreateCollection = false },
            title = { Text(tr("Новая коллекция подарков")) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 64) name = it },
                    label = { Text(tr("Название коллекции")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Создать"),
                    onClick = {
                        viewModel.createGiftCollection(name)
                        showCreateCollection = false
                    },
                    enabled = name.isNotBlank(),
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showCreateCollection = false }, primary = false) },
        )
    }

    renameCollectionId?.let { colId ->
        val col = state.giftCollections.firstOrNull { it.id == colId }
        var name by remember(colId) { mutableStateOf(col?.name.orEmpty()) }
        AppDialog(
            onDismissRequest = { renameCollectionId = null },
            title = { Text(tr("Переименовать коллекцию")) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 64) name = it },
                    label = { Text(tr("Название коллекции")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Сохранить"),
                    onClick = {
                        viewModel.renameGiftCollection(colId, name)
                        renameCollectionId = null
                    },
                    enabled = name.isNotBlank(),
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { renameCollectionId = null }, primary = false) },
        )
    }

    deleteCollectionId?.let { colId ->
        val col = state.giftCollections.firstOrNull { it.id == colId }
        AppDialog(
            onDismissRequest = { deleteCollectionId = null },
            title = { Text(tr("Удалить коллекцию")) },
            text = {
                Text(
                    tr("Коллекция «{0}» будет удалена. Сами подарки останутся в профиле.", col?.name.orEmpty()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Удалить"),
                    destructive = true,
                    onClick = {
                        viewModel.deleteGiftCollection(colId)
                        deleteCollectionId = null
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { deleteCollectionId = null }, primary = false) },
        )
    }

    val manageMode = manageCollectionMode
    if (manageMode != null && state.selectedGiftCollectionId != 0) {
        val colId = state.selectedGiftCollectionId
        val col = state.giftCollections.firstOrNull { it.id == colId }
        val allGifts by produceState<List<ProfileGiftUi>>(emptyList(), colId) {
            value = runCatching { viewModel.loadAllGiftsForCollections() }.getOrDefault(emptyList())
        }
        val candidates = remember(allGifts, manageMode, colId) {
            allGifts.filter { if (manageMode == "add") colId !in it.collectionIds else colId in it.collectionIds }
        }
        var checked by remember(manageMode, colId) { mutableStateOf<Set<String>>(emptySet()) }
        AppDialog(
            onDismissRequest = { manageCollectionMode = null },
            title = {
                Text(
                    if (manageMode == "add") tr("Добавить в «{0}»", col?.name.orEmpty())
                    else tr("Убрать из «{0}»", col?.name.orEmpty()),
                )
            },
            text = {
                if (allGifts.isEmpty()) {
                    Text(tr("Загрузка подарков…"), style = MaterialTheme.typography.bodyMedium)
                } else if (candidates.isEmpty()) {
                    Text(
                        if (manageMode == "add") tr("Все подарки уже в этой коллекции")
                        else tr("В коллекции пока нет подарков"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    LazyColumn(Modifier.fillMaxWidth().height(300.dp)) {
                        items(candidates, key = { it.receivedGiftId }) { gift ->
                            val isChecked = gift.receivedGiftId in checked
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        checked = if (isChecked) checked - gift.receivedGiftId else checked + gift.receivedGiftId
                                    }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { on ->
                                        checked = if (on) checked + gift.receivedGiftId else checked - gift.receivedGiftId
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(gift.title.ifBlank { tr("Подарок") }, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    Text(
                                        if (gift.isUpgraded && gift.number > 0) "#${gift.number}"
                                        else tr("⭐ {0}", if (gift.isUpgraded) gift.title else gift.starCount.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = if (manageMode == "add") tr("Добавить") else tr("Убрать"),
                    enabled = checked.isNotEmpty(),
                    onClick = {
                        if (manageMode == "add") viewModel.addGiftsToCollection(colId, checked.toList())
                        else viewModel.removeGiftsFromCollection(colId, checked.toList())
                        manageCollectionMode = null
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { manageCollectionMode = null }, primary = false) },
        )
    }

    if (showReorderGifts && state.selectedGiftCollectionId != 0) {
        val colId = state.selectedGiftCollectionId
        val loaded by produceState<List<ProfileGiftUi>>(emptyList(), colId) {
            value = runCatching { viewModel.loadCollectionGiftsInOrder(colId) }.getOrDefault(emptyList())
        }
        val ordered = remember(loaded) { mutableStateListOf<ProfileGiftUi>().apply { addAll(loaded) } }
        AppDialog(
            onDismissRequest = { showReorderGifts = false },
            title = { Text(tr("Порядок подарков в коллекции")) },
            text = {
                if (loaded.isEmpty()) {
                    Text(tr("Загрузка подарков…"), style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(Modifier.fillMaxWidth().height(320.dp)) {
                        items(ordered.size, key = { ordered[it].receivedGiftId }) { pos ->
                            val gift = ordered[pos]
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    gift.title.ifBlank { tr("Подарок") } +
                                        if (gift.isUpgraded && gift.number > 0) " #${gift.number}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    enabled = pos > 0,
                                    onClick = {
                                        val item = ordered.removeAt(pos)
                                        ordered.add(pos - 1, item)
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Выше")) }
                                IconButton(
                                    enabled = pos < ordered.lastIndex,
                                    onClick = {
                                        val item = ordered.removeAt(pos)
                                        ordered.add(pos + 1, item)
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Ниже")) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Сохранить"),
                    enabled = ordered.isNotEmpty(),
                    onClick = {
                        viewModel.reorderGiftsInCollection(colId, ordered.map { it.receivedGiftId })
                        showReorderGifts = false
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showReorderGifts = false }, primary = false) },
        )
    }

    if (showReorderCollections && state.giftCollections.size > 1) {
        val ordered = remember(state.giftCollections) {
            mutableStateListOf<app.materialgram.feature.gift.data.GiftCollectionUi>().apply { addAll(state.giftCollections) }
        }
        AppDialog(
            onDismissRequest = { showReorderCollections = false },
            title = { Text(tr("Порядок коллекций")) },
            text = {
                LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                    items(ordered.size, key = { ordered[it].id }) { pos ->
                        val col = ordered[pos]
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                col.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                enabled = pos > 0,
                                onClick = {
                                    val item = ordered.removeAt(pos)
                                    ordered.add(pos - 1, item)
                                },
                                modifier = Modifier.size(36.dp),
                            ) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Выше")) }
                            IconButton(
                                enabled = pos < ordered.lastIndex,
                                onClick = {
                                    val item = ordered.removeAt(pos)
                                    ordered.add(pos + 1, item)
                                },
                                modifier = Modifier.size(36.dp),
                            ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Ниже")) }
                        }
                    }
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Сохранить"),
                    onClick = {
                        viewModel.reorderGiftCollections(ordered.map { it.id })
                        showReorderCollections = false
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { showReorderCollections = false }, primary = false) },
        )
    }

    val selectedGift = state.gifts.firstOrNull { it.receivedGiftId == selectedGiftId }
    selectedGift?.let { gift ->
        val pinnedIds = remember(state.gifts) { state.gifts.filter { it.isPinned }.map { it.receivedGiftId } }
        GiftDetailsFullDialog(
            profileGift = gift,
            canManage = state.details?.isSelf == true || state.details?.canEdit == true,
            isSelf = state.details?.isSelf == true,
            ownerChatId = state.details?.chatId ?: 0L,
            pinnedIds = pinnedIds,
            giftRepository = viewModel.giftRepository,
            chatRepository = viewModel.chatRepository,
            onMutated = { viewModel.loadGifts(); viewModel.reload() },
            onDismiss = { selectedGiftId = null },
        )
    }

    if (showGiftMarket) {
        GiftMarketplaceSheet(
            giftRepository = viewModel.giftRepository,
            chatRepository = viewModel.chatRepository,
            defaultRecipientChatId = state.details?.chatId,
            onDismiss = {
                showGiftMarket = false
                viewModel.loadGifts()
            },
        )
    }

    if (showCollectibleDialog) {
        CollectibleInfoDialog(
            details = collectibleDetails,
            loading = collectibleLoading,
            error = collectibleError,
            onDismiss = { showCollectibleDialog = false },
        )
    }

    if (confirmLeave) {
        val title = state.details?.title.orEmpty()
        AppDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(tr("Покинуть «{0}»?", title)) },
            text = { Text("Вы перестанете получать сообщения из этого чата.") },
            confirmButton = {
                DialogActionButton(text = "Покинуть", destructive = true, onClick = {
                    confirmLeave = false
                    viewModel.leave()
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmLeave = false }, primary = false) },
        )
    }

    if (showEmojiStatus) {
        val emojis = remember(state.emojiSets) {
            state.emojiSets.flatMap { it.stickers }.filter { it.customEmojiId != 0L }
        }
        AppDialog(
            onDismissRequest = { showEmojiStatus = false },
            title = { Text("Эмодзи-статус") },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (emojis.isEmpty()) {
                        Text(
                            "Установите набор премиум-эмодзи, чтобы выбрать статус.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        emojis.chunked(5).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { st ->
                                    Surface(
                                        onClick = {
                                            showEmojiStatus = false
                                            viewModel.setOwnEmojiStatus(st.customEmojiId)
                                        },
                                        modifier = Modifier.weight(1f).aspectRatio(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
                                            app.materialgram.feature.chat.ui.CustomEmojiView(
                                                id = st.customEmojiId,
                                                customEmoji = viewModel::customEmoji,
                                                fileState = viewModel::fileState,
                                                download = viewModel::download,
                                                animated = false,
                                                allowVideo = false,
                                                fallbackSize = 22.sp,
                                            )
                                        }
                                    }
                                }
                                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DialogActionButton(text = "Убрать", destructive = true, onClick = {
                    showEmojiStatus = false
                    viewModel.setOwnEmojiStatus(null)
                })
            },
            dismissButton = { DialogActionButton(text = "Закрыть", onClick = { showEmojiStatus = false }, primary = false) },
        )
    }

    if (showAccentColors) {
        val accentColors by viewModel.chatRepository.profileAccentColors.collectAsState()
        AppDialog(
            onDismissRequest = { showAccentColors = false },
            title = { Text("Цвет профиля") },
            text = {
                if (accentColors.isEmpty()) {
                    Text(
                        "Цвета профиля ещё загружаются. Попробуйте открыть экран позже.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accentColors.chunked(4).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { accent ->
                                    val palette = accent.darkThemeColors.paletteColors
                                    val selected = state.details?.profileAccentColorId == accent.id
                                    Surface(
                                        onClick = {
                                            showAccentColors = false
                                            viewModel.setProfileAccentColor(accent.id)
                                        },
                                        modifier = Modifier.weight(1f).aspectRatio(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (palette.isNotEmpty()) Color(palette.first()) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DialogActionButton(text = "Сбросить", onClick = {
                    showAccentColors = false
                    viewModel.setProfileAccentColor(-1)
                })
            },
            dismissButton = { DialogActionButton(text = "Закрыть", onClick = { showAccentColors = false }, primary = false) },
        )
    }

    if (showPublicChats) {
        val chats = state.publicChats
        AppDialog(
            onDismissRequest = { showPublicChats = false },
            title = { Text("Мои каналы") },
            text = {
                when {
                    state.publicChatsLoading && chats == null -> Box(
                        Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) { LoadingIndicator(Modifier.size(28.dp)) }
                    chats.isNullOrEmpty() -> Text(
                        "У вас пока нет публичных каналов и групп.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        chats.forEach { chat ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showPublicChats = false
                                        onOpenChatId?.invoke(chat.chatId)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FileAvatar(
                                    title = chat.title,
                                    fileId = chat.photoFileId,
                                    fileState = viewModel::fileState,
                                    size = 36.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    chat.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { DialogActionButton(text = "Закрыть", onClick = { showPublicChats = false }) },
        )
    }

    if (showAutoDelete) {
        val periods = listOf(0 to "Выкл", 86_400 to "1 день", 604_800 to "1 неделя", 2_592_000 to "1 месяц")
        AppDialog(
            onDismissRequest = { showAutoDelete = false },
            title = { Text("Автоудаление сообщений") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    periods.forEach { (sec, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showAutoDelete = false
                                    viewModel.setAutoDelete(sec) {
                                        Toast.makeText(context, tr("Таймер обновлён"), Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { showAutoDelete = false }, primary = false) },
        )
    }

    confirmCallVideo?.let { video ->
        AppDialog(
            onDismissRequest = { confirmCallVideo = null },
            icon = { Icon(if (video) Icons.Filled.Videocam else Icons.Filled.Call, contentDescription = null) },
            title = { Text(if (video) "Начать видеозвонок?" else "Позвонить?") },
            text = { Text(tr("Вы собираетесь позвонить собеседнику «{0}».", details?.title.orEmpty())) },
            confirmButton = {
                DialogActionButton(text = if (video) "Видеозвонок" else "Позвонить", onClick = {
                    confirmCallVideo = null
                    proceedCall(video)
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmCallVideo = null }, primary = false) },
        )
    }

    if (confirmBlockUser) {
        AppDialog(
            onDismissRequest = { confirmBlockUser = false },
            icon = { Icon(Icons.Filled.Block, contentDescription = null) },
            title = { Text("Заблокировать пользователя?") },
            text = { Text(tr("Пользователь «{0}» не сможет писать вам сообщения и звонить.", details?.title.orEmpty())) },
            confirmButton = {
                DialogActionButton(text = "Заблокировать", destructive = true, onClick = {
                    confirmBlockUser = false
                    viewModel.setBlocked(true)
                    Toast.makeText(context, tr("Пользователь заблокирован"), Toast.LENGTH_SHORT).show()
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmBlockUser = false }, primary = false) },
        )
    }
}

/** Раскладывает список по три элемента в строку для сетки медиа внутри общего LazyColumn. */
private fun androidx.compose.foundation.lazy.LazyListScope.items3(
    list: List<MessageItem>,
    row: @Composable (List<MessageItem>) -> Unit,
) {
    val rows = list.chunked(3)
    rows.forEach { chunk -> item(key = "m${chunk.first().id}") { Box(Modifier.animateItem()) { row(chunk) } } }
}

private fun actionsFor(
    details: ProfileDetails,
    context: Context,
    onOpenChat: () -> Unit,
    onCall: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onEdit: () -> Unit,
    onGift: () -> Unit,
    onEmojiStatus: (() -> Unit)? = null,
    onAccentColor: (() -> Unit)? = null,
    onPublicChats: (() -> Unit)? = null,
    onAddContact: (() -> Unit)? = null,
    onSecretChat: (() -> Unit)? = null,
    onAutoDelete: (() -> Unit)? = null,
    onToggleBlock: (() -> Unit)? = null,
    blocked: Boolean = false,
    onAdmin: (() -> Unit)? = null,
    onShareOwn: (() -> Unit)? = null,
    onLeave: () -> Unit,
): List<ProfileAction> {
    val edit = ProfileAction(Icons.Filled.Edit, tr("Изменить"), onEdit)
    val gift = ProfileAction(Icons.Filled.CardGiftcard, tr("Подарок"), onGift)
    val manage = if (onAdmin != null && details.canEdit) {
        listOf(ProfileAction(Icons.Filled.AdminPanelSettings, tr("Управление"), onAdmin))
    } else emptyList()
    val dial = {
        val phone = details.phone
        if (phone == null) {
            Toast.makeText(context, tr("Номер телефона скрыт"), Toast.LENGTH_SHORT).show()
        } else {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, tr("Нет приложения для звонков"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val sound = ProfileAction(
        if (details.muted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
        "Звук",
        onToggleMute,
    )
    val share = {
        details.link?.let { link ->
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "https://$link")
            context.startActivity(Intent.createChooser(send, null))
        } ?: Toast.makeText(context, tr("У канала нет публичной ссылки"), Toast.LENGTH_SHORT).show()
    }
    return when (details.kind) {
        ProfileKind.USER, ProfileKind.BOT -> if (details.isSelf) listOf(
            ProfileAction(Icons.Filled.Bookmark, tr("Избранное"), onOpenChat),
            gift,
            edit,
        ) + (if (onEmojiStatus != null) listOf(ProfileAction(Icons.Filled.EmojiEmotions, tr("Статус"), onEmojiStatus)) else emptyList()) +
            (if (onAccentColor != null) listOf(ProfileAction(Icons.Filled.Palette, tr("Цвет профиля"), onAccentColor)) else emptyList()) +
            (if (onPublicChats != null) listOf(ProfileAction(Icons.Filled.Campaign, tr("Мои каналы"), onPublicChats)) else emptyList()) +
            (if (onShareOwn != null) listOf(ProfileAction(Icons.Filled.Share, tr("Ссылка"), onShareOwn)) else emptyList())
        else listOf(
            ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onOpenChat),
            ProfileAction(Icons.Filled.Call, tr("Звонок")) { if (details.kind == ProfileKind.BOT) dial() else onCall(false) },
            ProfileAction(Icons.Filled.Videocam, tr("Видео")) { if (details.kind == ProfileKind.BOT) dial() else onCall(true) },
            sound,
        ) + (if (details.kind == ProfileKind.USER) listOf(gift) else emptyList()) +
            (if (onAddContact != null) listOf(ProfileAction(Icons.Filled.PersonAdd, tr("Добавить в контакты"), onAddContact)) else emptyList()) +
            (if (onSecretChat != null) listOf(ProfileAction(Icons.Filled.Lock, tr("Секрет"), onSecretChat)) else emptyList()) +
            (if (onAutoDelete != null) listOf(ProfileAction(Icons.Filled.Schedule, tr("Таймер"), onAutoDelete)) else emptyList()) +
            (if (onToggleBlock != null) listOf(ProfileAction(Icons.Filled.Block, tr(if (blocked) "Разблокировать" else "Заблокировать"), onToggleBlock)) else emptyList()) +
            (if (details.canEdit) listOf(edit) else emptyList())
        ProfileKind.GROUP -> listOf(
            ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onOpenChat),
            sound,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), onLeave)
        ProfileKind.CHANNEL -> listOf(
            sound,
            ProfileAction(Icons.Filled.Share, tr("Ссылка"), share),
            gift,
        ) + (if (details.canEdit) listOf(edit) else emptyList()) + manage +
                ProfileAction(Icons.AutoMirrored.Filled.ExitToApp, tr("Покинуть"), onLeave)
        ProfileKind.OTHER -> listOf(ProfileAction(Icons.Filled.ChatBubble, tr("Чат"), onOpenChat))
    }
}

@Composable
private fun ProfileHeader(
    details: ProfileDetails,
    viewModel: ProfileViewModel,
    onAvatarClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clipToBounds()
            .animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val banner = if (details.kind == ProfileKind.USER) LocalMaterialGramBanners.current[details.id] else null
        val custom = LocalOwnCustomBanner.current?.takeIf { details.kind == ProfileKind.USER && it.userId == details.id }
        if (banner != null || custom != null) {
            // Баннер видят только пользователи MaterialGram; аватар наполовину заходит на него.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                if (custom != null) {
                    CustomBannerImage(custom.version, Modifier.fillMaxWidth().height(116.dp))
                } else if (banner != null) {
                    ProfileBanner(banner, Modifier.fillMaxWidth().height(116.dp))
                }
                Box(
                    Modifier.padding(top = 72.dp),
                ) {
                    FileAvatar(
                        title = details.title,
                        fileId = details.avatarFileId,
                        fileState = viewModel::fileState,
                        modifier = Modifier.combinedClickable(
                            onClickLabel = "Открыть аватар",
                            onLongClickLabel = "Сохранить аватар",
                            onLongClick = onAvatarLongClick,
                            onClick = onAvatarClick,
                        ),
                        size = 84.dp,
                        borderWidth = 3.dp,
                        borderColor = MaterialTheme.colorScheme.surface,
                    )
                }
            }
        } else {
            Box(
                Modifier,
                contentAlignment = Alignment.Center,
            ) {
                FileAvatar(
                    title = details.title,
                    fileId = details.avatarFileId,
                    fileState = viewModel::fileState,
                    modifier = Modifier.combinedClickable(
                        onClickLabel = "Открыть аватар",
                        onLongClickLabel = "Сохранить аватар",
                        onLongClick = onAvatarLongClick,
                        onClick = onAvatarClick,
                    ),
                    size = 88.dp,
                    shape = CircleShape,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(
                details.title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (details.emojiStatusId != 0L) {
                Spacer(Modifier.width(5.dp))
                Box(Modifier.size(18.dp)) {
                    app.materialgram.feature.chat.ui.CustomEmojiView(
                        id = details.emojiStatusId,
                        customEmoji = viewModel::customEmoji,
                        fileState = viewModel::fileState,
                        download = viewModel::download,
                        animated = rememberDeviceTier() != DeviceTier.Low,
                        allowVideo = false,
                        fallbackSize = 15.sp,
                    )
                }
            }
            MaterialGramBadge(details.chatId, Modifier.padding(start = 6.dp), size = 18.dp)
        }
        // Статус («в сети», «был(а) недавно») плавно сменяется без скачка.
        Crossfade(details.subtitle, label = "subtitle") { subtitle ->
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Быстрый переход к списку аккаунтов из собственного профиля. */
@Composable
private fun AccountSwitcherCard(
    accountManager: AccountManager,
    onClick: () -> Unit,
) {
    val accounts by accountManager.accounts.collectAsState()
    val activeId by accountManager.activeAccountId.collectAsState()
    val active = accounts.firstOrNull { it.id == activeId }
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tr("Аккаунты ({0})", accounts.size),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    active?.name?.takeIf { it.isNotBlank() } ?: tr("Аккаунт"),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
            )
        }
    }
}

/** Действия профиля: ряд тональных плиток с иконкой и подписью; опасное действие — в errorContainer. */
@Composable
private fun ActionsGroup(actions: List<ProfileAction>) {
    val scheme = MaterialTheme.colorScheme
    val scroll = actions.size > 4
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (scroll) it.horizontalScroll(rememberScrollState()) else it },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.forEach { action ->
            val danger = action.label == tr("Покинуть") || action.label == tr("Заблокировать")
            Surface(
                onClick = action.onClick,
                modifier = (if (scroll) Modifier.widthIn(min = 84.dp, max = 132.dp) else Modifier.weight(1f)).heightIn(min = 64.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (danger) scheme.errorContainer else scheme.surfaceContainerHigh,
                contentColor = if (danger) scheme.onErrorContainer else scheme.onSurface,
            ) {
                Column(
                    Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        action.icon,
                        contentDescription = null,
                        tint = if (danger) scheme.error else scheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        action.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoGroup(
    details: ProfileDetails,
    context: Context,
    showId: Boolean = true,
    onDossier: () -> Unit,
    onCollectibleUsername: (String) -> Unit = {},
    onCollectiblePhone: (String) -> Unit = {},
) {
    val isUser = details.kind == ProfileKind.USER || details.kind == ProfileKind.BOT
    val hideOwn = details.isSelf && app.materialgram.core.ui.rememberOwnContactsHidden()
    val others = if (hideOwn) "" else details.otherUsernames.joinToString(", ") { "@$it" }
    val rows = buildList {
        if (details.description.isNotEmpty()) {
            add(InfoRowData(details.description, if (isUser) "О себе" else "Описание", null, null))
        }
        if (isUser) {
            details.rating?.let { r ->
                val label = buildString {
                    append(tr("Рейтинг · уровень {0}", r.level))
                    if (r.maximumLevelReached) {
                        append(tr(" · максимум"))
                    } else if (r.nextLevelRating > r.rating) {
                        append(tr(" · до следующего {0}", formatStars(r.nextLevelRating - r.rating)))
                    }
                }
                add(InfoRowData(formatStars(r.rating), label, Icons.Filled.Star, null))
            }
        }
        details.phone?.let { phone ->
            if (hideOwn) {
                add(InfoRowData(app.materialgram.core.ui.OWN_PHONE_MASK, "Телефон", null, null))
            } else if (!details.isAnonymousPhone) {
                add(
                    InfoRowData(
                        phone,
                        "Телефон",
                        null,
                        { copyText(context, phone) },
                        copyValue = phone,
                    ),
                )
            }
        }
        if (isUser) {
            details.username?.let { u ->
                val isColl = u in details.collectibleUsernames
                val label = buildString {
                    append(tr("Имя пользователя"))
                    if (others.isNotEmpty()) append(tr(" · также {0}", others))
                }
                if (hideOwn) add(InfoRowData(app.materialgram.core.ui.OWN_USERNAME_MASK, label, null, null))
                else if (!isColl) add(
                    InfoRowData(
                        "@$u",
                        label,
                        Icons.Filled.QrCode2,
                        { copyText(context, "@$u") },
                        copyValue = "@$u",
                        qrLink = "https://t.me/$u",
                    ),
                )
            }
        } else {
            details.link?.let { l ->
                val label = tr("Ссылка-приглашение") + if (others.isNotEmpty()) tr(" · также {0}", others) else ""
                add(InfoRowData(l, label, Icons.Filled.QrCode2, { copyText(context, l) }, copyValue = l, qrLink = fullLink(l)))
            }
        }
        if (showId) {
            add(
                InfoRowData(
                    details.id.toString(),
                    "ID",
                    null,
                    { copyText(context, details.id.toString()) },
                    copyValue = details.id.toString(),
                ),
            )
        }
        if (details.kind == ProfileKind.USER) {
            add(InfoRowData("Досье", "Всё, что известно клиенту об этом контакте", null, onDossier))
        }
    }
    val collectibleAssets = buildList {
        if (!hideOwn) {
            details.phone?.takeIf { details.isAnonymousPhone }?.let { phone ->
                add(
                    CollectibleAsset(
                        value = formatAnonymousPhone(phone),
                        subtitle = tr("Анонимный номер · NFT из Fragment"),
                        isPhone = true,
                        onClick = { onCollectiblePhone(phone) },
                        copyValue = phone,
                    ),
                )
            }
            val names = buildList {
                details.username?.takeIf { it in details.collectibleUsernames }?.let(::add)
                addAll(details.collectibleUsernames.filter { it != details.username })
            }.distinct()
            names.forEach { name ->
                add(
                    CollectibleAsset(
                        value = "@$name",
                        subtitle = tr("Коллекционное имя · NFT из Fragment"),
                        isPhone = false,
                        onClick = { onCollectibleUsername(name) },
                        copyValue = "@$name",
                    ),
                )
            }
        }
    }
    // Appear кладёт содержимое в Box, поэтому несколько групп нужно явно сложить в Column,
    // иначе строки профиля и карточка коллекционных активов рисуются друг поверх друга.
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(if (isUser) "О пользователе" else "Информация")
        InfoRows(rows, context, details.title)
        if (collectibleAssets.isNotEmpty()) {
            SectionLabel(tr("Коллекционные активы"))
            CollectibleAssetsGroup(collectibleAssets)
        }
    }
}

/** Список строк профиля с отдельной кнопкой копирования у телефона, username и ID. */
@Composable
private fun InfoRows(rows: List<InfoRowData>, context: Context, title: String) {
    var qr by remember { mutableStateOf<String?>(null) }
    qr?.let { link -> ProfileQrDialog(title, link, onDismiss = { qr = null }) }
    SettingGroup {
        rows.forEach { row ->
            item {
                SettingRow(
                    title = row.value,
                    subtitle = row.label,
                    onClick = row.onClick,
                    trailing = if (row.trailing != null || row.copyValue != null) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                row.trailing?.let { icon ->
                                    if (row.qrLink != null) {
                                        IconButton(onClick = { qr = row.qrLink }, modifier = Modifier.size(40.dp)) {
                                            Icon(icon, contentDescription = tr("QR-код"), tint = MaterialTheme.colorScheme.primary)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                row.copyValue?.let { value ->
                                    IconButton(
                                        onClick = { copyText(context, value) },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = tr("Копировать"),
                                            modifier = Modifier.size(17.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    } else null,
                )
            }
        }
    }
}

private class InfoRowData(
    val value: String,
    val label: String,
    val trailing: ImageVector?,
    val onClick: (() -> Unit)? = null,
    /** Полное значение для отдельной кнопки копирования; null — кнопки нет. */
    val copyValue: String? = null,
    /** Ссылка для QR-кода; не null — иконка QR становится кнопкой. */
    val qrLink: String? = null,
)

private fun fullLink(link: String): String =
    if (link.startsWith("http", ignoreCase = true) || link.startsWith("tg:", ignoreCase = true)) link else "https://$link"

/** QR-код ссылки на профиль: белая плашка с чёрными модулями, читается в любой теме. */
@Composable
private fun ProfileQrDialog(title: String, link: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val matrix = remember(link) {
        runCatching {
            QRCodeWriter().encode(
                link, BarcodeFormat.QR_CODE, 1, 1,
                mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
            )
        }.getOrNull()
    }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (matrix == null) {
                    Text(tr("Не удалось построить QR-код"), color = MaterialTheme.colorScheme.error)
                } else {
                    Box(
                        Modifier
                            .widthIn(max = 240.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(14.dp),
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val n = matrix.width
                            val cell = size.width / n
                            for (y in 0 until n) for (x in 0 until n) {
                                if (matrix.get(x, y)) {
                                    drawRoundRect(
                                        color = Color.Black,
                                        topLeft = Offset(x * cell, y * cell),
                                        size = Size(cell + 0.6f, cell + 0.6f),
                                        cornerRadius = CornerRadius(cell * 0.25f),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    link.removePrefix("https://"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            DialogActionButton(text = tr("Поделиться"), onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link)
                try {
                    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: ActivityNotFoundException) {
                    copyText(context, link)
                }
            })
        },
        dismissButton = {
            Row {
                DialogActionButton(text = tr("Копировать"), onClick = { copyText(context, link) }, primary = false)
                DialogActionButton(text = tr("Закрыть"), onClick = onDismiss, primary = false)
            }
        },
    )
}

/** Коллекционный актив профиля: анонимный номер или Fragment-username. */
private class CollectibleAsset(
    val value: String,
    val subtitle: String,
    val isPhone: Boolean,
    val onClick: () -> Unit,
    val copyValue: String,
)

/** Единая компактная карточка коллекционных активов: строки разделены тонкими линиями. */
@Composable
private fun CollectibleAssetsGroup(assets: List<CollectibleAsset>) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            assets.forEachIndexed { index, asset ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = asset.onClick)
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (asset.isPhone) Icons.Filled.Phone else Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                asset.value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                // The NFT badge and the trailing actions must always keep their
                                // space. With fill = false, a long collectible username could
                                // measure at its intrinsic width and overlap those controls.
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFFD76A),
                                contentColor = Color(0xFF3A2A00),
                            ) {
                                Text(
                                    "NFT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            asset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { copyText(context, asset.copyValue) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = tr("Копировать"),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Удалённые сообщения из архива шпиона. */
@Composable
private fun DeletedGroup(messages: List<MessageItem>) {
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    SettingGroup {
        messages.take(100).forEach { message ->
            item {
                SettingRow(
                    title = message.text.ifEmpty { message.summary }.ifEmpty { "Сообщение" },
                    subtitle = format.format(Date(message.date * 1000L)) + if (message.isOutgoing) " · вы" else "",
                )
            }
        }
    }
}

/** Горизонтально прокручиваемые вкладки профиля («Медиа / Файлы / Музыка / Ссылки / Подарки / Удалённые»). */
@Composable
private fun TabSwitcher(options: List<ProfileTab>, selected: ProfileTab, onSelect: (ProfileTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                modifier = Modifier.heightIn(min = 40.dp),
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(option.label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun EmptyHint(modifier: Modifier = Modifier, title: String = "Пока ничего нет") {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MediaThumb(media: MediaItem, viewModel: ProfileViewModel, modifier: Modifier, onClick: () -> Unit) {
    val previewId = media.previewFileId
    val preview by remember(previewId) {
        previewId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(previewId) { previewId?.let { viewModel.download(it, 8) } }
    val mini = rememberMiniThumb(media.miniThumb)
    val bitmap = rememberFileBitmap(preview.path, 512)
    val bitmapAlpha by animateFloatAsState(if (bitmap != null) 1f else 0f, tween(300), label = "thumbAlpha")
    Box(
        modifier
            .clip4()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        mini?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        bitmap?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayer { alpha = bitmapAlpha }, contentScale = ContentScale.Crop) }
        if (media.kind != MediaKind.PHOTO) {
            Box(
                Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private fun Modifier.clip4(): Modifier = this.then(Modifier.clip(RoundedCornerShape(4.dp)))

@Composable
private fun FileRow(media: MediaItem, context: Context, viewModel: ProfileViewModel) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    var pendingOpen by remember { mutableStateOf(false) }
    var playerPath by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val inApp = app.materialgram.feature.chat.ui.isInAppPlayable(media)
    fun open(path: String) {
        if (inApp) playerPath = path
        else scope.launch { app.materialgram.feature.chat.ui.openFile(context, path, media.mimeType) }
    }
    LaunchedEffect(pendingOpen, full.path) {
        val path = full.path
        if (pendingOpen && path != null) {
            pendingOpen = false
            open(path)
        }
    }
    playerPath?.let { p ->
        app.materialgram.feature.chat.ui.VideoViewerDialog(
            path = p,
            onDismiss = { playerPath = null },
            onError = {
                playerPath = null
                scope.launch { app.materialgram.feature.chat.ui.openFile(context, p, media.mimeType) }
            },
        )
    }
    SettingGroup {
        item {
            SettingRow(
                title = media.name.ifEmpty { media.kind.label },
                subtitle = if (full.active) "Загрузка…" else Formatter.formatShortFileSize(context, media.size),
                icon = Icons.Filled.Description,
                onClick = {
                    val path = full.path
                    if (path != null) {
                        open(path)
                    } else {
                        pendingOpen = true
                        if (!full.active) viewModel.download(media.fileId, 16)
                    }
                },
            )
        }
    }
}

/** Полоска с музыкой профиля под кнопками: тап — играть/пауза, стрелка — вкладка «Музыка». */
@Composable
private fun ProfileMusicStrip(media: MediaItem, viewModel: ProfileViewModel, onOpenAll: () -> Unit) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    val current by app.materialgram.feature.settings.player.MusicPlayer.current.collectAsState()
    val playing by app.materialgram.feature.settings.player.MusicPlayer.playing.collectAsState()
    val isPlaying = current?.id == "tg:${media.fileId}" && playing
    val scheme = MaterialTheme.colorScheme
    val title = listOf(media.name.ifBlank { "Аудио" }, media.artist).filter { it.isNotBlank() }.joinToString(" — ")

    Surface(
        onClick = {
            val path = full.path
            when {
                path != null -> app.materialgram.feature.settings.player.MusicPlayer.playProfileTrack(media)
                !full.active -> viewModel.download(media.fileId, 16)
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                full.active -> LoadingIndicator(Modifier.size(20.dp))
                else -> Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.MusicNote,
                    contentDescription = if (isPlaying) "Пауза" else "Музыка профиля",
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onOpenAll) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = tr("Вся музыка"))
            }
        }
    }
}

@Composable
private fun MusicRow(
    media: MediaItem,
    queue: List<MediaItem>,
    viewModel: ProfileViewModel,
    isSelfProfile: Boolean = true,
    canAddToProfile: Boolean = false,
    canRemoveFromProfile: Boolean = false,
    onAdd: () -> Unit = {},
    onRemove: () -> Unit = {},
) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    val context = LocalContext.current
    SettingGroup {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    app.materialgram.feature.chat.ui.AudioFileRow(
                        media = media,
                        full = full,
                        modifier = Modifier.fillMaxWidth(),
                        onPlay = {
                            app.materialgram.feature.settings.player.MusicPlayer.attach(context, viewModel.chatRepository)
                            app.materialgram.feature.settings.player.MusicPlayer.playAudioQueue(queue, media.fileId)
                        },
                        onDownload = { viewModel.download(media.fileId, 16) },
                    )
                }
                if (canRemoveFromProfile) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Filled.Delete, contentDescription = tr("Убрать из профиля"), tint = MaterialTheme.colorScheme.error)
                    }
                } else if (canAddToProfile) {
                    IconButton(onClick = onAdd) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = if (isSelfProfile) tr("Добавить в профиль") else tr("Добавить в свою музыку профиля"),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkRow(message: MessageItem, context: Context) {
    val openLink = LocalOpenLink.current
    val url = UrlRegex.find(message.text)?.value.orEmpty()
    val rest = message.text.replace(url, "").trim()
    SettingGroup {
        item {
            SettingRow(
                title = url,
                subtitle = rest.ifEmpty { null },
                onClick = { openLink(url) },
            )
        }
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("", text))
    Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
}

private fun openUrl(context: Context, url: String) {
    val full = if (url.startsWith("http", ignoreCase = true)) url else "https://$url"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, full.toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, tr("Нет приложения для открытия ссылки"), Toast.LENGTH_SHORT).show()
    }
}

/** Видео из профиля: скачивает файл и открывает во встроенном проигрывателе. */
@Composable
private fun ProfileVideoDialog(media: MediaItem, viewModel: ProfileViewModel, onDismiss: () -> Unit) {
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    LaunchedEffect(media.fileId) { viewModel.download(media.fileId, 32) }
    val path = full.path
    if (path != null) {
        app.materialgram.feature.chat.ui.VideoViewerDialog(path, onDismiss)
    } else {
        androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) { LoadingIndicator(contained = true) }
        }
    }
}

@Composable
private fun ImportMusicDialog(
    busy: Boolean,
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var link by remember { mutableStateOf("") }
    AppDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Добавить музыку по ссылке") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Вставьте ссылку на канал, группу, приглашение или конкретный пост с аудиозаписью.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    enabled = !busy,
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://t.me/channel или @username") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            val clip = context.getSystemService(ClipboardManager::class.java)
                                ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                            if (clip.isNotEmpty()) link = clip
                            else Toast.makeText(context, tr("Буфер обмена пуст"), Toast.LENGTH_SHORT).show()
                        },
                        enabled = !busy,
                    ) {
                        Text("Вставить")
                    }
                    if (busy) {
                        LoadingIndicator(Modifier.size(22.dp))
                        Text("Загрузка треков…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = "Добавить",
                onClick = { onImport(link) },
                enabled = !busy && link.isNotBlank(),
            )
        },
        dismissButton = {
            DialogActionButton(text = "Отмена", onClick = onDismiss, enabled = !busy, primary = false)
        },
    )
}

/** Горизонтальная карусель похожих каналов и групп; тап открывает чат. */
@Composable
private fun SimilarChatsSection(
    items: List<SimilarChatItem>,
    viewModel: ProfileViewModel,
    onOpenChatId: (Long) -> Unit,
) {
    SectionLabel(tr("Похожие"))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items, key = { it.chatId }, contentType = { "similar-chat" }) { item ->
            Surface(
                onClick = { onOpenChatId(item.chatId) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.width(132.dp),
            ) {
                Column(
                    Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FileAvatar(
                        title = item.title,
                        fileId = item.photoFileId,
                        fileState = viewModel.chatRepository::fileState,
                        size = 56.dp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
