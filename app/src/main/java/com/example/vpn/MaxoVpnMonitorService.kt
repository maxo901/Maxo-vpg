package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.MaxoVpnApplication
import com.example.R
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground notification service showing active MAXO VPN status,
 * live download/upload speeds, session volume, and a quick Disconnect action.
 */
class MaxoVpnMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as MaxoVpnApplication
        if (intent?.action == ACTION_DISCONNECT) {
            app.tunnelController.disconnect()
            stopSelf()
            return START_NOT_STICKY
        }

        val initial = buildNotification(app.tunnelController.telemetry.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initial,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initial)
        }

        if (collectJob == null) {
            collectJob = serviceScope.launch {
                val nm = getSystemService(NotificationManager::class.java)
                app.tunnelController.telemetry.collectLatest { telemetry ->
                    if (telemetry.state == ConnectionState.CONNECTED || telemetry.state == ConnectionState.CONNECTING) {
                        nm?.notify(NOTIFICATION_ID, buildNotification(telemetry))
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        collectJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(telemetry: TunnelTelemetry): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = Intent(this, MaxoVpnMonitorService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPending = PendingIntent.getService(
            this,
            1,
            disconnectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val serverTitle = if (telemetry.activeServerName.isNotBlank()) {
            "${telemetry.activeCountryFlag} ${telemetry.activeServerName}"
        } else {
            getString(R.string.app_name)
        }

        val speedLine = "↓ ${Formatters.formatSpeed(telemetry.rxSpeedBps)}   ↑ ${Formatters.formatSpeed(telemetry.txSpeedBps)}"
        val detailLine = "مصرف نشست: ${Formatters.formatBytes(telemetry.sessionRxBytes + telemetry.sessionTxBytes)}  •  ${Formatters.formatDuration(telemetry.sessionDurationSec)}"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_maxo)
            .setColor(0xFFB31D46.toInt())
            .setContentTitle("MAXO VPN · $serverTitle")
            .setContentText(speedLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$speedLine\n$detailLine"))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(
                0,
                getString(R.string.vpn_notification_disconnect),
                disconnectPending
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "maxo_vpn_status_channel"
        const val NOTIFICATION_ID = 7041
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, MaxoVpnMonitorService::class.java)
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, MaxoVpnMonitorService::class.java))
            }
        }
    }
}
