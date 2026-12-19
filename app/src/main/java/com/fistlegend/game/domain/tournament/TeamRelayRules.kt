package com.fistlegend.game.domain.tournament

data class TeamSeriesResult(val playerWins: Int, val rivalWins: Int, val duelsPlayed: Int) {
    val complete: Boolean get() = playerWins >= 2 || rivalWins >= 2 || duelsPlayed >= 3
    val champion: String? get() = if (!complete) null else if (playerWins > rivalWins) "player" else "rival"
}

/** Best-of-three relay rules used by the local team duel mode. */
object TeamRelayRules {
    fun recordBout(previous: TeamSeriesResult, playerWon: Boolean): TeamSeriesResult {
        require(!previous.complete) { "Series is already complete" }
        return TeamSeriesResult(
            playerWins = previous.playerWins + if (playerWon) 1 else 0,
            rivalWins = previous.rivalWins + if (playerWon) 0 else 1,
            duelsPlayed = previous.duelsPlayed + 1
        )
    }
}
