@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.ExpressiveCheckbox
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import app.materialgram.core.ui.component.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import app.materialgram.feature.chat.location.LocationDialog
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.di.AppContainer
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.Haptics
import app.materialgram.core.ui.component.ChatWallpaper
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.feature.chat.data.AvailableReactionsInfo
import app.materialgram.feature.chat.data.ChatDraft
import app.materialgram.feature.chat.data.DraftEmoji
import app.materialgram.feature.chat.data.ReplyKeyKind
import app.materialgram.feature.chat.data.ReplyRef
import app.materialgram.core.ui.glass.LocalGlass
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.glassTopBar
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.core.ui.rememberHaptics
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.width
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MediaKind
import app.materialgram.feature.chat.data.MessageItem
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
/** Типы медиа, у которых можно править подпись (editMessageCaption). */
private val CaptionEditableKinds = setOf(
    app.materialgram.feature.chat.data.MediaKind.PHOTO,
    app.materialgram.feature.chat.data.MediaKind.VIDEO,
    app.materialgram.feature.chat.data.MediaKind.ANIMATION,
    app.materialgram.feature.chat.data.MediaKind.DOCUMENT,
    app.materialgram.feature.chat.data.MediaKind.VOICE,
    app.materialgram.feature.chat.data.MediaKind.AUDIO,
)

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
    val giveawayInfo by viewModel.giveawayInfo.collectAsState()
    val reactionPeople by viewModel.reactionPeople.collectAsState()
    val messageStats by viewModel.messageStats.collectAsState()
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
    var paidReactionFor by remember { mutableStateOf<MessageItem?>(null) }
    var forwardForIds by remember { mutableStateOf<List<Long>?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pinnedSheetOpen by remember { mutableStateOf(false) }
    var confirmDeleteBatch by remember { mutableStateOf<List<MessageItem>?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var calendarOpen by remember { mutableStateOf(false) }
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
    var effectId by remember { mutableStateOf(0L) }
    var effectEmoji by remember { mutableStateOf<String?>(null) }
    var effectsOpen by remember { mutableStateOf(false) }
    val availableEffects by viewModel.availableEffects.collectAsState()

    /**
     * Очищает композер только после подтверждённой отправки и только если пользователь
     * не успел изменить текст, пока запрос летел. Иначе введённое остаётся.
     */
    fun finishSend(ok: Boolean, sent: String) {
        if (!ok || draftValue.text != sent) return
        setDraftText("")
        pendingEmojis = emptyList()
        botCommandsOpen = false
        mode = ComposerMode.Idle
        restoredReplyId = null
        restoredEditId = null
        restoredReplyQuote = null
        effectId = 0L
        effectEmoji = null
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
    LaunchedEffect(viewModel) { viewModel.ensureLiveLocation() }
    var overflowOpen by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Pair<List<MediaItem>, Int>?>(null) }
    // Видео из смешанного альбома: отдельный плеер, а не PhotoViewer.
    var videoViewer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingMedia by remember { mutableStateOf<PendingMedia?>(null) }
    var stickerSet by remember { mutableLongStateOf(0L) }

    // ── Запись голосовых и кружков в духе Telegram: тап переключает режим, удержание пишет,
    // свайп вверх закрепляет, влево отменяет, отпускание отправляет. ──
    val voiceRecorder = remember { VoiceRecorder(context) }
    val roundRecorder = remember { RoundVideoRecorder(context) }
    DisposableEffect(voiceRecorder, roundRecorder) {
        onDispose {
            voiceRecorder.cancel()
            roundRecorder.release()
        }
    }
    var recordingKind by remember { mutableStateOf<RecordKind?>(null) }
    var recordLocked by remember { mutableStateOf(false) }
    var recordCancelled by remember { mutableStateOf(false) }
    var recordPaused by remember { mutableStateOf(false) }
    var recordSlideProgress by remember { mutableFloatStateOf(1f) }
    var recordLockProgress by remember { mutableFloatStateOf(0f) }
    var recordElapsedMs by remember { mutableLongStateOf(0L) }
    var recordAmplitude by remember { mutableFloatStateOf(0f) }
    var recordStartedAt by remember { mutableLongStateOf(0L) }
    var recordFinishing by remember { mutableStateOf(false) }
    var roundMode by rememberSaveable { mutableStateOf(false) }
    var pendingRecord by remember { mutableStateOf<RecordKind?>(null) }
    var roundReplyToId by remember { mutableStateOf<Long?>(null) }
    var recordButtonCenter by remember { mutableStateOf(Offset.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val cameraPrefs by settings.camera.collectAsState()
    val recordDensity = LocalDensity.current.density
    val screenWidthPx = LocalConfiguration.current.screenWidthDp * recordDensity

    val recordingUi = recordingKind?.let { kind ->
        RecordingUi(
            kind = kind,
            locked = recordLocked,
            cancelled = recordCancelled,
            paused = recordPaused,
            slideProgress = recordSlideProgress,
            lockProgress = recordLockProgress,
        )
    }

    val finishRecording: (Boolean) -> Unit = { send ->
        val kind = recordingKind
        if (kind != null && !recordFinishing) {
            recordFinishing = true
            val shouldSend = send && !recordCancelled
            val replyToId = (mode as? ComposerMode.Reply)?.message?.id
            if (kind == RecordKind.Voice) {
                if (shouldSend) {
                    val result = voiceRecorder.stop()
                    if (result != null) {
                        scope.launch { viewModel.sendVoice(result.first, result.second, replyToId) }
                        haptics(Haptics.Kind.Confirm)
                        if (replyToId != null) {
                            mode = ComposerMode.Idle
                            restoredReplyId = null
                            restoredReplyQuote = null
                        }
                    } else {
                        Toast.makeText(context, tr("Слишком короткая запись"), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    voiceRecorder.cancel()
                }
            } else {
                roundReplyToId = if (shouldSend) replyToId else null
                roundRecorder.finish(shouldSend)
                if (shouldSend) haptics(Haptics.Kind.Confirm)
            }
            recordingKind = null
            recordLocked = false
            recordCancelled = false
            recordPaused = false
            recordSlideProgress = 1f
            recordLockProgress = 0f
            recordElapsedMs = 0L
            recordAmplitude = 0f
            recordFinishing = false
        }
    }

    var startRecordingRef: (RecordKind, Boolean) -> Boolean = { _, _ -> false }
    val voicePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val pending = pendingRecord
        pendingRecord = null
        if (pending == RecordKind.Voice) {
            if (granted) {
                startRecordingRef(RecordKind.Voice, true)
            } else {
                Toast.makeText(context, tr("Нужен доступ к микрофону"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val roundPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val pending = pendingRecord
        pendingRecord = null
        if (pending == RecordKind.Round) {
            val cameraGranted = result[Manifest.permission.CAMERA] != false &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (cameraGranted) {
                startRecordingRef(RecordKind.Round, true)
            } else {
                Toast.makeText(context, tr("Нужны доступ к камере и микрофону"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startRecording(kind: RecordKind, locked: Boolean): Boolean {
        if (recordingKind != null || recordFinishing) return false
        if (kind == RecordKind.Voice) {
            val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!mic) {
                pendingRecord = RecordKind.Voice
                voicePermissions.launch(Manifest.permission.RECORD_AUDIO)
                return false
            }
            if (!voiceRecorder.start()) {
                Toast.makeText(context, tr("Не удалось начать запись"), Toast.LENGTH_SHORT).show()
                return false
            }
            focusManager.clearFocus()
            keyboard?.hide()
            pickerOpen = false
            attachOpen = false
            replyKbOpen = false
            botCommandsOpen = false
            roundMode = false
            recordStartedAt = SystemClock.elapsedRealtime()
            recordElapsedMs = 0L
            recordAmplitude = 0f
            recordSlideProgress = 1f
            recordLockProgress = 0f
            recordCancelled = false
            recordPaused = false
            recordLocked = locked
            recordFinishing = false
            recordingKind = RecordKind.Voice
            haptics(Haptics.Kind.Tick)
            return true
        }
        val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!cameraGranted) {
            pendingRecord = RecordKind.Round
            roundPermissions.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            return false
        }
        focusManager.clearFocus()
        keyboard?.hide()
        pickerOpen = false
        attachOpen = false
        replyKbOpen = false
        botCommandsOpen = false
        roundMode = true
        roundRecorder.prepare(
            prefs = cameraPrefs,
            muted = !micGranted,
            scope = scope,
            onCameraUsed = { front ->
                if (cameraPrefs.advanced && cameraPrefs.rememberLast) {
                    settings.updateCamera { it.copy(lastFront = front) }
                }
            },
            onError = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                if (recordingKind == RecordKind.Round) {
                    recordingKind = null
                    recordLocked = false
                    recordCancelled = false
                    recordPaused = false
                    recordSlideProgress = 1f
                    recordLockProgress = 0f
                    recordElapsedMs = 0L
                    recordAmplitude = 0f
                }
            },
            onTooShort = {
                Toast.makeText(context, tr("Слишком короткая запись"), Toast.LENGTH_SHORT).show()
            },
            onCameraNotReady = {
                Toast.makeText(context, tr("Камера ещё включалась: удерживайте кнопку чуть дольше"), Toast.LENGTH_SHORT).show()
            },
            onSend = { path, seconds, length ->
                val replyId = roundReplyToId
                roundReplyToId = null
                scope.launch { viewModel.sendVideoNote(path, seconds, length, replyId) }
                if (replyId != null) {
                    mode = ComposerMode.Idle
                    restoredReplyId = null
                    restoredReplyQuote = null
                }
            },
        )
        if (!micGranted) {
            Toast.makeText(context, tr("Микрофон недоступен — пишем без звука"), Toast.LENGTH_SHORT).show()
        }
        recordStartedAt = SystemClock.elapsedRealtime()
        recordElapsedMs = 0L
        recordAmplitude = 0f
        recordSlideProgress = 1f
        recordLockProgress = 0f
        recordCancelled = false
        recordPaused = false
        recordLocked = locked
        recordFinishing = false
        recordingKind = RecordKind.Round
        roundRecorder.start()
        haptics(Haptics.Kind.Tick)
        return true
    }
    startRecordingRef = { kind, locked -> startRecording(kind, locked) }

    val onRecordTap = {
        if (recordingKind == null) {
            roundMode = !roundMode
            haptics(Haptics.Kind.Tick)
        }
    }
    val onRecordHoldStart: () -> Boolean = {
        startRecording(if (roundMode) RecordKind.Round else RecordKind.Voice, locked = false)
    }
    val onRecordHoldDrag = { dx: Float, dy: Float ->
        val kind = recordingKind
        if (kind != null && !recordLocked) {
            val current = RecordingUi(
                kind = kind,
                locked = recordLocked,
                cancelled = recordCancelled,
                slideProgress = recordSlideProgress,
                lockProgress = recordLockProgress,
            )
            val result = updateRecordDrag(current, dx, dy, screenWidthPx, recordDensity)
            recordSlideProgress = result.slideProgress
            recordLockProgress = result.lockProgress
            if (result.cancelNow) {
                finishRecording(false)
            } else {
                if (result.cancelJustArmed) haptics(Haptics.Kind.Reject)
                if (result.cancelJustDisarmed) haptics(Haptics.Kind.Tick)
                recordCancelled = result.cancelled
                if (result.locked && !recordLocked) {
                    recordLocked = true
                    recordLockProgress = 1f
                    recordSlideProgress = 1f
                    recordCancelled = false
                    haptics(Haptics.Kind.Confirm)
                }
            }
        }
    }
    val onRecordHoldRelease = {
        if (recordingKind != null && !recordLocked) {
            if (recordCancelled) finishRecording(false) else finishRecording(true)
        }
    }
    val onRecordSend = { finishRecording(true) }
    val onRecordCancel = { finishRecording(false) }
    val onRecordTogglePause = {
        val kind = recordingKind
        if (kind != null && recordLocked && !recordCancelled && !recordFinishing) {
            if (recordPaused) {
                val resumed = when (kind) {
                    RecordKind.Voice -> voiceRecorder.resume()
                    RecordKind.Round -> roundRecorder.resume()
                }
                if (resumed) {
                    recordPaused = false
                    if (kind == RecordKind.Round) {
                        recordStartedAt = SystemClock.elapsedRealtime() - recordElapsedMs
                    }
                }
            } else {
                val activeMs = when (kind) {
                    RecordKind.Voice -> voiceRecorder.activeMs()
                    RecordKind.Round -> (SystemClock.elapsedRealtime() - recordStartedAt).coerceAtLeast(0L)
                }
                val paused = when (kind) {
                    RecordKind.Voice -> voiceRecorder.pause()
                    RecordKind.Round -> activeMs < RecordMaxMs && roundRecorder.pause()
                }
                if (paused) {
                    recordElapsedMs = activeMs.coerceAtMost(RecordMaxMs)
                    recordPaused = true
                    recordAmplitude = 0f
                }
            }
        }
    }

    LaunchedEffect(recordingKind) {
        val kind = recordingKind ?: return@LaunchedEffect
        while (true) {
            val elapsed = when (kind) {
                RecordKind.Voice -> voiceRecorder.activeMs()
                RecordKind.Round -> if (recordPaused) {
                    recordElapsedMs
                } else {
                    (SystemClock.elapsedRealtime() - recordStartedAt).coerceAtLeast(0L)
                }
            }
            recordElapsedMs = elapsed
            recordAmplitude = when {
                recordPaused -> 0f
                kind == RecordKind.Voice -> voiceRecorder.amplitude()
                else -> (0.35f + 0.25f * kotlin.math.abs(kotlin.math.sin(elapsed / 180f))).coerceIn(0f, 1f)
            }
            if (elapsed >= RecordMaxMs && !recordFinishing) {
                finishRecording(!recordCancelled)
                break
            }
            delay(50)
        }
    }

    val rootView = LocalView.current
    DisposableEffect(recordingKind != null) {
        val previous = rootView.keepScreenOn
        if (recordingKind != null) rootView.keepScreenOn = true
        onDispose { rootView.keepScreenOn = previous }
    }
    BackHandler(enabled = recordingKind != null) {
        finishRecording(false)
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

    var topBarPx by remember { mutableIntStateOf(0) }

    // Размытие чата, пока открыто меню сообщения (внутри приложения — не зависит от системного blur окон).
    val menuBlur by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (menuFor != null) 24.dp else 0.dp,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "menuBlur",
    )
    Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.positionInRoot() }) {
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

        // Полноэкранное превью кружка: под шапкой и нижней панелью, но поверх чата.
        if (recordingKind == RecordKind.Round) {
            RoundCameraLayer(
                recorder = roundRecorder,
                cameraPrefs = cameraPrefs,
                topInset = with(density) { topBarPx.toDp() },
                bottomInset = with(density) { bottomBarPx.toDp() },
                elapsedMs = { recordElapsedMs },
                modifier = Modifier.matchParentSize(),
            )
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
                    onCalendar = { calendarOpen = true },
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

                    Box(Modifier.fillMaxWidth()) {
                        Composer(
                            modifier = Modifier,
                            mode = mode,
                            draft = draftValue,
                            onDraft = { next ->
                                pendingEmojis = adjustEmojiSpans(pendingEmojis, draftValue.text, next.text)
                                draftValue = next
                                if (mode is ComposerMode.Idle) viewModel.onInlineQueryTextChanged(next.text)
                                if (next.text.isNotEmpty() && mode !is ComposerMode.Edit) viewModel.notifyTyping()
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
                            recording = recordingUi,
                            recordElapsedMs = { recordElapsedMs },
                            roundMode = roundMode,
                            onRecordTap = onRecordTap,
                            onRecordHoldStart = onRecordHoldStart,
                            onRecordHoldDrag = onRecordHoldDrag,
                            onRecordHoldRelease = onRecordHoldRelease,
                            onRecordSend = onRecordSend,
                            onRecordCancel = onRecordCancel,
                            onRecordButtonCenter = { recordButtonCenter = it },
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
                                if (text.isEmpty() && mode !is ComposerMode.Edit) return@Composer
                                viewModel.dismissInlineQuery()
                                val target = mode
                                val emojis = pendingEmojis
                                haptics(Haptics.Kind.Confirm)
                                // Композер очищается только по подтверждённому успеху: при ошибке
                                // текст, эмодзи и режим ответа/правки остаются.
                                scope.launch {
                                    val ok = when (target) {
                                        is ComposerMode.Edit -> viewModel.editAwait(
                                            target.message.id, raw, customEmojis = emojis, caption = target.message.media != null,
                                        )
                                        is ComposerMode.Reply -> viewModel.sendAwait(
                                            raw,
                                            replyToId = target.message.id,
                                            customEmojis = emojis,
                                            replyQuote = target.quote,
                                            effectId = effectId,
                                        )
                                        ComposerMode.Idle -> viewModel.sendAwait(raw, customEmojis = emojis, effectId = effectId)
                                    }
                                    finishSend(ok, raw)
                                }
                            },
                            onSendSilent = {
                                val raw = draftValue.text
                                val text = raw.trim()
                                if (text.isEmpty() && mode !is ComposerMode.Edit) return@Composer
                                viewModel.dismissInlineQuery()
                                val target = mode
                                val emojis = pendingEmojis
                                haptics(Haptics.Kind.Confirm)
                                scope.launch {
                                    val ok = when (target) {
                                        is ComposerMode.Edit -> viewModel.editAwait(
                                            target.message.id, raw, customEmojis = emojis, caption = target.message.media != null,
                                        )
                                        is ComposerMode.Reply -> viewModel.sendAwait(
                                            raw,
                                            replyToId = target.message.id,
                                            customEmojis = emojis,
                                            replyQuote = target.quote,
                                            silent = true,
                                            effectId = effectId,
                                        )
                                        ComposerMode.Idle -> viewModel.sendAwait(raw, customEmojis = emojis, silent = true, effectId = effectId)
                                    }
                                    finishSend(ok, raw)
                                }
                            },
                            canSchedule = !state.isSecret && mode !is ComposerMode.Edit,
                            onSendOptions = { if (!state.isSecret && mode !is ComposerMode.Edit) scheduleOpen = true },
                            canEffect = mode !is ComposerMode.Edit,
                            effectEmoji = if (mode is ComposerMode.Edit) null else effectEmoji,
                            onPickEffect = {
                                viewModel.loadMessageEffects()
                                effectsOpen = true
                            },
                            onClearEffect = {
                                effectId = 0L
                                effectEmoji = null
                            },
                        )
                    }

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
                                        startRecording(RecordKind.Voice, locked = true)
                                    },
                                    onRound = {
                                        attachOpen = false
                                        startRecording(RecordKind.Round, locked = true)
                                    },
                                )
                                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }
        }

        ScrollDownFab(
            visible = !atBottom,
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

        recordingUi?.let { ui ->
            RecordCircleOverlay(
                recording = ui,
                amplitude = { recordAmplitude },
                centerInRoot = recordButtonCenter,
                rootOrigin = rootOrigin,
                onSend = onRecordSend,
                onCancel = onRecordCancel,
                onTogglePause = onRecordTogglePause,
                modifier = Modifier.align(Alignment.TopStart),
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
                if (livePeriod > 0) viewModel.ensureLiveLocation()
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

    if (effectsOpen) {
        AppDialog(
            onDismissRequest = { effectsOpen = false },
            title = { Text("Эффект сообщения") },
            text = {
                if (availableEffects.isEmpty()) {
                    Text(
                        "Эффекты ещё загружаются или недоступны для этого аккаунта.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableEffects.chunked(5).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { effect ->
                                    Surface(
                                        onClick = {
                                            effectId = effect.id
                                            effectEmoji = effect.emoji
                                            effectsOpen = false
                                        },
                                        modifier = Modifier.weight(1f).aspectRatio(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (effectId == effect.id) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(effect.emoji, style = MaterialTheme.typography.headlineSmall)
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
                DialogActionButton(text = "Без эффекта", onClick = {
                    effectId = 0L
                    effectEmoji = null
                    effectsOpen = false
                })
            },
            dismissButton = { DialogActionButton(text = "Закрыть", onClick = { effectsOpen = false }, primary = false) },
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
        MessageMenu(
            message = m,
            isRead = (state.readAt[m.id] ?: 0) > 0,
            canEdit = m.isOutgoing && !m.isService && m.poll == null && m.location == null &&
                (m.media == null || (m.mediaAlbum.isEmpty() && !m.media.locked && m.media.kind in CaptionEditableKinds)),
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
            onStatistics = if (m.isChannelPost) ({ menuFor = null; viewModel.openMessageStatistics(m.id) }) else null,
            onGiveawayInfo = if (m.isGiveaway) ({ menuFor = null; viewModel.openGiveawayInfo(m.id) }) else null,
            onPaidReaction = if (!state.isSecret) ({ paidReactionFor = m; menuFor = null }) else null,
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

    paidReactionFor?.let { target ->
        PaidReactionDialog(
            onDismiss = { paidReactionFor = null },
            onSend = { stars, anonymous ->
                paidReactionFor = null
                viewModel.sendPaidReaction(target.id, stars, anonymous)
            },
        )
    }

    giveawayInfo?.let { info ->
        GiveawayInfoDialog(
            state = info,
            onDismiss = viewModel::dismissGiveawayInfo,
            onRetry = { viewModel.openGiveawayInfo(info.messageId) },
        )
    }

    messageStats?.let { stats ->
        MessageStatsDialog(
            state = stats,
            onDismiss = viewModel::dismissMessageStatistics,
            onRetry = { viewModel.openMessageStatistics(stats.messageId) },
        )
    }

    reactionPeople?.let { people ->
        ReactionPeopleDialog(
            state = people,
            fileState = viewModel::fileState,
            onLoadMore = viewModel::loadMoreReactionPeople,
            onRetry = viewModel::retryReactionPeople,
            onDismiss = viewModel::dismissReactionPeople,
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
        AppDialog(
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
                DialogActionButton(text = "Удалить", destructive = true, onClick = {
                    val ids = batch.map { it.id }
                    confirmDeleteBatch = null
                    selectedIds = emptySet()
                    viewModel.deleteBatch(ids, revoke = showRevokeChoice && revoke)
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmDeleteBatch = null }, primary = false) },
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
        AppDialog(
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
                DialogActionButton(text = "Удалить", destructive = true, onClick = {
                    confirmDeleteMsg = null
                    viewModel.delete(m.id, revoke = showRevokeChoice && revoke)
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmDeleteMsg = null }, primary = false) },
        )
    }

    if (calendarOpen) {
        ChatCalendarDialog(
            viewModel = viewModel,
            onDismiss = { calendarOpen = false },
            onJump = { viewModel.jumpTo(it) },
        )
    }

    if (confirmClearHistory) {
        var revoke by remember { mutableStateOf(false) }
        AppDialog(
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
                DialogActionButton(text = "Очистить", destructive = true, onClick = {
                    confirmClearHistory = false
                    viewModel.clearHistory(revoke = isDirect && state.canDeleteForAll && revoke)
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmClearHistory = false }, primary = false) },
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
        AppDialog(
            onDismissRequest = { confirmCallVideo = null },
            icon = { Icon(if (video) Icons.Filled.Videocam else Icons.Filled.Call, contentDescription = null) },
            title = { Text(if (video) "Начать видеозвонок?" else "Позвонить?") },
            text = { Text(tr("Вы собираетесь позвонить собеседнику «{0}».", state.title)) },
            confirmButton = {
                DialogActionButton(text = if (video) "Видеозвонок" else "Позвонить", onClick = {
                    confirmCallVideo = null
                    onCall(viewModel.chatId, video)
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmCallVideo = null }, primary = false) },
        )
    }

    quoteTarget?.let { targetMsg ->
        var quoteValue by remember(targetMsg.id) {
            mutableStateOf(TextFieldValue(targetMsg.text, TextRange(0, targetMsg.text.length)))
        }
        AppDialog(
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
                DialogActionButton(text = "Цитировать", onClick = {
                        val author = if (targetMsg.isOutgoing) tr("Вы") else targetMsg.senderKey?.let { senders[it]?.name } ?: state.title
                        mode = ComposerMode.Reply(targetMsg, chosen, author = author)
                        quoteTarget = null
                    }, enabled = chosen.isNotEmpty())
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { quoteTarget = null }, primary = false) },
        )
    }

    if (confirmSharePhone) {
        AppDialog(
            onDismissRequest = { confirmSharePhone = false },
            icon = { Icon(Icons.Filled.Call, contentDescription = null) },
            title = { Text("Отправить номер телефона?") },
            text = { Text(tr("Ваш номер телефона будет отправлен в чат «{0}».", state.title)) },
            confirmButton = {
                DialogActionButton(text = "Отправить", onClick = {
                    confirmSharePhone = false
                    viewModel.sendOwnContact()
                })
            },
            dismissButton = { DialogActionButton(text = "Отмена", onClick = { confirmSharePhone = false }, primary = false) },
        )
    }
}
