package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.theme.LocalPalette
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsPage(state: AppState) {
    val p = LocalPalette.current
    val records by state.records.collectAsState()
    val fmt = remember {
        NumberFormat.getNumberInstance(Locale.CHINA).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }
    val df = remember { SimpleDateFormat("M月d日", Locale.CHINA) }
    val latestAssets = records.firstOrNull()?.assets ?: 0.0
    val cal = java.util.Calendar.getInstance()
    val month = cal.get(java.util.Calendar.MONTH)
    val year = cal.get(java.util.Calendar.YEAR)
    val monthly = remember(records, year, month) {
        records.filter {
            val c = java.util.Calendar.getInstance().apply { timeInMillis = it.dateMillis }
            c.get(java.util.Calendar.MONTH) == month && c.get(java.util.Calendar.YEAR) == year
        }.fold(0.0) { s, r -> s + r.profit }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        PageTitle("投资统计", Icons.Rounded.BarChart)
        Spacer(Modifier.height(12.dp))

        // 摘要卡
        ClayCard(raised = true) {
            Column(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Stat("¥${fmt.format(latestAssets)}", "当前资产", p.primary)
                Stat(
                    "¥${if (monthly >= 0) "+" else ""}${fmt.format(monthly)}",
                    "本月收益",
                    if (monthly < 0) Color(0xFFE5484D) else p.green,
                )
                Stat("${state.uniqueDaysCount}", "记账天数", p.primary)
            }
        }
        Spacer(Modifier.height(12.dp))

        // 折线图
        ClayCard {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    "单位: 千元",
                    fontSize = 10.sp,
                    color = p.mutedInk,
                    modifier = Modifier.align(Alignment.End),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (records.isEmpty()) {
                        Text("记下第一笔，就能看到走势啦 🌱", color = p.mutedInk, fontWeight = FontWeight.Bold)
                    } else {
                        LineChart(records = records, lineColor = p.primary, gridColor = p.border)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(p.primary, androidx.compose.foundation.shape.RoundedCornerShape(50)))
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text("资产走势", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = p.mutedInk)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Text("最近记录", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(8.dp))
        if (records.isEmpty()) {
            ClayCard {
                Text("还没有记录，去今日页记一笔吧 🌱", color = p.mutedInk, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp))
            }
        } else {
            records.take(10).forEach { r ->
                ClayCard {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${df.format(Date(r.dateMillis))} · ${r.note.ifEmpty { "记录" }}",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        val profitColor = if (r.profit > 0) p.green else p.mutedInk
                        Text("${if (r.profit >= 0) "+" else ""}¥${fmt.format(r.profit)}",
                            fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = profitColor)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 11.sp, color = p.mutedInk)
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun LineChart(
    records: List<com.investgarden.investgarden.model.InvestRecord>,
    lineColor: Color,
    gridColor: Color,
) {
    val df = remember { SimpleDateFormat("d日", Locale.CHINA) }
    val asc = remember(records) { records.reversed() }
    val values = asc.map { it.assets / 1000.0 }
    // 资产可能为负；下限保证刻度非零，避免除零产生 NaN/Infinity 坐标
    val maxV = maxOf(1f, ((values.maxOrNull() ?: 0.0) * 1.15 + 1).toFloat())
    Canvas(modifier = Modifier.fillMaxWidth().height(180.dp)) {
        val w = size.width
        val h = size.height
        val padTop = 16f
        val padBottom = 28f
        val chartH = h - padTop - padBottom
        // 横向网格
        for (i in 0..3) {
            val y = padTop + chartH * i / 3f
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (asc.size == 1) {
            val cy = (padTop + chartH * (1f - values[0].toFloat() / maxV)).coerceIn(padTop, padTop + chartH)
            drawCircle(lineColor, radius = 6f, center = Offset(w / 2f, cy))
            return@Canvas
        }
        val pts = asc.indices.map { i ->
            val x = w * i / (asc.size - 1).toFloat()
            val y = (padTop + chartH * (1f - values[i].toFloat() / maxV)).coerceIn(padTop, padTop + chartH)
            Offset(x, y)
        }
        // 面积
        val area = Path().apply {
            moveTo(pts.first().x, h - padBottom)
            pts.forEach { lineTo(it.x, it.y) }
            lineTo(pts.last().x, h - padBottom)
            close()
        }
        drawPath(area, lineColor.copy(alpha = 0.18f))
        // 折线
        val line = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(line, lineColor, style = Stroke(width = 5f))
        // 数据点
        pts.forEach { pt ->
            drawCircle(Color.White, radius = 6f, center = pt)
            drawCircle(lineColor, radius = 6f, center = pt, style = Stroke(width = 4f))
        }
        // x 轴标签（首/中/尾）
        val labelIndices = listOf(0, asc.size / 2, asc.size - 1).distinct()
        labelIndices.forEach { i ->
            // 首尾标签贴边对齐并内缩，避免超出画布被裁切
            val x = pts[i].x.coerceIn(12f, w - 12f)
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.GRAY
                textSize = 22f
                textAlign = when (i) {
                    0 -> android.graphics.Paint.Align.LEFT
                    asc.size - 1 -> android.graphics.Paint.Align.RIGHT
                    else -> android.graphics.Paint.Align.CENTER
                }
            }
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText(df.format(Date(asc[i].dateMillis)), x, h - 6f, paint)
            }
        }
    }
}
