package com.opentune.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportTest {
    @Test fun trialEndsAfterExactlyTwoDays() {
        val premium = com.opentune.ui.settings.Premium
        val start = 1900000000000L
        val end = start + 172800000L
        assertFalse(premium.trialValid(end, start - 1))
        assertTrue(premium.trialValid(end, start))
        assertTrue(premium.trialValid(end, end - 1))
        assertFalse(premium.trialValid(end, end))
        assertFalse(premium.trialValid(0L, start))
    }

    private fun days(value: Long) = java.util.concurrent.TimeUnit.DAYS.toMillis(value)

    @Test fun communityPromptWaitsForFiveDaysOfUse() {
        assertFalse(Support.shouldAsk(false, 4, 0, days(100)))
        assertTrue(Support.shouldAsk(false, 5, 0, days(100)))
    }
    @Test fun communityPromptNeverRepeatsWithinThirtyDays() {
        assertFalse(Support.shouldAsk(false, 40, days(100), days(129)))
        assertTrue(Support.shouldAsk(false, 40, days(100), days(130)))
        assertFalse(Support.shouldAsk(false, 40, days(100), days(99)))
    }
    @Test fun discordInviteWaitsForTenDaysOfUse() {
        assertFalse(Support.shouldAsk(false, 9, 0, days(100), Support.Invite.DISCORD.daysBefore))
        assertTrue(Support.shouldAsk(false, 10, 0, days(100), Support.Invite.DISCORD.daysBefore))
    }
    @Test fun optOutIsPermanent() {
        assertFalse(Support.shouldAsk(true, 400, days(100), days(500)))
    }
}
