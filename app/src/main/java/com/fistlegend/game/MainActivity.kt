package com.fistlegend.game

import com.fistlegend.game.game.engine.FightResult
import com.fistlegend.game.game.engine.FighterDef
import com.fistlegend.game.game.engine.FighterState
import com.fistlegend.game.game.engine.GameEngine
import com.fistlegend.game.game.engine.GameMode
import com.fistlegend.game.game.engine.InputState
import com.fistlegend.game.game.engine.ROSTER
import com.fistlegend.game.game.engine.Screen
import com.fistlegend.game.game.engine.FightStyle
import com.fistlegend.game.game.engine.BodyType
import com.fistlegend.game.data.content.StoryCatalog
import com.fistlegend.game.data.content.MoveCatalog
import com.fistlegend.game.data.content.CustomizationCatalog
import com.fistlegend.game.data.save.PlayerSave
import com.fistlegend.game.data.database.GameDatabase
import com.fistlegend.game.data.database.PlayerProfileEntity
import com.fistlegend.game.data.database.PlayerProgressEntity
import com.fistlegend.game.data.database.PlayerStatsEntity
import com.fistlegend.game.data.database.SkillProgressEntity
import com.fistlegend.game.data.database.InventoryEntity
import com.fistlegend.game.data.database.MatchHistoryEntity
import com.fistlegend.game.data.save.GameSettings
import com.fistlegend.game.data.save.SettingsDataStore
import com.fistlegend.game.domain.progression.ProgressionRules
import com.fistlegend.game.domain.tournament.TeamRelayRules
import com.fistlegend.game.domain.tournament.TeamSeriesResult
import com.fistlegend.game.ui.screens.CinematicSplash
import com.fistlegend.game.ui.screens.GameHubScreen
import com.fistlegend.game.ui.screens.PlayerProfileViewModel
import com.fistlegend.game.LocalFlScale
import com.fistlegend.game.FlScaleProvider

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.min
import kotlin.math.sin

private val teamOpponents = listOf("mira", "orin", "nyx").mapNotNull { id -> ROSTER.firstOrNull { it.id == id } }

class MainActivity : ComponentActivity() {
    private val btPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = FL.Gold,
                    background = FL.Ink,
                    surface = FL.Panel
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = FL.Ink) {
                    GameApp(requestBt = { ensureBtPermissions() })
                }
            }
        }
    }

    fun ensureBtPermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms += Manifest.permission.BLUETOOTH_CONNECT
            perms += Manifest.permission.BLUETOOTH_SCAN
        } else {
            perms += Manifest.permission.ACCESS_FINE_LOCATION
        }
        val needed = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) btPermLauncher.launch(needed.toTypedArray())
    }
}

// =====================================================================
//  NAVIGATION
// =====================================================================

