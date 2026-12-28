package com.streampremium.app.shared

object TimeFormatter {
    fun formatSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val minutes = safe / 60
        val seconds = safe % 60
        return "%d:%02d".format(minutes, seconds)
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "%.1f KB".format(safe / 1024.0)
            else -> "%.2f MB".format(safe / (1024.0 * 1024.0))
        }
    }
}
