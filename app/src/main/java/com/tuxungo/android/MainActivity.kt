package com.tuxungo.android

import android.os.Build
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.tooling.preview.Preview
import com.tuxungo.android.go.Move
import com.tuxungo.android.go.Stone
import com.tuxungo.android.ui.CrashLog
import com.tuxungo.android.ui.EditScreen
import com.tuxungo.android.ui.GameConfig
import com.tuxungo.android.ui.GameScreen
import com.tuxungo.android.ui.Haptics
import com.tuxungo.android.ui.LibraryScreen
import com.tuxungo.android.ui.ModelsScreen
import com.tuxungo.android.ui.OnboardingScreen
import com.tuxungo.android.ui.PhysicalClockScreen
import com.tuxungo.android.ui.ReviewScreen
import com.tuxungo.android.ui.SettingsScreen
import com.tuxungo.android.ui.SetupScreen

/** Sakura-pink palette. */
private val SakuraColors = lightColorScheme(
    primary = Color(0xFFD64F7C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBDCE7),
    onPrimaryContainer = Color(0xFF5E1230),
    secondary = Color(0xFFB03A5F),
    onSecondary = Color.White,
    background = Color(0xFFFDF5F7),
    onBackground = Color(0xFF33222A),
    surface = Color(0xFFFFFDFE),
    onSurface = Color(0xFF33222A),
    surfaceContainerLow = Color(0xFFFFF8FA),
    surfaceContainer = Color(0xFFF9EFF2),
    surfaceContainerHigh = Color(0xFFF4E6EA),
    surfaceContainerHighest = Color(0xFFEEDDE2),
    surfaceVariant = Color(0xFFF7E3EA),
    onSurfaceVariant = Color(0xFF6E4A58),
    outline = Color(0xFFD9A7B8),
    error = Color(0xFFC62828),
    onError = Color.White
)

/** Matcha-green palette. */
private val MatchaColors = lightColorScheme(
    primary = Color(0xFF5B8C5A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBD8),
    onPrimaryContainer = Color(0xFF1E3A1E),
    secondary = Color(0xFF3E6B3E),
    onSecondary = Color.White,
    background = Color(0xFFF6F9F3),
    onBackground = Color(0xFF22301F),
    surface = Color(0xFFFEFFFE),
    onSurface = Color(0xFF22301F),
    surfaceContainerLow = Color(0xFFFAFDF7),
    surfaceContainer = Color(0xFFF0F5EA),
    surfaceContainerHigh = Color(0xFFE9F0E0),
    surfaceContainerHighest = Color(0xFFDFE9D5),
    surfaceVariant = Color(0xFFE3EDDC),
    onSurfaceVariant = Color(0xFF4A5E46),
    outline = Color(0xFFA7BFA0),
    error = Color(0xFFC62828),
    onError = Color.White
)

/** Indigo palette. */
private val IndigoColors = lightColorScheme(
    primary = Color(0xFF4A5DA9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE3F7),
    onPrimaryContainer = Color(0xFF1B2450),
    secondary = Color(0xFF35477F),
    onSecondary = Color.White,
    background = Color(0xFFF5F6FC),
    onBackground = Color(0xFF23273A),
    surface = Color(0xFFFEFEFF),
    onSurface = Color(0xFF23273A),
    surfaceContainerLow = Color(0xFFFAFBFE),
    surfaceContainer = Color(0xFFEFF1F8),
    surfaceContainerHigh = Color(0xFFE6EAF4),
    surfaceContainerHighest = Color(0xFFDDE2F0),
    surfaceVariant = Color(0xFFE1E6F5),
    onSurfaceVariant = Color(0xFF4A5170),
    outline = Color(0xFFA3AED6),
    error = Color(0xFFC62828),
    onError = Color.White
)

