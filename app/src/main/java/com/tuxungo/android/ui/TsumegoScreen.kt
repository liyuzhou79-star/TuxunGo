package com.tuxungo.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuxungo.android.SettingsStore
import com.tuxungo.android.go.BoardSize
import com.tuxungo.android.go.GoGame
import com.tuxungo.android.go.Move
import com.tuxungo.android.go.Stone
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * One step of a tsumego solution: the set of acceptable moves
 * for the player, and the scripted reply the app plays back
 * (null when the problem ends with the player's move).
 */
data class TsumegoStep(
    val accept: Set<Pair<Int, Int>>,
    val reply: Pair<Int, Int>?
)

/**
 * A built-in tsumego problem. Every problem in this list was
 * verified move by move with a brute-force rules solver: the
 * accepted first move(s) force the capture, and the tempting
 * wrong moves provably fail.
 */
data class TsumegoProblem(
    val title: String,
    val goal: String,
    val width: Int,
    val height: Int,
    val black: List<Pair<Int, Int>>,
    val white: List<Pair<Int, Int>>,
    val steps: List<TsumegoStep>,
    val hint: String,
    val doneText: String,
    /** True when the user plays White (a life-making / defense problem). */
    val userWhite: Boolean = false,
    /** Difficulty label: 入门 / 初级 / 中级. */
    val level: String = ""
)

val TSUMEGO_PROBLEMS: List<TsumegoProblem> = listOf(
    TsumegoProblem(
        title = "第一题 · 紧气",
        goal = "黑先，提掉角上的白棋",
        level = "入门",
        width = 5, height = 5,
        black = listOf(2 to 0, 0 to 2),
        white = listOf(0 to 0, 1 to 0, 0 to 1),
        steps = listOf(TsumegoStep(setOf(1 to 1), null)),
        hint = "先数一数：白棋还剩几口气？",
        doneText = "白棋只剩一口气，填上最后一气，三子全提。"
    ),
    TsumegoProblem(
        title = "第二题 · 双吃",
        goal = "黑先，一手同时叫吃两个白子",
        level = "入门",
        width = 5, height = 5,
        black = listOf(0 to 1, 1 to 0, 3 to 2, 2 to 3, 0 to 2, 1 to 3),
        white = listOf(1 to 1, 2 to 2),
        steps = listOf(TsumegoStep(setOf(2 to 1), null)),
        hint = "找一个同时挨着两个白子的点。注意：另一侧的连接点已被黑棋封住，白棋连不上。",
        doneText = "一手双叫吃：两个白子同时只剩一口气，而白棋的连接点是禁着点，救哪个都来不及。"
    ),
    TsumegoProblem(
        title = "第三题 · 共气对杀",
        goal = "黑先，对杀取胜（填错一口气，死的是自己）",
        level = "初级",
        width = 6, height = 4,
        black = listOf(
            0 to 0, 1 to 0, 0 to 1, 0 to 2, 1 to 2,
            3 to 0, 3 to 1, 3 to 2, 3 to 3
        ),
        white = listOf(2 to 0, 1 to 1, 2 to 1, 2 to 2, 2 to 3),
        steps = listOf(TsumegoStep(setOf(1 to 3), null)),
        hint = "黑白两块棋共用同一口气。先数清楚：哪口气是共用的，哪口气只是自己的？",
        doneText = "两块棋共用最后一口气，谁先填上谁赢。填共用气，白棋五子全提；要是先填自己那边的气，白棋反手就把黑棋提掉。"
    ),
    TsumegoProblem(
        title = "第四题 · 大龙紧气",
        goal = "黑先，提掉这条白棋大龙",
        level = "初级",
        width = 5, height = 5,
        black = listOf(3 to 0, 3 to 1, 3 to 2, 0 to 1, 0 to 2, 1 to 3, 2 to 3),
        white = listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 2 to 2, 1 to 2),
        steps = listOf(TsumegoStep(setOf(1 to 1), null)),
        hint = "大龙看着气很多，其实只剩一口气——它藏在棋形的正中间，不在边上。",
        doneText = "大龙的最后一口气藏在中间的眼位上：那不是一只眼，而是全龙最后一口气，填上之后六子全提。"
    ),
    TsumegoProblem(
        title = "第五题 · 征子",
        goal = "黑先，用征子吃掉白子",
        level = "中级",
        width = 7, height = 7,
        black = listOf(2 to 1, 1 to 2, 3 to 3),
        white = listOf(2 to 2),
        steps = listOf(
            TsumegoStep(setOf(3 to 2), 2 to 3),
            TsumegoStep(setOf(2 to 4), 1 to 3),
            TsumegoStep(setOf(1 to 4), 0 to 3),
            TsumegoStep(setOf(0 to 4), 0 to 2),
            TsumegoStep(setOf(0 to 1), null)
        ),
        hint = "轮流从两侧叫吃，把白棋一步步赶向棋盘边缘，它的气永远只剩一口。",
        doneText = "征子一路赶到棋盘边上，白子无处可逃，整串被提。"
    ),
    TsumegoProblem(
        title = "第六题 · 做活",
        goal = "白先，把这块白棋做活（这次你执白）",
        level = "初级",
        width = 5, height = 5,
        black = listOf(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3),
        white = listOf(
            0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0,
            0 to 1, 4 to 1,
            0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2
        ),
        steps = listOf(TsumegoStep(setOf(2 to 1), null)),
        hint = "直三的眼位，关键在正中间：占住中间一点，就把一个大眼分成两个小眼。下在边上，黑棋扑进来提掉扑入子再回提，整块就没了。",
        doneText = "中间一点把直三眼位分成两个真眼，黑棋哪个眼都进不去，这块白棋活了。",
        userWhite = true
    ),
    TsumegoProblem(
        title = "第七题 · 倒脱靴",
        goal = "黑先，提掉这块白棋",
        level = "中级",
        width = 5, height = 5,
        black = listOf(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3),
        white = listOf(
            0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0,
            0 to 1, 4 to 1,
            0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2,
            1 to 1
        ),
        steps = listOf(
            TsumegoStep(setOf(2 to 1), 3 to 1),
            TsumegoStep(setOf(2 to 1), null)
        ),
        hint = "先扑一子进眼位：白棋提掉这颗扑入子之后，它留下的空点就是整块白棋的最后一口气。",
        doneText = "扑入、被提、再回到同一点回提——倒脱靴。白棋提掉一子，反而把自己最后一口气让了出来，十三子全提。"
    ),
    TsumegoProblem(
        title = "第八题 · 点眼杀",
        goal = "黑先，杀掉这块白棋",
        level = "初级",
        width = 5, height = 5,
        black = listOf(0 to 3, 1 to 3, 2 to 3, 3 to 3, 4 to 3),
        white = listOf(
            0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0,
            0 to 1, 4 to 1,
            0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2
        ),
        steps = listOf(
            TsumegoStep(setOf(2 to 1), 1 to 1),
            TsumegoStep(setOf(3 to 1), null)
        ),
        hint = "白棋的眼位是一条直三，点在正中心：白补一头，黑就从另一头下手。",
        doneText = "点中直三的中心，白棋的眼位就成了假眼：补哪一头，黑都能从另一头把整块白棋提掉。这叫点眼杀。"
    )
)

