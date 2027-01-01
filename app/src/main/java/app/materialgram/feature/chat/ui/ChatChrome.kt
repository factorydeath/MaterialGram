@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.chat.ui

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.component.rememberTelegramStarInlineMap
import app.materialgram.core.ui.component.withTelegramStars
import app.materialgram.feature.badge.ui.MaterialGramBadge
import kotlinx.coroutines.flow.Flow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width

internal fun copyToClipboard(context: android.content.Context, text: String) {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java)
    cm?.setPrimaryClip(android.content.ClipData.newPlainText("MaterialGram", text))
}

@Composable
internal fun ScrollDownFab(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(spring(stiffness = 600f)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Вниз")) }
    }
}

// ───────────────────────── Top bar ─────────────────────────

@Composable
internal fun SelectionTopBar(
    count: Int,
    canCopy: Boolean,
    onClear: () -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = 50.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClear, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Close, contentDescription = tr("Снять выделение"))
        }
        Spacer(Modifier.width(6.dp))
        Text(
            count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (canCopy) {
            IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = tr("Копировать"))
            }
        }
        IconButton(onClick = onForward, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("Переслать"))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Удалить"))
        }
    }
}

@Composable
internal fun ChatTopBar(
    title: String,
    badgeId: Long = 0L,
    emojiStatusId: Long = 0L,
    viewModel: ChatViewModel,
    subtitle: String,
    typing: Boolean,
    online: Boolean,
    avatarFileId: Int?,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<app.materialgram.feature.chat.data.FileState>,
    showBack: Boolean,
    onBack: () -> Unit,
    onTitleClick: (() -> Unit)?,
    canCall: Boolean,
    onCall: (Boolean) -> Unit,
    overflowOpen: Boolean,
    onOverflow: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onCalendar: (() -> Unit)? = null,
    onScheduled: (() -> Unit)? = null,
    onClearHistory: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .heightIn(min = 50.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
        }
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .let { if (onTitleClick != null) it.clickable(onClick = onTitleClick) else it }
                .padding(vertical = 3.dp, horizontal = if (showBack) 2.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FileAvatar(title = title, fileId = avatarFileId, fileState = fileState, size = 42.dp)
            Spacer(Modifier.size(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    MaterialGramBadge(badgeId, Modifier.padding(start = 4.dp), size = 16.dp)
                    if (emojiStatusId != 0L) {
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.size(16.dp)) {
                            CustomEmojiView(
                                id = emojiStatusId,
                                viewModel = viewModel,
                                animated = viewModel.animateEmoji,
                                allowVideo = false,
                                fallbackSize = 13.sp,
                            )
                        }
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (typing || online) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (canCall) {
            IconButton(onClick = { onCall(false) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.Call, tr("Позвонить")) }
        }
        Box {
            IconButton(onClick = { onOverflow(true) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.MoreVert, tr("Ещё")) }
            DropdownMenu(
                expanded = overflowOpen,
                onDismissRequest = { onOverflow(false) },
                shape = RoundedCornerShape(20.dp),
            ) {
                DropdownMenuItem(
                    text = { Text("Поиск") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    onClick = { onOverflow(false); onSearch() },
                )
                if (onCalendar != null) {
                    DropdownMenuItem(
                        text = { Text(tr("Перейти к дате")) },
                        leadingIcon = { Icon(Icons.Filled.CalendarMonth, null) },
                        onClick = { onOverflow(false); onCalendar() },
                    )
                }
                if (canCall) {
                    DropdownMenuItem(
                        text = { Text(tr("Видеозвонок")) },
                        leadingIcon = { Icon(Icons.Filled.Videocam, null) },
                        onClick = { onOverflow(false); onCall(true) },
                    )
                }
                if (onScheduled != null) {
                    DropdownMenuItem(
                        text = { Text("Запланированные") },
                        leadingIcon = { Icon(Icons.Filled.Schedule, null) },
                        onClick = { onOverflow(false); onScheduled() },
                    )
                }
                if (onClearHistory != null) {
                    DropdownMenuItem(
                        text = { Text("Очистить историю") },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) },
                        onClick = { onOverflow(false); onClearHistory() },
                    )
                }
                if (onTitleClick != null) {
                    DropdownMenuItem(
                        text = { Text("Профиль") },
                        onClick = { onOverflow(false); onTitleClick() },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChatSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    state: ChatSearchState,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .heightIn(min = 52.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Закрыть поиск"))
        }
        Surface(
            modifier = Modifier.weight(1f).heightIn(min = 40.dp),
            shape = CircleShape,
            color = scheme.surfaceContainerHighest.copy(alpha = 0.7f),
        ) {
            Box(
                Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        "Поиск по чату…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (state.ids.isNotEmpty()) {
            Spacer(Modifier.width(4.dp))
            Text(
                "${state.index + 1}/${state.ids.size}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            IconButton(onClick = onPrev, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Раньше"))
            }
            IconButton(onClick = onNext, enabled = state.index > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Позже"))
            }
        }
    }
}

@Composable
internal fun PinnedBar(
    text: String,
    emojis: List<CustomEmojiSpan> = emptyList(),
    viewModel: ChatViewModel,
    count: Int,
    onClick: () -> Unit,
    onOpenList: () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val cleanText = remember(text) { text.replace('\r', ' ').replace('\n', ' ') }
    val annotated = remember(cleanText, emojis) { annotatedWithCustomEmojis(cleanText, emojis) }
    val inline = rememberEmojiInlineContent(emojis, viewModel, 13.sp, viewModel.animateEmoji)
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick)) {
        Row(
            Modifier.height(IntrinsicSize.Min).padding(start = 16.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(scheme.primary))
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (count > 1) tr("Закреплённое сообщение ({0})", count) else "Закреплённое сообщение",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = annotated,
                    style = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurfaceVariant),
                    inlineContent = inline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenList, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.PushPin, contentDescription = tr("Все закреплённые"), tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ───────────────────────── Message list ─────────────────────────

@Composable
internal fun PinnedMessagesSheet(
    items: List<app.materialgram.feature.chat.data.PinnedItem>,
    viewModel: ChatViewModel,
    onJump: (Long) -> Unit,
    onUnpin: (Long) -> Unit,
    onUnpinAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Закреплённые ({0})", items.size),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (items.size > 1) {
                    TextButton(onClick = onUnpinAll) {
                        Text(tr("Открепить все"))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(items, key = { it.id }, contentType = { "pin" }) { pin ->
                    val annotated = remember(pin.text, pin.emojis) {
                        annotatedWithCustomEmojis(pin.text, pin.emojis).withTelegramStars()
                    }
                    val inline = rememberEmojiInlineContent(pin.emojis, viewModel, 14.sp, viewModel.animateEmoji)
                    val starInline = rememberTelegramStarInlineMap()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { onJump(pin.id) })
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = annotated,
                            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            inlineContent = inline + starInline,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onUnpin(pin.id) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Открепить"), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

/** Панель выбора чата для пересылки сообщения (с поиском и опцией «Без автора»). */
@Composable
internal fun ForwardTargetSheet(
    count: Int = 1,
    chats: List<app.materialgram.feature.chat.data.ChatItem>,
    onForward: (chatId: Long, removeSender: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var hideSender by remember { mutableStateOf(false) }
    val filtered = remember(chats, query) {
        val q = query.trim()
        chats.filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                if (count > 1) tr("Переслать сообщения ({0})", count) else tr("Переслать сообщение"),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск чата…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(onClick = { hideSender = !hideSender })
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Скрыть имя отправителя", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = hideSender, onCheckedChange = { hideSender = it })
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(filtered, key = { it.id }, contentType = { "forward-target" }) { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { onForward(item.id, hideSender) })
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        app.materialgram.core.ui.component.Avatar(
                            title = item.title,
                            path = item.avatarPath,
                            size = 40.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

