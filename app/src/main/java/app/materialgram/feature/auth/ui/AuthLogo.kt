package app.materialgram.feature.auth.ui

import androidx.core.graphics.createBitmap

import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import app.materialgram.R

/** Знак приложения: та же иконка, что выбрана на рабочем столе. */
@Composable
fun AuthLogo(modifier: Modifier = Modifier, logoSize: Dp = 92.dp) {
    // Та же иконка, что выбрана на рабочем столе (adaptive XML из mipmap-anydpi-v26).
    val context = LocalContext.current
    val iconBitmap = remember {
        val res = R.mipmap.ic_launcher
        val d = ContextCompat.getDrawable(context, res)
        if (d is AdaptiveIconDrawable) {
            // Слои рисуем сами, без системной маски: иначе по углам остаются прозрачные «выкусы» (видна тень под плиткой).
            val size = 432
            val bmp = createBitmap(size, size)
            val canvas = Canvas(bmp)
            d.background?.apply { setBounds(0, 0, size, size); draw(canvas) }
            d.foreground?.apply { setBounds(0, 0, size, size); draw(canvas) }
            bmp.asImageBitmap()
        } else {
            d?.toBitmap(432, 432)?.asImageBitmap()
        }
    }

    val tile = RoundedCornerShape(logoSize * 0.3f)

    Box(
        modifier = modifier
            .size(logoSize)
            .shadow(4.dp, tile, ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .clip(tile),
        contentAlignment = Alignment.Center,
    ) {
        if (iconBitmap != null) {
            // Адаптивная иконка рисуется на холсте 108dp, видна центральная часть 72dp — увеличиваем в 1.5 раза и обрезаем плиткой.
            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.requiredSize(logoSize * 1.5f).scale(1.01f),
            )
        }
    }
}
