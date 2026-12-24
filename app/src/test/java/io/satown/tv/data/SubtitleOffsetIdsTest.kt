package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * `nextOffsetIds` giữ danh sách phim ĐANG có offset riêng, dùng để xoá bớt khi quá nhiều.
 *
 * Vì sao cần: offset sub giờ lưu RIÊNG từng phim (`timing_offset_<itemId>`). Không giới hạn thì
 * SharedPreferences phình mãi theo số phim từng chỉnh. Danh sách xếp theo lần chỉnh gần nhất ở
 * CUỐI, nên khi vượt trần thì phim lâu không đụng tới bị loại trước.
 */
class SubtitleOffsetIdsTest {

    @Test fun `them id moi vao cuoi`() =
        assertEquals(listOf("a", "b"), nextOffsetIds(listOf("a"), "b", keep = true, cap = 10))

    @Test fun `chinh lai phim cu thi day xuong cuoi, khong trung lap`() =
        assertEquals(listOf("b", "c", "a"), nextOffsetIds(listOf("a", "b", "c"), "a", keep = true, cap = 10))

    @Test fun `vuot tran thi loai phim lau nhat`() =
        assertEquals(listOf("b", "c", "d"), nextOffsetIds(listOf("a", "b", "c"), "d", keep = true, cap = 3))

    @Test fun `dua offset ve 0 thi bo id khoi danh sach`() =
        assertEquals(listOf("a", "c"), nextOffsetIds(listOf("a", "b", "c"), "b", keep = false, cap = 10))

    @Test fun `bo id chua tung co cung khong sao`() =
        assertEquals(listOf("a"), nextOffsetIds(listOf("a"), "z", keep = false, cap = 10))

    @Test fun `danh sach rong`() =
        assertEquals(listOf("a"), nextOffsetIds(emptyList(), "a", keep = true, cap = 10))
}
