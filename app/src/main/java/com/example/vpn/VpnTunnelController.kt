package com.example.vpn

import android.content.Context
import android.net.TrafficStats
import com.example.data.CountryCatalog
import com.example.data.VpnRepository
import com.example.data.WireGuardConfigParser
import com.example.data.local.VpnServerEntity
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.StringReader

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING,
    ERROR
}

data class TunnelTelemetry(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val activeServerId: Long? = null,
    val activeServerName: String = "",
    val activeCountryFlag: String = "🌐",
    val activeEndpoint: String = "",
    val rxSpeedBps: Long = 0L,
    val txSpeedBps: Long = 0L,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val sessionDurationSec: Long = 0L,
    val errorMessage: String? = null
)

class VpnTunnelController(
    private val context: Context,
    private val repository: VpnRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val backend: GoBackend by lazy { GoBackend(context.applicationContext) }

    private val _telemetry = MutableStateFlow(TunnelTelemetry())
    val telemetry: StateFlow<TunnelTelemetry> = _telemetry.asStateFlow()

    private var monitorJob: Job? = null
    private var connectedAtMs: Long = 0L
    private var lastSampleTimeMs: Long = 0L
    private var lastRxBytes: Long = 0L
    private var lastTxBytes: Long = 0L

    private val maxoTunnel = object : Tunnel {
        override fun getName(): String = "maxo0"

        override fun onStateChange(newState: Tunnel.State) {
            when (newState) {
                Tunnel.State.UP -> {
                    _telemetry.update { it.copy(state = ConnectionState.CONNECTED, errorMessage = null) }
                }
                Tunnel.State.DOWN -> {
                    if (_telemetry.value.state != ConnectionState.ERROR) {
                        _telemetry.update {
                            it.copy(
                                state = ConnectionState.DISCONNECTED,
                                rxSpeedBps = 0L,
                                txSpeedBps = 0L
                            )
                        }
                    }
                }
                Tunnel.State.TOGGLE -> Unit
            }
        }
    }

    fun isVpnPermissionNeeded(): Boolean = GoBackend.VpnService.prepare(context) != null

    fun prepareVpnIntent() = GoBackend.VpnService.prepare(context)

    fun connect(server: VpnServerEntity) {
        if (_telemetry.value.state == ConnectionState.CONNECTING) return
        scope.launch {
            val prefs = repository.preferences.first()
            val flag = CountryCatalog.flagEmoji(server.countryCode)
            _telemetry.update {
                it.copy(
                    state = ConnectionState.CONNECTING,
                    activeServerId = server.id,
                    activeServerName = "${server.countryName} · ${server.name}",
                    activeCountryFlag = flag,
                    activeEndpoint = "${server.endpointHost}:${server.endpointPort}",
                    rxSpeedBps = 0L,
                    txSpeedBps = 0L,
                    sessionRxBytes = 0L,
                    sessionTxBytes = 0L,
                    sessionDurationSec = 0L,
                    errorMessage = null
                )
            }

            try {
                val wgConfigText = WireGuardConfigParser.buildConfigString(
                    server = server,
                    dnsOverride = prefs.customDns,
                    bypassLan = prefs.bypassLan
                )
                val wgConfig = Config.parse(BufferedReader(StringReader(wgConfigText)))

                withContext(Dispatchers.IO) {
                    backend.setState(maxoTunnel, Tunnel.State.UP, wgConfig)
                }

                connectedAtMs = System.currentTimeMillis()
                lastSampleTimeMs = connectedAtMs
                lastRxBytes = 0L
                lastTxBytes = 0L

                _telemetry.update { it.copy(state = ConnectionState.CONNECTED, errorMessage = null) }
                if (prefs.showLiveNotification) {
                    MaxoVpnMonitorService.start(context)
                }
                startTelemetryLoop()
            } catch (ex: Exception) {
                stopTelemetryLoop()
                MaxoVpnMonitorService.stop(context)
                _telemetry.update {
                    it.copy(
                        state = ConnectionState.ERROR,
                        errorMessage = "اتصال برقرار نشد: ${ex.localizedMessage ?: "کانفیگ WireGuard یا اینترنت را بررسی کنید."}"
                    )
                }
            }
        }
    }

    fun disconnect() {
        val current = _telemetry.value.state
        if (current == ConnectionState.DISCONNECTED || current == ConnectionState.DISCONNECTING) return
        scope.launch {
            _telemetry.update { it.copy(state = ConnectionState.DISCONNECTING) }
            stopTelemetryLoop()
            runCatching { backend.setState(maxoTunnel, Tunnel.State.DOWN, null) }
            MaxoVpnMonitorService.stop(context)
            _telemetry.update {
                it.copy(
                    state = ConnectionState.DISCONNECTED,
                    rxSpeedBps = 0L,
                    txSpeedBps = 0L,
                    errorMessage = null
                )
            }
        }
    }

    private fun startTelemetryLoop() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            val baseTrafficRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val baseTrafficTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)

            while (isActive && _telemetry.value.state == ConnectionState.CONNECTED) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val elapsedSec = ((now - lastSampleTimeMs) / 1000.0).coerceAtLeast(0.5)
                lastSampleTimeMs = now

                val stats = runCatching { backend.getStatistics(maxoTunnel) }.getOrNull()
                val wgRx = stats?.totalRx() ?: 0L
                val wgTx = stats?.totalTx() ?: 0L

                val currentRx = if (wgRx > 0L || wgTx > 0L) wgRx else (TrafficStats.getTotalRxBytes() - baseTrafficRx).coerceAtLeast(0L)
                val currentTx = if (wgRx > 0L || wgTx > 0L) wgTx else (TrafficStats.getTotalTxBytes() - baseTrafficTx).coerceAtLeast(0L)

                val rxDelta = (currentRx - lastRxBytes).coerceAtLeast(0L)
                val txDelta = (currentTx - lastTxBytes).coerceAtLeast(0L)
                lastRxBytes = currentRx
                lastTxBytes = currentTx

                val rxSpeed = (rxDelta / elapsedSec).toLong()
                val txSpeed = (txDelta / elapsedSec).toLong()
                val durationSec = ((now - connectedAtMs) / 1000L).coerceAtLeast(0L)

                if (rxDelta > 0L || txDelta > 0L) {
                    repository.addTrafficDelta(rxDelta, txDelta)
                }

                _telemetry.update { prev ->
                    prev.copy(
                        rxSpeedBps = rxSpeed,
                        txSpeedBps = txSpeed,
                        sessionRxBytes = currentRx,
                        sessionTxBytes = currentTx,
                        sessionDurationSec = durationSec
                    )
                }
            }
        }
    }

    private fun stopTelemetryLoop() {
        monitorJob?.cancel()
        monitorJob = null
    }
}
