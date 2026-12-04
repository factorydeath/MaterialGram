package app.materialgram.core.ui.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {

    @Test
    fun `parses GitHub release notes into blocks`() {
        val notes = """
            ## What's Changed
            * Add **OTA** markdown by @user in https://github.com/owner/repo/pull/1
            * Fix `camera` crash

            **Full Changelog**: https://github.com/owner/repo/compare/v1...v2
        """.trimIndent()

        val blocks = parseMarkdown(notes)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(2, (blocks[0] as MarkdownBlock.Heading).level)
        assertTrue(blocks[1] is MarkdownBlock.Bullet)
        assertTrue(blocks[2] is MarkdownBlock.Bullet)
        assertTrue(blocks[3] is MarkdownBlock.Paragraph)
    }

    @Test
    fun `plain text hides markdown markers but keeps content`() {
        val notes = """
            ### Новое
            - Добавлена **красивая** анимация звонка
            - Ссылка: [релиз](https://github.com/owner/repo/releases/tag/v1.6.0)
            - Код: `VoiceRecorder` и ~~старый~~ вариант
        """.trimIndent()

        val plain = notes.markdownToPlainText()
        assertFalse(plain.contains("**"))
        assertFalse(plain.contains("###"))
        assertFalse(plain.contains("[релиз]"))
        assertFalse(plain.contains("~~"))
        assertFalse(plain.contains("`"))
        assertTrue(plain.contains("Новое"))
        assertTrue(plain.contains("Добавлена красивая анимация звонка"))
        assertTrue(plain.contains("Ссылка: релиз"))
        assertTrue(plain.contains("Код: VoiceRecorder и старый вариант"))
    }

    @Test
    fun `parses tables and task lists`() {
        val notes = """
            | Изменение | Статус |
            | --- | --- |
            | Звонки | Готово |

            - [x] Анимация звонка
            - [ ] Анимация записи
        """.trimIndent()

        val blocks = parseMarkdown(notes)
        val table = blocks.filterIsInstance<MarkdownBlock.Table>().single()
        assertEquals(listOf("Изменение", "Статус"), table.headers)
        assertEquals(listOf("Звонки", "Готово"), table.rows.single())

        val tasks = blocks.filterIsInstance<MarkdownBlock.Bullet>()
        assertEquals(true, tasks[0].checked)
        assertEquals(false, tasks[1].checked)
    }

    @Test
    fun `bare urls and html entities survive plain conversion`() {
        val plain = "Сборка готова &amp; проверена: https://example.com/release?a=1&b=2".markdownToPlainText()
        assertEquals("Сборка готова & проверена: https://example.com/release?a=1&b=2", plain)
    }
}
