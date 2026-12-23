package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.dialogFadeIn
import app.materialgram.core.ui.component.DialogActionButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import app.materialgram.core.i18n.tr
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import app.materialgram.core.ui.component.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.materialgram.core.ui.component.rememberFileBitmap
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import app.materialgram.core.settings.GlassSettings
import app.materialgram.core.ui.glass.SystemBarsGlass
import app.materialgram.core.ui.glass.backdropSource
import app.materialgram.core.ui.glass.glass
import app.materialgram.core.ui.glass.rememberBackdropState
import app.materialgram.feature.chat.data.FileState
import app.materialgram.feature.chat.data.MediaItem
import kotlinx.coroutines.flow.flowOf

private val ViewerGlass = GlassSettings(blurRadius = 28f, opacity = 0.35f)

/**
 * Полноэкранный просмотр фото чата: листание влево-вправо между всеми загруженными фото,
 * счётчик «N из M», зум щипком и двойным тапом (в приближении листание отключается, жест двигает картинку).
 */
@Composable
fun PhotoViewer(
    items: List<MediaItem>,
    startIndex: Int,
    viewModel: ChatViewModel,
    onDismiss: () -> Unit,
    tapEdgesToFlip: Boolean = true,
) = PhotoViewer(
    items = items,
    startIndex = startIndex,
    fileState = { viewModel.fileState(it) },
    download = { id, priority -> viewModel.download(id, priority) },
    onDismiss = onDismiss,
    tapEdgesToFlip = tapEdgesToFlip,
)

