package io.satown.tv.ui

import io.satown.tv.data.Movie

/**
 * Tập nên "Xem tiếp" trong [episodes] (đã sắp theo thứ tự tập của một mùa).
 *
 * Lấy mốc là tập CUỐI CÙNG có dấu vết xem (đã xem hẳn hoặc dở dang):
 * - mốc còn dở → xem tiếp chính nó (resume);
 * - mốc đã xem hẳn → tập liền sau nó (tập mới);
 * - chưa xem gì, hoặc đã xem hết → null (UI giữ nút "Xem ngay").
 *
 * Dùng tập cuối thay vì "tập chưa xem đầu tiên" để người đã xem nhảy cóc (bỏ qua tập 2) không bị
 * kéo ngược về tập bỏ lỡ.
 */
fun nextEpisodeToWatch(episodes: List<Movie>): Movie? {
    val last = episodes.indexOfLast { it.isPlayed || (it.progress ?: 0f) > 0f }
    if (last < 0) return null
    val marker = episodes[last]
    return if (!marker.isPlayed) marker else episodes.getOrNull(last + 1)
}