@Composable
fun GameApp(requestBt: () -> Unit) {
    val context = LocalContext.current
    val profileViewModel: PlayerProfileViewModel = viewModel()
    val playerSave by profileViewModel.profile.collectAsState()
    val database = remember(context) { GameDatabase.get(context) }
    val ioScope = rememberCoroutineScope()
    val persistenceMutex = remember { Mutex() }
    var matchHistory by remember { mutableStateOf<List<MatchHistoryEntity>>(emptyList()) }
    var screen by remember { mutableStateOf(Screen.SPLASH) }
    var mode by remember { mutableStateOf(GameMode.VERSUS_CPU) }
    var playerChar by remember { mutableStateOf(ROSTER[0]) }
    var opponentChar by remember { mutableStateOf(ROSTER[1]) }
    var storyIndex by remember { mutableIntStateOf(0) }
    var teamDuelIndex by remember { mutableIntStateOf(0) }
    var teamScore by remember { mutableIntStateOf(0) }
    var teamPlayerLineup by remember { mutableStateOf<List<FighterDef>>(emptyList()) }
    var result by remember { mutableStateOf<FightResult?>(null) }

    var netRole by remember { mutableStateOf("host") }
    var netTransport by remember { mutableStateOf("wifi") }
    var netLink by remember { mutableStateOf<NetLink?>(null) }
    var tcpHost by remember { mutableStateOf<TcpHost?>(null) }
    var btHost by remember { mutableStateOf<BtHost?>(null) }
    var hostIp by remember { mutableStateOf(getLocalIp()) }
    var joinIp by remember { mutableStateOf("") }
    var netStatus by remember { mutableStateOf("Not connected") }
    var arenaId by remember { mutableStateOf("dojo") }

    val sfx = remember(playerSave.sfxVolume, playerSave.musicVolume) { Sfx(playerSave.sfxVolume, playerSave.musicVolume) }
    DisposableEffect(sfx) {
        onDispose { sfx.release() }
    }
    DisposableEffect(Unit) {
        onDispose {
            netLink?.close()
            tcpHost?.stop()
            btHost?.stop()
        }
    }

    DisposableEffect(sfx) {
        val owner = context as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) sfx.pauseMusic()
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) sfx.resumeMusic()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    fun onMain(block: () -> Unit) {
        val activity = context as? android.app.Activity
        if (activity != null) activity.runOnUiThread(block) else block()
    }

    fun closeNetwork() {
        netLink?.close(); netLink = null
        tcpHost?.stop(); tcpHost = null
        btHost?.stop(); btHost = null
    }

    fun startFight(p1: FighterDef, p2: FighterDef, m: GameMode) {
        sfx.select()
        if (m != GameMode.STORY) arenaId = listOf("dojo", "rooftop", "bamboo", "harbor", "mountain", "neon").random()
        playerChar = p1
        opponentChar = p2
        mode = m
        screen = Screen.FIGHT
    }

    fun playerFighter(): FighterDef {
        val style = FightStyle.entries.firstOrNull { it.name.equals(playerSave.styleId, true) } ?: FightStyle.BOXING
        val base = ROSTER.firstOrNull { it.style == style } ?: ROSTER[0]
        val levels = playerSave.moveLevels.split(',').mapNotNull { it.substringAfter(':', "").toIntOrNull() }
        val mastery = levels.average().takeIf { it.isFinite() } ?: 1.0
        val skinPalette = listOf(Color(0xFFF3D0AE), Color(0xFFE1B389), Color(0xFFCB946D), Color(0xFF9A6547), Color(0xFF70452F), Color(0xFF513326))
        val hairPalette = listOf(Color(0xFF15141A), Color(0xFF3B2418), Color(0xFF7D3841), Color(0xFFB98532), Color(0xFF9AA6C1), Color(0xFFEEEEF2))
        val outfitPalette = listOf(Color(0xFF17365C), Color(0xFF54234D), Color(0xFF244B38), Color(0xFF68351F), Color(0xFF343B55), Color(0xFF3D2635))
        val customItem = CustomizationCatalog.items.firstOrNull { it.id == playerSave.equippedItem }
        val customColor = customItem?.let { Color(it.colorHex) }
        val armed = (playerSave.equippedItem in setOf("practice_staff", "tonfa_pair", "nunchaku", "training_blade", "padded_knuckles", "short_staff") || customItem?.layer == "weapon") && playerSave.weaponDurability > 0
        return base.copy(
            id = "player", name = playerSave.name,
            bodyType = runCatching { BodyType.valueOf(playerSave.bodyType) }.getOrDefault(BodyType.BALANCED),
            equipmentId = playerSave.equippedItem,
            weaponId = if (armed && customItem?.layer == "weapon") "practice_staff" else playerSave.equippedItem.takeIf { armed },
            skin = skinPalette[playerSave.skinTone.coerceIn(skinPalette.indices)],
            hair = if (customItem?.layer == "hair") customColor ?: base.hair else hairPalette[playerSave.hairTone.coerceIn(hairPalette.indices)],
            outfit = if (customItem?.layer == "top" || customItem?.layer == "bottom") customColor ?: base.outfit else if (playerSave.equippedItem in setOf("dojo_top", "starter_wraps")) outfitPalette[playerSave.outfitTone.coerceIn(outfitPalette.indices)] else when (playerSave.equippedItem) { "night_hood" -> Color(0xFF242434); else -> outfitPalette[playerSave.outfitTone.coerceIn(outfitPalette.indices)] },
            trim = customColor ?: if (playerSave.equippedItem == "jade_sash") Color(0xFF2ED47A) else base.trim,
            glove = if (customItem?.layer == "gloves") customColor ?: base.glove else if (playerSave.equippedItem == "storm_gloves") Color(0xFF59C8FF) else if (playerSave.equippedItem == "padded_knuckles") Color(0xFFD6A85F) else base.glove,
            speed = base.speed * (1f + playerSave.speed * .012f),
            power = base.power * (1f + playerSave.strength * .018f + playerSave.technique * .008f + (mastery - 1.0).toFloat() * .012f + if (armed) .08f else 0f),
            defense = base.defense * (1f + playerSave.defense * .018f + playerSave.focus * .006f),
            maxHp = (base.maxHp + playerSave.stamina * 2).coerceAtMost(150)
        )
    }

    fun saveProfile(value: PlayerSave) {
        profileViewModel.update(value)
        ioScope.launch(Dispatchers.IO) {
            persistenceMutex.withLock {
                val dao = database.gameDao()
                dao.saveProfile(PlayerProfileEntity(name = value.name, styleId = value.styleId, bodyType = value.bodyType, level = value.level, xp = value.xp, coins = value.coins, created = value.created))
                dao.saveProgress(PlayerProgressEntity(storyChapter = value.storyChapter, strength = value.strength, speed = value.speed, defense = value.defense, stamina = value.stamina, technique = value.technique, focus = value.focus, trainingEnergy = value.trainingEnergy))
                dao.saveStats(PlayerStatsEntity(wins = value.wins, losses = value.losses, bestCombo = value.bestCombo, trainingCount = value.trainingCount))
                dao.clearInventory()
                value.ownedItems.split(',').filter(String::isNotBlank).forEach { dao.saveInventoryItem(InventoryEntity(itemId = it, equipped = it == value.equippedItem)) }
                dao.clearSkills()
                value.moveLevels.split(',').filter(String::isNotBlank).forEach { encoded ->
                    val parts = encoded.split(':')
                    if (parts.size == 2) dao.saveSkill(SkillProgressEntity(styleId = parts[0].substringBeforeLast('_'), moveId = parts[0], level = parts[1].toIntOrNull() ?: 1))
                }
                SettingsDataStore.write(context, GameSettings(value.musicVolume, value.sfxVolume, value.haptics))
            }
        }
    }

    LaunchedEffect(Unit) {
        val settings = withContext(Dispatchers.IO) { SettingsDataStore.read(context) }
        if (settings != GameSettings(playerSave.musicVolume, playerSave.sfxVolume, playerSave.haptics)) {
            profileViewModel.update(playerSave.copy(musicVolume = settings.musicVolume, sfxVolume = settings.sfxVolume, haptics = settings.haptics))
        }
        val roomProfile = withContext(Dispatchers.IO) { database.gameDao().profile() }
        matchHistory = withContext(Dispatchers.IO) { database.gameDao().matchHistory() }
        if (roomProfile != null && !playerSave.created && roomProfile.created) {
            saveProfile(playerSave.copy(name = roomProfile.name, styleId = roomProfile.styleId, bodyType = roomProfile.bodyType, level = roomProfile.level, xp = roomProfile.xp, coins = roomProfile.coins, created = true))
        }
    }

    when (screen) {
        Screen.SPLASH -> CinematicSplash {
            screen = if (playerSave.created) Screen.HOME else Screen.CREATOR
        }

        Screen.CREATOR, Screen.HOME, Screen.STORY_MAP, Screen.STORY_DIALOGUE, Screen.GYM, Screen.TRAINING,
        Screen.SKILLS, Screen.STORE, Screen.INVENTORY, Screen.PROFILE, Screen.SETTINGS,
        Screen.TOURNAMENT -> GameHubScreen(
            screen = screen,
            player = playerSave,
            matchHistory = matchHistory,
            onBack = { screen = when (screen) { Screen.TRAINING -> Screen.GYM; Screen.STORY_DIALOGUE -> Screen.STORY_MAP; else -> Screen.HOME } },
            onNavigate = { screen = it },
            onSave = ::saveProfile,
            onStory = { chapterIndex ->
                arenaId = listOf("dojo", "rooftop", "harbor", "bamboo", "mountain", "neon")[chapterIndex % 6]
                storyIndex = chapterIndex
                screen = Screen.STORY_DIALOGUE
            },
            onTeamFight = {
                teamDuelIndex = 0
                teamScore = 0
                mode = GameMode.TEAM_CPU
                screen = Screen.CHARACTER_SELECT
            },
            onQuickFight = {
                mode = GameMode.VERSUS_CPU
                screen = Screen.CHARACTER_SELECT
            },
            onBeginStory = { chapterIndex ->
                storyIndex = chapterIndex
                val chapter = StoryCatalog.chapters[chapterIndex.coerceIn(StoryCatalog.chapters.indices)]
                val rival = ROSTER.firstOrNull { it.id == chapter.opponentId } ?: ROSTER[1]
                startFight(playerFighter(), rival, GameMode.STORY)
            },
            storyIndex = storyIndex
        )

        Screen.MENU -> MenuScreen(
            onPlay = { screen = Screen.HOME },
            onQuit = { (context as? MainActivity)?.finish() }
        )

        Screen.MODE -> ModeScreen(
            onStory = { mode = GameMode.STORY; storyIndex = 0; screen = Screen.CHARACTER_SELECT },
            onVersus = { mode = GameMode.VERSUS_CPU; screen = Screen.CHARACTER_SELECT },
            onMulti = { screen = Screen.MULTIPLAYER_SETUP },
            onBack = { screen = Screen.MENU }
        )

        Screen.CHARACTER_SELECT -> CharacterSelectScreen(
            mode = mode,
            storyIndex = storyIndex,
            onConfirm = { chosen ->
                playerChar = chosen
                when (mode) {
                    GameMode.STORY -> {
                        val opp = ROSTER[(storyIndex + 1) % ROSTER.size]
                        startFight(chosen, opp, GameMode.STORY)
                    }
                    GameMode.VERSUS_CPU -> screen = Screen.OPPONENT_SELECT
                    GameMode.TEAM_CPU -> {
                        teamPlayerLineup = (listOf(chosen) + ROSTER.filter { it.id != chosen.id }.take(2))
                        opponentChar = teamOpponents[teamDuelIndex.coerceIn(teamOpponents.indices)]
                        playerChar = teamPlayerLineup.first()
                        startFight(playerChar, opponentChar, GameMode.TEAM_CPU)
                    }
                    GameMode.MULTIPLAYER_HOST, GameMode.MULTIPLAYER_JOIN -> {
                        val link = netLink
                        if (link == null || !link.isConnected()) {
                            netStatus = "Connection lost. Return to the room and reconnect."
                        } else {
                            link.send(NetMessage(name = chosen.name, charId = chosen.id, ready = true))
                            netStatus = "Waiting for the other fighter's selection…"
                            ioScope.launch {
                                var remote: NetMessage? = null
                                repeat(200) {
                                    val current = link.readLatest()
                                    if (current?.ready == true && current.charId.isNotBlank()) remote = current
                                    if (remote == null) delay(50)
                                }
                                onMain {
                                    val other = ROSTER.firstOrNull { it.id == remote?.charId }
                                    if (other == null || !link.isConnected()) {
                                        netStatus = "Could not receive the other fighter selection. Reconnect and retry."
                                        screen = Screen.MULTIPLAYER_SETUP
                                    } else {
                                        if (mode == GameMode.MULTIPLAYER_HOST) {
                                            playerChar = chosen
                                            opponentChar = other
                                        } else {
                                            playerChar = other
                                            opponentChar = chosen
                                        }
                                        startFight(playerChar, opponentChar, mode)
                                    }
                                }
                            }
                        }
                    }
                    else -> startFight(chosen, opponentChar, mode)
                }
            },
            onBack = { screen = Screen.MODE }
        )

        Screen.OPPONENT_SELECT -> CharacterSelectScreen(
            mode = GameMode.VERSUS_CPU,
            storyIndex = -1,
            title = "CHOOSE OPPONENT",
            kicker = "VERSUS CPU",
            onConfirm = { opp ->
                opponentChar = opp
                startFight(playerChar, opp, GameMode.VERSUS_CPU)
            },
            onBack = { screen = Screen.CHARACTER_SELECT }
        )

        Screen.MULTIPLAYER_SETUP -> MultiplayerSetupScreen(
            netRole = netRole,
            netTransport = netTransport,
            hostIp = hostIp,
            joinIp = joinIp,
            netStatus = netStatus,
            onRole = { netRole = it },
            onTransport = { netTransport = it },
            onJoinIp = { joinIp = it },
            onHost = {
                if (netTransport == "bt") requestBt()
                netStatus = "Starting host..."
                if (netTransport == "wifi") {
                    val host = TcpHost()
                    tcpHost = host
                    hostIp = getLocalIp()
                    netStatus = "Hosting on $hostIp:${host.port}. Waiting for friend..."
                    host.start {
                        onMain { netLink = it; netStatus = "Connected!" }
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) netStatus = "Bluetooth not available on this device"
                    else {
                        netStatus = "Bluetooth host waiting... (pair devices first)"
                        val host = BtHost(adapter)
                        btHost = host
                        host.start {
                            onMain { netLink = it; netStatus = "Connected!" }
                        }
                    }
                }
            },
            onJoin = {
                if (netTransport == "bt") requestBt()
                netStatus = "Connecting..."
                if (netTransport == "wifi") {
                    val ip = joinIp.trim()
                    if (ip.isEmpty()) netStatus = "Enter host IP address"
                    else tcpJoin(ip, 8989) { link, err ->
                        onMain {
                            if (link != null) { netLink = link; netStatus = "Connected!" }
                            else netStatus = err ?: "Failed"
                        }
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) netStatus = "Bluetooth not available"
                    else {
                        val addr = joinIp.trim()
                        if (addr.isEmpty()) netStatus = "Enter host Bluetooth MAC"
                        else btJoin(adapter, addr) { link, err ->
                            onMain {
                                if (link != null) { netLink = link; netStatus = "Connected!" }
                                else netStatus = err ?: "Failed"
                            }
                        }
                    }
                }
            },
            onPickChar = {
                mode = if (netRole == "host") GameMode.MULTIPLAYER_HOST else GameMode.MULTIPLAYER_JOIN
                screen = Screen.CHARACTER_SELECT
            },
            onBack = {
                closeNetwork()
                netStatus = "Not connected"
                screen = Screen.MODE
            },
            canPickChar = netLink?.isConnected() == true
        )

        Screen.FIGHT -> FightScreen(
            p1Def = if (mode == GameMode.STORY) playerFighter() else playerChar,
            p2Def = opponentChar,
            mode = mode,
            arenaId = arenaId,
            sfx = sfx,
            hapticsEnabled = playerSave.haptics,
            leftHanded = playerSave.leftHanded,
            controlScale = playerSave.controlScale / 100f,
            controlsOpacity = playerSave.controlsOpacity / 100f,
            lowEffects = playerSave.lowEffects,
            screenShake = playerSave.screenShake / 100f,
            localControlsP1 = mode != GameMode.MULTIPLAYER_JOIN,
            storyIndex = storyIndex,
            netLink = netLink,
            onFinish = {
                result = it
                if (it.mode == GameMode.MULTIPLAYER_HOST || it.mode == GameMode.MULTIPLAYER_JOIN) closeNetwork()
                val chapterReward = if (it.mode == GameMode.STORY) StoryCatalog.chapters.getOrNull(it.storyIndex)?.reward ?: 80 else 80
                val coinReward = if (it.playerWon) chapterReward else chapterReward / 3
                val xpReward = if (it.playerWon) chapterReward + 50 else 35
                val (newLevel, newXp) = ProgressionRules.levelAfterAward(playerSave.level, playerSave.xp, xpReward)
                val storyStyle = if (it.mode == GameMode.STORY && it.playerWon) {
                    val opponentId = StoryCatalog.chapters.getOrNull(it.storyIndex)?.opponentId
                    ROSTER.firstOrNull { fighter -> fighter.id == opponentId }?.style?.name?.lowercase()
                } else null
                saveProfile(playerSave.copy(
                    coins = playerSave.coins + coinReward,
                    level = newLevel,
                    xp = newXp,
                    wins = playerSave.wins + if (it.playerWon) 1 else 0,
                    losses = playerSave.losses + if (it.playerWon) 0 else 1,
                    dailyWins = playerSave.dailyWins + if (it.playerWon) 1 else 0,
                    weeklyWins = playerSave.weeklyWins + if (it.playerWon) 1 else 0,
                    perfectWins = playerSave.perfectWins + if (it.perfect) 1 else 0,
                    weaponDurability = if (playerSave.equippedItem in setOf("practice_staff", "tonfa_pair", "nunchaku", "training_blade", "padded_knuckles", "short_staff") || CustomizationCatalog.items.any { it.id == playerSave.equippedItem && it.layer == "weapon" }) (playerSave.weaponDurability - 8).coerceAtLeast(0) else playerSave.weaponDurability,
                    bestCombo = maxOf(playerSave.bestCombo, it.bestCombo),
                    storyChapter = if (it.mode == GameMode.STORY && it.playerWon) maxOf(playerSave.storyChapter, it.storyIndex + 1) else playerSave.storyChapter,
                    unlockedStyles = if (storyStyle == null) playerSave.unlockedStyles else (playerSave.unlockedStyles.split(',') + storyStyle).distinct().joinToString(",")
                ))
                if (it.mode == GameMode.TEAM_CPU) {
                    val before = TeamSeriesResult(teamScore, teamDuelIndex - teamScore, teamDuelIndex)
                    teamScore = TeamRelayRules.recordBout(before, it.playerWon).playerWins
                }
                if (it.playerWon) sfx.coin()
                ioScope.launch(Dispatchers.IO) {
                    val historyEntry = MatchHistoryEntity(
                        matchId = it.matchId,
                        playedAt = System.currentTimeMillis(),
                        mode = it.mode.name,
                        opponent = if (mode == GameMode.MULTIPLAYER_JOIN) playerChar.name else opponentChar.name,
                        won = it.playerWon,
                        coinsEarned = coinReward,
                        xpEarned = xpReward
                    )
                    persistenceMutex.withLock { database.gameDao().recordMatch(historyEntry) }
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        matchHistory = listOf(historyEntry) + matchHistory
                    }
                }
                screen = Screen.RESULT
            },
            onQuit = { closeNetwork(); screen = Screen.HOME }
        )

        Screen.RESULT -> ResultScreen(
            result = result,
            teamRecord = if (result?.mode == GameMode.TEAM_CPU) "TEAM SERIES  •  $teamScore - ${teamDuelIndex + 1 - teamScore}" else null,
            onNext = {
                val r = result
                when {
                    r == null -> screen = Screen.MENU
                    r.mode == GameMode.STORY && r.playerWon -> {
                        val next = r.storyIndex + 1
                        if (next < StoryCatalog.chapters.size) {
                            storyIndex = next
                            val chapter = StoryCatalog.chapters[next]
                            arenaId = listOf("dojo", "rooftop", "harbor", "bamboo", "mountain", "neon")[next % 6]
                            screen = Screen.STORY_DIALOGUE
                        } else screen = Screen.HOME
                    }
                    r.mode == GameMode.STORY && !r.playerWon -> {
                        screen = Screen.STORY_DIALOGUE
                    }
                    r.mode == GameMode.TEAM_CPU -> {
                        val series = TeamSeriesResult(teamScore, teamDuelIndex + 1 - teamScore, teamDuelIndex + 1)
                        if (!series.complete) {
                            teamDuelIndex++
                            playerChar = teamPlayerLineup.getOrElse(teamDuelIndex) { playerChar }
                            opponentChar = teamOpponents[teamDuelIndex]
                            startFight(playerChar, opponentChar, GameMode.TEAM_CPU)
                        } else screen = Screen.HOME
                    }
                    else -> screen = Screen.HOME
                }
            },
            onMenu = { closeNetwork(); screen = Screen.HOME }
        )
    }
}