/** Версия просмотрщика без привязки к ChatViewModel: источник файлов передаётся лямбдами. */
@Composable
fun PhotoViewer(
    items: List<MediaItem>,
    startIndex: Int,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<FileState>,
    download: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    /** Показывать кнопку «Скачать» (сохраняет текущее фото в галерею). */
    allowSave: Boolean = false,
    /** Если задан — в просмотрщике есть кнопка «Удалить» для текущего фото (своя аватарка). */
    onDelete: ((MediaItem) -> Unit)? = null,
    tapEdgesToFlip: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeStart = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart) { items.size }
    var zoomed by remember { mutableStateOf(false) }
    val backdrop = rememberBackdropState()
    LaunchedEffect(pagerState.currentPage) { zoomed = false }
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        app.materialgram.core.ui.component.AppDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(tr("Удалить аватарку?")) },
            text = { Text(tr("Это фото будет удалено из вашего профиля.")) },
            confirmButton = {
                DialogActionButton(text = tr("Удалить"), onClick = {
                    confirmDelete = false
                    items.getOrNull(pagerState.currentPage)?.let { onDelete?.invoke(it) }
                })
            },
            dismissButton = {
                DialogActionButton(text = tr("Отмена"), onClick = { confirmDelete = false }, primary = false)
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = onDismiss)
        app.materialgram.core.ui.SecureWindowEffect()
        SystemBarsGlass(Modifier.fillMaxSize().dialogFadeIn(), background = Color.Black) {
            // Источник для размытия: только фото, без счётчика и кнопки.
            Box(Modifier.fillMaxSize().backdropSource(backdrop)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !zoomed,
                    beyondViewportPageCount = 1,
                    key = { "${items[it].fileId}_$it" },
                ) { page ->
                    ZoomablePhoto(
                        media = items[page],
                        fileState = fileState,
                        download = download,
                        isCurrent = page == pagerState.currentPage,
                        onZoomChange = { if (page == pagerState.currentPage) zoomed = it },
                        onDismiss = onDismiss,
                        onTapEdge = if (tapEdgesToFlip && items.size > 1) { dir ->
                            val target = page + dir
                            if (target in items.indices) scope.launch { pagerState.animateScrollToPage(target) }
                        } else null,
                    )
                }
            }
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 6.dp, start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .glass(backdrop, ViewerGlass, CircleShape, Color.Black)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, contentDescription = tr("Закрыть"), tint = Color.White)
                }
                if (items.size > 1) {
                    Box(Modifier.glass(backdrop, ViewerGlass, CircleShape, Color.Black)) {
                        Text(
                            tr("{0} из {1}", pagerState.currentPage + 1, items.size),
                            color = Color.White,
                            maxLines = 1,
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onDelete != null) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .glass(backdrop, ViewerGlass, CircleShape, Color.Black)
                                .clickable { confirmDelete = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = tr("Удалить"), tint = Color.White)
                        }
                    }
                    if (allowSave) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .glass(backdrop, ViewerGlass, CircleShape, Color.Black)
                                .clickable {
                                    val media = items.getOrNull(pagerState.currentPage) ?: return@clickable
                                    scope.launch {
                                        val path = fileState(media.fileId).first().path
                                        if (path == null) {
                                            download(media.fileId, 32)
                                            Toast.makeText(context, tr("Фото ещё загружается, попробуйте позже"), Toast.LENGTH_SHORT).show()
                                        } else {
                                            val ok = saveToGallery(context, path, media.name, media.mimeType, media.kind)
                                            Toast.makeText(context, if (ok) tr("Сохранено в галерею") else tr("Не удалось сохранить"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = tr("Скачать"), tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** Одна страница просмотра: превью, пока грузится оригинал; зум и перетаскивание. */
@Composable
private fun ZoomablePhoto(
    media: MediaItem,
    fileState: (Int) -> kotlinx.coroutines.flow.Flow<FileState>,
    download: (Int, Int) -> Unit,
    isCurrent: Boolean,
    onZoomChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onTapEdge: ((Int) -> Unit)? = null,
) {
    val full by remember(media.fileId) { fileState(media.fileId) }.collectAsState(FileState())
    val preview by remember(media.previewFileId) {
        media.previewFileId?.let { fileState(it) } ?: flowOf(FileState())
    }.collectAsState(FileState())
    // Соседние страницы подгружаем с меньшим приоритетом, чтобы листание не ждало загрузки.
    LaunchedEffect(media.fileId, isCurrent) { download(media.fileId, if (isCurrent) 32 else 16) }
    LaunchedEffect(media.previewFileId) { media.previewFileId?.let { download(it, 24) } }

    val fullBitmap = rememberFileBitmap(full.path, 2048)
    val previewBitmap = rememberFileBitmap(preview.path, 1024)
    val bitmap = fullBitmap ?: previewBitmap

    var scale by remember(media.fileId) { mutableFloatStateOf(1f) }
    var offset by remember(media.fileId) { mutableStateOf(Offset.Zero) }
    var dismissDragY by remember(media.fileId) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            scale = 1f
            offset = Offset.Zero
            dismissDragY = 0f
        }
    }
    LaunchedEffect(scale, isCurrent) {
        if (isCurrent) onZoomChange(scale > 1.02f)
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(media.fileId) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (scale <= 1.02f && kotlin.math.abs(dismissDragY) > 180f) {
                            onDismiss()
                        } else {
                            scope.launch {
                                Animatable(dismissDragY).animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                                ) { dismissDragY = value }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            Animatable(dismissDragY).animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                            ) { dismissDragY = value }
                        }
                    },
                ) { change, dragAmount ->
                    if (scale <= 1.02f) {
                        dismissDragY += dragAmount
                        change.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(media.fileId) {
                        // Один палец при масштабе 1 не перехватываем по горизонтали: это жест листания пейджера.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val multiTouch = event.changes.count { c -> c.pressed } > 1
                                if (multiTouch || scale > 1.02f) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    scale = (scale * zoom).coerceIn(1f, 6f)
                                    val maxX = size.width * (scale - 1f) / 2f
                                    val maxY = size.height * (scale - 1f) / 2f
                                    offset = if (scale <= 1.02f) Offset.Zero else Offset(
                                        (offset.x + pan.x).coerceIn(-maxX, maxX),
                                        (offset.y + pan.y).coerceIn(-maxY, maxY),
                                    )
                                    event.changes.forEach { c -> if (c.positionChanged()) c.consume() }
                                }
                            } while (event.changes.any { c -> c.pressed })
                            if (scale <= 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        }
                    }
                    .pointerInput(media.fileId, onTapEdge) {
                        detectTapGestures(
                            onTap = { pos ->
                                if (scale <= 1.02f && onTapEdge != null) {
                                    when {
                                        pos.x < size.width * 0.25f -> onTapEdge(-1)
                                        pos.x > size.width * 0.75f -> onTapEdge(1)
                                    }
                                }
                            },
                            onDoubleTap = {
                                scope.launch {
                                    if (scale > 1.02f) {
                                        Animatable(scale).animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                        ) { scale = value }
                                        Animatable(offset, Offset.VectorConverter).animateTo(
                                            targetValue = Offset.Zero,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                        ) { offset = value }
                                    } else {
                                        Animatable(scale).animateTo(
                                            targetValue = 2.5f,
                                            animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                                        ) { scale = value }
                                    }
                                }
                            },
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y + dismissDragY
                        if (dismissDragY != 0f) {
                            alpha = (1f - kotlin.math.abs(dismissDragY) / 700f).coerceIn(0.4f, 1f)
                        }
                    },
            )
        }
        if (fullBitmap == null && isCurrent) {
            LoadingIndicator(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                    .size(32.dp),
                color = Color.White,
            )
        }
    }
}
