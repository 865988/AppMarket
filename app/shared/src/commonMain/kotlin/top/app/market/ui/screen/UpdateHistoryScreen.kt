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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.update.UpdateHistoryEntry
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.collapse_change_log
import top.app.market.resources.confirm
import top.app.market.resources.date_full
import top.app.market.resources.date_today
import top.app.market.resources.date_yesterday
import top.app.market.resources.expand_change_log
import top.app.market.resources.no_update_history
import top.app.market.resources.update_history
import top.app.market.resources.update_history_clear
import top.app.market.resources.update_history_clear_confirm
import top.app.market.resources.update_history_first_install
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassConfirmDialog
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.currentLocalDate
import top.app.market.ui.util.formatTimeHm
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.UpdateHistoryViewModel

/** 同一天的历史记录分组（[entries] 保持新→旧）。 */
private data class HistoryDayGroup(val date: LocalDate, val entries: List<UpdateHistoryEntry>)

private val HistoryWhitespaceRegex = Regex("\\s+")

@Composable
fun UpdateHistoryScreen(
    viewModel: UpdateHistoryViewModel,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
    onBack: () -> Unit,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    MarketScaffold(
        title = stringResource(Res.string.update_history),
        onBack = onBack,
        actions = {
            if (entries.isNotEmpty()) {
                IconButton(onClick = { showClearDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(Res.string.update_history_clear),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
    ) { innerPadding ->
        val groups = remember(entries) {
            entries.groupBy { localDateOf(it.installedAt) }
                .map { (date, items) -> HistoryDayGroup(date, items) }
        }
        val layoutDirection = LocalLayoutDirection.current
        val listState = rememberLazyListState()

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
                        title = stringResource(Res.string.no_update_history),
                        modifier = Modifier.fillParentMaxHeight(0.8f),
                    )
                }
            }
            groups.forEachIndexed { groupIndex, group ->
                item(key = "day-${group.date}") {
                    Column {
                        if (groupIndex > 0) {
                            Spacer(Modifier.height(8.dp))
                        }
                        GlassSectionTitle(text = dayLabel(group.date))
                    }
                }
                items(
                    items = group.entries,
                    key = { e -> "${e.packageName}:${e.installedAt}" },
                ) { entry ->
                    HistoryRow(
                        entry = entry,
                        onOpenDetail = onOpenDetail,
                        modifier = Modifier.animateItem(placementSpec = null),
                    )
                }
            }
        }

        GlassConfirmDialog(
            visible = showClearDialog,
            title = stringResource(Res.string.update_history_clear),
            text = stringResource(Res.string.update_history_clear_confirm),
            confirmText = stringResource(Res.string.confirm),
            dismissText = stringResource(Res.string.cancel),
            onConfirm = {
                viewModel.clear()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

@Composable
private fun dayLabel(date: LocalDate): String {
    val today = currentLocalDate()
    return when (date) {
        today -> stringResource(Res.string.date_today)
        today.minus(1, DateTimeUnit.DAY) -> stringResource(Res.string.date_yesterday)
        else -> stringResource(Res.string.date_full, date.year, date.month.number, date.day)
    }
}

@Composable
private fun HistoryRow(
    entry: UpdateHistoryEntry,
    onOpenDetail: (UpdateHistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = { onOpenDetail(entry) },
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = appDisplayName(entry.displayName, entry.source),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (entry.previousVersionName.isEmpty()) {
                            stringResource(Res.string.update_history_first_install, entry.versionName)
                        } else {
                            "${entry.previousVersionName} → ${entry.versionName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatTimeHm(entry.installedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            if (entry.changeLog.isNotBlank()) {
                var expanded by rememberSaveable(entry.packageName, entry.installedAt) {
                    mutableStateOf(false)
                }
                var hasVisualOverflow by remember(entry.packageName, entry.installedAt) {
                    mutableStateOf(false)
                }
                val collapsedChangeLog = remember(entry.changeLog) {
                    entry.changeLog.replace(HistoryWhitespaceRegex, " ").trim()
                }
                Surface(
                    onClick = { if (hasVisualOverflow || expanded) expanded = !expanded },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (expanded) entry.changeLog else collapsedChangeLog,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (!expanded) hasVisualOverflow = result.hasVisualOverflow
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (expanded || hasVisualOverflow) {
                            Text(
                                text = stringResource(
                                    if (expanded) Res.string.collapse_change_log else Res.string.expand_change_log
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
