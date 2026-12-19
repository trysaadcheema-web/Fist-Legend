package com.fistlegend.game.data.content

data class ArenaDefinition(val id: String, val name: String, val mood: String)
data class WeaponDefinition(val id: String, val name: String, val damage: Int, val speed: Int, val reach: Int, val durability: Int)
data class GymEquipment(val id: String, val name: String, val trainingBonus: Int, val drills: List<String>)
data class CustomizationItem(val id: String, val layer: String, val name: String, val colorHex: Long, val rarity: String)

object ArenaCatalog {
    val arenas = listOf(
        ArenaDefinition("dojo", "Lantern Dojo", "Warm lanterns over a quiet night courtyard"),
        ArenaDefinition("rooftop", "Rainline Rooftop", "Cool city lights and drifting rain"),
        ArenaDefinition("bamboo", "Bamboo Passage", "Swaying green stalks and falling leaves"),
        ArenaDefinition("harbor", "Dusk Harbor", "Dock silhouettes against the water"),
        ArenaDefinition("mountain", "Cloud Temple", "Soft mist and drifting petals"),
        ArenaDefinition("neon", "Pulse Arena", "Neon rails and a cheering crowd")
    )
}

object WeaponCatalog {
    val weapons = listOf(
        WeaponDefinition("practice_staff", "Practice Staff", 12, 8, 24, 100),
        WeaponDefinition("nunchaku", "Training Nunchaku", 10, 15, 14, 80),
        WeaponDefinition("tonfa_pair", "Oak Tonfa", 11, 12, 12, 110),
        WeaponDefinition("training_blade", "Blunt Training Blade", 14, 9, 20, 90),
        WeaponDefinition("padded_knuckles", "Padded Knuckles", 9, 16, 8, 70),
        WeaponDefinition("short_staff", "Twin Short Staffs", 13, 12, 16, 100)
    )
}

object GymCatalog {
    val equipment = listOf(
        GymEquipment("heavy_bag", "Heavy Bag", 2, listOf("Power timing", "Guard recovery")),
        GymEquipment("speed_bag", "Speed Bag", 2, listOf("Rhythm taps", "Quick hands")),
        GymEquipment("gym_weights", "Travel Weights", 1, listOf("Strength circuit", "Endurance hold")),
        GymEquipment("focus_mat", "Focus Mat", 2, listOf("Breath balance", "Focus hold")),
        GymEquipment("dojo_mats", "Dojo Mats", 1, listOf("Footwork ladder", "Safe falls")),
        GymEquipment("wood_dummy", "Wooden Practice Dummy", 2, listOf("Combo memory", "Counter drill")),
        GymEquipment("reflex_lights", "Reflex Lanterns", 2, listOf("Dodge reaction", "Target switch")),
        GymEquipment("hill_rope", "Hill Climb Rope", 2, listOf("Stamina climb", "Breath recovery"))
    )
}

object CustomizationCatalog {
    private val palette = listOf(0xFFB7443E, 0xFF337B68, 0xFF355C91, 0xFF9A6A2F, 0xFF75468B)
    private val layers = listOf("hair", "head_accessory", "top", "bottom", "gloves", "shoes", "back_accessory", "weapon")
    val items: List<CustomizationItem> = layers.flatMapIndexed { layerIndex, layer ->
        (1..25).map { variant ->
            val names = listOf("Ember", "Jade", "Storm", "Dusk", "Cloud")
            val rarity = when { variant % 20 == 0 -> "Legendary"; variant % 8 == 0 -> "Epic"; variant % 4 == 0 -> "Rare"; else -> "Common" }
            CustomizationItem("${layer}_$variant", layer, "${names[(variant + layerIndex) % names.size]} ${layer.replace('_', ' ')} ${variant.toString().padStart(2, '0')}", palette[(variant + layerIndex) % palette.size], rarity)
        }
    }
}