// =====================================================================
//  MENU
// =====================================================================

@Composable
fun MenuScreen(onPlay: () -> Unit, onQuit: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "menu")
    val glow by inf.animateFloat(
        0.35f, 1f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val spin by inf.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )

    FlBackdrop {
        BoxWithConstraints(Modifier.fillMaxSize()) {
          val uiScale = minOf(maxWidth / 800.dp, maxHeight / 360.dp).coerceIn(.8f, 1.35f)
          FlScaleProvider(uiScale) {
           Row(
            Modifier.fillMaxSize().padding(horizontal = 40.dp * uiScale, vertical = 24.dp * uiScale),
            verticalAlignment = Alignment.CenterVertically
           ) {
            // ---- emblem
            Box(Modifier.size(190.dp * uiScale), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.34f
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0x44FF6A1A), Color(0x00FF6A1A)),
                            center = c, radius = size.minDimension * 0.5f
                        ),
                        radius = size.minDimension * 0.5f, center = c
                    )
                    drawCircle(FL.Gold.copy(alpha = 0.20f * glow), r * 1.24f, c, style = Stroke(1.5f))
                    // rotating dashed ring
                    val steps = 28
                    for (i in 0 until steps) {
                        val a = (spin + i * (360f / steps)) * 0.017453292f
                        val rr = r * 1.05f
                        drawCircle(
                            if (i % 3 == 0) FL.Gold.copy(alpha = 0.85f) else FL.Gold.copy(alpha = 0.18f),
                            if (i % 3 == 0) 2.6f else 1.4f,
                            Offset(c.x + kotlin.math.cos(a) * rr, c.y + kotlin.math.sin(a) * rr)
                        )
                    }
                    drawCircle(Color(0xFF1A0E0A), r, c)
                    drawCircle(FL.Gold.copy(alpha = 0.55f + 0.35f * glow), r, c, style = Stroke(2.5f))
                    // fist glyph
                    val fx = c.x
                    val fy = c.y
                    val k = r / 60f
                    val p = Path().apply {
                        moveTo(fx - 30f * k, fy - 2f * k)
                        lineTo(fx - 30f * k, fy - 20f * k)
                        quadraticBezierTo(fx - 30f * k, fy - 30f * k, fx - 20f * k, fy - 30f * k)
                        lineTo(fx + 20f * k, fy - 30f * k)
                        quadraticBezierTo(fx + 30f * k, fy - 30f * k, fx + 30f * k, fy - 20f * k)
                        lineTo(fx + 30f * k, fy + 8f * k)
                        quadraticBezierTo(fx + 30f * k, fy + 22f * k, fx + 16f * k, fy + 22f * k)
                        lineTo(fx - 16f * k, fy + 22f * k)
                        quadraticBezierTo(fx - 30f * k, fy + 22f * k, fx - 30f * k, fy + 8f * k)
                        close()
                    }
                    drawPath(p, FL.Gold)
                    drawPath(p, Color(0x66FF6A1A), style = Stroke(2f))
                    for (i in 0..2) {
                        drawLine(
                            Color(0x552A1A0A),
                            Offset(fx - 18f * k + i * 14f * k, fy - 30f * k),
                            Offset(fx - 18f * k + i * 14f * k, fy - 8f * k),
                            strokeWidth = 2f
                        )
                    }
                    drawRect(
                        Color(0xFFB71C1C),
                        topLeft = Offset(fx - 30f * k, fy + 10f * k),
                        size = Size(60f * k, 10f * k)
                    )
                }
            }

            Spacer(Modifier.width(34.dp * uiScale))

            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text(
                    "FIST",
                    style = TextStyle(
                        fontSize = 64.sp * uiScale,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 6.sp * uiScale,
                        color = FL.Gold,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            FL.Ember.copy(alpha = 0.85f), blurRadius = 34f
                        )
                    )
                )
                Text(
                    "LEGEND",
                    style = TextStyle(
                        fontSize = 40.sp * uiScale,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 14.sp * uiScale,
                        color = FL.Text,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            Color(0xAAFF6A1A), blurRadius = 18f
                        )
                    )
                )
                Spacer(Modifier.height(6.dp * uiScale))
                Text(
                    "SHADOW ARENA  •  OFFLINE",
                    color = FL.Ember,
                    fontSize = 11.sp * uiScale,
                    letterSpacing = 4.sp * uiScale,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(26.dp * uiScale))
                PrimaryButton(
                    "PLAY",
                    onPlay,
                    modifier = Modifier.width(250.dp * uiScale),
                    subtitle = "Story • Versus • Multiplayer"
                )
                Spacer(Modifier.height(12.dp * uiScale))
                PrimaryButton(
                    "EXIT",
                    onQuit,
                    modifier = Modifier.width(250.dp * uiScale),
                    accent = FL.Dim,
                    subtitle = null
                )
                Spacer(Modifier.height(22.dp * uiScale))
                Text(
                    "No guns. Only fists, knees and honour.",
                    color = FL.Dim2,
                    fontSize = 11.sp * uiScale
                )
            }
           }
          }
        }
    }
}

