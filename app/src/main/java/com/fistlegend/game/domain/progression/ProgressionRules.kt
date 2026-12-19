package com.fistlegend.game.domain.progression

/** Shared progression formulas kept independent of Android and Compose. */
object ProgressionRules {
    fun xpToNextLevel(level: Int): Int = 100 + (level.coerceAtLeast(1) - 1) * 50

    fun levelAfterAward(level: Int, currentXp: Int, award: Int): Pair<Int, Int> {
        var nextLevel = level.coerceAtLeast(1)
        var xp = (currentXp + award.coerceAtLeast(0)).coerceAtLeast(0)
        while (xp >= xpToNextLevel(nextLevel)) {
            xp -= xpToNextLevel(nextLevel)
            nextLevel++
        }
        return nextLevel to xp
    }
}

/** Virtual coin transactions never permit a negative wallet or overspending. */
object EconomyRules {
    fun canAfford(wallet: Int, price: Int): Boolean = wallet >= 0 && price >= 0 && wallet >= price
    fun purchase(wallet: Int, price: Int): Int? = if (canAfford(wallet, price)) wallet - price else null
    fun winnings(wallet: Int, stake: Int): Int? = if (canAfford(wallet, stake)) wallet + stake else null
}
