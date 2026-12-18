package com.fistlegend.game

import android.Manifest
import android.bluetooth.BluetoothAdapter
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val btPermLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFFFB300),
                background = Color(0xFF0A0A0F),
                surface = Color(0xFF181820)
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0F)) {
                    GameApp(
                        requestBt = { ensureBtPermissions() }
                    )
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
        val needed = perms.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) btPermLauncher.launch(needed.toTypedArray())
    }
}

@Composable
fun GameApp(requestBt: () -> Unit) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(Screen.MENU) }
    var mode by remember { mutableStateOf(GameMode.VERSUS_CPU) }
    var playerChar by remember { mutableStateOf(ROSTER[0]) }
    var opponentChar by remember { mutableStateOf(ROSTER[1]) }
    var storyIndex by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<FightResult?>(null) }
    var netRole by remember { mutableStateOf("host") } // host or join
    var netTransport by remember { mutableStateOf("wifi") } // wifi or bt
    var netLink by remember { mutableStateOf<NetLink?>(null) }
    var hostIp by remember { mutableStateOf(getLocalIp()) }
    var joinIp by remember { mutableStateOf("") }
    var netStatus by remember { mutableStateOf("Not connected") }
    var pendingRemoteChar by remember { mutableStateOf<String?>(null) }
    val sfx = remember { Sfx() }
    DisposableEffect(Unit) { onDispose { sfx.release(); netLink?.close() } }

    fun startFight(p1: FighterDef, p2: FighterDef, m: GameMode) {
        playerChar = p1; opponentChar = p2; mode = m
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
            onMulti = { mode = GameMode.MULTIPLAYER_HOST; screen = Screen.MULTIPLAYER_SETUP },
            onBack = { screen = Screen.MENU }
        )
        Screen.CHARACTER_SELECT -> CharacterSelectScreen(
            mode = mode,
            storyIndex = storyIndex,
            onConfirm = { chosen ->
                playerChar = chosen
                if (mode == GameMode.STORY) {
                    val opp = ROSTER[(storyIndex + 1) % ROSTER.size]
                    startFight(chosen, opp, GameMode.STORY)
                } else if (mode == GameMode.VERSUS_CPU) {
                    screen = Screen.OPPONENT_SELECT
                } else {
                    // multiplayer: character picked, wait in fight
                    startFight(chosen, opponentChar, mode)
                }
            },
            onBack = { screen = Screen.MODE }
        )
        Screen.OPPONENT_SELECT -> CharacterSelectScreen(
            mode = GameMode.VERSUS_CPU,
            storyIndex = -1,
            title = "CHOOSE OPPONENT",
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
                    netStatus = "Hosting on ${hostIp}:${host.port}. Waiting for friend..."
                    host.start { link ->
                        netLink = link
                        netStatus = "Connected!"
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) { netStatus = "Bluetooth not available on this device" }
                    else {
                        netStatus = "Bluetooth host waiting... (pair devices first in system settings)"
                        val host = BtHost(adapter)
                        host.start { link -> netLink = link; netStatus = "Connected!" }
                    }
                }
            },
            onJoin = {
                requestBt()
                netStatus = "Connecting..."
                if (netTransport == "wifi") {
                    val ip = joinIp.trim()
                    if (ip.isEmpty()) { netStatus = "Enter host IP address" }
                    else tcpJoin(ip, 8989) { link, err ->
                        if (link != null) { netLink = link; netStatus = "Connected!" } else netStatus = err ?: "Failed"
                    }
                } else {
                    val adapter = BtHelper.adapter(context)
                    if (adapter == null) { netStatus = "Bluetooth not available" }
                    else {
                        val addr = joinIp.trim()
                        if (addr.isEmpty()) { netStatus = "Enter host Bluetooth MAC (e.g. AA:BB:CC:DD:EE:FF)" }
                        else btJoin(adapter, addr) { link, err -> if (link != null) { netLink = link; netStatus = "Connected!" } else netStatus = err ?: "Failed" }
                    }
                }
            },
            onPickChar = {
                mode = if (netRole == "host") GameMode.MULTIPLAYER_HOST else GameMode.MULTIPLAYER_JOIN
                screen = Screen.CHARACTER_SELECT
            },
            onBack = { netLink?.close(); netLink = null; netStatus = "Not connected"; screen = Screen.MODE },
            canPickChar = netLink?.isConnected() == true
        )
        Screen.FIGHT -> FightScreen(
            p1Def = playerChar,
            p2Def = opponentChar,
            mode = mode,
            storyIndex = storyIndex,
            netLink = netLink,
            onFinish = { res ->
                result = res
                screen = Screen.RESULT
            }
        )
        Screen.RESULT -> ResultScreen(
            result = result,
            onNext = {
                val r = result
                if (r != null && r.mode == GameMode.STORY && r.playerWon) {
                    val next = r.storyIndex + 1
                    if (next < ROSTER.size) {
                        storyIndex = next
                        opponentChar = ROSTER[(next + 1) % ROSTER.size]
                        screen = Screen.FIGHT
                        mode = GameMode.STORY
                    } else {
                        screen = Screen.MENU
                    }
                } else if (r != null && r.mode == GameMode.STORY && !r.playerWon) {
                    // retry same stage
                    screen = Screen.FIGHT
                    mode = GameMode.STORY
                } else {
                    screen = Screen.MENU
                }
            },
            onMenu = { screen = Screen.MENU }
        )
        else -> { screen = Screen.MENU }
    }
}

