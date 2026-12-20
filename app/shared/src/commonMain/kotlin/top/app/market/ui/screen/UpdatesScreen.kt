package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.repository.PackageRepository
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.app_list_permission_refresh_hint
import top.app.market.resources.app_list_permission_required
import top.app.market.resources.cancel
import top.app.market.resources.go_to_settings
import top.app.market.resources.nav_updates
import top.app.market.resources.no_other_app_store
import top.app.market.resources.no_updates
import top.app.market.resources.num_updates_pending
import top.app.market.resources.update
import top.app.market.resources.update_all
import top.app.market.resources.update_check_failed
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppRow
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassConfirmDialog
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.LocalTopToast
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.rememberPlayUpdateGuard
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.util.formatSize
import top.app.market.viewmodel.UpdatesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesTab(
    viewModel: UpdatesViewModel,
    bottomPadding: Dp,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onRequestAppListPermission: () -> Unit = {},
    isCurrentPage: Boolean = true,
) {
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val packageRepository = koinInject<PackageRepository>()
    val uiPlatform = koinInject<UiPlatform>()
    val topToast = LocalTopToast.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var packageNameDialogApp by remember { mutableStateOf<MarketAppInfo?>(null) }
    val noOtherStoreText = stringResource(Res.string.no_other_app_store)

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            viewModel.refresh(force = false)
        }
    }

    val updatesByKey = remember(state.updates) { state.updates.associate { it.packageName as Any to it } }
    LaunchedEffect(isCurrentPage, listState, updatesByKey) {
        if (!isCurrentPage || updatesByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { updatesByKey[it.key] }
        }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }

    MainTabScaffold(
        title = stringResource(Res.string.nav_updates),
        bottomPadding = bottomPadding,
    ) { innerPadding ->
        val content = when {
            state.updates.isNotEmpty() -> UpdatesContent.Cards
            state.loading && !state.refreshing -> UpdatesContent.Loading
            state.appListPermissionRequired -> UpdatesContent.PermissionRequired
            state.checkFailed -> UpdatesContent.Error
            else -> UpdatesContent.Empty
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.refresh(force = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            Crossfade(
                targetState = content,
                modifier = Modifier.fillMaxSize(),
                label = "updates",
            ) { target ->
                val emptyPadding = PaddingValues(
                    top = PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                )
                when (target) {
                    UpdatesContent.Loading -> LoadingBox(
                        Modifier
                            .fillMaxSize()
                            .padding(emptyPadding),
                    )

                    UpdatesContent.PermissionRequired -> MarketEmptyState(
                        title = stringResource(Res.string.app_list_permission_required),
                        subtitle = stringResource(Res.string.app_list_permission_refresh_hint),
                        actionText = stringResource(Res.string.go_to_settings),
                        onAction = onRequestAppListPermission,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(emptyPadding),
                    )

                    UpdatesContent.Error -> MarketEmptyState(
                        title = stringResource(Res.string.update_check_failed),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(emptyPadding),
                    )

                    UpdatesContent.Empty -> MarketEmptyState(
                        title = stringResource(Res.string.no_updates),
                        subtitle = formatLastCheckedLabel(state.lastCheckedAtMs)?.let { "上次检查：$it" },
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(emptyPadding),
                    )

                    UpdatesContent.Cards -> UpdatesCardList(
                        updates = state.updates,
                        lastCheckedAtMs = state.lastCheckedAtMs,
                        downloadStates = downloadStates,
                        listState = listState,
                        contentPadding = PaddingValues(
                            start = PageHorizontalPadding,
                            end = PageHorizontalPadding,
                            top = PageVerticalPadding,
                            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                        ),
                        viewModel = viewModel,
                        onOpenDetail = onOpenDetail,
                        onLaunchApp = { app -> packageRepository.openApp(app.packageName) },
                        onUninstallApp = { app -> uiPlatform.uninstallApp(app.packageName) },
                        onViewPackageName = { app -> packageNameDialogApp = app },
                        onOpenInOtherMarket = { app ->
                            if (!uiPlatform.openInOtherAppStore(app.packageName)) {
                                topToast?.show(noOtherStoreText) ?: uiPlatform.showToast(noOtherStoreText)
                            }
                        },
                    )
                }
            }
        }

        packageNameDialogApp?.let { app ->
            GlassConfirmDialog(
                visible = true,
                title = app.displayName,
                text = app.packageName,
                confirmText = "复制包名",
                dismissText = stringResource(Res.string.cancel),
                onConfirm = {
                    if (uiPlatform.copyToClipboard(app.packageName)) {
                        val msg = "已复制包名：${app.packageName}"
                        topToast?.show(msg) ?: uiPlatform.showToast(msg)
                    }
                    packageNameDialogApp = null
                },
                onDismiss = { packageNameDialogApp = null },
            )
        }
    }
}

