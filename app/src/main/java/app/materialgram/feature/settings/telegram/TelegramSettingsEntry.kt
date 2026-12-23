package app.materialgram.feature.settings.telegram

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.TelegramStar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TelegramSettingsEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        supportingContent = { Text("Premium, Звёзды, Бизнес, Подарки, Помощь") },
        leadingContent = { TelegramStar(Modifier.size(24.dp)) },
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Text("Telegram")
    }
}
