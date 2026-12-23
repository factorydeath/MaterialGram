package app.materialgram.feature.settings.extras

import androidx.compose.foundation.layout.Box
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.animateItemSmooth

/** Ряд кнопок категорий: «Все» + по одной на категорию; выбранная заливается и получает галочку. */
@Composable
internal fun PluginCategoryChips(
    categories: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item(key = "__all", contentType = "plugin-category") { CategoryChip(tr("Все"), selected == null) { onSelect(null) } }
        items(categories, key = { it }, contentType = { "plugin-category" }) { c ->
            CategoryChip(c, selected == c, animateItemSmooth()) { onSelect(if (selected == c) null else c) }
        }
    }
}

@Composable
internal fun CategoryChip(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        fx, label = "chipBg",
    )
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        fx, label = "chipFg",
    )
    Surface(onClick = onClick, modifier = modifier, shape = CircleShape, color = bg, contentColor = fg) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
        }
    }
}
