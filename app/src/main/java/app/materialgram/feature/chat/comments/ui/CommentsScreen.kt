package app.materialgram.feature.chat.comments.ui

import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.theme.LocalChatBackground
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.automirrored.filled.Send
import app.materialgram.core.ui.component.FormattedTextContent
import app.materialgram.core.ui.component.openExternally
import app.materialgram.feature.badge.ui.MaterialGramBadge
import app.materialgram.feature.chat.data.emojisOfFormatted
import app.materialgram.feature.chat.data.linksOfFormatted
import app.materialgram.feature.chat.data.stylesOfFormatted
import app.materialgram.feature.chat.ui.rememberEmojiInlineContent
import dev.g000sha256.tdl.dto.MessageSenderUser
import app.materialgram.core.ui.component.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.materialgram.core.settings.ChatPrefs
import app.materialgram.core.settings.GlassSettings
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.ui.component.Avatar
import app.materialgram.core.ui.component.CookieSendButton
import app.materialgram.core.ui.component.ChatBarFieldCorner
import app.materialgram.core.ui.component.chatBarTextFieldColors
import app.materialgram.core.ui.glass.BottomBarShape
import app.materialgram.core.ui.glass.barTint
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.glassTopBar
import app.materialgram.core.ui.glass.plateColor
import app.materialgram.core.ui.glass.rememberBackdropState
import dev.g000sha256.tdl.dto.Message
import dev.g000sha256.tdl.dto.MessageText
import java.text.DateFormat
import java.util.Date
import app.materialgram.core.ui.animateItemSmooth

private val BarHeight = 56.dp
private val ComposerHeight = 56.dp

/**
 * Комментарии к посту в стиле клиента: стеклянные верхняя панель и поле ввода поверх списка,
 * пузыри с радиусом и размером текста из настроек чатов, аватарки авторов.
 */
@Composable
fun CommentsScreen(
    viewModel: CommentsViewModel,
    glass: GlassSettings,
    prefs: ChatPrefs,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val backdrop = rememberBackdropState()
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // Снизу — либо клавиатура, либо системная навигация.
    val bottomInset = with(density) {
        maxOf(WindowInsets.ime.getBottom(density), WindowInsets.navigationBars.getBottom(density)).toDp()
    }

    // При reverseLayout индекс 0 — самый новый комментарий внизу; подгрузка старых не сдвигает экран.
    LaunchedEffect(state.comments.lastOrNull()?.id) {
        if (state.comments.isNotEmpty() && listState.firstVisibleItemIndex <= 2) {
            listState.animateScrollToItem(0)
        }
    }
    LaunchedEffect(listState, state.canLoadMore) {
        if (!state.canLoadMore) return@LaunchedEffect
        snapshotFlow {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }.collect { nearTop ->
            if (nearTop) viewModel.loadMore()
        }
    }

    Box(Modifier.fillMaxSize().background(LocalChatBackground.current)) {
        Box(Modifier.fillMaxSize().backdropSource(backdrop).background(LocalChatBackground.current)) {
            when {
                state.loading && state.comments.isEmpty() -> LoadingIndicator(Modifier.align(Alignment.Center), contained = true)
                state.error -> Text(
                    "Комментарии недоступны",
                    Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.comments.isEmpty() -> Text(
                    "Комментариев пока нет",
                    Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = topInset + BarHeight + 12.dp,
                        bottom = bottomInset + ComposerHeight + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.comments.asReversed(), key = { it.id }, contentType = { "comment" }) { msg ->
                        Box(animateItemSmooth()) {
                            CommentRow(msg, state.senders[senderKey(msg)], prefs)
                        }
                    }
                    if (state.loadingMore) {
                        item(key = "comments-loading-more") {
                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                LoadingIndicator(Modifier.size(22.dp), contained = true)
                            }
                        }
                    }
                }
            }
        }

        // Верхняя стеклянная панель.
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .heightIn(min = topInset + BarHeight)
                .glassTopBar(backdrop, glass)
                .padding(top = topInset, bottom = 6.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Комментарии", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (state.totalCount > 0) {
                    Text(
                        "${state.totalCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        // Нижняя стеклянная панель как в основном чате: на всю ширину, скруглена сверху,
        // внутри тёмное поле-«таблетка» и кнопка-«печенье» (при тексте — круг).
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .glass(backdrop, glass, BottomBarShape, tint = barTint())
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ComposerHeight),
                placeholder = { Text("Комментарий") },
                shape = RoundedCornerShape(ChatBarFieldCorner),
                maxLines = 4,
                colors = chatBarTextFieldColors(),
            )
            val canSend = input.isNotBlank()
            CookieSendButton(
                active = canSend,
                enabled = canSend,
                size = ComposerHeight,
                onClick = {
                    viewModel.send(input)
                    input = ""
                },
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("Отправить"))
            }
        }
    }
}

@Composable
private fun CommentRow(msg: Message, sender: SenderInfo?, prefs: ChatPrefs) {
    val mine = msg.isOutgoing
    val r = prefs.bubbleRadius.dp
    val shape = RoundedCornerShape(
        topStart = r,
        topEnd = r,
        bottomStart = if (mine) r else 4.dp,
        bottomEnd = if (mine) 4.dp else r,
    )
    val name = sender?.name.orEmpty()
    val formatted = (msg.content as? MessageText)?.text
    val text = formatted?.text ?: "[вложение]"
    val emojis = remember(formatted) { emojisOfFormatted(formatted) }
    val styles = remember(formatted) { stylesOfFormatted(formatted) }
    val links = remember(formatted) { linksOfFormatted(formatted) }
    var spoilerRevealed by remember(msg.id) { mutableStateOf(false) }
    val time = remember(msg.date) { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(msg.date * 1000L)) }
    val ctx = LocalContext.current
    val repo = remember(ctx) { (ctx.applicationContext as app.materialgram.MaterialGramApp).container.chatRepository }
    val openLink = app.materialgram.core.ui.component.LocalOpenLink.current
    val openUsername = app.materialgram.core.ui.component.LocalOpenUsername.current
    val inlineContent = rememberEmojiInlineContent(
        emojis = emojis,
        customEmoji = repo::customEmoji,
        fileState = repo::fileState,
        download = repo::download,
        size = prefs.textSize.sp,
        animated = true,
    )

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            Avatar(title = name.ifEmpty { "?" }, path = sender?.avatarPath, size = 36.dp)
            Spacer(Modifier.width(8.dp))
        }
        Surface(
            shape = shape,
            color = if (mine) MaterialTheme.colorScheme.primaryContainer else plateColor(PlateArea.Chats),
            contentColor = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                if (!mine && name.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        MaterialGramBadge(
                            (msg.senderId as? MessageSenderUser)?.userId ?: 0L,
                            Modifier.padding(start = 4.dp),
                            size = 13.dp,
                        )
                    }
                }
                FormattedTextContent(
                    text = text,
                    linkColor = MaterialTheme.colorScheme.primary,
                    onOpen = { openLink(it) },
                    onMention = openUsername,
                    emojis = emojis,
                    links = links,
                    styles = styles,
                    inlineContent = inlineContent,
                    spoilerRevealed = spoilerRevealed,
                    onToggleSpoiler = { spoilerRevealed = !spoilerRevealed },
                    textColor = LocalContentColor.current,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = LocalContentColor.current,
                        fontSize = prefs.textSize.sp,
                        lineHeight = (prefs.textSize * 1.32f).sp,
                    ),
                )
                Text(
                    time,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalContentColor.current.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End).padding(top = 2.dp),
                )
            }
        }
    }
}