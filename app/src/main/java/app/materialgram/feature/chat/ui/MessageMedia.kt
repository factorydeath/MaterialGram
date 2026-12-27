package app.materialgram.feature.chat.ui

import app.materialgram.core.i18n.tr
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.rememberCoroutineScope
import app.materialgram.MaterialGramApp
import app.materialgram.core.ui.component.TextButton
import app.materialgram.feature.settings.extras.PendingPlugin
import app.materialgram.feature.settings.extras.PluginScanDialog
import app.materialgram.plugin.SuspiciousPluginException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.core.ui.component.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.component.rememberMiniThumb
import app.materialgram.core.ui.format.formatStars
import app.materialgram.core.util.ApkInstaller
import app.materialgram.core.util.SharedFiles
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MediaKind
import java.io.File
import kotlinx.coroutines.flow.flowOf

private const val AnimationAutoLimit = 8L shl 20
private const val VideoAutoLimit = 15L shl 20
private const val PhotoAutoLimit = 50L shl 20

/** Медиа внутри пузыря: фото/видео/GIF/стикер с превью или строка документа. */
@Composable
fun MessageMedia(
    media: MediaItem,
    viewModel: ChatViewModel,
    onOpenPhoto: (MediaItem) -> Unit,
    /** Плитка альбома: заполняет выданное место, без собственных размеров и скруглений. */
    tile: Boolean = false,
    /** Нажатие на ещё не купленное платное медиа: открывает подтверждение покупки. */
    onLockedClick: (() -> Unit)? = null,
    /** Показывать цену на плитке (в альбоме цена одна — на первой плитке). */
    showPaidPrice: Boolean = true,
    /** Время сообщения для кружка: в Telegram оно рисуется поверх видео, а не в пузыре. */
    timeLabel: String? = null,
    /** Состояние отправки/загрузки круглого видеосообщения: кольцо прогресса и повтор при ошибке. */
    sending: Boolean = false,
    failed: Boolean = false,
    canRetry: Boolean = false,
    sendError: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    // Платное медиа, которое ещё не куплено: файлов нет, показываем размытую заглушку с ценой.
    if (media.locked) {
        LockedPaidMedia(media, tile = tile, showPrice = showPaidPrice, onClick = onLockedClick)
        return
    }
    val context = LocalContext.current
    val full by remember(media.fileId) { viewModel.fileState(media.fileId) }.collectAsState(FileState())
    var viewer by remember { mutableStateOf(false) }
    var stickerSetOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pluginConfirm by remember { mutableStateOf(false) }
    var pluginPending by remember { mutableStateOf<PendingPlugin?>(null) }
    val isPlugin = media.kind == MediaKind.DOCUMENT && media.name.endsWith(".ygplugin", ignoreCase = true)
    // Установка читает файл TDLib прямо из его кэша: в память устройства (Загрузки и т. п.) ничего не сохраняется.
    fun installPlugin(file: File, allowSuspicious: Boolean) {
        scope.launch {
            val manager = (context.applicationContext as MaterialGramApp).container.plugins
            val result = withContext(Dispatchers.IO) { runCatching { manager.installFromZip(file, allowSuspicious) } }
            val err = result.exceptionOrNull()
            if (err is SuspiciousPluginException) {
                pluginPending = PendingPlugin(file, err.report)
                return@launch
            }
            result
                .onSuccess { Toast.makeText(context, tr("Плагин «{0}» установлен", it.manifest.name), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr("Ошибка плагина: {0}", it.message), Toast.LENGTH_LONG).show() }
        }
    }
    val onClick: () -> Unit = {
        val path = full.path
        val playable = ((media.kind == MediaKind.VIDEO || media.kind == MediaKind.ANIMATION) &&
                media.mimeType != "image/gif") || isInAppPlayable(media)
        when {
            media.kind == MediaKind.STICKER -> Unit
            // Фото открывается сразу: просмотрщик сам показывает превью и докачивает оригинал.
            media.kind == MediaKind.PHOTO -> onOpenPhoto(media)
            // Плагин (.ygplugin) ставим прямо в MaterialGram, не сохраняя файл на устройство.
            path != null && isPlugin -> pluginConfirm = true
            // APK (скачанный) отдаём системному установщику.
            path != null && media.kind == MediaKind.DOCUMENT && ApkInstaller.isApk(media.name, media.mimeType) ->
                ApkInstaller.install(context, path)
            path != null && playable -> viewer = true
            path != null -> scope.launch { openFile(context, path, media.mimeType) }
            full.active -> viewModel.pauseDownload(media.fileId)
            else -> viewModel.download(media.fileId, 16)
        }
    }
    when (media.kind) {
        MediaKind.DOCUMENT -> DocumentRow(media, full, onClick)
        MediaKind.VOICE -> VoiceNoteRow(media, viewModel, full)
        MediaKind.AUDIO -> AudioFileRow(media, full) { viewModel.download(media.fileId, 16) }
        MediaKind.VIDEO_NOTE -> VideoNoteView(
            media = media,
            viewModel = viewModel,
            full = full,
            timeLabel = timeLabel,
            sending = sending,
            failed = failed,
            canRetry = canRetry,
            sendError = sendError,
            onRetry = onRetry,
        )
        MediaKind.STICKER -> Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable { stickerSetOpen = true }) {
            StickerView(media, viewModel, full)
        }
        else -> VisualMedia(media, viewModel, full, onClick, tile)
    }
    val pluginPath = full.path
    if (pluginConfirm && pluginPath != null) {
        AlertDialog(
            onDismissRequest = { pluginConfirm = false },
            title = { Text("Установить плагин?") },
            text = { Text(tr("Файл «{0}» будет установлен прямо в MaterialGram, без сохранения в память устройства.", media.name)) },
            confirmButton = {
                TextButton(onClick = { pluginConfirm = false; installPlugin(File(pluginPath), false) }) { Text("Установить") }
            },
            dismissButton = { TextButton(onClick = { pluginConfirm = false }) { Text("Отмена") } },
        )
    }
    pluginPending?.let { p ->
        PluginScanDialog(
            p,
            onInstall = { pluginPending = null; installPlugin(p.file, true) },
            onCancel = { pluginPending = null }, // файл принадлежит TDLib, его не удаляем
        )
    }
    if (stickerSetOpen && media.stickerSetId != 0L) StickerSetSheet(media.stickerSetId, viewModel) { stickerSetOpen = false }
    val viewerPath = full.path
    if (viewer && viewerPath != null) {
        VideoViewerDialog(
            path = viewerPath,
            onDismiss = { viewer = false },
            // Кодек не поддержан встроенным плеером — отдаём файл внешнему приложению.
            onError = {
                viewer = false
                scope.launch { openFile(context, viewerPath, media.mimeType) }
            },
        )
    }
}

