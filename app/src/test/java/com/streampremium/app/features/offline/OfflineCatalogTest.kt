package com.streampremium.app.features.offline

import com.streampremium.app.shared.SampleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCatalogTest {
    @Test
    fun tracksSavedEntriesAndTotalBytes() {
        val catalog = OfflineCatalog()
        val item = SampleCatalog.defaultItems.first()
        catalog.markSaved(item, 2048L)
        assertTrue(catalog.isSaved(item.id))
        assertEquals(2048L, catalog.totalBytes())
        assertTrue(catalog.remove(item.id))
        assertFalse(catalog.isSaved(item.id))
        assertEquals(0L, catalog.totalBytes())
    }
}
