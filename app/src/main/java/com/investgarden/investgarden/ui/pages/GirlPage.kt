package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.logic.GirlRules
import com.investgarden.investgarden.logic.TreatCatalog
import com.investgarden.investgarden.logic.TreatCategory
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.GirlCanvas
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.theme.LocalPalette
import com.investgarden.investgarden.ui.theme.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

/** 少女的日常：场景 + 今日进度 + 库存喂食 + 商店购买。 */
@Composable
fun GirlPage(state: AppState, snackbar: SnackbarHostState) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val pantry by state.pantry.collectAsState()
    val intake by state.intake.collectAsState()
    val scope = rememberCoroutineScope()

    var category by remember { mutableStateOf(TreatCategory.DRINK) }

    // 视觉反馈专用：Intake 只存杯数/份数，这里记录本次会话喂过的 treat id（最多 4 件摆上桌）。
    val todayItems = remember { mutableStateListOf<String>() }

    // 基础表情只由进入页面时的时段决定；喂食反馈是 UI 瞬态状态，不写入 ViewModel。
    val baseExpression = remember {
        GirlRules.expressionFor(Calendar.getInstance().get(Calendar.HOUR_OF_DAY), null)
    }
    var expression by remember { mutableStateOf(baseExpression) }
    var floatLabel by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf(0) }

    // 每次喂食自增，重启动画计时：约 2.2s 后清除浮动文字并恢复基础表情。
    LaunchedEffect(feedback) {
        if (feedback == 0) return@LaunchedEffect
        delay(2200)
        floatLabel = null
        expression = baseExpression
    }

    fun notify(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    fun feed(id: String) {
        val result = state.feedTreat(id)
        if (!result.ok) {
            notify(result.message)
            return
        }
        // 桌上最多摆 4 件，超出时移除最早的一件。
        if (todayItems.size >= 4) todayItems.removeAt(0)
        todayItems.add(id)

        val treat = TreatCatalog.byId(id)
        floatLabel = if (treat?.category == TreatCategory.DRINK) "+1 杯" else "+1 份"
        // 达成今日日常时， wow 优先展示片刻，随后由 LaunchedEffect 恢复基础表情。
        expression = if (result.routineDone) "wow" else result.expression
        feedback++

        // 达成当日日常时直接展示成就提示（覆盖普通喂食提示），确保用户当场看到。
        notify(if (result.routineDone) "今日日常达成，明天也要好好记录哦" else result.message)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageTitle("少女的日常", Icons.Filled.Cake)
        Spacer(Modifier.height(4.dp))
        ClayChip("${profile.coins} 金币", icon = Icons.Filled.MonetizationOn, tint = p.green)
        Spacer(Modifier.height(12.dp))

        // ---- 场景卡 ----
        ClayCard(raised = true, corner = Tokens.Lg) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { notify("从库存点一份喂给她吧") })
                    }
            ) {
                GirlCanvas(expression = expression, todayItems = todayItems)
                floatLabel?.let { label ->
                    Text(
                        label,
                        color = p.green,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- 今日日常进度 ----
        val routineDone = GirlRules.isRoutineDone(intake.drinks, intake.foods)
        ClayCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (routineDone) {
                        "今日已喝 ${intake.drinks} 杯 · 已吃 ${intake.foods} 份 · 今日日常达成 ✦"
                    } else {
                        "今日已喝 ${intake.drinks} 杯 · 已吃 ${intake.foods} 份"
                    },
                    color = if (routineDone) p.green else p.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                ProgressDot(done = intake.drinks >= 1, doneColor = p.primary)
                Spacer(Modifier.width(8.dp))
                ProgressDot(done = intake.foods >= 1, doneColor = p.green)
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- 库存 ----
        Text(
            "库存 · 点一份喂给她",
            color = p.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        if (pantry.isEmpty()) {
            Text("库存空空的，去下方商店买一份吧", color = p.mutedInk, fontSize = 13.sp)
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(pantry.toList().sortedBy { it.first }, key = { it.first }) { (id, count) ->
                    val treat = TreatCatalog.byId(id) ?: return@items
                    Box(
                        modifier = Modifier
                            .size(104.dp, 64.dp)
                            .clip(RoundedCornerShape(Tokens.Sm))
                            .background(p.card)
                            .border(2.dp, p.border, RoundedCornerShape(Tokens.Sm))
                            .clickable { feed(id) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                treat.name,
                                color = p.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text("×$count", color = p.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- 商店 ----
        Text(
            "商店 · 用金币囤点甜的",
            color = p.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TreatCategory.entries.forEach { c ->
                FilterChip(
                    modifier = Modifier.height(48.dp),
                    selected = category == c,
                    onClick = { category = c },
                    label = {
                        Text(
                            if (c == TreatCategory.DRINK) "饮料" else "美食",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = p.card,
                        labelColor = p.ink,
                        selectedContainerColor = p.primary,
                        selectedLabelColor = p.primaryOn,
                    ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(TreatCatalog.byCategory(category), key = { it.id }) { item ->
                val affordable = profile.coins >= item.price
                val shape = RoundedCornerShape(Tokens.Sm)
                Box(
                    modifier = Modifier
                        .size(112.dp, 80.dp)
                        .clip(shape)
                        .background(if (affordable) p.card else p.muted)
                        .border(2.dp, p.border, shape)
                        .then(if (affordable) Modifier.clickable {
                            val result = state.buyTreat(item.id)
                            notify(result.message)
                        } else Modifier)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            item.name,
                            color = if (affordable) p.ink else p.mutedInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${item.price} 金币",
                            color = if (affordable) p.green else Color(0xFFE5484D),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** 今日进度圆点：未达成时描边空心，达成时填色。 */
@Composable
private fun ProgressDot(done: Boolean, doneColor: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(if (done) doneColor else Color.Transparent)
            .border(2.dp, if (done) doneColor else Color(0xFFB9A99A), CircleShape)
    )
}
