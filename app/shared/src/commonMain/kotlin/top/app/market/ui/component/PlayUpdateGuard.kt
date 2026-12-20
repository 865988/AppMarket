package top.app.market.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.repository.PackageRepository
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.appSourceLabel

internal const val GOOGLE_PLAY_PACKAGE_NAME = "com.android.vending"

internal fun requiresPlayCrossChannelWarning(
    actionKind: AppActionKind,
    storeSource: AppSource,
    installedByPackage: String?,
): Boolean =
    actionKind == AppActionKind.UPDATE &&
        storeSource != AppSource.GOOGLE_PLAY &&
        installedByPackage == GOOGLE_PLAY_PACKAGE_NAME

private data class PendingPlayCrossChannelUpdate(
    val app: MarketAppInfo,
    val proceed: () -> Unit,
)

/**
 * 跨渠道更新防误触守卫：当用户准备从非 Google Play 源更新一个本机安装来源为 Google Play
 * 的应用时，先弹窗提示可能会覆盖为国内版或因签名不同导致安装失败，确认后再执行更新。
 */
@Composable
fun rememberPlayUpdateGuard(): (app: MarketAppInfo, actionKind: AppActionKind, proceed: () -> Unit) -> Unit {
    val packageRepository = koinInject<PackageRepository>()
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingPlayCrossChannelUpdate?>(null) }

    pending?.let { request ->
        val displayName = appDisplayName(request.app.displayName, request.app.source)
        val sourceLabel = appSourceLabel(request.app.source)
        GlassConfirmDialog(
            visible = true,
            title = "跨渠道更新提醒",
            text = "检测到「$displayName」当前来自 Google Play，使用「$sourceLabel」更新可能会覆盖为国内版或因签名不同导致安装失败。是否继续更新？",
            confirmText = "继续更新",
            dismissText = stringResource(Res.string.cancel),
            onConfirm = {
                pending = null
                request.proceed()
            },
            onDismiss = { pending = null },
        )
    }

    return remember(packageRepository, scope) {
        { app, actionKind, proceed ->
            if (actionKind != AppActionKind.UPDATE || app.source == AppSource.GOOGLE_PLAY) {
                proceed()
            } else {
                scope.launch {
                    val installedBy = runCatching {
                        packageRepository.installerPackageName(app.packageName)
                    }.getOrNull()
                    if (requiresPlayCrossChannelWarning(actionKind, app.source, installedBy)) {
                        pending = PendingPlayCrossChannelUpdate(app = app, proceed = proceed)
                    } else {
                        proceed()
                    }
                }
            }
        }
    }
}
