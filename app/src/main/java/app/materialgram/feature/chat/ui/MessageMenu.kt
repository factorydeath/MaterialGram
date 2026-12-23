@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.produceState
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import android.view.WindowManager
import android.view.ViewGroup
import android.os.Build
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.MessageItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Набор по умолчанию, пока не пришёл список реакций, доступных в чате. */
val DefaultReactions = listOf("❤️", "👍", "👎", "🔥", "🥰", "👏", "😁")
private val DateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val TimeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val TimeSecFmt = DateTimeFormatter.ofPattern("HH:mm:ss")

private val GroupOuter = 24.dp
private val GroupInner = 6.dp

private fun stamp(date: Int, showSeconds: Boolean = false): String {
    val at = Instant.ofEpochSecond(date.toLong()).atZone(ZoneId.systemDefault())
    val today = LocalDate.now(at.zone)
    val day = when (at.toLocalDate()) {
        today -> "сегодня"
        today.minusDays(1) -> "вчера"
        else -> at.format(DateFmt)
    }
    return "$day, ${at.format(if (showSeconds) TimeSecFmt else TimeFmt)}"
}

private class MenuAction(
    val icon: ImageVector,
    val label: String,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Меню сообщения по долгому тапу в стиле Material 3 Expressive: реакции в «таблетке» сверху,
 * действия — сгруппированный список (крупные внешние и малые внутренние скругления).
 */
@Composable
fun MessageMenu(
    message: MessageItem,
    isRead: Boolean,
    canEdit: Boolean,
    canSave: Boolean,
    canShadowBan: Boolean,
    canWatchTyping: Boolean,
    watchingTyping: Boolean,
    reactions: List<String>,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    /** Ответить с выделенной цитатой; null — пункта нет. */
    onReplyWithQuote: (() -> Unit)? = null,
    onSave: () -> Unit,
    /** Сохранить через системный проводник; null — пункта нет. */
    onExport: (() -> Unit)? = null,
    /** Сохранить сообщение в Избранное; null — пункта нет. */
    onSaveToSaved: (() -> Unit)? = null,
    onForward: () -> Unit,
    isPinned: Boolean = false,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShadowBan: () -> Unit,
    onToggleTypingWatch: () -> Unit,
    /** Копировать текст; null — пункта нет (у сообщения нет текста). */
    onCopy: (() -> Unit)? = null,
    /** Копировать ссылку на сообщение; null — пункта нет. */
    onCopyLink: (() -> Unit)? = null,
    /** Пожаловаться; null — пункта нет. */
    onReport: (() -> Unit)? = null,
    /** Личная заметка к сообщению (только на этом устройстве); null — пункта нет. */
    onNote: (() -> Unit)? = null,
    hasNote: Boolean = false,
    /** Перевести текст сообщения; null — пункта нет. */
    onTranslate: (() -> Unit)? = null,
    translated: Boolean = false,
    /** Повторить отправку неудавшегося сообщения; null — пункта нет. */
    onResend: (() -> Unit)? = null,
    /** Публичные репосты поста канала; null — пункта нет. */
    onPublicForwards: (() -> Unit)? = null,
    /** Выбрать сообщение (режим множественного выделения); null — пункта нет. */
    onSelect: (() -> Unit)? = null,
    /** Чат сообщения: передаётся пунктам плагинов в событии action. */
    chatId: Long = 0L,
    /** Показывать секунды во времени сообщения. */
    showTimeSeconds: Boolean = false,
    /** Снимок и позиция сообщения: если задан, сообщение остаётся чётким, а всё остальное размывается. */
    anchor: MessageAnchor? = null,
    /** ViewModel чата для показа премиум-эмодзи в реакциях; null — только обычные эмодзи. */
    viewModel: ChatViewModel? = null,
    /** Разрешены ли кастомные эмодзи-реакции в этом сообщении. */
    allowCustomEmoji: Boolean = false,
    /** Отправить платную реакцию (звёзды); null — пункта нет. */
    onPaidReaction: (() -> Unit)? = null,
    /** Показать информацию о розыгрыше; null — сообщение не розыгрыш. */
    onGiveawayInfo: (() -> Unit)? = null,
    /** Показать статистику поста канала; null — пункта нет. */
    onStatistics: (() -> Unit)? = null,
) {
    val mine = message.reactions.filter { it.chosen }.map { it.emoji }.toSet()
    var reactionsExpanded by remember { mutableStateOf(false) }
    val customSets by (viewModel?.customEmojiSets ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsState()
    LaunchedEffect(reactionsExpanded, allowCustomEmoji, viewModel) {
        if (reactionsExpanded && allowCustomEmoji) viewModel?.loadCustomEmojiSets()
    }
    val readInfo by produceState<app.materialgram.feature.chat.data.MessageReadInfo?>(null, message.id, viewModel) {
        value = if (viewModel != null && message.isOutgoing && !message.isService) {
            runCatching { viewModel.loadReadInfo(message.id) }.getOrNull()
        } else null
    }
    val lowTier = rememberDeviceTier() == DeviceTier.Low

    val pluginApi = app.materialgram.plugin.LocalPluginApi.current
    val pluginActions = pluginApi?.actions?.collectAsState()?.value.orEmpty().filter { it.where == "message_menu" }
    val hidden = app.materialgram.plugin.rememberPluginHiddenSet()
    val actions = buildList {
        if (app.materialgram.plugin.PluginUi.MENU_REPLY !in hidden) add(MenuAction(Icons.AutoMirrored.Filled.Reply, tr("Ответить")) { onReply() })
        if (onReplyWithQuote != null && app.materialgram.plugin.PluginUi.MENU_REPLY !in hidden) {
            add(MenuAction(Icons.Filled.FormatQuote, tr("Ответить с цитатой")) { onReplyWithQuote() })
        }
        if (onResend != null) add(MenuAction(Icons.Filled.Refresh, tr("Отправить ещё раз")) { onResend() })
        if (onCopy != null) add(MenuAction(Icons.Filled.ContentCopy, tr("Копировать")) { onCopy() })
        if (onTranslate != null) add(MenuAction(Icons.Filled.Translate, tr(if (translated) "Скрыть перевод" else "Перевести")) { onTranslate() })
        if (onCopyLink != null) add(MenuAction(Icons.Filled.Link, tr("Копировать ссылку")) { onCopyLink() })
        if (onPublicForwards != null) add(MenuAction(Icons.Filled.Share, tr("Публикации")) { onPublicForwards() })
        if (onStatistics != null) add(MenuAction(Icons.Filled.BarChart, tr("Статистика")) { onStatistics() })
        if (onGiveawayInfo != null) add(MenuAction(Icons.Filled.CardGiftcard, tr("Информация о розыгрыше")) { onGiveawayInfo() })
        if (onPaidReaction != null) add(MenuAction(Icons.Filled.Stars, tr("Платная реакция")) { onPaidReaction() })
        if (canSave && app.materialgram.plugin.PluginUi.MENU_SAVE !in hidden) add(MenuAction(Icons.Filled.Download, tr("Сохранить в галерею")) { onSave() })
        if (canSave && onExport != null && app.materialgram.plugin.PluginUi.MENU_EXPORT !in hidden) add(MenuAction(Icons.Filled.FolderOpen, tr("Сохранить в файлы")) { onExport() })
        if (onSaveToSaved != null) add(MenuAction(Icons.Filled.Bookmark, tr("В Избранное")) { onSaveToSaved() })
        if (onNote != null) add(MenuAction(Icons.Filled.Bookmark, tr(if (hasNote) "Заметка (есть)" else "Добавить заметку")) { onNote() })
        if (onSelect != null) add(MenuAction(Icons.Filled.CheckCircle, tr("Выбрать")) { onSelect() })
        if (app.materialgram.plugin.PluginUi.MENU_FORWARD !in hidden) add(MenuAction(Icons.AutoMirrored.Filled.Send, tr("Переслать")) { onForward() })
        if (app.materialgram.plugin.PluginUi.MENU_PIN !in hidden) add(MenuAction(Icons.Filled.PushPin, if (isPinned) "Открепить" else "Закрепить") { onPin() })
        if (canEdit && app.materialgram.plugin.PluginUi.MENU_EDIT !in hidden) add(MenuAction(Icons.Filled.Edit, tr("Изменить")) { onEdit() })
        if (canWatchTyping && app.materialgram.plugin.PluginUi.MENU_TYPING_WATCH !in hidden) {
            add(
                MenuAction(
                    Icons.Filled.Visibility,
                    if (watchingTyping) "Не следить за набором" else "Следить за набором",
                ) { onToggleTypingWatch() },
            )
        }
        if (canShadowBan && app.materialgram.plugin.PluginUi.MENU_SHADOW_BAN !in hidden) add(MenuAction(Icons.Filled.VisibilityOff, tr("Теневой бан автора")) { onShadowBan() })
        // Пункты плагинов (register_action, where = message_menu).
        pluginActions.forEach { a ->
            add(MenuAction(app.materialgram.plugin.PluginUi.icon(a.icon), a.title) { pluginApi?.invokeAction(a, chatId, message.id) })
        }
        if (onReport != null && !message.isOutgoing) add(MenuAction(Icons.Filled.Report, tr("Пожаловаться")) { onReport() })
        if (app.materialgram.plugin.PluginUi.MENU_DELETE !in hidden) add(MenuAction(Icons.Filled.Delete, tr("Удалить"), danger = true) { onDelete() })
    }

    // Окно на весь экран: всё, что за ним (чат, панели, шапка), размывается; сообщение рисуется поверх чётко.
    val outgoing = message.isOutgoing
    val bmp = anchor?.bitmap
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        // В секретных чатах у диалога своё окно: без FLAG_SECURE копия сообщения попала бы в скриншоты.
        app.materialgram.core.ui.SecureWindowEffect()
        // Размытие делает сам экран чата (ChatScreen), окно диалога только затемняет.
        DialogWindowBlur(radius = 0.dp, dim = if (lowTier) 0.45f else 0.30f)
        val density = LocalDensity.current
        val prog = remember { Animatable(0f) }
        LaunchedEffect(Unit) { prog.animateTo(1f, tween(if (lowTier) 180 else 340, easing = FastOutSlowInEasing)) }
        val popIn = Modifier.graphicsLayer {
            alpha = prog.value
            val k = 0.9f + 0.1f * prog.value
            scaleX = k
            scaleY = k
            transformOrigin = TransformOrigin(if (outgoing) 1f else 0f, 0.5f)
        }
        var origin by remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { origin = it.positionOnScreen() }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            if (anchor != null && bmp != null) {
                val screenW = constraints.maxWidth
                val screenH = constraints.maxHeight
                val edge = with(density) { 8.dp.roundToPx() }
                val msgW = anchor.size.width
                val msgH = anchor.size.height
                val left = (anchor.position.x - origin.x).roundToInt()
                val top = (anchor.position.y - origin.y).roundToInt()
                val gap = with(density) { 8.dp.roundToPx() }
                val pillEst = with(density) { 56.dp.roundToPx() }
                val timeEst = with(density) { 32.dp.roundToPx() }
                val actionsEst = with(density) { (actions.size * 54 - 2).dp.roundToPx() }
                var pillPx by remember { mutableStateOf(pillEst) }
                var actionsPx by remember { mutableStateOf(actionsEst) }
                val groupH = pillPx + actionsPx + msgH + timeEst + gap * 3
                val safeTop = maxOf(WindowInsets.systemBars.getTop(density), with(density) { 24.dp.roundToPx() }) + edge
                val safeBottom = WindowInsets.systemBars.getBottom(density) + edge
                // Меню сверху, сообщение под ним; вся группа по центру экрана, если помещается.
                val startTop = ((screenH - groupH) / 2).coerceIn(safeTop, maxOf(safeTop, screenH - safeBottom - groupH))
                val msgShiftX = if (outgoing) {
                    (left + msgW - (screenW - edge)).toFloat()
                } else {
                    (left - edge).coerceAtLeast(0).toFloat()
                }
                // Где сообщение окажется в итоге; в начале оно стоит на своём старом месте.
                val finalTop = startTop + pillPx + gap + actionsPx + gap
                val fromShift = (top - finalTop).toFloat()
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            top = with(density) { startTop.toDp() },
                            bottom = with(density) { safeBottom.toDp() },
                            start = with(density) { edge.toDp() },
                            end = with(density) { edge.toDp() },
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
                ) {
                    ReactionsPill(
                        reactions = reactions,
                        chosenSet = mine,
                        onReact = onReact,
                        onDismiss = onDismiss,
                        expanded = reactionsExpanded,
                        onToggleExpand = { reactionsExpanded = !reactionsExpanded },
                        canExpand = allowCustomEmoji || reactions.size > 7,
                        viewModel = viewModel,
                        allowCustomEmoji = allowCustomEmoji,
                        customSets = customSets,
                        modifier = popIn.onSizeChanged { pillPx = it.height },
                    )
                    ActionsList(actions, onDismiss, popIn.onSizeChanged { actionsPx = it.height })
                    // Сообщение «уезжает» с прежнего места под меню.
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        modifier = Modifier
                            .size(with(density) { msgW.toDp() }, with(density) { msgH.toDp() })
                            .graphicsLayer {
                                translationX = msgShiftX * (1f - prog.value)
                                translationY = fromShift * (1f - prog.value)
                            },
                    )
                    TimePill(message, isRead, readInfo, viewModel, showTimeSeconds, popIn)
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ReactionsPill(
                        reactions = reactions,
                        chosenSet = mine,
                        onReact = onReact,
                        onDismiss = onDismiss,
                        expanded = reactionsExpanded,
                        onToggleExpand = { reactionsExpanded = !reactionsExpanded },
                        canExpand = allowCustomEmoji || reactions.size > 7,
                        viewModel = viewModel,
                        allowCustomEmoji = allowCustomEmoji,
                        customSets = customSets,
                        modifier = popIn,
                    )
                    TimePill(message, isRead, readInfo, viewModel, showTimeSeconds, popIn)
                    ActionsList(actions, onDismiss, popIn)
                }
            }
        }
    }
}

