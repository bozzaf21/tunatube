package com.streampremium.app

import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.streampremium.app.features.background.PlaybackService
import com.streampremium.app.features.feed.ChannelSource
import com.streampremium.app.features.feed.DefaultYouTubeChannels
import com.streampremium.app.features.feed.HomeFeedScreen
import com.streampremium.app.features.feed.YouTubeFeedRepository
import com.streampremium.app.features.offline.OfflineCatalog
import com.streampremium.app.features.pip.PipHelper
import com.streampremium.app.features.player.PlayerScreen
import com.streampremium.app.features.queue.QueueStore
import com.streampremium.app.features.shorts.ShortsScreen
import com.streampremium.app.shared.MediaItemModel
import com.streampremium.app.shared.MediaSourceType
import com.streampremium.app.shared.SampleCatalog
import com.streampremium.app.shared.YouTubeLinkParser
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private val feedRepository = YouTubeFeedRepository()
    private val feedVideos = mutableStateListOf<MediaItemModel>()
    private val localVideos = mutableStateListOf<MediaItemModel>().apply { addAll(SampleCatalog.defaultItems) }
    private val watchHistory = mutableStateListOf<MediaItemModel>()
    private val customChannels = mutableStateListOf<ChannelSource>().apply { addAll(DefaultYouTubeChannels.channels) }
    private val queue = QueueStore(SampleCatalog.defaultItems)
    private val offlineCatalog = OfflineCatalog()

    private var currentTrack by mutableStateOf<MediaItemModel?>(null)
    private var showWatchOverlay by mutableStateOf(false)
    private var isPlaying by mutableStateOf(false)
    private var playbackSpeed by mutableFloatStateOf(1.0f)
    private var errorMessage by mutableStateOf<String?>(null)
    private var inPipMode by mutableStateOf(false)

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
        openVideo(item)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("tunatube_prefs", Context.MODE_PRIVATE)
        val initialApiKey = prefs.getString("yt_api_key", "").orEmpty()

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
                                    queue.next(respectAutoplay = true)?.let(::openVideo)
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
                    TunaTubeRoot(
                        player = controller,
                        feedRepository = feedRepository,
                        feedVideos = feedVideos,
                        localVideos = localVideos,
                        watchHistory = watchHistory,
                        channels = customChannels,
                        currentTrack = currentTrack,
                        showWatchOverlay = showWatchOverlay,
                        isPlaying = isPlaying,
                        playbackSpeed = playbackSpeed,
                        errorMessage = errorMessage,
                        inPipMode = inPipMode,
                        offlineCatalog = offlineCatalog,
                        initialApiKey = initialApiKey,
                        onSaveApiKey = { key -> prefs.edit().putString("yt_api_key", key.trim()).apply() },
                        onOpenVideo = ::openVideo,
                        onMinimizeWatch = { showWatchOverlay = false },
                        onExpandWatch = { showWatchOverlay = true },
                        onCloseMiniPlayer = {
                            controller?.pause()
                            currentTrack = null
                            showWatchOverlay = false
                        },
                        onToggleLocalPlay = {
                            val p = controller ?: return@TunaTubeRoot
                            if (p.isPlaying) p.pause() else {
                                if (p.playbackState == Player.STATE_IDLE) p.prepare()
                                p.play()
                            }
                        },
                        onPrevious = { queue.previous()?.let(::openVideo) },
                        onNext = {
                            val nextItem = queue.next() ?: feedVideos.firstOrNull { it.id != currentTrack?.id }
                            if (nextItem != null) openVideo(nextItem)
                        },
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
        if (controller?.isPlaying == true && currentTrack?.sourceType == MediaSourceType.LOCAL) {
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
    private fun resolveLocalUri(raw: String): Uri {
        return when (raw) {
            "raw://sample_ocean" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ocean)
            "raw://sample_ember" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_ember)
            "raw://sample_aurora" -> RawResourceDataSource.buildRawResourceUri(R.raw.sample_aurora)
            else -> Uri.parse(raw)
        }
    }

    private fun openVideo(item: MediaItemModel) {
        queue.add(item)
        queue.select(item.id)
        currentTrack = item
        showWatchOverlay = true
        errorMessage = null

        watchHistory.removeAll { it.id == item.id }
        watchHistory.add(0, item)
        if (watchHistory.size > 30) watchHistory.removeAt(watchHistory.lastIndex)

        if (item.sourceType == MediaSourceType.LOCAL) {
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
        } else {
            controller?.pause()
        }
    }
}

