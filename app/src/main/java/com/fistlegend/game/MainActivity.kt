package com.fistlegend.game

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.sin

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
    var screen by remember { mutableStateOf(Screen.MENU) }
    var mode by remember { mutableStateOf(GameMode.VERSUS_CPU) }
    var playerChar by remember { mutableStateOf(ROSTER[0]) }
    var opponentChar by remember { mutableStateOf(ROSTER[1]) }
    var storyIndex by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<FightResult?>(null) }

    var netRole by remember { mutableStateOf("host") }
    var netTransport by remember { mutableStateOf("wifi") }
    var netLink by remember { mutableStateOf<NetLink?>(null) }
    var hostIp by remember { mutableStateOf(getLocalIp()) }
    var joinIp by remember { mutableStateOf("") }
    var netStatus by remember { mutableStateOf("Not connected") }

    val sfx = remember { Sfx() }
    DisposableEffect(Unit) {
        onDispose {
            sfx.release()
            netLink?.close()
        }
    }

    fun startFight(p1: FighterDef, p2: FighterDef, m: GameMode) {
        playerChar = p1
        opponentChar = p2
        mode = m
        screen = Screen.FIGHT
    }

    when (screen) {
        Screen.MENU -> MenuScreen(
            onPlay = { screen = Screen.MODE },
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
                requestBt()
                netStatus = "Starting host..."
                if (netTransport == "wifi") {
                    val host = TcpHost()
                    hostIp = getLocalIp()
                    netStatus = "Hosting on $hostIp:${host.port}. Waiting for friend..."
                    host.start {
                        netLink = it
                        netStatus = "Connected!"
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) netStatus = "Bluetooth not available on this device"
                    else {
                        netStatus = "Bluetooth host waiting... (pair devices first)"
                        val host = BtHost(adapter)
                        host.start {
                            netLink = it
                            netStatus = "Connected!"
                        }
                    }
                }
            },
            onJoin = {
                requestBt()
                netStatus = "Connecting..."
                if (netTransport == "wifi") {
                    val ip = joinIp.trim()
                    if (ip.isEmpty()) netStatus = "Enter host IP address"
                    else tcpJoin(ip, 8989) { link, err ->
                        if (link != null) {
                            netLink = link
                            netStatus = "Connected!"
                        } else netStatus = err ?: "Failed"
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) netStatus = "Bluetooth not available"
                    else {
                        val addr = joinIp.trim()
                        if (addr.isEmpty()) netStatus = "Enter host Bluetooth MAC"
                        else btJoin(adapter, addr) { link, err ->
                            if (link != null) {
                                netLink = link
                                netStatus = "Connected!"
                            } else netStatus = err ?: "Failed"
                        }
                    }
                }
            },
            onPickChar = {
                mode = if (netRole == "host") GameMode.MULTIPLAYER_HOST else GameMode.MULTIPLAYER_JOIN
                screen = Screen.CHARACTER_SELECT
            },
            onBack = {
                netLink?.close()
                netLink = null
                netStatus = "Not connected"
                screen = Screen.MODE
            },
            canPickChar = netLink?.isConnected() == true
        )

        Screen.FIGHT -> FightScreen(
            p1Def = playerChar,
            p2Def = opponentChar,
            mode = mode,
            storyIndex = storyIndex,
            netLink = netLink,
            onFinish = {
                result = it
                screen = Screen.RESULT
            },
            onQuit = { screen = Screen.MENU }
        )

        Screen.RESULT -> ResultScreen(
            result = result,
            onNext = {
                val r = result
                when {
                    r == null -> screen = Screen.MENU
                    r.mode == GameMode.STORY && r.playerWon -> {
                        val next = r.storyIndex + 1
                        if (next < ROSTER.size) {
                            storyIndex = next
                            startFight(playerChar, ROSTER[(next + 1) % ROSTER.size], GameMode.STORY)
                        } else screen = Screen.MENU
                    }
                    r.mode == GameMode.STORY && !r.playerWon -> {
                        startFight(playerChar, opponentChar, GameMode.STORY)
                    }
                    else -> screen = Screen.MENU
                }
            },
            onMenu = { screen = Screen.MENU }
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
        Row(
            Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ---- emblem
            Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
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

            Spacer(Modifier.width(34.dp))

            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text(
                    "FIST",
                    style = TextStyle(
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 6.sp,
                        color = FL.Gold,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            FL.Ember.copy(alpha = 0.85f), blurRadius = 34f
                        )
                    )
                )
                Text(
                    "LEGEND",
                    style = TextStyle(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 14.sp,
                        color = FL.Text,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            Color(0xAAFF6A1A), blurRadius = 18f
                        )
                    )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "SHADOW ARENA  •  OFFLINE",
                    color = FL.Ember,
                    fontSize = 11.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(26.dp))
                PrimaryButton(
                    "PLAY",
                    onPlay,
                    modifier = Modifier.width(250.dp),
                    subtitle = "Story • Versus • Multiplayer"
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    "EXIT",
                    onQuit,
                    modifier = Modifier.width(250.dp),
                    accent = FL.Dim,
                    subtitle = null
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    "No guns. Only fists, knees and honour.",
                    color = FL.Dim2,
                    fontSize = 11.sp
                )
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
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        accent = accent,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(index, color = accent, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = FL.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(3.dp))
                Text(desc, color = FL.Dim, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text("›", color = accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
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
        Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GhostButton("< BACK", onBack)
                Spacer(Modifier.width(18.dp))
                ScreenTitle(title, kicker)
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                content = content
            )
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
    val state = remember(def.id) { FighterState(def, 0f, 0f, 1, def.maxHp, def.maxHp) }
    val painter = remember(def.id) { FighterPainter(def) }
    var frame by remember { mutableLongStateOf(0L) }
    val t0 = remember(def.id) { System.nanoTime() }

    LaunchedEffect(def.id) {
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
    storyIndex: Int = 0,
    netLink: NetLink?,
    onFinish: (FightResult) -> Unit,
    onQuit: () -> Unit
) {
    val engine = remember(p1Def.id, p2Def.id) {
        GameEngine(p1Def, p2Def, vsCpu = (mode == GameMode.VERSUS_CPU || mode == GameMode.STORY))
    }
    val renderer = remember(p1Def.id, p2Def.id) { ArenaRenderer(p1Def, p2Def) }
    val input = remember { mutableStateOf(InputState()) }
    val p2Input = remember { mutableStateOf(InputState()) }
    var frame by remember { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }
    val t0 = remember { System.nanoTime() }
    val isNet = mode == GameMode.MULTIPLAYER_HOST || mode == GameMode.MULTIPLAYER_JOIN

    // ---- main loop
    LaunchedEffect(engine) {
        var last = 0L
        var overAt = 0L
        var finished = false
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                if (!paused) {
                    engine.update(dt, input.value, p2Input.value)
                }
                frame = now
                if (engine.over && !paused) {
                    if (overAt == 0L) overAt = now
                    else if (now - overAt > 1_850_000_000L && !finished) {
                        finished = true
                        onFinish(FightResult(engine.winner == 1, storyIndex, mode))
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
                    msg.left, msg.right, msg.punch, msg.kick, msg.block, msg.special
                )
            }
            delay(28)
        }
    }

    // ---- multiplayer: send
    LaunchedEffect(netLink) {
        if (netLink != null && isNet) {
            netLink.send(NetMessage(name = p1Def.name, charId = p1Def.id, ready = true))
        }
        while (netLink != null && isNet) {
            val i = input.value
            netLink.send(
                NetMessage(
                    i.left, i.right, i.punch, i.kick, i.block, i.special,
                    p1Def.name, p1Def.id, true
                )
            )
            delay(45)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val t = (frame - t0) / 1_000_000_000f
            renderer.draw(this, engine, t)
        }

        FightControls(onInput = { input.value = it }, accent = p1Def.trim)

        // pause
        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(34.dp)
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
                        "RESUME",
                        { paused = false },
                        modifier = Modifier.width(240.dp),
                        accent = FL.Jade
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

// =====================================================================
//  TOUCH CONTROLS
// =====================================================================

@Composable
fun FightControls(onInput: (InputState) -> Unit, accent: Color) {
    var left by remember { mutableStateOf(false) }
    var right by remember { mutableStateOf(false) }
    var punch by remember { mutableStateOf(false) }
    var kick by remember { mutableStateOf(false) }
    var block by remember { mutableStateOf(false) }
    var special by remember { mutableStateOf(false) }

    fun emit() = onInput(InputState(left, right, punch, kick, block, special))

    Box(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.align(Alignment.BottomStart)
                .padding(start = 22.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DPad("◀", accent, left, { left = true; emit() }, { left = false; emit() })
            DPad("▶", accent, right, { right = true; emit() }, { right = false; emit() })
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("BLK", Color(0xFF90A4AE), block, 62, { block = true; emit() }, { block = false; emit() })
                ActionButton("SPC", FL.Gold, special, 62, { special = true; emit() }, { special = false; emit() })
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("KICK", FL.Ice, kick, 80, { kick = true; emit() }, { kick = false; emit() })
                ActionButton("PUNCH", FL.Blood, punch, 80, { punch = true; emit() }, { punch = false; emit() })
            }
        }
    }
}

@Composable
fun DPad(label: String, accent: Color, pressed: Boolean, onDown: () -> Unit, onUp: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(shape)
            .background(
                if (pressed) Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.22f)))
                else Brush.verticalGradient(listOf(Color(0x66000000), Color(0x33000000)))
            )
            .border(2.dp, if (pressed) accent else Color(0x66FFFFFF), shape)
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
        Text(label, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ActionButton(
    label: String, color: Color, pressed: Boolean, sizeDp: Int,
    onDown: () -> Unit, onUp: () -> Unit
) {
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(
                Brush.radialGradient(
                    if (pressed) listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.45f))
                    else listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.10f))
                )
            )
            .border(2.dp, if (pressed) Color.White else color.copy(alpha = 0.85f), shape)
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
fun ResultScreen(result: FightResult?, onNext: () -> Unit, onMenu: () -> Unit) {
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
            Spacer(Modifier.height(8.dp))
            val msg = when {
                r.mode == GameMode.STORY && win && r.storyIndex + 1 >= ROSTER.size ->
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
                r.mode == GameMode.STORY && win && r.storyIndex + 1 >= ROSTER.size -> "MAIN MENU"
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
