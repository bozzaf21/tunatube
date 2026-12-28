package com.streampremium.app.features.player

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.TimeFormatter

@Composable
fun PlayerScreen(
    player: Player?,
    track: MediaItemModel?,
    upNext: List<MediaItemModel>,
    isPlaying: Boolean,
    playbackSpeed: Float,
    isSavedOffline: Boolean,
    errorMessage: String?,
    onMinimize: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOffline: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSelectVideo: (MediaItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ytError by remember(track?.id) { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (track?.sourceType == MediaSourceType.YOUTUBE && !track.youtubeVideoId.isNullOrEmpty()) {
                YouTubeEmbedStage(
                    videoId = track.youtubeVideoId,
                    onEnded = onNext,
                    onError = { err -> ytError = "YouTube player error: $err" },
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            this.player = player
                        }
                    },
                    update = { view ->
                        if (view.player !== player) view.player = player
                    },
                )
            }

            val shownError = ytError ?: errorMessage
            if (shownError != null) {
                Text(
                    text = shownError,
                    color = Color(0xFFFF8A80),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(Color(0xCC000000))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "track-info") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = track?.title ?: "Chọn một video để phát",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        track?.channel?.let(::add)
                        val views = TimeFormatter.formatViews(track?.viewsCount ?: 0L)
                        if (views.isNotEmpty()) add(views)
                        val rel = TimeFormatter.formatRelativeTime(track?.publishedAtEpochMs ?: 0L)
                        if (rel.isNotEmpty()) add(rel)
                    }
                    Text(
                        text = meta.joinToString(" • "),
                        color = Color(0xFFA1A1AA),
                        fontSize = 13.sp,
                    )

                    Spacer(Modifier.height(4.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF272727),
                                modifier = Modifier.clickable(onClick = onMinimize),
                            ) {
                                Text(
                                    "⌄ Thu nhỏ",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSavedOffline) Color(0xFF3F1D1D) else Color(0xFF272727),
                                modifier = Modifier.clickable(onClick = onToggleOffline),
                            ) {
                                Text(
                                    if (isSavedOffline) "✓ Đã lưu" else "Lưu video",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF272727),
                                modifier = Modifier.clickable(onClick = onNext),
                            ) {
                                Text(
                                    "Tiếp theo ⏭",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                        if (track?.sourceType == MediaSourceType.LOCAL) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF272727),
                                    modifier = Modifier.clickable(onClick = onEnterPip),
                                ) {
                                    Text(
                                        "PiP",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (track?.sourceType == MediaSourceType.LOCAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(onClick = onPrevious, modifier = Modifier.weight(1f)) {
                                Text("Prev", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = onTogglePlay,
                                modifier = Modifier.weight(1.3f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0033)),
                            ) {
                                Text(if (isPlaying) "Pause" else "Play", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                                Text("Next", maxLines = 1, softWrap = false)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                FilterChip(
                                    selected = playbackSpeed == speed,
                                    onClick = { onSpeedChange(speed) },
                                    label = { Text("${speed}x", maxLines = 1, softWrap = false) },
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFF272727))
            }

            item(key = "upnext-header") {
                Text(
                    text = "Video tiếp theo",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }

            items(upNext.take(15), key = { "next-${it.id}" }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectVideo(item) }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(146.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F1F1F)),
                    ) {
                        if (item.thumbnailUrl != null) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.channel,
                            color = Color(0xFFA1A1AA),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val rel = TimeFormatter.formatRelativeTime(item.publishedAtEpochMs)
                        if (rel.isNotEmpty()) {
                            Text(rel, color = Color(0xFF71717A), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeEmbedStage(
    videoId: String,
    onEnded: () -> Unit,
    onError: (PlayerConstants.PlayerError) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var activePlayer by remember { mutableStateOf<YouTubePlayer?>(null) }
    var loadedId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(videoId, activePlayer) {
        val yt = activePlayer
        if (yt != null && loadedId != videoId) {
            yt.loadVideo(videoId, 0f)
            loadedId = videoId
        }
        onDispose { }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            YouTubePlayerView(ctx).apply {
                enableAutomaticInitialization = false
                lifecycleOwner.lifecycle.addObserver(this)
                val options = IFramePlayerOptions.Builder(ctx)
                    .controls(1)
                    .rel(0)
                    .origin("https://www.youtube.com")
                    .build()
                initialize(
                    object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) {
                            activePlayer = youTubePlayer
                            loadedId = videoId
                            youTubePlayer.loadVideo(videoId, 0f)
                        }

                        override fun onStateChange(
                            youTubePlayer: YouTubePlayer,
                            state: PlayerConstants.PlayerState,
                        ) {
                            if (state == PlayerConstants.PlayerState.ENDED) {
                                onEnded()
                            }
                        }

                        override fun onError(
                            youTubePlayer: YouTubePlayer,
                            error: PlayerConstants.PlayerError,
                        ) {
                            onError(error)
                        }
                    },
                    options,
                )
            }
        },
        onRelease = { view ->
            lifecycleOwner.lifecycle.removeObserver(view)
            view.release()
        },
    )
}
