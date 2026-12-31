package io.satown.tv.ui

import io.satown.tv.data.Movie
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.data.jellyfin.TrailerDto
import io.satown.tv.data.mediaInfoOf
import io.satown.tv.data.remoteTrailersOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DetailFormatTest {
    private fun movie(min: Int? = 60, progress: Float? = null, played: Boolean = false, ep: Int? = null, name: String? = null) = Movie(
        id = "1", title = "Phim - Tập 3", subtitle = "", description = "", posterUrl = "", backdropUrl = "",
        runtimeMinutes = min, progress = progress, isPlayed = played, episodeNumber = ep, seasonNumber = ep?.let { 1 }, episodeName = name,
    )

    @Test fun `thoi luong`() {
        assertEquals("49 phút", durationLabel(49))
        assertEquals("2 giờ", durationLabel(120))
        assertEquals("2 giờ 5 phút", durationLabel(125))
    }

    @Test fun `dang xem do thi hien thoi gian con lai, khong bao gio con 0 phut`() {
        assertEquals("còn 45 phút", timeLabel(movie(progress = 0.25f)))
        assertEquals("còn 1 phút", timeLabel(movie(progress = 0.999f)))
        assertEquals("1 giờ", timeLabel(movie()))
        assertEquals("1 giờ", timeLabel(movie(progress = 1f, played = true)))
        assertNull(timeLabel(movie(min = null)))
    }

    @Test fun `chu tren nut phat`() {
        assertEquals("Phát", playLabel(movie(), isEpisode = false))
        assertEquals("còn 30 phút", playLabel(movie(progress = 0.5f), isEpisode = false))
        assertEquals("Phát Tập 3", playLabel(movie(ep = 3), isEpisode = true))
        assertEquals("Tập 3 · còn 30 phút", playLabel(movie(progress = 0.5f, ep = 3), isEpisode = true))
        assertEquals("Xem tiếp", playLabel(movie(min = null, progress = 0.5f), isEpisode = false))
    }

    @Test fun `tieu de tap`() {
        assertEquals("M1, T3 · Hậu Quả", episodeHeading(movie(ep = 3, name = "Hậu Quả")))
        assertEquals("M1, T3", episodeHeading(movie(ep = 3)))
    }

    @Test fun `trailer chi nhan http va khong trung`() {
        val r = remoteTrailersOf(listOf(
            TrailerDto("https://a.example/1", "Mùa 1"), TrailerDto("https://a.example/1", "Lặp"),
            TrailerDto("intent://x", "Xấu"), TrailerDto("file:///sdcard/x", null), TrailerDto(null, "Rỗng"), TrailerDto("http://b.example", " "),
        ))
        assertEquals(listOf("Mùa 1", "Trailer"), r.map { it.title })
    }

    @Test fun `phu de SDH va ngon ngu day du`() {
        val info = mediaInfoOf(listOf(
            MediaStream(type = "Subtitle", language = "vie"),
            MediaStream(type = "Subtitle", language = "eng", isHearingImpaired = true),
            MediaStream(type = "Audio", codec = "aac", channels = 2, language = "eng"),
        ))!!
        assertEquals(listOf("Tiếng Việt", "Tiếng Anh (SDH)"), info.subtitles)
        assertEquals(listOf("CC", "SDH"), info.captionBadges)
        assertEquals(listOf("Tiếng Anh AAC 2.0"), info.audioTracks)
    }
}
