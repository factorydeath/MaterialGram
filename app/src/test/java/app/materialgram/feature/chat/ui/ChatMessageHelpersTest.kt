package app.materialgram.feature.chat.ui

import app.materialgram.core.settings.FilterPrefs
import app.materialgram.core.settings.ShadowBanned
import app.materialgram.core.ui.component.CustomEmojiSpan
import app.materialgram.feature.chat.data.MediaItem
import app.materialgram.feature.chat.data.MediaKind
import app.materialgram.feature.chat.data.MessageFilters
import app.materialgram.feature.chat.data.MessageItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageHelpersTest {

    @Test
    fun `merge preserves multiple pending messages and deduplicates stabilized vs history`() {
        val pendingA = MessageItem(id = 0L, chatId = 1L, text = "p1", isOutgoing = true, date = 10, stableKey = 101L)
        val pendingB = MessageItem(id = 0L, chatId = 1L, text = "p2", isOutgoing = true, date = 11, stableKey = 102L)
        val stabilized = MessageItem(id = 50L, chatId = 1L, text = "live", isOutgoing = true, date = 9, stableKey = 100L)
        val fromHistoryDup = MessageItem(id = 50L, chatId = 1L, text = "stale", isOutgoing = true, date = 9, stableKey = 0L)
        val older = MessageItem(id = 40L, chatId = 1L, text = "old", isOutgoing = false, date = 8, stableKey = 0L)

        val merged = mergeAndOrderChatMessages(listOf(pendingA, pendingB, stabilized, fromHistoryDup, older))

        assertEquals(4, merged.size)
        assertEquals(0L, merged[0].id)
        assertEquals(0L, merged[1].id)
        assertEquals(listOf(101L, 102L), merged.take(2).map { it.stableKey })
        assertEquals(50L, merged[2].id)
        assertEquals("live", merged[2].text)
        assertEquals(40L, merged[3].id)
    }

    @Test
    fun `shiftCustomEmojis adjusts offsets for leading whitespace and drops out of bounds`() {
        val raw = "   hello ⭐ world   "
        val trimmed = raw.trim()
        val spans = listOf(
            CustomEmojiSpan(offset = 1, length = 1, id = 1L), // inside leading whitespace -> drop
            CustomEmojiSpan(offset = 9, length = 1, id = 2L), // '⭐' in trimmed -> offset 6
            CustomEmojiSpan(offset = 17, length = 1, id = 3L), // trailing whitespace -> drop
        )

        val shifted = shiftCustomEmojis(raw, trimmed, spans)

        assertEquals(listOf(CustomEmojiSpan(offset = 6, length = 1, id = 2L)), shifted)
    }

    @Test
    fun `message filters hide shadow banned and blocked incoming users but keep outgoing`() {
        val prefs = FilterPrefs(
            enabled = true,
            sharedInChats = true,
            hideBlocked = true,
            patterns = listOf("/spam\\d+/"),
            shadowBanned = listOf(ShadowBanned(userId = 77L, name = "Troll")),
        )
        val shadowMsg = MessageItem(id = 1L, chatId = 10L, text = "hi", isOutgoing = false, date = 1, senderUserId = 77L)
        val blockedMsg = MessageItem(id = 2L, chatId = 10L, text = "yo", isOutgoing = false, date = 2, senderUserId = 88L)
        val patternMsg = MessageItem(id = 3L, chatId = 10L, text = "buy spam123 now", isOutgoing = false, date = 3, senderUserId = 99L)
        val cleanMsg = MessageItem(id = 4L, chatId = 10L, text = "normal text", isOutgoing = false, date = 4, senderUserId = 99L)
        val ownMsg = MessageItem(id = 5L, chatId = 10L, text = "spam999", isOutgoing = true, date = 5, senderUserId = 77L)

        assertTrue(MessageFilters.isHidden(shadowMsg, prefs, blockedUserIds = setOf(88L)))
        assertTrue(MessageFilters.isHidden(blockedMsg, prefs, blockedUserIds = setOf(88L)))
        assertTrue(MessageFilters.isHidden(patternMsg, prefs, blockedUserIds = setOf(88L)))
        assertFalse(MessageFilters.isHidden(cleanMsg, prefs, blockedUserIds = setOf(88L)))
        assertFalse(MessageFilters.isHidden(ownMsg, prefs, blockedUserIds = setOf(88L)))
    }

    @Test
    fun `audio documents are excluded from in-app video viewer`() {
        val mp3Doc = MediaItem(
            kind = MediaKind.DOCUMENT,
            fileId = 1,
            previewFileId = null,
            width = 0,
            height = 0,
            name = "track.mp3",
            mimeType = "audio/mpeg",
            size = 1024L,
            miniThumb = null,
        )
        val mkvDoc = MediaItem(
            kind = MediaKind.DOCUMENT,
            fileId = 2,
            previewFileId = null,
            width = 1280,
            height = 720,
            name = "clip.mkv",
            mimeType = "video/x-matroska",
            size = 2048L,
            miniThumb = null,
        )
        val mp4Media = MediaItem(
            kind = MediaKind.VIDEO,
            fileId = 3,
            previewFileId = null,
            width = 1280,
            height = 720,
            name = "vid.mp4",
            mimeType = "video/mp4",
            size = 4096L,
            miniThumb = null,
        )

        assertFalse(isInAppPlayable(mp3Doc))
        assertTrue(isInAppPlayable(mkvDoc))
        assertFalse(isInAppPlayable(mp4Media)) // handled directly via MediaKind.VIDEO
    }
}
