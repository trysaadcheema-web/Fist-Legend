package com.fistlegend.game.game.ai

data class AiProfile(val tier: Int) {
    val reactionSeconds: Float get() = (0.25f - tier.coerceIn(0, 3) * 0.045f).coerceAtLeast(0.10f)
    val aggression: Float get() = 0.38f + tier.coerceIn(0, 3) * 0.12f
    val blockChance: Float get() = 0.18f + tier.coerceIn(0, 3) * 0.10f
    val specialChance: Float get() = 0.08f + tier.coerceIn(0, 3) * 0.12f
    val maxComboDepth: Int get() = 2 + tier.coerceIn(0, 3)
}
