package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.today.TodayArticle
import top.app.market.domain.model.today.TodayFeaturedItem
import top.app.market.resources.Res
import top.app.market.resources.golden_award
import top.app.market.resources.nav_today
import top.app.market.resources.retry
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MainTabScaffold
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.todayAppSummary
import top.app.market.ui.util.todayAwardLabel
import top.app.market.viewmodel.TodayViewModel
import kotlin.math.ceil

private val TodayGridMinCellWidth = 320.dp

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TodayTab(
    viewModel: TodayViewModel,
    bottomPadding: Dp,
    onOpenArticle: (TodayArticle) -> Unit,
    onOpenApp: (MarketAppInfo) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyGridState()
    val currentState by rememberUpdatedState(state)

    LaunchedEffect(listState, viewModel) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val nearEnd = lastVisible >= 0 &&
                layoutInfo.totalItemsCount > 0 &&
                lastVisible >= layoutInfo.totalItemsCount - 3
            nearEnd &&
                !currentState.feedLoading &&
                !currentState.feedLoadingMore &&
                currentState.feed.hasMore &&
                currentState.feedError.isBlank()
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore -> if (shouldLoadMore) viewModel.loadMore() }
    }

    MainTabScaffold(
        title = stringResource(Res.string.nav_today),
        bottomPadding = bottomPadding,
    ) { innerPadding ->
        val initialLoading = state.feedLoading && state.feed.items.isEmpty()
        val isRefreshing = state.feedLoading && state.feed.items.isNotEmpty()
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refreshFeed,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            Crossfade(
                targetState = initialLoading,
                modifier = Modifier.fillMaxSize(),
                label = "today",
            ) { loading ->
                if (loading) {
                    LoadingBox(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding()),
                    )
                    return@Crossfade
                }
                if (state.feed.items.isEmpty() && state.feedError.isNotBlank()) {
                    MarketEmptyState(
                        title = state.feedError,
                        actionText = stringResource(Res.string.retry),
                        onAction = viewModel::retryFeed,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(androidx.compose.foundation.rememberScrollState())
                            .padding(bottom = innerPadding.calculateBottomPadding()),
                    )
                    return@Crossfade
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(TodayGridMinCellWidth),
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PageHorizontalPadding,
                        end = PageHorizontalPadding,
                        top = PageVerticalPadding,
                        bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(
                        items = state.feed.items,
                        key = { "feed-${it.rId.ifBlank { it.articleLink }}" },
                    ) { item ->
                        FeaturedArticleCard(
                            item = item,
                            fullCoverOverlay = state.source.capabilities.todayFullCoverOverlay,
                            modifier = Modifier.animateItem(placementSpec = null),
                            onClick = { openArticleOrApp(item, onOpenArticle, onOpenApp) },
                        )
                    }
                    if (state.feedLoading || state.feedLoadingMore) {
                    item(
                        key = "feed-loading",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (state.feedError.isNotBlank()) {
                    item(
                        key = "feed-error",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = viewModel::retryFeed,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Text(
                                text = state.feedError,
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
}

private fun openArticleOrApp(
    item: TodayFeaturedItem,
    onOpenArticle: (TodayArticle) -> Unit,
    onOpenApp: (MarketAppInfo) -> Unit,
) {
    val articleId = item.rId
    if (articleId.isBlank()) {
        val fallbackApp = item.app ?: item.apps.singleOrNull()
        if (fallbackApp != null) onOpenApp(fallbackApp)
        return
    }
    onOpenArticle(
        TodayArticle(
            rId = articleId,
            title = item.title,
            awardName = item.awardName,
            headerImage = item.coverImage,
            richTextHtml = item.summary,
            app = item.app ?: item.apps.singleOrNull(),
            apps = item.apps,
            showTitleLabel = item.showTitleLabel,
            showCoverText = item.showCoverText,
        ),
    )
}

@Composable
internal fun ScrollingIconRow(
    apps: List<MarketAppInfo>,
    moveLeft: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp,
    itemWidth: Dp = 80.dp,
    rowHeight: Dp = 64.dp,
) {
    if (apps.isEmpty()) {
        Box(modifier.fillMaxWidth().height(rowHeight))
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight),
    ) {
        val minLoopItems = ceil(maxWidth / itemWidth).toInt().coerceAtLeast(1)
        val loopApps = remember(apps, minLoopItems) {
            if (apps.size >= minLoopItems) {
                apps
            } else {
                List(minLoopItems) { index -> apps[index % apps.size] }
            }
        }

        val transition = rememberInfiniteTransition(label = if (moveLeft) "left" else "right")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (loopApps.size * 2500).coerceAtLeast(12_000),
                    easing = LinearEasing,
                ),
            ),
            label = "progress",
        )

        val cycleWidth = itemWidth * loopApps.size
        val cycleWidthPx = with(LocalDensity.current) { cycleWidth.toPx() }

        repeat(2) { copyIndex ->
            Row(
                modifier = Modifier
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .width(cycleWidth)
                    .graphicsLayer {
                        translationX = if (moveLeft) {
                            copyIndex * cycleWidthPx - progress * cycleWidthPx
                        } else {
                            (copyIndex - 1) * cycleWidthPx + progress * cycleWidthPx
                        }
                    },
            ) {
                loopApps.forEach { app ->
                    Box(
                        modifier = Modifier.size(width = itemWidth, height = rowHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            url = app.icon,
                            size = iconSize,
                            fallbackPackageName = app.packageName,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdaptiveAppIconRow(
    apps: List<MarketAppInfo>,
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    itemSpacing: Dp = 16.dp,
) {
    BoxWithConstraints(modifier = modifier.height(iconSize)) {
        val requiredWidth = if (apps.isEmpty()) {
            0.dp
        } else {
            iconSize * apps.size + itemSpacing * (apps.size - 1)
        }
        if (requiredWidth > maxWidth) {
            ScrollingIconRow(
                apps = apps,
                moveLeft = true,
                iconSize = iconSize,
                itemWidth = iconSize + itemSpacing,
                rowHeight = iconSize,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(iconSize),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                apps.forEach { app ->
                    AppIcon(
                        url = app.icon,
                        size = iconSize,
                        fallbackPackageName = app.packageName,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedArticleCard(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
    fullCoverOverlay: Boolean = false,
    onClick: () -> Unit,
) {
    val fallbackColor = MaterialTheme.colorScheme.primary
    var gradientColor by remember(item.coverImage, fallbackColor) { mutableStateOf(fallbackColor) }
    var coverRatio by remember(item.coverImage) { mutableStateOf<Float?>(null) }
    val app = item.app ?: item.apps.singleOrNull()
    val hasCover = item.coverImage.isNotBlank()
    val coverSizeModifier = Modifier
        .fillMaxWidth()
        .then(
            if (coverRatio != null) {
                Modifier.aspectRatio(coverRatio!!)
            } else {
                Modifier.height(330.dp)
            },
        )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        containerColor = gradientColor,
        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        if (fullCoverOverlay && hasCover) {
            Box(coverSizeModifier) {
                FeaturedCoverImage(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    onGradientColor = { gradientColor = it },
                    onCoverSize = { width, height -> coverRatio = width.toFloat() / height },
                )
                if (item.showCoverText) {
                    CoverScrim(gradientColor)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart),
                    ) {
                        EditorialFeatureContent(item)
                        if (app != null) AppFeatureContent(app)
                    }
                } else if (app != null) {
                    AppFeatureContent(app, appBarColor = gradientColor)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                if (hasCover) {
                    Box(coverSizeModifier) {
                        FeaturedCoverImage(
                            item = item,
                            modifier = Modifier.fillMaxSize(),
                            onGradientColor = { gradientColor = it },
                            onCoverSize = { width, height -> coverRatio = width.toFloat() / height },
                        )
                        if (item.showCoverText) {
                            CoverScrim(gradientColor)
                            EditorialFeatureContent(item, Modifier.align(Alignment.BottomStart))
                        }
                    }
                }
                if (app != null) {
                    AppFeatureContent(
                        app = app,
                        appBarColor = gradientColor.takeUnless { hasCover && item.showCoverText },
                    )
                } else if (item.showCoverText) {
                    EditorialFeatureContent(item)
                }
            }
        }
    }
}

@Composable
private fun FeaturedCoverImage(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
    onGradientColor: (Color) -> Unit,
    onCoverSize: (width: Int, height: Int) -> Unit,
) {
    AppAsyncImage(
        url = item.coverImage,
        contentDescription = item.title,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        onDominantColor = onGradientColor,
        onLoaded = { image ->
            if (image.width > 0 && image.height > 0) {
                onCoverSize(image.width, image.height)
            }
        },
        showLoadingIndicator = true,
        loadingIndicatorAlignment = BiasAlignment(0f, -0.25f),
        loadingIndicatorColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
private fun CoverScrim(color: Color) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = 0f),
                    0.54f to color.copy(alpha = 0f),
                    0.76f to color,
                    1f to color,
                ),
            ),
    )
}

@Composable
private fun EditorialFeatureContent(
    item: TodayFeaturedItem,
    modifier: Modifier = Modifier,
) {
    val label = item.awardName.ifBlank { stringResource(Res.string.golden_award) }
    val appName = (item.app ?: item.apps.singleOrNull())?.displayName
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (item.showTitleLabel) {
            FeatureLabel(todayAwardLabel(label, item.title, appName))
        }
        FeatureTitle(item.summary.ifBlank { item.title })
    }
}

@Composable
private fun AppFeatureContent(
    app: MarketAppInfo,
    appBarColor: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(appBarColor ?: Color.Black.copy(alpha = 0.16f))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            url = app.icon,
            size = 46.dp,
            fallbackPackageName = app.packageName,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = appDisplayName(app.displayName, app.source),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FeatureSummary(app.todayAppSummary())
        }
    }
}

@Composable
private fun FeatureLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FeatureTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onPrimary,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FeatureSummary(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.76f),
        style = MaterialTheme.typography.bodySmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
