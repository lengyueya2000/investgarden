package com.investgarden.investgarden.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 黏土风设计令牌 */
object Tokens {
    val Sm = 14.dp
    val Md = 20.dp
    val Lg = 28.dp

    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space24 = 24.dp
    val Space32 = 32.dp
}

/** 亮/暗两套配色 */
data class Palette(
    val bg: Color,
    val card: Color,
    val border: Color,
    val ink: Color,
    val mutedInk: Color,
    val primary: Color,
    val primaryOn: Color,
    val honey: Color,
    val green: Color,
    val muted: Color,
    val shadow: Color,
    val highlight: Color,
)

val LightPalette = Palette(
    bg = Color(0xFFFFFBEB),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFFAEEE1),
    ink = Color(0xFF0F172A),
    mutedInk = Color(0xFF475569),
    // 深琥珀：对 #FFFFFF ≈5.09:1、对 bg #FFFBEB ≈4.91:1，满足 13sp 文字的 4.5:1
    primary = Color(0xFFA85A00),
    primaryOn = Color(0xFFFFFFFF),
    // 亮琥珀保留作装饰色，不参与正文对比度
    honey = Color(0xFFF59E0B),
    green = Color(0xFF059669),
    muted = Color(0xFFFCF6F0),
    shadow = Color(0x73D6C7A8),
    highlight = Color(0xE6FFFFFF),
)

val DarkPalette = Palette(
    bg = Color(0xFF1F1B16),
    card = Color(0xFF2B2620),
    border = Color(0xFF3A332B),
    ink = Color(0xFFFFFBEB),
    mutedInk = Color(0xFFC9BEB0),
    primary = Color(0xFFFBBF24),
    primaryOn = Color(0xFF0F172A),
    honey = Color(0xFFF59E0B),
    green = Color(0xFF34D399),
    muted = Color(0xFF2B2620),
    shadow = Color(0x4D000000),
    highlight = Color(0x0DFFFFFF),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

// 主题感知错误色：作为本地常量，不扩展 Palette 数据类，避免影响其他调用方。
// 亮色 #B3261E 对白底 ≈6.54:1；暗色 #FFB4AB 对暗底 ≈10.08:1。
private val ErrorLight = Color(0xFFB3261E)
private val OnErrorLight = Color(0xFFFFFFFF)
private val ErrorDark = Color(0xFFFFB4AB)
private val OnErrorDark = Color(0xFF1F1B16)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(Tokens.Sm),
    medium = RoundedCornerShape(Tokens.Md),
    large = RoundedCornerShape(Tokens.Lg),
)

@Composable
fun InvestGardenTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    // 补齐 M3 组件（SnackbarHost / FilterChip 等）所需的颜色角色，
    // 全部由现有 Palette 映射，保证与黏土配色一致。
    val scheme = if (dark) darkColorScheme(
        primary = palette.primary,
        onPrimary = palette.primaryOn,
        secondary = palette.green,
        background = palette.bg,
        onBackground = palette.ink,
        surface = palette.card,
        onSurface = palette.ink,
        error = ErrorDark,
        onError = OnErrorDark,
        surfaceVariant = palette.muted,
        onSurfaceVariant = palette.mutedInk,
        outline = palette.mutedInk,
        inverseSurface = palette.ink,
        inverseOnSurface = palette.card,
        surfaceTint = palette.primary,
    ) else lightColorScheme(
        primary = palette.primary,
        onPrimary = palette.primaryOn,
        secondary = palette.green,
        background = palette.bg,
        onBackground = palette.ink,
        surface = palette.card,
        onSurface = palette.ink,
        error = ErrorLight,
        onError = OnErrorLight,
        surfaceVariant = palette.muted,
        onSurfaceVariant = palette.mutedInk,
        outline = palette.mutedInk,
        inverseSurface = palette.ink,
        inverseOnSurface = palette.card,
        surfaceTint = palette.primary,
    )
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
