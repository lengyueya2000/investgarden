package com.investgarden.investgarden.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.ui.theme.LocalPalette

/** 房间场景：墙面/地板/窗户/桌子底图 + 已摆放家具（Canvas 自绘） */
@Composable
fun RoomCanvas(
    layout: Map<String, String>,
    selectedSlot: String?,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        val w = size.width
        val h = size.height
        // 背景：上半墙面 + 下半地板（用调色板背景色区分亮/暗模式）
        val light = p.bg == Color(0xFFFFFBEB)
        drawRect(
            color = if (light) Color(0xFFFFF3CF) else Color(0xFF3A3021),
            topLeft = Offset.Zero,
            size = Size(w, h * 0.72f),
        )
        drawRect(
            color = if (light) Color(0xFFE8C9A0) else Color(0xFF2B2620),
            topLeft = Offset(0f, h * 0.72f),
            size = Size(w, h * 0.28f),
        )
        // 窗户（左上）
        drawRect(
            color = Color(0xFFBFD8E8),
            topLeft = Offset(w * 0.08f, h * 0.12f),
            size = Size(w * 0.22f, h * 0.26f),
        )
        // 桌子（右下）
        drawRect(
            color = Color(0xFFB4794E),
            topLeft = Offset(w * 0.62f, h * 0.52f),
            size = Size(w * 0.3f, h * 0.06f),
        )
        drawRect(
            color = Color(0xFF9C6842),
            topLeft = Offset(w * 0.64f, h * 0.58f),
            size = Size(w * 0.026f, h * 0.16f),
        )
        drawRect(
            color = Color(0xFF9C6842),
            topLeft = Offset(w * 0.85f, h * 0.58f),
            size = Size(w * 0.026f, h * 0.16f),
        )

        // 摆位
        val positions = slotPositions(w, h)
        RoomCatalog.slots.forEach { slot ->
            val pos = positions.getValue(slot.id)
            val furnitureId = layout[slot.id]
            val isSelected = slot.id == selectedSlot
            // 摆位底板（虚化提示）
            drawCircle(
                color = if (isSelected) p.primary.copy(alpha = 0.45f) else Color(0x22000000),
                radius = if (furnitureId == null) 26f else 30f,
                center = pos,
            )
            if (furnitureId != null) drawFurniture(this, furnitureId, pos, p.primary)
        }
    }
}

/** 摆位坐标，RoomCanvas 绘制与 RoomPage 点击检测共用，确保一致 */
fun slotPositions(w: Float, h: Float): Map<String, Offset> = mapOf(
    "floor_1" to Offset(w * 0.16f, h * 0.80f),
    "floor_2" to Offset(w * 0.38f, h * 0.80f),
    "floor_3" to Offset(w * 0.60f, h * 0.80f),
    "floor_4" to Offset(w * 0.84f, h * 0.80f),
    "wall_1" to Offset(w * 0.20f, h * 0.30f),
    "wall_2" to Offset(w * 0.50f, h * 0.30f),
    "wall_3" to Offset(w * 0.80f, h * 0.30f),
    "desk_1" to Offset(w * 0.68f, h * 0.49f),
    "desk_2" to Offset(w * 0.84f, h * 0.49f),
)

