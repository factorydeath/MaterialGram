package app.materialgram.feature.settings.player

import androidx.core.net.toUri

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialgram.core.ui.component.rememberFileBitmap
import app.materialgram.core.ui.component.rememberMiniThumb
import app.materialgram.feature.chat.data.FileState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

/** Кэш встроенных обложек файлов с устройства (null в карте не хранится — промахи помним отдельно). */
internal object EmbeddedCovers {
    // Обложки из тегов бывают крупными, поэтому ограничиваем кэш памятью, а не числом записей.
    private val cache = object : android.util.LruCache<String, ImageBitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }
    private const val MAX_MISSES = 500
    private val misses = LinkedHashSet<String>()

    fun evict(uri: String) {
        cache.remove(uri)
        synchronized(misses) { misses.remove(uri) }
    }

    fun clear() {
        cache.evictAll()
        synchronized(misses) { misses.clear() }
    }

    fun load(context: Context, uri: String): ImageBitmap? {
        cache.get(uri)?.let { return it }
        if (synchronized(misses) { uri in misses }) return null
        val bmp = runCatching {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, uri.toUri())
                val bytes = r.embeddedPicture ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val opts = BitmapFactory.Options().apply {
                    var s = 1
                    while (bounds.outWidth / (s * 2) >= 1024) s *= 2
                    inSampleSize = s
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            } finally {
                r.release()
            }
        }.getOrNull()
        if (bmp != null) {
            cache.put(uri, bmp)
        } else {
            synchronized(misses) {
                if (misses.size >= MAX_MISSES) misses.iterator().apply { if (hasNext()) { next(); remove() } }
                misses.add(uri)
            }
        }
        return bmp
    }
}

/**
 * Обложка трека. Telegram: файл обложки, пока он качается — крошечная заглушка.
 * Устройство: встроенная в теги картинка. Без обложки — значок ноты.
 */
@Composable
fun TrackCover(track: MusicTrack?, modifier: Modifier, shape: Shape, iconSize: Dp = 28.dp) {
    val context = LocalContext.current
    val coverId = track?.coverFileId
    val state by remember(coverId) {
        coverId?.let { MusicPlayer.fileState(it) } ?: flowOf(FileState())
    }.collectAsState(FileState())
    LaunchedEffect(coverId, state.path) {
        if (coverId != null && state.path == null && !state.active) MusicPlayer.download(coverId)
    }
    // Telegram-файл идёт через общий LRU-кэш картинок; встроенная обложка и миниатюра — свои источники.
    val fileBitmap = rememberFileBitmap(state.path, 512)
    val embedded by produceState<ImageBitmap?>(null, track?.uri) {
        val uri = track?.uri
        value = if (uri == null) null else withContext(Dispatchers.IO) { EmbeddedCovers.load(context, uri) }
    }
    val mini = rememberMiniThumb(track?.miniThumb)
    val bitmap = when {
        track == null -> null
        track.uri != null -> embedded ?: mini
        else -> fileBitmap ?: mini
    }
    Box(
        modifier.clip(shape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                Icons.Filled.MusicNote, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
