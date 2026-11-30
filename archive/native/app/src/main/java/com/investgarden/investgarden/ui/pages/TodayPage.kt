package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.RecordResult
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayButton
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.theme.LocalPalette

/** 只接受普通十进制数字：可选单个 +/- 前缀与小数点，逗号、单独符号、空白均视为无效。 */
private fun parseProfit(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val digits = if (trimmed.startsWith('+') || trimmed.startsWith('-')) trimmed.drop(1) else trimmed
    if (digits.isEmpty() || digits.count { it == '.' } > 1) return null
    if (!digits.all { it.isDigit() || it == '.' }) return null
    return trimmed.toDoubleOrNull()
}

@Composable
fun TodayPage(state: AppState, onCelebrate: (RecordResult) -> Unit) {
    val profile by state.profile.collectAsState()
    val records by state.records.collectAsState()
    val count = state.todayCount
    val recorded = count > 0
    val dark = profile.darkMode

    val baseAssets = records.firstOrNull()?.assets ?: 0.0
    // 草稿放在 AppState：切 tab 后返回仍保留，成功提交后由 addRecord 清空。
    var profit by remember { mutableStateOf(state.draftProfit) }
    var note by remember { mutableStateOf(state.draftNote) }
    val updateDraft = { p: String, n: String ->
        profit = p
        note = n
        state.draftProfit = p
        state.draftNote = n
    }
    val parsedProfit = parseProfit(profit)
    val assetsValue = baseAssets + (parsedProfit ?: 0.0)
    val profitInvalid = profit.isNotBlank() && parsedProfit == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageTitle("今日记录", Icons.Filled.Eco)
        Spacer(Modifier.height(12.dp))

        // 状态 chip
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClayChip("Lv.${profile.level}", icon = Icons.Filled.Star, tint = if (dark) Color(0xFFFBBF24) else Color(0xFFD97706))
            ClayChip("${profile.coins}", icon = Icons.Filled.MonetizationOn, tint = if (dark) Color(0xFF34D399) else Color(0xFF059669))
            ClayChip("连续 ${profile.streak} 天", icon = Icons.Filled.LocalFireDepartment, tint = Color(0xFFF97316))
        }
        Spacer(Modifier.height(12.dp))

        if (recorded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(6.dp))
                Text("今日已记录 $count 次 · 还可以继续记", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (dark) Color(0xFFFBBF24) else Color(0xFFD97706))
            }
            Spacer(Modifier.height(8.dp))
        }

        LabeledField("今日盈亏 (¥)", profit, { updateDraft(it, note) }, "+ 输入盈亏", Icons.Filled.TrendingUp,
            Modifier.fillMaxWidth(), KeyboardType.Decimal)
        if (profitInvalid) {
            Spacer(Modifier.height(4.dp))
            Text("请输入有效数字", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFFE5484D), modifier = Modifier.padding(start = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        LabeledField("今日小结", note, { updateDraft(profit, it) }, "写点什么给未来的自己…", Icons.Filled.EditNote,
            Modifier.fillMaxWidth(), KeyboardType.Text)
        Spacer(Modifier.height(16.dp))

        ClayButton(
            text = if (recorded) "再记一笔" else "完成今日记录",
            icon = Icons.Filled.Add,
            enabled = parsedProfit != null,
            background = if (recorded && parsedProfit != null) (if (dark) Color(0xFF34D399) else Color(0xFF059669)) else null,
            onClick = {
                parseProfit(profit)?.let { pr ->
                    val result = state.addRecord(assetsValue, pr, note.trim())
                    profit = ""
                    note = ""
                    onCelebrate(result)
                }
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
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val p = LocalPalette.current
    Column(modifier = modifier) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = p.mutedInk,
            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(hint, color = p.mutedInk.copy(alpha = 0.5f)) },
            leadingIcon = {
                Icon(
                    icon, contentDescription = null,
                    tint = p.mutedInk,
                    modifier = Modifier.size(20.dp),
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.primary,
                unfocusedBorderColor = p.border,
                focusedContainerColor = p.muted,
                unfocusedContainerColor = p.muted,
                disabledContainerColor = p.muted,
                focusedTextColor = p.ink,
                unfocusedTextColor = p.ink,
            ),
        )
    }
}
