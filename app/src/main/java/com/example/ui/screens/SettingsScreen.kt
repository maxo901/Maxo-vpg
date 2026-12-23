package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MaxoPreferences
import com.example.ui.components.QuotaMonitorCard
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseGold
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorder
import com.example.ui.theme.WineBorderSoft
import com.example.util.Formatters
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: MaxoPreferences,
    onSetMonthlyQuotaGb: (Int) -> Unit,
    onResetUsage: () -> Unit,
    onSetShowLiveNotification: (Boolean) -> Unit,
    onSetParticlesEnabled: (Boolean) -> Unit,
    onSetBypassLan: (Boolean) -> Unit,
    onSetCustomDns: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dnsOptions = remember {
        listOf(
            "1.1.1.1" to "Cloudflare",
            "10.64.0.1" to "Mozilla/Mullvad",
            "9.9.9.9" to "Quad9",
            "8.8.8.8" to "Google"
        )
    }

    var sliderQuota by remember(preferences.monthlyQuotaGb) {
        mutableFloatStateOf(preferences.monthlyQuotaGb.toFloat())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(14.dp))

        QuotaMonitorCard(
            usedBytes = preferences.totalUsedBytes,
            quotaGb = preferences.monthlyQuotaGb
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Monthly usage breakdown + Quota Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SmokedBurgundy.copy(alpha = 0.92f))
                .border(1.dp, WineBorderSoft, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "دانلود کل ماه: ${Formatters.formatBytes(preferences.totalRxBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseGold
                )
                Text(
                    text = "آپلود کل ماه: ${Formatters.formatBytes(preferences.totalTxBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseGold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.pref_quota_limit),
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory
                )
                Text(
                    text = "${sliderQuota.roundToInt()} GB",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonGlow
                )
            }
            Slider(
                value = sliderQuota,
                onValueChange = { sliderQuota = it },
                valueRange = 10f..250f,
                steps = 23,
                onValueChangeFinished = { onSetMonthlyQuotaGb(sliderQuota.roundToInt()) },
                colors = SliderDefaults.colors(
                    thumbColor = CrimsonGlow,
                    activeTrackColor = CrimsonGlow,
                    inactiveTrackColor = GarnetSurface
                )
            )
            OutlinedButton(
                onClick = onResetUsage,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_usage_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.reset_usage))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Toggles card
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SmokedBurgundy.copy(alpha = 0.92f))
                .border(1.dp, WineBorderSoft, RoundedCornerShape(20.dp))
                .padding(vertical = 6.dp)
        ) {
            SettingToggleRow(
                title = stringResource(R.string.pref_live_notification),
                subtitle = "نمایش سرعت دانلود و آپلود لحظه‌ای در نوار اعلان",
                icon = Icons.Rounded.NotificationsActive,
                checked = preferences.showLiveNotification,
                onCheckedChange = onSetShowLiveNotification,
                tag = "toggle_live_notification"
            )
            SettingToggleRow(
                title = stringResource(R.string.pref_particles),
                subtitle = "پارتیکل‌های متحرک شرابی در پس‌زمینه برنامه",
                icon = Icons.Rounded.AutoAwesome,
                checked = preferences.particlesEnabled,
                onCheckedChange = onSetParticlesEnabled,
                tag = "toggle_particles"
            )
            SettingToggleRow(
                title = stringResource(R.string.pref_bypass_lan),
                subtitle = "ترافیک دستگاه‌های شبکه محلی بدون عبور از تونل",
                icon = Icons.Rounded.Lan,
                checked = preferences.bypassLan,
                onCheckedChange = onSetBypassLan,
                tag = "toggle_bypass_lan"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // DNS Selector Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SmokedBurgundy.copy(alpha = 0.92f))
                .border(1.dp, WineBorderSoft, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Dns, contentDescription = null, tint = RoseGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pref_dns_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dnsOptions.forEach { (ip, label) ->
                    val selected = preferences.customDns == ip
                    FilterChip(
                        selected = selected,
                        onClick = { onSetCustomDns(ip) },
                        label = {
                            Text(
                                text = "$label ($ip)",
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BurgundyPrimary,
                            selectedLabelColor = WarmIvory,
                            containerColor = GarnetSurface,
                            labelColor = RoseGold
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = WineBorderSoft,
                            selectedBorderColor = CrimsonGlow
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Honest Security Summary
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GarnetSurface.copy(alpha = 0.85f))
                .border(1.dp, WineBorder, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BurgundyPrimary.copy(alpha = 0.25f))
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = RoseGold, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.security_info_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.security_info_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = RoseGold, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WarmIvory)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WarmIvory,
                checkedTrackColor = CrimsonGlow,
                uncheckedTrackColor = GarnetSurface
            )
        )
    }
}
