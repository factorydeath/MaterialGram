package app.materialgram.core.ui.component

/**
 * Во сколько раз уменьшить картинку при декодировании, чтобы её бóльшая сторона
 * осталась меньше [maxSide] * 2. Чистая функция без Android-зависимостей — покрыта JVM-тестом.
 */
internal fun bitmapSampleSize(width: Int, height: Int, maxSide: Int): Int {
    val target = maxSide.coerceAtLeast(1)
    var sample = 1
    while (width / (sample * 2) >= target || height / (sample * 2) >= target) sample *= 2
    return sample
}
