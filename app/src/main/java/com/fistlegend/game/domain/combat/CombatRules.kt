package com.fistlegend.game.domain.combat

import kotlin.math.max

object CombatRules {
    fun comboScale(comboCount: Int): Float = (1f - max(0, comboCount - 1) * 0.08f).coerceAtLeast(0.55f)

    fun damage(
        baseDamage: Float,
        attackPower: Float,
        defense: Float,
        comboCount: Int = 1,
        blocked: Boolean = false,
        variance: Float = 1f
    ): Int {
        val mitigation = 0.55f + 0.45f * defense.coerceAtLeast(0.1f)
        val chip = if (blocked) 0.22f else 1f
        return max(1, (baseDamage.coerceAtLeast(0f) * attackPower.coerceAtLeast(0f) *
            variance.coerceIn(0.5f, 1.5f) * comboScale(comboCount) * chip / mitigation).toInt())
    }
}
