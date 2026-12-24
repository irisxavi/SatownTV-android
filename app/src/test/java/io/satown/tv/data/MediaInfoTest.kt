package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaSource
import io.satown.tv.data.jellyfin.MediaStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaInfoTest {
    private fun audio(codec: String, ch: Int?, lang: String? = null, profile: String? = null, default: Boolean = false) =
        MediaStream(type = "Audio", codec = codec, channels = ch, language = lang, profile = profile, isDefault = default)

    @Test fun `phim 4K man anh rong khong bi nham thanh 1440p`() {
        assertEquals("4K", resolutionLabel(3840, 1600))
        assertEquals("1080p", resolutionLabel(1920, 800))
        assertEquals("1080p", resolutionLabel(1440, 1080))
        assertEquals("720p", resolutionLabel(1280, 536))
        assertEquals("SD", resolutionLabel(720, 480))
        assertNull(resolutionLabel(null, null))
    }

    @Test fun `day du thong tin`() {
        val info = mediaInfoOf(
            MediaSource(
                bitrate = 18_400_000, size = 21_000_000_000,
                mediaStreams = listOf(
                    MediaStream(type = "Video", codec = "hevc", width = 3840, height = 1600, bitDepth = 10,
                        videoRangeType = "DOVIWithHDR10", averageFrameRate = 23.976f),
                    audio("aac", 2, "vie"),
                    audio("eac3", 6, "eng", "Dolby Digital Plus + Dolby Atmos", default = true),
                ),
            ),
        )!!
        assertEquals(listOf("4K", "Dolby Vision", "Dolby Digital+ Atmos 5.1"), info.badges)
        assertEquals("3840×1600 · HEVC 10-bit · Dolby Vision · 23.976 fps · 18.4 Mbps · 21 GB", info.video)
        assertEquals("Tiếng Việt AAC 2.0, Tiếng Anh Dolby Digital+ Atmos 5.1", info.audio)
    }

    @Test fun `ho DTS phan biet bang profile`() {
        assertEquals(listOf("DTS-HD MA 7.1"), mediaBadges(listOf(audio("dts", 8, profile = "DTS-HD MA"))))
        assertEquals(listOf("DTS 5.1"), mediaBadges(listOf(audio("dts", 6))))
    }

    @Test fun `nhieu track thi gop, track trung chi hien mot lan`() {
        val s = listOf("eng", "eng", "vie", "fre", "ger", "jpn").map { audio("ac3", 6, it) }
        val line = mediaInfoOf(MediaSource(mediaStreams = s))!!.audio!!
        assertEquals("Tiếng Anh Dolby Digital 5.1, Tiếng Việt Dolby Digital 5.1, Tiếng Pháp Dolby Digital 5.1 +2", line)
    }

    @Test fun `thieu du lieu thi bo qua chu khong doan`() {
        assertNull(mediaInfoOf(null))
        assertNull(mediaInfoOf(MediaSource()))
        val info = mediaInfoOf(MediaSource(mediaStreams = listOf(MediaStream(type = "Video", codec = "h264", videoRangeType = "SDR"))))!!
        assertEquals(emptyList<String>(), info.badges)
        assertEquals("H.264", info.video)
        assertNull(info.audio)
    }
}
