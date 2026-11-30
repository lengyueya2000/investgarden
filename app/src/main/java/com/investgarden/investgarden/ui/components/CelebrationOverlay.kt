package com.investgarden.investgarden.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.RecordResult
import com.investgarden.investgarden.ui.theme.LocalPalette
import com.investgarden.investgarden.ui.theme.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 完成记录后的庆祝覆盖层：飘字 + 光晕 + 温暖文案 */
@Composable
fun CelebrationOverlay(
    result: RecordResult,
    onDismiss: () -> Unit,
    soundOn: Boolean = false,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    // 自动关闭、点击与返回键可能同时触发，只消费第一次
    var dismissed by remember { mutableStateOf(false) }
    fun dismissOnce() {
        if (!dismissed) {
            dismissed = true
            onDismiss()
        }
    }

    BackHandler(enabled = true) { dismissOnce() }

    // 卡片入场
    val cardAnim = remember { Animatable(0f) }
    // 光晕
    val haloAnim = remember { Animatable(0f) }
    // 三个飘字 alpha / offset
    val floats = List(3) { remember { Animatable(0f) } }

    LaunchedEffect(Unit) {
        if (soundOn) {
            @Suppress("DEPRECATION")
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vibrator != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(60)
                    }
                }
            } catch (_: Throwable) {
                // 设备不支持震动时不影响庆祝动画
            }
        }
        launch { cardAnim.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        if (result.leveledUp) {
            launch { haloAnim.animateTo(1f, tween(700)); haloAnim.animateTo(0f, tween(500)) }
        }
        floats.forEachIndexed { i, a ->
            launch {
                delay((i * 90).toLong())
                a.animateTo(1f, tween(400))
            }
        }
        delay(1800)
        dismissOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissOnce() },
            )
            .background(Color(0x990F172A))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 升级光晕
        if (result.leveledUp) {
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .scale(0.6f + haloAnim.value * 0.8f)
                    .alpha(haloAnim.value * 0.5f)
                    .clip(RoundedCornerShape(50))
                    .background(p.honey),
            )
        }

        Column(
            modifier = Modifier
                .scale(0.85f + cardAnim.value * 0.15f)
                .alpha(cardAnim.value)
                .clip(RoundedCornerShape(Tokens.Md))
                .background(p.card)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 飘字区
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FloatLine("+${result.expGained} 经验", p.primary, floats[0].value)
                FloatLine("+${result.coinsGained} 金币", p.green, floats[1].value)
                FloatLine("连续 ${result.streak} 天", Color(0xFFEA580C), floats[2].value)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (result.todayCount > 1) "第 ${result.todayCount} 次记录完成！" else "今日记录完成！",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = p.ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                result.message,
                fontSize = 13.sp,
                color = p.mutedInk,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )
            if (result.leveledUp) {
                Spacer(Modifier.height(8.dp))
                Text("升级啦！Lv.${result.newLevel}", color = p.honey, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun FloatLine(text: String, color: Color, alpha: Float) {
    Text(
        text,
        color = color,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.alpha(alpha).graphicsLayer { translationY = -12f * alpha },
    )
}
