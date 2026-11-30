package com.investgarden.investgarden.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.investgarden.investgarden.logic.TreatCatalog
import com.investgarden.investgarden.logic.TreatCategory
import com.investgarden.investgarden.ui.theme.LocalPalette

/** 场景虚拟画幅宽高比：宽随父容器，高依比例推导，避免平板宽屏拉伸。 */
private const val SCENE_ASPECT = 360f / 260f

/** 合法表情集合（未知表情归一到 calm），提到绘制 lambda 之外避免每次重组分配。 */
private val VALID_EXPRESSIONS = setOf("calm", "drink", "eat", "wow", "sleepy")

/** 两眼相对脸中心的偏移系数（-1 / +1），复用常量避免每次绘制创建新 List。 */
private val EYE_SIDES = listOf(-1f, 1f)

/** 出现黄色四角闪光的表情（喝 / 吃 / 惊喜）。 */
private val SPARKLE_EXPRESSIONS = setOf("drink", "eat", "wow")

/**
 * 少女的日常 · 场景 Canvas（黏土风，亮/暗自适应）。
 *
 * 绘制房间（墙/地板/窗+太阳/置物架/地毯/桌子/盆栽）、黑长直+蝴蝶结的 Q 版少女，
 * 并按 [expression] 绘制 5 种表情；桌面上最多摆放 4 件今日吃喝过的食品图标。
 *
 * @param expression 取值 calm / drink / eat / wow / sleepy（来自 GirlRules 或 UI 的 wow）。
 * @param todayItems 今日已吃喝的 treat id 列表；按 TreatCatalog.byId 的 category 决定杯/盘形态。
 */
@Composable
fun GirlCanvas(
    expression: String,
    todayItems: List<String>,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    // 以调色板背景色识别亮/暗主题，场景颜色据此切换。
    val light = p.bg == Color(0xFFFFFBEB)
    val c = if (light) LightScene else DarkScene
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SCENE_ASPECT)
    ) {
        val w = size.width
        val h = size.height
        drawRoom(w, h, c)
        drawTableAndItems(w, h, todayItems, c)
        drawGirl(w, h, expression, c)
    }
}

/* ------------------------------------------------------------------ 配色 */

private data class SceneColors(
    val wall: Color,
    val floor: Color,
    val windowFrame: Color,
    val windowPane: Color,
    val sun: Color,
    val shelf: Color,
    val bookPurple: Color,
    val bookPink: Color,
    val bookMint: Color,
    val rug: Color,
    val tableTop: Color,
    val tableShade: Color,
    val tableLeg: Color,
    val pot: Color,
    val leaf: Color,
    val leafDark: Color,
    val hair: Color,
    val hairShine: Color,
    val skin: Color,
    val blush: Color,
    val nose: Color,
    val dress: Color,
    val dressShade: Color,
    val collar: Color,
    val iris: Color,
    val brow: Color,
    val mouth: Color,
    val mouthFill: Color,
    val bow: Color,
    val bowCenter: Color,
    val cupGlass: Color,
    val cupLid: Color,
    val straw: Color,
    val pearl: Color,
    val plate: Color,
) {
    /** 书架上三本书的颜色，随场景实例在顶层创建一次，避免每次绘制重新分配 List。 */
    val bookColors: List<Color> = listOf(bookPurple, bookPink, bookMint)
}

