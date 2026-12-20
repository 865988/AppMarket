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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.resources.Res
import top.app.market.resources.ignored_apps
import top.app.market.resources.ignored_once
import top.app.market.resources.ignored_permanent
import top.app.market.resources.no_ignored
import top.app.market.resources.restore
import top.app.market.resources.system_app_tag
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.SmallTagBadge
import top.app.market.ui.util.appDisplayName
import top.app.market.viewmodel.IgnoredAppsViewModel

@Composable
fun IgnoredAppsScreen(
    viewModel: IgnoredAppsViewModel,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permanentTitle = stringResource(Res.string.ignored_permanent)
    val onceTitle = stringResource(Res.string.ignored_once)
    val emptyHint = stringResource(Res.string.no_ignored)
    val systemTag = stringResource(Res.string.system_app_tag)
    val listState = rememberLazyListState()

    MarketScaffold(
        title = stringResource(Res.string.ignored_apps),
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
            ignoredSection(
                keyPrefix = "permanent",
                title = permanentTitle,
                entries = state.permanent,
                emptyHint = emptyHint,
                systemTag = systemTag,
                isFirst = true,
                onOpenDetail = onOpenDetail,
                onRestore = { viewModel.removePermanent(it.packageName) },
            )
            ignoredSection(
                keyPrefix = "once",
                title = onceTitle,
                entries = state.once,
                emptyHint = emptyHint,
                systemTag = systemTag,
                onOpenDetail = onOpenDetail,
                onRestore = { viewModel.removeOnce(it.packageName) },
            )
        }
    }
}

private fun LazyListScope.ignoredSection(
    keyPrefix: String,
    title: String,
    entries: List<IgnoredUpdate>,
    emptyHint: String,
    systemTag: String,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onRestore: (IgnoredUpdate) -> Unit,
    isFirst: Boolean = false,
) {
    item(key = "title-$keyPrefix") {
        Column {
            if (!isFirst) {
                Spacer(Modifier.height(8.dp))
            }
            GlassSectionTitle(text = title)
        }
    }
    if (entries.isEmpty()) {
        item(key = "empty-$keyPrefix") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        items(
            items = entries,
            key = { entry -> "$keyPrefix:${entry.packageName}" },
        ) { entry ->
            IgnoredAppRow(
                entry = entry,
                systemTag = systemTag,
                onOpenDetail = onOpenDetail,
                onRestore = onRestore,
                modifier = Modifier.animateItem(placementSpec = null),
            )
        }
    }
}

@Composable
private fun IgnoredAppRow(
    entry: IgnoredUpdate,
    systemTag: String,
    onOpenDetail: (IgnoredUpdate) -> Unit,
    onRestore: (IgnoredUpdate) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = { onOpenDetail(entry) },
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                url = entry.icon,
                size = 48.dp,
                fallbackPackageName = entry.packageName,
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
                        text = appDisplayName(entry.displayName, entry.source),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isSystemApp) {
                        SmallTagBadge(
                            text = systemTag,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Text(
                    text = entry.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppCompactButton(
                text = stringResource(Res.string.restore),
                onClick = { onRestore(entry) },
                modifier = Modifier.widthIn(min = 70.dp),
            )
        }
    }
}
