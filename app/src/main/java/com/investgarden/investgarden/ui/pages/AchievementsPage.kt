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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.BADGES
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.theme.LocalPalette

@Composable
fun AchievementsPage(state: AppState) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        PageTitle("成就墙", Icons.Rounded.EmojiEvents)
        Spacer(Modifier.height(12.dp))

        // 等级经验卡
        ClayCard(raised = true) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("理财学徒 · Lv.${profile.level}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
                    Box(
                        Modifier.background(p.primary, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text("⭐ ${profile.exp} / ${profile.expToNext}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(14.dp).background(p.muted, RoundedCornerShape(50))) {
                    Box(Modifier.fillMaxWidth(profile.levelProgress).height(14.dp).background(p.honey, RoundedCornerShape(50)))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                    Text("当前经验 ${profile.exp}", fontSize = 11.sp, color = p.mutedInk)
                    Text("距下一级 ${profile.expToNext - profile.exp}", fontSize = 11.sp, color = p.mutedInk)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Text("我的勋章", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(8.dp))

        // 勋章 2x2
        val iconFor = mapOf(
            "first" to Icons.Filled.Star,
            "streak7" to Icons.Filled.Whatshot,
            "profit" to Icons.Filled.TrendingUp,
            "days30" to Icons.Filled.CalendarMonth,
        )
        BADGES.chunked(2).forEach { row ->
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                row.forEach { badge ->
                    val unlocked = profile.badges.contains(badge.id)
                    ClayCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val tint = if (unlocked) p.honey else p.mutedInk.copy(alpha = 0.35f)
                            Box(
                                Modifier.size(56.dp).background(
                                    if (unlocked) p.muted else p.muted.copy(alpha = 0.4f),
                                    RoundedCornerShape(18.dp),
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(iconFor[badge.id] ?: Icons.Filled.Star, contentDescription = badge.name,
                                    tint = tint, modifier = Modifier.size(32.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(badge.name, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (unlocked) p.ink else p.mutedInk)
                            Text(badge.description, fontSize = 11.sp, color = p.mutedInk)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(8.dp))

        Text("养成小贴士", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(8.dp))
        ClayCard {
            Text(
                "每天记一笔，日常就丰富一点。\n连续打卡会点亮火焰，断签也没关系，回来就好，慢慢来比较快 🌱",
                color = p.ink, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(16.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
