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
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class MozillaPkceSession(
    val codeVerifier: String,
    val codeChallenge: String,
    val state: String,
    val loginUrl: String
)

private data class FpnStatusBundle(
    val proxyToken: String,
    val quotaLimitBytes: Long,
    val quotaRemainingBytes: Long,
    val quotaResetAt: String
)

sealed class MozillaSyncResult {
    data class Success(
        val account: MozillaAccountEntity,
        val wireGuardServers: List<VpnServerEntity>,
        val fpnServers: List<VpnServerEntity>,
        val infoMessageFa: String? = null
    ) : MozillaSyncResult()

    data class Error(val messageFa: String) : MozillaSyncResult()
}

/**
 * Integrates with BOTH:
 * 1) Paid Mozilla VPN WireGuard API (`/api/v1/vpn/device`, `/api/v1/vpn/servers`)
 * 2) Free Firefox 50 GB IP Protection API (`/api/v1/fpn/activate`, `/api/v1/fpn/status`,
 *    `/api/v1/fpn/token`) and Mozilla's public Remote Settings `vpn-serverlist` collection.
 *
 * Never requests, reads, or stores user passwords.
 */
class MozillaVpnApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val emptyJsonBody = "{}".toRequestBody(jsonMedia)

    fun createPkceSession(): MozillaPkceSession {
        val verifierBytes = ByteArray(32)
        val stateBytes = ByteArray(16)
        val rng = SecureRandom()
        rng.nextBytes(verifierBytes)
        rng.nextBytes(stateBytes)

        val verifier = Base64.encodeToString(verifierBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val state = Base64.encodeToString(stateBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challengeBytes = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        val encodedChallenge = URLEncoder.encode(challenge, "UTF-8")
        val encodedState = URLEncoder.encode(state, "UTF-8")
        val loginUrl = "$BASE_URL/api/v2/vpn/login/android?code_challenge=$encodedChallenge&code_challenge_method=S256&state=$encodedState"
        return MozillaPkceSession(
            codeVerifier = verifier,
            codeChallenge = challenge,
            state = state,
            loginUrl = loginUrl
        )
    }

    /**
     * Fetches the live public Firefox IP Protection server catalog from Mozilla Remote Settings.
     * Filters out quarantined servers and maps countries, flags, hostnames, and ports.
     */
    suspend fun fetchRemoteSettingsServers(): List<VpnServerEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(REMOTE_SETTINGS_SERVERLIST_URL)
                .header("Accept", "application/json")
                .get()
                .build()

            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val raw = resp.body?.string().orEmpty()
                parseRemoteSettingsJson(raw)
            }
        }.getOrDefault(emptyList())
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
                        "تأیید ورود موزیلا ناموفق بود (کد ${resp.code}). لطفاً دوباره وارد شوید."
                    )
                }
                val json = JSONObject(raw)
                val accessToken = json.optString("token")
                if (accessToken.isBlank()) {
                    return@withContext MozillaSyncResult.Error("توکن احراز هویت از سرور موزیلا دریافت نشد.")
                }
                accessToken to json.optJSONObject("user")
            }

            val email = userObj?.optString("email").orEmpty().ifBlank { "mozilla-user" }
            val displayName = userObj?.optString("display_name").orEmpty().ifBlank { email.substringBefore("@") }
            val subscriptions = userObj?.optJSONObject("subscriptions")
            val isSubscribed = subscriptions?.optJSONObject("vpn")?.optBoolean("active", false) ?: false

            // Generate local Curve25519 keypair; private key never leaves the device
            val keyPair = KeyPair()
            val privateKeyBase64 = keyPair.privateKey.toBase64()
            val publicKeyBase64 = keyPair.publicKey.toBase64()
            val encryptedPrivateKey = KeystoreCrypto.encrypt(privateKeyBase64)
            val encryptedToken = KeystoreCrypto.encrypt(token)

            var ipv4 = "—"
            var ipv6 = ""
            val wireGuardServers = mutableListOf<VpnServerEntity>()

            if (isSubscribed) {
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

                runCatching {
                    http.newCall(deviceReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val devJson = JSONObject(resp.body?.string().orEmpty())
                            ipv4 = devJson.optString("ipv4_address").ifBlank { "10.64.0.2/32" }
                            ipv6 = devJson.optString("ipv6_address")
                        }
                    }
                }

                val clientAddresses = listOf(ipv4, ipv6)
                    .filter { it.isNotBlank() && it != "—" }
                    .joinToString(", ")
                    .ifBlank { "10.64.0.2/32" }

                wireGuardServers.addAll(tryFetchWireGuardServers(token, encryptedPrivateKey, clientAddresses))
            }

            // Always try activating & syncing the free Firefox 50 GB IP Protection tier
            val fpnBundle = activateAndFetchFpn(token)
            val fpnServers = fetchRemoteSettingsServers()

            val account = MozillaAccountEntity(
                email = email,
                displayName = displayName,
                deviceName = deviceName,
                devicePublicKey = publicKeyBase64,
                allocatedIpv4 = ipv4,
                allocatedIpv6 = ipv6,
                isSubscribed = isSubscribed || wireGuardServers.isNotEmpty(),
                encryptedAccessToken = encryptedToken,
                encryptedDevicePrivateKey = encryptedPrivateKey,
                encryptedFpnProxyToken = KeystoreCrypto.encrypt(fpnBundle.proxyToken),
                quotaLimitBytes = fpnBundle.quotaLimitBytes,
                quotaRemainingBytes = fpnBundle.quotaRemainingBytes,
                quotaResetAt = fpnBundle.quotaResetAt
            )

            val totalCount = wireGuardServers.size + fpnServers.size
            val infoMsg = when {
                wireGuardServers.isNotEmpty() -> null
                fpnServers.isNotEmpty() && fpnBundle.proxyToken.isNotBlank() ->
                    "حساب $email اضافه شد و ${fpnServers.size} سرور رایگان موزیلا (پروکسی HTTPS/FPN) آماده اتصال و تست پینگ هستند."
                fpnServers.isNotEmpty() ->
                    "حساب $email اضافه شد و ${fpnServers.size} سرور از لیست عمومی موزیلا دریافت شد. برای دریافت توکن اتصال، در بخش حساب روی «بروزرسانی سرورها» بزنید."
                totalCount == 0 ->
                    "حساب $email اضافه شد، اما فعلاً پاسخی از سرورهای لیست موزیلا دریافت نشد."
                else -> null
            }

            MozillaSyncResult.Success(
                account = account,
                wireGuardServers = wireGuardServers,
                fpnServers = fpnServers,
                infoMessageFa = infoMsg
            )
        } catch (ex: Exception) {
            MozillaSyncResult.Error(
                "خطا در ارتباط با سرور موزیلا: ${ex.localizedMessage ?: "اتصال اینترنت را بررسی کنید."}"
            )
        }
    }

    suspend fun refreshServers(account: MozillaAccountEntity): MozillaSyncResult =
        withContext(Dispatchers.IO) {
            val token = KeystoreCrypto.decrypt(account.encryptedAccessToken)
            if (token.isBlank()) {
                return@withContext MozillaSyncResult.Error("نشست موزیلا منقضی شده است. لطفاً دوباره وارد شوید.")
            }
            val clientAddresses = listOf(account.allocatedIpv4, account.allocatedIpv6)
                .filter { it.isNotBlank() && it != "—" }
                .joinToString(", ")
                .ifBlank { "10.64.0.2/32" }

            runCatching {
                val wgServers = if (account.isSubscribed) {
                    tryFetchWireGuardServers(token, account.encryptedDevicePrivateKey, clientAddresses)
                } else emptyList()

                val fpnBundle = activateAndFetchFpn(token)
                val fpnServers = fetchRemoteSettingsServers()

                val updatedAccount = account.copy(
                    encryptedFpnProxyToken = if (fpnBundle.proxyToken.isNotBlank()) {
                        KeystoreCrypto.encrypt(fpnBundle.proxyToken)
                    } else account.encryptedFpnProxyToken,
                    quotaLimitBytes = if (fpnBundle.quotaLimitBytes > 0L) fpnBundle.quotaLimitBytes else account.quotaLimitBytes,
                    quotaRemainingBytes = if (fpnBundle.quotaLimitBytes > 0L) fpnBundle.quotaRemainingBytes else account.quotaRemainingBytes,
                    quotaResetAt = fpnBundle.quotaResetAt.ifBlank { account.quotaResetAt },
                    lastSyncedAt = System.currentTimeMillis()
                )

                MozillaSyncResult.Success(
                    account = updatedAccount,
                    wireGuardServers = wgServers,
                    fpnServers = fpnServers
                )
            }.getOrElse { ex ->
                MozillaSyncResult.Error("خطای شبکه در بروزرسانی سرورها: ${ex.localizedMessage ?: "نامشخص"}")
            }
        }

    private fun activateAndFetchFpn(token: String): FpnStatusBundle {
        var quotaLimit = 0L
        var quotaRemaining = 0L
        var quotaReset = ""
        var proxyToken = ""

        // 1. Activate FPN / IP Protection on this Mozilla account
        runCatching {
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/fpn/activate")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post(emptyJsonBody)
                .build()
            http.newCall(req).execute().use { resp ->
                resp.header("X-Quota-Limit")?.toLongOrNull()?.let { quotaLimit = it }
                resp.header("X-Quota-Remaining")?.toLongOrNull()?.let { quotaRemaining = it }
                resp.header("X-Quota-Reset")?.let { quotaReset = it }
            }
        }

        // 2. Query FPN status for real X-Quota-* headers
        runCatching {
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/fpn/status")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                resp.header("X-Quota-Limit")?.toLongOrNull()?.let { quotaLimit = it }
                resp.header("X-Quota-Remaining")?.toLongOrNull()?.let { quotaRemaining = it }
                resp.header("X-Quota-Reset")?.let { quotaReset = it }
            }
        }

        // 3. Request short-lived ProxyPass JWT token
        runCatching {
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/fpn/token")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .post(emptyJsonBody)
                .build()
            http.newCall(req).execute().use { resp ->
                resp.header("X-Quota-Limit")?.toLongOrNull()?.let { quotaLimit = it }
                resp.header("X-Quota-Remaining")?.toLongOrNull()?.let { quotaRemaining = it }
                resp.header("X-Quota-Reset")?.let { quotaReset = it }
                if (resp.isSuccessful) {
                    val bodyStr = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    proxyToken = json?.optString("token").orEmpty()
                        .ifBlank { json?.optString("proxy_token").orEmpty() }
                        .ifBlank { resp.header("Proxy-Authorization").orEmpty().removePrefix("Bearer ").trim() }
                }
            }
        }

        return FpnStatusBundle(
            proxyToken = proxyToken,
            quotaLimitBytes = quotaLimit,
            quotaRemainingBytes = quotaRemaining,
            quotaResetAt = quotaReset
        )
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

    private fun parseRemoteSettingsJson(rawJson: String): List<VpnServerEntity> {
        val result = mutableListOf<VpnServerEntity>()
        val root = JSONObject(rawJson)
        val data = root.optJSONArray("data") ?: return emptyList()

        for (i in 0 until data.length()) {
            val record = data.optJSONObject(i) ?: continue
            val countryCode = record.optString("code")
                .ifBlank { record.optString("country_code") }
                .ifBlank { record.optString("country") }
                .uppercase()
            val countryInfo = CountryCatalog.infoFor(countryCode)
            val fallbackCityName = record.optString("name").ifBlank { countryInfo.persianName }

            val cities = record.optJSONArray("cities")
            if (cities != null && cities.length() > 0) {
                for (j in 0 until cities.length()) {
                    val cityObj = cities.optJSONObject(j) ?: continue
                    val cityName = cityObj.optString("name").ifBlank { cityObj.optString("code") }
                    val servers = cityObj.optJSONArray("servers") ?: JSONArray()
                    val picked = pickHealthyFpnServer(servers) ?: continue
                    result.add(buildFpnEntity(picked, countryInfo.code, countryInfo.persianName, cityName))
                }
            } else {
                // Flat record schema support
                if (record.optBoolean("quarantined", false)) continue
                val host = record.optString("hostname")
                    .ifBlank { record.optString("host") }
                if (host.isBlank()) continue
                val port = record.optInt("port").takeIf { it in 1..65535 } ?: 443
                result.add(
                    VpnServerEntity(
                        name = host.substringBefore(".m1.fastly").ifBlank { fallbackCityName },
                        countryCode = countryInfo.code,
                        countryName = countryInfo.persianName,
                        cityName = fallbackCityName,
                        endpointHost = host,
                        endpointPort = port,
                        source = VpnServerEntity.SOURCE_MOZILLA_FREE,
                        protocol = VpnServerEntity.PROTOCOL_FPN_PROXY
                    )
                )
            }
        }
        return result.distinctBy { "${it.endpointHost}:${it.endpointPort}" }
    }

    private fun pickHealthyFpnServer(servers: JSONArray): JSONObject? {
        return (0 until servers.length())
            .mapNotNull { servers.optJSONObject(it) }
            .firstOrNull { srv ->
                !srv.optBoolean("quarantined", false) &&
                    srv.optString("hostname").isNotBlank()
            }
    }

    private fun buildFpnEntity(
        serverObj: JSONObject,
        countryCode: String,
        countryNameFa: String,
        cityName: String
    ): VpnServerEntity {
        val host = serverObj.optString("hostname")
        val port = serverObj.optInt("port").takeIf { it in 1..65535 }
            ?: serverObj.optJSONArray("port_ranges")?.optJSONArray(0)?.optInt(0)?.takeIf { it in 1..65535 }
            ?: 2499
        val label = cityName.ifBlank { host.substringBefore(".") }
        return VpnServerEntity(
            name = label,
            countryCode = countryCode,
            countryName = countryNameFa,
            cityName = cityName,
            endpointHost = host,
            endpointPort = port,
            source = VpnServerEntity.SOURCE_MOZILLA_FREE,
            protocol = VpnServerEntity.PROTOCOL_FPN_PROXY
        )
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
                        source = VpnServerEntity.SOURCE_MOZILLA,
                        protocol = VpnServerEntity.PROTOCOL_WIREGUARD
                    )
                )
            }
        }
        return result
    }

    companion object {
        const val BASE_URL = "https://vpn.mozilla.org"
        const val FIREFOX_ACCOUNTS_PORTAL = "https://accounts.firefox.com"
        const val REMOTE_SETTINGS_SERVERLIST_URL =
            "https://firefox.settings.services.mozilla.com/v1/buckets/main/collections/vpn-serverlist/records"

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
