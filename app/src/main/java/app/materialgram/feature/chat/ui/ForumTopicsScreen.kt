package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.activity.compose.BackHandler
import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.RectangleShape
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.glassTopBar
import app.materialgram.core.ui.glass.plateColor
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.feature.settings.component.segmentShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.OutlinedTextField
import app.materialgram.core.ui.component.LoadingIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import app.materialgram.core.i18n.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import app.materialgram.core.settings.SavedViewPrefs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.materialgram.core.di.AppContainer
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.ForumTopicItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import app.materialgram.core.ui.animateItemSmooth

/**
 * Вход в чат: если это форум (группа с темами) и тема не выбрана, показываем список тем,
 * иначе обычный экран чата (для форума — внутри выбранной темы).
 */
@Composable
fun ChatOrTopics(
    container: AppContainer,
    chatId: Long,
    messageId: Long,
    topicId: Int,
    onBack: () -> Unit,
    onOpenTopic: (Int) -> Unit,
    onOpenChatProfile: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onCall: (Long, Boolean) -> Unit,
    onOpenComments: (Long, Long) -> Unit = { _, _ -> },
    onOpenForward: (Long, Long) -> Unit = { _, _ -> },
    showBack: Boolean = true,
) {
    val skipCheck = topicId != 0 || messageId != 0L
    val forum by produceState<Boolean?>(if (skipCheck) false else null, chatId, topicId, messageId) {
        if (!skipCheck) value = container.chatRepository.isForum(chatId)
    }
    val byTopics by SavedViewPrefs.state(LocalContext.current).collectAsState()
    val checkSaved = byTopics && !skipCheck
    val saved by produceState<Boolean?>(if (checkSaved) null else false, chatId, checkSaved) {
        value = if (checkSaved) container.chatRepository.isSavedMessages(chatId) else false
    }
    when {
        forum == null || saved == null -> {
            BackHandler(enabled = showBack, onBack = onBack)
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            ) {
                LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
                if (showBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 4.dp, start = 4.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                    }
                }
            }
        }

        forum == true -> ForumTopicsScreen(
            repository = container.chatRepository,
            chatId = chatId,
            showBack = showBack,
            onBack = onBack,
            onOpenTopic = onOpenTopic,
            onOpenChatProfile = onOpenChatProfile,
        )

        saved == true -> SavedMessagesHost(
            container = container,
            chatId = chatId,
            onBack = onBack,
            onOpenChatProfile = onOpenChatProfile,
            onOpenProfile = onOpenProfile,
            onCall = onCall,
            onOpenComments = onOpenComments,
            onOpenForward = onOpenForward,
            showBack = showBack,
        )

        else -> {
            val vm: ChatViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                key = "chat-$chatId-$topicId",
                factory = ChatViewModel.factory(
                    repository = container.chatRepository,
                    chatId = chatId,
                    settings = container.settings,
                    initialMessageId = messageId,
                    topicId = topicId,
                ),
            )
            ChatScreen(
                container = container,
                viewModel = vm,
                onBack = onBack,
                onOpenChatProfile = onOpenChatProfile,
                onOpenProfile = onOpenProfile,
                onCall = onCall,
                onOpenComments = onOpenComments,
                onOpenForward = onOpenForward,
                showBack = showBack,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumTopicsScreen(
    repository: ChatRepository,
    chatId: Long,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenTopic: (Int) -> Unit,
    onOpenChatProfile: () -> Unit,
) {
    var topics by remember { mutableStateOf<List<ForumTopicItem>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val canCreate by produceState(false, chatId) { value = repository.canCreateForumTopics(chatId) }
    var createOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ForumTopicItem?>(null) }
    var actionsTarget by remember { mutableStateOf<ForumTopicItem?>(null) }
    var deleteTarget by remember { mutableStateOf<ForumTopicItem?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val title by produceState("", chatId) {
        value = runCatching { repository.getChatTitle(chatId) }.getOrDefault("")
    }

    fun runAction(block: suspend () -> Unit) {
        scope.launch {
            runCatching { block() }
                .onSuccess { reloadKey++ }
                .onFailure { e ->
                    Toast.makeText(context, e.message ?: tr("Не удалось выполнить действие"), Toast.LENGTH_SHORT).show()
                }
        }
    }

    LaunchedEffect(chatId, reloadKey) {
        suspend fun load() {
            runCatching { repository.loadForumTopics(chatId) }
                .onSuccess { topics = it; failed = false }
                .onFailure { if (topics == null) failed = true }
        }
        load()
        // Новое сообщение в любой теме обновляет последнюю строку и счётчик.
        repository.newMessages.filter { it.chatId == chatId }.collectLatest {
            delay(300)
            load()
        }
    }

    // Оформление как у списка чатов: стеклянная верхняя панель с размытием, список сегментированных плашек.
    val backdrop = rememberBackdropState()
    val glass = LocalGlass.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = topInset + 56.dp

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().backdropSource(backdrop).background(MaterialTheme.colorScheme.background)) {
            val list = topics
            when {
                list == null && failed -> Text(
                    "Не удалось загрузить темы",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                list == null -> LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
                list.isEmpty() -> Text(
                    "Тем пока нет",
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = barHeight + 8.dp,
                        bottom = bottomInset + if (canCreate) 96.dp else 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(list, key = { _, t -> t.id }, contentType = { _, _ -> "forum-topic" }) { index, topic ->
                        Surface(
                            modifier = animateItemSmooth().fillMaxWidth(),
                            shape = segmentShape(index, list.size),
                            color = plateColor(PlateArea.Chats),
                        ) {
                            TopicRow(
                                topic = topic,
                                onClick = { onOpenTopic(topic.id) },
                                onLongClick = { actionsTarget = topic },
                            )
                        }
                    }
                }
            }
        }

        // Верхняя панель — та же стеклянная, что в списке чатов и в чате.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(barHeight)
                .glassTopBar(backdrop, glass),
        ) {
            Row(
                Modifier
                    .padding(top = topInset)
                    .height(56.dp)
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад")) }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f).clickable(onClick = onOpenChatProfile)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Темы",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (canCreate) {
            ExtendedFloatingActionButton(
                onClick = { createOpen = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Новая тема") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomInset + 16.dp),
            )
        }
    }

    if (createOpen) {
        TopicNameDialog(
            title = "Новая тема",
            initialName = "",
            confirmLabel = "Создать",
            showColors = true,
            onDismiss = { createOpen = false },
            onConfirm = { name, color ->
                createOpen = false
                scope.launch {
                    runCatching { repository.createForumTopic(chatId, name, color) }
                        .onSuccess { id -> reloadKey++; onOpenTopic(id) }
                        .onFailure { e ->
                            Toast.makeText(context, e.message ?: tr("Не удалось создать тему"), Toast.LENGTH_SHORT).show()
                        }
                }
            },
        )
    }

    renameTarget?.let { target ->
        TopicNameDialog(
            title = "Переименовать тему",
            initialName = target.name,
            confirmLabel = "Сохранить",
            showColors = false,
            onDismiss = { renameTarget = null },
            onConfirm = { name, _ ->
                renameTarget = null
                runAction { repository.editForumTopic(chatId, target.id, name) }
            },
        )
    }

    deleteTarget?.let { target ->
        AppDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить тему?") },
            text = { Text(tr("Тема «{0}» и все её сообщения будут удалены.", target.name)) },
            confirmButton = {
                DialogActionButton(text = "Удалить", destructive = true, onClick = {
                    deleteTarget = null
                    runAction { repository.deleteForumTopic(chatId, target.id) }
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { deleteTarget = null }, primary = false) },
        )
    }

    actionsTarget?.let { target ->
        AppDialog(
            onDismissRequest = { actionsTarget = null },
            title = { Text(target.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    TopicActionRow(Icons.Filled.Edit, "Переименовать") {
                        actionsTarget = null
                        renameTarget = target
                    }
                    if (!target.isGeneral) {
                        TopicActionRow(
                            if (target.isClosed) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            if (target.isClosed) "Открыть тему" else "Закрыть тему",
                        ) {
                            actionsTarget = null
                            runAction { repository.setForumTopicClosed(chatId, target.id, !target.isClosed) }
                        }
                        TopicActionRow(
                            Icons.Filled.PushPin,
                            if (target.isPinned) "Открепить" else "Закрепить",
                        ) {
                            actionsTarget = null
                            runAction { repository.setForumTopicPinned(chatId, target.id, !target.isPinned) }
                        }
                        TopicActionRow(Icons.Filled.Delete, "Удалить", danger = true) {
                            actionsTarget = null
                            deleteTarget = target
                        }
                    }
                }
            },
            confirmButton = { DialogActionButton(text = "Закрыть", onClick = { actionsTarget = null }) },
        )
    }
}

private val TopicColors = listOf(0x6FB9F0, 0xFFD67E, 0xCB86DB, 0x8EEE98, 0xFF93B2, 0xFB6F5F)

@Composable
private fun TopicActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TopicNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    showColors: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, color: Int) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var color by remember { mutableIntStateOf(TopicColors.first()) }
    val trimmed = name.trim()
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(128) },
                    label = { Text("Название темы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showColors) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TopicColors.forEach { c ->
                            val selected = color == c
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF000000.toInt() or c))
                                    .clickable { color = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogActionButton(text = confirmLabel, onClick = { onConfirm(trimmed, color) }, enabled = trimmed.isNotEmpty())
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopicRow(topic: ForumTopicItem, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    val accent = Color(0xFF000000.toInt() or topic.color)
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (topic.isGeneral) "#" else topic.name.firstOrNull()?.uppercase() ?: "#",
                color = accent,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        topic.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (topic.isClosed) {
                        Icon(
                            Icons.Filled.Lock, contentDescription = tr("Тема закрыта"),
                            modifier = Modifier.padding(start = 6.dp).size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    formatTopicTime(topic.lastDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val preview = if (topic.lastSender.isNotEmpty()) "${topic.lastSender}: ${topic.lastText}" else topic.lastText
                Text(
                    preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (topic.unread > 0) {
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            topic.unread.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                } else if (topic.isPinned) {
                    Icon(
                        Icons.Filled.PushPin, contentDescription = tr("Закреплена"),
                        modifier = Modifier.padding(start = 8.dp).size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun formatTopicTime(date: Int): String {
    if (date == 0) return ""
    val ms = date * 1000L
    val dayMs = 24L * 60 * 60 * 1000
    val pattern = if (System.currentTimeMillis() - ms < dayMs) "HH:mm" else "dd.MM"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}