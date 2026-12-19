package com.fistlegend.game.domain

import com.fistlegend.game.domain.tournament.TeamRelayRules
import com.fistlegend.game.domain.tournament.TeamSeriesResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamRelayRulesTest {
    @Test fun seriesStopsWhenEitherSideWinsTwoDuels() {
        val first = TeamRelayRules.recordBout(TeamSeriesResult(0, 0, 0), true)
        val second = TeamRelayRules.recordBout(first, true)
        assertTrue(second.complete)
        assertEquals("player", second.champion)
        assertEquals(2, second.duelsPlayed)
    }

    @Test fun tiedSeriesPlaysThirdDuelAndNamesChampion() {
        val first = TeamRelayRules.recordBout(TeamSeriesResult(0, 0, 0), true)
        val second = TeamRelayRules.recordBout(first, false)
        assertFalse(second.complete)
        val final = TeamRelayRules.recordBout(second, false)
        assertTrue(final.complete)
        assertEquals("rival", final.champion)
    }
}