@Composable
fun MenuScreen(onPlay: () -> Unit, onQuit: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "bg")
    val glow by inf.animateFloat(0.4f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse), label = "glow")
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        // background art
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0D0D18), Color(0xFF2A1020), Color(0xFF0A0A0F))))
            drawCircle(Color(0x22FF6D00), radius = size.minDimension * 0.45f, center = Offset(size.width * 0.75f, size.height * 0.35f))
            drawCircle(Color(0x18FFB300), radius = size.minDimension * 0.25f, center = Offset(size.width * 0.2f, size.height * 0.7f))
            // ground line
            drawRect(Color(0xFF1A1018), topLeft = Offset(0f, size.height * 0.78f), size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.22f))
            drawLine(Color(0xFFFF6D00), Offset(0f, size.height * 0.78f), Offset(size.width, size.height * 0.78f), strokeWidth = 3f)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("FIST", style = TextStyle(fontSize = 72.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFB300), shadow = Shadow(Color(0xFFFF6D00), blurRadius = 30f)))
            Text("LEGEND", style = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 10.sp, shadow = Shadow(Color(0x88FF6D00), blurRadius = 18f)))
            Spacer(Modifier.height(8.dp))
            Text("SHADOW FIGHT STYLE", color = Color(0xFFCC8844), fontSize = 14.sp, letterSpacing = 4.sp)
            Spacer(Modifier.height(40.dp))
            MenuButton("PLAY", glow, onPlay)
            Spacer(Modifier.height(14.dp))
            MenuButton("EXIT", 0.5f, onQuit, accent = Color(0xFF888888))
            Spacer(Modifier.height(28.dp))
            Text("Offline  •  Story  •  Multiplayer  •  No Guns", color = Color(0xFF888899), fontSize = 12.sp)
        }
    }
}

@Composable
fun MenuButton(text: String, glow: Float, onClick: () -> Unit, accent: Color = Color(0xFFFFB300)) {
    Box(
        modifier = Modifier
            .width(260.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.18f * glow), accent.copy(alpha = 0.35f * glow))))
            .border(2.dp, accent.copy(alpha = 0.7f + 0.3f * glow), RoundedCornerShape(14.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
    }
}

