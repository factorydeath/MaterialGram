package app.materialgram.feature.settings.hub

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.materialgram.core.settings.SettingsRepository
import app.materialgram.feature.security.data.AppLock
import app.materialgram.feature.settings.SettingsDetailsViewModel
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.feature.settings.component.LocalEmbeddedPage
import app.materialgram.feature.settings.component.SettingsPageColumn
import app.materialgram.feature.settings.privacy.PrivacyScreen
import app.materialgram.feature.settings.privacy.SecurityScreen

/** Одна страница «Безопасность»: приватность аккаунта и защита приложения подряд. */
@Composable
fun SecurityPrivacyScreen(
    details: SettingsDetailsViewModel,
    appLock: AppLock,
    settings: SettingsRepository,
    contentPadding: PaddingValues,
    onNavigate: (SettingsPage) -> Unit,
) {
    SettingsPageColumn(contentPadding) {
        CompositionLocalProvider(LocalEmbeddedPage provides true) {
            PrivacyScreen(details, appLock, settings, PaddingValues(), onNavigate)
            SecurityScreen(appLock, PaddingValues())
        }
    }
}
