package app.materialgram.core.ui.wallpaper

import androidx.core.content.edit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

enum class WallpaperKind { None, Preset, Pattern, Photo }

enum class WallpaperPattern(val title: String) {
    Doodle("Микс"),
    Dots("Круги"),
    Grid("Квадраты"),
    Diagonal("Капсулы"),
    Waves("Цветы"),
    Triangles("Треугольники"),
    Stars("Искры"),
    Hearts("Сердечки"),
    Rings("Печенье"),
    Crosses("Клевер"),
    Hex("Соты"),
    Mosaic("Мозаика"),
    Bricks("Кирпичи"),
    Plaid("Клетка"),
    Stripes("Полосы"),
    Scales("Чешуя"),
    Bubbles("Пузыри"),
    Confetti("Конфетти"),
    Petals("Лепестки"),
    Gems("Кристаллы"),
    Zigzag("Зигзаги"),
    Checker("Шахматы"),
    Bursts("Взрывы"),
}

enum class GradientType(val title: String) { Linear("Линейный"), Radial("Радиальный"), Sweep("Конусный") }

const val CustomPresetId = "custom"

data class WallpaperConfig(
    val kind: WallpaperKind = WallpaperKind.None,
    /** Базовые цвета: для пресета — сам фон, для узора — подложка. */
    val presetId: String = "midnight",
    val pattern: WallpaperPattern = WallpaperPattern.Doodle,
    val patternIntensity: Float = 0.14f,
    /** Метка версии файла фото (меняется при каждой замене, сбрасывает кэш). */
    val photoStamp: Long = 0L,
    val photoDim: Float = 0.25f,
    /** Размытие фото в dp, 0..24. */
    val photoBlur: Float = 0f,
    /** Свои цвета (ARGB) для presetId == "custom": 2–5 точек градиента, одна — сплошной цвет. */
    val customColors: List<Int> = listOf(0xFF1D4E89.toInt(), 0xFF2A9D8F.toInt()),
    val gradientType: GradientType = GradientType.Linear,
    /** Угол линейного градиента / поворот конусного, градусы. */
    val gradientAngle: Float = 135f,
    /** Насыщенность обоев (1 = как есть, 0 = серый, >1 ярче). */
    val saturation: Float = 1f,
    /** Яркость обоев (1 = как есть, 0 = чёрный, >1 светлее). */
    val brightness: Float = 1f,
    /** Масштаб фото-обоев (1 = вписано, >1 крупнее). */
    val photoScale: Float = 1f,
    /** Смещение фото по X в долях размера, -1..1. */
    val photoOffsetX: Float = 0f,
    /** Смещение фото по Y в долях размера, -1..1. */
    val photoOffsetY: Float = 0f,
)

/** Область обоев: отдельно для всего приложения и для чата. */
enum class WallpaperScope { App, Chat }

/** Хранилище обоев (SharedPreferences + файлы фото во внутренней папке). Один экземпляр на приложение. */
class WallpaperStore private constructor(private val appContext: Context) {
    private val prefs = appContext.getSharedPreferences("materialgram_wallpaper", Context.MODE_PRIVATE)

    // Ключи обоев чата — без префикса (как в прежних версиях), обоев приложения — с "app_".
    private val _config = MutableStateFlow(load(prefix = ""))
    /** Обои чата. */
    val config: StateFlow<WallpaperConfig> = _config

    private val _appConfig = MutableStateFlow(load(prefix = AppPrefix))
    /** Обои всего приложения (за списком чатов, настройками и остальными экранами). */
    val appConfig: StateFlow<WallpaperConfig> = _appConfig

    private val _adaptAccent = MutableStateFlow(prefs.getBoolean("adapt_accent", false))
    /** Подстраивать акцентный цвет интерфейса под оттенок обоев. */
    val adaptAccent: StateFlow<Boolean> = _adaptAccent

    fun setAdaptAccent(value: Boolean) {
        _adaptAccent.value = value
        prefs.edit { putBoolean("adapt_accent", value) }
    }

    fun config(scope: WallpaperScope): StateFlow<WallpaperConfig> = if (scope == WallpaperScope.App) appConfig else config

    /** Фото обоев чата. */
    val photoFile: File get() = photoFile(WallpaperScope.Chat)

    fun photoFile(scope: WallpaperScope): File =
        File(appContext.filesDir, if (scope == WallpaperScope.App) "wallpaper_photo_app.jpg" else "wallpaper_photo.jpg")

