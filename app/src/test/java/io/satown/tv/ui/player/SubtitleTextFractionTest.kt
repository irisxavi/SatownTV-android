package io.satown.tv.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleTextFractionTest {
    @Test fun landscapeUnchanged() = assertEquals(0.05f, subtitleTextFraction(0.05f, 2400, 1080), 1e-6f)

    @Test fun portraitSamePixelSizeAsLandscape() =
        assertEquals(0.05f * 1080, subtitleTextFraction(0.05f, 1080, 2400) * 2400, 0.01f)

    @Test fun unmeasuredKeepsBase() = assertEquals(0.05f, subtitleTextFraction(0.05f, 0, 0), 1e-6f)
}