private enum class UpdatesContent { Loading, PermissionRequired, Error, Empty, Cards }

private fun formatLastCheckedLabel(lastCheckedAtMs: Long): String? {
    if (lastCheckedAtMs <= 0L) return null
    val elapsedMs = (kotlin.time.Clock.System.now().toEpochMilliseconds() - lastCheckedAtMs).coerceAtLeast(0L)
    val minutes = elapsedMs / 60_000L
    return when {
        minutes < 1L -> "刚刚"
        minutes < 60L -> "${minutes} 分钟前"
        else -> {
            val hours = minutes / 60L
            if (hours < 24L) "${hours} 小时前" else "${hours / 24L} 天前"
        }
    }
}

@Composable
private fun UpdatesCardList(
    updates: List<MarketAppInfo>,
    lastCheckedAtMs: Long,
    downloadStates: State<Map<String, DownloadState>>,
    listState: LazyListState,
    contentPadding: PaddingValues,
    viewModel: UpdatesViewModel,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onLaunchApp: (MarketAppInfo) -> Unit,
    onUninstallApp: (MarketAppInfo) -> Unit,
    onViewPackageName: (MarketAppInfo) -> Unit,
    onOpenInOtherMarket: (MarketAppInfo) -> Unit,
) {
    val updateActionText = stringResource(Res.string.update)
    val guardUpdate = rememberPlayUpdateGuard()
    val totalUpdateSize = remember(updates) {
        updates.sumOf { app -> app.deltaSize.takeIf { it > 0 } ?: app.apkSize }
    }
    val checkedLabel = formatLastCheckedLabel(lastCheckedAtMs)
    val summarySubtitle = if (checkedLabel != null) {
        "${formatSize(totalUpdateSize)} · ${checkedLabel}检查"
    } else {
        formatSize(totalUpdateSize)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = contentPadding,
    ) {
        item(key = "summary") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.num_updates_pending, updates.size),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = summarySubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    AppCompactButton(
                        text = stringResource(Res.string.update_all),
                        onClick = { viewModel.downloadAll(updates) },
                        primary = true,
                    )
                }
            }
        }
        items(updates, key = { it.packageName }) { app ->
            val packageName = app.packageName
            val downloadState by remember(packageName) {
                derivedStateOf { downloadStates.value[packageName] }
            }
            AppRow(
                app = app,
                actionText = updateActionText,
                actionKind = AppActionKind.UPDATE,
                downloadState = downloadState,
                onOpenDetail = { onOpenDetail(app) },
                onAction = { guardUpdate(app, AppActionKind.UPDATE) { viewModel.download(app) } },
                onResumeDownload = { viewModel.download(app) },
                onInstallDownloaded = viewModel::installDownloaded,
                onCancel = { viewModel.cancelDownload(packageName) },
                modifier = Modifier.animateItem(placementSpec = null),
                showChangeLog = true,
                showVersionUpgrade = true,
                onIgnoreOnce = { viewModel.ignoreOnce(app) },
                onIgnorePermanent = { viewModel.ignorePermanently(app) },
                onLaunchApp = { onLaunchApp(app) },
                onUninstallApp = { onUninstallApp(app) },
                onViewPackageName = { onViewPackageName(app) },
                onOpenInOtherMarket = { onOpenInOtherMarket(app) },
            )
        }
    }
}

// 也被更新历史页复用：折叠态把日志空白压平成单行
internal val WhitespaceRegex = Regex("\\s+")

internal fun updateSizeText(app: MarketAppInfo) = buildAnnotatedString {
    val fullSize = formatSize(app.apkSize)
    val hasDelta = app.deltaSize > 0L && app.deltaSize < app.apkSize
    if (!hasDelta) {
        append(fullSize)
        return@buildAnnotatedString
    }
    append(formatSize(app.deltaSize))
    append(' ')
    val strikeStart = length
    append(fullSize)
    addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), strikeStart, length)
}
