package app.materialgram.feature.settings.general

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.component.SwitchRow
import app.materialgram.feature.splash.ui.HalloweenEvent

@Composable
fun PowerSavingScreen(settings: SettingsRepository, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val enabled by settings.powerSaving.collectAsState()

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SwitchRow(
                    "Режим энергосбережения",
                    enabled,
                    settings::setPowerSaving,
                    subtitle = "Отключает размытие панелей, меню и фона под сообщениями",
                    icon = Icons.Filled.BatterySaver,
                )
            }
            item {
                SwitchRow(
                    "Снег и падающие частицы",
                    HalloweenEvent.particlesEnabled,
                    { HalloweenEvent.setParticlesEnabled(context, it) },
                    subtitle = "Падающие частицы в верхней панели и на фонах",
                )
            }
        }
        SettingsFootnote("При выключении возвращается прежнее значение размытия из раздела «Внешний вид».")
    }
}