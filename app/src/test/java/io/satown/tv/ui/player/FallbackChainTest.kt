package io.satown.tv.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chuỗi hạ cấp khi decode lỗi: direct-play → transcode HLS → transcode ép H264 → hết.
 *
 * Vì sao quan trọng: URL direct-play (`stream?static=true`) KHÔNG có param `videoCodec`, nên
 * không thể suy ra fallback bằng string-replace. Trước đây thiếu đường lui thật nên phải bóp
 * điều kiện direct-play rất chặt → phần lớn file rơi vào transcode → lệch sub.
 */
class FallbackChainTest {

    private val directUrl = "http://s/Videos/abc/stream?static=true&mediaSourceId=x&api_key=k"
    private val transcodeUrl =
        "http://s/Videos/abc/master.m3u8?api_key=k&videoCodec=h264,hevc,mpeg4,av1&requireAvc=false&SegmentContainer=mp4"

    @Test fun `buoc 1 - direct-play lui ve transcode`() {
        assertEquals(transcodeUrl, nextFallbackUrl(directUrl, transcodeUrl))
    }

    @Test fun `buoc 2 - transcode lui ve ep H264`() {
        val next = nextFallbackUrl(transcodeUrl, transcodeUrl)!!
        assertTrue("phai ep videoCodec ve h264,mpeg4", "videoCodec=h264,mpeg4" in next)
        assertTrue("phai bat requireAvc", "requireAvc=true" in next)
    }

    @Test fun `buoc 3 - cam copy video va audio`() {
        val forced = nextFallbackUrl(transcodeUrl, transcodeUrl)!!
        val noCopy = nextFallbackUrl(forced, transcodeUrl)!!
        assertTrue("AllowVideoStreamCopy=false" in noCopy)
        assertTrue("AllowAudioStreamCopy=false" in noCopy)
    }

    @Test fun `buoc 4 - het duong lui`() {
        val noCopy = nextFallbackUrl(nextFallbackUrl(transcodeUrl, transcodeUrl)!!, transcodeUrl)!!
        assertNull(nextFallbackUrl(noCopy, transcodeUrl))
    }

    @Test fun `direct-play ma khong co transcodeUrl thi het duong lui`() {
        assertNull(nextFallbackUrl(directUrl, ""))
    }

    @Test fun `khong tu tro ve chinh minh`() {
        // Nếu transcodeUrl trùng URL đang phát thì không coi là bước lui (tránh reload vô hạn)
        assertNull(nextFallbackUrl(directUrl, directUrl))
    }

    @Test fun `url la nao khong khop thi tra null`() {
        assertNull(nextFallbackUrl("file:///storage/phim.mp4", transcodeUrl))
    }

    @Test fun `tap ma loi phuc hoi duoc dung nhu tai lieu`() {
        // 2000 fMP4 copy · 3001/3003 container · 4001-4004 decoder · 6001-6003 AudioSink
        listOf(2000, 3001, 3003, 4001, 4002, 4003, 4004, 6001, 6002, 6003)
            .forEach { assertTrue("$it phai nam trong tap", it in RECOVERABLE_PLAYBACK_ERRORS) }
    }

    @Test fun `loi khong lien quan thi khong phuc hoi`() {
        // 2001 = lỗi mạng, 1002 = behind live window — không phải lỗi decode, đừng hạ cấp
        listOf(1002, 2001, 2004, 5001).forEach {
            assertTrue("$it khong duoc nam trong tap", it !in RECOVERABLE_PLAYBACK_ERRORS)
        }
    }
}
