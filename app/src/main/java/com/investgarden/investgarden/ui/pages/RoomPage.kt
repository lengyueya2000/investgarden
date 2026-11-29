package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.logic.DecorCategory
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.components.RoomCanvas
import com.investgarden.investgarden.ui.components.slotPositions
import com.investgarden.investgarden.ui.theme.LocalPalette
import kotlinx.coroutines.launch

@Composable
fun RoomPage(state: AppState, snackbar: SnackbarHostState) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val decor by state.decor.collectAsState()
    val layout by state.layout.collectAsState()
    var category by remember { mutableStateOf(DecorCategory.FLOOR) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var movingFrom by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun notify(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    // 摆位点击/长按手势由 RoomPage 的覆盖层处理
    fun onSlotClick(slot: String) {
        if (movingFrom != null) {
            if (state.moveFurniture(movingFrom!!, slot)) {
                notify("已换位")
                movingFrom = null
            } else notify("只能换到同类摆位，且目标不能已有家具")
        } else {
            selectedSlot = if (selectedSlot == slot) null else slot
        }
    }

    fun onSlotLongClick(slot: String) {
        if (layout.containsKey(slot)) {
            movingFrom = slot
            selectedSlot = null
            notify("点同类空位完成换位")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageTitle("我的小屋", Icons.Filled.Weekend)
        Spacer(Modifier.height(8.dp))
        ClayChip("${profile.coins} 金币", icon = Icons.Filled.MonetizationOn, tint = p.green)
        Spacer(Modifier.height(12.dp))

        ClayCard(raised = true) {
            Column(Modifier.padding(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { offset ->
                                    val slot = nearestSlot(offset, size.width.toFloat(), size.height.toFloat())
                                    if (slot != null) onSlotClick(slot)
                                },
                                onLongPress = { offset ->
                                    val slot = nearestSlot(offset, size.width.toFloat(), size.height.toFloat())
                                    if (slot != null) onSlotLongClick(slot)
                                },
                            )
                        }
                ) {
                    RoomCanvas(
                        layout = layout,
                        selectedSlot = selectedSlot ?: movingFrom,
                        modifier = Modifier.padding(4.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (selectedSlot != null && layout.containsKey(selectedSlot!!)) {
            val id = layout[selectedSlot!!]!!
            Button(
                onClick = {
                    state.removeFurniture(selectedSlot!!)
                    selectedSlot = null
                    notify("已收起（不退金币）")
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
            ) { Text("收起 ${RoomCatalog.byId(id)?.name ?: id}") }
            Spacer(Modifier.height(8.dp))
        }

        Text(
            "家具商店",
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = p.ink,
            modifier = Modifier.align(Alignment.Start),
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DecorCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat; selectedSlot = null; movingFrom = null },
                    label = {
                        Text(
                            when (cat) {
                                DecorCategory.FLOOR -> "地面"
                                DecorCategory.WALL -> "墙面"
                                DecorCategory.DESK -> "桌面"
                            }
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(RoomCatalog.furniture.filter { it.category == category }) { item ->
                val owned = item.id in decor
                val placed = layout.values.contains(item.id)
                Card(
                    modifier = Modifier
                        .width(132.dp)
                        // 金币不足时置灰且不可点击，避免无效购买尝试
                        .then(
                            if (!owned && profile.coins < item.price) Modifier
                            else Modifier.clickable {
                                when {
                                    !owned -> notify(state.buyFurniture(item.id).message)
                                    !placed -> if (state.placeOwnedFurniture(item.id)) {
                                        notify("已摆放${item.name}")
                                    } else notify("该类摆位已满")
                                    else -> notify("已摆在小屋里")
                                }
                            }
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = p.muted),
                ) {
                    Column(
                        Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(item.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (!owned) "${item.price} 金币" else if (placed) "已摆放" else "放置",
                            fontSize = 12.sp,
                            color = if (!owned && profile.coins < item.price) androidx.compose.ui.graphics.Color(0xFFDC2626) else p.primary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** 返回距离点击位置最近的摆位；固定摆位设计下点击空白处命中最近摆位可接受 */
private fun nearestSlot(offset: Offset, w: Float, h: Float): String? =
    slotPositions(w, h).minByOrNull { (_, pos) ->
        (pos.x - offset.x) * (pos.x - offset.x) + (pos.y - offset.y) * (pos.y - offset.y)
    }?.key
