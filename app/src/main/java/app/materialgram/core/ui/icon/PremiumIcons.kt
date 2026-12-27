package app.materialgram.core.ui.icon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Собственные значки для раздела Telegram: стоковая Material-звезда не различает
 * Premium, валюту Stars и сам раздел Telegram.
 */

/** Золотая звезда Telegram Premium с градиентом и скруглёнными лучами. */
val PremiumStarIcon: ImageVector = ImageVector.Builder(
    name = "PremiumStar",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFFFFF3B0), Color(0xFFFFC83D), Color(0xFFFF8A00)),
        start = Offset(5f, 3f),
        end = Offset(19f, 21f),
    )
    addPath(
        pathData = addPathNodes(
            "M12,2.8 L14.59,8.44 L20.75,9.16 L16.19,13.36 L17.41,19.44 " +
                "L12,16.4 L6.59,19.44 L7.81,13.36 L3.25,9.16 L9.41,8.44 Z",
        ),
        fill = gradient,
        stroke = gradient,
        strokeLineWidth = 1.25f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}.build()

/** Золотая монета Telegram Stars со звездой внутри. */
val StarsCoinIcon: ImageVector = ImageVector.Builder(
    name = "StarsCoin",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    val coin = Brush.linearGradient(
        colors = listOf(Color(0xFFFFE989), Color(0xFFFFC233), Color(0xFFF08A00)),
        start = Offset(4f, 2f),
        end = Offset(20f, 22f),
    )
    addPath(
        pathData = addPathNodes(
            "M12,1.8 A10.2,10.2 0 0,1 12,22.2 A10.2,10.2 0 0,1 12,1.8 Z",
        ),
        fill = coin,
        stroke = SolidColor(Color(0xFFD98500)),
        strokeLineWidth = 0.7f,
    )
    addPath(
        pathData = addPathNodes(
            "M12,3.6 A8.4,8.4 0 0,1 12,20.4 A8.4,8.4 0 0,1 12,3.6 Z",
        ),
        stroke = SolidColor(Color.White.copy(alpha = 0.34f)),
        strokeLineWidth = 0.6f,
    )
    addPath(
        pathData = addPathNodes(
            "M12,6.8 L13.38,10.3 L17.14,10.53 L14.24,12.93 L15.17,16.57 " +
                "L12,14.55 L8.83,16.57 L9.76,12.93 L6.86,10.53 L10.62,10.3 Z",
        ),
        fill = SolidColor(Color(0xFFFFF9E2)),
        stroke = SolidColor(Color(0xFFFFF9E2)),
        strokeLineWidth = 0.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
    addPath(
        pathData = addPathNodes("M5.4,8.2 A7.6,7.6 0 0,1 8.8,4.9"),
        stroke = SolidColor(Color.White.copy(alpha = 0.55f)),
        strokeLineWidth = 1.1f,
        strokeLineCap = StrokeCap.Round,
    )
}.build()

/** Бумажный самолётик для раздела Telegram; одноцветный, красится темой. */
val TelegramPlaneIcon: ImageVector = ImageVector.Builder(
    name = "TelegramPlane",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    addPath(
        pathData = addPathNodes("M21.5,2.8 L2.4,10.6 L10.7,13.3 Z"),
        fill = SolidColor(Color.Black),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 0.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
    addPath(
        pathData = addPathNodes("M21.5,2.8 L10.7,13.3 L13.4,21.2 Z"),
        fill = SolidColor(Color.Black),
        fillAlpha = 0.72f,
        stroke = SolidColor(Color.Black),
        strokeAlpha = 0.72f,
        strokeLineWidth = 0.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}.build()

/** true для значков с собственной градиентной заливкой: их нельзя перекрашивать tint. */
fun ImageVector.isMultiColorIcon(): Boolean = this === PremiumStarIcon || this === StarsCoinIcon
