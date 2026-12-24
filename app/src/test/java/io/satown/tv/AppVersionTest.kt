package io.satown.tv

import org.junit.Assert.assertEquals
import org.junit.Test

/** Chuỗi version hiện trong app — người dùng dựa vào nó để biết máy đang chạy bản nào. */
class AppVersionTest {
    @Test fun `ban sach co ma commit`() =
        assertEquals("v1.0.0 (100) · 5521da5", formatVersionLabel("1.0.0", 100, "5521da5", dirty = false))

    @Test fun `build tu code chua commit thi them hau to dirty`() =
        assertEquals("v1.0.0 (100) · 5521da5-dirty", formatVersionLabel("1.0.0", 100, "5521da5", dirty = true))

    @Test fun `khong co git thi van ra chuoi hop le`() =
        assertEquals("v1.0.0 (100) · nogit", formatVersionLabel("1.0.0", 100, "nogit", dirty = false))
}
