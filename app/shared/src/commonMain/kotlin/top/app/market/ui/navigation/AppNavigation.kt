package top.app.market.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.ui.screen.AboutScreen
import top.app.market.ui.screen.AppDetailScreen
import top.app.market.ui.screen.DeviceProfileScreen
import top.app.market.ui.screen.DownloadingAppsScreen
import top.app.market.ui.screen.HistoricalVersionsScreen
import top.app.market.ui.screen.IgnoredAppsScreen
import top.app.market.ui.screen.InstalledAppsScreen
import top.app.market.ui.screen.InstallerSettingsScreen
import top.app.market.ui.screen.ManualUpdateScreen
import top.app.market.ui.screen.SavedPackagesScreen
import top.app.market.ui.screen.ThemeSettingsScreen
import top.app.market.ui.screen.TodayArticleScreen
import top.app.market.ui.screen.UpdateHistoryScreen
import top.app.market.viewmodel.AppDetailViewModel
import top.app.market.viewmodel.AppUpdateViewModel
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.DeviceProfileViewModel
import top.app.market.viewmodel.DownloadingAppsViewModel
import top.app.market.viewmodel.HistoricalVersionsViewModel
import top.app.market.viewmodel.IgnoredAppsViewModel
import top.app.market.viewmodel.InstalledAppsViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.ManualUpdateViewModel
import top.app.market.viewmodel.SavedPackagesViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.ThemeSettingsViewModel
import top.app.market.viewmodel.TodayViewModel
import top.app.market.viewmodel.UpdateHistoryViewModel
import top.app.market.viewmodel.UpdatesViewModel

