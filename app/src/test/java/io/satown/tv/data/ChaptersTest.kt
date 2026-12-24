package io.satown.tv.data

import io.satown.tv.data.jellyfin.ChapterDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * `chaptersFrom` đổi ticks→ms và dựng URL ảnh chương.
 *
 * Vì sao phải test: URL ảnh là `/Images/Chapter/{index}` với index tính theo MẢNG GỐC.
 * Nếu lọc chương rồi đánh index lại thì ảnh hiện SAI CẢNH — sai âm thầm, nhìn app vẫn
 * chạy bình thường, không có lỗi nào báo ra.
 */
class ChaptersTest {

    private fun dto(sec: Long, tag: String? = "tag") =
        ChapterDto(name = "Chapter", startTicks = sec * 10_000_000L, imageTag = tag)

    private fun build(dtos: List<ChapterDto>) =
        chaptersFrom(dtos, itemId = "IT1", serverUrl = "https://s.tld", token = "TK")

    @Test fun `ticks doi sang ms`() =
        assertEquals(listOf(0L, 218_000L), build(listOf(dto(0), dto(218))).map { it.startMs })

    @Test fun `index giu theo mang goc sau khi loc trung moc`() {
        // phần tử thứ 2 trùng mốc với thứ 1 → bị loại; chương 300s vẫn phải giữ index 2
        val out = build(listOf(dto(0), dto(0), dto(300)))
        assertEquals(listOf(0, 2), out.map { it.index })
    }

    @Test fun `url anh dung index goc`() =
        assertEquals(
            "https://s.tld/Items/IT1/Images/Chapter/2?maxWidth=320&quality=80&ApiKey=TK",
            build(listOf(dto(0), dto(0), dto(300)))[1].imageUrl,
        )

    @Test fun `khong co ImageTag thi imageUrl null nhung van giu chuong`() {
        val out = build(listOf(dto(0, tag = null)))
        assertEquals(1, out.size)
        assertNull(out[0].imageUrl)
    }

    @Test fun `danh sach rong tra ve rong`() =
        assertEquals(emptyList<Chapter>(), build(emptyList()))

    private val ch = listOf(
        Chapter(index = 0, startMs = 0L, imageUrl = null),
        Chapter(index = 1, startMs = 60_000L, imageUrl = null),
        Chapter(index = 2, startMs = 120_000L, imageUrl = null),
    )

    @Test fun `giua chuong tra ve chuong dang phat`() =
        assertEquals(1, currentChapterAt(ch, 90_000L)?.index)

    @Test fun `dung moc chuyen tra ve chuong moi`() =
        assertEquals(1, currentChapterAt(ch, 60_000L)?.index)

    @Test fun `sau chuong cuoi van la chuong cuoi`() =
        assertEquals(2, currentChapterAt(ch, 999_000L)?.index)

    @Test fun `vi tri 0 tra ve chuong dau`() =
        assertEquals(0, currentChapterAt(ch, 0L)?.index)

    @Test fun `danh sach rong tra ve null`() =
        assertNull(currentChapterAt(emptyList(), 5_000L))

    @Test fun `vi tri truoc chuong dau tra ve null`() =
        assertNull(currentChapterAt(listOf(Chapter(0, 10_000L, null)), 5_000L))
}