private val LightScene = SceneColors(
    wall = Color(0xFFFDE9E7),
    floor = Color(0xFFF3DACB),
    windowFrame = Color(0xFFEAD9D4),
    windowPane = Color(0xFFBFE1F2),
    sun = Color(0xFFF7C873),
    shelf = Color(0xFFD9A566),
    bookPurple = Color(0xFFE3D7F5),
    bookPink = Color(0xFFF49AC2),
    bookMint = Color(0xFFB9ECC4),
    rug = Color(0xFFF6B9C4),
    tableTop = Color(0xFFDFAC70),
    tableShade = Color(0xFFC48C52),
    tableLeg = Color(0xFFC48C52),
    pot = Color(0xFFF49AC2),
    leaf = Color(0xFF9BDCA8),
    leafDark = Color(0xFF74BC86),
    hair = Color(0xFF4A372F),
    hairShine = Color(0xFF6E5346),
    skin = Color(0xFFFFE2D0),
    blush = Color(0xFFF49AC2),
    nose = Color(0xFFD9A08A),
    dress = Color(0xFFF49AC2),
    dressShade = Color(0xFFE279AC),
    collar = Color(0xFFFFD6E4),
    iris = Color(0xFF3A2A24),
    brow = Color(0xFF4A372F),
    mouth = Color(0xFFB45766),
    mouthFill = Color(0xFFD2657A),
    bow = Color(0xFFEC4899),
    bowCenter = Color(0xFFFFF3E0),
    cupGlass = Color(0x66FFFFFF),
    cupLid = Color(0xFFFFFFFF),
    straw = Color(0xFFEC4899),
    pearl = Color(0xFF6B4A38),
    plate = Color(0xAAFFFFFF),
)

private val DarkScene = SceneColors(
    wall = Color(0xFF4A3A40),
    floor = Color(0xFF332A26),
    windowFrame = Color(0xFF6A5A60),
    windowPane = Color(0xFF2E5161),
    sun = Color(0xFFF7C873),
    shelf = Color(0xFF8A6841),
    bookPurple = Color(0xFFCBBDEB),
    bookPink = Color(0xFFE88FB4),
    bookMint = Color(0xFFA6DBB0),
    rug = Color(0xFF7A4854),
    tableTop = Color(0xFFA67A4E),
    tableShade = Color(0xFF7A5734),
    tableLeg = Color(0xFF7A5734),
    pot = Color(0xFFD47BA0),
    leaf = Color(0xFF7FC68E),
    leafDark = Color(0xFF5FA36B),
    hair = Color(0xFF2A1E1A),
    hairShine = Color(0xFF4A372F),
    skin = Color(0xFFFFE2D0),
    blush = Color(0xFFEC7FA8),
    nose = Color(0xFFC98B76),
    dress = Color(0xFFEC4899),
    dressShade = Color(0xFFC33C7D),
    collar = Color(0xFFF7C0D2),
    iris = Color(0xFF2A1E1A),
    brow = Color(0xFF2A1E1A),
    mouth = Color(0xFFA84757),
    mouthFill = Color(0xFFC2566B),
    bow = Color(0xFFEC4899),
    bowCenter = Color(0xFFFFF3E0),
    cupGlass = Color(0x55FFFFFF),
    cupLid = Color(0xFFEAD9D4),
    straw = Color(0xFFF499BE),
    pearl = Color(0xFF4A3426),
    plate = Color(0x88FFFFFF),
)

/* ------------------------------------------------------------------ 房间 */

private fun DrawScope.drawRoom(w: Float, h: Float, c: SceneColors) {
    val floorY = h * 0.70f
    // 墙 + 地板
    drawRect(c.wall, Offset.Zero, Size(w, floorY))
    drawRect(c.floor, Offset(0f, floorY), Size(w, h - floorY))

    drawWindow(w, h, c)
    drawShelf(w, h, c)
    // 地毯（在桌子之前，桌腿压在地毯之上更有层次）
    drawOval(c.rug, Offset(w * 0.36f, h * 0.74f), Size(w * 0.44f, h * 0.16f))
    drawPlant(w, h, c)
}

private fun DrawScope.drawWindow(w: Float, h: Float, c: SceneColors) {
    val x = w * 0.07f
    val y = h * 0.10f
    val ww = w * 0.20f
    val wh = h * 0.25f
    val inset = h * 0.012f
    // 外框（黏土圆角）+ 内蓝玻璃
    drawRoundRect(c.windowFrame, Offset(x, y), Size(ww, wh), CornerRadius(h * 0.03f))
    drawRoundRect(
        c.windowPane,
        Offset(x + inset, y + inset),
        Size(ww - 2 * inset, wh - 2 * inset),
        CornerRadius(h * 0.02f),
    )
    // 十字窗棂
    val midX = x + ww / 2f
    val midY = y + wh / 2f
    drawLine(c.windowFrame, Offset(midX, y + inset), Offset(midX, y + wh - inset), h * 0.012f)
    drawLine(c.windowFrame, Offset(x + inset, midY), Offset(x + ww - inset, midY), h * 0.012f)
    // 右上格的小太阳
    drawCircle(c.sun, h * 0.028f, Offset(x + ww * 0.73f, y + wh * 0.27f))
}