// =====================================================================
//  MODE SELECT
// =====================================================================

@Composable
fun ModeScreen(
    onStory: () -> Unit,
    onVersus: () -> Unit,
    onMulti: () -> Unit,
    onBack: () -> Unit
) {
    ScreenScaffold(title = "SELECT MODE", kicker = "FIST LEGEND", onBack = onBack) {
        ModeCard(
            index = "01",
            title = "STORY MODE",
            desc = "Climb the arena ladder and defeat every master to become the legend.",
            accent = FL.Gold,
            onClick = onStory
        )
        Spacer(Modifier.height(12.dp))
        ModeCard(
            index = "02",
            title = "VERSUS CPU",
            desc = "Pick your fighter, pick your rival and settle it in a single bout.",
            accent = FL.Ice,
            onClick = onVersus
        )
        Spacer(Modifier.height(12.dp))
        ModeCard(
            index = "03",
            title = "MULTIPLAYER",
            desc = "Offline duels with a friend over Bluetooth or a Wi-Fi hotspot.",
            accent = FL.Jade,
            onClick = onMulti
        )
    }
}

@Composable
fun ModeCard(index: String, title: String, desc: String, accent: Color, onClick: () -> Unit) {
    val uiScale = LocalFlScale.current
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        accent = accent,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp * uiScale).clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(index, color = accent, fontWeight = FontWeight.Black, fontSize = 15.sp * uiScale)
            }
            Spacer(Modifier.width(14.dp * uiScale))
            Column(Modifier.weight(1f)) {
                Text(title, color = FL.Text, fontSize = 18.sp * uiScale, fontWeight = FontWeight.Bold, letterSpacing = 1.sp * uiScale, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp * uiScale))
                Text(desc, color = FL.Dim, fontSize = 11.sp * uiScale, lineHeight = 15.sp * uiScale, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp * uiScale))
            Text("›", color = accent, fontSize = 26.sp * uiScale, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ScreenScaffold(
    title: String,
    kicker: String? = null,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    FlBackdrop {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 800.dp, maxHeight / 360.dp).coerceIn(.8f, 1.35f)
            FlScaleProvider(scale) {
                Column(Modifier.fillMaxSize().padding(horizontal = 26.dp * scale, vertical = 18.dp * scale)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GhostButton("< BACK", onBack)
                        Spacer(Modifier.width(18.dp * scale))
                        ScreenTitle(title, kicker)
                    }
                    Spacer(Modifier.height(16.dp * scale))
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        content = content
                    )
                }
            }
        }
    }
}

