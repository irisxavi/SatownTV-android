package io.satown.tv.data.jellyfin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthRequest(
    @SerialName("Username") val username: String,
    @SerialName("Pw") val pw: String,
)

@Serializable
data class AuthResponse(
    @SerialName("AccessToken") val accessToken: String,
    @SerialName("User") val user: JellyfinUser,
)

@Serializable
data class JellyfinUser(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String,
)

@Serializable
data class ItemsResponse(
    @SerialName("Items") val items: List<BaseItemDto>,
)

@Serializable
data class SeasonsResponse(
    @SerialName("Items") val items: List<SeasonDto>,
)

@Serializable
data class MediaStream(
    @SerialName("Index") val index: Int = 0,
    @SerialName("Type") val type: String = "",          // "Audio", "Subtitle", "Video"
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Language") val language: String? = null,
    @SerialName("DisplayTitle") val displayTitle: String? = null,
    @SerialName("IsDefault") val isDefault: Boolean = false,
    @SerialName("IsExternal") val isExternal: Boolean = false,
    @SerialName("DeliveryUrl") val deliveryUrl: String? = null,
    @SerialName("DeliveryMethod") val deliveryMethod: String? = null, // "External", "Embed", etc.
    // Thông số hình/tiếng cho màn chi tiết (xem MediaInfo.kt)
    @SerialName("Width") val width: Int? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("BitDepth") val bitDepth: Int? = null,
    @SerialName("AverageFrameRate") val averageFrameRate: Float? = null,
    @SerialName("RealFrameRate") val realFrameRate: Float? = null,
    @SerialName("VideoRangeType") val videoRangeType: String? = null, // "SDR", "HDR10", "DOVIWithHDR10"…
    @SerialName("Channels") val channels: Int? = null,
    @SerialName("Profile") val profile: String? = null,
    @SerialName("IsHearingImpaired") val isHearingImpaired: Boolean = false, // phụ đề SDH
    @SerialName("AudioSpatialFormat") val audioSpatialFormat: String? = null, // "DolbyAtmos", "DTSX"
)

@Serializable
data class MediaSource(
    @SerialName("Id") val id: String = "",
    @SerialName("Container") val container: String? = null,
    @SerialName("Bitrate") val bitrate: Long? = null,
    @SerialName("Size") val size: Long? = null,
    @SerialName("DirectStreamUrl") val directStreamUrl: String? = null,
    @SerialName("TranscodingUrl") val transcodingUrl: String? = null,
    @SerialName("SupportsDirectPlay") val supportsDirectPlay: Boolean = false,
    @SerialName("SupportsDirectStream") val supportsDirectStream: Boolean = false,
    @SerialName("SupportsTranscoding") val supportsTranscoding: Boolean = false,
    @SerialName("MediaStreams") val mediaStreams: List<MediaStream> = emptyList(),
)

@Serializable
data class PlaybackInfoResponse(
    @SerialName("MediaSources") val mediaSources: List<MediaSource> = emptyList(),
    @SerialName("PlaySessionId") val playSessionId: String? = null,
)

@Serializable
data class PlaybackProgressRequest(
    @SerialName("ItemId") val itemId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String,
    @SerialName("PlaySessionId") val playSessionId: String,
    @SerialName("PositionTicks") val positionTicks: Long,
    @SerialName("IsPaused") val isPaused: Boolean = false,
    @SerialName("PlayMethod") val playMethod: String = "Transcode",
    @SerialName("CanSeek") val canSeek: Boolean = true,
)

@Serializable
data class PlaybackInfoRequest(
    @SerialName("DeviceProfile") val deviceProfile: DeviceProfile = DeviceProfile(),
)

@Serializable
data class DeviceProfile(
    @SerialName("MaxStreamingBitrate") val maxStreamingBitrate: Int = 120_000_000,
    @SerialName("DirectPlayProfiles") val directPlayProfiles: List<DirectPlayProfile> = listOf(
        // Only allow AAC/MP3/FLAC audio for direct play → forces server to transcode AC3/EAC3/DTS
        DirectPlayProfile("Video", "mp4,mkv,mov,ts,m2ts,webm,avi", "aac,mp3,flac,opus,vorbis"),
        DirectPlayProfile("Audio", "mp3,aac,flac,ogg,opus"),
    ),
    @SerialName("TranscodingProfiles") val transcodingProfiles: List<TranscodingProfile> = listOf(
        TranscodingProfile("Video", "ts", "h264,hevc,mpeg4", "aac,mp3"),
    ),
    @SerialName("SubtitleProfiles") val subtitleProfiles: List<SubtitleProfile> = listOf(
        SubtitleProfile("srt", "External"),
        SubtitleProfile("ass", "External"),
        SubtitleProfile("ssa", "External"),
        SubtitleProfile("vtt", "External"),
    ),
)