    private fun load(prefix: String): WallpaperConfig {
        val d = WallpaperConfig()
        return WallpaperConfig(
            kind = runCatching { WallpaperKind.valueOf(prefs.getString(prefix + "kind", null) ?: "") }.getOrDefault(d.kind),
            presetId = prefs.getString(prefix + "preset", d.presetId) ?: d.presetId,
            pattern = runCatching { WallpaperPattern.valueOf(prefs.getString(prefix + "pattern", null) ?: "") }.getOrDefault(d.pattern),
            patternIntensity = prefs.getFloat(prefix + "intensity", d.patternIntensity),
            photoStamp = prefs.getLong(prefix + "stamp", 0L),
            photoDim = prefs.getFloat(prefix + "dim", d.photoDim),
            photoBlur = prefs.getFloat(prefix + "blur", d.photoBlur),
            customColors = prefs.getString(prefix + "customColors", null)
                ?.split(",")?.mapNotNull { it.toLongOrNull(16)?.toInt() }?.takeIf { it.isNotEmpty() } ?: d.customColors,
            gradientType = runCatching { GradientType.valueOf(prefs.getString(prefix + "gradType", null) ?: "") }.getOrDefault(d.gradientType),
            gradientAngle = prefs.getFloat(prefix + "gradAngle", d.gradientAngle),
            saturation = prefs.getFloat(prefix + "saturation", d.saturation),
            brightness = prefs.getFloat(prefix + "brightness", d.brightness),
            photoScale = prefs.getFloat(prefix + "photoScale", d.photoScale),
            photoOffsetX = prefs.getFloat(prefix + "photoOffsetX", d.photoOffsetX),
            photoOffsetY = prefs.getFloat(prefix + "photoOffsetY", d.photoOffsetY),
        )
    }

    /** Обновляет обои чата. */
    fun update(transform: (WallpaperConfig) -> WallpaperConfig) = update(WallpaperScope.Chat, transform)

    /** Обновляет обои выбранной области. */
    fun update(scope: WallpaperScope, transform: (WallpaperConfig) -> WallpaperConfig) {
        val flow = if (scope == WallpaperScope.App) _appConfig else _config
        val next = transform(flow.value)
        flow.value = next
        persist(if (scope == WallpaperScope.App) AppPrefix else "", next)
    }

    private fun persist(prefix: String, next: WallpaperConfig) {
        prefs.edit(false) {
            putString(prefix + "kind", next.kind.name)
            putString(prefix + "preset", next.presetId)
            putString(prefix + "pattern", next.pattern.name)
            putFloat(prefix + "intensity", next.patternIntensity)
            putLong(prefix + "stamp", next.photoStamp)
            putFloat(prefix + "dim", next.photoDim)
            putFloat(prefix + "blur", next.photoBlur)
            putString(prefix + "customColors", next.customColors.joinToString(",") { (it.toLong() and 0xFFFFFFFFL).toString(16) })
            putString(prefix + "gradType", next.gradientType.name)
            putFloat(prefix + "gradAngle", next.gradientAngle)
            putFloat(prefix + "saturation", next.saturation)
            putFloat(prefix + "brightness", next.brightness)
            putFloat(prefix + "photoScale", next.photoScale)
            putFloat(prefix + "photoOffsetX", next.photoOffsetX)
            putFloat(prefix + "photoOffsetY", next.photoOffsetY)
        }
    }

