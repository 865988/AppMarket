package top.app.market.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPasteSearch
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.preference.FDroidMirror
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.resources.Res
import top.app.market.resources.about
import top.app.market.resources.about_summary
import top.app.market.resources.app_detail
import top.app.market.resources.cancel
import top.app.market.resources.category_source
import top.app.market.resources.category_source_summary
import top.app.market.resources.check_for_updates
import top.app.market.resources.checking_for_updates
import top.app.market.resources.clipboard_link_detect
import top.app.market.resources.clipboard_link_detect_summary
import top.app.market.resources.device_profile
import top.app.market.resources.device_profile_summary
import top.app.market.resources.downloading_apps
import top.app.market.resources.downloading_apps_summary
import top.app.market.resources.fdroid_mirror
import top.app.market.resources.fdroid_mirror_nju
import top.app.market.resources.fdroid_mirror_official
import top.app.market.resources.fdroid_mirror_summary
import top.app.market.resources.fdroid_mirror_tuna
import top.app.market.resources.filter_quick_games
import top.app.market.resources.filter_quick_games_summary
import top.app.market.resources.filter_reservation_apps
import top.app.market.resources.filter_reservation_apps_summary
import top.app.market.resources.focus_notification_optimization
import top.app.market.resources.general
import top.app.market.resources.home_page
import top.app.market.resources.home_page_summary
import top.app.market.resources.ignored_apps
import top.app.market.resources.ignored_apps_summary
import top.app.market.resources.installed_apps
import top.app.market.resources.installed_apps_summary
import top.app.market.resources.installer_delta_fallback_notice
import top.app.market.resources.installer_delta_fallback_notice_summary
import top.app.market.resources.installer_delta_update
import top.app.market.resources.installer_delta_update_summary
import top.app.market.resources.installer_section
import top.app.market.resources.installer_section_summary
import top.app.market.resources.language
import top.app.market.resources.language_en
import top.app.market.resources.language_summary
import top.app.market.resources.language_system
import top.app.market.resources.language_zh_cn
import top.app.market.resources.language_zh_hk
import top.app.market.resources.language_zh_tw
import top.app.market.resources.manual_update
import top.app.market.resources.manual_update_summary
import top.app.market.resources.nav_apps
import top.app.market.resources.nav_games
import top.app.market.resources.nav_search
import top.app.market.resources.nav_settings
import top.app.market.resources.nav_today
import top.app.market.resources.nav_updates
import top.app.market.resources.prefetch_app_details
import top.app.market.resources.prefetch_app_details_summary
import top.app.market.resources.remove_search_ads
import top.app.market.resources.remove_search_ads_summary
import top.app.market.resources.saved_packages
import top.app.market.resources.saved_packages_summary
import top.app.market.resources.search_sources
import top.app.market.resources.search_sources_summary
import top.app.market.resources.settings_section_download_install
import top.app.market.resources.show_app_comments
import top.app.market.resources.show_app_comments_summary
import top.app.market.resources.show_promotions
import top.app.market.resources.show_promotions_summary
import top.app.market.resources.show_same_developer
import top.app.market.resources.show_same_developer_summary
import top.app.market.resources.show_system_apps
import top.app.market.resources.show_system_apps_summary
import top.app.market.resources.strip_name_subtitle
import top.app.market.resources.strip_name_subtitle_summary
import top.app.market.resources.theme
import top.app.market.resources.theme_summary
import top.app.market.resources.today_source
import top.app.market.resources.today_source_summary
import top.app.market.resources.update_history
import top.app.market.resources.update_history_summary
import top.app.market.resources.update_source
import top.app.market.resources.update_source_summary
import top.app.market.resources.xiaomi_island_optimization
import top.app.market.resources.xiaomi_island_optimization_summary
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.GlassOptionSheet
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.GlassSwitchRow
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.appSourceLabel
import top.app.market.viewmodel.AppUpdateViewModel
import top.app.market.viewmodel.InstallerSettingsViewModel
import top.app.market.viewmodel.UpdatesViewModel

private enum class SettingsSheet {
    TodaySource,
    CategorySource,
    UpdateSource,
    SearchSource,
    FDroidMirror,
    HomePage,
    Language,
}

