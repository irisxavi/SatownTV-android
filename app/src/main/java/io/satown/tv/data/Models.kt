package io.satown.tv.data

import kotlinx.serialization.Serializable

@Serializable
data class Movie(
    val id: String,
    val title: String,
    val subtitle: String,       // "2024 · PG-13 · 1h 52m"
    val description: String,
    val posterUrl: String,
    val backdropUrl: String,
    val type: String = "Movie",        // "Movie", "Series", "Episode"
    val progress: Float? = null,
    val playbackPositionTicks: Long? = null,
    val seriesId: String? = null,      // for Episode items
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val genres: List<String> = emptyList(),
    val year: Int? = null,
    val rating: String? = null,
    val runtimeMinutes: Int? = null,
    val communityRating: Double? = null,
    val isFavorite: Boolean = false,
    val isPlayed: Boolean = false,
    val mediaInfo: MediaInfo? = null,  // chỉ danh sách tập có (getEpisodes xin Fields=MediaStreams)
    val logoUrl: String? = null,       // ảnh logo tên phim (nền trong suốt), null nếu server không có
    val episodeName: String? = null,   // tên riêng của tập; `title` của tập là "Tên phim - Tập N"
)

@Serializable
enum class RowKind { CONTINUE_WATCHING, LATEST, MOVIES }

enum class ContentType(val apiTypes: String, val label: String) {
    MOVIES("Movie", "Movies"),
    SERIES("Series", "Series"),
}

@Serializable
data class ContentRow(
    val title: String,
    val items: List<Movie>,
    val kind: RowKind = RowKind.MOVIES,
)
