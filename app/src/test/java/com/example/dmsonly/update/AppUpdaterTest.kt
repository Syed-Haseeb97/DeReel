package com.example.dmsonly.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun versionComparisonHandlesTagsSuffixesAndSemver() {
        assertTrue(AppVersionComparator.isNewer("v0.2.0", "0.1.0"))
        assertTrue(AppVersionComparator.isNewer("v0.2.1", "0.2.0"))
        assertTrue(AppVersionComparator.isNewer("v1.0.0", "0.9.9"))
        assertFalse(AppVersionComparator.isNewer("v0.2.0", "0.2.0"))
        assertFalse(AppVersionComparator.isNewer("v0.1.0-latest", "0.1.0"))
        assertFalse(AppVersionComparator.isNewer("v0.1.0", "0.2.0"))
        assertFalse(AppVersionComparator.isNewer("invalid", "0.2.0"))
    }

    @Test
    fun releaseParserSelectsHttpsApkAssetAndIgnoresOthers() {
        val json = """
            {
              "tag_name": "v0.3.0",
              "assets": [
                {"name": "checksums.txt", "browser_download_url": "https://example.com/checksums.txt"},
                {"name": "insecure.apk", "browser_download_url": "http://example.com/insecure.apk"},
                {"name": "DeReel-v0.3.0.apk", "browser_download_url": "https://github.com/Syed-Haseeb97/DeReel/releases/download/v0.3.0/DeReel-v0.3.0.apk"}
              ]
            }
        """.trimIndent()

        val release = UpdateReleaseParser.parseLatestApk(json)
        assertNotNull(release)
        assertEquals("v0.3.0", release?.versionTag)
        assertEquals("DeReel-v0.3.0.apk", release?.apkName)
        assertEquals(
            "https://github.com/Syed-Haseeb97/DeReel/releases/download/v0.3.0/DeReel-v0.3.0.apk",
            release?.apkUrl
        )
    }

    @Test
    fun releaseParserReturnsNullWhenNoValidApkAssetExists() {
        assertNull(UpdateReleaseParser.parseLatestApk("""{"tag_name":"v0.3.0","assets":[]}"""))
        assertNull(UpdateReleaseParser.parseLatestApk("not-json"))
        assertNull(UpdateReleaseParser.parseLatestApk(null))
    }
}
