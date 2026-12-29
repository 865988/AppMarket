package top.app.market.install

import android.content.Context
import android.content.Intent
import top.app.market.data.install.platform.InstallConfirmationLauncher
import java.util.concurrent.ConcurrentHashMap

/**
 * 缓存等待用户确认的 PackageInstaller 确认 Intent，支持用户在错过/关闭系统安装弹窗后
 * 直接从列表按钮重新拉起原会话确认页，避免「等待安装…」卡死无法点击。
 */
internal class PendingInstallConfirmationStore(
    private val context: Context,
) : InstallConfirmationLauncher {
    private val confirmIntents = ConcurrentHashMap<String, Intent>()

    fun put(packageName: String, intent: Intent) {
        confirmIntents[packageName] = intent
    }

    fun remove(packageName: String) {
        confirmIntents.remove(packageName)
    }

    override fun isSessionAlive(sessionId: Int?): Boolean =
        sessionId != null && runCatching {
            context.packageManager.packageInstaller.getSessionInfo(sessionId) != null
        }.getOrDefault(false)

    override fun launch(packageName: String, sessionId: Int?): Boolean {
        val sessionAlive = sessionId == null || isSessionAlive(sessionId)
        if (!sessionAlive) {
            confirmIntents.remove(packageName)
            return false
        }
        val intent = confirmIntents[packageName] ?: return false
        return runCatching {
            context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }
}
