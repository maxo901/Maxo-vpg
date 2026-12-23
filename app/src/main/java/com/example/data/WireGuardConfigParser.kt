package com.example.data

import com.example.data.local.VpnServerEntity
import com.example.security.KeystoreCrypto
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.StringReader

sealed class ConfigParseResult {
    data class Success(val server: VpnServerEntity) : ConfigParseResult()
    data class Error(val messageFa: String) : ConfigParseResult()
}

/**
 * Parses and validates standard WireGuard .conf files into Room entities while
 * encrypting private and preshared keys via Android Keystore.
 */
object WireGuardConfigParser {
    fun parse(
        rawConfig: String,
        displayName: String = "",
        countryCodeOverride: String = ""
    ): ConfigParseResult {
        val trimmed = rawConfig.trim()
        if (trimmed.isBlank()) {
            return ConfigParseResult.Error("متن کانفیگ خالی است.")
        }

        // Validate through the official WireGuard Config parser first
        val parsed = runCatching {
            Config.parse(BufferedReader(StringReader(trimmed)))
        }.getOrElse { ex ->
            return ConfigParseResult.Error("ساختار کانفیگ WireGuard معتبر نیست: ${ex.message ?: "خطای ناشناخته"}")
        }

        val peer = parsed.peers.firstOrNull()
            ?: return ConfigParseResult.Error("بخش [Peer] در فایل کانفیگ یافت نشد.")

        val endpoint = peer.endpoint.orElse(null)
            ?: return ConfigParseResult.Error("آدرس سرور (Endpoint) در بخش [Peer] تعریف نشده است.")

        val iface = parsed.`interface`
        val privateKeyBase64 = iface.keyPair.privateKey.toBase64()
        val presharedKeyBase64 = peer.preSharedKey.orElse(null)?.toBase64().orEmpty()
        val addresses = iface.addresses.joinToString(", ") { it.toString() }
        val dns = iface.dnsServers.joinToString(", ") { it.hostAddress ?: it.toString() }.ifBlank { "1.1.1.1" }
        val allowedIps = peer.allowedIps.joinToString(", ") { it.toString() }.ifBlank { "0.0.0.0/0, ::/0" }
        val mtu = iface.mtu.orElse(1280)
        val keepalive = peer.persistentKeepalive.orElse(25)

        val resolvedName = displayName.trim().ifBlank {
            endpoint.host.substringBefore(".wireguard").substringBefore(".relays").ifBlank { endpoint.host }
        }
        val code = countryCodeOverride.ifBlank { CountryCatalog.guessCodeFromName(resolvedName) }
        val country = CountryCatalog.infoFor(code)

        return ConfigParseResult.Success(
            VpnServerEntity(
                name = resolvedName,
                countryCode = country.code,
                countryName = country.persianName,
                cityName = endpoint.host,
                endpointHost = endpoint.host,
                endpointPort = endpoint.port,
                serverPublicKey = peer.publicKey.toBase64(),
                encryptedPrivateKey = KeystoreCrypto.encrypt(privateKeyBase64),
                encryptedPresharedKey = KeystoreCrypto.encrypt(presharedKeyBase64),
                clientAddresses = addresses.ifBlank { "10.64.0.2/32" },
                dns = dns,
                allowedIps = allowedIps,
                mtu = mtu,
                persistentKeepalive = keepalive,
                source = VpnServerEntity.SOURCE_WIREGUARD
            )
        )
    }

    fun buildConfigString(
        server: VpnServerEntity,
        dnsOverride: String? = null,
        bypassLan: Boolean = false
    ): String {
        val privateKey = KeystoreCrypto.decrypt(server.encryptedPrivateKey)
        val presharedKey = KeystoreCrypto.decrypt(server.encryptedPresharedKey)
        val dnsValue = dnsOverride?.trim().takeIf { !it.isNullOrEmpty() } ?: server.dns.ifBlank { "1.1.1.1" }
        val allowedIpsValue = if (bypassLan && server.allowedIps.contains("0.0.0.0/0")) {
            // Public IP ranges excluding private RFC1918 LAN subnets
            "0.0.0.0/5, 8.0.0.0/7, 11.0.0.0/8, 12.0.0.0/6, 16.0.0.0/4, 32.0.0.0/3, 64.0.0.0/2, 128.0.0.0/3, 160.0.0.0/5, 168.0.0.0/6, 172.0.0.0/12, 172.32.0.0/11, 172.64.0.0/10, 172.128.0.0/9, 173.0.0.0/8, 174.0.0.0/7, 176.0.0.0/4, 192.0.0.0/9, 192.128.0.0/11, 192.160.0.0/13, 192.169.0.0/16, 192.170.0.0/15, 192.172.0.0/14, 192.176.0.0/12, 192.192.0.0/10, 193.0.0.0/8, 194.0.0.0/7, 196.0.0.0/6, 200.0.0.0/5, 208.0.0.0/4, ::/0"
        } else {
            server.allowedIps.ifBlank { "0.0.0.0/0, ::/0" }
        }

        return buildString {
            appendLine("[Interface]")
            appendLine("PrivateKey = $privateKey")
            appendLine("Address = ${server.clientAddresses}")
            appendLine("DNS = $dnsValue")
            appendLine("MTU = ${server.mtu}")
            appendLine()
            appendLine("[Peer]")
            appendLine("PublicKey = ${server.serverPublicKey}")
            if (presharedKey.isNotBlank()) {
                appendLine("PresharedKey = $presharedKey")
            }
            appendLine("Endpoint = ${server.endpointHost}:${server.endpointPort}")
            appendLine("AllowedIPs = $allowedIpsValue")
            if (server.persistentKeepalive > 0) {
                appendLine("PersistentKeepalive = ${server.persistentKeepalive}")
            }
        }
    }

    fun buildManualConfig(
        privateKey: String,
        clientAddress: String,
        dns: String,
        serverPublicKey: String,
        endpoint: String,
        presharedKey: String = ""
    ): String {
        return buildString {
            appendLine("[Interface]")
            appendLine("PrivateKey = ${privateKey.trim()}")
            appendLine("Address = ${clientAddress.trim().ifBlank { "10.64.0.2/32" }}")
            appendLine("DNS = ${dns.trim().ifBlank { "1.1.1.1" }}")
            appendLine()
            appendLine("[Peer]")
            appendLine("PublicKey = ${serverPublicKey.trim()}")
            if (presharedKey.isNotBlank()) {
                appendLine("PresharedKey = ${presharedKey.trim()}")
            }
            appendLine("Endpoint = ${endpoint.trim()}")
            appendLine("AllowedIPs = 0.0.0.0/0, ::/0")
            appendLine("PersistentKeepalive = 25")
        }
    }
}
