package io.satown.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    private fun release(tag: String, vararg assets: Pair<String, Long>): String {
        val a = assets.joinToString(",") {
            """{"name":"${it.first}","size":${it.second},"browser_download_url":"https://x/${it.first}"}"""
        }
        return """{"tag_name":"$tag","assets":[$a]}"""
    }

    @Test fun picksAssetForFlavor() {
        val json = release("v1.0.1-101", "SatownTV-mobile-1.0.1-101.apk" to 10L, "SatownTV-tv-1.0.1-101.apk" to 20L)
        val tv = parseLatestRelease(json, "tv")!!
        assertEquals(101, tv.versionCode); assertEquals("1.0.1", tv.versionName)
        assertEquals("https://x/SatownTV-tv-1.0.1-101.apk", tv.apkUrl); assertEquals(20L, tv.sizeBytes)
        assertEquals("https://x/SatownTV-mobile-1.0.1-101.apk", parseLatestRelease(json, "mobile")!!.apkUrl)
    }

    @Test fun nullWhenNoApkForFlavor() {
        assertNull(parseLatestRelease(release("v1.0.1-101", "SatownTV-tv-1.0.1-101.apk" to 1L), "mobile"))
    }

    @Test fun nullOnBadTagOrJson() {
        assertNull(parseLatestRelease(release("latest", "SatownTV-tv-x.apk" to 1L), "tv"))
        assertNull(parseLatestRelease("<html>", "tv"))
        assertNull(parseLatestRelease("""{"message":"Not Found"}""", "tv"))
    }

    @Test fun ignoresNonApkAssets() {
        assertNull(parseLatestRelease(release("v1.0.1-101", "SatownTV-tv-1.0.1-101.apk.sha256" to 1L), "tv"))
    }

    @Test fun newerOnlyWhenStrictlyGreater() {
        assertTrue(isNewerVersion(101, 100)); assertFalse(isNewerVersion(100, 100)); assertFalse(isNewerVersion(99, 100))
    }
}
