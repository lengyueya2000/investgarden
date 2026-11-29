package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.data.UpdateCheckResult
import com.investgarden.investgarden.data.UpdateService
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.ClayButton
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayToggleRow
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.theme.LocalPalette
import kotlinx.coroutines.launch

@Composable
fun ProfilePage(state: AppState, snackbar: SnackbarHostState) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val autoCheck by state.autoCheck.collectAsState()
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        PageTitle("我的", Icons.Rounded.Settings)
        Spacer(Modifier.height(12.dp))

        ClayCard(raised = true) {
            Column(Modifier.padding(16.dp)) {
                Text("连续记录 ${profile.streak} 天 · 最佳 ${profile.bestStreak} 天",
                    fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text("Lv.${profile.level} · ⭐${profile.exp} · 🪙${profile.coins}",
                    fontSize = 13.sp, color = p.mutedInk)
            }
        }
        Spacer(Modifier.height(16.dp))

        Text("偏好设置", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(8.dp))
        ClayToggleRow("深色模式", profile.darkMode, { state.setDarkMode(it) })
        Spacer(Modifier.height(8.dp))
        ClayToggleRow("完成震动反馈", profile.soundOn, { state.setSound(it) })
        Spacer(Modifier.height(8.dp))
        ClayToggleRow("启动时自动检查更新", autoCheck, { state.setAutoCheck(it) })
        Spacer(Modifier.height(12.dp))
        ClayButton(
            text = if (checking) "检查中..." else "检查更新",
            enabled = !checking,
            onClick = {
                checking = true
                scope.launch {
                    val (result, info) = state.checkForUpdate()
                    checking = false
                    val msg = when (result) {
                        UpdateCheckResult.AVAILABLE -> "发现新版本 ${info?.version}"
                        UpdateCheckResult.UP_TO_DATE -> "已是最新版本 🌱"
                        UpdateCheckResult.NO_SOURCE -> "未配置更新源"
                        UpdateCheckResult.FAILED -> "检查失败，请检查网络"
                    }
                    snackbar.showSnackbar(msg)
                    if (result == UpdateCheckResult.AVAILABLE && info != null) {
                        state.showUpdateDialog(info)
                    }
                }
            },
        )
        Spacer(Modifier.height(16.dp))

        Text("数据说明", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
        Spacer(Modifier.height(8.dp))
        ClayCard {
            Text(
                "所有记录仅保存在本机，不会上传云端。当前版本 v${UpdateService.APP_VERSION}。",
                fontSize = 13.sp, color = p.mutedInk, modifier = Modifier.padding(16.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
