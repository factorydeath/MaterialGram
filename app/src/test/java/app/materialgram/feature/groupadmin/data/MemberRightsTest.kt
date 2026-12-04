package app.materialgram.feature.groupadmin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberRightsTest {

    @Test
    fun `basic group admin gets only applicable rights`() {
        val rights = AdminRightsState.defaults(ManagedChatKind.BASIC_GROUP).maskedFor(ManagedChatKind.BASIC_GROUP)

        assertTrue(rights.canChangeInfo)
        assertTrue(rights.canDeleteMessages)
        assertTrue(rights.canInviteUsers)
        assertTrue(rights.canRestrictMembers)
        assertTrue(rights.canPinMessages)
        assertTrue(rights.canManageTags)
        assertFalse(rights.canPostMessages)
        assertFalse(rights.canEditMessages)
        assertFalse(rights.canPromoteMembers)
        assertFalse(rights.isAnonymous)
    }

    @Test
    fun `supergroup admin cannot get channel-only rights`() {
        val dto = AdminRightsState.defaults(ManagedChatKind.SUPERGROUP).toDto(ManagedChatKind.SUPERGROUP)

        assertTrue(dto.canManageChat)
        assertTrue(dto.canPinMessages)
        assertTrue(dto.canManageTopics)
        assertFalse(dto.canPostMessages)
        assertFalse(dto.canEditMessages)
        assertFalse(dto.canManageDirectMessages)
    }

    @Test
    fun `channel admin cannot get pin topics tags or anonymity`() {
        val dto = AdminRightsState.defaults(ManagedChatKind.CHANNEL).toDto(ManagedChatKind.CHANNEL)

        assertTrue(dto.canManageChat)
        assertTrue(dto.canPostMessages)
        assertTrue(dto.canEditMessages)
        assertTrue(dto.canManageDirectMessages)
        assertFalse(dto.canPinMessages)
        assertFalse(dto.canManageTopics)
        assertFalse(dto.canManageTags)
        assertFalse(dto.isAnonymous)
    }

    @Test
    fun `manage chat is implied by any other right`() {
        val dto = AdminRightsState(canDeleteMessages = true).toDto(ManagedChatKind.SUPERGROUP)

        assertTrue(dto.canManageChat)
    }

    @Test
    fun `empty rights stay empty`() {
        assertFalse(AdminRightsState().hasAnyRight)
        assertFalse(AdminRightsState().toDto(ManagedChatKind.SUPERGROUP).canManageChat)
    }

    @Test
    fun `available filters follow chat capabilities`() {
        val basic = permissions(ManagedChatKind.BASIC_GROUP).availableFilters
        val channel = permissions(ManagedChatKind.CHANNEL).availableFilters
        val supergroup = permissions(ManagedChatKind.SUPERGROUP).availableFilters

        assertEquals(listOf(MemberFilter.RECENT, MemberFilter.ADMINS, MemberFilter.BOTS), basic)
        assertEquals(
            listOf(MemberFilter.RECENT, MemberFilter.ADMINS, MemberFilter.BANNED, MemberFilter.BOTS),
            channel,
        )
        assertEquals(MemberFilter.entries, supergroup)
    }

    private fun permissions(kind: ManagedChatKind) = MemberPermissions(
        kind = kind,
        ownUserId = 1L,
        isOwner = true,
        isAdmin = false,
        canInvite = true,
        canRestrict = true,
        canPromote = true,
        canManageTags = true,
        canGetMembers = true,
        isForum = false,
    )
}
