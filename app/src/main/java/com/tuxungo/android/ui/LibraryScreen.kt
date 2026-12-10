@file:OptIn(ExperimentalMaterial3Api::class)

package com.tuxungo.android.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.withContext
import com.tuxungo.android.LibraryFolder
import com.tuxungo.android.LibraryGame
import com.tuxungo.android.LibraryStore
import com.tuxungo.android.go.GoGame
import com.tuxungo.android.go.Stone
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Folder picker used when saving a game into the library. */
@Composable
fun SaveGameDialog(
    game: LibraryGame,
    onDismiss: () -> Unit,
    onSaved: (LibraryGame) -> Unit
) {
    val context = LocalContext.current
    var folders by remember { mutableStateOf(LibraryStore.listFolders(context)) }
    var newFolderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("收藏棋谱", style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column {
                Text("选一个文件夹放这局棋：", style = MaterialTheme.typography.bodyMedium)
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        onSaved(LibraryStore.saveGame(context, game.copy(folderId = null)))
                    }
                ) { Text("未分类") }
                for (f in folders) {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            Haptics.click()
                            onSaved(LibraryStore.saveGame(context, game.copy(folderId = f.id)))
                        }
                    ) { Text(f.name) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("新文件夹名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        if (newFolderName.isNotBlank()) {
                            val f = LibraryStore.createFolder(context, newFolderName)
                            folders = LibraryStore.listFolders(context)
                            onSaved(LibraryStore.saveGame(context, game.copy(folderId = f.id)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("新建文件夹并收藏") }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { Haptics.click(); onDismiss() }) { Text("取消") }
        },
        shape = MaterialTheme.shapes.extraLarge
    )
}

