// Media3 phơi phần lớn API dưới @UnstableApi; khai opt-in ở cấp FILE để lint không
// báo UnsafeOptInUsageError trên từng lời gọi (59 lỗi trước đây chỉ do thiếu dòng này).
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.satown.tv.ui

import androidx.activity.compose.BackHandler
import android.view.TextureView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import io.satown.tv.data.Chapter
import io.satown.tv.data.currentChapterAt
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.ui.player.PlayerKeepAlive
import io.satown.tv.ui.player.RECOVERABLE_PLAYBACK_ERRORS
import io.satown.tv.ui.player.SubCue
import io.satown.tv.ui.player.buildSatownPlayer
import io.satown.tv.ui.player.cueTextAt
import io.satown.tv.ui.player.fmtMs
import io.satown.tv.ui.player.nextFallbackUrl
import io.satown.tv.ui.player.parseSrt
import io.satown.tv.ui.player.subtitleConfigurationsOf
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.NeonCheck
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.GlassBorder
import io.satown.tv.ui.theme.GlassCard
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.NeonCyan
import io.satown.tv.ui.theme.NeonPurple
import io.satown.tv.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerScreen(
    streamUrl: String,
    vm: HomeViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // Giữ màn hình luôn bật — chỉ khi PlayerScreen đang hiển thị
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val audioTracks by vm.audioTracks.collectAsState()
    val subtitleTracks by vm.subtitleTracks.collectAsState()
    val subtitleUrls by vm.subtitleUrls.collectAsState()
    val startPositionMs by vm.startPositionMs.collectAsState()
    val defaultSubtitleIndex by vm.defaultSubtitleIndex.collectAsState()
    val defaultSubtitleContent by vm.defaultSubtitleContent.collectAsState()
    val okhttpClient = remember {
        io.satown.tv.ui.player.playerHttpClient(vm.session)
    }

    var activeStreamUrl by remember { mutableStateOf(streamUrl) }
    var retryPositionMs by remember { mutableLongStateOf(0L) }
    // Đường lui khi direct-play lỗi decode. Phải lấy URL transcode THẬT từ repo — direct-play
    // (stream?static=true) không có param videoCodec nên không thể suy ra bằng string-replace.
    val transcodeUrl by vm.transcodeUrl.collectAsState()
    var showControls by remember { mutableStateOf(true) }
    // Mỗi phím người dùng bấm lúc controls đang hiện sẽ tăng biến này, dùng làm key cho bộ đếm
    // tự ẩn → đồng hồ 4s được nạp lại. Xem comment ở "Auto-hide controls".
    var interactionTick by remember { mutableIntStateOf(0) }
    // Hộp thoại xác nhận dừng phát — xem khối xử lý Key.Back bên dưới.
    var confirmStop by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var trackPanel by remember { mutableStateOf<String?>(null) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var isEnded by remember { mutableStateOf(false) }
    var autoPlayCountdown by remember { mutableIntStateOf(10) }
    val nextEpisode by vm.nextEpisode.collectAsState()
    val mediaSegments by vm.mediaSegments.collectAsState()
    val chapters by vm.chapters.collectAsState()
    // Index (trong audioTracks list) của audio đang chọn — để hiện dấu tick trong panel.
    // -1 = chưa xác định → tự đặt về track mặc định khi audioTracks nạp xong.
    var selectedAudioIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(audioTracks) {
        if (selectedAudioIndex < 0 && audioTracks.isNotEmpty()) {
            selectedAudioIndex = vm.startAudioListIndex()
        }
    }

    // Khai báo TRƯỚC LaunchedEffect(streamUrl) vì effect đó nạp offset của phim đang phát.
    // Offset đọc trong effect chứ KHÔNG trong `remember`: remember chỉ chạy một lần nên sang
    // tập mới sẽ giữ nguyên offset của tập trước.
    val subStylePrefs = remember { io.satown.tv.data.SubtitleStylePrefs(context) }
    var subtitleTimingOffsetMs by remember { androidx.compose.runtime.mutableLongStateOf(0L) }

    // Khi đổi sang tập/phim mới (streamUrl param đổi — KHÔNG phải audio switch),
    // sync activeStreamUrl và reset state theo phiên phát mới
    LaunchedEffect(streamUrl) {
        activeStreamUrl = streamUrl
        isEnded = false
        retryPositionMs = 0L
        selectedAudioIndex = vm.startAudioListIndex()  // tập mới → audio mà tập đó đang phát
        subtitleTimingOffsetMs = subStylePrefs.timingOffsetFor(vm.playItemId) // 0 nếu phim chưa từng chỉnh
    }

    // Rating overlay
    val nowPlayingTitle by vm.nowPlayingTitle.collectAsState()
    val nowPlayingRating by vm.nowPlayingRating.collectAsState()
    var showRatingOverlay by remember { mutableStateOf(false) }
    var ratingCountdown by remember { androidx.compose.runtime.mutableIntStateOf(15) }

    // Subtitle settings — offset timing lưu persist (set 1 lần dùng mãi, bù audio TV trễ)
    var subtitleOffsetStep by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var primarySubUrl by remember { mutableStateOf<String?>(null) }
    var primaryCues by remember { mutableStateOf<List<SubCue>>(emptyList()) }
    var activePrimaryText by remember { mutableStateOf("") }
    var secondarySubUrl by remember { mutableStateOf<String?>(null) }
    var secondaryCues by remember { mutableStateOf<List<SubCue>>(emptyList()) }
    var activeSecondaryText by remember { mutableStateOf("") }

    val rootFocus = remember { FocusRequester() }
    val playPauseFocus = remember { FocusRequester() }
    val trackPanelFocus = remember { FocusRequester() }
    val nextEpFocus = remember { FocusRequester() }
    val skipFocus = remember { FocusRequester() }

    // Chapters hết trong lúc panel đang mở ở tab "chapters" -> đóng panel tránh danh sách trắng
    LaunchedEffect(chapters) {
        if (chapters.isEmpty() && trackPanel == "chapters") trackPanel = null
    }

    // Auto-hide controls — `interactionTick` là KEY BẮT BUỘC.
    // Thiếu nó thì đồng hồ chỉ chạy theo showControls/isPlaying/trackPanel, mà di chuyển D-pad
    // giữa các nút KHÔNG đổi biến nào trong số đó → controls biến mất đúng 4s sau khi hiện dù
    // người dùng đang thao tác dở. Tệ hơn: vừa ẩn xong thì trái/phải rơi vào nhánh seek ±10s bên
    // dưới, nên đang chọn nút lại hoá ra tua phim.
    LaunchedEffect(showControls, isPlaying, trackPanel, interactionTick) {
        if (showControls && isPlaying && trackPanel == null) {
            // 8s, KHÔNG phải 4s: trên D-pad người dùng ngắm rồi mới bấm, đo trên Beam thấy nhịp
            // bấm thong thả cách nhau ~5s — với 4s thì controls ẩn ngay giữa lúc đang chọn nút.
            delay(8_000)
            showControls = false
        }
    }

    // Focus routing
    LaunchedEffect(showControls, trackPanel, confirmStop) {
        delay(100)
        when {
            // Hộp thoại tự đặt focus vào nút "Tiếp tục xem"; đừng kéo focus về root.
            confirmStop -> Unit
            trackPanel != null -> runCatching { trackPanelFocus.requestFocus() }
            showControls -> runCatching { playPauseFocus.requestFocus() }
            else -> runCatching { rootFocus.requestFocus() }
        }
    }

    // TrackSelector ở composable scope để effect chọn text track native với tới được.
    // Text BẬT + preferred vi/en → ExoPlayer tự chọn sub side-load & render onCues (frame-accurate).
    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguages("vi", "en")
                    .setPreferredTextLanguages("vi", "en")
                    .setSelectUndeterminedTextLanguage(true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                    .build(),
            )
        }
    }

    // Cấu hình player (buffer 48MB, allowedVideoJoiningTimeMs=0…) nằm ở
    // main/ui/player/PlayerSupport.kt — dùng chung với mobile để hai flavor không lệch.
    val player = remember(okhttpClient) {
        buildSatownPlayer(
            context = context,
            okhttpClient = okhttpClient,
            trackSelector = trackSelector,
            debug = io.satown.tv.BuildConfig.DEBUG,
            disableAudioPassthrough = vm.session.playbackPrefs.surroundMode != io.satown.tv.data.SurroundMode.PASSTHROUGH,
        )
    }

    // Rating overlay — hiện khi bắt đầu phát và mỗi 45 phút
    LaunchedEffect(Unit) {
        while (!isPlaying) delay(200)
        showRatingOverlay = true
        while (ratingCountdown > 0) { delay(1_000); ratingCountdown-- }
        showRatingOverlay = false
    }

    LaunchedEffect(player) {
        val intervalMs = 45L * 60 * 1_000
        var accumulated = 0L
        var lastTick = System.currentTimeMillis()
        while (true) {
            delay(1_000)
            if (player.isPlaying) {
                accumulated += System.currentTimeMillis() - lastTick
                if (accumulated >= intervalMs) {
                    accumulated = 0L
                    ratingCountdown = 15
                    showRatingOverlay = true
                    while (ratingCountdown > 0) { delay(1_000); ratingCountdown-- }
                    showRatingOverlay = false
                }
            }
            lastTick = System.currentTimeMillis()
        }
    }

    // Listeners: error + buffering + video size
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Direct-play là đường ưu tiên (chỉ nó bảo đảm sub khớp timeline), nên khi decode
                // lỗi phải TỰ LUI về transcode HLS thay vì báo lỗi ra màn hình như trước.
                //  3001/3003 = container hỏng / không hỗ trợ  · 4001-4004 = decoder lỗi/không đủ sức
                //  5001/5002 = AudioTrack lỗi (device không nhận codec audio)
                // Chuỗi hạ cấp: direct-play → transcode HLS → transcode ép H264.
                val next = if (error.errorCode in RECOVERABLE_PLAYBACK_ERRORS)
                    nextFallbackUrl(activeStreamUrl, transcodeUrl) else null
                if (next != null) {
                    retryPositionMs = player.currentPosition.coerceAtLeast(0L)
                    activeStreamUrl = next
                } else {
                    playerError = "[${error.errorCode}] ${error.message}\n${error.cause?.message}"
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) isEnded = true
            }
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.width > 0 && size.height > 0) {
                    videoAspectRatio = size.width.toFloat() / size.height.toFloat() *
                        size.pixelWidthHeightRatio
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }


    LaunchedEffect(activeStreamUrl, subtitleUrls) {
        playerError = null
        isEnded = false
        player.stop()

        val mediaItem = MediaItem.Builder()
            .setUri(activeStreamUrl)
            .setSubtitleConfigurations(subtitleConfigurationsOf(subtitleUrls))
            .build()

        // QUAN TRỌNG: truyền startPosition vào setMediaItem thay vì prepare() rồi mới seekTo().
        // prepare() ở vị trí 0 sẽ request segment 0 ngay → Jellyfin start transcode t=0,
        // rồi seekTo mới hủy → server churn + race: dữ liệu đầu stream lọt vào pipeline
        // trước khi flush → "tiếng lặp lại đoạn cũ, hình đứng chờ" (lúc trúng lúc không).
        val startAt = if (retryPositionMs > 0L) retryPositionMs else startPositionMs
        if (startAt > 0L) player.setMediaItem(mediaItem, startAt)
        else player.setMediaItem(mediaItem)
        retryPositionMs = 0L
        player.prepare()
        player.playWhenReady = true
    }

    // Auto-select sub mặc định khi subtitleUrls load xong
    LaunchedEffect(subtitleUrls, defaultSubtitleIndex) {
        if (subtitleUrls.isNotEmpty() && defaultSubtitleIndex >= 0) {
            primarySubUrl = subtitleUrls.getOrNull(defaultSubtitleIndex)?.third
        } else {
            primarySubUrl = null // tập này không tự bật sub → đừng giữ URL của tập trước
        }
    }

    // Render primary NATIVE qua onCues (ExoPlayer vẽ text track đúng đồng hồ media, KHÔNG trượt dù
    // seek). Offset > 0 (bù audio TV trễ) vẫn dùng native — hoãn setCues bằng postDelayed. Chỉ rơi
    // về manual khi offset < 0 (hiện sub SỚM hơn — postDelayed không làm được, cần poll nhìn trước).
    val manualPrimary = subtitleTimingOffsetMs < 0L
    var tracksVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { tracksVersion++ }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    // Chọn text track native theo primarySubUrl. AN TOÀN: chỉ TẮT text khi user tắt sub hoặc
    // đang manual — nếu không tìm thấy track khớp thì GIỮ text bật để ExoPlayer tự chọn (preferred
    // vi/en), tránh trắng sub như lần trước.
    LaunchedEffect(primarySubUrl, manualPrimary, tracksVersion) {
        val params = trackSelector.buildUponParameters()
        params.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        if (primarySubUrl == null || manualPrimary) {
            params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            val idx = subtitleUrls.firstOrNull { it.third == primarySubUrl }?.first
            val pos = subtitleUrls.indexOfFirst { it.third == primarySubUrl }
            val textGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
            fun idOf(g: androidx.media3.common.Tracks.Group) =
                (0 until g.length).firstNotNullOfOrNull { g.getTrackFormat(it).id }
            // Khớp CHÍNH XÁC theo id gắn lúc side-load ("external:<streamIndex>").
            val exact = textGroups.firstOrNull { g ->
                (0 until g.length).any { g.getTrackFormat(it).id?.endsWith("external:$idx") == true }
            }
            // Đường lui CHỈ trong nhóm side-load của mình — trước đây dùng thẳng textGroups[pos],
            // nếu luồng HLS mang text track riêng của server thì thứ tự lệch → chọn nhầm track.
            val externalGroups = textGroups.filter { idOf(it)?.contains("external:") == true }
            val group = exact ?: externalGroups.getOrNull(pos)
            if (group != null) params.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
        }
        trackSelector.setParameters(params.build())
    }

    // Đổi audio khi ĐANG direct-play: chọn thẳng track trong file bằng ExoPlayer, không dựng lại
    // luồng → đổi tức thì và timeline giữ nguyên nên sub vẫn khớp.
    val isDirectPlay by vm.isDirectPlay.collectAsState()
    val directPlayAudioIndex by vm.directPlayAudioIndex.collectAsState()
    LaunchedEffect(directPlayAudioIndex, isDirectPlay, tracksVersion) {
        if (!isDirectPlay) return@LaunchedEffect
        val params = trackSelector.buildUponParameters()
        params.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (directPlayAudioIndex >= 0) {
            val pos = audioTracks.indexOfFirst { it.index == directPlayAudioIndex }
            val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
            // Khớp theo ngôn ngữ khi CHỈ có một nhóm khớp; không chắc thì theo thứ tự danh sách.
            val lang = audioTracks.getOrNull(pos)?.language?.lowercase()?.take(2)
            val byLang = if (lang.isNullOrEmpty()) emptyList() else groups.filter { g ->
                (0 until g.length).any {
                    g.getTrackFormat(it).language?.lowercase()?.startsWith(lang) == true
                }
            }
            val group = byLang.singleOrNull() ?: groups.getOrNull(pos)
            if (group != null) {
                params.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
            }
        }
        trackSelector.setParameters(params.build())
    }

    // Manual primary: CHỈ khi bật timing offset (parse SRT + shift + poll)
    LaunchedEffect(primarySubUrl, manualPrimary) {
        primaryCues = emptyList()
        activePrimaryText = ""
        if (!manualPrimary) return@LaunchedEffect
        val url = primarySubUrl ?: return@LaunchedEffect
        val preloaded = defaultSubtitleContent
        val defaultUrl = subtitleUrls.getOrNull(defaultSubtitleIndex)?.third
        if (preloaded != null && url == defaultUrl) {
            primaryCues = parseSrt(preloaded)
        } else {
            runCatching {
                val content = io.satown.tv.data.SatownHttp.fetchText(url)
                primaryCues = parseSrt(content)
            }.onFailure { primaryCues = emptyList() }
        }
    }

    // Secondary subtitle: fetch + parse when URL changes
    LaunchedEffect(secondarySubUrl) {
        secondaryCues = emptyList()
        activeSecondaryText = ""
        val url = secondarySubUrl ?: return@LaunchedEffect
        runCatching {
            val content = io.satown.tv.data.SatownHttp.fetchText(url)
            secondaryCues = parseSrt(content)
        }.onFailure { secondaryCues = emptyList() }
    }

    // Keep-alive: report tiến trình MỖI 10s BẤT KỂ trạng thái (kể cả pause / buffering).
    // Jellyfin kill transcode job nếu không được ping — trước đây chỉ report khi đang phát,
    // buffer đầy / pause lâu là session chết → xin segment kế tiếp treo vô hạn (spinner mãi).
    PlayerKeepAlive(player) { pos, paused -> vm.reportPlaybackProgress(pos, paused) }

    // Poll position + report progress every 10s
    LaunchedEffect(player) {
        // Guard: CHỈ đọc currentPosition khi STATE_READY. Trong BUFFERING (kể cả sau seek),
        // StandaloneMediaClock trôi theo wall-clock → vị trí ảo → sub lệch, nhất là khi seek
        // liên tục trên HLS transcode (server phải transcode segment mới, buffer lâu).
        // Vị trí sau seek đã được onPositionDiscontinuity cập nhật chính xác rồi.
        while (true) {
            duration = player.duration.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            if (player.playbackState == androidx.media3.common.Player.STATE_READY) {
                position = player.currentPosition.coerceAtLeast(0L)
            }
            delay(100)
        }
    }

    // Vòng khớp CUE tách riêng, dày gấp 3 (~1 frame @30fps). Dùng cho sub phụ (ExoPlayer chỉ render
    // native được 1 text track) và cho sub chính khi bật offset âm. Trước đây dùng chung vòng 100ms
    // của giao diện → sai số tới 100ms. Chỉ chạy khi có cue cần khớp → đường mặc định không tốn gì.
    LaunchedEffect(player, primaryCues, secondaryCues) {
        if (primaryCues.isEmpty() && secondaryCues.isEmpty()) return@LaunchedEffect
        while (true) {
            if (player.playbackState == androidx.media3.common.Player.STATE_READY) {
                val adjPos = player.currentPosition.coerceAtLeast(0L) - subtitleTimingOffsetMs
                activePrimaryText = if (primaryCues.isNotEmpty())
                    cueTextAt(primaryCues, adjPos)
                else ""
                activeSecondaryText = cueTextAt(secondaryCues, adjPos)
            }
            delay(33)
        }
    }

    // Report start when player becomes ready, report stopped on dispose
    DisposableEffect(player) {
        val readyListener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    vm.reportPlaybackStart(player.currentPosition.coerceAtLeast(0L))
                }
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                if (!playing && player.playbackState != Player.STATE_ENDED) {
                    vm.reportPlaybackProgress(player.currentPosition.coerceAtLeast(0L), isPaused = true)
                }
            }
        }
        player.addListener(readyListener)
        onDispose {
            vm.reportPlaybackStopped(player.currentPosition.coerceAtLeast(0L))
            player.removeListener(readyListener)
            player.release()
        }
    }

    // Cập nhật sub ngay khi seek hoàn tất — DisposableEffect riêng để capture primaryCues/secondaryCues mới nhất
    DisposableEffect(player, primaryCues, secondaryCues) {
        val seekListener = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                val pos = newPosition.positionMs.coerceAtLeast(0L)
                val adj = pos - subtitleTimingOffsetMs
                activePrimaryText = cueTextAt(primaryCues, adj)
                activeSecondaryText = cueTextAt(secondaryCues, adj)
            }
        }
        player.addListener(seekListener)
        onDispose { player.removeListener(seekListener) }
    }

    // Back đi theo từng LỚP, KHÔNG thoát thẳng.
    //
    // PHẢI dùng BackHandler, KHÔNG bắt `Key.Back` trong `onKeyEvent`: đo trên Beam thấy phím Center
    // sinh key event bình thường còn Back thì KHÔNG BAO GIỜ tới Compose — hệ thống đẩy nó qua
    // OnBackPressedDispatcher. Nhánh `Key.Back` cũ ở đây là CODE CHẾT; PlayerScreen lại là màn DUY
    // NHẤT thiếu BackHandler (SearchOverlay, MovieDetailModal, AllMoviesScreen đều có), nên Back rơi
    // xuống Activity xử lý mặc định → đang tắt panel/nút trên player là văng thẳng ra ngoài.
    val handleBack = {
        when {
            playerError != null -> onBack() // màn lỗi che mất hộp thoại "dừng phát?" → Back tưởng như liệt
            confirmStop -> confirmStop = false
            trackPanel != null -> { trackPanel = null; showControls = true }
            showControls -> showControls = false
            else -> confirmStop = true
        }
    }
    BackHandler { handleBack() }

    // ── Root container ────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Invisible focus holder: always catches keys when nothing else has focus
            .focusRequester(rootFocus)
            .focusable()
            // Quan sát MỌI phím trước khi nút con xử lý, chỉ để nạp lại đồng hồ tự ẩn.
            // Luôn trả false → không đổi hành vi phím nào.
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    vm.noteInteraction()
                    if (showControls) interactionTick++
                }
                false
            }
            .onKeyEvent { event ->
                // Máy nào CÓ đưa Back tới Compose (emulator) thì Compose dùng nó để đẩy focus từ nút
                // ra khung này, nên lần bấm đầu tưởng như liệt. Nhận luôn ở đây, BackHandler lo phần còn lại.
                if (event.key == Key.Back) {
                    if (event.type == KeyEventType.KeyUp) handleBack()
                    return@onKeyEvent true
                }
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                // Hộp thoại xác nhận đang mở: KHÔNG được nuốt phím nào, để trái/phải còn chuyển
                // focus giữa "Dừng phát" và "Tiếp tục xem", và OK còn bấm được nút. Thiếu guard này
                // thì trái/phải rơi vào nhánh tua ±10s bên dưới → hộp thoại hiện ra mà không bấm được.
                if (confirmStop) return@onKeyEvent false
                when (event.key) {
                    // Seek with Left/Right only when controls are hidden
                    Key.DirectionLeft -> {
                        if (!showControls) {
                            player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!showControls) {
                            player.seekTo(player.currentPosition + 10_000); true
                        } else false
                    }
                    // Center/Enter: show controls if hidden, otherwise let focused button handle it
                    Key.DirectionCenter, Key.Enter -> {
                        if (!showControls) { showControls = true; true } else false
                    }
                    else -> false // don't open controls on random keys
                }
            },
    ) {
        // ── Video surface — keep original aspect ratio ─────────
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                }.also { player.setVideoTextureView(it) }
            },
            modifier = Modifier
                .align(Alignment.Center)
                .aspectRatio(videoAspectRatio),
        )

        // ── Subtitle overlay ───────────────────────────────────
        val bottomFraction = (0.08f + subtitleOffsetStep * 0.05f).coerceIn(0.02f, 0.80f)
        var subtitleViewRef by remember { mutableStateOf<androidx.media3.ui.SubtitleView?>(null) }
        AndroidView(
            factory = { ctx ->
                androidx.media3.ui.SubtitleView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    val stylePrefs = io.satown.tv.data.SubtitleStylePrefs(ctx)
                    setStyle(stylePrefs.toCaptionStyle())
                    setFractionalTextSize(androidx.media3.ui.SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * stylePrefs.sizeScale)
                    setApplyEmbeddedStyles(true)
                    subtitleViewRef = this
                }
            },
            update = { it.setBottomPaddingFraction(bottomFraction) },
            modifier = Modifier.fillMaxSize(),
        )
        // Manual render — CHỈ khi bật timing offset (native không shift được)
        LaunchedEffect(activePrimaryText, manualPrimary) {
            if (manualPrimary) {
                subtitleViewRef?.setCues(
                    if (activePrimaryText.isNotEmpty())
                        listOf(
                            androidx.media3.common.text.Cue.Builder().setText(
                                androidx.core.text.HtmlCompat.fromHtml(
                                    activePrimaryText.replace("\n", "<br>"),
                                    androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY,
                                )
                            ).build()
                        )
                    else emptyList()
                )
            }
        }
        // Native render — ExoPlayer vẽ cue khớp frame. Offset > 0: hoãn setCues bằng postDelayed để
        // sub hiện trễ đúng offset (bù audio ra loa TV trễ) mà VẪN native (không trượt như manual poll).
        DisposableEffect(player, manualPrimary, subtitleTimingOffsetMs) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val delay = subtitleTimingOffsetMs.coerceAtLeast(0L)
            val cueListener = object : Player.Listener {
                override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                    if (manualPrimary) return
                    val cues = cueGroup.cues
                    if (delay == 0L) subtitleViewRef?.setCues(cues)
                    else handler.postDelayed({ subtitleViewRef?.setCues(cues) }, delay)
                }
            }
            player.addListener(cueListener)
            onDispose { handler.removeCallbacksAndMessages(null); player.removeListener(cueListener) }
        }

        // ── Secondary subtitle overlay — sits BELOW primary ────
        if (activeSecondaryText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 8.dp, start = 40.dp, end = 40.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = activeSecondaryText.replace(Regex("</?[ib]>"), ""),
                    fontSize = 16.sp,
                    color = Color(0xFFFFEB3B),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .background(Color(0x88000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        // ── Next episode countdown overlay ─────────────────────
        if (isEnded && nextEpisode != null) {
            // remember: chốt một lần, vì phím user bấm ngay sau đó sẽ đưa bộ đếm về 0
            val askStillWatching = remember { vm.shouldAskStillWatching() }
            LaunchedEffect(Unit) {
                delay(100)
                runCatching { nextEpFocus.requestFocus() }
                if (askStillWatching) {
                    view.keepScreenOn = false // không ai trả lời thì cho màn hình tắt
                    return@LaunchedEffect
                }
                autoPlayCountdown = 10
                while (autoPlayCountdown > 0) {
                    delay(1000)
                    autoPlayCountdown--
                }
                vm.playNextEpisode(auto = true)
            }
            if (askStillWatching) DisposableEffect(Unit) { onDispose { view.keepScreenOn = true } }
            Box(
                Modifier.fillMaxSize().background(Color(0xCC000000)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(40.dp),
                ) {
                    Text(if (askStillWatching) "Bạn còn xem không?" else "Tập tiếp theo", fontSize = 14.sp, color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Medium)
                    Text(
                        nextEpisode!!.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            onClick = { vm.playNextEpisode() },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(containerColor = AccentPurple, focusedContainerColor = AccentPurple.copy(alpha = 0.8f)),
                            modifier = Modifier.focusRequester(nextEpFocus),
                        ) {
                            Box(Modifier.background(AccentGradient).padding(horizontal = 28.dp, vertical = 12.dp)) {
                                Text(if (askStillWatching) "▶ Xem tiếp" else "▶ Xem ngay ($autoPlayCountdown)", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            onClick = { isEnded = false; onBack() },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(containerColor = GlassCard, focusedContainerColor = GlassBorder),
                        ) {
                            Box(Modifier.padding(horizontal = 28.dp, vertical = 12.dp)) {
                                Text("Dừng lại", fontSize = 15.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
            return@Box
        }

        // ── Rating overlay ─────────────────────────────────────
        AnimatedVisibility(
            visible = showRatingOverlay,
            enter = fadeIn(tween(600)),
            exit = fadeOut(tween(600)),
        ) {
            TvRatingOverlay(
                rating = nowPlayingRating,
                title = nowPlayingTitle,
                phase = when { ratingCountdown > 10 -> 0; ratingCountdown > 5 -> 1; else -> 2 },
            )
        }

        // ── Buffering indicator ────────────────────────────────
        if (isBuffering) PlayerBufferingIndicator()

        // ── Error overlay ──────────────────────────────────────
        if (playerError != null) {
            Box(
                Modifier.fillMaxSize().background(Color(0xCC000000)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(40.dp),
                ) {
                    Text("❌ Lỗi phát video", fontSize = 20.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                    Text(playerError ?: "", fontSize = 12.sp, color = Color.White)
                    PlayerPillBtn(icon = "‹", label = "Quay lại", onClick = onBack, autoFocus = true)
                }
            }
            return@Box
        }

        // ── Netflix controls ───────────────────────────────────
        AnimatedVisibility(
            visible = showControls && trackPanel == null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            PlayerControls(
                title = nowPlayingTitle,
                isPlaying = isPlaying,
                position = position,
                duration = duration,
                playPauseFocus = playPauseFocus,
                onPlayPause = { if (player.isPlaying) player.pause() else player.play() },
                onSeekBack = { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)) },
                onSeekForward = { player.seekTo(player.currentPosition + 10_000) },
                onClose = onBack,
                onAudioClick = { trackPanel = "audio" },
                onSubtitleClick = { trackPanel = "subtitle" },
                hasChapters = chapters.isNotEmpty(),
                onChaptersClick = { trackPanel = "chapters" },
            )
        }

        // ── Nút Bỏ qua Intro / Credits (MediaSegments) — tự focus để bấm OK là skip ────
        val activeSeg = remember(position, mediaSegments) {
            mediaSegments.firstOrNull {
                (it.type == "Intro" || it.type == "Outro") &&
                    position in (it.startTicks / 10_000)..(it.endTicks / 10_000)
            }
        }
        if (activeSeg != null && trackPanel == null && !isEnded) {
            val isOutro = activeSeg.type == "Outro"
            val label = when {
                isOutro && nextEpisode != null -> "Tập tiếp  ▶"
                isOutro -> "Bỏ qua credits"
                else -> "Bỏ qua intro  ⏭"
            }
            LaunchedEffect(activeSeg.id) { delay(150); runCatching { skipFocus.requestFocus() } }
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 56.dp)) {
                Surface(
                    onClick = {
                        if (isOutro && nextEpisode != null) vm.playNextEpisode()
                        else player.seekTo(activeSeg.endTicks / 10_000)
                    },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = Color(0xE6111827),
                        focusedContainerColor = AccentPurple,
                    ),
                    modifier = Modifier.focusRequester(skipFocus),
                ) {
                    Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // ── Track panel ────────────────────────────────────────
        AnimatedVisibility(
            visible = trackPanel != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            TrackPanel(
                tab = trackPanel ?: "audio",
                audioTracks = audioTracks,
                subtitleTracks = subtitleTracks,
                subtitleUrls = subtitleUrls,
                chapters = chapters,
                currentChapter = currentChapterAt(chapters, position),
                onChapterSelect = { player.seekTo(it.startMs) },
                selectedAudioIndex = selectedAudioIndex,
                panelFocus = trackPanelFocus,
                subtitleOffsetStep = subtitleOffsetStep,
                onOffsetChange = { subtitleOffsetStep = (subtitleOffsetStep + it).coerceIn(-6, 10) },
                subtitleTimingOffsetMs = subtitleTimingOffsetMs,
                onTimingOffsetChange = {
                    subtitleTimingOffsetMs = (subtitleTimingOffsetMs + it).coerceIn(-10_000L, 10_000L)
                    subStylePrefs.setTimingOffset(vm.playItemId, subtitleTimingOffsetMs) // chỉ cho phim này
                },
                primarySubUrl = primarySubUrl,
                onPrimarySubSelect = { primarySubUrl = it; vm.rememberSubtitleChoice(it) },
                secondarySubUrl = secondarySubUrl,
                onSecondarySubSelect = { secondarySubUrl = it },
                onAudioSelect = { listIndex ->
                    // Luồng HLS transcode chỉ có 1 audio rendition/session → phải re-resolve session
                    // với AudioStreamIndex mới rồi reload player. NHƯNG khi đang direct-play thì
                    // URL không đổi: ExoPlayer đổi track ngay trong file (xem LaunchedEffect
                    // directPlayAudioIndex), không reload gì cả.
                    val stream = audioTracks.getOrNull(listIndex)
                    if (stream != null) {
                        selectedAudioIndex = listIndex
                        vm.rememberAudioChoice(stream)
                        scope.launch {
                            // Pause + chốt vị trí ngay — không để stream cũ chạy tiếp lúc chờ resolve
                            val switchPos = player.currentPosition
                            player.pause()
                            val newUrl = vm.resolveAudioSwitch(stream.index)
                            if (newUrl == activeStreamUrl) {
                                player.play() // direct-play: không reload, chỉ phát tiếp
                            } else if (newUrl != null) {
                                retryPositionMs = switchPos
                                activeStreamUrl = newUrl
                            } else {
                                player.play() // resolve fail → phát tiếp stream cũ
                            }
                        }
                    }
                },
                onDismiss = { trackPanel = null; showControls = true },
            )
        }

        if (confirmStop) {
            StopPlaybackDialog(
                onConfirm = onBack,
                onDismiss = { confirmStop = false },
            )
        }
    }
}

/**
 * Hỏi trước khi rời player. Mặc định focus vào "Tiếp tục xem" — lỡ tay bấm OK thì KHÔNG mất phim
 * đang xem; muốn thoát phải chủ động sang trái.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StopPlaybackDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val keepFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); runCatching { keepFocus.requestFocus() } }
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .width(460.dp)
                .background(Color(0xF2111827), RoundedCornerShape(20.dp))
                .padding(32.dp),
        ) {
            Text("Bạn có muốn dừng phát không?", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onConfirm,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = GlassCard,
                        focusedContainerColor = GlassBorder,
                    ),
                ) {
                    Box(Modifier.padding(horizontal = 26.dp, vertical = 13.dp)) {
                        Text("Dừng phát", fontSize = 15.sp, color = Color.White)
                    }
                }
                Surface(
                    onClick = onDismiss,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = AccentPurple,
                        focusedContainerColor = AccentPurple.copy(alpha = 0.85f),
                    ),
                    modifier = Modifier.focusRequester(keepFocus),
                ) {
                    Box(Modifier.background(AccentGradient).padding(horizontal = 26.dp, vertical = 13.dp)) {
                        Text("▶  Tiếp tục xem", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Text("Nhấn Back để tiếp tục xem", fontSize = 11.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ── Controls overlay ────────────────────────────────────────────────────────

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlayerControls(
    title: String,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    playPauseFocus: FocusRequester,
    onPlayPause: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onClose: () -> Unit,
    onAudioClick: () -> Unit,
    onSubtitleClick: () -> Unit,
    hasChapters: Boolean,
    onChaptersClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x55000000)),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .background(Brush.verticalGradient(listOf(Color(0xBB000000), Color.Transparent)))
                .padding(horizontal = 40.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PlayerPillBtn(icon = "‹", onClick = onClose)
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 24.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayerPillBtn(icon = "🔊", label = "Âm thanh", onClick = onAudioClick)
                PlayerPillBtn(icon = "💬", label = "Phụ đề", onClick = onSubtitleClick)
                if (hasChapters) PlayerPillBtn(icon = "🎬", label = "Phân cảnh", onClick = onChaptersClick)
            }
        }

        // Center: seek ← | play/pause | seek →
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerCircleBtn(label = "⟲\n10", onClick = onSeekBack)

            Surface(
                onClick = onPlayPause,
                modifier = Modifier.size(72.dp).focusRequester(playPauseFocus),
                shape = ClickableSurfaceDefaults.shape(CircleShape),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color(0x55FFFFFF),
                    focusedContainerColor = Color(0xCCFFFFFF),
                ),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (isPlaying) "⏸" else "▶", fontSize = 28.sp)
                }
            }

            PlayerCircleBtn(label = "10\n⟳", onClick = onSeekForward)
        }

        // Bottom progress
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                .padding(horizontal = 40.dp, vertical = 28.dp),
        ) {
            val pct = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
            Box(
                Modifier.fillMaxWidth().height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(Color(0x44FFFFFF)),
            ) {
                Box(Modifier.fillMaxWidth(pct).height(4.dp).background(AccentGradient))
                if (pct > 0f) {
                    Box(Modifier.fillMaxWidth(pct).height(4.dp), contentAlignment = Alignment.CenterEnd) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmtMs(position), fontSize = 13.sp, color = TextPrimary)
                Text("-${fmtMs((duration - position).coerceAtLeast(0L))}", fontSize = 13.sp, color = Muted)
            }
        }
    }
}

// ── Track panel ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TrackPanel(
    tab: String,
    audioTracks: List<MediaStream>,
    subtitleTracks: List<MediaStream>,
    subtitleUrls: List<Triple<Int, String, String>>,
    chapters: List<Chapter>,
    currentChapter: Chapter?,
    onChapterSelect: (Chapter) -> Unit,
    selectedAudioIndex: Int,
    panelFocus: FocusRequester,
    subtitleOffsetStep: Int,
    onOffsetChange: (Int) -> Unit,
    subtitleTimingOffsetMs: Long,
    onTimingOffsetChange: (Long) -> Unit,
    primarySubUrl: String?,
    onPrimarySubSelect: (String?) -> Unit,
    secondarySubUrl: String?,
    onSecondarySubSelect: (String?) -> Unit,
    onAudioSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0x88000000))) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(340.dp)
                .fillMaxHeight()
                .background(Color(0xF2111827))
                .padding(top = 48.dp, start = 20.dp, end = 20.dp, bottom = 32.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when (tab) {
                        "audio" -> "🔊  Âm thanh"
                        "chapters" -> "🎬  Phân cảnh"
                        else -> "💬  Phụ đề"
                    },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
                )
                PlayerPillBtn(icon = "✕", onClick = onDismiss)
            }

            Spacer(Modifier.height(20.dp))

            if (tab == "chapters") {
                // Danh sách chương dùng LazyColumn RIÊNG (không nằm trong Column
                // verticalScroll bên dưới) — chỉ ô đang hiển thị mới dựng/tải ảnh,
                // tránh tải toàn bộ ảnh chương cùng lúc khi mở tab.
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(chapters.size) { i ->
                        val chapter = chapters[i]
                        ChapterItem(
                            chapter = chapter,
                            isCurrent = chapter.index == currentChapter?.index,
                            modifier = if (i == 0) Modifier.focusRequester(panelFocus) else Modifier,
                            onClick = { onChapterSelect(chapter); onDismiss() },
                        )
                    }
                }
                return@Column
            }

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (tab == "audio") {
                    if (audioTracks.isEmpty()) {
                        Text("Không có track", color = Muted, fontSize = 14.sp)
                    } else {
                        audioTracks.forEachIndexed { i, stream ->
                            TrackItem(
                                stream = stream,
                                isSelected = i == selectedAudioIndex,
                                modifier = if (i == 0) Modifier.focusRequester(panelFocus) else Modifier,
                                onClick = { onAudioSelect(i); onDismiss() },
                            )
                        }
                    }
                } else {
                    // ── Offset control ──────────────────────────
                    Text("Vị trí phụ đề", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerPillBtn(icon = "↓", onClick = { onOffsetChange(-1) })
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E2A45))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val label = when {
                                subtitleOffsetStep == 0 -> "Mặc định"
                                subtitleOffsetStep > 0 -> "+$subtitleOffsetStep"
                                else -> "$subtitleOffsetStep"
                            }
                            Text(label, fontSize = 13.sp, color = TextPrimary)
                        }
                        PlayerPillBtn(icon = "↑", onClick = { onOffsetChange(+1) })
                    }

                    Spacer(Modifier.height(12.dp))

                    // ── Timing offset ───────────────────────────
                    Text("Thời gian phụ đề", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerPillBtn(icon = "−", onClick = { onTimingOffsetChange(-250L) })
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E2A45))
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val label = when {
                                subtitleTimingOffsetMs == 0L -> "Đồng bộ"
                                subtitleTimingOffsetMs > 0 -> "+%.2fs".format(subtitleTimingOffsetMs / 1000f)
                                else -> "%.2fs".format(subtitleTimingOffsetMs / 1000f)
                            }
                            Text(label, fontSize = 13.sp, color = TextPrimary)
                        }
                        PlayerPillBtn(icon = "+", onClick = { onTimingOffsetChange(+250L) })
                    }
                    if (subtitleTimingOffsetMs != 0L) {
                        Text(
                            "Đặt lại",
                            fontSize = 12.sp,
                            color = AccentBlue,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .focusable()
                                .clickable { onTimingOffsetChange(-subtitleTimingOffsetMs) },
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // ── Primary subtitle list ───────────────────
                    Text("Phụ đề chính", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    if (subtitleTracks.isEmpty()) {
                        Text("Không có", color = Muted, fontSize = 13.sp)
                    } else {
                        // Tắt
                        Surface(
                            onClick = { onPrimarySubSelect(null); onDismiss() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (primarySubUrl == null) Color(0xFF1E3A50) else Color.Transparent,
                                focusedContainerColor = Color(0xFF1E2A45),
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                        ) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tắt", fontSize = 14.sp, color = TextPrimary)
                                if (primarySubUrl == null) NeonCheck(12.sp)
                            }
                        }
                        subtitleTracks.forEachIndexed { i, stream ->
                            val url = subtitleUrls.getOrNull(i)?.third
                            TrackItem(
                                stream = stream,
                                isSelected = primarySubUrl != null && primarySubUrl == url,
                                modifier = if (i == 0) Modifier.focusRequester(panelFocus) else Modifier,
                                onClick = {
                                    onPrimarySubSelect(url ?: subtitleUrls.firstOrNull()?.third)
                                    onDismiss()
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // ── Secondary subtitle list ─────────────────
                    Text("Phụ đề phụ (vàng)", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))

                    Surface(
                        onClick = { onSecondarySubSelect(null) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (secondarySubUrl == null) Color(0xFF1E3A50) else Color.Transparent,
                            focusedContainerColor = Color(0xFF1E2A45),
                        ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Tắt", fontSize = 14.sp, color = TextPrimary)
                            if (secondarySubUrl == null) NeonCheck(12.sp)
                        }
                    }

                    subtitleUrls.forEachIndexed { i, (index, _, url) ->
                        val track = subtitleTracks.getOrNull(i)
                        val label = track?.displayTitle ?: track?.language ?: "Track $index"
                        val isSelected = secondarySubUrl == url
                        Surface(
                            onClick = { onSecondarySubSelect(url) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isSelected) Color(0xFF1E3A50) else Color.Transparent,
                                focusedContainerColor = Color(0xFF1E2A45),
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, fontSize = 14.sp, color = TextPrimary)
                                if (isSelected) NeonCheck(12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TrackItem(stream: MediaStream, isSelected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) Color(0xFF1E3A50) else Color.Transparent,
            focusedContainerColor = Color(0xFF1E2A45),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(stream.displayTitle ?: stream.language ?: "Track ${stream.index}", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                if (stream.isDefault) Text("Mặc định", fontSize = 11.sp, color = Muted)
            }
            if (isSelected) NeonCheck(14.sp)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ChapterItem(
    chapter: Chapter,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isCurrent) Color(0xFF1E3A50) else Color.Transparent,
            focusedContainerColor = Color(0xFF1E2A45),
        ),
        // Viền gradient CHỈ cho focus — xem commit 7f4e012
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                BorderStroke(1.5.dp, Brush.linearGradient(listOf(NeonCyan, NeonPurple))),
                shape = RoundedCornerShape(10.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(127.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(GlassCard),
            ) {
                if (chapter.imageUrl != null) {
                    AsyncImage(
                        model = chapter.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(fmtMs(chapter.startMs), fontSize = 13.sp, color = TextPrimary)
                if (isCurrent) NeonCheck(13.sp)
            }
        }
    }
}

// ── Shared small components ──────────────────────────────────────────────────

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlayerCircleBtn(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color(0x44FFFFFF),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
        modifier = Modifier.size(56.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PlayerPillBtn(
    icon: String = "",
    label: String? = null,
    onClick: () -> Unit,
    autoFocus: Boolean = false,
) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(autoFocus) { if (autoFocus) { delay(80); runCatching { fr.requestFocus() } } }
    Surface(
        onClick = onClick,
        modifier = Modifier.focusRequester(fr),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0x44FFFFFF),
            focusedContainerColor = Color(0x99FFFFFF),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Row(
            Modifier.padding(horizontal = if (label != null) 14.dp else 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon.isNotEmpty()) Text(icon, fontSize = 15.sp, color = Color.White)
            if (label != null) Text(label, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun TvRatingOverlay(rating: String?, title: String, phase: Int) {
    // 3 pha kiểu Netflix: 0 = "Bạn đang xem" + tên phim, 1 = content rating, 2 = Satown Studio.
    // Rating trống → pha 1 nhảy sang branding luôn.
    val effectivePhase = if (phase == 1 && rating.isNullOrBlank()) 2 else phase
    Box(
        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = androidx.compose.ui.Modifier
                .padding(start = 48.dp, top = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC000000))
                .padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
            AnimatedContent(
                targetState = effectivePhase,
                transitionSpec = {
                    (fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 })
                        .togetherWith(fadeOut(tween(300)) + slideOutVertically(tween(300)) { -it / 2 })
                },
                label = "ratingPhase",
            ) { p ->
                when (p) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Bạn đang xem", fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
                        Text(title.ifBlank { "…" }, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Phân loại nội dung", fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
                        Box(
                            modifier = androidx.compose.ui.Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(rating ?: "", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                    }
                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = androidx.compose.ui.Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(AccentGradient),
                        )
                        Text("Satown Studio", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}


@Composable
private fun PlayerBufferingIndicator() {
    val transition = rememberInfiniteTransition(label = "buffering")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bar",
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .width(160.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1E2A45)),
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(3.dp)
                    .offset { IntOffset((progress * 96.dp.toPx()).toInt(), 0) }
                    .clip(RoundedCornerShape(50))
                    .background(AccentGradient),
            )
        }
    }
}























