package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.resources.Res
import top.app.market.resources.download
import top.app.market.resources.download_failed
import top.app.market.resources.download_finished
import top.app.market.resources.download_paused
import top.app.market.resources.download_ready
import top.app.market.resources.downloading_apps
import top.app.market.resources.downloading_apps_empty
import top.app.market.resources.downloading_short
import top.app.market.resources.installing_short
import top.app.market.resources.waiting_install_confirmation
import top.app.market.ui.component.AppActionButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SmallTagBadge
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.util.appDisplayName
import top.app.market.viewmodel.DownloadingAppsViewModel

@Composable
fun DownloadingAppsScreen(
    viewModel: DownloadingAppsViewModel,
    onOpenDetail: (DownloadState) -> Unit,
    onBack: () -> Unit,
) {
    val states by viewModel.downloadStates.collectAsStateWithLifecycle()
    val entries = remember(states) { states.values.sortedBy(DownloadState::displayName) }
    val downloadText = stringResource(Res.string.download)
    val listState = rememberLazyListState()

    MarketScaffold(
        title = stringResource(Res.string.downloading_apps),
        onBack = onBack,
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (entries.isEmpty()) {
                item(key = "empty") {
                    MarketEmptyState(
                        title = stringResource(Res.string.downloading_apps_empty),
                        modifier = Modifier.fillParentMaxHeight(0.8f),
                    )
                }
            } else {
                items(
                    items = entries,
                    key = { state -> state.packageName },
                ) { state ->
                    DownloadingAppRow(
                        state = state,
                        actionText = downloadText,
                        onOpenDetail = { onOpenDetail(state) },
                        onResume = { viewModel.resume(state) },
                        onInstallDownloaded = { viewModel.installDownloaded(state.packageName) },
                        onCancel = { viewModel.pause(state.packageName) },
                        onDelete = { viewModel.delete(state.packageName) },
                        modifier = Modifier.animateItem(placementSpec = null),
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadingAppRow(
    state: DownloadState,
    actionText: String,
    onOpenDetail: () -> Unit,
    onResume: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showProgressBar = state.phase == DownloadPhase.DOWNLOADING ||
        state.phase == DownloadPhase.PAUSED ||
        state.phase == DownloadPhase.QUEUED ||
        state.phase == DownloadPhase.INSTALLING

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpenDetail,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppIcon(
                url = state.icon,
                size = 48.dp,
                fallbackPackageName = state.packageName,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = appDisplayName(state.displayName, state.source),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    when (state.phase) {
                        DownloadPhase.PAUSED -> SmallTagBadge(
                            text = stringResource(Res.string.download_paused),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        DownloadPhase.FAILED -> SmallTagBadge(
                            text = stringResource(Res.string.download_failed),
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.error,
                        )
                        DownloadPhase.DOWNLOADED -> SmallTagBadge(
                            text = stringResource(
                                if (state.isComplete) Res.string.download_ready else Res.string.download_finished
                            ),
                        )
                        else -> Unit
                    }
                }
                Text(
                    text = statusText(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.phase == DownloadPhase.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppActionButton(
                text = actionText,
                actionKind = AppActionKind.INSTALL,
                downloadState = state,
                onAction = onResume,
                onResumeDownload = onResume,
                onInstallDownloaded = { onInstallDownloaded() },
                onCancel = onCancel,
                modifier = Modifier.widthIn(min = 68.dp),
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (showProgressBar) {
            Spacer(Modifier.height(10.dp))
            val progressValue = state.progress
            val progressModifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
            val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            val indicatorColor = if (state.phase == DownloadPhase.PAUSED) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.primary
            }
            if ((state.phase == DownloadPhase.DOWNLOADING || state.phase == DownloadPhase.PAUSED) && progressValue != null) {
                LinearProgressIndicator(
                    progress = { progressValue.coerceIn(0, 100) / 100f },
                    modifier = progressModifier,
                    color = indicatorColor,
                    trackColor = trackColor,
                )
            } else {
                LinearProgressIndicator(
                    modifier = progressModifier,
                    color = indicatorColor,
                    trackColor = trackColor,
                )
            }
        }
    }
}

@Composable
private fun statusText(state: DownloadState): String = when (state.phase) {
    DownloadPhase.QUEUED -> stringResource(Res.string.downloading_short)
    DownloadPhase.DOWNLOADING -> state.progress?.let { "$it%" }
        ?: stringResource(Res.string.downloading_short)

    DownloadPhase.PAUSED -> state.progress
        ?.let { "${stringResource(Res.string.download_paused)} · $it%" }
        ?: stringResource(Res.string.download_paused)

    DownloadPhase.INSTALLING -> stringResource(Res.string.installing_short)
    DownloadPhase.AWAITING_USER_ACTION -> stringResource(Res.string.waiting_install_confirmation)
    DownloadPhase.DOWNLOADED -> if (state.isComplete) {
        stringResource(Res.string.download_ready)
    } else {
        stringResource(Res.string.download_finished)
    }

    DownloadPhase.FAILED -> state.errorMessage.ifBlank { stringResource(Res.string.download_failed) }
}
