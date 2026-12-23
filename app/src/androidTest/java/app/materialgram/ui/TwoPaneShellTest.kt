package app.materialgram.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.materialgram.core.settings.ThemeSettings
import app.materialgram.core.ui.adaptive.DetailRoute
import app.materialgram.core.ui.adaptive.TwoPaneShell
import app.materialgram.core.ui.theme.MaterialGramTheme
import org.junit.Rule
import org.junit.Test

class TwoPaneShellTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsPlaceholderWhenNothingSelected() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                TwoPaneShell(
                    detail = null,
                    listPane = { Text("Список чатов") },
                    detailPane = { route -> Text("Маршрут: ${route.chatId}") },
                )
            }
        }
        compose.onNodeWithText("Список чатов").assertIsDisplayed()
        compose.onNodeWithText("Выберите чат, чтобы начать переписку").assertIsDisplayed()
    }

    @Test
    fun showsDetailPaneForSelectedRoute() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                TwoPaneShell(
                    detail = DetailRoute.Chat(chatId = 99L),
                    listPane = { Text("Список чатов") },
                    detailPane = { route -> Text("Маршрут: ${route.chatId}") },
                )
            }
        }
        compose.onNodeWithText("Маршрут: 99").assertIsDisplayed()
    }
}
