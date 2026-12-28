package com.streampremium.app.features.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.streampremium.app.R
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.TimeFormatter

private val chipCategories = listOf(
    "Trang chủ",
    "Mới",
    "Âm nhạc",
    "Công nghệ",
    "Gaming",
    "Podcast",
    "Tin tức",
    "Khoa học",
    "Video máy",
)

@Composable
fun HomeFeedScreen(
    videos: List<MediaItemModel>,
    selectedCategory: String,
    searchVisible: Boolean,
    searchQuery: String,
    isLoading: Boolean,
    statusBanner: String?,
    savedIds: Set<String>,
    onSelectCategory: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onRefresh: () -> Unit,
    onVideoClick: (MediaItemModel) -> Unit,
    onToggleSave: (MediaItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = videos.filter { item ->
        val catOk = when (selectedCategory) {
            "Trang chủ" -> true
            "Mới" -> item.isNew() || item.sourceType == MediaSourceType.YOUTUBE
            "Video máy" -> item.sourceType == MediaSourceType.LOCAL
            else -> item.category == selectedCategory
        }
        val q = searchQuery.trim().lowercase()
        val qOk = q.isEmpty() ||
            item.title.lowercase().contains(q) ||
            item.channel.lowercase().contains(q) ||
            item.category.lowercase().contains(q)
        catOk && qOk
    }

    val heroVideo = filtered.firstOrNull()
    val shelfItems = filtered.drop(1).filter { it.isShort || it.isNew() }.take(2)
    val shelfIds = shelfItems.map { it.id }.toSet()
    val restVideos = filtered.drop(1).filterNot { it.id in shelfIds }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFF0033)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("▶", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "TunaTube",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(painterResource(R.drawable.ic_refresh), contentDescription = "Làm mới", tint = Color.White)
                }
                IconButton(onClick = onToggleSearch) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = "Tìm kiếm", tint = Color.White)
                }
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Tìm video hoặc dán link YouTube...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(chipCategories) { cat ->
                val active = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) Color.White else Color(0xFF272727),
                    modifier = Modifier.clickable { onSelectCategory(cat) },
                ) {
                    Text(
                        text = cat,
                        color = if (active) Color(0xFF0F0F0F) else Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        if (statusBanner != null) {
            Text(
                text = statusBanner,
                color = Color(0xFFA1A1AA),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }

        if (isLoading && videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = Color(0xFFFF0033))
                    Text("Đang tải video mới từ YouTube...", color = Color(0xFFA1A1AA), fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (heroVideo != null) {
                    item(key = "hero-${heroVideo.id}") {
                        YouTubeVideoCard(
                            item = heroVideo,
                            isSaved = heroVideo.id in savedIds,
                            onClick = { onVideoClick(heroVideo) },
                            onToggleSave = { onToggleSave(heroVideo) },
                        )
                    }
                }

                if (shelfItems.size == 2 && selectedCategory in listOf("Trang chủ", "Mới")) {
                    item(key = "shorts-shelf") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            shelfItems.forEach { shortItem ->
                                NewVerticalCard(
                                    item = shortItem,
                                    onClick = { onVideoClick(shortItem) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                items(restVideos, key = { it.id }) { item ->
                    YouTubeVideoCard(
                        item = item,
                        isSaved = item.id in savedIds,
                        onClick = { onVideoClick(item) },
                        onToggleSave = { onToggleSave(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeVideoCard(
    item: MediaItemModel,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF1A1A1A)),
        ) {
            if (item.thumbnailUrl != null) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF111827)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("▶ Video máy", color = Color(0xFFE5E7EB), fontWeight = FontWeight.SemiBold)
                }
            }

            if (item.isNew()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                ) {
                    Text(
                        text = "Mới",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            val badgeText = when {
                item.durationSec > 0L -> TimeFormatter.formatSeconds(item.durationSec)
                item.isShort -> "Shorts"
                else -> item.category
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xCC000000),
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            ) {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColor(item.channel)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.channel.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                val metaParts = buildList {
                    add(item.channel)
                    val views = TimeFormatter.formatViews(item.viewsCount)
                    if (views.isNotEmpty()) add(views)
                    val rel = TimeFormatter.formatRelativeTime(item.publishedAtEpochMs)
                    if (rel.isNotEmpty()) add(rel)
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    color = Color(0xFFA1A1AA),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleSave, modifier = Modifier.size(32.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_bookmark),
                    contentDescription = "Lưu video",
                    tint = if (isSaved) Color(0xFFFF0033) else Color(0xFFA1A1AA),
                )
            }
        }
    }
}

@Composable
private fun NewVerticalCard(
    item: MediaItemModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(9f / 14f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1F1F1F))
            .clickable(onClick = onClick),
    ) {
        if (item.thumbnailUrl != null) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x33000000), Color(0xDD000000)),
                    ),
                ),
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
            Text(
                text = "Mới",
                color = Color.Black,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
        ) {
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.channel,
                color = Color(0xFFD4D4D8),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun avatarColor(seed: String): Color {
    val palette = listOf(
        Color(0xFFE11D48),
        Color(0xFF2563EB),
        Color(0xFF059669),
        Color(0xFFD97706),
        Color(0xFF7C3AED),
        Color(0xFF0891B2),
    )
    return palette[kotlin.math.abs(seed.hashCode()) % palette.size]
}