private fun DrawScope.drawShelf(w: Float, h: Float, c: SceneColors) {
    val sx = w * 0.42f
    val sw = w * 0.24f
    val sy = h * 0.185f
    // 三本彩色小书（紫色 / 粉色 / 薄荷）立在架子上方
    val bw = w * 0.032f
    val bh = h * 0.075f
    c.bookColors.forEachIndexed { i, bc ->
        drawRoundRect(
            bc,
            Offset(sx + sw * 0.12f + i * (bw + h * 0.012f), sy - bh),
            Size(bw, bh),
            CornerRadius(h * 0.008f),
        )
    }
    // 置物架横板（底部加深一层，双层阴影感）
    drawRoundRect(c.tableShade, Offset(sx, sy + h * 0.008f), Size(sw, h * 0.02f), CornerRadius(h * 0.01f))
    drawRoundRect(c.shelf, Offset(sx, sy), Size(sw, h * 0.02f), CornerRadius(h * 0.01f))
}

private fun DrawScope.drawPlant(w: Float, h: Float, c: SceneColors) {
    val px = w * 0.90f
    val py = h * 0.62f
    // 薄荷叶（三片，略微倾斜）
    drawOval(c.leaf, Offset(px - w * 0.030f, py - h * 0.13f), Size(w * 0.030f, h * 0.11f))
    drawOval(c.leafDark, Offset(px + w * 0.006f, py - h * 0.17f), Size(w * 0.028f, h * 0.13f))
    drawOval(c.leaf, Offset(px + w * 0.028f, py - h * 0.12f), Size(w * 0.026f, h * 0.09f))
    // 粉色花盆
    drawRoundRect(c.pot, Offset(px - w * 0.035f, py), Size(w * 0.07f, h * 0.09f), CornerRadius(h * 0.012f))
}

/* -------------------------------------------------------------- 桌子与食品 */

private fun DrawScope.drawTableAndItems(
    w: Float,
    h: Float,
    todayItems: List<String>,
    c: SceneColors,
) {
    val tx = w * 0.44f
    val tw = w * 0.48f
    val ty = h * 0.46f
    val th = h * 0.035f
    // 桌板下方的阴影层 + 桌板（黏土双层质感）
    drawRoundRect(c.tableShade, Offset(tx + h * 0.01f, ty + th * 0.5f), Size(tw, th), CornerRadius(h * 0.015f))
    drawRoundRect(c.tableTop, Offset(tx, ty), Size(tw, th), CornerRadius(h * 0.015f))
    // 两条桌腿
    val legW = w * 0.022f
    val legTop = ty + th
    val legBot = h * 0.70f
    drawRoundRect(
        c.tableLeg,
        Offset(tx + tw * 0.06f, legTop),
        Size(legW, legBot - legTop),
        CornerRadius(h * 0.01f),
    )
    drawRoundRect(
        c.tableLeg,
        Offset(tx + tw * 0.86f, legTop),
        Size(legW, legBot - legTop),
        CornerRadius(h * 0.01f),
    )

    // 今日吃喝：最多 4 件，均匀摆在桌面上（底边贴桌板）
    val items = todayItems.take(4)
    if (items.isEmpty()) return
    val startX = w * 0.51f
    val endX = w * 0.86f
    val iconSize = h * 0.15f
    items.forEachIndexed { i, id ->
        val cx = if (items.size == 1) {
            (startX + endX) / 2f
        } else {
            startX + (endX - startX) * i / (items.size - 1)
        }
        drawTreatIcon(id, cx, ty, iconSize, c)
    }
}

/* ------------------------------------------------------------------ 少女 */

