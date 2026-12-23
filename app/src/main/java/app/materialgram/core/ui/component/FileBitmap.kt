package app.materialgram.core.ui.component

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Сторона, под которую грузятся аватарки; предзагрузка обязана использовать то же значение. */
const val AvatarBitmapSide = 192

/** Миниатюры TDLib крошечные; ограничение защищает от неожиданно больших превью. */
private const val MiniThumbMaxSide = 256

/**
 * Общий LRU-кэш декодированных картинок. Размер считается в килобайтах и ограничен
 * долей кучи процесса (8–96 МБ), поэтому кэш не может вытеснить собой остальное приложение.
 * Ключ включает целевой размер: одна и та же картинка для аватарки и полноэкранного просмотра
 * хранится отдельно.
 */
private val cache = object : LruCache<String, Bitmap>(
    ((Runtime.getRuntime().maxMemory() / 6 / 1024).toInt()).coerceIn(8 * 1024, 96 * 1024),
) {
    override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
}

/**
 * Полосатые мьютексы для дедупликации декодирования. Фиксированное количество полос
 * не даёт служебной карте расти при прокрутке, а разные файлы декодируются параллельно.
 */
private val decodeLocks = Array(32) { Mutex() }

private fun lockFor(key: String): Mutex = decodeLocks[(key.hashCode() and Int.MAX_VALUE) % decodeLocks.size]

private fun cached(key: String): Bitmap? = cache.get(key)?.takeIf { !it.isRecycled }

private fun decodeFileUncached(path: String, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val raw = BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply {
            inSampleSize = bitmapSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        },
    ) ?: return null
    return applyExifOrientation(path, raw)
}

private suspend fun decodeFile(path: String, maxSide: Int): Bitmap? {
    val key = "$maxSide:$path"
    cached(key)?.let { return it }
    return withContext(Dispatchers.IO) {
        // Блокировка по пути, а не по ключу: не декодируем один файл в двух размерах одновременно.
        lockFor(path).withLock {
            cached(key)?.let { return@withLock it }
            val bitmap = runCatching { decodeFileUncached(path, maxSide) }.getOrNull() ?: return@withLock null
            cache.put(key, bitmap)
            bitmap
        }
    }
}

private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    val oriented = runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrNull() ?: return bitmap
    if (oriented !== bitmap) bitmap.recycle()
    return oriented
}

private fun miniThumbKey(bytes: ByteArray): String = "thumb:${bytes.size}:${bytes.contentHashCode()}"

private fun decodeMiniThumbUncached(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply {
            inSampleSize = bitmapSampleSize(bounds.outWidth, bounds.outHeight, MiniThumbMaxSide)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        },
    )
}

private suspend fun decodeMiniThumb(bytes: ByteArray): Bitmap? {
    val key = miniThumbKey(bytes)
    cached(key)?.let { return it }
    return withContext(Dispatchers.IO) {
        lockFor(key).withLock {
            cached(key)?.let { return@withLock it }
            val bitmap = runCatching { decodeMiniThumbUncached(bytes) }.getOrNull() ?: return@withLock null
            cache.put(key, bitmap)
            bitmap
        }
    }
}

/** Прогревает кэш декодированных картинок/аватарок в фоне, чтобы при прокрутке не было пустых кадров. */
suspend fun preloadBitmap(path: String?, maxSide: Int) {
    if (path.isNullOrEmpty()) return
    if (cached("$maxSide:$path") != null) return
    decodeFile(path, maxSide)
}

/**
 * Освобождает кэш под давлением памяти. Битмапы, уже показанные на экране, не перерабатываются:
 * LruCache лишь перестаёт их удерживать, а Compose продолжает ссылаться на них до перерисовки.
 * На API < 34 система ещё присылает уровни COMPLETE/MODERATE/RUNNING_*, на новых остаются
 * UI_HIDDEN/BACKGROUND — оба набора обрабатываем, поэтому старые константы здесь уместны.
 */
@Suppress("DEPRECATION")
fun trimBitmapCache(level: Int) {
    when (level) {
        ComponentCallbacks2.TRIM_MEMORY_COMPLETE,
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> cache.evictAll()

        ComponentCallbacks2.TRIM_MEMORY_MODERATE,
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> cache.trimToSize(cache.maxSize() / 2)

        ComponentCallbacks2.TRIM_MEMORY_BACKGROUND,
        ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN,
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> cache.trimToSize(cache.maxSize() * 3 / 4)

        else -> Unit
    }
}

/** Декодирует картинку из файла с уменьшением до maxSide и кэширует результат. */
@Composable
fun rememberFileBitmap(path: String?, maxSide: Int): ImageBitmap? {
    // Уже декодированное берём из кэша сразу, без пустого кадра при прокрутке туда-обратно.
    val bitmap by produceState<ImageBitmap?>(
        initialValue = path?.let { cached("$maxSide:$it")?.asImageBitmap() },
        path, maxSide,
    ) {
        if (path == null) {
            value = null
            return@produceState
        }
        // Состояние produceState переживает смену ключа: в value может лежать картинка прошлого пути,
        // поэтому всегда берём свою (из кэша — сразу, без перехода в фон).
        value = decodeFile(path, maxSide)?.asImageBitmap()
    }
    return bitmap
}

/**
 * Миниатюра из байтов TDLib (превью до загрузки файла). Декодирование идёт в фоне и кэшируется
 * по содержимому, поэтому при пересоздании списка одна и та же миниатюра не декодируется снова.
 */
@Composable
fun rememberMiniThumb(bytes: ByteArray?): ImageBitmap? {
    val key = bytes?.let(::miniThumbKey)
    val bitmap by produceState<ImageBitmap?>(
        initialValue = key?.let { cached(it)?.asImageBitmap() },
        key,
    ) {
        if (bytes == null) {
            value = null
            return@produceState
        }
        value = decodeMiniThumb(bytes)?.asImageBitmap()
    }
    return bitmap
}