@Serializable
data class DirectPlayProfile(
    @SerialName("Type") val type: String,
    @SerialName("Container") val container: String,
    @SerialName("AudioCodec") val audioCodec: String? = null,
)

@Serializable
data class TranscodingProfile(
    @SerialName("Type") val type: String,
    @SerialName("Container") val container: String,
    @SerialName("VideoCodec") val videoCodec: String,
    @SerialName("AudioCodec") val audioCodec: String,
    @SerialName("Protocol") val protocol: String = "hls",
)

@Serializable
data class SubtitleProfile(
    @SerialName("Format") val format: String,
    @SerialName("Method") val method: String,
)

@Serializable
data class UserData(
    @SerialName("PlayedPercentage") val playedPercentage: Double? = null,
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long? = null,
    @SerialName("IsFavorite") val isFavorite: Boolean = false,
    @SerialName("Played") val played: Boolean = false,
)

@Serializable
data class BaseItemDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String,
    @SerialName("Type") val type: String = "",
    @SerialName("ProductionYear") val year: Int? = null,
    @SerialName("OfficialRating") val rating: String? = null,
    @SerialName("CommunityRating") val communityRating: Double? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("Overview") val overview: String? = null,
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("SeasonName") val seasonName: String? = null,
    @SerialName("IndexNumber") val episodeNumber: Int? = null,
    @SerialName("ParentIndexNumber") val seasonNumber: Int? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("Genres") val genres: List<String>? = null,
    @SerialName("UserData") val userData: UserData? = null,
    @SerialName("Chapters") val chapters: List<ChapterDto>? = null,
    // Chỉ có khi xin Fields=MediaStreams (danh sách tập)
    @SerialName("MediaStreams") val mediaStreams: List<MediaStream>? = null,
    // Server trả mặc định (không cần Fields). Gắn vào URL ảnh để được cache dài hạn — xem imageTagParam.
    @SerialName("ImageTags") val imageTags: Map<String, String>? = null,
    @SerialName("BackdropImageTags") val backdropImageTags: List<String>? = null,
    @SerialName("People") val people: List<PersonDto>? = null,
    // Chỉ có khi request Fields=ItemCounts trên chính item Person — số phim có người này trong thư viện.
    @SerialName("MovieCount") val movieCount: Int? = null,
    @SerialName("SeriesCount") val seriesCount: Int? = null,
    @SerialName("Studios") val studios: List<NamedDto>? = null,
    @SerialName("ProductionLocations") val productionLocations: List<String>? = null,
    @SerialName("RemoteTrailers") val remoteTrailers: List<TrailerDto>? = null,
    @SerialName("LocalTrailerCount") val localTrailerCount: Int? = null,
    @SerialName("SpecialFeatureCount") val specialFeatureCount: Int? = null,
)

@Serializable
data class NamedDto(@SerialName("Name") val name: String = "")

/** Trailer trên mạng (thường là YouTube). */
@Serializable
data class TrailerDto(
    @SerialName("Url") val url: String? = null,
    @SerialName("Name") val name: String? = null,
)

@Serializable
data class PersonDto(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Role") val role: String? = null,
    @SerialName("Type") val type: String = "",
    @SerialName("PrimaryImageTag") val imageTag: String? = null,
)

@Serializable
data class SeasonDto(
    @SerialName("Id") val id: String,
    @SerialName("Name") val name: String,
    @SerialName("IndexNumber") val index: Int? = null,
)

@Serializable
data class MediaSegmentDto(
    @SerialName("Id") val id: String = "",
    @SerialName("ItemId") val itemId: String = "",
    @SerialName("Type") val type: String = "",   // "Intro", "Outro", "Preview", "Recap", "Commercial"
    @SerialName("StartTicks") val startTicks: Long = 0,
    @SerialName("EndTicks") val endTicks: Long = 0,
)

@Serializable
data class MediaSegmentsResponse(
    @SerialName("Items") val items: List<MediaSegmentDto> = emptyList(),
)

@Serializable
data class ChapterDto(
    @SerialName("Name") val name: String = "",
    @SerialName("StartPositionTicks") val startTicks: Long = 0,
    @SerialName("ImageTag") val imageTag: String? = null,
)
