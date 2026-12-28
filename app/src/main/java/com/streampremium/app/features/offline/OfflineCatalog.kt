package com.streampremium.app.features.offline

import com.streampremium.app.shared.MediaItemModel

data class OfflineEntry(
    val item: MediaItemModel,
    val bytesSaved: Long,
)

class OfflineCatalog {
    private val saved = linkedMapOf<String, OfflineEntry>()

    fun markSaved(item: MediaItemModel, bytes: Long) {
        saved[item.id] = OfflineEntry(item = item, bytesSaved = bytes.coerceAtLeast(0L))
    }

    fun remove(id: String): Boolean = saved.remove(id) != null

    fun isSaved(id: String): Boolean = saved.containsKey(id)

    fun list(): List<OfflineEntry> = saved.values.toList()

    fun totalBytes(): Long = saved.values.sumOf { it.bytesSaved }
}