@Composable
private fun TunaTubeRoot(
    player: Player?,
    feedRepository: YouTubeFeedRepository,
    feedVideos: MutableList<MediaItemModel>,
    localVideos: List<MediaItemModel>,
    watchHistory: List<MediaItemModel>,
    channels: MutableList<ChannelSource>,
    currentTrack: MediaItemModel?,
    showWatchOverlay: Boolean,
    isPlaying: Boolean,
    playbackSpeed: Float,
    errorMessage: String?,
    inPipMode: Boolean,
    offlineCatalog: OfflineCatalog,
    initialApiKey: String,
    onSaveApiKey: (String) -> Unit,
    onOpenVideo: (MediaItemModel) -> Unit,
    onMinimizeWatch: () -> Unit,
    onExpandWatch: () -> Unit,
    onCloseMiniPlayer: () -> Unit,
    onToggleLocalPlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onEnterPip: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPickLocalVideo: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf("home") }
    var selectedCategory by remember { mutableStateOf("Trang chủ") }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var apiKeyInput by remember { mutableStateOf(initialApiKey) }
    var linkInput by remember { mutableStateOf("") }
    var channelInput by remember { mutableStateOf("") }
    var savedRevision by remember { mutableIntStateOf(0) }

    fun refreshFeed() {
        scope.launch {
            isLoading = true
            statusBanner = null
            val fresh = feedRepository.fetchFreshFeed(channels.toList())
            if (fresh.isNotEmpty()) {
                feedVideos.clear()
                feedVideos.addAll(fresh)
                statusBanner = null
            } else {
                statusBanner = "Không tải được feed YouTube — kiểm tra mạng hoặc xem Video máy."
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (feedVideos.isEmpty()) refreshFeed()
    }

    val allVideos = remember(feedVideos.size, localVideos.size) {
        feedVideos + localVideos
    }
    val savedIds = remember(savedRevision) {
        offlineCatalog.list().map { it.item.id }.toSet()
    }

    if (inPipMode && currentTrack != null) {
        PlayerScreen(
            player = player,
            track = currentTrack,
            upNext = emptyList(),
            isPlaying = isPlaying,
            playbackSpeed = playbackSpeed,
            isSavedOffline = currentTrack.id in savedIds,
            errorMessage = errorMessage,
            onMinimize = onMinimizeWatch,
            onTogglePlay = onToggleLocalPlay,
            onPrevious = onPrevious,
            onNext = onNext,
            onEnterPip = onEnterPip,
            onToggleOffline = {},
            onSpeedChange = onSpeedChange,
            onSelectVideo = onOpenVideo,
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        containerColor = Color(0xFF0F0F0F),
        bottomBar = {
            Column(modifier = Modifier.background(Color(0xFF0F0F0F))) {
                if (!showWatchOverlay && currentTrack != null) {
                    Surface(
                        color = Color(0xFF212121),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onExpandWatch),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black),
                            ) {
                                if (currentTrack.thumbnailUrl != null) {
                                    AsyncImage(
                                        model = currentTrack.thumbnailUrl,
                                        contentDescription = currentTrack.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    currentTrack.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    currentTrack.channel,
                                    color = Color(0xFFA1A1AA),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (currentTrack.sourceType == MediaSourceType.LOCAL) {
                                OutlinedButton(onClick = onToggleLocalPlay) {
                                    Text(if (isPlaying) "Pause" else "Play", maxLines = 1, softWrap = false)
                                }
                            }
                            Text(
                                text = "✕",
                                color = Color.White,
                                fontSize = 16.sp,
                                modifier = Modifier
                                    .clickable(onClick = onCloseMiniPlayer)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                NavigationBar(containerColor = Color(0xFF0F0F0F)) {
                    NavigationBarItem(
                        selected = !showWatchOverlay && activeTab == "home",
                        onClick = {
                            onMinimizeWatch()
                            activeTab = "home"
                        },
                        icon = { Icon(painterResource(R.drawable.ic_nav_home), contentDescription = "Trang chủ") },
                        label = { Text("Trang chủ", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = !showWatchOverlay && activeTab == "shorts",
                        onClick = {
                            onMinimizeWatch()
                            activeTab = "shorts"
                        },
                        icon = { Icon(painterResource(R.drawable.ic_nav_shorts), contentDescription = "Shorts") },
                        label = { Text("Shorts", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = !showWatchOverlay && activeTab == "add",
                        onClick = {
                            onMinimizeWatch()
                            activeTab = "add"
                        },
                        icon = { Icon(painterResource(R.drawable.ic_nav_add), contentDescription = "Thêm") },
                        label = { Text("Thêm", fontSize = 11.sp) },
                    )
                    NavigationBarItem(
                        selected = !showWatchOverlay && activeTab == "library",
                        onClick = {
                            onMinimizeWatch()
                            activeTab = "library"
                        },
                        icon = { Icon(painterResource(R.drawable.ic_nav_library), contentDescription = "Thư viện") },
                        label = { Text("Thư viện", fontSize = 11.sp) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (showWatchOverlay && currentTrack != null) {
                PlayerScreen(
                    player = player,
                    track = currentTrack,
                    upNext = allVideos.filter { it.id != currentTrack.id },
                    isPlaying = isPlaying,
                    playbackSpeed = playbackSpeed,
                    isSavedOffline = currentTrack.id in savedIds,
                    errorMessage = errorMessage,
                    onMinimize = onMinimizeWatch,
                    onTogglePlay = onToggleLocalPlay,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onEnterPip = onEnterPip,
                    onToggleOffline = {
                        if (offlineCatalog.isSaved(currentTrack.id)) offlineCatalog.remove(currentTrack.id)
                        else offlineCatalog.markSaved(currentTrack, 1024L * 1024L)
                        savedRevision += 1
                    },
                    onSpeedChange = onSpeedChange,
                    onSelectVideo = onOpenVideo,
                )
            } else {
                when (activeTab) {
                    "home" -> HomeFeedScreen(
                        videos = allVideos,
                        selectedCategory = selectedCategory,
                        searchVisible = searchVisible,
                        searchQuery = searchQuery,
                        isLoading = isLoading,
                        statusBanner = statusBanner,
                        savedIds = savedIds,
                        onSelectCategory = { selectedCategory = it },
                        onToggleSearch = { searchVisible = !searchVisible },
                        onSearchQueryChange = { searchQuery = it },
                        onSubmitSearch = {
                            val pastedId = YouTubeLinkParser.extractVideoId(searchQuery)
                            if (pastedId != null) {
                                onOpenVideo(
                                    MediaItemModel(
                                        id = "yt-$pastedId",
                                        title = "YouTube Video ($pastedId)",
                                        channel = "YouTube",
                                        category = "Link trực tiếp",
                                        durationSec = 0L,
                                        uri = "https://www.youtube.com/watch?v=$pastedId",
                                        sourceType = MediaSourceType.YOUTUBE,
                                        youtubeVideoId = pastedId,
                                        thumbnailUrl = YouTubeLinkParser.thumbnailUrl(pastedId),
                                        publishedAtEpochMs = System.currentTimeMillis(),
                                    ),
                                )
                            } else if (apiKeyInput.isNotBlank()) {
                                scope.launch {
                                    isLoading = true
                                    val found = runCatching {
                                        feedRepository.searchViaDataApi(searchQuery, apiKeyInput)
                                    }.getOrDefault(emptyList())
                                    if (found.isNotEmpty()) {
                                        feedVideos.addAll(0, found)
                                        selectedCategory = "Trang chủ"
                                        statusBanner = "Tìm thấy ${found.size} video cho \"$searchQuery\""
                                    } else {
                                        statusBanner = "Không có kết quả từ YouTube API (kiểm tra API key)."
                                    }
                                    isLoading = false
                                }
                            }
                        },
                        onRefresh = ::refreshFeed,
                        onVideoClick = onOpenVideo,
                        onToggleSave = { item ->
                            if (offlineCatalog.isSaved(item.id)) offlineCatalog.remove(item.id)
                            else offlineCatalog.markSaved(item, 1024L * 1024L)
                            savedRevision += 1
                        },
                    )

                    "shorts" -> ShortsScreen(
                        items = feedVideos.filter { it.isShort }.ifEmpty { feedVideos },
                        onWatchNow = onOpenVideo,
                    )

                    "add" -> LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Text("Mở video YouTube hoặc video máy", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF181818))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("1. Dán link YouTube / Shorts bất kỳ", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    OutlinedTextField(
                                        value = linkInput,
                                        onValueChange = { linkInput = it },
                                        placeholder = { Text("https://youtu.be/... hoặc youtube.com/watch?v=...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = {
                                            val vid = YouTubeLinkParser.extractVideoId(linkInput)
                                            if (vid != null) {
                                                val item = MediaItemModel(
                                                    id = "yt-$vid",
                                                    title = "Video YouTube ($vid)",
                                                    channel = "Link trực tiếp",
                                                    category = "Link",
                                                    durationSec = 0L,
                                                    uri = "https://www.youtube.com/watch?v=$vid",
                                                    sourceType = MediaSourceType.YOUTUBE,
                                                    youtubeVideoId = vid,
                                                    thumbnailUrl = YouTubeLinkParser.thumbnailUrl(vid),
                                                    publishedAtEpochMs = System.currentTimeMillis(),
                                                    isShort = YouTubeLinkParser.isShortsUrl(linkInput),
                                                )
                                                linkInput = ""
                                                onOpenVideo(item)
                                            } else {
                                                statusBanner = "Link YouTube không hợp lệ"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0033)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("▶ Phát video ngay", color = Color.White)
                                    }
                                }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF181818))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("2. Theo dõi thêm kênh YouTube (@handle hoặc UC...)", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    OutlinedTextField(
                                        value = channelInput,
                                        onValueChange = { channelInput = it },
                                        placeholder = { Text("Ví dụ: @MrBeast hoặc @vtv24") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val raw = channelInput.trim()
                                            if (raw.isNotEmpty()) {
                                                scope.launch {
                                                    statusBanner = "Đang tìm kênh $raw..."
                                                    val cid = feedRepository.resolveChannelId(raw)
                                                    if (cid != null) {
                                                        channels.add(0, ChannelSource(cid, raw, "Mới"))
                                                        channelInput = ""
                                                        refreshFeed()
                                                        activeTab = "home"
                                                    } else {
                                                        statusBanner = "Không tìm thấy kênh $raw"
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("+ Thêm kênh vào Trang chủ")
                                    }
                                }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF181818))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("3. Mở video MP4/MKV có sẵn trên điện thoại (hỗ trợ PiP & nghe nền)", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    OutlinedButton(onClick = onPickLocalVideo, modifier = Modifier.fillMaxWidth()) {
                                        Text("Chọn file video trên máy")
                                    }
                                }
                            }
                        }
                    }

                    "library" -> LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text("Thư viện & Cài đặt", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF181818))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("YouTube Data API v3 Key (tùy chọn để tìm kiếm toàn bộ YouTube)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    OutlinedTextField(
                                        value = apiKeyInput,
                                        onValueChange = { apiKeyInput = it },
                                        placeholder = { Text("AIza...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedButton(onClick = { onSaveApiKey(apiKeyInput) }) {
                                        Text("Lưu API Key")
                                    }
                                }
                            }
                        }
                        item {
                            Text("Đã lưu (${offlineCatalog.list().size})", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        items(offlineCatalog.list(), key = { "saved-${it.item.id}" }) { entry ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF181818)),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenVideo(entry.item) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.item.channel, color = Color(0xFFA1A1AA), fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = {
                                        offlineCatalog.remove(entry.item.id)
                                        savedRevision += 1
                                    }) { Text("Bỏ lưu", maxLines = 1, softWrap = false) }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text("Lịch sử đã xem (${watchHistory.size})", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        items(watchHistory, key = { "hist-${it.id}" }) { item ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF181818)),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenVideo(item) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.channel, color = Color(0xFFA1A1AA), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
