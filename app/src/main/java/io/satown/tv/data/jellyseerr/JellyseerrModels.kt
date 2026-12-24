package io.satown.tv.data.jellyseerr

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SeerrSearchResponse(
    @SerialName("results") val results: List<SeerrResult> = emptyList(),
)

@Serializable
data class SeerrResult(
    val id: Int = 0,
    // Movie fields
    val title: String? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    // TV fields
    val name: String? = null,
    @SerialName("firstAirDate") val firstAirDate: String? = null,
    @SerialName("mediaType") val mediaType: String = "movie",
    @SerialName("posterPath") val posterPath: String? = null,
    val overview: String? = null,
    @SerialName("mediaInfo") val mediaInfo: SeerrMediaInfo? = null,
) {
    val displayTitle: String get() = title ?: name ?: "Unknown"
    val year: String? get() = (releaseDate ?: firstAirDate)?.take(4)
    val posterUrl: String? get() = posterPath?.let { "https://image.tmdb.org/t/p/w300$it" }

    // 1=Unknown, 2=Pending, 3=Processing, 4=PartiallyAvailable, 5=Available
    val requestStatus: SeerrStatus get() = when (mediaInfo?.status) {
        2 -> SeerrStatus.PENDING
        3 -> SeerrStatus.PROCESSING
        4 -> SeerrStatus.PARTIAL
        5 -> SeerrStatus.AVAILABLE
        else -> SeerrStatus.NONE
    }
}

@Serializable
data class SeerrMediaInfo(
    val status: Int = 0,
)

enum class SeerrStatus(val label: String) {
    NONE("Yêu cầu"),
    PENDING("Đang chờ"),
    PROCESSING("Đang xử lý"),
    PARTIAL("Một phần"),
    AVAILABLE("Sẵn có"),
}

@Serializable
data class SeerrJellyfinLoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class SeerrTvSeason(
    @SerialName("seasonNumber") val seasonNumber: Int = 0,
)

@Serializable
data class SeerrExternalIds(
    @SerialName("tvdbId") val tvdbId: Int? = null,
)

@Serializable
data class SeerrTvDetails(
    val id: Int = 0,
    val seasons: List<SeerrTvSeason> = emptyList(),
    @SerialName("externalIds") val externalIds: SeerrExternalIds? = null,
)

@Serializable
data class SeerrRequestBody(
    @SerialName("mediaType") val mediaType: String,
    @SerialName("mediaId") val mediaId: Int,
    // TV only: danh sách season numbers (bắt buộc cho "tv")
    val seasons: List<Int>? = null,
    // TV only: tvdbId để Jellyseerr forward đúng sang Sonarr
    @SerialName("tvdbId") val tvdbId: Int? = null,
)
