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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MozillaAccountEntity
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LalezarFamily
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
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "حساب و کانفیگ‌ها",
            fontFamily = LalezarFamily,
            fontSize = 26.sp,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Honest status note
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SmokedBurgundy)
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
                text = "شفافیت واقعی: طرح رایگان ۵۰ گیگابایتی فایرفاکس فقط داخل مرورگر فایرفاکس فعال است و موزیلا کلید WireGuard آن را به اپلیکیشن‌های دیگر نمی‌دهد. برای اتصال سیستمی واقعی، فایل WireGuard (.conf) وارد کنید یا با حساب دارای اشتراک Mozilla VPN وارد شوید.",
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvory.copy(alpha = 0.9f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "افزودن کانفیگ واقعی WireGuard",
            fontFamily = LalezarFamily,
            fontSize = 19.sp,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(10.dp))

        ImportTile(
            title = stringResource(R.string.import_conf_file),
            subtitle = "انتخاب مستقیم فایل .conf از حافظه گوشی",
            icon = Icons.Rounded.FileOpen,
            tag = "import_file_tile",
            onClick = onImportConfFile
        )
        Spacer(modifier = Modifier.height(10.dp))
        ImportTile(
            title = stringResource(R.string.paste_conf_text),
            subtitle = "چسباندن متن [Interface] و [Peer]",
            icon = Icons.Rounded.ContentPaste,
            tag = "import_paste_tile",
            onClick = onOpenPasteDialog
        )
        Spacer(modifier = Modifier.height(10.dp))
        ImportTile(
            title = stringResource(R.string.manual_server_entry),
            subtitle = "ثبت دستی کلید، کشور و Endpoint",
            icon = Icons.Rounded.EditNote,
            tag = "import_manual_tile",
            onClick = onOpenManualDialog
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "اتصال اشتراک Mozilla VPN",
            fontFamily = LalezarFamily,
            fontSize = 19.sp,
            color = WarmIvory
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (mozillaAccount != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SmokedBurgundy)
                    .border(1.dp, if (mozillaAccount.isSubscribed) ConnectedEmerald.copy(alpha = 0.45f) else WineBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (mozillaAccount.isSubscribed) ConnectedEmerald else RoseGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mozillaAccount.displayName,
                            fontFamily = LalezarFamily,
                            fontSize = 18.sp,
                            color = WarmIvory
                        )
                        Text(
                            text = mozillaAccount.email,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = RoseGold
                        )
                        Text(
                            text = if (mozillaAccount.isSubscribed) "اشتراک فعال Mozilla VPN" else "حساب رایگان (بدون کلید WireGuard)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mozillaAccount.isSubscribed) ConnectedEmerald else RoseGold.copy(alpha = 0.85f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "کلید عمومی دستگاه: ${Formatters.keyFingerprint(mozillaAccount.devicePublicKey)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRefreshMozillaServers,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary, contentColor = WarmIvory),
                        shape = RoundedCornerShape(12.dp),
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
                        Text("بروزرسانی", fontFamily = LalezarFamily, fontSize = 15.sp)
                    }
                    OutlinedButton(
                        onClick = onSignOutMozilla,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("خروج", fontFamily = LalezarFamily, fontSize = 15.sp, color = RoseGold)
                    }
                }
            }
        } else {
            Button(
                onClick = onAddMozillaAccount,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_mozilla_account_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = WarmIvory, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال بررسی حساب…", fontFamily = LalezarFamily, fontSize = 16.sp)
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_mozilla_account),
                        fontFamily = LalezarFamily,
                        fontSize = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ImportTile(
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
            .clip(RoundedCornerShape(16.dp))
            .background(SmokedBurgundy)
            .border(1.dp, WineBorderSoft, RoundedCornerShape(16.dp))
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
        ) {
            Icon(icon, contentDescription = null, tint = CrimsonGlow, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontFamily = LalezarFamily, fontSize = 16.sp, color = WarmIvory)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
