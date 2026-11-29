package com.investgarden.investgarden.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin

/** 手绘小狗，尾巴用 sin 摆动（不跳跃） */
@Composable
fun PetDog(
    modifier: Modifier = Modifier,
    happy: Boolean = false,
    tailWag: Boolean = true,
) {
    val infinite = rememberInfiniteTransition(label = "tail")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val amplitude = if (happy) 0.55f else 0.35f
    val wag = if (tailWag) sin(phase * 2f * Math.PI.toFloat()) * amplitude else 0f

    Canvas(modifier = modifier) {
        drawDog(this, wag, happy)
    }
}

private fun drawDog(scope: DrawScope, wag: Float, happy: Boolean) {
    scope.apply {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val bodyY = h * 0.72f

        val fur = Color(0xFFD9A441)
        val furDark = Color(0xFFB97C2B)
        val furLight = Color(0xFFF1CE8A)
        val ink = Color(0xFF4A3116)
        val nose = Color(0xFF3A2410)
        val blush = Color(0xFFF2A9A0)

        // 影子
        drawOval(color = Color(0x1A000000), topLeft = Offset(cx - w * 0.26f, h * 0.9f), size = Size(w * 0.52f, h * 0.06f))

        // 尾巴（绕根部旋转摆动）
        val tailBase = Offset(cx + w * 0.18f, bodyY - h * 0.06f)
        rotate(degrees = wag * 35f, pivot = tailBase) {
            val tp = Path().apply {
                moveTo(tailBase.x, tailBase.y)
                quadraticBezierTo(cx + w * 0.36f, bodyY - h * 0.22f, cx + w * 0.30f, bodyY - h * 0.34f)
                quadraticBezierTo(cx + w * 0.42f, bodyY - h * 0.30f, cx + w * 0.38f, bodyY - h * 0.16f)
                quadraticBezierTo(cx + w * 0.33f, bodyY - h * 0.06f, tailBase.x, tailBase.y)
                close()
            }
            drawPath(tp, furDark)
        }

        // 身体
        drawOval(color = fur, topLeft = Offset(cx - w * 0.22f, bodyY - h * 0.16f), size = Size(w * 0.44f, h * 0.34f))
        // 肚子浅色
        drawOval(color = furLight, topLeft = Offset(cx - w * 0.13f, bodyY + h * 0.02f), size = Size(w * 0.26f, h * 0.14f))

        // 前爪
        drawOval(color = furLight, topLeft = Offset(cx - w * 0.16f, h * 0.86f), size = Size(w * 0.13f, h * 0.08f))
        drawOval(color = furLight, topLeft = Offset(cx + w * 0.03f, h * 0.86f), size = Size(w * 0.13f, h * 0.08f))

        // 耳朵（垂耳）
        drawOval(color = furDark, topLeft = Offset(cx - w * 0.31f, h * 0.30f), size = Size(w * 0.18f, h * 0.30f))
        drawOval(color = furDark, topLeft = Offset(cx + w * 0.13f, h * 0.30f), size = Size(w * 0.18f, h * 0.30f))

        // 头
        drawOval(color = fur, topLeft = Offset(cx - w * 0.24f, h * 0.20f), size = Size(w * 0.48f, h * 0.44f))
        // 脸部浅色区
        drawOval(color = furLight, topLeft = Offset(cx - w * 0.15f, h * 0.36f), size = Size(w * 0.30f, h * 0.24f))

        // 腮红
        drawOval(color = blush, topLeft = Offset(cx - w * 0.18f, h * 0.42f), size = Size(w * 0.09f, h * 0.05f))
        drawOval(color = blush, topLeft = Offset(cx + w * 0.09f, h * 0.42f), size = Size(w * 0.09f, h * 0.05f))

        // 眼睛：开心时眯成弯月，否则圆点
        if (happy) {
            drawArc(color = ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(cx - w * 0.14f, h * 0.36f), size = Size(w * 0.10f, h * 0.06f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
            drawArc(color = ink, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(cx + w * 0.04f, h * 0.36f), size = Size(w * 0.10f, h * 0.06f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
        } else {
            drawCircle(color = ink, radius = w * 0.022f, center = Offset(cx - w * 0.09f, h * 0.40f))
            drawCircle(color = ink, radius = w * 0.022f, center = Offset(cx + w * 0.09f, h * 0.40f))
        }

        // 鼻子
        drawOval(color = nose, topLeft = Offset(cx - w * 0.035f, h * 0.47f), size = Size(w * 0.07f, h * 0.045f))
        // 嘴
        val mouth = Path().apply {
            moveTo(cx, h * 0.515f)
            quadraticBezierTo(cx - w * 0.03f, h * 0.55f, cx - w * 0.06f, h * 0.52f)
            moveTo(cx, h * 0.515f)
            quadraticBezierTo(cx + w * 0.03f, h * 0.55f, cx + w * 0.06f, h * 0.52f)
        }
        drawPath(mouth, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
        if (happy) {
            // 吐舌
            drawOval(color = Color(0xFFEF8B92), topLeft = Offset(cx - w * 0.025f, h * 0.53f), size = Size(w * 0.05f, h * 0.05f))
        }
    }
}
