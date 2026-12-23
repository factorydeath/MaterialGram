package app.materialgram.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.materialgram.core.settings.ThemeSettings
import app.materialgram.core.ui.format.MarkdownContent
import app.materialgram.core.ui.theme.MaterialGramTheme
import org.junit.Rule
import org.junit.Test

class MarkdownContentTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun rendersHeadingAndParagraph() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                MarkdownContent("## Заголовок\n\nОбычный текст сообщения")
            }
        }
        compose.onNodeWithText("Заголовок").assertIsDisplayed()
        compose.onNodeWithText("Обычный текст сообщения").assertIsDisplayed()
    }

    @Test
    fun rendersInlineFormattingAsText() {
        compose.setContent {
            MaterialGramTheme(ThemeSettings()) {
                MarkdownContent("Текст с **жирным** словом и `кодом`")
            }
        }
        compose.onNodeWithText("жирным", substring = true).assertIsDisplayed()
        compose.onNodeWithText("кодом", substring = true).assertIsDisplayed()
    }
}
