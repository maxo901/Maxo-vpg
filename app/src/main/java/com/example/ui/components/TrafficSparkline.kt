package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DownloadCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.UploadGold
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorderSoft
import com.example.util.Formatters

@Composable
fun LiveSpeedStrip(
    rxSpeedBps: Long,
    txSpeedBps: Long,
    sessionRxBytes: Long,
    sessionTxBytes: Long,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        SpeedBox(
            label = "دانلود",
            speed = Formatters.formatSpeed(rxSpeedBps),
            total = Formatters.formatBytes(sessionRxBytes),
            icon = Icons.Rounded.ArrowDownward,
            accent = DownloadCyan,
            modifier = Modifier.weight(1f)
        )
        SpeedBox(
            label = "آپلود",
            speed = Formatters.formatSpeed(txSpeedBps),
            total = Formatters.formatBytes(sessionTxBytes),
            icon = Icons.Rounded.ArrowUpward,
            accent = UploadGold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SpeedBox(
    label: String,
    speed: String,
    total: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SmokedBurgundy)
            .border(1.dp, WineBorderSoft, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontFamily = LalezarFamily,
                    fontSize = 15.sp,
                    color = WarmIvory
                )
            }
            Text(
                text = total,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = speed,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = WarmIvory,
            maxLines = 1
        )
    }
}
