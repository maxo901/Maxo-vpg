package com.example.network

import android.util.Base64
import com.example.data.CountryCatalog
import com.example.data.local.MozillaAccountEntity
import com.example.data.local.VpnServerEntity
import com.example.security.KeystoreCrypto
import com.wireguard.crypto.KeyPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class MozillaPkceSession(
    val codeVerifier: String,
    val codeChallenge: String,
    val callbackPort: Int,
    val loginUrl: String
)

sealed class MozillaSyncResult {
    data class Success(
        val account: MozillaAccountEntity,
        val servers: List<VpnServerEntity>,
        val infoMessageFa: String? = null
    ) : MozillaSyncResult()

    data class Error(val messageFa: String) : MozillaSyncResult()
}

/**
 * Integrates with Mozilla VPN's official desktop loopback PKCE OAuth flow
 * (`login/linux?code_challenge=...&code_challenge_method=S256&port=...`) which
 * avoids the `login/android` deep-link WebView error ("Oops! Something went wrong.")
 * and fetches real WireGuard device keys & relay servers when the account has an
 * active Mozilla VPN subscription.
 */
class MozillaVpnApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun createPkceSession(): MozillaPkceSession {
        val verifierBytes = ByteArray(32)
        val rng = SecureRandom()
        rng.nextBytes(verifierBytes)

        val verifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challengeBytes = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val port = 45000 + rng.nextInt(15000)

