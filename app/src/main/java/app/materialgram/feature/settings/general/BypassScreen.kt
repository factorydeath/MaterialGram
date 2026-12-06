package app.materialgram.feature.settings.general

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.materialgram.core.bypass.BypassManager
import app.materialgram.core.bypass.BypassOffReason
import app.materialgram.core.bypass.BypassState
import app.materialgram.core.i18n.tr
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.feature.settings.component.SectionLabel
import app.materialgram.feature.settings.component.SettingGroup
import app.materialgram.feature.settings.component.SettingRow
import app.materialgram.feature.settings.component.SettingsFootnote
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.component.SwitchRow

/** Краткий статус обхода для строки в списке настроек. */
internal fun bypassShortStatus(state: BypassState): String = when (state) {
    is BypassState.Running -> tr("Работает")
    BypassState.Starting -> tr("Запуск…")
    is BypassState.Failed -> tr("Ошибка")
    is BypassState.Off -> when (state.reason) {
        BypassOffReason.Disabled -> tr("Выключен")
        BypassOffReason.Vpn -> tr("Пауза: VPN")
        BypassOffReason.ManualProxy -> tr("Пауза: свой прокси")
    }
}

@Composable
fun BypassScreen(bypass: BypassManager, settings: SettingsRepository, contentPadding: PaddingValues) {
    val prefs by settings.bypass.collectAsState()
    val state by bypass.state.collectAsState()

    SettingsPageColumn(contentPadding) {
        SettingGroup {
            item {
                SwitchRow(
                    "Обход блокировок",
                    prefs.enabled,
                    { on -> settings.updateBypass { it.copy(enabled = on) } },
                    subtitle = "Локальный прокси внутри приложения: Telegram работает без VPN",
                    icon = Icons.Filled.Shield,
                )
            }
            item {
                SettingRow(
                    "Состояние",
                    subtitle = statusDetails(state),
                    value = bypassShortStatus(state),
                    icon = Icons.Filled.Shield,
                )
            }
            if (state is BypassState.Failed) {
                item {
                    SettingRow(
                        "Повторить запуск",
                        icon = Icons.Filled.Refresh,
                        onClick = bypass::restart,
                    )
                }
            }
        }

        SectionLabel("Параметры")
        SettingGroup {
            item {
                SwitchRow(
                    "Пауза при включённом VPN",
                    prefs.pauseOnVpn,
                    { on -> settings.updateBypass { it.copy(pauseOnVpn = on) } },
                    subtitle = "Пока работает VPN, обход выключается сам и возвращается после отключения",
                    icon = Icons.Filled.VpnKey,
                )
            }
            item {
                SwitchRow(
                    "Запасной путь через Cloudflare",
                    prefs.cloudflare,
                    { on -> settings.updateBypass { it.copy(cloudflare = on) } },
                    subtitle = "Помогает, когда прямое соединение с серверами Telegram недоступно",
                    icon = Icons.Filled.Cloud,
                )
            }
        }
        SettingsFootnote(
            "Обход включён по умолчанию и работает, пока приложение открыто и в фоне; в шторке виден значок службы. " +
                "Если вы задали свой прокси в «Данные и память», он используется вместо встроенного.",
        )
        SettingsFootnote("Основан на tg-ws-proxy (Flowseal, MIT) и его Android-версии amurcanov (GPL-3.0).")
    }
}

private fun statusDetails(state: BypassState): String = when (state) {
    is BypassState.Running -> tr(
        "Передано ↑ {0} · принято ↓ {1} · активных соединений: {2}",
        state.stats.up, state.stats.down, state.stats.activeConnections,
    )
    BypassState.Starting -> tr("Запускаем локальный прокси…")
    is BypassState.Failed -> state.message
    is BypassState.Off -> when (state.reason) {
        BypassOffReason.Disabled -> tr("Выключен: Telegram подключается напрямую")
        BypassOffReason.Vpn -> tr("VPN уже обходит блокировки, встроенный прокси не нужен")
        BypassOffReason.ManualProxy -> tr("Используется прокси, заданный вручную")
    }
}
