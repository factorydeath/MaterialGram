package app.materialgram.feature.settings.privacy

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.materialgram.core.i18n.Text
import app.materialgram.core.i18n.tr
import app.materialgram.core.ui.component.Button
import app.materialgram.core.ui.component.FilledTonalButton
import app.materialgram.core.ui.component.LoadingIndicator
import app.materialgram.feature.account.data.PasskeyItem
import app.materialgram.feature.account.data.createTelegramPasskey
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.component.ConfirmDialog
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import java.util.Date

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Ключи доступа: список с кнопкой «Удалить» у каждого ключа и кнопка добавления нового. */
@Composable
fun PasskeysScreen(viewModel: SettingsDetailsViewModel, contentPadding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.loadPasskeys() }
    var toRemove by remember { mutableStateOf<PasskeyItem?>(null) }
    val list = state.passkeys

    SettingsPageColumn(contentPadding) {
        Button(
            onClick = {
                val host = context.activity()
                if (host != null) viewModel.addPasskey { options -> createTelegramPasskey(host, options) }
            },
            enabled = !state.passkeyBusy && list != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 4.dp),
        ) {
            if (state.passkeyBusy) {
                LoadingIndicator(Modifier.size(20.dp))
            } else {
                Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Добавить ключ доступа", maxLines = 1)
            }
        }
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                LoadingIndicator(contained = true)
            }
            list.isEmpty() -> SettingsFootnote(
                "Ключей доступа пока нет. Создайте ключ, чтобы входить в Telegram по отпечатку, лицу или PIN-коду вместо кода из SMS.",
            )
            else -> {
                SettingGroup {
                    list.forEach { key ->
                        item {
                            PasskeyRow(
                                key = key,
                                busy = state.removingPasskey == key.id,
                                onRemove = { toRemove = key },
                            )
                        }
                    }
                }
                SettingsFootnote("Если у вас включён облачный пароль, его всё равно придётся ввести при входе по ключу доступа.")
            }
        }
    }

    toRemove?.let { key ->
        ConfirmDialog(
            title = "Удалить ключ доступа?",
            text = key.name.ifBlank { "Ключ доступа" },
            confirmLabel = "Удалить",
            onConfirm = {
                viewModel.removePasskey(key.id)
                toRemove = null
            },
            onDismiss = { toRemove = null },
        )
    }
}

@Composable
private fun PasskeyRow(key: PasskeyItem, busy: Boolean, onRemove: () -> Unit) {
    val context = LocalContext.current
    val dateFormat = remember(context) { DateFormat.getMediumDateFormat(context) }
    val added = dateFormat.format(Date(key.addedSec * 1000L))
    val subtitle = if (key.lastUsedSec > 0) {
        tr("Добавлен {0} · использован {1}", added, dateFormat.format(Date(key.lastUsedSec * 1000L)))
    } else {
        tr("Добавлен {0} · не использовался", added)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Key,
                    contentDescription = null,
                    Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                key.name.ifBlank { "Ключ доступа" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onRemove,
            enabled = !busy,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (busy) LoadingIndicator(Modifier.size(20.dp)) else Text("Удалить", maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    }
}
