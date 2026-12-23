package app.materialgram.feature.settings.hub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.materialgram.core.bypass.BypassManager
import app.materialgram.feature.settings.general.bypassShortStatus
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsPageColumn

/** Вкладка «Система»: данные и память, энергосбережение и язык. */
@Composable
fun SystemHubScreen(bypass: BypassManager, contentPadding: PaddingValues, onNavigate: (SettingsPage) -> Unit) {
    val bypassState by bypass.state.collectAsState()
    val locale = LocalConfiguration.current.locales[0]
    val language = locale.getDisplayLanguage(locale).replaceFirstChar { it.uppercase() }
    SettingsPageColumn(contentPadding) {
        SectionLabel("Данные и ресурсы")
        SettingGroup {
            item { SettingRow("Данные и память", subtitle = "Кэш, автозагрузка медиа", icon = Icons.Filled.PieChart, onClick = { onNavigate(SettingsPage.DataStorage) }) }
            item { SettingRow("Использование сети", subtitle = "Трафик по Wi-Fi, мобильной сети и звонкам", icon = Icons.Filled.DataUsage, onClick = { onNavigate(SettingsPage.NetworkUsage) }) }
            item {
                SettingRow(
                    "Обход блокировок",
                    subtitle = "Встроенный прокси для Telegram",
                    icon = Icons.Filled.Shield,
                    value = bypassShortStatus(bypassState),
                    onClick = { onNavigate(SettingsPage.Bypass) },
                )
            }
            item { SettingRow("Энергосбережение", subtitle = "Экономия заряда", icon = Icons.Filled.BatterySaver, onClick = { onNavigate(SettingsPage.PowerSaving) }) }
        }

        SectionLabel("Контент")
        SettingGroup {
            item { SettingRow("Стикеры и реакции", subtitle = "Наборы, архив, популярные, быстрая реакция", icon = Icons.Filled.EmojiEmotions, onClick = { onNavigate(SettingsPage.Stickers) }) }
        }

        SectionLabel("Общее")
        SettingGroup {
            item { SettingRow("Язык", icon = Icons.Filled.Language, value = language, onClick = { onNavigate(SettingsPage.Language) }) }
        }
    }
}