private fun DrawScope.drawGirl(w: Float, h: Float, expression: String, c: SceneColors) {
    // 未知表情统一归一到 calm：否则眼睛会走 else（困倦）分支而嘴巴走 else（calm）分支，
    // 产生"困倦眼 + 微笑嘴"的混合表情。对外仍保留 expression 参数名（Task 5 按名调用）。
    val expr = if (expression in VALID_EXPRESSIONS) expression else "calm"
    val gx = w * 0.28f
    val floorY = h * 0.70f

    // ---- 身体（粉裙），先画在头发/脸之下 ----
    val bodyTop = h * 0.53f
    val topHalf = w * 0.085f
    val botHalf = w * 0.15f
    val dressPath = Path().apply {
        moveTo(gx - topHalf, bodyTop)
        lineTo(gx + topHalf, bodyTop)
        quadraticTo(gx + botHalf, floorY - h * 0.03f, gx + botHalf, floorY)
        lineTo(gx - botHalf, floorY)
        quadraticTo(gx - botHalf, floorY - h * 0.03f, gx - topHalf, bodyTop)
        close()
    }
    drawPath(dressPath, c.dressShade)
    // 稍小的上层裙身，形成双层阴影
    val dressPath2 = Path().apply {
        moveTo(gx - topHalf * 0.92f, bodyTop)
        lineTo(gx + topHalf * 0.92f, bodyTop)
        quadraticTo(gx + botHalf * 0.94f, floorY - h * 0.03f, gx + botHalf * 0.94f, floorY)
        lineTo(gx - botHalf * 0.94f, floorY)
        quadraticTo(gx - botHalf * 0.94f, floorY - h * 0.03f, gx - topHalf * 0.92f, bodyTop)
        close()
    }
    drawPath(dressPath2, c.dress)

    // ---- 头发后层（长直到肩）----
    val topHair = h * 0.245f
    val hairHalf = w * 0.115f
    val hairWidth = hairHalf * 2f
    drawRoundRect(
        c.hair,
        Offset(gx - hairHalf, topHair),
        Size(hairWidth, floorY - topHair),
        CornerRadius(w * 0.09f),
    )
    // 发丝高光
    drawOval(
        c.hairShine,
        Offset(gx - hairHalf * 0.78f, topHair + h * 0.04f),
        Size(w * 0.045f, h * 0.11f),
    )

    // ---- 脸部 ----
    val faceCy = h * 0.405f
    val faceW = w * 0.165f
    val faceH = h * 0.205f
    drawOval(c.skin, Offset(gx - faceW / 2f, faceCy - faceH / 2f), Size(faceW, faceH))

    // 领口弧形：必须画在不透明的后发与脸之后，否则会被长发完全遮住。
    drawArc(
        c.collar,
        18f,
        144f,
        false,
        Offset(gx - w * 0.05f, bodyTop - h * 0.035f),
        Size(w * 0.10f, h * 0.085f),
        style = Stroke(width = h * 0.022f),
    )

    // 两侧发束（遮住脸颊边缘）
    drawRoundRect(
        c.hair,
        Offset(gx - faceW * 0.56f, faceCy - faceH * 0.32f),
        Size(w * 0.038f, h * 0.17f),
        CornerRadius(h * 0.019f),
    )
    drawRoundRect(
        c.hair,
        Offset(gx + faceW * 0.46f, faceCy - faceH * 0.32f),
        Size(w * 0.038f, h * 0.17f),
        CornerRadius(h * 0.019f),
    )

    // 刘海：大片椭圆 + 中间一缕尖发
    drawOval(
        c.hair,
        Offset(gx - faceW * 0.52f, faceCy - faceH * 0.60f),
        Size(faceW * 1.04f, faceH * 0.52f),
    )
    val fringe = Path().apply {
        moveTo(gx - w * 0.032f, faceCy - faceH * 0.30f)
        quadraticTo(gx, faceCy + faceH * 0.02f, gx + w * 0.032f, faceCy - faceH * 0.30f)
        close()
    }
    drawPath(fringe, c.hair)

    // ---- 蝴蝶结（头部右上）----
    val bx = gx + faceW * 0.44f
    val by = faceCy - faceH * 0.66f
    val lobeW = w * 0.050f
    val lobeH = h * 0.055f
    drawOval(c.bow, Offset(bx - lobeW * 1.45f, by - lobeH / 2f), Size(lobeW, lobeH))
    drawOval(c.bow, Offset(bx + lobeW * 0.45f, by - lobeH / 2f), Size(lobeW, lobeH))
    drawCircle(c.bowCenter, h * 0.018f, Offset(bx, by))

    // 喝 / 吃 / 惊喜：头侧两颗小星星（蜂蜜黄四角闪光），暗色主题用同色保持可读。
    if (expr in SPARKLE_EXPRESSIONS) {
        val sparkleY = faceCy - faceH * 0.52f
        drawSparkle(Offset(gx - faceW * 0.88f, sparkleY), h * 0.030f, c.sun)
        drawSparkle(Offset(bx + lobeW * 1.75f, sparkleY - h * 0.01f), h * 0.020f, c.sun)
    }

    // ---- 五官 ----
    val eyeY = faceCy + faceH * 0.09f
    val eyeDx = faceW * 0.27f
    val ew = faceW * 0.20f
    val eh = faceH * 0.22f
    val sleepy = expr == "sleepy"
    val closedHappy = expr == "drink" || expr == "eat"
    val bigEyes = expr == "calm" || expr == "wow"
    val scaleEye = if (expr == "wow") 1.18f else 1f
    val ewS = ew * scaleEye
    val ehS = eh * scaleEye

    for (side in EYE_SIDES) {
        val ex = gx + side * eyeDx
        // 细眉
        drawLine(
            c.brow,
            Offset(ex - ewS * 0.42f, eyeY - ehS * (if (sleepy) 0.80f else 1.05f)),
            Offset(ex + ewS * 0.42f, eyeY - ehS * (if (sleepy) 1.00f else 1.12f)),
            h * 0.011f,
            StrokeCap.Round,
        )
        when {
            bigEyes -> {
                // 大眼睛：白色眼白 + 深色瞳孔 + 双高光
                drawOval(Color.White, Offset(ex - ewS / 2f, eyeY - ehS / 2f), Size(ewS, ehS))
                drawOval(
                    c.iris,
                    Offset(ex - ewS * 0.32f, eyeY - ehS * 0.08f),
                    Size(ewS * 0.64f, ehS * 0.80f),
                )
                drawCircle(Color.White, ewS * 0.17f, Offset(ex - ewS * 0.14f, eyeY - ehS * 0.20f))
                drawCircle(Color.White, ewS * 0.08f, Offset(ex + ewS * 0.16f, eyeY + ehS * 0.14f))
            }
            closedHappy -> {
                // 开心闭眼：向上弯的 ^ ^ 弧
                drawArc(
                    c.iris,
                    200f,
                    140f,
                    false,
                    Offset(ex - ewS * 0.55f, eyeY - ehS * 0.45f),
                    Size(ewS * 1.10f, ehS * 1.10f),
                    style = Stroke(width = h * 0.014f, cap = StrokeCap.Round),
                )
            }
            else -> {
                // 困倦：向下弯的弧
                drawArc(
                    c.iris,
                    20f,
                    140f,
                    false,
                    Offset(ex - ewS * 0.55f, eyeY - ehS * 0.45f),
                    Size(ewS * 1.10f, ehS * 1.10f),
                    style = Stroke(width = h * 0.014f, cap = StrokeCap.Round),
                )
            }
        }
    }

    // 腮红
    drawOval(
        c.blush.copy(alpha = 0.75f),
        Offset(gx - faceW * 0.46f, eyeY + faceH * 0.13f),
        Size(faceW * 0.16f, faceH * 0.055f),
    )
    drawOval(
        c.blush.copy(alpha = 0.75f),
        Offset(gx + faceW * 0.30f, eyeY + faceH * 0.13f),
        Size(faceW * 0.16f, faceH * 0.055f),
    )

    // 小鼻子
    drawLine(
        c.nose,
        Offset(gx - h * 0.004f, eyeY + faceH * 0.08f),
        Offset(gx + h * 0.004f, eyeY + faceH * 0.08f),
        h * 0.011f,
        StrokeCap.Round,
    )

    // 嘴巴：随表情变化
    val my = eyeY + faceH * 0.26f
    when (expr) {
        "drink" -> drawOval(
            c.mouthFill,
            Offset(gx - faceW * 0.055f, my),
            Size(faceW * 0.11f, faceH * 0.07f),
        )
        "eat" -> drawArc(
            c.mouthFill,
            10f,
            160f,
            true,
            Offset(gx - faceW * 0.09f, my - faceH * 0.05f),
            Size(faceW * 0.18f, faceH * 0.15f),
        )
        "wow" -> drawOval(
            c.mouthFill,
            Offset(gx - faceW * 0.07f, my - faceH * 0.02f),
            Size(faceW * 0.14f, faceH * 0.14f),
        )
        "sleepy" -> drawLine(
            c.mouth,
            Offset(gx - faceW * 0.055f, my + faceH * 0.02f),
            Offset(gx + faceW * 0.055f, my + faceH * 0.02f),
            h * 0.012f,
            StrokeCap.Round,
        )
        else -> drawArc( // calm：小微笑
            c.mouth,
            15f,
            150f,
            false,
            Offset(gx - faceW * 0.09f, my - faceH * 0.04f),
            Size(faceW * 0.18f, faceH * 0.11f),
            style = Stroke(width = h * 0.012f, cap = StrokeCap.Round),
        )
    }

    // 手边的饮品 / 美食（drink/eat 专属）
    when (expr) {
        "drink" -> drawCup(gx + w * 0.15f, floorY - h * 0.02f, h * 0.19f, "boba", c)
        "eat" -> drawFood(gx + w * 0.15f, floorY - h * 0.02f, h * 0.16f, "cake", c)
    }
}

