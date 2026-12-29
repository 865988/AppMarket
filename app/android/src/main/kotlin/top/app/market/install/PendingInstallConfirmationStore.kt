package top.app.market.install

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import top.app.market.data.install.platform.InstallConfirmationLauncher

/**
 * 串行管理等待用户确认的 PackageInstaller 确认 Intent：
 * - 同时只弹出 1 个系统安装确认窗，避免多包同时弹窗互相覆盖或被系统后台弹窗策略拦截；
 * - 当前应用装完、取消或失败后自动弹出队列中的下一个；
 * - 用户按 Home / 切走未操作后回到商店前台时，自动重新弹出刚才未点完的那个确认窗。
 */
internal class PendingInstallConfirmationStore(
    private val context: Context,
) : InstallConfirmationLauncher {
    private data class PendingEntry(
        val packageName: String,
        val sessionId: Int?,
        val intent: Intent,
    )

    private val lock = Any()
    private val queue = LinkedHashMap<String, PendingEntry>()
    private var activePackage: String? = null
    private var lastLaunchAtMs: Long = 0L

    fun enqueue(packageName: String, sessionId: Int?, intent: Intent) {
        synchronized(lock) {
            queue[packageName] = PendingEntry(packageName, sessionId, intent)
        }
    }

    fun remove(packageName: String) {
        synchronized(lock) {
            queue.remove(packageName)
            if (activePackage == packageName) {
                activePackage = null
            }
        }
    }

    override fun onPackageFinished(packageName: String) {
        remove(packageName)
    }

    override fun isSessionAlive(sessionId: Int?): Boolean =
        sessionId != null && runCatching {
            context.packageManager.packageInstaller.getSessionInfo(sessionId) != null
        }.getOrDefault(false)

    /**
     * 尝试按队列顺序弹出确认页：
     * - [allowRelaunchActive] 为 false（新包刚就绪时）：若已有正在等待的弹窗则不抢占，保持排队；
     * - [allowRelaunchActive] 为 true（应用回到前台时）：若之前弹窗仍存活则重新拉起，否则弹队列下一个。
     */
    fun tryLaunchNext(allowRelaunchActive: Boolean): Boolean {
        val target = synchronized(lock) {
            pruneDeadSessionsLocked()
            val currentActive = activePackage?.let { queue[it] }
            if (currentActive != null) {
                if (!allowRelaunchActive) return false
                val elapsed = SystemClock.elapsedRealtime() - lastLaunchAtMs
                if (elapsed < RELAUNCH_DEBOUNCE_MS) return false
                lastLaunchAtMs = SystemClock.elapsedRealtime()
                currentActive
            } else {
                activePackage = null
                val next = queue.values.firstOrNull() ?: return false
                activePackage = next.packageName
                lastLaunchAtMs = SystemClock.elapsedRealtime()
                next
            }
        }
        val launched = startConfirmation(target.intent)
        if (!launched) {
            synchronized(lock) {
                if (activePackage == target.packageName) activePackage = null
            }
        }
        return launched
    }

    override fun resumePendingConfirmations(): Boolean =
        tryLaunchNext(allowRelaunchActive = true)

    override fun launch(packageName: String, sessionId: Int?): Boolean {
        val sessionAlive = sessionId == null || isSessionAlive(sessionId)
        if (!sessionAlive) {
            remove(packageName)
            return false
        }
        val entry = synchronized(lock) {
            val found = queue[packageName] ?: return false
            activePackage = packageName
            lastLaunchAtMs = SystemClock.elapsedRealtime()
            found
        }
        val launched = startConfirmation(entry.intent)
        if (!launched) {
            synchronized(lock) {
                if (activePackage == packageName) activePackage = null
            }
        }
        return launched
    }

    private fun pruneDeadSessionsLocked() {
        val iterator = queue.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next().value
            if (entry.sessionId != null && !isSessionAlive(entry.sessionId)) {
                iterator.remove()
                if (activePackage == entry.packageName) {
                    activePackage = null
                }
            }
        }
    }

    private fun startConfirmation(intent: Intent): Boolean = runCatching {
        context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    private companion object {
        const val RELAUNCH_DEBOUNCE_MS = 800L
    }
}
