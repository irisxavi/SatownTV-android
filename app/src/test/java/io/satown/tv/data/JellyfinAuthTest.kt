package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JellyfinAuthTest {
    @Test fun `dang nhap - co DeviceId, khong co Token`() {
        val h = jellyfinAuthHeader("dev1")
        assertTrue(h.startsWith("MediaBrowser Client="))
        assertTrue("DeviceId=\"dev1\"" in h)
        assertFalse("Token=" in h)
    }

    @Test fun `da dang nhap - kem Token`() =
        assertTrue(jellyfinAuthHeader("dev1", "abc").endsWith(", Token=\"abc\""))

    @Test fun `url cu doi sang ApiKey`() {
        assertEquals("http://s/Items/1/Download?ApiKey=t", modernizeAuthUrl("http://s/Items/1/Download?api_key=t"))
        assertEquals("http://s/v?a=1&ApiKey=t", modernizeAuthUrl("http://s/v?a=1&api_key=t"))
    }

    @Test
    fun `tai tiep dung token hien tai, khong gui token sang server khac`() {
        assertEquals("http://s/Items/1/Download?ApiKey=new", withFreshToken("http://s/Items/1/Download?ApiKey=old", "http://s", "new"))
        assertEquals("http://s2/x?ApiKey=old", withFreshToken("http://s2/x?ApiKey=old", "http://s", "new"))
        assertEquals("http://s/x?ApiKey=old", withFreshToken("http://s/x?ApiKey=old", "http://s", ""))
    }
}
