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
import androidx.compose.material.icons.filled.AlternateEmail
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
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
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

private val QuickReactions = listOf("👍", "❤️", "🔥", "😂", "😮", "😢", "👎")

/** Что сейчас делает поле ввода помимо обычной отправки. */
private enum class ComposerButtonKind { Voice, Round, Send, Confirm }

/** Общая высота элементов строки ввода: скрепка, поле и кнопка справа ровно в одну линию. */
private val ComposerHeight = 48.dp

private sealed interface ComposerMode {
    data object Idle : ComposerMode
    data class Reply(val message: MessageItem, val quote: String? = null, val author: String = "") : ComposerMode
    data class Edit(val message: MessageItem) : ComposerMode
}

/** Сохраняет текст и выделение поля ввода при повороте/пересоздании Activity. */
private val TextFieldValueSaver = listSaver<TextFieldValue, Any>(
    save = { listOf(it.text, it.selection.start, it.selection.end) },
    restore = { TextFieldValue(it[0] as String, TextRange(it[1] as Int, it[2] as Int)) },
)

/** Кастомные эмодзи хранятся тройками offset/length/id. */
private val EmojiSpansSaver = listSaver<List<CustomEmojiSpan>, Any>(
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
private fun adjustEmojiSpans(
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onOpenChatProfile: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    container: AppContainer? = null,
    settings: SettingsRepository? = container?.settings,
    onCall: (Long, Boolean) -> Unit = { _, _ -> },
    onOpenComments: (Long, Long) -> Unit = { _, _ -> },
    /** Открыть пост в другом канале из листа «Публикации». */
    onOpenForward: (Long, Long) -> Unit = { _, _ -> },
    showBack: Boolean = true,
    /** Свой заголовок/подзаголовок (например, «Комментарии» и число ответов). */
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    /** Ветка комментариев: без звонков и без профиля чата в шапке. */
    threadMode: Boolean = false,
) {
    requireNotNull(settings) { "ChatScreen: нужен container или settings" }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val state by viewModel.state.collectAsState()
    val inlineQuery by viewModel.inlineQuery.collectAsState()
    val publicForwards by viewModel.publicForwards.collectAsState()
    // Секретный чат: пока он открыт, окна приложения защищены от скриншотов и записи экрана.
    val secretChat = state.isSecret
    DisposableEffect(secretChat) {
        if (secretChat) app.materialgram.core.ui.SecureScreen.enter()
        onDispose { if (secretChat) app.materialgram.core.ui.SecureScreen.leave() }
    }
    val prefs by settings.chatPrefs.collectAsState()
    val senders by viewModel.senders.collectAsState()
    val replies by viewModel.replies.collectAsState()
    val pendingJump by viewModel.pendingJump.collectAsState()
    val typingWatch by viewModel.typingWatch.collectAsState()
    val filterPrefs by viewModel.filterPrefs.collectAsState()
    val visibleMessages = remember(state.messages, filterPrefs, state.blockedUserIds) {
        if (!filterPrefs.enabled) state.messages
        else state.messages.filterNot {
            app.materialgram.feature.chat.data.MessageFilters.isHidden(it, filterPrefs, state.blockedUserIds)
        }
    }

    val listState = rememberLazyListState()
    val entryCache = remember { HashMap<Long, ChatEntry>() }
    val entries = remember(visibleMessages) {
        visibleMessages.groupAlbums(entryCache).also { list ->
            entryCache.clear()
            list.forEach { entryCache[it.key] = it }
        }
    }

    // Черновик из локального хранилища: переживает поворот, уход с экрана и смерть процесса.
    val initialDraft = remember(viewModel.draftKey) { viewModel.loadDraft() }
    var mode by remember { mutableStateOf<ComposerMode>(ComposerMode.Idle) }
    // Inline-подсказки живут только в обычном режиме композера.
    LaunchedEffect(mode) {
        if (mode !is ComposerMode.Idle) viewModel.dismissInlineQuery()
    }
    var draftValue by rememberSaveable(viewModel.draftKey, stateSaver = TextFieldValueSaver) {
        val text = initialDraft?.text.orEmpty()
        mutableStateOf(TextFieldValue(text, TextRange(text.length)))
    }
    var pendingEmojis by rememberSaveable(viewModel.draftKey, stateSaver = EmojiSpansSaver) {
        mutableStateOf(initialDraft?.emojis?.map { CustomEmojiSpan(it.offset, it.length, it.id) }.orEmpty())
    }
    var restoredReplyId by rememberSaveable(viewModel.draftKey) { mutableStateOf(initialDraft?.replyToId) }
    var restoredEditId by rememberSaveable(viewModel.draftKey) { mutableStateOf(initialDraft?.editMessageId) }
    var restoredReplyQuote by rememberSaveable(viewModel.draftKey) { mutableStateOf(initialDraft?.replyQuote) }
    fun setDraftText(text: String) {
        draftValue = TextFieldValue(text, TextRange(text.length))
    }

    // Восстанавливаем reply/edit, когда начальная история уже загружена и сообщение найдено.
    LaunchedEffect(state.loading, state.messages, mode) {
        if (state.loading) return@LaunchedEffect
        if (restoredReplyId == null && restoredEditId == null) return@LaunchedEffect
        if (mode !is ComposerMode.Idle) {
            // Пользователь уже выбрал другое действие — сохранённую цель не навязываем.
            restoredReplyId = null
            restoredEditId = null
            restoredReplyQuote = null
            return@LaunchedEffect
        }
        val edit = restoredEditId?.let { id -> state.messages.firstOrNull { it.id == id } }
        val reply = restoredReplyId?.let { id -> state.messages.firstOrNull { it.id == id } }
        when {
            edit != null -> {
                mode = ComposerMode.Edit(edit)
                restoredEditId = null
                restoredReplyId = null
            }
            reply != null -> {
                val author = if (reply.isOutgoing) {
                    tr("Вы")
                } else {
                    reply.senderKey?.let { senders[it]?.name } ?: state.title
                }
                mode = ComposerMode.Reply(reply, quote = restoredReplyQuote, author = author)
                restoredReplyId = null
            }
            else -> {
                // Цель удалена или осталась за пределами загруженной истории: текст сохраняем.
                restoredEditId = null
                restoredReplyId = null
                restoredReplyQuote = null
            }
        }
    }

    // Пишем на диск с задержкой: не шифруем и не трогаем SharedPreferences на каждый символ.
    LaunchedEffect(draftValue.text, pendingEmojis, mode) {
        val reply = mode as? ComposerMode.Reply
        val edit = mode as? ComposerMode.Edit
        if (draftValue.text.isBlank() && pendingEmojis.isEmpty() && reply == null && edit == null) {
            viewModel.clearDraft()
            return@LaunchedEffect
        }
        delay(350)
        viewModel.saveDraft(
            ChatDraft(
                text = draftValue.text,
                emojis = pendingEmojis.map { DraftEmoji(it.offset, it.length, it.id) },
                replyToId = reply?.message?.id,
                replyQuote = reply?.quote,
                editMessageId = edit?.message?.id,
            ),
        )
    }

    // Статус «печатает…» у собеседника: отправляем с троттлингом при вводе и сбрасываем при очистке.
    LaunchedEffect(draftValue.text) {
        if (draftValue.text.isNotBlank()) viewModel.notifyTyping() else viewModel.cancelTyping()
    }

    val latestDraft by rememberUpdatedState(
        ChatDraft(
            text = draftValue.text,
            emojis = pendingEmojis.map { DraftEmoji(it.offset, it.length, it.id) },
            replyToId = (mode as? ComposerMode.Reply)?.message?.id,
            replyQuote = (mode as? ComposerMode.Reply)?.quote,
            editMessageId = (mode as? ComposerMode.Edit)?.message?.id,
        ),
    )
    DisposableEffect(Unit) {
        onDispose {
            val draft = latestDraft
            if (draft.text.isNotBlank() || draft.emojis.isNotEmpty() ||
                draft.replyToId != null || draft.editMessageId != null
            ) {
                viewModel.saveDraft(draft)
            }
        }
    }

    // Подсказки хэштегов: начало «#тег» в конце черновика (после пробела или в начале строки).
    var hashtagTick by remember { mutableStateOf(0) }
    val hashPrefix = remember(draftValue.text) { trailingHashtagPrefix(draftValue.text) }
    val hashtagSuggestions by produceState(emptyList<String>(), hashPrefix, hashtagTick) {
        value = if (hashPrefix == null) emptyList() else {
            delay(120)
            runCatching { container?.chatRepository?.searchHashtags(hashPrefix) ?: emptyList() }.getOrDefault(emptyList())
                // Полностью набранный тег единственной подсказкой не показываем.
                .filterNot { it.equals(hashPrefix, ignoreCase = true) && hashPrefix.isNotEmpty() }
        }
    }
    val hashtagScope = rememberCoroutineScope()
    var menuFor by remember { mutableStateOf<ChatEntry?>(null) }
    var paidMediaFor by remember { mutableStateOf<Pair<Long, MediaItem>?>(null) }
    var paidMediaBuying by remember { mutableStateOf(false) }
    var paidMediaError by remember { mutableStateOf<String?>(null) }
    var noteFor by remember { mutableStateOf<MessageItem?>(null) }
    var forwardForIds by remember { mutableStateOf<List<Long>?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pinnedSheetOpen by remember { mutableStateOf(false) }
    var confirmDeleteBatch by remember { mutableStateOf<List<MessageItem>?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    val searchState by viewModel.search.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var menuAnchor by remember { mutableStateOf<MessageAnchor?>(null) }
    LaunchedEffect(menuFor) { if (menuFor == null) menuAnchor = null }
    var confirmDeleteMsg by remember { mutableStateOf<MessageItem?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var attachOpen by remember { mutableStateOf(false) }
    // Панель эмодзи / стикеров / GIF и клавиатура бота.
    var pickerOpen by remember { mutableStateOf(false) }
    var pickerTab by remember { mutableStateOf(PickerTab.Emoji) }
    var stickerQuery by remember { mutableStateOf("") }
    val replyKb by viewModel.replyKeyboard.collectAsState()
    var replyKbOpen by remember { mutableStateOf(false) }
    var botCommandsOpen by remember { mutableStateOf(false) }

    /**
     * Очищает композер только после подтверждённой отправки и только если пользователь
     * не успел изменить текст, пока запрос летел. Иначе введённое остаётся.
     */
    fun finishSend(ok: Boolean, sent: String) {
        if (!ok || draftValue.text != sent) return
        setDraftText("")
        viewModel.cancelTyping()
        pendingEmojis = emptyList()
        botCommandsOpen = false
        mode = ComposerMode.Idle
        restoredReplyId = null
        restoredEditId = null
        restoredReplyQuote = null
    }
    var confirmSharePhone by remember { mutableStateOf(false) }
    LaunchedEffect(replyKb?.second) {
        if (replyKb != null) replyKbOpen = true else replyKbOpen = false
    }
    BackHandler(enabled = selectedIds.isNotEmpty() || searchOpen || pickerOpen || attachOpen || replyKbOpen || botCommandsOpen) {
        if (selectedIds.isNotEmpty()) {
            selectedIds = emptySet()
            return@BackHandler
        }
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
            viewModel.clearSearch()
        }
        pickerOpen = false
        attachOpen = false
        replyKbOpen = false
        botCommandsOpen = false
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(listState, prefs.hideKeyboardOnScroll) {
        if (!prefs.hideKeyboardOnScroll) return@LaunchedEffect
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
    }
    var pollOpen by remember { mutableStateOf(false) }
    var scheduleOpen by remember { mutableStateOf(false) }
    var confirmCallVideo by remember { mutableStateOf<Boolean?>(null) }
    var quoteTarget by remember { mutableStateOf<MessageItem?>(null) }
    var scheduledSheetOpen by remember { mutableStateOf(false) }
    val scheduled by viewModel.scheduled.collectAsState()
    var locationOpen by remember { mutableStateOf(false) }
    val locationContext = LocalContext.current
    LaunchedEffect(Unit) { viewModel.ensureLiveLocation(locationContext) }
    var overflowOpen by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Pair<List<MediaItem>, Int>?>(null) }
    // Видео из смешанного альбома: отдельный плеер, а не PhotoViewer.
    var videoViewer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    var stickerSet by remember { mutableLongStateOf(0L) }

    // ── Голосовые: зажатие микрофона, свайп вверх — закреп, влево — отмена ──
    val voiceRecorder = remember { VoiceRecorder(context) }
    DisposableEffect(voiceRecorder) {
        onDispose { voiceRecorder.cancel() }
    }
    var voiceHold by remember { mutableStateOf(HOLD_NONE) } // HOLD_ACTIVE при удержании, HOLD_LOCKED после свайпа вверх
    var voiceSeconds by remember { mutableIntStateOf(0) }
    // Голосовое, запущенное кнопкой в панели вложений: не привязано к пальцу, Pill сразу с кнопками.
    var voiceTapMode by remember { mutableStateOf(false) }
    var voicePaused by remember { mutableStateOf(false) }
    var voiceSlideProgress by remember { mutableFloatStateOf(1f) }
    var voiceDragUpPx by remember { mutableFloatStateOf(0f) }
    val voiceDragging = voiceHold == HOLD_ACTIVE || voiceHold == HOLD_LOCKED || voiceHold == HOLD_CANCELLED
    val voiceCancelToProgress by animateFloatAsState(
        targetValue = if (voiceHold == HOLD_LOCKED) 1f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "voiceCancelToProgress",
    )
    var voiceLevel by remember { mutableFloatStateOf(0f) }
    // Живая волна: небольшая задержка опроса достаточна для плавной картинки и не грузит микрофон.
    LaunchedEffect(voiceHold) {
        if (!voiceDragging) {
            voiceLevel = 0f
            return@LaunchedEffect
        }
        while (true) {
            voiceLevel = voiceRecorder.amplitude()
            delay(70)
        }
    }

    // ── Кружки: полноэкранная запись (разрешения камеры и микрофона запрошены до показа) ──
    var roundOpen by remember { mutableStateOf(false) }
    var roundHold by remember { mutableStateOf(HOLD_NONE) } // зажатие кнопки кружка
    var roundAuto by remember { mutableStateOf(false) } // окно открыто зажатием: запись стартует сама
    var roundMode by remember { mutableStateOf(false) } // кнопка отправки в режиме кружка, а не голосового
    var roundSlideProgress by remember { mutableFloatStateOf(1f) }
    var roundDragUpPx by remember { mutableFloatStateOf(0f) }
    val cameraPrefs by settings.camera.collectAsState()

    /** Завершение записи: `send` — отправить результат, иначе отменить и удалить файл. */
    val finishVoice = { send: Boolean ->
        if (voiceHold != HOLD_NONE) {
            val hold = voiceHold
            voiceHold = HOLD_NONE
            voiceTapMode = false
            voicePaused = false
            voiceSlideProgress = 1f
            voiceDragUpPx = 0f
            if (hold != HOLD_CANCELLED && send) {
                voiceRecorder.stop()?.let { (path, seconds) ->
                    scope.launch { viewModel.sendVoice(path, seconds) }
                    haptics(Haptics.Kind.Confirm)
                }
            } else voiceRecorder.cancel()
        }
    }

    var startVoiceRef: () -> Unit = {}
    val voicePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            // После выдачи разрешения пальца уже нет: пойдёт запись с Pill-кнопками (как из панели вложений).
            voiceTapMode = true
            startVoiceRef.invoke()
        } else {
            voiceTapMode = false
            Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
        }
    }

    // Нажатие на микрофон: старт записи. Если запись уже идёт — ничего не делаем (Pill ею управляет).
    val startVoiceTap = {
        if (voiceHold == HOLD_NONE) {
            val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!mic) {
                voicePermissions.launch(Manifest.permission.RECORD_AUDIO)
            } else if (voiceRecorder.start()) {
                focusManager.clearFocus()
                keyboard?.hide()
                voiceSeconds = 0
                voicePaused = false
                voiceSlideProgress = 1f
                voiceDragUpPx = 0f
                // Из панели вложений/после выдачи разрешения запись сразу закреплена и с кнопками.
                voiceHold = if (voiceTapMode) HOLD_LOCKED else HOLD_ACTIVE
                haptics(Haptics.Kind.Tick)
            } else {
                voiceTapMode = false
            }
        }
    }
    startVoiceRef = startVoiceTap

    // Запуск записи кружка без удержания (из меню вложений или после выдачи разрешений):
    // сразу в закреплённом режиме, с кнопками удалить/пауза/отправить.
    val startRoundTap = {
        focusManager.clearFocus()
        keyboard?.hide()
        roundAuto = true
        roundSlideProgress = 1f
        roundDragUpPx = 0f
        roundHold = HOLD_LOCKED
        roundOpen = true
        haptics(Haptics.Kind.Tick)
    }
    val roundPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] != false && result[Manifest.permission.CAMERA] != false) {
            startRoundTap()
        } else {
            Toast.makeText(context, tr("Нужны доступ к камере и микрофону"), Toast.LENGTH_SHORT).show()
        }
    }
    // Открыть запись кружка, сначала запросив CAMERA и RECORD_AUDIO.
    val openRound = {
        val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        val granted = needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (granted) startRoundTap() else roundPermissions.launch(needed)
    }
    // Зажатие кнопки кружка: сразу открываем окно и пишем. Если разрешений нет — просим, дальше обычное окно.
    val onRoundHoldStart = {
        val needed = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        val granted = needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (granted) {
            focusManager.clearFocus()
            keyboard?.hide()
            roundAuto = true
            roundSlideProgress = 1f
            roundDragUpPx = 0f
            roundHold = HOLD_ACTIVE
            roundOpen = true
            haptics(Haptics.Kind.Tick)
        } else {
            roundAuto = false
            roundHold = HOLD_NONE
            focusManager.clearFocus()
            keyboard?.hide()
            roundPermissions.launch(needed)
        }
    }
    val onRoundHoldDrag = drag@{ dx: Float, dy: Float ->
        val dm = context.resources.displayMetrics
        val distPx = minOf(dm.widthPixels * 0.35f, 140f * dm.density)
        val lockPx = 57f * dm.density
        when (roundHold) {
            HOLD_ACTIVE -> {
                val up = (-dy).coerceAtLeast(0f)
                roundDragUpPx = up
                val slideP = (1f + dx / distPx).coerceIn(0f, 1f)
                roundSlideProgress = slideP
                // Как в Telegram: закреп не срабатывает, если палец сильно уведён влево (progress < 0.7).
                if (up >= lockPx && slideP >= 0.7f) {
                    roundHold = HOLD_LOCKED
                    roundSlideProgress = 1f
                    roundDragUpPx = 0f
                    haptics(Haptics.Kind.Confirm)
                } else if (slideP < 0.45f) {
                    roundHold = HOLD_CANCELLED
                    haptics(Haptics.Kind.Reject)
                }
            }
            // Пока палец на экране, отмену можно «развернуть» обратно к записи.
            HOLD_CANCELLED -> {
                val slideP = (1f + dx / distPx).coerceIn(0f, 1f)
                roundSlideProgress = slideP
                roundDragUpPx = (-dy).coerceAtLeast(0f)
                if (slideP > 0.55f) {
                    roundHold = HOLD_ACTIVE
                    haptics(Haptics.Kind.Tick)
                }
            }
            else -> Unit
        }
    }
    val onRoundHoldRelease = {
        when (roundHold) {
            HOLD_ACTIVE -> roundHold = HOLD_RELEASED
            HOLD_CANCELLED -> roundHold = HOLD_RELEASE_CANCEL
        }
    }

    LaunchedEffect(voiceDragging, voicePaused) { // таймер без пауз и автоотправка на пределе длины (60 с)
        if (!voiceDragging || voiceHold == HOLD_NONE) return@LaunchedEffect
        // Цикл не выходим при HOLD_CANCELLED: пока палец на экране, отмену можно отменить свайпом назад.
        while (voiceHold != HOLD_NONE) {
            val activeMs = voiceRecorder.activeMs()
            voiceSeconds = (activeMs / 1000L).toInt()
            if (activeMs >= 60_000L) {
                // На пределе длины в состоянии отмены запись именно отменяем, а не отправляем.
                finishVoice(voiceHold != HOLD_CANCELLED)
                break
            }
            kotlinx.coroutines.delay(50)
        }
    }

    val isDirect = !threadMode && !state.isGroup && !state.isChannel && !state.isSecret && viewModel.chatId > 0L
    val atBottom by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24
        }
    }
    // «Пользователь хочет быть внизу»: переключается только реальной прокруткой, а не вставкой
    // нового сообщения в reverseLayout. Благодаря этому список не дёргается и не уезжает сам.
    var followBottom by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24
        }.collect { bottom ->
            if (bottom) {
                followBottom = true
            } else if (listState.isScrollInProgress) {
                followBottom = false
            }
        }
    }

    // Прыжок к сообщению (из поиска, ответа, закрепа): это осознанный уход от низа.
    LaunchedEffect(pendingJump, entries.size) {
        val target = pendingJump ?: return@LaunchedEffect
        val index = entries.indexOfFirst { target in it.ids }
        if (index >= 0) {
            followBottom = false
            listState.animateScrollToItem(index)
            viewModel.consumeJump()
        }
    }

    // Подгрузка старой истории, когда долистали до конца.
    LaunchedEffect(listState, entries.size) {
        snapshotFlow {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= entries.size - 6
        }.collect { nearTop -> if (nearTop && entries.isNotEmpty()) viewModel.loadOlder() }
    }

    var bottomBarPx by remember { mutableIntStateOf(0) }
    val scrollTick by viewModel.scrollToBottom.collectAsState()

    // Отправка: возвращаемся вниз сразу, без конкурирующих анимаций.
    LaunchedEffect(scrollTick) {
        if (scrollTick <= 0L) return@LaunchedEffect
        followBottom = true
        if (entries.isNotEmpty() &&
            (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
        ) {
            listState.scrollToItem(0)
        }
    }

    // Новое сообщение: один мгновенный скролл, только если пользователь внизу (или это его сообщение).
    LaunchedEffect(entries.firstOrNull()?.key) {
        if (entries.isEmpty() || pendingJump != null) return@LaunchedEffect
        val newest = entries.first().message
        val shouldFollow = newest.isOutgoing || (prefs.autoScrollNew && followBottom)
        if (shouldFollow &&
            (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
        ) {
            listState.scrollToItem(0)
        }
    }

    // Появление reply-клавиатуры/панели команд не должно оставлять список над пустотой.
    LaunchedEffect(replyKbOpen, botCommandsOpen, pickerOpen, attachOpen) {
        if (entries.isNotEmpty() && followBottom &&
            (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
        ) {
            listState.scrollToItem(0, 0)
        }
    }

    // Файлы: можно выбрать сразу несколько — уходят вместе (альбомами документов по 10).
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val paths = uris.mapNotNull { copyToCache(context, it)?.path }
            if (paths.isNotEmpty()) viewModel.sendDocuments(paths)
        }
    }
    // Фото/скриншоты: одно — через редактор с подписью, несколько — сразу альбомом.
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            if (uris.size == 1) {
                val uri = uris.first()
                val copy = copyToCache(context, uri) ?: return@launch
                val mime = context.contentResolver.getType(uri).orEmpty()
                when {
                    mime == "image/gif" -> pendingMedia = PendingMedia(copy.path, PendingKind.GIF)
                    mime.startsWith("video/") -> pendingMedia = PendingMedia(copy.path, PendingKind.VIDEO)
                    else -> pendingMedia = PendingMedia(copy.path, PendingKind.PHOTO)
                }
            } else {
                val gifs = mutableListOf<String>()
                val videos = mutableListOf<String>()
                val photos = mutableListOf<String>()
                uris.forEach { uri ->
                    val path = copyToCache(context, uri)?.path ?: return@forEach
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    when {
                        mime == "image/gif" -> gifs += path
                        mime.startsWith("video/") -> videos += path
                        else -> photos += path
                    }
                }
                if (photos.isNotEmpty()) viewModel.sendPhotos(photos)
                if (gifs.isNotEmpty()) viewModel.sendAnimations(gifs)
                videos.forEach { viewModel.sendVideo(it) }
            }
        }
    }

    val pickStickerFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val copy = copyToCache(context, uri) ?: return@launch
            viewModel.sendStickerFile(copy.path)
            pickerOpen = false
        }
    }

    val backdrop = rememberBackdropState()
    val glass = LocalGlass.current
    val density = LocalDensity.current

    // Метрики жеста записи как в Telegram: вверх 57 dp — закреп, влево до 35% ширины (≤140 dp) — отмена.
    val voiceLockPx = with(density) { 57.dp.toPx() }
    val voiceDistPx = minOf(context.resources.displayMetrics.widthPixels * 0.35f, with(density) { 140.dp.toPx() })
    // Свайп во время записи: вверх — закрепить (палец можно убрать), влево — подготовить отмену.
    val onVoiceDrag = { dx: Float, dy: Float ->
        when (voiceHold) {
            HOLD_ACTIVE -> {
                val up = (-dy).coerceAtLeast(0f)
                voiceDragUpPx = up
                val slideP = (1f + dx / voiceDistPx).coerceIn(0f, 1f)
                voiceSlideProgress = slideP
                // Как в Telegram: закреп не срабатывает, если палец сильно уведён влево (progress < 0.7).
                if (up >= voiceLockPx && slideP >= 0.7f) {
                    voiceHold = HOLD_LOCKED
                    voiceSlideProgress = 1f
                    voiceDragUpPx = 0f
                    haptics(Haptics.Kind.Confirm)
                } else if (slideP < 0.45f) {
                    voiceHold = HOLD_CANCELLED
                    haptics(Haptics.Kind.Reject)
                }
            }
            HOLD_CANCELLED -> {
                val slideP = (1f + dx / voiceDistPx).coerceIn(0f, 1f)
                voiceSlideProgress = slideP
                voiceDragUpPx = (-dy).coerceAtLeast(0f)
                if (slideP > 0.55f) {
                    voiceHold = HOLD_ACTIVE
                    haptics(Haptics.Kind.Tick)
                }
            }
            else -> Unit
        }
    }
    // Палец отпущен: обычное удержание — отправить, закреплённое — продолжаем, отмена — скрыть и удалить.
    val onVoiceRelease = {
        when (voiceHold) {
            HOLD_ACTIVE -> finishVoice(true)
            HOLD_CANCELLED -> finishVoice(false)
            else -> Unit // после закрепа запись продолжается: завершает Pill или повторное нажатие микрофона
        }
    }
    val toggleVoicePause = {
        if (voiceHold == HOLD_LOCKED) {
            if (voicePaused) {
                if (voiceRecorder.resume()) voicePaused = false
            } else if (voiceRecorder.pause()) {
                voicePaused = true
            }
        }
    }
    var topBarPx by remember { mutableIntStateOf(0) }

    // Размытие чата, пока открыто меню сообщения (внутри приложения — не зависит от системного blur окон).
    val menuBlur by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (menuFor != null) 24.dp else 0.dp,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "menuBlur",
    )
    Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().blur(menuBlur).background(MaterialTheme.colorScheme.surface).imePadding()) {
        // Источник размытия: фон, обои и список. Панели внутрь класть нельзя — они лежат сверху отдельными слоями.
        // Фон должен быть внутри источника (после backdropSource): иначе размытая копия прозрачная и под панелями виден чёткий список.
        Box(Modifier.fillMaxSize().backdropSource(backdrop).background(MaterialTheme.colorScheme.surface)) {
            ChatWallpaper(version = prefs.wallpaper, modifier = Modifier.fillMaxSize())

            Box(Modifier.fillMaxSize()) {
                when {
                    state.loading && entries.isEmpty() ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LoadingIndicator(contained = true)
                        }

                    entries.isEmpty() ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column(
                                    Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        if (state.isBot) "Нажмите «Начать», чтобы запустить бота" else "Здесь пока нет сообщений",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (state.isBot && state.canSendMessages) {
                                        FilledTonalButton(onClick = { viewModel.send("/start") }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Начать")
                                        }
                                    }
                                }
                            }
                        }

                    else -> {
                        MessageList(
                            topPad = with(density) { topBarPx.toDp() },
                            bottomPad = with(density) { bottomBarPx.toDp() },
                            entries = entries,
                            listState = listState,
                            state = state,
                            prefs = prefs,
                            viewModel = viewModel,
                            senders = senders,
                            replies = replies,
                            selectedIds = selectedIds,
                            onToggleSelect = { ids ->
                                // Альбом выбирается целиком: одно нажатие — все его сообщения.
                                selectedIds = if (selectedIds.containsAll(ids)) selectedIds - ids else selectedIds + ids
                                haptics(Haptics.Kind.Click)
                            },
                            onOpenMedia = { items, index ->
                                val clicked = items.getOrNull(index)
                                if (clicked != null && clicked.kind == MediaKind.VIDEO) {
                                    scope.launch {
                                        val existing = viewModel.fileState(clicked.fileId).first().path
                                        val path = existing ?: run {
                                            Toast.makeText(context, tr("Скачиваем видео…"), Toast.LENGTH_SHORT).show()
                                            viewModel.download(clicked.fileId, 24)
                                            withTimeoutOrNull(60_000L) {
                                                viewModel.fileState(clicked.fileId).first { it.path != null }.path
                                            }
                                        }
                                        if (path != null) videoViewer = path to clicked.mimeType
                                        else Toast.makeText(context, tr("Не удалось открыть видео"), Toast.LENGTH_SHORT).show()
                                    }
                                } else if (items.size > 1) {
                                    // В PhotoViewer не должно быть видео: он умеет только фото.
                                    val photos = items.filter { it.kind != MediaKind.VIDEO }
                                    val photoIndex = if (clicked != null) photos.indexOf(clicked) else index
                                    viewer = if (photos.isNotEmpty()) photos to photoIndex.coerceAtLeast(0) else items to index
                                } else {
                                    // Полный список фото строим только по нажатию, а не на каждое сообщение.
                                    val allPhotos = if (clicked != null) {
                                        entries.asReversed().flatMap { e ->
                                            if (e.albumMedia.size > 1) e.albumMedia else listOfNotNull(e.message.media)
                                        }.filter { it.kind == MediaKind.PHOTO && !it.locked }
                                    } else emptyList()
                                    val idx = if (clicked != null) allPhotos.indexOfFirst { it.fileId == clicked.fileId } else -1
                                    viewer = if (idx >= 0 && allPhotos.isNotEmpty()) allPhotos to idx else items to index
                                }
                            },
                            onBuyPaidMedia = { id, media ->
                                paidMediaError = null
                                paidMediaFor = id to media
                            },
                            // Автор-пользователь: сначала создаём личный чат, иначе кнопка «Чат» в профиле даёт «Chat not found».
                            onOpenProfile = { key -> viewModel.openSender(key, onOpenProfile) },
                            onOpenComments = onOpenComments,
                            onLongPress = { e, a ->
                                if (selectedIds.isNotEmpty()) {
                                    selectedIds = if (selectedIds.containsAll(e.ids)) selectedIds - e.ids else selectedIds + e.ids
                                } else {
                                    menuAnchor = a
                                    menuFor = e
                                }
                            },
                            onReact = { id, emoji -> viewModel.react(id, emoji); haptics(Haptics.Kind.Click) },
                            onReplyTap = { ref: ReplyRef ->
                                // Обработка перехода по реплаю будет в MessageItemContent, где есть доступ к m
                                // Здесь оставляем fallback для случаев, когда вызов идет не из MessageItemContent
                                viewModel.jumpTo(ref.messageId)
                            },
                            onSwipeReply = { m ->
                                val author = if (m.isOutgoing) tr("Вы") else m.senderKey?.let { senders[it]?.name } ?: state.title
                                mode = ComposerMode.Reply(m, author = author)
                                haptics(Haptics.Kind.Tick)
                            },
                            onInsertDraft = { text ->
                                pendingEmojis = adjustEmojiSpans(pendingEmojis, draftValue.text, text)
                                setDraftText(text)
                                viewModel.onInlineQueryTextChanged(text)
                                pickerOpen = false
                                attachOpen = false
                                replyKbOpen = false
                            },
                        )
                    }
                }
            }

        }

        val chatBarTint = app.materialgram.core.ui.glass.barTint()

        // Верхняя стеклянная панель (шапка + закреп + поиск): скруглена снизу.
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .glassTopBar(backdrop, glass, tint = chatBarTint)
                .onSizeChanged { topBarPx = it.height },
        ) {
            if (selectedIds.isNotEmpty()) {
                val selectedMsgs = remember(selectedIds, state.messages) {
                    state.messages.filter { it.id in selectedIds }
                }
                SelectionTopBar(
                    count = selectedIds.size,
                    canCopy = selectedMsgs.any { it.text.isNotBlank() },
                    onClear = { selectedIds = emptySet() },
                    onCopy = {
                        val combined = selectedMsgs.sortedBy { it.date }.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.joinToString("\n\n")
                        if (combined.isNotEmpty()) {
                            copyToClipboard(context, combined)
                            Toast.makeText(context, tr("Скопировано"), Toast.LENGTH_SHORT).show()
                        }
                        selectedIds = emptySet()
                    },
                    onForward = {
                        forwardForIds = selectedIds.toList()
                        selectedIds = emptySet()
                    },
                    onDelete = {
                        confirmDeleteBatch = selectedMsgs
                    },
                )
            } else if (searchOpen) {
                ChatSearchBar(
                    query = searchQuery,
                    onQueryChange = {
                        searchQuery = it
                        viewModel.search(it)
                    },
                    state = searchState,
                    onPrev = viewModel::searchOlder,
                    onNext = viewModel::searchNewer,
                    onClose = {
                        searchOpen = false
                        searchQuery = ""
                        viewModel.clearSearch()
                    },
                )
            } else {
                ChatTopBar(
                    title = titleOverride ?: state.title,
                    badgeId = viewModel.chatId,
                    emojiStatusId = state.emojiStatusId,
                    viewModel = viewModel,
                    subtitle = subtitleOverride ?: state.typing ?: state.subtitle,
                    typing = subtitleOverride == null && state.typing != null,
                    online = state.isOnline,
                    avatarFileId = state.avatarFileId,
                    fileState = { viewModel.fileState(it) },
                    showBack = showBack,
                    onBack = onBack,
                    onTitleClick = if (threadMode) null else onOpenChatProfile,
                    canCall = isDirect,
                    onCall = { video ->
                        if (prefs.confirmCalls) confirmCallVideo = video
                        else onCall(viewModel.chatId, video)
                    },
                    overflowOpen = overflowOpen,
                    onOverflow = { overflowOpen = it },
                    onSearch = { searchOpen = true },
                    unreadMentions = state.unreadMentions,
                    unreadReactions = state.unreadReactions,
                    unreadPollVotes = state.unreadPollVotes,
                    onReadAllMentions = viewModel::readAllMentions,
                    onReadAllReactions = viewModel::readAllReactions,
                    onReadAllPollVotes = viewModel::readAllPollVotes,
                    onScheduled = if (state.isSecret) null else ({
                        viewModel.refreshScheduled()
                        scheduledSheetOpen = true
                    }),
                    onClearHistory = if (threadMode) null else ({ confirmClearHistory = true }),
                )
            }

            if (state.pinned.isNotEmpty() && !searchOpen && selectedIds.isEmpty()) {
                val topPin = state.pinned.first()
                PinnedBar(
                    text = topPin.text,
                    emojis = topPin.emojis,
                    viewModel = viewModel,
                    count = state.pinned.size,
                    onClick = { viewModel.jumpTo(topPin.id) },
                    onOpenList = { pinnedSheetOpen = true },
                )
            }

        }

        // Нижняя стеклянная панель (поле ввода / вступить / только чтение): скруглена сверху.
        Box(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .glass(backdrop, glass, app.materialgram.core.ui.glass.BottomBarShape, tint = chatBarTint)
                .onSizeChanged { bottomBarPx = it.height },
        ) {
            when {
                state.canJoin -> JoinBar(
                    channel = state.isChannel,
                    joining = state.joining,
                    onJoin = viewModel::join,
                )

                !state.canSendMessages -> ReadOnlyBar()

                else -> Column {
                    val commandMatches = remember(draftValue.text, state.botCommands, botCommandsOpen) {
                        when {
                            state.botCommands.isEmpty() -> emptyList()
                            botCommandsOpen -> state.botCommands
                            draftValue.text.startsWith("/") && !draftValue.text.contains(' ') -> {
                                val p = draftValue.text.removePrefix("/")
                                state.botCommands.filter { it.first.startsWith(p, ignoreCase = true) }
                            }
                            else -> emptyList()
                        }
                    }
                    AnimatedVisibility(visible = commandMatches.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        androidx.compose.foundation.lazy.LazyColumn(
                            Modifier.fillMaxWidth().heightIn(max = 180.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            items(commandMatches, key = { it.first }, contentType = { "command" }) { (cmd, desc) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(onClick = {
                                            viewModel.send("/$cmd")
                                            setDraftText("")
                                            pendingEmojis = emptyList()
                                            botCommandsOpen = false
                                        })
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("/$cmd", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    if (desc.isNotBlank()) {
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            desc,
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

                    val openMiniApp = app.materialgram.feature.miniapp.ui.LocalOpenMiniApp.current
                    AnimatedVisibility(
                        visible = inlineQuery != null,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
                    ) {
                        inlineQuery?.let { iq ->
                            InlineResultsBar(
                                state = iq,
                                fileState = viewModel.fileState,
                                onPick = { item ->
                                    val target = mode
                                    val replyId = (target as? ComposerMode.Reply)?.message?.id
                                    haptics(Haptics.Kind.Confirm)
                                    scope.launch {
                                        val ok = viewModel.sendInlineResultAwait(item, replyToId = replyId)
                                        if (ok) {
                                            setDraftText("")
                                            pendingEmojis = emptyList()
                                            mode = ComposerMode.Idle
                                            restoredReplyId = null
                                            restoredReplyQuote = null
                                        }
                                    }
                                },
                                onMore = viewModel::loadMoreInline,
                                onButton = { button ->
                                    val url = button.webAppUrl
                                    if (url != null) {
                                        openMiniApp(
                                            app.materialgram.feature.miniapp.ui.MiniAppRequest(
                                                chatId = viewModel.chatId,
                                                botUserId = iq.botUserId ?: viewModel.chatId,
                                                url = url,
                                                buttonText = button.text,
                                            ),
                                        )
                                    } else {
                                        scope.launch {
                                            val target = viewModel.startInlineBotAwait(button.startParameter.orEmpty())
                                            if (target != null) {
                                                setDraftText("")
                                                pendingEmojis = emptyList()
                                            }
                                        }
                                    }
                                },
                                onClose = viewModel::dismissInlineQuery,
                            )
                        }
                    }

                    Composer(
                        mode = mode,
                        draft = draftValue,
                        onDraft = { next ->
                            pendingEmojis = adjustEmojiSpans(pendingEmojis, draftValue.text, next.text)
                            draftValue = next
                            if (mode is ComposerMode.Idle) viewModel.onInlineQueryTextChanged(next.text)
                        },
                        enterToSend = prefs.enterToSend,
                        hashtags = hashtagSuggestions,
                        onPickHashtag = { tag ->
                            val i = draftValue.text.lastIndexOf('#')
                            if (i >= 0) {
                                val next = draftValue.text.substring(0, i) + "#" + tag + " "
                                pendingEmojis = adjustEmojiSpans(pendingEmojis, draftValue.text, next)
                                setDraftText(next)
                            }
                        },
                        onForgetHashtag = { tag ->
                            hashtagScope.launch {
                                runCatching { container?.chatRepository?.removeRecentHashtag(tag) }
                                hashtagTick++
                            }
                        },
                        onCancelMode = {
                            // Отмена правки очищает и текст, и премиум-эмодзи вместе с ним.
                            if (mode is ComposerMode.Edit) {
                                setDraftText("")
                                pendingEmojis = emptyList()
                            }
                            viewModel.dismissInlineQuery()
                            mode = ComposerMode.Idle
                            restoredReplyId = null
                            restoredEditId = null
                            restoredReplyQuote = null
                        },
                        paidStars = state.paidMessageStars,
                        placeholderOverride = replyKb?.first?.placeholder?.takeIf { it.isNotBlank() },
                        pickerOpen = pickerOpen,
                        attachOpen = attachOpen,
                        hasReplyKeyboard = replyKb != null,
                        replyKeyboardOpen = replyKbOpen,
                        onToggleReplyKeyboard = {
                            if (replyKbOpen) {
                                replyKbOpen = false
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                pickerOpen = false
                                attachOpen = false
                                botCommandsOpen = false
                                replyKbOpen = true
                            }
                        },
                        hasBotCommands = state.botCommands.isNotEmpty(),
                        botCommandsOpen = botCommandsOpen,
                        onToggleBotCommands = {
                            botCommandsOpen = !botCommandsOpen
                            if (botCommandsOpen) {
                                pickerOpen = false
                                attachOpen = false
                                replyKbOpen = false
                            }
                        },
                        botMenu = state.botMenu,
                        onOpenBotMenu = { menu ->
                            openMiniApp(
                                app.materialgram.feature.miniapp.ui.MiniAppRequest(
                                    chatId = viewModel.chatId,
                                    botUserId = menu.botUserId,
                                    botName = menu.botName,
                                    url = menu.url,
                                    buttonText = menu.text,
                                ),
                            )
                        },
                        voiceRecording = voiceDragging,
                        voiceSeconds = voiceSeconds,
                        voiceSlideProgress = voiceSlideProgress,
                        voiceCancelToProgress = voiceCancelToProgress,
                        voiceTrash = voiceHold == HOLD_CANCELLED,
                        onVoiceCancelClick = { finishVoice(false) },
                        onVoicePress = startVoiceTap,
                        onVoiceDrag = onVoiceDrag,
                        onVoiceRelease = onVoiceRelease,
                        onRoundHoldStart = onRoundHoldStart,
                        onRoundHoldDrag = onRoundHoldDrag,
                        onRoundHoldRelease = onRoundHoldRelease,
                        roundMode = roundMode,
                        onRoundModeChange = { roundMode = it },
                        onTogglePicker = {
                            if (pickerOpen) {
                                pickerOpen = false
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                attachOpen = false
                                replyKbOpen = false
                                botCommandsOpen = false
                                pickerOpen = true
                            }
                        },
                        onFieldFocus = { pickerOpen = false; attachOpen = false; replyKbOpen = false },
                        onAttach = {
                            if (attachOpen) {
                                attachOpen = false
                            } else {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                pickerOpen = false
                                replyKbOpen = false
                                botCommandsOpen = false
                                attachOpen = true
                            }
                        },
                        onSend = {
                            val raw = draftValue.text
                            val text = raw.trim()
                            if (text.isEmpty()) return@Composer
                            viewModel.dismissInlineQuery()
                            val target = mode
                            val emojis = pendingEmojis
                            haptics(Haptics.Kind.Confirm)
                            // Композер очищается только по подтверждённому успеху: при ошибке
                            // текст, эмодзи и режим ответа/правки остаются.
                            scope.launch {
                                val ok = when (target) {
                                    is ComposerMode.Edit -> viewModel.editAwait(
                                        target.message.id,
                                        raw,
                                        customEmojis = emojis,
                                        isCaption = target.message.media != null,
                                    )
                                    is ComposerMode.Reply -> viewModel.sendAwait(
                                        raw,
                                        replyToId = target.message.id,
                                        customEmojis = emojis,
                                        replyQuote = target.quote,
                                    )
                                    ComposerMode.Idle -> viewModel.sendAwait(raw, customEmojis = emojis)
                                }
                                finishSend(ok, raw)
                            }
                        },
                        onSendSilent = {
                            val raw = draftValue.text
                            val text = raw.trim()
                            if (text.isEmpty()) return@Composer
                            viewModel.dismissInlineQuery()
                            val target = mode
                            val emojis = pendingEmojis
                            haptics(Haptics.Kind.Confirm)
                            scope.launch {
                                val ok = when (target) {
                                    is ComposerMode.Edit -> viewModel.editAwait(
                                        target.message.id,
                                        raw,
                                        customEmojis = emojis,
                                        isCaption = target.message.media != null,
                                    )
                                    is ComposerMode.Reply -> viewModel.sendAwait(
                                        raw,
                                        replyToId = target.message.id,
                                        customEmojis = emojis,
                                        replyQuote = target.quote,
                                        silent = true,
                                    )
                                    ComposerMode.Idle -> viewModel.sendAwait(raw, customEmojis = emojis, silent = true)
                                }
                                finishSend(ok, raw)
                            }
                        },
                        canSchedule = !state.isSecret,
                        onSendOptions = { if (!state.isSecret) scheduleOpen = true },
                    )

                    Column {
                        // Reply-клавиатура бота под полем ввода.
                        AnimatedVisibility(
                            visible = replyKbOpen && replyKb != null && !pickerOpen && !attachOpen,
                            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                        ) {
                            replyKb?.let { (kb, msgId) ->
                                Column {
                                    ReplyKeyboardPanel(
                                        keyboard = kb,
                                        onKey = { key ->
                                            when (key.kind) {
                                                ReplyKeyKind.WEBAPP -> key.webAppUrl?.let { url ->
                                                    openMiniApp(
                                                        app.materialgram.feature.miniapp.ui.MiniAppRequest(
                                                            chatId = viewModel.chatId,
                                                            botUserId = state.botMenu?.botUserId ?: viewModel.chatId,
                                                            url = url,
                                                            buttonText = key.text,
                                                        ),
                                                    )
                                                }
                                                ReplyKeyKind.TEXT -> viewModel.send(key.text)
                                                ReplyKeyKind.CONTACT -> confirmSharePhone = true
                                                ReplyKeyKind.LOCATION -> locationOpen = true
                                                ReplyKeyKind.POLL -> pollOpen = true
                                                ReplyKeyKind.UNSUPPORTED -> Toast.makeText(
                                                    context,
                                                    tr("Эта спец-кнопка пока не поддерживается"),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            if (kb.oneTime) {
                                                replyKbOpen = false
                                                viewModel.dismissReplyKeyboard(msgId)
                                            }
                                        },
                                    )
                                    Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                                }
                            }
                        }
                        // Панель эмодзи / стикеров / GIF — часть той же стеклянной панели: общий фон, без отдельных углов и «ручки».
                        AnimatedVisibility(
                            visible = pickerOpen,
                            enter = expandVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                                expandFrom = Alignment.Top,
                            ) + slideInVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                            ) { it / 5 } + fadeIn(tween(280, delayMillis = 40)),
                            exit = shrinkVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(160)),
                        ) {
                            val pickerImeOpen = WindowInsets.ime.getBottom(density) > 0
                            Column {
                                PickerTabs(selected = pickerTab, onSelect = { pickerTab = it })
                                // Фиксированная высота: панель не «прыгает» при смене вкладок; при открытой клавиатуре поиска сжимается, чтобы не залезть под шапку.
                                AnimatedContent(
                                    targetState = pickerTab,
                                    modifier = Modifier.fillMaxWidth().height(if (pickerImeOpen) 220.dp else 368.dp).clipToBounds(),
                                    transitionSpec = {
                                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                        (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 500f)) { dir * it / 3 } + fadeIn(tween(200, delayMillis = 60)))
                                            .togetherWith(slideOutHorizontally(tween(180)) { -dir * it / 3 } + fadeOut(tween(120)))
                                    },
                                    label = "pickerTab",
                                ) { tab ->
                                    when (tab) {
                                        PickerTab.Emoji -> EmojiTab(
                                            onPick = { setDraftText(draftValue.text + it) },
                                            modifier = Modifier.fillMaxSize(),
                                            viewModel = viewModel,
                                            onPickCustom = { st ->
                                                val fallback = st.emoji.ifEmpty { "⭐" }
                                                val offset = draftValue.text.length
                                                setDraftText(draftValue.text + fallback)
                                                if (st.customEmojiId != 0L) {
                                                    pendingEmojis = pendingEmojis + CustomEmojiSpan(offset, fallback.length, st.customEmojiId)
                                                }
                                            },
                                        )
                                        PickerTab.Stickers -> StickerTab(
                                            viewModel = viewModel,
                                            query = stickerQuery,
                                            onQueryChange = { stickerQuery = it },
                                            onPickFile = { pickStickerFile.launch("image/*") },
                                            onSent = { pickerOpen = false },
                                        )
                                        PickerTab.Gif -> GifTab(
                                            viewModel = viewModel,
                                            onPickFile = { pickMedia.launch("image/gif") },
                                            onSent = { pickerOpen = false },
                                        )
                                    }
                                }
                                if (!pickerImeOpen) {
                                    Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                                }
                            }
                        }

                        // Панель вложений: та же анимация и тот же стиль кнопок, что у панели эмодзи.
                        AnimatedVisibility(
                            visible = attachOpen,
                            enter = expandVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                                expandFrom = Alignment.Top,
                            ) + slideInVertically(
                                animationSpec = tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)),
                            ) { it / 5 } + fadeIn(tween(280, delayMillis = 40)),
                            exit = shrinkVertically(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                shrinkTowards = Alignment.Top,
                            ) + fadeOut(tween(160)),
                        ) {
                            Column {
                                AttachActionsPanel(
                                    onFile = { attachOpen = false; pickFile.launch("*/*") },
                                    onMedia = { attachOpen = false; pickMedia.launch("image/*") },
                                    onPoll = { attachOpen = false; pollOpen = true },
                                    onLocation = { attachOpen = false; locationOpen = true },
                                    onVoice = {
                                        attachOpen = false
                                        voiceTapMode = true
                                        startVoiceTap()
                                    },
                                    onRound = { attachOpen = false; openRound() },
                                )
                                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }
        }

        // Оверлей записи голосового: круг и контролы поверх стеклянной панели (внутри imePadding).
        if (voiceDragging) {
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .fillMaxWidth()
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 10.dp),
            ) {
                TelegramRecordingSurface(
                    amplitude = voiceLevel,
                    recording = voiceDragging,
                    locked = voiceHold == HOLD_LOCKED,
                    paused = voicePaused,
                    slideProgress = voiceSlideProgress,
                    cancelToProgress = voiceCancelToProgress,
                    dragUpPx = voiceDragUpPx,
                    canceledByGesture = voiceHold == HOLD_CANCELLED,
                    videoMode = false,
                    onPauseClick = toggleVoicePause,
                    onSendClick = { finishVoice(true) },
                )
            }
        }

        ScrollDownFab(
            visible = !atBottom && !voiceDragging,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = with(density) { bottomBarPx.toDp() } + 12.dp),
        )

        // Ошибки действий — общий диалог с объяснением, подробностями и повтором.
        // У неудачной отправки повтор уже есть на самом сообщении.
        ReportErrorEffect(
            error = state.error,
            onDismiss = viewModel::dismissError,
            title = tr("Не удалось выполнить действие"),
        )
        // Успешные действия остаются коротким подтверждением, а не красной ошибкой.
        LaunchedEffect(state.notice) {
            state.notice?.let {
                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                viewModel.dismissNotice()
            }
        }
    }

        // Запись кружка — вне контейнера с imePadding(), чтобы клавиатура не сдвигала оверлей записи.
        if (roundOpen) {
            VideoNoteRecorderOverlay(
                onSend = { path, seconds, length ->
                    roundOpen = false
                    roundHold = HOLD_NONE
                    roundAuto = false
                    roundSlideProgress = 1f
                    roundDragUpPx = 0f
                    scope.launch { viewModel.sendVideoNote(path, seconds, length) }
                    haptics(Haptics.Kind.Confirm)
                },
                onDismiss = {
                    roundOpen = false
                    roundHold = HOLD_NONE
                    roundAuto = false
                    roundSlideProgress = 1f
                    roundDragUpPx = 0f
                },
                autoStart = roundAuto,
                hold = roundHold,
                slideProgress = roundSlideProgress,
                dragUpPx = roundDragUpPx,
                camera = cameraPrefs,
                sendScope = scope,
            )
        }
    }

    // ───── диалоги и панели ─────

    if (locationOpen) {
        LocationDialog(
            onDismiss = { locationOpen = false },
            onSend = { lat, lon, accuracy, livePeriod ->
                locationOpen = false
                viewModel.sendLocation(lat, lon, accuracy, livePeriod)
                if (livePeriod > 0) viewModel.ensureLiveLocation(locationContext)
            },
        )
    }

    if (pollOpen) {
        PollDialog(
            onDismiss = { pollOpen = false },
            onSend = { q, options, anonymous, multiple ->
                pollOpen = false
                viewModel.sendPoll(q, options, anonymous, multiple)
            },
        )
    }

    paidMediaFor?.let { (messageId, media) ->
        PaidMediaPurchaseDialog(
            media = media,
            buying = paidMediaBuying,
            error = paidMediaError,
            onBuy = {
                if (!paidMediaBuying) {
                    paidMediaBuying = true
                    paidMediaError = null
                    scope.launch {
                        val ok = viewModel.buyPaidMedia(messageId)
                        paidMediaBuying = false
                        if (ok) {
                            paidMediaFor = null
                            Toast.makeText(context, tr("Медиа открыто"), Toast.LENGTH_SHORT).show()
                        } else {
                            paidMediaError = viewModel.state.value.error
                            viewModel.dismissError()
                        }
                    }
                }
            },
            onDismiss = { if (!paidMediaBuying) paidMediaFor = null },
        )
    }

    if (scheduleOpen) {
        ScheduleSendDialog(
            canWhenOnline = isDirect,
            onDismiss = { scheduleOpen = false },
            onConfirm = { schedule ->
                scheduleOpen = false
                val raw = draftValue.text
                val text = raw.trim()
                if (text.isNotEmpty()) {
                    val target = mode
                    val emojis = pendingEmojis
                    scope.launch {
                        val ok = when (target) {
                            is ComposerMode.Reply -> viewModel.sendScheduledAwait(
                                raw, schedule, replyToId = target.message.id,
                                customEmojis = emojis, replyQuote = target.quote,
                            )
                            else -> viewModel.sendScheduledAwait(raw, schedule, customEmojis = emojis)
                        }
                        finishSend(ok, raw)
                    }
                }
            },
        )
    }

    if (scheduledSheetOpen) {
        ScheduledMessagesSheet(
            items = scheduled,
            canWhenOnline = isDirect,
            onDismiss = { scheduledSheetOpen = false },
            onSendNow = viewModel::sendScheduledNow,
            onReschedule = viewModel::rescheduleMessage,
            onDelete = viewModel::deleteScheduled,
        )
    }

    pendingMedia?.let { pending ->
        MediaComposerDialog(
            pending = pending,
            onDismiss = { pendingMedia = null },
            onSend = { path, caption ->
                pendingMedia = null
                when (pending.kind) {
                    PendingKind.PHOTO -> viewModel.sendPhoto(path, caption)
                    PendingKind.GIF -> viewModel.sendAnimation(path, caption = caption)
                    PendingKind.VIDEO -> viewModel.sendVideo(path, caption)
                }
            },
        )
    }

    viewer?.let { (items, index) ->
        PhotoViewer(
            items = items,
            startIndex = index,
            viewModel = viewModel,
            onDismiss = { viewer = null },
            tapEdgesToFlip = prefs.mediaTapFlip,
        )
    }

    videoViewer?.let { (path, mime) ->
        VideoViewerDialog(
            path = path,
            onDismiss = { videoViewer = null },
            onError = {
                videoViewer = null
                scope.launch { openFile(context, path, mime) }
            },
        )
    }

    if (stickerSet != 0L) StickerSetSheet(setId = stickerSet, viewModel = viewModel, onDismiss = { stickerSet = 0L })

    val menuMsgId = menuFor?.message?.id ?: 0L
    val menuReactions by produceState(AvailableReactionsInfo(QuickReactions, false), menuMsgId) {
        value = if (menuMsgId == 0L) AvailableReactionsInfo(QuickReactions, false)
        else viewModel.availableReactionsInfo(menuMsgId)
    }

    menuFor?.let { entry ->
        val m = state.messages.firstOrNull { it.id == entry.message.id } ?: entry.message
        val albumIds = entry.ids
        val albumMedia = entry.albumMedia.ifEmpty { listOfNotNull(m.media) }
        val pinned = state.pinned.any { it.id == m.id }
        val isTranslated = m.id in state.translations
        val senderUid = m.senderUserId
        val canModSender = !m.isOutgoing && !m.isService && senderUid != null && senderUid != 0L
        val watchingSender = senderUid != null && "${viewModel.chatId}:$senderUid" in typingWatch.watched
        val captionEditable = m.media != null &&
                m.media.kind != MediaKind.STICKER && m.media.kind != MediaKind.VIDEO_NOTE
        MessageMenu(
            message = m,
            isRead = (state.readAt[m.id] ?: 0) > 0,
            canEdit = m.isOutgoing && (m.media == null || captionEditable) && m.poll == null &&
                    m.location == null && !m.isService,
            canSave = albumMedia.any { !it.locked },
            canShadowBan = canModSender,
            canWatchTyping = canModSender && state.isGroup,
            watchingTyping = watchingSender,
            reactions = menuReactions.emojis.ifEmpty { QuickReactions },
            onDismiss = { menuFor = null },
            onReact = { viewModel.react(m.id, it) },
            onReply = {
                val author = if (m.isOutgoing) tr("Вы") else m.senderKey?.let { senders[it]?.name } ?: state.title
                mode = ComposerMode.Reply(m, author = author)
                menuFor = null
            },
            onReplyWithQuote = if (m.text.isNotBlank()) ({ quoteTarget = m; menuFor = null }) else null,
            onSave = {
                val medias = albumMedia.filter { !it.locked }
                menuFor = null
                if (medias.isNotEmpty()) {
                    scope.launch {
                        var saved = 0
                        var failed = 0
                        if (medias.size > 1) {
                            Toast.makeText(context, tr("Скачиваем файлы…"), Toast.LENGTH_SHORT).show()
                        }
                        for (media in medias) {
                            val existing = viewModel.fileState(media.fileId).first().path
                            val path = if (existing != null) existing else {
                                if (medias.size == 1) {
                                    Toast.makeText(context, tr("Скачиваем файл…"), Toast.LENGTH_SHORT).show()
                                }
                                viewModel.download(media.fileId, 32)
                                kotlinx.coroutines.withTimeoutOrNull(30_000L) {
                                    viewModel.fileState(media.fileId).first { it.path != null }.path
                                }
                            }
                            if (path == null || !saveToGallery(context, path, media.name, media.mimeType, media.kind)) {
                                failed++
                            } else {
                                saved++
                            }
                        }
                        val message = when {
                            failed == 0 && saved == 1 -> tr("Сохранено")
                            failed == 0 -> tr("Сохранено файлов: {0}", saved)
                            saved == 0 && medias.size == 1 -> tr("Не удалось сохранить")
                            saved == 0 -> tr("Не удалось сохранить файлы")
                            else -> tr("Сохранено: {0}, ошибок: {1}", saved, failed)
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onForward = { forwardForIds = albumIds.toList(); menuFor = null },
            onSaveToSaved = { viewModel.forwardToSaved(albumIds.toList()); menuFor = null },
            isPinned = pinned,
            onPin = { if (pinned) viewModel.unpin(m.id) else viewModel.pin(m.id); menuFor = null },
            onEdit = { mode = ComposerMode.Edit(m); setDraftText(m.text); pendingEmojis = m.emojis; menuFor = null },
            onDelete = {
                menuFor = null
                // Альбом удаляется целиком, как в Telegram, а не только сообщение с подписью.
                val albumMessages = state.messages.filter { it.id in albumIds }
                if (albumMessages.size > 1) confirmDeleteBatch = albumMessages else confirmDeleteMsg = m
            },
            onShadowBan = { m.senderUserId?.let(viewModel::shadowBan); menuFor = null },
            onToggleTypingWatch = { m.senderUserId?.let(viewModel::toggleTypingWatch); menuFor = null },
            onCopy = if (m.text.isNotEmpty()) ({ copyToClipboard(context, m.text); menuFor = null }) else null,
            onTranslate = if (!state.isSecret && m.text.isNotBlank()) ({
                if (isTranslated) viewModel.hideTranslation(m.id)
                else viewModel.translate(m, Locale.getDefault().language)
                menuFor = null
            }) else null,
            translated = isTranslated,
            onResend = if (m.canRetry) ({ menuFor = null; viewModel.resend(m.id) }) else null,
            onSelect = { selectedIds = selectedIds + albumIds; menuFor = null },
            onCopyLink = {
                menuFor = null
                scope.launch {
                    val link = viewModel.messageLink(m.id)
                    if (link != null) copyToClipboard(context, link)
                    else Toast.makeText(context, tr("Ссылка недоступна"), Toast.LENGTH_SHORT).show()
                }
            },
            onPublicForwards = if (m.isChannelPost) ({ menuFor = null; viewModel.openPublicForwards(m.id) }) else null,
            onNote = { noteFor = m; menuFor = null },
            hasNote = app.materialgram.feature.extras.MessageNotesStore.get(context).get(viewModel.chatId, m.id) != null,
            onReport = if (!m.isOutgoing && !m.isService) ({ viewModel.reportMessage(m.id); menuFor = null }) else null,
            chatId = viewModel.chatId,
            showTimeSeconds = prefs.showTimeSeconds,
            anchor = menuAnchor,
            viewModel = viewModel,
            allowCustomEmoji = menuReactions.allowCustomEmoji,
        )
    }

    forwardForIds?.let { ids ->
        val allChats by viewModel.chats.collectAsState()
        ForwardTargetSheet(
            count = ids.size,
            chats = allChats,
            onForward = { targetChatId, removeSender ->
                viewModel.forwardBatch(ids, targetChatId, removeSender = removeSender)
                forwardForIds = null
            },
            onDismiss = { forwardForIds = null },
        )
    }

    publicForwards?.let { forwards ->
        PublicForwardsSheet(
            state = forwards,
            fileState = viewModel.fileState,
            onLoadMore = viewModel::loadMorePublicForwards,
            onRetry = { viewModel.openPublicForwards(forwards.messageId) },
            onOpenPost = { forwardChatId, forwardMessageId ->
                viewModel.dismissPublicForwards()
                onOpenForward(forwardChatId, forwardMessageId)
            },
            onDismiss = viewModel::dismissPublicForwards,
        )
    }

    confirmDeleteBatch?.let { batch ->
        val showRevokeChoice = isDirect || state.canDeleteForAll || batch.all { it.isOutgoing }
        var revoke by remember(batch) { mutableStateOf(showRevokeChoice) }
        AlertDialog(
            onDismissRequest = { confirmDeleteBatch = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(tr("Удалить сообщения ({0})?", batch.size)) },
            text = {
                if (showRevokeChoice) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { revoke = !revoke })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveCheckbox(checked = revoke, onCheckedChange = { revoke = it })
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.isGroup || state.isChannel) tr("Удалить у всех") else tr("Также удалить у собеседника"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Text("Сообщения будут удалены только у вас.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ids = batch.map { it.id }
                    confirmDeleteBatch = null
                    selectedIds = emptySet()
                    viewModel.deleteBatch(ids, revoke = showRevokeChoice && revoke)
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteBatch = null }) { Text("Отмена") } },
        )
    }

    if (pinnedSheetOpen && state.pinned.isNotEmpty()) {
        PinnedMessagesSheet(
            items = state.pinned,
            viewModel = viewModel,
            onJump = { id ->
                pinnedSheetOpen = false
                viewModel.jumpTo(id)
            },
            onUnpin = { id -> viewModel.unpin(id) },
            onUnpinAll = {
                pinnedSheetOpen = false
                viewModel.unpinAll()
            },
            onDismiss = { pinnedSheetOpen = false },
        )
    }

    confirmDeleteMsg?.let { m ->
        val showRevokeChoice = isDirect || state.canDeleteForAll || m.isOutgoing
        var revoke by remember(m.id) { mutableStateOf(showRevokeChoice) }
        AlertDialog(
            onDismissRequest = { confirmDeleteMsg = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Удалить сообщение?") },
            text = {
                if (showRevokeChoice) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { revoke = !revoke })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressiveCheckbox(checked = revoke, onCheckedChange = { revoke = it })
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.isGroup || state.isChannel) "Удалить у всех" else "Также удалить у собеседника",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Text("Сообщение будет удалено только у вас.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteMsg = null
                    viewModel.delete(m.id, revoke = showRevokeChoice && revoke)
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteMsg = null }) { Text("Отмена") } },
        )
    }

    if (confirmClearHistory) {
        var revoke by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            icon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
            title = { Text("Очистить историю?") },
            text = {
                Column {
                    Text("Все сообщения в этом чате будут удалены.")
                    if (isDirect && state.canDeleteForAll) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(onClick = { revoke = !revoke })
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExpressiveCheckbox(checked = revoke, onCheckedChange = { revoke = it })
                            Spacer(Modifier.width(6.dp))
                            Text("Также удалить у собеседника", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    viewModel.clearHistory(revoke = isDirect && state.canDeleteForAll && revoke)
                }) { Text("Очистить") }
            },
            dismissButton = { TextButton(onClick = { confirmClearHistory = false }) { Text("Отмена") } },
        )
    }

    noteFor?.let { m ->
        val notes = app.materialgram.feature.extras.MessageNotesStore.get(context)
        val existing = notes.get(viewModel.chatId, m.id)
        app.materialgram.feature.extras.MessageNoteDialog(
            messagePreview = m.summary.ifBlank { m.text },
            initial = existing?.text.orEmpty(),
            onSave = { notes.set(viewModel.chatId, m.id, it, m.summary.ifBlank { m.text }); noteFor = null },
            onDelete = if (existing != null) ({ notes.remove(viewModel.chatId, m.id); noteFor = null }) else null,
            onDismiss = { noteFor = null },
        )
    }

    confirmCallVideo?.let { video ->
        AlertDialog(
            onDismissRequest = { confirmCallVideo = null },
            icon = { Icon(if (video) Icons.Filled.Videocam else Icons.Filled.Call, contentDescription = null) },
            title = { Text(if (video) "Начать видеозвонок?" else "Позвонить?") },
            text = { Text(tr("Вы собираетесь позвонить собеседнику «{0}».", state.title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCallVideo = null
                    onCall(viewModel.chatId, video)
                }) { Text(if (video) "Видеозвонок" else "Позвонить") }
            },
            dismissButton = { TextButton(onClick = { confirmCallVideo = null }) { Text("Отмена") } },
        )
    }

    quoteTarget?.let { targetMsg ->
        var quoteValue by remember(targetMsg.id) {
            mutableStateOf(TextFieldValue(targetMsg.text, TextRange(0, targetMsg.text.length)))
        }
        AlertDialog(
            onDismissRequest = { quoteTarget = null },
            icon = { Icon(Icons.Filled.FormatQuote, contentDescription = null) },
            title = { Text("Ответить с цитатой") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Выделите нужный фрагмент или оставьте текст целиком:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = quoteValue,
                        onValueChange = { quoteValue = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 180.dp),
                        maxLines = 6,
                    )
                }
            },
            confirmButton = {
                val chosen = remember(quoteValue) {
                    val s = quoteValue.selection
                    if (s.length > 0) quoteValue.text.substring(s.min, s.max).trim()
                    else quoteValue.text.trim()
                }
                TextButton(
                    enabled = chosen.isNotEmpty(),
                    onClick = {
                        val author = if (targetMsg.isOutgoing) tr("Вы") else targetMsg.senderKey?.let { senders[it]?.name } ?: state.title
                        mode = ComposerMode.Reply(targetMsg, chosen, author = author)
                        quoteTarget = null
                    },
                ) { Text("Цитировать") }
            },
            dismissButton = { TextButton(onClick = { quoteTarget = null }) { Text("Отмена") } },
        )
    }

    if (confirmSharePhone) {
        AlertDialog(
            onDismissRequest = { confirmSharePhone = false },
            icon = { Icon(Icons.Filled.Call, contentDescription = null) },
            title = { Text("Отправить номер телефона?") },
            text = { Text(tr("Ваш номер телефона будет отправлен в чат «{0}».", state.title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSharePhone = false
                    viewModel.sendOwnContact()
                }) { Text("Отправить") }
            },
            dismissButton = { TextButton(onClick = { confirmSharePhone = false }) { Text("Отмена") } },
        )
    }
}

