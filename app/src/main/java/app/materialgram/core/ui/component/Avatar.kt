package app.materialgram.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import app.materialgram.core.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.safeInitial

/** Круглая аватарка: картинка из файла TDLib, а пока её нет — первая буква названия. */
@Composable
fun Avatar(
    title: String,
    path: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    borderWidth: Dp = 0.dp,
    borderColor: Color = Color.Unspecified,
) {
    val image = rememberFileBitmap(path = path, maxSide = AvatarBitmapSide)

    val scaledModifier = modifier

    if ((borderWidth > 0.dp) && (borderColor != Color.Unspecified)) {
        Box(
            modifier = scaledModifier
                .size(size)
                .clip(shape)
                .background(borderColor)
                .padding(borderWidth),
            contentAlignment = Alignment.Center,
        ) {
            val innerSize = size - (borderWidth * 2)
            val contentModifier = Modifier
                .size(if (innerSize > 0.dp) innerSize else size)
                .clip(shape)

            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = contentModifier,
                )
            } else {
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = contentModifier,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(safeInitial(title), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    } else {
        val contentModifier = scaledModifier
            .size(size)
            .clip(shape)

        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = contentModifier,
            )
        } else {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = contentModifier,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(title.take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}