@Composable
fun ModeScreen(onStory: () -> Unit, onVersus: () -> Unit, onMulti: () -> Unit, onBack: () -> Unit) {
    ScreenScaffold(title = "SELECT MODE", onBack = onBack) {
        ModeCard("STORY MODE", "Fight through all warriors\nand become the legend", Color(0xFFFFB300), onStory)
        Spacer(Modifier.height(14.dp))
        ModeCard("VERSUS CPU", "Pick your fighter and\nchallenge any opponent", Color(0xFF42A5F5), onVersus)
        Spacer(Modifier.height(14.dp))
        ModeCard("MULTIPLAYER (OFFLINE)", "Play with a friend via\nBluetooth or Wi-Fi Hotspot", Color(0xFF66BB6A), onMulti)
    }
}

@Composable
fun ModeCard(title: String, desc: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.18f), Color(0xFF14141C))))
            .border(1.5.dp, color.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp, 40.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(desc, color = Color(0xFFB0B0C0), fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
fun ScreenScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0D0D18), Color(0xFF1A1018), Color(0xFF0A0A0F))))) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x33FFFFFF)).clickable { onBack() }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("< BACK", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(16.dp))
                Text(title, color = Color(0xFFFFB300), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            }
            Spacer(Modifier.height(18.dp))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), content = content)
        }
    }
}

