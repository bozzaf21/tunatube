package com.streampremium.app.features.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.TimeFormatter

@Composable
fun ShortsScreen(
    items: List<MediaItemModel>,
    onWatchNow: (MediaItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().background(Color(0xFF0F0F0F)), contentAlignment = Alignment.Center) {
            Text("Chưa có video Shorts. Kéo làm mới ở Trang chủ.", color = Color(0xFFA1A1AA))
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })
    VerticalPager(state = pagerState, modifier = modifier.fillMaxSize().background(Color.Black)) { page ->
        val item = items[page]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable { onWatchNow(item) },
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
                            colors = listOf(Color(0x66000000), Color.Transparent, Color(0xE6000000)),
                        ),
                    ),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFF0033),
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
            ) {
                Text(
                    text = "Shorts • Mới",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "@${item.channel}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onWatchNow(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0033)),
                    ) {
                        Text("▶ Xem ngay", color = Color.White)
                    }
                    val meta = TimeFormatter.formatRelativeTime(item.publishedAtEpochMs)
                    if (meta.isNotEmpty()) {
                        Text(meta, color = Color(0xFFD4D4D8), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
