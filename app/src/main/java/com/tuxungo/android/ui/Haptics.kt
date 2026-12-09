package com.tuxungo.android.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * 全 App 唯一震动入口（标准写法，照 Beta 样板）。
 * 全部走 VibrationEffect.createPredefined 预定义效果优先；
 * 总开关关时全部静默；强度档映射振幅（轻 80 / 中 160 / 重 255）。
 */
object Haptics {
    private var vibrator: Vibrator? = null
    var enabled: Boolean = true
    var strength: String = "medium"

    fun init(context: Context) {
        vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val manager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    val hasVibrator: Boolean get() = vibrator?.hasVibrator() == true

    private fun amplitude(): Int = when (strength) {
        "light" -> 80
        "strong" -> 255
        else -> 160
    }

    private fun vibrate(effect: VibrationEffect) {
        if (!enabled) return
        try {
            vibrator?.vibrate(effect)
        } catch (_: Exception) {
            // 无震动马达的设备上静默失败，不崩。
        }
    }

    private fun predefined(id: Int, fallbackMs: Long) {
        if (!enabled) return
        try {
            vibrate(VibrationEffect.createPredefined(id))
        } catch (_: Exception) {
            vibrate(VibrationEffect.createOneShot(fallbackMs, amplitude()))
        }
    }

    /** 点按：CLICK */
    fun click() = predefined(VibrationEffect.EFFECT_CLICK, 20)

    /** 双击 / 成功：DOUBLE_CLICK */
    fun doubleClick() = predefined(VibrationEffect.EFFECT_DOUBLE_CLICK, 40)

    /** 轻滴答：TICK（滑块步进、开关切换） */
    fun tick() = predefined(VibrationEffect.EFFECT_TICK, 12)

    /** 重按 / 长按：HEAVY_CLICK */
    fun heavyClick() = predefined(VibrationEffect.EFFECT_HEAVY_CLICK, 60)

    /** 一次性震动：时长 + 强度 */
    fun oneShot(durationMs: Long, amp: Int = -1) {
        vibrate(
            VibrationEffect.createOneShot(
                durationMs.coerceIn(1, 2000),
                if (amp < 0) amplitude() else amp.coerceIn(1, 255),
            ),
        )
    }

    /** 波形震动：pattern 为 [震, 停, 震, 停…] 毫秒序列，repeat = -1 不重复 */
    fun waveform(pattern: LongArray, repeat: Int = -1) {
        if (pattern.isEmpty()) return
        val amps = IntArray(pattern.size) { i ->
            if (i % 2 == 0) amplitude() else 0
        }
        vibrate(VibrationEffect.createWaveform(pattern, amps, repeat))
    }

    /** 失败：短-长两段 */
    fun error() = waveform(longArrayOf(0, 60, 80, 160))
}
