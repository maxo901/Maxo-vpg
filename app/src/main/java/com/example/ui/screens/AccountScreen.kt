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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MozillaAccountEntity
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.DeepMerlot
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorder
import com.example.ui.theme.WineBorderSoft
import com.example.util.Formatters

@Composable
fun AccountScreen(
    mozillaAccount: MozillaAccountEntity?,
    isBusy: Boolean,
    onAddMozillaAccount: () -> Unit,
    onOpenFirefoxAccounts: () -> Unit,
    onSyncFreeServers: () -> Unit,
    onRefreshMozillaServers: () -> Unit,
    onSignOutMozilla: () -> Unit,
    onImportConfFile: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onOpenManualDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = stringResource(R.string.mozilla_section_title),
            style = MaterialTheme.typography.headlineMedium,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Hero Mozilla Portal Artwork Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, WineBorder, RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_mozilla_portal),
                contentDescription = "پورتال امن حساب موزیلا",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianVoid.copy(alpha = 0.08f),
                            0.6f to ObsidianVoid.copy(alpha = 0.55f),
                            1f to ObsidianVoid.copy(alpha = 0.94f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = RoseGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OAuth PKCE رسمی موزیلا",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WarmIvory
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "بدون خواندن یا ذخیره رمز عبور · کلید خصوصی روی دستگاه می‌ماند",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseGold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (mozillaAccount != null) {
            // Connected Mozilla account details
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SmokedBurgundy)
                    .border(1.dp, ConnectedEmerald.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "متصل",
                        tint = ConnectedEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mozillaAccount.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Text(
                            text = mozillaAccount.email,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = RoseGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (mozillaAccount.isSubscribed) "اشتراک فعال Mozilla VPN · WireGuard" else "حساب موزیلا رایگان · FPN ۵۰ گیگ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mozillaAccount.isSubscribed) ConnectedEmerald else RoseGold.copy(alpha = 0.9f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (mozillaAccount.quotaLimitBytes > 0L) {
                    Text(
                        text = "سهمیه واقعی موزیلا: ${Formatters.formatBytes(mozillaAccount.quotaRemainingBytes)} باقی‌مانده از ${Formatters.formatBytes(mozillaAccount.quotaLimitBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ConnectedEmerald
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = "IP اختصاصی: ${mozillaAccount.allocatedIpv4}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "کلید عمومی دستگاه: ${Formatters.keyFingerprint(mozillaAccount.devicePublicKey)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRefreshMozillaServers,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = WarmIvory, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بروزرسانی سرورها")
                    }
                    OutlinedButton(
                        onClick = onSignOutMozilla,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out_mozilla), color = RoseGold)
                    }
                }
            }
        } else {
            // Primary CTA: Add Mozilla Account (opens hardened in-app WebView)
            Button(
                onClick = onAddMozillaAccount,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("add_mozilla_account_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = WarmIvory, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال دریافت کانفیگ‌های موزیلا…")
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_mozilla_account),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenFirefoxAccounts,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_mozilla_account_button")
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = RoseGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ساخت یا مدیریت حساب Firefox داخل برنامه", color = RoseGold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onSyncFreeServers,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_free_mozilla_servers_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = RoseGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("دریافت خودکار لیست سرورهای رایگان موزیلا", color = RoseGold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Honest transparency note regarding 50GB Firefox browser VPN vs paid Mozilla VPN
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DeepMerlot.copy(alpha = 0.35f))
                .border(1.dp, WineBorderSoft, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = RoseGold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.mozilla_plan_note),
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvory.copy(alpha = 0.9f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "افزودن مستقیم کانفیگ WireGuard",
            style = MaterialTheme.typography.titleLarge,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(10.dp))

        ImportOptionTile(
            title = stringResource(R.string.import_conf_file),
            subtitle = "انتخاب مستقیم فایل .conf از حافظه (بدون نیاز به دسترسی ذخیره‌سازی)",
            icon = Icons.Rounded.FileOpen,
            tag = "import_file_tile",
            onClick = onImportConfFile
        )
        Spacer(modifier = Modifier.height(10.dp))
        ImportOptionTile(
            title = stringResource(R.string.paste_conf_text),
            subtitle = "چسباندن متن [Interface] و [Peer] کانفیگ موزیلا یا WireGuard",
            icon = Icons.Rounded.ContentPaste,
            tag = "import_paste_tile",
            onClick = onOpenPasteDialog
        )
        Spacer(modifier = Modifier.height(10.dp))
        ImportOptionTile(
            title = stringResource(R.string.manual_server_entry),
            subtitle = "ثبت دستی کلیدها، آدرس IP، کشور و Endpoint سرور",
            icon = Icons.Rounded.EditNote,
            tag = "import_manual_tile",
            onClick = onOpenManualDialog
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ImportOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SmokedBurgundy.copy(alpha = 0.92f))
            .border(1.dp, WineBorderSoft, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(GarnetSurface)
                .border(1.dp, WineBorder, RoundedCornerShape(12.dp))
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = CrimsonGlow, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = WarmIvory)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
