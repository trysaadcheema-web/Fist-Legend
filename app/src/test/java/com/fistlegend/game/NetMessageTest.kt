package com.fistlegend.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetMessageTest {
    @Test fun versionedInputRoundTrips() {
        val input = NetMessage(left = true, punch = true, grab = true, weapon = true, jump = true, paused = true, resultWinner = 2, name = "Kael", charId = "player", ready = true)
        val decoded = NetMessage.decode(input.encode())
        assertTrue(decoded.left)
        assertTrue(decoded.punch)
        assertEquals("Kael", decoded.name)
        assertEquals("player", decoded.charId)
        assertTrue(decoded.ready)
        assertTrue(decoded.grab)
        assertTrue(decoded.weapon)
        assertTrue(decoded.jump)
        assertTrue(decoded.paused)
        assertEquals(2, decoded.resultWinner)
    }

    @Test fun unknownVersionIsRejectedAsNeutralInput() {
        val decoded = NetMessage.decode("FL99|1|1|1|1|1|1|x|x|1|1")
        assertFalse(decoded.left)
        assertFalse(decoded.punch)
    }
}
