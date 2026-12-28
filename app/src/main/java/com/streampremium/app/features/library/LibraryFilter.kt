package com.streampremium.app.features.library

import com.streampremium.app.shared.MediaItemModel

class LibraryFilter(private val items: List<MediaItemModel>) {
    fun categories(): List<String> = listOf("All") + items.map { it.category }.distinct()

    fun search(query: String, category: String = "All"): List<MediaItemModel> {
        val needle = query.trim().lowercase()
        return items.filter { item ->
            val catMatch = category == "All" || item.category == category
            val queryMatch = needle.isEmpty() ||
                item.title.lowercase().contains(needle) ||
                item.channel.lowercase().contains(needle) ||
                item.category.lowercase().contains(needle)
            catMatch && queryMatch
        }
    }
}
