package io.satown.tv.ui

import io.satown.tv.data.Movie
import kotlin.math.ceil

fun durationLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m phút"
        m == 0 -> "$h giờ"
        else -> "$h giờ $m phút"
    }
}

/** Đang xem dở (đã xem hẳn thì server trả progress rỗng hoặc 0). */
val Movie.inProgress: Boolean get() = (progress ?: 0f) > 0f && !isPlayed

/** Thời lượng còn lại nếu đang xem dở, không thì cả phim. */
fun timeLabel(movie: Movie): String? {
    val total = movie.runtimeMinutes?.takeIf { it > 0 } ?: return null
    if (!movie.inProgress) return durationLabel(total)
    val left = ceil(total * (1f - movie.progress!!.coerceIn(0f, 1f))).toInt().coerceAtLeast(1)
    return "còn ${durationLabel(left)}"
}

/** Chữ trên nút phát. Thanh tiến độ vẽ riêng nên ở đây chỉ có chữ. */
fun playLabel(movie: Movie, isEpisode: Boolean): String {
    val episode = movie.episodeNumber?.takeIf { isEpisode }?.let { "Tập $it" }
    if (!movie.inProgress) return listOfNotNull("Phát", episode).joinToString(" ")
    return listOfNotNull(episode, timeLabel(movie)).joinToString(" · ").ifBlank { "Xem tiếp" }
}

/** "M1, T3 · Tên tập" */
fun episodeHeading(ep: Movie): String {
    val pos = listOfNotNull(ep.seasonNumber?.let { "M$it" }, ep.episodeNumber?.let { "T$it" }).joinToString(", ")
    return listOf(pos, ep.episodeName.orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
}
