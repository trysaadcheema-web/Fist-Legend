package com.fistlegend.game.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import com.fistlegend.game.CardSurface
import com.fistlegend.game.FL
import com.fistlegend.game.FlScaleProvider
import com.fistlegend.game.FighterPreview
import com.fistlegend.game.FlBackdrop
import com.fistlegend.game.GhostButton
import com.fistlegend.game.PrimaryButton
import com.fistlegend.game.ArenaRenderer
import com.fistlegend.game.data.content.MoveCatalog
import com.fistlegend.game.data.content.StoryCatalog
import com.fistlegend.game.data.content.AchievementCatalog
import com.fistlegend.game.data.content.CustomizationCatalog
import com.fistlegend.game.data.database.MatchHistoryEntity
import com.fistlegend.game.data.save.PlayerSave
import com.fistlegend.game.data.save.PlayerSaveRepository
import com.fistlegend.game.domain.tournament.BetSettlement
import com.fistlegend.game.domain.tournament.VirtualBetRules
import com.fistlegend.game.domain.tournament.Entrant
import com.fistlegend.game.domain.tournament.TournamentRules
import com.fistlegend.game.domain.progression.ProgressionRules
import com.fistlegend.game.game.engine.FightStyle
import com.fistlegend.game.game.engine.BodyType
import com.fistlegend.game.game.engine.GameEngine
import com.fistlegend.game.game.engine.InputState
import com.fistlegend.game.game.engine.ROSTER
import com.fistlegend.game.game.engine.Screen
import kotlinx.coroutines.delay
import androidx.compose.runtime.withFrameNanos

private data class HubAction(val title: String, val subtitle: String, val screen: Screen, val tint: Color)
private data class ShopItem(val id: String, val title: String, val detail: String, val price: Int, val tint: Color, val rarity: String = "COMMON")

private val shopItems = listOf(
    ShopItem("dojo_top", "Dojo Wrap Jacket", "Rare outfit colorway", 140, FL.Ice),
    ShopItem("jade_sash", "Jade Sash", "Training accessory", 190, FL.Jade),
    ShopItem("practice_staff", "Practice Staff", "Blunt melee weapon", 320, FL.Gold),
    ShopItem("tonfa_pair", "Oak Tonfa", "Guard focused weapon", 420, FL.Ember),
    ShopItem("nunchaku", "Training Nunchaku", "Fast melee weapon", 510, FL.Ice),
    ShopItem("training_blade", "Blunt Training Blade", "Safe padded sword prop", 560, FL.Ember),
    ShopItem("padded_knuckles", "Padded Knuckles", "Short-range melee gear", 280, FL.Gold),
    ShopItem("short_staff", "Twin Short Staffs", "Balanced staff set", 470, FL.Jade),
    ShopItem("style_scroll", "Style Scroll", "Unlock a second style path", 600, FL.Gold),
    ShopItem("gym_weights", "Travel Weights", "Training bonus equipment", 250, FL.Jade),
    ShopItem("focus_mat", "Focus Mat", "Unlock meditation drill", 210, FL.Ice),
    ShopItem("speed_bag", "Speed Bag", "Rhythm training gear", 330, FL.Jade),
    ShopItem("heavy_bag", "Heavy Bag", "Strength training gear", 380, FL.Ember),
    ShopItem("dojo_banner", "Dojo Banner", "Cosmetic home banner", 160, FL.Gold),
    ShopItem("storm_gloves", "Storm Gloves", "Rare glove colorway", 230, FL.Ice),
    ShopItem("night_hood", "Night Hood", "Head accessory", 290, FL.Ember),
    ShopItem("mountain_boots", "Mountain Boots", "Footwear colorway", 260, FL.Gold),
    ShopItem("victory_pose", "Sunrise Salute", "Victory pose", 180, FL.Ember),
    ShopItem("wood_dummy", "Wooden Practice Dummy", "Technique and counter drills", 440, FL.Jade),
    ShopItem("reflex_lights", "Reflex Lanterns", "Unlock quick target drills", 390, FL.Gold),
    ShopItem("hill_rope", "Hill Climb Rope", "Endurance training equipment", 360, FL.Ember),
    ShopItem("dojo_mats", "Dojo Mats", "Footwork and safe-fall training", 300, FL.Ice)
) + CustomizationCatalog.items.map { item ->
    val variant = item.id.substringAfterLast('_').toIntOrNull() ?: 1
    val priceBase = when (item.rarity) { "Legendary" -> 1_800; "Epic" -> 1_050; "Rare" -> 560; else -> 240 }
    ShopItem(item.id, item.name, "${item.layer.replace('_', ' ')} • ${item.rarity}", priceBase + (variant % 5) * 35, Color(item.colorHex), item.rarity.uppercase())
}

@Composable
fun CinematicSplash(onComplete: () -> Unit) {
    var progress by remember { mutableIntStateOf(0) }
    var tipIndex by remember { mutableIntStateOf(0) }
    var frame by remember { mutableLongStateOf(0L) }
    var sceneIndex by remember { mutableIntStateOf(0) }
    val fighters = remember { ROSTER.shuffled().take(2) }
    val engine = remember { GameEngine(fighters[0], fighters[1], vsCpu = true) }
    val arenas = listOf("dojo", "rooftop", "bamboo", "harbor", "mountain", "neon")
    val renderer = remember(fighters[0].id, fighters[1].id, sceneIndex) { ArenaRenderer(fighters[0], fighters[1], arenas[sceneIndex]) }
    val startNs = remember { System.nanoTime() }
    LaunchedEffect(Unit) {
        var last = 0L
        while (progress < 100) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 1f / 60f else ((now - last) / 1_000_000_000f).coerceIn(0f, .05f)
                last = now
                val seconds = (now - startNs) / 1_000_000_000f
                engine.update(dt, InputState(punch = seconds % 1.15f < .09f, kick = seconds % 2.7f in .4f..0.5f), InputState())
                frame = now
                progress = (seconds * 10f).toInt().coerceIn(0, 100)
                tipIndex = ((seconds / 3f).toInt()).coerceIn(0, StoryCatalog.loadingTips.lastIndex)
                sceneIndex = ((seconds / 5f).toInt()).coerceIn(0, arenas.lastIndex)
            }
        }
        onComplete()
    }
    FlBackdrop {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                renderer.draw(this, engine, (frame - startNs) / 1_000_000_000f)
                drawRect(Color(0xB0000000))
                drawRect(Color(0xFF000000), topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(size.width, size.height * .07f))
                drawRect(Color(0xFF000000), topLeft = Offset(0f, size.height * .93f), size = androidx.compose.ui.geometry.Size(size.width, size.height * .07f))
            }
            val scale = minOf(maxWidth / 800.dp, maxHeight / 360.dp).coerceIn(0.8f, 1.35f)
            FlScaleProvider(scale) {
              Column(
                  Modifier.fillMaxSize().padding(horizontal = 24.dp * scale, vertical = 16.dp * scale),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FIST LEGEND", color = FL.Gold, fontSize = (28 * scale).sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                    Text("LOCAL FIGHT CIRCUIT", color = FL.Dim, fontSize = 10.sp, letterSpacing = 3.sp)
                }
                Spacer(Modifier.height(1.dp))
                Column(Modifier.fillMaxWidth(0.72f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${progress}%", color = FL.Gold, fontWeight = FontWeight.Bold)
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(5.dp)).background(FL.Panel2)) {
                        Box(Modifier.fillMaxWidth(progress / 100f).height(7.dp).background(FL.Gold))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(StoryCatalog.loadingTips[tipIndex], color = FL.Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
        }
    }
}

