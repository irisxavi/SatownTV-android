package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.data.jellyfin.TrailerDto

/** Phần nạp thêm của màn chi tiết; mỗi mục rỗng cho tới khi request của nó trả về. */
data class DetailExtras(
    val cast: List<CastMember> = emptyList(),
    val similar: List<Movie> = emptyList(),
    val trailers: List<ExtraVideo> = emptyList(),
    val features: List<ExtraVideo> = emptyList(),
    val studios: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    // Chỉ phim lẻ/tập; phim bộ lấy mediaInfo từ chính tập sẽ phát
    val audioTracks: List<MediaStream> = emptyList(),
    val subtitleTracks: List<MediaStream> = emptyList(),
    val mediaInfo: MediaInfo? = null,
)

/** Trailer / nội dung tặng thêm. Đúng một trong hai: [item] phát trong app, [url] mở ngoài app. */
data class ExtraVideo(
    val title: String,
    val minutes: Int? = null,
    val imageUrl: String? = null,
    val item: Movie? = null,
    val url: String? = null,
)

/** URL lấy từ metadata trên server nên chỉ nhận http(s), không cho mở scheme lạ. */
fun remoteTrailersOf(dtos: List<TrailerDto>): List<ExtraVideo> =
    dtos.mapNotNull { t ->
        val url = t.url?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        } ?: return@mapNotNull null
        ExtraVideo(title = t.name?.takeIf { it.isNotBlank() } ?: "Trailer", url = url)
    }.distinctBy { it.url }