@Composable
fun CharacterSelectScreen(
    mode: GameMode,
    storyIndex: Int,
    title: String = if (mode == GameMode.STORY) "STORY - PICK YOUR FIGHTER" else "PICK YOUR FIGHTER",
    onConfirm: (FighterDef) -> Unit,
    onBack: () -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    val def = ROSTER[selected]
    ScreenScaffold(title = title, onBack = onBack) {
        if (mode == GameMode.STORY) {
            Text("Stage ${storyIndex + 1} of ${ROSTER.size}  •  Defeat: ${ROSTER[(storyIndex + 1) % ROSTER.size].name}", color = Color(0xFFFFCC80), fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // roster grid
            Column(Modifier.weight(1f)) {
                for (row in ROSTER.chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (f in row) {
                            val idx = ROSTER.indexOf(f)
                            val sel = idx == selected
                            Box(
                                modifier = Modifier.weight(1f).height(110.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) f.accent.copy(alpha = 0.25f) else Color(0xFF181820))
                                    .border(if (sel) 2.dp else 1.dp, if (sel) f.accent else Color(0xFF333344), RoundedCornerShape(14.dp))
                                    .clickable { selected = idx }
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text(f.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(f.style.title, color = f.accent, fontSize = 12.sp)
                                    Spacer(Modifier.weight(1f))
                                    // mini stat bars
                                    StatMini("SPD", f.speed / 1.3f, f.accent)
                                    StatMini("PWR", f.power / 1.3f, f.accent)
                                    StatMini("DEF", f.defense / 1.3f, f.accent)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            // detail panel
            Column(
                modifier = Modifier.width(260.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF14141C)).border(1.dp, def.accent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(def.name.uppercase(), color = def.accent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(def.style.title, color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(def.style.desc, color = Color(0xFFAAAA BB).let { Color(0xFFAAAABB) }, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                StatRow("Speed", def.speed / 1.3f, def.accent)
                StatRow("Power", def.power / 1.3f, def.accent)
                StatRow("Defense", def.defense / 1.3f, def.accent)
                StatRow("Health", def.maxHp / 120f, def.accent)
                Spacer(Modifier.height(10.dp))
                Text("Special: ${def.specialName}", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
                        .background(def.accent).clickable { onConfirm(def) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("SELECT", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun StatMini(label: String, frac: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFF888899), fontSize = 8.sp, modifier = Modifier.width(24.dp))
        Box(Modifier.height(4.dp).weight(1f).clip(RoundedCornerShape(2.dp)).background(Color(0xFF333344))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac.coerceIn(0f, 1f)).background(color))
        }
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
fun StatRow(label: String, frac: Float, color: Color) {
    Text(label, color = Color(0xFFCCCCDD), fontSize = 12.sp)
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF2A2A36))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(frac.coerceIn(0f, 1f)).clip(RoundedCornerShape(4.dp)).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color))))
    }
    Spacer(Modifier.height(8.dp))
}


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
    ScreenScaffold(title = "MULTIPLAYER (OFFLINE)", onBack = onBack) {
        Text("Play with a friend nearby. No internet needed.", color = Color(0xFFB0B0C0), fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Text("Connection type", color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("Wi-Fi / Hotspot", netTransport == "wifi") { onTransport("wifi") }
            ChoiceChip("Bluetooth", netTransport == "bt") { onTransport("bt") }
        }
        Spacer(Modifier.height(14.dp))
        Text("Your role", color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("Host", netRole == "host") { onRole("host") }
            ChoiceChip("Join", netRole == "join") { onRole("join") }
        }
        Spacer(Modifier.height(16.dp))

        if (netRole == "host") {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF181820)).padding(14.dp)) {
                Column {
                    Text("1. For Wi-Fi: turn on Hotspot on one phone and connect the other to it (or be on same Wi-Fi).", color = Color(0xFFCCCCDD), fontSize = 12.sp)
                    Text("2. For Bluetooth: pair both phones in system Bluetooth settings first.", color = Color(0xFFCCCCDD), fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Your IP (share with friend): $hostIp", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    MenuButtonSmall("START HOSTING", onHost)
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF181820)).padding(14.dp)) {
                Column {
                    Text(if (netTransport == "wifi") "Enter host IP address shown on host phone:" else "Enter host Bluetooth MAC address:", color = Color(0xFFCCCCDD), fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = joinIp,
                        onValueChange = onJoinIp,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (netTransport == "wifi") "e.g. 192.168.43.1" else "e.g. AA:BB:CC:DD:EE:FF") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFFB300), unfocusedBorderColor = Color(0xFF555566)
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    MenuButtonSmall("CONNECT", onJoin)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Status: $netStatus", color = if (canPickChar) Color(0xFF66BB6A) else Color(0xFFFFCC80), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp))
                .background(if (canPickChar) Color(0xFFFFB300) else Color(0xFF44444E))
                .clickable(enabled = canPickChar) { onPickChar() },
            contentAlignment = Alignment.Center
        ) {
            Text("PICK FIGHTER & START", color = if (canPickChar) Color.Black else Color(0xFF999999), fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Note: Bluetooth mode needs devices paired in system settings. Wi-Fi/Hotspot is easiest: host turns on hotspot, friend joins it, then connect using host IP.", color = Color(0xFF888899), fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFFFFB300) else Color(0xFF2A2A36))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) Color.Black else Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun MenuButtonSmall(text: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFB300)).clickable { onClick() }.padding(horizontal = 18.dp, vertical = 10.dp)
    ) { Text(text, color = Color.Black, fontWeight = FontWeight.Bold) }
}

@Composable
fun FightScreen(
    p1Def: FighterDef,
    p2Def: FighterDef,
    mode: GameMode,
    storyIndex: Int = 0,
    netLink: NetLink?,
    onFinish: (FightResult) -> Unit
) {
    val engine = remember { GameEngine(p1Def, p2Def, vsCpu = (mode == GameMode.VERSUS_CPU || mode == GameMode.STORY), playerControlsP1 = true) }
    var tick by remember { mutableLongStateOf(0L) }
    val p1Input = remember { mutableStateOf(InputState()) }
    val p2Input = remember { mutableStateOf(InputState()) }
    val sfx = remember { Sfx() }
    var lastHp1 by remember { mutableIntStateOf(p1Def.maxHp) }
    var lastHp2 by remember { mutableIntStateOf(p2Def.maxHp) }
    var sentReady by remember { mutableStateOf(false) }
    var remoteCharId by remember { mutableStateOf<String?>(null) }

    // For multiplayer: exchange character info once
    LaunchedEffect(netLink) {
        if (netLink != null) {
            netLink.send(NetMessage(name = p1Def.name, charId = p1Def.id, ready = true))
        }
    }

    // Network receive loop (lightweight)
    LaunchedEffect(netLink, mode) {
        while (netLink != null && (mode == GameMode.MULTIPLAYER_HOST || mode == GameMode.MULTIPLAYER_JOIN)) {
            val msg = netLink.readLatest()
            if (msg != null) {
                if (msg.charId.isNotEmpty()) remoteCharId = msg.charId
                // remote controls p2 when host, or p1 when join? Simpler: local player is always P1 on their screen.
                // For join, we still control P1 locally and send our input; we apply remote to P2.
                p2Input.value = InputState(msg.left, msg.right, msg.punch, msg.kick, msg.block, msg.special)
            }
            delay(33)
        }
    }

    // Send input loop for multiplayer
    LaunchedEffect(netLink, mode) {
        while (netLink != null && (mode == GameMode.MULTIPLAYER_HOST || mode == GameMode.MULTIPLAYER_JOIN)) {
            val i = p1Input.value
            netLink.send(NetMessage(i.left, i.right, i.punch, i.kick, i.block, i.special, p1Def.name, p1Def.id, true))
            delay(50)
        }
    }

    // Game loop
    LaunchedEffect(Unit) {
        var last = System.nanoTime()
        while (true) {
            val now = System.nanoTime()
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            engine.update(dt, p1Input.value, p2Input.value)
            // sfx cues
            if (engine.p2.hp < lastHp2) sfx.hit()
            if (engine.p1.hp < lastHp1) sfx.hit()
            lastHp1 = engine.p1.hp
            lastHp2 = engine.p2.hp
            tick = now
            if (engine.over && engine.messageTimer > 2.5f) {
                // give a moment to show KO
            }
            if (engine.over && engine.messageTimer <= 96.5f) {
                // wait a bit after KO
            }
            if (engine.over) {
                // show result after delay
                // messageTimer started at 99, we count down
            }
            delay(16)
        }
    }

    // Finish watcher
    LaunchedEffect(tick) {
        if (engine.over) {
            // allow 2 seconds of KO display
            // engine.messageTimer was set to 99 on end; we use a separate check
        }
    }
    var finished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (!finished) {
            if (engine.over) {
                delay(1800)
                if (!finished) {
                    finished = true
                    val playerWon = engine.winner == 1
                    onFinish(FightResult(playerWon, storyIndex, mode))
                }
            }
            delay(100)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sx = w / Arena.WIDTH
            val sy = h / Arena.HEIGHT
            val t = tick / 1_000_000_000f
            drawArena(engine.shake, t)
            // fighters (draw farther one first by y not needed; by x order is fine)
            val p1 = engine.p1
            val p2 = engine.p2
            if (p1.y <= p2.y) {
                drawFighter(p1, t, sx, sy, 0f, (h - Arena.HEIGHT * sy) * 0.2f)
                drawFighter(p2, t, sx, sy, 0f, (h - Arena.HEIGHT * sy) * 0.2f)
            } else {
                drawFighter(p2, t, sx, sy, 0f, (h - Arena.HEIGHT * sy) * 0.2f)
                drawFighter(p1, t, sx, sy, 0f, (h - Arena.HEIGHT * sy) * 0.2f)
            }
            drawHud(p1, p2, engine.roundTime, engine.message, engine.messageTimer, sx, sy)
        }

        // Controls overlay
        FightControls(
            onInput = { p1Input.value = it },
            accent = p1Def.accent
        )

        // top-right pause/exit hint
        Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp)) {
            Text(
                when (mode) {
                    GameMode.STORY -> "STORY MODE"
                    GameMode.VERSUS_CPU -> "VS CPU"
                    else -> "MULTIPLAYER"
                },
                color = Color(0x88FFFFFF), fontSize = 10.sp, letterSpacing = 2.sp
            )
        }
    }
}

@Composable
fun FightControls(onInput: (InputState) -> Unit, accent: Color) {
    var left by remember { mutableStateOf(false) }
    var right by remember { mutableStateOf(false) }
    var punch by remember { mutableStateOf(false) }
    var kick by remember { mutableStateOf(false) }
    var block by remember { mutableStateOf(false) }
    var special by remember { mutableStateOf(false) }

    fun emit() { onInput(InputState(left, right, punch, kick, block, special)) }

    Box(Modifier.fillMaxSize()) {
        // Left side: movement
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ControlPad("◀", accent, pressed = left,
                onDown = { left = true; emit() }, onUp = { left = false; emit() })
            ControlPad("▶", accent, pressed = right,
                onDown = { right = true; emit() }, onUp = { right = false; emit() })
        }
        // Right side: actions
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPad("BLK", Color(0xFF78909C), pressed = block,
                    onDown = { block = true; emit() }, onUp = { block = false; emit() }, size = 64)
                ActionPad("SPC", Color(0xFFFFD54F), pressed = special,
                    onDown = { special = true; emit() }, onUp = { special = false; emit() }, size = 64)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPad("KICK", Color(0xFF42A5F5), pressed = kick,
                    onDown = { kick = true; emit() }, onUp = { kick = false; emit() }, size = 78)
                ActionPad("PUNCH", Color(0xFFEF5350), pressed = punch,
                    onDown = { punch = true; emit() }, onUp = { punch = false; emit() }, size = 78)
            }
        }
    }
}

