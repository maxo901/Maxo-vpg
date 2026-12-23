package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.components.QuotaMonitorCard
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeepMerlot
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianVoid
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
    Box(modifier = modifier.fillMaxSize()) {
        // Cinematic generated burgundy digital globe backdrop faded into obsidian
        Image(
            painter = painterResource(id = R.drawable.img_hero_globe),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .alpha(if (telemetry.state == ConnectionState.CONNECTED) 0.56f else 0.42f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.25f),
                        0.65f to ObsidianVoid.copy(alpha = 0.65f),
                        1f to ObsidianVoid.copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 600.dp)
        ) {
            // Brand header + Mozilla Account pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(CrimsonGlow, DeepMerlot))
                            )
                            .border(1.dp, RoseGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "M",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = WarmIvory
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "MAXO VPN",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = WarmIvory
                        )
                        Text(
                            text = if (telemetry.state == ConnectionState.CONNECTED) "WireGuard · رمزنگاری‌شده" else "موزیلا و WireGuard",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseGold.copy(alpha = 0.85f)
                        )
                    }
                }

                // Account pill (min 48.dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(SmokedBurgundy.copy(alpha = 0.90f))
                        .border(1.dp, WineBorder, RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenAccount)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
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
                            text = mozillaAccount?.displayName?.take(12) ?: "حساب موزیلا",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Session timer badge when active
            if (telemetry.state == ConnectionState.CONNECTED || telemetry.sessionDurationSec > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(GarnetSurface.copy(alpha = 0.85f))
                        .border(1.dp, WineBorderSoft, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (telemetry.state == ConnectionState.CONNECTED) ConnectedEmerald else RoseGold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = RoseGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = Formatters.formatDuration(telemetry.sessionDurationSec),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = WarmIvory
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(22.dp))
            }

            // Hero Animated Connection Orb
            ConnectionOrb(
                state = telemetry.state,
                onClick = onToggleConnection
            )

            // Local FPN HTTPS proxy badge when connected to free Mozilla node
            telemetry.localProxyEndpoint?.let { proxyAddr ->
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GarnetSurface.copy(alpha = 0.92f))
                        .border(1.dp, ConnectedEmerald.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "پروکسی محلی موزیلا فعال: $proxyAddr",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = ConnectedEmerald
                    )
                }
            }

            // Inline error message banner if connection failed
            telemetry.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF3A1119))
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

            Spacer(modifier = Modifier.height(18.dp))

            // Active Server Selector Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SmokedBurgundy.copy(alpha = 0.92f))
                    .border(1.dp, WineBorder, RoundedCornerShape(22.dp))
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GarnetSurface)
                                .border(1.dp, WineBorderSoft, RoundedCornerShape(14.dp))
                        ) {
                            Text(
                                text = selectedServer?.let { CountryCatalog.flagEmoji(it.countryCode) } ?: "🌐",
                                fontSize = 24.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedServer != null) "${selectedServer.countryName} · ${selectedServer.name}" else stringResource(R.string.no_server_selected),
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onSelectBest,
                        enabled = serverCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurgundyPrimary,
                            contentColor = WarmIvory,
                            disabledContainerColor = GarnetSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("select_best_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.select_best))
                    }

                    Button(
                        onClick = onOpenAccount,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GarnetSurface,
                            contentColor = RoseGold
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_add_mozilla_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = if (mozillaAccount != null) "مدیریت حساب" else "حساب موزیلا")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Upload & Download Speed Sparkline Cards
            LiveSpeedStrip(
                rxSpeedBps = telemetry.rxSpeedBps,
                txSpeedBps = telemetry.txSpeedBps,
                sessionRxBytes = telemetry.sessionRxBytes,
                sessionTxBytes = telemetry.sessionTxBytes,
                rxHistory = telemetry.rxHistory,
                txHistory = telemetry.txHistory
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 50 GB Monthly Quota Tracker
            QuotaMonitorCard(
                usedBytes = preferences.totalUsedBytes,
                quotaGb = preferences.monthlyQuotaGb
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
