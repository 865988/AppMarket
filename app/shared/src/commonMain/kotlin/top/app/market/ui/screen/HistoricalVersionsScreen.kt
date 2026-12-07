package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.download.DownloadTaskKey
import top.app.market.domain.model.market.HistoricalVersion
import top.app.market.resources.Res
import top.app.market.resources.date_full
import top.app.market.resources.download
import top.app.market.resources.download_finished
import top.app.market.resources.download_paused
import top.app.market.resources.downloading_short
import top.app.market.resources.historical_versions_title
import top.app.market.resources.installing_short
import top.app.market.resources.no_historical_versions
import top.app.market.resources.retry
import top.app.market.resources.waiting_install_confirmation
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.HistoricalVersionsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoricalVersionsScreen(
    viewModel: HistoricalVersionsViewModel,
    appId: Long,
    packageName: String,
    displayName: String,
    onBack: () -> Unit,
) {
    LaunchedEffect(appId, packageName) { viewModel.load(appId, packageName) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(listState, appId, packageName) {
        snapshotFlow {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { atBottom ->
                if (atBottom) viewModel.loadMore(appId, packageName)
            }
    }

    MarketScaffold(
        title = stringResource(Res.string.historical_versions_title, displayName),
        onBack = onBack,
    ) { innerPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        PullToRefreshBox(
            isRefreshing = state.loading && state.items.isNotEmpty(),
            onRefresh = { viewModel.retry(appId, packageName) },
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = PageHorizontalPadding,
                    end = PageHorizontalPadding,
                    top = PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding + navBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.loading && state.items.isEmpty()) {
                    item(key = "loading") { LoadingBox(Modifier.fillParentMaxSize()) }
                } else if (state.items.isEmpty() && state.errorMessage.isBlank()) {
                    item(key = "empty") {
                        MarketEmptyState(
                            title = stringResource(Res.string.no_historical_versions),
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                }

                if (state.errorMessage.isNotBlank()) {
                    item(key = "error-${state.errorMessage}") {
                        MarketEmptyState(
                            title = state.errorMessage,
                            actionText = stringResource(Res.string.retry),
                            onAction = { viewModel.retry(appId, packageName) },
                            modifier = if (state.items.isEmpty()) {
                                Modifier.fillParentMaxSize()
                            } else {
                                Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            },
                        )
                    }
                }

                items(
                    items = state.items,
                    key = { version -> version.versionId },
                ) { version ->
                    val downloadState = downloadStates[
                        DownloadTaskKey(version.packageName, version.versionCode)
                    ]
                    HistoricalVersionCard(
                        version = version,
                        downloadState = downloadState,
                        onDownload = { viewModel.download(version) },
                        onPause = { viewModel.pause(version) },
                    )
                }

                if (state.loadingMore) {
                    item(key = "loading-more") { LoadingBox(Modifier.fillMaxWidth().padding(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HistoricalVersionCard(
    version: HistoricalVersion,
    downloadState: DownloadState?,
    onDownload: () -> Unit,
    onPause: () -> Unit,
) {
    val timestamp = version.updatedAt.takeIf { it > 0L } ?: version.createdAt
    val dateText = if (timestamp > 0L) {
        val date = localDateOf(timestamp)
        stringResource(Res.string.date_full, date.year, date.month.number, date.day)
    } else {
        ""
    }
    val summary = listOf(formatSize(version.size), dateText).filter(String::isNotBlank).joinToString(" · ")
    val isPrimaryAction = downloadState == null ||
        downloadState.phase == DownloadPhase.FAILED ||
        downloadState.phase == DownloadPhase.PAUSED

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = version.versionName,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            AppCompactButton(
                text = when {
                    downloadState?.isComplete == true -> stringResource(Res.string.download_finished)
                    downloadState?.phase == DownloadPhase.AWAITING_USER_ACTION -> {
                        stringResource(Res.string.waiting_install_confirmation)
                    }

                    downloadState?.phase == DownloadPhase.INSTALLING -> stringResource(Res.string.installing_short)
                    downloadState?.phase in ActiveHistoricalTransferPhases -> stringResource(Res.string.downloading_short)
                    downloadState?.phase == DownloadPhase.PAUSED -> stringResource(Res.string.download_paused)
                    else -> stringResource(Res.string.download)
                },
                onClick = {
                    if (downloadState?.phase in ActiveHistoricalTransferPhases) onPause()
                    else onDownload()
                },
                enabled = historicalDownloadButtonEnabled(downloadState),
                primary = isPrimaryAction,
            )
        }
    }
}

private val ActiveHistoricalTransferPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
)

private val BlockingHistoricalDownloadPhases = setOf(
    DownloadPhase.INSTALLING,
    DownloadPhase.AWAITING_USER_ACTION,
)

internal fun historicalDownloadButtonEnabled(
    state: DownloadState?,
): Boolean = state?.isComplete != true && state?.phase !in BlockingHistoricalDownloadPhases