@Composable
fun GameHubScreen(
    screen: Screen,
    player: PlayerSave,
    matchHistory: List<MatchHistoryEntity>,
    onBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onSave: (PlayerSave) -> Unit,
    onStory: (Int) -> Unit,
    onQuickFight: () -> Unit,
    onTeamFight: () -> Unit,
    onBeginStory: (Int) -> Unit,
    storyIndex: Int
) {
    FlBackdrop {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 800.dp, maxHeight / 360.dp).coerceIn(.8f, 1.35f)
            val pad = 16.dp * scale
            FlScaleProvider(scale) { Column(Modifier.fillMaxSize().padding(horizontal = pad, vertical = 10.dp * scale)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (screen != Screen.HOME) GhostButton("‹", onBack, Modifier.widthIn(min = 46.dp))
                    Column(Modifier.weight(1f).padding(start = if (screen == Screen.HOME) 0.dp else 10.dp)) {
                        Text(if (screen == Screen.HOME) "FIST LEGEND" else titleFor(screen), color = FL.Gold, fontSize = (17 * scale).sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${player.name}  •  LV ${player.level}  •  ${player.xp}/${player.xpToNext} XP", color = FL.Dim, fontSize = (10 * scale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("◈ ${player.coins}", color = FL.Gold, fontWeight = FontWeight.Bold, fontSize = (13 * scale).sp)
                }
                Spacer(Modifier.height(12.dp * scale))
                when (screen) {
                    Screen.HOME -> HomeContent(player, scale, onNavigate, onSave, onQuickFight, onTeamFight)
                    Screen.CREATOR -> CreatorContent(player, scale, onSave, onBack)
                    Screen.STORY_MAP -> StoryContent(player, scale, onStory)
                    Screen.STORY_DIALOGUE -> StoryDialogueContent(player, scale, storyIndex, onBeginStory)
                    Screen.GYM -> GymContent(player, scale, onNavigate)
                    Screen.TRAINING -> TrainingContent(player, scale, onSave, onBack)
                    Screen.SKILLS -> SkillContent(player, scale, onSave)
                    Screen.STORE -> StoreContent(player, scale, onSave)
                    Screen.INVENTORY -> InventoryContent(player, scale, onSave)
                    Screen.PROFILE -> ProfileContent(player, matchHistory, scale, onNavigate, onSave)
                    Screen.SETTINGS -> SettingsContent(player, scale, onSave)
                    Screen.TOURNAMENT -> TournamentContent(player, scale, onSave)
                    else -> HomeContent(player, scale, onNavigate, onSave, onQuickFight, onTeamFight)
                }
            } }
        }
    }
}

private fun titleFor(screen: Screen) = when (screen) {
    Screen.CREATOR -> "FIGHTER CREATOR"; Screen.STORY_MAP -> "STORY CIRCUIT"; Screen.STORY_DIALOGUE -> "STORY PANEL"; Screen.GYM, Screen.TRAINING -> "THE GYM"
    Screen.SKILLS -> "MOVE MASTERY"; Screen.STORE -> "FIGHTER'S MARKET"; Screen.INVENTORY -> "LOCKER"
    Screen.PROFILE -> "FIGHTER PROFILE"; Screen.SETTINGS -> "SETTINGS"; Screen.TOURNAMENT -> "LOCAL CUP"
    else -> "FIST LEGEND"
}

