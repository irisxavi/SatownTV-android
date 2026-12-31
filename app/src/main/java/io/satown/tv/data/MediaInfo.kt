package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaSource
import io.satown.tv.data.jellyfin.MediaStream
import kotlinx.serialization.Serializable
import java.util.Locale

/**
 * Thông tin hình/tiếng của file gốc cho màn chi tiết. [badges] = nhãn ngắn (4K, HDR10, DD+ Atmos 5.1),
 * [video]/[audio] = dòng đầy đủ. Mọi trường server không trả thì bỏ qua, KHÔNG đoán.
 */
@Serializable
data class MediaInfo(
    val badges: List<String>,
    val video: String?,
    val audio: String?,
    /** Đủ mọi track, dùng cho mục "Ngôn ngữ". */
    val audioTracks: List<String> = emptyList(),
    val subtitles: List<String> = emptyList(),
    /** "CC" khi có phụ đề, "SDH" khi có bản cho người khiếm thính. */
    val captionBadges: List<String> = emptyList(),
)

/** Số track tiếng liệt kê trước khi gộp thành "+N". */
private const val MAX_AUDIO_TRACKS = 3

fun mediaInfoOf(source: MediaSource?): MediaInfo? {
    if (source == null) return null
    return mediaInfoOf(source.mediaStreams, source.bitrate, source.size)
}

fun mediaInfoOf(streams: List<MediaStream>, bitrate: Long? = null, size: Long? = null): MediaInfo? {
    val video = streams.firstOrNull { it.type == "Video" }
    val audios = streams.filter { it.type == "Audio" }
    if (video == null && audios.isEmpty()) return null

    val videoLine = listOfNotNull(
        video?.takeIf { it.width != null && it.height != null }?.let { "${it.width}×${it.height}" },
        videoCodecLabel(video)?.let { c -> video?.bitDepth?.let { "$c $it-bit" } ?: c },
        rangeLabel(video),
        (video?.averageFrameRate ?: video?.realFrameRate)?.takeIf { it > 0f }?.let { "${trimmed(it.toDouble(), 3)} fps" },
        bitrate?.takeIf { it > 0 }?.let { "${trimmed(it / 1_000_000.0, 1)} Mbps" },
        size?.takeIf { it > 0 }?.let { "${trimmed(it / 1_000_000_000.0, 1)} GB" },
    ).joinToString(" · ")

    val tracks = audios.mapNotNull { a ->
        listOfNotNull(languageLabel(a.language), audioLabel(a)).joinToString(" ").ifBlank { null }
    }.distinct()
    val extra = tracks.size - MAX_AUDIO_TRACKS
    val audioLine = tracks.take(MAX_AUDIO_TRACKS).joinToString(", ") + if (extra > 0) " +$extra" else ""

    val subs = streams.filter { it.type == "Subtitle" }
    return MediaInfo(
        badges = mediaBadges(streams),
        video = videoLine.ifBlank { null },
        audio = audioLine.ifBlank { null },
        audioTracks = tracks,
        subtitles = subs.mapNotNull { s ->
            (languageLabel(s.language) ?: s.displayTitle?.takeIf { it.isNotBlank() })
                ?.let { if (isSdh(s) && !it.contains("SDH")) "$it (SDH)" else it }
        }.distinct(),
        captionBadges = listOfNotNull("CC".takeIf { subs.isNotEmpty() }, "SDH".takeIf { subs.any(::isSdh) }),
    )
}

private fun isSdh(sub: MediaStream): Boolean =
    sub.isHearingImpaired || sub.displayTitle.orEmpty().contains("SDH")

/** Độ phân giải · dải màu · tiếng của track mặc định. */
fun mediaBadges(streams: List<MediaStream>): List<String> {
    val video = streams.firstOrNull { it.type == "Video" }
    val audios = streams.filter { it.type == "Audio" }
    val audio = audios.firstOrNull { it.isDefault } ?: audios.firstOrNull()
    return listOfNotNull(resolutionLabel(video?.width, video?.height), rangeLabel(video), audio?.let(::audioLabel))
}

/** Xét cả hai chiều: phim 2.39:1 bản 4K là 3840×1600, chỉ nhìn chiều cao sẽ tưởng 1440p. */
fun resolutionLabel(width: Int?, height: Int?): String? {
    val w = width ?: 0
    val h = height ?: 0
    return when {
        w <= 0 && h <= 0 -> null
        w >= 3800 || h >= 2000 -> "4K"
        w >= 2500 || h >= 1400 -> "1440p"
        w >= 1800 || h >= 1000 -> "1080p"
        w >= 1200 || h >= 700 -> "720p"
        else -> "SD"
    }
}

/** null với SDR/không rõ: chỉ nêu khi có HDR. */
private fun rangeLabel(video: MediaStream?): String? {
    val type = video?.videoRangeType?.uppercase() ?: return null
    return when {
        type == "DOVIINVALID" -> null
        type.startsWith("DOVI") -> "Dolby Vision"
        type == "HDR10PLUS" -> "HDR10+"
        type == "HDR10" || type == "HLG" -> type
        else -> null
    }
}

private fun videoCodecLabel(video: MediaStream?): String? = when (val c = video?.codec?.lowercase()) {
    null, "" -> null
    "h264", "avc" -> "H.264"
    "hevc", "h265" -> "HEVC"
    "mpeg2video" -> "MPEG-2"
    else -> c.uppercase()
}

private fun audioLabel(audio: MediaStream): String? {
    val profile = audio.profile.orEmpty()
    val codec = when (val c = audio.codec?.lowercase()) {
        null, "" -> return null
        "ac3" -> "Dolby Digital"
        "eac3" -> "Dolby Digital+"
        "truehd" -> "TrueHD"
        // ffprobe để cả họ DTS chung codec "dts", phân biệt bằng profile ("DTS-HD MA", "DTS:X"…)
        "dts", "dca" -> profile.takeIf { it.startsWith("DTS", ignoreCase = true) } ?: "DTS"
        else -> if (c.startsWith("pcm")) "PCM" else c.uppercase()
    }
    val atmos = listOf(profile, audio.audioSpatialFormat.orEmpty(), audio.displayTitle.orEmpty())
        .any { it.contains("atmos", ignoreCase = true) }
    val channels = when (val n = audio.channels ?: 0) {
        0 -> null
        1 -> "1.0"
        2 -> "2.0"
        6 -> "5.1"
        7 -> "6.1"
        8 -> "7.1"
        else -> "$n kênh"
    }
    return listOfNotNull(codec, "Atmos".takeIf { atmos }, channels).joinToString(" ")
}

// Mã 3 chữ kiểu thư mục (ISO 639-2/B) mà Java không biết
private val BIBLIOGRAPHIC = mapOf(
    "chi" to "zh", "fre" to "fr", "ger" to "de", "dut" to "nl", "cze" to "cs", "gre" to "el",
    "rum" to "ro", "slo" to "sk", "per" to "fa", "may" to "ms", "ice" to "is", "bur" to "my",
)
private val ISO3_TO_ISO2 by lazy {
    Locale.getISOLanguages().associateBy { runCatching { Locale(it).isO3Language }.getOrDefault(it) } + BIBLIOGRAPHIC
}

private fun languageLabel(code: String?): String? {
    val c = code?.lowercase()?.takeIf { it.isNotBlank() && it != "und" } ?: return null
    val vi = Locale("vi")
    return Locale(ISO3_TO_ISO2[c] ?: c).getDisplayLanguage(vi).replaceFirstChar { it.titlecase(vi) }
}

private fun trimmed(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value).trimEnd('0').trimEnd('.')
