package com.streampremium.app.shared

data class MediaItemModel(
    val id: String,
    val title: String,
    val channel: String,
    val category: String,
    val durationSec: Long,
    val uri: String,
)

object SampleCatalog {
    val defaultItems = listOf(
        MediaItemModel(
            id = "sample-1",
            title = "Ocean Horizon (Local Demo)",
            channel = "Local Studio",
            category = "Ambient",
            durationSec = 12,
            uri = "android.resource://com.streampremium.app/raw/sample_ocean",
        ),
        MediaItemModel(
            id = "sample-2",
            title = "Ember Pulse (Local Demo)",
            channel = "Local Studio",
            category = "Music",
            durationSec = 10,
            uri = "android.resource://com.streampremium.app/raw/sample_ember",
        ),
        MediaItemModel(
            id = "sample-3",
            title = "Aurora Drift (Local Demo)",
            channel = "Local Studio",
            category = "Nature",
            durationSec = 14,
            uri = "android.resource://com.streampremium.app/raw/sample_aurora",
        ),
    )
}
