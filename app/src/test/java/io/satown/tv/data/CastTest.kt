package io.satown.tv.data

import io.satown.tv.data.jellyfin.PersonDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * `castWithOtherFilms` quyết định diễn viên nào được hiện trong cửa sổ chi tiết phim.
 *
 * Vì sao lọc ">= 2 phim": bấm vào một diễn viên chỉ đóng đúng phim đang xem thì màn kết quả chỉ
 * ra lại chính phim đó — ngõ cụt. Đo trên server thật 2026-09-19: chỉ 21% diễn viên có >= 2 phim
 * trong thư viện, nhưng 93,5% phim có ít nhất một người như vậy (trung vị 7 người/phim).
 * Số phim lấy từ `ItemCounts` của server, đã đối chứng 40/40 khớp với query `PersonIds`.
 */
class CastTest {

    private fun p(id: String, type: String = "Actor", role: String? = "Vai $id", tag: String? = "t$id") =
        PersonDto(id = id, name = "Ten $id", role = role, type = type, imageTag = tag)

    private fun build(people: List<PersonDto>, counts: Map<String, Int>) =
        castWithOtherFilms(people, counts, serverUrl = "https://s.tld", token = "TK")

    @Test fun `chi giu dien vien co tu 2 phim tro len`() =
        assertEquals(listOf("a"), build(listOf(p("a"), p("b")), mapOf("a" to 2, "b" to 1)).map { it.id })

    @Test fun `thieu so dem thi coi nhu 0 va bo`() =
        assertEquals(emptyList<String>(), build(listOf(p("a")), emptyMap()).map { it.id })

    @Test fun `bo nguoi khong phai Actor`() =
        assertEquals(listOf("a"), build(listOf(p("d", type = "Director"), p("a")), mapOf("a" to 5, "d" to 9)).map { it.id })

    @Test fun `giu thu tu goc cua server - thu tu ghi danh`() =
        assertEquals(listOf("c", "a", "b"),
            build(listOf(p("c"), p("a"), p("b")), mapOf("a" to 2, "b" to 3, "c" to 4)).map { it.id })

    @Test fun `bo trung id - nguoi dong 2 vai`() =
        assertEquals(listOf("a"), build(listOf(p("a"), p("a", role = "Vai khac")), mapOf("a" to 3)).map { it.id })

    @Test fun `co anh thi dung url anh cua chinh nguoi do`() =
        assertEquals("https://s.tld/Items/a/Images/Primary?fillWidth=160&quality=85&tag=ta&ApiKey=TK",
            build(listOf(p("a")), mapOf("a" to 2)).single().imageUrl)

    @Test fun `khong co anh thi imageUrl null - UI ve avatar chu cai`() =
        assertNull(build(listOf(p("a", tag = null)), mapOf("a" to 2)).single().imageUrl)

    @Test fun `vai rong thi role null`() =
        assertNull(build(listOf(p("a", role = "  ")), mapOf("a" to 2)).single().role)
}