/* -------------------------------------------------------------- 装饰绘制 */

/** 四角小闪光：由中心向上下左右四个尖端画出内凹的星形。 */
private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

/* -------------------------------------------------------------- 小图标绘制 */

private fun drinkColor(id: String): Color = when (id) {
    "boba" -> Color(0xFFC89B7B)
    "shake" -> Color(0xFFF2A0BE)
    "juice" -> Color(0xFFFDBA3B)
    "matcha" -> Color(0xFFA9CE86)
    "soda" -> Color(0xFFF3E3A3)
    "cocoa" -> Color(0xFF8B5A3C)
    else -> Color(0xFFE8C9A0)
}

private fun foodColor(id: String): Color = when (id) {
    "cake" -> Color(0xFFF49AC2)
    "donut" -> Color(0xFFE8A66B)
    "icecream" -> Color(0xFFF7B8C4)
    "pudding" -> Color(0xFFF7C873)
    "sandwich" -> Color(0xFFEBC98A)
    "cookie" -> Color(0xFFC98F5A)
    else -> Color(0xFFF2A65A)
}

/** 桌上/手边的 treat 图标：饮料画杯子，美食画盘子+食物。 */
private fun DrawScope.drawTreatIcon(id: String, cx: Float, baseY: Float, size: Float, c: SceneColors) {
    val category = TreatCatalog.byId(id)?.category ?: TreatCategory.FOOD
    if (category == TreatCategory.DRINK) {
        drawCup(cx, baseY, size, id, c)
    } else {
        drawFood(cx, baseY, size, id, c)
    }
}

