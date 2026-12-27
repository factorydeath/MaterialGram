package app.materialgram.feature.chatlist.ui

import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import app.materialgram.core.ui.rememberReduceMotion
import app.materialgram.core.settings.SwipeAction
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.component.Avatar
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.core.ui.chatplate.ChatPlateImage
import app.materialgram.core.ui.chatplate.ChatPlateStore
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.glass.LocalPlates
import app.materialgram.core.ui.glass.plateColor
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.badge.ui.MaterialGramBadge
import app.materialgram.feature.chat.data.ChatItem
import app.materialgram.feature.chatlist.data.SupportBannerStore
import app.materialgram.feature.chat.ui.CustomEmojiView
import app.materialgram.feature.chat.ui.annotatedWithCustomEmojis
import app.materialgram.feature.chat.ui.rememberEmojiInlineContent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Чат поддержки форка: та же ссылка, что в «О проекте». */
private const val SUPPORT_CHAT_URL = "https://t.me/materialgramfork"

/**
 * Список чатов одной вкладки: «Все» ([folderId] = null) или выбранной папки.
 * Каждая страница горизонтального пейджера в MainScreen — отдельный экземпляр этого списка.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListScreen(
    viewModel: ChatListViewModel,
    query: String,
    contentPadding: PaddingValues,
    onOpenChat: (Long) -> Unit,
    lines: Int = 2,
    listAvatarSize: Int = 56,
    selectedChatId: Long? = null,
    folderId: Int? = null,
    swipeAction: SwipeAction = SwipeAction.Off,
    onSwipeAction: (SwipeAction) -> Unit = {},
    onOpenArchive: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val allChats by viewModel.chats.collectAsState()
    val archivedChats by viewModel.archivedChats.collectAsState()
    val hiddenIds by app.materialgram.feature.extras.HiddenChatsStore.get(context).ids.collectAsState()
    val all = remember(allChats, hiddenIds) { if (hiddenIds.isEmpty()) allChats else allChats.filter { it.id !in hiddenIds } }
    val folders by viewModel.folders.collectAsState()
    val selection by viewModel.selected.collectAsState()
    val error by viewModel.error.collectAsState()

    // Папка могла исчезнуть, пока страница ещё на экране: тогда показываем общий список.
    val key = folderId?.takeIf { id -> folders.any { it.id == id } }
    val chats = remember(all, key, query) {
        val q = query.trim()
        all.asSequence()
            .filter { c -> if (key == null) c.order != 0L && c.archiveOrder == 0L else (c.folderOrders[key] ?: 0L) != 0L }
            .filter { c -> q.isEmpty() || c.title.contains(q, ignoreCase = true) }
            .sortedByDescending { c -> if (key == null) c.order else c.folderOrders[key] ?: 0L }
            .toList()
    }

    LaunchedEffect(error) { error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } }

    val listState = rememberLazyListState()
    val motion = MaterialTheme.motionScheme
    val lowTier = rememberDeviceTier() == DeviceTier.Low
    val reduceMotion = rememberReduceMotion()
    val fancy = !lowTier && !reduceMotion
    val plates = LocalPlates.current
    val plateStamps by ChatPlateStore.get(context).stamps.collectAsState()
    // Подгружаем следующую порцию, когда дошли почти до конца списка (или он короткий и всё влезло).
    val nearEnd by remember(listState, chats.size) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= chats.size - 8
        }
    }
    LaunchedEffect(nearEnd, chats.size, key) { if (nearEnd) viewModel.loadMore(key) }
    val firstVisible by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisible, chats.size) {
        if (chats.isNotEmpty()) {
            val start = (firstVisible - 2).coerceAtLeast(0)
            val end = (firstVisible + 16).coerceAtMost(chats.size)
            if (start < end) viewModel.preloadWindow(chats.subList(start, end))
        }
    }

    val showArchiveRow = key == null && query.isBlank() && archivedChats.isNotEmpty() && onOpenArchive != null
    val supportStore = remember(context) { SupportBannerStore.get(context) }
    val supportDismissed by supportStore.dismissed.collectAsState()
    val openLink = LocalOpenLink.current
    val showSupportBanner = key == null && query.isBlank() && !supportDismissed
    Box(Modifier.fillMaxSize()) {
        if (chats.isEmpty() && !showArchiveRow) {
            EmptyChats(Modifier.align(Alignment.Center).padding(contentPadding))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showSupportBanner) {
                item(key = "support-banner", contentType = "support-banner") {
                    SupportBanner(
                        onOpen = { openLink(SUPPORT_CHAT_URL) },
                        onDismiss = { supportStore.dismiss() },
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            item(key = "plugin-header", contentType = "plugin-header") {
                app.materialgram.plugin.PluginSlot(
                    app.materialgram.plugin.PluginUi.CHAT_LIST_HEADER,
                    Modifier.padding(bottom = 6.dp),
                )
            }
            if (key == null && query.isBlank() && archivedChats.isNotEmpty() && onOpenArchive != null) {
                item(key = "archive-entry", contentType = "archive-entry") {
                    ArchiveEntryRow(
                        archived = archivedChats,
                        onClick = onOpenArchive,
                    )
                }
            }
            itemsIndexed(
                chats,
                key = { _, c -> c.id },
                contentType = { _, _ -> "chat" },
            ) { index, chat ->
                val haptics = app.materialgram.core.ui.rememberHaptics()
                val selected = chat.id in selection
                val highlighted = selected || chat.id == selectedChatId
                val pinned = (key ?: 0) in chat.pinnedLists
                // Закреплённые чаты выделены контейнером secondaryContainer (с учётом прозрачности подложек), а не только иконкой.
                val container = when {
                    highlighted -> MaterialTheme.colorScheme.primaryContainer
                    pinned -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 1f - plates.of(PlateArea.Chats))
                    else -> plateColor(PlateArea.Chats)
                }
                // Пока чат зажат, выбран или открыт в правой панели (планшет), углы строки плавно скругляются до максимума.
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val round by animateFloatAsState(
                    targetValue = if (pressed || highlighted) 1f else 0f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "rowRound",
                )
                // Зажать чат и быстро смахнуть влево — действие из настроек (после долгого нажатия строка «выбрана»).
                var dragX by remember { mutableFloatStateOf(0f) }
                val shownX by animateFloatAsState(dragX, if (dragX == 0f) spring() else snap(), label = "rowSwipe")
                val armed by rememberUpdatedState(selected && swipeAction != SwipeAction.Off)
                val swipeNow by rememberUpdatedState(swipeAction)
                val swipeHandler by rememberUpdatedState(onSwipeAction)
                // Появление строки при прокрутке: снизу вверх (или сверху вниз при прокрутке назад) + fade + лёгкий scale.
                val appear = remember { Animatable(if (fancy && listState.isScrollInProgress) 0f else 1f) }
                val appearDir = remember { if (listState.lastScrolledForward) 1f else -1f }
                LaunchedEffect(Unit) {
                    if (appear.value < 1f) appear.animateTo(1f, motion.defaultEffectsSpec())
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            // Появление строки и свайп живут в одном слое: меньше offscreen-слоёв на каждый видимый чат.
                            val t = appear.value
                            if (t < 1f) {
                                alpha = t
                                translationY = (1f - t) * 28.dp.toPx() * appearDir
                                val sc = 0.94f + 0.06f * t
                                scaleX = sc
                                scaleY = sc
                            }
                            translationX = shownX
                        }
                        .swipeAfterLongPress(
                            armed = { armed },
                            onDrag = { dragX = it },
                            onSwipe = {
                                haptics(app.materialgram.core.ui.Haptics.Kind.Heavy)
                                swipeHandler(swipeNow)
                            },
                        )
                        .then(
                            if (lowTier) Modifier else Modifier.animateItem(
                                fadeInSpec = motion.defaultEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.fastEffectsSpec(),
                            ),
                        ),
                    shape = roundedRowShape(index, chats.size, round),
                    color = container,
                ) {
                    val plateStamp = plateStamps[chat.id]
                    Box {
                        if (plateStamp != null) {
                            ChatPlateImage(chat.id, plateStamp, Modifier.matchParentSize())
                            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)))
                        }
                        ChatRow(
                            chat = chat,
                            viewModel = viewModel,
                            withImage = plateStamp != null,
                            lines = lines,
                            avatarSize = listAvatarSize.dp,
                            selected = selected,
                            highlighted = highlighted,
                            pinned = pinned,
                            // У скруглённой строки края — полукруги, поэтому аватар и дату отодвигаем от края.
                            horizontalPadding = lerp(16.dp, 26.dp, round),
                            modifier = Modifier.combinedClickable(
                                interactionSource = interaction,
                                onClick = {
                                    if (selection.isNotEmpty()) viewModel.toggleSelected(chat.id) else onOpenChat(chat.id)
                                },
                                onLongClick = {
                                    haptics(app.materialgram.core.ui.Haptics.Kind.Click)
                                    viewModel.toggleSelected(chat.id)
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Жест «зажал и смахнул влево»: работает, только пока строка «выбрана» долгим нажатием ([armed]),
 * поэтому обычная прокрутка и листание вкладок не затрагиваются. События после долгого нажатия
 * поглощаются, чтобы пейджер не листал вкладки.
 */