/** The game library: folders of saved games, tap one to review it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    onBack: () -> Unit,
    onOpenGame: (LibraryGame) -> Unit
) {
    val context = LocalContext.current
    var folders by remember {
        mutableStateOf<List<com.tuxungo.android.LibraryFolder>>(emptyList())
    }
    var games by remember {
        mutableStateOf<List<com.tuxungo.android.LibraryGame>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // "ALL" shows everything, null shows uncategorized, else a folder id.
    var selected by remember { mutableStateOf<String?>("ALL") }
    var showNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<LibraryGame?>(null) }
    var deleteTarget by remember { mutableStateOf<LibraryGame?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDelete by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LibraryGame?>(null) }
    var renameText by remember { mutableStateOf("") }
    var exportedNote by remember { mutableStateOf("") }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    fun buildSgf(g: LibraryGame): String {
        val setup = when {
            g.customStones.isNotEmpty() -> g.customStones
            g.handicap > 0 -> {
                val tmp = com.tuxungo.android.go.GoGame(g.size, g.komi)
                tmp.setupHandicap(g.handicap)
                val out = mutableListOf<com.tuxungo.android.go.Move>()
                for (y in 0 until g.size.height) {
                    for (x in 0 until g.size.width) {
                        tmp.stoneAt(x, y)?.let {
                            out.add(com.tuxungo.android.go.Move(it, x, y))
                        }
                    }
                }
                out
            }
            else -> emptyList()
        }
        val replay = com.tuxungo.android.go.GoGame(g.size, g.komi)
        when {
            g.customStones.isNotEmpty() -> replay.loadPosition(g.customStones, g.startPlayer)
            g.handicap > 0 -> replay.setupHandicap(g.handicap)
        }
        for (m in g.moves) {
            if (m.isPass) replay.pass() else replay.play(m.x, m.y)
        }
        val startPlayer = when {
            g.customStones.isNotEmpty() -> g.startPlayer
            g.handicap > 0 -> com.tuxungo.android.go.Stone.WHITE
            else -> com.tuxungo.android.go.Stone.BLACK
        }
        return com.tuxungo.android.go.Sgf.export(
            replay,
            setupStones = setup,
            startPlayer = startPlayer
        )
    }

    fun exportSgf(g: LibraryGame) {
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(buildSgf(g)))
        exportedNote = "已复制「${g.title}」的 SGF 到剪贴板"
    }

    /** Export the whole library as one multi-game SGF file. */
    fun exportAllSgf() {
        if (games.isEmpty()) {
            exportedNote = "棋谱库是空的，还没有可导出的棋谱"
            return
        }
        runCatching {
            val all = games.joinToString("\n") { buildSgf(it) }
            val dir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
            val file = java.io.File(dir, "tuxungo_library.sgf")
            file.writeText(all)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", file
            )
            val intent = android.content.Intent(
                android.content.Intent.ACTION_SEND
            ).apply {
                type = "application/x-go-sgf"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                android.content.Intent.createChooser(intent, "导出全部棋谱")
            )
            exportedNote = "正在导出全部 ${games.size} 局棋谱"
        }.onFailure {
            exportedNote = "导出失败：${it.message ?: "未知错误"}"
        }
    }
    var deleteFolderTarget by remember { mutableStateOf<String?>(null) }
    var renameFolderTarget by remember { mutableStateOf<LibraryFolder?>(null) }
    var renameFolderText by remember { mutableStateOf("") }
    var clearAutoTarget by remember { mutableStateOf<LibraryFolder?>(null) }

    fun refresh() {
        folders = LibraryStore.listFolders(context)
        games = LibraryStore.listGames(context)
    }

    var showImportDialog by remember { mutableStateOf(false) }

    /** Parse SGF text and save every game it contains. */
    fun importSgfText(text: String) {
        val parsed = com.tuxungo.android.go.SgfImport.parseAll(text)
        if (parsed.isEmpty()) {
            exportedNote = "没有读出可用的棋谱（格式不对，或棋盘尺寸不在 2–25 路）"
            return
        }
        var truncated = 0
        for (g in parsed) {
            LibraryStore.saveGame(
                context,
                LibraryGame(
                    id = "",
                    folderId = null,
                    title = g.title,
                    createdAt = g.dateMillis ?: System.currentTimeMillis(),
                    modeLabel = "导入棋谱",
                    size = g.size,
                    komi = g.komi,
                    handicap = g.handicap,
                    customStones = g.setupStones,
                    startPlayer = g.startPlayer,
                    moves = g.moves,
                    resultText = g.resultText,
                    statsCache = null
                )
            )
            if (g.truncatedAt != null) truncated++
        }
        refresh()
        exportedNote = if (truncated > 0) {
            "已导入 ${parsed.size} 局，其中 $truncated 局有手顺对不上，已按能对上的部分存入"
        } else {
            "已导入 ${parsed.size} 局棋谱"
        }
    }

    val importPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)
                ?.use { it.readBytes() } ?: error("读不到这个文件")
            require(bytes.size <= 5 * 1024 * 1024) { "文件太大（超过 5 MB）" }
            importSgfText(decodeSgfBytes(bytes))
        }.onFailure {
            exportedNote = "导入失败：${it.message ?: "未知错误"}"
        }
    }

    // Load off the main thread: a big library no longer stalls the
    // screen opening; skeleton cards show while it loads.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            refresh()
        }
        loading = false
    }

    var searchText by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("new") }
    var resultFilter by remember { mutableStateOf("ALL") }
    var modeFilter by remember { mutableStateOf("ALL") }
    val shown = games.filter { g ->
        val inFolder = when (selected) {
            "ALL" -> true
            null -> g.folderId == null
            else -> g.folderId == selected
        }
        val q = searchText.trim()
        val folderName = g.folderId?.let { fid ->
            folders.firstOrNull { it.id == fid }?.name
        } ?: "未分类"
        val inSearch = q.isEmpty() ||
            g.title.contains(q, ignoreCase = true) ||
            g.modeLabel.contains(q, ignoreCase = true) ||
            folderName.contains(q, ignoreCase = true)
        val inResult = when (resultFilter) {
            "B" -> g.resultText.startsWith("黑")
            "W" -> g.resultText.startsWith("白")
            else -> true
        }
        val inMode = modeFilter == "ALL" || g.modeLabel == modeFilter
        inFolder && inSearch && inResult && inMode
    }.let { list ->
        when (sortMode) {
            "old" -> list.sortedBy { it.createdAt }
            "long" -> list.sortedByDescending { it.moves.size }
            "short" -> list.sortedBy { it.moves.size }
            else -> list.sortedByDescending { it.createdAt }
        }
    }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    // 3.0.23: Beta 样子——Scaffold＋TopAppBar（返回箭头＋导入／
    // 导出全部／新建文件夹三个操作），内容左右 16dp、上下 12／32dp。
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text("棋谱库", style = MaterialTheme.typography.titleLargeEmphasized)
                },
                navigationIcon = {
                    IconButton(onClick = { Haptics.click(); onBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {Haptics.click();  showImportDialog = true }) { Text("导入") }
                    TextButton(onClick = {Haptics.click();  exportAllSgf() }) { Text("导出全部") }
                    TextButton(onClick = {Haptics.click();  showNewFolder = true }) { Text("新建文件夹") }
                }
            )
        }
    ) { padding ->
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            Haptics.tick()
            refreshing = true
            scope.launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    refresh()
                }
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize().padding(padding)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)
    ) {
        // 3.1.12: filter header stays one item; only the game
        // rows are lazy (recycled by id) — the whole page no
        // longer composes every row at once.
        item {
            Column {
        M3eEnter(0) {
        Text(
            "收藏的对局都在这里，点开就能复盘。AI 对局、双人对局、摆棋局都能存。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        }
        M3eEnter(1) {
        DockedSearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = searchText,
                    onQueryChange = { searchText = it },
                    onSearch = { searchExpanded = false },
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    placeholder = { Text("搜索棋谱（标题或类型）") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { Haptics.tick(); searchText = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "清除")
                            }
                        }
                    }
                )
            },
            expanded = searchExpanded,
            onExpandedChange = { searchExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            val q = searchText.trim()
            val suggestions = if (q.isEmpty()) {
                games.sortedByDescending { it.createdAt }.take(3)
            } else {
                shown.filter { g ->
                    g.title.contains(q, ignoreCase = true) ||
                        g.modeLabel.contains(q, ignoreCase = true)
                }.take(5)
            }
            if (q.isEmpty()) {
                Text(
                    "最近棋谱",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (suggestions.isEmpty()) {
                Text(
                    "没有找到「$q」",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                suggestions.forEach { g ->
                    ListItem(
                        headlineContent = { Text(g.title, maxLines = 1) },
                        supportingContent = {
                            Text("${g.modeLabel} · ${g.moves.size} 手 · ${dateFmt.format(Date(g.createdAt))}")
                        },
                        modifier = Modifier.clickable {
                            Haptics.click()
                            searchExpanded = false
                            onOpenGame(g)
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        }

        M3eEnter(2) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(
                selected = selected == "ALL",
                onClick = { Haptics.tick(); selected = "ALL" },
                label = { ChipLabel("全部 ${games.size}") },
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (selected == "ALL") {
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
            for (f in folders) {
                Spacer(modifier = Modifier.padding(start = 6.dp))
                FilterChip(
                    selected = selected == f.id,
                    onClick = { Haptics.tick(); selected = f.id },
                    label = { ChipLabel("${f.name} ${games.count { it.folderId == f.id }}") },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (selected == f.id) {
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
            Spacer(modifier = Modifier.padding(start = 6.dp))
            FilterChip(
                selected = selected == null,
                onClick = { Haptics.tick(); selected = null },
                label = { ChipLabel("未分类 ${games.count { it.folderId == null }}") },
                shapes = FilterChipDefaults.shapes(),
                leadingIcon = if (selected == null) {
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
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("排序", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for ((id, label) in listOf(
                "new" to "最新",
                "old" to "最早",
                "long" to "手数多",
                "short" to "手数少"
            )) {
                FilterChip(
                    selected = sortMode == id,
                    onClick = { Haptics.tick(); sortMode = id },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (sortMode == id) {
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
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("结果", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for ((id, label) in listOf(
                "ALL" to "全部",
                "B" to "黑胜",
                "W" to "白胜"
            )) {
                FilterChip(
                    selected = resultFilter == id,
                    onClick = { Haptics.tick(); resultFilter = id },
                    label = { Text(label) },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (resultFilter == id) {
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
        val modeLabels = games.map { it.modeLabel }.distinct()
        if (modeLabels.size > 1) {
            Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Text("类型", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = modeFilter == "ALL",
                    onClick = { Haptics.tick(); modeFilter = "ALL" },
                    label = { Text("全部") },
                    shapes = FilterChipDefaults.shapes(),
                    leadingIcon = if (modeFilter == "ALL") {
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
                for (label in modeLabels) {
                    FilterChip(
                        selected = modeFilter == label,
                        onClick = { Haptics.tick(); modeFilter = label },
                        label = { Text(label) },
                        shapes = FilterChipDefaults.shapes(),
                        leadingIcon = if (modeFilter == label) {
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
        val selectedFolder = folders.firstOrNull { it.id == selected }
        if (selectedFolder != null) {
            Row {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click(); 
                        renameFolderTarget = selectedFolder
                        renameFolderText = selectedFolder.name
                    }
                ) { Text("重命名文件夹") }
                TextButton(onClick = {Haptics.click();  deleteFolderTarget = selectedFolder.id }) {
                    Text("删除文件夹（棋谱移到未分类）")
                }
                if (selectedFolder.name == "自动保存") {
                    TextButton(onClick = {Haptics.click();  clearAutoTarget = selectedFolder }) {
                        Text("清空自动保存")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (!selectionMode) {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click(); 
                        selectionMode = true
                        selectedIds = emptySet()
                    },
                    enabled = shown.isNotEmpty()
                ) { Text("多选删除") }
            } else {
                Text(
                    text = "已选 ${selectedIds.size} 项",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = {Haptics.click(); 
                    selectedIds = shown.map { it.id }.toSet()
                }) { Text("全选") }
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {Haptics.click();  showBatchDelete = true },
                    enabled = selectedIds.isNotEmpty()
                ) { Text("删除所选") }
                TextButton(onClick = {Haptics.click(); 
                    selectionMode = false
                    selectedIds = emptySet()
                }) { Text("取消") }
            }
        }
            }
        }
        item {
        // 3.1.17: export/import note glides in instead of popping
        // (AnimatedContent, Guess score-line spec).
        androidx.compose.animation.AnimatedContent(
            targetState = exportedNote,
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
            label = "libraryNote"
        ) { note ->
            if (note.isNotEmpty()) {
                Column {
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
        }
        item {
        if (loading) {
            SkeletonCards()
        } else if (shown.isEmpty()) {
            EmptyState(
                title = if (games.isEmpty()) "还没有棋谱" else "这里是空的",
                desc = if (games.isEmpty()) {
                    "对局结束后会自动存进来，也可以在复盘页点「收藏棋谱」。"
                } else {
                    "这个文件夹或搜索下还没有棋谱，换个条件看看。"
                },
                actionText = if (games.isEmpty()) "导入棋谱" else "",
                onAction = { showImportDialog = true }
            )
        }
        }
        items(shown, key = { it.id }) { g ->
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = { true }
            )
            SwipeToDismissBox(
                state = dismissState,
                enableDismissFromStartToEnd = false,
                enableDismissFromEndToStart = !selectionMode,
                backgroundContent = {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = androidx.compose.ui.Alignment.CenterEnd
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                },
                onDismiss = {
                    scope.launch {
                        LibraryStore.deleteGame(context, g.id)
                        refresh()
                        val result = snackbarHostState.showSnackbar(
                            message = "已删除「${g.title}」",
                            actionLabel = "撤销",
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            LibraryStore.saveGame(context, g)
                            refresh()
                            Haptics.doubleClick()
                        }
                    }
                }
            ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            // Long-press enters multi-select with
                            // this game already picked.
                            if (!selectionMode) {
                                selectionMode = true
                                selectedIds = selectedIds + g.id
                            }
                        }
                    ),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (selectionMode) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = g.id in selectedIds,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) {
                                        selectedIds + g.id
                                    } else {
                                        selectedIds - g.id
                                    }
                                }
                            )
                            Column {
                                Text(g.title, style = MaterialTheme.typography.titleMediumEmphasized)
                                Text(
                                    "${g.moves.size} 手 · ${dateFmt.format(Date(g.createdAt))}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                    Row {
                        GameThumb(
                            g,
                            modifier = Modifier.size(62.dp)
                                .clickable { onOpenGame(g) }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.titleMediumEmphasized)
                            Text(
                                "${g.modeLabel} · ${g.resultText.ifBlank { "无结果" }} · ${g.moves.size} 手 · ${dateFmt.format(Date(g.createdAt))}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        TextButton(onClick = {Haptics.click();  onOpenGame(g) }) { Text("打开复盘") }
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {Haptics.click(); 
                                renameTarget = g
                                renameText = g.title
                            }
                        ) { Text("改名") }
                        TextButton(onClick = {Haptics.click();  moveTarget = g }) { Text("移动") }
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {Haptics.click(); 
                                LibraryStore.duplicateGame(context, g)
                                refresh()
                            }
                        ) { Text("复制") }
                        TextButton(onClick = {Haptics.click();  exportSgf(g) }) { Text("导出") }
                        TextButton(onClick = {Haptics.click();  deleteTarget = g }) { Text("删除") }
                    }
                    }
                }
            }
            }
        }
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
    }
    }

        if (showImportDialog) {
            AlertDialog(
                onDismissRequest = { showImportDialog = false },
                title = { Text("导入 SGF 棋谱", style = MaterialTheme.typography.titleLargeEmphasized) },
                text = {
                    Text(
                        "从文件选一份 .sgf，或把 SGF 文本复制好从剪贴板导入。" +
                            "一份文件里有多局会全部导入；变化图只取主线。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        Haptics.click()
                        showImportDialog = false
                        importPicker.launch(arrayOf("*/*"))
                    }) { Text("从文件选择") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            Haptics.click()
                            showImportDialog = false
                            val text = clipboard.getText()?.text.orEmpty()
                            if (text.isBlank()) {
                                exportedNote = "剪贴板是空的，先复制一份 SGF 文本"
                            } else {
                                importSgfText(text)
                            }
                        }) { Text("从剪贴板导入") }
                        TextButton(onClick = { Haptics.click(); showImportDialog = false }) {
                            Text("取消")
                        }
                    }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }

    if (showNewFolder) {
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("新建文件夹", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("文件夹名") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        if (newFolderName.isNotBlank()) {
                            LibraryStore.createFolder(context, newFolderName)
                            newFolderName = ""
                            refresh()
                        }
                        showNewFolder = false
                    }
                ) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); showNewFolder = false }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (clearAutoTarget != null) {
        val target = clearAutoTarget!!
        val count = games.count { it.folderId == target.id }
        AlertDialog(
            onDismissRequest = { clearAutoTarget = null },
            title = { Text("清空自动保存？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Text("「自动保存」里的 $count 份棋谱会被删除，收藏到其他文件夹的棋谱不受影响。")
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        for (g in games.filter { it.folderId == target.id }) {
                            LibraryStore.deleteGame(context, g.id)
                        }
                        clearAutoTarget = null
                        refresh()
                    }
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); clearAutoTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (renameFolderTarget != null) {
        val target = renameFolderTarget!!
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("重命名文件夹", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                OutlinedTextField(
                    value = renameFolderText,
                    onValueChange = { renameFolderText = it },
                    label = { Text("文件夹名") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        LibraryStore.renameFolder(context, target.id, renameFolderText)
                        renameFolderTarget = null
                        refresh()
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); renameFolderTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (renameTarget != null) {
        val target = renameTarget!!
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("给棋谱改名", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("名称") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        if (renameText.isNotBlank()) {
                            LibraryStore.renameGame(context, target.id, renameText.trim())
                            refresh()
                        }
                        renameTarget = null
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); renameTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (moveTarget != null) {
        val target = moveTarget!!
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("移动到", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            Haptics.click()
                            LibraryStore.moveToFolder(context, target.id, null)
                            moveTarget = null
                            refresh()
                        }
                    ) { Text("未分类") }
                    for (f in folders) {
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                                Haptics.click()
                                LibraryStore.moveToFolder(context, target.id, f.id)
                                moveTarget = null
                                refresh()
                            }
                        ) { Text(f.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { Haptics.click(); moveTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除这局棋谱？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text(target.title) },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        LibraryStore.deleteGame(context, target.id)
                        deleteTarget = null
                        refresh()
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); deleteTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (showBatchDelete) {
        AlertDialog(
            onDismissRequest = { showBatchDelete = false },
            title = { Text("删除所选棋谱？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("将删除 ${selectedIds.size} 局棋谱，删了不能恢复。") },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        for (id in selectedIds) {
                            LibraryStore.deleteGame(context, id)
                        }
                        showBatchDelete = false
                        selectionMode = false
                        selectedIds = emptySet()
                        refresh()
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); showBatchDelete = false }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (deleteFolderTarget != null) {
        val fid = deleteFolderTarget!!
        val fname = folders.firstOrNull { it.id == fid }?.name ?: ""
        AlertDialog(
            onDismissRequest = { deleteFolderTarget = null },
            title = { Text("删除文件夹「$fname」？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("文件夹里的棋谱不会被删，会移到「未分类」。") },
            confirmButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        Haptics.click()
                        LibraryStore.deleteFolder(context, fid)
                        deleteFolderTarget = null
                        selected = "ALL"
                        refresh()
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); deleteFolderTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}

/** Grey placeholder cards while the library loads off-thread. */
@Composable
private fun SkeletonCards() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(
        label = "skeletonPulse"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(800),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    Column {
        repeat(3) {
            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(15.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
                                MaterialTheme.shapes.extraSmall
                            )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(12.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
                                MaterialTheme.shapes.extraSmall
                            )
                    )
                }
            }
        }
    }
}

/** Rendered final-position thumbnails, cached per game id. */
private val thumbCache =
    java.util.concurrent.ConcurrentHashMap<String, android.graphics.Bitmap>()

@Composable
fun GameThumb(g: LibraryGame, modifier: Modifier = Modifier) {
    // Rendering replays the whole game on a bitmap: keep it off
    // the main thread so list scrolling stays smooth. A plain
    // wood-coloured box stands in until the bitmap is ready.
    var bmp by remember(g.id) { mutableStateOf(thumbCache[g.id]) }
    LaunchedEffect(g.id) {
        if (bmp == null) {
            bmp = withContext(kotlinx.coroutines.Dispatchers.Default) {
                // Cap the cache: each bitmap is ~150 KB, so an
                // unbounded cache would grow with the library.
                // Thumbnails re-render on demand after a clear.
                if (thumbCache.size > 60) thumbCache.clear()
                thumbCache.getOrPut(g.id) { renderThumb(g) }
            }
        }
    }
    val cur = bmp
    if (cur != null) {
        androidx.compose.foundation.Image(
            bitmap = cur.asImageBitmap(),
            contentDescription = null,
            modifier = modifier
        )
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = modifier.background(Color(0xFFE3B778))
        )
    }
}

/** Draws the game's final position on a small wood-coloured bitmap. */
private fun renderThumb(g: LibraryGame): android.graphics.Bitmap {
    val px = 192
    val bmp = android.graphics.Bitmap.createBitmap(
        px, px, android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.style = android.graphics.Paint.Style.FILL
    paint.color = android.graphics.Color.rgb(227, 183, 120)
    canvas.drawRect(0f, 0f, px.toFloat(), px.toFloat(), paint)
    val game = GoGame(g.size, g.komi)
    if (g.customStones.isNotEmpty()) {
        game.loadPosition(g.customStones, g.startPlayer)
    }
    for (m in g.moves) {
        if (m.isPass) game.pass() else game.play(m.x, m.y)
    }
    val w = g.size.width
    val h = g.size.height
    val maxDim = maxOf(w, h).coerceAtLeast(2)
    val cell = (px * 0.86f) / (maxDim - 1)
    val boardW = cell * (w - 1)
    val boardH = cell * (h - 1)
    val ox = (px - boardW) / 2f
    val oy = (px - boardH) / 2f
    paint.color = android.graphics.Color.rgb(90, 60, 30)
    paint.strokeWidth = 1.1f
    for (x in 0 until w) {
        canvas.drawLine(ox + x * cell, oy, ox + x * cell, oy + boardH, paint)
    }
    for (y in 0 until h) {
        canvas.drawLine(ox, oy + y * cell, ox + boardW, oy + y * cell, paint)
    }
    val r = cell * 0.46f
    for (y in 0 until h) {
        for (x in 0 until w) {
            val s = game.stoneAt(x, y) ?: continue
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = if (s == Stone.BLACK) {
                android.graphics.Color.rgb(28, 28, 28)
            } else {
                android.graphics.Color.rgb(246, 246, 246)
            }
            canvas.drawCircle(ox + x * cell, oy + y * cell, r, paint)
            if (s == Stone.WHITE) {
                paint.style = android.graphics.Paint.Style.STROKE
                paint.color = android.graphics.Color.rgb(150, 150, 150)
                canvas.drawCircle(ox + x * cell, oy + y * cell, r, paint)
            }
        }
    }
    return bmp
}

/** SGF files in the wild are UTF-8 or (from older Chinese tools) GBK. */
private fun decodeSgfBytes(bytes: ByteArray): String {
    val utf8 = java.nio.charset.Charset.forName("UTF-8")
    return try {
        utf8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
    } catch (e: Exception) {
        String(bytes, java.nio.charset.Charset.forName("GBK"))
    }
}

/**
 * Chip label whose count rolls instead of jumping when the library
 * changes (same fade+slide spec as the 3.0.6 training status text).
 */
@Composable
private fun ChipLabel(text: String) {
    androidx.compose.animation.AnimatedContent(
        targetState = text,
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
        label = "chipLabel"
    ) { value ->
        Text(value)
    }
}
