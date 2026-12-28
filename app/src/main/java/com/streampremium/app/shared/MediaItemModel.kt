package com.streampremium.app.shared

enum class MediaSourceType {
    YOUTUBE,
    LOCAL,
}

data class MediaItemModel(
    val id: String,
    val title: String,
    val channel: String,
    val category: String,
    val durationSec: Long,
    val uri: String,
    val sourceType: MediaSourceType = MediaSourceType.LOCAL,
    val youtubeVideoId: String? = null,
    val thumbnailUrl: String? = null,
    val publishedAtEpochMs: Long = 0L,
    val viewsCount: Long = 0L,
    val isShort: Boolean = false,
) {
    fun isNew(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        if (publishedAtEpochMs <= 0L) return false
        return (nowEpochMs - publishedAtEpochMs) <= 7L * 24L * 3600L * 1000L
    }
}

object YouTubeLinkParser {
    private val patterns = listOf(
        Regex("""(?:youtube\.com/watch\?[^#\s]*v=)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtu\.be/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/shorts/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/embed/)([A-Za-z0-9_-]{11})"""),
        Regex("""(?:youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
        Regex("""^([A-Za-z0-9_-]{11})$"""),
    )

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        for (regex in patterns) {
            val match = regex.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun isShortsUrl(input: String): Boolean = input.contains("/shorts/", ignoreCase = true)

    fun thumbnailUrl(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
}

object SampleCatalog {
    val defaultItems = listOf(
        MediaItemModel(
            id = "sample-1",
            title = "Ocean Horizon (Local Demo)",
            channel = "Local Studio",
            category = "Video máy",
            durationSec = 12,
            uri = "raw://sample_ocean",
            sourceType = MediaSourceType.LOCAL,
        ),
        MediaItemModel(
            id = "sample-2",
            title = "Ember Pulse (Local Demo)",
            channel = "Local Studio",
            category = "Video máy",
            durationSec = 10,
            uri = "raw://sample_ember",
            sourceType = MediaSourceType.LOCAL,
        ),
        MediaItemModel(
            id = "sample-3",
            title = "Aurora Drift (Local Demo)",
            channel = "Local Studio",
            category = "Video máy",
            durationSec = 14,
            uri = "raw://sample_aurora",
            sourceType = MediaSourceType.LOCAL,
        ),
    )
}
