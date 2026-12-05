package app.materialgram.feature.badge.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.materialgram.R
import app.materialgram.core.ui.component.LocalOpenLink
import app.materialgram.feature.badge.data.MaterialGramBanner
import app.materialgram.feature.badge.data.MaterialGramBadge as BadgeData

/** Пользователи с меткой MaterialGram в «О себе». */
val LocalMaterialGramUsers = staticCompositionLocalOf<Set<Long>> { emptySet() }

/** Пользователи с золотой меткой. */
val LocalGoldUsers = staticCompositionLocalOf<Set<Long>> { emptySet() }

/** Создатель клиента. */
val LocalCreatorUsers = staticCompositionLocalOf<Set<Long>> { emptySet() }

/** Баннеры из «О себе»: id пользователя → баннер. */
val LocalMaterialGramBanners = staticCompositionLocalOf<Map<Long, MaterialGramBanner>> { emptyMap() }

/** Вид значка, выбранный пользователем: id пользователя → стиль (0 — классический, в карте не хранится). */
val LocalBadgeStyles = staticCompositionLocalOf<Map<Long, Int>> { emptyMap() }

/** Лениво запускает проверку «О себе» пользователя на метку. */
val LocalBadgeChecker = staticCompositionLocalOf<(Long) -> Unit> { {} }

/** Значок рядом с именем: канал, создатель, золотой, либо обычный/выбранного вида. Если метки нет, ничего не рисуется. */
@Composable
fun MaterialGramBadge(chatId: Long, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    val check = LocalBadgeChecker.current
    LaunchedEffect(chatId) { if (chatId > 0L) check(chatId) }

    val users = LocalMaterialGramUsers.current
    val gold = LocalGoldUsers.current
    val creators = LocalCreatorUsers.current
    val styles = LocalBadgeStyles.current
    val openLink = LocalOpenLink.current

    val isChannel = chatId in BadgeData.CHANNEL_CHAT_IDS
    val res = when {
        isChannel -> R.drawable.ic_badge_channel_materialgram
        chatId in creators -> R.drawable.ic_badge_creator
        chatId in gold -> R.drawable.ic_badge_gold_materialgram
        chatId in users -> {
            val style = styles[chatId] ?: 0
            if (style != 0) {
                BadgeStyleIcon(style, modifier.size(size))
                return
            }
            R.drawable.ic_badge_materialgram
        }
        else -> return
    }
    Image(
        painter = painterResource(id = res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .then(
                if (isChannel) Modifier.clickable { openLink(BadgeData.CHANNEL_URL) } else Modifier,
            ),
    )
}