/** Sakura-pink palette, dark variant. */
private val SakuraDarkColors = darkColorScheme(
    primary = Color(0xFFF08FAD),
    onPrimary = Color(0xFF4A0E24),
    primaryContainer = Color(0xFF5E2A3C),
    onPrimaryContainer = Color(0xFFFBDCE7),
    secondary = Color(0xFFE5A3B8),
    onSecondary = Color(0xFF3A1424),
    background = Color(0xFF1C1417),
    onBackground = Color(0xFFF3E4E9),
    surface = Color(0xFF261B20),
    onSurface = Color(0xFFF3E4E9),
    surfaceContainerLow = Color(0xFF21161B),
    surfaceContainer = Color(0xFF2B2025),
    surfaceContainerHigh = Color(0xFF362A30),
    surfaceContainerHighest = Color(0xFF41353B),
    surfaceVariant = Color(0xFF3A2A31),
    onSurfaceVariant = Color(0xFFD8B7C2),
    outline = Color(0xFF8A6472),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

/** Matcha-green palette, dark variant. */
private val MatchaDarkColors = darkColorScheme(
    primary = Color(0xFF9CC493),
    onPrimary = Color(0xFF14300F),
    primaryContainer = Color(0xFF2E4A2A),
    onPrimaryContainer = Color(0xFFDCEBD8),
    secondary = Color(0xFFA9C79F),
    onSecondary = Color(0xFF1C2E18),
    background = Color(0xFF141A12),
    onBackground = Color(0xFFE2EDDC),
    surface = Color(0xFF1D251B),
    onSurface = Color(0xFFE2EDDC),
    surfaceContainerLow = Color(0xFF182015),
    surfaceContainer = Color(0xFF222A20),
    surfaceContainerHigh = Color(0xFF2D362B),
    surfaceContainerHighest = Color(0xFF384136),
    surfaceVariant = Color(0xFF2E3A2B),
    onSurfaceVariant = Color(0xFFB9CCB2),
    outline = Color(0xFF71856C),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

/** Indigo palette, dark variant. */
private val IndigoDarkColors = darkColorScheme(
    primary = Color(0xFFA9B8F0),
    onPrimary = Color(0xFF16224F),
    primaryContainer = Color(0xFF2E3D75),
    onPrimaryContainer = Color(0xFFDDE3F7),
    secondary = Color(0xFFB4C0EA),
    onSecondary = Color(0xFF1E2A52),
    background = Color(0xFF13141C),
    onBackground = Color(0xFFE1E4F2),
    surface = Color(0xFF1C1E29),
    onSurface = Color(0xFFE1E4F2),
    surfaceContainerLow = Color(0xFF171923),
    surfaceContainer = Color(0xFF21232E),
    surfaceContainerHigh = Color(0xFF2C2F3C),
    surfaceContainerHighest = Color(0xFF373A47),
    surfaceVariant = Color(0xFF2B2E3D),
    onSurfaceVariant = Color(0xFFB9BED6),
    outline = Color(0xFF6B7194),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 崩溃记录：最先装全局异常处理器，闪退先留一份堆栈再正常退出。
        CrashLog.install(this)
        if (CrashLog.copyLatestToClipboardIfNew(this)) {
            android.widget.Toast.makeText(
                this, "检测到上次闪退，已把崩溃记录复制到剪贴板", android.widget.Toast.LENGTH_LONG
            ).show()
        }
        // 震动唯一入口：初始化马达，按「震动反馈」总开关同步一次。
        Haptics.init(this)
        Haptics.enabled = SettingsStore.load(this).vibrationEnabled
        // Full-screen gesture navigation: draw edge to edge with
        // transparent system bars (icon brightness follows the
        // active light/dark appearance via a SideEffect in the
        // content), and pad the content by the safe-drawing
        // insets below so nothing hides under the status bar, the
        // gesture bar or a display cutout.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        // Idle pre-warm: a couple of seconds after launch, start
        // the analysis engine on a background thread so the first
        // in-game analysis / judgment feels instant. The game
        // screen adopts this engine instead of starting its own.
        Thread {
            try {
                Thread.sleep(2500)
                val appCtx = applicationContext
                val model = com.tuxungo.android.engine.ModelStore
                    .resolveActiveFile(appCtx)
                val eng = com.tuxungo.android.engine.AnalysisEngine.start(
                    nativeLibDir = applicationInfo.nativeLibraryDir,
                    workDir = com.tuxungo.android.engine.EngineAssets
                        .engineWorkDir(appCtx),
                    modelFile = model,
                    humanModelFile = com.tuxungo.android.engine.ModelStore
                        .humanModelFile(appCtx)
                )
                com.tuxungo.android.engine.AnalysisEngineHolder.offer(eng)
            } catch (_: Exception) {
                // Pre-warm is best-effort; the game screen starts
                // its own engine when this one is missing.
            }
        }.start()
        setContent {
            var accent by remember {
                mutableStateOf(SettingsStore.load(this@MainActivity).accent)
            }
            var themeMode by remember {
                mutableStateOf(SettingsStore.load(this@MainActivity).themeMode)
            }
            var dynamicColor by remember {
                mutableStateOf(SettingsStore.load(this@MainActivity).dynamicColor)
            }
            var amoled by remember {
                mutableStateOf(SettingsStore.load(this@MainActivity).amoled)
            }
            val dark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            // 3.1.19/3.2.0: dynamic color (system wallpaper) wins over the
            // three palettes when on and the OS supports it (Android 12+).
            val baseColors = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(this@MainActivity) else dynamicLightColorScheme(this@MainActivity)
            } else when (accent) {
                "matcha" -> if (dark) MatchaDarkColors else MatchaColors
                "indigo" -> if (dark) IndigoDarkColors else IndigoColors
                else -> if (dark) SakuraDarkColors else SakuraColors
            }
            // 3.2.0: AMOLED pure black — dark only; the board and
            // stones are untouched, text and accent colors stay, so
            // contrast is unchanged. Works on top of dynamic color too.
            val colors = if (dark && amoled) baseColors.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceDim = Color.Black,
                surfaceBright = Color(0xFF2A2A2A),
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF111111),
                surfaceContainerHigh = Color(0xFF1A1A1A),
                surfaceContainerHighest = Color(0xFF222222),
                surfaceVariant = Color(0xFF1A1A1A)
            ) else baseColors
            // System-bar icons follow the active appearance (the
            // bars themselves stay transparent).
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            // M3E（2.75.0）：整 App 的主题入口。配色沿用用户自选的三套
            // 强调色（樱粉／抹茶／靛蓝，浅＋深），形状、字阶与动效走
            // M3E 规范；棋盘、棋子、标记等游戏场景颜色不在这套里。
            MaterialExpressiveTheme(
                colorScheme = colors,
                motionScheme = MotionScheme.expressive(),
                shapes = com.tuxungo.android.ui.AppShapes,
                typography = com.tuxungo.android.ui.ExpressiveTypography
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // The Surface stays full-bleed so the theme
                    // background flows behind the transparent system
                    // bars; only the content is inset to the safe area.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        TuxunGoApp(
                            onAccentChange = { accent = it },
                            onThemeModeChange = { themeMode = it },
                            onDynamicColorChange = { dynamicColor = it },
                            onAmoledChange = { amoled = it },
                            shortcut = intent?.getStringExtra("shortcut")
                        )
                    }
                }
            }
        }
    }
}

