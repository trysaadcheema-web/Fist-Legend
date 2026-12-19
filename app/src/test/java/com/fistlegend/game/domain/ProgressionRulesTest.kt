package com.fistlegend.game.domain

import com.fistlegend.game.domain.progression.EconomyRules
import com.fistlegend.game.domain.progression.ProgressionRules
import com.fistlegend.game.domain.combat.CombatRules
import com.fistlegend.game.game.ai.AiProfile
import com.fistlegend.game.data.content.MoveCatalog
import com.fistlegend.game.game.engine.FightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionRulesTest {
    @Test fun xpCarriesAcrossMultipleLevels() {
        assertEquals(3 to 100, ProgressionRules.levelAfterAward(1, 0, 350))
    }

    @Test fun purchaseRejectsInsufficientFundsAndNeverGoesNegative() {
        assertNull(EconomyRules.purchase(20, 21))
        assertEquals(0, EconomyRules.purchase(20, 20))
        assertTrue(EconomyRules.canAfford(0, 0))
    }

    @Test fun rewardsRejectNegativeInputs() {
        assertEquals(1 to 0, ProgressionRules.levelAfterAward(1, 0, -10))
        assertNull(EconomyRules.purchase(-1, 0))
    }

    @Test fun comboScalingHasFloorAndBlocksRemainChipDamage() {
        assertTrue(CombatRules.damage(10f, 1f, 1f, comboCount = 1) > CombatRules.damage(10f, 1f, 1f, comboCount = 8))
        assertTrue(CombatRules.damage(10f, 1f, 1f, blocked = true) in 1..3)
        assertEquals(.55f, CombatRules.comboScale(20), .0001f)
    }

    @Test fun higherAiTierReactsFasterAndUsesDeeperCombos() {
        val easy = AiProfile(0)
        val boss = AiProfile(3)
        assertTrue(boss.reactionSeconds < easy.reactionSeconds)
        assertTrue(boss.aggression > easy.aggression)
        assertTrue(boss.maxComboDepth > easy.maxComboDepth)
    }

    @Test fun everyStyleHasACompleteMovePath() {
        FightStyle.entries.forEach { style ->
            assertEquals(12, MoveCatalog.moves.count { it.styleId == style.name.lowercase() })
        }
    }
}
