package com.example.util

import java.util.Locale

object Formatters {
    fun formatSpeed(bytesPerSecond: Long): String {
        val bps = bytesPerSecond.coerceAtLeast(0L).toDouble()
        return when {
            bps < 1024.0 -> String.format(Locale.US, "%.0f B/s", bps)
            bps < 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f KB/s", bps / 1024.0)
            else -> String.format(Locale.US, "%.2f MB/s", bps / (1024.0 * 1024.0))
        }
    }

    fun formatBytes(bytes: Long): String {
        val b = bytes.coerceAtLeast(0L).toDouble()
        return when {
            b < 1024.0 -> String.format(Locale.US, "%.0f B", b)
            b < 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f KB", b / 1024.0)
            b < 1024.0 * 1024.0 * 1024.0 -> String.format(Locale.US, "%.2f MB", b / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", b / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatDuration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val minutes = (s % 3600L) / 60L
        val seconds = s % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun keyFingerprint(publicKey: String): String {
        val clean = publicKey.trim()
        if (clean.length <= 12) return clean
        return "${clean.take(6)}••••${clean.takeLast(6)}"
    }
}