// =====================================================================
//  CHARACTER SELECT
// =====================================================================

@Composable
fun CharacterSelectScreen(
    mode: GameMode,
    storyIndex: Int,
    title: String = if (mode == GameMode.STORY) "CHOOSE YOUR FIGHTER" else "CHOOSE YOUR FIGHTER",
    kicker: String? = if (mode == GameMode.STORY) "STORY MODE" else "ROSTER",
    onConfirm: (FighterDef) -> Unit,
    onBack: () -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    val def = ROSTER[selected]

    ScreenScaffold(title = title, kicker = kicker, onBack = onBack) {
        if (mode == GameMode.STORY) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag("STAGE ${storyIndex + 1} / ${ROSTER.size}", FL.Gold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Next rival: ${ROSTER[(storyIndex + 1) % ROSTER.size].name}",
                    color = FL.Dim, fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // ---- roster
            Column(Modifier.weight(1.15f)) {
                ROSTER.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { f ->
                            val idx = ROSTER.indexOf(f)
                            FighterCard(
                                def = f,
                                selected = idx == selected,
                                modifier = Modifier.weight(1f),
                                onClick = { selected = idx }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            // ---- detail
            CardSurface(
                modifier = Modifier.weight(0.95f),
                accent = def.trim
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(def.name.uppercase(), color = FL.Text, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Tag(def.style.title, def.trim)
                            Spacer(Modifier.width(6.dp))
                            Text(def.style.tagline, color = FL.Dim2, fontSize = 9.sp)
                        }
                    }
                    Box(
                        Modifier.size(58.dp).clip(CircleShape)
                            .background(def.trim.copy(alpha = 0.12f))
                            .border(1.dp, def.trim.copy(alpha = 0.6f), CircleShape)
                    ) {
                        FighterPreview(def, Modifier.fillMaxSize())
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(def.bio, color = FL.Dim, fontSize = 11.sp, lineHeight = 15.sp)
                Spacer(Modifier.height(10.dp))
                StatLine("SPEED", def.speed / 1.3f, def.trim)
                Spacer(Modifier.height(6.dp))
                StatLine("POWER", def.power / 1.3f, def.trim)
                Spacer(Modifier.height(6.dp))
                StatLine("DEFENSE", def.defense / 1.3f, def.trim)
                Spacer(Modifier.height(6.dp))
                StatLine("HEALTH", def.maxHp / 120f, def.trim)
                Spacer(Modifier.height(10.dp))
                Text("SPECIAL  •  ${def.specialName}", color = FL.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    "SELECT",
                    { onConfirm(def) },
                    modifier = Modifier.fillMaxWidth(),
                    accent = def.trim
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun FighterCard(def: FighterDef, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .height(104.dp)
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(
                    listOf(def.trim.copy(alpha = 0.22f), Color(0xFF101018))
                ) else Brush.verticalGradient(listOf(Color(0xFF15151F), Color(0xFF0D0D14)))
            )
            .border(if (selected) 1.6.dp else 1.dp, if (selected) def.trim else FL.Line, shape)
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .background(def.trim.copy(alpha = 0.16f))
                    .border(1.dp, def.trim.copy(alpha = 0.5f), CircleShape)
            ) {
                FighterPreview(def, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(def.name, color = FL.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(def.style.title, color = def.trim, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            MiniStat("SPD", def.speed / 1.3f, def.trim)
            MiniStat("PWR", def.power / 1.3f, def.trim)
            MiniStat("DEF", def.defense / 1.3f, def.trim)
        }
    }
}

@Composable
private fun MiniStat(label: String, frac: Float, color: Color) {
    Column {
        Text(label, color = FL.Dim2, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier.width(30.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(FL.LineSoft)
        ) {
            Box(
                Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(color)
            )
        }
    }
}

/** Live idle animation of a fighter, used as an avatar. */
@Composable
fun FighterPreview(def: FighterDef, modifier: Modifier = Modifier) {
    val state = remember(def) { FighterState(def, 0f, 0f, 1, def.maxHp, def.maxHp) }
    val painter = remember(def) { FighterPainter(def) }
    var frame by remember { mutableLongStateOf(0L) }
    val t0 = remember(state) { System.nanoTime() }

    LaunchedEffect(state) {
        var last = 0L
        var time = 0f
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                time += dt
                state.skel.update(state, dt, time)
                frame = now
            }
        }
    }

    Canvas(modifier) {
        val s = size.height / 210f
        val t = (frame - t0) / 1_000_000_000f
        withTransform({ translate(size.width / 2f, size.height * 0.94f) }) {
            painter.draw(this, state, t, s)
        }
    }
}

// =====================================================================
//  MULTIPLAYER SETUP
// =====================================================================

@Composable
fun MultiplayerSetupScreen(
    netRole: String,
    netTransport: String,
    hostIp: String,
    joinIp: String,
    netStatus: String,
    onRole: (String) -> Unit,
    onTransport: (String) -> Unit,
    onJoinIp: (String) -> Unit,
    onHost: () -> Unit,
    onJoin: () -> Unit,
    onPickChar: () -> Unit,
    onBack: () -> Unit,
    canPickChar: Boolean
) {
    ScreenScaffold(title = "MULTIPLAYER", kicker = "OFFLINE DUEL", onBack = onBack) {
        Text("No internet needed. Two phones, one arena.", color = FL.Dim, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))

        Text("CONNECTION", color = FL.Dim2, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("WI-FI / HOTSPOT", netTransport == "wifi") { onTransport("wifi") }
            ChoiceChip("BLUETOOTH", netTransport == "bt") { onTransport("bt") }
        }
        Spacer(Modifier.height(14.dp))

        Text("ROLE", color = FL.Dim2, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("HOST", netRole == "host") { onRole("host") }
            ChoiceChip("JOIN", netRole == "join") { onRole("join") }
        }
        Spacer(Modifier.height(16.dp))

        CardSurface(Modifier.fillMaxWidth(), accent = if (canPickChar) FL.Jade else FL.Line) {
            if (netRole == "host") {
                Text("1. Wi-Fi: turn on Hotspot on one phone and connect the other to it.", color = FL.Dim, fontSize = 11.sp)
                Text("2. Bluetooth: pair both phones in system settings first.", color = FL.Dim, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Text("YOUR IP", color = FL.Dim2, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(hostIp, color = FL.Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                PrimaryButton("START HOSTING", onHost, modifier = Modifier.fillMaxWidth(), accent = FL.Jade)
            } else {
                Text(
                    if (netTransport == "wifi") "Enter the host IP shown on the other phone:"
                    else "Enter the host Bluetooth MAC address:",
                    color = FL.Dim, fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = joinIp,
                    onValueChange = onJoinIp,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            if (netTransport == "wifi") "e.g. 192.168.43.1" else "e.g. AA:BB:CC:DD:EE:FF",
                            color = FL.Dim2, fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FL.Text,
                        unfocusedTextColor = FL.Text,
                        focusedBorderColor = FL.Gold,
                        unfocusedBorderColor = FL.Line
                    )
                )
                Spacer(Modifier.height(10.dp))
                PrimaryButton("CONNECT", onJoin, modifier = Modifier.fillMaxWidth(), accent = FL.Ice)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(8.dp).clip(CircleShape)
                    .background(if (canPickChar) FL.Jade else FL.Gold)
            )
            Spacer(Modifier.width(8.dp))
            Text(netStatus, color = if (canPickChar) FL.Jade else FL.Dim, fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            "PICK FIGHTER & START",
            onPickChar,
            modifier = Modifier.fillMaxWidth(),
            accent = FL.Gold,
            enabled = canPickChar
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Tip: Hotspot is the most reliable. Host turns on hotspot, friend joins the network, then connects with the host IP.",
            color = FL.Dim2, fontSize = 10.sp, lineHeight = 14.sp
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) FL.Gold else Color(0xFF1A1A24))
            .border(1.dp, if (selected) FL.Gold else FL.Line, RoundedCornerShape(11.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF0A0A10) else FL.Dim,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
    }
}

// =====================================================================
//  FIGHT
// =====================================================================

@Composable
fun FightScreen(
    p1Def: FighterDef,
    p2Def: FighterDef,
    mode: GameMode,
    arenaId: String = "dojo",
    sfx: Sfx? = null,
    hapticsEnabled: Boolean = true,
    leftHanded: Boolean = false,
    controlScale: Float = 1f,
    controlsOpacity: Float = .75f,
    lowEffects: Boolean = false,
    screenShake: Float = .65f,
    localControlsP1: Boolean = true,
    storyIndex: Int = 0,
    netLink: NetLink?,
    onFinish: (FightResult) -> Unit,
    onQuit: () -> Unit
) {
    val engine = remember(p1Def.id, p2Def.id) {
        GameEngine(
            p1Def, p2Def,
            vsCpu = (mode == GameMode.VERSUS_CPU || mode == GameMode.STORY || mode == GameMode.TEAM_CPU),
            playerControlsP1 = localControlsP1,
            aiDifficulty = if (mode == GameMode.STORY) (storyIndex / 3).coerceIn(0, 3) else 1
        )
    }
    val renderer = remember(p1Def.id, p2Def.id, arenaId) { ArenaRenderer(p1Def, p2Def, arenaId) }
    val input = remember { mutableStateOf(InputState()) }
    val p2Input = remember { mutableStateOf(InputState()) }
    var frame by remember { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }
    var showMoveList by remember { mutableStateOf(false) }
    var hostResultReceived by remember { mutableStateOf(false) }
    var peerPaused by remember { mutableStateOf(false) }
    val hapticView = LocalView.current
    val t0 = remember { System.nanoTime() }
    val isNet = mode == GameMode.MULTIPLAYER_HOST || mode == GameMode.MULTIPLAYER_JOIN

    // ---- main loop
    LaunchedEffect(engine, sfx, hapticsEnabled, lowEffects, screenShake, localControlsP1) {
        var last = 0L
        var overAt = 0L
        var finished = false
        var linkLost = false
        var oldP1Hp = engine.p1.hp
        var oldP2Hp = engine.p2.hp
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                if (isNet && netLink != null && !netLink.isConnected() && !linkLost) {
                    linkLost = true
                    engine.applyAuthoritativeWinner(if (localControlsP1) 1 else 2)
                    engine.message = "CONNECTION LOST  •  FORFEIT"
                    engine.messageTimer = 99f
                    if (mode == GameMode.MULTIPLAYER_JOIN) hostResultReceived = true
                }
                val simulationPaused = paused || (isNet && peerPaused)
                if (!simulationPaused) {
                    engine.shakeScale = screenShake.coerceIn(0f, 1f)
                    val local = input.value
                    val remote = p2Input.value
                    engine.update(dt, if (localControlsP1) local else remote, if (localControlsP1) remote else local)
                    if (lowEffects) engine.events.clear()
                    if (engine.p1.hp < oldP1Hp) {
                        sfx?.hit()
                        if (hapticsEnabled) hapticView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    }
                    if (engine.p2.hp < oldP2Hp) sfx?.punch()
                    oldP1Hp = engine.p1.hp
                    oldP2Hp = engine.p2.hp
                }
                frame = now
                val resultReady = !isNet || mode == GameMode.MULTIPLAYER_HOST || hostResultReceived
                if (engine.over && resultReady && !simulationPaused) {
                    if (overAt == 0L) overAt = now
                    else if (now - overAt > 1_850_000_000L && !finished) {
                        finished = true
                        sfx?.ko()
                        val localWon = if (localControlsP1) engine.winner == 1 else engine.winner == 2
                        val localHealth = if (localControlsP1) engine.p1.hp else engine.p2.hp
                        val localMaxHealth = if (localControlsP1) engine.p1.maxHp else engine.p2.maxHp
                        onFinish(FightResult(localWon, storyIndex, mode, bestCombo = engine.bestCombo, perfect = localWon && localHealth == localMaxHealth))
                    }
                }
            }
        }
    }

    // ---- multiplayer: receive
    LaunchedEffect(netLink) {
        while (netLink != null && isNet) {
            val msg = netLink.readLatest()
            if (msg != null) {
                p2Input.value = InputState(
                    msg.left, msg.right, msg.punch, msg.kick, msg.block, msg.special, msg.grab, msg.weapon, msg.jump
                )
                peerPaused = msg.paused
                if (mode == GameMode.MULTIPLAYER_JOIN && msg.resultWinner in 1..2) {
                    engine.applyAuthoritativeWinner(msg.resultWinner)
                    hostResultReceived = true
                }
            }
            delay(28)
        }
    }

    // ---- multiplayer: send
    LaunchedEffect(netLink, paused) {
        if (netLink != null && isNet) {
            val localDef = if (localControlsP1) p1Def else p2Def
            netLink.send(NetMessage(name = localDef.name, charId = localDef.id, ready = true, paused = paused))
        }
        while (netLink != null && isNet) {
            val i = input.value
            val localDef = if (localControlsP1) p1Def else p2Def
            netLink.send(
                NetMessage(
                    i.left, i.right, i.punch, i.kick, i.block, i.special,
                    localDef.name, localDef.id, true, grab = i.grab, weapon = i.weapon,
                    resultWinner = if (mode == GameMode.MULTIPLAYER_HOST && engine.over) engine.winner else 0,
                    jump = i.jump,
                    paused = paused
                )
            )
            delay(45)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val uiScale = minOf(maxWidth / 800.dp, maxHeight / 360.dp).coerceIn(.8f, 1.35f)
        FlScaleProvider(uiScale) {
        Canvas(Modifier.fillMaxSize()) {
            val t = (frame - t0) / 1_000_000_000f
            renderer.draw(this, engine, t)
        }

        val localWeaponEnabled = (if (localControlsP1) p1Def.weaponId else p2Def.weaponId) != null
        FightControls(onInput = { input.value = it }, accent = p1Def.trim, uiScale = uiScale * controlScale, leftHanded = leftHanded, opacity = controlsOpacity, weaponEnabled = localWeaponEnabled)

        // pause
        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(44.dp * uiScale)
                .clip(CircleShape)
                .background(Color(0x44000000))
                .border(1.dp, Color(0x55FFFFFF), CircleShape)
                .clickable { paused = !paused },
            contentAlignment = Alignment.Center
        ) {
            Text(if (paused) "▶" else "II", color = Color(0xCCFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        if (paused) {
            Box(
                Modifier.fillMaxSize().background(Color(0xCC06060B)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "PAUSED",
                        style = TextStyle(
                            color = FL.Gold, fontSize = 30.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 6.sp
                        )
                    )
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton(
                        if (showMoveList) "MOVE LIST  •  ${p1Def.style.title}" else "RESUME",
                        { if (showMoveList) showMoveList = false else paused = false },
                        modifier = Modifier.width(240.dp),
                        accent = FL.Jade
                    )
                    Spacer(Modifier.height(10.dp))
                    if (!showMoveList) PrimaryButton(
                        "VIEW MOVES",
                        { showMoveList = true },
                        modifier = Modifier.width(240.dp),
                        accent = FL.Ice
                    ) else Text(
                        MoveCatalog.moves.filter { it.styleId == p1Def.style.name.lowercase() }.take(12).joinToString("  •  ") { it.name },
                        color = FL.Dim, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        "QUIT MATCH",
                        onQuit,
                        modifier = Modifier.width(240.dp),
                        accent = FL.Blood
                    )
                }
            }
        }
        }
    }
}

// =====================================================================
//  TOUCH CONTROLS
// =====================================================================

@Composable
fun FightControls(onInput: (InputState) -> Unit, accent: Color, uiScale: Float = 1f, leftHanded: Boolean = false, opacity: Float = .75f, weaponEnabled: Boolean = true) {
    var left by remember { mutableStateOf(false) }
    var right by remember { mutableStateOf(false) }
    var punch by remember { mutableStateOf(false) }
    var kick by remember { mutableStateOf(false) }
    var block by remember { mutableStateOf(false) }
    var special by remember { mutableStateOf(false) }
    var grab by remember { mutableStateOf(false) }
    var weapon by remember { mutableStateOf(false) }
    var jump by remember { mutableStateOf(false) }

    fun emit() = onInput(InputState(left, right, punch, kick, block, special, grab, weapon, jump))

    Box(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.align(if (leftHanded) Alignment.BottomEnd else Alignment.BottomStart)
                .padding(horizontal = 22.dp * uiScale).padding(bottom = 20.dp * uiScale),
            horizontalArrangement = Arrangement.spacedBy(14.dp * uiScale),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DPad("◀", accent, left, { left = true; emit() }, { left = false; emit() }, uiScale, opacity)
            ActionButton("JMP", FL.Ice, jump, 48f * uiScale, { jump = true; emit() }, { jump = false; emit() }, opacity)
            DPad("▶", accent, right, { right = true; emit() }, { right = false; emit() }, uiScale, opacity)
        }

        Column(
            modifier = Modifier.align(if (leftHanded) Alignment.BottomStart else Alignment.BottomEnd).padding(horizontal = 22.dp * uiScale).padding(bottom = 14.dp * uiScale),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp * uiScale)) {
                ActionButton("BLK", Color(0xFF90A4AE), block, 62f * uiScale, { block = true; emit() }, { block = false; emit() }, opacity)
                ActionButton("SPC", FL.Gold, special, 62f * uiScale, { special = true; emit() }, { special = false; emit() }, opacity)
                ActionButton("GRB", FL.Jade, grab, 48f * uiScale, { grab = true; emit() }, { grab = false; emit() }, opacity)
                ActionButton(if (weaponEnabled) "WPN" else "—", FL.Ember, weapon, 48f * uiScale, { if (weaponEnabled) weapon = true; emit() }, { weapon = false; emit() }, opacity * if (weaponEnabled) 1f else .45f)
            }
            Spacer(Modifier.height(12.dp * uiScale))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp * uiScale)) {
                ActionButton("KICK", FL.Ice, kick, 80f * uiScale, { kick = true; emit() }, { kick = false; emit() }, opacity)
                ActionButton("PUNCH", FL.Blood, punch, 80f * uiScale, { punch = true; emit() }, { punch = false; emit() }, opacity)
            }
        }
    }
}

@Composable
fun DPad(label: String, accent: Color, pressed: Boolean, onDown: () -> Unit, onUp: () -> Unit, scale: Float = 1f, opacity: Float = .75f) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(78.dp * scale)
            .clip(shape)
            .background(
                if (pressed) Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f * opacity), accent.copy(alpha = 0.22f * opacity)))
                else Brush.verticalGradient(listOf(Color(0x66000000).copy(alpha = opacity), Color(0x33000000).copy(alpha = opacity)))
            )
            .border(2.dp, if (pressed) accent.copy(alpha = opacity) else Color(0x66FFFFFF).copy(alpha = opacity), shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onDown()
                        tryAwaitRelease()
                        onUp()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 26.sp * scale, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ActionButton(
    label: String, color: Color, pressed: Boolean, sizeDp: Float,
    onDown: () -> Unit, onUp: () -> Unit, opacity: Float = .75f
) {
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(
                Brush.radialGradient(
                    if (pressed) listOf(color.copy(alpha = 0.85f * opacity), color.copy(alpha = 0.45f * opacity))
                    else listOf(color.copy(alpha = 0.34f * opacity), color.copy(alpha = 0.10f * opacity))
                )
            )
            .border(2.dp, if (pressed) Color.White.copy(alpha = opacity) else color.copy(alpha = 0.85f * opacity), shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onDown()
                        tryAwaitRelease()
                        onUp()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
    }
}

// =====================================================================
//  RESULT
// =====================================================================

@Composable
fun ResultScreen(result: FightResult?, teamRecord: String? = null, onNext: () -> Unit, onMenu: () -> Unit) {
    FlBackdrop {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val r = result
            if (r == null) {
                Text("No result", color = FL.Text)
                return@Column
            }
            val win = r.playerWon
            Text(
                if (win) "VICTORY" else "DEFEAT",
                style = TextStyle(
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 8.sp,
                    color = if (win) FL.Gold else FL.Blood,
                    shadow = androidx.compose.ui.graphics.Shadow(
                        (if (win) FL.Gold else FL.Blood).copy(alpha = 0.8f),
                        blurRadius = 32f
                    )
                )
            )
            if (teamRecord != null) Text(teamRecord, color = FL.Jade, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            val msg = when {
                r.mode == GameMode.STORY && win && r.storyIndex + 1 >= StoryCatalog.chapters.size ->
                    "You defeated every master. The arena is yours."
                r.mode == GameMode.STORY && win ->
                    "Stage ${r.storyIndex + 1} cleared. The next rival is waiting."
                r.mode == GameMode.STORY && !win -> "Train harder. The ladder is unforgiving."
                win -> "Flawless. Your rival never stood a chance."
                else -> "You lost. Rematch and take it back."
            }
            Text(msg, color = FL.Dim, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 40.dp))
            Spacer(Modifier.height(26.dp))

            val nextLabel = when {
                r.mode == GameMode.STORY && win && r.storyIndex + 1 >= StoryCatalog.chapters.size -> "MAIN MENU"
                r.mode == GameMode.STORY && win -> "NEXT STAGE"
                r.mode == GameMode.STORY && !win -> "RETRY"
                else -> "MAIN MENU"
            }
            PrimaryButton(nextLabel, onNext, modifier = Modifier.width(260.dp), accent = FL.Gold)
            Spacer(Modifier.height(10.dp))
            PrimaryButton("MAIN MENU", onMenu, modifier = Modifier.width(260.dp), accent = FL.Dim)
        }
    }
}
