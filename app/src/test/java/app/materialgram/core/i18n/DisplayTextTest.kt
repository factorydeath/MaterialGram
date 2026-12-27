package app.materialgram.core.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayTextTest {

    @Test
    fun `normal text is returned unchanged`() {
        assertEquals("Привет, мир! 🙂", safeForDisplay("Привет, мир! 🙂"))
    }

    @Test
    fun `unpaired surrogates are replaced without changing length`() {
        val broken = "a\uD83Db\uDE00c"
        val safe = safeForDisplay(broken)
        assertEquals(broken.length, safe.length)
        assertFalse(safe.contains('\uD83D'))
        assertFalse(safe.contains('\uDE00'))
        assertTrue(safe.contains('\uFFFD'))
    }

    @Test
    fun `excessive combining marks are broken up but length stays the same`() {
        val zalgo = "a" + "\u0301".repeat(30) + "b"
        val safe = safeForDisplay(zalgo)
        assertEquals(zalgo.length, safe.length)
        assertTrue(safe.contains('\u200B'))
        assertTrue(safe.startsWith("a\u0301"))
        assertTrue(safe.endsWith("b"))

        // Умеренное число диакритик (обычный текст с ударениями) не трогаем.
        val normal = "e\u0301"
        assertEquals(normal, safeForDisplay(normal))
    }

    @Test
    fun `emoji survives and initials are code point safe`() {
        val title = "🎁 Подарок"
        assertEquals(title, safeForDisplay(title))
        val initial = safeInitial(title)
        assertEquals("🎁", initial)

        assertEquals("A", safeInitial("  \u0301a"))
        assertEquals("?", safeInitial("?"))
        assertEquals("", safeInitial(""))
    }
}
