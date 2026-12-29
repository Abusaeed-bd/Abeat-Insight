package com.abusaeed.rytmo.data

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AppUpdateTest {
    private val place = "https://github.com/Abusaeed-bd/Abeat-Insight/releases/download/v0.33.0/abeat-insight.apk"

    private fun release(url: String = place, name: String = "abeat-insight.apk") =
        """{"tag_name":"v0.33.0","body":"- Faster\r\n- Clearer\r\n---\r\n- দ্রুত",
            "assets":[{"name":"$name","size":52000000,"browser_download_url":"$url","digest":"sha256:ABCD"}]}"""

    @Test
    fun aReleaseIsReadWithItsNotesInBothLanguages() {
        val found = AppUpdate.parse(release())!!
        assertEquals("0.33.0", found.name)
        assertEquals("- Faster\n- Clearer", found.english)
        assertEquals("- দ্রুত", found.bangla)
        assertEquals(52_000_000L, found.size)
        assertEquals("abcd", found.sha256)
    }

    @Test
    fun onlyThisAppsOwnFilesAreTaken() {
        assertNull(AppUpdate.parse(release(url = "https://example.com/abeat-insight.apk")))
        assertNull(AppUpdate.parse(release(url = "https://github.com/someone/Abeat-Insight/releases/download/v1/abeat-insight.apk")))
        assertNull(AppUpdate.parse(release(name = "other.apk")))
        assertNull(AppUpdate.parse("""{"tag_name":"v1.0.0"}"""))
    }

    @Test
    fun versionsAreComparedAsNumbers() {
        assertTrue(AppUpdate.isNewer("0.32.0", "0.31.0"))
        assertTrue(AppUpdate.isNewer("0.10.0", "0.9.1"))
        assertTrue(AppUpdate.isNewer("1.0", "0.99.9"))
        assertFalse(AppUpdate.isNewer("0.31.0", "0.31.0"))
        assertFalse(AppUpdate.isNewer("0.30.9", "0.31.0"))
        assertFalse(AppUpdate.isNewer("latest", "0.31.0"))
    }
}
