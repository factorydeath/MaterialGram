package app.materialgram.feature.groupadmin.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.material.icons.filled.SwapHoriz
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Localization
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.glass.plateColor
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.groupadmin.data.AdminEventKind
import app.materialgram.feature.groupadmin.data.AdminInviteLinkCount
import app.materialgram.feature.groupadmin.data.AdminLogEntry
import app.materialgram.feature.groupadmin.data.AdminRightsState
import app.materialgram.feature.groupadmin.data.BoostInfo
import app.materialgram.feature.groupadmin.data.BoostSource
import app.materialgram.feature.groupadmin.data.ChatBoostItem
import app.materialgram.feature.groupadmin.data.ChatStatsResult
import app.materialgram.feature.groupadmin.data.GroupAdminRepository
import app.materialgram.feature.groupadmin.data.GroupMemberItem
import app.materialgram.feature.groupadmin.data.InviteLinkItem
import app.materialgram.feature.groupadmin.data.JoinRequestItem
import app.materialgram.feature.groupadmin.data.LinkLifetime
import app.materialgram.feature.groupadmin.data.ManagedChatKind
import app.materialgram.feature.groupadmin.data.MemberFilter
import app.materialgram.feature.groupadmin.data.MemberPermissions
import app.materialgram.feature.groupadmin.data.UserCandidate
import app.materialgram.feature.settings.component.ConnectedChoiceGroup
import app.materialgram.feature.settings.component.segmentShape
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.Flow
import app.materialgram.core.ui.animateItemSmooth

