package com.streampremium.app.features.queue

import com.streampremium.app.shared.MediaItemModel

class QueueStore(initial: List<MediaItemModel> = emptyList()) {
    private val items = initial.toMutableList()
    var currentIndex: Int = if (items.isEmpty()) -1 else 0
        private set
    var autoplayEnabled: Boolean = true

    fun list(): List<MediaItemModel> = items.toList()

    fun current(): MediaItemModel? = items.getOrNull(currentIndex)

    fun add(item: MediaItemModel) {
        if (items.none { it.id == item.id }) {
            items.add(item)
            if (currentIndex == -1) currentIndex = 0
        }
    }

    fun remove(id: String): Boolean {
        val idx = items.indexOfFirst { it.id == id }
        if (idx == -1) return false
        items.removeAt(idx)
        currentIndex = when {
            items.isEmpty() -> -1
            idx < currentIndex -> currentIndex - 1
            currentIndex >= items.size -> items.lastIndex
            else -> currentIndex
        }
        return true
    }

    fun select(id: String): MediaItemModel? {
        val idx = items.indexOfFirst { it.id == id }
        if (idx == -1) return null
        currentIndex = idx
        return items[idx]
    }

    fun next(respectAutoplay: Boolean = false): MediaItemModel? {
        if (respectAutoplay && !autoplayEnabled) return null
        if (currentIndex + 1 >= items.size) return null
        currentIndex += 1
        return items[currentIndex]
    }

    fun previous(): MediaItemModel? {
        if (currentIndex <= 0) return current()
        currentIndex -= 1
        return items[currentIndex]
    }
}