/** Позиция (в координатах экрана), размер и снимок сообщения, снятые в момент долгого тапа. */
class MessageAnchor(val position: Offset, val size: IntSize, val bitmap: ImageBitmap?)

@Composable
private fun ReactionBadgeIcon(
    emoji: String,
    viewModel: ChatViewModel?,
    sizeDp: Int = 26,
) {
    val ceId = if (emoji.startsWith("ce:")) emoji.removePrefix("ce:").toLongOrNull() else null
    if (ceId != null && viewModel != null) {
        val tier = rememberDeviceTier()
        Box(Modifier.size(sizeDp.dp)) {
            CustomEmojiView(
                id = ceId,
                viewModel = viewModel,
                animated = viewModel.animateEmoji && tier != DeviceTier.Low,
                allowVideo = tier == DeviceTier.High,
                fallbackSize = (sizeDp - 4).sp,
            )
        }
    } else if (ceId == null) {
        Text(emoji, fontSize = sizeDp.sp)
    }
}

@Composable
private fun ReactionsPill(
    reactions: List<String>,
    chosenSet: Set<String>,
    onReact: (String) -> Unit,
    onDismiss: () -> Unit,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    canExpand: Boolean = false,
    viewModel: ChatViewModel? = null,
    allowCustomEmoji: Boolean = false,
    customSets: List<app.materialgram.feature.chat.data.StickerSetFull> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val pool = remember(reactions, customSets, allowCustomEmoji) {
        val customKeys = if (allowCustomEmoji) {
            customSets.flatMap { it.stickers }.mapNotNull { st ->
                st.customEmojiId.takeIf { it != 0L }?.let { "ce:$it" }
            }
        } else emptyList()
        (reactions + DefaultReactions + customKeys).distinct()
    }
    val topRow = remember(pool, chosenSet) {
        (chosenSet.toList() + pool).distinct().take(if (canExpand) 14 else 24)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(
                Modifier
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    topRow.forEach { emoji ->
                        val chosen = emoji in chosenSet
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(if (chosen) CircleShape else RoundedCornerShape(14.dp))
                                .background(
                                    if (chosen) MaterialTheme.colorScheme.primaryContainer
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                )
                                .clickable { onReact(emoji); onDismiss() },
                            contentAlignment = Alignment.Center,
                        ) { ReactionBadgeIcon(emoji, viewModel, 25) }
                    }
                }
                if (canExpand) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .clickable(onClick = onToggleExpand),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = tr("Все реакции"),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
        if (expanded) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                androidx.compose.foundation.layout.FlowRow(
                    Modifier
                        .widthIn(max = 320.dp)
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    pool.forEach { emoji ->
                        val chosen = emoji in chosenSet
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(if (chosen) CircleShape else RoundedCornerShape(12.dp))
                                .background(
                                    if (chosen) MaterialTheme.colorScheme.primaryContainer
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                )
                                .clickable { onReact(emoji) },
                            contentAlignment = Alignment.Center,
                        ) { ReactionBadgeIcon(emoji, viewModel, 24) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePill(
    message: MessageItem,
    isRead: Boolean,
    readInfo: app.materialgram.feature.chat.data.MessageReadInfo?,
    viewModel: ChatViewModel?,
    showTimeSeconds: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var viewersExpanded by remember { mutableStateOf(false) }
    val viewers = readInfo?.viewers.orEmpty()
    // Время отправки и статус прочтения — компактная «таблетка».
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = if (viewers.isNotEmpty()) Modifier.clip(CircleShape).clickable { viewersExpanded = !viewersExpanded } else Modifier,
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (message.isOutgoing) {
                    Icon(
                        if (isRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                        contentDescription = if (isRead) "Прочитано" else "Отправлено",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                val suffix = when {
                    viewers.isNotEmpty() -> " · " + tr("просмотрели: {0}", viewers.size)
                    !readInfo?.statusText.isNullOrBlank() -> " · ${readInfo.statusText}"
                    else -> ""
                }
                Text(
                    stamp(message.date, showTimeSeconds) + suffix,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (viewersExpanded && viewers.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.widthIn(min = 200.dp, max = 280.dp).heightIn(max = 180.dp).verticalScroll(rememberScrollState()).padding(8.dp)) {
                    viewers.forEach { v ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (viewModel != null) {
                                app.materialgram.core.ui.component.FileAvatar(
                                    title = v.name,
                                    fileId = v.avatarFileId,
                                    fileState = { viewModel.fileState(it) },
                                    size = 24.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                v.name,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stamp(v.viewedAt, showTimeSeconds).substringAfter(", "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionsList(actions: List<MenuAction>, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    // Действия: сгруппированный список со смыкающимися скруглениями.
    Column(modifier.width(280.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        actions.forEachIndexed { index, action ->
            val shape = RoundedCornerShape(
                topStart = if (index == 0) GroupOuter else GroupInner,
                topEnd = if (index == 0) GroupOuter else GroupInner,
                bottomStart = if (index == actions.lastIndex) GroupOuter else GroupInner,
                bottomEnd = if (index == actions.lastIndex) GroupOuter else GroupInner,
            )
            MenuItem(action, shape) { action.onClick(); onDismiss() }
        }
    }
}

/**
 * Размытие и затемнение всего, что находится за окном диалога (системный blur-behind, Android 12+).
 * Появляется плавно; если устройство не поддерживает размытие окон, остаётся только затемнение.
 */
@Composable
internal fun DialogWindowBlur(radius: Dp, dim: Float) {
    val view = LocalView.current
    val density = LocalDensity.current
    LaunchedEffect(view, radius, dim) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val blurPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) with(density) { radius.roundToPx() } else 0
        if (blurPx > 0) window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        Animatable(0f).animateTo(1f, tween(220)) {
            val attrs = window.attributes
            attrs.dimAmount = dim * value
            if (blurPx > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) attrs.blurBehindRadius = (blurPx * value).toInt()
            window.attributes = attrs
        }
    }
}

@Composable
private fun MenuItem(action: MenuAction, shape: RoundedCornerShape, onClick: () -> Unit) {
    val container = if (action.danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (action.danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val iconTint = if (action.danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = shape, color = container, contentColor = content, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(action.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Text(action.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        }
    }
}