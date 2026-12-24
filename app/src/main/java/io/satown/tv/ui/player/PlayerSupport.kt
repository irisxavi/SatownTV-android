// Media3 phơi phần lớn API dưới @UnstableApi; khai opt-in ở cấp FILE để lint không
// báo UnsafeOptInUsageError trên từng lời gọi (59 lỗi trước đây chỉ do thiếu dòng này).
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.satown.tv.ui.player

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.delay
import io.satown.tv.data.JellyfinSession
import io.satown.tv.data.SatownHttp
import io.satown.tv.data.jellyfinAuthHeader
import okhttp3.OkHttpClient

// Phần dựng ExoPlayer + hạ cấp stream DÙNG CHUNG cho hai flavor.
//
// Trước đây toàn bộ khối này được chép sang cả `tv/PlayerScreen.kt` lẫn `mobile/PlayerScreen.kt`.
// Nguy hiểm ở chỗ đây đúng là những tham số mà CLAUDE.md cảnh báo nặng nhất (trần buffer 48MB,
// allowedVideoJoiningTimeMs = 0, keep-alive 10s, chuỗi hạ cấp direct-play → transcode): hai bản
// chép tay thì chỉ cần sửa một bên là hai flavor lệch hành vi trong im lặng.

/**
 * Ping tiến trình MỖI 10s VÔ ĐIỀU KIỆN — kể cả khi pause hay buffering.
 *
 * Jellyfin kill transcode job khi không được ping. Bản cũ chỉ report lúc đang phát, nên buffer đầy
 * hoặc pause lâu là session chết → segment kế tiếp treo vô hạn ("xem ~20s rồi spinner mãi").
 * ĐỪNG gắn điều kiện `isPlaying` vào vòng lặp này. Để ở đây để không flavor nào tự ý thêm.
 */
@Composable
fun PlayerKeepAlive(player: ExoPlayer, onReport: (positionMs: Long, isPaused: Boolean) -> Unit) {
    LaunchedEffect(player) {
        while (true) {
            delay(10_000)
            onReport(player.currentPosition.coerceAtLeast(0L), !player.isPlaying)
        }
    }
}

/**
 * Mã lỗi ExoPlayer coi là "có thể lui về transcode".
 * 3001/3003 = container hỏng / không hỗ trợ · 4001-4004 = decoder lỗi hoặc không đủ sức
 * 5001/5002 = AudioTrack khởi tạo/ghi lỗi (máy không nhận PCM nhiều kênh). Trước đây ghi nhầm thành
 * 6001-6003, vốn là mã lỗi DRM nên nhánh này chưa từng chạy.
 * 2000 = IO_UNSPECIFIED: extractor fMP4 ném IllegalStateException ("Top bit not zero") khi video H.264
 * bị COPY vào HLS (offset thời gian âm do B-frame) — đo trên Pixel Fold với VisionQuest. Lui được vì
 * bước cuối của chuỗi ép server re-encode. Chuỗi hữu hạn nên không lặp vô hạn.
 */
val RECOVERABLE_PLAYBACK_ERRORS = setOf(2000, 3001, 3003, 4001, 4002, 4003, 4004, 5001, 5002)

/** Codec vòm giao cho FFmpeg thay vì bộ giải mã của máy. */
private val SURROUND_MIME_TYPES = setOf(
    MimeTypes.AUDIO_AC3, MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC,
    MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_HD, MimeTypes.AUDIO_TRUEHD,
)

/**
 * Bước hạ cấp kế tiếp tính theo URL ĐANG phát: direct-play → transcode HLS → ép H264 → cấm copy
 * video/audio + segment TS (bỏ fMP4).
 * null = hết đường lui.
 *
 * [transcodeUrl] phải là URL THẬT từ repo — URL direct-play (`stream?static=true`) không có param
 * `videoCodec` nên không thể suy ra fallback bằng string-replace. Thiếu nó thì direct-play không
 * có đường lui, buộc phải bóp điều kiện direct-play thật chặt → phần lớn file rơi vào transcode
 * → lệch sub. Xem chương "Vì sao sub lệch" trong CLAUDE.md.
 */
fun nextFallbackUrl(current: String, transcodeUrl: String): String? = when {
    "static=true" in current -> transcodeUrl.takeIf { it.isNotEmpty() && it != current }
    "videoCodec=h264,hevc" in current ->
        current.replace("videoCodec=h264,hevc,mpeg4,av1", "videoCodec=h264,mpeg4")
            .replace("requireAvc=false", "requireAvc=true")
    "master.m3u8" in current && "AllowVideoStreamCopy=false" !in current ->
        "$current&AllowVideoStreamCopy=false&AllowAudioStreamCopy=false"
            .replace("SegmentContainer=mp4", "SegmentContainer=ts")
    else -> null
}

/** Side-load subtitle với id `external:<streamIndex>` — player khớp track CHÍNH XÁC theo id này. */
fun subtitleConfigurationsOf(
    subtitleUrls: List<Triple<Int, String, String>>,
): List<MediaItem.SubtitleConfiguration> = subtitleUrls.map { (index, mime, url) ->
    MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(url))
        .setId("external:$index")
        .setMimeType(mime)
        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
        .build()
}

