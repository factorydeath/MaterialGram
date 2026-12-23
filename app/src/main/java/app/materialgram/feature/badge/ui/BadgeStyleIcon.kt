package app.materialgram.feature.badge.ui

import android.annotation.SuppressLint

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.materialgram.R

/** Виды значка, которые можно выбрать: 0 — классика, 4..9 — Лев, Темщик, Богатырь, Орёл, Блат, Ням (код пишется в «Фамилию»). */
val BadgeStyleOptions = listOf(0, 4, 5, 6, 7, 8, 9)

/** Название вида значка по его коду. */
fun badgeStyleName(style: Int): String = when (style) {
    4 -> "Лев"
    5 -> "Темщик"
    6 -> "Богатырь"
    7 -> "Орёл"
    8 -> "Блат"
    9 -> "Ням"
    else -> "Классика"
}

private fun badgeStyleRes(style: Int): String = if (style in 4..9) "ic_badge_pin${style - 3}" else ""

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
fun BadgeStyleIcon(style: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = remember(style) {
        val name = badgeStyleRes(style)
        if (name.isEmpty()) 0 else context.resources.getIdentifier(name, "drawable", context.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.clip(RoundedCornerShape(22)),
        )
    }
}

/** Превью вида значка для экрана выбора: 0 — классическая PNG-картинка. */
@Composable
fun BadgeStylePreview(style: Int, modifier: Modifier = Modifier) {
    if (style == 0) {
        Image(
            painter = painterResource(id = R.drawable.ic_badge_materialgram),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    } else {
        BadgeStyleIcon(style, modifier)
    }
}
