package com.investgarden.investgarden.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.model.RecordResult
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.components.CelebrationOverlay
import com.investgarden.investgarden.ui.components.UpdateDialog
import com.investgarden.investgarden.ui.pages.AchievementsPage
import com.investgarden.investgarden.ui.pages.GirlPage
import com.investgarden.investgarden.ui.pages.ProfilePage
import com.investgarden.investgarden.ui.pages.StatsPage
import com.investgarden.investgarden.ui.pages.TodayPage
import com.investgarden.investgarden.ui.theme.LocalPalette

private data class Tab(val label: String, val icon: ImageVector)

@Composable
fun MainScreen(state: AppState) {
    val p = LocalPalette.current
    val snackbar = remember { SnackbarHostState() }
    val profile by state.profile.collectAsState()
    val updateInfo by state.updateEvent.collectAsState()
    val downloadState by state.downloadState.collectAsState()

    var tab by remember { mutableStateOf(0) }
    var celebration by remember { mutableStateOf<RecordResult?>(null) }

    // 启动自动检查
    LaunchedEffect(Unit) { state.autoCheckOnStartup() }

    val tabs = listOf(
        Tab("今日", Icons.Filled.Home),
        Tab("统计", Icons.Filled.BarChart),
        Tab("成就", Icons.Filled.EmojiEvents),
        Tab("日常", Icons.Filled.Cake),
        Tab("我的", Icons.Filled.Settings),
    )

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = p.bg,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(
                    containerColor = p.card,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(t.icon, contentDescription = t.label, modifier = Modifier.size(24.dp)) },
                            label = { Text(t.label, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = p.primary,
                                selectedTextColor = p.primary,
                                unselectedIconColor = p.mutedInk,
                                unselectedTextColor = p.mutedInk,
                                indicatorColor = p.muted,
                            ),
                        )
                    }
                }
            },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                when (tab) {
                    0 -> TodayPage(state, onCelebrate = { celebration = it })
                    1 -> StatsPage(state)
                    2 -> AchievementsPage(state)
                    3 -> GirlPage(state, snackbar)
                    4 -> ProfilePage(state, snackbar)
                }
            }
        }

        celebration?.let { result ->
            CelebrationOverlay(result = result, soundOn = profile.soundOn, onDismiss = { celebration = null })
        }

        updateInfo?.let { info ->
            UpdateDialog(
                info = info,
                downloadState = downloadState,
                onDownload = { state.openInBrowser(info) },
                onDismiss = { state.dismissUpdate() },
            )
        }
    }
}
