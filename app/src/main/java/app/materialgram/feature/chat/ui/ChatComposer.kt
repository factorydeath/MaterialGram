@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.chat.ui

import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.animation.expandHorizontally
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
import androidx.compose.material.icons.filled.AutoAwesome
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

internal val QuickReactions = listOf("👍", "❤️", "🔥", "😂", "😮", "😢", "👎")

/** Что сейчас делает поле ввода помимо обычной отправки. */
internal enum class ComposerButtonKind { Voice, Round, Send, Confirm }

/** Общая высота элементов строки ввода: скрепка, поле и кнопка справа ровно в одну линию. */
internal val ComposerHeight = 48.dp

internal sealed interface ComposerMode {
    data object Idle : ComposerMode
    data class Reply(val message: MessageItem, val quote: String? = null, val author: String = "") : ComposerMode
    data class Edit(val message: MessageItem) : ComposerMode
}

/** Сохраняет текст и выделение поля ввода при повороте/пересоздании Activity. */
internal val TextFieldValueSaver = listSaver<TextFieldValue, Any>(
    save = { listOf(it.text, it.selection.start, it.selection.end) },
    restore = { TextFieldValue(it[0] as String, TextRange(it[1] as Int, it[2] as Int)) },
)

/** Кастомные эмодзи хранятся тройками offset/length/id. */
internal val EmojiSpansSaver = listSaver<List<CustomEmojiSpan>, Any>(
    save = { spans -> spans.flatMap { listOf(it.offset, it.length, it.id) } },
    restore = { flat ->
        flat.chunked(3).map { CustomEmojiSpan(it[0] as Int, it[1] as Int, it[2] as Long) }
    },
)

/**
 * Пересчитывает позиции премиум-эмодзи после правки текста.
 * Находим общий префикс/суффикс: всё, что после вставки/удаления, сдвигается,
 * а эмодзи, чей текст был изменён или удалён, убираем — отправлять битую сущность нельзя.
 */
internal fun adjustEmojiSpans(
    spans: List<CustomEmojiSpan>,
    oldText: String,
    newText: String,
): List<CustomEmojiSpan> {
    if (spans.isEmpty() || oldText == newText) return spans
    val maxPrefix = minOf(oldText.length, newText.length)
    var prefix = 0
    while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++
    val maxSuffix = minOf(oldText.length - prefix, newText.length - prefix)
    var suffix = 0
    while (
        suffix < maxSuffix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) suffix++
    val oldChangedEnd = oldText.length - suffix
    val delta = newText.length - oldText.length
    return spans.mapNotNull { span ->
        val spanEnd = span.offset + span.length
        when {
            spanEnd <= prefix -> span
            span.offset >= oldChangedEnd -> span.copy(offset = span.offset + delta)
            else -> null
        }
    }
}

/**
 * Экран чата в Material 3 Expressive.
 *
 * Верхняя панель — TopAppBar с аватаркой и статусом, пузыри — тональные контейнеры M3
 * (исходящие — primaryContainer, входящие — surfaceContainerHigh) с большим внешним
 * и малым «хвостовым» скруглением, поле ввода — pill TextField + FAB отправки/микрофона.
 */