@Composable
fun ControlPad(label: String, accent: Color, pressed: Boolean, onDown: () -> Unit, onUp: () -> Unit) {
    val bg = if (pressed) accent.copy(alpha = 0.45f) else Color(0x33000000)
    val border = if (pressed) accent else Color(0x88FFFFFF)
    Box(
        modifier = Modifier.size(74.dp).clip(RoundedCornerShape(18.dp))
            .background(bg).border(2.dp, border, RoundedCornerShape(18.dp))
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
        Text(label, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ActionPad(label: String, color: Color, pressed: Boolean, onDown: () -> Unit, onUp: () -> Unit, size: Int) {
    val bg = if (pressed) color.copy(alpha = 0.55f) else color.copy(alpha = 0.18f)
    val border = if (pressed) Color.White else color.copy(alpha = 0.9f)
    Box(
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape(size.dp / 2))
            .background(bg).border(2.dp, border, RoundedCornerShape(size.dp / 2))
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
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun ResultScreen(result: FightResult?, onNext: () -> Unit, onMenu: () -> Unit) {
    val r = result
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0D0D18), Color(0xFF1A1018))))) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (r == null) {
                Text("No result", color = Color.White)
            } else {
                val win = r.playerWon
                Text(if (win) "VICTORY" else "DEFEAT", color = if (win) Color(0xFFFFD54F) else Color(0xFFEF5350), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 4.sp)
                Spacer(Modifier.height(10.dp))
                val msg = when {
                    r.mode == GameMode.STORY && win && r.storyIndex + 1 >= ROSTER.size -> "You are the Legend! All warriors defeated."
                    r.mode == GameMode.STORY && win -> "Stage ${r.storyIndex + 1} cleared! Next opponent awaits."
                    r.mode == GameMode.STORY && !win -> "Train harder and try again."
                    win -> "You won the fight!"
                    else -> "You lost. Rematch?"
                }
                Text(msg, color = Color(0xFFDDDDDD), fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(28.dp))
                val nextLabel = when {
                    r.mode == GameMode.STORY && win && r.storyIndex + 1 >= ROSTER.size -> "MAIN MENU"
                    r.mode == GameMode.STORY && win -> "NEXT STAGE"
                    r.mode == GameMode.STORY && !win -> "RETRY"
                    else -> "MAIN MENU"
                }
                MenuButton(nextLabel, 0.8f, onNext)
                Spacer(Modifier.height(12.dp))
                MenuButton("MAIN MENU", 0.4f, onMenu, accent = Color(0xFF888888))
            }
        }
    }
}
