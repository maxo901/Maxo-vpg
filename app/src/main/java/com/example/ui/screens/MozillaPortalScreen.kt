package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.network.MozillaVpnApiClient
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseGold
import com.example.ui.theme.VelvetWine
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WineBorderSoft

/**
 * Hardened in-app WebView for official Mozilla Account / VPN OAuth PKCE authentication.
 * - Supports full email + password + verification code & Google/Gmail SSO flows over HTTPS.
 * - Catches OAuth PKCE callback codes across HTTPS and `mozilla-vpn://` custom redirect schemes.
 * - Disables file/content access and never injects JS or reads user passwords.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MozillaPortalScreen(
    initialUrl: String,
    isPkceLogin: Boolean,
    expectedState: String?,
    onAuthCodeReceived: (String) -> Unit,
    onClose: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(10) }
    var codeHandled by remember { mutableStateOf(false) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    fun tryExtractAuthCode(uri: Uri): Boolean {
        if (!isPkceLogin || codeHandled) return false
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) return false

        val isCallback = scheme == "mozilla-vpn" ||
            scheme == "mozillavpn" ||
            host == "127.0.0.1" ||
            host == "localhost" ||
            (host == "vpn.mozilla.org" && uri.path.orEmpty().contains("login/success"))

        if (!isCallback) return false

        val returnedState = uri.getQueryParameter("state")
        if (!expectedState.isNullOrBlank() && !returnedState.isNullOrBlank() && returnedState != expectedState) {
            return false
        }

        codeHandled = true
        onAuthCodeReceived(code)
        return true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Secure browser chrome header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(VelvetWine)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_mozilla_portal_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن پورتال", tint = WarmIvory)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GarnetSurface)
                    .border(1.dp, WineBorderSoft, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "HTTPS امن",
                    tint = ConnectedEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = runCatching { Uri.parse(currentUrl).host ?: currentUrl }.getOrDefault(currentUrl),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.testTag("reload_mozilla_portal_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "بارگذاری مجدد", tint = RoseGold)
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = CrimsonGlow,
                trackColor = GarnetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }

        Text(
            text = if (isPkceLogin) {
                "جیمیل، رمز عبور و کد تأیید ایمیل را در صفحه رسمی موزیلا وارد کنید؛ پس از ورود، حساب به‌صورت خودکار اضافه می‌شود."
            } else {
                "مدیریت یا ساخت حساب رسمی Firefox داخل برنامه (رمز عبور شما هرگز خوانده یا ذخیره نمی‌شود)."
            },
            style = MaterialTheme.typography.bodySmall,
            color = RoseGold,
            modifier = Modifier
                .fillMaxWidth()
                .background(VelvetWine)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewRef = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return true
                            if (tryExtractAuthCode(uri)) return true

                            val scheme = uri.scheme?.lowercase().orEmpty()
                            val host = uri.host?.lowercase().orEmpty()
                            val isAllowed = scheme == "https" && MozillaVpnApiClient.isAllowedHttpsHost(host)
                            if (isAllowed) {
                                currentUrl = uri.toString()
                                return false
                            }
                            return true
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                val uri = runCatching { Uri.parse(url) }.getOrNull()
                                if (uri != null && tryExtractAuthCode(uri)) return
                                currentUrl = url
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) {
                                val uri = runCatching { Uri.parse(url) }.getOrNull()
                                if (uri != null && tryExtractAuthCode(uri)) return
                                currentUrl = url
                            }
                        }
                    }

                    loadUrl(initialUrl)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        )
    }
}