@Composable
internal fun InlineResultsBar(
    state: InlineQueryUiState,
    fileState: (Int) -> Flow<app.materialgram.feature.chat.data.FileState>,
    onPick: (InlineResultItem) -> Unit,
    onMore: () -> Unit,
    onButton: (InlineQueryButton) -> Unit,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Filled.SmartButton,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                "@" + state.username,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                state.query.ifBlank { tr("inline-запрос") },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (state.loading) {
                LoadingIndicator(Modifier.size(18.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("Закрыть"),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        val error = state.error
        when {
            error != null -> Text(
                error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            !state.loading && state.items.isEmpty() -> Text(
                tr("Ничего не найдено"),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.loading && state.items.isEmpty() -> Text(
                tr("Ищем у бота…"),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.items, key = { it.queryId.toString() + ":" + it.id }, contentType = { "inline-result" }) { item ->
                    InlineResultCard(
                        item = item,
                        fileState = fileState,
                        enabled = !state.sending,
                        onClick = { onPick(item) },
                    )
                }
                if (state.nextOffset.isNotEmpty()) {
                    item("more") {
                        InlineMoreCard(loading = state.loadingMore, onClick = onMore)
                    }
                }
            }
        }
        state.button?.let { button ->
            TextButton(
                onClick = { onButton(button) },
                modifier = Modifier.align(Alignment.End).padding(horizontal = 8.dp),
            ) {
                Text(button.text)
            }
        }
    }
}

@Composable
internal fun InlineResultCard(
    item: InlineResultItem,
    fileState: (Int) -> Flow<app.materialgram.feature.chat.data.FileState>,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(148.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                if (item.thumbnailFileId != null) {
                    FileAvatar(
                        title = item.title,
                        fileId = item.thumbnailFileId,
                        fileState = fileState,
                        size = 56.dp,
                        shape = RoundedCornerShape(12.dp),
                    )
                } else {
                    InlineKindIcon(item.kind)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.description.isNotBlank()) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun InlineKindIcon(kind: InlineResultKind) {
    Icon(
        when (kind) {
            InlineResultKind.ARTICLE -> Icons.AutoMirrored.Filled.Article
            InlineResultKind.PHOTO -> Icons.Filled.Image
            InlineResultKind.ANIMATION -> Icons.Filled.GifBox
            InlineResultKind.VIDEO -> Icons.Filled.Movie
            InlineResultKind.DOCUMENT -> Icons.Filled.Description
            InlineResultKind.AUDIO -> Icons.Filled.MusicNote
            InlineResultKind.VOICE -> Icons.Filled.Mic
            InlineResultKind.STICKER -> Icons.Filled.EmojiEmotions
            InlineResultKind.LOCATION, InlineResultKind.VENUE -> Icons.Filled.Place
            InlineResultKind.CONTACT -> Icons.Filled.Person
            InlineResultKind.GAME -> Icons.Filled.SportsEsports
        },
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp),
    )
}

@Composable
internal fun InlineMoreCard(loading: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(96.dp).clickable(enabled = !loading, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(Modifier.height(118.dp), contentAlignment = Alignment.Center) {
            if (loading) {
                LoadingIndicator(Modifier.size(24.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Ещё"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ───────────────────────── Composer ─────────────────────────

/** Начало хэштега в конце [draft] (текст после «#», возможно пустой); null, если в конце нет набираемого тега. */
internal fun trailingHashtagPrefix(draft: String): String? {
    val i = draft.lastIndexOf('#')
    if (i < 0) return null
    if (i > 0 && !draft[i - 1].isWhitespace()) return null
    val prefix = draft.substring(i + 1)
    return prefix.takeIf { p -> p.length <= 64 && p.all { it.isLetterOrDigit() || it == '_' } }
}

@Composable
internal fun Composer(
    modifier: Modifier = Modifier,
    mode: ComposerMode,
    draft: TextFieldValue,
    onDraft: (TextFieldValue) -> Unit,
    enterToSend: Boolean = false,
    hashtags: List<String> = emptyList(),
    onPickHashtag: (String) -> Unit = {},
    onForgetHashtag: (String) -> Unit = {},
    onCancelMode: () -> Unit,
    paidStars: Long,
    placeholderOverride: String? = null,
    pickerOpen: Boolean,
    attachOpen: Boolean = false,
    hasReplyKeyboard: Boolean = false,
    replyKeyboardOpen: Boolean = false,
    onToggleReplyKeyboard: () -> Unit = {},
    hasBotCommands: Boolean = false,
    botCommandsOpen: Boolean = false,
    onToggleBotCommands: () -> Unit = {},
    botMenu: app.materialgram.feature.chat.data.BotMenu? = null,
    onOpenBotMenu: (app.materialgram.feature.chat.data.BotMenu) -> Unit = {},
    voiceRecording: Boolean = false,
    onVoicePress: () -> Unit = {},
    onVoiceDrag: (Float, Float) -> Unit = { _, _ -> },
    onVoiceRelease: () -> Unit = {},
    onRoundClick: () -> Unit = {},
    onRoundHoldStart: () -> Unit = {},
    onRoundHoldDrag: (Float, Float) -> Unit = { _, _ -> },
    onRoundHoldRelease: () -> Unit = {},
    roundMode: Boolean = false,
    onRoundModeChange: (Boolean) -> Unit = {},
    onTogglePicker: () -> Unit,
    onFieldFocus: () -> Unit,
    onAttach: () -> Unit,
    onSend: () -> Unit,
    onSendSilent: () -> Unit = {},
    canSchedule: Boolean = true,
    canEffect: Boolean = true,
    onSendOptions: () -> Unit = {},
    /** Выбранный эффект сообщения (эмодзи); null — без эффекта. */
    effectEmoji: String? = null,
    onPickEffect: () -> Unit = {},
    onClearEffect: () -> Unit = {},
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val hasText = draft.text.isNotBlank()
    // Пустую подпись к медиа можно отправить в режиме правки — это удаляет подпись.
    val canSubmit = hasText || (mode is ComposerMode.Edit && mode.message.media != null)
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Surface(
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth()
            .let {
                if (imeVisible || pickerOpen || attachOpen || replyKeyboardOpen) it
                else it.padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            },
    ) {
        Column {
            // Подсказки хэштегов; долгое нажатие убирает тег из недавних.
            AnimatedVisibility(
                visible = hashtags.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(hashtags, key = { it }, contentType = { "hashtag" }) { tag ->
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.5f),
                            modifier = Modifier.clip(CircleShape)
                                .combinedClickable(onClick = { onPickHashtag(tag) }, onLongClick = { onForgetHashtag(tag) }),
                        ) {
                            Text(
                                "#$tag",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = mode !is ComposerMode.Idle,
                enter = slideInVertically { it } + fadeIn() + expandVertically(),
                exit = slideOutVertically { it } + fadeOut() + shrinkVertically(),
            ) {
                val (icon, label, preview) = when (mode) {
                    is ComposerMode.Reply -> {
                        val title = when {
                            !mode.quote.isNullOrBlank() && mode.author.isNotBlank() -> tr("Цитата · {0}", mode.author)
                            !mode.quote.isNullOrBlank() -> tr("Цитата")
                            mode.author.isNotBlank() -> tr("Ответ · {0}", mode.author)
                            else -> tr("Ответ")
                        }
                        val rawPreview = mode.quote?.takeIf { it.isNotBlank() } ?: mode.message.summary
                        Triple(Icons.AutoMirrored.Filled.Reply, title, rawPreview.replace('\r', ' ').replace('\n', ' '))
                    }
                    is ComposerMode.Edit -> Triple(
                        Icons.Filled.Edit,
                        tr("Редактирование"),
                        mode.message.text.replace('\r', ' ').replace('\n', ' '),
                    )
                    ComposerMode.Idle -> Triple(Icons.AutoMirrored.Filled.Reply, "", "")
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.54f),
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 4.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val barW = 3.dp.toPx()
                                val vPad = 8.dp.toPx()
                                val h = (size.height - vPad * 2f).coerceAtLeast(barW)
                                drawRoundRect(
                                    color = scheme.primary,
                                    topLeft = androidx.compose.ui.geometry.Offset(10.dp.toPx(), vPad),
                                    size = androidx.compose.ui.geometry.Size(barW, h),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
                                )
                            }
                            .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onCancelMode, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, tr("Отмена"), tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = effectEmoji != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.54f),
                    contentColor = Color.White,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(effectEmoji.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Эффект сообщения"), style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = onClearEffect, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Close,
                                tr("Убрать эффект"),
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                if (botMenu != null) {
                    FilledIconButton(
                        onClick = { onOpenBotMenu(botMenu) },
                        modifier = Modifier.size(ComposerHeight),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                        ),
                    ) {
                        Icon(Icons.Filled.SmartButton, botMenu.text)
                    }
                    Spacer(Modifier.size(6.dp))
                }
                FilledIconButton(
                    onClick = onAttach,
                    modifier = Modifier.size(ComposerHeight),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.5f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Filled.AttachFile, tr("Прикрепить"))
                }

                Spacer(Modifier.size(6.dp))

                val currentDraft by rememberUpdatedState(draft)
                val currentOnDraft by rememberUpdatedState(onDraft)
                TextField(
                    value = draft,
                    onValueChange = onDraft,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ComposerHeight)
                        .onFocusChanged { if (it.isFocused) onFieldFocus() }
                        .appendTextContextMenuComponents {
                            if (!currentDraft.selection.collapsed) {
                                separator()
                                item(key = "fmt_bold", label = tr("Жирный")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "**"))
                                    close()
                                }
                                item(key = "fmt_italic", label = tr("Курсив")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "__"))
                                    close()
                                }
                                item(key = "fmt_underline", label = tr("Подчёркнутый")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "++"))
                                    close()
                                }
                                item(key = "fmt_strike", label = tr("Зачёркнутый")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "~~"))
                                    close()
                                }
                                item(key = "fmt_mono", label = tr("Моноширинный")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "`"))
                                    close()
                                }
                                item(key = "fmt_spoiler", label = tr("Спойлер")) {
                                    currentOnDraft(wrapSelectionWithMarker(currentDraft, "||"))
                                    close()
                                }
                                item(key = "fmt_quote", label = tr("Цитата")) {
                                    currentOnDraft(quoteSelectionLines(currentDraft))
                                    close()
                                }
                                item(key = "fmt_plain", label = tr("Обычный")) {
                                    currentOnDraft(stripSelectionFormatting(currentDraft))
                                    close()
                                }
                            }
                        },
                    placeholder = {
                        Text(
                            if (paidStars > 0) tr("Сообщение · {0} ★", paidStars)
                            else (placeholderOverride ?: tr("Сообщение")),
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 6,
                    keyboardOptions = if (enterToSend) KeyboardOptions(imeAction = ImeAction.Send) else KeyboardOptions.Default,
                    keyboardActions = if (enterToSend) KeyboardActions(onSend = { if (canSubmit) onSend() }) else KeyboardActions.Default,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Black.copy(alpha = 0.5f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.6f),
                        focusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
                        unfocusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
                        focusedTrailingIconColor = Color.White.copy(alpha = 0.75f),
                        unfocusedTrailingIconColor = Color.White.copy(alpha = 0.75f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    trailingIcon = if (hasReplyKeyboard || hasBotCommands) ({
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (hasBotCommands) {
                                IconButton(onClick = onToggleBotCommands, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        Icons.Filled.Terminal,
                                        tr("Команды"),
                                        tint = if (botCommandsOpen) scheme.primary else Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (hasReplyKeyboard) {
                                IconButton(onClick = onToggleReplyKeyboard, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        if (replyKeyboardOpen) Icons.Filled.Keyboard else Icons.Filled.SmartButton,
                                        tr("Клавиатура бота"),
                                        tint = if (replyKeyboardOpen) scheme.primary else Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }) else null,
                    leadingIcon = {
                        // Иконка смещена правее без изменения раскладки: текст остаётся на месте.
                        IconButton(onClick = onTogglePicker, modifier = Modifier.offset(x = 3.dp)) {
                            AnimatedContent(
                                targetState = pickerOpen,
                                transitionSpec = {
                                    (fadeIn(tween(160, delayMillis = 70)) + scaleIn(spring(0.6f, 500f), initialScale = 0.5f))
                                        .togetherWith(fadeOut(tween(70)) + scaleOut(tween(70), targetScale = 0.5f))
                                        .using(SizeTransform(clip = false))
                                },
                                label = "pickerToggleIcon",
                            ) { open ->
                                Icon(
                                    if (open) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                                    tr(if (open) "Клавиатура" else "Эмодзи"),
                                )
                            }
                        }
                    },
                )

                Spacer(Modifier.size(8.dp))

                // Отправить / голосовое / кружок. Переключение голосовое ↔ кружок — как у тайлов быстрых настроек:
                // круг превращается в скруглённый квадрат (пружина), цвет перетекает, иконка гаснет и появляется заново.
                val kind = when {
                    voiceRecording -> ComposerButtonKind.Voice // во время записи кнопка ничего не активирует: завершает Pill
                    canSubmit && mode is ComposerMode.Edit -> ComposerButtonKind.Confirm
                    canSubmit -> ComposerButtonKind.Send
                    roundMode -> ComposerButtonKind.Round
                    else -> ComposerButtonKind.Voice
                }
                // Форма кнопки: у голосового и кружка одна и та же («печенье»), отправка — круг.
                // Голосовое ↔ кружок форму не меняют: кнопка просто быстро проворачивается (spin ниже).
                val shapeOf = { k: ComposerButtonKind ->
                    when (k) {
                        ComposerButtonKind.Voice, ComposerButtonKind.Round -> MaterialShapes.Cookie9Sided
                        else -> MaterialShapes.Circle
                    }
                }
                // Поворот при смене голосовое ↔ кружок: два оборота (720°) всегда в одну сторону.
                val spin = remember { Animatable(0f) }
                val lastKind = remember { object { var value = kind } }
                LaunchedEffect(kind) {
                    val prev = lastKind.value
                    lastKind.value = kind
                    val micOrRound = { k: ComposerButtonKind -> k == ComposerButtonKind.Voice || k == ComposerButtonKind.Round }
                    if (prev != kind && micOrRound(prev) && micOrRound(kind)) {
                        spin.snapTo(0f)
                        spin.animateTo(720f, tween(480, easing = FastOutSlowInEasing))
                        spin.snapTo(0f)
                    }
                }
                var shapeFrom by remember { mutableStateOf(shapeOf(kind)) }
                var shapeTo by remember { mutableStateOf(shapeOf(kind)) }
                val shapeProgress = remember { Animatable(1f) }
                LaunchedEffect(kind) {
                    val target = shapeOf(kind)
                    if (target !== shapeTo) {
                        shapeFrom = shapeTo
                        shapeTo = target
                        shapeProgress.snapTo(0f)
                        shapeProgress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 700f))
                    }
                }
                val morph = remember(shapeFrom, shapeTo) { Morph(shapeFrom.normalized(), shapeTo.normalized()) }
                val buttonShape = MorphShape(morph, shapeProgress.value)
                val container by animateColorAsState(
                    targetValue = scheme.primary,
                    animationSpec = tween(140),
                    label = "composerContainer",
                )
                val onContainer by animateColorAsState(
                    targetValue = scheme.onPrimary,
                    animationSpec = tween(140),
                    label = "composerContent",
                )

                // Жест голосового: тап — переключить на кружок, удержание ≥280 мс — запись,
                // свайп вверх во время записи — закреп, влево — отмена, отпустил — отправка.
                // pointerInput ловит всё удержание целиком: onClick у кнопки в режиме Voice отключён.
                val pressV by rememberUpdatedState(onVoicePress)
                val dragV by rememberUpdatedState(onVoiceDrag)
                val releaseV by rememberUpdatedState(onVoiceRelease)
                val pressR by rememberUpdatedState(onRoundHoldStart)
                val dragR by rememberUpdatedState(onRoundHoldDrag)
                val releaseR by rememberUpdatedState(onRoundHoldRelease)
                val tapR by rememberUpdatedState(onRoundClick)
                val modeChangeR by rememberUpdatedState(onRoundModeChange)
                val holdGesture = if (kind == ComposerButtonKind.Voice || kind == ComposerButtonKind.Round) {
                    val isRound = kind == ComposerButtonKind.Round
                    Modifier.pointerInput(isRound) {
                        awaitEachGesture {
                            // requireUnconsumed = false: внутренний clickable IconButton успевает поглотить нажатие.
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val pressStart = System.currentTimeMillis()
                            var recording = false
                            var totalX = 0f
                            var totalY = 0f
                            while (true) {
                                val rem = (280L - (System.currentTimeMillis() - pressStart)).coerceAtLeast(1L)
                                val event = if (!recording) withTimeoutOrNull(rem) { awaitPointerEvent() } else awaitPointerEvent()
                                if (event == null) {
                                    recording = true
                                    if (isRound) pressR() else pressV()
                                    haptics(Haptics.Kind.Tick)
                                    continue
                                }
                                val active = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (active == null || !active.pressed) break
                                if (!recording && System.currentTimeMillis() - pressStart >= 280) {
                                    recording = true
                                    if (isRound) pressR() else pressV()
                                    haptics(Haptics.Kind.Tick)
                                }
                                if (recording) {
                                    val delta = active.positionChange()
                                    totalX += delta.x
                                    totalY += delta.y
                                    // Пороги заданы для смещения от точки нажатия, поэтому передаём накопленное.
                                    if (isRound) dragR(totalX, totalY) else dragV(totalX, totalY)
                                }
                            }
                            if (recording) {
                                if (isRound) releaseR() else releaseV()
                            } else if (isRound) {
                                // В режиме кружка тап открывает панель записи, а не прячет её.
                                tapR()
                            } else {
                                modeChangeR(true) // в режиме микрофона тап переключает на кружок
                            }
                        }
                    }
                } else Modifier

                // Долгое нажатие на «Отправить» — отложенная отправка. Жест ловится в Initial-проходе и гасится,
                // чтобы внутренний onClick кнопки не отправил сообщение сразу после отпускания.
                var sendMenuOpen by remember { mutableStateOf(false) }
                val optionsPress by rememberUpdatedState { sendMenuOpen = true }
                val sendOptionsGesture = if (kind == ComposerButtonKind.Send) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            // Отпустили раньше 450 мс — обычный тап, событие не трогаем.
                            val released = withTimeoutOrNull(450) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.none { it.pressed }) break
                                }
                                true
                            }
                            if (released == null) {
                                haptics(Haptics.Kind.Tick)
                                optionsPress()
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                    }
                } else Modifier

                Box {
                    FilledIconButton(
                        onClick = {
                            when (kind) {
                                // Голосовое и кружок живут в holdGesture: тап = смена режима, удержание = запись.
                                ComposerButtonKind.Round, ComposerButtonKind.Voice -> {}
                                else -> {
                                    if (canSubmit) onSend() else onRoundModeChange(!roundMode)
                                }
                            }
                        },
                        modifier = Modifier.size(ComposerHeight).graphicsLayer { rotationZ = spin.value }.then(holdGesture).then(sendOptionsGesture),
                        shape = buttonShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = container,
                            contentColor = onContainer,
                        ),
                    ) {
                        // Fade-through: старая иконка быстро гаснет, новая появляется чуть позже, без сдвига.
                        AnimatedContent(
                            targetState = kind,
                            transitionSpec = {
                                (fadeIn(tween(140, delayMillis = 100)) + scaleIn(tween(140, delayMillis = 100), initialScale = 0.78f))
                                    .togetherWith(fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.78f))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "composerIcon",
                        ) { k ->
                            Icon(
                                when (k) {
                                    ComposerButtonKind.Confirm -> Icons.Filled.Check
                                    ComposerButtonKind.Send -> Icons.AutoMirrored.Filled.Send
                                    ComposerButtonKind.Round -> Icons.Filled.Videocam
                                    ComposerButtonKind.Voice -> Icons.Filled.Mic
                                },
                                contentDescription = tr(
                                    when (k) {
                                        ComposerButtonKind.Confirm, ComposerButtonKind.Send -> "Отправить"
                                        ComposerButtonKind.Round -> "Видеосообщение"
                                        ComposerButtonKind.Voice -> "Голосовое сообщение"
                                    },
                                ),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sendMenuOpen,
                        onDismissRequest = { sendMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Отправить без звука") },
                            leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                            onClick = {
                                sendMenuOpen = false
                                onSendSilent()
                            },
                        )
                        if (canSchedule) {
                            DropdownMenuItem(
                                text = { Text("Отложить отправку") },
                                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                                onClick = {
                                    sendMenuOpen = false
                                    onSendOptions()
                                },
                            )
                        }
                        if (canEffect) {
                            DropdownMenuItem(
                                text = { Text(if (effectEmoji != null) tr("Эффект: {0}", effectEmoji) else tr("Эффект сообщения")) },
                                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                onClick = {
                                    sendMenuOpen = false
                                    onPickEffect()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun JoinBar(channel: Boolean, joining: Boolean, onJoin: () -> Unit) {
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            FilledTonalButton(onClick = onJoin, enabled = !joining) {
                Text(if (channel) "Подписаться" else "Вступить")
            }
        }
    }
}

/** Панель записи голосового: заменяет поле ввода, пока идёт запись. */
@Composable
internal fun VoiceRecordingBar(
    seconds: Int,
    level: Float,
    locked: Boolean,
    tapMode: Boolean,
    cancelled: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = rememberReduceMotion()
    val showButtons = locked || tapMode
    val container by animateColorAsState(
        targetValue = if (cancelled) scheme.errorContainer else scheme.surfaceContainerHigh,
        animationSpec = tween(180),
        label = "voiceContainer",
    )
    val accent by animateColorAsState(
        targetValue = if (cancelled) scheme.error else scheme.primary,
        animationSpec = tween(180),
        label = "voiceAccent",
    )
    val contentColor by animateColorAsState(
        targetValue = if (cancelled) scheme.onErrorContainer else scheme.onSurface,
        animationSpec = tween(180),
        label = "voiceContent",
    )
    val pulse = rememberInfiniteTransition(label = "voicePulse")
    val dotScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(620), RepeatMode.Reverse),
        label = "voiceDotScale",
    )
    val time = "%d:%02d".format(seconds / 60, seconds % 60)
    val hint = when {
        cancelled -> tr("Отпустите, чтобы отменить")
        locked -> tr("Запись закреплена")
        tapMode -> tr("Запись идёт · отправьте или отмените")
        else -> tr("Отпустите — отправить")
    }

    Surface(
        color = container,
        contentColor = contentColor,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = if (cancelled) 0.55f else 0.28f)),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Индикатор записи: пульсирующая точка в мягком круге.
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (cancelled) 0.12f else 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .graphicsLayer {
                                val scale = if (reduceMotion || cancelled) 1f else dotScale
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (cancelled) 0.6f else 1f)),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    AnimatedContent(
                        targetState = time,
                        transitionSpec = {
                            (slideInVertically(tween(160)) { it / 2 } + fadeIn(tween(160)))
                                .togetherWith(slideOutVertically(tween(90)) { -it / 2 } + fadeOut(tween(90)))
                        },
                        label = "voiceTimer",
                    ) { value ->
                        Text(
                            value,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            modifier = Modifier.widthIn(min = 48.dp),
                        )
                    }
                    Text(
                        if (cancelled) tr("отмена") else "/ 1:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cancelled) scheme.error else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(12.dp))
                LiveVoiceWave(
                    level = level,
                    cancelled = cancelled,
                    color = accent,
                    modifier = Modifier.weight(1f).height(40.dp),
                )
                AnimatedVisibility(
                    visible = showButtons,
                    enter = fadeIn(tween(150)) + expandHorizontally(spring(dampingRatio = 0.85f, stiffness = 500f)),
                    exit = fadeOut(tween(100)) + shrinkHorizontally(tween(140)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = onCancel,
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = scheme.surfaceContainerHighest,
                                contentColor = scheme.error,
                            ),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Отмена"), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = onSend,
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = accent,
                                contentColor = if (cancelled) scheme.onError else scheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("Отправить"), modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                when {
                    cancelled -> {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = scheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    locked -> {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    !showButtons -> {
                        WaveHintChip(Icons.Filled.KeyboardArrowUp, tr("Закрепить"))
                        Spacer(Modifier.width(6.dp))
                        WaveHintChip(Icons.AutoMirrored.Filled.ArrowBack, tr("Отмена"))
                        Spacer(Modifier.width(8.dp))
                    }
                }
                AnimatedContent(
                    targetState = hint,
                    transitionSpec = { fadeIn(tween(160)).togetherWith(fadeOut(tween(100))) },
                    label = "voiceHint",
                    modifier = Modifier.weight(1f),
                ) { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cancelled) scheme.error else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveHintChip(icon: ImageVector, text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

private const val WaveSamples = 44
private const val WaveSampleMs = 70L

/** Живая волна записи: плавная зеркальная лента, новые сэмплы въезжают справа. */
@Composable
internal fun LiveVoiceWave(
    level: Float,
    cancelled: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val samples = remember { mutableStateListOf<Float>().apply { repeat(WaveSamples) { add(0.04f) } } }
    val currentLevel by rememberUpdatedState(level)
    val currentCancelled by rememberUpdatedState(cancelled)
    LaunchedEffect(Unit) {
        while (true) {
            val next = if (currentCancelled) {
                (samples.last() * 0.7f).coerceAtLeast(0.03f)
            } else {
                0.04f + currentLevel.coerceIn(0f, 1f) * 0.96f
            }
            samples.removeAt(0)
            samples.add(next)
            delay(WaveSampleMs)
        }
    }
    Canvas(modifier) {
        val n = samples.size
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val maxAmp = (h / 2f - 1.dp.toPx()).coerceAtLeast(1f)
        val step = w / (n - 1).coerceAtLeast(1)
        fun amp(i: Int): Float = samples[i.coerceIn(0, n - 1)].coerceIn(0.04f, 1f)
        val path = Path()
        path.moveTo(0f, cy - amp(0) * maxAmp)
        for (i in 0 until n - 1) {
            val x0 = i * step
            val x1 = (i + 1) * step
            val p0 = amp((i - 1).coerceAtLeast(0))
            val p1 = amp(i)
            val p2 = amp(i + 1)
            val p3 = amp((i + 2).coerceAtMost(n - 1))
            path.cubicTo(
                x0 + (x1 - x0) / 3f,
                cy - (p1 + (p2 - p0) / 6f) * maxAmp,
                x1 - (x1 - x0) / 3f,
                cy - (p2 - (p3 - p1) / 6f) * maxAmp,
                x1,
                cy - p2 * maxAmp,
            )
        }
        path.lineTo(w, cy + amp(n - 1) * maxAmp)
        for (i in n - 1 downTo 1) {
            val x0 = i * step
            val x1 = (i - 1) * step
            val p0 = amp((i + 1).coerceAtMost(n - 1))
            val p1 = amp(i)
            val p2 = amp(i - 1)
            val p3 = amp((i - 2).coerceAtLeast(0))
            path.cubicTo(
                x0 + (x1 - x0) / 3f,
                cy + (p1 + (p2 - p0) / 6f) * maxAmp,
                x1 - (x1 - x0) / 3f,
                cy + (p2 - (p3 - p1) / 6f) * maxAmp,
                x1,
                cy + p2 * maxAmp,
            )
        }
        path.close()
        val alpha = if (cancelled) 0.55f else 1f
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    color.copy(alpha = 0.35f * alpha),
                    color.copy(alpha = 0.9f * alpha),
                    color.copy(alpha = alpha),
                ),
                startX = 0f,
                endX = w,
            ),
        )
        drawLine(
            color = color.copy(alpha = 0.16f * alpha),
            start = Offset(0f, cy),
            end = Offset(w, cy),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@Composable
internal fun ReadOnlyBar() {
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Писать сообщения здесь нельзя",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ───────────────────────── Helpers ─────────────────────────

internal class MorphShape(private val morph: Morph, private val progress: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Outline {
        val path = androidx.compose.ui.graphics.Path()
        val w = size.width
        val h = size.height
        var first = true
        for (c in morph.asCubics(progress)) {
            if (first) {
                path.moveTo(c.anchor0X * w, c.anchor0Y * h)
                first = false
            }
            path.cubicTo(c.control0X * w, c.control0Y * h, c.control1X * w, c.control1Y * h, c.anchor1X * w, c.anchor1Y * h)
        }
        path.close()
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

internal fun wrapSelectionWithMarker(value: TextFieldValue, marker: String): TextFieldValue {
    val t = value.text
    val start = value.selection.min.coerceIn(0, t.length)
    val end = value.selection.max.coerceIn(start, t.length)
    return if (start < end) {
        val selected = t.substring(start, end)
        // Повторное нажатие снимает маркеры, если фрагмент уже обёрнут в них.
        if (selected.startsWith(marker) && selected.endsWith(marker) && selected.length >= marker.length * 2) {
            val unwrapped = selected.substring(marker.length, selected.length - marker.length)
            val next = t.substring(0, start) + unwrapped + t.substring(end)
            TextFieldValue(next, TextRange(start, start + unwrapped.length))
        } else {
            val next = t.substring(0, start) + marker + selected + marker + t.substring(end)
            TextFieldValue(next, TextRange(start + marker.length, end + marker.length))
        }
    } else {
        val next = t.substring(0, start) + marker + marker + t.substring(start)
        TextFieldValue(next, TextRange(start + marker.length))
    }
}

internal fun quoteSelectionLines(value: TextFieldValue): TextFieldValue {
    val t = value.text
    val selStart = value.selection.min.coerceIn(0, t.length)
    val selEnd = value.selection.max.coerceIn(selStart, t.length)
    val blockStart = t.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
    val blockEnd = t.indexOf('\n', selEnd).let { if (it < 0) t.length else it }
    val lines = t.substring(blockStart, blockEnd).split('\n')
    val allQuoted = lines.all { it.startsWith("> ") }
    val transformed = if (allQuoted) {
        lines.joinToString("\n") { it.removePrefix("> ") }
    } else {
        lines.joinToString("\n") { if (it.startsWith("> ")) it else "> $it" }
    }
    val next = t.substring(0, blockStart) + transformed + t.substring(blockEnd)
    return TextFieldValue(next, TextRange(blockStart, blockStart + transformed.length))
}

internal fun stripSelectionFormatting(value: TextFieldValue): TextFieldValue {
    val t = value.text
    val start = value.selection.min.coerceIn(0, t.length)
    val end = value.selection.max.coerceIn(start, t.length)
    if (start >= end) return value
    var cleaned = t.substring(start, end)
    listOf("**", "__", "++", "~~", "||", "`").forEach { m -> cleaned = cleaned.replace(m, "") }
    cleaned = cleaned.split('\n').joinToString("\n") { it.removePrefix("> ") }
    val next = t.substring(0, start) + cleaned + t.substring(end)
    return TextFieldValue(next, TextRange(start, start + cleaned.length))
}

/** Список всех закреплённых сообщений чата с переходом и откреплением. */
