package com.tuxungo.android.ui

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.tuxungo.android.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuxungo.android.AppSettings
import com.tuxungo.android.R
import com.tuxungo.android.SettingsStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAccentChange: (String) -> Unit = {},
    onThemeModeChange: (String) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onAmoledChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(SettingsStore.load(context)) }

    val previewPool = remember {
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
    DisposableEffect(Unit) { onDispose { previewPool.release() } }

    fun update(next: AppSettings) {
        settings = next
        SettingsStore.save(context, next)
        Haptics.enabled = next.vibrationEnabled
    }

    // Settings are grouped into sub-pages so the screen is not one
    // long crowded list: "home" shows the groups, the rest show one
    // group's controls each.
    var page by remember { mutableStateOf("home") }
    val pageTitle = when (page) {
        "play" -> "对局与操作"
        "look" -> "外观"
        "sound" -> "声音与震动"
        "judge" -> "形势判断"
        "data" -> "数据与更新"
        "about" -> "关于"
        else -> "设置"
    }

    // 3.0.18: the edge-swipe gesture on a sub-page goes back to the
    // settings home, not the app home. Disabled there, so the
    // MainActivity handler takes the app home instead.
    BackHandler(enabled = page != "home") {
        Haptics.click()
        page = "home"
    }

    fun previewFromList(resList: List<Int>) {
        val sid = previewPool.load(context, resList.random(), 1)
        // SoundPool loads asynchronously; retry briefly until ready.
        Thread {
            var tries = 0
            while (tries < 20) {
                if (previewPool.play(sid, 0.9f, 0.9f, 1, 0, 1f) != 0) break
                Thread.sleep(50)
                tries++
            }
        }.start()
    }

    fun previewPlace(id: String) = previewFromList(SettingsStore.placeSoundResList(id))

    fun previewCapture(id: String) = previewFromList(SettingsStore.captureSoundResList(id))

    // 3.0.21: Beta 样子——Scaffold＋顶栏：首页大顶栏，子页
    // TopAppBar＋返回箭头；内容左右 16dp、上下 12／32dp。
    // 3.1.7: home LargeTopAppBar collapses on scroll; sub-page
    // TopAppBar hides on scroll down and returns on scroll up
    // (enterAlways, so the back arrow is never far away).
    val homeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val subScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(
            if (page == "home") homeScrollBehavior.nestedScrollConnection
            else subScrollBehavior.nestedScrollConnection
        ),
        topBar = {
            if (page == "home") {
                LargeTopAppBar(
                    scrollBehavior = homeScrollBehavior,
                    title = {
                        Column {
                            Text(
                                "设置",
                                style = MaterialTheme.typography.headlineLargeEmphasized
                            )
                            Text(
                                "按类别分好，一点都不挤",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    scrollBehavior = subScrollBehavior,
                    title = {
                        Text(
                            pageTitle,
                            style = MaterialTheme.typography.titleLargeEmphasized
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { Haptics.click(); page = "home" }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回"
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
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)
    ) {
        if (page == "home") {
            M3eEnter(0) {
            MenuCard(
                title = "对局与操作",
                desc = "确认落子、坐标、手数、屏幕常亮、观战节奏、自动分析",
                foot = "",
                icon = AppIconKind.EDIT,
                onClick = { page = "play" }
            )
            }
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(1) {
            MenuCard(
                title = "外观",
                desc = "主题色、棋盘样式（带实时预览）",
                foot = "",
                icon = AppIconKind.APPEARANCE,
                onClick = { page = "look" }
            )
            }
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(2) {
            MenuCard(
                title = "声音与震动",
                desc = "落子与提子音效、震动反馈",
                foot = "",
                icon = AppIconKind.SOUND,
                onClick = { page = "sound" }
            )
            }
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(3) {
            MenuCard(
                title = "形势判断",
                desc = "领地着色蔓延与浓淡、判断计算量、死子严格度、面板显示",
                foot = "",
                icon = AppIconKind.JUDGE,
                onClick = { page = "judge" }
            )
            }
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(4) {
            MenuCard(
                title = "数据与更新",
                desc = "备份与恢复、检查更新、恢复默认设置",
                foot = "",
                icon = AppIconKind.LIBRARY,
                onClick = { page = "data" }
            )
            }
            Spacer(modifier = Modifier.height(12.dp))
            M3eEnter(5) {
            MenuCard(
                title = "关于 TuxunGo",
                desc = "版本、源码、开源许可、崩溃记录",
                foot = "",
                icon = AppIconKind.GUIDE,
                onClick = { page = "about" }
            )
            }
        }

        if (page == "play") {
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "落子方式", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "确认落子", style = MaterialTheme.typography.bodyLarge)
                Text(text = "点一次预览，再点一次才落子，防误触", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.confirmMove,
                onCheckedChange = { Haptics.tick(); update(settings.copy(confirmMove = it)) },
                thumbContent = if (settings.confirmMove) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "显示坐标", style = MaterialTheme.typography.bodyLarge)
                Text(text = "棋盘四周的字母与数字", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.showCoordinates,
                onCheckedChange = { Haptics.tick(); update(settings.copy(showCoordinates = it)) },
                thumbContent = if (settings.showCoordinates) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "棋盘铺满屏幕", style = MaterialTheme.typography.bodyLarge)
                Text(text = "棋盘边贴到屏幕边（铺满时不显示坐标）", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.boardFill,
                onCheckedChange = { Haptics.tick(); update(settings.copy(boardFill = it)) },
                thumbContent = if (settings.boardFill) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "落子放大镜", style = MaterialTheme.typography.bodyLarge)
                Text(text = "待确认落子时，角上放大周围 5×5", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.magnifier,
                onCheckedChange = { Haptics.tick(); update(settings.copy(magnifier = it)) },
                thumbContent = if (settings.magnifier) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "显示手数", style = MaterialTheme.typography.bodyLarge)
                Text(text = "在棋子上标出第几手落的", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.showMoveNumbers,
                onCheckedChange = { Haptics.tick(); update(settings.copy(showMoveNumbers = it)) },
                thumbContent = if (settings.showMoveNumbers) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "对局时屏幕常亮", style = MaterialTheme.typography.bodyLarge)
                Text(text = "长考和观战 AI 对决时屏幕不熄灭", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.keepScreenOn,
                onCheckedChange = { Haptics.tick(); update(settings.copy(keepScreenOn = it)) },
                thumbContent = if (settings.keepScreenOn) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "智能裁判", style = MaterialTheme.typography.bodyLarge)
                Text(text = "局面完全收官时自动判定胜负（先展示，3 秒后判终）", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.refereeEnabled,
                onCheckedChange = { Haptics.tick(); update(settings.copy(refereeEnabled = it)) },
                thumbContent = if (settings.refereeEnabled) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "AI 故意失误", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "全力的 AI 稳赢时每局随机 1～2 手故意失误（保证不输、大龙打架时不放），复盘里专门标记",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.aiBlunders,
                onCheckedChange = { Haptics.tick(); update(settings.copy(aiBlunders = it)) },
                thumbContent = if (settings.aiBlunders) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "终局自动存图", style = MaterialTheme.typography.bodyLarge)
                Text(text = "对局结束时把终局局面图自动存到相册", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.autoSaveImage,
                onCheckedChange = { Haptics.tick(); update(settings.copy(autoSaveImage = it)) },
                thumbContent = if (settings.autoSaveImage) {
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
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "AI 对 AI 观战节奏", style = MaterialTheme.typography.titleMediumEmphasized)
        Text(text = "两个 AI 对弈时每手之间的停顿", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, label) in SettingsStore.EVE_SPEEDS) {
                FilterChip(
                    selected = settings.eveSpeed == id,
                    onClick = { Haptics.tick(); update(settings.copy(eveSpeed = id)) },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (settings.eveSpeed == id) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))

        M3eEnter(1) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "对局自动分析", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "对局时后台默默算每一手的胜率（终局复盘秒开靠它）。深度更准但更耗电。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((v, label) in SettingsStore.AUTO_VISITS) {
                FilterChip(
                    selected = settings.autoVisits == v,
                    onClick = { Haptics.tick(); update(settings.copy(autoVisits = v)) },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (settings.autoVisits == v) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        
        }
        }}
        }

        if (page == "look") {
        val effectiveDark = when (settings.themeMode) {
            "dark" -> true
            "light" -> false
            else -> isSystemInDarkTheme()
        }
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "外观模式", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, label) in SettingsStore.THEME_MODES) {
                FilterChip(
                    selected = settings.themeMode == id,
                    onClick = {
                        Haptics.tick()
                        update(settings.copy(themeMode = id))
                        onThemeModeChange(id)
                    },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (settings.themeMode == id) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        Text(
            text = "深色模式只改变界面配色，棋盘和棋子保持原样；晚上看棋不刺眼。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "纯黑模式", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (effectiveDark) "深色时背景和卡片全黑" else "只在深色模式下生效",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.amoled,
                enabled = effectiveDark,
                onCheckedChange = { Haptics.tick(); update(settings.copy(amoled = it)); onAmoledChange(it) },
                thumbContent = if (settings.amoled) {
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
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))

        M3eEnter(1) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "主题色", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, label) in SettingsStore.ACCENTS) {
                FilterChip(
                    selected = settings.accent == id,
                    enabled = !settings.dynamicColor,
                    onClick = {
                        Haptics.tick()
                        update(settings.copy(accent = id))
                        onAccentChange(id)
                    },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (settings.accent == id) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "动态颜色", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) "跟随系统壁纸取色，打开后上面三个主题色不生效" else "需要 Android 12 及以上，当前系统不支持",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = settings.dynamicColor,
                enabled = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S,
                onCheckedChange = { Haptics.tick(); update(settings.copy(dynamicColor = it)); onDynamicColorChange(it) },
                thumbContent = if (settings.dynamicColor) {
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
        }}
        Spacer(modifier = Modifier.height(12.dp))

        M3eEnter(2) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "棋盘样式", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        for ((id, label) in SettingsStore.BOARD_SKINS) {
            FilterChip(
                selected = settings.boardSkin == id,
                onClick = { Haptics.tick(); update(settings.copy(boardSkin = id)) },
                label = { Text(label) },
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (settings.boardSkin == id) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                } else {
                    null
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Live board preview with the selected skin.
        val demoGame = remember {
            com.tuxungo.android.go.GoGame(com.tuxungo.android.go.BoardSize(9, 9), 7.5).apply {
                loadPosition(
                    listOf(
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.BLACK, 2, 2),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.WHITE, 6, 6),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.BLACK, 6, 2),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.WHITE, 2, 6),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.BLACK, 3, 6)
                    ),
                    com.tuxungo.android.go.Stone.WHITE
                )
                play(4, 4)
            }
        }
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.width(240.dp)) {
                BoardView(
                    game = demoGame,
                    enabled = false,
                    skin = BoardSkin.fromId(settings.boardSkin),
                    showCoordinates = settings.showCoordinates
                ) { _, _ -> }
            }
        }
        
        }
        }}
        }

        if (page == "sound") {
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "音效", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "开启音效", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = settings.soundEnabled,
                onCheckedChange = { Haptics.tick(); update(settings.copy(soundEnabled = it)) },
                thumbContent = if (settings.soundEnabled) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "震动反馈", style = MaterialTheme.typography.bodyLarge)
                Text(text = "落子、提子、按钮、开关都有轻震", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.vibrationEnabled,
                onCheckedChange = { Haptics.tick(); update(settings.copy(vibrationEnabled = it)) },
                thumbContent = if (settings.vibrationEnabled) {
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
        Spacer(modifier = Modifier.height(12.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(1) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "落子音效（点选即试听）", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        for ((id, label) in SettingsStore.PLACE_SOUNDS) {
            FilterChip(
                selected = settings.placeSound == id,
                enabled = settings.soundEnabled,
                onClick = {
                    Haptics.tick()
                    update(settings.copy(placeSound = id))
                    previewPlace(id)
                },
                label = { Text(label) },
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (settings.placeSound == id) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                } else {
                    null
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(2) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "提子音效（点选即试听）", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        for ((id, label) in SettingsStore.CAPTURE_SOUNDS) {
            FilterChip(
                selected = settings.captureSound == id,
                enabled = settings.soundEnabled,
                onClick = {
                    Haptics.tick()
                    update(settings.copy(captureSound = id))
                    previewCapture(id)
                },
                label = { Text(label) },
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (settings.captureSound == id) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                } else {
                    null
                }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        }

        if (page == "judge") {
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "判断计算量", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "形势判断和终局数目算多深：越大越准，也越慢。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for ((v, label) in SettingsStore.JUDGE_VISITS) {
                FilterChip(
                    selected = settings.judgeVisits == v,
                    onClick = { Haptics.tick(); update(settings.copy(judgeVisits = v)) },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (settings.judgeVisits == v) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(1) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "领地着色", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "棋盘上的黑白小方块是引擎判断的领地：颜色越深，归属越确定。拖动下面两个滑杆，预览会实时变。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "蔓延程度", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "归属 ${(settings.territorySpread * 100).toInt()}% 以上才上色",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        var lastSpreadTick by remember { mutableFloatStateOf(-1f) }
        Slider(
            value = settings.territorySpread,
            onValueChange = {
                if (it != lastSpreadTick) {
                    lastSpreadTick = it
                    Haptics.tick()
                }
                update(settings.copy(territorySpread = it))
            },
            valueRange = 0.0f..0.85f,
            steps = 16
        )
        Text(
            text = "调高：只有定型的地方才上色，棋盘干净；调低：稍有倾向就上色，看得出势力的走向。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "颜色浓淡", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${(settings.territoryIntensity * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        var lastIntensityTick by remember { mutableFloatStateOf(-1f) }
        Slider(
            value = settings.territoryIntensity,
            onValueChange = {
                if (it != lastIntensityTick) {
                    lastIntensityTick = it
                    Haptics.tick()
                }
                update(settings.copy(territoryIntensity = it))
            },
            valueRange = 0.2f..1.6f,
            steps = 13
        )
        Spacer(modifier = Modifier.height(8.dp))
        val judgeDemo = remember {
            com.tuxungo.android.go.GoGame(com.tuxungo.android.go.BoardSize(9, 9), 7.5).apply {
                loadPosition(
                    listOf(
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.BLACK, 2, 2),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.WHITE, 6, 6),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.BLACK, 6, 2),
                        com.tuxungo.android.go.Move(com.tuxungo.android.go.Stone.WHITE, 2, 6)
                    ),
                    com.tuxungo.android.go.Stone.BLACK
                )
            }
        }
        val judgeOwnership = remember {
            DoubleArray(81) { i ->
                val x = i % 9
                val y = i / 9
                (((4 - x) + (4 - y)) / 8.0 * 1.7 - 0.85).coerceIn(-1.0, 1.0)
            }
        }
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.width(220.dp)) {
                BoardView(
                    game = judgeDemo,
                    enabled = false,
                    skin = BoardSkin.fromId(settings.boardSkin),
                    showCoordinates = false,
                    ownership = judgeOwnership,
                    territorySpread = settings.territorySpread,
                    territoryIntensity = settings.territoryIntensity
                ) { _, _ -> }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "死子判定严格度", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "判断时把一整块棋判死的门槛。保守更少误判，活棋不会被错杀；大胆判得更果断。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        for ((id, label) in SettingsStore.DEAD_STRICTNESS) {
            FilterChip(
                selected = settings.deadStrictness == id,
                onClick = { Haptics.tick(); update(settings.copy(deadStrictness = id)) },
                label = { Text(label) },
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (settings.deadStrictness == id) {
                    {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                } else {
                    null
                }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "判断面板显示", style = MaterialTheme.typography.titleMediumEmphasized)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "目数明细", style = MaterialTheme.typography.bodyLarge)
                Text(text = "黑白双方的活子、空、贴目逐项列出", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.judgeShowDetail,
                onCheckedChange = { Haptics.tick(); update(settings.copy(judgeShowDetail = it)) },
                thumbContent = if (settings.judgeShowDetail) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "得分比例条", style = MaterialTheme.typography.bodyLarge)
                Text(text = "黑白得分占比的横条", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.judgeShowBar,
                onCheckedChange = { Haptics.tick(); update(settings.copy(judgeShowBar = it)) },
                thumbContent = if (settings.judgeShowBar) {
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "可信度提示", style = MaterialTheme.typography.bodyLarge)
                Text(text = "局面还有多少没定型，一行话说明", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.judgeShowConfidence,
                onCheckedChange = { Haptics.tick(); update(settings.copy(judgeShowConfidence = it)) },
                thumbContent = if (settings.judgeShowConfidence) {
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
        }}
        }

        if (page == "data") {
        val libCount = remember {
            com.tuxungo.android.LibraryStore.listGames(context).size
        }
        val libBytes = remember {
            runCatching {
                java.io.File(context.filesDir, "library").walkTopDown()
                    .filter { it.isFile }.sumOf { it.length() }
            }.getOrDefault(0L)
        }
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "数据概览", style = MaterialTheme.typography.titleMediumEmphasized)
        Text(
            text = "棋谱库共 $libCount 局，占约 ${libBytes / 1024} KB" +
                "（不含模型文件，模型占用在模型库页看）。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        var showResetConfirm by remember { mutableStateOf(false) }
        androidx.compose.material3.OutlinedButton(
            onClick = { showResetConfirm = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("恢复默认设置") }
        if (showResetConfirm) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text("恢复默认设置？", style = MaterialTheme.typography.titleLargeEmphasized) },
                text = { Text("主题色、棋盘样式、音效、落子方式等会全部回到默认。棋谱库和模型库不受影响。") },
                confirmButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            Haptics.click()
                            showResetConfirm = false
                            update(com.tuxungo.android.AppSettings())
                            onAccentChange("sakura")
                            onThemeModeChange("system")
                            onDynamicColorChange(false)
                            onAmoledChange(false)
                        }
                    ) { Text("恢复默认") }
                },
                dismissButton = {
                    TextButton(onClick = { Haptics.click(); showResetConfirm = false }) { Text("取消") }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(1) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "版本更新", style = MaterialTheme.typography.titleMediumEmphasized)
        val currentVersion = remember {
            runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }.getOrNull() ?: ""
        }
        if (currentVersion.isNotEmpty()) {
            Text(
                text = "当前版本 $currentVersion",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "手动检查 GitHub 上有没有新版本；只有点这个按钮时才会联网一次。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        var checkingUpdate by remember { mutableStateOf(false) }
        var updateText by remember { mutableStateOf("") }
        val updateScope = rememberCoroutineScope()
        androidx.compose.material3.OutlinedButton(
            onClick = {
                if (checkingUpdate) return@OutlinedButton
                checkingUpdate = true
                updateText = "正在检查…"
                updateScope.launch {
                    val msg = withContext(Dispatchers.IO) { UpdateChecker.check(context) }
                    updateText = msg
                    checkingUpdate = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("检查更新") }
        if (updateText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = updateText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(2) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.padding(16.dp)) {
        Text(text = "数据备份", style = MaterialTheme.typography.titleMediumEmphasized)
        Text(
            text = "把棋谱库、训练进度和全部设置打包成一个文件；换手机或重装后，导入即可恢复。导入的模型文件不在备份内（太大），恢复后重新导入模型即可。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        var backupNote by remember { mutableStateOf("") }
        var pendingImportUri by remember {
            mutableStateOf<android.net.Uri?>(null)
        }
        var showImportConfirm by remember { mutableStateOf(false) }
        val backupScope = rememberCoroutineScope()
        val importLauncher =
            androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts
                    .OpenDocument()
            ) { uri ->
                if (uri != null) {
                    pendingImportUri = uri
                    showImportConfirm = true
                }
            }
        androidx.compose.material3.OutlinedButton(
            onClick = {
                backupScope.launch {
                    val file = withContext(Dispatchers.IO) {
                        com.tuxungo.android.BackupStore
                            .exportToFile(context)
                    }
                    val uri = androidx.core.content.FileProvider
                        .getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_SEND
                    ).apply {
                        type = "application/json"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        addFlags(
                            android.content.Intent
                                .FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    context.startActivity(
                        android.content.Intent.createChooser(
                            intent, "导出备份"
                        )
                    )
                    backupNote = "备份文件已生成，选一个地方保存好。"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("导出备份") }
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.material3.OutlinedButton(
            onClick = {
                importLauncher.launch(arrayOf("application/json", "*/*"))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("导入恢复") }
        if (backupNote.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = backupNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        if (showImportConfirm) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showImportConfirm = false },
                title = { Text("恢复备份？", style = MaterialTheme.typography.titleLargeEmphasized) },
                text = {
                    Text("恢复会覆盖当前的棋谱库、训练进度和设置。确定要恢复吗？")
                },
                confirmButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            Haptics.click()
                            showImportConfirm = false
                            val uri = pendingImportUri
                            if (uri != null) {
                                backupNote = "正在恢复…"
                                backupScope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val text = context.contentResolver
                                                .openInputStream(uri)
                                                ?.bufferedReader()
                                                ?.readText()
                                                ?: error("读不到这个文件")
                                            com.tuxungo.android.BackupStore
                                                .importJson(context, text)
                                        }
                                    }
                                    backupNote = result.fold(
                                        onSuccess = {
                                            "$it。请重启 App，让设置全部生效。"
                                        },
                                        onFailure = {
                                            "恢复失败：${it.message ?: "文件不对"}"
                                        }
                                    )
                                }
                            }
                        }
                    ) { Text("恢复") }
                },
                dismissButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = { Haptics.click(); showImportConfirm = false }
                    ) { Text("取消") }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        
        }
        }}
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(3) {
        CrashLogSection()
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "设置修改后，对正在进行的对局将在下一局生效。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "「真实录音」落子/提子音效来自开源围棋软件 Sabaki（MIT 授权），为真棋盘实录。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "引擎：KataGo 1.15.3（GTP / 分析协议）· 内置模型：kata1-b10c128（10 层）· 对局与分析完全离线；只有手动检查更新时才联网一次。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
        if (page == "about") {
        val versionName = remember {
            try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            } catch (_: Exception) {
                "?"
            } ?: "?"
        }
        var showLicense by remember { mutableStateOf(false) }
        var checkingUpdate by remember { mutableStateOf(false) }
        var updateText by remember { mutableStateOf("") }
        val updateScope = rememberCoroutineScope()
        fun openUrl(url: String) {
            context.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)
                )
            )
        }
        M3eEnter(0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_bitmap),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.medium)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "TuxunGo",
                        style = MaterialTheme.typography.titleLargeEmphasized
                    )
                    Text(
                        text = "版本 $versionName",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "免费开源的围棋 App",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
        Spacer(modifier = Modifier.height(16.dp))
        M3eEnter(1) {
        Text(
            text = "关于",
            style = MaterialTheme.typography.titleMediumEmphasized
        )
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                AboutRow(
                    icon = AppIconKind.CODE,
                    title = "查看原始碼",
                    desc = "在 GitHub 上看 TuxunGo 的源码",
                    onClick = {
                        Haptics.click()
                        openUrl("https://github.com/liyuzhou79-star/TuxunGo")
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = AppIconKind.GUIDE,
                    title = "開放原始碼許可",
                    desc = "GPLv3，自由软件",
                    onClick = { Haptics.click(); showLicense = true }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = AppIconKind.DOWNLOAD,
                    title = "取得更新",
                    desc = "手动检查有没有新版本",
                    onClick = {
                        Haptics.click()
                        if (!checkingUpdate) {
                            checkingUpdate = true
                            updateText = "正在检查…"
                            updateScope.launch {
                                val msg = withContext(Dispatchers.IO) { UpdateChecker.check(context) }
                                updateText = msg
                                checkingUpdate = false
                            }
                        }
                    }
                )
            }
        }
        if (updateText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = updateText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        }
        Spacer(modifier = Modifier.height(16.dp))
        M3eEnter(2) {
        Text(
            text = "偵錯",
            style = MaterialTheme.typography.titleMediumEmphasized
        )
        Spacer(modifier = Modifier.height(8.dp))
        CrashLogSection()
        }
        if (showLicense) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showLicense = false },
                title = { Text("開放原始碼許可", style = MaterialTheme.typography.titleLargeEmphasized) },
                text = {
                    Text(
                        text = "TuxunGo 是自由软件，你可以在 GNU 通用公共许可证第三版（GPLv3）的条款下重新发布或修改它。完整许可文本见仓库里的 LICENSE 文件，第三方素材的来源见 THIRD_PARTY_NOTICES.md。"
                    )
                },
                confirmButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            Haptics.click()
                            showLicense = false
                            openUrl("https://github.com/liyuzhou79-star/TuxunGo/blob/main/LICENSE")
                        }
                    ) { Text("在 GitHub 查看完整许可") }
                },
                dismissButton = {
                    TextButton(onClick = { Haptics.click(); showLicense = false }) { Text("关闭") }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
        }
    }
    }
}

