@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package app.materialgram.feature.chat.ui

import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.rememberDeviceTier
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.Haptics
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.feature.chat.data.ReplyRef
import app.materialgram.core.ui.rememberHaptics
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MessageItem

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MessageList(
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
                        isGroup = state.isGroup,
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

