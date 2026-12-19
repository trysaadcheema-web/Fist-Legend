package com.fistlegend.game.data.content

data class Achievement(val id: String, val title: String, val detail: String, val coinReward: Int, val xpReward: Int)

object AchievementCatalog {
    val all = listOf(
        "first_bell" to "First Bell", "first_win" to "First Victory", "five_wins" to "Circuit Regular", "ten_wins" to "Crowd Favorite", "twenty_wins" to "Arena Legend",
        "combo_3" to "Three Beat", "combo_5" to "Combo Craft", "combo_10" to "Perfect Rhythm", "special" to "Signature Moment", "perfect" to "Untouched",
        "story_1" to "Chapter One", "story_5" to "Halfway There", "story_10" to "Circuit Champion", "gym_1" to "First Session", "gym_5" to "Gym Regular",
        "gym_20" to "Dedicated", "level_5" to "Rising Star", "level_10" to "Contender", "level_20" to "Legend Rank", "style_2" to "Cross Trained",
        "style_4" to "Open Mind", "moves_5" to "Move Student", "moves_20" to "Move Master", "coins_1000" to "Pocket Change", "coins_5000" to "Prize Purse",
        "store_1" to "First Purchase", "store_10" to "Collector", "cup_1" to "Cup Debut", "cup_win" to "Cup Champion", "daily_7" to "Seven Day Streak"
    ).mapIndexed { index, (id, title) ->
        Achievement(id, title, "Complete the ${title.lowercase()} milestone.", 50 + (index % 5) * 25, 40 + (index % 4) * 20)
    }
}