@Composable
fun SettingsTab(
    updatesViewModel: UpdatesViewModel,
    installerViewModel: InstallerSettingsViewModel,
    appUpdateViewModel: AppUpdateViewModel,
    bottomPadding: Dp,
    onOpenTheme: () -> Unit,
    onOpenInstaller: () -> Unit,
    onOpenDeviceProfile: () -> Unit,
    onOpenInstalledApps: () -> Unit,
    onOpenDownloading: () -> Unit,
    onOpenSavedPackages: () -> Unit,
    onOpenIgnored: () -> Unit,
    onOpenManualUpdate: () -> Unit,
    onOpenUpdateHistory: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val themePreferences = koinInject<ThemePreferencesRepository>()
    val enabledTabs by themePreferences.enabledTabs.collectAsStateWithLifecycle()
    val appLanguage by themePreferences.appLanguage.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val updatesState by updatesViewModel.uiState.collectAsStateWithLifecycle()
    val installerState by installerViewModel.uiState.collectAsStateWithLifecycle()
    val isCheckingAppUpdate by appUpdateViewModel.isChecking.collectAsStateWithLifecycle()
    val availableAppUpdate by appUpdateViewModel.availableRelease.collectAsStateWithLifecycle()
    val homePage by updatesViewModel.homePage.collectAsStateWithLifecycle()
    val searchSources by updatesViewModel.searchSources.collectAsStateWithLifecycle()
    val todaySource by updatesViewModel.todaySource.collectAsStateWithLifecycle()
    val categorySource by updatesViewModel.categorySource.collectAsStateWithLifecycle()
    val selectedUpdateSource by updatesViewModel.updateSource.collectAsStateWithLifecycle()
    val fdroidMirror by updatesViewModel.fdroidMirror.collectAsStateWithLifecycle()
    val showAppComments by updatesViewModel.showAppComments.collectAsStateWithLifecycle()
    val showSameDeveloper by updatesViewModel.showSameDeveloper.collectAsStateWithLifecycle()
    val showPromotions by updatesViewModel.showPromotions.collectAsStateWithLifecycle()
    val prefetchAppDetails by updatesViewModel.prefetchAppDetails.collectAsStateWithLifecycle()
    val stripAppNameSubtitle by updatesViewModel.stripAppNameSubtitle.collectAsStateWithLifecycle()
    val detectClipboardLinks by updatesViewModel.detectClipboardLinks.collectAsStateWithLifecycle()
    val uiPlatform = koinInject<top.app.market.platform.UiPlatform>()
    val topToast = top.app.market.ui.component.LocalTopToast.current
    var cacheSizeBytes by remember { mutableStateOf<Long?>(null) }
    var clearingCache by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        cacheSizeBytes = uiPlatform.calculateCacheSizeBytes()
    }

    val listState = rememberLazyListState()
    val selectedSource = AppSource.entries.firstOrNull { it in searchSources } ?: AppSource.Default.first()
    val searchCapabilities = selectedSource.capabilities
    val showSearchFilters = searchCapabilities.supportsSearchAdsFilter ||
        searchCapabilities.supportsQuickAppFilter ||
        searchCapabilities.supportsReservationFilter

    val sourceOptions = AppSource.entries
    val updateSourceOptions = remember { AppSource.entries.filter { it.capabilities.supportsUpdates } }
    val todaySourceOptions = remember { AppSource.entries.filter { it.capabilities.supportsTodayFeed } }
    val categorySourceOptions = AppSource.CategorySources
    val mirrorOptions = FDroidMirror.entries
    val mirrorLabels = listOf(
        stringResource(Res.string.fdroid_mirror_nju),
        stringResource(Res.string.fdroid_mirror_tuna),
        stringResource(Res.string.fdroid_mirror_official),
    )
    val tabOrder by themePreferences.tabOrder.collectAsStateWithLifecycle()
    val homePageOptions = remember(enabledTabs, tabOrder) {
        val permanent = setOf("updates", "search", "settings")
        val byToken = HomePage.entries.associateBy { it.token }
        buildList {
            tabOrder.forEach { token ->
                if (token in permanent || token in enabledTabs) {
                    byToken[token]?.let(::add)
                }
            }
            HomePage.entries.forEach { page ->
                if (page !in this && (page.token in permanent || page.token in enabledTabs)) {
                    add(page)
                }
            }
        }
    }
    val languageOptions = remember {
        listOf(
            LanguageOption(null, Res.string.language_system),
            LanguageOption("zh-TW", Res.string.language_zh_tw),
            LanguageOption("zh-HK", Res.string.language_zh_hk),
            LanguageOption("zh-CN", Res.string.language_zh_cn),
            LanguageOption("en", Res.string.language_en),
        )
    }

    var activeSheet by remember { mutableStateOf<SettingsSheet?>(null) }

    MainTabScaffold(
        title = stringResource(Res.string.nav_settings),
        bottomPadding = bottomPadding,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PageHorizontalPadding,
                end = PageHorizontalPadding,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "sources-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassPreferenceRow(
                        title = stringResource(Res.string.today_source),
                        summary = stringResource(Res.string.today_source_summary),
                        value = appSourceLabel(todaySource),
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { activeSheet = SettingsSheet.TodaySource },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.category_source),
                        summary = stringResource(Res.string.category_source_summary),
                        value = appSourceLabel(categorySource),
                        icon = Icons.Rounded.Category,
                        onClick = { activeSheet = SettingsSheet.CategorySource },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.update_source),
                        summary = stringResource(Res.string.update_source_summary),
                        value = appSourceLabel(selectedUpdateSource),
                        icon = Icons.Rounded.SystemUpdate,
                        onClick = { activeSheet = SettingsSheet.UpdateSource },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.search_sources),
                        summary = stringResource(Res.string.search_sources_summary),
                        value = appSourceLabel(selectedSource),
                        icon = Icons.Rounded.Search,
                        onClick = { activeSheet = SettingsSheet.SearchSource },
                    )
                    if (selectedSource == AppSource.FDROID) {
                        GlassDivider()
                        GlassPreferenceRow(
                            title = stringResource(Res.string.fdroid_mirror),
                            summary = stringResource(Res.string.fdroid_mirror_summary),
                            value = mirrorLabels[mirrorOptions.indexOf(fdroidMirror).coerceAtLeast(0)],
                            icon = Icons.Rounded.Storage,
                            onClick = { activeSheet = SettingsSheet.FDroidMirror },
                        )
                    }
                }
            }

            item(key = "section-updates") {
                GlassSectionTitle(text = stringResource(Res.string.nav_updates))
            }
            item(key = "updates-card") {
                val deltaSupported =
                    installerState.deltaUpdateSupported && selectedUpdateSource.capabilities.supportsDeltaUpdates
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSwitchRow(
                        title = stringResource(Res.string.show_system_apps),
                        summary = stringResource(Res.string.show_system_apps_summary),
                        checked = updatesState.showSystemUpdates,
                        onCheckedChange = updatesViewModel::setShowSystemUpdates,
                        icon = Icons.Rounded.Apps,
                    )
                    if (deltaSupported) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.installer_delta_update),
                            summary = stringResource(Res.string.installer_delta_update_summary),
                            checked = installerState.deltaUpdateEnabled,
                            onCheckedChange = installerViewModel::setDeltaUpdateEnabled,
                            icon = Icons.Rounded.CloudDownload,
                        )
                        if (installerState.deltaUpdateEnabled) {
                            GlassDivider()
                            GlassSwitchRow(
                                title = stringResource(Res.string.installer_delta_fallback_notice),
                                summary = stringResource(Res.string.installer_delta_fallback_notice_summary),
                                checked = installerState.deltaFallbackNoticeEnabled,
                                onCheckedChange = installerViewModel::setDeltaFallbackNoticeEnabled,
                                icon = Icons.Rounded.NotificationsActive,
                            )
                        }
                    }
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.ignored_apps),
                        summary = stringResource(Res.string.ignored_apps_summary),
                        icon = Icons.Rounded.Block,
                        onClick = onOpenIgnored,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.manual_update),
                        summary = stringResource(Res.string.manual_update_summary),
                        icon = Icons.Rounded.Tune,
                        onClick = onOpenManualUpdate,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.update_history),
                        summary = stringResource(Res.string.update_history_summary),
                        icon = Icons.Rounded.History,
                        onClick = onOpenUpdateHistory,
                    )
                }
            }

            if (showSearchFilters) {
                item(key = "section-search-filters") {
                    GlassSectionTitle(text = stringResource(Res.string.nav_search))
                }
                item(key = "search-filters-card") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        var hasRow = false
                        if (searchCapabilities.supportsSearchAdsFilter) {
                            GlassSwitchRow(
                                title = stringResource(Res.string.remove_search_ads),
                                summary = stringResource(Res.string.remove_search_ads_summary),
                                checked = updatesState.removeSearchAds,
                                onCheckedChange = updatesViewModel::setRemoveSearchAds,
                                icon = Icons.Rounded.FilterAlt,
                            )
                            hasRow = true
                        }
                        if (searchCapabilities.supportsQuickAppFilter) {
                            if (hasRow) GlassDivider()
                            GlassSwitchRow(
                                title = stringResource(Res.string.filter_quick_games),
                                summary = stringResource(Res.string.filter_quick_games_summary),
                                checked = updatesState.filterQuickGames,
                                onCheckedChange = updatesViewModel::setFilterQuickGames,
                                icon = Icons.Rounded.FilterAlt,
                            )
                            hasRow = true
                        }
                        if (searchCapabilities.supportsReservationFilter) {
                            if (hasRow) GlassDivider()
                            GlassSwitchRow(
                                title = stringResource(Res.string.filter_reservation_apps),
                                summary = stringResource(Res.string.filter_reservation_apps_summary),
                                checked = updatesState.filterReservationApps,
                                onCheckedChange = updatesViewModel::setFilterReservationApps,
                                icon = Icons.Rounded.FilterAlt,
                            )
                        }
                    }
                }
            }

            item(key = "section-app-detail") {
                GlassSectionTitle(text = stringResource(Res.string.app_detail))
            }
            item(key = "app-detail-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSwitchRow(
                        title = stringResource(Res.string.prefetch_app_details),
                        summary = stringResource(Res.string.prefetch_app_details_summary),
                        checked = prefetchAppDetails,
                        onCheckedChange = updatesViewModel::setPrefetchAppDetails,
                        icon = Icons.Rounded.CloudDownload,
                    )
                    if (searchCapabilities.supportsPromotions) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.show_promotions),
                            summary = stringResource(Res.string.show_promotions_summary),
                            checked = showPromotions,
                            onCheckedChange = updatesViewModel::setShowPromotions,
                        )
                    }
                    if (searchCapabilities.supportsComments) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.show_app_comments),
                            summary = stringResource(Res.string.show_app_comments_summary),
                            checked = showAppComments,
                            onCheckedChange = updatesViewModel::setShowAppComments,
                        )
                    }
                    if (searchCapabilities.supportsSameDeveloperApps) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.show_same_developer),
                            summary = stringResource(Res.string.show_same_developer_summary),
                            checked = showSameDeveloper,
                            onCheckedChange = updatesViewModel::setShowSameDeveloper,
                        )
                    }
                }
            }

            item(key = "section-download-install") {
                GlassSectionTitle(text = stringResource(Res.string.settings_section_download_install))
            }
            item(key = "download-install-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassPreferenceRow(
                        title = stringResource(Res.string.downloading_apps),
                        summary = stringResource(Res.string.downloading_apps_summary),
                        icon = Icons.Rounded.Download,
                        onClick = onOpenDownloading,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.installed_apps),
                        summary = stringResource(Res.string.installed_apps_summary),
                        icon = Icons.Rounded.Apps,
                        onClick = onOpenInstalledApps,
                    )
                    if (installerState.installationSupported) {
                        GlassDivider()
                        GlassPreferenceRow(
                            title = stringResource(Res.string.saved_packages),
                            summary = stringResource(Res.string.saved_packages_summary),
                            icon = Icons.Rounded.FolderZip,
                            onClick = onOpenSavedPackages,
                        )
                        GlassDivider()
                        GlassPreferenceRow(
                            title = stringResource(Res.string.installer_section),
                            summary = stringResource(Res.string.installer_section_summary),
                            icon = Icons.Rounded.Build,
                            onClick = onOpenInstaller,
                        )
                        if (installerState.focusNotificationSupported) {
                            GlassDivider()
                            GlassSwitchRow(
                                title = stringResource(
                                    if (installerState.xiaomiIslandSupported) {
                                        Res.string.xiaomi_island_optimization
                                    } else {
                                        Res.string.focus_notification_optimization
                                    },
                                ),
                                summary = stringResource(Res.string.xiaomi_island_optimization_summary),
                                checked = installerState.xiaomiIslandOptimizationEnabled,
                                onCheckedChange = installerViewModel::setXiaomiIslandOptimizationEnabled,
                                icon = Icons.Rounded.NotificationsActive,
                            )
                        }
                    }
                }
            }

            item(key = "section-general") {
                GlassSectionTitle(text = stringResource(Res.string.general))
            }
            item(key = "general-card") {
                val currentLanguageLabel = stringResource(
                    (languageOptions.firstOrNull { it.code == appLanguage } ?: languageOptions.first()).titleRes,
                )
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassPreferenceRow(
                        title = stringResource(Res.string.home_page),
                        summary = stringResource(Res.string.home_page_summary),
                        value = stringResource(homePage.labelRes),
                        icon = Icons.Rounded.Home,
                        onClick = { activeSheet = SettingsSheet.HomePage },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.language),
                        summary = stringResource(Res.string.language_summary),
                        value = currentLanguageLabel,
                        icon = Icons.Rounded.Language,
                        onClick = { activeSheet = SettingsSheet.Language },
                    )
                    GlassDivider()
                    GlassSwitchRow(
                        title = stringResource(Res.string.strip_name_subtitle),
                        summary = stringResource(Res.string.strip_name_subtitle_summary),
                        checked = stripAppNameSubtitle,
                        onCheckedChange = updatesViewModel::setStripAppNameSubtitle,
                        icon = Icons.Rounded.TextFields,
                    )
                    GlassDivider()
                    GlassSwitchRow(
                        title = stringResource(Res.string.clipboard_link_detect),
                        summary = stringResource(Res.string.clipboard_link_detect_summary),
                        checked = detectClipboardLinks,
                        onCheckedChange = updatesViewModel::setDetectClipboardLinks,
                        icon = Icons.Rounded.ContentPasteSearch,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.device_profile),
                        summary = stringResource(Res.string.device_profile_summary),
                        icon = Icons.Rounded.PhoneAndroid,
                        onClick = onOpenDeviceProfile,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.theme),
                        summary = stringResource(Res.string.theme_summary),
                        icon = Icons.Rounded.Palette,
                        onClick = onOpenTheme,
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = "清理缓存",
                        summary = when {
                            clearingCache -> "正在清理缓存…"
                            cacheSizeBytes == null -> "正在计算缓存大小…"
                            else -> "图片缓存与临时安装包 · 当前占用 ${top.app.market.ui.util.formatSize(cacheSizeBytes ?: 0L)}"
                        },
                        icon = Icons.Rounded.CleaningServices,
                        trailing = if (clearingCache) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            if (!clearingCache) showClearCacheDialog = true
                        },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.check_for_updates),
                        summary = if (isCheckingAppUpdate) {
                            stringResource(Res.string.checking_for_updates)
                        } else {
                            "当前版本 v${misc.VersionInfo.VERSION_NAME}"
                        },
                        icon = Icons.Rounded.SystemUpdate,
                        trailing = when {
                            isCheckingAppUpdate -> {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                }
                            }
                            availableAppUpdate != null -> {
                                {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFF3B30)),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            else -> null
                        },
                        onClick = {
                            if (!isCheckingAppUpdate) {
                                appUpdateViewModel.checkForUpdate(
                                    misc.VersionInfo.VERSION_NAME,
                                    manual = true,
                                )
                            }
                        },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = stringResource(Res.string.about),
                        summary = stringResource(Res.string.about_summary),
                        icon = Icons.Rounded.Info,
                        onClick = onOpenAbout,
                    )
                }
            }
        }
    }

    if (showClearCacheDialog) {
        top.app.market.ui.component.GlassConfirmDialog(
            visible = true,
            title = "清理缓存",
            text = "将清除图片缓存与未安装的临时安装包（当前占用 ${top.app.market.ui.util.formatSize(cacheSizeBytes ?: 0L)}），不影响已保存的设置与已下载到 Download 的安装包。",
            confirmText = "清理",
            dismissText = stringResource(Res.string.cancel),
            onConfirm = {
                showClearCacheDialog = false
                if (!clearingCache) {
                    clearingCache = true
                    coroutineScope.launch {
                        val freed = uiPlatform.clearAppCache()
                        cacheSizeBytes = uiPlatform.calculateCacheSizeBytes()
                        clearingCache = false
                        val msg = if (freed > 0L) {
                            "已清理缓存，释放 ${top.app.market.ui.util.formatSize(freed)}"
                        } else {
                            "当前没有可清理的缓存"
                        }
                        topToast?.show(msg) ?: uiPlatform.showToast(msg)
                    }
                }
            },
            onDismiss = { showClearCacheDialog = false },
        )
    }

    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.TodaySource,
        title = stringResource(Res.string.today_source),
        options = todaySourceOptions.map { appSourceLabel(it) },
        selectedIndex = todaySourceOptions.indexOf(todaySource).coerceAtLeast(0),
        onSelect = { updatesViewModel.setTodaySource(todaySourceOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.CategorySource,
        title = stringResource(Res.string.category_source),
        options = categorySourceOptions.map { appSourceLabel(it) },
        selectedIndex = categorySourceOptions.indexOf(categorySource).coerceAtLeast(0),
        onSelect = { updatesViewModel.setCategorySource(categorySourceOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.UpdateSource,
        title = stringResource(Res.string.update_source),
        options = updateSourceOptions.map { appSourceLabel(it) },
        selectedIndex = updateSourceOptions.indexOf(selectedUpdateSource).coerceAtLeast(0),
        onSelect = { updatesViewModel.setUpdateSource(updateSourceOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.SearchSource,
        title = stringResource(Res.string.search_sources),
        options = sourceOptions.map { appSourceLabel(it) },
        selectedIndex = sourceOptions.indexOf(selectedSource).coerceAtLeast(0),
        onSelect = { updatesViewModel.setSearchSource(sourceOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.FDroidMirror,
        title = stringResource(Res.string.fdroid_mirror),
        options = mirrorLabels,
        selectedIndex = mirrorOptions.indexOf(fdroidMirror).coerceAtLeast(0),
        onSelect = { updatesViewModel.setFDroidMirror(mirrorOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.HomePage,
        title = stringResource(Res.string.home_page),
        options = homePageOptions.map { stringResource(it.labelRes) },
        selectedIndex = homePageOptions.indexOf(homePage).coerceAtLeast(0),
        onSelect = { updatesViewModel.setHomePage(homePageOptions[it]) },
        onDismiss = { activeSheet = null },
    )
    GlassOptionSheet(
        visible = activeSheet == SettingsSheet.Language,
        title = stringResource(Res.string.language),
        options = languageOptions.map { stringResource(it.titleRes) },
        selectedIndex = languageOptions.indexOfFirst { it.code == appLanguage }.takeIf { it >= 0 } ?: 0,
        onSelect = { index ->
            coroutineScope.launch {
                themePreferences.setAppLanguage(languageOptions[index].code)
            }
        },
        onDismiss = { activeSheet = null },
    )
}

private val HomePage.labelRes: StringResource
    get() = when (this) {
        HomePage.UPDATES -> Res.string.nav_updates
        HomePage.SEARCH -> Res.string.nav_search
        HomePage.TODAY -> Res.string.nav_today
        HomePage.GAMES -> Res.string.nav_games
        HomePage.APPS -> Res.string.nav_apps
        HomePage.SETTINGS -> Res.string.nav_settings
    }

private data class LanguageOption(
    val code: String?,
    val titleRes: StringResource,
)