@Composable
fun AppNavigation(
    appUpdateViewModel: AppUpdateViewModel,
    externalDetailLink: MarketLink? = null,
    externalDetailQuery: String? = null,
    onExternalDetailConsumed: (MarketLink) -> Unit = {},
    externalSearchKeyword: String? = null,
    onExternalSearchConsumed: (String) -> Unit = {},
    externalOpenDownloads: Boolean = false,
    onExternalDownloadsConsumed: () -> Unit = {},
) {
    val backStack = remember { mutableStateListOf<Route>(Route.Main) }
    val navigator = remember { Navigator(backStack) }
    var pendingSearchKeyword by remember { mutableStateOf<String?>(null) }
    var selectedMainTabKey by remember { mutableStateOf<String?>(null) }

    val preloadManager = koinInject<AppDetailPreloadManager>()
    val updatesViewModel = koinViewModel<UpdatesViewModel>()
    val searchViewModel = koinViewModel<SearchViewModel>()
    val installerSettingsViewModel = koinViewModel<InstallerSettingsViewModel>()
    val todayViewModel = koinViewModel<TodayViewModel>()
    val categoryViewModel = koinViewModel<CategoryViewModel>()

    LaunchedEffect(externalDetailLink, externalDetailQuery) {
        val link = externalDetailLink ?: return@LaunchedEffect
        navigator.openMarketLink(link, externalDetailQuery)
        onExternalDetailConsumed(link)
    }

    LaunchedEffect(externalSearchKeyword) {
        val keyword = externalSearchKeyword ?: return@LaunchedEffect
        navigator.popUntil { it is Route.Main }
        pendingSearchKeyword = keyword
        onExternalSearchConsumed(keyword)
    }

    LaunchedEffect(externalOpenDownloads) {
        if (!externalOpenDownloads) return@LaunchedEffect
        if (navigator.current() != Route.DownloadingApps) {
            navigator.push(Route.DownloadingApps)
        }
        onExternalDownloadsConsumed()
    }

    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = backStack.size > 1,
        onBackCompleted = { navigator.pop() },
    )

    CompositionLocalProvider(LocalNavigator provides navigator) {
        ClipboardLinkPrompt(onOpen = { navigator.openMarketLink(it) })
        val currentRoute = backStack.lastOrNull() ?: Route.Main
        val saveableStateHolder = rememberSaveableStateHolder()
        val trackedRouteKeys = remember { mutableSetOf<String>() }
        val transition = updateTransition(targetState = currentRoute, label = "appNav")
        LaunchedEffect(transition.currentState, transition.targetState, backStack.size) {
            if (transition.currentState == transition.targetState) {
                val activeKeys = backStack.mapTo(mutableSetOf()) { it.toString() }
                val removedKeys = trackedRouteKeys - activeKeys
                removedKeys.forEach { saveableStateHolder.removeState(it) }
                trackedRouteKeys.removeAll(removedKeys)
                trackedRouteKeys.addAll(activeKeys)
            }
        }
        transition.AnimatedContent(
            transitionSpec = {
                val popping = navigator.lastPopped
                if (popping) {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -(it * 0.10f).toInt() } +
                        fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.14f).toInt() } +
                            fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { (it * 0.14f).toInt() } +
                        fadeIn(tween(220, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -(it * 0.08f).toInt() } +
                            fadeOut(tween(180)))
                }
            },
        ) { route ->
            saveableStateHolder.SaveableStateProvider(key = route.toString()) {
            when (route) {
                Route.Main -> MainPage(
                    navigator = navigator,
                    updatesViewModel = updatesViewModel,
                    searchViewModel = searchViewModel,
                    installerSettingsViewModel = installerSettingsViewModel,
                    todayViewModel = todayViewModel,
                    categoryViewModel = categoryViewModel,
                    appUpdateViewModel = appUpdateViewModel,
                    selectedTabKey = selectedMainTabKey,
                    onSelectedTabChanged = { selectedMainTabKey = it },
                    pendingSearchKeyword = pendingSearchKeyword,
                    onPendingSearchConsumed = { pendingSearchKeyword = null },
                )

                is Route.AppDetail -> {
                    val vm = koinViewModel<AppDetailViewModel>(key = "detail:${route.source}:${route.packageName}:${route.appId}")
                    AppDetailScreen(
                        viewModel = vm,
                        appId = route.appId,
                        packageName = route.packageName,
                        externalQuery = route.externalQuery,
                        source = route.source,
                        onOpenDetail = {
                            preloadManager.rememberPreview(it)
                            navigator.push(
                                Route.AppDetail(
                                    it.appId,
                                    it.packageName,
                                    it.displayName,
                                    source = it.source,
                                )
                            )
                        },
                        onOpenHistory = { app ->
                            navigator.push(
                                Route.HistoricalVersions(
                                    appId = if (app.source == AppSource.WANDOUJIA) app.appId else 0L,
                                    packageName = app.packageName,
                                    displayName = app.displayName,
                                )
                            )
                        },
                        onBack = { navigator.pop() },
                    )
                }

                is Route.HistoricalVersions -> {
                    val vm = koinViewModel<HistoricalVersionsViewModel>(key = "history:${route.packageName}")
                    HistoricalVersionsScreen(
                        viewModel = vm,
                        appId = route.appId,
                        packageName = route.packageName,
                        displayName = route.displayName,
                        onBack = { navigator.pop() },
                    )
                }

                is Route.TodayArticle -> TodayArticleScreen(
                    rId = route.rId,
                    viewModel = todayViewModel,
                    onOpenApp = {
                        preloadManager.rememberPreview(it)
                        navigator.push(
                            Route.AppDetail(
                                it.appId,
                                it.packageName,
                                it.displayName,
                                source = it.source,
                            )
                        )
                    },
                    onBack = { navigator.pop() },
                )

                Route.DeviceProfile -> {
                    val vm = koinViewModel<DeviceProfileViewModel>()
                    DeviceProfileScreen(vm, onBack = { navigator.pop() })
                }

                Route.IgnoredApps -> {
                    val vm = koinViewModel<IgnoredAppsViewModel>()
                    IgnoredAppsScreen(
                        viewModel = vm,
                        onOpenDetail = {
                            val activeSource = updatesViewModel.updateSource.value
                            navigator.push(ignoredDetailRoute(it, activeSource))
                        },
                        onBack = { navigator.pop() },
                    )
                }

                Route.ManualUpdate -> {
                    val vm = koinViewModel<ManualUpdateViewModel>()
                    ManualUpdateScreen(
                        viewModel = vm,
                        onOpenDetail = {
                            preloadManager.rememberPreview(it)
                            navigator.push(
                                Route.AppDetail(
                                    it.appId,
                                    it.packageName,
                                    it.displayName,
                                    source = it.source,
                                )
                            )
                        },
                        onBack = { navigator.pop() },
                    )
                }

                Route.UpdateHistory -> {
                    val vm = koinViewModel<UpdateHistoryViewModel>()
                    UpdateHistoryScreen(
                        viewModel = vm,
                        onOpenDetail = {
                            navigator.push(
                                Route.AppDetail(
                                    it.appId,
                                    it.packageName,
                                    it.displayName,
                                    source = it.source ?: updatesViewModel.updateSource.value,
                                )
                            )
                        },
                        onBack = { navigator.pop() },
                    )
                }

                Route.SavedPackages -> {
                    val vm = koinViewModel<SavedPackagesViewModel>()
                    SavedPackagesScreen(viewModel = vm, onBack = { navigator.pop() })
                }

                Route.DownloadingApps -> {
                    val vm = koinViewModel<DownloadingAppsViewModel>()
                    DownloadingAppsScreen(
                        viewModel = vm,
                        onOpenDetail = {
                            val source = it.source
                                ?: updatesViewModel.searchSources.value.firstOrNull()
                                ?: AppSource.Default.first()
                            navigator.push(
                                Route.AppDetail(
                                    it.appId,
                                    it.packageName,
                                    it.displayName,
                                    source = source,
                                )
                            )
                        },
                        onBack = { navigator.pop() },
                    )
                }

                Route.InstallerSettings -> InstallerSettingsScreen(
                    installerSettingsViewModel,
                    onBack = { navigator.pop() },
                )

                Route.InstalledApps -> {
                    val vm = koinViewModel<InstalledAppsViewModel>()
                    InstalledAppsScreen(
                        viewModel = vm,
                        onOpenDetail = { pkg, source -> navigator.openInstalledPackageDetail(pkg, source) },
                        onBack = { navigator.pop() },
                    )
                }

                Route.About -> {
                    val uriHandler = LocalUriHandler.current
                    AboutScreen(
                        onBack = { navigator.pop() },
                        onOpenUrl = { uriHandler.openUri(it) },
                    )
                }

                Route.ThemeSettings -> {
                    val vm = koinViewModel<ThemeSettingsViewModel>()
                    ThemeSettingsScreen(vm, onBack = { navigator.pop() })
                }
            }
            }
        }
    }
}

