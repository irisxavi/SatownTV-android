package io.satown.tv.data

import io.satown.tv.data.jellyfin.ChapterDto

/**
 * Một phân cảnh. `index` là vị trí trong MẢNG GỐC của server — nó chính là `{index}`
 * trong URL `/Items/{itemId}/Images/Chapter/{index}`, nên phải giữ nguyên kể cả khi
 * đã lọc bớt phần tử.
 *
 * Cố ý KHÔNG mang tên chương: đo trên server thật 2026-08-31 thì không tên nào mang
 * nghĩa (45% "Chapter 01", 55% "Phân Cảnh 1") — ảnh mới là thứ giúp nhận ra cảnh.
 */
data class Chapter(
    val index: Int,
    val startMs: Long,
    val imageUrl: String?,
)

/** Đổi ticks→ms, dựng URL ảnh, bỏ chương trùng mốc (giữ cái đầu). */
fun chaptersFrom(
    dtos: List<ChapterDto>,
    itemId: String,
    serverUrl: String,
    token: String,
): List<Chapter> {
    val seen = mutableSetOf<Long>()
    return dtos.mapIndexed { index, dto -> index to dto }
        .mapNotNull { (index, dto) ->
            val startMs = dto.startTicks / 10_000
            if (!seen.add(startMs)) return@mapNotNull null
            Chapter(
                index = index,
                startMs = startMs,
                imageUrl = dto.imageTag?.let {
                    "$serverUrl/Items/$itemId/Images/Chapter/$index?maxWidth=320&quality=80&ApiKey=$token"
                },
            )
        }
}

/**
 * Chương đang phát tại `positionMs`, hoặc null nếu chưa tới chương nào.
 * Danh sách server trả về đã sắp tăng dần theo mốc.
 */
fun currentChapterAt(chapters: List<Chapter>, positionMs: Long): Chapter? =
    chapters.lastOrNull { it.startMs <= positionMs }
