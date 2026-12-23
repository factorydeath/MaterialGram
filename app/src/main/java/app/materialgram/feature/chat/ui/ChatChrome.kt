@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.chat.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialShapes
import androidx.graphics.shapes.Morph
import androidx.compose.material3.FilledIconButton
import app.materialgram.core.ui.component.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloatAsState
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.core.ui.rememberReduceMotion
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import app.materialgram.feature.chat.location.LocationDialog
import app.materialgram.feature.chat.location.LocationMessage
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.di.AppContainer
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.Haptics
import app.materialgram.core.ui.component.ChatWallpaper
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.core.ui.component.LocalOpenUsername
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.component.TextButton
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.ui.component.openExternally
import app.materialgram.feature.badge.ui.MaterialGramBadge
import app.materialgram.feature.chat.data.AvailableReactionsInfo
import app.materialgram.feature.chat.data.ChatDraft
import app.materialgram.feature.chat.data.ChatRepository.InlineQueryButton
import app.materialgram.feature.chat.data.ChatRepository.InlineResultItem
import app.materialgram.feature.chat.data.ChatRepository.InlineResultKind
import app.materialgram.feature.chat.data.DraftEmoji
import app.materialgram.feature.chat.data.ReplyKeyKind
import app.materialgram.feature.chat.data.ReplyKeyboardItem
import app.materialgram.feature.chat.data.ReplyRef
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.glassTopBar
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.core.ui.rememberHaptics
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.foundation.lazy.LazyRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import app.materialgram.core.i18n.Localization
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubble
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MediaKind
import app.materialgram.feature.chat.data.MessageItem
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
            IconButton(onClick = { onCall(true) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.Videocam, tr("Видеозвонок")) }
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
                    val annotated = remember(pin.text, pin.emojis) { annotatedWithCustomEmojis(pin.text, pin.emojis) }
                    val inline = rememberEmojiInlineContent(pin.emojis, viewModel, 14.sp, viewModel.animateEmoji)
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
                            inlineContent = inline,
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

