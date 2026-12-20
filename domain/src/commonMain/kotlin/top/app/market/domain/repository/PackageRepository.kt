package top.app.market.domain.repository

import top.app.market.domain.model.installed.PackageChange
import kotlinx.coroutines.flow.SharedFlow

/** Queries and opens locally installed applications. */
interface PackageRepository {
    val selfPackageName: String

    /** PackageManager-backed changes, emitted only after the local installed-app cache is updated. */
    val changes: SharedFlow<PackageChange>
    suspend fun installedVersionCodes(packageNames: Collection<String>): Map<String, Long>
    suspend fun installedVersionName(packageName: String): String?

    /** 绕过缓存直查：缓存靠包变化广播刷新，而调用方要判断的正是广播丢没丢。 */
    suspend fun freshInstalledVersionCode(packageName: String): Long?

    /** 查询系统记录的安装来源包名（如 com.android.vending），未安装或不可查时返回 null。 */
    suspend fun installerPackageName(packageName: String): String? = null
    fun openApp(packageName: String): Boolean
    fun openLink(link: String): Boolean
}
