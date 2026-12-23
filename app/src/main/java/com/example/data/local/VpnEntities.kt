package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vpn_servers")
data class VpnServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val cityName: String,
    val endpointHost: String,
    val endpointPort: Int,
    val serverPublicKey: String = "",
    val encryptedPrivateKey: String = "",
    val encryptedPresharedKey: String = "",
    val clientAddresses: String = "",
    val dns: String = "1.1.1.1",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val mtu: Int = 1280,
    val persistentKeepalive: Int = 25,
    val source: String = SOURCE_WIREGUARD,
    val protocol: String = PROTOCOL_WIREGUARD,
    val lastPingMs: Int = PING_NOT_TESTED,
    val lastTestedAt: Long = 0L,
    val isSelected: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SOURCE_MOZILLA = "mozilla"
        const val SOURCE_MOZILLA_FREE = "mozilla_free"
        const val SOURCE_WIREGUARD = "wireguard"
        const val PROTOCOL_WIREGUARD = "wireguard"
        const val PROTOCOL_FPN_PROXY = "fpn_proxy"
        const val PING_NOT_TESTED = -1
        const val PING_UNREACHABLE = -2
    }
}

@Entity(tableName = "mozilla_accounts")
data class MozillaAccountEntity(
    @PrimaryKey val id: Int = 1,
    val email: String,
    val displayName: String,
    val deviceName: String,
    val devicePublicKey: String,
    val allocatedIpv4: String,
    val allocatedIpv6: String,
    val isSubscribed: Boolean,
    val encryptedAccessToken: String,
    val encryptedDevicePrivateKey: String,
    val encryptedFpnProxyToken: String = "",
    val quotaLimitBytes: Long = 0L,
    val quotaRemainingBytes: Long = 0L,
    val quotaResetAt: String = "",
    val lastSyncedAt: Long = System.currentTimeMillis()
)
