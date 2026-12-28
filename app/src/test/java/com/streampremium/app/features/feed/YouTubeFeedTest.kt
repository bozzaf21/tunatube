package com.streampremium.app.features.feed

import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.YouTubeLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeFeedTest {
    @Test
    fun extractsVideoIdsFromAllYouTubeUrlShapes() {
        assertEquals("HR20Uic-keI", YouTubeLinkParser.extractVideoId("https://www.youtube.com/watch?v=HR20Uic-keI&t=12s"))
        assertEquals("HR20Uic-keI", YouTubeLinkParser.extractVideoId("https://youtu.be/HR20Uic-keI"))
        assertEquals("HR20Uic-keI", YouTubeLinkParser.extractVideoId("https://youtube.com/shorts/HR20Uic-keI?feature=share"))
        assertEquals("HR20Uic-keI", YouTubeLinkParser.extractVideoId("HR20Uic-keI"))
        assertNull(YouTubeLinkParser.extractVideoId("not-a-link"))
    }

    @Test
    fun parsesOfficialAtomXmlEntriesAndDetectsShorts() {
        val sampleXml = """
            <feed>
              <entry>
                <yt:videoId>HRkaaX2DibY</yt:videoId>
                <title>Review iPhone &amp; Android 2026</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=HRkaaX2DibY"/>
                <author><name>Vật Vờ Studio</name></author>
                <published>2026-12-27T10:00:00+00:00</published>
                <media:group><media:community><media:statistics views="125000"/></media:community></media:group>
              </entry>
              <entry>
                <yt:videoId>Qcyo_bKvIKw</yt:videoId>
                <title>Highlight cực cháy #shorts</title>
                <link rel="alternate" href="https://www.youtube.com/shorts/Qcyo_bKvIKw"/>
                <author><name>MixiGaming</name></author>
                <published>2026-12-28T08:00:00+00:00</published>
              </entry>
            </feed>
        """.trimIndent()

        val items = YouTubeAtomParser.parseEntries(sampleXml, "Fallback", "Công nghệ")
        assertEquals(2, items.size)
        assertEquals(MediaSourceType.YOUTUBE, items[0].sourceType)
        assertEquals("Review iPhone & Android 2026", items[0].title)
        assertEquals(125000L, items[0].viewsCount)
        assertEquals("https://i.ytimg.com/vi/HRkaaX2DibY/hqdefault.jpg", items[0].thumbnailUrl)
        assertTrue(items[1].isShort)
    }
}
