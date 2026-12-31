package com.liteplane.eqify

import org.junit.Assert.*
import org.junit.Test

class MediaNotificationRulesTest {
    @Test fun onlyPlayersCount() {
        assertTrue(MediaNotificationRules.isPlayer(true, null, null))
        assertTrue(MediaNotificationRules.isPlayer(false, "transport", null))
        assertTrue(MediaNotificationRules.isPlayer(false, null, "android.app.Notification\$MediaStyle"))
        assertTrue(MediaNotificationRules.isPlayer(false, null, "android.app.Notification\$DecoratedMediaCustomViewStyle"))
        assertFalse(MediaNotificationRules.isPlayer(false, "social", "android.app.Notification\$BigPictureStyle"))
        assertFalse(MediaNotificationRules.isPlayer(false, null, null))
    }

    @Test fun picksThePlayingOneThenTheNewest() {
        val players = listOf("old" to 1L, "playing" to 2L, "new" to 3L)
        assertEquals("playing", MediaNotificationRules.pick(players, { it.first == "playing" }, { it.second })?.first)
        assertEquals("new", MediaNotificationRules.pick(players, { false }, { it.second })?.first)
        assertNull(MediaNotificationRules.pick(emptyList<Pair<String, Long>>(), { true }, { it.second }))
    }
}
