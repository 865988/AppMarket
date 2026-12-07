package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.installed.InstalledPackage
import top.app.market.domain.model.market.AppSource
import top.app.market.platform.UiPlatform
import top.app.market.platform.installedAppIconUri
import top.app.market.resources.Res
import top.app.market.resources.app_list_permission_refresh_hint
import top.app.market.resources.app_list_permission_required
import top.app.market.resources.cancel
import top.app.market.resources.copy_package_name
import top.app.market.resources.game_category_all
import top.app.market.resources.go_to_settings
import top.app.market.resources.installed_apps
import top.app.market.resources.installed_apps_count
import top.app.market.resources.installed_apps_empty
import top.app.market.resources.installed_apps_search_hint
import top.app.market.resources.more_options
import top.app.market.resources.nav_apps
import top.app.market.resources.open
import top.app.market.resources.package_name_copied
import top.app.market.resources.retry
import top.app.market.resources.system_app_tag
import top.app.market.resources.uninstall
import top.app.market.resources.update_check_failed
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassChip
import top.app.market.ui.component.GlassSearchBar
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SmallTagBadge
import top.app.market.viewmodel.InstalledAppsViewModel

private enum class InstalledAppsContent { Loading, PermissionRequired, Error, List }

private enum class InstalledAppFilter { USER, ALL, SYSTEM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledAppsScreen(
    viewModel: InstalledAppsViewModel,
    onOpenDetail: (InstalledPackage, AppSource) -> Unit,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copiedToast = stringResource(Res.string.package_name_copied)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    var filter by rememberSaveable {
        mutableStateOf(if (state.showSystemApps) InstalledAppFilter.ALL else InstalledAppFilter.USER)
    }
    var isRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(state.appListPermissionRequired) {
        if (state.appListPermissionRequired && state.query.isNotEmpty()) {
            viewModel.setQuery("")
        }
    }

    LaunchedEffect(state.loading, state.apps, state.loadFailed, state.appListPermissionRequired) {
        if (!state.loading) {
            isRefreshing = false
        }
    }

    val displayedApps = remember(state.apps, filter) {
        when (filter) {
            InstalledAppFilter.SYSTEM -> state.apps.filter { it.isSystemApp }
            InstalledAppFilter.USER, InstalledAppFilter.ALL -> state.apps
        }
    }

    val dismissSearch: () -> Unit = {
        viewModel.setQuery("")
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val searchNavState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = searchNavState,
        isBackEnabled = state.query.isNotEmpty() && !state.appListPermissionRequired,
        onBackCompleted = dismissSearch,
    )

    val searchHint = stringResource(Res.string.installed_apps_search_hint)
    val cancelLabel = stringResource(Res.string.cancel)

    MarketScaffold(
        title = stringResource(Res.string.installed_apps),
        onBack = onBack,
        bottomContent = if (!state.appListPermissionRequired) {
            {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PageHorizontalPadding)
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassSearchBar(
                        query = state.query,
                        onQueryChange = viewModel::setQuery,
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                        placeholder = searchHint,
                        cancelText = cancelLabel,
                        onCancel = dismissSearch,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassChip(
                            label = stringResource(Res.string.nav_apps),
                            selected = filter == InstalledAppFilter.USER,
                            onClick = {
                                filter = InstalledAppFilter.USER
                                viewModel.setShowSystemApps(false)
                            },
                        )
                        GlassChip(
                            label = stringResource(Res.string.game_category_all),
                            selected = filter == InstalledAppFilter.ALL,
                            onClick = {
                                filter = InstalledAppFilter.ALL
                                viewModel.setShowSystemApps(true)
                            },
                        )
                        GlassChip(
                            label = stringResource(Res.string.system_app_tag),
                            selected = filter == InstalledAppFilter.SYSTEM,
                            onClick = {
                                filter = InstalledAppFilter.SYSTEM
                                viewModel.setShowSystemApps(true)
                            },
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = stringResource(Res.string.installed_apps_count, displayedApps.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            null
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
            end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
            top = innerPadding.calculateTopPadding() + PageVerticalPadding,
            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
        )
        val contentState = when {
            state.loading -> InstalledAppsContent.Loading
            state.appListPermissionRequired -> InstalledAppsContent.PermissionRequired
            state.loadFailed -> InstalledAppsContent.Error
            else -> InstalledAppsContent.List
        }

        Crossfade(
            targetState = contentState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            label = "installed-apps",
        ) { target ->
            when (target) {
                InstalledAppsContent.Loading -> LoadingBox(
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                )

                InstalledAppsContent.PermissionRequired -> Box(
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MarketEmptyState(
                            title = stringResource(Res.string.app_list_permission_required),
                            subtitle = stringResource(Res.string.app_list_permission_refresh_hint),
                            actionText = stringResource(Res.string.go_to_settings),
                            onAction = { uiPlatform.openAppSettings() },
                        )
                        TextButton(onClick = { viewModel.reload() }) {
                            Text(
                                text = stringResource(Res.string.retry),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                InstalledAppsContent.Error -> MarketEmptyState(
                    title = stringResource(Res.string.update_check_failed),
                    actionText = stringResource(Res.string.retry),
                    onAction = { viewModel.reload() },
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                )

                InstalledAppsContent.List -> PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        viewModel.reload(showLoading = false)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                            end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                            top = PageVerticalPadding,
                            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (displayedApps.isEmpty()) {
                            item(key = "empty") {
                                MarketEmptyState(
                                    title = stringResource(Res.string.installed_apps_empty),
                                    modifier = Modifier.fillParentMaxHeight(0.75f),
                                )
                            }
                        } else {
                            items(
                                items = displayedApps,
                                key = { pkg -> pkg.packageName },
                            ) { pkg ->
                                InstalledAppRow(
                                    pkg = pkg,
                                    onOpenDetail = { onOpenDetail(pkg, state.preferredSource) },
                                    onOpenApp = { viewModel.openApp(pkg) },
                                    onCopyPackageName = { viewModel.copyPackageName(pkg, copiedToast) },
                                    onUninstall = { viewModel.uninstallApp(pkg) },
                                    modifier = Modifier.animateItem(placementSpec = null),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    pkg: InstalledPackage,
    onOpenDetail: () -> Unit,
    onOpenApp: () -> Unit,
    onCopyPackageName: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = pkg.displayName.ifBlank { pkg.packageName }
    val versionLine = remember(pkg.versionName, pkg.versionCode) {
        if (pkg.versionName.isNotBlank()) {
            "${pkg.versionName} (${pkg.versionCode})"
        } else {
            pkg.versionCode.toString()
        }
    }
    var showMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpenDetail,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                url = installedAppIconUri(pkg.packageName),
                size = 48.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (pkg.isSystemApp) {
                        SmallTagBadge(
                            text = stringResource(Res.string.system_app_tag),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Text(
                    text = pkg.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = versionLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(Res.string.more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.open)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onOpenApp()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.copy_package_name)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onCopyPackageName()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(Res.string.uninstall),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onUninstall()
                        },
                    )
                }
            }
        }
    }
}
