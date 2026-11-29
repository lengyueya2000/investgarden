package com.investgarden.investgarden.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.sin

/** 宠物狗心情 */
enum class DogMood { Hungry, Content, Happy }

/**
 * 黏土小狗：从 Flutter 版 _DogPainter 逐笔移植。
 * 200 单位坐标系，居中绘制，带描边/阴影/垂耳/腮红/眯眼笑/舌头，原地摇尾不跳跃。
 */
@Composable
fun PetDog(
    modifier: Modifier = Modifier,
    mood: DogMood = DogMood.Content,
    animate: Boolean = true,
    dark: Boolean = false,
) {
    val infinite = rememberInfiniteTransition(label = "tail")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "t",
    )
    val phase = if (animate) t else 0f
    val amplitude = if (mood == DogMood.Happy) 0.55f else 0.35f
    val tailSwing = (sin(phase * 2f * Math.PI.toFloat()) * amplitude).toFloat()

    Canvas(modifier = modifier) {
        drawDog(this, mood, tailSwing, dark)
    }
}

private fun drawDog(scope: DrawScope, mood: DogMood, tailSwing: Float, dark: Boolean) {
    scope.apply {
        val u = minOf(size.width, size.height) / 200f
        val coat = if (dark) Color(0xFFE8B96A) else Color(0xFFD9A441)
        val lightCoat = Color(0xFFF6D9A0)
        val earColor = Color(0xFFB87C2E)
        val ink = Color(0xFF4A3320)
        val outline = if (dark) Color(0xFF3A332B) else Color(0xFF8A5E22)

        fun clayShape(path: Path, color: Color) {
            translate(0f, 2f * u) { drawPath(path, Color(0x33000000)) }
            drawPath(path, color)
            drawPath(path, outline, style = Stroke(width = 4f * u))
        }

        // Flutter 的 Rect.fromCenter(center, width, height) ——这里 cx/cy 是中心点
        fun oval(cx: Float, cy: Float, w: Float, h: Float): Path = Path().apply {
            addOval(Rect(Offset((cx - w / 2f) * u, (cy - h / 2f) * u), Size(w * u, h * u)))
        }

        translate(size.width / 2f, size.height / 2f) {
            // 影子（中心 0,68）
            drawOval(
                color = Color(0x1F000000),
                topLeft = Offset(-48f * u, 59f * u),
                size = Size(96f * u, 18f * u),
            )

            // 尾巴（stroke，圆角）
            val tail = Path().apply {
                moveTo(46f * u, 20f * u)
                quadraticBezierTo(
                    78f * u, (10f + tailSwing * 30f) * u,
                    70f * u, (-20f + tailSwing * 30f) * u,
                )
            }
            drawPath(
                tail, coat,
                style = Stroke(width = 14f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )

            // 身体
            val body = Path().apply {
                moveTo(-52f * u, 60f * u)
                quadraticBezierTo(-60f * u, -8f * u, -20f * u, -18f * u)
                quadraticBezierTo(30f * u, -28f * u, 52f * u, 10f * u)
                quadraticBezierTo(66f * u, 60f * u, 30f * u, 66f * u)
                close()
            }
            clayShape(body, coat)

            // 肚皮
            val belly = Path().apply {
                moveTo(-24f * u, 58f * u)
                quadraticBezierTo(-28f * u, 14f * u, 4f * u, 10f * u)
                quadraticBezierTo(34f * u, 16f * u, 30f * u, 58f * u)
                close()
            }
            drawPath(belly, lightCoat)

            // 脚
            for (x in floatArrayOf(-30f, 22f)) clayShape(oval(x, 64f, 30f, 22f), lightCoat)

            // 头
            clayShape(oval(-6f, -44f, 88f, 80f), coat)

            // 垂耳（Flutter: 从头侧 -52 处向外下方垂到 -30）
            for (sign in floatArrayOf(-1f, 1f)) {
                val ear = Path().apply {
                    moveTo((-6f + sign * 30f) * u, -58f * u)
                    quadraticBezierTo((-6f + sign * 54f) * u, -64f * u, (-6f + sign * 46f) * u, -30f * u)
                    quadraticBezierTo((-6f + sign * 28f) * u, -34f * u, (-6f + sign * 30f) * u, -58f * u)
                    close()
                }
                clayShape(ear, earColor)
            }

            // 口鼻（浅色区）
            drawPath(oval(-6f, -30f, 44f, 30f), lightCoat)

            // 腮红（Flutter: center (-34,-38)/(22,-38), 12x8）
            for (x in floatArrayOf(-34f, 22f)) {
                drawOval(Color(0x59F4728A), topLeft = Offset((x - 6f) * u, -42f * u), size = Size(12f * u, 8f * u))
            }

            // 鼻子（Flutter: center (-6,-38), 14x10）
            drawOval(ink, topLeft = Offset(-13f * u, -43f * u), size = Size(14f * u, 10f * u))

            // 眼睛（Flutter: center (x,-52), 8xh）
            for (x in floatArrayOf(-26f, 14f)) {
                if (mood == DogMood.Happy) {
                    val arc = Path().apply {
                        moveTo((x - 7f) * u, -52f * u)
                        quadraticBezierTo(x * u, -60f * u, (x + 7f) * u, -52f * u)
                    }
                    drawPath(arc, ink, style = Stroke(width = 3f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                } else {
                    val h = if (mood == DogMood.Hungry) 6f else 9f
                    drawOval(ink, topLeft = Offset((x - 4f) * u, (-52f - h / 2f) * u), size = Size(8f * u, h * u))
                }
            }

            // 嘴巴
            val mouth = Path().apply {
                moveTo(-6f * u, -32f * u)
                lineTo(-6f * u, -26f * u)
                quadraticBezierTo(-14f * u, -18f * u, -20f * u, -24f * u)
            }
            val mouth2 = Path().apply {
                moveTo(-6f * u, -26f * u)
                quadraticBezierTo(2f * u, -18f * u, 8f * u, -24f * u)
            }
            drawPath(mouth, ink, style = Stroke(width = 2.5f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawPath(mouth2, ink, style = Stroke(width = 2.5f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))

            // 舌头（开心时）
            if (mood == DogMood.Happy) {
                drawRoundRect(
                    color = Color(0xFFF4728A),
                    topLeft = Offset(-12f * u, -25f * u),
                    size = Size(12f * u, 10f * u),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f * u),
                )
            }
        }
    }
}
