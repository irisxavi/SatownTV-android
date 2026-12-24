// Media3 phơi phần lớn API dưới @UnstableApi; khai opt-in ở cấp FILE để lint không
// báo UnsafeOptInUsageError trên từng lời gọi (59 lỗi trước đây chỉ do thiếu dòng này).
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.satown.tv.ui

import android.view.TextureView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import io.satown.tv.ui.theme.NeonBorderGradient
import io.satown.tv.ui.theme.NeonCyan
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.common.TrackSelectionOverride
import androidx.compose.ui.unit.IntOffset
import io.satown.tv.data.Chapter
import io.satown.tv.data.currentChapterAt
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.ui.player.PlayerKeepAlive
import io.satown.tv.ui.player.RECOVERABLE_PLAYBACK_ERRORS
import io.satown.tv.ui.player.SubCue
import io.satown.tv.ui.player.buildSatownPlayer
import io.satown.tv.ui.player.cueTextAt
import io.satown.tv.ui.player.fmtMs
import io.satown.tv.ui.player.parseSrt
import io.satown.tv.ui.player.subtitleConfigurationsOf
import io.satown.tv.ui.components.NeonCheck
import io.satown.tv.ui.theme.AccentBlue
import io.satown.tv.ui.theme.AccentGradient
import io.satown.tv.ui.theme.AccentPurple
import io.satown.tv.ui.theme.Muted
import io.satown.tv.ui.theme.TextPrimary
import io.satown.tv.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class QualityOption(val label: String, val bitrate: Int, val maxWidth: Int?, val maxHeight: Int?)

