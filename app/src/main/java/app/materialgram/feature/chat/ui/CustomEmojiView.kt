package app.materialgram.feature.chat.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.TextUnit
import app.materialgram.core.ui.DeviceTier
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.core.ui.component.customEmojiKey
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.rememberDeviceTier
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.StickerFmt
import app.materialgram.feature.chat.data.StickerItem
import kotlinx.coroutines.flow.flowOf

/** Собирает [AnnotatedString] с inline-метками премиум-эмодзи без запуска полного парсера ссылок. */
fun annotatedWithCustomEmojis(text: String, emojis: List<CustomEmojiSpan>): AnnotatedString {
    // Длина сохраняется, поэтому смещения эмодзи остаются корректными.
    val safe = app.materialgram.core.i18n.safeForDisplay(text)
    if (emojis.isEmpty()) return AnnotatedString(safe)
    val valid = emojis
        .filter { it.offset >= 0 && it.length > 0 && it.offset + it.length <= safe.length }
        .sortedBy { it.offset }
    if (valid.isEmpty()) return AnnotatedString(safe)
    return buildAnnotatedString {
        var cursor = 0
        for (e in valid) {
            if (e.offset < cursor) continue
            append(safe.substring(cursor, e.offset))
            val end = e.offset + e.length
            appendInlineContent(customEmojiKey(e.id), safe.substring(e.offset, end))
            cursor = end
        }
        append(safe.substring(cursor))
    }
}

/** Словарь inline-содержимого для Text(): по одному placeholder на каждое уникальное эмодзи в сообщении. */
@Composable
fun rememberEmojiInlineContent(
    emojis: List<CustomEmojiSpan>,
    viewModel: ChatViewModel,
    size: TextUnit,
    animated: Boolean,
): Map<String, InlineTextContent> = rememberEmojiInlineContent(
    emojis = emojis,
    customEmoji = viewModel::customEmoji,
    fileState = viewModel::fileState,
    download = viewModel::download,
    size = size,
    animated = animated,
)

@Composable
fun rememberEmojiInlineContent(
    emojis: List<CustomEmojiSpan>,
    customEmoji: suspend (Long) -> StickerItem?,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<FileState>,
    download: (Int, Int) -> Unit,
    size: TextUnit,
    animated: Boolean,
): Map<String, InlineTextContent> {
    if (emojis.isEmpty()) return emptyMap()
    val tier = rememberDeviceTier()
    val boxSize = size * 1.18f
    return remember(emojis, size, animated, tier) {
        emojis.map { it.id }.distinct().associate { id ->
            customEmojiKey(id) to InlineTextContent(
                Placeholder(boxSize, boxSize, PlaceholderVerticalAlign.Center),
            ) { CustomEmojiView(id, customEmoji, fileState, download, animated && tier != DeviceTier.Low, tier == DeviceTier.High, size * 0.85f) }
        }
    }
}

/** Одно премиум-эмодзи: сначала статичное превью, поверх — анимация (если разрешена). */
@Composable
fun CustomEmojiView(
    id: Long,
    viewModel: ChatViewModel,
    animated: Boolean,
    allowVideo: Boolean,
    fallbackSize: TextUnit = TextUnit.Unspecified,
) = CustomEmojiView(
    id = id,
    customEmoji = viewModel::customEmoji,
    fileState = viewModel::fileState,
    download = viewModel::download,
    animated = animated,
    allowVideo = allowVideo,
    fallbackSize = fallbackSize,
)

@Composable
fun CustomEmojiView(
    id: Long,
    customEmoji: suspend (Long) -> StickerItem?,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<FileState>,
    download: (Int, Int) -> Unit,
    animated: Boolean,
    allowVideo: Boolean,
    fallbackSize: TextUnit = TextUnit.Unspecified,
) {
    val item by produceState<StickerItem?>(null, id) { value = customEmoji(id) }
    val sticker = item ?: return
    LaunchedEffect(sticker.fileId) { download(sticker.fileId, 16) }
    LaunchedEffect(sticker.thumbFileId) { sticker.thumbFileId?.let { download(it, 16) } }
    val full by remember(sticker.fileId) { fileState(sticker.fileId) }.collectAsState(FileState())
    val thumb by remember(sticker.thumbFileId) {
        sticker.thumbFileId?.let(fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    val stillPath = if (sticker.format == StickerFmt.STATIC) (full.path ?: thumb.path) else thumb.path
    val still = rememberFileBitmap(stillPath, 128)
    val path = full.path
    val showTgs = path != null && sticker.format == StickerFmt.TGS && (animated || still == null)
    val showWebm = path != null && sticker.format == StickerFmt.WEBM && animated && allowVideo
    Box(Modifier.fillMaxSize()) {
        // Пока превью нет (или TGS/WebM не загрузился), показываем обычный эмодзи/картинку вместо пустого места.
        if (still != null && !showWebm) {
            Image(still, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else if (!showWebm && sticker.emoji.isNotEmpty()) {
            Text(sticker.emoji, fontSize = fallbackSize)
        }
        if (showTgs) {
            TgsSticker(path, Modifier.fillMaxSize(), animate = animated)
        } else if (showWebm) {
            LoopingVideo(path, Modifier.fillMaxSize(), crop = false)
        }
    }
}