internal fun ignoredDetailRoute(entry: IgnoredUpdate, activeSource: AppSource): Route.AppDetail {
    val sameSource = entry.source == activeSource
    return Route.AppDetail(
        appId = if (sameSource) entry.appId else 0L,
        packageName = entry.packageName,
        displayName = entry.displayName,
        externalQuery = if (sameSource) null else "id=${entry.packageName}",
        source = activeSource,
    )
}

internal fun Navigator.openMarketLink(link: MarketLink, xiaomiQuery: String? = null) {
    if (link.packageName.isBlank() && link.storeAppId <= 0L) return
    val source = link.source
        ?.takeIf { link.storeAppId > 0L || it in PackageResolvableSources }
        ?: AppSource.XIAOMI
    val target = Route.AppDetail(
        appId = link.storeAppId,
        packageName = link.packageName,
        displayName = link.packageName,
        externalQuery = if (source == AppSource.XIAOMI) xiaomiQuery ?: "id=${link.packageName}" else null,
        source = source,
    )
    if (current() != target) push(target)
}

private val PackageResolvableSources = setOf(
    AppSource.XIAOMI,
    AppSource.HUAWEI,
    AppSource.HONOR,
    AppSource.TAPTAP,
    AppSource.COOLAPK,
)

internal fun Navigator.openInstalledPackageDetail(
    pkg: top.app.market.domain.model.installed.InstalledPackage,
    preferredSource: AppSource,
) {
    val source = preferredSource.takeIf { it in PackageResolvableSources } ?: AppSource.XIAOMI
    val target = Route.AppDetail(
        appId = 0L,
        packageName = pkg.packageName,
        displayName = pkg.displayName.ifBlank { pkg.packageName },
        externalQuery = if (source == AppSource.XIAOMI) "id=${pkg.packageName}" else null,
        source = source,
    )
    if (current() != target) push(target)
}