private fun copyToClipboard(context: android.content.Context, text: String) {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java)
    cm?.setPrimaryClip(android.content.ClipData.newPlainText("MaterialGram", text))
}

@Composable
private fun ScrollDownFab(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
private fun SelectionTopBar(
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
private fun ChatTopBar(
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
    unreadMentions: Int = 0,
    unreadReactions: Int = 0,
    unreadPollVotes: Int = 0,
    onReadAllMentions: () -> Unit = {},
    onReadAllReactions: () -> Unit = {},
    onReadAllPollVotes: () -> Unit = {},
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
                if (unreadMentions > 0) {
                    DropdownMenuItem(
                        text = { Text(tr("Прочитать упоминания ({0})", unreadMentions)) },
                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, null) },
                        onClick = { onOverflow(false); onReadAllMentions() },
                    )
                }
                if (unreadReactions > 0) {
                    DropdownMenuItem(
                        text = { Text(tr("Прочитать реакции ({0})", unreadReactions)) },
                        leadingIcon = { Icon(Icons.Filled.Favorite, null) },
                        onClick = { onOverflow(false); onReadAllReactions() },
                    )
                }
                if (unreadPollVotes > 0) {
                    DropdownMenuItem(
                        text = { Text(tr("Прочитать голоса ({0})", unreadPollVotes)) },
                        leadingIcon = { Icon(Icons.Filled.Poll, null) },
                        onClick = { onOverflow(false); onReadAllPollVotes() },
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
private fun ChatSearchBar(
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
private fun PinnedBar(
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageList(
    topPad: androidx.compose.ui.unit.Dp,
    bottomPad: androidx.compose.ui.unit.Dp,
    entries: List<ChatEntry>,
    listState: LazyListState,
    state: ChatUiState,
    prefs: app.materialgram.core.settings.ChatPrefs,
    viewModel: ChatViewModel,
    senders: Map<Long, app.materialgram.feature.chat.data.SenderInfo>,
    replies: Map<String, app.materialgram.feature.chat.data.ReplyPreview>,
    selectedIds: Set<Long>,
    onToggleSelect: (Set<Long>) -> Unit,
    onOpenMedia: (List<MediaItem>, Int) -> Unit,
    onBuyPaidMedia: (Long, MediaItem) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onOpenComments: (Long, Long) -> Unit,
    onLongPress: (ChatEntry, MessageAnchor) -> Unit,
    onReact: (Long, String) -> Unit,
    onReplyTap: (ReplyRef) -> Unit,
    onSwipeReply: (MessageItem) -> Unit,
    onInsertDraft: (String) -> Unit = {},
) {
    val motion = MaterialTheme.motionScheme
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val listHaptics = rememberHaptics()
    val selectionActive = selectedIds.isNotEmpty()
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val paneWidthDp = maxWidth.value
    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = Modifier.fillMaxSize(),
        // contentPadding физический и при reverseLayout не меняется местами: top — у верхней панели, bottom — у нижней.
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 8.dp, end = 8.dp,
            top = topPad + 8.dp,
            bottom = bottomPad + 8.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(
            count = entries.size,
            key = { entries[it].key },
            // Тип контента: Compose переиспользует разметку пузырей одного вида, а не пересобирает с нуля.
            contentType = {
                val e = entries[it]
                when {
                    e.message.isService -> 0
                    e.albumMedia.size > 1 -> 1
                    e.message.media != null -> 2
                    else -> 3
                }
            },
        ) { index ->
            val entry = entries[index]
            val older = entries.getOrNull(index + 1)      // reverseLayout: следующий в списке — более старый
            val newer = entries.getOrNull(index - 1)
            val m = entry.message

            // Разделитель даты показываем над первым сообщением дня (визуально выше → рисуется после в reverse).
            // Без placement-анимации: при вставке нового сообщения в reverseLayout она сдвигала весь список
            // и давала рывок при отправке. Остаются только мягкое появление и исчезновение.
            Column(
                if (lowTier) Modifier else Modifier.animateItem(
                    fadeInSpec = tween(140),
                    placementSpec = null,
                    fadeOutSpec = tween(120),
                ),
            ) {
                if (older == null || !sameDay(older.message.date, m.date)) DateChip(m.date)

                if (m.isService) {
                    ServiceMessage(m.text)
                } else {
                    val groupedWithOlder = older != null && !older.message.isService &&
                            older.message.senderKey == m.senderKey && older.message.isOutgoing == m.isOutgoing &&
                            sameDay(older.message.date, m.date) && m.date - older.message.date < 300
                    val groupedWithNewer = newer != null && !newer.message.isService &&
                            newer.message.senderKey == m.senderKey && newer.message.isOutgoing == m.isOutgoing &&
                            sameDay(newer.message.date, m.date) && newer.message.date - m.date < 300

                    LaunchedEffect(m.senderKey) { m.senderKey?.let(viewModel::ensureSender) }
                    LaunchedEffect(m.forward?.key) { m.forward?.key?.let(viewModel::ensureSender) }
                    LaunchedEffect(m.reply) { m.reply?.let(viewModel::ensureReply) }

                    MessageRow(
                        entry = entry,
                        showSender = state.isGroup && !m.isOutgoing && !groupedWithOlder,
                        sender = m.senderKey?.let { senders[it] },
                        forwardSender = m.forward?.key?.let { senders[it] },
                        showAvatar = state.isGroup && !m.isOutgoing && !groupedWithNewer,
                        tailTop = groupedWithOlder,
                        tailBottom = groupedWithNewer,
                        edited = state.edits.containsKey(m.id),
                        read = (state.readAt[m.id] ?: 0) > 0,
                        deleted = m.id in state.deletedIds,
                        vanishing = m.id in state.vanishingIds,
                        selected = entry.ids.all { it in selectedIds },
                        selectionActive = selectionActive,
                        onToggleSelect = { onToggleSelect(entry.ids) },
                        textSize = prefs.textSize,
                        radius = prefs.bubbleRadius,
                        bubbleOpacity = prefs.bubbleOpacity,
                        ownBubbleColor = prefs.ownBubbleColor,
                        otherBubbleColor = prefs.otherBubbleColor,
                        chatAvatarSize = prefs.chatAvatarSize,
                        bubbleMaxWidthPercent = prefs.bubbleMaxWidthPercent,
                        paneWidthDp = paneWidthDp,
                        showTimeSeconds = prefs.showTimeSeconds,
                        replyPreview = m.reply?.let { replies["${it.chatId}:${it.messageId}"] },
                        translation = state.translations[m.id],
                        translating = m.id in state.translatingIds,
                        onHideTranslation = { viewModel.hideTranslation(m.id) },
                        viewModel = viewModel,
                        onOpenMedia = onOpenMedia,
                        onBuyPaidMedia = onBuyPaidMedia,
                        onOpenProfile = onOpenProfile,
                        onOpenComments = onOpenComments,
                        onLongPress = { a -> onLongPress(entry, a) },
                        onReact = { emoji -> onReact(m.id, emoji) },
                        senders = senders,
                        onDoubleTap = if (prefs.doubleTapReact) ({
                            viewModel.quickReact(m.id)
                            listHaptics(Haptics.Kind.Click)
                        }) else null,
                        onSwipeReply = { onSwipeReply(m) },
                        onInsertDraft = onInsertDraft,
                    )
                }
            }
        }
        // В reverseLayout элемент в конце списка рисуется сверху — это индикатор подгрузки истории.
        if (state.loadingOlder) {
            item(key = "older-loading") {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(Modifier.size(22.dp), contained = true)
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageRow(
    entry: ChatEntry,
    showSender: Boolean,
    sender: app.materialgram.feature.chat.data.SenderInfo?,
    forwardSender: app.materialgram.feature.chat.data.SenderInfo?,
    showAvatar: Boolean,
    tailTop: Boolean,
    tailBottom: Boolean,
    edited: Boolean,
    read: Boolean,
    deleted: Boolean,
    vanishing: Boolean,
    selected: Boolean,
    selectionActive: Boolean,
    onToggleSelect: () -> Unit,
    textSize: Int,
    radius: Int,
    bubbleOpacity: Int,
    ownBubbleColor: Long,
    otherBubbleColor: Long,
    chatAvatarSize: Int = 40,
    bubbleMaxWidthPercent: Int = 82,
    paneWidthDp: Float = 0f,
    showTimeSeconds: Boolean = false,
    replyPreview: app.materialgram.feature.chat.data.ReplyPreview?,
    translation: String? = null,
    translating: Boolean = false,
    onHideTranslation: () -> Unit = {},
    viewModel: ChatViewModel,
    onOpenMedia: (List<MediaItem>, Int) -> Unit,
    onBuyPaidMedia: (Long, MediaItem) -> Unit,
    onOpenProfile: (Long) -> Unit,
    onOpenComments: (Long, Long) -> Unit,
    onLongPress: (MessageAnchor) -> Unit,
    onReact: (String) -> Unit,
    senders: Map<Long, app.materialgram.feature.chat.data.SenderInfo>,
    onDoubleTap: (() -> Unit)?,
    onSwipeReply: () -> Unit,
    onInsertDraft: (String) -> Unit = {},
) {
    val m = entry.message
    val scheme = MaterialTheme.colorScheme
    val mine = m.isOutgoing
    val customHex = if (mine) ownBubbleColor else otherBubbleColor
    val alphaFactor = (bubbleOpacity / 100f).coerceIn(0.3f, 1f)
    val baseContainer = if (customHex != 0L) Color(customHex.toInt()) else if (mine) scheme.primaryContainer else scheme.surfaceContainerHigh
    val container = baseContainer.copy(alpha = alphaFactor)
    // Медиа без подписи живёт без пузыря: фото, видео, GIF, стикер и кружок не должны
    // лежать на цветной плашке. Плашка остаётся, если есть текст, реплай, автор, реакции и т. п.
    val mediaItems = if (entry.albumMedia.size > 1) entry.albumMedia else listOfNotNull(m.media)
    val hasBubbleExtras = m.text.isNotBlank() || m.reply != null || showSender || m.forward != null ||
            m.reactions.isNotEmpty() || m.viewCount > 0 || m.buttons.isNotEmpty() || m.hasComments ||
            edited || translation != null || translating || m.poll != null || m.location != null
    val bareMedia = !deleted && !hasBubbleExtras && mediaItems.isNotEmpty() &&
            mediaItems.none { it.locked } &&
            mediaItems.all {
                it.kind == MediaKind.PHOTO || it.kind == MediaKind.VIDEO ||
                        it.kind == MediaKind.ANIMATION || it.kind == MediaKind.STICKER ||
                        it.kind == MediaKind.VIDEO_NOTE
            }
    val bubbleColor = when {
        deleted -> scheme.errorContainer.copy(alpha = 0.6f)
        bareMedia -> Color.Transparent
        else -> container
    }
    val content = if (customHex != 0L) {
        if (baseContainer.luminance() > 0.52f) Color(0xFF1A1C1E) else Color.White
    } else if (mine) scheme.onPrimaryContainer else scheme.onSurface
    val muted = content.copy(alpha = 0.68f)

    val big = radius.dp
    val small = 6.dp

    // ── Свайп сообщения: быстрый ответ как в Telegram ──
    // Исходящее сдвигается влево, входящее — вправо: в сторону автора. Перешли порог — нацепился «реплай».
    val replyThreshold = with(LocalDensity.current) { 64.dp.toPx() }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var swipeArmed by remember { mutableStateOf(false) }
    var swipeSettle by remember { mutableIntStateOf(0) }
    val swipeDir = if (mine) -1f else 1f
    // Плавно возвращаем пузырь на место после свайпа-ответа.
    LaunchedEffect(swipeSettle) {
        if (swipeSettle > 0 && swipeOffset != 0f) {
            val start = swipeOffset
            val startTime = System.currentTimeMillis()
            val durationMs = 220L
            while (true) {
                val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(0)
                val t = (elapsed / durationMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                swipeOffset = start * (1f - eased)
                if (t >= 1f) {
                    swipeOffset = 0f
                    break
                }
                delay(16)
            }
            swipeArmed = false
        }
    }

    // «Хвост» — малое скругление у нижнего угла со стороны автора; при кнопках или комментариях оба нижних угла малые для плотной стыковки.
    val attachedBottom = m.hasComments || m.buttons.isNotEmpty()
    val shape: Shape = if (mine) {
        RoundedCornerShape(
            topStart = big,
            bottomStart = if (attachedBottom) small else big,
            topEnd = if (tailTop) small else big,
            bottomEnd = small,
        )
    } else {
        RoundedCornerShape(
            topEnd = big,
            bottomEnd = if (attachedBottom) small else big,
            topStart = if (tailTop) small else big,
            bottomStart = small,
        )
    }

    // Растворение при удалении: пузырь чуть уменьшается к стороне автора, гаснет и уезжает за край.
    val vanish by animateFloatAsState(
        targetValue = if (vanishing) 1f else 0f,
        animationSpec = tween(ChatViewModel.VANISH_MS, easing = FastOutSlowInEasing),
        label = "vanish",
    )
    // Снимок сообщения для меню: при долгом тапе оно рисуется чётко поверх размытого фона.
    val captureLayer = rememberGraphicsLayer()
    val coordsRef = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(1) }
    var capturing by remember { mutableStateOf(false) }
    val captureScope = rememberCoroutineScope()
    val fireLongPress: () -> Unit = {
        captureScope.launch {
            // Слой пишется только на время снимка: в обычной отрисовке лишней работы нет.
            capturing = true
            withFrameNanos { }
            withFrameNanos { }
            val bmp = runCatching { captureLayer.toImageBitmap() }.getOrNull()
            capturing = false
            val pos = coordsRef[0]?.takeIf { it.isAttached }?.positionOnScreen()
            onLongPress(
                MessageAnchor(
                    pos ?: androidx.compose.ui.geometry.Offset.Zero,
                    captureLayer.size,
                    if (pos != null) bmp else null,
                ),
            )
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (selected) it.background(scheme.primary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)) else it }
            .let { if (selectionActive) it.combinedClickable(onClick = onToggleSelect) else it }
            .graphicsLayer {
                if (vanish > 0f) {
                    alpha = 1f - vanish
                    val k = 1f - 0.12f * vanish
                    scaleX = k
                    scaleY = k
                    transformOrigin = TransformOrigin(if (mine) 1f else 0f, 0.5f)
                    translationX = (if (mine) 1f else -1f) * 24.dp.toPx() * vanish
                }
            }
            .padding(top = if (tailTop) 0.dp else 6.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (selectionActive && !mine) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(end = 6.dp, bottom = 6.dp).size(20.dp),
            )
        }
        if (!mine && showAvatar && (sender != null || m.senderKey != null)) {
            val targetKey = sender?.key ?: m.senderKey!!
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable(enabled = !selectionActive) { onOpenProfile(targetKey) },
            ) {
                FileAvatar(
                    title = sender?.name ?: "",
                    fileId = sender?.avatarFileId,
                    fileState = { viewModel.fileState(it) },
                    size = chatAvatarSize.dp,
                    enablePressScale = false,
                )
            }
            Spacer(Modifier.size(8.dp))
        } else if (!mine && viewModel.state.value.isGroup) {
            Spacer(Modifier.size((chatAvatarSize + 8).dp))
        }

        val containerWidthDp = if (paneWidthDp > 0f) paneWidthDp else androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat()
        val groupReserve = if (!mine && viewModel.state.value.isGroup) chatAvatarSize + 14 else 0
        // Кружок при просмотре увеличивается — ему нужна вся доступная ширина, а не лимит пузыря.
        val roundOnly = bareMedia && m.media?.kind == MediaKind.VIDEO_NOTE
        val maxBubbleWidth = if (roundOnly) (containerWidthDp - groupReserve - 16f).coerceAtLeast(220f).dp
        else ((containerWidthDp * bubbleMaxWidthPercent / 100f) - groupReserve).coerceIn(220f, 440f).dp
        Column(
            Modifier
                .widthIn(max = maxBubbleWidth)
                .width(IntrinsicSize.Max)
                .onGloballyPositioned { coordsRef[0] = it }
                .drawWithContent {
                    if (capturing) {
                        captureLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(captureLayer)
                    } else {
                        drawContent()
                    }
                },
            verticalArrangement = Arrangement.spacedBy(if (m.hasComments) 0.dp else 2.dp),
        ) {
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                // Подсказка за пузырём: стрелка реплая проявляется по мере свайпа.
                Icon(
                    Icons.AutoMirrored.Filled.Reply,
                    contentDescription = tr("Ответить"),
                    tint = scheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            val t = (swipeOffset / replyThreshold).coerceIn(0f, 1f)
                            alpha = t
                            scaleX = 0.6f + 0.4f * t
                            scaleY = 0.6f + 0.4f * t
                        },
                )
                Surface(
                    color = bubbleColor,
                    contentColor = content,
                    shape = shape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset((swipeOffset * swipeDir).roundToInt(), 0) }
                        .clip(shape)
                        .longPressFirst(m.id, fireLongPress)
                        .combinedClickable(
                            onClick = { if (selectionActive) onToggleSelect() },
                            onDoubleClick = if (!selectionActive && onDoubleTap != null) ({ onDoubleTap() }) else null,
                        )
                        .pointerInput(m.id, swipeDir) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    swipeSettle++
                                    if (swipeArmed) {
                                        swipeArmed = false
                                        onSwipeReply()
                                    }
                                },
                                onDragCancel = { swipeSettle++ },
                            ) { change, amount ->
                                change.consume()
                                swipeOffset = (swipeOffset + amount * swipeDir).coerceAtLeast(0f)
                                swipeArmed = swipeArmed || swipeOffset >= replyThreshold
                            }
                        },
                ) {
                    Column(
                        Modifier.padding(
                            top = if (bareMedia) 0.dp else 6.dp,
                            bottom = if (bareMedia) 0.dp else if (m.hasComments) 3.dp else 6.dp,
                            start = if (bareMedia) 0.dp else 5.dp,
                            end = if (bareMedia) 0.dp else 5.dp,
                        ),
                    ) {
                        if (showSender && (sender != null || m.senderKey != null)) {
                            val targetKey = sender?.key ?: m.senderKey!!
                            val senderTitle = sender?.name?.ifBlank { sender.username?.let { "@$it" }.orEmpty() }
                                ?: tr("Пользователь")
                            val senderColor = senderColorFor(targetKey, scheme.primary)
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !selectionActive) { onOpenProfile(targetKey) }
                                    .padding(start = 9.dp, end = 9.dp, top = 2.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    senderTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = senderColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                MaterialGramBadge(targetKey, size = 14.dp)
                                val uname = sender?.username
                                if (!uname.isNullOrBlank() && !senderTitle.contains("@$uname", ignoreCase = true)) {
                                    Text(
                                        "@$uname",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = senderColor.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        m.forward?.let { f ->
                            val forwardName = forwardSender?.name?.takeIf { it.isNotBlank() }
                                ?: f.hiddenName.ifEmpty { f.signature.ifEmpty { tr("неизвестного") } }
                            // Пересылатель (автор текущего сообщения) — если это другой пользователь
                            val forwarderId = m.senderUserId ?: m.senderChatId
                            val showForwarder = f.key != null && forwarderId != null && forwarderId != f.key
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tr("Переслано от {0}", forwardName),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(8.dp))
                                        .let { mod ->
                                            val fk = f.key
                                            if (fk != null) mod.clickable(enabled = !selectionActive) { onOpenProfile(fk) } else mod
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                                if (showForwarder) {
                                    val forwarder = senders[forwarderId]
                                    val forwarderName = forwarder?.name?.takeIf { it.isNotBlank() } ?: tr("пользователя")
                                    Text(
                                        text = tr("· переслал {0}", forwarderName),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.tertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !selectionActive) { onOpenProfile(forwarderId) }
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        if (m.reply != null) {
                            val replyTint = if (mine) content.copy(alpha = 0.88f) else scheme.primary
                            ReplyQuote(
                                author = replyPreview?.author.orEmpty(),
                                text = m.reply.quote ?: replyPreview?.text ?: "…",
                                emojis = if (m.reply.quote != null) emptyList() else replyPreview?.emojis.orEmpty(),
                                viewModel = viewModel,
                                onClick = {
                                     val ref = m.reply
                                    // Если мы в ветке обсуждения (threadId != 0) и реплай указывает в другой чат (канал),
                                    // открываем исходный чат и переходим к сообщению через onOpenComments.
                                    if (m.threadId != 0L && ref.chatId != m.chatId) {
                                        onOpenComments(ref.chatId, ref.messageId)
                                    } else {
                                        viewModel.jumpTo(ref.messageId)
                                    }
                                },
                                tint = replyTint,
                                textColor = content,
                                background = replyTint.copy(alpha = 0.11f),
                                isQuote = m.reply.quote != null,
                            )
                        }

                        // Медиа. Без подписи оно живёт без пузыря, а время и статус рисуются поверх.
                        val mediaPad = if (bareMedia) 0.dp else 2.dp
                        val metaTime = timeOf(m.date, showTimeSeconds)
                        if (entry.albumMedia.size > 1) {
                            Box(Modifier.padding(horizontal = mediaPad).clip(RoundedCornerShape(18.dp))) {
                                AlbumMedia(
                                    entry.albumMedia, viewModel,
                                    onOpenPhoto = { clicked ->
                                        onOpenMedia(entry.albumMedia, entry.albumMedia.indexOf(clicked).coerceAtLeast(0))
                                    },
                                    onLockedClick = { onBuyPaidMedia(m.id, it) },
                                )
                                if (bareMedia) {
                                    MediaMetaBadge(
                                        time = metaTime,
                                        mine = mine,
                                        read = read,
                                        sending = m.sending,
                                        failed = m.failed,
                                        canRetry = m.canRetry,
                                        error = m.sendError,
                                        onRetry = { viewModel.resend(m.id) },
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                    )
                                }
                            }
                        } else {
                            m.media?.let { media ->
                                val rounded = media.kind == MediaKind.PHOTO || media.kind == MediaKind.VIDEO ||
                                        media.kind == MediaKind.ANIMATION
                                Box(Modifier.padding(horizontal = mediaPad).let { if (rounded) it.clip(RoundedCornerShape(18.dp)) else it }) {
                                    MessageMedia(
                                        media, viewModel,
                                        onOpenPhoto = { onOpenMedia(listOf(it), 0) },
                                        onLockedClick = if (media.locked) ({ onBuyPaidMedia(m.id, media) }) else null,
                                        // Время отправки кружка — всегда снаружи круга (под ним), не перекрывается краями.
                                        timeLabel = if (media.kind == MediaKind.VIDEO_NOTE) metaTime else null,
                                        // Кружок в процессе отправки/загрузки: кольцо прогресса и повтор при ошибке.
                                        sending = m.sending,
                                        failed = m.failed,
                                        canRetry = m.canRetry,
                                        sendError = m.sendError,
                                        onRetry = if (media.kind == MediaKind.VIDEO_NOTE) ({ viewModel.resend(m.id) }) else null,
                                    )
                                    if (bareMedia && media.kind != MediaKind.VIDEO_NOTE) {
                                        MediaMetaBadge(
                                            time = metaTime,
                                            mine = mine,
                                            read = read,
                                            sending = m.sending,
                                            failed = m.failed,
                                            canRetry = m.canRetry,
                                            error = m.sendError,
                                            onRetry = { viewModel.resend(m.id) },
                                            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        m.location?.let { loc ->
                            LocationMessage(
                                item = loc,
                                mine = mine,
                                onStopLive = { viewModel.stopLiveLocation(m.id) },
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                            )
                        }

                        m.poll?.let {
                            PollMessage(
                                poll = it,
                                messageId = m.id,
                                viewModel = viewModel,
                                canStop = mine,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        // Текст с поддержкой премиум-эмодзи, форматирования, спойлеров, ссылок, упоминаний, хэштегов и /команд ботов.
                        val openLink = LocalOpenLink.current
                        val openUsername = LocalOpenUsername.current
                        var spoilerRevealed by remember(m.id) { mutableStateOf(false) }
                        val effectiveLinkColor = remember(scheme.primary, container) {
                            app.materialgram.core.ui.theme.ensureContrast(scheme.primary, container, 3.2f)
                        }
                        val emojiInline = rememberEmojiInlineContent(
                            emojis = m.emojis,
                            viewModel = viewModel,
                            size = textSize.sp,
                            animated = viewModel.animateEmoji,
                        )
                        if (m.text.isNotEmpty()) {
                            app.materialgram.core.ui.component.FormattedTextContent(
                                text = m.text,
                                linkColor = effectiveLinkColor,
                                onOpen = openLink,
                                onMention = openUsername,
                                onCommand = { cmd -> viewModel.send(cmd) },
                                emojis = m.emojis,
                                links = m.links,
                                styles = m.styles,
                                inlineContent = emojiInline,
                                spoilerRevealed = spoilerRevealed,
                                onToggleSpoiler = { spoilerRevealed = !spoilerRevealed },
                                textColor = content,
                                style = with(app.materialgram.core.ui.theme.FontRole.Messages) {
                                    MaterialTheme.typography.bodyMedium.copy(
                                        color = content,
                                        fontSize = textSize.sp,
                                        lineHeight = (textSize * 1.32f).sp,
                                    ).let { app.materialgram.core.ui.theme.LocalRoleFontResolver.current(this, it) }
                                },
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                        if (translating || translation != null) {
                            Column(
                                Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(content.copy(alpha = 0.08f))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (translating) "Переводим…" else "Перевод",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (translation != null) {
                                        Text(
                                            "Скрыть",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = muted,
                                            modifier = Modifier.combinedClickable(onClick = onHideTranslation),
                                        )
                                    }
                                }
                                if (translation != null) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        translation,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = content,
                                            fontSize = (textSize - 1).coerceAtLeast(12).sp,
                                        ),
                                    )
                                }
                            }
                        }

                        // Реакции слева и время/просмотры/галочки справа.
                        // У медиа без пузыря время и статус уже нарисованы поверх содержимого.
                        if (!bareMedia) Row(
                            Modifier.fillMaxWidth().padding(end = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (m.reactions.isNotEmpty()) {
                                Box(Modifier.weight(1f)) {
                                    ReactionsRow(m, viewModel, onReact, contentColor = content, chosenColor = scheme.primary)
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            Row(
                                Modifier.padding(start = 6.dp, bottom = if (m.reactions.isNotEmpty()) 4.dp else 0.dp, top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (m.viewCount > 0) {
                                    Icon(
                                        Icons.Filled.Visibility,
                                        contentDescription = null,
                                        tint = muted,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.size(3.dp))
                                    Text(formatViews(m.viewCount), style = MaterialTheme.typography.labelMedium, color = muted)
                                    Spacer(Modifier.size(6.dp))
                                }
                                if (edited) {
                                    Text(tr("изм."), style = MaterialTheme.typography.labelMedium, color = muted)
                                    Spacer(Modifier.size(4.dp))
                                }
                                Text(timeOf(m.date, showTimeSeconds), style = MaterialTheme.typography.labelMedium, color = muted)
                                if (mine) {
                                    Spacer(Modifier.size(4.dp))
                                    when {
                                        m.sending -> Icon(
                                            Icons.Filled.Schedule,
                                            contentDescription = tr("Отправляется"),
                                            tint = muted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        m.failed -> Box(
                                            Modifier
                                                .size(20.dp)
                                                .then(
                                                    if (m.canRetry) Modifier.clickable { viewModel.resend(m.id) }
                                                    else Modifier,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Filled.ErrorOutline,
                                                contentDescription = m.sendError ?: tr("Не отправлено. Нажмите, чтобы повторить"),
                                                tint = scheme.error,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                        else -> Icon(
                                            if (read) Icons.Filled.DoneAll else Icons.Filled.Done,
                                            contentDescription = null,
                                            tint = if (read) scheme.primary else muted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (m.buttons.isNotEmpty()) {
                val kbScope = rememberCoroutineScope()
                InlineKeyboard(
                    message = m,
                    viewModel = viewModel,
                    mine = mine,
                    customBubbleBg = if (customHex != 0L) baseContainer else null,
                    bottomOuter = if (m.hasComments) small else big,
                    onSwitchInline = { query, _, botId ->
                        kbScope.launch {
                            val targetId = botId ?: viewModel.chatId
                            val uname = viewModel.botUsername(targetId)
                            val prefill = buildString {
                                if (!uname.isNullOrBlank()) append("@").append(uname).append(' ')
                                if (query.isNotBlank()) append(query.trim()).append(' ')
                            }
                            if (prefill.isNotEmpty()) onInsertDraft(prefill)
                        }
                    },
                    onOpenUser = { uid -> viewModel.openSender(uid, onOpenProfile) },
                )
            }
            if (m.hasComments) {
                // Кнопка комментариев — продолжение сообщения: тот же цвет, соединённая группа (малые внутренние углы, крупные внешние).
                val commentsShape = if (mine) {
                    RoundedCornerShape(topStart = small, topEnd = small, bottomStart = big, bottomEnd = small)
                } else {
                    RoundedCornerShape(topStart = small, topEnd = small, bottomStart = small, bottomEnd = big)
                }
                Surface(
                    onClick = { onOpenComments(m.chatId, m.id) },
                    color = container,
                    contentColor = content,
                    shape = commentsShape,
                    modifier = Modifier.fillMaxWidth().longPressFirst(m.id, fireLongPress),
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.ChatBubble, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            if (m.commentCount > 0) {
                                "${m.commentCount} " + Localization.pluralForm(m.commentCount, tr("комментарий"), tr("комментария"), tr("комментариев"))
                            } else tr("Оставить комментарий"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp).weight(1f),
                        )
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = muted, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyQuote(
    author: String,
    text: String,
    emojis: List<CustomEmojiSpan> = emptyList(),
    viewModel: ChatViewModel,
    onClick: () -> Unit,
    tint: Color,
    textColor: Color,
    background: Color,
    isQuote: Boolean = false,
) {
    val cleanText = remember(text) { text.replace('\r', ' ').replace('\n', ' ') }
    val annotated = remember(cleanText, emojis) { annotatedWithCustomEmojis(cleanText, emojis) }
    val inline = rememberEmojiInlineContent(emojis, viewModel, 13.sp, viewModel.animateEmoji)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .combinedClickable(onClick = onClick)
            .drawBehind {
                val barW = 3.dp.toPx()
                val vPad = 5.dp.toPx()
                val h = (size.height - vPad * 2f).coerceAtLeast(barW)
                drawRoundRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(6.dp.toPx(), vPad),
                    size = androidx.compose.ui.geometry.Size(barW, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f),
                )
            }
            .padding(start = 15.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                author.ifEmpty { tr("Сообщение") },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isQuote) {
                Icon(
                    Icons.Filled.FormatQuote,
                    contentDescription = null,
                    tint = tint.copy(alpha = 0.8f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        BasicText(
            text = annotated,
            style = MaterialTheme.typography.bodySmall.copy(color = textColor.copy(alpha = 0.86f)),
            inlineContent = inline,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReactionsRow(
    m: MessageItem,
    viewModel: ChatViewModel,
    onReact: (String) -> Unit,
    contentColor: Color,
    chosenColor: Color,
) {
    val tier = rememberDeviceTier()
    var people by remember { mutableStateOf<List<String>?>(null) }
    androidx.compose.foundation.layout.FlowRow(
        Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        m.reactions.forEach { r ->
            r.recentSenderKeys.forEach(viewModel::ensureSender)
            val bg = if (r.chosen) chosenColor.copy(alpha = 0.22f) else contentColor.copy(alpha = 0.10f)
            Row(
                Modifier.animateContentSize(tween(180))
                    .clip(CircleShape).background(bg)
                    .combinedClickable(
                        onClick = { onReact(r.emoji) },
                        onLongClick = {
                            people = r.recentSenderKeys.mapNotNull { viewModel.senders.value[it]?.name }
                        },
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (r.customEmojiId == 0L) {
                    BasicText(r.emoji, style = MaterialTheme.typography.labelLarge)
                } else {
                    Box(Modifier.size(18.dp)) {
                        CustomEmojiView(
                            id = r.customEmojiId,
                            viewModel = viewModel,
                            animated = viewModel.animateEmoji && tier != DeviceTier.Low,
                            allowVideo = tier == DeviceTier.High,
                            fallbackSize = 14.sp,
                        )
                    }
                }
                r.recentSenderKeys.take(3).forEach { key ->
                    val sender = viewModel.senders.value[key]
                    if (sender != null) {
                        FileAvatar(
                            title = sender.name,
                            fileId = sender.avatarFileId,
                            fileState = viewModel.fileState,
                            size = 18.dp,
                            modifier = Modifier.padding(start = 1.dp),
                            enablePressScale = false,
                        )
                    }
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    r.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (r.chosen) chosenColor else contentColor,
                    fontWeight = if (r.chosen) FontWeight.SemiBold else FontWeight.Normal,
                )
                if (r.paidStars > 0L) {
                    Text(
                        " · ⭐ ${formatStars(r.paidStars)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (r.chosen) chosenColor else contentColor.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
    people?.let { names ->
        AlertDialog(
            onDismissRequest = { people = null },
            title = { Text(tr("Кто поставил реакцию")) },
            text = {
                Text(
                    names.ifEmpty { listOf(tr("Список отправителей недоступен")) }.joinToString("\n"),
                )
            },
            confirmButton = { TextButton(onClick = { people = null }) { Text(tr("Закрыть")) } },
        )
    }
}

private fun formatViews(count: Int): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000f).replace(".0M", "M")
    count >= 1_000 -> "%.1fK".format(count / 1_000f).replace(".0K", "K")
    else -> count.toString()
}

@Composable
private fun DateChip(date: Int) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)) {
            Text(
                dayLabel(date),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ServiceMessage(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ───────────────────────── Inline-боты ─────────────────────────

/** Карусель результатов inline-бота над композером. */
@Composable
private fun InlineResultsBar(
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
private fun InlineResultCard(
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
private fun InlineKindIcon(kind: InlineResultKind) {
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
private fun InlineMoreCard(loading: Boolean, onClick: () -> Unit) {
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
private fun trailingHashtagPrefix(draft: String): String? {
    val i = draft.lastIndexOf('#')
    if (i < 0) return null
    if (i > 0 && !draft[i - 1].isWhitespace()) return null
    val prefix = draft.substring(i + 1)
    return prefix.takeIf { p -> p.length <= 64 && p.all { it.isLetterOrDigit() || it == '_' } }
}

@Composable
private fun Composer(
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
    voiceSeconds: Int = 0,
    voiceSlideProgress: Float = 1f,
    voiceCancelToProgress: Float = 0f,
    voiceTrash: Boolean = false,
    onVoiceCancelClick: () -> Unit = {},
    onVoicePress: () -> Unit = {},
    onVoiceDrag: (Float, Float) -> Unit = { _, _ -> },
    onVoiceRelease: () -> Unit = {},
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
    onSendOptions: () -> Unit = {},
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val hasText = draft.text.isNotBlank()
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Surface(
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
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

            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                if (voiceRecording) {
                    Box(
                        Modifier.weight(1f).height(ComposerHeight),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TelegramRecordingPanel(
                            seconds = voiceSeconds,
                            slideProgress = voiceSlideProgress,
                            cancelToProgress = voiceCancelToProgress,
                            dotTrash = voiceTrash,
                            onCancelClick = onVoiceCancelClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                } else {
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
                    keyboardActions = if (enterToSend) KeyboardActions(onSend = { if (hasText) onSend() }) else KeyboardActions.Default,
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
                }

                // Отправить / голосовое / кружок. Переключение голосовое ↔ кружок — как у тайлов быстрых настроек:
                // круг превращается в скруглённый квадрат (пружина), цвет перетекает, иконка гаснет и появляется заново.
                val kind = when {
                    voiceRecording -> ComposerButtonKind.Voice // во время записи кнопка ничего не активирует: завершает Pill
                    hasText && mode is ComposerMode.Edit -> ComposerButtonKind.Confirm
                    hasText -> ComposerButtonKind.Send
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
                                    // pressV/pressR сами дают тактильный отклик при успешном старте записи.
                                    if (isRound) pressR() else pressV()
                                    continue
                                }
                                val active = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (active == null || !active.pressed) break
                                if (!recording && System.currentTimeMillis() - pressStart >= 280) {
                                    recording = true
                                    if (isRound) pressR() else pressV()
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
                            } else {
                                // Как в оригинальном Telegram: короткий тап переключает микрофон ↔ камеру.
                                modeChangeR(!isRound)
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
                                    if (hasText) onSend() else onRoundModeChange(!roundMode)
                                }
                            }
                        },
                        modifier = Modifier
                            .size(ComposerHeight)
                            // Кнопка остаётся в composition во время записи, чтобы не оборвать pointerInput
                            // жеста удержания; визуально её заменяет круг в оверлее.
                            .graphicsLayer {
                                rotationZ = spin.value
                                alpha = if (voiceRecording) 0f else 1f
                            }
                            .then(holdGesture)
                            .then(sendOptionsGesture),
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
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinBar(channel: Boolean, joining: Boolean, onJoin: () -> Unit) {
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

@Composable
private fun ReadOnlyBar() {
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

private fun sameDay(a: Int, b: Int): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a * 1000L }
    val cb = Calendar.getInstance().apply { timeInMillis = b * 1000L }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

private fun timeOf(date: Int, showSeconds: Boolean = false): String =
    SimpleDateFormat(if (showSeconds) "HH:mm:ss" else "HH:mm", Locale.getDefault()).format(Date(date * 1000L))

/**
 * Время и статус поверх медиа: фото, видео, GIF и стикеры больше не лежат на плашке,
 * поэтому подпись «висит» на самом содержимом и остаётся читаемой на любом фоне.
 */
@Composable
private fun MediaMetaBadge(
    time: String,
    mine: Boolean,
    read: Boolean,
    sending: Boolean,
    failed: Boolean,
    canRetry: Boolean,
    error: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(time, style = MaterialTheme.typography.labelSmall, color = Color.White)
        if (mine) {
            Spacer(Modifier.size(4.dp))
            when {
                sending -> Icon(
                    Icons.Filled.Schedule,
                    contentDescription = tr("Отправляется"),
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(12.dp),
                )
                failed -> Box(
                    Modifier
                        .size(20.dp)
                        .then(if (canRetry) Modifier.clickable(onClick = onRetry) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.ErrorOutline,
                        contentDescription = error ?: tr("Не отправлено. Нажмите, чтобы повторить"),
                        tint = Color(0xFFFFB4AB),
                        modifier = Modifier.size(13.dp),
                    )
                }
                else -> Icon(
                    if (read) Icons.Filled.DoneAll else Icons.Filled.Done,
                    contentDescription = null,
                    tint = if (read) Color(0xFF9BD1FF) else Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private fun dayLabel(date: Int): String {
    val now = Calendar.getInstance()
    val d = Calendar.getInstance().apply { timeInMillis = date * 1000L }
    val sameYear = now.get(Calendar.YEAR) == d.get(Calendar.YEAR)
    val diff = now.get(Calendar.DAY_OF_YEAR) - d.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && diff == 0 -> tr("Сегодня")
        sameYear && diff == 1 -> tr("Вчера")
        else -> SimpleDateFormat(if (sameYear) "d MMMM" else "d MMMM yyyy", Locale.getDefault()).format(d.time)
    }
}

/** Копирует выбранный через SAF файл в кэш приложения: TDLib принимает только обычные пути. */
private suspend fun copyToCache(context: android.content.Context, uri: Uri): File? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                ?: "file_${System.currentTimeMillis()}"
            val dir = File(context.cacheDir, "outgoing").apply { mkdirs() }
            val out = File(dir, "${System.currentTimeMillis()}_$name")
            context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } }
            out.takeIf { it.exists() && it.length() > 0 }
        }.getOrNull()
    }

/** Shape из [Morph] (полигоны нормализованы в единичный квадрат): контур на [progress] масштабируется под размер. */
private class MorphShape(private val morph: Morph, private val progress: Float) : androidx.compose.ui.graphics.Shape {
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

private fun wrapSelectionWithMarker(value: TextFieldValue, marker: String): TextFieldValue {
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

private fun quoteSelectionLines(value: TextFieldValue): TextFieldValue {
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

private fun stripSelectionFormatting(value: TextFieldValue): TextFieldValue {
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
@Composable
private fun PinnedMessagesSheet(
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
private fun ForwardTargetSheet(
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

private val SenderLightPalette = listOf(
    Color(0xFFC93D38),
    Color(0xFFCC6819),
    Color(0xFF7D48C8),
    Color(0xFF2D9624),
    Color(0xFF1F8CA5),
    Color(0xFF2875C6),
    Color(0xFFB73B77),
)

private val SenderDarkPalette = listOf(
    Color(0xFFFF7A73),
    Color(0xFFFFA959),
    Color(0xFFB596FF),
    Color(0xFF6FE066),
    Color(0xFF5AD5EA),
    Color(0xFF71B7FF),
    Color(0xFFFF79B9),
)

@Composable
private fun senderColorFor(key: Long, fallback: Color): Color {
    if (key == 0L) return fallback
    val idx = ((key xor (key ushr 32)).toInt() and 0x7FFFFFFF) % SenderLightPalette.size
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) SenderDarkPalette[idx] else SenderLightPalette[idx]
}
