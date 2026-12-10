package com.tuxungo.android.ui

import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.tuxungo.android.engine.EngineAssets
import com.tuxungo.android.engine.KataEngine
import com.tuxungo.android.engine.ModelInfo
import com.tuxungo.android.engine.ModelStore
import com.tuxungo.android.go.BoardSize
import com.tuxungo.android.go.Stone
import java.util.concurrent.Executors

@Composable
fun ModelsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    @Suppress("UNUSED_EXPRESSION") refresh
    val models = remember(refresh) { ModelStore.list(context) }
    val activeId = ModelStore.activeId(context)
    var importing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ModelInfo?>(null) }
    var deleteTarget by remember { mutableStateOf<ModelInfo?>(null) }
    var showStrongDownload by remember { mutableStateOf(false) }
    val speedPrefs = remember {
        context.getSharedPreferences("model_speed", android.content.Context.MODE_PRIVATE)
    }
    var speedResults by remember {
        mutableStateOf(
            models.mapNotNull { m ->
                speedPrefs.getString("speed_${m.id}", null)?.let { m.id to it }
            }.toMap()
        )
    }
    var testingId by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var importName by remember { mutableStateOf("") }
    val importExecutor = remember { Executors.newSingleThreadExecutor() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = uri.lastPathSegment?.substringAfterLast('/') ?: "model"
        importName = raw.substringBeforeLast('.').ifBlank { raw }
        pendingImport = uri
    }

    fun startImport(uri: Uri, chosenName: String) {
        if (ModelStore.userCount(context) >= 99) {
            statusText = "模型库已满（最多 99 个），请先删除不用的模型。"
            return
        }
        val raw = uri.lastPathSegment?.substringAfterLast('/') ?: "model"
        importing = true
        statusText = "正在校验并实测加载…"
        importExecutor.execute {
            val result = ModelStore.importModel(
                context, uri, raw, chosenName.ifBlank { null }
            )
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                importing = false
                when (result) {
                    is ModelStore.ImportResult.Ok -> {
                        statusText = "已加入模型库：${result.info.displayName}"
                        refresh++
                    }
                    is ModelStore.ImportResult.Failed -> {
                        statusText = result.reason
                    }
                }
            }
        }
    }

    // Speed test, node-test style: spin up a throwaway engine on
    // this model, warm it up with one move, then time a full
    // 200-visit move on an empty 19x19 board and report visits/sec.
    fun runSpeedTest(model: ModelInfo) {
        if (testingId != null) return
        testingId = model.id
        importExecutor.execute {
            val text = try {
                val file = ModelStore.resolveFile(context, model.id)
                val dir = java.io.File(
                    EngineAssets.engineWorkDir(context), "speedtest"
                ).apply { mkdirs() }
                val visits = 200
                val eng = KataEngine.start(
                    context.applicationInfo.nativeLibraryDir, dir, file, visits
                )
                try {
                    val size = BoardSize(19, 19)
                    eng.setBoardSize(size)
                    eng.setKomi(7.5)
                    eng.clearBoard()
                    val first = eng.genmove(Stone.BLACK, size)
                    if (first != null) eng.play(first, size)
                    val t0 = System.nanoTime()
                    eng.genmove(Stone.WHITE, size)
                    val secs = (System.nanoTime() - t0) / 1e9
                    val vps = (visits / secs).toInt()
                    "思考速度约 $vps 访问/秒（19 路空盘 · 200 访问/手）"
                } finally {
                    eng.quit()
                }
            } catch (e: Exception) {
                "测速失败：${e.message ?: "引擎没能启动"}"
            }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                speedResults = speedResults + (model.id to text)
                if (text.startsWith("思考速度")) {
                    speedPrefs.edit().putString("speed_${model.id}", text).apply()
                }
                testingId = null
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
                    Text("模型库", style = MaterialTheme.typography.titleLargeEmphasized)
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
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)
    ) {
        // 3.1.18: header stays one item; only the model
        // cards are lazy (recycled by id) — up to 99 models
        // no longer all compose at once.
        item {
            Column {
        M3eEnter(0) {
        Text(
            text = "可上传 KataGo 官方模型文件（.txt.gz 或 .bin.gz）。上传后会先校验文件完整性、" +
                "解析模型结构，再用引擎实测加载，能通过才加入模型库。最多可添加 99 个模型。" +
                "强力模型改为免费按需下载；所有模型（包括预装的）都能删除腾空间，预装的删除后可免费恢复。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "已装模型共占约 ${models.filter { it.installed }.sumOf { it.sizeBytes } / 1_000_000} MB",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        }
        M3eEnter(1) {
        Button(
            shapes = ButtonDefaults.shapes(),
            onClick = {Haptics.click();  picker.launch(arrayOf("*/*")) },
            enabled = !importing,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (importing) "正在校验…" else "上传模型文件") }
        }
        // 3.1.16: status line glides in instead of popping
        // (AnimatedContent, Guess score-line spec).
        AnimatedContent(
            targetState = statusText,
            transitionSpec = {
                fadeIn(
                    animationSpec = tween(180)
                ) + slideInVertically(
                    animationSpec = tween(180)
                ) { it / 3 } togetherWith
                    fadeOut(
                        animationSpec = tween(120)
                    ) + slideOutVertically(
                        animationSpec = tween(120)
                    ) { -it / 3 }
            },
            label = "modelStatus"
        ) { text ->
            if (text.isNotEmpty()) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

            }
        }
        items(models.withIndex().toList(), key = { it.second.id }) { (mi, model) ->
            Column {
            M3eEnter(mi + 2) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            modifier = Modifier.weight(1f)
                        )
                        if (model.id == activeId) {
                            Text(text = "使用中", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${model.archText} · ${formatSize(model.sizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // 3.1.15: speed result glides in instead of
                    // popping (AnimatedContent, Guess score-line spec).
                    AnimatedContent(
                        targetState = speedResults[model.id],
                        transitionSpec = {
                            fadeIn(
                                animationSpec = tween(180)
                            ) + slideInVertically(
                                animationSpec = tween(180)
                            ) { it / 3 } togetherWith
                                fadeOut(
                                    animationSpec = tween(120)
                                ) + slideOutVertically(
                                    animationSpec = tween(120)
                                ) { -it / 3 }
                        },
                        label = "modelSpeed"
                    ) { speed ->
                        if (speed != null) {
                            Column {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = speed, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when {
                            model.id == ModelStore.STRONG_ID && !model.installed -> {
                                Button(onClick = {Haptics.click();  showStrongDownload = true }) {
                                    Text("下载强力模型")
                                }
                                OutlinedButton(onClick = {Haptics.click();  renameTarget = model }) { Text("改名") }
                            }
                            !model.installed -> {
                                OutlinedButton(onClick = {Haptics.click(); 
                                    ModelStore.restore(context, model.id)
                                    refresh++
                                    Toast.makeText(context, "已恢复：${model.displayName}", Toast.LENGTH_SHORT).show()
                                }) { Text("恢复") }
                                OutlinedButton(onClick = {Haptics.click();  renameTarget = model }) { Text("改名") }
                            }
                            else -> {
                                if (model.id != activeId && !model.isHumanOnly) {
                                    OutlinedButton(onClick = {Haptics.click(); 
                                        ModelStore.setActive(context, model.id)
                                        refresh++
                                        Toast.makeText(context, "已切换为：${model.displayName}", Toast.LENGTH_SHORT).show()
                                    }) { Text("使用") }
                                }
                                if (!model.isHumanOnly) {
                                    OutlinedButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {Haptics.click();  runSpeedTest(model) },
                                        enabled = testingId == null
                                    ) { Text(if (testingId == model.id) "测速中…" else "测速") }
                                }
                                OutlinedButton(onClick = {Haptics.click();  renameTarget = model }) { Text("改名") }
                                OutlinedButton(onClick = {Haptics.click();  deleteTarget = model }) { Text("删除") }
                            }
                        }
                    }
                }
            }
            }
            Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
    }


    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("给模型起个名字", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        singleLine = true,
                        label = { Text("模型名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "这个名字会显示在模型库和对局的 AI 托管设置里。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Haptics.click()
                    val chosen = importName.trim()
                    pendingImport = null
                    startImport(uri, chosen)
                }) { Text("导入") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); pendingImport = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.displayName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("模型改名", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Haptics.click()
                    if (newName.isNotBlank()) {
                        ModelStore.rename(context, target.id, newName.trim())
                        refresh++
                    }
                    renameTarget = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); renameTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除模型？", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Text(
                    when {
                        target.id == ModelStore.STRONG_ID ->
                            "「${target.displayName}」将被删除，腾出约 98 MB。要再用时需要重新下载。"
                        target.isBundled ->
                            "「${target.displayName}」将被删除腾出空间。预装模型随时可以在这里免费恢复，不用联网。"
                        else ->
                            "「${target.displayName}」将被删除，文件不可恢复。"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Haptics.click()
                    val problem = ModelStore.delete(context, target.id)
                    if (problem != null) {
                        statusText = problem
                    } else {
                        refresh++
                    }
                    deleteTarget = null
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { Haptics.click(); deleteTarget = null }) { Text("取消") }
            },
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (showStrongDownload) {
        StrongModelDialog(
            onDismiss = { showStrongDownload = false },
            onChanged = { refresh++ }
        )
    }
}

private fun formatSize(bytes: Long): String {
    val mb = bytes / 1_000_000.0
    return if (mb >= 1) String.format("%.1f MB", mb) else "${bytes / 1000} KB"
}
