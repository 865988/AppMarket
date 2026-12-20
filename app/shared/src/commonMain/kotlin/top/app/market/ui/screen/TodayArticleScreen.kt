package top.app.market.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.today.TodayArticle
import top.app.market.domain.model.today.TodayArticleBlock
import top.app.market.resources.Res
import top.app.market.resources.golden_award
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppCompactButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.RelatedAppsCard
import top.app.market.ui.component.SmallTagBadge
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.installActionText
import top.app.market.ui.util.todayAppSummary
import top.app.market.ui.util.todayAwardLabel
import top.app.market.viewmodel.TodayViewModel
import kotlin.time.Duration.Companion.milliseconds

// 头图预载最长等待，超时照常揭示
private const val ARTICLE_HEADER_IMAGE_WAIT_MS = 8_000L

@Composable
fun TodayArticleScreen(
    rId: String,
    viewModel: TodayViewModel,
    onOpenApp: (MarketAppInfo) -> Unit,
    onBack: () -> Unit,
    applyWindowInsets: Boolean = true,
) {
    LaunchedEffect(rId) { viewModel.loadArticle(rId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val article = state.article?.takeIf { it.rId == rId }
    val feedItem = state.feed.items.firstOrNull { it.rId == rId }
    val lazyListState = rememberLazyListState()
    val title = feedItem?.title?.ifBlank { article?.title.orEmpty() }
        ?: article?.title.orEmpty()
    val summary = feedItem?.summary.orEmpty()
    val awardName = feedItem?.awardName.orEmpty()
        .ifBlank { article?.awardName.orEmpty() }
        .ifBlank { stringResource(Res.string.golden_award) }
    val appName = feedItem?.app?.displayName
        ?: feedItem?.apps?.singleOrNull()?.displayName
        ?: article?.app?.displayName
        ?: article?.apps?.singleOrNull()?.displayName
    val awardLabel = todayAwardLabel(awardName, title, appName)

    // 头图预载完成前整页保持加载态；正文一旦揭示不再回退
    val platformContext = LocalPlatformContext.current
    var headerImageReady by remember(article?.headerImage) {
        mutableStateOf(article?.headerImage.isNullOrBlank())
    }
    LaunchedEffect(article?.headerImage) {
        val url = article?.headerImage?.takeIf(String::isNotBlank) ?: return@LaunchedEffect
        val preview = article.headerImagePreview.takeIf { it.isNotBlank() && it != url }
        val imageLoader = SingletonImageLoader.get(platformContext)
        withTimeoutOrNull(ARTICLE_HEADER_IMAGE_WAIT_MS.milliseconds) {
            coroutineScope {
                val requests = listOfNotNull(preview, url).map { candidate ->
                    async {
                        imageLoader.execute(
                            ImageRequest.Builder(platformContext)
                                .data(candidate)
                                .build()
                        )
                    }
                }
                select { requests.forEach { request -> request.onAwait { it } } }
                requests.forEach { it.cancel() }
            }
        }
        headerImageReady = true
    }
    var contentRevealed by remember(rId) { mutableStateOf(false) }
    LaunchedEffect(article, headerImageReady) {
        val current = article ?: return@LaunchedEffect
        if (!contentRevealed && (current.apps.isEmpty() || headerImageReady)) {
            contentRevealed = true
        }
    }

    MarketScaffold(
        title = awardLabel,
        onBack = onBack,
    ) { innerPadding ->
        val navBottom = if (applyWindowInsets) {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        } else {
            0.dp
        }
        when {
            state.articleLoading ||
                (article == null && state.articleError.isBlank()) ||
                (article != null && !contentRevealed) -> {
                LoadingBox(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }

            article == null -> {
                MarketEmptyState(
                    title = state.articleError,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }

            else -> {
                val bodyBlocks = remember(article.blocks, article.apps) {
                    orderedArticleBlocks(article).withoutBoundaryImages()
                }
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = PageHorizontalPadding,
                        end = PageHorizontalPadding,
                        top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                        bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding + navBottom,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "header") {
                        FrostedArticleHeader(
                            article = article,
                            awardLabel = awardLabel,
                            title = title,
                            summary = summary,
                            onOpenApp = onOpenApp,
                        )
                    }
                    itemsIndexed(bodyBlocks, key = { index, _ -> "block_$index" }) { _, block ->
                        ArticleBlockContent(
                            block = block,
                            onOpenApp = onOpenApp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedArticleHeader(
    article: TodayArticle,
    awardLabel: String,
    title: String,
    summary: String,
    onOpenApp: (MarketAppInfo) -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
    ) {
        if (article.headerImage.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AppAsyncImage(
                    url = article.headerImage,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    placeholderMemoryCacheUrl = article.headerImagePreview
                        .takeIf { it.isNotBlank() && it != article.headerImage },
                    fadeIn = true,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            )
                        ),
                )
            }
        }

        if (article.showCoverText || title.isNotBlank() || summary.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (article.showTitleLabel && awardLabel.isNotBlank()) {
                    SmallTagBadge(text = awardLabel)
                }
                val displayHeadline = title.ifBlank { summary }
                if (displayHeadline.isNotBlank()) {
                    Text(
                        text = displayHeadline,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.isNotBlank() && summary != displayHeadline) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        when (article.apps.size) {
            1 -> {
                val app = article.apps.first()
                GlassDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApp(app) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(url = app.icon, size = 48.dp, fallbackPackageName = app.packageName)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appDisplayName(app.displayName, app.source),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val appSummary = app.todayAppSummary()
                        if (appSummary.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = appSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    AppCompactButton(
                        text = installActionText(),
                        onClick = { onOpenApp(app) },
                        primary = true,
                    )
                }
            }

            in 2..Int.MAX_VALUE -> {
                GlassDivider()
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = article.apps,
                        key = { "${it.source}_${it.packageName}_${it.appId}" },
                    ) { app ->
                        AppIcon(
                            url = app.icon,
                            size = 46.dp,
                            modifier = Modifier.clickable { onOpenApp(app) },
                            fallbackPackageName = app.packageName,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleBlockContent(
    block: ArticleBlock,
    onOpenApp: (MarketAppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (block) {
        is ArticleBlock.Heading -> Text(
            text = block.value,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )

        is ArticleBlock.Paragraph -> GlassCard(
            modifier = modifier,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Text(
                text = block.value,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
            )
        }

        is ArticleBlock.Image -> {
            // 只在服务端给了宽高时占位；富文本里的图没有尺寸，锁死比例会把竖图裁掉大半
            val ratio = block.width.takeIf { it > 0 }
                ?.let { width -> block.height.takeIf { it > 0 }?.let { width.toFloat() / it } }
            GlassCard(
                modifier = modifier,
                cornerRadius = 20.dp,
            ) {
                AppAsyncImage(
                    url = block.url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    fadeIn = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (ratio != null) Modifier.aspectRatio(ratio)
                            else Modifier.heightIn(min = 180.dp)
                        )
                        .clip(RoundedCornerShape(20.dp)),
                )
            }
        }

        is ArticleBlock.Apps -> RelatedAppsCard(
            apps = block.values,
            onOpenDetail = onOpenApp,
            modifier = modifier,
        )
    }
}

private sealed interface ArticleBlock {
    data class Heading(val value: String) : ArticleBlock
    data class Paragraph(val value: String) : ArticleBlock
    data class Image(
        val url: String,
        val width: Int = 0,
        val height: Int = 0,
    ) : ArticleBlock

    data class Apps(val values: List<MarketAppInfo>) : ArticleBlock
}

private fun List<ArticleBlock>.withoutBoundaryImages(): List<ArticleBlock> {
    val firstImage = indexOfFirst { it is ArticleBlock.Image }
    if (firstImage < 0) return this
    val lastImage = indexOfLast { it is ArticleBlock.Image }
    return filterIndexed { index, _ -> index != firstImage && index != lastImage }
}

private val imageTag =
    Regex("<img[^>]+src=[\"']([^\"']+)[\"'][^>]*>", RegexOption.IGNORE_CASE)
private val strongParagraphTag = Regex(
    "<p\\b[^>]*>\\s*<(?:strong|b)\\b[^>]*>(.*?)</(?:strong|b)>\\s*</p>",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)
private val headingOpenTag = Regex("<h[1-6]\\b[^>]*>", RegexOption.IGNORE_CASE)
private val headingCloseTag = Regex("</h[1-6]\\s*>", RegexOption.IGNORE_CASE)
private val breakTag = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
private val blockBoundaryTag = Regex("</?(?:p|div|li|ul|ol)\\b[^>]*>", RegexOption.IGNORE_CASE)
private val anyTag = Regex("<[^>]+>")
private const val BlockSeparator = "\u0001"
private const val HeadingMarker = "\u0002"
private const val ImageMarker = "\u0003"

private fun orderedArticleBlocks(article: TodayArticle): List<ArticleBlock> {
    val result = mutableListOf<ArticleBlock>()
    val pendingApps = mutableListOf<MarketAppInfo>()
    val featuredPackage = article.apps.singleOrNull()?.packageName
    var skippedHeroBanner = false

    fun flushApps() {
        if (pendingApps.isNotEmpty()) {
            result += ArticleBlock.Apps(pendingApps.toList())
            pendingApps.clear()
        }
    }

    article.blocks.forEach { block ->
        if (block is TodayArticleBlock.App) {
            if (block.value.packageName != featuredPackage) pendingApps += block.value
            return@forEach
        }

        flushApps()
        when (block) {
            is TodayArticleBlock.Banner -> {
                if (!skippedHeroBanner) {
                    skippedHeroBanner = true
                } else if (block.imageUrl.isNotBlank()) {
                    result += ArticleBlock.Image(block.imageUrl, block.width, block.height)
                }
            }

            is TodayArticleBlock.RichText -> result += parseArticleBlocks(block.html)
            is TodayArticleBlock.Image -> if (block.imageUrl.isNotBlank()) {
                result += ArticleBlock.Image(block.imageUrl, block.width, block.height)
            }
        }
    }
    flushApps()
    return result
}

private fun parseArticleBlocks(html: String): List<ArticleBlock> {
    if (html.isBlank()) return emptyList()
    val images = mutableListOf<String>()
    var normalized = strongParagraphTag.replace(html) { match ->
        "$BlockSeparator$HeadingMarker${match.groupValues[1]}$BlockSeparator"
    }
    normalized = imageTag.replace(normalized) { match ->
        val index = images.size
        images += decodeArticleEntities(match.groupValues[1])
        "$BlockSeparator$ImageMarker$index$BlockSeparator"
    }
    normalized = headingOpenTag.replace(normalized, "$BlockSeparator$HeadingMarker")
    normalized = headingCloseTag.replace(normalized, BlockSeparator)
    normalized = breakTag.replace(normalized, "\n")
    normalized = blockBoundaryTag.replace(normalized, BlockSeparator)
    normalized = anyTag.replace(normalized, "")

    val blocks = normalized.split(BlockSeparator).mapNotNull { rawBlock ->
        val value = plainArticleText(rawBlock.removePrefix(HeadingMarker))
        when {
            rawBlock.startsWith(ImageMarker) -> {
                rawBlock.removePrefix(ImageMarker).trim().toIntOrNull()
                    ?.let(images::getOrNull)
                    ?.let { ArticleBlock.Image(it) }
            }

            value.isBlank() -> null
            rawBlock.startsWith(HeadingMarker) || value.looksLikeArticleHeading() -> ArticleBlock.Heading(
                value
            )

            else -> ArticleBlock.Paragraph(value)
        }
    }
    return blocks.ifEmpty {
        plainArticleText(html).takeIf(String::isNotBlank)
            ?.let { listOf(ArticleBlock.Paragraph(it)) }.orEmpty()
    }
}

private fun String.looksLikeArticleHeading(): Boolean =
    length in 2..24 && '\n' !in this && none { it in "。！？!?；;" }

private fun plainArticleText(value: String): String = decodeArticleEntities(value)
    .lines()
    .map(String::trim)
    .filter(String::isNotBlank)
    .joinToString("\n")

private fun decodeArticleEntities(value: String): String = value
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&apos;", "'")
