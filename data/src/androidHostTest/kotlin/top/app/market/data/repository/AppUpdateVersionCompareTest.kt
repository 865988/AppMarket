package top.app.market.data.repository

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateVersionCompareTest {

    @Test
    fun testIsNewerVersion() {
        // 遠端更新
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.2.0", "v1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("v1.2.0", "v1.1.0"))
        assertTrue(AppUpdateRepositoryImpl.isNewerVersion("1.2.3.4", "1.2.3"))

        // 相同版本
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0", "1.0.0"))

        // 本地更新 (例如本地開發版)
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(AppUpdateRepositoryImpl.isNewerVersion("1.0.0", "2.0.0"))
    }

    @Test
    fun parseReleaseJsonExtractsTagAndApkAsset() {
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val payload = """
            {
              "tag_name": "v2.6.0",
              "body": "Release notes",
              "html_url": "https://github.com/865988/AppMarket/releases/tag/v2.6.0",
              "assets": [
                {
                  "name": "AppMarket-2.6.0-release.apk",
                  "size": 12345678,
                  "browser_download_url": "https://github.com/865988/AppMarket/releases/download/v2.6.0/AppMarket-2.6.0-release.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = AppUpdateRepositoryImpl.parseReleaseJson(json, payload)
        assertNotNull(parsed)
        assertEquals("v2.6.0", parsed.tagName)
        assertEquals(12345678L, parsed.apkSize)
        val info = parsed.toAppReleaseInfoIfNewer("2.5.3")
        assertNotNull(info)
        assertEquals("2.6.0", info.versionName)
        assertTrue(info.isDirectApk)
        assertNull(parsed.toAppReleaseInfoIfNewer("2.6.0"))
    }

    @Test
    fun parseGradlePropertiesVersionExtractsAppVersionName() {
        val props = """
            org.gradle.caching=true
            APP_VERSION_NAME=2.5.4
            APP_VERSION_CODE=259
        """.trimIndent()
        assertEquals("2.5.4", AppUpdateRepositoryImpl.parseGradlePropertiesVersion(props))
        assertNull(AppUpdateRepositoryImpl.parseGradlePropertiesVersion("<html>403</html>"))
    }
}
