package io.satown.tv.ui

import io.satown.tv.data.Movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeriesProgressTest {
    private fun ep(n: Int, played: Boolean = false, progress: Float? = null) = Movie(
        id = "e$n", title = "Tập $n", subtitle = "", description = "", posterUrl = "", backdropUrl = "",
        type = "Episode", episodeNumber = n, isPlayed = played, progress = progress,
    )

    @Test fun `chua xem gi thi null`() = assertNull(nextEpisodeToWatch(listOf(ep(1), ep(2))))

    @Test fun `xem het tap 1 thi sang tap 2`() =
        assertEquals("e2", nextEpisodeToWatch(listOf(ep(1, played = true), ep(2), ep(3)))!!.id)

    @Test fun `tap dang do thi xem tiep chinh no`() =
        assertEquals("e2", nextEpisodeToWatch(listOf(ep(1, played = true), ep(2, progress = 0.4f), ep(3)))!!.id)

    @Test fun `xem nhay coc thi theo tap cuoi khong keo nguoc`() =
        assertEquals("e4", nextEpisodeToWatch(listOf(ep(1, played = true), ep(2), ep(3, played = true), ep(4)))!!.id)

    @Test fun `xem het mua thi null`() =
        assertNull(nextEpisodeToWatch(listOf(ep(1, played = true), ep(2, played = true))))

    @Test fun `danh sach rong thi null`() = assertNull(nextEpisodeToWatch(emptyList()))
}
