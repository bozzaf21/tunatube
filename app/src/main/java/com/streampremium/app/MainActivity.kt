package com.streampremium.app

import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.streampremium.app.features.background.PlaybackService
import com.streampremium.app.features.pip.PipHelper
import com.streampremium.app.features.player.PlayerScreen
import com.streampremium.app.features.queue.QueueStore
import com.streampremium.app.features.youtubeweb.YouTubeWebHolder
import com.streampremium.app.features.youtubeweb.YouTubeWebScreen
import com.streampremium.app.features.youtubeweb.openExternalUri
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.SampleCatalog

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private lateinit var webHolder: YouTubeWebHolder

    private val localVideos = mutableStateListOf<MediaItemModel>().apply { addAll(SampleCatalog.defaultItems) }
    private val queue = QueueStore(SampleCatalog.defaultItems)

    private var activeTab by mutableStateOf("youtube")
    private var currentLocalTrack by mutableStateOf(queue.current())
    private var isPlaying by mutableStateOf(false)
    private var playbackSpeed by mutableFloatStateOf(1.0f)
    private var errorMessage by mutableStateOf<String?>(null)
    private var inPipMode by mutableStateOf(false)

    private var fullscreenView by mutableStateOf<View?>(null)
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private val pickLocalVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        val item = MediaItemModel(
            id = "local-${System.currentTimeMillis()}",
            title = uri.lastPathSegment ?: "Video từ máy",
            channel = "Thiết bị của bạn",
            category = "Video máy",
            durationSec = 0L,
            uri = uri.toString(),
            sourceType = MediaSourceType.LOCAL,
        )
        localVideos.add(0, item)
        playLocalItem(item)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webHolder = YouTubeWebHolder(
            context = this,
            onFullscreenChanged = { view, callback ->
                if (view != null) {
                    fullscreenView = view
                    fullscreenCallback = callback
                    setSystemBarsVisible(false)
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    exitFullscreen()
                }
            },
            onExternalUrl = { uri -> openExternalUri(this, uri) },
        )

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
                                errorMessage = "Media3 error (${error.errorCodeName}): ${error.localizedMessage ?: "cannot decode"}"
                            }

                            override fun onPlaybackStateChanged(state: Int) {
                                if (state == Player.STATE_READY) errorMessage = null
                                if (state == Player.STATE_ENDED) {
                                    queue.next(respectAutoplay = true)?.let(::playLocalItem)
                                }
                            }
                        })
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
                    primary = Color(0xFFFF0033),
                ),
            ) {
                Surface(color = Color(0xFF0F0F0F), modifier = Modifier.fillMaxSize()) {
                    TunaTubeApp(
                        activeTab = activeTab,
                        webHolder = webHolder,
                        fullscreenView = fullscreenView,
                        inPipMode = inPipMode,
                        player = controller,
                        localTrack = currentLocalTrack,
                        localCatalog = localVideos,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        errorMessage = errorMessage,
                        onSelectTab = { tab ->
                            activeTab = tab
                            if (tab == "local" && currentLocalTrack != null && controller?.mediaItemCount == 0) {
                                currentLocalTrack?.let(::playLocalItem)
                            }
                        },
                        onExitFullscreen = ::exitFullscreen,
                        onTogglePlay = {
                            val p = controller ?: return@TunaTubeApp
                            if (p.isPlaying) {
                                p.pause()
                            } else {
                                if (p.mediaItemCount == 0) currentLocalTrack?.let(::playLocalItem)
                                else {
                                    if (p.playbackState == Player.STATE_IDLE) p.prepare()
                                    p.play()
                                }
                            }
                        },
                        onPrevious = { queue.previous()?.let(::playLocalItem) },
                        onNext = { queue.next()?.let(::playLocalItem) },
                        onEnterPip = { PipHelper.enterPip(this) },
                        onSpeedChange = { speed ->
                            playbackSpeed = speed
                            controller?.setPlaybackSpeed(speed)
                        },
                        onPickLocalVideo = { pickLocalVideo.launch(arrayOf("video/*")) },
                        onSelectLocal = ::playLocalItem,
                    )
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if ((activeTab == "local" && controller?.isPlaying == true) || fullscreenView != null) {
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
        exitFullscreen()
        webHolder.destroy()
        controller?.release()
        controller = null
        super.onDestroy()
    }

    private fun exitFullscreen() {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        (fullscreenView?.parent as? ViewGroup)?.removeView(fullscreenView)
        fullscreenView = null
        setSystemBarsVisible(true)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    private fun setSystemBarsVisible(visible: Boolean) {
        val insets = WindowCompat.getInsetsController(window, window.decorView)
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) insets.show(WindowInsetsCompat.Type.systemBars())
        else insets.hide(WindowInsetsCompat.Type.systemBars())
    }

    @OptIn(UnstableApi::class)
    private fun resolveLocalUri(raw: String): Uri {
        return when (raw) {
            "raw://sample_ocean" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ocean)
            "raw://sample_ember" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ember)
            "raw://sample_aurora" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_aurora)
            else -> Uri.parse(raw)
        }
    }

    private fun playLocalItem(item: MediaItemModel) {
        queue.add(item)
        queue.select(item.id)
        currentLocalTrack = item
        errorMessage = null
        val mediaItem = MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(resolveLocalUri(item.uri))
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
private fun TunaTubeApp(
    activeTab: String,
    webHolder: YouTubeWebHolder,
    fullscreenView: View?,
    inPipMode: Boolean,
    player: Player?,
    localTrack: MediaItemModel?,
    localCatalog: List<MediaItemModel>,
    isPlaying: Boolean,
    playbackSpeed: Float,
    errorMessage: String?,
    onSelectTab: (String) -> Unit,
    onExitFullscreen: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPickLocalVideo: () -> Unit,
    onSelectLocal: (MediaItemModel) -> Unit,
) {
    if (fullscreenView != null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    (fullscreenView.parent as? ViewGroup)?.removeView(fullscreenView)
                    fullscreenView
                },
            )
        }
        return
    }

    if (inPipMode) {
        if (activeTab == "local") {
            PlayerScreen(
                player = player,
                track = localTrack,
                localCatalog = emptyList(),
                isPlaying = isPlaying,
                playbackSpeed = playbackSpeed,
                errorMessage = errorMessage,
                onTogglePlay = onTogglePlay,
                onPrevious = onPrevious,
                onNext = onNext,
                onEnterPip = onEnterPip,
                onSpeedChange = onSpeedChange,
                onPickLocalVideo = onPickLocalVideo,
                onSelectLocal = onSelectLocal,
            )
        } else {
            YouTubeWebScreen(
                holder = webHolder,
                isFullscreen = false,
                onExitFullscreen = onExitFullscreen,
            )
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        containerColor = Color(0xFF0F0F0F),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0F0F0F)) {
                NavigationBarItem(
                    selected = activeTab == "youtube",
                    onClick = { onSelectTab("youtube") },
                    icon = { Icon(painterResource(R.drawable.ic_nav_home), contentDescription = "YouTube") },
                    label = { Text("YouTube", fontSize = 11.sp) },
                )
                NavigationBarItem(
                    selected = activeTab == "local",
                    onClick = { onSelectTab("local") },
                    icon = { Icon(painterResource(R.drawable.ic_nav_watch), contentDescription = "Video máy") },
                    label = { Text("Video máy (PiP)", fontSize = 11.sp) },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (activeTab == "youtube") {
                YouTubeWebScreen(
                    holder = webHolder,
                    isFullscreen = false,
                    onExitFullscreen = onExitFullscreen,
                )
            } else {
                PlayerScreen(
                    player = player,
                    track = localTrack,
                    localCatalog = localCatalog,
                    isPlaying = isPlaying,
                    playbackSpeed = playbackSpeed,
                    errorMessage = errorMessage,
                    onTogglePlay = onTogglePlay,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onEnterPip = onEnterPip,
                    onSpeedChange = onSpeedChange,
                    onPickLocalVideo = onPickLocalVideo,
                    onSelectLocal = onSelectLocal,
                )
            }
        }
    }
}