/**
 * Управление группой или каналом (порт ChannelAdminLogActivity / MemberRequestsActivity / ManageLinksActivity
 * из Telegram). Material 3 Expressive: связанная группа кнопок для вкладок, сегментированные плитки списка,
 * расширенная FAB, индикатор загрузки LoadingIndicator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupAdminScreen(
    viewModel: GroupAdminViewModel,
    onBack: () -> Unit,
    onOpenProfile: ((userId: Long) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showCreate by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showDiscussion by remember { mutableStateOf(false) }
    var showReactions by remember { mutableStateOf(false) }
    var showPaidPrice by remember { mutableStateOf(false) }
    var confirmUpgradeBasic by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<GroupMemberItem?>(null) }
    var promoteTarget by remember { mutableStateOf<GroupMemberItem?>(null) }
    var transferTarget by remember { mutableStateOf<GroupMemberItem?>(null) }
    var deleteMessagesTarget by remember { mutableStateOf<GroupMemberItem?>(null) }
    var banTarget by remember { mutableStateOf<GroupMemberItem?>(null) }

    ReportErrorEffect(
        error = state.error,
        onDismiss = viewModel::dismissError,
        title = tr("Не удалось выполнить действие"),
    )
    LaunchedEffect(state.notice) {
        val message = state.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.dismissNotice()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Управление", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("Назад")) }
                },
            )
        },
        floatingActionButton = {
            when {
                state.tab == AdminTab.MEMBERS && state.permissions?.canInvite == true -> {
                    ExtendedFloatingActionButton(
                        onClick = {
                            showAdd = true
                            viewModel.startAddSearch()
                        },
                        icon = { Icon(Icons.Filled.PersonAdd, null) },
                        text = { Text("Добавить") },
                    )
                }
                state.tab == AdminTab.LINKS -> {
                    ExtendedFloatingActionButton(
                        onClick = { showCreate = true },
                        icon = { Icon(Icons.Filled.Add, null) },
                        text = { Text("Новая ссылка") },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ConnectedChoiceGroup(
                options = AdminTab.entries,
                selected = state.tab,
                label = { tr(it.title) },
                onSelect = viewModel::selectTab,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            when (state.tab) {
                AdminTab.MEMBERS -> MembersTab(
                    state = state,
                    fileState = viewModel.fileState,
                    onFilter = viewModel::setMemberFilter,
                    onQuery = viewModel::setMemberQuery,
                    onMore = viewModel::loadMoreMembers,
                    onMemberClick = { selectedMember = it },
                )
                AdminTab.LOG -> LogTab(state.log, state.logEnd, state.logLoadingMore, viewModel::loadMoreLog)
                AdminTab.REQUESTS -> RequestsTab(
                    items = state.requests,
                    onProcess = viewModel::processRequest,
                    onProcessAll = viewModel::processAllRequests,
                )
                AdminTab.LINKS -> LinksTab(
                    active = state.links,
                    revoked = state.revokedLinks,
                    counts = state.linkCounts,
                    fileState = viewModel.fileState,
                    onRevoke = viewModel::revokeLink,
                    onDelete = viewModel::deleteRevokedLink,
                    onOpenMembers = viewModel::openLinkMembers,
                    onOpenProfile = onOpenProfile,
                )
                AdminTab.STATS -> StatsTab(
                    loaded = state.statsLoaded,
                    stats = state.stats,
                    error = state.statsError,
                    boosts = state.boosts,
                    boostsTotal = state.boostsTotal,
                    boostsEnd = state.boostsEnd,
                    boostsLoadingMore = state.boostsLoadingMore,
                    availableBoostSlots = state.availableBoostSlots,
                    onBoost = viewModel::boostChat,
                    fileState = viewModel.fileState,
                    onLoadMoreBoosts = viewModel::loadMoreBoosts,
                    onOpenProfile = onOpenProfile,
                )
                AdminTab.SETTINGS -> SlowModeTab(
                    loaded = state.slowModeLoaded,
                    current = state.slowMode,
                    steps = viewModel.slowModeSteps,
                    autoDelete = state.autoDelete,
                    autoDeleteSteps = viewModel.autoDeleteSteps,
                    onSelect = viewModel::setSlowMode,
                    onAutoDelete = viewModel::setAutoDelete,
                    isChannel = state.permissions?.kind == ManagedChatKind.CHANNEL,
                    discussionLoaded = state.discussionLoaded,
                    discussionChatId = state.discussionChatId,
                    discussionTitle = state.discussionTitle,
                    onPickDiscussion = {
                        showDiscussion = true
                        viewModel.loadSuitableChats()
                    },
                    onUnlinkDiscussion = { viewModel.setDiscussion(0L) },
                    reactionsLoaded = state.reactionsLoaded,
                    reactionsEmojis = state.reactionsEmojis,
                    onPickReactions = { showReactions = true },
                    paidPriceLoaded = state.paidPriceLoaded,
                    paidPrice = state.paidPrice,
                    paidPriceEditable = state.paidPriceEditable,
                    onPickPaidPrice = { showPaidPrice = true },
                    forumLoaded = state.forumLoaded,
                    isForum = state.isForum,
                    onToggleForum = viewModel::setForum,
                    isBasicGroupOwner = state.permissions?.kind == ManagedChatKind.BASIC_GROUP &&
                        state.permissions?.isOwner == true,
                    onUpgradeBasicGroup = { confirmUpgradeBasic = true },
                )
            }
        }
    }

    if (confirmUpgradeBasic) {
        AppDialog(
            onDismissRequest = { confirmUpgradeBasic = false },
            title = { Text(tr("Преобразовать в супергруппу")) },
            text = {
                Text(
                    tr("Базовая группа будет преобразована в супергруппу. Это действие нельзя отменить."),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Преобразовать"),
                    onClick = {
                        confirmUpgradeBasic = false
                        viewModel.upgradeBasicGroup()
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { confirmUpgradeBasic = false }, primary = false) },
        )
    }

    if (showPaidPrice) {
        var priceText by remember { mutableStateOf(state.paidPrice.toString()) }
        val price = priceText.toLongOrNull()
        val valid = price != null && price in 0..10_000L
        AppDialog(
            onDismissRequest = { showPaidPrice = false },
            title = { Text("Платные сообщения") },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Сколько звёзд должен заплатить отправитель за каждое сообщение. 0 — выключить.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { v -> priceText = v.filter { it.isDigit() }.take(5) },
                        label = { Text("Звёзд за сообщение") },
                        singleLine = true,
                        isError = priceText.isNotEmpty() && !valid,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (priceText.isNotEmpty() && !valid) {
                        Text(
                            "Введите число от 0 до 10000",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                DialogActionButton(text = "Сохранить", onClick = {
                        val value = price ?: return@DialogActionButton
                        showPaidPrice = false
                        viewModel.setPaidPrice(value)
                    }, enabled = valid)
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { showPaidPrice = false }, primary = false) },
        )
    }

    if (showReactions) {
        var all by remember { mutableStateOf(state.reactionsEmojis == null) }
        var selected by remember { mutableStateOf(state.reactionsEmojis?.toSet() ?: emptySet()) }
        AppDialog(
            onDismissRequest = { showReactions = false },
            title = { Text("Реакции") },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ConnectedChoiceGroup(
                        options = listOf(true, false),
                        selected = all,
                        label = { if (it) "Все реакции" else "Только выбранные" },
                        onSelect = { all = it },
                    )
                    if (!all) {
                        ReactionEmojiPicker(
                            selected = selected,
                            onToggle = { e -> selected = if (e in selected) selected - e else selected + e },
                        )
                    }
                }
            },
            confirmButton = {
                DialogActionButton(text = "Сохранить", onClick = {
                        showReactions = false
                        viewModel.setReactions(if (all) null else selected.toList())
                    }, enabled = all || selected.isNotEmpty())
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { showReactions = false }, primary = false) },
        )
    }

    if (showDiscussion) {
        AppDialog(
            onDismissRequest = { showDiscussion = false },
            title = { Text("Группа обсуждения") },
            text = {
                when {
                    state.suitableChatsLoading -> Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator(contained = true)
                    }
                    state.suitableChats == null -> Text("Нет доступных чатов")
                    state.suitableChats!!.isEmpty() -> Text(
                        "Нет подходящих групп. Сначала создайте группу, которой вы управляете.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        state.suitableChats!!.forEach { brief ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showDiscussion = false
                                        viewModel.setDiscussion(brief.chatId)
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FileAvatar(
                                    title = brief.title,
                                    fileId = brief.photoFileId,
                                    fileState = viewModel.fileState,
                                    size = 36.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    brief.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (state.discussionChatId == brief.chatId) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { DialogActionButton(text = "Закрыть", onClick = { showDiscussion = false }) },
        )
    }

    if (showCreate) {
        CreateLinkDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, lifetime, limit, requests ->
                showCreate = false
                viewModel.createLink(name, lifetime, limit, requests)
            },
        )
    }

    if (showAdd) {
        AddMembersDialog(
            state = state,
            fileState = viewModel.fileState,
            onQuery = viewModel::setAddQuery,
            onAdd = { ids ->
                showAdd = false
                viewModel.closeAddSearch()
                viewModel.addMembers(ids)
            },
            onDismiss = {
                showAdd = false
                viewModel.closeAddSearch()
            },
        )
    }

    val permissions = state.permissions
    selectedMember?.let { member ->
        if (permissions != null) {
            MemberSheet(
                member = member,
                permissions = permissions,
                fileState = viewModel.fileState,
                onDismiss = { selectedMember = null },
                onOpenProfile = onOpenProfile,
                onPromote = {
                    promoteTarget = member
                    selectedMember = null
                },
                onDemote = {
                    selectedMember = null
                    member.userId?.let(viewModel::demoteMember)
                },
                onBan = {
                    banTarget = member
                    selectedMember = null
                },
                onUnban = {
                    selectedMember = null
                    member.userId?.let(viewModel::unbanMember)
                },
                onMute = { muted ->
                    selectedMember = null
                    member.userId?.let { viewModel.setMuted(it, muted) }
                },
                onTransferOwnership = {
                    transferTarget = member
                    selectedMember = null
                },
                onDeleteMessages = {
                    deleteMessagesTarget = member
                    selectedMember = null
                },
            )
        }
    }

    promoteTarget?.let { member ->
        if (permissions != null) {
            PromoteDialog(
                member = member,
                kind = permissions.kind,
                isForum = permissions.isForum,
                onDismiss = { promoteTarget = null },
                onSave = { rights ->
                    promoteTarget = null
                    member.userId?.let { viewModel.promoteMember(it, rights) }
                },
            )
        }
    }

    banTarget?.let { member ->
        if (permissions != null) {
            BanMemberDialog(
                member = member,
                kind = permissions.kind,
                onDismiss = { banTarget = null },
                onBan = { untilDate, revoke ->
                    banTarget = null
                    member.userId?.let { viewModel.banMember(it, untilDate, revoke) }
                },
            )
        }
    }

    transferTarget?.let { member ->
        var password by remember(member.memberKey) { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { transferTarget = null },
            title = { Text(tr("Передать владение")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Владение чатом перейдёт пользователю {0}. Действие нельзя отменить из приложения; вернуть владение сможет только новый владелец.", member.name),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(tr("Облачный пароль (если задан)")) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Передать"),
                    onClick = {
                        transferTarget = null
                        member.userId?.let { viewModel.transferOwnership(it, password) }
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { transferTarget = null }, primary = false) },
        )
    }

    deleteMessagesTarget?.let { member ->
        AppDialog(
            onDismissRequest = { deleteMessagesTarget = null },
            title = { Text(tr("Удалить сообщения участника")) },
            text = {
                Text(
                    tr("Все сообщения пользователя {0} в этом чате будут безвозвратно удалены.", member.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                DialogActionButton(
                    text = tr("Удалить"),
                    destructive = true,
                    onClick = {
                        deleteMessagesTarget = null
                        member.userId?.let(viewModel::deleteMessagesBySender)
                    },
                )
            },
            dismissButton = { DialogActionButton(text = tr("Отмена"), onClick = { deleteMessagesTarget = null }, primary = false) },
        )
    }

    state.linkMembers?.let { members ->
        InviteLinkMembersSheet(
            state = members,
            fileState = viewModel.fileState,
            onLoadMore = viewModel::loadMoreLinkMembers,
            onRetry = viewModel::retryLinkMembers,
            onOpenProfile = onOpenProfile?.let { open ->
                { userId: Long ->
                    viewModel.closeLinkMembers()
                    open(userId)
                }
            },
            onDismiss = viewModel::closeLinkMembers,
        )
    }
}

// ── Общие плитки ────────────────────────────────────────────────────────────────────────────────

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun EmptyState(icon: ImageVector, text: String) {
    Centered {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer) {
                Icon(
                    icon, null,
                    Modifier.padding(20.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Сегментированная плитка списка: у крайних элементов крупнее внешние углы, между плитками узкий зазор. */