/**
 * Count-up on entry: 0 → [target] over 600ms. Same as StatsScreen's
 * helper (animateFloatAsState starts at the target on first
 * composition, so Animatable it is). When a problem is solved the
 * target moves and the number rolls from the old value to the new one.
 */
@Composable
private fun rememberCountUp(target: Int): Int {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.toFloat(), tween(600))
    }
    return anim.value.roundToInt()
}

@Composable
fun TsumegoScreen(onBack: () -> Unit, initialIndex: Int = 0) {
    val context = LocalContext.current
    val settings = remember { SettingsStore.load(context) }
    val prefs = remember {
        context.getSharedPreferences("tsumego_prefs", android.content.Context.MODE_PRIVATE)
    }
    var solvedSet by remember {
        mutableStateOf(
            (prefs.getString("solved", "") ?: "")
                .split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { it.toIntOrNull() }
                .toSet()
        )
    }
    var index by remember {
        mutableIntStateOf(initialIndex.coerceIn(0, TSUMEGO_PROBLEMS.size - 1))
    }
    var unsolvedOnly by remember { mutableStateOf(false) }
    var mistakesOnly by remember { mutableStateOf(false) }
    val problem = TSUMEGO_PROBLEMS[index]

    var game by remember { mutableStateOf(buildProblemGame(problem)) }
    var version by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(0) }
    var mistakes by remember { mutableIntStateOf(0) }
    val shakeX = remember { androidx.compose.animation.core.Animatable(0f) }
    val shakeScope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var hintPoint by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var replyPending by remember { mutableStateOf(false) }
    var demoMode by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var statusText by remember {
        mutableStateOf("轮到黑棋下：点棋盘选点，再点一次确认。")
    }
    var startedAt by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var solveInfo by remember { mutableStateOf("") }
    var missTotal by remember {
        mutableIntStateOf(prefs.getInt("miss_0", 0))
    }
    // Timed challenge: all problems in random order, 90 seconds
    // each; the run's score is how many get solved in time.
    var challengeMode by remember { mutableStateOf(false) }
    var challengeQueue by remember { mutableStateOf<List<Int>>(emptyList()) }
    var challengePos by remember { mutableIntStateOf(0) }
    var challengeSolved by remember { mutableIntStateOf(0) }
    var challengeLeft by remember { mutableIntStateOf(90) }
    var challengeOver by remember { mutableStateOf(false) }
    var challengeBest by remember {
        mutableIntStateOf(prefs.getInt("challengeBest", 0))
    }

    fun reset(idx: Int) {
        index = idx
        val p = TSUMEGO_PROBLEMS[idx]
        game = buildProblemGame(p)
        version++
        step = 0
        mistakes = 0
        pending = null
        hintPoint = null
        replyPending = false
        demoMode = false
        solved = false
        startedAt = System.currentTimeMillis()
        solveInfo = ""
        missTotal = prefs.getInt("miss_$idx", 0)
        statusText = if (p.userWhite) {
            "轮到白棋下：点棋盘选点，再点一次确认。"
        } else {
            "轮到黑棋下：点棋盘选点，再点一次确认。"
        }
    }

    fun challengeNext() {
        val nextPos = challengePos + 1
        challengePos = nextPos
        if (nextPos >= challengeQueue.size) {
            challengeOver = true
            if (challengeSolved > challengeBest) {
                challengeBest = challengeSolved
                prefs.edit().putInt("challengeBest", challengeSolved).apply()
            }
        } else {
            challengeLeft = 90
            reset(challengeQueue[nextPos])
        }
    }

    fun startChallenge() {
        challengeQueue = TSUMEGO_PROBLEMS.indices.shuffled()
        challengePos = 0
        challengeSolved = 0
        challengeOver = false
        challengeMode = true
        challengeLeft = 90
        reset(challengeQueue[0])
        statusText = "挑战开始！90 秒内解出这题，解不出会自动跳下一题。"
    }

    // The app answers with the scripted reply after a correct move.
    LaunchedEffect(replyPending) {
        if (!replyPending) return@LaunchedEffect
        delay(550)
        val reply = problem.steps[step].reply
        if (reply != null) {
            game.play(reply.first, reply.second)
            version++
        }
        step++
        replyPending = false
        statusText = "对方应了一手，继续：找下一步的关键点。"
    }

    // Solution demo: replay the scripted line move by move. The
    // problem is NOT marked solved — watching is not solving.
    LaunchedEffect(demoMode) {
        if (!demoMode) return@LaunchedEffect
        statusText = "正解演示中，看仔细了…"
        delay(700)
        for (s in problem.steps) {
            val pt = s.accept.first()
            game.play(pt.first, pt.second)
            version++
            delay(800)
            if (s.reply != null) {
                game.play(s.reply.first, s.reply.second)
                version++
                delay(800)
            }
        }
        // Demo over: hand the board back on a FRESH problem
        // (2.70.0). demoMode used to stay on after the demo, which
        // left the board locked behind a button swap the user
        // could easily miss — it read as "the board is dead".
        game = buildProblemGame(problem)
        version++
        step = 0
        pending = null
        hintPoint = null
        demoMode = false
        statusText = "这就是正解。已经帮你重开一局，亲手走一遍，记得更牢。"
    }

    // Challenge countdown: one second at a time; running out
    // skips to the next problem in the queue.
    LaunchedEffect(challengeMode, challengeOver, index, solved) {
        if (!challengeMode || challengeOver || solved) {
            return@LaunchedEffect
        }
        while (challengeLeft > 0) {
            delay(1000)
            challengeLeft--
        }
        if (!solved && !challengeOver) {
            statusText = "时间到，这题先跳过——挑战继续。"
            delay(900)
            // The user may have solved it during the pause; the
            // auto-advance effect owns that path.
            if (!solved && !challengeOver) challengeNext()
        }
    }

    // Challenge auto-advance shortly after a solve.
    LaunchedEffect(solved, challengeMode, challengeOver) {
        if (challengeMode && solved && !challengeOver) {
            delay(1400)
            challengeNext()
        }
    }

    @Suppress("UNUSED_EXPRESSION")
    version

    // 3.0.24: Beta 样子——Scaffold＋TopAppBar（返回箭头回训练页），
    // 内容左右 16dp、上下 12／32dp。
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text("死活题训练", style = MaterialTheme.typography.titleLargeEmphasized)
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
        val solvedCountUp = rememberCountUp(solvedSet.size)
        M3eEnter(0) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = "已解 $solvedCountUp / ${TSUMEGO_PROBLEMS.size} 题",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click(); 
                    val unsolved = TSUMEGO_PROBLEMS.indices.filter { it !in solvedSet }
                    val pool = unsolved.ifEmpty { TSUMEGO_PROBLEMS.indices.toList() }
                    val pick = pool.random()
                    if (pick != index) reset(pick) else reset(index)
                },
                enabled = !challengeMode
            ) { Text("随机一题") }
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click();  showPicker = true },
                enabled = !challengeMode
            ) { Text("选题") }
        }
        }
        if (challengeMode) {
            // 3.1.13: bar drains smoothly (1s linear per tick); only
            // the seconds digit rolls — the rest of the sentence stays
            // still (AnimatedContent, Guess score-line spec).
            val challengeBarFraction by androidx.compose.animation.core.animateFloatAsState(
                targetValue = challengeLeft / 90f,
                animationSpec = androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.LinearEasing),
                label = "challengeBar"
            )
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = if (challengeOver) {
                            "挑战结束：${challengeQueue.size} 题解出 $challengeSolved 题 · 最佳 $challengeBest 题"
                        } else {
                            "限时挑战 · 第 ${challengePos + 1}/${challengeQueue.size} 题 · 已解 $challengeSolved · 剩"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!challengeOver) {
                        androidx.compose.animation.AnimatedContent(
                            targetState = challengeLeft,
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(
                                    animationSpec = androidx.compose.animation.core.tween(180)
                                ) + androidx.compose.animation.slideInVertically(
                                    animationSpec = androidx.compose.animation.core.tween(180)
                                ) { it / 3 } togetherWith
                                    androidx.compose.animation.fadeOut(
                                        animationSpec = androidx.compose.animation.core.tween(120)
                                    ) + androidx.compose.animation.slideOutVertically(
                                        animationSpec = androidx.compose.animation.core.tween(120)
                                    ) { -it / 3 }
                            },
                            label = "challengeSeconds"
                        ) { seconds ->
                            Text(
                                text = "$seconds 秒",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click(); 
                        if (challengeOver) {
                            startChallenge()
                        } else {
                            challengeMode = false
                            challengeOver = false
                        }
                    }
                ) { Text(if (challengeOver) "再来一轮" else "退出挑战") }
            }
            if (!challengeOver) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(challengeBarFraction)
                            .height(6.dp)
                            .background(
                                if (challengeLeft <= 15) {
                                    Color(0xFFB03A2E)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        } else {
            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = "限时挑战：全部题目随机顺序，每题 90 秒" +
                        if (challengeBest > 0) " · 最佳 $challengeBest 题" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {Haptics.click();  startChallenge() }) {
                    Text("开始挑战")
                }
            }
        }
        if (solvedSet.size == TSUMEGO_PROBLEMS.size) {
            Text(
                text = "全部 ${TSUMEGO_PROBLEMS.size} 道题都解开了，厉害！新题会陆续加入。",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF2E7D32),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        M3eEnter(1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = unsolvedOnly,
                onClick = {Haptics.tick();  unsolvedOnly = !unsolvedOnly },
                label = { Text("只看未解") }
            )
            FilterChip(
                selected = mistakesOnly,
                onClick = {Haptics.tick();  mistakesOnly = !mistakesOnly },
                label = { Text("只看错题") }
            )
            val missCounts = remember(index, solvedSet) {
                TSUMEGO_PROBLEMS.indices.map { prefs.getInt("miss_$it", 0) }
            }
            TSUMEGO_PROBLEMS.forEachIndexed { i, _ ->
                if (unsolvedOnly && i in solvedSet && i != index) {
                    return@forEachIndexed
                }
                if (mistakesOnly && i != index &&
                    !(missCounts[i] > 0 && i !in solvedSet)
                ) {
                    return@forEachIndexed
                }
                FilterChip(
                    selected = index == i,
                    onClick = {Haptics.tick();  if (index != i && !challengeMode) reset(i) },
                    label = { Text("第 ${i + 1} 题" + if (i in solvedSet) " ✓" else "") }
                )
            }
        }
        }
        M3eEnter(2) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click();  reset(index - 1) },
                enabled = index > 0 && !challengeMode
            ) { Text("‹ 上一题") }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click();  reset(index + 1) },
                enabled = index < TSUMEGO_PROBLEMS.size - 1 && !challengeMode
            ) { Text("下一题 ›") }
        }
        }
        Text(
            text = "${problem.title}：${problem.goal}",
            style = MaterialTheme.typography.titleMediumEmphasized
        )
        if (problem.level.isNotEmpty()) {
            Text(
                text = "难度 · ${problem.level}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        androidx.compose.animation.AnimatedContent(
            targetState = statusText,
            transitionSpec = {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(180)
                ) + androidx.compose.animation.slideInVertically(
                    animationSpec = androidx.compose.animation.core.tween(180)
                ) { it / 3 } togetherWith
                    androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(120)
                    ) + androidx.compose.animation.slideOutVertically(
                        animationSpec = androidx.compose.animation.core.tween(120)
                    ) { -it / 3 }
            },
            label = "status"
        ) { status ->
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = if (solved) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
            )
        }
        if (solveInfo.isNotEmpty()) {
            Text(text = solveInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!solved && missTotal > 0) {
            Text(
                text = "这道题累计错过 $missTotal 次",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        M3eEnter(3) {
        Box(
            modifier = Modifier.offset {
                androidx.compose.ui.unit.IntOffset(shakeX.value.toInt(), 0)
            }
        ) {
        BoardFrame(framed = !settings.boardFill) {
        BoardView(
            game = game,
            enabled = !solved && !replyPending && !demoMode,
            skin = BoardSkin.fromId(settings.boardSkin),
            showCoordinates = settings.showCoordinates,
            showMagnifier = settings.magnifier,
            edgeToEdge = settings.boardFill,
            parentPadding = 8.dp,
            preview = pending ?: hintPoint,
            onPointTap = { x, y ->
                if (solved || replyPending || demoMode) return@BoardView
                if (!game.isLegal(x, y)) {
                    // Illegal points used to be rejected in total
                    // silence (2.70.0): no shake, no message — a
                    // user tapping an occupied point or a suicide
                    // point reasonably concluded the board was not
                    // responding at all. Give the same shake as a
                    // wrong move, plus a plain reason.
                    statusText = if (game.stoneAt(x, y) != null) {
                        "那个点已经有子了，换个空点试试。"
                    } else {
                        "这个点落不了子（禁着点：下进去会被提，或犯劫争规则），换个点试试。"
                    }
                    shakeScope.launch {
                        shakeX.snapTo(0f)
                        shakeX.animateTo(
                            -9f,
                            androidx.compose.animation.core.tween(40)
                        )
                        shakeX.animateTo(
                            9f,
                            androidx.compose.animation.core.tween(70)
                        )
                        shakeX.animateTo(
                            -6f,
                            androidx.compose.animation.core.tween(60)
                        )
                        shakeX.animateTo(
                            0f,
                            androidx.compose.animation.core.tween(50)
                        )
                    }
                    return@BoardView
                }
                if (pending == Pair(x, y)) {
                    pending = null
                    hintPoint = null
                    val cur = problem.steps.getOrNull(step) ?: return@BoardView
                    if (Pair(x, y) in cur.accept) {
                        game.play(x, y)
                        version++
                        if (step >= problem.steps.size - 1) {
                            solved = true
                            if (challengeMode && !challengeOver) {
                                challengeSolved++
                            }
                            val secs = ((System.currentTimeMillis() - startedAt) / 1000)
                                .toInt().coerceAtLeast(1)
                            val bestKey = "best_$index"
                            val prevBest = prefs.getInt(bestKey, Int.MAX_VALUE)
                            val newBest = minOf(prevBest, secs)
                            if (newBest != prevBest) {
                                prefs.edit().putInt(bestKey, newBest).apply()
                            }
                            solveInfo = "用时 $secs 秒 · 本题最佳 $newBest 秒"
                            statusText = problem.doneText +
                                if (mistakes > 0) "（本題错了 $mistakes 次）" else "（一次没错，漂亮）"
                            if (index !in solvedSet) {
                                val next = solvedSet + index
                                solvedSet = next
                                prefs.edit()
                                    .putString("solved", next.joinToString(","))
                                    .apply()
                            }
                        } else {
                            replyPending = true
                            statusText = "对！对方正在应招…"
                        }
                    } else {
                        mistakes++
                        missTotal++
                        prefs.edit().putInt("miss_$index", missTotal).apply()
                        statusText = "这步不对，再想想。需要的话点「提示」看关键点。"
                        // A short board shake as tactile feedback.
                        shakeScope.launch {
                            shakeX.snapTo(0f)
                            shakeX.animateTo(
                                -9f,
                                androidx.compose.animation.core.tween(40)
                            )
                            shakeX.animateTo(
                                9f,
                                androidx.compose.animation.core.tween(70)
                            )
                            shakeX.animateTo(
                                -6f,
                                androidx.compose.animation.core.tween(60)
                            )
                            shakeX.animateTo(
                                0f,
                                androidx.compose.animation.core.tween(50)
                            )
                        }
                    }
                } else {
                    pending = Pair(x, y)
                }
            }
        )
        }
        }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (solved) {
            if (challengeMode) {
                Text(
                    text = if (challengeOver) {
                        "挑战完成！这一轮解出 $challengeSolved 题。"
                    } else {
                        "答对了！马上进入下一题…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF2E7D32)
                )
            } else if (index < TSUMEGO_PROBLEMS.size - 1) {
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click();  reset(index + 1) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("下一题") }
            } else {
                Text(
                    "全部题目都解完了，厉害！",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF2E7D32)
                )
            }
        } else if (demoMode) {
            Button(
                shapes = ButtonDefaults.shapes(),
                onClick = {Haptics.click();  reset(index) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("自己试一次") }
        } else {
            Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click(); 
                        hintPoint = problem.steps.getOrNull(step)?.accept?.firstOrNull()
                        statusText = "提示：${problem.hint}（棋盘上发光的点就是关键位置）"
                    },
                    modifier = Modifier.weight(1f),
                    // Not during the scripted reply (2.70.0): the
                    // hint/demo actions rebuild or annotate the
                    // position while the reply effect is still armed.
                    enabled = !replyPending
                ) { Text("提示") }
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click(); 
                        game = buildProblemGame(problem)
                        version++
                        step = 0
                        pending = null
                        hintPoint = null
                        demoMode = true
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !challengeMode && !replyPending
                ) { Text("演示正解") }
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click();  reset(index) },
                    modifier = Modifier.weight(1f)
                ) { Text("重开") }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("选择题目", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    TSUMEGO_PROBLEMS.forEachIndexed { i, p ->
                        val bestSec = prefs.getInt("best_$i", Int.MAX_VALUE)
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                                Haptics.click()
                                showPicker = false
                                if (i != index) reset(i) else reset(index)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "第 ${i + 1} 题 · ${p.title}" +
                                        if (i in solvedSet) "（已解）" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (i in solvedSet) {
                                        Color(0xFF2E7D32)
                                    } else {
                                        Color.Unspecified
                                    }
                                )
                                Text(
                                    text = p.level + if (bestSec != Int.MAX_VALUE) {
                                        " · 最佳 $bestSec 秒"
                                    } else {
                                        ""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { Haptics.click(); showPicker = false }) { Text("关闭") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

private fun buildProblemGame(p: TsumegoProblem): GoGame {
    val g = GoGame(BoardSize(p.width, p.height), 0.5)
    val stones = p.black.map { Move(Stone.BLACK, it.first, it.second) } +
        p.white.map { Move(Stone.WHITE, it.first, it.second) }
    g.loadPosition(stones, if (p.userWhite) Stone.WHITE else Stone.BLACK)
    return g
}