/** HTTP client cho player: gắn header xác thực vào mọi request (stream, segment, phụ đề). */
fun playerHttpClient(session: JellyfinSession): OkHttpClient =
    SatownHttp.newBuilder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Authorization", jellyfinAuthHeader(session.deviceId, session.token))
                    .build(),
            )
        }
        .build()

/**
 * Dựng ExoPlayer theo cấu hình chuẩn của app.
 *
 * Âm thanh: Dolby/DTS KHÔNG BAO GIỜ dùng bộ giải mã của máy — FPT Play Box S có bộ giải mã DD+ bị tắt
 * bản quyền (ra IM LẶNG, không báo lỗi nên chuỗi lui không chạy), Pixel Fold thì văng lỗi. Giấu chúng
 * khỏi [MediaCodecSelector] thì ExoPlayer chọn: passthrough nếu sink nhận, không thì FFmpeg. Codec khác
 * (AAC…) vẫn qua MediaCodec như cũ, vì vậy dùng `_ON` chứ không `_PREFER` (PREFER đẩy cả AAC sang FFmpeg
 * và làm mất passthrough).
 */
fun buildSatownPlayer(
    context: Context,
    okhttpClient: OkHttpClient,
    trackSelector: DefaultTrackSelector,
    debug: Boolean,
    disableAudioPassthrough: Boolean = false,
): ExoPlayer {
    val renderersFactory = object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean,
        ): AudioSink? =
            if (!disableAudioPassthrough) {
                super.buildAudioSink(context, enableFloatOutput, enableAudioTrackPlaybackParams)
            } else {
                // Cố định capabilities = chỉ PCM → Dolby/DTS phải được giải mã, không bitstream ra HDMI.
                // KHÔNG dùng Builder(context): có context thì sink tự dựng AudioCapabilitiesReceiver và
                // GHI ĐÈ capabilities cố định bằng thiết bị thật → passthrough quay lại (đo trên FPT
                // Play Box: bật tuỳ chọn mà vẫn ra E-AC3 qua HDMI, hộp không giải mã DD+ nên câm).
                @Suppress("DEPRECATION")
                DefaultAudioSink.Builder()
                    .setAudioCapabilities(AudioCapabilities.DEFAULT_AUDIO_CAPABILITIES)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
    }.apply {
        setEnableDecoderFallback(true)
        setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        setMediaCodecSelector { mimeType, secure, tunneling ->
            // supportsFormat = false khi thư viện native không nạp được → tự về bộ giải mã của máy
            if (mimeType in SURROUND_MIME_TYPES && FfmpegLibrary.supportsFormat(mimeType)) emptyList()
            else MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, secure, tunneling)
        }
        // 0 = video PHẢI sẵn sàng mới bắt đầu phát. Mặc định 5000ms cho phép audio chạy trước
        // video tới 5s → "tiếng chạy, hình đứng" sau khi đổi audio/seek.
        setAllowedVideoJoiningTimeMs(0)
    }
    val loadControl = DefaultLoadControl.Builder()
        // min 10s / max 30s: khoảng lặng không-tải tối đa ~20s — server luôn thấy hoạt động đều
        // đặn; rebuffer 3s để 48MB không bao giờ nhỏ hơn ngưỡng resume.
        .setBufferDurationsMs(
            /* minBufferMs= */ 10_000,
            /* maxBufferMs= */ 30_000,
            /* bufferForPlaybackMs= */ 2_500,
            /* bufferForPlaybackAfterRebufferMs= */ 3_000,
        )
        // Trần 48MB: sample queue nằm trên JAVA HEAP (mặc định media3 ~131MB → OOM TV box).
        // 48MB an toàn heap và đủ 3s buffer tới bitrate ~128Mbps (không deadlock rebuffer).
        // KHÔNG bật setPrioritizeTimeOverSizeThresholds(true) — nó BỎ trần bytes.
        .setTargetBufferBytes(48 * 1024 * 1024)
        .build()
    return ExoPlayer.Builder(context, renderersFactory)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(DefaultDataSource.Factory(context, OkHttpDataSource.Factory(okhttpClient))),
        )
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .build()
        .apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    // Pixel Fold + tai nghe USB: track 5.1 đi qua Spatializer bị CÂM lúc mới mở, phải
                    // pause/play mới có tiếng → tắt ảo hoá không gian (hệ thống tự downmix stereo).
                    .setSpatializationBehavior(C.SPATIALIZATION_BEHAVIOR_NEVER)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            volume = 1f
            // Debug: log chi tiết state ExoPlayer (loadError, format, decoder…) → tag "EventLogger"
            if (debug) addAnalyticsListener(androidx.media3.exoplayer.util.EventLogger())
            // Seek EXACT (mặc định): đúng vị trí, không tua lùi audio về keyframe cũ.
        }
}

/**
 * Cỡ chữ sub theo CẠNH NGẮN của khung. `SubtitleView.setFractionalTextSize` tính theo CHIỀU CAO, mà view
 * phủ cả màn → máy dọc chữ to gấp hơn 2 lần máy ngang. Màn ngang (w >= h) giữ nguyên như cũ.
 */
fun subtitleTextFraction(baseFraction: Float, width: Int, height: Int): Float =
    if (width <= 0 || height <= 0) baseFraction
    else baseFraction * minOf(width, height) / height
