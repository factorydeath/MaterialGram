package app.materialgram.feature.settings.general

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.telegram.getOrThrow
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.error.UiErrorReporter
import app.materialgram.core.ui.error.toUserError
import app.materialgram.feature.chat.data.ChatRepository
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import dev.g000sha256.tdl.dto.OptionValueString
import dev.g000sha256.tdl.dto.ReactionTypeEmoji
import dev.g000sha256.tdl.dto.StickerSetInfo
import dev.g000sha256.tdl.dto.StickerTypeRegular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private data class SetRow(
    val id: Long,
    val title: String,
    val count: Int,
    val official: Boolean,
    val coverFileId: Int?,
)

private fun StickerSetInfo.row(): SetRow {
    val cover = covers.orEmpty().filterNotNull().firstOrNull()
    val coverFileId = cover?.thumbnail?.file?.id
        ?: thumbnail?.file?.id
        ?: cover?.sticker?.id
    return SetRow(
        id = id,
        title = title,
        count = size,
        official = isOfficial,
        coverFileId = coverFileId,
    )
}

private enum class StickerTab(val title: String) { Mine("Мои"), Archived("Архив"), Trending("Популярные") }

private val QuickReactions = listOf("👍", "❤️", "🔥", "🥰", "👏", "😁", "🎉", "🤩", "😢", "🙏")

