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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MessageRow(
    entry: ChatEntry,
    isGroup: Boolean,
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
        } else if (!mine && isGroup) {
            Spacer(Modifier.size((chatAvatarSize + 8).dp))
        }

        val containerWidthDp = if (paneWidthDp > 0f) paneWidthDp else androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat()
        val groupReserve = if (!mine && isGroup) chatAvatarSize + 14 else 0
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
                                    ReactionsRow(m, viewModel, senders, onReact, contentColor = content, chosenColor = scheme.primary)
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
internal fun ReplyQuote(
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
internal fun ReactionsRow(
    m: MessageItem,
    viewModel: ChatViewModel,
    senders: Map<Long, app.materialgram.feature.chat.data.SenderInfo>,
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
                            people = r.recentSenderKeys.mapNotNull { senders[it]?.name }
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
                    val sender = senders[key]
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

internal fun formatViews(count: Int): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000f).replace(".0M", "M")
    count >= 1_000 -> "%.1fK".format(count / 1_000f).replace(".0K", "K")
    else -> count.toString()
}

@Composable
internal fun DateChip(date: Int) {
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
internal fun ServiceMessage(text: String) {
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
internal fun sameDay(a: Int, b: Int): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a * 1000L }
    val cb = Calendar.getInstance().apply { timeInMillis = b * 1000L }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

internal fun timeOf(date: Int, showSeconds: Boolean = false): String =
    SimpleDateFormat(if (showSeconds) "HH:mm:ss" else "HH:mm", Locale.getDefault()).format(Date(date * 1000L))

/**
 * Время и статус поверх медиа: фото, видео, GIF и стикеры больше не лежат на плашке,
 * поэтому подпись «висит» на самом содержимом и остаётся читаемой на любом фоне.
 */
@Composable
internal fun MediaMetaBadge(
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

internal fun dayLabel(date: Int): String {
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
internal suspend fun copyToCache(context: android.content.Context, uri: Uri): File? =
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
internal val SenderLightPalette = listOf(
    Color(0xFFC93D38),
    Color(0xFFCC6819),
    Color(0xFF7D48C8),
    Color(0xFF2D9624),
    Color(0xFF1F8CA5),
    Color(0xFF2875C6),
    Color(0xFFB73B77),
)

internal val SenderDarkPalette = listOf(
    Color(0xFFFF7A73),
    Color(0xFFFFA959),
    Color(0xFFB596FF),
    Color(0xFF6FE066),
    Color(0xFF5AD5EA),
    Color(0xFF71B7FF),
    Color(0xFFFF79B9),
)

@Composable
internal fun senderColorFor(key: Long, fallback: Color): Color {
    if (key == 0L) return fallback
    val idx = ((key xor (key ushr 32)).toInt() and 0x7FFFFFFF) % SenderLightPalette.size
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) SenderDarkPalette[idx] else SenderLightPalette[idx]
}