/** 饮料杯：玻璃杯 + 液体 + 杯盖 + 吸管（boba 带珍珠）。 */
private fun DrawScope.drawCup(cx: Float, baseY: Float, size: Float, id: String, c: SceneColors) {
    val cw = size * 0.52f
    val ch = size
    val left = cx - cw / 2f
    val top = baseY - ch
    // 玻璃杯
    drawRoundRect(c.cupGlass, Offset(left, top), Size(cw, ch), CornerRadius(size * 0.10f))
    // 液体
    drawRoundRect(
        drinkColor(id),
        Offset(left + size * 0.05f, top + ch * 0.28f),
        Size(cw - size * 0.10f, ch * 0.66f),
        CornerRadius(size * 0.06f),
    )
    // 珍珠
    if (id == "boba") {
        val pr = size * 0.065f
        drawCircle(c.pearl, pr, Offset(cx - cw * 0.22f, baseY - ch * 0.16f))
        drawCircle(c.pearl, pr, Offset(cx + cw * 0.05f, baseY - ch * 0.13f))
        drawCircle(c.pearl, pr, Offset(cx + cw * 0.26f, baseY - ch * 0.18f))
        drawCircle(c.pearl, pr, Offset(cx - cw * 0.04f, baseY - ch * 0.32f))
    }
    // 杯盖 + 吸管
    drawRoundRect(
        c.cupLid,
        Offset(cx - cw * 0.60f, top - size * 0.04f),
        Size(cw * 1.20f, size * 0.09f),
        CornerRadius(size * 0.045f),
    )
    drawLine(
        c.straw,
        Offset(cx + size * 0.06f, top - size * 0.22f),
        Offset(cx + size * 0.06f, top + ch * 0.34f),
        size * 0.10f,
        StrokeCap.Round,
    )
}