/** Управление наборами стикеров и быстрой реакцией (аналог StickersActivity из Telegram). */
@Composable
fun StickersScreen(client: TdlClient, repository: ChatRepository, contentPadding: PaddingValues) {
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<SetRow>?>(null) }
    var rowsError by remember { mutableStateOf<Throwable?>(null) }
    var reaction by remember { mutableStateOf<String?>(null) }
    var activeReactions by remember { mutableStateOf<List<String>?>(null) }
    var reactionsError by remember { mutableStateOf<Throwable?>(null) }
    var reactionsReload by remember { mutableIntStateOf(0) }
    var pendingReaction by remember { mutableStateOf<String?>(null) }
    var changingSet by remember { mutableStateOf<Long?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val current = StickerTab.entries[tab]

    LaunchedEffect(Unit) {
        val opt = runCatching { client.getOption(name = "default_reaction") }.getOrNull()
        val currentEmoji = ((opt as? TdlResult.Success)?.result as? OptionValueString)?.value?.takeIf { it.isNotBlank() }
        if (currentEmoji != null && reaction == null) reaction = currentEmoji
    }
    LaunchedEffect(Unit) {
        client.defaultReactionTypeUpdates.collect { update ->
            (update.reactionType as? ReactionTypeEmoji)?.emoji?.let { reaction = it }
        }
    }

    // TDLib отклоняет установку неактивной реакции как реакции по умолчанию.
    // Спрашиваем у Telegram список активных сейчас эмодзи и показываем только их.
    LaunchedEffect(reactionsReload) {
        activeReactions = null
        reactionsError = null
        val results = try {
            coroutineScope {
                QuickReactions.map { emoji ->
                    async {
                        emoji to try {
                            Result.success(client.getEmojiReaction(emoji = emoji).getOrThrow())
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Result.failure(e)
                        }
                    }
                }.awaitAll()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            reactionsError = e
            activeReactions = emptyList()
            return@LaunchedEffect
        }
        val active = results.mapNotNull { (emoji, result) -> emoji.takeIf { result.getOrNull()?.isActive == true } }
        val failure = results.firstNotNullOfOrNull { it.second.exceptionOrNull() }
        if (active.isEmpty() && failure != null) {
            reactionsError = failure
            activeReactions = emptyList()
        } else {
            activeReactions = active
        }
    }

    LaunchedEffect(tab, reload) {
        rows = null
        rowsError = null
        try {
            val loaded = when (current) {
                StickerTab.Mine -> client.getInstalledStickerSets(stickerType = StickerTypeRegular()).getOrThrow().sets
                StickerTab.Archived -> client.getArchivedStickerSets(
                    stickerType = StickerTypeRegular(), offsetStickerSetId = 0L, limit = 100,
                ).getOrThrow().sets
                StickerTab.Trending -> client.getTrendingStickerSets(
                    stickerType = StickerTypeRegular(), offset = 0, limit = 30,
                ).getOrThrow().sets
            }
            rows = loaded.orEmpty().filterNotNull().map { it.row() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            rows = emptyList()
            rowsError = e
        }
    }

    fun selectReaction(emoji: String) {
        if (pendingReaction != null || reaction == emoji) return
        pendingReaction = emoji
        scope.launch {
            try {
                client.setDefaultReactionType(reactionType = ReactionTypeEmoji(emoji = emoji)).getOrThrow()
                reaction = emoji
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(e, tr("Не удалось изменить реакцию"), retry = { selectReaction(emoji) })
            } finally {
                if (pendingReaction == emoji) pendingReaction = null
            }
        }
    }

    fun change(id: Long, installed: Boolean, archived: Boolean) {
        if (changingSet != null) return
        changingSet = id
        scope.launch {
            try {
                client.changeStickerSet(setId = id, isInstalled = installed, isArchived = archived).getOrThrow()
                reload++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiErrorReporter.report(
                    e,
                    tr("Не удалось изменить набор"),
                    retry = { change(id, installed, archived) },
                )
            } finally {
                if (changingSet == id) changingSet = null
            }
        }
    }

    fun move(index: Int, delta: Int) {
        val original = rows ?: return
        val list = original.toMutableList()
        val to = index + delta
        if (to !in list.indices) return
        list.add(to, list.removeAt(index))
        rows = list
        scope.launch {
            try {
                client.reorderInstalledStickerSets(
                    stickerType = StickerTypeRegular(),
                    stickerSetIds = list.map { it.id }.toLongArray(),
                ).getOrThrow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                rows = original
                UiErrorReporter.report(
                    e,
                    tr("Не удалось изменить порядок наборов"),
                    retry = { move(index, delta) },
                )
            }
        }
    }

    SettingsPageColumn(contentPadding) {
        SectionLabel("Быстрая реакция")
        SettingGroup {
            item {
                SettingRow(
                    "Реакция по двойному нажатию",
                    subtitle = "Ставится на сообщение быстрым действием",
                    belowFullWidth = true,
                    below = {
                        val available = activeReactions
                        when {
                            available == null -> SettingsFootnote("Загрузка…")
                            reactionsError != null -> InlineErrorCard(
                                error = reactionsError!!.toUserError(tr("Не удалось загрузить реакции")),
                                onRetry = { reactionsReload++ },
                            )
                            available.isEmpty() -> SettingsFootnote("Нет данных")
                            else -> Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                available.forEach { e ->
                                    FilterChip(
                                        selected = reaction == e || pendingReaction == e,
                                        enabled = pendingReaction == null,
                                        onClick = { selectReaction(e) },
                                        label = { Text(e) },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }

        SectionLabel("Наборы стикеров")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StickerTab.entries.forEachIndexed { i, t ->
                FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(t.title) })
            }
        }

        val list = rows
        when {
            list == null -> SettingsFootnote("Загрузка…")
            rowsError != null -> InlineErrorCard(
                error = rowsError!!.toUserError(tr("Не удалось загрузить наборы стикеров")),
                onRetry = { reload++ },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            list.isEmpty() -> SettingsFootnote(
                when (current) {
                    StickerTab.Mine -> "Установленных наборов нет."
                    StickerTab.Archived -> "Архив пуст."
                    StickerTab.Trending -> "Популярные наборы недоступны."
                },
            )
            else -> SettingGroup {
                list.forEachIndexed { index, s ->
                    item {
                        SettingRow(
                            title = s.title,
                            subtitle = tr("{0} стикеров", s.count) + if (s.official) " · " + tr("официальный") else "",
                            leading = { StickerCover(s, repository) },
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    when (current) {
                                        StickerTab.Mine -> {
                                            IconButton(onClick = { move(index, -1) }, enabled = index > 0, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.ArrowUpward, tr("Выше"), modifier = Modifier.size(18.dp)) }
                                            IconButton(onClick = { move(index, 1) }, enabled = index < list.lastIndex, modifier = Modifier.size(36.dp)) { Icon(Icons.Filled.ArrowDownward, tr("Ниже"), modifier = Modifier.size(18.dp)) }
                                            var more by remember(s.id) { mutableStateOf(false) }
                                            Box {
                                                IconButton(onClick = { more = true }, enabled = changingSet == null, modifier = Modifier.size(36.dp)) {
                                                    Icon(Icons.Filled.MoreVert, tr("Ещё"), modifier = Modifier.size(18.dp))
                                                }
                                                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                                                    DropdownMenuItem(
                                                        text = { Text("В архив") },
                                                        leadingIcon = { Icon(Icons.Filled.Archive, null) },
                                                        onClick = {
                                                            more = false
                                                            change(s.id, installed = true, archived = true)
                                                        },
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                                                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                                        onClick = {
                                                            more = false
                                                            change(s.id, installed = false, archived = false)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                        StickerTab.Archived -> {
                                            IconButton(onClick = { change(s.id, installed = true, archived = false) }, enabled = changingSet == null, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.Unarchive, tr("Вернуть"), modifier = Modifier.size(18.dp)) }
                                            IconButton(onClick = { change(s.id, installed = false, archived = false) }, enabled = changingSet == null, modifier = Modifier.size(40.dp)) {
                                                Icon(Icons.Filled.Delete, tr("Удалить"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        StickerTab.Trending -> IconButton(onClick = { change(s.id, installed = true, archived = false) }, enabled = changingSet == null, modifier = Modifier.size(40.dp)) {
                                            Icon(Icons.Filled.Add, tr("Добавить"), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Обложка набора: превью первого стикера, а если его нет — аккуратный плейсхолдер. */
@Composable
private fun StickerCover(row: SetRow, repository: ChatRepository) {
    var fallbackFileId by remember(row.id) { mutableStateOf<Int?>(null) }
    val fileId = row.coverFileId ?: fallbackFileId
    LaunchedEffect(row.id, row.coverFileId) {
        if (fileId == null) fallbackFileId = repository.loadStickerSetCoverFileId(row.id)
    }
    val stateFlow = remember(fileId) { fileId?.let { repository.fileState(it) } ?: flowOf(FileState()) }
    val state by stateFlow.collectAsState(FileState())
    LaunchedEffect(fileId) {
        fileId?.let { repository.download(it, priority = 8) }
    }
    val bitmap = rememberFileBitmap(state.path, 176)
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> Image(
                bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            fileId != null && state.active -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else -> Icon(
                Icons.Filled.EmojiEmotions,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
