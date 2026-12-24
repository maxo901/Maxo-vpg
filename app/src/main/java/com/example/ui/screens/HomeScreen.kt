package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CountryCatalog
import com.example.data.local.MaxoPreferences
import com.example.data.local.MozillaAccountEntity
import com.example.data.local.VpnServerEntity
import com.example.ui.components.ConnectionOrb
import com.example.ui.components.LiveSpeedStrip
import com.example.ui.components.MaxoBrandLogo
import com.example.ui.components.QuotaMonitorCard
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LalezarFamily
import com.example.ui.theme.PingAmber
import com.example.ui.theme.RoseGold
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorder
import com.example.ui.theme.WineBorderSoft
import com.example.util.Formatters
import com.example.vpn.ConnectionState
import com.example.vpn.TunnelTelemetry

@Composable
fun HomeScreen(
    telemetry: TunnelTelemetry,
    selectedServer: VpnServerEntity?,
    serverCount: Int,
    mozillaAccount: MozillaAccountEntity?,
    preferences: MaxoPreferences,
    onToggleConnection: () -> Unit,
    onOpenServers: () -> Unit,
    onSelectBest: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
    ) {
        // Minimal top header: geometric M logo + account button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MaxoBrandLogo(showSubtitle = false)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(SmokedBurgundy)
                    .border(1.dp, WineBorderSoft, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenAccount)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("home_account_pill")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (mozillaAccount != null) Icons.Rounded.VerifiedUser else Icons.Rounded.PersonAdd,
                        contentDescription = stringResource(R.string.add_mozilla_account),
                        tint = if (mozillaAccount != null) ConnectedEmerald else RoseGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = mozillaAccount?.displayName?.take(12) ?: "حساب",
                        fontFamily = LalezarFamily,
                        fontSize = 14.sp,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))

        // Calm, bold circular connect button
        ConnectionOrb(
            state = telemetry.state,
            onClick = onToggleConnection
        )

        if (telemetry.state == ConnectionState.CONNECTED || telemetry.sessionDurationSec > 0L) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = Formatters.formatDuration(telemetry.sessionDurationSec),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 14.sp,
                color = RoseGold
            )
        }

        telemetry.errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF310F16))
                    .border(1.dp, CrimsonGlow.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmIvory
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Clean server selector card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SmokedBurgundy)
                .border(1.dp, WineBorder, RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenServers)
                .padding(16.dp)
                .testTag("active_server_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedServer?.let { CountryCatalog.flagEmoji(it.countryCode) } ?: "🌐",
                        fontSize = 26.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedServer?.let { "${it.countryName} · ${it.name}" }
                                ?: stringResource(R.string.no_server_selected),
                            fontFamily = LalezarFamily,
                            fontSize = 18.sp,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedServer?.let { "${it.endpointHost}:${it.endpointPort}" }
                                ?: stringResource(R.string.no_server_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedServer != null && selectedServer.lastPingMs > 0) {
                        val pingColor = when {
                            selectedServer.lastPingMs < 110 -> ConnectedEmerald
                            selectedServer.lastPingMs < 230 -> PingAmber
                            else -> CrimsonGlow
                        }
                        Text(
                            text = "${selectedServer.lastPingMs} ms",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = pingColor
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "انتخاب سرور",
                        tint = RoseGold
                    )
                }
            }

            if (serverCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onSelectBest,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurgundyPrimary,
                        contentColor = WarmIvory
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("select_best_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.select_best),
                        fontFamily = LalezarFamily,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Clean Download / Upload telemetry strip
        LiveSpeedStrip(
            rxSpeedBps = telemetry.rxSpeedBps,
            txSpeedBps = telemetry.txSpeedBps,
            sessionRxBytes = telemetry.sessionRxBytes,
            sessionTxBytes = telemetry.sessionTxBytes
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Clean 50 GB quota card
        QuotaMonitorCard(
            usedBytes = preferences.totalUsedBytes,
            quotaGb = preferences.monthlyQuotaGb
        )

        Spacer(modifier = Modifier.height(20.dp))
    }
}
