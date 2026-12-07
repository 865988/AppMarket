package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.installer.SavedPackage
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.confirm
import top.app.market.resources.delete
import top.app.market.resources.install
import top.app.market.resources.install_success_message
import top.app.market.resources.install_success_title
import top.app.market.resources.install_waiting_message
import top.app.market.resources.installing_short
import top.app.market.resources.no_saved_packages
import top.app.market.resources.saved_package_delete_confirm
import top.app.market.resources.saved_packages
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassConfirmDialog
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.formatTimeHm
import top.app.market.viewmodel.SavedPackagesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedPackagesScreen(
    viewModel: SavedPackagesViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deletingPackage by remember { mutableStateOf<SavedPackage?>(null) }
    var retainedDeletingName by remember { mutableStateOf("") }
    var retainedInstallingName by remember { mutableStateOf("") }
    var retainedInstalledName by remember { mutableStateOf("") }

    LaunchedEffect(deletingPackage?.fileName) {
        deletingPackage?.fileName?.let { retainedDeletingName = it }
    }
    LaunchedEffect(state.installingPackage?.displayName) {
        state.installingPackage?.displayName?.let { retainedInstallingName = it }
    }
    LaunchedEffect(state.installedPackage?.displayName) {
        state.installedPackage?.displayName?.let { retainedInstalledName = it }
    }

    MarketScaffold(
        title = stringResource(Res.string.saved_packages),
        onBack = onBack,
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val listState = rememberLazyListState()
        PullToRefreshBox(
            isRefreshing = state.loading && state.packages.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                    end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                    top = PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    state.loading && state.packages.isEmpty() -> item(key = "loading") {
                        LoadingBox(Modifier.fillParentMaxHeight(0.8f))
                    }

                    state.packages.isEmpty() -> item(key = "empty") {
                        MarketEmptyState(
                            title = stringResource(Res.string.no_saved_packages),
                            modifier = Modifier.fillParentMaxHeight(0.8f),
                        )
                    }

                    else -> items(
                        items = state.packages,
                        key = { pkg -> pkg.id },
                    ) { pkg ->
                        SavedPackageRow(
                            pkg = pkg,
                            onInstall = { viewModel.install(pkg) },
                            onDelete = { deletingPackage = pkg },
                            modifier = Modifier.animateItem(placementSpec = null),
                        )
                    }
                }
            }
        }

        GlassConfirmDialog(
            visible = deletingPackage != null,
            title = stringResource(Res.string.delete),
            text = stringResource(
                Res.string.saved_package_delete_confirm,
                deletingPackage?.fileName ?: retainedDeletingName,
            ),
            confirmText = stringResource(Res.string.confirm),
            dismissText = stringResource(Res.string.cancel),
            onConfirm = {
                deletingPackage?.let(viewModel::delete)
                deletingPackage = null
            },
            onDismiss = { deletingPackage = null },
        )

        InstallWaitingDialog(
            visible = state.installingPackage != null,
            packageName = state.installingPackage?.displayName ?: retainedInstallingName,
        )

        GlassConfirmDialog(
            visible = state.installedPackage != null,
            title = stringResource(Res.string.install_success_title),
            text = stringResource(
                Res.string.install_success_message,
                state.installedPackage?.displayName ?: retainedInstalledName,
            ),
            confirmText = stringResource(Res.string.confirm),
            onConfirm = viewModel::dismissInstallSuccess,
            onDismiss = viewModel::dismissInstallSuccess,
        )
    }
}

@Composable
private fun InstallWaitingDialog(
    visible: Boolean,
    packageName: String,
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = {},
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(Res.string.installing_short),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(Res.string.install_waiting_message, packageName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun SavedPackageRow(
    pkg: SavedPackage,
    onInstall: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pkg.icon.isNotBlank()) {
                    AppIcon(
                        url = pkg.icon,
                        size = 48.dp,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = pkg.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pkg.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = packageSummary(pkg),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppCompactButton(
                    text = stringResource(Res.string.install),
                    onClick = onInstall,
                    primary = true,
                    modifier = Modifier.weight(1f),
                )
                AppCompactButton(
                    text = stringResource(Res.string.delete),
                    onClick = onDelete,
                    primary = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun packageSummary(pkg: SavedPackage): String {
    val parts = listOfNotNull(
        pkg.versionName.takeIf { it.isNotBlank() },
        formatSize(pkg.size).takeIf { it.isNotBlank() },
        formatTimeHm(pkg.modifiedAt),
    )
    return parts.joinToString(" · ")
}
