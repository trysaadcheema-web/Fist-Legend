package com.fistlegend.game.data.content

/** Data-only move descriptions; tuning content can grow without coupling it to screen code. */
data class MoveDefinition(
    val id: String,
    val styleId: String,
    val name: String,
    val category: MoveCategory,
    val damage: Int,
    val startupFrames: Int,
    val recoveryFrames: Int,
    val energyCost: Int = 0
)

enum class MoveCategory { LIGHT, HEAVY, KICK, DEFENSE, SPECIAL, ULTIMATE }

object MoveCatalog {
    private val styleSeeds = listOf(
        Triple("kung_fu", "Flowing Palm", 8), Triple("boxing", "Quick Jab", 7),
        Triple("muay_thai", "Roundhouse", 10), Triple("karate", "Straight Line", 9),
        Triple("taekwondo", "Rising Arc", 8), Triple("judo", "Balance Break", 9),
        Triple("capoeira", "Rhythm Kick", 8)
    )
    private val forms = listOf(
        Triple("light", "Quick Strike", MoveCategory.LIGHT),
        Triple("heavy", "Power Strike", MoveCategory.HEAVY),
        Triple("low", "Low Sweep", MoveCategory.KICK),
        Triple("high", "High Kick", MoveCategory.KICK),
        Triple("launcher", "Rising Launcher", MoveCategory.HEAVY),
        Triple("counter", "Measured Counter", MoveCategory.DEFENSE),
        Triple("dash", "Quick Step", MoveCategory.DEFENSE),
        Triple("special_a", "Signature Art", MoveCategory.SPECIAL),
        Triple("special_b", "Focused Breaker", MoveCategory.SPECIAL),
        Triple("ultimate", "Legend Technique", MoveCategory.ULTIMATE),
        Triple("follow_up", "Flowing Follow-up", MoveCategory.LIGHT),
        Triple("finisher", "Circuit Finisher", MoveCategory.HEAVY)
    )

    val moves: List<MoveDefinition> = styleSeeds.flatMapIndexed { styleIndex, (styleId, signature, baseDamage) ->
        forms.mapIndexed { index, (id, label, category) ->
            MoveDefinition(
                id = "${styleId}_$id", styleId = styleId,
                name = if (index == 7) signature else "$label ${styleId.replace('_', ' ').lowercase().split(' ').joinToString(" ") { word -> word.replaceFirstChar { char -> char.uppercase() } }}",
                category = category,
                damage = baseDamage + index + styleIndex / 2,
                startupFrames = 5 + index * 2,
                recoveryFrames = 10 + index * 2,
                energyCost = when (category) { MoveCategory.SPECIAL -> 25; MoveCategory.ULTIMATE -> 60; else -> 0 }
            )
        }
    }

    val starterMoves: List<MoveDefinition> = moves.filter { it.category == MoveCategory.LIGHT || it.category == MoveCategory.KICK }
}
