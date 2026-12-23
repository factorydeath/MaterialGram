package app.materialgram.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.materialgram.core.settings.ThemeSettings
import app.materialgram.core.ui.component.InlineErrorCard
import app.materialgram.core.ui.error.UserError
import app.materialgram.core.ui.theme.MaterialGramTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InlineErrorCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsTitleMessageAndRetry() {
        var retried = false
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                InlineErrorCard(
                    error = UserError(title = "Ошибка загрузки", message = "Проверьте соединение"),
                    onRetry = { retried = true },
                )
            }
        }
        compose.onNodeWithText("Ошибка загрузки").assertIsDisplayed()
        compose.onNodeWithText("Проверьте соединение").assertIsDisplayed()
        compose.onNodeWithText("Повторить").performClick()
        assertTrue(retried)
    }

    @Test
    fun hidesRetryWhenCallbackMissing() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                InlineErrorCard(error = UserError(title = "Нет данных", message = "Пусто"))
            }
        }
        compose.onNodeWithText("Нет данных").assertIsDisplayed()
        compose.onNodeWithText("Повторить").assertDoesNotExist()
    }
}
