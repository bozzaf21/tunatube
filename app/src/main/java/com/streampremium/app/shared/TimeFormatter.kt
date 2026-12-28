package com.streampremium.app.shared

object TimeFormatter {
    fun formatSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "%.1f KB".format(safe / 1024.0)
            else -> "%.2f MB".format(safe / (1024.0 * 1024.0))
        }
    }

    fun formatViews(views: Long): String {
        if (views <= 0L) return ""
        return when {
            views >= 1_000_000L -> "%.1f Tr lượt xem".format(views / 1_000_000.0)
            views >= 1_000L -> "%.0f N lượt xem".format(views / 1_000.0)
            else -> "$views lượt xem"
        }
    }

    fun formatRelativeTime(publishedEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
        if (publishedEpochMs <= 0L) return ""
        val diffSec = ((nowEpochMs - publishedEpochMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 3600L -> "${(diffSec / 60L).coerceAtLeast(1L)} phút trước"
            diffSec < 86400L -> "${diffSec / 3600L} giờ trước"
            diffSec < 30L * 86400L -> "${diffSec / 86400L} ngày trước"
            diffSec < 365L * 86400L -> "${diffSec / (30L * 86400L)} tháng trước"
            else -> "${diffSec / (365L * 86400L)} năm trước"
        }
    }
}
