package top.app.market.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.AppCategory
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.nav_apps
import top.app.market.resources.nav_games
import top.app.market.resources.nav_search
import top.app.market.resources.nav_settings
import top.app.market.resources.nav_today
import top.app.market.resources.nav_updates
import top.app.market.ui.component.FluidGlassNavigationBar
import top.app.market.ui.component.FluidNavTab
import top.app.market.ui.screen.CategoryTab
import top.app.market.ui.screen.SearchTab
import top.app.market.ui.screen.SettingsTab
import top.app.market.ui.screen.TodayTab
import top.app.market.ui.screen.UpdatesTab
import top.app.market.ui.theme.LocalEnableNavigationBadge
import top.app.market.viewmodel.AppUpdateViewModel
import top.app.market.viewmodel.CategoryViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.SearchViewModel
import top.app.market.viewmodel.TodayViewModel
import top.app.market.viewmodel.UpdatesViewModel

private enum class MainTab(
    val key: String,
    val titleRes: StringResource,
    val icon: ImageVector,
) {
    Today("today", Res.string.nav_today, Icons.Rounded.AutoAwesome),
    Games("games", Res.string.nav_games, Icons.Rounded.SportsEsports),
    Apps("apps", Res.string.nav_apps, Icons.Rounded.Apps),
    Updates("updates", Res.string.nav_updates, Icons.Rounded.SystemUpdate),
    Search("search", Res.string.nav_search, Icons.Rounded.Search),
    Settings("settings", Res.string.nav_settings, Icons.Rounded.Settings),
}

