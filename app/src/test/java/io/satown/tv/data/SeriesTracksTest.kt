package io.satown.tv.data

import io.satown.tv.data.jellyfin.MediaStream
import org.junit.Assert.assertEquals
import org.junit.Test

class SeriesTracksTest {
    private fun s(index: Int, lang: String?, title: String? = lang, default: Boolean = false) =
        MediaStream(index = index, type = "Subtitle", language = lang, displayTitle = title, isDefault = default)

    @Test fun matchesByLanguageWhenIndexMoves() {
        val key = s(5, "vie", "Vietnamese - SUBRIP").trackKey()
        assertEquals(1, matchTrack(listOf(s(2, "eng"), s(9, "VIE", "Tiếng Việt")), key))
    }

    @Test fun exactTitleWinsAmongSameLanguage() {
        val key = s(0, "eng", "English SDH").trackKey()
        assertEquals(1, matchTrack(listOf(s(1, "eng", "English"), s(2, "eng", "English SDH")), key))
    }

    @Test fun noMatchDoesNotGuess() {
        assertEquals(-1, matchTrack(listOf(s(1, "eng")), TrackKey("vie", "x")))
        assertEquals(-1, matchTrack(listOf(s(1, null, "A")), TrackKey(null, "B")))
    }

    @Test fun seriesChoiceBeatsPreferredLanguage() {
        val subs = listOf(s(1, "vie"), s(2, "eng"))
        assertEquals(1, defaultSubtitleIndexFor(subs, "vi", SeriesTrackChoice(subtitle = TrackKey("eng", "eng"))))
        assertEquals(1, defaultSubtitleIndexFor(subs, "off", SeriesTrackChoice(subtitle = TrackKey("eng", "eng"))))
        assertEquals(-1, defaultSubtitleIndexFor(subs, "vi", SeriesTrackChoice(subtitleOff = true)))
    }

    @Test fun fallsBackWhenEpisodeLacksTrack() =
        assertEquals(0, defaultSubtitleIndexFor(listOf(s(1, "vie")), "vi", SeriesTrackChoice(subtitle = TrackKey("eng", "eng"))))

    @Test fun resumeRewindsFiveSecondsButNotBelowZero() {
        assertEquals(55_000L, resumePositionMs(60_000L * 10_000))
        assertEquals(0L, resumePositionMs(3_000L * 10_000))
        assertEquals(0L, resumePositionMs(null))
    }
}
