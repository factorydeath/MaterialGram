package app.materialgram.feature.settings.telegram

import app.materialgram.core.i18n.tr
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import app.materialgram.core.i18n.Text
import app.materialgram.core.ui.component.ReportErrorEffect
import app.materialgram.core.ui.component.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import app.materialgram.core.ui.icon.PremiumStarIcon
import app.materialgram.core.ui.icon.StarsCoinIcon
import app.materialgram.feature.settings.SettingsHomeViewModel
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn

/** Вкладка «Telegram»: Premium, Звёзды, Бизнес, подарок и справочные пункты. */
@Composable
fun TelegramHubScreen(
    viewModel: SettingsHomeViewModel,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
    onOpenChat: (Long) -> Unit,
    onGift: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val ownPremium by viewModel.ownPremium.collectAsState()
    var askDialog by remember { mutableStateOf(false) }

    val openUrl = app.materialgram.core.ui.component.LocalOpenLink.current
    ReportErrorEffect(
        error = state.error,
        onDismiss = viewModel::dismissError,
        title = tr("Не удалось выполнить действие"),
    )

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SettingRow(
                    "Telegram Premium",
                    subtitle = when (ownPremium) {
                        true -> "Подписка активна"
                        false -> "Подписка не активна"
                        null -> "Проверяем статус…"
                    },
                    icon = PremiumStarIcon,
                    onClick = { onNavigate(SettingsPage.Premium) },
                )
            }
            item { SettingRow("Звёзды Telegram", icon = StarsCoinIcon, onClick = { onNavigate(SettingsPage.Stars) }) }
            item { SettingRow("Telegram для бизнеса", icon = Icons.Filled.Storefront, onClick = { onNavigate(SettingsPage.Business) }) }
            item { SettingRow("Отправить подарок", icon = Icons.Filled.CardGiftcard, onClick = onGift) }
        }

        SectionLabel("Помощь")
        SettingGroup {
            item { SettingRow("Задать вопрос", icon = Icons.Filled.ChatBubble, onClick = { askDialog = true }) }
            item { SettingRow("Вопросы о Telegram", icon = Icons.Filled.QuestionMark, onClick = { openUrl("https://telegram.org/faq") }) }
            item { SettingRow("Возможности Telegram", icon = Icons.Filled.Lightbulb, onClick = { openUrl("https://telegram.org/tour") }) }
            item { SettingRow("Политика конфиденциальности", icon = Icons.Filled.VerifiedUser, onClick = { openUrl("https://telegram.org/privacy") }) }
        }
    }

    if (askDialog) {
        val linkColor = MaterialTheme.colorScheme.primary
        AlertDialog(
            onDismissRequest = { askDialog = false },
            title = { Text("Задать вопрос") },
            text = {
                Text(
                    buildAnnotatedString {
                        append(tr("Поддержкой Telegram занимаются волонтёры. Мы стараемся отвечать как можно быстрее, однако иногда приходится немного подождать.\n\nОзнакомьтесь с "))
                        withLink(LinkAnnotation.Url("https://telegram.org/faq", TextLinkStyles(SpanStyle(color = linkColor)))) {
                            append(tr("частыми вопросами о Telegram"))
                        }
                        append(tr(": там есть важные советы по устранению неисправностей и ответы на подробные вопросы."))
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askDialog = false
                    viewModel.openSupport(onOpenChat)
                }) { Text("Спросить") }
            },
            dismissButton = { TextButton(onClick = { askDialog = false }) { Text("Отмена") } },
        )
    }
}
