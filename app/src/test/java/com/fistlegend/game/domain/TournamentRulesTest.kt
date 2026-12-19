package com.fistlegend.game.domain

import com.fistlegend.game.domain.tournament.Entrant
import com.fistlegend.game.domain.tournament.TournamentRules
import com.fistlegend.game.domain.tournament.VirtualBetRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TournamentRulesTest {
    @Test fun fourEntrantsAdvanceToSingleChampion() {
        val entrants = (1..4).map { Entrant("p$it", "Player $it") }
        var state = TournamentRules.seed(entrants, seed = 4)
        while (state.champion == null) {
            val match = state.activeMatch!!
            state = TournamentRules.resolve(state, match.round, match.slot, match.first!!.id)
            if (state.champion == null && state.activeMatch != null) {
                val next = state.activeMatch!!
                state = TournamentRules.resolve(state, next.round, next.slot, next.second!!.id)
            }
        }
        assertTrue(entrants.any { it.id == state.champion?.id })
    }

    @Test fun oddEntrantsReceiveByeAndStillProduceChampion() {
        val entrants = (1..5).map { Entrant("p$it", "Player $it") }
        var state = TournamentRules.seed(entrants, seed = 2)
        while (state.champion == null) {
            val match = state.activeMatch!!
            state = TournamentRules.resolve(state, match.round, match.slot, match.first!!.id)
        }
        assertTrue(entrants.any { it.id == state.champion?.id })
    }

    @Test fun virtualStakeIsEscrowedAndSettledOnce() {
        val opened = VirtualBetRules.open("match-1", "a", 500, "b", 300, 100)!!
        assertEquals(400, opened.firstWallet)
        assertEquals(200, opened.secondWallet)
        val settled = VirtualBetRules.settle(opened, "b")!!
        assertEquals(400, settled.secondWallet)
        assertNull(VirtualBetRules.settle(settled, "b"))
        assertNull(VirtualBetRules.open("match-2", "a", 100, "b", 500, 60))
    }
}
