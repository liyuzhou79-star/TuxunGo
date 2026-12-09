package com.tuxungo.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Check
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    onStart: (GameConfig) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEditor: (Int, Int) -> Unit,
    onOpenGame: (com.tuxungo.android.LibraryGame) -> Unit = {},
    onOpenTraining: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activeModelName = remember {
        val models = com.tuxungo.android.engine.ModelStore.list(context)
        val activeId = com.tuxungo.android.engine.ModelStore.activeId(context)
        models.firstOrNull { it.id == activeId }?.displayName ?: "轻量模型"
    }
    val recentGames = remember {
        com.tuxungo.android.LibraryStore.listGames(context).take(3)
    }
    // The setup form remembers the last used configuration.
    val setupPrefs = remember {
        context.getSharedPreferences("setup_prefs", android.content.Context.MODE_PRIVATE)
    }
    var mode by remember {
        mutableStateOf(
            runCatching {
                GameMode.valueOf(setupPrefs.getString("mode", "PVP") ?: "PVP")
            }.getOrDefault(GameMode.PVP)
        )
    }
    var width by remember { mutableIntStateOf(setupPrefs.getInt("width", 19)) }
    var height by remember { mutableIntStateOf(setupPrefs.getInt("height", 19)) }
    var handicapText by remember {
        mutableStateOf(setupPrefs.getString("handicapText", "0") ?: "0")
    }
    var komiText by remember {
        mutableStateOf(setupPrefs.getString("komiText", "7.5") ?: "7.5")
    }
    var humanStone by remember {
        mutableStateOf(
            runCatching {
                com.tuxungo.android.go.Stone.valueOf(
                    setupPrefs.getString("humanStone", "BLACK") ?: "BLACK"
                )
            }.getOrDefault(com.tuxungo.android.go.Stone.BLACK)
        )
    }
    var aiVisits by remember { mutableIntStateOf(setupPrefs.getInt("aiVisits", 200)) }
    var aiRank by remember {
        mutableStateOf(setupPrefs.getString("aiRank", "max") ?: "max")
    }
    var rankMenuOpen by remember { mutableStateOf(false) }
    // Mascot easter egg: five quick taps open the lifetime stats.
    var mascotTaps by remember { mutableIntStateOf(0) }
    var lastMascotTap by remember { mutableStateOf(0L) }
    var showEgg by remember { mutableStateOf(false) }
    var clockMinutes by remember { mutableIntStateOf(setupPrefs.getInt("clockMinutes", 0)) }
    var seriesTarget by remember { mutableIntStateOf(setupPrefs.getInt("seriesTarget", 0)) }
    var focusMode by remember { mutableStateOf(setupPrefs.getBoolean("focusMode", false)) }
    var oneColor by remember { mutableStateOf(setupPrefs.getBoolean("oneColor", false)) }
    var byoyomiPeriods by remember {
        mutableIntStateOf(setupPrefs.getInt("byoyomiPeriods", 3))
    }
    var showUnsupportedDialog by remember { mutableStateOf(false) }
    // The home page is deliberately minimal now: quick start, the
    // start button and entry cards. Everything adjustable lives on
    // the detail page behind the settings card.
    var showDetail by remember { mutableStateOf(false) }
    var nigiriResult by remember { mutableStateOf("") }
    // Collapsible detail-page sections: only the mode section
    // starts open, the rest expand when needed.
    var secMode by remember { mutableStateOf(true) }
    var secClock by remember { mutableStateOf(clockMinutes > 0) }
    var secBoard by remember { mutableStateOf(false) }
    var secHandicap by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(
        mode, width, height, handicapText, komiText, humanStone, aiVisits,
        clockMinutes, byoyomiPeriods, seriesTarget, focusMode, oneColor, aiRank
    ) {
        setupPrefs.edit()
            .putString("mode", mode.name)
            .putInt("width", width)
            .putInt("height", height)
            .putString("handicapText", handicapText)
            .putString("komiText", komiText)
            .putString("humanStone", humanStone.name)
            .putInt("aiVisits", aiVisits)
            .putInt("clockMinutes", clockMinutes)
            .putInt("byoyomiPeriods", byoyomiPeriods)
            .putInt("seriesTarget", seriesTarget)
            .putBoolean("focusMode", focusMode)
            .putBoolean("oneColor", oneColor)
            .putString("aiRank", aiRank)
            .apply()
    }

    val handicapSupported = width == height && width in listOf(9, 13, 19)
    val handicapInput = handicapText.toIntOrNull()?.coerceIn(0, 9) ?: 0
    // A 1-stone "handicap" is just an even game with adjusted komi.
    val effectiveHandicap = if (handicapSupported && handicapInput != 1) handicapInput else 0
    // Handicap games are normally played with a half-point komi: when
    // a handicap is picked and the komi still shows the even-game
    // default, switch it (and back when the handicap is removed).
    // A komi the user typed themselves is never touched.
    androidx.compose.runtime.LaunchedEffect(effectiveHandicap) {
        if (effectiveHandicap >= 2 && komiText == "7.5") {
            komiText = "0.5"
        } else if (effectiveHandicap == 0 && komiText == "0.5") {
            komiText = "7.5"
        }
    }
    val komiInput = komiText.toDoubleOrNull()?.coerceIn(0.0, 20.0) ?: 7.5
    /** KataGo reliably supports boards with both sides in 7..19. */
    val aiSupported = (width in 7..19 && height in 7..19)
    val needsAi = mode != GameMode.PVP
    val blocked = needsAi && !aiSupported
    fun startGame() {
        if (blocked) {
            showUnsupportedDialog = true
        } else {
            if (mode == GameMode.EVE && seriesTarget > 0) {
                com.tuxungo.android.SeriesStore.reset(context)
            }
            if (mode == GameMode.PVE) {
                // The chosen rank cap applies to the AI's side.
                val aiStone = humanStone.other()
                val cur = com.tuxungo.android.engine.SideAiStore.load(
                    context, aiStone, aiVisits
                )
                com.tuxungo.android.engine.SideAiStore.save(
                    context, aiStone, cur.copy(rank = aiRank, visits = aiVisits)
                )
            }
            onStart(
                GameConfig(
                    mode, width, height, effectiveHandicap,
                    komi = komiInput, humanStone = humanStone, aiVisits = aiVisits,
                    clockMinutes = clockMinutes,
                    byoyomiPeriods = byoyomiPeriods,
                    seriesTarget = if (mode == GameMode.EVE) seriesTarget else 0,
                    focusMode = focusMode,
                    oneColor = if (mode != GameMode.EVE) oneColor else false
                )
            )
        }
    }
    val modeLabel = when (mode) {
        GameMode.PVP -> "人对人"
        GameMode.PVE -> "人对 AI"
        GameMode.EVE -> "AI 对 AI"
    }
    val configSummary = modeLabel + " · ${width}×${height} · " +
        if (clockMinutes > 0) "${clockMinutes} 分钟" else "不限时"

    // 3.0.20: 详细页的手势补洞——3.0.18 只管了 MainActivity 层，
    // 这个内部状态没接，手势在详细页会被全局 handler 吃掉、
    // 什么都不发生；这里接住，先回首页态。
    BackHandler(enabled = showDetail) { Haptics.click(); showDetail = false }
    // 3.0.19: Beta 样子——Scaffold＋大顶栏（大标题＋副标题），内容
    // 左右 16dp、上下 12／32dp，卡间距 12dp。
    // 3.0.20: 顶栏随状态换——详细页是 TopAppBar＋返回箭头，
    // 首页态保持 LargeTopAppBar。
    // 3.1.6: home LargeTopAppBar collapses on scroll (official
    // exitUntilCollapsed behavior); the detail TopAppBar stays fixed.
    val homeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // 3.1.9: detail TopAppBar hides on scroll down and returns on
    // scroll up (enterAlways, so the back arrow is never far away).
    val detailScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier
            .nestedScroll(homeScrollBehavior.nestedScrollConnection)
            .nestedScroll(detailScrollBehavior.nestedScrollConnection),
        topBar = {
            if (showDetail) {
                TopAppBar(
                    scrollBehavior = detailScrollBehavior,
                    title = {
                        Text(
                            "对局设置",
                            style = MaterialTheme.typography.titleLargeEmphasized
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { Haptics.click(); showDetail = false }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    }
                )
            } else {
                LargeTopAppBar(
                    scrollBehavior = homeScrollBehavior,
                    title = {
                        Column {
                            Text(
                                "TuxunGo",
                                style = MaterialTheme.typography.headlineLargeEmphasized
                            )
                            Text(
                                "免费开源的围棋对弈与 AI 分析",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                )
            }
        }
    ) { padding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 32.dp)
    ) {
        // 3.0.19：首页状态卡按 Beta 的样子——extraLarge 圆角＋
        // 调色盘渐变＋强调字阶；吉祥物（品牌）和点五下开隐藏
        // 数据的彩蛋原样保留，名字和标语挪到顶栏去了。
        M3eEnter(0) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .padding(20.dp)
        ) {
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            // The mascot. Five quick taps in a row open the
            // hidden lifetime-stats page (an easter egg).
            Mascot(
                modifier = Modifier
                    .size(64.dp)
                    .clickable {
                        val now = System.currentTimeMillis()
                        mascotTaps = if (now - lastMascotTap > 1500) {
                            1
                        } else {
                            mascotTaps + 1
                        }
                        lastMascotTap = now
                        if (mascotTaps >= 5) {
                            mascotTaps = 0
                            showEgg = true
                        }
                    }
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "内置 KataGo 引擎",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "当前模型：$activeModelName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "完全离线 · 无需联网",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (showDetail) {
        M3eEnter(1) {
        // 3.0.20: 详细页的组一张卡——surfaceContainer 底、large 形状。
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        SetupSection(title = "对弈模式", expanded = secMode, onToggle = { secMode = !secMode }) {
        Box(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.ButtonGroup(
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
            ) {
                toggleableItem(
                    checked = mode == GameMode.PVP,
                    label = "人对人",
                    onCheckedChange = { if (it) { Haptics.tick(); mode = GameMode.PVP } }
                )
                toggleableItem(
                    checked = mode == GameMode.PVE,
                    label = "人对 AI",
                    onCheckedChange = { if (it) { Haptics.tick(); mode = GameMode.PVE } }
                )
                toggleableItem(
                    checked = mode == GameMode.EVE,
                    label = "AI 对 AI",
                    onCheckedChange = { if (it) { Haptics.tick(); mode = GameMode.EVE } }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (mode) {
                GameMode.PVP -> "和朋友轮流落子"
                GameMode.PVE -> "挑战 KataGo"
                GameMode.EVE -> "看 AI 互搏"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (mode == GameMode.EVE) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "两个 AI 使用当前模型轮流落子，可随时暂停，暂停时可分析局面。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("专注模式", style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    "隐藏胜率、一选提示和形势分析，专心下棋；后台照常算，终局复盘不受影响",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                        checked = focusMode,
                        onCheckedChange = { Haptics.tick(); focusMode = it },
                        thumbContent = if (focusMode) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        }
                    )
        }
        if (mode != GameMode.EVE) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("一色棋", style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    "双方棋子都显示黑色，全靠记忆下棋；顶栏点「显色」可以偷看一眼",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                        checked = oneColor,
                        onCheckedChange = { Haptics.tick(); oneColor = it },
                        thumbContent = if (oneColor) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        }
                    )
        }
        }
        if (mode == GameMode.PVE) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "你执子", style = MaterialTheme.typography.titleMediumEmphasized)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.ButtonGroup(
                    overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                    ) {
                    toggleableItem(
                        checked = humanStone == com.tuxungo.android.go.Stone.BLACK,
                        label = "执黑",
                        onCheckedChange = { if (it) { Haptics.tick(); humanStone = com.tuxungo.android.go.Stone.BLACK } }
                    )
                    toggleableItem(
                        checked = humanStone == com.tuxungo.android.go.Stone.WHITE,
                        label = "执白",
                        onCheckedChange = { if (it) { Haptics.tick(); humanStone = com.tuxungo.android.go.Stone.WHITE } }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "AI 难度", style = MaterialTheme.typography.titleMediumEmphasized)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.ButtonGroup(
                    overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                    ) {
                    toggleableItem(
                        checked = aiVisits == 50,
                        label = "简单",
                        onCheckedChange = { if (it) { Haptics.tick(); aiVisits = 50 } }
                    )
                    toggleableItem(
                        checked = aiVisits == 200,
                        label = "中等",
                        onCheckedChange = { if (it) { Haptics.tick(); aiVisits = 200 } }
                    )
                    toggleableItem(
                        checked = aiVisits == 800,
                        label = "困难",
                        onCheckedChange = { if (it) { Haptics.tick(); aiVisits = 800 } }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "AI 棋力定级", style = MaterialTheme.typography.titleMediumEmphasized)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { Haptics.click(); rankMenuOpen = true },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("棋力：${com.tuxungo.android.engine.SideAiStore.rankLabel(aiRank)}") }
                androidx.compose.material3.DropdownMenu(
                    expanded = rankMenuOpen,
                    onDismissRequest = { rankMenuOpen = false }
                ) {
                    for (r in com.tuxungo.android.engine.SideAiStore.RANKS) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(com.tuxungo.android.engine.SideAiStore.rankLabel(r))
                            },
                            leadingIcon = if (r == aiRank) { { Icon(imageVector = Icons.Filled.Check, contentDescription = null) } } else null,
                            onClick = {
                                Haptics.tick()
                                rankMenuOpen = false
                                aiRank = r
                            }
                        )
                    }
                }
            }
            Text(
                text = "定级后，AI 按这个级别的真人棋风下棋，会犯这个级别常犯的错，不是故意乱下；Max 为全部实力。局内的「AI 托管」面板里也能随时改，AI 对 AI 时双方可以分别定级。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(24.dp))

        if (mode == GameMode.EVE) {
            Text(text = "系列赛（表演赛）", style = MaterialTheme.typography.titleMediumEmphasized)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.ButtonGroup(
                    overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                    ) {
                    toggleableItem(
                        checked = seriesTarget == 0,
                        label = "不开启",
                        onCheckedChange = { if (it) { Haptics.tick(); seriesTarget = 0 } }
                    )
                    toggleableItem(
                        checked = seriesTarget == 2,
                        label = "三局两胜",
                        onCheckedChange = { if (it) { Haptics.tick(); seriesTarget = 2 } }
                    )
                    toggleableItem(
                        checked = seriesTarget == 3,
                        label = "五局三胜",
                        onCheckedChange = { if (it) { Haptics.tick(); seriesTarget = 3 } }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "开启后两个 AI 交换黑白连打多局，先赢满局数的一方夺冠，每局结束自动开下一局。双方用哪个模型、各自多强，在对局里的 AI 托管面板分别设置。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        SetupSection(title = "用时（棋钟）", expanded = secClock, onToggle = { secClock = !secClock }) {
        Box(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
            ) {
                toggleableItem(
                    checked = clockMinutes == 0,
                    label = "不限时",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 0 } }
                )
                toggleableItem(
                    checked = clockMinutes == 5,
                    label = "5 分钟",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 5 } }
                )
                toggleableItem(
                    checked = clockMinutes == 10,
                    label = "10 分钟",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 10 } }
                )
                toggleableItem(
                    checked = clockMinutes == 20,
                    label = "20 分钟",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 20 } }
                )
                toggleableItem(
                    checked = clockMinutes == 30,
                    label = "30 分钟",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 30 } }
                )
                toggleableItem(
                    checked = clockMinutes == 60,
                    label = "60 分钟",
                    onCheckedChange = { if (it) { Haptics.tick(); clockMinutes = 60 } }
                )
            }
        }
        if (clockMinutes > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(text = "读秒次数", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(modifier = Modifier.weight(1f)) {
                    androidx.compose.material3.ButtonGroup(
                        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                    ) {
                        for (n in listOf(3, 5)) {
                            toggleableItem(
                                checked = byoyomiPeriods == n,
                                label = "$n 次",
                                onCheckedChange = { if (it) { Haptics.tick(); byoyomiPeriods = n } }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "每方主时间 ${clockMinutes} 分钟，用完进入读秒（${byoyomiPeriods} 次 × 30 秒），读秒也用完判负。第一手落子后开始计时。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        SetupSection(title = "棋盘大小", expanded = secBoard, onToggle = { secBoard = !secBoard }) {
        Box(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.ButtonGroup(
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
            ) {
                toggleableItem(
                    checked = width == 19 && height == 19,
                    label = "19×19",
                    onCheckedChange = { if (it) { Haptics.tick(); { width = 19; height = 19 } } }
                )
                toggleableItem(
                    checked = width == 13 && height == 13,
                    label = "13×13",
                    onCheckedChange = { if (it) { Haptics.tick(); { width = 13; height = 13 } } }
                )
                toggleableItem(
                    checked = width == 9 && height == 9,
                    label = "9×9",
                    onCheckedChange = { if (it) { Haptics.tick(); { width = 9; height = 9 } } }
                )
                toggleableItem(
                    checked = width == 13 && height == 9,
                    label = "13×9",
                    onCheckedChange = { if (it) { Haptics.tick(); { width = 13; height = 9 } } }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "宽：$width 路", style = MaterialTheme.typography.bodyMedium)
        var lastWidthTick by remember { mutableFloatStateOf(-1f) }
        Slider(
            value = width.toFloat(),
            onValueChange = {
                if (it != lastWidthTick) {
                    lastWidthTick = it
                    Haptics.tick()
                }
                width = it.toInt()
            },
            valueRange = 5f..25f,
            steps = 19,
            modifier = Modifier.fillMaxWidth()
        )
        Text(text = "高：$height 路", style = MaterialTheme.typography.bodyMedium)
        var lastHeightTick by remember { mutableFloatStateOf(-1f) }
        Slider(
            value = height.toFloat(),
            onValueChange = {
                if (it != lastHeightTick) {
                    lastHeightTick = it
                    Haptics.tick()
                }
                height = it.toInt()
            },
            valueRange = 5f..25f,
            steps = 19,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (aiSupported) "KataGo 官方支持范围内" else "超出 KataGo 支持范围（7–19 路）：AI 下不了，人对人可以下",
            style = MaterialTheme.typography.bodyMedium,
            color = if (aiSupported) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.error
        )
        }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        SetupSection(title = "让子与贴目", expanded = secHandicap, onToggle = { secHandicap = !secHandicap }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            androidx.compose.material3.OutlinedTextField(
                value = handicapText,
                onValueChange = { v -> handicapText = v.filter { it.isDigit() }.take(1) },
                label = { Text("让子数") },
                enabled = handicapSupported,
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                ),
                modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.OutlinedTextField(
                value = komiText,
                onValueChange = { v -> komiText = v.filter { it.isDigit() || it == '.' }.take(5) },
                label = { Text("贴目") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                ),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (handicapSupported) {
                "让子填 2–9（仅 9 / 13 / 19 路方棋盘）；填 0 或 1 按分先处理。贴目随便填：中国规则常用 7.5，日本规则常用 6.5，不贴目填 0。"
            } else {
                "当前棋盘不支持让子（仅 9 / 13 / 19 路方棋盘可以）。贴目随便填：中国规则常用 7.5，日本规则常用 6.5，不贴目填 0。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
        }
        }
        }
        if (mode != GameMode.EVE) {
            Spacer(modifier = Modifier.height(16.dp))
            M3eEnter(2) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "猜先（随机）",
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "不用真的抓子猜单双：点一下，黑白立刻随机分好，开局直接生效。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            val stone = if (kotlin.random.Random.nextBoolean()) {
                                com.tuxungo.android.go.Stone.BLACK
                            } else {
                                com.tuxungo.android.go.Stone.WHITE
                            }
                            if (mode == GameMode.PVE) {
                                humanStone = stone
                                nigiriResult = if (stone == com.tuxungo.android.go.Stone.BLACK) {
                                    "分好了：你执黑（先行）"
                                } else {
                                    "分好了：你执白（后行）"
                                }
                            } else {
                                nigiriResult = "分好了：本局黑白随机决定，黑方先行"
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("随机分黑白") }
                    if (nigiriResult.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = nigiriResult,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            }
        }
        }
        Spacer(modifier = Modifier.height(20.dp))

        M3eEnter(if (showDetail) 3 else 1) {
        GameButton(
            text = if (blocked) "开始对局（AI 不支持此棋盘）" else "开始对局",
            onClick = { startGame() },
            danger = blocked,
            modifier = Modifier.fillMaxWidth()
        )
        }
        if (showDetail) {
            Spacer(modifier = Modifier.height(10.dp))
            M3eEnter(4) {
            androidx.compose.material3.OutlinedButton(
                onClick = { onOpenEditor(width, height) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("摆棋（自己摆局面开局）") }
            }
        }
        if (!showDetail) {
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(2) {
        MenuCard(
            title = "对局设置",
            desc = "模式 · 棋盘 · 让子贴目 · 棋钟 · 猜先",
            foot = "当前：$configSummary",
            icon = AppIconKind.SETTINGS,
            onClick = { showDetail = true }
        )
        }
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(3) {
        MenuCard(
            title = "训练",
            desc = "猜一选 · 死活题，慢慢涨棋",
            foot = "今日一题和错题本都在这里",
            icon = AppIconKind.TRAINING,
            onClick = onOpenTraining
        )
        }
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(4) {
        MenuCard(
            title = "资料与工具",
            desc = "棋谱库 · 我的数据 · AI 模型 · 实体棋盘棋钟",
            foot = "当前模型：$activeModelName",
            icon = AppIconKind.LIBRARY,
            onClick = onOpenTools
        )
        }
        if (recentGames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(5) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
            Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "最近棋谱",
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Spacer(modifier = Modifier.height(4.dp))
            for (g in recentGames) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onOpenGame(g) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    GameThumb(g, modifier = Modifier.size(46.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${g.title} · ${g.moves.size} 手",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            java.text.SimpleDateFormat(
                                "MM-dd HH:mm",
                                java.util.Locale.getDefault()
                            ).format(java.util.Date(g.createdAt)) +
                                if (g.resultText.isNotBlank()) {
                                    " · ${g.resultText}"
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
            }
            }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(6) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = "版本 " + remember {
                    try {
                        context.packageManager
                            .getPackageInfo(context.packageName, 0)
                            .versionName ?: ""
                    } catch (e: Exception) {
                        ""
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = { Haptics.click(); onOpenSettings() },
                shapes = ButtonDefaults.shapes()
            ) { Text("设置", style = MaterialTheme.typography.bodySmall) }
            TextButton(
                onClick = { Haptics.click(); onOpenGuide() },
                shapes = ButtonDefaults.shapes()
            ) { Text("新手指南", style = MaterialTheme.typography.bodySmall) }
        }
        }
    }
    }

    if (showEgg) {
        EggStatsDialog(onDismiss = { showEgg = false })
    }

    if (showUnsupportedDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showUnsupportedDialog = false },
            title = { Text("这个棋盘 AI 下不了", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Text(
                    "当前棋盘是 ${width}×${height} 路，超出了 KataGo 引擎可靠支持的范围（宽和高都要在 7–19 路之间）。" +
                        "人对人模式不受影响，可以正常下。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Haptics.click()
                        showUnsupportedDialog = false
                        mode = GameMode.PVP
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text("改下人对人") }
            },
            dismissButton = {
                TextButton(
                    onClick = { Haptics.click(); showUnsupportedDialog = false },
                    shapes = ButtonDefaults.shapes()
                ) { Text("去改棋盘") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

/** A collapsible section of the detail page: tap the header to
 *  fold it away, so the page is not one long wall of options. */
@Composable
private fun SetupSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    // 展开箭头：M3E 弹性弹簧转 180 度（收起 0 度、展开 180 度）。
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )
    Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                Haptics.tick()
                onToggle()
            }
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = if (expanded) "收起" else "展开",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.rotate(arrowRotation)
        )
    }
    // 3.0.4：展开动效回来了——2.89.0 拿掉它是为了避嫌，但 2.99.0
    // 定罪闪退是 ButtonGroup 溢出量测的 minWidth 问题，和高度动画
    // 没关系；7 个组包了 Box，动画里量尺寸也不会崩。动效照对局页
    // MiniTrend 那套：进 220ms 展开＋180ms 淡入，出 180ms 收缩＋
    // 120ms 淡出。
    androidx.compose.animation.AnimatedVisibility(
        visible = expanded,
        enter = androidx.compose.animation.expandVertically(
            animationSpec = androidx.compose.animation.core.tween(220)
        ) + androidx.compose.animation.fadeIn(
            animationSpec = androidx.compose.animation.core.tween(180)
        ),
        exit = androidx.compose.animation.shrinkVertically(
            animationSpec = androidx.compose.animation.core.tween(180)
        ) + androidx.compose.animation.fadeOut(
            animationSpec = androidx.compose.animation.core.tween(120)
        )
    ) {
        Column {
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

/** One label/value row of the easter-egg stats page. */
@Composable
private fun EggRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            text = label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EggSection(title: String) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(2.dp))
}

/**
 * The mascot easter egg: five quick taps on the home mascot open
 * this lifetime record — every stone played, every game opened,
 * black/white win rates and the training numbers, grouped in
 * sections. Data comes from the game library (finished games are
 * auto-saved there) and the training stores.
 */
@Composable
private fun EggStatsDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val games = remember { com.tuxungo.android.LibraryStore.listGames(context) }
    val totalMoves = games.sumOf { it.moves.size }
    val blackWins = games.count { it.resultText.startsWith("黑") }
    val whiteWins = games.count { it.resultText.startsWith("白") }
    val decided = blackWins + whiteWins
    val unfinished = games.size - decided
    val longest = games.maxByOrNull { it.moves.size }
    val avgMoves = if (games.isNotEmpty()) totalMoves / games.size else 0
    fun pct(n: Int): String =
        if (decided > 0) String.format("%.1f%%", n * 100.0 / decided) else "—"
    val tsumegoPrefs = remember {
        context.getSharedPreferences("tsumego_prefs", android.content.Context.MODE_PRIVATE)
    }
    val solvedCount = (tsumegoPrefs.getString("solved", "") ?: "")
        .split(",").count { it.isNotBlank() }
    var tsumegoMiss = 0
    for (i in TSUMEGO_PROBLEMS.indices) {
        tsumegoMiss += tsumegoPrefs.getInt("miss_$i", 0)
    }
    val guessPrefs = remember {
        context.getSharedPreferences("guess_prefs", android.content.Context.MODE_PRIVATE)
    }
    val guessBest = guessPrefs.getInt("bestScore", 0)
    val guessStreak = guessPrefs.getInt("bestStreak", 0)
    val guessMistakes = (guessPrefs.getString("mistakes", "") ?: "")
        .split("|").count { it.isNotBlank() }
    val byMode = games.groupBy { it.modeLabel }
        .entries.sortedByDescending { it.value.size }
    val rankedTallies = remember {
        com.tuxungo.android.RankedStore.loadAll(context)
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Mascot(modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "彩蛋 · 你的围棋档案",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "连点吉祥物五次找到的隐藏页，记录你在这个 App 里的全部战绩。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EggSection("对局")
                EggRow("累计对局", "${games.size} 局")
                EggRow("累计落子", "$totalMoves 子")
                EggRow("平均每局", "$avgMoves 手")
                EggRow(
                    "最长一局",
                    longest?.let { "${it.moves.size} 手（${it.title}）" } ?: "—"
                )
                EggSection("胜负（已分胜负 $decided 局）")
                EggRow("黑方胜", "$blackWins 局 · ${pct(blackWins)}")
                EggRow("白方胜", "$whiteWins 局 · ${pct(whiteWins)}")
                EggRow("未分胜负", "$unfinished 局")
                if (rankedTallies.isNotEmpty()) {
                    EggSection("定级战绩（对 AI 定级）")
                    val ordered = rankedTallies.entries.sortedBy { (rank, _) ->
                        com.tuxungo.android.engine.SideAiStore.RANKS.indexOf(rank)
                    }
                    if (ordered.isNotEmpty()) {
                        EggRow(
                            "合计",
                            "${ordered.sumOf { it.value[0] }} 胜 " +
                                "${ordered.sumOf { it.value[1] }} 负"
                        )
                    }
                    for ((rank, wl) in ordered) {
                        EggRow(
                            "对 ${com.tuxungo.android.engine.SideAiStore.rankLabel(rank)}",
                            "${wl[0]} 胜 ${wl[1]} 负"
                        )
                    }
                    val bestWin = ordered.firstOrNull { it.value[0] > 0 }
                    EggRow(
                        "最高胜档",
                        bestWin?.let {
                            "赢过 ${com.tuxungo.android.engine.SideAiStore.rankLabel(it.key)}"
                        } ?: "暂未赢下定级局"
                    )
                }
                if (byMode.isNotEmpty()) {
                    EggSection("各模式")
                    for ((label, list) in byMode) {
                        EggRow(label, "${list.size} 局 · ${list.sumOf { it.moves.size }} 子")
                    }
                }
                EggSection("训练")
                EggRow("死活题已解", "$solvedCount / ${TSUMEGO_PROBLEMS.size} 题")
                EggRow("死活题累计错次", "$tsumegoMiss 次")
                EggRow("猜一选最高分", "$guessBest 分")
                EggRow("猜一选最高连对", "$guessStreak 题")
                EggRow("猜一选错题待复习", "$guessMistakes 题")
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "数据来自棋谱库（已结束的对局会自动保存）和训练记录。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { Haptics.click(); onDismiss() },
                shapes = ButtonDefaults.shapes()
            ) { Text("关闭") }
        },
        shape = MaterialTheme.shapes.extraLarge
        )
}
