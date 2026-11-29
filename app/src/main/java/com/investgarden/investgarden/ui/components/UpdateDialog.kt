package com.investgarden.investgarden.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.data.UpdateInfo
import com.investgarden.investgarden.ui.theme.LocalPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDialog(info: UpdateInfo, onDownload: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(p.card)
                .padding(20.dp),
        ) {
            Text("发现新版本 v${info.version}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = p.ink)
            Spacer(Modifier.height(12.dp))
            Text(info.changelog.ifBlank { "修复了一些问题，体验更流畅。" }, fontSize = 14.sp, color = p.mutedInk)
            Spacer(Modifier.height(20.dp))
            Row {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("稍后再说", color = p.mutedInk)
                }
                TextButton(onClick = onDownload, modifier = Modifier.weight(1f)) {
                    Text("前往下载", color = p.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
