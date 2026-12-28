package com.streampremium.app.features.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.streampremium.app.shared.MediaItemModel

@Composable
fun PlayerScreen(
    player: Player?,
    track: MediaItemModel?,
    isPlaying: Boolean,
    isSavedOffline: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOffline: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = true
                    this.player = player
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
            },
        )

        Text(
            text = track?.title ?: "Select a video",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            text = track?.let { "${it.channel} • ${it.category} • Background & PiP ready" } ?: "",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onPrevious) { Text("Prev") }
            Button(onClick = onTogglePlay) { Text(if (isPlaying) "Pause" else "Play") }
            OutlinedButton(onClick = onNext) { Text("Next") }
            OutlinedButton(onClick = onEnterPip) { Text("PiP") }
            OutlinedButton(onClick = onToggleOffline) {
                Text(if (isSavedOffline) "Saved" else "Offline")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                OutlinedButton(onClick = { onSpeedChange(speed) }) { Text("${speed}x") }
            }
        }
    }
}