// ── PlayerScreen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    streamUrl: String,
    vm: HomeViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

    // Giữ màn hình luôn bật — chỉ khi PlayerScreen đang hiển thị
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Fullscreen immersive: ẩn status bar + navigation bar khi vào player, khôi phục khi thoát
    DisposableEffect(view) {
        val controller = androidx.core.view.WindowCompat.getInsetsController(
            (context as androidx.activity.ComponentActivity).window, view
        )
        controller.hide(
            androidx.core.view.WindowInsetsCompat.Type.statusBars() or
            androidx.core.view.WindowInsetsCompat.Type.navigationBars()
        )
        controller.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.show(
                androidx.core.view.WindowInsetsCompat.Type.statusBars() or
                androidx.core.view.WindowInsetsCompat.Type.navigationBars()
            )
        }
    }

    val token = vm.session.token
    val audioTracks by vm.audioTracks.collectAsState()
    val subtitleTracks by vm.subtitleTracks.collectAsState()
    val subtitleUrls by vm.subtitleUrls.collectAsState()
    val startPositionMs by vm.startPositionMs.collectAsState()
    val defaultSubtitleIndex by vm.defaultSubtitleIndex.collectAsState()
    val defaultSubtitleContent by vm.defaultSubtitleContent.collectAsState()

    val okhttpClient = remember {
        io.satown.tv.ui.player.playerHttpClient(vm.session)
    }

    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isEnded by remember { mutableStateOf(false) }
    var autoPlayCountdown by remember { mutableIntStateOf(10) }
    val nextEpisode by vm.nextEpisode.collectAsState()
    val mediaSegments by vm.mediaSegments.collectAsState()
    val chapters by vm.chapters.collectAsState()
    // Quality presets — applied on top of the base stream URL
    val qualityOptions = remember {
        listOf(
            QualityOption("Tự động", 40_000_000, null, null),
            QualityOption("1080p", 20_000_000, 1920, 1080),
            QualityOption("720p",   8_000_000, 1280,  720),
            QualityOption("480p",   3_000_000,  854,  480),
        )
    }
    var selectedQualityIndex by remember { mutableIntStateOf(0) }

    fun applyQuality(base: String, q: QualityOption): String {
        var url = base
            .replace(Regex("&maxStreamingBitrate=\\d+"), "")
            .replace(Regex("&maxVideoWidth=\\d+"), "")
            .replace(Regex("&maxVideoHeight=\\d+"), "")
            .replace("&allowVideoTranscoding=true", "")
        url += "&maxStreamingBitrate=${q.bitrate}"
        if (q.maxWidth != null) url += "&maxVideoWidth=${q.maxWidth}&maxVideoHeight=${q.maxHeight}&allowVideoTranscoding=true"
        // Restart giữa file: cấm audio stream copy để ffmpeg cắt audio chính xác tại điểm seek
        if ("AllowAudioStreamCopy=false" !in url) url += "&AllowAudioStreamCopy=false"
        return url
    }

    // Đường lui khi decode lỗi. Direct-play (stream?static=true) KHÔNG có param videoCodec nên
    // string-replace vô tác dụng → phải dùng transcodeUrl thật từ repo, nếu không direct-play sẽ
    // không có fallback và ta buộc phải bóp điều kiện direct-play (→ transcode nhiều → lệch sub).
    val transcodeUrl by vm.transcodeUrl.collectAsState()
    val isDirectPlay by vm.isDirectPlay.collectAsState()
    var activeStreamUrl by remember { mutableStateOf(streamUrl) }
    var retryPositionMs by remember { mutableLongStateOf(0L) }
    // Chuỗi hạ cấp direct-play → transcode HLS → transcode ép H264 nằm ở
    // main/ui/player/PlayerSupport.kt (nextFallbackUrl) — dùng chung với TV.
    var showTrackSheet by remember { mutableStateOf(false) }
    var showPlaybackInfo by remember { mutableStateOf(false) }
    var trackSheetTab by remember { mutableIntStateOf(0) } // tab mở sẵn: 0=Âm thanh, 1=Phụ đề, 2=Chất lượng
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }

    // Playback speed, video scaling (fit/fill), xoay màn hình
    val speedOptions = remember { listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var scaleMode by remember { mutableIntStateOf(0) } // 0 = vừa khung (fit), 1 = lấp đầy (fill/crop)
    val activity = context as? android.app.Activity
    var isLandscape by remember {
        mutableStateOf(context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
    }

    // ── Picture-in-Picture ──────────────────────────────────────
    // Vào/ra PiP đổi cửa sổ → configuration đổi → recompose; đọc lại isInPictureInPictureMode.
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isInPip = remember(configuration) {
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
            activity?.isInPictureInPictureMode == true
    }
    fun enterPip() {
        val a = activity ?: return
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        if (!a.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val r = videoAspectRatio.coerceIn(0.5f, 2.3f) // Rational PiP giới hạn ~0.42..2.39
        runCatching {
            a.enterPictureInPictureMode(
                android.app.PictureInPictureParams.Builder()
                    .setAspectRatio(android.util.Rational((r * 1000).toInt(), 1000))
                    .build(),
            )
        }
    }

    // Khai báo TRƯỚC LaunchedEffect(streamUrl) bên dưới vì effect đó reset selectedAudioIndex
    var selectedAudioIndex by remember { mutableIntStateOf(-1) }
    var selectedSubtitleIndex by remember { mutableIntStateOf(-1) } // -1 = default/auto

    // Khi đổi sang tập/phim mới (streamUrl param đổi — KHÔNG phải audio/quality switch),
    // sync activeStreamUrl và reset state theo phiên phát mới
    // Khai báo TRƯỚC LaunchedEffect(streamUrl) vì effect đó nạp offset của phim đang phát
    // (+ = sub trễ hơn). Xem chú thích ở bản TV.
    val subStylePrefs = remember { io.satown.tv.data.SubtitleStylePrefs(context) }
    var subtitleTimingOffsetMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(streamUrl) {
        activeStreamUrl = streamUrl
        isEnded = false
        retryPositionMs = 0L
        // Tập mới → về audio mặc định của tập đó. Thiếu dòng này thì dấu tick trong sheet
        // Âm thanh còn trỏ vào index của tập trước (TV đã có, mobile trước đây bỏ sót).
        // selectedSubtitleIndex không cần: LaunchedEffect(defaultSubtitleIndex) tự đặt lại.
        selectedAudioIndex = vm.startAudioListIndex()
        subtitleTimingOffsetMs = subStylePrefs.timingOffsetFor(vm.playItemId) // 0 nếu phim chưa từng chỉnh
    }

    // Gesture feedback overlay
    var gestureHint by remember { mutableStateOf("") }
    var gestureHintVisible by remember { mutableStateOf(false) }
    // Coroutine scope để auto-ẩn hint sau 800ms
    val gestureScope = androidx.compose.runtime.rememberCoroutineScope()
    var gestureHideJob by remember { mutableStateOf<Job?>(null) }
    fun showGestureHint(text: String) {
        gestureHint = text
        gestureHintVisible = true
        gestureHideJob?.cancel()
        gestureHideJob = gestureScope.launch { delay(800); gestureHintVisible = false }
    }

    // Rating overlay — hiện 15s khi bắt đầu và mỗi 45 phút
    val nowPlayingTitle by vm.nowPlayingTitle.collectAsState()
    val nowPlayingRating by vm.nowPlayingRating.collectAsState()
    var showRatingOverlay by remember { mutableStateOf(false) }
    var ratingCountdown by remember { mutableIntStateOf(15) }

    LaunchedEffect(Unit) {
        // Chờ đến khi đang thực sự phát (isPlaying = true)
        while (!isPlaying) delay(200)
        showRatingOverlay = true
        while (ratingCountdown > 0) {
            delay(1_000)
            ratingCountdown--
        }
        showRatingOverlay = false
    }

    // Subtitle settings — offset timing lưu persist (set 1 lần dùng mãi, bù audio TV/loa trễ)
    var subtitleOffsetStep by remember { mutableIntStateOf(0) }       // vị trí: mỗi bước = +5% từ dưới
    var primarySubUrl by remember { mutableStateOf<String?>(null) }   // URL chủ động fetch để apply timing
    var primaryCues by remember { mutableStateOf<List<SubCue>>(emptyList()) }
    var activePrimaryText by remember { mutableStateOf("") }
    var secondarySubUrl by remember { mutableStateOf<String?>(null) }
    var secondaryCues by remember { mutableStateOf<List<SubCue>>(emptyList()) }
    var activeSecondaryText by remember { mutableStateOf("") }

    BackHandler {
        if (showTrackSheet) showTrackSheet = false
        else { vm.reportPlaybackStopped(position); onBack() }
    }

    LaunchedEffect(showControls, isPlaying) {
        // 8s cho khớp TV (xem comment ở tv/PlayerScreen.kt): 4s quá ngắn để chạm trúng nút nhỏ
        // sau khi vừa vuốt hiện controls.
        if (showControls && isPlaying) { delay(8_000); showControls = false }
    }

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguages("vi", "en")
                    .setPreferredTextLanguages("vi", "en")
                    .setSelectUndeterminedTextLanguage(true)
                    // Text BẬT → ExoPlayer chọn sub side-load, render onCues frame-accurate.
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .build(),
            )
        }
    }

    // Cấu hình player (buffer 48MB, allowedVideoJoiningTimeMs=0…) nằm ở
    // main/ui/player/PlayerSupport.kt — dùng chung với TV để hai flavor không lệch.
    val player = remember(okhttpClient) {
        buildSatownPlayer(
            context = context,
            okhttpClient = okhttpClient,
            trackSelector = trackSelector,
            // Mobile giữ _PREFER (TV dùng _ON) — khác biệt sẵn có, không đồng nhất ngầm
            extensionRendererMode = DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
            debug = io.satown.tv.BuildConfig.DEBUG,
            disableAudioPassthrough = io.satown.tv.data.PlaybackPrefs(context).disablePassthrough,
        )
    }

    // Áp tốc độ phát khi đổi (player đã sẵn sàng ở đây)
    LaunchedEffect(playbackSpeed) { runCatching { player.setPlaybackSpeed(playbackSpeed) } }

    // Phát offline: pre-select audio theo ngôn ngữ user đã chọn lúc download
    // (file gốc chứa đủ track — ExoPlayer chọn theo preferred language)
    val localAudioLang by vm.localAudioLanguage.collectAsState()
    LaunchedEffect(localAudioLang, streamUrl) {
        val lang = localAudioLang
        if (streamUrl.startsWith("file:") && lang != null) {
            trackSelector.setParameters(
                trackSelector.buildUponParameters().setPreferredAudioLanguages(lang).build()
            )
        }
    }

    // Hiện lại mỗi 45 phút xem thực (chỉ đếm khi đang phát)
    // Keep-alive: report tiến trình MỖI 10s BẤT KỂ trạng thái (kể cả pause / buffering).
    // Jellyfin kill transcode job nếu không được ping — trước đây chỉ report khi đang phát,
    // buffer đầy / pause lâu là session chết → xin segment kế tiếp treo vô hạn (spinner mãi).
    PlayerKeepAlive(player) { pos, paused -> vm.reportPlaybackProgress(pos, paused) }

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
                    while (ratingCountdown > 0) {
                        delay(1_000)
                        ratingCountdown--
                    }
                    showRatingOverlay = false
                }
            }
            lastTick = System.currentTimeMillis()
        }
    }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // Direct-play là đường ưu tiên (chỉ nó bảo đảm sub khớp), nên phải nhận DIỆN RỘNG
                // các lỗi decode/demux để lui về transcode — không chỉ 4003 như trước.
                //  3001/3003 = container hỏng / không hỗ trợ  · 4001-4004 = decoder lỗi/không đủ sức
                //  6001-6003 = AudioSink khởi tạo lỗi (codec audio device không nhận)
                val next = if (error.errorCode in RECOVERABLE_PLAYBACK_ERRORS)
                    io.satown.tv.ui.player.nextFallbackUrl(activeStreamUrl, transcodeUrl) else null
                if (next != null) {
                    retryPositionMs = player.currentPosition
                    activeStreamUrl = next // triggers LaunchedEffect to restart player
                } else {
                    playerError = "[${error.errorCode}] ${error.message}"
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) isEnded = true
            }
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.width > 0 && size.height > 0)
                    videoAspectRatio = size.width.toFloat() / size.height.toFloat() * size.pixelWidthHeightRatio
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }

    LaunchedEffect(activeStreamUrl, subtitleUrls) {
        playerError = null
        isEnded = false
        player.stop()
        // QUAN TRỌNG: truyền startPosition vào setMediaItem thay vì prepare() rồi mới seekTo().
        // prepare() ở vị trí 0 request segment 0 → Jellyfin start transcode t=0, seekTo mới hủy
        // → server churn + race dữ liệu cũ lọt pipeline → "tiếng lặp lại, hình đứng chờ".
        // Metadata để notification + màn khoá có gì mà hiện. Thiếu nó thì điều khiển vẫn chạy
        // nhưng trống trơn, không tên phim.
        val mediaItem = MediaItem.Builder().setUri(activeStreamUrl)
            .setSubtitleConfigurations(subtitleConfigurationsOf(subtitleUrls))
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(nowPlayingTitle)
                    .setArtist(nowPlayingRating)
                    .setIsPlayable(true)
                    .build(),
            )
            .build()
        val startAt = if (retryPositionMs > 0L) retryPositionMs else startPositionMs
        if (startAt > 0L) player.setMediaItem(mediaItem, startAt)
        else player.setMediaItem(mediaItem)
        retryPositionMs = 0L
        player.prepare()
        player.playWhenReady = true
    }

    // Auto-select sub mặc định khi subtitleUrls load xong (VI > isDefault server > track đầu)
    LaunchedEffect(subtitleUrls, defaultSubtitleIndex) {
        if (subtitleUrls.isNotEmpty() && defaultSubtitleIndex >= 0) {
            primarySubUrl = subtitleUrls.getOrNull(defaultSubtitleIndex)?.third
            selectedSubtitleIndex = defaultSubtitleIndex
        } else {
            primarySubUrl = null // tập này không tự bật sub → đừng giữ URL của tập trước
            selectedSubtitleIndex = -1
        }
    }

    // Render primary NATIVE qua onCues (ExoPlayer vẽ text track đúng đồng hồ media, KHÔNG trượt
    // dù seek). Chỉ rơi về manual (parse SRT + poll) khi bật timing offset — native không shift được.
    val manualPrimary = subtitleTimingOffsetMs < 0L // offset>0 dịch native postDelayed; <0 mới cần manual
    var tracksVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val tl = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { tracksVersion++ }
        }
        player.addListener(tl)
        onDispose { player.removeListener(tl) }
    }
    // Chọn text track native theo primarySubUrl. AN TOÀN: chỉ TẮT text khi user tắt sub / đang manual;
    // không tìm thấy track khớp thì GIỮ text bật để ExoPlayer tự chọn (tránh trắng sub).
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
            // Khớp CHÍNH XÁC theo id đã gắn lúc side-load ("external:<streamIndex>").
            val exact = textGroups.firstOrNull { g ->
                (0 until g.length).any { g.getTrackFormat(it).id?.endsWith("external:$idx") == true }
            }
            // Đường lui: CHỈ xét trong nhóm side-load của mình. Trước đây dùng thẳng
            // textGroups[pos] — nếu luồng HLS mang theo text track riêng của server thì thứ tự
            // lệch → chọn trúng track khác (nghi là thủ phạm "sub chính không load, chỉ có sub phụ").
            val externalGroups = textGroups.filter { idOf(it)?.contains("external:") == true }
            val group = exact ?: externalGroups.getOrNull(pos)
            if (group != null) params.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
        }
        trackSelector.setParameters(params.build())
    }

    // Đổi audio khi ĐANG direct-play: chọn thẳng track trong file bằng ExoPlayer, không dựng lại
    // luồng. Nhờ vậy đổi audio là tức thì và timeline giữ nguyên → sub vẫn khớp.
    val directPlayAudioIndex by vm.directPlayAudioIndex.collectAsState()
    LaunchedEffect(directPlayAudioIndex, isDirectPlay, tracksVersion) {
        if (!isDirectPlay) return@LaunchedEffect
        val params = trackSelector.buildUponParameters()
        params.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (directPlayAudioIndex >= 0) {
            val pos = audioTracks.indexOfFirst { it.index == directPlayAudioIndex }
            val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
            // Ưu tiên khớp theo ngôn ngữ (chỉ khi DUY NHẤT một nhóm khớp — Conan có jpn/vie
            // phân biệt rõ); không chắc thì rơi về đúng thứ tự trong danh sách audio của Jellyfin.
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

    // Manual primary: CHỈ khi bật timing offset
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

    // Fetch + parse secondary subtitle when URL changes
    LaunchedEffect(secondarySubUrl) {
        secondaryCues = emptyList()
        activeSecondaryText = ""
        val url = secondarySubUrl ?: return@LaunchedEffect
        runCatching {
            val content = io.satown.tv.data.SatownHttp.fetchText(url)
            secondaryCues = parseSrt(content)
        }.onFailure { secondaryCues = emptyList() }
    }

    // Vòng cập nhật GIAO DIỆN (seekbar, nút play) — 100ms là đủ, không cần dày hơn.
    LaunchedEffect(player) {
        // Guard: CHỈ đọc currentPosition khi STATE_READY — trong BUFFERING (kể cả sau seek)
        // StandaloneMediaClock trôi theo wall-clock → vị trí ảo → sub lệch khi seek liên tục.
        // Vị trí sau seek đã có onPositionDiscontinuity cập nhật chính xác.
        while (true) {
            duration = player.duration.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            if (player.playbackState == androidx.media3.common.Player.STATE_READY) {
                position = player.currentPosition.coerceAtLeast(0L)
            }
            delay(100)
        }
    }

    // Vòng khớp CUE tách riêng, chạy dày gấp 3 (~1 frame @30fps).
    // Dùng cho sub phụ (ExoPlayer chỉ render native được 1 text track) và cho sub chính khi bật
    // offset âm. Trước đây dùng chung vòng 100ms của giao diện → sai số tới 100ms; giờ ~33ms.
    // Chỉ chạy khi thực sự có cue cần khớp → không tốn gì ở đường mặc định (native onCues).
    LaunchedEffect(player, primaryCues, secondaryCues) {
        if (primaryCues.isEmpty() && secondaryCues.isEmpty()) return@LaunchedEffect
        while (true) {
            if (player.playbackState == androidx.media3.common.Player.STATE_READY) {
                val adjPos = player.currentPosition.coerceAtLeast(0L) - subtitleTimingOffsetMs
                activePrimaryText = if (primaryCues.isNotEmpty()) {
                    cueTextAt(primaryCues, adjPos)
                } else ""
                activeSecondaryText = cueTextAt(secondaryCues, adjPos)
            }
            delay(33)
        }
    }

    // Cập nhật subtitle ngay lập tức sau khi seek hoàn tất (không chờ polling 100ms)
    DisposableEffect(player, primaryCues, secondaryCues) {
        val l = object : Player.Listener {
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                val pos = newPosition.positionMs.coerceAtLeast(0L)
                val adjPos = pos - subtitleTimingOffsetMs
                activePrimaryText = if (primaryCues.isNotEmpty())
                    cueTextAt(primaryCues, adjPos)
                else ""
                activeSecondaryText =
                    cueTextAt(secondaryCues, adjPos)
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) vm.reportPlaybackStart(player.currentPosition.coerceAtLeast(0L))
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                if (!playing && player.playbackState != Player.STATE_ENDED)
                    vm.reportPlaybackProgress(player.currentPosition.coerceAtLeast(0L), isPaused = true)
            }
        }
        player.addListener(l)

        // ── MediaSession: điều khiển màn khoá / notification / nút tai nghe ──────────────
        // Đặt CHUNG effect với player.release() là CỐ Ý: thứ tự release phải là session TRƯỚC,
        // player SAU. Nếu tách ra effect riêng thì phải trông vào thứ tự dispose ngược của
        // Compose — quá ngầm và dễ vỡ khi ai đó chèn effect mới vào giữa.
        val session = androidx.media3.session.MediaSession.Builder(context, player)
            .setId("satown-" + System.currentTimeMillis())
            .build()
        io.satown.tv.PlaybackService.SessionHolder.session = session
        val svc = android.content.Intent(context, io.satown.tv.PlaybackService::class.java)
        // startService (KHÔNG phải startForegroundService): MediaSessionService tự lên foreground
        // khi playback bắt đầu. Gọi startForegroundService mà chưa phát thì service không kịp
        // startForeground trong 5s → ForegroundServiceDidNotStartInTimeException.
        runCatching { context.startService(svc) }

        onDispose {
            vm.reportPlaybackStopped(player.currentPosition.coerceAtLeast(0L))
            player.removeListener(l)
            runCatching { context.stopService(svc) }
            io.satown.tv.PlaybackService.SessionHolder.session = null
            session.release()   // PHẢI trước player.release()
            player.release()
        }
    }

    // ── Root ────────────────────────────────────────────────────────────────
    val audioManager = remember { context.getSystemService(android.media.AudioManager::class.java) }
    val windowManager = remember { (context as? android.app.Activity)?.window }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(showTrackSheet) {
                if (showTrackSheet) return@pointerInput

                // Ngưỡng để phân biệt tap vs swipe — nhỏ hơn tap slop hệ thống
                val swipeSlop = 10.dp.toPx()

                awaitEachGesture {
                    // Bắt đầu gesture — nhận ngay từ finger down, không cần vượt touch slop
                    val down = awaitFirstDown(requireUnconsumed = false)
                    vm.noteInteraction()
                    val startX = down.position.x

                    var totalX = 0f
                    var totalY = 0f
                    var lockedDir: String? = null
                    var seekAnchorMs = 0L
                    var brightnessAnchor = 0f
                    var volumeAnchor = 0

                    // Đọc từng pointer event cho đến khi finger up
                    outer@ while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break

                        if (!change.pressed) {
                            // Finger up — nếu chưa lock direction → đây là tap
                            if (lockedDir == null) showControls = !showControls
                            break
                        }

                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y

                        // Chưa vượt ngưỡng → chưa xác định hướng
                        val absX = kotlin.math.abs(totalX)
                        val absY = kotlin.math.abs(totalY)
                        if (absX < swipeSlop && absY < swipeSlop) continue

                        // Lock direction 1 lần
                        if (lockedDir == null) {
                            lockedDir = if (absX >= absY) {
                                seekAnchorMs = player.currentPosition
                                "seek"
                            } else if (startX < size.width / 2f) {
                                brightnessAnchor = windowManager?.attributes?.screenBrightness
                                    ?.takeIf { it >= 0f } ?: 0.5f
                                "brightness"
                            } else {
                                volumeAnchor = audioManager
                                    ?.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) ?: 0
                                "volume"
                            }
                        }

                        change.consume()
                        when (lockedDir) {
                            "seek" -> {
                                // Mỗi 50dp = 10s, giới hạn ±10s mỗi gesture
                                // size.width / 8 ≈ 50dp trên màn hình thường; mỗi bước = 10s, max ±10s
                                val steps = (totalX / (size.width / 8f)).toInt().coerceIn(-1, 1)
                                val seekDeltaMs = steps * 10_000L
                                val newPos = (seekAnchorMs + seekDeltaMs).coerceIn(0L, duration)
                                player.seekTo(newPos)
                                val adjPos = newPos - subtitleTimingOffsetMs
                                activePrimaryText = cueTextAt(primaryCues, adjPos)
                                activeSecondaryText = cueTextAt(secondaryCues, adjPos)
                                showGestureHint(if (steps >= 0) "+10s" else "-10s")
                            }
                            "brightness" -> {
                                // Vuốt 70% chiều cao = full range, tính từ anchor
                                val fraction = -totalY / (size.height * 0.7f)
                                val newBrightness = (brightnessAnchor + fraction).coerceIn(0.01f, 1f)
                                windowManager?.attributes = windowManager?.attributes?.apply {
                                    screenBrightness = newBrightness
                                }
                                showGestureHint("☀ ${(newBrightness * 100).toInt()}%")
                            }
                            "volume" -> {
                                val maxVol = audioManager
                                    ?.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC) ?: 15
                                val fraction = -totalY / (size.height * 0.7f)
                                val newVol = (volumeAnchor + fraction * maxVol)
                                    .toInt().coerceIn(0, maxVol)
                                audioManager?.setStreamVolume(
                                    android.media.AudioManager.STREAM_MUSIC, newVol, 0
                                )
                                showGestureHint("🔊 ${(newVol * 100f / maxVol).toInt()}%")
                            }
                        }
                    }
                }
            },
    ) {
        // Video surface
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply { layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT) }
                    .also { player.setVideoTextureView(it) }
            },
            // Vừa khung: giữ tỉ lệ (letterbox). Lấp đầy: kéo phủ kín màn hình.
            modifier = if (scaleMode == 0) {
                Modifier.align(Alignment.Center).aspectRatio(videoAspectRatio)
            } else {
                Modifier.fillMaxSize()
            },
        )

        // Primary render NATIVE qua onCues (mặc định); manual chỉ khi bật timing offset
        val bottomFraction = (0.08f + subtitleOffsetStep * 0.05f).coerceIn(0.02f, 0.80f)
        var subtitleViewRef by remember { mutableStateOf<androidx.media3.ui.SubtitleView?>(null) }
        AndroidView(
            factory = { ctx ->
                androidx.media3.ui.SubtitleView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    val stylePrefs = io.satown.tv.data.SubtitleStylePrefs(ctx)
                    setStyle(stylePrefs.toCaptionStyle())
                    val baseFraction = androidx.media3.ui.SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * stylePrefs.sizeScale
                    setFractionalTextSize(baseFraction)
                    // Nghe theo layout vì xoay màn không tạo lại view (configChanges)
                    addOnLayoutChangeListener { _, l, t, r, b, _, _, _, _ ->
                        setFractionalTextSize(io.satown.tv.ui.player.subtitleTextFraction(baseFraction, r - l, b - t))
                    }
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
        // sub hiện trễ đúng offset (bù audio ra loa trễ) mà VẪN native (không trượt như manual poll).
        DisposableEffect(player, manualPrimary, subtitleTimingOffsetMs) {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val delay = subtitleTimingOffsetMs.coerceAtLeast(0L)
            val l = object : Player.Listener {
                override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                    if (manualPrimary) return
                    val cues = cueGroup.cues
                    if (delay == 0L) subtitleViewRef?.setCues(cues)
                    else handler.postDelayed({ subtitleViewRef?.setCues(cues) }, delay)
                }
            }
            player.addListener(l)
            onDispose { handler.removeCallbacksAndMessages(null); player.removeListener(l) }
        }

        // Secondary subtitle overlay (yellow, below primary)
        if (activeSecondaryText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 8.dp, start = 32.dp, end = 32.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = activeSecondaryText.replace(Regex("</?[ib]>"), ""),
                    fontSize = 15.sp,
                    color = Color(0xFFFFEB3B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .background(Color(0x88000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        // Next episode countdown
        if (isEnded && nextEpisode != null) {
            // remember: chốt một lần, vì cú chạm ngay sau đó sẽ đưa bộ đếm về 0
            val askStillWatching = remember { vm.shouldAskStillWatching() }
            LaunchedEffect(Unit) {
                if (askStillWatching) {
                    view.keepScreenOn = false // không ai trả lời thì cho màn hình tắt
                    return@LaunchedEffect
                }
                autoPlayCountdown = 10
                while (autoPlayCountdown > 0) { delay(1000); autoPlayCountdown-- }
                vm.playNextEpisode(auto = true)
            }
            if (askStillWatching) DisposableEffect(Unit) { onDispose { view.keepScreenOn = true } }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .pointerInput(Unit) { detectTapGestures { } }, // modal — chặn tap xuyên xuống controls
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp),
                ) {
                    Text(if (askStillWatching) "Bạn còn xem không?" else "Tập tiếp theo", fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(nextEpisode!!.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentGradient)
                                .clickable { vm.playNextEpisode() }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        ) { Text(if (askStillWatching) "▶ Xem tiếp" else "▶ Xem ngay ($autoPlayCountdown)", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.SemiBold) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x44FFFFFF))
                                .clickable { isEnded = false; onBack() }
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        ) { Text("Dừng lại", fontSize = 14.sp, color = Color.White) }
                    }
                }
            }
        }

        // Buffering
        if (isBuffering) PlayerBufferingIndicator()

        // Error
        if (playerError != null) {
            Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(32.dp)) {
                    Text("❌ Lỗi phát video", fontSize = 18.sp, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
                    Text(playerError ?: "", fontSize = 12.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0x44FFFFFF)).clickable(onClick = onBack).padding(horizontal = 20.dp, vertical = 12.dp),
                    ) { Text("← Quay lại", fontSize = 14.sp, color = Color.White) }
                }
            }
            return@Box
        }

        // Rating overlay
        AnimatedVisibility(
            visible = showRatingOverlay,
            enter = fadeIn(tween(600)),
            exit = fadeOut(tween(600)),
        ) {
            RatingOverlay(
                rating = nowPlayingRating,
                title = nowPlayingTitle,
                phase = when { ratingCountdown > 10 -> 0; ratingCountdown > 5 -> 1; else -> 2 },
                onDismiss = {
                    showRatingOverlay = false
                    ratingCountdown = 0
                },
            )
        }

        // Gesture hint — hiện giữa màn hình khi đang swipe
        AnimatedVisibility(
            visible = gestureHintVisible,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(300)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(gestureHint, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }

        // Controls overlay (ẩn hoàn toàn khi ở chế độ PiP — chỉ còn video)
        AnimatedVisibility(visible = showControls && !isInPip, enter = fadeIn(), exit = fadeOut()) {
            val speedLabel = remember(playbackSpeed) {
                if (playbackSpeed == playbackSpeed.toLong().toFloat()) "${playbackSpeed.toLong()}x"
                else "${playbackSpeed}x"
            }
            PlayerControlsOverlay(
                title = nowPlayingTitle,
                isPlaying = isPlaying,
                position = position,
                duration = duration,
                hasNext = nextEpisode != null,
                speedLabel = speedLabel,
                scaleLabel = if (scaleMode == 0) "Vừa khung" else "Lấp đầy",
                onPlayPause = { if (player.isPlaying) player.pause() else player.play() },
                onSeekBack = {
                    val newPos = (player.currentPosition - 10_000).coerceAtLeast(0)
                    player.seekTo(newPos)
                    val adj = newPos - subtitleTimingOffsetMs
                    activePrimaryText = cueTextAt(primaryCues, adj)
                    activeSecondaryText = cueTextAt(secondaryCues, adj)
                },
                onSeekForward = {
                    val newPos = player.currentPosition + 10_000
                    player.seekTo(newPos)
                    val adj = newPos - subtitleTimingOffsetMs
                    activePrimaryText = cueTextAt(primaryCues, adj)
                    activeSecondaryText = cueTextAt(secondaryCues, adj)
                },
                onSeekTo = { frac ->
                    val newPos = (duration * frac).toLong()
                    player.seekTo(newPos)
                    val adj = newPos - subtitleTimingOffsetMs
                    activePrimaryText = cueTextAt(primaryCues, adj)
                    activeSecondaryText = cueTextAt(secondaryCues, adj)
                },
                onNext = { vm.playNextEpisode() },
                onBack = onBack,
                onRotate = {
                    val a = activity
                    if (a != null) {
                        a.requestedOrientation = if (isLandscape) {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        }
                        isLandscape = !isLandscape
                    }
                },
                onInfo = { showPlaybackInfo = true },
                onPip = { showControls = false; enterPip() },
                onOpenTracks = { tab -> trackSheetTab = tab; showTrackSheet = true },
                hasChapters = chapters.isNotEmpty(),
                onSpeed = {
                    val idx = speedOptions.indexOf(playbackSpeed).let { if (it < 0) speedOptions.indexOf(1f) else it }
                    playbackSpeed = speedOptions[(idx + 1) % speedOptions.size]
                },
                onScaling = { scaleMode = (scaleMode + 1) % 2 },
            )
        }

        // ── Nút Bỏ qua Intro / Credits (MediaSegments) — luôn hiện trong đoạn, kể cả khi ẩn controls
        val activeSeg = remember(position, mediaSegments) {
            mediaSegments.firstOrNull {
                (it.type == "Intro" || it.type == "Outro") &&
                    position in (it.startTicks / 10_000)..(it.endTicks / 10_000)
            }
        }
        if (activeSeg != null && !isInPip) {
            val isOutro = activeSeg.type == "Outro"
            val label = when {
                isOutro && nextEpisode != null -> "Tập tiếp  ▶"
                isOutro -> "Bỏ qua credits"
                else -> "Bỏ qua intro  ⏭"
            }
            Box(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 100.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE6111827))
                        .border(BorderStroke(1.5.dp, NeonBorderGradient), RoundedCornerShape(10.dp))
                        .clickable {
                            if (isOutro && nextEpisode != null) vm.playNextEpisode()
                            else player.seekTo(activeSeg.endTicks / 10_000)
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Track bottom sheet
    if (showTrackSheet) {
        TrackBottomSheet(
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            subtitleUrls = subtitleUrls,
            chapters = chapters,
            currentChapter = currentChapterAt(chapters, position),
            onChapterSelect = { player.seekTo(it.startMs) },
            selectedAudioIndex = selectedAudioIndex,
            selectedSubtitleIndex = selectedSubtitleIndex,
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
            qualityOptions = qualityOptions.map { it.label },
            selectedQualityIndex = selectedQualityIndex,
            onQualitySelect = { idx ->
                selectedQualityIndex = idx
                retryPositionMs = player.currentPosition
                // "Tự động" → về lại streamUrl gốc (direct-play nếu file cho phép → sub khớp chuẩn).
                // Chọn mức cụ thể → buộc phải qua HLS: param chất lượng vô nghĩa với stream?static=true
                // (endpoint đó phát nguyên file), trước đây gắn param vào URL direct-play nên bấm
                // 720p/480p không có tác dụng gì.
                activeStreamUrl = if (idx == 0) streamUrl else {
                    val base = if (isDirectPlay && transcodeUrl.isNotEmpty()) transcodeUrl else activeStreamUrl
                    applyQuality(base, qualityOptions[idx])
                }
            },
            onAudioSelect = { listIndex ->
                selectedAudioIndex = listIndex
                val stream = audioTracks.getOrNull(listIndex)
                if (stream != null) {
                    vm.rememberAudioChoice(stream)
                    gestureScope.launch {
                        // Pause + chốt vị trí NGAY (như jellyfin-android getStateAndPause) —
                        // không để stream cũ chạy tiếp trong lúc chờ PlaybackInfo
                        val switchPos = player.currentPosition
                        player.pause()
                        val newUrl = vm.resolveAudioSwitch(stream.index)
                        when {
                            newUrl == null -> player.play() // resolve fail → phát tiếp stream cũ
                            // Direct-play: URL không đổi → KHÔNG tải lại gì cả, track override lo
                            // việc đổi tiếng. Chỉ cần phát tiếp (nếu không sẽ kẹt ở trạng thái pause).
                            newUrl == activeStreamUrl -> player.play()
                            else -> {
                                retryPositionMs = switchPos
                                activeStreamUrl = newUrl
                            }
                        }
                    }
                }
                showTrackSheet = false
            },
            onSubtitleSelect = { listIndex ->
                selectedSubtitleIndex = listIndex
                if (listIndex < 0) {
                    // Tắt phụ đề
                    trackSelector.setParameters(
                        trackSelector.buildUponParameters()
                            .setIgnoredTextSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_FORCED)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .build()
                    )
                } else {
                    val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    val group = groups.getOrNull(listIndex)
                    if (group != null) {
                        trackSelector.setParameters(
                            trackSelector.buildUponParameters()
                                .setIgnoredTextSelectionFlags(0)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                                .build()
                        )
                    }
                }
                showTrackSheet = false
            },
            initialTab = trackSheetTab,
            onDismiss = { showTrackSheet = false },
        )
    }

    if (showPlaybackInfo) {
        PlaybackInfoDialog(player = player, streamUrl = activeStreamUrl, onDismiss = { showPlaybackInfo = false })
    }
}

