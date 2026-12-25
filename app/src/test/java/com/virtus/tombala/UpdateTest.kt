package com.virtus.tombala

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateTest {
    private val json = """{"tag_name":"v1.10.0","assets":[{"name":"notlar.txt","browser_download_url":"x"},
        {"name":"TVOyunlari-1.10.0.apk","size":7,"digest":"sha256:ab12","browser_download_url":"https://github.com/a.apk"}]}"""

    @Test fun versionsCompareAsNumbers() {
        assertTrue(Release.newer("v1.10.0", "1.9.9")); assertTrue(Release.newer("2.0", "1.9.9")); assertTrue(Release.newer("1.5.1", "1.5"))
        assertFalse(Release.newer("1.5.0", "1.5.0")); assertFalse(Release.newer("v1.4.9", "1.5.0")); assertFalse(Release.newer("1.5", "1.5.0"))
    }

    @Test fun findsTheApkOnlyWhenNewer() {
        assertEquals(Release("1.10.0", "https://github.com/a.apk", 7, "ab12"), Release.parse(json, "1.9.0"))
        assertNull(Release.parse(json, "1.10.0"))
        assertNull(Release.parse("""{"tag_name":"v9.0.0","assets":[]}""", "1.0.0"))
    }
}