private enum class Screen { SETUP, MODELS, SETTINGS, EDIT, GAME, LIBRARY, REVIEW, GUESS, TSUMEGO, STATS, PHYSICAL_CLOCK, TRAINING, TOOLS }

@Composable
fun TuxunGoApp(
    onAccentChange: (String) -> Unit = {},
    onThemeModeChange: (String) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onAmoledChange: (Boolean) -> Unit = {},
    shortcut: String? = null
) {
    val context = LocalContext.current
    // Version guide: shown the first time the app opens after an
    // install or an update, re-openable from the home footer.
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
                .versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    val metaPrefs = remember {
        context.getSharedPreferences("app_meta", android.content.Context.MODE_PRIVATE)
    }
    val seenVersion = remember { metaPrefs.getString("seen_version", "") ?: "" }
    var showGuide by remember { mutableStateOf(seenVersion.isEmpty()) }
    val guideIsUpdate = seenVersion.isNotEmpty()
    // Restore an unfinished game after backgrounding / process death.
    val restored = remember {
        GameStore.load(context)?.takeIf { !it.finished }
    }
    var screen by remember {
        mutableStateOf(
            when {
                shortcut == "guess" -> Screen.GUESS
                shortcut == "tsumego" -> Screen.TSUMEGO
                restored != null -> Screen.GAME
                shortcut == "quick" -> Screen.GAME
                else -> Screen.SETUP
            }
        )
    }
    var config by remember {
        mutableStateOf(
            restored?.config
                ?: if (shortcut == "quick") {
                    GameConfig(
                        mode = com.tuxungo.android.ui.GameMode.PVE,
                        width = 19, height = 19, aiVisits = 200
                    )
                } else {
                    null
                }
        )
    }
    var restoreMoves by remember { mutableStateOf<List<Move>>(restored?.moves ?: emptyList()) }
    var restoreStats by remember {
        mutableStateOf(restored?.turnStats ?: emptyMap())
    }
    var restoreClock by remember {
        mutableStateOf(restored?.clock)
    }
    var restoreTimeoutBy by remember {
        mutableStateOf(restored?.timeoutBy)
    }
    var restoreResignedBy by remember { mutableStateOf<Stone?>(null) }
    var restoreScoringDead by remember { mutableStateOf<Set<Int>?>(null) }
    var restoreFinished by remember { mutableStateOf(false) }
    var restartNonce by remember { mutableIntStateOf(0) }
    var editSize by remember { mutableStateOf(19 to 19) }
    var editInitialStones by remember { mutableStateOf<List<Move>>(emptyList()) }
    var editInitialStartPlayer by remember { mutableStateOf(Stone.BLACK) }
    var reviewGame by remember { mutableStateOf<LibraryGame?>(null) }
    var reviewInitialPly by remember { mutableStateOf<Int?>(null) }
    var screenBeforeReview by remember { mutableStateOf(Screen.SETUP) }
    var tsumegoInitial by remember {
        mutableIntStateOf(
            if (shortcut == "tsumego") {
                // Same daily pick as the home card: rotate through
                // the unsolved problems by day of year.
                val prefs = context.getSharedPreferences(
                    "tsumego_prefs", android.content.Context.MODE_PRIVATE
                )
                val solved = prefs.getString("solved", "")
                    ?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet()
                    ?: emptySet()
                val unsolved = com.tuxungo.android.ui.TSUMEGO_PROBLEMS.indices
                    .filter { it !in solved }
                if (unsolved.isEmpty()) {
                    0
                } else {
                    unsolved[
                        java.util.Calendar.getInstance()
                            .get(java.util.Calendar.DAY_OF_YEAR) % unsolved.size
                    ]
                }
            } else {
                0
            }
        )
    }
    // 3.1.1: predictive back — the page follows the finger while the
    // edge swipe is in flight (scale 1.0 -> 0.94, alpha 1.0 -> 0.7,
    // 24dp towards the swipe edge). Releasing past halfway commits
    // the same parent mapping as 3.0.18; releasing early springs back.
    // On commit the progress resets to zero at once so the
    // AnimatedContent fade+slide takes over cleanly instead of the
    // incoming page inheriting the scale. On systems without
    // predictive back this degrades to a plain back callback.
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backDirection by remember { mutableIntStateOf(1) }
    PredictiveBackHandler(
        enabled = screen != Screen.SETUP &&
            screen != Screen.GAME &&
            screen != Screen.REVIEW
    ) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
                backDirection =
                    if (event.swipeEdge == BackEventCompat.EDGE_LEFT) 1 else -1
            }
            backProgress = 0f
            screen = when (screen) {
                Screen.MODELS, Screen.LIBRARY, Screen.STATS,
                Screen.PHYSICAL_CLOCK -> Screen.TOOLS
                Screen.GUESS, Screen.TSUMEGO -> Screen.TRAINING
                else -> Screen.SETUP
            }
        } catch (e: CancellationException) {
            backProgress = 0f
        }
    }
    Box(
        modifier = Modifier.fillMaxSize()
            .graphicsLayer {
                val p = backProgress
                scaleX = 1f - 0.06f * p
                scaleY = 1f - 0.06f * p
                alpha = 1f - 0.3f * p
                translationX = backDirection * 24.dp.toPx() * p
            }
    ) {
    androidx.compose.animation.AnimatedContent(
        targetState = screen,
        transitionSpec = {
            // Entering or leaving a game fades only: the sideways
            // slide made starting a game feel like the board was
            // being pushed in from the side, which read as "off".
            // Secondary pages keep the gentle slide.
            if (targetState == Screen.GAME || initialState == Screen.GAME) {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(260)
                ) togetherWith androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(200)
                )
            } else {
                // M3E（2.75.0）：次级页面进场是淡入＋带 expressive
                // 弹簧的轻滑（微微回弹，不拖沓）；退场保持干脆的
                // tween，不拖尾。进出对局只淡入的规矩不变。
                // 3.0.3：回首页是「后退」，滑动方向反过来——首页从
                // 左边滑入，旧页向右边滑出；去二级页才是新页从右
                // 边滑入（官方 shared-axis 的方向规矩）。
                val back = targetState == Screen.SETUP
                (androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(220)
                ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                    )
                ) { if (back) -it / 8 else it / 8 }) togetherWith
                    (androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(180)
                    ) + androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(180)
                    ) { if (back) it / 8 else -it / 8 })
            }
        },
        label = "screen"
    ) { targetScreen ->
    when (targetScreen) {
        Screen.SETUP -> SetupScreen(
            onStart = {
                config = it
                restoreMoves = emptyList()
                restoreStats = emptyMap()
                restoreClock = null
                restoreTimeoutBy = null
                restoreResignedBy = null
                restoreScoringDead = null
                restoreFinished = false
                screen = Screen.GAME
            },
            onOpenTraining = { screen = Screen.TRAINING },
            onOpenTools = { screen = Screen.TOOLS },
            onOpenGame = {
                reviewGame = it
                reviewInitialPly = null
                screenBeforeReview = Screen.SETUP
                screen = Screen.REVIEW
            },
            onOpenSettings = { screen = Screen.SETTINGS },
            onOpenGuide = { showGuide = true },
            onOpenEditor = { w, h ->
                editSize = w to h
                editInitialStones = emptyList()
                editInitialStartPlayer = Stone.BLACK
                screen = Screen.EDIT
            }
        )
        Screen.MODELS -> ModelsScreen(onBack = { screen = Screen.TOOLS })
        Screen.PHYSICAL_CLOCK -> PhysicalClockScreen(onBack = { screen = Screen.TOOLS })
        Screen.TRAINING -> com.tuxungo.android.ui.TrainingScreen(
            onBack = { screen = Screen.SETUP },
            onOpenGuess = { screen = Screen.GUESS },
            onOpenTsumego = { idx ->
                tsumegoInitial = idx
                screen = Screen.TSUMEGO
            }
        )
        Screen.TOOLS -> com.tuxungo.android.ui.ToolsScreen(
            onBack = { screen = Screen.SETUP },
            onOpenLibrary = { screen = Screen.LIBRARY },
            onOpenStats = { screen = Screen.STATS },
            onOpenModels = { screen = Screen.MODELS },
            onOpenPhysicalClock = { screen = Screen.PHYSICAL_CLOCK }
        )
        Screen.LIBRARY -> LibraryScreen(
            onBack = { screen = Screen.TOOLS },
            onOpenGame = {
                reviewGame = it
                reviewInitialPly = null
                screenBeforeReview = Screen.LIBRARY
                screen = Screen.REVIEW
            }
        )
        Screen.REVIEW -> {
            val g = reviewGame
            if (g == null) {
                screen = Screen.SETUP
            } else {
                ReviewScreen(
                    game = g,
                    initialPly = reviewInitialPly ?: -1,
                    onBack = {
                        if (screenBeforeReview == Screen.GAME) {
                            // Rebuild the finished board from its moves.
                            restoreMoves = g.moves
                            restoreStats = com.tuxungo.android.engine.ReviewMath.decodeSparse(g.statsCache)
                            // 只还棋谱不还终局状态，棋局会被当成进行中的
                            // 棋：终局数目还能再点、AI 还会再走（3.0.9）。
                            // 从局内进复盘的只可能是终局棋局。
                            restoreTimeoutBy = g.timeoutBy
                            restoreResignedBy = g.resignedBy
                            restoreScoringDead = g.scoringDead
                            restoreFinished = true
                            screen = Screen.GAME
                        } else {
                            screen = screenBeforeReview
                        }
                    },
                    onContinue = {
                        config = it
                        restoreMoves = emptyList()
                restoreStats = emptyMap()
                restoreClock = null
                        restoreTimeoutBy = null
                        restoreResignedBy = null
                        restoreScoringDead = null
                        restoreFinished = false
                        screen = Screen.GAME
                    }
                )
            }
        }
        Screen.SETTINGS -> SettingsScreen(
            onBack = { screen = Screen.SETUP },
            onAccentChange = onAccentChange,
            onThemeModeChange = onThemeModeChange,
            onDynamicColorChange = onDynamicColorChange,
            onAmoledChange = onAmoledChange
        )
        Screen.GUESS -> com.tuxungo.android.ui.GuessScreen(
            onBack = { screen = Screen.TRAINING }
        )
        Screen.TSUMEGO -> com.tuxungo.android.ui.TsumegoScreen(
            onBack = { screen = Screen.TRAINING },
            initialIndex = tsumegoInitial
        )
        Screen.STATS -> com.tuxungo.android.ui.StatsScreen(
            onBack = { screen = Screen.TOOLS },
            onStartGame = { screen = Screen.SETUP }
        )
        Screen.EDIT -> EditScreen(
            width = editSize.first,
            height = editSize.second,
            initialStones = editInitialStones,
            initialStartPlayer = editInitialStartPlayer,
            onStart = {
                config = it
                restoreMoves = emptyList()
                restoreStats = emptyMap()
                restoreClock = null
                restoreTimeoutBy = null
                restoreResignedBy = null
                restoreScoringDead = null
                restoreFinished = false
                screen = Screen.GAME
            },
            onBack = { screen = Screen.SETUP }
        )
        Screen.GAME -> {
            val current = config
            if (current == null) {
                screen = Screen.SETUP
            } else {
                key(current, restoreMoves, restartNonce) {
                    GameScreen(
                        config = current,
                        initialMoves = restoreMoves,
                        onExit = { screen = Screen.SETUP },
                        onRestart = {
                            restoreMoves = emptyList()
                            restoreStats = emptyMap()
                            restoreClock = null
                            restoreTimeoutBy = null
                            restoreResignedBy = null
                            restoreScoringDead = null
                            restoreFinished = false
                            restartNonce++
                        },
                        onBackToEditor = {
                            editSize = current.width to current.height
                            editInitialStones = current.customStones
                            editInitialStartPlayer = current.startPlayer
                            screen = Screen.EDIT
                        },
                        onReview = {
                            reviewGame = it
                            reviewInitialPly = null
                            screenBeforeReview = Screen.GAME
                            screen = Screen.REVIEW
                        },
                        onReviewAtPly = { g, ply ->
                            reviewGame = g
                            reviewInitialPly = ply
                            screenBeforeReview = Screen.GAME
                            screen = Screen.REVIEW
                        },
                        initialStats = restoreStats,
                        initialClock = restoreClock,
                        initialTimeoutByOrdinal = restoreTimeoutBy?.ordinal ?: -1,
                        initialResignedByOrdinal = restoreResignedBy?.ordinal ?: -1,
                        initialScoringDead = restoreScoringDead,
                        initialFinished = restoreFinished
                    )
                }
            }
        }
    }
    }
    if (showGuide) {
        OnboardingScreen(
            versionName = versionName,
            isUpdate = guideIsUpdate,
            whatsNew = "· 各页进场动效都补齐了：主页、对局、摆棋、棋钟、猜一选、死活题、复盘，进页面时从上往下依次淡入上浮",
            onFinish = {
                metaPrefs.edit().putString("seen_version", versionName).apply()
                showGuide = false
            }
        )
    }
    }
}

@Preview(showBackground = true)
@Composable
fun AppPreview() {
    MaterialExpressiveTheme(
        colorScheme = SakuraColors,
        motionScheme = MotionScheme.expressive(),
        shapes = com.tuxungo.android.ui.AppShapes,
        typography = com.tuxungo.android.ui.ExpressiveTypography
    ) {
        TuxunGoApp()
    }
}
