package app.materialgram.feature.chat.ui

import app.materialgram.core.ui.component.DialogActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stars
import app.materialgram.core.ui.component.AppDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.ExpressiveCheckbox

private const val MaxPaidReactionStars = 10_000L

/** Отправка платной реакции: количество звёзд и анонимность. */
@Composable
fun PaidReactionDialog(
    onDismiss: () -> Unit,
    onSend: (starCount: Long, anonymous: Boolean) -> Unit,
) {
    var starsText by remember { mutableStateOf("1") }
    var anonymous by remember { mutableStateOf(false) }
    val stars = starsText.toLongOrNull()
    val valid = stars != null && stars in 1..MaxPaidReactionStars

    AppDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Stars, contentDescription = null) },
        title = { Text("Платная реакция") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Звёзды увидят все участники чата. Реакция останется под сообщением.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = starsText,
                    onValueChange = { v -> starsText = v.filter { it.isDigit() }.take(5) },
                    label = { Text("Звёзд") },
                    singleLine = true,
                    isError = starsText.isNotEmpty() && !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (starsText.isNotEmpty() && !valid) {
                    Text(
                        "Введите число от 1 до 10000",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExpressiveCheckbox(checked = anonymous, onCheckedChange = { anonymous = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Анонимно")
                }
            }
        },
        confirmButton = {
            DialogActionButton(
                text = "Отправить",
                enabled = valid,
                onClick = {
                    val count = stars ?: return@DialogActionButton
                    onSend(count, anonymous)
                },
            )
        },
        dismissButton = { DialogActionButton(text = "Отмена", onClick = onDismiss, primary = false) },
    )
}
