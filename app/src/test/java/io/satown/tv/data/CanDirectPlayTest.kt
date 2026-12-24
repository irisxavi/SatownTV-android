package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Direct-play là ĐƯỜNG ƯU TIÊN của app: chỉ nó bảo đảm timeline video khớp SRT (xem chương
 * "Vì sao sub lệch" trong CLAUDE.md). Mỗi ca dưới đây bám đúng một cái bẫy đã ghi ở đó — sửa
 * `canDirectPlay` mà làm đỏ một ca là đang làm sống lại một bug đã tốn nhiều phiên để truy nguyên.
 */
class CanDirectPlayTest {

    private fun check(
        video: String? = "h264",
        audio: List<String?> = listOf("aac"),
        container: String? = "mp4",
        bitrate: Long? = 5_000_000L,
        reqIdx: Int? = null,
        reqCodec: String? = null,
    ) = canDirectPlay(video, audio, container, bitrate, reqIdx, reqCodec)

    // ── Bẫy số 1: container trả về dạng danh sách format của ffprobe ────────────────────
    // Đây là GỐC RỄ chuỗi lỗi "sub lệch" kéo dài: so nguyên cụm làm 100% file mp4 bị chặn
    // direct-play trong im lặng → luôn transcode → lệch sub.

    @Test
    fun `mp4 tra ve ca danh sach ffprobe van phai direct-play duoc`() {
        assertTrue(check(container = "mov,mp4,m4a,3gp,3g2,mj2"))
    }

    @Test
    fun `mkv tra ve ten don van direct-play duoc`() {
        assertTrue(check(container = "mkv"))
    }

    @Test
    fun `danh sach co khoang trang thua van tach dung`() {
        assertTrue(check(container = "mov, mp4 , m4a"))
    }

    @Test
    fun `container chu HOA van nhan`() {
        assertTrue(check(container = "MKV"))
    }

    // ── Container CỐ Ý bị loại ──────────────────────────────────────────────────────────
    // ts/m2ts/avi không có bảng index → ExoPlayer dò nhị phân, vị trí báo về là ƯỚC LƯỢNG.
    // Thà transcode còn hơn direct-play mà sub trôi.

    @Test
    fun `ts bi loai co y`() = assertFalse(check(container = "mpegts"))

    @Test
    fun `avi bi loai co y`() = assertFalse(check(container = "avi"))

    @Test
    fun `container rong hoac null thi khong direct-play`() {
        assertFalse(check(container = null))
        assertFalse(check(container = ""))
        assertFalse(check(container = " , , "))
    }

    // ── Audio: codec vòm giải mã bằng FFmpeg trong app ──────────────────────────────────

    @Test
    fun `dts va truehd direct-play nho FFmpeg`() {
        listOf("dts", "truehd", "ac3", "eac3").forEach { assertTrue(it, check(audio = listOf(it))) }
    }

    @Test
    fun `codec audio la thi transcode, nhung chi can MOT track giai ma duoc la du`() {
        assertFalse(check(audio = listOf("wmav2")))
        assertTrue(check(audio = listOf("wmav2", "aac")))
    }

    @Test
    fun `khong co track audio nao thi khong direct-play`() {
        assertFalse(check(audio = emptyList()))
    }

    // ── Video codec ─────────────────────────────────────────────────────────────────────

    @Test
    fun `cac codec video duoc ho tro`() {
        listOf("h264", "avc", "hevc", "h265", "av1", "vp8", "vp9", "mpeg4", "mp4v")
            .forEach { assertTrue("codec $it phai duoc phep", check(video = it)) }
    }

    @Test
    fun `codec video la vi du mpeg2 thi khong direct-play`() {
        assertFalse(check(video = "mpeg2video"))
    }

    @Test
    fun `video codec null thi khong direct-play`() = assertFalse(check(video = null))

    // ── Bitrate: chặn 60Mbps chỉ để tránh nghẽn mạng, không phải giới hạn giải mã ────────

    @Test
    fun `duoi 60Mbps thi cho`() = assertTrue(check(bitrate = 59_999_999L))

    @Test
    fun `dung 60Mbps tro len thi chan`() {
        assertFalse(check(bitrate = 60_000_000L))
        assertFalse(check(bitrate = 80_000_000L))
    }

    @Test
    fun `bitrate null coi nhu 0 va van cho`() = assertTrue(check(bitrate = null))

    // ── Đổi audio track KHÔNG còn tự động ép transcode ──────────────────────────────────
    // Trước đây chỉ cần audioStreamIndex != null là transcode → đổi audio rồi đổi VỀ LẠI track
    // mặc định vẫn kẹt ở transcode, sub lệch lại từ đó.

    @Test
    fun `doi sang track audio giai ma duoc thi VAN direct-play`() {
        assertTrue(check(audio = listOf("aac", "ac3"), reqIdx = 2, reqCodec = "ac3"))
    }

    @Test
    fun `doi sang track khong giai ma duoc thi phai transcode`() {
        assertFalse(check(audio = listOf("aac", "wmav2"), reqIdx = 2, reqCodec = "wmav2"))
    }

    @Test
    fun `yeu cau track khong ton tai thi khong direct-play`() {
        // requestedAudioCodec = null nghĩa là không tìm thấy stream đó
        assertFalse(check(reqIdx = 99, reqCodec = null))
    }

    // ── Trường hợp bình thường ──────────────────────────────────────────────────────────

    @Test
    fun `mp4 h264 aac binh thuong thi direct-play`() = assertTrue(check())

    // ── SurroundMode.AAC: máy yếu → nhờ server chuyển mã ────────────────────────────────

    @Test
    fun `avoidSurroundAudio loai moi codec vom khoi direct-play`() {
        assertFalse(canDirectPlay("h264", listOf("dts"), "mkv", 5_000_000L, avoidSurroundAudio = true))
        assertFalse(canDirectPlay("h264", listOf("truehd"), "mkv", 5_000_000L, avoidSurroundAudio = true))
        assertFalse(canDirectPlay("h264", listOf("eac3"), "mkv", 5_000_000L, avoidSurroundAudio = true))
        assertFalse(canDirectPlay("h264", listOf("ac3"), "mkv", 5_000_000L, avoidSurroundAudio = true))
    }

    @Test
    fun `avoidSurroundAudio doi moi track deu on - file co ca AAC va eac3 van transcode`() {
        assertFalse(canDirectPlay("h264", listOf("aac", "eac3"), "mkv", 5_000_000L, avoidSurroundAudio = true))
        assertTrue(canDirectPlay("h264", listOf("aac", "aac"), "mkv", 5_000_000L, avoidSurroundAudio = true))
    }

    @Test
    fun `mac dinh van direct-play eac3 nhu cu`() {
        assertTrue(canDirectPlay("h264", listOf("eac3"), "mkv", 5_000_000L))
    }

    @Test
    fun `nguoi da bat tuy chon cu duoc chuyen sang app tu giai ma`() {
        assertEquals(SurroundMode.APP, surroundModeOf(null, true))
        assertEquals(SurroundMode.PASSTHROUGH, surroundModeOf(null, false))
        assertEquals(SurroundMode.AAC, surroundModeOf("AAC", true))
    }
}
