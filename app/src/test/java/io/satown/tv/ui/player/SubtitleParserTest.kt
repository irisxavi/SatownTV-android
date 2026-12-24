package io.satown.tv.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `parseSrt` là bản DÙNG CHUNG cho cả hai flavor (trước đây chép tay hai nơi).
 * Quy tắc quan trọng: GIỮ thẻ `<i>`/`<b>` để render nghiêng/đậm qua HtmlCompat, STRIP mọi thẻ khác.
 */
class SubtitleParserTest {

    private val basic = """
        1
        00:00:01,000 --> 00:00:03,500
        Xin chào

        2
        00:01:02,250 --> 00:01:04,000
        Dòng một
        Dòng hai
    """.trimIndent()

    @Test fun `parse hai cue co ban`() {
        val cues = parseSrt(basic)
        assertEquals(2, cues.size)
        assertEquals(1_000L, cues[0].startMs)
        assertEquals(3_500L, cues[0].endMs)
        assertEquals("Xin chào", cues[0].text)
    }

    @Test fun `gio phut giay mili duoc quy doi dung`() {
        val cues = parseSrt(basic)
        assertEquals(62_250L, cues[1].startMs)   // 1p02,250s
        assertEquals(64_000L, cues[1].endMs)
    }

    @Test fun `giu nguyen xuong dong trong mot cue`() {
        assertEquals("Dòng một\nDòng hai", parseSrt(basic)[1].text)
    }

    @Test fun `giu the i va b`() {
        val srt = "1\n00:00:01,000 --> 00:00:02,000\n<i>nghiêng</i> và <b>đậm</b>"
        assertEquals("<i>nghiêng</i> và <b>đậm</b>", parseSrt(srt)[0].text)
    }

    @Test fun `strip cac the khac`() {
        val srt = "1\n00:00:01,000 --> 00:00:02,000\n<font color=\"red\">đỏ</font> <u>gạch</u>"
        assertEquals("đỏ gạch", parseSrt(srt)[0].text)
    }

    @Test fun `doc duoc file dung CRLF`() {
        val srt = "1\r\n00:00:01,000 --> 00:00:02,000\r\nxin chào\r\n\r\n2\r\n00:00:03,000 --> 00:00:04,000\r\ntạm biệt"
        val cues = parseSrt(srt)
        assertEquals(2, cues.size)
        assertEquals("xin chào", cues[0].text)
    }

    @Test fun `bo qua cue rong`() {
        val srt = "1\n00:00:01,000 --> 00:00:02,000\n\n\n2\n00:00:03,000 --> 00:00:04,000\ncó chữ"
        val cues = parseSrt(srt)
        assertEquals(1, cues.size)
        assertEquals("có chữ", cues[0].text)
    }

    @Test fun `khoi khong co mui ten thi bo qua, khong vo`() {
        val cues = parseSrt("rác\n\n1\n00:00:01,000 --> 00:00:02,000\nok")
        assertEquals(1, cues.size)
    }

    @Test fun `chuoi rong tra ve danh sach rong`() {
        assertTrue(parseSrt("").isEmpty())
        assertTrue(parseSrt("   \n\n  ").isEmpty())
    }

    @Test fun `moc thoi gian hong khong lam vo, tra ve 0`() {
        val cues = parseSrt("1\nxx:yy:zz,www --> aa:bb:cc,ddd\ntext")
        assertEquals(1, cues.size)
        assertEquals(0L, cues[0].startMs)
    }

    @Test fun `bo phan duoi dang HH MM SS phay mili lan dau va cuoi deu doc duoc`() {
        val cues = parseSrt("1\n01:00:00,000 --> 01:00:01,000\nx")
        assertEquals(3_600_000L, cues[0].startMs)
    }

    // ── cueTextAt ───────────────────────────────────────────────────────────────────────

    private val cues = listOf(SubCue(1_000, 3_000, "A"), SubCue(5_000, 7_000, "B"))

    @Test fun `cueTextAt tra ve cue dang hieu luc`() {
        assertEquals("A", cueTextAt(cues, 2_000))
        assertEquals("B", cueTextAt(cues, 6_000))
    }

    @Test fun `cueTextAt bao gom ca hai bien`() {
        assertEquals("A", cueTextAt(cues, 1_000))
        assertEquals("A", cueTextAt(cues, 3_000))
    }

    @Test fun `cueTextAt ngoai khoang tra ve rong`() {
        assertEquals("", cueTextAt(cues, 4_000))
        assertEquals("", cueTextAt(cues, 0))
        assertEquals("", cueTextAt(cues, 99_000))
    }

    @Test fun `cueTextAt tren danh sach rong`() = assertEquals("", cueTextAt(emptyList(), 1_000))

    // ── fmtMs ───────────────────────────────────────────────────────────────────────────

    @Test fun `fmtMs duoi mot gio`() {
        assertEquals("0:00", fmtMs(0))
        assertEquals("0:05", fmtMs(5_000))
        assertEquals("1:02", fmtMs(62_000))
        assertEquals("59:59", fmtMs(3_599_000))
    }

    @Test fun `fmtMs tu mot gio tro len`() {
        assertEquals("1:00:00", fmtMs(3_600_000))
        assertEquals("2:03:04", fmtMs(7_384_000))
    }

    @Test fun `fmtMs voi gia tri am hoac 0`() {
        assertEquals("0:00", fmtMs(-1))
        assertEquals("0:00", fmtMs(0))
    }
}