@Composable
private fun ColumnScope.HomeContent(p: PlayerSave, s: Float, nav: (Screen) -> Unit, save: (PlayerSave) -> Unit, quickFight: () -> Unit, teamFight: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.name, color = FL.Text, fontSize = (25 * s).sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${FightStyle.entries.firstOrNull { it.name.equals(p.styleId, true) }?.title ?: "Boxing"}  •  Circuit rank ${p.level}", color = FL.Dim, fontSize = (12 * s).sp)
        }
        CardSurface(accent = FL.Gold) { Text("${p.wins}W  /  ${p.losses}L", color = FL.Gold, fontSize = (13 * s).sp, fontWeight = FontWeight.Bold) }
    }
    Spacer(Modifier.height(9.dp * s))
    val actions = listOf(
        HubAction("STORY", "10 chapter campaign", Screen.STORY_MAP, FL.Gold),
        HubAction("QUICK FIGHT", "Choose a rival", Screen.CHARACTER_SELECT, FL.Ice),
        HubAction("TEAM FIGHT", "Three duels • first to two", Screen.CHARACTER_SELECT, FL.Ember),
        HubAction("GYM", "Train six attributes", Screen.GYM, FL.Jade),
        HubAction("SKILLS", "Upgrade style moves", Screen.SKILLS, FL.Ember),
        HubAction("STORE", "Outfits, gear, weapons", Screen.STORE, FL.Gold),
        HubAction("LOCKER", "Equip owned items", Screen.INVENTORY, FL.Ice),
        HubAction("LOCAL CUP", "Offline bracket simulator", Screen.TOURNAMENT, FL.Jade),
        HubAction("MULTIPLAYER", "Hotspot / Bluetooth 1v1", Screen.MODE, FL.Ember),
        HubAction("PROFILE", "Stats and rewards", Screen.PROFILE, FL.Gold),
        HubAction("SETTINGS", "Audio and comfort", Screen.SETTINGS, FL.Dim)
    )
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 170.dp * s), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp * s), horizontalArrangement = Arrangement.spacedBy(8.dp * s)) {
        items(actions) { action ->
            CardSurface(Modifier.fillMaxWidth(), action.tint, onClick = {
                when (action.title) { "TEAM FIGHT" -> teamFight(); "QUICK FIGHT" -> quickFight(); else -> nav(action.screen) }
            }) {
                Text(action.title, color = FL.Text, fontSize = (14 * s).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(action.subtitle, color = FL.Dim, fontSize = (10 * s).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("DAILY BOUT ${p.dailyWins}/1", color = if (p.dailyWins > 0) FL.Jade else FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text("DAILY GYM ${p.dailyTraining}/1", color = if (p.dailyTraining > 0) FL.Jade else FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text("WEEKLY WINS ${p.weeklyWins}/3", color = if (p.weeklyWins >= 3) FL.Gold else FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        PrimaryButton("BOUT REWARD", {
            val (level, xp) = ProgressionRules.levelAfterAward(p.level, p.xp, 60)
            save(p.copy(coins = p.coins + 100, level = level, xp = xp, dailyWinClaimed = true))
        }, modifier = Modifier.weight(1f), subtitle = "+100 coins / +60 XP", enabled = p.dailyWins >= 1 && !p.dailyWinClaimed, accent = FL.Ice)
        PrimaryButton("GYM REWARD", {
            val (level, xp) = ProgressionRules.levelAfterAward(p.level, p.xp, 40)
            save(p.copy(coins = p.coins + 80, level = level, xp = xp, dailyTrainingClaimed = true))
        }, modifier = Modifier.weight(1f), subtitle = "+80 coins / +40 XP", enabled = p.dailyTraining >= 1 && !p.dailyTrainingClaimed, accent = FL.Jade)
        PrimaryButton("WEEKLY PRIZE", {
            val (level, xp) = ProgressionRules.levelAfterAward(p.level, p.xp, 180)
            save(p.copy(coins = p.coins + 350, level = level, xp = xp, weeklyClaimed = true))
        }, modifier = Modifier.weight(1f), subtitle = "+350 coins / +180 XP", enabled = p.weeklyWins >= 3 && !p.weeklyClaimed, accent = FL.Gold)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("STREAK ${p.dailyStreak} DAYS", color = FL.Dim, fontSize = 10.sp)
        PrimaryButton("CLAIM DAILY REWARD", {
            val day = PlayerSaveRepository.currentDay()
            if (p.lastLoginDay != day) {
                val streak = if (p.lastLoginDay == day - 1) p.dailyStreak + 1 else 1
                save(p.copy(coins = p.coins + 50 + (streak.coerceAtMost(7) * 10), dailyStreak = streak, lastLoginDay = day))
            }
        }, modifier = Modifier.widthIn(max = 250.dp), subtitle = "Virtual coins only", enabled = p.lastLoginDay != PlayerSaveRepository.currentDay(), accent = FL.Jade)
    }
}

@Composable
private fun ColumnScope.CreatorContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit, onDone: () -> Unit) {
    var name by remember(p.name) { mutableStateOf(p.name) }
    var style by remember(p.styleId) { mutableStateOf(FightStyle.entries.firstOrNull { it.name.equals(p.styleId, true) } ?: FightStyle.BOXING) }
    var bodyType by remember(p.bodyType) { mutableStateOf(runCatching { BodyType.valueOf(p.bodyType) }.getOrDefault(BodyType.BALANCED)) }
    var skinTone by remember(p.skinTone) { mutableIntStateOf(p.skinTone.coerceIn(0, 5)) }
    var hairTone by remember(p.hairTone) { mutableIntStateOf(p.hairTone.coerceIn(0, 5)) }
    var outfitTone by remember(p.outfitTone) { mutableIntStateOf(p.outfitTone.coerceIn(0, 5)) }
    val skinPalette = listOf(Color(0xFFF3D0AE), Color(0xFFE1B389), Color(0xFFCB946D), Color(0xFF9A6547), Color(0xFF70452F), Color(0xFF513326))
    val hairPalette = listOf(Color(0xFF15141A), Color(0xFF3B2418), Color(0xFF7D3841), Color(0xFFB98532), Color(0xFF9AA6C1), Color(0xFFEEEEF2))
    val outfitPalette = listOf(Color(0xFF17365C), Color(0xFF54234D), Color(0xFF244B38), Color(0xFF68351F), Color(0xFF343B55), Color(0xFF3D2635))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp * s)) {
        Text("Build a fighter identity. You can change your style before any bout.", color = FL.Dim, fontSize = (12 * s).sp)
    val previewDef = (ROSTER.firstOrNull { it.style == style } ?: ROSTER.first()).copy(bodyType = bodyType, skin = skinPalette[skinTone], hair = hairPalette[hairTone], outfit = outfitPalette[outfitTone])
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(name, { name = it.take(18) }, label = { Text("Fighter name") }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words), modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = FL.Text, unfocusedTextColor = FL.Text, focusedBorderColor = FL.Gold, unfocusedBorderColor = FL.Line, focusedLabelColor = FL.Gold, unfocusedLabelColor = FL.Dim))
        FighterPreview(previewDef.copy(id = "creator_${style.name}"), Modifier.size(width = 90.dp, height = 120.dp))
    }
        Text("CHOOSE YOUR STARTING STYLE", color = FL.Ember, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("BODY", color = FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            BodyType.entries.forEach { option ->
                Text(option.name, Modifier.clip(RoundedCornerShape(10.dp)).background(if (bodyType == option) FL.Gold else FL.Panel2).clickable { bodyType = option }.padding(horizontal = 10.dp, vertical = 7.dp), color = if (bodyType == option) FL.Ink else FL.Text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("SKIN", color = FL.Dim, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            skinPalette.forEachIndexed { index, color -> ColorSwatch(color, skinTone == index) { skinTone = index } }
            Text("HAIR", color = FL.Dim, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            hairPalette.forEachIndexed { index, color -> ColorSwatch(color, hairTone == index) { hairTone = index } }
            Text("OUTFIT", color = FL.Dim, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            outfitPalette.forEachIndexed { index, color -> ColorSwatch(color, outfitTone == index) { outfitTone = index } }
        }
        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 150.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FightStyle.entries) { item ->
                val selected = item == style
            val unlocked = !p.created || item.name.lowercase() in p.unlockedStyles.split(',')
                CardSurface(Modifier.fillMaxWidth(), if (selected) FL.Gold else FL.Line, onClick = { style = item }) {
                    Text(item.title, color = if (selected) FL.Gold else FL.Text, fontSize = (14 * s).sp, fontWeight = FontWeight.Bold)
                Text(if (unlocked) item.tagline else "Locked • clear a story chapter or buy a style scroll", color = if (unlocked) FL.Dim else FL.Dim2, fontSize = (10 * s).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        PrimaryButton("ENTER THE CIRCUIT", {
            if (!p.created || style.name.lowercase() in p.unlockedStyles.split(',')) {
                save(p.copy(name = name.ifBlank { "Kael" }, styleId = style.name.lowercase(), bodyType = bodyType.name, skinTone = skinTone, hairTone = hairTone, outfitTone = outfitTone, unlockedStyles = (p.unlockedStyles.split(',') + style.name.lowercase()).distinct().joinToString(","), created = true))
                onDone()
            }
        }, modifier = Modifier.widthIn(max = 280.dp), subtitle = "Balanced starter attributes", enabled = !p.created || style.name.lowercase() in p.unlockedStyles.split(','))
    }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(20.dp).clip(CircleShape).background(color).border(if (selected) 2.dp else 1.dp, if (selected) FL.Gold else Color.White.copy(alpha = .35f), CircleShape).clickable(onClick = onClick))
}

@Composable
private fun ColumnScope.StoryContent(p: PlayerSave, s: Float, start: (Int) -> Unit) {
    Text("A local circuit rises from the lantern yard to the championship. Replay cleared chapters for smaller rewards.", color = FL.Dim, fontSize = (11 * s).sp)
    Spacer(Modifier.height(7.dp))
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp * s)) {
        items(StoryCatalog.chapters) { chapter ->
            val unlocked = chapter.number - 1 <= p.storyChapter
            CardSurface(Modifier.fillMaxWidth(), if (unlocked) FL.Gold else FL.Line, onClick = { if (unlocked) start(chapter.number - 1) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (unlocked) "${chapter.number.toString().padStart(2, '0')}" else "LOCK", color = if (unlocked) FL.Gold else FL.Dim2, fontWeight = FontWeight.Black)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(chapter.title, color = FL.Text, fontWeight = FontWeight.Bold, fontSize = (13 * s).sp)
                        Text(chapter.setup, color = FL.Dim, fontSize = (10 * s).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text("+${chapter.reward}", color = FL.Gold, fontSize = (11 * s).sp)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.StoryDialogueContent(p: PlayerSave, s: Float, index: Int, begin: (Int) -> Unit) {
    val chapter = StoryCatalog.chapters[index]
    val rival = ROSTER.firstOrNull { it.id == chapter.opponentId } ?: ROSTER[0]
    Text("CHAPTER ${chapter.number}  •  ${chapter.title.uppercase()}", color = FL.Gold, fontSize = (18 * s).sp, fontWeight = FontWeight.Black)
    Text(chapter.setup, color = FL.Dim, fontSize = (12 * s).sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(12.dp))
    CardSurface(Modifier.fillMaxWidth(), rival.trim) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FighterPreview(rival, Modifier.size(width = 96.dp, height = 124.dp))
            Column(Modifier.weight(1f).padding(12.dp)) {
                Text(rival.name.uppercase(), color = rival.trim, fontSize = (17 * s).sp, fontWeight = FontWeight.Black)
                Text(rival.style.title, color = FL.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(rival.bio, color = FL.Dim, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text("“Show me what brought you here.”", color = FL.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    Spacer(Modifier.weight(1f))
    PrimaryButton("BEGIN BOUT", { begin(index) }, modifier = Modifier.widthIn(max = 280.dp), subtitle = "${p.name} vs ${rival.name}", accent = FL.Gold)
}

@Composable
private fun ColumnScope.GymContent(p: PlayerSave, s: Float, nav: (Screen) -> Unit) {
    val attributes = listOf("Strength" to p.strength, "Speed" to p.speed, "Defense" to p.defense, "Stamina" to p.stamina, "Technique" to p.technique, "Focus" to p.focus)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("TRAINING ENERGY", color = FL.Text, fontWeight = FontWeight.Bold, fontSize = (12 * s).sp)
        Text("${p.trainingEnergy}/3", color = FL.Jade, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(8.dp))
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 150.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(attributes) { (title, value) -> CardSurface(Modifier.fillMaxWidth(), FL.Jade) {
            Text(title.uppercase(), color = FL.Dim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("$value / 20", color = FL.Text, fontSize = (20 * s).sp, fontWeight = FontWeight.Black)
            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(FL.Panel2)) { Box(Modifier.fillMaxWidth(value / 20f).height(5.dp).background(FL.Jade)) }
        } }
    }
    Text("Choose a 20-second drill; your score raises the selected attribute.", color = FL.Dim, fontSize = 11.sp)
    PrimaryButton("START TRAINING DRILL", { nav(Screen.TRAINING) }, modifier = Modifier.widthIn(max = 280.dp), subtitle = "Timing • rhythm • focus", accent = FL.Jade)
    Text("TRAINING LOG  •  ${p.trainingCount} completed sessions", color = FL.Dim2, fontSize = 10.sp)
}

@Composable
private fun ColumnScope.TrainingContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit, back: () -> Unit) {
    var seconds by remember { mutableIntStateOf(20) }
    var taps by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf("technique") }
    var drill by remember { mutableStateOf("HEAVY BAG") }
    var beat by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (seconds > 0) { delay(1_000); seconds-- }
        finished = true
    }
    LaunchedEffect(drill) {
        while (!finished) {
            delay(if (drill == "REFLEX") 480 else 720)
            beat = (beat + 1) % 4
        }
    }
    val attrValue = when (selected) { "strength" -> p.strength; "speed" -> p.speed; "defense" -> p.defense; "stamina" -> p.stamina; "focus" -> p.focus; else -> p.technique }
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
        Text(if (finished) "DRILL COMPLETE" else drill, color = FL.Gold, fontSize = (22 * s).sp, fontWeight = FontWeight.Black)
        Text(if (finished) "Score: $taps clean actions" else "${drillHint(drill)}  •  $seconds seconds", color = FL.Dim, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("HEAVY BAG", "SPEED BAG", "REFLEX", "COMBOS", "ENDURANCE", "FOCUS").forEach { option ->
                Text(option, Modifier.clip(RoundedCornerShape(10.dp)).background(if (drill == option) FL.Ember else FL.Panel2).clickable(enabled = !finished) { drill = option; taps = 0 }.padding(horizontal = 7.dp, vertical = 6.dp), color = FL.Text, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("strength", "speed", "defense", "stamina", "technique", "focus").forEach { key ->
                Text(key.take(3).uppercase(), Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected == key) FL.Gold else FL.Panel2).clickable { selected = key }.padding(horizontal = 8.dp, vertical = 7.dp), color = if (selected == key) FL.Ink else FL.Text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.size(150.dp).clip(RoundedCornerShape(40.dp)).background(if (beat == 0) FL.Panel2 else FL.Panel).border(2.dp, if (beat == 0) FL.Gold else FL.Ember, RoundedCornerShape(40.dp)).clickable(enabled = !finished) {
            val success = when (drill) {
                "HEAVY BAG" -> beat == 0
                "SPEED BAG" -> beat % 2 == 0
                "REFLEX" -> beat == 1 || beat == 3
                "COMBOS" -> beat == (taps % 4)
                "ENDURANCE" -> true
                else -> beat == 0 || beat == 2
            }
            if (success) taps++
        }, contentAlignment = Alignment.Center) {
            Text(if (finished) "+${if (taps >= 10) 2 else 1}" else when(drill) { "REFLEX" -> listOf("WAIT", "HIT!", "WAIT", "HIT!")[beat]; "COMBOS" -> "${(taps % 4) + 1}  •  TAP"; "ENDURANCE" -> "HOLD / TAP"; "FOCUS" -> "BREATHE"; else -> "STRIKE" }, color = FL.Gold, fontSize = 19.sp, fontWeight = FontWeight.Black)
        }
        Text("Current $selected: $attrValue", color = FL.Dim, fontSize = 11.sp)
        if (finished) PrimaryButton("SAVE TRAINING", {
            if (p.trainingEnergy > 0) {
                val gearBonus = if (p.ownedItems.split(',').any { it in setOf("gym_weights", "focus_mat", "speed_bag", "heavy_bag", "wood_dummy", "reflex_lights", "hill_rope", "dojo_mats") }) 1 else 0
                val gain = (if (taps >= 10) 2 else 1) + gearBonus
                val updated = when (selected) {
                    "strength" -> p.copy(strength = (p.strength + gain).coerceAtMost(20))
                    "speed" -> p.copy(speed = (p.speed + gain).coerceAtMost(20))
                    "defense" -> p.copy(defense = (p.defense + gain).coerceAtMost(20))
                    "stamina" -> p.copy(stamina = (p.stamina + gain).coerceAtMost(20))
                    "focus" -> p.copy(focus = (p.focus + gain).coerceAtMost(20))
                    else -> p.copy(technique = (p.technique + gain).coerceAtMost(20))
                }
                save(updated.copy(trainingEnergy = p.trainingEnergy - 1, trainingCount = p.trainingCount + 1, dailyTraining = p.dailyTraining + 1, trainingDay = PlayerSaveRepository.currentDay()))
            }
            back()
        }, modifier = Modifier.widthIn(max = 260.dp), subtitle = if (p.trainingEnergy > 0) "Energy ${p.trainingEnergy}/3" else "No energy left today", enabled = p.trainingEnergy > 0, accent = FL.Jade)
    }
}

private fun drillHint(drill: String): String = when (drill) {
    "HEAVY BAG" -> "Power timing: strike on the gold beat"
    "SPEED BAG" -> "Rhythm: strike on alternating beats"
    "REFLEX" -> "Reaction: hit only when the lantern flashes"
    "COMBOS" -> "Technique: follow the changing count"
    "ENDURANCE" -> "Stamina: keep a steady pace"
    else -> "Focus: act on the calm beats"
}

@Composable
private fun ColumnScope.SkillContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit) {
    var style by remember(p.styleId) { mutableStateOf(FightStyle.entries.firstOrNull { it.name.equals(p.styleId, true) } ?: FightStyle.BOXING) }
    val styleId = style.name.lowercase()
    val styleMoves = MoveCatalog.moves.filter { it.styleId == styleId }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FightStyle.entries.filter { it.name.equals(p.styleId, true) || it.name.lowercase() in p.unlockedStyles.split(',') }.forEach { item ->
            Text(item.title.take(3).uppercase(), Modifier.clip(RoundedCornerShape(10.dp)).background(if (style == item) FL.Gold else FL.Panel2).clickable { style = item }.padding(horizontal = 8.dp, vertical = 7.dp), color = if (style == item) FL.Ink else FL.Text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
    Text("Move upgrades increase damage and reduce recovery. Style scrolls unlock other paths in the market.", color = FL.Dim, fontSize = 11.sp)
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(styleMoves) { move ->
            val level = p.moveLevels.split(',').firstOrNull { it.startsWith("${move.id}:") }?.substringAfter(':')?.toIntOrNull() ?: 1
            CardSurface(Modifier.fillMaxWidth(), if (level >= 5) FL.Gold else FL.Ice) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(move.name, color = FL.Text, fontSize = (12 * s).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${move.category}  •  DMG ${move.damage + (level - 1) * 2}  •  LV $level/5", color = FL.Dim, fontSize = 9.sp) }
                    PrimaryButton(if (level >= 5) "MAX" else "UPGRADE", {
                        val cost = level * 90
                        if (p.coins >= cost && level < 5) {
                            val map = p.moveLevels.split(',').filter { it.isNotBlank() }.associate { it.substringBefore(':') to it.substringAfter(':') }
                            save(p.copy(coins = p.coins - cost, moveLevels = (map + (move.id to (level + 1).toString())).entries.joinToString(",") { "${it.key}:${it.value}" }))
                        }
                    }, modifier = Modifier.widthIn(max = 112.dp), subtitle = "${level * 90} coins", enabled = level < 5 && p.coins >= level * 90, accent = FL.Ice)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.StoreContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit) {
    var tab by remember { mutableStateOf("ALL") }
    var pendingPurchase by remember { mutableStateOf<ShopItem?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("ALL", "GEAR", "WEAPONS", "STYLE").forEach { value -> Text(value, Modifier.clip(RoundedCornerShape(12.dp)).background(if (tab == value) FL.Gold else FL.Panel2).clickable { tab = value }.padding(horizontal = 11.dp, vertical = 7.dp), color = if (tab == value) FL.Ink else FL.Text, fontSize = 9.sp, fontWeight = FontWeight.Bold) } }
    Text("Virtual coins only  •  Earned from fights, training milestones and daily rewards.", color = FL.Dim, fontSize = 10.sp)
    val weaponIds = listOf("practice_staff", "tonfa_pair", "nunchaku", "training_blade", "padded_knuckles", "short_staff")
    val filtered = shopItems.filter {
        val weapon = it.id in weaponIds || CustomizationCatalog.items.any { custom -> custom.id == it.id && custom.layer == "weapon" }
        tab == "ALL" || (tab == "WEAPONS" && weapon) || (tab == "STYLE" && it.id == "style_scroll") || (tab == "GEAR" && !weapon && it.id != "style_scroll")
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(filtered) { item ->
            val owned = if (item.id == "style_scroll") FightStyle.entries.none { it.name.lowercase() !in p.unlockedStyles.split(',') } else item.id in p.ownedItems.split(',')
            CardSurface(Modifier.fillMaxWidth(), item.tint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(item.tint.copy(alpha = .20f)), contentAlignment = Alignment.Center) { Text("✦", color = item.tint) }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(item.title, color = FL.Text, fontSize = (12 * s).sp, fontWeight = FontWeight.Bold); Text(item.detail, color = FL.Dim, fontSize = 9.sp) }
                    PrimaryButton(if (owned) "OWNED" else "BUY", {
                        if (!owned && p.coins >= item.price) pendingPurchase = item
                    }, modifier = Modifier.widthIn(max = 100.dp), subtitle = if (owned) null else "${item.price} coins", enabled = owned || p.coins >= item.price, accent = item.tint)
                }
            }
        }
    }
    pendingPurchase?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingPurchase = null },
            title = { Text("Confirm purchase") },
            text = { Text("Buy ${item.title} for ${item.price} virtual coins? Virtual coins only; no real-money purchases.") },
            confirmButton = {
                TextButton(onClick = {
                    if (p.coins >= item.price) {
                        val extraStyle = if (item.id == "style_scroll") FightStyle.entries.firstOrNull { it.name.lowercase() !in p.unlockedStyles.split(',') }?.name?.lowercase() else null
                        save(p.copy(
                            coins = p.coins - item.price,
                            ownedItems = (p.ownedItems.split(',') + item.id).distinct().joinToString(","),
                            unlockedStyles = if (extraStyle == null) p.unlockedStyles else (p.unlockedStyles.split(',') + extraStyle).distinct().joinToString(",")
                        ))
                    }
                    pendingPurchase = null
                }) { Text("BUY", color = FL.Gold) }
            },
            dismissButton = { TextButton(onClick = { pendingPurchase = null }) { Text("CANCEL") } },
            containerColor = FL.Panel,
            titleContentColor = FL.Text,
            textContentColor = FL.Dim
        )
    }
}

@Composable
private fun ColumnScope.InventoryContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit) {
    val owned = p.ownedItems.split(',').filter(String::isNotBlank)
    val weaponIds = setOf("practice_staff", "tonfa_pair", "nunchaku", "training_blade", "padded_knuckles", "short_staff")
    val hasWeaponEquipped = p.equippedItem in weaponIds || CustomizationCatalog.items.any { it.id == p.equippedItem && it.layer == "weapon" }
    val outfits = p.loadouts.split('|').let { values -> (values + List((3 - values.size).coerceAtLeast(0)) { "starter_wraps" }).take(3) }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("LOADOUTS", color = FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        outfits.forEachIndexed { index, itemId ->
            Text("${index + 1}  •  ${itemId.take(8).uppercase()}", Modifier.clip(RoundedCornerShape(10.dp)).background(if (p.activeLoadout == index) FL.Gold else FL.Panel2).clickable {
                val weapon = itemId in weaponIds || CustomizationCatalog.items.any { it.id == itemId && it.layer == "weapon" }
                save(p.copy(activeLoadout = index, equippedItem = itemId, weaponDurability = if (weapon) 100 else p.weaponDurability))
            }.padding(horizontal = 9.dp, vertical = 6.dp), color = if (p.activeLoadout == index) FL.Ink else FL.Text, fontSize = 9.sp)
        }
    }
    Text("Tap an owned item to equip it in the selected loadout.", color = FL.Dim, fontSize = 10.sp)
    if (hasWeaponEquipped) {
        val repairCost = (100 - p.weaponDurability) * 3
        Text("WEAPON DURABILITY  •  ${p.weaponDurability}%", color = if (p.weaponDurability > 30) FL.Gold else FL.Blood, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        PrimaryButton(if (p.weaponDurability == 100) "REPAIRED" else "REPAIR WEAPON", {
            if (p.coins >= repairCost) save(p.copy(coins = p.coins - repairCost, weaponDurability = 100))
        }, modifier = Modifier.widthIn(max = 220.dp), subtitle = if (repairCost == 0) "Ready for the next bout" else "$repairCost virtual coins", enabled = p.weaponDurability < 100 && p.coins >= repairCost, accent = FL.Gold)
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(owned) { id ->
            val item = shopItems.firstOrNull { it.id == id }
            CardSurface(Modifier.fillMaxWidth(), if (p.equippedItem == id) FL.Gold else FL.Line, onClick = {
                val next = outfits.toMutableList().also { it[p.activeLoadout.coerceIn(0, 2)] = id }
                val weapon = id in weaponIds || CustomizationCatalog.items.any { it.id == id && it.layer == "weapon" }
                save(p.copy(equippedItem = id, loadouts = next.joinToString("|"), weaponDurability = if (weapon) 100 else p.weaponDurability))
            }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(item?.title ?: if (id == "starter_wraps") "Starter Wraps" else id, color = FL.Text, fontWeight = FontWeight.Bold, fontSize = (13 * s).sp); Text(item?.detail ?: "Starter equipment", color = FL.Dim, fontSize = 10.sp) }
                    Text(if (p.equippedItem == id) "EQUIPPED" else "EQUIP", color = if (p.equippedItem == id) FL.Gold else FL.Ice, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    Text("Weapons are training props with stylized, non-graphic hit effects.", color = FL.Dim2, fontSize = 10.sp)
}

@Composable
private fun ColumnScope.ProfileContent(p: PlayerSave, history: List<MatchHistoryEntity>, s: Float, nav: (Screen) -> Unit, save: (PlayerSave) -> Unit) {
    val total = p.wins + p.losses
    val stats = listOf("PLAYER LEVEL" to p.level.toString(), "RECORD" to "${p.wins} - ${p.losses}", "WIN RATE" to if (total == 0) "0%" else "${p.wins * 100 / total}%", "BEST COMBO" to "${p.bestCombo}", "FAVORITE STYLE" to (FightStyle.entries.firstOrNull { it.name.equals(p.styleId, true) }?.title ?: "Boxing"), "TRAINING SESSIONS" to p.trainingCount.toString())
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 150.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(stats) { (label, value) -> CardSurface(Modifier.fillMaxWidth(), FL.Gold) { Text(label, color = FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold); Text(value, color = FL.Text, fontSize = (18 * s).sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
    }
    Text("ACHIEVEMENTS  •  ${AchievementCatalog.all.count { achievementUnlocked(it.id, p) }}/${AchievementCatalog.all.size}", color = FL.Ember, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 115.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(AchievementCatalog.all) { achievement ->
            val unlocked = achievementUnlocked(achievement.id, p)
            val claimed = achievement.id in p.claimedAchievements.split(',')
            CardSurface(Modifier.fillMaxWidth(), if (unlocked) FL.Gold else FL.Line) {
                Text(achievement.title, color = if (unlocked) FL.Gold else FL.Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when { !unlocked -> achievement.detail; claimed -> "REWARD CLAIMED"; else -> "CLAIM  •  +${achievement.coinReward} COINS / +${achievement.xpReward} XP" },
                    Modifier.clickable(enabled = unlocked && !claimed) {
                        val (level, xp) = ProgressionRules.levelAfterAward(p.level, p.xp, achievement.xpReward)
                        save(p.copy(coins = p.coins + achievement.coinReward, level = level, xp = xp, claimedAchievements = (p.claimedAchievements.split(',').filter(String::isNotBlank) + achievement.id).distinct().joinToString(",")))
                    },
                    color = if (unlocked && !claimed) FL.Gold else FL.Dim2,
                    fontSize = 8.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    Text("RECENT MATCHES", color = FL.Ember, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    history.take(3).forEach { match -> Text("${if (match.won) "WIN" else "LOSS"}  •  ${match.mode} vs ${match.opponent}  •  +${match.coinsEarned} coins", color = if (match.won) FL.Jade else FL.Dim, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    if (history.isEmpty()) Text("Play a bout to build your local match history.", color = FL.Dim, fontSize = 9.sp)
    PrimaryButton("EDIT FIGHTER", { nav(Screen.CREATOR) }, modifier = Modifier.widthIn(max = 230.dp), accent = FL.Ice)
}

private fun achievementUnlocked(id: String, p: PlayerSave): Boolean = when (id) {
    "first_bell", "first_win" -> p.wins > 0
    "five_wins" -> p.wins >= 5
    "ten_wins" -> p.wins >= 10
    "twenty_wins" -> p.wins >= 20
    "combo_3" -> p.bestCombo >= 3
    "combo_5" -> p.bestCombo >= 5
    "combo_10" -> p.bestCombo >= 10
    "perfect" -> p.perfectWins > 0
    "story_1" -> p.storyChapter >= 1
    "story_5" -> p.storyChapter >= 5
    "story_10" -> p.storyChapter >= 10
    "gym_1" -> p.trainingCount >= 1
    "gym_5" -> p.trainingCount >= 5
    "gym_20" -> p.trainingCount >= 20
    "level_5" -> p.level >= 5
    "level_10" -> p.level >= 10
    "level_20" -> p.level >= 20
    "style_2" -> p.unlockedStyles.split(',').size >= 2
    "style_4" -> p.unlockedStyles.split(',').size >= 4
    "moves_5" -> p.moveLevels.split(',').size >= 5
    "moves_20" -> p.moveLevels.split(',').size >= 20
    "coins_1000" -> p.coins >= 1000
    "coins_5000" -> p.coins >= 5000
    "store_1" -> p.ownedItems.split(',').size > 2
    "store_10" -> p.ownedItems.split(',').size >= 10
    "cup_1" -> p.cupWins >= 1
    "cup_win" -> p.cupWins >= 1
    "daily_7" -> p.dailyStreak >= 7
    "special" -> p.wins >= 1
    else -> false
}

@Preview(name = "Phone landscape • 1.3× text", widthDp = 800, heightDp = 360, fontScale = 1.3f)
@Composable
private fun CompactHubPreview() {
    GameHubScreen(Screen.HOME, PlayerSave(created = true), emptyList(), {}, {}, {}, {}, {}, {}, {}, 0)
}

@Preview(name = "Tablet landscape", widthDp = 1280, heightDp = 800)
@Composable
private fun TabletHubPreview() {
    GameHubScreen(Screen.HOME, PlayerSave(created = true), emptyList(), {}, {}, {}, {}, {}, {}, {}, 0)
}

@Composable
private fun ColumnScope.SettingsContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit) {
    Column(Modifier.weight(1f).padding(end = 8.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("MUSIC  ${p.musicVolume}%", color = FL.Text, fontSize = (12 * s).sp); Slider(p.musicVolume / 100f, { save(p.copy(musicVolume = (it * 100).toInt())) })
        Text("SOUND EFFECTS  ${p.sfxVolume}%", color = FL.Text, fontSize = (12 * s).sp); Slider(p.sfxVolume / 100f, { save(p.copy(sfxVolume = (it * 100).toInt())) })
        Text("HAPTICS  •  ${if (p.haptics) "ON" else "OFF"}", Modifier.clip(RoundedCornerShape(12.dp)).background(FL.Panel2).clickable { save(p.copy(haptics = !p.haptics)) }.padding(12.dp), color = FL.Text, fontSize = 12.sp)
        Text("CONTROL LAYOUT  •  ${if (p.leftHanded) "LEFT-HANDED" else "RIGHT-HANDED"}", Modifier.clip(RoundedCornerShape(12.dp)).background(FL.Panel2).clickable { save(p.copy(leftHanded = !p.leftHanded)) }.padding(12.dp), color = FL.Text, fontSize = 12.sp)
        Text("BUTTON SIZE  ${p.controlScale}%", color = FL.Text, fontSize = (11 * s).sp); Slider((p.controlScale - 80) / 50f, { save(p.copy(controlScale = (80 + it * 50).toInt())) })
        Text("BUTTON OPACITY  ${p.controlsOpacity}%", color = FL.Text, fontSize = (11 * s).sp); Slider((p.controlsOpacity - 25) / 75f, { save(p.copy(controlsOpacity = (25 + it * 75).toInt())) })
        Text("SCREEN SHAKE  ${p.screenShake}%", color = FL.Text, fontSize = (11 * s).sp); Slider(p.screenShake / 100f, { save(p.copy(screenShake = (it * 100).toInt())) })
        Text("LOW EFFECTS  •  ${if (p.lowEffects) "ON" else "OFF"}", Modifier.clip(RoundedCornerShape(12.dp)).background(FL.Panel2).clickable { save(p.copy(lowEffects = !p.lowEffects)) }.padding(12.dp), color = FL.Text, fontSize = 12.sp)
        Text("DISPLAY  •  Landscape immersive", color = FL.Dim, fontSize = 11.sp)
        Text("NETWORK  •  Local Wi-Fi / Bluetooth only", color = FL.Dim, fontSize = 11.sp)
        Text("No real-money purchases, ads, or cash-out.", color = FL.Jade, fontSize = 10.sp)
    }
    var confirmReset by remember { mutableStateOf(false) }
    PrimaryButton(if (confirmReset) "TAP TO CONFIRM RESET" else "RESET SAVE DATA", { if (confirmReset) { save(PlayerSave()); confirmReset = false } else confirmReset = true }, modifier = Modifier.widthIn(max = 260.dp), accent = FL.Blood, subtitle = "Local profile only")
}

@Composable
private fun ColumnScope.TournamentContent(p: PlayerSave, s: Float, save: (PlayerSave) -> Unit) {
    val entrants = remember(p.name) { listOf(p.name, "Mira Vale", "Orin Stone", "Vesper Quill", "Rook Calder", "Nyx Sable", "Batu Ember", "Aiko Ren").mapIndexed { index, name -> Entrant(if (index == 0) "player" else "cpu_$index", name) } }
    var bracket by remember(p.name) { mutableStateOf(TournamentRules.seed(entrants, seed = 42)) }
    var boutNumber by remember(p.name) { mutableIntStateOf(0) }
    var stake by remember { mutableIntStateOf(25) }
    var escrow by remember { mutableStateOf<BetSettlement?>(null) }
    val active = bracket.activeMatch
    val playerInActiveMatch = active?.let { it.first?.id == "player" || it.second?.id == "player" } == true

    fun resolveBout(bet: BetSettlement?) {
        val match = active ?: return
        val pair = listOfNotNull(match.first, match.second)
        val winner = pair[boutNumber % pair.size]
        var wallet = p.coins
        if (bet != null) {
            val settlement = VirtualBetRules.settle(bet, winner.id)
            if (settlement != null) wallet = settlement.firstWallet
        }
        val nextBracket = TournamentRules.resolve(bracket, match.round, match.slot, winner.id)
        val cupChampion = nextBracket.champion?.id == "player"
        if (cupChampion) wallet += 200
        if (wallet != p.coins || cupChampion) save(p.copy(coins = wallet, cupWins = p.cupWins + if (cupChampion) 1 else 0))
        bracket = nextBracket
        escrow = null
        boutNumber++
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (bracket.champion == null) "LOCAL EIGHT-FIGHTER CUP  •  ROUND ${(active?.round ?: 0) + 1}" else "CHAMPION  •  ${bracket.champion?.name}", color = FL.Gold, fontSize = (13 * s).sp, fontWeight = FontWeight.Bold)
        Text("Local bracket simulator • only the active pair fights; all other entrants spectate.", color = FL.Dim, fontSize = 10.sp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            bracket.rounds.forEachIndexed { roundIndex, matches ->
                Text(listOf("QUARTERFINALS", "SEMIFINALS", "FINAL").getOrElse(roundIndex) { "ROUND ${roundIndex + 1}" }, color = FL.Ember, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                matches.forEach { match ->
                    val isActive = active?.round == match.round && active.slot == match.slot
                    val winnerText = match.winner?.name?.let { "ADVANCES: $it" }
                    CardSurface(Modifier.fillMaxWidth(), if (isActive) FL.Gold else FL.Line) {
                        Text("${match.first?.name ?: "BYE"}   VS   ${match.second?.name ?: "BYE"}", color = FL.Text, fontSize = (10 * s).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(winnerText ?: if (isActive) "LIVE MATCH" else "Waiting for the prior winners", color = if (winnerText != null) FL.Jade else FL.Dim, fontSize = 8.sp)
                    }
                }
            }
        }
        Text(if (active == null) "Tournament complete • ${entrants.size} entrants" else "SPECTATING  •  ${bracket.spectators.size} players watching", color = FL.Dim, fontSize = 9.sp)
    }
    Text("VIRTUAL COINS ONLY  •  NO REAL-MONEY STAKES", color = FL.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    if (active != null && escrow == null) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Stake:", color = FL.Dim, fontSize = 10.sp)
            listOf(25, 50, 100).forEach { amount ->
                Text("$amount", Modifier.clip(RoundedCornerShape(10.dp)).background(if (stake == amount) FL.Gold else FL.Panel2).clickable { stake = amount }.padding(horizontal = 9.dp, vertical = 6.dp), color = if (stake == amount) FL.Ink else FL.Text, fontSize = 10.sp)
            }
            PrimaryButton("STAKE", {
                val otherId = if (active.first?.id == "player") active.second?.id else active.first?.id
                val opened = if (playerInActiveMatch && otherId != null) VirtualBetRules.open("cup-${active.round}-${active.slot}", "player", p.coins, otherId, 500, stake) else null
                if (opened != null) { escrow = opened; save(p.copy(coins = opened.firstWallet)) }
            }, modifier = Modifier.widthIn(max = 105.dp), subtitle = "${stake} coins", enabled = playerInActiveMatch && p.coins >= stake * 2, accent = FL.Gold)
            PrimaryButton("FIGHT", { resolveBout(null) }, modifier = Modifier.widthIn(max = 100.dp), accent = FL.Jade)
        }
    } else if (active != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Stake held in match escrow", Modifier.weight(1f), color = FL.Dim, fontSize = 10.sp)
            GhostButton("CANCEL / REFUND", {
                val refund = VirtualBetRules.refund(escrow!!)
                if (refund != null) save(p.copy(coins = refund.firstWallet))
                escrow = null
            })
            PrimaryButton("RESOLVE BOUT", {
                resolveBout(escrow)
            }, modifier = Modifier.widthIn(max = 140.dp), accent = FL.Jade)
        }
    } else {
        PrimaryButton("START NEW CUP", {
            bracket = TournamentRules.seed(entrants, seed = boutNumber + 43)
            boutNumber = 0
            escrow = null
        }, modifier = Modifier.widthIn(max = 240.dp), accent = FL.Gold)
    }
    Text("Friendly offline bracket simulator • room result is simulated locally.", color = FL.Dim2, fontSize = 9.sp)
}