/** Thông tin phát (như Playback Info của jellyfin) — đọc từ ExoPlayer + URL stream. */
@Composable
private fun PlaybackInfoDialog(player: ExoPlayer, streamUrl: String, onDismiss: () -> Unit) {
    val direct = streamUrl.contains("static=true")
    val v = player.videoFormat
    val a = player.audioFormat
    fun kbps(bps: Int) = if (bps > 0) "%.1f Mbps".format(bps / 1_000_000f) else "—"
    fun codecName(mime: String?, codecs: String?): String = when (mime) {
        "video/avc" -> "H.264"
        "video/hevc" -> "HEVC (H.265)"
        "video/av01" -> "AV1"
        "video/x-vnd.on2.vp9" -> "VP9"
        "video/mp4v-es" -> "MPEG-4"
        "audio/mp4a-latm" -> "AAC"
        "audio/ac3" -> "AC3"
        "audio/eac3" -> "E-AC3"
        "audio/opus" -> "Opus"
        "audio/vorbis" -> "Vorbis"
        "audio/flac" -> "FLAC"
        "audio/mpeg" -> "MP3"
        else -> codecs ?: mime ?: "—"
    }
    val rows = buildList {
        add("Phương thức" to if (direct) "Phát trực tiếp (Direct)" else "Chuyển mã (Transcode)")
        add("Giao thức" to if (streamUrl.startsWith("https")) "https" else if (streamUrl.startsWith("file")) "local" else "http")
        if (v != null) {
            add("Độ phân giải" to "${v.width}×${v.height}")
            add("Video codec" to codecName(v.sampleMimeType, v.codecs))
            add("Video bitrate" to kbps(if (v.bitrate > 0) v.bitrate else v.averageBitrate))
            if (v.frameRate > 0) add("FPS" to "%.3f".format(v.frameRate))
        }
        if (a != null) {
            add("Audio codec" to codecName(a.sampleMimeType, a.codecs))
            if (a.channelCount > 0) add("Số kênh" to a.channelCount.toString())
            if (a.sampleRate > 0) add("Sample rate" to "${a.sampleRate} Hz")
            add("Audio bitrate" to kbps(if (a.bitrate > 0) a.bitrate else a.averageBitrate))
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xF2111827))
                .padding(22.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Thông tin phát", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, "Đóng", tint = Muted, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            rows.forEach { (k, vv) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, fontSize = 13.sp, color = Muted)
                    Text(vv, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ── Player controls overlay ──────────────────────────────────────────────────

@Composable
private fun PlayerControlsOverlay(
    title: String,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
    hasNext: Boolean,
    speedLabel: String,
    scaleLabel: String,
    onPlayPause: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    onInfo: () -> Unit,
    onPip: () -> Unit,
    onOpenTracks: (Int) -> Unit, // 0 = Âm thanh, 1 = Phụ đề, 2 = Chất lượng, 3 = Phân cảnh
    hasChapters: Boolean,
    onSpeed: () -> Unit,
    onScaling: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Color(0x80000000))
            .clickable { /* consume so tap doesn't toggle controls */ },
    ) {
        // ── Top bar: back · title · Rotate · Videos ──────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .background(Brush.verticalGradient(listOf(Color(0xBB000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            IconButton(onClick = onPip, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.PictureInPictureAlt, "Thu nhỏ (PiP)", tint = Color.White, modifier = Modifier.size(23.dp))
            }
            IconButton(onClick = onInfo, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.Info, "Thông tin phát", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            PlayerTopAction(Icons.Default.ScreenRotation, "Xoay màn hình", onRotate)
            Spacer(Modifier.width(4.dp))
        }

        // ── Center controls: rewind · play/pause · forward · next ────
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSeekBack, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Default.FastRewind, "Lùi 10s", tint = Color.White, modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    "Phát/Dừng", tint = Color.White, modifier = Modifier.size(56.dp),
                )
            }
            IconButton(onClick = onSeekForward, modifier = Modifier.size(52.dp)) {
                Icon(Icons.Default.FastForward, "Tiến 10s", tint = Color.White, modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = onNext, enabled = hasNext, modifier = Modifier.size(52.dp)) {
                Icon(
                    Icons.Default.SkipNext, "Tập sau",
                    tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        // ── Bottom: seek + time + hàng tùy chọn ──────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            val pct = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fmtMs(position), fontSize = 12.sp, color = TextPrimary)
                Slider(
                    value = pct,
                    onValueChange = { onSeekTo(it) },
                    colors = SliderDefaults.colors(thumbColor = AccentPurple, activeTrackColor = AccentPurple, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                )
                Text(fmtMs(duration), fontSize = 12.sp, color = Muted)
            }
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerBottomOption(Icons.Default.Subtitles, "Phụ đề") { onOpenTracks(1) }
                PlayerBottomOption(Icons.AutoMirrored.Filled.VolumeUp, "Âm thanh") { onOpenTracks(0) }
                PlayerBottomOption(Icons.Default.Speed, speedLabel, onSpeed)
                PlayerBottomOption(Icons.Default.AspectRatio, scaleLabel, onScaling)
                PlayerBottomOption(Icons.Default.Tune, "Chất lượng") { onOpenTracks(2) }
                if (hasChapters) PlayerBottomOption(Icons.Default.Movie, "Phân cảnh") { onOpenTracks(3) }
            }
        }
    }
}

