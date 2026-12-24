package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hero từng chỉ xoay quanh 6 phim: `getSuggestions` giới hạn Limit=6 và `getHeroItems` return
 * ngay khi có >=5 → kho chỉ có 6, lần nào cũng đúng ngần ấy phim chỉ khác thứ tự.
 *
 * `pickHeroItems` xáo trộn nên không thể so kết quả cố định — các ca dưới kiểm TÍNH CHẤT phải
 * đúng với mọi lần xáo.
 */
class PickHeroItemsTest {

    private fun movie(id: String, played: Boolean = false) = Movie(
        id = id, title = id, subtitle = "", description = "",
        posterUrl = "", backdropUrl = "", isPlayed = played,
    )

    @Test fun `tron ca hai nguon chu khong chi lay suggestions`() {
        val s = (1..3).map { movie("s$it") }
        val r = (1..3).map { movie("r$it") }
        // Lặp nhiều lần vì có xáo trộn: phải có lần lấy được item từ randomPool
        val seen = (1..50).flatMap { pickHeroItems(s, r, 5) }.map { it.id }.toSet()
        assertTrue("phai co item tu randomPool", seen.any { it.startsWith("r") })
        assertTrue("phai co item tu suggestions", seen.any { it.startsWith("s") })
    }

    @Test fun `khong bao gio tra qua count`() {
        val pool = (1..40).map { movie("m$it") }
        assertEquals(5, pickHeroItems(pool, emptyList()).size)
        assertEquals(3, pickHeroItems(pool, emptyList(), 3).size)
    }

    @Test fun `khong trung id giua hai nguon`() {
        val shared = movie("dup")
        val out = pickHeroItems(listOf(shared, movie("a")), listOf(shared, movie("b")), 10)
        assertEquals(out.map { it.id }.distinct().size, out.size)
        assertEquals(3, out.size)   // dup, a, b
    }

    @Test fun `uu tien phim CHUA xem`() {
        val watched = (1..10).map { movie("w$it", played = true) }
        val fresh = (1..5).map { movie("f$it", played = false) }
        repeat(30) {
            val out = pickHeroItems(watched, fresh, 5)
            assertTrue("du 5 phim chua xem thi khong duoc chen phim da xem",
                out.none { it.isPlayed })
        }
    }

    @Test fun `khong du phim chua xem thi bu bang phim da xem`() {
        val watched = (1..10).map { movie("w$it", played = true) }
        val fresh = listOf(movie("f1"))
        val out = pickHeroItems(watched, fresh, 5)
        assertEquals(5, out.size)
        assertTrue("phim chua xem phai co mat", out.any { it.id == "f1" })
    }

    @Test fun `kho nho hon count thi tra het, khong loi`() {
        val out = pickHeroItems(listOf(movie("a"), movie("b")), emptyList(), 5)
        assertEquals(2, out.size)
    }

    @Test fun `hai nguon rong tra ve rong`() {
        assertTrue(pickHeroItems(emptyList(), emptyList()).isEmpty())
    }

    @Test fun `moi item deu den tu pool dau vao`() {
        val s = (1..5).map { movie("s$it") }
        val r = (1..5).map { movie("r$it") }
        val ids = (s + r).map { it.id }.toSet()
        repeat(20) {
            assertTrue(pickHeroItems(s, r, 5).all { it.id in ids })
        }
    }

    @Test fun `co xao tron that - nhieu lan goi khong ra cung mot ket qua`() {
        val pool = (1..24).map { movie("m$it") }
        val results = (1..30).map { pickHeroItems(pool, emptyList(), 5).map { m -> m.id } }.toSet()
        assertTrue("30 lan goi tren kho 24 phim ma chi ra 1 ket qua => khong xao tron", results.size > 1)
    }
}