@Composable
private fun SegmentTile(index: Int, count: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = plateColor(PlateArea.Settings),
    ) { content() }
}

private fun formatDate(seconds: Int): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(seconds * 1000L))

private val ListPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp)

// ── Участники ───────────────────────────────────────────────────────────────────────────────────

@Composable
private fun MembersTab(
    state: GroupAdminState,
    fileState: (Int) -> Flow<FileState>,
    onFilter: (MemberFilter) -> Unit,
    onQuery: (String) -> Unit,
    onMore: () -> Unit,
    onMemberClick: (GroupMemberItem) -> Unit,
) {
    val permissions = state.permissions
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.memberQuery,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            placeholder = { Text("Поиск по имени или @username") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (state.memberQuery.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, tr("Очистить")) }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
        )
        if (permissions != null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(permissions.availableFilters, key = { it.name }, contentType = { "permission-filter" }) { filter ->
                    FilterChip(
                        modifier = animateItemSmooth(),
                        selected = state.memberFilter == filter,
                        onClick = { onFilter(filter) },
                        label = { Text(tr(filter.title)) },
                    )
                }
            }
        }
        val members = state.members
        if (members != null) {
            Text(
                if (state.memberQuery.isNotBlank()) {
                    tr("Найдено: {0}", state.membersTotal)
                } else {
                    state.membersTotal.toString() + " " + Localization.pluralForm(
                        state.membersTotal,
                        tr("участник"),
                        tr("участника"),
                        tr("участников"),
                    )
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(Modifier.weight(1f)) {
            when {
                permissions?.canGetMembers == false ->
                    EmptyState(Icons.Filled.Group, "Список участников скрыт настройками чата")
                members == null -> Centered { LoadingIndicator(contained = true) }
                members.isEmpty() -> EmptyState(
                    Icons.Filled.Group,
                    if (state.memberQuery.isNotBlank()) "Никого не найдено" else "Участников пока нет",
                )
                else -> {
                    val listState = rememberLazyListState()
                    val nearEnd by remember(members.size) {
                        derivedStateOf {
                            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                            last >= members.size - 5
                        }
                    }
                    LaunchedEffect(nearEnd, state.membersEnd) { if (nearEnd && !state.membersEnd) onMore() }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = ListPadding,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(members, key = { _, m -> m.memberKey }, contentType = { _, _ -> "member" }) { index, member ->
                            SegmentTile(index, members.size, animateItemSmooth()) {
                                MemberRow(member, fileState) { onMemberClick(member) }
                            }
                        }
                        if (state.membersLoadingMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    LoadingIndicator()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberRow(
    member: GroupMemberItem,
    fileState: (Int) -> Flow<FileState>,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileAvatar(title = member.name, fileId = member.photoFileId, fileState = fileState, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (member.isOwner || member.isAdmin) {
                    Icon(
                        Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            val meta = buildList {
                member.username?.takeIf { it.isNotBlank() }?.let { add("@$it") }
                add(member.statusLabel)
            }.joinToString(" · ")
            Text(
                meta,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    member.isBanned -> MaterialTheme.colorScheme.error
                    member.isOwner || member.isAdmin -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberSheet(
    member: GroupMemberItem,
    permissions: MemberPermissions,
    fileState: (Int) -> Flow<FileState>,
    onDismiss: () -> Unit,
    onOpenProfile: ((Long) -> Unit)?,
    onPromote: () -> Unit,
    onDemote: () -> Unit,
    onBan: () -> Unit,
    onUnban: () -> Unit,
    onMute: (Boolean) -> Unit,
    onTransferOwnership: () -> Unit = {},
    onDeleteMessages: () -> Unit = {},
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FileAvatar(title = member.name, fileId = member.photoFileId, fileState = fileState, size = 64.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        member.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!member.username.isNullOrBlank()) {
                        Text(
                            "@" + member.username,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        member.statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (member.isBanned) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (member.joinedDate > 0) {
                        Text(
                            tr("В чате с {0}", formatDate(member.joinedDate)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val self = member.userId == permissions.ownUserId
            val isChannel = permissions.kind == ManagedChatKind.CHANNEL
            val isBasic = permissions.kind == ManagedChatKind.BASIC_GROUP
            if (onOpenProfile != null && member.userId != null) {
                SheetAction(Icons.Filled.Person, "Открыть профиль") {
                    onOpenProfile(member.userId)
                    onDismiss()
                }
            }
            if (!self && member.userId != null && !member.isOwner) {
                if (member.isAdmin) {
                    if (permissions.canPromote && member.canBeEdited) {
                        SheetAction(Icons.Filled.AdminPanelSettings, "Изменить права", onPromote)
                        SheetAction(Icons.Filled.PersonRemove, "Разжаловать", onDemote)
                    }
                } else if (permissions.canPromote) {
                    SheetAction(Icons.Filled.AdminPanelSettings, "Сделать администратором", onPromote)
                }
                if (permissions.isOwner) {
                    SheetAction(Icons.Filled.SwapHoriz, "Передать владение", onTransferOwnership)
                }
            }
            if (!self && permissions.canRestrict && !member.isOwner) {
                if (member.isBanned) {
                    SheetAction(Icons.Filled.CheckCircle, "Разбанить", onUnban)
                } else {
                    SheetAction(Icons.Filled.Block, "Забанить", onBan)
                }
                SheetAction(Icons.Filled.DeleteSweep, "Удалить сообщения участника", onDeleteMessages)
                if (!isBasic && !isChannel && !member.isBanned) {
                    if (member.isRestricted) {
                        SheetAction(Icons.AutoMirrored.Filled.VolumeUp, "Снять ограничения") { onMute(false) }
                    } else {
                        SheetAction(Icons.AutoMirrored.Filled.VolumeOff, "Ограничить") { onMute(true) }
                    }
                }
            }
            if (!member.username.isNullOrBlank()) {
                SheetAction(Icons.Filled.ContentCopy, "Скопировать @username") {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("username", "@" + member.username))
                    Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PromoteDialog(
    member: GroupMemberItem,
    kind: ManagedChatKind,
    isForum: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdminRightsState) -> Unit,
) {
    var rights by remember(member.memberKey) {
        mutableStateOf(member.rights ?: AdminRightsState.defaults(kind))
    }
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AdminPanelSettings, null) },
        title = { Text(if (member.isAdmin) "Права администратора" else "Сделать администратором") },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(member.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (kind == ManagedChatKind.BASIC_GROUP) {
                    Text(
                        "В обычных группах администратор получает все доступные права: изменение профиля, " +
                            "удаление сообщений, приглашение и ограничение участников, закрепление сообщений и управление тегами.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    if (kind == ManagedChatKind.CHANNEL) {
                        RightSwitch("Публикация сообщений", rights.canPostMessages) {
                            rights = rights.copy(canPostMessages = it)
                        }
                        RightSwitch("Редактирование сообщений", rights.canEditMessages) {
                            rights = rights.copy(canEditMessages = it)
                        }
                    }
                    RightSwitch("Управление чатом", rights.canManageChat) {
                        rights = rights.copy(canManageChat = it)
                    }
                    RightSwitch("Изменение профиля чата", rights.canChangeInfo) {
                        rights = rights.copy(canChangeInfo = it)
                    }
                    RightSwitch("Удаление сообщений", rights.canDeleteMessages) {
                        rights = rights.copy(canDeleteMessages = it)
                    }
                    RightSwitch("Приглашение участников", rights.canInviteUsers) {
                        rights = rights.copy(canInviteUsers = it)
                    }
                    RightSwitch("Ограничение участников", rights.canRestrictMembers) {
                        rights = rights.copy(canRestrictMembers = it)
                    }
                    if (kind == ManagedChatKind.SUPERGROUP) {
                        RightSwitch("Закрепление сообщений", rights.canPinMessages) {
                            rights = rights.copy(canPinMessages = it)
                        }
                        RightSwitch("Управление видеочатами", rights.canManageVideoChats) {
                            rights = rights.copy(canManageVideoChats = it)
                        }
                        RightSwitch("Управление тегами", rights.canManageTags) {
                            rights = rights.copy(canManageTags = it)
                        }
                        if (isForum) {
                            RightSwitch("Управление темами", rights.canManageTopics) {
                                rights = rights.copy(canManageTopics = it)
                            }
                        }
                        RightSwitch("Анонимный администратор", rights.isAnonymous) {
                            rights = rights.copy(isAnonymous = it)
                        }
                    }
                    if (kind == ManagedChatKind.CHANNEL) {
                        RightSwitch("Управление видеочатами", rights.canManageVideoChats) {
                            rights = rights.copy(canManageVideoChats = it)
                        }
                        RightSwitch("Прямые сообщения", rights.canManageDirectMessages) {
                            rights = rights.copy(canManageDirectMessages = it)
                        }
                    }
                    RightSwitch("Публикация историй", rights.canPostStories) {
                        rights = rights.copy(canPostStories = it)
                    }
                    RightSwitch("Редактирование историй", rights.canEditStories) {
                        rights = rights.copy(canEditStories = it)
                    }
                    RightSwitch("Удаление историй", rights.canDeleteStories) {
                        rights = rights.copy(canDeleteStories = it)
                    }
                    RightSwitch("Назначение администраторов", rights.canPromoteMembers) {
                        rights = rights.copy(canPromoteMembers = it)
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = "Сохранить",
                onClick = { onSave(rights.maskedFor(kind)) },
                enabled = kind == ManagedChatKind.BASIC_GROUP || rights.hasAnyRight,
            )
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}

@Composable
private fun RightSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = null)
    }
}

private enum class BanLifetime(val label: String, val seconds: Int) {
    FOREVER("Навсегда", 0),
    DAY("1 день", 86_400),
    WEEK("7 дней", 604_800),
    MONTH("30 дней", 2_592_000),
}

@Composable
private fun BanMemberDialog(
    member: GroupMemberItem,
    kind: ManagedChatKind,
    onDismiss: () -> Unit,
    onBan: (untilDate: Int, revokeMessages: Boolean) -> Unit,
) {
    var lifetime by remember { mutableStateOf(BanLifetime.FOREVER) }
    var revoke by remember { mutableStateOf(true) }
    val basic = kind == ManagedChatKind.BASIC_GROUP
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Block, null) },
        title = { Text(if (basic) "Удалить участника" else "Забанить участника") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(member.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (basic) "Участник будет удалён из группы и сможет вернуться только по новой ссылке или приглашению."
                    else "Участник не сможет вернуться в чат, пока его не разбанят.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (basic) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Удалить его сообщения", Modifier.weight(1f))
                        Switch(checked = revoke, onCheckedChange = { revoke = it })
                    }
                } else {
                    ConnectedChoiceGroup(
                        options = BanLifetime.entries,
                        selected = lifetime,
                        label = { tr(it.label) },
                        onSelect = { lifetime = it },
                    )
                }
            }
        },
        confirmButton = {
            DialogActionButton(text = if (basic) "Удалить" else "Забанить", onClick = {
                val until = if (basic || lifetime.seconds == 0) 0
                else (System.currentTimeMillis() / 1000).toInt() + lifetime.seconds
                onBan(until, if (basic) revoke else true)
            })
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}

@Composable
private fun AddMembersDialog(
    state: GroupAdminState,
    fileState: (Int) -> Flow<FileState>,
    onQuery: (String) -> Unit,
    onAdd: (List<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf<Map<Long, UserCandidate>>(emptyMap()) }
    val limit = 20
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.PersonAdd, null) },
        title = { Text("Добавить участников") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.addQuery,
                    onValueChange = onQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Имя, @username или телефон") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                )
                val candidates = state.addCandidates
                when {
                    state.addCandidatesLoading -> Box(
                        Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) { LoadingIndicator() }
                    candidates.isNullOrEmpty() -> Text(
                        if (state.addQuery.isBlank()) "Контактов нет — введите имя или @username"
                        else "Никого не найдено",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(
                        Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(candidates, key = { it.userId }, contentType = { "candidate" }) { candidate ->
                            val checked = candidate.userId in selected
                            val enabled = checked || selected.size < limit
                            Row(
                                animateItemSmooth()
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        enabled = enabled,
                                        role = Role.Checkbox,
                                        onValueChange = { on ->
                                            selected = if (on) {
                                                selected + (candidate.userId to candidate)
                                            } else {
                                                selected - candidate.userId
                                            }
                                        },
                                    )
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FileAvatar(
                                    title = candidate.name,
                                    fileId = candidate.photoFileId,
                                    fileState = fileState,
                                    size = 36.dp,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        candidate.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    candidate.username?.let {
                                        Text(
                                            "@" + it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                ExpressiveCheckbox(checked = checked, onCheckedChange = null, enabled = enabled)
                            }
                        }
                    }
                }
                if (selected.isNotEmpty()) {
                    Text(
                        "Выбрано: ${selected.size}" + if (selected.size >= limit) " · максимум $limit" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = if (selected.isEmpty()) "Добавить" else "Добавить (${selected.size})",
                onClick = { onAdd(selected.keys.toList()) },
                enabled = selected.isNotEmpty(),
            )
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}

// ── Журнал ──────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun LogTab(items: List<AdminLogEntry>?, end: Boolean, loadingMore: Boolean, onMore: () -> Unit) {
    when {
        items == null -> Centered { LoadingIndicator(contained = true) }
        items.isEmpty() -> EmptyState(Icons.Filled.Settings, "Действий пока нет")
        else -> {
            val listState = rememberLazyListState()
            val nearEnd by remember(items.size) {
                derivedStateOf {
                    val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    last >= items.size - 5
                }
            }
            LaunchedEffect(nearEnd, end) { if (nearEnd && !end) onMore() }
            LazyColumn(
                state = listState,
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(items, key = { _, e -> e.id }, contentType = { _, _ -> "event" }) { index, entry ->
                    SegmentTile(index, items.size, animateItemSmooth()) { LogRow(entry) }
                }
                if (loadingMore) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogRow(entry: AdminLogEntry) {
    val icon = when (entry.kind) {
        AdminEventKind.MEMBERS -> Icons.Filled.Group
        AdminEventKind.MESSAGES -> Icons.AutoMirrored.Filled.Message
        AdminEventKind.SETTINGS -> Icons.Filled.Settings
        AdminEventKind.LINKS -> Icons.Filled.Link
        AdminEventKind.OTHER -> Icons.Filled.MoreHoriz
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer) {
            Icon(
                icon, null,
                Modifier.padding(10.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(entry.actor, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(entry.text, style = MaterialTheme.typography.bodyMedium)
            Text(
                formatDate(entry.date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ── Заявки ──────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun RequestsTab(
    items: List<JoinRequestItem>?,
    onProcess: (Long, Boolean) -> Unit,
    onProcessAll: (Boolean) -> Unit,
) {
    when {
        items == null -> Centered { LoadingIndicator(contained = true) }
        items.isEmpty() -> EmptyState(Icons.Filled.Group, "Заявок на вступление нет")
        else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = { onProcessAll(true) }, modifier = Modifier.weight(1f)) { Text("Принять всех") }
                    TextButton(onClick = { onProcessAll(false) }, modifier = Modifier.weight(1f)) { Text("Отклонить всех") }
                }
            }
            itemsIndexed(items, key = { _, r -> r.userId }, contentType = { _, _ -> "join-request" }) { index, request ->
                SegmentTile(index, items.size, animateItemSmooth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(request.name, style = MaterialTheme.typography.titleMedium)
                        val meta = listOfNotNull(request.username?.let { "@$it" }, formatDate(request.date)).joinToString(" · ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (request.bio.isNotBlank()) {
                            Text(request.bio, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onProcess(request.userId, true) }) {
                                Icon(Icons.Filled.Check, null, Modifier.padding(end = 6.dp))
                                Text("Принять")
                            }
                            TextButton(onClick = { onProcess(request.userId, false) }) {
                                Icon(Icons.Filled.Close, null, Modifier.padding(end = 6.dp))
                                Text("Отклонить")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Ссылки ──────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun LinksTab(
    active: List<InviteLinkItem>?,
    revoked: List<InviteLinkItem>,
    counts: List<AdminInviteLinkCount>?,
    fileState: (Int) -> Flow<FileState>,
    onRevoke: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenMembers: (InviteLinkItem) -> Unit,
    onOpenProfile: ((Long) -> Unit)?,
) {
    if (active == null) {
        Centered { LoadingIndicator(contained = true) }
        return
    }
    if (active.isEmpty() && revoked.isEmpty() && counts.isNullOrEmpty()) {
        EmptyState(Icons.Filled.Link, "Ссылок, созданных вами, нет")
        return
    }
    LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!counts.isNullOrEmpty()) {
            item("admin-links-header") { LinksSectionLabel(tr("Ссылки администраторов")) }
            itemsIndexed(counts, key = { _, c -> "admin-" + c.userId }, contentType = { _, _ -> "admin-count" }) { index, count ->
                SegmentTile(index, counts.size, animateItemSmooth()) {
                    AdminLinkCountRow(
                        count = count,
                        fileState = fileState,
                        onClick = onOpenProfile?.let { open -> ({ open(count.userId) }) },
                    )
                }
            }
        }
        if (active.isNotEmpty()) {
            item("my-links-header") { LinksSectionLabel(tr("Мои ссылки")) }
            itemsIndexed(active, key = { _, l -> l.link }, contentType = { _, _ -> "invite-link" }) { index, link ->
                SegmentTile(index, active.size, animateItemSmooth()) {
                    LinkRow(
                        link = link,
                        onOpenMembers = { onOpenMembers(link) },
                        onRevoke = { onRevoke(link.link) },
                        onDelete = null,
                    )
                }
            }
        }
        if (revoked.isNotEmpty()) {
            item("revoked-links-header") { LinksSectionLabel(tr("Отозванные")) }
            itemsIndexed(revoked, key = { _, l -> "r-" + l.link }, contentType = { _, _ -> "revoked-invite-link" }) { index, link ->
                SegmentTile(index, revoked.size, animateItemSmooth()) {
                    LinkRow(
                        link = link,
                        onOpenMembers = { onOpenMembers(link) },
                        onRevoke = null,
                        onDelete = { onDelete(link.link) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LinksSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLargeEmphasized,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Строка сводки: сколько ссылок создал администратор. Тап открывает его профиль. */
@Composable
private fun AdminLinkCountRow(
    count: AdminInviteLinkCount,
    fileState: (Int) -> Flow<FileState>,
    onClick: (() -> Unit)?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileAvatar(
            title = count.name,
            fileId = count.photoFileId,
            fileState = fileState,
            size = 40.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                count.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            count.username?.takeIf { it.isNotBlank() }?.let {
                Text(
                    "@$it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            val details = buildList {
                add(tr("Активных: {0}", count.inviteLinkCount))
                if (count.revokedInviteLinkCount > 0) add(tr("Отозванных: {0}", count.revokedInviteLinkCount))
            }.joinToString(" · ")
            Text(
                details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinkRow(
    link: InviteLinkItem,
    onOpenMembers: () -> Unit,
    onRevoke: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMembers)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                link.name.ifBlank { link.link.removePrefix("https://") },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                link.link.removePrefix("https://"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val details = buildList {
                if (link.isPrimary) add(tr("Основная"))
                add(tr("Вступили: {0}", link.memberCount))
                if (link.memberLimit > 0) add(tr("Лимит: {0}", link.memberLimit))
                if (link.pendingRequests > 0) add(tr("Заявок: {0}", link.pendingRequests))
                if (link.createsJoinRequest) add(tr("По заявке"))
                if (link.expirationDate > 0) add(tr("До {0}", formatDate(link.expirationDate)))
            }.joinToString(" · ")
            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!link.isRevoked) {
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("link", link.link))
                        Toast.makeText(context, tr("Ссылка скопирована"), Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Filled.ContentCopy, tr("Копировать")) }
                    IconButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.link)
                        context.startActivity(Intent.createChooser(send, null))
                    }) { Icon(Icons.Filled.Share, tr("Поделиться")) }
                }
                if (onRevoke != null && !link.isPrimary) {
                    IconButton(onClick = onRevoke) { Icon(Icons.Filled.Close, tr("Отозвать")) }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, tr("Удалить")) }
                }
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = tr("Кто вступил"),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CreateLinkDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, lifetime: LinkLifetime, memberLimit: Int, createsJoinRequest: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var lifetime by remember { mutableStateOf(LinkLifetime.FOREVER) }
    var limit by remember { mutableStateOf("") }
    var requests by remember { mutableStateOf(false) }
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Edit, null) },
        title = { Text("Новая ссылка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Название (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ConnectedChoiceGroup(
                    options = LinkLifetime.entries,
                    selected = lifetime,
                    label = { tr(it.label) },
                    onSelect = { lifetime = it },
                )
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it.filter(Char::isDigit).take(5) },
                    label = { Text("Лимит участников (пусто — без лимита)") },
                    singleLine = true,
                    enabled = !requests,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Одобрять заявки вручную", Modifier.weight(1f))
                    Switch(checked = requests, onCheckedChange = { requests = it })
                }
            }
        },
        confirmButton = {
            DialogActionButton(text = "Создать", onClick = { onCreate(name.trim(), lifetime, limit.toIntOrNull() ?: 0, requests) })
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}

// ── Статистика и бусты ──────────────────────────────────────────────────────────────────────────

private fun formatNumber(v: Double): String =
    if (v == v.toLong().toDouble()) "%,d".format(v.toLong()) else "%.1f".format(v)

@Composable
private fun StatsTab(
    loaded: Boolean,
    stats: ChatStatsResult?,
    error: String?,
    boosts: List<ChatBoostItem>?,
    boostsTotal: Int,
    boostsEnd: Boolean,
    boostsLoadingMore: Boolean,
    availableBoostSlots: Int,
    onBoost: () -> Unit,
    fileState: (Int) -> Flow<FileState>,
    onLoadMoreBoosts: () -> Unit,
    onOpenProfile: ((Long) -> Unit)?,
) {
    when {
        !loaded -> Centered { LoadingIndicator(contained = true) }
        stats == null -> EmptyState(Icons.Filled.Settings, error ?: "Статистика недоступна")
        else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val boostStatus = stats.boost
            val cards = stats.items.size + if (boostStatus != null) 1 else 0
            var index = 0
            if (boostStatus != null) {
                val i = index++
                item(key = "boost") { SegmentTile(i, cards) { BoostCard(boostStatus) } }
            }
            stats.items.forEach { stat ->
                val i = index++
                item(key = stat.title) {
                    SegmentTile(i, cards, animateItemSmooth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(stat.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatNumber(stat.value), style = MaterialTheme.typography.headlineSmall)
                            }
                            if (stat.growthPercent != 0.0) {
                                val up = stat.growthPercent > 0
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = if (up) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                ) {
                                    Text(
                                        (if (up) "+" else "") + "%.1f%%".format(stat.growthPercent),
                                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = if (up) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!boosts.isNullOrEmpty()) {
                item("boosts-header") {
                    LinksSectionLabel(
                        if (boostsTotal > 0) tr("Бусты · {0}", boostsTotal) else tr("Бусты"),
                    )
                }
                if (availableBoostSlots > 0) {
                    item("boost-action") {
                        Button(
                            onClick = onBoost,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        ) {
                            Text(tr("Поддержать канал · слотов: {0}", availableBoostSlots))
                        }
                    }
                }
                itemsIndexed(boosts, key = { _, boost -> "boost-" + boost.id }, contentType = { _, _ -> "boost" }) { i, boost ->
                    SegmentTile(i, boosts.size, animateItemSmooth()) {
                        ChatBoostRow(
                            boost = boost,
                            fileState = fileState,
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }
                if (!boostsEnd) {
                    item("boosts-more") {
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                            if (boostsLoadingMore) {
                                LoadingIndicator()
                            } else {
                                TextButton(onClick = onLoadMoreBoosts) { Text(tr("Показать ещё")) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBoostRow(
    boost: ChatBoostItem,
    fileState: (Int) -> Flow<FileState>,
    onOpenProfile: ((Long) -> Unit)?,
) {
    val open = onOpenProfile
    val onClick: (() -> Unit)? = if (open != null) {
        boost.userId?.let { id -> { open(id) } }
    } else {
        null
    }
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileAvatar(
            title = boost.name,
            fileId = boost.photoFileId,
            fileState = fileState,
            size = 40.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                boost.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            boost.username?.takeIf { it.isNotBlank() }?.let { username ->
                Text(
                    "@$username",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
            val source = when (boost.source) {
                BoostSource.PREMIUM -> tr("Telegram Premium")
                BoostSource.GIFT_CODE -> tr("Подарочный код")
                BoostSource.GIVEAWAY -> if (boost.unclaimed) tr("Розыгрыш · приз не получен") else tr("Розыгрыш")
            }
            Text(
                "$source · ×${boost.count}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (boost.startDate > 0 && boost.expirationDate > 0) {
                Text(
                    tr("С {0} до {1}", formatDate(boost.startDate), formatDate(boost.expirationDate)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (boost.expirationDate > 0) {
                Text(
                    tr("До {0}", formatDate(boost.expirationDate)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BoostCard(boost: BoostInfo) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Уровень {0}", boost.level), style = MaterialTheme.typography.titleLarge)
        val span = (boost.nextLevelBoosts - boost.currentLevelBoosts).coerceAtLeast(1)
        val progress = if (boost.nextLevelBoosts == 0) 1f
        else ((boost.boosts - boost.currentLevelBoosts).toFloat() / span).coerceIn(0f, 1f)
        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Text(
            if (boost.nextLevelBoosts == 0) tr("Бустов: {0} (максимальный уровень)", boost.boosts)
            else tr("Бустов: {0} из {1} до следующего уровня", boost.boosts, boost.nextLevelBoosts),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (boost.url.isNotBlank()) {
            TextButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, boost.url)
                context.startActivity(Intent.createChooser(send, null))
            }) { Text("Поделиться ссылкой на буст") }
        }
    }
}

// ── Режимы чата ─────────────────────────────────────────────────────────────────────────────────

@Composable
private fun SlowModeTab(
    loaded: Boolean,
    current: Int?,
    steps: List<Int>,
    autoDelete: Int,
    autoDeleteSteps: List<Int>,
    onSelect: (Int) -> Unit,
    onAutoDelete: (Int) -> Unit,
    isChannel: Boolean = false,
    discussionLoaded: Boolean = false,
    discussionChatId: Long? = null,
    discussionTitle: String? = null,
    onPickDiscussion: () -> Unit = {},
    onUnlinkDiscussion: () -> Unit = {},
    reactionsLoaded: Boolean = false,
    reactionsEmojis: List<String>? = null,
    onPickReactions: () -> Unit = {},
    paidPriceLoaded: Boolean = false,
    paidPrice: Long = 0L,
    paidPriceEditable: Boolean = false,
    onPickPaidPrice: () -> Unit = {},
    forumLoaded: Boolean = false,
    isForum: Boolean? = null,
    onToggleForum: (Boolean) -> Unit = {},
    isBasicGroupOwner: Boolean = false,
    onUpgradeBasicGroup: () -> Unit = {},
) {
    if (!loaded) {
        Centered { LoadingIndicator(contained = true) }
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val cards = buildList<@Composable () -> Unit> {
            if (current != null) add {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Медленный режим", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Участники смогут отправлять не больше одного сообщения за выбранный интервал. На админов это не распространяется.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ConnectedChoiceGroup(
                        options = steps,
                        selected = steps.minByOrNull { kotlin.math.abs(it - current) } ?: 0,
                        label = { GroupAdminRepository.formatDelay(it) },
                        onSelect = onSelect,
                    )
                }
            }
            add {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Автоудаление сообщений", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Новые сообщения в чате будут удаляться через выбранный срок.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ConnectedChoiceGroup(
                        options = autoDeleteSteps,
                        selected = autoDeleteSteps.minByOrNull { kotlin.math.abs(it - autoDelete) } ?: 0,
                        label = { GroupAdminRepository.formatAutoDelete(it) },
                        onSelect = onAutoDelete,
                    )
                }
            }
            if (isChannel && discussionLoaded) {
                add {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Группа обсуждения", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Комментарии к постам канала будут приходить в выбранную группу.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            discussionTitle ?: "Не выбрана",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (discussionTitle != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onPickDiscussion) {
                                Text(if (discussionChatId != null) "Изменить" else "Выбрать")
                            }
                            if (discussionChatId != null) {
                                TextButton(onClick = onUnlinkDiscussion) { Text("Отвязать") }
                            }
                        }
                    }
                }
            }
            if (reactionsLoaded) {
                add {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Реакции", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (reactionsEmojis == null) {
                                tr("Разрешены все реакции.")
                            } else {
                                tr("Разрешены только выбранные реакции ({0}).", reactionsEmojis.size)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onPickReactions) { Text("Настроить") }
                    }
                }
            }
            if (paidPriceLoaded && (paidPriceEditable || paidPrice > 0L)) {
                add {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Платные сообщения", style = MaterialTheme.typography.titleMedium)
                        TelegramStarText(
                            if (paidPrice > 0L) {
                                tr("Отправка сообщения стоит ⭐ {0}.", paidPrice)
                            } else {
                                tr("Платные сообщения выключены.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (paidPriceEditable) {
                            Button(onClick = onPickPaidPrice) { Text("Изменить") }
                        }
                    }
                }
            }
            if (forumLoaded && isForum != null) {
                add {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Форум", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Сообщения группы группируются по темам, как в канале.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        RightSwitch("Режим форума", isForum == true, onToggleForum)
                    }
                }
            }
            if (isBasicGroupOwner) {
                add {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(tr("Тип группы"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            tr("Базовая группа ограничена по числу участников и возможностям. Преобразование в супергруппу необратимо."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onUpgradeBasicGroup) {
                            Text(tr("Преобразовать в супергруппу"))
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            cards.forEachIndexed { i, card -> SegmentTile(i, cards.size) { card() } }
        }
    }
}

private val StandardReactions = listOf(
    "❤️", "👍", "👎", "🔥", "🥰", "👏", "😁", "🤔", "🤯", "😱", "🤬", "😢",
    "😍", "🤩", "🤮", "💩", "🙏", "👌", "🕊", "🤡", "🥱", "🥴", "😴", "😘",
    "🌭", "🍌", "🍓", "🍾", "💯", "🤣", "⚡", "🏆", "💔", "🤨", "😐", "🤓",
    "😇", "🥳", "🤝", "🤗", "🫡",
)

@Composable
private fun ReactionEmojiPicker(selected: Set<String>, onToggle: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StandardReactions.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { emoji ->
                    FilterChip(
                        selected = emoji in selected,
                        onClick = { onToggle(emoji) },
                        label = { Text(emoji) },
                    )
                }
            }
        }
    }
}
