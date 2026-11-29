package com.investgarden.investgarden.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.ui.theme.LocalPalette
import com.investgarden.investgarden.ui.theme.Tokens

/** 黏土卡片：白底、3px 描边、柔和外阴影 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    corner: androidx.compose.ui.unit.Dp = Tokens.Md,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (raised) 14.dp else 8.dp,
                shape = RoundedCornerShape(corner),
                ambientColor = p.shadow,
                spotColor = p.shadow,
            )
            .clip(RoundedCornerShape(corner))
            .background(p.card)
            .border(3.dp, p.border, RoundedCornerShape(corner)),
        content = content,
    )
}

/** 黏土主按钮：按下缩放 0.96，不位移布局 */
@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(200),
        label = "press",
    )
    val bg = if (enabled) p.primary else p.mutedInk.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(10.dp, RoundedCornerShape(Tokens.Md), ambientColor = p.shadow, spotColor = p.shadow)
            .clip(RoundedCornerShape(Tokens.Md))
            .background(bg)
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = {
                        if (enabled) {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        }
                    },
                    onTap = { if (enabled) onClick() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = p.primaryOn, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** 胶囊信息 chip */
@Composable
fun ClayChip(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val p = LocalPalette.current
    val c = tint ?: p.primary
    Box(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(50), ambientColor = p.shadow, spotColor = p.shadow)
            .clip(RoundedCornerShape(50))
            .background(p.card)
            .border(2.dp, p.border, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = c, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** 一个简单的黏土风格开关行 */
@Composable
fun ClayToggleRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.Sm))
            .background(p.card)
            .border(2.dp, p.border, RoundedCornerShape(Tokens.Sm))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = p.primaryOn,
                checkedTrackColor = p.primary,
                uncheckedTrackColor = p.muted,
            ),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(label, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
