package com.fistlegend.game.domain.tournament

import kotlin.random.Random

data class Entrant(val id: String, val name: String)
data class BracketMatch(val round: Int, val slot: Int, val first: Entrant?, val second: Entrant?, val winner: Entrant? = null)
data class BracketState(val rounds: List<List<BracketMatch>>) {
    val champion: Entrant? get() = rounds.lastOrNull()?.singleOrNull()?.winner
    val activeMatch: BracketMatch? get() = rounds.flatten().firstOrNull { it.winner == null && it.first != null && it.second != null }
    val spectators: List<Entrant> get() {
        val inMatch = activeMatch?.let { setOf(it.first?.id, it.second?.id) }.orEmpty()
        return rounds.firstOrNull().orEmpty().flatMap { listOfNotNull(it.first, it.second) }.distinctBy { it.id }.filter { it.id !in inMatch }
    }
}

object TournamentRules {
    fun seed(entrants: List<Entrant>, seed: Int = 1): BracketState {
        require(entrants.size >= 2) { "A tournament needs at least two entrants" }
        require(entrants.map { it.id }.distinct().size == entrants.size) { "Entrant IDs must be unique" }
        val shuffled = entrants.shuffled(Random(seed))
        var size = 1
        while (size < shuffled.size) size *= 2
        val byeCount = size - shuffled.size
        val firstRound = (0 until size / 2).map { slot ->
            val a: Entrant?
            val b: Entrant?
            if (slot < byeCount) {
                a = shuffled[slot]
                b = null
            } else {
                val source = byeCount + (slot - byeCount) * 2
                a = shuffled.getOrNull(source)
                b = shuffled.getOrNull(source + 1)
            }
            BracketMatch(0, slot, a, b, if (a == null || b == null) a ?: b else null)
        }
        val rounds = mutableListOf(firstRound)
        var matchCount = firstRound.size / 2
        var round = 1
        while (matchCount > 0) {
            rounds += List(matchCount) { BracketMatch(round, it, null, null) }
            matchCount /= 2
            round++
        }
        var state = BracketState(rounds)
        state = advanceByes(state)
        return state
    }

    fun resolve(state: BracketState, matchRound: Int, slot: Int, winnerId: String): BracketState {
        val match = state.rounds.getOrNull(matchRound)?.getOrNull(slot) ?: return state
        require(match.winner == null && match.first != null && match.second != null) { "Match is not ready" }
        val winner = listOfNotNull(match.first, match.second).firstOrNull { it.id == winnerId }
            ?: throw IllegalArgumentException("Winner must be a participant")
        val rounds = state.rounds.map { it.toMutableList() }.toMutableList()
        rounds[matchRound][slot] = match.copy(winner = winner)
        val nextRound = matchRound + 1
        if (nextRound < rounds.size) {
            val nextSlot = slot / 2
            val target = rounds[nextRound][nextSlot]
            rounds[nextRound][nextSlot] = if (slot % 2 == 0) target.copy(first = winner) else target.copy(second = winner)
        }
        return advanceByes(BracketState(rounds))
    }

    private fun advanceByes(input: BracketState): BracketState {
        var state = input
        var changed: Boolean
        do {
            changed = false
            state.rounds.forEachIndexed { roundIndex, matches ->
                matches.forEach { match ->
                    if (match.winner == null && (match.first == null) != (match.second == null)) {
                        state = resolveBye(state, roundIndex, match.slot, match.first ?: match.second!!)
                        changed = true
                    }
                }
            }
        } while (changed)
        return state
    }

    private fun resolveBye(state: BracketState, round: Int, slot: Int, winner: Entrant): BracketState {
        val rounds = state.rounds.map { it.toMutableList() }.toMutableList()
        val match = rounds[round][slot]
        rounds[round][slot] = match.copy(winner = winner)
        if (round + 1 < rounds.size) {
            val target = rounds[round + 1][slot / 2]
            rounds[round + 1][slot / 2] = if (slot % 2 == 0) target.copy(first = winner) else target.copy(second = winner)
        }
        return BracketState(rounds)
    }
}

data class BetEscrow(val matchId: String, val stake: Int, val firstId: String, val secondId: String, val settled: Boolean = false)
data class BetSettlement(val escrow: BetEscrow, val firstWallet: Int, val secondWallet: Int)

object VirtualBetRules {
    fun open(matchId: String, firstId: String, firstWallet: Int, secondId: String, secondWallet: Int, stake: Int): BetSettlement? {
        if (matchId.isBlank() || firstId == secondId || stake <= 0 || stake > firstWallet / 2 || stake > secondWallet / 2) return null
        return BetSettlement(BetEscrow(matchId, stake, firstId, secondId), firstWallet - stake, secondWallet - stake)
    }

    /** Host result is applied exactly once; the winner receives both equal stakes. */
    fun settle(settlement: BetSettlement, winnerId: String): BetSettlement? {
        if (settlement.escrow.settled || winnerId !in setOf(settlement.escrow.firstId, settlement.escrow.secondId)) return null
        val pot = settlement.escrow.stake * 2
        val next = settlement.escrow.copy(settled = true)
        return if (winnerId == next.firstId) settlement.copy(escrow = next, firstWallet = settlement.firstWallet + pot)
        else settlement.copy(escrow = next, secondWallet = settlement.secondWallet + pot)
    }

    fun refund(settlement: BetSettlement): BetSettlement? = if (settlement.escrow.settled) null else settlement.copy(
        escrow = settlement.escrow.copy(settled = true),
        firstWallet = settlement.firstWallet + settlement.escrow.stake,
        secondWallet = settlement.secondWallet + settlement.escrow.stake
    )
}