    /** Копирует выбранное фото в приложение (уменьшив до ~1600 px, с учётом EXIF-поворота) и включает его как обои. */
    suspend fun setPhoto(uri: Uri, scope: WallpaperScope = WallpaperScope.Chat) = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(appContext.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MaxPhotoSide) {
                val k = MaxPhotoSide.toFloat() / longest
                decoder.setTargetSize((info.size.width * k).toInt().coerceAtLeast(1), (info.size.height * k).toInt().coerceAtLeast(1))
            }
        }
        photoFile(scope).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bitmap.recycle()
        // Кадрирование прошлого фото к новому не подходит — сбрасываем.
        update(scope) {
            it.copy(kind = WallpaperKind.Photo, photoStamp = System.currentTimeMillis(), photoScale = 1f, photoOffsetX = 0f, photoOffsetY = 0f)
        }
    }

    fun removePhoto(scope: WallpaperScope = WallpaperScope.Chat) {
        runCatching { photoFile(scope).delete() }
        update(scope) { it.copy(kind = if (it.kind == WallpaperKind.Photo) WallpaperKind.None else it.kind, photoStamp = 0L) }
    }

    /**
     * Основной цвет обоев для акцента интерфейса: обои приложения, а если их нет — обои чата.
     * null — обоев нет или они почти серые (тогда остаётся обычный акцент).
     */
    suspend fun accentColor(): Int? {
        val app = _appConfig.value
        return if (app.kind != WallpaperKind.None) dominantColor(app, WallpaperScope.App)
        else dominantColor(_config.value, WallpaperScope.Chat)
    }

    private suspend fun dominantColor(config: WallpaperConfig, scope: WallpaperScope): Int? = when (config.kind) {
        WallpaperKind.None -> null
        WallpaperKind.Preset, WallpaperKind.Pattern ->
            vividest(config.resolvePreset().colors.map { adjustColor(it.toArgb(), config.saturation, config.brightness) })
        WallpaperKind.Photo -> withContext(Dispatchers.IO) {
            val file = photoFile(scope)
            if (!file.exists()) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 96) sample *= 2
            val bmp = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@withContext null
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            bmp.recycle()
            dominantOf(pixels.map { adjustColor(it, config.saturation, config.brightness) })
        }
    }

    companion object {
        private const val MaxPhotoSide = 1600
        private const val AppPrefix = "app_"
        private const val MinAccentSaturation = 0.18f

        @Volatile private var instance: WallpaperStore? = null
        fun get(context: Context): WallpaperStore =
            instance ?: synchronized(this) {
                instance ?: WallpaperStore(context.applicationContext).also { instance = it }
            }

        /** Самый насыщенный из цветов; null, если все почти серые или тёмные. */
        internal fun vividest(colors: List<Int>): Int? {
            val hsv = FloatArray(3)
            val best = colors.maxByOrNull { c ->
                android.graphics.Color.colorToHSV(c, hsv)
                hsv[1] * (0.35f + hsv[2])
            } ?: return null
            android.graphics.Color.colorToHSV(best, hsv)
            return best.takeIf { hsv[1] >= MinAccentSaturation && hsv[2] >= 0.12f }
        }

        /**
         * Преобладающий «живой» оттенок: гистограмма по 24 секторам тона с весом насыщенность × яркость,
         * затем средний цвет победившего сектора. Серые и почти чёрные пиксели не учитываются.
         */
        internal fun dominantOf(pixels: List<Int>): Int? {
            val buckets = 24
            val weight = FloatArray(buckets)
            val sumH = FloatArray(buckets)
            val sumS = FloatArray(buckets)
            val sumV = FloatArray(buckets)
            val hsv = FloatArray(3)
            for (p in pixels) {
                android.graphics.Color.colorToHSV(p, hsv)
                if (hsv[1] < MinAccentSaturation || hsv[2] < 0.15f) continue
                val b = ((hsv[0] / 360f) * buckets).toInt().coerceIn(0, buckets - 1)
                val w = hsv[1] * hsv[2]
                weight[b] += w
                sumH[b] += hsv[0] * w
                sumS[b] += hsv[1] * w
                sumV[b] += hsv[2] * w
            }
            val best = weight.indices.maxByOrNull { weight[it] } ?: return null
            val w = weight[best]
            if (w <= 0f) return null
            return android.graphics.Color.HSVToColor(floatArrayOf(sumH[best] / w, sumS[best] / w, sumV[best] / w))
        }
    }
}

/** Насыщенность и яркость для одного цвета (та же матрица, что и у фото): 1 и 1 — без изменений. */
fun adjustColor(argb: Int, saturation: Float, brightness: Float): Int {
    if (saturation == 1f && brightness == 1f) return argb
    val s = saturation.coerceIn(0f, 3f)
    val k = brightness.coerceIn(0f, 3f)
    val r = (argb shr 16 and 0xFF) / 255f
    val g = (argb shr 8 and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val lum = 0.213f * r + 0.715f * g + 0.072f * b
    fun ch(v: Float) = ((lum + (v - lum) * s) * k).coerceIn(0f, 1f)
    return (argb and 0xFF000000.toInt()) or
        ((ch(r) * 255f + 0.5f).toInt() shl 16) or
        ((ch(g) * 255f + 0.5f).toInt() shl 8) or
        (ch(b) * 255f + 0.5f).toInt()
}
