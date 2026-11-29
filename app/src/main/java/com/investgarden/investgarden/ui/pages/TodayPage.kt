package com.investgarden.investgarden.ui.pages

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.RecordResult
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayButton
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.PetDog
import com.investgarden.investgarden.ui.theme.LocalPalette


@Composable
fun TodayPage(state: AppState, onCelebrate: (RecordResult) -> Unit) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val records by state.records.collectAsState()
    val count = state.todayCount
    val recorded = count > 0

    val latestAssets = records.firstOrNull()?.assets ?: 0.0
    var assets by remember { mutableStateOf(if (latestAssets > 0) latestAssets.toLong().toString() else "") }
    var profit by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 顶部 chip
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            ClayChip("⭐ Lv.${profile.level}")
            ClayChip("🪙 ${profile.coins}", tint = p.green)
            ClayChip("🔥 连续 ${profile.streak} 天", tint = Color(0xFFEA580C))
        }
        Spacer(Modifier.height(12.dp))

        // 小狗花园卡片
        ClayCard(raised = true) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFF3D6), Color(0xFFFFE6B8))),
                            RoundedCornerShape(20.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PetDog(modifier = Modifier.size(150.dp), happy = recorded)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (recorded) "小家伙吃得饱饱的，摇着尾巴谢谢你 🐾" else "小家伙摇着尾巴，等你来喂食 🐾",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.mutedInk,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // 输入区
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            NumberField("当前资产 (¥)", assets, { assets = it }, modifier = Modifier.weight(1f))
            NumberField("今日盈亏 (¥)", profit, { profit = it }, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("今日小结") },
            placeholder = { Text("写点什么给未来的自己...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.primary,
                unfocusedBorderColor = p.border,
                focusedLabelColor = p.mutedInk,
                unfocusedLabelColor = p.mutedInk,
            ),
        )
        Spacer(Modifier.height(16.dp))
        ClayButton(
            text = if (recorded) "再喂一次 · 记一笔" else "完成今日记录",
            onClick = {
                val a = assets.toDoubleOrNull() ?: 0.0
                val pr = profit.toDoubleOrNull() ?: 0.0
                val result = state.addRecord(a, pr, note.trim())
                assets = if (a > 0) a.toLong().toString() else ""
                profit = ""
                note = ""
                onCelebrate(result)
            },
        )
        if (recorded) {
            Spacer(Modifier.height(8.dp))
            Text("今日已投喂 $count 次 · 还可以继续记", fontSize = 12.sp, color = p.mutedInk)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        prefix = { Text("¥ ", color = p.primary, fontWeight = FontWeight.Bold) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.primary,
            unfocusedBorderColor = p.border,
            focusedLabelColor = p.mutedInk,
            unfocusedLabelColor = p.mutedInk,
        ),
    )
}
