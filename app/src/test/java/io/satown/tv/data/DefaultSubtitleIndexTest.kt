package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaStream
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * `defaultSubtitleIndexFor` là NGUỒN SỰ THẬT DUY NHẤT cho việc chọn sub mặc định — cả
 * `resolvePlayInfo` lẫn `HomeViewModel.defaultSubStream` đều gọi nó.
 *
 * Vì sao phải test: cache key warm sub là `sub_<itemId>_<streamIndex>`. Nếu hàm này đổi hành vi
 * mà một trong hai đường gọi không đổi theo, warm sẽ tải sub A còn lúc phát đi tìm sub B →
 * cache miss ÂM THẦM → sub lại trễ đúng như bug cũ, không có thông báo lỗi nào.
 */
class DefaultSubtitleIndexTest {

    private fun sub(index: Int, lang: String?, isDefault: Boolean = false) =
        MediaStream(index = index, type = "Subtitle", codec = "subrip", language = lang, isDefault = isDefault)

    private val subs = listOf(
        sub(0, "eng"),
        sub(1, "vie"),
        sub(2, "jpn", isDefault = true),
    )

    @Test fun `pref vi chon track tieng Viet`() =
        assertEquals(1, defaultSubtitleIndexFor(subs, "vi"))

    @Test fun `pref en chon track tieng Anh`() =
        assertEquals(0, defaultSubtitleIndexFor(subs, "en"))

    @Test fun `pref auto chon track isDefault`() =
        assertEquals(2, defaultSubtitleIndexFor(subs, "auto"))

    @Test fun `pref off khong chon gi`() =
        assertEquals(-1, defaultSubtitleIndexFor(subs, "off"))

    @Test fun `danh sach rong tra ve -1`() =
        assertEquals(-1, defaultSubtitleIndexFor(emptyList(), "vi"))

    @Test fun `khong co ngon ngu mong muon thi rot ve isDefault`() {
        val only = listOf(sub(0, "fra"), sub(1, "deu", isDefault = true))
        assertEquals(1, defaultSubtitleIndexFor(only, "vi"))
    }

    @Test fun `khong co ngon ngu mong muon va khong co isDefault thi -1`() {
        val only = listOf(sub(0, "fra"), sub(1, "deu"))
        assertEquals(-1, defaultSubtitleIndexFor(only, "vi"))
    }

    @Test fun `auto ma khong track nao isDefault thi -1`() {
        val only = listOf(sub(0, "vie"), sub(1, "eng"))
        assertEquals(-1, defaultSubtitleIndexFor(only, "auto"))
    }

    @Test fun `nhan moi bien the ma ngon ngu Viet`() {
        listOf("vi", "vie", "viet", "vietnamese", "VIE", "Vietnamese").forEach { code ->
            assertEquals("ma '$code' phai duoc nhan", 0, defaultSubtitleIndexFor(listOf(sub(0, code)), "vi"))
        }
    }

    @Test fun `nhan moi bien the ma ngon ngu Anh`() {
        listOf("en", "eng", "english", "ENG").forEach { code ->
            assertEquals("ma '$code' phai duoc nhan", 0, defaultSubtitleIndexFor(listOf(sub(0, code)), "en"))
        }
    }

    @Test fun `language null khong lam vo`() {
        val only = listOf(sub(0, null), sub(1, "vie"))
        assertEquals(1, defaultSubtitleIndexFor(only, "vi"))
    }

    @Test fun `tra ve VI TRI trong list chu khong phai streamIndex`() {
        // stream index nhay coc (2, 5, 9) — ket qua phai la 1, khong phai 5
        val gaps = listOf(sub(2, "eng"), sub(5, "vie"), sub(9, "jpn"))
        assertEquals(1, defaultSubtitleIndexFor(gaps, "vi"))
    }

    @Test fun `pref la ma la thi coi nhu vi (nhanh else)`() =
        assertEquals(1, defaultSubtitleIndexFor(subs, "khong-ton-tai"))
}