@Composable
internal fun MainPage(
    navigator: Navigator,
    updatesViewModel: UpdatesViewModel,
    searchViewModel: SearchViewModel,
    installerSettingsViewModel: InstallerSettingsViewModel,
    todayViewModel: TodayViewModel,
    categoryViewModel: CategoryViewModel,
    appUpdateViewModel: AppUpdateViewModel,
    selectedTabKey: String? = null,
    onSelectedTabChanged: (String) -> Unit = {},
    pendingSearchKeyword: String? = null,
    onPendingSearchConsumed: () -> Unit = {},
) {
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val uiPlatform = koinInject<UiPlatform>()
    val themePrefs = koinInject<ThemePreferencesRepository>()
    val enabledTabs by themePrefs.enabledTabs.collectAsStateWithLifecycle()
    val tabOrder by themePrefs.tabOrder.collectAsStateWithLifecycle()
    val enableBadge = LocalEnableNavigationBadge.current
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val homePage by updatesViewModel.homePage.collectAsStateWithLifecycle()

    val tabs = remember(enabledTabs, tabOrder) {
        val byKey = MainTab.entries.associateBy { it.key }
        val permanent = setOf(MainTab.Updates.key, MainTab.Search.key, MainTab.Settings.key)
        val ordered = buildList {
            tabOrder.forEach { key -> byKey[key]?.let(::add) }
            MainTab.entries.forEach { tab -> if (tab !in this) add(tab) }
        }
        ordered.filter { tab -> tab.key in permanent || tab.key in enabledTabs }
    }

    fun homeIndexOf(page: HomePage): Int {
        val target = when (page) {
            HomePage.UPDATES -> MainTab.Updates
            HomePage.SEARCH -> MainTab.Search
            HomePage.TODAY -> MainTab.Today
            HomePage.GAMES -> MainTab.Games
            HomePage.APPS -> MainTab.Apps
            HomePage.SETTINGS -> MainTab.Settings
        }
        return tabs.indexOf(target).takeIf { it >= 0 }
            ?: tabs.indexOf(MainTab.Updates).takeIf { it >= 0 }
            ?: 0
    }

    val initialPage = selectedTabKey
        ?.let { key -> tabs.indexOfFirst { it.key == key }.takeIf { it >= 0 } }
        ?: homeIndexOf(homePage)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { tabs.size },
    )
    LaunchedEffect(pagerState.currentPage, tabs) {
        tabs.getOrNull(pagerState.currentPage)?.let { onSelectedTabChanged(it.key) }
    }
    val scope = rememberCoroutineScope()
    var notificationPermissionRequested by remember { mutableStateOf(false) }
    var searchFocusRequestId by remember { mutableIntStateOf(0) }
    val searchPage = tabs.indexOf(MainTab.Search)

    val startInitialCheckAfterAppListPermission = {
        val launched = uiPlatform.requestInstalledAppsPermission {
            updatesViewModel.startInitialCheck()
        }
        if (!launched) updatesViewModel.startInitialCheck()
    }

    val recheckAfterAppListPermission = {
        val launched = uiPlatform.requestInstalledAppsPermission {
            updatesViewModel.refresh(force = true)
        }
        if (!launched) updatesViewModel.refresh(force = true)
    }

    val downloads = koinInject<top.app.market.domain.repository.DownloadRepository>()
    androidx.lifecycle.compose.LifecycleResumeEffect(updatesViewModel, downloads) {
        updatesViewModel.refresh(force = false)
        downloads.reconcilePendingInstalls()
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        if (!notificationPermissionRequested) {
            notificationPermissionRequested = true
            val launched = uiPlatform.requestPostNotificationsPermission {
                startInitialCheckAfterAppListPermission()
            }
            if (!launched) startInitialCheckAfterAppListPermission()
        }
    }

    LaunchedEffect(pendingSearchKeyword, searchPage) {
        val keyword = pendingSearchKeyword ?: return@LaunchedEffect
        if (searchPage >= 0) {
            pagerState.animateScrollToPage(searchPage)
            if (keyword.isNotBlank()) {
                searchViewModel.searchWith(keyword)
            } else {
                searchFocusRequestId += 1
            }
        }
        onPendingSearchConsumed()
    }

    val onOpenDetail: (MarketAppInfo) -> Unit = { app ->
        preloadManager.rememberPreview(app)
        navigator.push(
            Route.AppDetail(
                appId = app.appId,
                packageName = app.packageName,
                displayName = app.displayName,
                source = app.source,
            )
        )
    }

    val navTabs = tabs.map { tab ->
        FluidNavTab(
            key = tab.key,
            label = stringResource(tab.titleRes),
            icon = tab.icon,
            badgeCount = if (tab == MainTab.Updates && enableBadge) updatesState.updates.size else 0,
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (tabs.size > 1) {
                FluidGlassNavigationBar(
                    tabs = navTabs,
                    selectedIndex = pagerState.currentPage,
                    onSelect = { index ->
                        val tab = tabs[index]
                        if (tab == MainTab.Search && pagerState.currentPage == index) {
                            searchFocusRequestId += 1
                        } else {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        val bottomPadding = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (tabs[page]) {
                    MainTab.Today -> TodayTab(
                        viewModel = todayViewModel,
                        bottomPadding = bottomPadding,
                        onOpenArticle = { navigator.push(Route.TodayArticle(it.rId)) },
                        onOpenApp = onOpenDetail,
                    )

                    MainTab.Games -> CategoryTab(
                        category = AppCategory.GAMES,
                        viewModel = categoryViewModel,
                        bottomPadding = bottomPadding,
                        onOpenDetail = onOpenDetail,
                        isCurrentPage = pagerState.currentPage == page,
                    )

                    MainTab.Apps -> CategoryTab(
                        category = AppCategory.APPS,
                        viewModel = categoryViewModel,
                        bottomPadding = bottomPadding,
                        onOpenDetail = onOpenDetail,
                        isCurrentPage = pagerState.currentPage == page,
                    )

                    MainTab.Updates -> UpdatesTab(
                        viewModel = updatesViewModel,
                        bottomPadding = bottomPadding,
                        onOpenDetail = onOpenDetail,
                        onRequestAppListPermission = recheckAfterAppListPermission,
                        isCurrentPage = pagerState.currentPage == page,
                    )

                    MainTab.Search -> SearchTab(
                        viewModel = searchViewModel,
                        bottomPadding = bottomPadding,
                        onOpenDetail = onOpenDetail,
                        isCurrentPage = pagerState.currentPage == page,
                        focusRequestId = searchFocusRequestId,
                    )

                    MainTab.Settings -> SettingsTab(
                        updatesViewModel = updatesViewModel,
                        installerViewModel = installerSettingsViewModel,
                        appUpdateViewModel = appUpdateViewModel,
                        bottomPadding = bottomPadding,
                        onOpenTheme = { navigator.push(Route.ThemeSettings) },
                        onOpenInstaller = { navigator.push(Route.InstallerSettings) },
                        onOpenDeviceProfile = { navigator.push(Route.DeviceProfile) },
                        onOpenInstalledApps = { navigator.push(Route.InstalledApps) },
                        onOpenDownloading = { navigator.push(Route.DownloadingApps) },
                        onOpenSavedPackages = { navigator.push(Route.SavedPackages) },
                        onOpenIgnored = { navigator.push(Route.IgnoredApps) },
                        onOpenManualUpdate = { navigator.push(Route.ManualUpdate) },
                        onOpenUpdateHistory = { navigator.push(Route.UpdateHistory) },
                        onOpenAbout = { navigator.push(Route.About) },
                    )
                }
            }
        }
    }
}
