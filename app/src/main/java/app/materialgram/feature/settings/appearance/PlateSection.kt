package app.materialgram.feature.settings.appearance

import app.materialgram.core.i18n.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.materialgram.core.settings.PlateArea
import app.materialgram.core.settings.PlateRepository
import app.materialgram.feature.settings.component.DotSlider
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import kotlin.math.roundToInt

/** Настройка прозрачности подложек: отдельный ползунок для чатов, контактов, звонков и настроек. */
@Composable
fun PlateSection(plates: PlateRepository) {
    val values by plates.plates.collectAsState()

    SectionLabel("Подложки")
    SettingGroup {
        PlateArea.entries.forEach { area ->
            item {
                SettingRow(
                    title = area.title,
                    subtitle = tr("Прозрачность {0} %", (values.of(area) * 100).roundToInt()),
                    belowFullWidth = true,
                    below = { DotSlider(values.of(area), { plates.set(area, it) }, 0f..1f) },
                )
            }
        }
        item {
            SettingRow(
                title = "Сбросить подложки",
                subtitle = "Вернуть значения по умолчанию",
                onClick = plates::reset,
            )
        }
    }
}