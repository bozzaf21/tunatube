package com.streampremium.app.features.library

import com.streampremium.app.shared.SampleCatalog
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFilterTest {
    @Test
    fun filtersByQueryAndCategory() {
        val filter = LibraryFilter(SampleCatalog.defaultItems)
        assertEquals(1, filter.search("ocean").size)
        assertEquals(3, filter.search("", "Video máy").size)
        assertEquals(3, filter.search("").size)
    }
}