private fun Modifier.swipeAfterLongPress(
    armed: () -> Boolean,
    onDrag: (Float) -> Unit,
    onSwipe: () -> Unit,
): Modifier = pointerInput(Unit) {
    val threshold = 72.dp.toPx()
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var dx = 0f
        var dy = 0f
        var active = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (armed()) {
                val delta = change.positionChange()
                if (!active) {
                    dx += delta.x
                    dy += delta.y
                    if (kotlin.math.abs(dy) > slop && kotlin.math.abs(dy) > kotlin.math.abs(dx)) {
                        break
                    }
                    if (kotlin.math.abs(dx) > slop && dx < 0f) {
                        active = true
                        dx = dx.coerceAtMost(0f)
                        change.consume()
                        onDrag(dx)
                    }
                } else if (delta.x != 0f) {
                    dx = (dx + delta.x).coerceAtMost(0f)
                    change.consume()
                    onDrag(dx)
                }
            }
        }
        onDrag(0f)
        if (active && armed() && dx <= -threshold) onSwipe()
    }
}

private val RowOuterCorner = 20.dp
private val RowInnerCorner = 6.dp
private val RowMaxCorner = 100.dp

@Composable
private fun ArchiveEntryRow(archived: List<ChatItem>, onClick: () -> Unit) {
    val unread = remember(archived) { archived.count { it.unreadCount > 0 } }
    val preview = remember(archived) { archived.take(4).joinToString(", ") { it.title } }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = plateColor(PlateArea.Chats),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Archive,
                    contentDescription = tr("Архив"),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("Архив"), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    preview.ifEmpty { tr("Архивные чаты: {0}", archived.size) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unread > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.outline,
                    contentColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(start = 8.dp).defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                ) {
                    Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        Text(unread.toString(), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/** Форма сегмента списка; [round] от 0 до 1 доводит углы до максимального скругления. */
private fun roundedRowShape(index: Int, count: Int, round: Float): RoundedCornerShape {
    val t = round.coerceIn(0f, 1f)
    val top = lerp(if (index == 0) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    val bottom = lerp(if (index == count - 1) RowOuterCorner else RowInnerCorner, RowMaxCorner, t)
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** Одноразовая плашка поддержки в самом верху списка чатов. */
@Composable
private fun SupportBanner(
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer)))
            .border(1.dp, scheme.primary.copy(alpha = 0.12f), shape)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = scheme.primary,
                contentColor = scheme.onPrimary,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Возникли вопросы?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Обратитесь в чат поддержки — поможем с настройкой и ответим на вопросы.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Открыть чат поддержки →",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("Скрыть уведомление"),
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Пустое состояние: «цветочная» форма Expressive с иконкой, крупный заголовок и пояснение. */
@Composable
private fun EmptyChats(modifier: Modifier = Modifier) {
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(112.dp).clip(shape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.ChatBubbleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("Чатов нет", style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ChatRow(
    chat: ChatItem,
    viewModel: ChatListViewModel,
    lines: Int,
    avatarSize: Dp = 56.dp,
    selected: Boolean,
    highlighted: Boolean,
    pinned: Boolean,
    horizontalPadding: Dp,
    modifier: Modifier,
    withImage: Boolean = false,
) {
    // На подсвеченной строке (primaryContainer) вторичный текст берём из onPrimaryContainer, чтобы контраст не терялся.
    val secondary = if (withImage) Color.White.copy(alpha = 0.8f)
    else if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    // У каждого чата своя случайная форма аватарки; выбранный чат становится скруглённым квадратом с галочкой.
    val avatarShape = if (selected) RoundedCornerShape(14.dp) else CircleShape
    // Черновик основного чата показываем вместо последнего сообщения, как в Telegram.
    val draft = chat.draftText
    Row(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(title = chat.title, path = chat.avatarPath, size = avatarSize, shape = avatarShape)
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomEnd).size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, contentDescription = tr("Выбрано"), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Название с иконкой «без звука» занимает всё свободное место, поэтому дата всегда прижата к правому краю.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        chat.title,
                        color = if (withImage) Color.White else Color.Unspecified,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    MaterialGramBadge(chat.id, Modifier.padding(start = 4.dp), size = 14.dp)
                    if (chat.emojiStatusId != 0L) {
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.size(16.dp)) {
                            CustomEmojiView(
                                id = chat.emojiStatusId,
                                customEmoji = viewModel::customEmoji,
                                fileState = viewModel::fileState,
                                download = viewModel::download,
                                animated = rememberDeviceTier() != DeviceTier.Low,
                                allowVideo = false,
                                fallbackSize = 13.sp,
                            )
                        }
                    }
                    if (chat.muted) {
                        Icon(
                            Icons.Filled.NotificationsOff,
                            contentDescription = tr("Без звука"),
                            tint = secondary,
                            modifier = Modifier.padding(start = 4.dp).size(14.dp),
                        )
                    }
                }
                if (chat.lastOutgoing) {
                    Icon(
                        if (chat.lastRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 6.dp).size(16.dp),
                    )
                }
                val time = remember(chat.lastMessageDate) { formatChatTime(chat.lastMessageDate) }
                if (time.isNotEmpty()) {
                    // Дата в такой же «пилюле», как бейдж непрочитанных: тот же минимум высоты и скругление.
                    Surface(
                        shape = CircleShape,
                        // На фото-подложке — тёмная полупрозрачная «пилюля», иначе чуть заметнее подложки строки.
                        color = when {
                            withImage -> Color.Black.copy(alpha = 0.42f)
                            MaterialTheme.colorScheme.background.luminance() < 0.5f -> Color.White.copy(alpha = 0.09f)
                            else -> Color.White.copy(alpha = 0.65f)
                        },
                        contentColor = secondary,
                        modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                    ) {
                        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                time,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                val singleLineClean = if (lines < 3) chat.lastMessage.replace('\n', ' ') else chat.lastMessage
                val singleDraftClean = if (lines < 3) draft.replace('\n', ' ') else draft
                val previewText = if (draft.isNotEmpty()) buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.error)) { append(tr("Черновик: ")) }
                    append(app.materialgram.core.i18n.safeForDisplay(singleDraftClean))
                } else remember(singleLineClean, chat.lastMessageEmojis) {
                    annotatedWithCustomEmojis(singleLineClean, chat.lastMessageEmojis)
                }
                if (draft.isEmpty() && chat.lastMessageEmojis.isNotEmpty()) {
                    val inlineContent = rememberEmojiInlineContent(
                        emojis = chat.lastMessageEmojis,
                        customEmoji = viewModel::customEmoji,
                        fileState = viewModel::fileState,
                        download = viewModel::download,
                        size = 15.sp,
                        animated = rememberDeviceTier() != DeviceTier.Low,
                    )
                    BasicText(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium.copy(color = secondary),
                        inlineContent = inlineContent,
                        maxLines = if (lines >= 3) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Text(
                        previewText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondary,
                        maxLines = if (lines >= 3) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (chat.unreadMentionCount > 0 || chat.unreadReactionCount > 0 ||
                    chat.unreadPollVoteCount > 0 || chat.unreadCount > 0 || pinned
                ) {
                    Row(
                        Modifier.padding(start = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (chat.unreadMentionCount > 0) {
                            UnreadCounterBadge(
                                icon = Icons.Filled.AlternateEmail,
                                count = chat.unreadMentionCount,
                                container = MaterialTheme.colorScheme.primary,
                                content = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        if (chat.unreadReactionCount > 0) {
                            UnreadCounterBadge(
                                icon = Icons.Filled.Favorite,
                                count = chat.unreadReactionCount,
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        if (chat.unreadPollVoteCount > 0) {
                            UnreadCounterBadge(
                                icon = Icons.Filled.Poll,
                                count = chat.unreadPollVoteCount,
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                content = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (chat.unreadCount > 0) {
                            // Бейдж непрочитанного: pill-контейнер минимум 22 dp (одна цифра — круг), у заглушенных нейтральный.
                            Surface(
                                shape = CircleShape,
                                color = if (chat.muted) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary,
                                contentColor = if (chat.muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
                            ) {
                                Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        if (chat.unreadCount > 999) "999+" else chat.unreadCount.toString(),
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                    )
                                }
                            }
                        } else if (pinned) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = tr("Закреплён"),
                                tint = secondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnreadCounterBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    container: Color,
    content: Color,
) {
    Surface(
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 22.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(
                if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun formatChatTime(date: Int): String {
    if (date == 0) return ""
    val ms = date * 1000L
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val pattern = when {
        sameDay -> "HH:mm"
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) -> "dd.MM"
        else -> "dd.MM.yy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}