package com.tuxungo.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * M3E 的形状与字阶档（Beta 样板＋TuxunQR 已跑通的组合）：
 * 形状只用 shapes token，UI 代码里不手写 dp 圆角；字阶强调加粗，
 * 大标题用它，小字保持默认。
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(36.dp),
    extraExtraLarge = RoundedCornerShape(44.dp),
)

val ExpressiveTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp)
)

/**
 * 一块内容的交错入场（TuxunQR v1.0.279 后的定版写法）：淡入＋短上浮，
 * 300ms，每块多等 60ms，首页出现时跑一次。只动绘制不改布局——
 * 用 AnimatedVisibility 的旧版会在状态变化后把块压成零高（.274 的教训），
 * 这一版布局永远满尺寸，最多只是再淡入一次，绝不会塌掉。
 */
@Composable
fun M3eEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        // Box 会把多个子项叠在同一位置上（2.94.0 把整组包进来后，
        // 设置页的标题/说明/开关全叠在一起）。子项改由 Column 竖排，
        // 整块仍一起淡入上浮；单子项的调用点布局不变。
        Column {
            content()
        }
    }
}

/**
 * 大卡与主按钮的按压反馈（TuxunQR v1.0.266，Beta 样板）：按下去缩到
 * 0.97，配 expressive 弹簧，松手弹回；官方涟漪照旧在下面。
 */
@Composable
fun rememberExpressivePressScale(
    interactionSource: MutableInteractionSource
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "expressivePressScale"
    )
    return scale
}
