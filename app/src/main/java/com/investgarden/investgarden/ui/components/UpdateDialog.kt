package com.investgarden.investgarden.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.data.UpdateInfo
import com.investgarden.investgarden.state.DownloadState
import com.investgarden.investgarden.ui.theme.LocalPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDialog(
    info: UpdateInfo,
    downloadState: DownloadState,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalPalette.current
    // 下载中也允许关闭：下载任务由 AppState 持有，关掉对话框不会中断检查流程
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(p.card)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("发现新版本 v${info.version}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
            Spacer(Modifier.height(12.dp))

            // changelog 放进可滚动区域，限制最大高度，保证底部按钮始终可见
            val cleanLog = cleanChangelog(info.changelog)
            Box(
                Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    cleanLog.ifBlank { "修复了一些问题，体验更流畅。" },
                    fontSize = 14.sp,
                    color = p.mutedInk,
                    lineHeight = 20.sp,
                )
            }
            Spacer(Modifier.height(16.dp))

            if (downloadState.downloading) {
                Text("正在下载 ${downloadState.percent}%", fontSize = 13.sp, color = p.primary)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { downloadState.percent / 100f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                    color = p.primary,
                    trackColor = p.muted,
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.align(Alignment.End)) {
                    TextButton(onClick = onDismiss) {
                        Text("取消下载", color = p.mutedInk)
                    }
                }
            } else {
                if (downloadState.error != null) {
                    Text(downloadState.error!!, fontSize = 12.sp, color = Color(0xFFDC2626))
                    Spacer(Modifier.height(6.dp))
                }
                Row(modifier = Modifier.align(Alignment.End)) {
                    TextButton(onClick = onDismiss) {
                        Text("稍后再说", color = p.mutedInk)
                    }
                    TextButton(onClick = onDownload) {
                        Text(
                            if (downloadState.error != null) "重试打开" else "浏览器下载",
                            color = p.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/** 去掉 Markdown 标题符号，让纯文本更易读 */
private fun cleanChangelog(raw: String): String = raw
    .lines()
    .map { it.replace(Regex("^#{1,6}\\s*"), "").replace(Regex("^>\\s*"), "") }
    .filter { it.isNotBlank() }
    .joinToString("\n")
