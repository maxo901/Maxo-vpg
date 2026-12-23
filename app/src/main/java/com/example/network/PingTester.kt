package com.example.network

import com.example.data.local.VpnServerEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Measures real network round-trip latency to VPN server endpoints using TCP
 * handshake probes with fallback to ICMP reachability checks.
 */
object PingTester {
    private val probePorts = intArrayOf(443, 80)

    suspend fun measureLatencyMs(host: String, endpointPort: Int, timeoutMs: Int = 2200): Int =
        withContext(Dispatchers.IO) {
            val cleanHost = host.trim()
            if (cleanHost.isEmpty()) return@withContext VpnServerEntity.PING_UNREACHABLE

            val resolved = runCatching { InetAddress.getByName(cleanHost) }.getOrNull()
                ?: return@withContext VpnServerEntity.PING_UNREACHABLE

            // Try common TCP ports first (WireGuard endpoints run UDP, relays typically expose TCP 443/80)
            val portsToTry = (listOf(443, 80, endpointPort)).distinct().filter { it in 1..65535 }
            for (port in portsToTry) {
                val rtt = tcpConnectRtt(resolved, port, timeoutMs)
                if (rtt != null) return@withContext rtt
            }

            // Fallback to InetAddress reachability check
            val startNs = System.nanoTime()
            val reachable = runCatching { resolved.isReachable(timeoutMs) }.getOrDefault(false)
            if (reachable) {
                val ms = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
                return@withContext ms.coerceAtLeast(1)
            }

            VpnServerEntity.PING_UNREACHABLE
        }

    private fun tcpConnectRtt(address: InetAddress, port: Int, timeoutMs: Int): Int? {
        return runCatching {
            val socket = Socket()
            val startNs = System.nanoTime()
            socket.use {
                it.connect(InetSocketAddress(address, port), timeoutMs)
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt()
            elapsedMs.coerceAtLeast(1)
        }.getOrNull()
    }
}
