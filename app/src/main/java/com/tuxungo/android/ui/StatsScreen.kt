package com.tuxungo.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.tuxungo.android.LibraryStore
import com.tuxungo.android.RankEstimate
import com.tuxungo.android.RankedStore
import com.tuxungo.android.engine.SideAiStore

/**
 * Personal statistics, computed from the local game library plus the
 * training modes' saved progress: totals, black/white win split,
 * per-mode counts, a move-count chart of recent games, and training
 * progress. Everything is local; nothing leaves the device.
 */
@Composable
fun StatsScreen(onBack: () -> Unit, onStartGame: () -> Unit = {}) {
    val context = LocalContext.current
    val games = remember { LibraryStore.listGames(context) }
    val finished = games.filter { it.resultText.isNotBlank() }
    val blackWins = finished.count { it.resultText.startsWith("黑") }
    val whiteWins = finished.count { it.resultText.startsWith("白") }
    val totalMoves = games.sumOf { it.moves.size }
    val avgMoves = if (games.isNotEmpty()) totalMoves / games.size else 0
    val longest = games.maxByOrNull { it.moves.size }
    val recent = games.sortedBy { it.createdAt }.takeLast(14)
    val tsumegoSolved = remember {
        val p = context.getSharedPreferences(
            "tsumego_prefs", android.content.Context.MODE_PRIVATE
        )
        p.getString("solved", "")
            ?.split(",")
            ?.count { it.isNotBlank() } ?: 0
    }
    val guessBest = remember {
        val p = context.getSharedPreferences(
            "guess_prefs", android.content.Context.MODE_PRIVATE
        )
        p.getInt("bestScore", 0) to p.getInt("bestStreak", 0)
    }
    val guessMistakes = remember {
        val p = context.getSharedPreferences(
            "guess_prefs", android.content.Context.MODE_PRIVATE
        )
        val s = p.getString("mistakes", "") ?: ""
        if (s.isBlank()) 0 else s.split("|").count { it.isNotBlank() }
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
                    Column {
                        Text(
                            "我的数据",
                            style = MaterialTheme.typography.titleLargeEmphasized
                        )
                        Text(
                            "对局总览、黑白胜负和训练进度",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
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

        val rankEstimate = remember {
            RankEstimate.estimate(
                RankedStore.loadAll(context),
                tsumegoSolved,
                TSUMEGO_PROBLEMS.size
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
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "棋力自测",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (rankEstimate == null) {
                    Text(
                        text = "数据还不够：去打一盘定级对局（开局设置里给 AI " +
                            "选个段位），或者先做几道死活题，这里就能估出" +
                            "你的大致棋力。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "估计棋力：约 " +
                            SideAiStore.rankLabel(rankEstimate.highRank) +
                            " ~ " +
                            SideAiStore.rankLabel(rankEstimate.lowRank),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    for (line in rankEstimate.basis) {
                        Text(
                            text = "· $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "按 App 内的定级 AI 和训练数据粗估，只是个参考区间。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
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
                Text(text = "对局总览", style = MaterialTheme.typography.titleMediumEmphasized)
                Spacer(modifier = Modifier.height(8.dp))
                if (games.isEmpty()) {
                    EmptyState(
                        title = "还没有对局记录",
                        desc = "去下一盘，这里就会有数据了。",
                        actionText = "去下一盘",
                        onAction = onStartGame
                    )
                } else {
                    StatRow("棋谱总数", "${rememberCountUp(games.size)} 局")
                    StatRow("已下完", "${rememberCountUp(finished.size)} 局")
                    StatRow("进行中存档", "${rememberCountUp(games.size - finished.size)} 局")
                    StatRow("总手数", "${rememberCountUp(totalMoves)} 手")
                    StatRow("平均每局", "${rememberCountUp(avgMoves)} 手")
                    if (longest != null) {
                        StatRow("最长一局", "${rememberCountUp(longest.moves.size)} 手（${longest.modeLabel}）")
                    }
                }
            }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (finished.isNotEmpty()) {
        M3eEnter(2) {
            GameCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "胜负分布", style = MaterialTheme.typography.titleMediumEmphasized)
                    Spacer(modifier = Modifier.height(8.dp))
                    val pct = blackWins * 100 / finished.size
                    StatRow("黑胜", "${rememberCountUp(blackWins)} 局（${rememberCountUp(pct)}%）")
                    StatRow("白胜", "${rememberCountUp(whiteWins)} 局（${rememberCountUp(100 - pct)}%）")
                    Spacer(modifier = Modifier.height(6.dp))
                    val winShare = rememberProgressUp(blackWins.toFloat() / finished.size)
                    LinearProgressIndicator(
                        progress = { winShare },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurface,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val modes = finished.groupBy { it.modeLabel }
                    for ((mode, list) in modes) {
                        StatRow(mode, "${rememberCountUp(list.size)} 局")
                    }
                }
            }
        }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (recent.size >= 2) {
        M3eEnter(3) {
            GameCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "最近对局手数", style = MaterialTheme.typography.titleMediumEmphasized)
                    Spacer(modifier = Modifier.height(8.dp))
                    val maxMoves = recent.maxOf { it.moves.size }.coerceAtLeast(1)
                    val barColor = MaterialTheme.colorScheme.primary
                    val barReveal = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { barReveal.animateTo(1f, tween(600)) }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                    ) {
                        val gap = 4.dp.toPx()
                        val barW = (size.width - gap * (recent.size - 1)) / recent.size
                        recent.forEachIndexed { i, g ->
                            val h = size.height * g.moves.size / maxMoves * barReveal.value
                            drawRect(
                                color = barColor,
                                topLeft = Offset(i * (barW + gap), size.height - h),
                                size = Size(barW, h)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "最近 ${rememberCountUp(recent.size)} 局，最长 ${rememberCountUp(recent.maxOf { it.moves.size })} 手",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
            Spacer(modifier = Modifier.height(12.dp))
        }

        M3eEnter(4) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "训练进度", style = MaterialTheme.typography.titleMediumEmphasized)
                Spacer(modifier = Modifier.height(8.dp))
                StatRow("死活题已解", "${rememberCountUp(tsumegoSolved)} / ${TSUMEGO_PROBLEMS.size} 题")
                Spacer(modifier = Modifier.height(6.dp))
                val tsumegoShare = rememberProgressUp(tsumegoSolved.toFloat() / TSUMEGO_PROBLEMS.size.coerceAtLeast(1))
                LinearProgressIndicator(
                    progress = { tsumegoShare },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatRow(
                    "猜一选历史最佳",
                    if (guessBest.first > 0 || guessBest.second > 0) {
                        "得分 ${rememberCountUp(guessBest.first)} · 连对 ${rememberCountUp(guessBest.second)}"
                    } else {
                        "还没玩过"
                    }
                )
                StatRow(
                    "猜一选错题待复习",
                    if (guessMistakes > 0) "${rememberCountUp(guessMistakes)} 题" else "暂无"
                )
            }
        }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "数据只来自保存在本机的棋谱库和训练记录，不联网、不上传。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    }
}

/**
 * Count-up on entry: 0 → [target] over 600ms. (animateIntAsState
 * starts at the target on first composition, so Animatable it is.)
 */
@Composable
private fun rememberCountUp(target: Int): Int {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.toFloat(), tween(600))
    }
    return anim.value.roundToInt()
}

/**
 * Progress fill on entry: 0 → [target] over 600ms. (animateFloatAsState
 * starts at the target on first composition, so Animatable it is.)
 */
@Composable
private fun rememberProgressUp(target: Float): Float {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.coerceIn(0f, 1f), tween(600))
    }
    return anim.value
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
