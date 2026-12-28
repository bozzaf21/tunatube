package com.streampremium.app

import android.content.ComponentName
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.streampremium.app.features.background.PlaybackService
import com.streampremium.app.features.library.LibraryFilter
import com.streampremium.app.features.offline.OfflineCatalog
import com.streampremium.app.features.pip.PipHelper
import com.streampremium.app.features.player.PlayerScreen
import com.streampremium.app.features.queue.QueueStore
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.SampleCatalog
import com.streampremium.app.shared.TimeFormatter

class MainActivity : ComponentActivity() {
    private var controller: MediaController? = null
    private val localItems = mutableStateListOf<MediaItemModel>().apply { addAll(SampleCatalog.defaultItems) }
    private val queue = QueueStore(SampleCatalog.defaultItems)
    private val offlineCatalog = OfflineCatalog()
    private var currentTrack by mutableStateOf(queue.current())
    private var isPlaying by mutableStateOf(false)
    private var inPipMode by mutableStateOf(false)

    private val pickLocalVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        val item = MediaItemModel(
            id = "local-${System.currentTimeMillis()}",
            title = uri.lastPathSegment ?: "Local Video",
            channel = "Device Storage",
            category = "Local",
            durationSec = 0L,
            uri = uri.toString(),
        )
        localItems.add(0, item)
        queue.add(item)
        playItem(item)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener(
            {
                controller = future.get().also { mediaController ->
                    mediaController.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_ENDED) {
                                queue.next(respectAutoplay = true)?.let(::playItem)
                            }
                        }
                    })
                    currentTrack?.let(::playItem)
                }
            },
            ContextCompat.getMainExecutor(this),
        )

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                StreamPremiumRoot(
                    player = controller,
                    catalog = localItems,
                    currentTrack = currentTrack,
                    isPlaying = isPlaying,
                    inPipMode = inPipMode,
                    offlineCatalog = offlineCatalog,
                    onPlayItem = ::playItem,
                    onTogglePlay = {
                        val p = controller ?: return@StreamPremiumRoot
                        if (p.isPlaying) p.pause() else p.play()
                    },
                    onPrevious = { queue.previous()?.let(::playItem) },
                    onNext = { queue.next()?.let(::playItem) },
                    onEnterPip = { PipHelper.enterPip(this) },
                    onSpeedChange = { speed -> controller?.setPlaybackSpeed(speed) },
                    onPickLocalVideo = { pickLocalVideo.launch(arrayOf("video/*")) },
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (controller?.isPlaying == true) {
            PipHelper.enterPip(this)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode = isInPictureInPictureMode
    }

    override fun onDestroy() {
        controller?.release()
        controller = null
        super.onDestroy()
    }

    private fun playItem(item: MediaItemModel) {
        queue.add(item)
        queue.select(item.id)
        currentTrack = item
        val mediaItem = MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(item.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.channel)
                    .build(),
            )
            .build()
        controller?.setMediaItem(mediaItem)
        controller?.prepare()
        controller?.play()
    }
}

@Composable
private fun StreamPremiumRoot(
    player: Player?,
    catalog: List<MediaItemModel>,
    currentTrack: MediaItemModel?,
    isPlaying: Boolean,
    inPipMode: Boolean,
    offlineCatalog: OfflineCatalog,
    onPlayItem: (MediaItemModel) -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPickLocalVideo: () -> Unit,
) {
    var activeTab by remember { mutableStateOf("watch") }
    var searchQuery by remember { mutableStateOf("") }
    var offlineRevision by remember { mutableStateOf(0) }
    val savedOffline = currentTrack?.let { offlineCatalog.isSaved(it.id) } ?: false

    if (inPipMode) {
        PlayerScreen(
            player = player,
            track = currentTrack,
            isPlaying = isPlaying,
            isSavedOffline = savedOffline,
            onTogglePlay = onTogglePlay,
            onPrevious = onPrevious,
            onNext = onNext,
            onEnterPip = onEnterPip,
            onToggleOffline = {},
            onSpeedChange = onSpeedChange,
        )
        return
    }

    DisposableEffect(offlineRevision) { onDispose { } }

    Scaffold(
        bottomBar = {
            Column {
                if (activeTab != "watch" && currentTrack != null) {
                    Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(currentTrack.title, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = onTogglePlay) { Text(if (isPlaying) "Pause" else "Play") }
                            OutlinedButton(onClick = { activeTab = "watch" }) { Text("Open") }
                        }
                    }
                }
                NavigationBar {
                    listOf("watch" to "Watch", "library" to "Library", "offline" to "Offline").forEach { (id, label) ->
                        NavigationBarItem(
                            selected = activeTab == id,
                            onClick = { activeTab = id },
                            icon = { Text(label.take(1)) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (activeTab) {
                "watch" -> PlayerScreen(
                    player = player,
                    track = currentTrack,
                    isPlaying = isPlaying,
                    isSavedOffline = savedOffline,
                    onTogglePlay = onTogglePlay,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onEnterPip = onEnterPip,
                    onToggleOffline = {
                        currentTrack?.let { item ->
                            if (offlineCatalog.isSaved(item.id)) offlineCatalog.remove(item.id)
                            else offlineCatalog.markSaved(item, item.durationSec * 128_000L)
                            offlineRevision += 1
                        }
                    },
                    onSpeedChange = onSpeedChange,
                )

                "library" -> Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search videos") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = onPickLocalVideo) { Text("+ Open Local Video File") }
                    val filtered = LibraryFilter(catalog).search(searchQuery)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${item.channel} • ${TimeFormatter.formatSeconds(item.durationSec)}")
                                    }
                                    OutlinedButton(onClick = {
                                        onPlayItem(item)
                                        activeTab = "watch"
                                    }) { Text("Play") }
                                }
                            }
                        }
                    }
                }

                "offline" -> Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Offline Vault • ${TimeFormatter.formatBytes(offlineCatalog.totalBytes())}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(offlineCatalog.list(), key = { it.item.id }) { entry ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${entry.item.title} (${TimeFormatter.formatBytes(entry.bytesSaved)})")
                                    OutlinedButton(onClick = {
                                        offlineCatalog.remove(entry.item.id)
                                        offlineRevision += 1
                                    }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