/** 美食：椭圆小盘 + 按 id 着色/变形的甜点。 */
private fun DrawScope.drawFood(cx: Float, baseY: Float, size: Float, id: String, c: SceneColors) {
    val color = foodColor(id)
    // 盘子
    drawOval(c.plate, Offset(cx - size * 0.62f, baseY - size * 0.16f), Size(size * 1.24f, size * 0.22f))
    when (id) {
        "donut" -> {
            drawCircle(color, size * 0.34f, Offset(cx, baseY - size * 0.42f))
            // 甜甜圈悬在墙前：洞要透出墙色，不是地板色。
            drawCircle(c.wall, size * 0.13f, Offset(cx, baseY - size * 0.42f))
        }
        "icecream" -> {
            val cone = Path().apply {
                moveTo(cx - size * 0.22f, baseY - size * 0.40f)
                lineTo(cx + size * 0.22f, baseY - size * 0.40f)
                lineTo(cx, baseY - size * 0.02f)
                close()
            }
            drawPath(cone, Color(0xFFE8C07A))
            drawCircle(color, size * 0.28f, Offset(cx, baseY - size * 0.50f))
        }
        "cookie" -> {
            drawCircle(color, size * 0.34f, Offset(cx, baseY - size * 0.38f))
            val dot = c.pearl
            drawCircle(dot, size * 0.05f, Offset(cx - size * 0.12f, baseY - size * 0.46f))
            drawCircle(dot, size * 0.05f, Offset(cx + size * 0.13f, baseY - size * 0.40f))
            drawCircle(dot, size * 0.05f, Offset(cx, baseY - size * 0.26f))
        }
        "cake", "sandwich" -> {
            val wedge = Path().apply {
                moveTo(cx - size * 0.36f, baseY - size * 0.10f)
                lineTo(cx + size * 0.36f, baseY - size * 0.10f)
                lineTo(cx, baseY - size * 0.78f)
                close()
            }
            drawPath(wedge, color)
            if (id == "cake") {
                drawCircle(c.bow, size * 0.09f, Offset(cx, baseY - size * 0.70f))
            }
        }
        else -> { // pudding / 通用：梯形布丁 + 焦糖顶
            val pudding = Path().apply {
                moveTo(cx - size * 0.30f, baseY - size * 0.10f)
                lineTo(cx + size * 0.30f, baseY - size * 0.10f)
                lineTo(cx + size * 0.22f, baseY - size * 0.62f)
                lineTo(cx - size * 0.22f, baseY - size * 0.62f)
                close()
            }
            drawPath(pudding, color)
            drawRoundRect(
                c.mouthFill,
                Offset(cx - size * 0.24f, baseY - size * 0.70f),
                Size(size * 0.48f, size * 0.12f),
                CornerRadius(size * 0.06f),
            )
        }
    }
}