        val encodedChallenge = URLEncoder.encode(challenge, "UTF-8")
        // Do NOT append unsupported `state` param on /api/v2/vpn/login/* (Mozilla rejects it with "Oops!")
        val loginUrl = "$BASE_URL/api/v2/vpn/login/linux?code_challenge=$encodedChallenge&code_challenge_method=S256&port=$port"
        return MozillaPkceSession(
            codeVerifier = verifier,
            codeChallenge = challenge,
            callbackPort = port,
            loginUrl = loginUrl
        )
    }

    suspend fun completeLoginAndFetchServers(
        code: String,
        codeVerifier: String,
        deviceName: String = "MAXO-VPN-Android"
    ): MozillaSyncResult = withContext(Dispatchers.IO) {
        try {
            val verifyBody = JSONObject()
                .put("code", code)
                .put("code_verifier", codeVerifier)
                .toString()
                .toRequestBody(jsonMedia)

            val verifyReq = Request.Builder()
                .url("$BASE_URL/api/v2/vpn/login/verify")
                .header("Accept", "application/json")
                .post(verifyBody)
                .build()

            val (token, userObj) = http.newCall(verifyReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext MozillaSyncResult.Error(
                        "تأیید ورود موزیلا ناموفق بود (کد ${resp.code})."
                    )
                }
                val json = JSONObject(raw)
                val accessToken = json.optString("token")
                if (accessToken.isBlank()) {
                    return@withContext MozillaSyncResult.Error("توکن ورود از موزیلا دریافت نشد.")
                }
                accessToken to json.optJSONObject("user")
            }

            val email = userObj?.optString("email").orEmpty().ifBlank { "mozilla-user" }
            val displayName = userObj?.optString("display_name").orEmpty().ifBlank { email.substringBefore("@") }
            val isSubscribed = userObj?.optJSONObject("subscriptions")
                ?.optJSONObject("vpn")
                ?.optBoolean("active", false) ?: false

            val keyPair = KeyPair()
            val privateKeyBase64 = keyPair.privateKey.toBase64()
            val publicKeyBase64 = keyPair.publicKey.toBase64()
            val encryptedPrivateKey = KeystoreCrypto.encrypt(privateKeyBase64)
            val encryptedToken = KeystoreCrypto.encrypt(token)

            if (!isSubscribed) {
                val freeAccount = MozillaAccountEntity(
                    email = email,
                    displayName = displayName,
                    deviceName = deviceName,
                    devicePublicKey = publicKeyBase64,
                    allocatedIpv4 = "—",
                    allocatedIpv6 = "",
                    isSubscribed = false,
                    encryptedAccessToken = encryptedToken,
                    encryptedDevicePrivateKey = encryptedPrivateKey
                )
                return@withContext MozillaSyncResult.Success(
                    account = freeAccount,
                    servers = emptyList(),
                    infoMessageFa = "حساب $email تأیید شد، اما اشتراک فعال Mozilla VPN ندارد. طرح رایگان ۵۰ گیگ فقط داخل مرورگر فایرفاکس کار می‌کند و کلید WireGuard نمی‌دهد؛ برای اتصال سیستمی باید کانفیگ WireGuard واقعی وارد کنید."
                )
            }

            val devicePayload = JSONObject()
                .put("name", deviceName)
                .put("pubkey", publicKeyBase64)
                .toString()
                .toRequestBody(jsonMedia)

            val deviceReq = Request.Builder()
                .url("$BASE_URL/api/v1/vpn/device")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post(devicePayload)
                .build()

            val (ipv4, ipv6) = http.newCall(deviceReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val savedAccount = MozillaAccountEntity(
                        email = email,
                        displayName = displayName,
                        deviceName = deviceName,
                        devicePublicKey = publicKeyBase64,
                        allocatedIpv4 = "—",
                        allocatedIpv6 = "",
                        isSubscribed = true,
                        encryptedAccessToken = encryptedToken,
                        encryptedDevicePrivateKey = encryptedPrivateKey
                    )
                    return@withContext MozillaSyncResult.Success(
                        account = savedAccount,
                        servers = emptyList(),
                        infoMessageFa = "حساب تأیید شد اما ثبت دستگاه ناموفق بود (کد ${resp.code})."
                    )
                }
                val devJson = JSONObject(resp.body?.string().orEmpty())
                devJson.optString("ipv4_address").ifBlank { "10.64.0.2/32" } to devJson.optString("ipv6_address")
            }

            val clientAddresses = listOf(ipv4, ipv6).filter { it.isNotBlank() }.joinToString(", ")
            val servers = tryFetchWireGuardServers(token, encryptedPrivateKey, clientAddresses)

            val account = MozillaAccountEntity(
                email = email,
                displayName = displayName,
                deviceName = deviceName,
                devicePublicKey = publicKeyBase64,
                allocatedIpv4 = ipv4,
                allocatedIpv6 = ipv6,
                isSubscribed = true,
                encryptedAccessToken = encryptedToken,
                encryptedDevicePrivateKey = encryptedPrivateKey
            )
            MozillaSyncResult.Success(account = account, servers = servers)
        } catch (ex: Exception) {
            MozillaSyncResult.Error("خطای ارتباط با موزیلا: ${ex.localizedMessage ?: "شبکه را بررسی کنید."}")
        }
    }

    suspend fun refreshServers(account: MozillaAccountEntity): MozillaSyncResult =
        withContext(Dispatchers.IO) {
            val token = KeystoreCrypto.decrypt(account.encryptedAccessToken)
            if (token.isBlank()) {
                return@withContext MozillaSyncResult.Error("نشست موزیلا منقضی شده. دوباره وارد شوید.")
            }
            val clientAddresses = listOf(account.allocatedIpv4, account.allocatedIpv6)
                .filter { it.isNotBlank() && it != "—" }
                .joinToString(", ")
                .ifBlank { "10.64.0.2/32" }

            val servers = tryFetchWireGuardServers(token, account.encryptedDevicePrivateKey, clientAddresses)
            if (servers.isEmpty()) {
                MozillaSyncResult.Error("این حساب سرور WireGuard فعال ندارد.")
            } else {
                MozillaSyncResult.Success(
                    account = account.copy(isSubscribed = true, lastSyncedAt = System.currentTimeMillis()),
                    servers = servers
                )
            }
        }

    private fun tryFetchWireGuardServers(
        token: String,
        encryptedPrivateKey: String,
        clientAddresses: String
    ): List<VpnServerEntity> {
        return runCatching {
            val serversReq = Request.Builder()
                .url("$BASE_URL/api/v1/vpn/servers")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()

            http.newCall(serversReq).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val raw = resp.body?.string().orEmpty()
                parseWireGuardServersJson(raw, encryptedPrivateKey, clientAddresses)
            }
        }.getOrDefault(emptyList())
    }

    private fun parseWireGuardServersJson(
        rawJson: String,
        encryptedPrivateKey: String,
        clientAddresses: String
    ): List<VpnServerEntity> {
        val result = mutableListOf<VpnServerEntity>()
        val root = JSONObject(rawJson)
        val countries = root.optJSONArray("countries") ?: return emptyList()

        for (i in 0 until countries.length()) {
            val countryObj = countries.optJSONObject(i) ?: continue
            val code = countryObj.optString("code").uppercase()
            val countryInfo = CountryCatalog.infoFor(code)
            val cities = countryObj.optJSONArray("cities") ?: continue

            for (j in 0 until cities.length()) {
                val cityObj = cities.optJSONObject(j) ?: continue
                val cityName = cityObj.optString("name").ifBlank { cityObj.optString("code") }
                val servers = cityObj.optJSONArray("servers") ?: continue
                val firstActive = (0 until servers.length())
                    .mapNotNull { servers.optJSONObject(it) }
                    .firstOrNull { it.optString("public_key").isNotBlank() && it.optString("ipv4_addr_in").isNotBlank() }
                    ?: continue

                val hostname = firstActive.optString("hostname").ifBlank { cityName }
                val ip = firstActive.optString("ipv4_addr_in")
                val port = firstActive.optJSONArray("port_ranges")
                    ?.optJSONArray(0)
                    ?.optInt(0)
                    ?.takeIf { it in 1..65535 } ?: 51820
                val pubKey = firstActive.optString("public_key")
                val gateway = firstActive.optString("ipv4_gateway").ifBlank { "10.64.0.1" }

                result.add(
                    VpnServerEntity(
                        name = hostname,
                        countryCode = countryInfo.code,
                        countryName = countryInfo.persianName,
                        cityName = cityName,
                        endpointHost = ip,
                        endpointPort = port,
                        serverPublicKey = pubKey,
                        encryptedPrivateKey = encryptedPrivateKey,
                        clientAddresses = clientAddresses,
                        dns = gateway,
                        allowedIps = "0.0.0.0/0, ::/0",
                        mtu = 1280,
                        persistentKeepalive = 25,
                        source = VpnServerEntity.SOURCE_MOZILLA
                    )
                )
            }
        }
        return result
    }

    companion object {
        const val BASE_URL = "https://vpn.mozilla.org"
        const val FIREFOX_ACCOUNTS_PORTAL = "https://accounts.firefox.com"

        val ALLOWED_HTTPS_DOMAINS = listOf(
            "mozilla.org",
            "firefox.com",
            "mozilla.com",
            "google.com",
            "gstatic.com",
            "googleusercontent.com"
        )

        fun isAllowedHttpsHost(host: String): Boolean {
            val h = host.lowercase()
            return ALLOWED_HTTPS_DOMAINS.any { domain -> h == domain || h.endsWith(".$domain") }
        }
    }
}
