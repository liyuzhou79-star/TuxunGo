package com.tuxungo.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 一条崩溃记录：文件名即 id，time 是记录里的时间，title 是异常第一行。 */
data class CrashRecord(val id: String, val time: String, val title: String, val file: File)

/**
 * 崩溃记录：闪退时留一份堆栈在 App 私有目录，下次启动自动复制到剪贴板。
 * 只存在本机，不联网、不上传。
 */
object CrashLog {
    private const val DIR = "crash-logs"
    private const val MAX_KEEP = 10
    private const val PREFS = "tuxungo-crash"
    private const val KEY_COPIED = "lastCopiedCrash"

    private fun dir(context: Context): File =
        File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }

    /** 在 MainActivity 启动时最先调用。写完记录后交给原来的处理器，App 照常崩溃退出。 */
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(context, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val now = Date()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now)
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: ""
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val text = buildString {
            appendLine("TuxunGo 崩溃记录")
            appendLine(
                "时间：" + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(now)
            )
            appendLine("版本：$version")
            appendLine("系统：Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("机型：${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("线程：${thread.name}")
            appendLine()
            append(sw.toString())
        }
        File(dir(context), "crash-$stamp.txt").writeText(text)
        val files = dir(context).listFiles()?.sortedByDescending { it.name } ?: emptyList()
        files.drop(MAX_KEEP).forEach { runCatching { it.delete() } }
    }

    /** 全部记录，最新在前。 */
    fun list(context: Context): List<CrashRecord> {
        val files = dir(context).listFiles()?.sortedByDescending { it.name } ?: return emptyList()
        return files.mapNotNull { f ->
            runCatching {
                val lines = f.readLines()
                val time = lines.firstOrNull { it.startsWith("时间：") }
                    ?.removePrefix("时间：") ?: f.name
                val headerPrefixes = listOf("TuxunGo", "时间：", "版本：", "系统：", "机型：", "线程：")
                val title = lines.firstOrNull { line ->
                    line.isNotBlank() && headerPrefixes.none { line.startsWith(it) }
                }?.trim() ?: "未知错误"
                CrashRecord(f.nameWithoutExtension, time, title, f)
            }.getOrNull()
        }
    }

    fun read(record: CrashRecord): String =
        runCatching { record.file.readText() }.getOrDefault("读不到这份记录。")

    fun clear(context: Context) {
        dir(context).listFiles()?.forEach { runCatching { it.delete() } }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_COPIED).apply()
    }

    /** 把最新一份还没复制过的记录放进剪贴板，复制过返回 true。 */
    fun copyLatestToClipboardIfNew(context: Context): Boolean {
        val latest = list(context).firstOrNull() ?: return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_COPIED, null) == latest.id) return false
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("TuxunGo 崩溃记录", read(latest)))
        }.onFailure { return false }
        prefs.edit().putString(KEY_COPIED, latest.id).apply()
        return true
    }

    fun copyToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("TuxunGo 崩溃记录", text))
    }
}
