package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import app.materialgram.core.ui.component.AppDialog
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.component.TelegramStarText
import app.materialgram.core.ui.error.toUserError
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val GiveawayDateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

private fun formatGiveawayDate(epochSeconds: Int): String {
    if (epochSeconds <= 0) return "—"
    return Instant.ofEpochSecond(epochSeconds.toLong()).atZone(ZoneId.systemDefault()).format(GiveawayDateFmt)
}

/** Информация о розыгрыше: статус участия для идущего или итоги завершённого. */
@Composable
fun GiveawayInfoDialog(
    state: GiveawayInfoUi,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.CardGiftcard, contentDescription = null) },
        title = { Text("Розыгрыш") },
        text = {
            when {
                state.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Загружаем информацию…")
                }
                state.error != null -> InlineErrorCard(
                    error = state.error.orEmpty().toUserError(tr("Не удалось загрузить розыгрыш")),
                    onRetry = onRetry,
                )
                state.ongoing -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.participantStatus?.let { InfoRow("Статус", it) }
                    InfoRow("Начало", formatGiveawayDate(state.creationDate))
                    if (state.ended) InfoRow("Розыгрыш завершён", "Да")
                }
                else -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Победителей", state.winnerCount.toString())
                    InfoRow("Активировали приз", state.activationCount.toString())
                    if (state.wasRefunded) InfoRow("Возврат", "Звёзды возвращены")
                    if (state.isWinner) InfoRow("Вы победили", "Да")
                    if (state.wonStarCount > 0) InfoRow("Выигрыш", "⭐ ${state.wonStarCount}")
                    if (state.giftCode.isNotBlank()) InfoRow("Код подарка", state.giftCode)
                    InfoRow("Завершён", formatGiveawayDate(state.winnersSelectionDate))
                }
            }
        },
        confirmButton = { DialogActionButton(text = "Закрыть", onClick = onDismiss) },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        TelegramStarText(
            value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
