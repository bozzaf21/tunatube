package com.streampremium.app.features.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.TimeFormatter

@Composable
fun PlayerScreen(
    player: Player?,
    track: MediaItemModel?,
    localCatalog: List<MediaItemModel>,
    isPlaying: Boolean,
    playbackSpeed: Float,
    errorMessage: String?,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPickLocalVideo: () -> Unit,
    onSelectLocal: (MediaItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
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
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = track?.title ?: "Chọn video trên máy để phát nền & PiP",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Media3 ExoPlayer • Phát nền tắt màn hình • Picture-in-Picture",
                        color = Color(0xFFA1A1AA),
                        fontSize = 12.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onEnterPip, modifier = Modifier.weight(1f)) {
                            Text("Picture-in-Picture", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = onPickLocalVideo, modifier = Modifier.weight(1f)) {
                            Text("+ Chọn file máy", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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

            item {
                Text("Danh sách video cục bộ (${localCatalog.size})", color = Color.White, fontWeight = FontWeight.SemiBold)
            }

            items(localCatalog, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181818)),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectLocal(item) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.channel} • ${TimeFormatter.formatSeconds(item.durationSec)}",
                                color = Color(0xFFA1A1AA),
                                fontSize = 12.sp,
                            )
                        }
                        OutlinedButton(onClick = { onSelectLocal(item) }) {
                            Text("Phát", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
