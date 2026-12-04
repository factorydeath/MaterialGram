package app.materialgram.feature.chat.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InlineQueryParserTest {

    @Test
    fun `username with query is parsed`() {
        val parsed = parseInlineQuery("@durov telegram")

        assertEquals("durov", parsed?.username)
        assertEquals("telegram", parsed?.query)
    }

    @Test
    fun `empty query after space is allowed`() {
        val parsed = parseInlineQuery("@durov ")

        assertEquals("durov", parsed?.username)
        assertEquals("", parsed?.query)
    }

    @Test
    fun `query keeps inner spaces and line breaks`() {
        val parsed = parseInlineQuery("@wiki\nfirst line\nsecond")

        assertEquals("wiki", parsed?.username)
        assertEquals("first line\nsecond", parsed?.query)
    }

    @Test
    fun `username without separator does not start inline mode`() {
        assertNull(parseInlineQuery("@durov"))
    }

    @Test
    fun `mention in the middle does not start inline mode`() {
        assertNull(parseInlineQuery("hello @durov query"))
    }

    @Test
    fun `username must start with a letter`() {
        assertNull(parseInlineQuery("@1durov query"))
    }

    @Test
    fun `username length is bounded`() {
        assertNull(parseInlineQuery("@" + "a".repeat(33) + " query"))
    }

    @Test
    fun `query may contain punctuation and emoji`() {
        val parsed = parseInlineQuery("@bot привет, мир! 🚀")

        assertEquals("привет, мир! 🚀", parsed?.query)
    }
}
