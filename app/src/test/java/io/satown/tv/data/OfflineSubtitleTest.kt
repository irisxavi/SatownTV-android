package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `offlineSubtitleFor` dựng toàn bộ trạng thái sub cho phim ĐÃ TẢI.
 *
 * Vì sao phải test: phát offline từng KHÔNG hiện sub dù file .srt nằm sẵn trên máy. Có HAI lỗi chồng
 * nhau — `defaultSubtitleIndex` không được đặt (player chỉ chọn sub khi index >= 0, mà nhánh offline
 * không bao giờ đặt nó) và danh sách track rỗng (sheet Phụ đề báo "Không có phụ đề", không chọn tay
 * được). Ba thứ này (tracks, urls, index) phải luôn đi cùng nhau và khớp thứ tự.
 */
class OfflineSubtitleTest {

    @Test fun `co sub dung duoc thi chon san track dau`() {
        val r = offlineSubtitleFor("/data/Movies/abc.srt", fileUsable = true)
        assertEquals(0, r.defaultIndex)
        assertEquals(1, r.streams.size)
        assertEquals(1, r.urls.size)
    }

    @Test fun `url tro dung file local voi mime srt`() {
        val r = offlineSubtitleFor("/data/Movies/abc.srt", fileUsable = true)
        assertEquals(Triple(0, "application/x-subrip", "file:///data/Movies/abc.srt"), r.urls.single())
    }

    @Test fun `stream khop voi url - cung index, la sub text ngoai`() {
        val r = offlineSubtitleFor("/x.srt", fileUsable = true)
        val s = r.streams.single()
        assertEquals(r.urls.single().first, s.index)
        assertEquals("Subtitle", s.type)
        assertEquals("subrip", s.codec)
        assertTrue(s.isExternal)
        assertTrue(!s.displayTitle.isNullOrBlank())
    }

    @Test fun `khong co duong dan thi khong co sub va index am`() {
        val r = offlineSubtitleFor(null, fileUsable = true)
        assertEquals(-1, r.defaultIndex)
        assertTrue(r.streams.isEmpty())
        assertTrue(r.urls.isEmpty())
    }

    @Test fun `file hong hoac thieu thi KHONG de nghi track hong`() {
        // Tải sub thất bại im lặng từng để lại đường dẫn trỏ vào file không tồn tại/rỗng
        val r = offlineSubtitleFor("/data/Movies/abc.srt", fileUsable = false)
        assertEquals(-1, r.defaultIndex)
        assertTrue(r.streams.isEmpty())
        assertTrue(r.urls.isEmpty())
    }
}