/**
 * Crash-log section, shared by the data page and the About page: same
 * records, same detail dialog, same copy/clear — one implementation.
 */
@Composable
fun CrashLogSection() {
    val context = LocalContext.current
    Text(text = "崩溃记录", style = MaterialTheme.typography.bodyLarge)
    Text(
        text = "App 闪退后自动留一份记录，下次打开 App 时自动复制到剪贴板，方便定位问题。只存在本机，不上传。",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))
    var crashRecords by remember { mutableStateOf(CrashLog.list(context)) }
    var crashDetail by remember { mutableStateOf<CrashRecord?>(null) }
    var showClearCrashes by remember { mutableStateOf(false) }
    var crashCopiedNote by remember { mutableStateOf("") }
    if (crashRecords.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "暂无崩溃记录", style = MaterialTheme.typography.titleMediumEmphasized)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "挺好的，希望一直没有。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                crashRecords.forEachIndexed { index, record ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable {
                                Haptics.click()
                                crashDetail = record
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = record.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (index < crashRecords.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        androidx.compose.material3.OutlinedButton(
            onClick = {
                Haptics.click()
                showClearCrashes = true
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("清空记录") }
    }
    if (crashCopiedNote.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = crashCopiedNote, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
    val crashDetailValue = crashDetail
    if (crashDetailValue != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { crashDetail = null },
            title = { Text("崩溃记录", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(text = CrashLog.read(crashDetailValue), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        CrashLog.copyToClipboard(context, CrashLog.read(crashDetailValue))
                        crashCopiedNote = "已复制到剪贴板。"
                    }
                ) { Text("复制") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); crashDetail = null }) { Text("关闭") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
    if (showClearCrashes) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearCrashes = false },
            title = { Text("清空崩溃记录？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("全部崩溃记录都会删掉，以后闪退会重新记录。") },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        CrashLog.clear(context)
                        crashRecords = emptyList()
                        showClearCrashes = false
                    }
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); showClearCrashes = false }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

/** One row of the About page: icon + title + subtitle + chevron. */
@Composable
fun AboutRow(icon: AppIconKind, title: String, desc: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                kind = icon,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
