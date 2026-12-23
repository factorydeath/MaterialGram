package app.materialgram.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.materialgram.core.settings.ThemeSettings
import app.materialgram.core.ui.theme.MaterialGramTheme
import app.materialgram.feature.settings.SettingsPage
import app.materialgram.feature.settings.SettingsSearchResults
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsSearchResultsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun findsProxySettingsAndOpensIt() {
        var opened: SettingsPage? = null
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                SettingsSearchResults(
                    query = "прокси",
                    contentPadding = PaddingValues(),
                    onOpen = { opened = it },
                )
            }
        }
        compose.onNodeWithText("Обход блокировок").assertIsDisplayed().performClick()
        assertEquals(SettingsPage.Bypass, opened)
    }

    @Test
    fun showsEmptyStateForUnknownQuery() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                SettingsSearchResults(
                    query = "щщщщщ",
                    contentPadding = PaddingValues(),
                    onOpen = {},
                )
            }
        }
        compose.onNodeWithText("Ничего не найдено").assertIsDisplayed()
    }
}
