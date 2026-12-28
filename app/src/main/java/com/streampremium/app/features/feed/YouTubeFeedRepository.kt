package com.streampremium.app.features.feed

import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.YouTubeLinkParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

data class ChannelSource(
    val channelId: String,
    val label: String,
    val category: String,
)

object DefaultYouTubeChannels {
    val channels = listOf(
        ChannelSource("UCpMejZD15gUl9WlOGirT5Jw", "Vật Vờ Studio", "Công nghệ"),
        ChannelSource("UCsBjURrPoezykLs9EqgamOA", "Fireship", "Công nghệ"),
        ChannelSource("UCBJycsmduvYEL83R_U4JriQ", "MKBHD", "Công nghệ"),
        ChannelSource("UClyA28-01x4z60eWQ2kiNbA", "Sơn Tùng M-TP", "Âm nhạc"),
        ChannelSource("UCSJ4gkVC6NrvII8umztf0Ow", "Lofi Girl", "Âm nhạc"),
        ChannelSource("UCA_23dkEYToAc37hjSsCnXA", "MixiGaming", "Gaming"),
        ChannelSource("UCORwVnph7TK6rmyKozkV8_g", "Vietcetera", "Podcast"),
        ChannelSource("UCabsTV34JwALXKGMqHpvUiA", "VTV24", "Tin tức"),
        ChannelSource("UCHnyfMqiRRG1u-2MsSQLbXA", "Veritasium", "Khoa học"),
        ChannelSource("UCsXVk37bltHxD1rDPwtNM8Q", "Kurzgesagt", "Khoa học"),
    )
}

object YouTubeAtomParser {
    private val entryRegex = Regex("<entry>([\\s\\S]*?)</entry>")
    private val videoIdRegex = Regex("<yt:videoId>([^<]+)</yt:videoId>")
    private val titleRegex = Regex("<title>([^<]+)</title>")
    private val authorRegex = Regex("<author>[\\s\\S]*?<name>([^<]+)</name>[\\s\\S]*?</author>")
    private val publishedRegex = Regex("<published>([^<]+)</published>")
    private val linkRegex = Regex("""<link[^>]*href="([^"]+)"""")
    private val viewsRegex = Regex("""<media:statistics[^>]*views="(\d+)"""")

    fun parseEntries(xml: String, fallbackChannel: String, category: String): List<MediaItemModel> {
        return entryRegex.findAll(xml).mapNotNull { match ->
            val block = match.groupValues[1]
            val videoId = videoIdRegex.find(block)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
            val rawTitle = titleRegex.find(block)?.groupValues?.get(1) ?: return@mapNotNull null
            val author = authorRegex.find(block)?.groupValues?.get(1)?.let(::decodeXmlEntities) ?: fallbackChannel
            val publishedStr = publishedRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val publishedMs = runCatching { Instant.parse(publishedStr).toEpochMilli() }.getOrDefault(0L)
            val href = linkRegex.find(block)?.groupValues?.get(1).orEmpty()
            val views = viewsRegex.find(block)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val isShort = YouTubeLinkParser.isShortsUrl(href) || rawTitle.contains("#shorts", ignoreCase = true)

            MediaItemModel(
                id = "yt-$videoId",
                title = decodeXmlEntities(rawTitle),
                channel = author,
                category = category,
                durationSec = 0L,
                uri = "https://www.youtube.com/watch?v=$videoId",
                sourceType = MediaSourceType.YOUTUBE,
                youtubeVideoId = videoId,
                thumbnailUrl = YouTubeLinkParser.thumbnailUrl(videoId),
                publishedAtEpochMs = publishedMs,
                viewsCount = views,
                isShort = isShort,
            )
        }.toList()
    }

    private fun decodeXmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .trim()
    }
}

class YouTubeFeedRepository(
    private val httpGet: (String) -> String = ::defaultHttpGet,
) {
    suspend fun fetchFreshFeed(channels: List<ChannelSource> = DefaultYouTubeChannels.channels): List<MediaItemModel> {
        return coroutineScope {
            channels.map { source ->
                async(Dispatchers.IO) {
                    runCatching {
                        val url = "https://www.youtube.com/feeds/videos.xml?channel_id=${source.channelId}"
                        YouTubeAtomParser.parseEntries(httpGet(url), source.label, source.category).take(6)
                    }.getOrDefault(emptyList())
                }
            }.awaitAll()
                .flatten()
                .distinctBy { it.youtubeVideoId ?: it.id }
                .sortedByDescending { it.publishedAtEpochMs }
        }
    }

    suspend fun searchViaDataApi(query: String, apiKey: String): List<MediaItemModel> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val cleanKey = apiKey.trim()
        if (cleanQuery.isEmpty() || cleanKey.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        val endpoint = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=20&q=$encoded&key=$cleanKey"
        val json = JSONObject(httpGet(endpoint))
        val arr = json.optJSONArray("items") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val videoId = obj.optJSONObject("id")?.optString("videoId").orEmpty()
                val snippet = obj.optJSONObject("snippet") ?: continue
                if (videoId.isEmpty()) continue
                val published = runCatching { Instant.parse(snippet.optString("publishedAt")).toEpochMilli() }.getOrDefault(0L)
                add(
                    MediaItemModel(
                        id = "yt-$videoId",
                        title = snippet.optString("title", "YouTube Video"),
                        channel = snippet.optString("channelTitle", "YouTube"),
                        category = "Tìm kiếm",
                        durationSec = 0L,
                        uri = "https://www.youtube.com/watch?v=$videoId",
                        sourceType = MediaSourceType.YOUTUBE,
                        youtubeVideoId = videoId,
                        thumbnailUrl = YouTubeLinkParser.thumbnailUrl(videoId),
                        publishedAtEpochMs = published,
                        viewsCount = 0L,
                        isShort = false,
                    ),
                )
            }
        }
    }

    suspend fun resolveChannelId(handleOrId: String): String? = withContext(Dispatchers.IO) {
        val trimmed = handleOrId.trim()
        if (Regex("^UC[A-Za-z0-9_-]{22}$").matches(trimmed)) return@withContext trimmed
        val handle = if (trimmed.startsWith("@")) trimmed else "@$trimmed"
        val html = runCatching { httpGet("https://www.youtube.com/$handle") }.getOrNull() ?: return@withContext null
        Regex(""""externalId":"(UC[A-Za-z0-9_-]{22})"""").find(html)?.groupValues?.get(1)
    }

    companion object {
        private fun defaultHttpGet(url: String): String {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "TunaTube/1.0 (Android)")
            }
            return try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode} from $url")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
