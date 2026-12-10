package com.tuxungo.android.ui

import android.widget.Toast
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

private enum class EditTool { BLACK, WHITE, ERASE }

/**
 * Free position editor （摆棋）: place black/white stones anywhere, then
 * start a game from the position — against the AI on either side,
 * two-player, or AI vs AI.
 */
@Composable
fun EditScreen(
    width: Int,
    height: Int,
    onStart: (GameConfig) -> Unit,
    onBack: () -> Unit,
    initialStones: List<Move> = emptyList(),
    initialStartPlayer: Stone = Stone.BLACK
) {
    val context = LocalContext.current
    val settings = remember { SettingsStore.load(context) }
    var stones by remember { mutableStateOf(initialStones.associate { (it.x to it.y) to it.stone }) }
    var tool by remember { mutableStateOf(EditTool.BLACK) }
    var startPlayer by remember { mutableStateOf(initialStartPlayer) }
    var version by remember { mutableIntStateOf(0) }
    var showStartDialog by remember { mutableStateOf(false) }

    // A fresh GoGame mirroring the edited stones, for display only.
    val game = remember(stones, width, height) {
        val g = GoGame(BoardSize(width, height), 7.5)
        val list = stones.map { (p, s) -> Move(s, p.first, p.second) }
        g.loadPosition(list, startPlayer)
        g
    }
    // Live validity: any group without liberties cannot start a game.
    val positionValid = remember(stones, width, height) {
        val probe = GoGame(BoardSize(width, height), 7.5)
        probe.loadPosition(stones.map { (p, s) -> Move(s, p.first, p.second) }, startPlayer)
    }
    @Suppress("UNUSED_EXPRESSION") version

    // 3.0.26: Beta 样子——Scaffold＋TopAppBar（返回箭头），内容左右 16dp、上下 12／32dp。
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text("摆棋", style = MaterialTheme.typography.titleLargeEmphasized)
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
            text = "选好棋子颜色后点棋盘放子；点已有的子可以拿掉。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
        Spacer(modifier = Modifier.height(8.dp))
        M3eEnter(1) {
        BoardFrame(framed = !settings.boardFill) {
        BoardView(
            game = game,
            enabled = true,
            skin = BoardSkin.fromId(settings.boardSkin),
            showCoordinates = settings.showCoordinates,
            edgeToEdge = settings.boardFill,
            parentPadding = 8.dp
        ) { x, y ->
            val key = x to y
            val existing = stones[key]
            stones = when (tool) {
                EditTool.ERASE -> stones - key
                EditTool.BLACK ->
                    if (existing == Stone.BLACK) stones - key else stones + (key to Stone.BLACK)
                EditTool.WHITE ->
                    if (existing == Stone.WHITE) stones - key else stones + (key to Stone.WHITE)
            }
            version++
        }
        if (stones.isNotEmpty() && !positionValid) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "有棋块没有气（活不了），这样摆开不了局，请先调整。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(2) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tool == EditTool.BLACK, onClick = {Haptics.tick();  tool = EditTool.BLACK }, label = { Text("放黑子") })
            FilterChip(selected = tool == EditTool.WHITE, onClick = {Haptics.tick();  tool = EditTool.WHITE }, label = { Text("放白子") })
            FilterChip(selected = tool == EditTool.ERASE, onClick = {Haptics.tick();  tool = EditTool.ERASE }, label = { Text("拿子") })
        }
        }
        Spacer(modifier = Modifier.height(12.dp))
        M3eEnter(3) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "轮到：", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                FilterChip(selected = startPlayer == Stone.BLACK, onClick = {Haptics.tick();  startPlayer = Stone.BLACK }, label = { Text("黑下") })
                FilterChip(selected = startPlayer == Stone.WHITE, onClick = {Haptics.tick();  startPlayer = Stone.WHITE }, label = { Text("白下") })
            }
            TextButton(onClick = {Haptics.click();  stones = emptyMap(); version++ }) { Text("清空") }
        }
        }
        Spacer(modifier = Modifier.height(16.dp))
        M3eEnter(4) {
        Button(
            shapes = ButtonDefaults.shapes(),
            onClick = {Haptics.click(); 
                val list = stones.map { (p, s) -> Move(s, p.first, p.second) }
                val probe = GoGame(BoardSize(width, height), 7.5)
                if (!probe.loadPosition(list, startPlayer)) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            "有棋块没有气（活不了），请先调整再开始",
                            duration = SnackbarDuration.Long
                        )
                    }
                } else {
                    showStartDialog = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("摆好了，开始对弈") }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = { Haptics.click(); onBack() }, modifier = Modifier.fillMaxWidth()) { Text("取消") }
        }
    }
    }

    if (showStartDialog) {
        val stoneList = stones.map { (p, s) -> Move(s, p.first, p.second) }
        fun cfg(mode: GameMode, human: Stone) = GameConfig(
            mode = mode,
            width = width,
            height = height,
            handicap = 0,
            komi = 7.5,
            humanStone = human,
            aiVisits = 200,
            customStones = stoneList,
            startPlayer = startPlayer
        )
        AlertDialog(
            onDismissRequest = { showStartDialog = false },
            title = { Text("谁来下？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("从这个局面开始，选对弈方式（AI 可以接手任意一边）：") },
            confirmButton = {
                TextButton(onClick = { Haptics.click(); showStartDialog = false; onStart(cfg(GameMode.EVE, Stone.BLACK)) }) {
                    Text("AI 对 AI")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { Haptics.click(); showStartDialog = false; onStart(cfg(GameMode.PVE, Stone.BLACK)) }) {
                        Text("我执黑")
                    }
                    TextButton(onClick = { Haptics.click(); showStartDialog = false; onStart(cfg(GameMode.PVE, Stone.WHITE)) }) {
                        Text("我执白")
                    }
                    TextButton(onClick = { Haptics.click(); showStartDialog = false; onStart(cfg(GameMode.PVP, Stone.BLACK)) }) {
                        Text("双人")
                    }
                }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}
