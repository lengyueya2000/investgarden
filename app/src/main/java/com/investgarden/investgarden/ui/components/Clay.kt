package com.investgarden.investgarden.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.ui.theme.LocalPalette
import com.investgarden.investgarden.ui.theme.Tokens

/** 黏土卡片：白底、3px 描边、柔和外阴影 */
@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    corner: Dp = Tokens.Md,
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

/** 黏土主按钮：可带图标、自定义背景，按下缩放 0.96 */
@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    background: Color? = null,
) {
    val p = LocalPalette.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(200),
        label = "press",
    )
    val bg = background ?: (if (enabled) p.primary else p.mutedInk.copy(alpha = 0.4f))
    val fg = if (background == null) p.primaryOn else Color.White
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 4.dp else 10.dp, RoundedCornerShape(Tokens.Md), ambientColor = p.shadow, spotColor = p.shadow)
            .clip(RoundedCornerShape(Tokens.Md))
            .background(bg)
            .border(3.dp, p.border, RoundedCornerShape(Tokens.Md))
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = fg, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** 胶囊信息 chip（带图标） */
@Composable
fun ClayChip(
    text: String,
    icon: ImageVector? = null,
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = c, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = c, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** 黏土开关行 */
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
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.primaryOn,
                checkedTrackColor = p.primary,
                uncheckedTrackColor = p.muted,
            ),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(label, color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** 页面标题栏：左侧装饰图标 + 居中标题 */
@Composable
fun PageTitle(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = p.green, modifier = Modifier.size(26.dp).align(Alignment.CenterStart))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
    }
}