private val InAppVideoExt = setOf("mp4", "m4v", "mkv", "webm", "mov", "3gp", "ts")

/** Файл-документ, являющийся видео: его можно открыть встроенным видеоплеером (аудио отдаём внешнему плееру). */
internal fun isInAppPlayable(media: MediaItem): Boolean {
    if (media.kind != MediaKind.DOCUMENT) return false
    val mime = media.mimeType.lowercase()
    val ext = media.name.substringAfterLast('.', "").lowercase()
    return mime.startsWith("video/") || ext in InAppVideoExt
}

/** Заглушка платного медиа: размытое превью, замок и цена в звёздах. */
@Composable
private fun LockedPaidMedia(
    media: MediaItem,
    tile: Boolean,
    showPrice: Boolean,
    onClick: (() -> Unit)?,
) {
    val lowTier = app.materialgram.core.ui.rememberDeviceTier() == app.materialgram.core.ui.DeviceTier.Low
    val mini = rememberMiniThumb(media.miniThumb)
    val ratio = if (media.width > 0 && media.height > 0) {
        (media.width.toFloat() / media.height).coerceIn(0.6f, 1.8f)
    } else 1f
    val shape = if (tile) RectangleShape else RoundedCornerShape(16.dp)
    Box(
        Modifier
            .let { if (tile) it.fillMaxSize() else it.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(ratio) }
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        mini?.let { Image(it, null, Modifier.fillMaxSize().then(if (lowTier) Modifier else Modifier.blur(24.dp)), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (tile) 0.42f else 0.35f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = if (onClick != null) tr("Купить платное медиа") else tr("Платное медиа"),
                tint = Color.White,
                modifier = Modifier.size(if (tile) 20.dp else 28.dp),
            )
            if (showPrice) {
                Spacer(Modifier.height(if (tile) 4.dp else 6.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = if (tile) 8.dp else 12.dp, vertical = if (tile) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(if (tile) 13.dp else 16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        formatStars(media.paidStars),
                        color = Color.White,
                        style = if (tile) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (!tile) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (media.kind == MediaKind.VIDEO) "Платное видео" else "Платное фото",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Подтверждение покупки платного медиа за звёзды Telegram. */
@Composable
fun PaidMediaPurchaseDialog(
    media: MediaItem,
    buying: Boolean,
    error: String?,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isVideo = media.kind == MediaKind.VIDEO
    AlertDialog(
        onDismissRequest = { if (!buying) onDismiss() },
        icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        title = { Text(if (isVideo) "Платное видео" else "Платное фото") },
        text = {
            Column {
                Text("Доступ откроется после оплаты. Звёзды спишутся с баланса Telegram.")
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Стоимость: ${formatStars(media.paidStars)} ⭐", style = MaterialTheme.typography.titleMedium)
                }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onBuy, enabled = !buying) {
                if (buying) {
                    LoadingIndicator(Modifier.size(18.dp))
                } else {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (media.paidStars > 0) "Купить за ${formatStars(media.paidStars)} ⭐" else "Купить")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !buying) { Text("Отмена") }
        },
    )
}

@Composable
private fun StickerView(media: MediaItem, viewModel: ChatViewModel, full: FileState) {
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.fileId) { viewModel.download(media.fileId, 16) }
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.takeIf { it != media.fileId }?.let { viewModel.download(it, 16) }
    }
    val ratio = if (media.width > 0 && media.height > 0) {
        (media.width.toFloat() / media.height).coerceIn(0.5f, 2f)
    } else 1f
    val path = full.path
    val isTgs = media.mimeType == "application/x-tgsticker"
    val isWebm = media.mimeType == "video/webm"
    val previewBitmap = rememberFileBitmap(preview.path, 384)
    val staticBitmap = if (!isTgs && !isWebm) rememberFileBitmap(path, 384) else null
    val lowTier = app.materialgram.core.ui.rememberDeviceTier() == app.materialgram.core.ui.DeviceTier.Low

    Box(Modifier.width(192.dp).aspectRatio(ratio), contentAlignment = Alignment.Center) {
        val fallback = staticBitmap ?: previewBitmap
        when {
            path != null && isTgs && !lowTier -> {
                fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                TgsSticker(path, Modifier.fillMaxSize())
            }
            path != null && isWebm && !lowTier -> {
                fallback?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                LoopingVideo(path, Modifier.fillMaxSize(), crop = false)
            }
            fallback != null -> Image(fallback, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else -> LoadingIndicator(Modifier.size(24.dp))
        }
    }
}

@Composable
private fun VisualMedia(media: MediaItem, viewModel: ChatViewModel, full: FileState, onClick: () -> Unit, tile: Boolean = false) {
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let(viewModel::fileState) ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(media.previewFileId) {
        media.previewFileId?.let { viewModel.download(it, 16) }
    }
    // Фото и небольшие видео/анимации скачиваются сами, без нажатия.
    val autoLoad = when (media.kind) {
        MediaKind.PHOTO -> media.size <= PhotoAutoLimit
        MediaKind.ANIMATION -> media.size in 1..AnimationAutoLimit
        MediaKind.VIDEO -> media.size in 1..VideoAutoLimit
        else -> false
    }
    LaunchedEffect(media.fileId) {
        if (autoLoad) viewModel.autoDownload(media.fileId, 8, media.size)
    }
    val mini = rememberMiniThumb(media.miniThumb)
    val previewBitmap = rememberFileBitmap(preview.path, 640)
    val ratio = if (media.width > 0 && media.height > 0) {
        (media.width.toFloat() / media.height).coerceIn(0.6f, 1.8f)
    } else 1f
    val animPath = full.path.takeIf { media.kind == MediaKind.ANIMATION && media.mimeType != "image/gif" }
    val isGif = media.kind == MediaKind.ANIMATION && media.mimeType == "image/gif"
    val lowTierGif = app.materialgram.core.ui.rememberDeviceTier() == app.materialgram.core.ui.DeviceTier.Low
    // На слабом железе GIF показываем статичным первым кадром, на остальных — анимированным.
    val gifBitmap = if (isGif && lowTierGif) rememberFileBitmap(full.path, 640) else null
    val gifPath = full.path.takeIf { isGif && !lowTierGif }
    // Пока полный файл не скачан, превью размыто. На слабом железе вместо blur показываем только крошечную миниатюру:
    // растянутая, она и так выглядит размытой.
    // Если медиа грузится само и превью уже есть — показываем его чётко, без размытия и значка загрузки.
    val blurred = full.path == null && !(autoLoad && previewBitmap != null)
    val lowTier = app.materialgram.core.ui.rememberDeviceTier() == app.materialgram.core.ui.DeviceTier.Low
    val blurMod = if (blurred && !lowTier) Modifier.blur(24.dp) else Modifier
    // Отправка своего файла: сразу видно, сколько уже ушло, а не только «часики» у сообщения.
    val uploading = full.uploading && (full.total <= 0 || full.uploaded < full.total)
    // Автозагрузка с готовым превью: прогресс в углу, чтобы было понятно, что картинка ещё догружается.
    val quietlyDownloading = !uploading && full.active && full.path == null && !blurred

    Box(
        (if (tile) Modifier.fillMaxSize() else Modifier.widthIn(min = 190.dp, max = 316.dp).fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(16.dp)))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        mini?.let {
            Image(it, null, Modifier.fillMaxSize().then(blurMod), contentScale = ContentScale.Crop)
        }
        if (!(blurred && lowTier)) {
            previewBitmap?.let {
                Image(it, null, Modifier.fillMaxSize().then(blurMod), contentScale = ContentScale.Crop)
            }
        }
        gifBitmap?.let {
            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (gifPath != null) AnimatedGif(gifPath, Modifier.fillMaxSize())
        if (animPath != null) {
            LoopingVideo(animPath, Modifier.fillMaxSize())
        }
        if (uploading) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.52f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularWavyProgressIndicator(
                    progress = { if (full.total > 0) (full.uploaded.toFloat() / full.total).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.size(46.dp),
                    color = Color.White,
                )
                Icon(Icons.Filled.Upload, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        } else if (blurred) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                if (full.active || full.partial) {
                    DownloadControl(full, Color.White, 36.dp)
                } else {
                    Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        } else if (media.kind != MediaKind.PHOTO && animPath == null && gifBitmap == null && gifPath == null) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                if (full.active) {
                    DownloadProgress(full, Modifier.size(36.dp), Color.White)
                } else {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
        if (quietlyDownloading) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularWavyProgressIndicator(
                    progress = { if (full.total > 0) (full.downloaded.toFloat() / full.total).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun DocumentRow(media: MediaItem, full: FileState, onClick: () -> Unit) {
    val context = LocalContext.current
    val sending = full.uploading
    val loading = full.active || full.partial
    Row(
        Modifier
            .widthIn(max = 260.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            when {
                // Отправка: волнистое кольцо вокруг кружка показывает, сколько уже ушло.
                sending -> {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        CircularWavyProgressIndicator(
                            progress = { if (full.total > 0) full.uploaded.toFloat() / full.total else 0f },
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Icon(Icons.Filled.Upload, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                loading -> DownloadControl(full, MaterialTheme.colorScheme.onPrimary, 40.dp)
                full.path != null -> Icon(Icons.Filled.Description, null, tint = MaterialTheme.colorScheme.onPrimary)
                else -> Icon(Icons.Filled.Download, null, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        val subColor = LocalContentColor.current.copy(alpha = 0.72f)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                media.name.ifEmpty { media.kind.label },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = if (sending || loading) {
                val done = if (sending) full.uploaded else full.downloaded
                val total = if (full.total > 0) full.total else media.size
                val left = (total - done).coerceAtLeast(0L)
                tr("{0} · осталось {1}", Formatter.formatShortFileSize(context, done), Formatter.formatShortFileSize(context, left))
            } else {
                Formatter.formatShortFileSize(context, media.size)
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Файл скачан не до конца (загрузка на паузе). */
private val FileState.partial get() = path == null && downloaded > 0 && total > 0

/** Кольцо прогресса: во время загрузки внутри «пауза», на паузе — «скачать» (тап продолжает). */
@Composable
private fun DownloadControl(state: FileState, color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        DownloadProgress(state, Modifier.fillMaxSize(), color)
        Icon(
            if (state.active) Icons.Filled.Pause else Icons.Filled.Download,
            contentDescription = if (state.active) "Приостановить" else "Продолжить",
            tint = color,
            modifier = Modifier.size(size / 2),
        )
    }
}

@Composable
private fun DownloadProgress(state: FileState, modifier: Modifier, color: Color) {
    if (state.total > 0) {
        CircularWavyProgressIndicator(
            progress = { (state.downloaded.toFloat() / state.total).coerceIn(0f, 1f) },
            modifier = modifier,
            color = color,
        )
    } else {
        LoadingIndicator(modifier = modifier, color = color)
    }
}

/**
 * Открывает файл внешним приложением. FileProvider отдаёт только cache/shared,
 * поэтому файл TDLib сначала копируется туда (SharedFiles), а уже копия уходит по content://.
 */
internal suspend fun openFile(context: Context, path: String, mimeType: String) {
    try {
        val uri = SharedFiles.uri(context, File(path))
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeType.ifEmpty { "*/*" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, tr("Нет приложения для открытия файла"), Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, tr("Не удалось открыть файл"), Toast.LENGTH_SHORT).show()
    }
}

/** Анимированный GIF/WebP через ImageDecoder: декодируем асинхронно на IO в размер пузыря без фризов прокрутки. */
@Composable
private fun AnimatedGif(path: String, modifier: Modifier = Modifier) {
    val drawable by produceState<android.graphics.drawable.Drawable?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val source = ImageDecoder.createSource(File(path))
                ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val side = maxOf(info.size.width, info.size.height)
                    if (side > 640) {
                        val k = 640f / side
                        decoder.setTargetSize(
                            (info.size.width * k).toInt().coerceAtLeast(1),
                            (info.size.height * k).toInt().coerceAtLeast(1),
                        )
                    }
                }
            }.getOrNull()
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
        update = { view ->
            val current = drawable
            if (view.tag !== current) {
                (view.drawable as? AnimatedImageDrawable)?.stop()
                view.tag = current
                view.setImageDrawable(current)
                (current as? AnimatedImageDrawable)?.apply {
                    repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    start()
                }
            }
        },
        onRelease = { view ->
            (view.drawable as? AnimatedImageDrawable)?.stop()
            view.setImageDrawable(null)
            view.tag = null
        },
    )
}