private fun drawFurniture(scope: DrawScope, id: String, center: Offset, accent: Color) {
    with(scope) {
        when (id) {
            "rug" -> drawOval(
                Color(0xFFF2A65A),
                topLeft = Offset(center.x - 44f, center.y - 14f),
                size = Size(88f, 28f),
            )
            "sofa" -> {
                drawRoundRect(
                    Color(0xFF8FB996),
                    topLeft = Offset(center.x - 48f, center.y - 26f),
                    size = Size(96f, 46f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                )
                drawRoundRect(
                    Color(0xFF79A882),
                    topLeft = Offset(center.x - 48f, center.y - 8f),
                    size = Size(96f, 28f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                )
            }
            "bookshelf" -> {
                drawRect(
                    Color(0xFFB4794E),
                    topLeft = Offset(center.x - 30f, center.y - 52f),
                    size = Size(60f, 84f),
                )
                drawLine(
                    Color(0xFF8C5A38),
                    start = Offset(center.x - 30f, center.y - 26f),
                    end = Offset(center.x + 30f, center.y - 26f),
                    strokeWidth = 3f,
                )
                drawLine(
                    Color(0xFF8C5A38),
                    start = Offset(center.x - 30f, center.y),
                    end = Offset(center.x + 30f, center.y),
                    strokeWidth = 3f,
                )
            }
            "plant_tall" -> {
                drawRect(
                    Color(0xFFC97B5A),
                    topLeft = Offset(center.x - 14f, center.y - 6f),
                    size = Size(28f, 30f),
                )
                drawCircle(Color(0xFF5FA36B), radius = 22f, center = Offset(center.x, center.y - 26f))
                drawCircle(Color(0xFF74B87D), radius = 14f, center = Offset(center.x - 10f, center.y - 38f))
            }
            "floor_lamp" -> {
                drawLine(
                    Color(0xFF8C5A38),
                    start = Offset(center.x, center.y),
                    end = Offset(center.x, center.y - 52f),
                    strokeWidth = 4f,
                )
                drawCircle(Color(0xFFFFD97A), radius = 16f, center = Offset(center.x, center.y - 56f))
            }
            "painting_sun" -> {
                drawRect(
                    Color(0xFFFFFFFF),
                    topLeft = Offset(center.x - 28f, center.y - 22f),
                    size = Size(56f, 44f),
                )
                drawCircle(Color(0xFFFBBF24), radius = 10f, center = center)
            }
            "clock" -> {
                drawCircle(Color(0xFFFFFFFF), radius = 20f, center = center)
                drawCircle(accent, radius = 16f, center = center, style = Stroke(width = 3f))
                drawLine(accent, start = center, end = Offset(center.x, center.y - 12f), strokeWidth = 2f)
            }
            "window_flowers" -> {
                drawRect(
                    Color(0xFF8AB4D4),
                    topLeft = Offset(center.x - 26f, center.y - 20f),
                    size = Size(52f, 40f),
                )
                drawCircle(Color(0xFFF472B6), radius = 6f, center = Offset(center.x - 12f, center.y - 8f))
                drawCircle(Color(0xFFFBBF24), radius = 6f, center = Offset(center.x + 12f, center.y + 6f))
            }
            "desk_lamp" -> {
                drawLine(
                    Color(0xFF8C5A38),
                    start = Offset(center.x, center.y),
                    end = Offset(center.x, center.y - 24f),
                    strokeWidth = 3f,
                )
                drawCircle(Color(0xFFFFD97A), radius = 10f, center = Offset(center.x, center.y - 28f))
            }
            "vase" -> {
                drawRoundRect(
                    Color(0xFF7DB6C7),
                    topLeft = Offset(center.x - 10f, center.y - 12f),
                    size = Size(20f, 26f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                )
                drawCircle(Color(0xFFF472B6), radius = 7f, center = Offset(center.x, center.y - 20f))
            }
            "books" -> {
                drawRect(
                    Color(0xFFE07A5F),
                    topLeft = Offset(center.x - 20f, center.y - 4f),
                    size = Size(40f, 8f),
                )
                drawRect(
                    Color(0xFF81B29A),
                    topLeft = Offset(center.x - 16f, center.y - 12f),
                    size = Size(36f, 8f),
                )
            }
            "mug" -> {
                drawRoundRect(
                    Color(0xFFFFFFFF),
                    topLeft = Offset(center.x - 12f, center.y - 10f),
                    size = Size(24f, 20f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f),
                )
                drawArc(
                    Color(0xFFFFFFFF),
                    270f,
                    180f,
                    false,
                    topLeft = Offset(center.x + 8f, center.y - 8f),
                    size = Size(14f, 14f),
                    style = Stroke(width = 3f),
                )
            }
        }
    }
}
