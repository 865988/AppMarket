package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.clear_history
import top.app.market.resources.nav_search
import top.app.market.resources.no_results
import top.app.market.resources.open
import top.app.market.resources.reserve
import top.app.market.resources.search_hint
import top.app.market.resources.search_history
import top.app.market.resources.update
import top.app.market.ui.component.AppRow
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassChip
import top.app.market.ui.component.GlassSearchBar
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.rememberPlayUpdateGuard
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.navigation.AppDetailPreloadManager
import top.app.market.ui.util.installActionText
import top.app.market.viewmodel.SearchUiState
import top.app.market.viewmodel.SearchViewModel

@Composable
fun SearchTab(
    viewModel: SearchViewModel,
    bottomPadding: Dp,
    onOpenDetail: (MarketAppInfo) -> Unit,
    isCurrentPage: Boolean = true,
    focusRequestId: Int = 0,
) {
    val preloadManager = koinInject<AppDetailPreloadManager>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val itemsByKey = remember(state.results) { state.results.associate { it.app.packageName as Any to it.app } }
    LaunchedEffect(isCurrentPage, listState, itemsByKey) {
        if (!isCurrentPage || itemsByKey.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { itemsByKey[it.key] }
        }
            .distinctUntilChanged()
            .collectLatest { visibleApps ->
                if (visibleApps.isNotEmpty()) {
                    delay(250L)
                    preloadManager.prefetchVisible(visibleApps)
                }
            }
    }

    // Infinite scroll: fire on entering the bottom zone; distinctUntilChanged stops a stale "at bottom"
    // from re-firing after a new search.
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom -> if (atBottom) viewModel.loadMore() }
    }
    // Reset scroll to top on every completed search (epoch changes even for a same-keyword re-search).
    LaunchedEffect(state.searchEpoch) {
        if (state.searchEpoch > 0) listState.scrollToItem(0)
    }

    var searchFocused by remember { mutableStateOf(false) }
    val searchActive = searchFocused || state.keyword.isNotEmpty()
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var handledFocusRequestId by remember { mutableIntStateOf(focusRequestId) }

    val dismissSearchInput: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val cancelSearch: () -> Unit = {
        viewModel.clearSearch()
        dismissSearchInput()
    }

    LaunchedEffect(focusRequestId, isCurrentPage) {
        if (isCurrentPage && focusRequestId != handledFocusRequestId) {
            handledFocusRequestId = focusRequestId
            withFrameNanos { }
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    // 滑动搜索结果列表时自动收起键盘，不退出搜索态
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) dismissSearchInput()
            }
    }

    // 离开搜索页时收起键盘
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) {
            dismissSearchInput()
        }
    }

    // While a search is active, Back clears it first (taking priority over the pager's
    // back-to-home handler); only once there is no active search does Back fall through.
    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = isCurrentPage && searchActive,
        onBackCompleted = cancelSearch,
    )

    MainTabScaffold(
        title = stringResource(Res.string.nav_search),
        bottomPadding = bottomPadding,
        bottomContent = {
            GlassSearchBar(
                query = state.keyword,
                onQueryChange = viewModel::setKeyword,
                onSearch = {
                    viewModel.runSearch()
                    dismissSearchInput()
                },
                placeholder = stringResource(Res.string.search_hint),
                cancelText = stringResource(Res.string.cancel),
                onCancel = cancelSearch,
                focusRequester = focusRequester,
                onFocusChanged = { searchFocused = it },
                modifier = Modifier
                    .padding(horizontal = PageHorizontalPadding)
                    .padding(bottom = 8.dp),
            )
        },
    ) { innerPadding ->
        val contentPadding = PaddingValues(
            start = PageHorizontalPadding,
            end = PageHorizontalPadding,
            top = innerPadding.calculateTopPadding() + PageVerticalPadding,
            bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
        )
        Crossfade(
            targetState = state.loading && state.results.isEmpty(),
            modifier = Modifier.fillMaxSize(),
            label = "search",
        ) { fullScreenLoading ->
            if (fullScreenLoading) {
                LoadingBox(
                    Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                )
            } else {
                SearchResultsList(
                    state = state,
                    listState = listState,
                    downloadStates = downloadStates,
                    contentPadding = contentPadding,
                    viewModel = viewModel,
                    onSearchHistory = { item ->
                        viewModel.searchWith(item)
                        dismissSearchInput()
                    },
                    onOpenDetail = onOpenDetail,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchResultsList(
    state: SearchUiState,
    listState: LazyListState,
    downloadStates: State<Map<String, DownloadState>>,
    contentPadding: PaddingValues,
    viewModel: SearchViewModel,
    onSearchHistory: (String) -> Unit,
    onOpenDetail: (MarketAppInfo) -> Unit,
) {
    val installText = installActionText()
    val updateText = stringResource(Res.string.update)
    val openText = stringResource(Res.string.open)
    val reserveText = stringResource(Res.string.reserve)
    val noResults = stringResource(Res.string.no_results)
    val guardUpdate = rememberPlayUpdateGuard()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = contentPadding,
    ) {
        if (state.loading && state.results.isNotEmpty()) {
            item(key = "loading") { LoadingBox() }
        }
        if (state.errorMessage.isNotEmpty()) {
            item(key = "error") {
                MarketEmptyState(
                    title = state.errorMessage,
                    modifier = if (state.results.isEmpty()) {
                        Modifier.fillParentMaxHeight(0.75f)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    },
                )
            }
        } else if (state.showNoResults) {
            item(key = "empty") {
                MarketEmptyState(
                    title = noResults,
                    modifier = Modifier.fillParentMaxHeight(0.75f),
                )
            }
        }

        if (state.results.isEmpty() && state.keyword.isBlank() && state.history.isNotEmpty()) {
            item(key = "history") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(Res.string.search_history),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = viewModel::clearHistory,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(Res.string.clear_history),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.history.forEach { query ->
                                GlassChip(
                                    label = query,
                                    selected = false,
                                    onClick = { onSearchHistory(query) },
                                )
                            }
                        }
                    }
                }
            }
        }

        items(state.results, key = { it.app.packageName }) { item ->
            val app = item.app
            val packageName = app.packageName
            val downloadState by remember(packageName) {
                derivedStateOf { downloadStates.value[packageName] }
            }
            AppRow(
                app = app,
                modifier = Modifier.animateItem(placementSpec = null),
                actionText = when (item.actionKind) {
                    AppActionKind.INSTALL -> installText
                    AppActionKind.UPDATE -> updateText
                    AppActionKind.OPEN -> openText
                    AppActionKind.RESERVE -> reserveText
                },
                actionKind = item.actionKind,
                downloadState = downloadState,
                onOpenDetail = { onOpenDetail(app) },
                onAction = { guardUpdate(app, item.actionKind) { viewModel.onAction(item) } },
                onResumeDownload = { viewModel.download(app, item.actionKind == AppActionKind.UPDATE) },
                onInstallDownloaded = viewModel::installDownloaded,
                onCancel = { viewModel.cancelDownload(packageName) },
                showSearchTags = true,
                showSourceTag = state.sources.size > 1,
            )
        }

        if (state.loadingMore) {
            item(key = "loadmore") { LoadingBox() }
        }
    }
}
