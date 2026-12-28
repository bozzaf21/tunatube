package com.streampremium.app.features.queue

import com.streampremium.app.shared.MediaItemModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueStoreTest {
    private val a = MediaItemModel("a", "A", "Ch", "Cat", 10, "uri://a")
    private val b = MediaItemModel("b", "B", "Ch", "Cat", 10, "uri://b")

    @Test
    fun respectsAutoplayAndAdvances() {
        val store = QueueStore(listOf(a, b))
        assertEquals("a", store.current()?.id)
        store.autoplayEnabled = false
        assertNull(store.next(respectAutoplay = true))
        assertEquals("b", store.next()?.id)
        assertEquals("a", store.previous()?.id)
    }

    @Test
    fun removingEarlierItemPreservesActiveTrack() {
        val store = QueueStore(listOf(a, b))
        store.select("b")
        store.remove("a")
        assertEquals("b", store.current()?.id)
        assertEquals(0, store.currentIndex)
    }
}
