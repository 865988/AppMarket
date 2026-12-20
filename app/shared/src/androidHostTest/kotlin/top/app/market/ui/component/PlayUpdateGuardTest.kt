package top.app.market.ui.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import top.app.market.domain.model.market.AppSource
import top.app.market.ui.model.AppActionKind

class PlayUpdateGuardTest {
    @Test
    fun warnsOnlyWhenUpdatingPlayInstalledAppFromNonPlaySource() {
        assertTrue(
            requiresPlayCrossChannelWarning(
                actionKind = AppActionKind.UPDATE,
                storeSource = AppSource.XIAOMI,
                installedByPackage = GOOGLE_PLAY_PACKAGE_NAME,
            )
        )
        assertFalse(
            requiresPlayCrossChannelWarning(
                actionKind = AppActionKind.UPDATE,
                storeSource = AppSource.GOOGLE_PLAY,
                installedByPackage = GOOGLE_PLAY_PACKAGE_NAME,
            )
        )
        assertFalse(
            requiresPlayCrossChannelWarning(
                actionKind = AppActionKind.INSTALL,
                storeSource = AppSource.XIAOMI,
                installedByPackage = GOOGLE_PLAY_PACKAGE_NAME,
            )
        )
        assertFalse(
            requiresPlayCrossChannelWarning(
                actionKind = AppActionKind.UPDATE,
                storeSource = AppSource.XIAOMI,
                installedByPackage = "com.xiaomi.market",
            )
        )
        assertFalse(
            requiresPlayCrossChannelWarning(
                actionKind = AppActionKind.UPDATE,
                storeSource = AppSource.XIAOMI,
                installedByPackage = null,
            )
        )
    }
}
