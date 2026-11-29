package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.RecordResult
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayButton
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.DogMood
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.components.PetDog
import com.investgarden.investgarden.ui.theme.LocalPalette

@Composable
fun TodayPage(state: AppState, onCelebrate: (RecordResult) -> Unit) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val records by state.records.collectAsState()
    val count = state.todayCount
    val recorded = count > 0
    val mood = if (recorded) DogMood.Happy else DogMood.Content
    val dark = profile.darkMode

    // 当前资产 = 上次资产 + 本次盈亏，随收益输入实时变化
    val baseAssets = records.firstOrNull()?.assets ?: 0.0
    var profit by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val currentProfit = profit.trim().trimStart('+').trim().toDoubleOrNull() ?: 0.0
    val assetsValue = baseAssets + currentProfit
    val assetsDisplay = if (assetsValue % 1.0 == 0.0) assetsValue.toLong().toString() else assetsValue.toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageTitle("今日花园", Icons.Rounded.Eco)
        Spacer(Modifier.height(12.dp))

        // 状态 chip
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClayChip("Lv.${profile.level}", icon = Icons.Filled.Star, tint = if (dark) Color(0xFFFBBF24) else Color(0xFFD97706))
            ClayChip("${profile.coins}", icon = Icons.Filled.MonetizationOn, tint = if (dark) Color(0xFF34D399) else Color(0xFF059669))
            ClayChip("连续 ${profile.streak} 天", icon = Icons.Filled.LocalFireDepartment, tint = Color(0xFFF97316))
        }
        Spacer(Modifier.height(12.dp))

        // 小狗花园
        ClayCard(raised = true) {
            Column(modifier = Modifier.padding(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    if (dark) Color(0xFF3A3021) else Color(0xFFFFF3CF),
                                    if (dark) Color(0xFF2B2620) else Color(0xFFFBE7BC),
                                ),
                            ),
                            RoundedCornerShape(20.dp),
                        )
                        .border(3.dp, p.border, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.WbSunny, contentDescription = null,
                        tint = Color(0xFFFBBF24), modifier = Modifier.size(30.dp).align(Alignment.TopEnd).padding(top = 12.dp, end = 18.dp),
                    )
                    Icon(
                        Icons.Filled.Cloud, contentDescription = null,
                        tint = Color(0xFFBFD8E8), modifier = Modifier.size(28.dp).align(Alignment.TopStart).padding(top = 18.dp, start = 16.dp),
                    )
                    PetDog(modifier = Modifier.size(160.dp), mood = mood, dark = dark)
                    // 绿色弧形草地
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(topStartPercent = 50, topEndPercent = 50))
                            .background(if (dark) Color(0xFF4A6B3D) else Color(0xFFBFE3A0)),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (count > 0) "今天已经喂了 $count 次，小家伙很满足 🐾" else "小家伙摇着尾巴，等你来喂食 🐾",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = p.mutedInk,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (recorded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(6.dp))
                Text("今日已投喂 $count 次 · 还可以继续记", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (dark) Color(0xFFFBBF24) else Color(0xFFD97706))
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField("当前资产 (¥)", assetsDisplay, {}, assetsDisplay, Icons.Filled.AccountBalanceWallet,
                Modifier.weight(1f), readOnly = true)
            LabeledField("今日盈亏 (¥)", profit, { profit = it }, "+ 320", Icons.Filled.TrendingUp,
                Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        LabeledField("今日小结", note, { note = it }, "写点什么给未来的自己…", Icons.Filled.EditNote,
            Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))

        ClayButton(
            text = if (recorded) "再喂一次 · 记一笔" else "完成今日记录",
            icon = Icons.Filled.Pets,
            background = if (recorded) (if (dark) Color(0xFF34D399) else Color(0xFF059669)) else null,
            onClick = {
                val pr = profit.trim().trimStart('+').trim().toDoubleOrNull() ?: 0.0
                val result = state.addRecord(assetsValue, pr, note.trim())
                profit = ""
                note = ""
                onCelebrate(result)
            },
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
    val p = LocalPalette.current
    Column(modifier = modifier) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.mutedInk,
            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            readOnly = readOnly,
            enabled = !readOnly,
            placeholder = { Text(hint, color = p.mutedInk.copy(alpha = 0.5f)) },
            leadingIcon = {
                Icon(
                    icon, contentDescription = null,
                    tint = if (readOnly) p.primary else p.mutedInk,
                    modifier = Modifier.size(20.dp),
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (label.contains("¥")) KeyboardType.Decimal else KeyboardType.Text),
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.primary,
                unfocusedBorderColor = p.border,
                focusedContainerColor = p.muted,
                unfocusedContainerColor = p.muted,
                disabledContainerColor = p.muted,
                disabledTextColor = if (readOnly) p.primary else p.ink,
                focusedTextColor = p.ink,
                unfocusedTextColor = p.ink,
            ),
        )
    }
}
