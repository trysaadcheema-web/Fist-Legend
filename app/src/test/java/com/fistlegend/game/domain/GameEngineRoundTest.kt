package com.fistlegend.game.domain

import com.fistlegend.game.game.engine.GameEngine
import com.fistlegend.game.game.engine.InputState
import com.fistlegend.game.game.engine.ROSTER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineRoundTest {
    @Test fun firstRoundResetsAndSecondWinEndsBestOfThree() {
        val engine = GameEngine(ROSTER[0], ROSTER[1], vsCpu = false)
        engine.p2.hp = 0
        engine.update(1f / 60f, InputState(), InputState())
        assertTrue(engine.betweenRounds)
        assertFalse(engine.over)
        repeat(20) { engine.update(.2f, InputState(), InputState()) }
        assertEquals(2, engine.roundNumber)
        assertEquals(engine.p1.maxHp, engine.p1.hp)
        assertEquals(engine.p2.maxHp, engine.p2.hp)
        engine.p2.hp = 0
        engine.update(1f / 60f, InputState(), InputState())
        assertTrue(engine.over)
        assertEquals(1, engine.winner)
        assertEquals(2, engine.p1RoundWins)
    }
}
