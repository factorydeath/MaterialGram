package app.yougram.core.ui.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val cache = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 6 / 1024).toInt()).coerceIn(8 * 1024, 96 * 1024),
) {
    override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
}

private fun decode(path: String, maxSide: Int): Bitmap? {
    val key = "$maxSide:$path"
    cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        val raw = BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: return@runCatching null
        val oriented = applyExifOrientation(path, raw)
        cache.put(key, oriented)
        oriented
    }.getOrNull()
}

private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
    val rotation = runCatching {
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
    if (rotation == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(rotation) }
    return runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

/** Прогревает кэш декодированных картинок/аватарок в фоне, чтобы при прокрутке не было пустых кадров. */
suspend fun preloadBitmap(path: String?, maxSide: Int) {
    if (path.isNullOrEmpty()) return
    val key = "$maxSide:$path"
    if (cache.get(key) != null) return
    withContext(Dispatchers.IO) { decode(path, maxSide) }
}

/** Декодирует картинку из файла с уменьшением до maxSide и кэширует результат. */
@Composable
fun rememberFileBitmap(path: String?, maxSide: Int): ImageBitmap? {
    // Уже декодированное берём из кэша сразу, без пустого кадра при прокрутке туда-обратно.
    val bitmap by produceState<ImageBitmap?>(
        initialValue = path?.let { cache.get("$maxSide:$it")?.takeIf { b -> !b.isRecycled }?.asImageBitmap() },
        path, maxSide,
    ) {
        if (path == null) { value = null; return@produceState }
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) { decode(path, maxSide)?.asImageBitmap() }
    }
    return bitmap
}