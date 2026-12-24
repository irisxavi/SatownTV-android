package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaStream

/**
 * Toàn bộ trạng thái sub cho một phim ĐÃ TẢI, dựng từ đường dẫn file .srt.
 *
 * `streams`, `urls` và `defaultIndex` PHẢI đi cùng nhau và khớp thứ tự — player chọn sub bằng
 * `subtitleUrls[defaultIndex]` còn sheet Phụ đề liệt kê theo `streams`. Phát offline từng chỉ đặt
 * `urls`: index mặc định kẹt ở -1 (player chỉ chọn sub khi index >= 0) và `streams` rỗng (sheet báo
 * "Không có phụ đề", không chọn tay được) → file .srt nằm sẵn trên máy mà không bao giờ hiện.
 */
data class OfflineSubtitle(
    val streams: List<MediaStream>,
    val urls: List<Triple<Int, String, String>>,
    val defaultIndex: Int,
)

/**
 * @param fileUsable file .srt có thật sự tồn tại và không rỗng. Tải sub thất bại im lặng từng để lại
 * đường dẫn trỏ vào file không tồn tại → đề nghị một track hỏng còn tệ hơn là không đề nghị gì.
 */
fun offlineSubtitleFor(subtitlePath: String?, fileUsable: Boolean): OfflineSubtitle {
    if (subtitlePath == null || !fileUsable) return OfflineSubtitle(emptyList(), emptyList(), -1)
    return OfflineSubtitle(
        streams = listOf(
            MediaStream(
                index = 0,
                type = "Subtitle",
                codec = "subrip",
                displayTitle = "Phụ đề đã tải",
                isDefault = true,
                isExternal = true,
            ),
        ),
        urls = listOf(Triple(0, "application/x-subrip", "file://$subtitlePath")),
        defaultIndex = 0,
    )
}
