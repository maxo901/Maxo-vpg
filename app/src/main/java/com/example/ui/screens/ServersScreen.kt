package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CountryCatalog
import com.example.data.local.VpnServerEntity
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PingAmber
import com.example.ui.theme.RoseGold
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorder
import com.example.ui.theme.WineBorderSoft

@Composable
fun ServersScreen(
    servers: List<VpnServerEntity>,
    searchQuery: String,
    isTestingPings: Boolean,
    onSearchChange: (String) -> Unit,
    onTestAllPings: () -> Unit,
    onSelectBest: () -> Unit,
    onSelectServer: (VpnServerEntity) -> Unit,
    onDeleteServer: (VpnServerEntity) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenImportFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bestPingId = remember(servers) {
        servers.filter { it.lastPingMs > 0 }.minByOrNull { it.lastPingMs }?.id
    }

    val filtered = remember(servers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) servers
        else servers.filter {
            it.name.lowercase().contains(q) ||
                it.countryName.lowercase().contains(q) ||
                it.cityName.lowercase().contains(q) ||
                it.countryCode.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = stringResource(R.string.servers_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = WarmIvory
                )
                Text(
                    text = "${servers.size} سرور ثبت‌شده · تست پینگ واقعی",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenImportFile,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(BurgundyPrimary)
                    .testTag("add_server_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.import_config),
                    tint = WarmIvory
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (servers.isNotEmpty()) {
            // Search box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.search_servers_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RoseGold) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SmokedBurgundy,
                    unfocusedContainerColor = SmokedBurgundy,
                    focusedBorderColor = CrimsonGlow,
                    unfocusedBorderColor = WineBorderSoft
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Ping & Auto-select Best bar
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onTestAllPings,
                    enabled = !isTestingPings,
                    colors = ButtonDefaults.buttonColors(containerColor = GarnetSurface, contentColor = RoseGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("test_all_pings_button")
                ) {
                    if (isTestingPings) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = RoseGold,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTestingPings) stringResource(R.string.testing_pings) else stringResource(R.string.test_all_pings))
                }

                Button(
                    onClick = onSelectBest,
                    enabled = !isTestingPings,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("servers_select_best_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.select_best))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { server ->
                    ServerItemCard(
                        server = server,
                        isBestPing = server.id == bestPingId,
                        onSelect = { onSelectServer(server) },
                        onDelete = { onDeleteServer(server) }
                    )
                }
            }
        } else {
            // Atmospheric Empty State with custom generated illustration
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 36.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_servers),
                    contentDescription = stringResource(R.string.empty_servers_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, WineBorder, RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.empty_servers_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = WarmIvory
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_servers_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onOpenAccount,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حساب موزیلا")
                    }
                    Button(
                        onClick = onOpenImportFile,
                        colors = ButtonDefaults.buttonColors(containerColor = GarnetSurface, contentColor = RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فایل .conf")
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerItemCard(
    server: VpnServerEntity,
    isBestPing: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val flag = CountryCatalog.flagEmoji(server.countryCode)
    val pingText = when (server.lastPingMs) {
        VpnServerEntity.PING_NOT_TESTED -> "—"
        VpnServerEntity.PING_UNREACHABLE -> "Timeout"
        else -> "${server.lastPingMs} ms"
    }
    val pingColor = when {
        server.lastPingMs <= 0 && server.lastPingMs != VpnServerEntity.PING_NOT_TESTED -> CrimsonGlow
        server.lastPingMs in 1..109 -> ConnectedEmerald
        server.lastPingMs in 110..229 -> PingAmber
        server.lastPingMs >= 230 -> CrimsonGlow
        else -> RoseGold
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (server.isSelected) GarnetSurface else SmokedBurgundy.copy(alpha = 0.9f))
            .border(
                width = if (server.isSelected) 1.5.dp else 1.dp,
                color = if (server.isSelected) CrimsonGlow else WineBorderSoft,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onSelect)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            .testTag("server_card_${server.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SmokedBurgundy)
                .border(1.dp, WineBorderSoft, RoundedCornerShape(12.dp))
        ) {
            Text(text = flag, fontSize = 22.sp)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${server.countryName} · ${server.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isBestPing) {
                    Text(
                        text = stringResource(R.string.best_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = ConnectedEmerald,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ConnectedEmerald.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val sourceBadge = when {
                server.protocol == VpnServerEntity.PROTOCOL_FPN_PROXY -> "Mozilla Free · FPN"
                server.source == VpnServerEntity.SOURCE_MOZILLA -> "Mozilla · WireGuard"
                else -> "WireGuard"
            }
            Text(
                text = "${server.endpointHost}:${server.endpointPort}  •  $sourceBadge",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = pingText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = pingColor,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        if (server.isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "انتخاب شده",
                tint = ConnectedEmerald,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(20.dp)
            )
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "حذف سرور",
                tint = RoseGold.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
