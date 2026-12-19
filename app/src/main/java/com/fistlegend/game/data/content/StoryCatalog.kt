package com.fistlegend.game.data.content

data class StoryChapter(val number: Int, val title: String, val setup: String, val opponentId: String, val reward: Int)

object StoryCatalog {
    val chapters = listOf(
        StoryChapter(1, "First Bell", "A lantern-lit courtyard offers one newcomer a chance to prove their resolve.", "tiger", 90),
        StoryChapter(2, "Quiet Footsteps", "A silent karate student guards the road to the old training hall.", "hawk", 110),
        StoryChapter(3, "Harbor Promise", "At dusk, the dock crew asks for a friendly test of strength.", "orin", 130),
        StoryChapter(4, "Bamboo Path", "A forest keeper teaches that patience can be faster than a rush.", "toma", 150),
        StoryChapter(5, "Eight Count", "A visiting ring tactician reads every movement in the neon glow.", "vesper", 170),
        StoryChapter(6, "High Wind", "A courier challenges you above the city, where footing matters.", "mira", 190),
        StoryChapter(7, "Forge Lesson", "The mountain smith welcomes a test with careful, measured strikes.", "batu", 220),
        StoryChapter(8, "Turning Point", "The arena crowd falls quiet as the circuit's gatekeeper steps forward.", "rook", 250),
        StoryChapter(9, "Afterimage", "A capoeira master turns the underground arena into a moving puzzle.", "nyx", 300),
        StoryChapter(10, "Legend's Dawn", "At last, Sol Ardent offers a final bout and a place among the legends.", "sol", 500)
    )

    val loadingTips = listOf(
        "Block just before impact to turn defense into momentum.", "Short combos recover faster than a missed heavy strike.",
        "Use movement to choose the distance of an exchange.", "Special techniques need energy; save them for a clear opening.",
        "Every fighting style has a different rhythm.", "A calm guard can interrupt a long attack string.",
        "Training raises attributes used in every fight.", "Practice the timing of a counter before chasing damage.",
        "A sweep can change the pace of a close-range fight.", "Keep a little space after a big move to recover safely.",
        "Story replay still earns coins and experience.", "Higher move levels add strength and improve follow-ups.",
        "Taekwondo shines at long range.", "Judo rewards patience when rivals rush in.",
        "Capoeira uses rhythm to hide its approach.", "Muay Thai specializes in powerful close-range attacks.",
        "Boxing is strongest when you keep the pressure measured.", "Karate rewards direct, well-timed attacks.",
        "Kung Fu links flowing strikes into flexible sequences.", "Virtual coins are earned through play and never have cash value."
    )
}