/** Nút nhỏ trên top bar: icon + nhãn cạnh nhau. */
@Composable
private fun PlayerTopAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 13.sp, color = Color.White)
    }
}

/** Mục ở hàng tùy chọn dưới cùng: icon trên, nhãn dưới. */
@Composable
private fun PlayerBottomOption(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f), maxLines = 1)
    }
}

// ── Track bottom sheet ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackBottomSheet(
    audioTracks: List<MediaStream>,
    subtitleTracks: List<MediaStream>,
    subtitleUrls: List<Triple<Int, String, String>>,
    chapters: List<Chapter>,
    currentChapter: Chapter?,
    onChapterSelect: (Chapter) -> Unit,
    selectedAudioIndex: Int,
    selectedSubtitleIndex: Int,
    subtitleOffsetStep: Int,
    onOffsetChange: (Int) -> Unit,
    subtitleTimingOffsetMs: Long,
    onTimingOffsetChange: (Long) -> Unit,
    primarySubUrl: String?,
    onPrimarySubSelect: (String?) -> Unit,
    secondarySubUrl: String?,
    onSecondarySubSelect: (String?) -> Unit,
    qualityOptions: List<String>,
    selectedQualityIndex: Int,
    onQualitySelect: (Int) -> Unit,
    onAudioSelect: (Int) -> Unit,
    onSubtitleSelect: (Int) -> Unit,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Chính, 1 = Phụ

    LaunchedEffect(chapters) {
        if (chapters.isEmpty() && selectedTab == 3) selectedTab = 0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden },
        ),
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        // statusBarsPadding: player ẩn system bar (immersive) nên sheet mặc định tràn lên tận đỉnh,
        // nút X đè status bar → khó nhấn. Đẩy nội dung xuống dưới status bar.
        val sheetShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .clip(sheetShape)
                .background(Color(0xFF111827))
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            // Header: pill + nút đóng (X nổi bật, viền gradient, vùng chạm 40dp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.width(36.dp).height(4.dp)
                        .clip(RoundedCornerShape(2.dp)).background(Color(0xFF2A3060)),
                )
                Box(
                    modifier = Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2A45))
                        .border(BorderStroke(1.5.dp, NeonBorderGradient), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Close, "Đóng", tint = NeonCyan, modifier = Modifier.size(22.dp))
                }
            }

            // Main tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF111827),
                contentColor = TextPrimary,
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("🔊  Âm thanh") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("💬  Phụ đề") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("📺  Chất lượng") })
                if (chapters.isNotEmpty()) {
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("🎬  Phân cảnh") })
                }
            }

            // Sub-tabs chỉ hiện khi đang ở tab Phụ đề
            if (selectedTab == 1) {
                TabRow(
                    selectedTabIndex = selectedSubTab,
                    containerColor = Color(0xFF0D1527),
                    contentColor = TextPrimary,
                ) {
                    Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("Chính") })
                    Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("Phụ 🟡") })
                }
            }

            // `position` đổi mỗi 100ms làm sheet này recompose liên tục khi đang xem tab Phân
            // cảnh → không remember thì chunked(2) cấp phát lại toàn bộ list-of-list mỗi lần dù
            // `chapters` không đổi. remember(chapters) để chỉ tính lại khi danh sách chương đổi.
            val chapterRows = remember(chapters) { chapters.chunked(2) }
            LazyColumn(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                // ── Tab Phân cảnh — lưới 2 cột, ảnh tải lười theo item hiển thị ──
                if (selectedTab == 3) {
                    items(chapterRows) { hang ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            hang.forEach { chapter ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (chapter.index == currentChapter?.index) Color(0xFF1E3A50)
                                            else Color.Transparent,
                                        )
                                        .clickable { onChapterSelect(chapter); onDismiss() }
                                        .padding(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(90.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1E2A45)),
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
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(fmtMs(chapter.startMs), fontSize = 13.sp, color = TextPrimary)
                                        if (chapter.index == currentChapter?.index) NeonCheck()
                                    }
                                }
                            }
                            // hàng lẻ: chừa chỗ để ô cuối không giãn full chiều ngang
                            if (hang.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else
                // ── Tab Chất lượng ──────────────────────────────────────────
                if (selectedTab == 2) {
                    itemsIndexed(qualityOptions) { i, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (i == selectedQualityIndex) Color(0xFF1E3A50) else Color.Transparent)
                                .clickable { onQualitySelect(i); onDismiss() }
                                .padding(horizontal = 4.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, fontSize = 15.sp, color = TextPrimary)
                            if (i == selectedQualityIndex) NeonCheck()
                        }
                        HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                    }

                // ── Tab Âm thanh ────────────────────────────────────────────
                } else if (selectedTab == 0) {
                    if (audioTracks.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Không có track âm thanh", color = Muted, fontSize = 14.sp)
                            }
                        }
                    } else {
                        itemsIndexed(audioTracks) { i, stream ->
                            TrackItem(
                                stream = stream,
                                isSelected = if (selectedAudioIndex >= 0) i == selectedAudioIndex else stream.isDefault,
                                onClick = { onAudioSelect(i) },
                            )
                            HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                        }
                    }

                // ── Tab Phụ đề → sub-tab Chính ─────────────────────────────
                } else if (selectedTab == 1 && selectedSubTab == 0) {
                    // Offset control
                    item {
                        Column(modifier = Modifier.padding(vertical = 12.dp)) {
                            Text("Vị trí phụ đề", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E2A45)).clickable { onOffsetChange(-1) },
                                    contentAlignment = Alignment.Center,
                                ) { Text("↓", fontSize = 20.sp, color = TextPrimary) }
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0D1527)).padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val label = when {
                                        subtitleOffsetStep == 0 -> "Mặc định"
                                        subtitleOffsetStep > 0 -> "Lên +$subtitleOffsetStep"
                                        else -> "Xuống $subtitleOffsetStep"
                                    }
                                    Text(label, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                }
                                Box(
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E2A45)).clickable { onOffsetChange(+1) },
                                    contentAlignment = Alignment.Center,
                                ) { Text("↑", fontSize = 20.sp, color = TextPrimary) }
                            }
                        }
                        HorizontalDivider(color = Color(0xFF1E2A45))
                    }

                    // Timing offset control
                    item {
                        Column(modifier = Modifier.padding(vertical = 12.dp)) {
                            Text("Thời gian phụ đề", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E2A45)).clickable { onTimingOffsetChange(-250L) },
                                    contentAlignment = Alignment.Center,
                                ) { Text("−", fontSize = 22.sp, color = TextPrimary) }
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0D1527)).padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val label = when {
                                        subtitleTimingOffsetMs == 0L -> "Đồng bộ"
                                        subtitleTimingOffsetMs > 0 -> "+%.2fs (trễ hơn)".format(subtitleTimingOffsetMs / 1000f)
                                        else -> "%.2fs (sớm hơn)".format(subtitleTimingOffsetMs / 1000f)
                                    }
                                    Text(label, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                                }
                                Box(
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E2A45)).clickable { onTimingOffsetChange(+250L) },
                                    contentAlignment = Alignment.Center,
                                ) { Text("+", fontSize = 22.sp, color = TextPrimary) }
                            }
                            if (subtitleTimingOffsetMs != 0L) {
                                Text(
                                    "Đặt lại",
                                    fontSize = 12.sp,
                                    color = AccentBlue,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .clickable { onTimingOffsetChange(-subtitleTimingOffsetMs) }
                                        .align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFF1E2A45))
                    }

                    // Tắt phụ đề chính
                    item {
                        SecondarySubItem(
                            label = "Tắt",
                            isSelected = selectedSubtitleIndex < 0,
                            onClick = { onSubtitleSelect(-1); onPrimarySubSelect(null) },
                        )
                        HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                    }

                    if (subtitleTracks.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Không có phụ đề", color = Muted, fontSize = 14.sp)
                            }
                        }
                    } else {
                        itemsIndexed(subtitleTracks) { i, stream ->
                            TrackItem(
                                stream = stream,
                                isSelected = if (selectedSubtitleIndex >= 0) i == selectedSubtitleIndex else stream.isDefault,
                                onClick = {
                                    onSubtitleSelect(i)
                                    // Lấy URL SRT để có thể apply timing offset
                                    val url = subtitleUrls.getOrNull(i)?.third
                                        ?: subtitleUrls.firstOrNull()?.third
                                    onPrimarySubSelect(url)
                                },
                            )
                            HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                        }
                    }

                // ── Tab Phụ đề → sub-tab Phụ ───────────────────────────────
                } else if (selectedTab == 1 && selectedSubTab == 1) {
                    item {
                        Text(
                            "Hiển thị song song bên dưới phụ đề chính, màu vàng",
                            fontSize = 11.sp, color = Muted.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                        )
                        SecondarySubItem(label = "Tắt", isSelected = secondarySubUrl == null, onClick = { onSecondarySubSelect(null) })
                        HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                    }

                    if (subtitleUrls.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Không có phụ đề", color = Muted, fontSize = 14.sp)
                            }
                        }
                    } else {
                        itemsIndexed(subtitleUrls) { i, (index, _, url) ->
                            val track = subtitleTracks.getOrNull(i)
                            val label = track?.displayTitle ?: track?.language ?: "Track $index"
                            SecondarySubItem(label = label, isSelected = secondarySubUrl == url, onClick = { onSecondarySubSelect(url) })
                            HorizontalDivider(color = Color(0xFF1E2A45), thickness = 0.5.dp)
                        }
                    }

                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TrackItem(stream: MediaStream, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(
                stream.displayTitle ?: stream.language ?: "Track ${stream.index}",
                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary,
            )
            if (stream.isDefault) Text("Mặc định", fontSize = 11.sp, color = Muted)
        }
        if (isSelected) NeonCheck()
    }
}

@Composable
private fun SecondarySubItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) Color(0xFF1E3A50) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = TextPrimary)
        if (isSelected) NeonCheck()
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

@Composable
private fun RatingOverlay(
    rating: String?,
    title: String,
    phase: Int,
    onDismiss: () -> Unit,
) {
    // 3 pha kiểu Netflix: 0 = "Bạn đang xem" + tên phim, 1 = content rating, 2 = Satown Studio.
    // Rating trống → pha 1 nhảy sang branding luôn. Chạm panel để ẩn sớm.
    val effectivePhase = if (phase == 1 && rating.isNullOrBlank()) 2 else phase
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 24.dp, top = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xCC000000))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 20.dp, vertical = 16.dp),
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
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Bạn đang xem", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                        Text(title.ifBlank { "…" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Phân loại nội dung", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(rating ?: "", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                    }
                    else -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(AccentGradient),
                        )
                        Text("Satown Studio", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}














