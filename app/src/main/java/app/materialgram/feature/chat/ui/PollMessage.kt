package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.Localization
import app.materialgram.core.i18n.tr
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.FileAvatar
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.feature.chat.data.PollItem
import app.materialgram.feature.chat.data.PollVoterItem
import kotlinx.coroutines.launch
import app.materialgram.core.ui.animateItemSmooth

/**
 * Опрос внутри пузыря сообщения. Цвета берутся из [LocalContentColor] пузыря, поэтому подходит и
 * для своих, и для чужих сообщений. Один ответ отправляется сразу по нажатию, несколько — кнопкой.
 */
@Composable
fun PollMessage(
    poll: PollItem,
    messageId: Long,
    viewModel: ChatViewModel,
    canStop: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = app.materialgram.core.ui.rememberHaptics()
    val content = LocalContentColor.current
    var busy by remember(poll.id) { mutableStateOf(false) }
    // Выбор в опросе с несколькими ответами копится локально до нажатия «Проголосовать».
    val selection = remember(poll.id, poll.options.map { it.chosen }) {
        poll.options.mapIndexed { i, o -> if (o.chosen) i else -1 }.filter { it >= 0 }.toMutableStateList()
    }
    val locked = poll.closed || (poll.voted && !poll.allowsRevoting)
    val showResults = poll.canSeeResults && (poll.voted || poll.closed)
    var votersOpen by remember(poll.id) { mutableStateOf(false) }

    fun send(ids: List<Int>) {
        if (busy) return
        busy = true
        haptics(app.materialgram.core.ui.Haptics.Kind.Click)
        scope.launch {
            viewModel.votePoll(messageId, ids).onFailure {
                haptics(app.materialgram.core.ui.Haptics.Kind.Reject)
                Toast.makeText(context, it.message ?: tr("Не удалось проголосовать"), Toast.LENGTH_SHORT).show()
            }
            busy = false
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(poll.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = buildString {
                append(
                    when {
                        poll.closed -> "Опрос завершён"
                        poll.quiz -> "Викторина"
                        poll.anonymous -> "Анонимный опрос"
                        else -> "Открытый опрос"
                    },
                )
                if (poll.multiple && !poll.closed) append(tr(" · несколько ответов"))
            },
            style = MaterialTheme.typography.labelMedium,
            color = content.copy(alpha = 0.7f),
        )

        poll.options.forEachIndexed { index, option ->
            val selected = if (poll.multiple) index in selection else option.chosen
            val fraction = if (showResults) (option.percent / 100f).coerceIn(0f, 1f) else 0f
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(content.copy(alpha = 0.08f))
                    .clickable(enabled = !locked && !busy) {
                        if (poll.multiple) {
                            if (index in selection) selection.remove(index) else selection.add(index)
                        } else if (option.chosen) {
                            // Повторное нажатие на свой ответ снимает голос (только если разрешено переголосовывать).
                            send(emptyList())
                        } else {
                            send(listOf(index))
                        }
                    },
            ) {
                if (fraction > 0f) {
                    Box(Modifier.matchParentSize()) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(content.copy(alpha = if (selected) 0.30f else 0.16f)),
                        )
                    }
                }
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val icon = when {
                        showResults && option.correct -> Icons.Filled.Check
                        poll.multiple && selected -> Icons.Filled.CheckBox
                        poll.multiple -> Icons.Filled.CheckBoxOutlineBlank
                        selected -> Icons.Filled.RadioButtonChecked
                        else -> Icons.Filled.RadioButtonUnchecked
                    }
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = content.copy(alpha = 0.85f))
                    Text(
                        option.text,
                        Modifier.weight(1f).padding(horizontal = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (showResults) {
                        Text(
                            "${option.percent}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.widthIn(min = IntrinsicWidthPercent),
                        )
                    }
                }
            }
        }

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.Center,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = voterLabel(poll.totalVoters),
                style = MaterialTheme.typography.labelMedium,
                color = content.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            if (showResults && !poll.anonymous && poll.totalVoters > 0) {
                TextButton(enabled = !busy, onClick = { votersOpen = true }) { Text(tr("Кто голосовал")) }
            }
            if (!poll.closed && poll.multiple && !(poll.voted && !poll.allowsRevoting)) {
                TextButton(
                    enabled = !busy && selection.isNotEmpty(),
                    onClick = { send(selection.sorted()) },
                ) { Text("Проголосовать") }
            }
            if (!poll.closed && poll.voted && poll.allowsRevoting && poll.multiple) {
                TextButton(enabled = !busy, onClick = { send(emptyList()) }) { Text("Отменить") }
            }
            if (!poll.closed && canStop) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            viewModel.stopPoll(messageId).onFailure {
                                Toast.makeText(context, it.message ?: tr("Не удалось завершить опрос"), Toast.LENGTH_SHORT).show()
                            }
                            busy = false
                        }
                    },
                ) { Text("Завершить") }
            }
        }
    }

    if (votersOpen) {
        PollVotersSheet(
            poll = poll,
            messageId = messageId,
            viewModel = viewModel,
            onDismiss = { votersOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PollVotersSheet(
    poll: PollItem,
    messageId: Long,
    viewModel: ChatViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var optionId by remember(poll.id) {
        mutableIntStateOf(poll.options.indexOfFirst { it.chosen }.takeIf { it >= 0 } ?: 0)
    }
    var voters by remember(optionId) { mutableStateOf<List<PollVoterItem>?>(null) }
    var total by remember(optionId) { mutableIntStateOf(0) }
    var nextOffset by remember(optionId) { mutableStateOf<Int?>(null) }
    var loadingMore by remember(optionId) { mutableStateOf(false) }

    LaunchedEffect(optionId) {
        voters = null
        total = 0
        nextOffset = null
        try {
            val page = viewModel.pollVoters(messageId, optionId, 0)
            voters = page.items
            total = page.total
            nextOffset = page.nextOffset
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            voters = emptyList()
            Toast.makeText(context, e.message ?: tr("Не удалось загрузить голоса"), Toast.LENGTH_SHORT).show()
        }
    }

    fun loadMore() {
        val offset = nextOffset ?: return
        if (loadingMore) return
        val requested = optionId
        loadingMore = true
        scope.launch {
            try {
                val page = viewModel.pollVoters(messageId, requested, offset)
                if (requested == optionId) {
                    voters = voters.orEmpty() + page.items
                    total = page.total
                    nextOffset = page.nextOffset
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: tr("Не удалось загрузить ещё"), Toast.LENGTH_SHORT).show()
            } finally {
                loadingMore = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("Кто голосовал"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(
                    voterLabel(total),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (poll.options.size > 1) {
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        poll.options,
                        key = { index, _ -> index },
                        contentType = { _, _ -> "poll-option" },
                    ) { index, option ->
                        FilterChip(
                            modifier = animateItemSmooth(),
                            selected = index == optionId,
                            onClick = { optionId = index },
                            label = {
                                Text(option.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                        )
                    }
                }
            }
            val list = voters
            when {
                list == null -> Box(
                    Modifier.fillMaxWidth().height(160.dp),
                    contentAlignment = Alignment.Center,
                ) { LoadingIndicator() }
                list.isEmpty() -> Text(
                    tr("Список голосов скрыт"),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.key }, contentType = { "poll-voter" }) { voter ->
                        Row(
                            animateItemSmooth().fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FileAvatar(
                                title = voter.name,
                                fileId = voter.photoFileId,
                                fileState = viewModel.fileState,
                                size = 40.dp,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    voter.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                voter.username?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        "@$it",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    if (nextOffset != null) {
                        item("more") {
                            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                if (loadingMore) {
                                    LoadingIndicator()
                                } else {
                                    TextButton(onClick = { loadMore() }) { Text(tr("Показать ещё")) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val IntrinsicWidthPercent = 44.dp

/** «1 голос», «2 голоса», «5 голосов»; для нуля — «Пока нет голосов». */
private fun voterLabel(count: Int): String {
    if (count <= 0) return tr("Пока нет голосов")
    val word = Localization.pluralForm(count, tr("голос"), tr("голоса"), tr("голосов"))
    return "$count $word"
}
