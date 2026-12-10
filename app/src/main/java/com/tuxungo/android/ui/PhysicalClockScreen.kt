package com.tuxungo.android.ui

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuxungo.android.GameStore
import com.tuxungo.android.SettingsStore
import com.tuxungo.android.go.Stone
import kotlinx.coroutines.delay

/**
 * A clock for games played on a real board: the phone is the
 * clock. Tap your own side when you finish a move. Same timing
 * rules as the in-app clock (main time, then byoyomi 3 or 5
 * periods of 30 seconds; a move in byoyomi refills the period).
 * No engine involved — pure UI and timing.
 */
@Composable
fun PhysicalClockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsStore.load(context) }

    // ---- Sounds + haptics (same stone-click sound as the game) ----
    val soundPool = remember {
        SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }
    val placeSoundIds = remember {
        SettingsStore.placeSoundResList(settings.placeSound)
            .map { soundPool.load(context, it, 1) }
    }
    DisposableEffect(Unit) {
        onDispose { soundPool.release() }
    }

    fun beep() {
        if (!settings.soundEnabled || placeSoundIds.isEmpty()) return
        soundPool.play(placeSoundIds.random(), 0.9f, 0.9f, 1, 0, 1f)
    }

    fun buzz() {
        Haptics.oneShot(60)
    }

    // ---- Clock state ----
    var minutes by remember { mutableIntStateOf(10) }
    var showTimePicker by remember { mutableStateOf(false) }
    var useTimeInput by remember { mutableStateOf(false) }
    var periods by remember { mutableIntStateOf(3) }
    var clock by remember { mutableStateOf<GameStore.ClockSnapshot?>(null) }
    var active by remember { mutableStateOf<Stone?>(null) }
    var running by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<Stone?>(null) }
    var flashSide by remember { mutableStateOf<Stone?>(null) }
    var lastTickSecond by remember { mutableIntStateOf(-1) }
    var showWinnerDialog by remember { mutableStateOf(false) }
    var warnedBlack by remember { mutableStateOf(false) }
    var warnedWhite by remember { mutableStateOf(false) }

    fun startClock() {
        clock = GameStore.ClockSnapshot(
            blackMainMs = minutes * 60_000L,
            whiteMainMs = minutes * 60_000L,
            blackPeriods = periods,
            whitePeriods = periods,
            blackPeriodMs = 30_000L,
            whitePeriodMs = 30_000L
        )
        active = Stone.BLACK
        running = true
        paused = false
        winner = null
        showWinnerDialog = false
        warnedBlack = false
        warnedWhite = false
    }

    fun resetClock() {
        clock = null
        active = null
        running = false
        paused = false
        winner = null
        showWinnerDialog = false
    }

    /** Press your own clock after moving: refills your byoyomi
     * period if you are in it, then the other side starts. */
    fun pressClock(stone: Stone) {
        val c = clock ?: return
        if (!running || paused || winner != null || active != stone) return
        clock = when (stone) {
            Stone.BLACK -> if (c.blackMainMs <= 0) {
                c.copy(blackPeriodMs = 30_000L)
            } else {
                c
            }
            Stone.WHITE -> if (c.whiteMainMs <= 0) {
                c.copy(whitePeriodMs = 30_000L)
            } else {
                c
            }
        }
        active = stone.other()
        flashSide = stone
        beep()
        buzz()
    }

    LaunchedEffect(flashSide) {
        if (flashSide != null) {
            delay(200)
            flashSide = null
        }
    }

    // ---- Tick: same drain rules as the in-app game clock ----
    LaunchedEffect(running, paused) {
        if (!running) return@LaunchedEffect
        var last = System.currentTimeMillis()
        while (true) {
            delay(200)
            val now = System.currentTimeMillis()
            val dt = now - last
            last = now
            val c = clock ?: continue
            if (paused || winner != null) continue
            when (active) {
                Stone.BLACK -> {
                    when {
                        c.blackMainMs > 0 -> {
                            val left = (c.blackMainMs - dt).coerceAtLeast(0)
                            if (left == 0L && !warnedBlack) {
                                warnedBlack = true
                                beep()
                                buzz()
                            }
                            clock = c.copy(blackMainMs = left)
                        }
                        c.blackPeriodMs > dt -> {
                            clock = c.copy(blackPeriodMs = c.blackPeriodMs - dt)
                        }
                        c.blackPeriods > 1 -> {
                            clock = c.copy(
                                blackPeriods = c.blackPeriods - 1,
                                blackPeriodMs = 30_000L
                            )
                            beep()
                            buzz()
                        }
                        else -> {
                            clock = c.copy(blackPeriods = 0, blackPeriodMs = 0)
                            winner = Stone.WHITE
                            showWinnerDialog = true
                            running = false
                            beep()
                            buzz()
                        }
                    }
                }
                Stone.WHITE -> {
                    when {
                        c.whiteMainMs > 0 -> {
                            val left = (c.whiteMainMs - dt).coerceAtLeast(0)
                            if (left == 0L && !warnedWhite) {
                                warnedWhite = true
                                beep()
                                buzz()
                            }
                            clock = c.copy(whiteMainMs = left)
                        }
                        c.whitePeriodMs > dt -> {
                            clock = c.copy(whitePeriodMs = c.whitePeriodMs - dt)
                        }
                        c.whitePeriods > 1 -> {
                            clock = c.copy(
                                whitePeriods = c.whitePeriods - 1,
                                whitePeriodMs = 30_000L
                            )
                            beep()
                            buzz()
                        }
                        else -> {
                            clock = c.copy(whitePeriods = 0, whitePeriodMs = 0)
                            winner = Stone.BLACK
                            showWinnerDialog = true
                            running = false
                            beep()
                            buzz()
                        }
                    }
                }
                null -> {}
            }
            // Byoyomi countdown: one tick per second through the
            // last 10 seconds of the active side's period.
            val cc = clock
            if (cc != null && winner == null) {
                val main = if (active == Stone.BLACK) {
                    cc.blackMainMs
                } else {
                    cc.whiteMainMs
                }
                val period = if (active == Stone.BLACK) {
                    cc.blackPeriodMs
                } else {
                    cc.whitePeriodMs
                }
                if (main <= 0L && period in 1L..10_500L) {
                    val sec = (period / 1000L).toInt()
                    if (sec != lastTickSecond) {
                        lastTickSecond = sec
                        beep()
                    }
                } else if (period > 10_500L) {
                    lastTickSecond = -1
                }
            }
        }
    }

    // 3.0.23: Beta 样子——Scaffold＋TopAppBar（返回箭头回工具页），
    // 内容左右 16dp、上下 12／32dp。
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text("实体棋盘棋钟", style = MaterialTheme.typography.titleLargeEmphasized)
                },
                navigationIcon = {
                    IconButton(onClick = { Haptics.click(); onBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        }
    ) { padding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)
    ) {
        M3eEnter(0) {
        Text(
            text = "两个人用真棋盘下棋，手机当棋钟：下完一步，点自己这边的钟。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
        Spacer(modifier = Modifier.height(16.dp))

        val c = clock
        if (c == null) {
        M3eEnter(1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "主时间：$minutes 分钟", style = MaterialTheme.typography.titleMediumEmphasized)
                TextButton(onClick = { Haptics.click(); showTimePicker = true }) { Text("更改") }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "读秒次数（每次 30 秒）", style = MaterialTheme.typography.titleMediumEmphasized)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = periods == 3,
                    onClick = {Haptics.tick();  periods = 3 },
                    label = { Text("3 次") }
                )
                FilterChip(
                    selected = periods == 5,
                    onClick = {Haptics.tick();  periods = 5 },
                    label = { Text("5 次") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "主时间用完进入读秒：30 秒内落子可保住当期读秒，读秒全部用完判负。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click();  startClock() },
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("开始计时（黑方先行）") }
        }
        } else {
        M3eEnter(1) {
            ClockPanel(
                isBlack = true,
                mainMs = c.blackMainMs,
                periodsLeft = c.blackPeriods,
                periodMs = c.blackPeriodMs,
                isActive = active == Stone.BLACK && running && !paused && winner == null,
                flash = flashSide == Stone.BLACK,
                hint = when {
                    winner != null -> "对局结束"
                    paused -> "已暂停"
                    active == Stone.BLACK -> "轮到你 · 点这里按钟"
                    else -> "对方行棋中"
                },
                onPress = { pressClock(Stone.BLACK) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            ClockPanel(
                isBlack = false,
                mainMs = c.whiteMainMs,
                periodsLeft = c.whitePeriods,
                periodMs = c.whitePeriodMs,
                isActive = active == Stone.WHITE && running && !paused && winner == null,
                flash = flashSide == Stone.WHITE,
                hint = when {
                    winner != null -> "对局结束"
                    paused -> "已暂停"
                    active == Stone.WHITE -> "轮到你 · 点这里按钟"
                    else -> "对方行棋中"
                },
                onPress = { pressClock(Stone.WHITE) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (winner != null) {
                Text(
                    text = if (winner == Stone.BLACK) "黑方超时 · 白方胜" else "白方超时 · 黑方胜",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = Color(0xFF2E7D32)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = "提示：下完一步点自己这边的钟；进入读秒或读秒少一次时，会响一声、震一下。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click();  paused = !paused },
                    enabled = winner == null,
                    modifier = Modifier.weight(1f)
                ) { Text(if (paused) "继续" else "暂停") }
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click();  resetClock() },
                    modifier = Modifier.weight(1f)
                ) { Text("重置") }
            }
        }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
    }

    if (winner != null && showWinnerDialog) {
        AlertDialog(
            onDismissRequest = { showWinnerDialog = false },
            title = { Text("对局结束", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Text(
                    if (winner == Stone.BLACK) "白方超时，黑方胜。" else "黑方超时，白方胜。"
                )
            },
            confirmButton = {
                TextButton(onClick = { Haptics.click(); startClock() }) { Text("再来一局") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); showWinnerDialog = false }) { Text("查看棋盘") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = minutes / 60,
            initialMinute = minutes % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("主时间", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "当前：${timeState.hour} 小时 ${timeState.minute} 分钟",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { Haptics.click(); useTimeInput = !useTimeInput }) {
                            Text(if (useTimeInput) "表盘" else "数字输入")
                        }
                    }
                    if (useTimeInput) {
                        TimeInput(state = timeState)
                    } else {
                        TimePicker(state = timeState)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (m in listOf(5, 10, 20, 30, 60)) {
                            FilterChip(
                                selected = timeState.hour * 60 + timeState.minute == m,
                                onClick = {
                                    Haptics.tick()
                                    timeState.hour = m / 60
                                    timeState.minute = m % 60
                                },
                                label = { Text("$m 分钟") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Haptics.click()
                    minutes = (timeState.hour * 60 + timeState.minute).coerceAtLeast(1)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); showTimePicker = false }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

@Composable
private fun ClockPanel(
    isBlack: Boolean,
    mainMs: Long,
    periodsLeft: Int,
    periodMs: Long,
    isActive: Boolean,
    hint: String,
    flash: Boolean = false,
    onPress: () -> Unit
) {
    val bg = if (isBlack) Color(0xFF263238) else Color(0xFFFAFAFA)
    val fg = if (isBlack) Color.White else Color(0xFF212121)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = bg),
        border = if (flash) {
            // Just-pressed flash: a brief bright blue frame.
            BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(
                if (isActive) 2.dp else 1.dp,
                if (isActive) Color(0xFFD64F7C) else Color.LightGray
            )
        },
        onClick = onPress
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isBlack) "黑方" else "白方",
                style = MaterialTheme.typography.titleMediumEmphasized, color = fg
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (mainMs > 0) {
                val s = (mainMs + 999) / 1000
                Text(
                    text = "%d:%02d".format(s / 60, s % 60),
                    fontSize = 52.sp, fontWeight = FontWeight.Bold, color = fg
                )
                Text(
                    text = "主时间 · 读秒 $periodsLeft 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.7f)
                )
            } else if (periodsLeft > 0) {
                Text(
                    text = "${(periodMs + 999) / 1000} 秒",
                    fontSize = 52.sp, fontWeight = FontWeight.Bold, color = fg
                )
                Text(
                    text = "读秒 · 还剩 $periodsLeft 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.7f)
                )
            } else {
                Text(
                    text = "时间到",
                    fontSize = 40.sp, fontWeight = FontWeight.Bold, color = fg
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isActive) Color(0xFFD64F7C) else fg.copy(alpha = 0.6f)
            )
        }
    }
}
