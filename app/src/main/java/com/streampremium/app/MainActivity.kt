package com.streampremium.app

import android.content.ComponentName
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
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
    private var controller by mutableStateOf<MediaController?>(null)
    private val localItems = mutableStateListOf<MediaItemModel>().apply { addAll(SampleCatalog.defaultItems) }
    private val queue = QueueStore(SampleCatalog.defaultItems)
    private val offlineCatalog = OfflineCatalog()
    private var currentTrack by mutableStateOf(queue.current())
    private var isPlaying by mutableStateOf(false)
    private var playbackSpeed by mutableFloatStateOf(1.0f)
    private var errorMessage by mutableStateOf<String?>(null)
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
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(object : Player.Listener {
                            override fun onIsPlayingChanged(playing: Boolean) {
                                isPlaying = playing
                            }

                            override fun onPlayerError(error: PlaybackException) {
                                errorMessage = "Playback error (${error.errorCodeName}): ${error.localizedMessage ?: "cannot decode"}"
                            }

                            override fun onPlaybackStateChanged(state: Int) {
                                if (state == Player.STATE_READY) {
                                    errorMessage = null
                                }
                                if (state == Player.STATE_ENDED) {
                                    queue.next(respectAutoplay = true)?.let(::playItem)
                                }
                            }
                        })
                        currentTrack?.let(::playItem)
                    }
                    .onFailure { err ->
                        errorMessage = "Media service error: ${err.localizedMessage ?: err.javaClass.simpleName}"
                    }
            },
            ContextCompat.getMainExecutor(this),
        )

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF0F0F0F),
                    surface = Color(0xFF181818),
                    primary = Color(0xFFEF4444),
                ),
            ) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    StreamPremiumRoot(
                        player = controller,
                        catalog = localItems,
                        currentTrack = currentTrack,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        errorMessage = errorMessage,
                        inPipMode = inPipMode,
                        offlineCatalog = offlineCatalog,
                        onPlayItem = ::playItem,
                        onTogglePlay = {
                            val p = controller ?: run {
                                errorMessage = "MediaController not ready yet"
                                return@StreamPremiumRoot
                            }
                            errorMessage = null
                            if (p.isPlaying) {
                                p.pause()
                            } else {
                                if (p.playbackState == Player.STATE_IDLE) p.prepare()
                                p.play()
                            }
                        },
                        onPrevious = { queue.previous()?.let(::playItem) },
                        onNext = { queue.next()?.let(::playItem) },
                        onEnterPip = { PipHelper.enterPip(this) },
                        onSpeedChange = { speed ->
                            playbackSpeed = speed
                            controller?.setPlaybackSpeed(speed)
                        },
                        onPickLocalVideo = { pickLocalVideo.launch(arrayOf("video/*")) },
                    )
                }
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

    @OptIn(UnstableApi::class)
    private fun resolvePlayableUri(raw: String): Uri {
        return when (raw) {
            "raw://sample_ocean" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ocean)
            "raw://sample_ember" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ember)
            "raw://sample_aurora" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_aurora)
            else -> Uri.parse(raw)
        }
    }

    private fun playItem(item: MediaItemModel) {
        queue.add(item)
        queue.select(item.id)
        currentTrack = item
        errorMessage = null
        val mediaItem = MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(resolvePlayableUri(item.uri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.channel)
                    .build(),
            )
            .build()
        val p = controller ?: return
        p.setMediaItem(mediaItem)
        p.prepare()
        p.play()
    }
}

@Composable
private fun StreamPremiumRoot(
    player: Player?,
    catalog: List<MediaItemModel>,
    currentTrack: MediaItemModel?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    errorMessage: String?,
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
    var offlineRevision by remember { mutableIntStateOf(0) }
    val savedOffline = offlineRevision >= 0 && (currentTrack?.let { offlineCatalog.isSaved(it.id) } ?: false)

    if (inPipMode) {
        PlayerScreen(
            player = player,
            track = currentTrack,
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            isSavedOffline = savedOffline,
            errorMessage = errorMessage,
            onTogglePlay = onTogglePlay,
            onPrevious = onPrevious,
            onNext = onNext,
            onEnterPip = onEnterPip,
            onToggleOffline = {},
            onSpeedChange = onSpeedChange,
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        bottomBar = {
            Column {
                if (activeTab != "watch" && currentTrack != null) {
                    Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                currentTrack.title,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            OutlinedButton(onClick = onTogglePlay) {
                                Text(if (isPlaying) "Pause" else "Play", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = { activeTab = "watch" }) {
                                Text("Open", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                NavigationBar {
                    NavigationBarItem(
                        selected = activeTab == "watch",
                        onClick = { activeTab = "watch" },
                        icon = { Icon(painterResource(R.drawable.ic_nav_watch), contentDescription = "Watch") },
                        label = { Text("Watch") },
                    )
                    NavigationBarItem(
                        selected = activeTab == "library",
                        onClick = { activeTab = "library" },
                        icon = { Icon(painterResource(R.drawable.ic_nav_library), contentDescription = "Library") },
                        label = { Text("Library") },
                    )
                    NavigationBarItem(
                        selected = activeTab == "offline",
                        onClick = { activeTab = "offline" },
                        icon = { Icon(painterResource(R.drawable.ic_nav_offline), contentDescription = "Offline") },
                        label = { Text("Offline") },
                    )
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
                    playbackSpeed = playbackSpeed,
                    isSavedOffline = savedOffline,
                    errorMessage = errorMessage,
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text("${item.channel} • ${TimeFormatter.formatSeconds(item.durationSec)}")
                                    }
                                    OutlinedButton(onClick = {
                                        onPlayItem(item)
                                        activeTab = "watch"
                                    }) { Text("Play", maxLines = 1, softWrap = false) }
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${entry.item.title} (${TimeFormatter.formatBytes(entry.bytesSaved)})",
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    OutlinedButton(onClick = {
                                        offlineCatalog.remove(entry.item.id)
                                        offlineRevision += 1
                                    }) { Text("Delete", maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
