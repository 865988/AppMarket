package top.app.market.data.install.storage

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SavedPackageRetentionTest {
    @Test
    fun expiresSavedPackagesAfter24Hours() {
        val now = 1_700_000_000_000L
        assertFalse(isSavedPackageExpired(modifiedAt = now - SAVED_PACKAGE_RETENTION_MS + 1_000L, nowMs = now))
        assertTrue(isSavedPackageExpired(modifiedAt = now - SAVED_PACKAGE_RETENTION_MS, nowMs = now))
        assertTrue(isSavedPackageExpired(modifiedAt = now - SAVED_PACKAGE_RETENTION_MS - 60_000L, nowMs = now))
        assertFalse(isSavedPackageExpired(modifiedAt = 0L, nowMs = now))
    }
}
