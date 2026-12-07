package top.app.market.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.number
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.AppComment
import top.app.market.domain.model.market.AppDetail
import top.app.market.domain.model.market.AppPromotion
import top.app.market.domain.model.market.AppScreenshot
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppVideo
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.model.market.ScreenshotOrientation
import top.app.market.domain.model.market.isDownloadBlocked
import top.app.market.platform.ImageSaveResult
import top.app.market.platform.ShareResult
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.age_rating
import top.app.market.resources.app_detail
import top.app.market.resources.app_info
import top.app.market.resources.app_size
import top.app.market.resources.app_update_time
import top.app.market.resources.app_version
import top.app.market.resources.cancel_download
import top.app.market.resources.change_log
import top.app.market.resources.comments_and_scores
import top.app.market.resources.date_full
import top.app.market.resources.download_count
import top.app.market.resources.featured_offers
import top.app.market.resources.historical_versions
import top.app.market.resources.historical_versions_summary
import top.app.market.resources.ic_star
import top.app.market.resources.ic_star_fill
import top.app.market.resources.image_save_failed
import top.app.market.resources.image_save_unsupported
import top.app.market.resources.image_saved
import top.app.market.resources.introduction
import top.app.market.resources.more_options
import top.app.market.resources.no_other_app_store
import top.app.market.resources.num_comments
import top.app.market.resources.open
import top.app.market.resources.open_in_other_app_store
import top.app.market.resources.open_link_failed
import top.app.market.resources.package_name
import top.app.market.resources.preview
import top.app.market.resources.privacy_policy
import top.app.market.resources.registration_num
import top.app.market.resources.reinstall
import top.app.market.resources.reserve
import top.app.market.resources.same_developer
import top.app.market.resources.save_image
import top.app.market.resources.share
import top.app.market.resources.share_failed
import top.app.market.resources.share_link_copied
import top.app.market.resources.tap_to_open
import top.app.market.resources.update
import top.app.market.resources.video_close
import top.app.market.resources.video_play
import top.app.market.resources.view_more
import top.app.market.resources.view_offer
import top.app.market.ui.component.AppActionButton
import top.app.market.ui.component.AppAsyncImage
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.AppIcon
import top.app.market.ui.component.AppVideoViewer
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.MarketEmptyState
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.component.RelatedAppsCard
import top.app.market.ui.component.SmallTagBadge
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.model.actionKind
import top.app.market.ui.util.animatedRect
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.appSourceLabel
import top.app.market.ui.util.formatCount
import top.app.market.ui.util.formatSize
import top.app.market.ui.util.installActionText
import top.app.market.ui.util.localDateOf
import top.app.market.viewmodel.AppDetailViewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val PREVIEW_ITEM_HEIGHT = 210.dp
private val PROMOTION_PREVIEW_WIDTH = 256.dp
private const val PORTRAIT_SCREENSHOT_RATIO = 5f / 9f
private val PORTRAIT_PREVIEW_WIDTH = PREVIEW_ITEM_HEIGHT * PORTRAIT_SCREENSHOT_RATIO
private const val SCREENSHOT_VIEWER_RATIO_TIMEOUT_MS = 1_200L
private const val SCREENSHOT_RATIO_SAMPLE_PX = 256

private const val SCREENSHOT_VIEWER_ANIM_MS = 360
private const val SCREENSHOT_CORNER_DP = 16f
private const val LANDSCAPE_SCREENSHOT_RATIO = 16f / 9f
private const val PROMOTION_EXPANDED_RATIO = 9f / 16f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    viewModel: AppDetailViewModel,
    appId: Long,
    packageName: String,
    externalQuery: String? = null,
    source: AppSource = AppSource.XIAOMI,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onOpenHistory: (MarketAppInfo) -> Unit,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    LaunchedEffect(appId, packageName, externalQuery, source) {
        viewModel.load(appId, packageName, externalQuery, source)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStates = viewModel.downloadStates.collectAsStateWithLifecycle()
    val showComments by viewModel.showComments.collectAsStateWithLifecycle()
    val showSameDeveloper by viewModel.showSameDeveloper.collectAsStateWithLifecycle()
    val showPromotions by viewModel.showPromotions.collectAsStateWithLifecycle()

    val installText = installActionText()
    val updateText = stringResource(Res.string.update)
    val openText = stringResource(Res.string.open)
    val reserveText = stringResource(Res.string.reserve)
    val current = state.detail
    val currentActionKind = state.actionKind
    val currentPackageName = current?.app?.packageName
    val currentDownloadState = remember(currentPackageName) {
        derivedStateOf { currentPackageName?.let { downloadStates.value[it] } }
    }
    val canRedownload = current != null && currentActionKind == AppActionKind.OPEN
    val canCancelDownload by remember(currentDownloadState) {
        derivedStateOf { currentDownloadState.value?.isComplete == false }
    }
    val actionKind = currentActionKind ?: current?.app?.actionKind()
    val actionText = when (actionKind) {
        AppActionKind.INSTALL -> installText
        AppActionKind.UPDATE -> updateText
        AppActionKind.OPEN -> openText
        AppActionKind.RESERVE -> reserveText
        null -> ""
    }
    val collapsedTitle = current?.app
        ?.let { appDisplayName(it.displayName, it.source) }
        ?: stringResource(Res.string.app_detail)

    val imageSaveScope = rememberCoroutineScope()
    val savedText = stringResource(Res.string.image_saved)
    val saveFailedText = stringResource(Res.string.image_save_failed)
    val saveUnsupportedText = stringResource(Res.string.image_save_unsupported)
    val noOtherAppStoreText = stringResource(Res.string.no_other_app_store)
    val canOpenOtherAppStore = uiPlatform.packageInstallationSupported
    val openInOtherAppStore: (String) -> Unit = { targetPackageName ->
        if (!uiPlatform.openInOtherAppStore(targetPackageName)) {
            uiPlatform.showToast(noOtherAppStoreText)
        }
    }
    val saveImage: (String, String) -> Unit = { url, fileName ->
        imageSaveScope.launch {
            val message = when (uiPlatform.saveImageToPictures(url, fileName)) {
                ImageSaveResult.Saved -> savedText
                ImageSaveResult.Failed -> saveFailedText
                ImageSaveResult.Unsupported -> saveUnsupportedText
            }
            uiPlatform.showToast(message)
        }
    }
    val shareCopiedText = stringResource(Res.string.share_link_copied)
    val shareFailedText = stringResource(Res.string.share_failed)
    val shareApp: () -> Unit = {
        current?.app?.let { app ->
            val link = MarketLink(app.packageName, app.source, app.appId.takeIf { app.source == AppSource.TAPTAP } ?: 0L)
            when (uiPlatform.shareText("$collapsedTitle\n${link.toUnifiedUri()}")) {
                ShareResult.Shared -> Unit
                ShareResult.Copied -> uiPlatform.showToast(shareCopiedText)
                ShareResult.Failed, ShareResult.Unsupported -> uiPlatform.showToast(shareFailedText)
            }
        }
    }
    val phase = when {
        current != null -> DetailPhase.Content
        state.errorMessage.isNotEmpty() -> DetailPhase.Error
        else -> DetailPhase.Loading
    }

    var expandedScreenshot by rememberSaveable(appId) { mutableIntStateOf(-1) }
    val screenshotCardBounds = remember { mutableStateMapOf<String, Rect>() }
    var playingVideo by remember(appId) { mutableStateOf<AppVideo?>(null) }
    val videoCardBounds = remember { mutableStateMapOf<String, Rect>() }

    SelectionContainer(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            MarketScaffold(
                title = collapsedTitle,
                onBack = onBack,
                actions = {
                    if (current != null) {
                        DetailMoreMenu(
                            canOpenOtherAppStore = canOpenOtherAppStore,
                            canRedownload = canRedownload,
                            canCancelDownload = canCancelDownload,
                            onShare = shareApp,
                            onOpenOtherAppStore = { openInOtherAppStore(current.app.packageName) },
                            onRedownload = { viewModel.redownload(current.app) },
                            onClearDownload = { viewModel.clearDownload(current.app.packageName) },
                        )
                    }
                },
            ) { innerPadding ->
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val contentPadding = PaddingValues(
                    start = PageHorizontalPadding,
                    end = PageHorizontalPadding,
                    top = PageVerticalPadding,
                    bottom = innerPadding.calculateBottomPadding() + PageVerticalPadding + navBottom,
                )
                PullToRefreshBox(
                    isRefreshing = state.loading && !state.isPlaceholder && current != null,
                    onRefresh = {
                        viewModel.load(appId, packageName, externalQuery, source, forceRefresh = true)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                ) {
                    Crossfade(
                        targetState = phase,
                        modifier = Modifier.fillMaxSize(),
                        label = "detail",
                    ) { target ->
                        when (target) {
                            DetailPhase.Loading -> LoadingBox(Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()))
                            DetailPhase.Error -> MarketEmptyState(
                                title = state.errorMessage,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = innerPadding.calculateBottomPadding()),
                            )

                            DetailPhase.Content -> current?.let { detail ->
                                AppDetailContent(
                                    current = detail,
                                    isPlaceholder = state.isPlaceholder && state.loading,
                                    actionText = actionText,
                                    actionKind = actionKind ?: AppActionKind.INSTALL,
                                    currentDownloadState = currentDownloadState,
                                    showComments = showComments,
                                    showSameDeveloper = showSameDeveloper,
                                    showPromotions = showPromotions,
                                    contentPadding = contentPadding,
                                    viewModel = viewModel,
                                    uiPlatform = uiPlatform,
                                    saveImage = saveImage,
                                    onOpenDetail = onOpenDetail,
                                    onOpenHistory = onOpenHistory,
                                    hiddenScreenshot = expandedScreenshot,
                                    onExpandScreenshot = { expandedScreenshot = it },
                                    onScreenshotCardPositioned = { url, bounds ->
                                        if (bounds == null) screenshotCardBounds.remove(url) else screenshotCardBounds[url] = bounds
                                    },
                                    onPlayVideo = { playingVideo = it },
                                    playingVideoUrl = playingVideo?.url,
                                    onVideoCardPositioned = { url, bounds ->
                                        if (bounds == null) videoCardBounds.remove(url) else videoCardBounds[url] = bounds
                                    },
                                )
                            }
                        }
                    }
                }
            }

            current?.takeIf { expandedScreenshot >= 0 && it.screenshots.isNotEmpty() }?.let { detail ->
                ScreenshotViewer(
                    screenshots = detail.screenshots,
                    packageName = detail.app.packageName,
                    cardBounds = screenshotCardBounds,
                    initialPage = expandedScreenshot.coerceIn(0, detail.screenshots.lastIndex),
                    onPageChange = { expandedScreenshot = it },
                    onSaveImage = saveImage,
                    onClosed = { expandedScreenshot = -1 },
                )
            }

            playingVideo?.let { video ->
                AppVideoViewer(
                    video = video,
                    cardBounds = videoCardBounds[video.url],
                    onClosed = { playingVideo = null },
                )
            }
        }
    }
}

private enum class DetailPhase { Loading, Error, Content }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailContent(
    current: AppDetail,
    isPlaceholder: Boolean,
    actionText: String,
    actionKind: AppActionKind,
    currentDownloadState: State<DownloadState?>,
    showComments: Boolean,
    showSameDeveloper: Boolean,
    showPromotions: Boolean,
    contentPadding: PaddingValues,
    viewModel: AppDetailViewModel,
    uiPlatform: UiPlatform,
    saveImage: (String, String) -> Unit,
    onOpenDetail: (MarketAppInfo) -> Unit,
    onOpenHistory: (MarketAppInfo) -> Unit,
    hiddenScreenshot: Int,
    onExpandScreenshot: (Int) -> Unit,
    onScreenshotCardPositioned: (String, Rect?) -> Unit,
    onPlayVideo: (AppVideo) -> Unit,
    playingVideoUrl: String?,
    onVideoCardPositioned: (String, Rect?) -> Unit,
) {
    val previewTitle = stringResource(Res.string.preview)
    val promotionsTitle = stringResource(Res.string.featured_offers)
    val appInfoTitle = stringResource(Res.string.app_info)
    val historicalVersionsLabel = stringResource(Res.string.historical_versions)
    val historicalVersionsSummary = stringResource(Res.string.historical_versions_summary)

    val commentCount = maxOf(current.commentCount, current.comments.size.toLong())
    val commentsLabel = stringResource(
        Res.string.num_comments,
        formatCount(commentCount).ifBlank { "0" },
    )
    val commentsTitle = stringResource(Res.string.comments_and_scores)
    val sameDeveloperTitle = stringResource(Res.string.same_developer)
    val ageLabel = stringResource(Res.string.age_rating)
    val downloadCountLabel = stringResource(Res.string.download_count)
    val registrationLabel = stringResource(Res.string.registration_num)
    val privacyLabel = stringResource(Res.string.privacy_policy)
    val packageNameLabel = stringResource(Res.string.package_name)
    val tapToOpenText = stringResource(Res.string.tap_to_open)
    val viewMoreText = stringResource(Res.string.view_more)
    val appSizeLabel = stringResource(Res.string.app_size)
    val versionLabel = stringResource(Res.string.app_version)
    val updateTimeLabel = stringResource(Res.string.app_update_time)
    val introduction = current.introduction.ifBlank { current.brief }
    val uriHandler = LocalUriHandler.current
    var showCommentsSheet by rememberSaveable(current.app.appId) { mutableStateOf(false) }
    var showPromotionSheet by rememberSaveable(current.app.appId) { mutableStateOf(false) }
    var promotionSheetIndex by rememberSaveable(current.app.appId) { mutableIntStateOf(0) }
    val sheetPromotion = current.promotions.getOrNull(promotionSheetIndex)

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero frosted GlassCard
        item(key = "hero") {
            AppDetailHeroCard(
                current = current,
                actionText = actionText,
                actionKind = actionKind,
                downloadState = currentDownloadState.value,
                rating = formatRating(current.app.ratingScore),
                commentsLabel = commentsLabel,
                downloads = current.downloadCount
                    .takeUnless { current.app.source == AppSource.SAMSUNG }
                    ?.let { formatCount(it).ifBlank { "0" } },
                downloadsLabel = downloadCountLabel,
                appSize = formatSize(current.app.apkSize).ifBlank { "--" },
                appSizeLabel = appSizeLabel,
                versionLabel = versionLabel,
                ageLabel = ageLabel,
                onReviewsClick = if (current.comments.isNotEmpty()) {
                    { showCommentsSheet = true }
                } else {
                    null
                },
                onAction = {
                    when (actionKind) {
                        AppActionKind.OPEN -> viewModel.openApp(current.app)
                        AppActionKind.INSTALL, AppActionKind.UPDATE -> viewModel.install(current.app)
                        AppActionKind.RESERVE -> Unit
                    }
                },
                onResumeDownload = {
                    when (actionKind) {
                        AppActionKind.OPEN -> viewModel.redownload(current.app)
                        AppActionKind.INSTALL, AppActionKind.UPDATE -> viewModel.install(current.app)
                        AppActionKind.RESERVE -> Unit
                    }
                },
                onInstallDownloaded = viewModel::installDownloaded,
                onCancel = { viewModel.cancelDownload(current.app.packageName) },
                onSaveImage = saveImage,
            )
        }

        // 2. Promotions carousel
        val showPromotionsSection = showPromotions && current.promotions.isNotEmpty()
        if (showPromotionsSection) {
            item(key = "promotions") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = promotionsTitle)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(
                            current.promotions,
                            key = { _, promotion -> promotion.previewImageUrl },
                        ) { index, promotion ->
                            PromotionPreview(
                                promotion = promotion,
                                fileName = "${current.app.packageName}_promotion_${index + 1}",
                                onClick = {
                                    promotionSheetIndex = index
                                    showPromotionSheet = true
                                },
                                onSaveImage = saveImage,
                            )
                        }
                    }
                }
            }
        }

        // 3. Screenshots & Videos carousel
        if (isPlaceholder || current.videos.isNotEmpty() || current.screenshots.isNotEmpty()) {
            item(key = "media") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = previewTitle)
                    LazyRow(
                        modifier = Modifier.height(PREVIEW_ITEM_HEIGHT),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isPlaceholder && current.videos.isEmpty() && current.screenshots.isEmpty()) {
                            items(3, key = { "skeleton_$it" }) {
                                Box(
                                    modifier = Modifier
                                        .width(PORTRAIT_PREVIEW_WIDTH)
                                        .height(PREVIEW_ITEM_HEIGHT)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                                )
                            }
                        } else {
                            itemsIndexed(
                                current.videos,
                                key = { _, video -> video.url },
                            ) { _, video ->
                                VideoPreviewCard(
                                    video = video,
                                    hidden = video.url == playingVideoUrl,
                                    onClick = { onPlayVideo(video) },
                                    onPositioned = { bounds -> onVideoCardPositioned(video.url, bounds) },
                                )
                            }
                            itemsIndexed(
                                current.screenshots,
                                key = { _, shot -> shot.url },
                            ) { index, shot ->
                                SaveableImageBox(
                                    url = shot.expandedUrl,
                                    fileName = "${current.app.packageName}_screenshot_${index + 1}",
                                    onClick = { onExpandScreenshot(index) },
                                    onSaveImage = saveImage,
                                ) {
                                    DisposableEffect(shot.url) {
                                        onDispose { onScreenshotCardPositioned(shot.url, null) }
                                    }
                                    Screenshot(
                                        screenshot = shot,
                                        modifier = Modifier
                                            .onGloballyPositioned {
                                                onScreenshotCardPositioned(
                                                    shot.url,
                                                    Rect(it.positionInRoot(), it.size.toSize()),
                                                )
                                            }
                                            .graphicsLayer { alpha = if (index == hiddenScreenshot) 0f else 1f }
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Changelog card
        if (current.changeLog.isNotBlank()) {
            item(key = "changelog") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = stringResource(Res.string.change_log))
                    CollapsibleGlassTextCard(text = current.changeLog)
                }
            }
        }

        // 5. Introduction card
        if (isPlaceholder || introduction.isNotBlank()) {
            item(key = "introduction") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = stringResource(Res.string.introduction))
                    if (isPlaceholder && introduction.isBlank()) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(lineColor),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(lineColor),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(lineColor),
                                )
                            }
                        }
                    } else {
                        CollapsibleGlassTextCard(text = introduction)
                    }
                }
            }
        }

        // 6. Developer / App Info card + Historical Versions entry
        item(key = "appinfo") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassSectionTitle(text = appInfoTitle)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    var hasPreviousRow = false

                    if (current.app.packageName.isNotBlank()) {
                        GlassPreferenceRow(
                            title = packageNameLabel,
                            summary = current.app.packageName,
                            showChevron = false,
                        )
                        hasPreviousRow = true
                    }
                    if (current.app.versionName.isNotBlank()) {
                        if (hasPreviousRow) GlassDivider()
                        GlassPreferenceRow(
                            title = versionLabel,
                            value = current.app.versionName,
                            showChevron = false,
                        )
                        hasPreviousRow = true
                    }
                    if (current.updateTime > 0L) {
                        val date = localDateOf(current.updateTime)
                        if (hasPreviousRow) GlassDivider()
                        GlassPreferenceRow(
                            title = updateTimeLabel,
                            value = stringResource(
                                Res.string.date_full,
                                date.year,
                                date.month.number,
                                date.day,
                            ),
                            showChevron = false,
                        )
                        hasPreviousRow = true
                    }
                    if (current.registrationNum.isNotBlank()) {
                        if (hasPreviousRow) GlassDivider()
                        GlassPreferenceRow(
                            title = registrationLabel,
                            summary = current.registrationNum,
                            showChevron = false,
                        )
                        hasPreviousRow = true
                    }
                    if (current.privacyUrl.isNotBlank()) {
                        if (hasPreviousRow) GlassDivider()
                        GlassPreferenceRow(
                            title = privacyLabel,
                            value = tapToOpenText,
                            showChevron = true,
                            onClick = { uriHandler.openUri(current.privacyUrl) },
                        )
                        hasPreviousRow = true
                    }
                    if (current.app.packageName.isNotBlank()) {
                        if (hasPreviousRow) GlassDivider()
                        GlassPreferenceRow(
                            title = historicalVersionsLabel,
                            summary = historicalVersionsSummary,
                            showChevron = true,
                            onClick = { onOpenHistory(current.app) },
                        )
                    }
                }
            }
        }

        // 7. Comments card
        if (showComments && current.comments.isNotEmpty()) {
            item(key = "comments") {
                val displayedComments = current.comments.take(2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = commentsTitle)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = formatRating(current.app.ratingScore),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = commentsLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            displayedComments.forEachIndexed { index, comment ->
                                if (index > 0) GlassDivider()
                                CommentContent(comment)
                            }
                            if (current.comments.size > 2) {
                                TextButton(
                                    onClick = { showCommentsSheet = true },
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Text(
                                        text = viewMoreText,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Related / Same developer apps card
        val sameDeveloper = current.sameDeveloperApps
            .filter {
                it.appId != current.app.appId &&
                    !it.packageName.equals(current.app.packageName, ignoreCase = true)
            }
            .take(3)
        if (showSameDeveloper && sameDeveloper.isNotEmpty()) {
            item(key = "samedev") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassSectionTitle(text = sameDeveloperTitle)
                    RelatedAppsCard(
                        apps = sameDeveloper,
                        onOpenDetail = onOpenDetail,
                    )
                }
            }
        }
    }

    if (showCommentsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCommentsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = commentsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "comments-summary") {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = formatRating(current.app.ratingScore),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = commentsLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                    }
                    itemsIndexed(
                        items = current.comments,
                        key = { index, comment -> "${index}_${comment.userName}" },
                    ) { index, comment ->
                        if (index > 0) {
                            GlassDivider(modifier = Modifier.padding(bottom = 12.dp))
                        }
                        CommentContent(comment)
                    }
                }
            }
        }
    }

    if (showPromotionSheet && sheetPromotion != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val openLinkFailedText = stringResource(Res.string.open_link_failed)
        ModalBottomSheet(
            onDismissRequest = { showPromotionSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            PromotionDetails(
                promotion = sheetPromotion,
                onOpenOffer = sheetPromotion.jumpUrl.takeIf(String::isNotBlank)?.let { jumpUrl ->
                    {
                        runCatching { uriHandler.openUri(jumpUrl) }
                            .onFailure { uiPlatform.showToast(openLinkFailedText) }
                    }
                },
            )
        }
    }
}

@Composable
private fun AppDetailHeroCard(
    current: AppDetail,
    actionText: String,
    actionKind: AppActionKind,
    downloadState: DownloadState?,
    rating: String,
    commentsLabel: String,
    downloads: String?,
    downloadsLabel: String,
    appSize: String,
    appSizeLabel: String,
    versionLabel: String,
    ageLabel: String,
    onReviewsClick: (() -> Unit)?,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: () -> Unit,
    onSaveImage: (String, String) -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SaveableImageBox(
                    url = current.app.icon,
                    fileName = "${current.app.packageName}_icon",
                    onSaveImage = onSaveImage,
                ) {
                    AppIcon(
                        url = current.app.icon,
                        size = 76.dp,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = appDisplayName(current.app.displayName, current.app.source),
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = current.app.publisherName.ifBlank { current.app.packageName },
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SmallTagBadge(text = appSourceLabel(current.app.source))
                        if (current.ageClassification.isNotBlank()) {
                            SmallTagBadge(
                                text = "${current.ageClassification} · $ageLabel",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // Rating / size / version / downloads pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroStatPill(
                    value = rating,
                    label = commentsLabel,
                    showStar = true,
                    onClick = onReviewsClick,
                )
                HeroStatPill(
                    value = appSize,
                    label = appSizeLabel,
                )
                if (current.app.versionName.isNotBlank()) {
                    HeroStatPill(
                        value = current.app.versionName,
                        label = versionLabel,
                    )
                }
                if (downloads != null) {
                    HeroStatPill(
                        value = downloads,
                        label = downloadsLabel,
                    )
                }
            }

            // Full-width AppActionButton
            AppActionButton(
                text = actionText,
                actionKind = actionKind,
                downloadState = downloadState,
                onAction = onAction,
                onResumeDownload = onResumeDownload,
                onInstallDownloaded = onInstallDownloaded,
                onCancel = onCancel,
                enabled = (actionKind == AppActionKind.OPEN || !current.app.isDownloadBlocked()) &&
                    actionKind != AppActionKind.RESERVE,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun HeroStatPill(
    value: String,
    label: String,
    showStar: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = value,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showStar) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_star_fill),
                        contentDescription = null,
                        tint = Color(0xFFFFB800),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailMoreMenu(
    canOpenOtherAppStore: Boolean,
    canRedownload: Boolean,
    canCancelDownload: Boolean,
    onShare: () -> Unit,
    onOpenOtherAppStore: () -> Unit,
    onRedownload: () -> Unit,
    onClearDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { showMenu = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.share)) },
                onClick = {
                    showMenu = false
                    onShare()
                },
            )
            if (canOpenOtherAppStore) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.open_in_other_app_store)) },
                    onClick = {
                        showMenu = false
                        onOpenOtherAppStore()
                    },
                )
            }
            if (canRedownload) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.reinstall)) },
                    onClick = {
                        showMenu = false
                        onRedownload()
                    },
                )
            }
            if (canCancelDownload) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.cancel_download)) },
                    onClick = {
                        showMenu = false
                        onClearDownload()
                    },
                )
            }
        }
    }
}

@Composable
private fun VideoPreviewCard(
    video: AppVideo,
    hidden: Boolean,
    onClick: () -> Unit,
    onPositioned: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(video.url) {
        onDispose { onPositioned(null) }
    }
    Box(
        modifier = modifier
            .height(PREVIEW_ITEM_HEIGHT)
            .aspectRatio(screenshotAspectRatio(video.orientation))
            .onGloballyPositioned {
                onPositioned(Rect(it.positionInRoot(), it.size.toSize()))
            }
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AppAsyncImage(
            url = video.coverUrl,
            contentDescription = video.title.takeIf { it.isNotBlank() },
            contentScale = ContentScale.Crop,
            fadeIn = true,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(Res.string.video_play),
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun PromotionPreview(
    promotion: AppPromotion,
    fileName: String,
    onClick: () -> Unit,
    onSaveImage: (String, String) -> Unit,
) {
    GlassCard(
        modifier = Modifier.width(PROMOTION_PREVIEW_WIDTH),
        cornerRadius = 18.dp,
    ) {
        SaveableImageBox(
            url = promotion.previewImageUrl,
            fileName = fileName,
            onClick = onClick,
            onSaveImage = onSaveImage,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AppAsyncImage(
                    url = promotion.previewImageUrl,
                    contentDescription = promotion.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(PROMOTION_PREVIEW_WIDTH / LANDSCAPE_SCREENSHOT_RATIO)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                )
                if (promotion.title.isNotBlank() || promotion.category.isNotBlank()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (promotion.title.isNotBlank()) {
                            Text(
                                text = promotion.title,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (promotion.category.isNotBlank()) {
                            Text(
                                text = promotion.category,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromotionDetails(
    promotion: AppPromotion,
    onOpenOffer: (() -> Unit)?,
) {
    var imageRatio by remember(promotion.expandedImageUrl) {
        mutableFloatStateOf(PROMOTION_EXPANDED_RATIO)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (promotion.expandedImageUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(imageRatio.coerceIn(0.6f, 2.2f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AppAsyncImage(
                    url = promotion.expandedImageUrl,
                    contentDescription = promotion.title,
                    contentScale = ContentScale.Crop,
                    onLoaded = { image ->
                        if (image.width > 0 && image.height > 0) {
                            imageRatio = image.width.toFloat() / image.height
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (promotion.title.isNotBlank()) {
            Text(
                text = promotion.title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        val labels = listOf(promotion.category, promotion.activityTag).filter(String::isNotBlank)
        if (labels.isNotEmpty()) {
            Text(
                text = labels.joinToString(" | "),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (promotion.description.isNotBlank()) {
            Text(
                text = promotion.description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            )
        }
        if (onOpenOffer != null) {
            AppButton(
                text = stringResource(Res.string.view_offer),
                onClick = onOpenOffer,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun CollapsibleGlassTextCard(
    text: String,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var hasVisualOverflow by remember(text) { mutableStateOf(false) }
    val showMore = !expanded && hasVisualOverflow
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = text,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) hasVisualOverflow = result.hasVisualOverflow
                },
            )
            if (showMore) {
                Text(
                    text = stringResource(Res.string.view_more),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable { expanded = true },
                )
            }
        }
    }
}

private fun Modifier.saveImageOnLongPress(
    url: String,
    fileName: String,
    onClick: (() -> Unit)? = null,
    onSave: (String, String) -> Unit,
): Modifier = if (onClick == null) {
    pointerInput(url, fileName) {
        detectTapGestures(onLongPress = { onSave(url, fileName) })
    }
} else {
    combinedClickable(
        onClick = onClick,
        onLongClick = { onSave(url, fileName) },
    )
}

@Composable
private fun SaveableImageBox(
    url: String,
    fileName: String,
    onClick: (() -> Unit)? = null,
    onSaveImage: (String, String) -> Unit,
    content: @Composable () -> Unit,
) {
    var showMenu by remember(url, fileName) { mutableStateOf(false) }
    Box(
        modifier = Modifier.saveImageOnLongPress(
            url = url,
            fileName = fileName,
            onClick = onClick,
            onSave = { _, _ -> showMenu = true },
        ),
    ) {
        content()
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.save_image)) },
                onClick = {
                    showMenu = false
                    onSaveImage(url, fileName)
                },
            )
        }
    }
}

@Composable
private fun Screenshot(
    screenshot: AppScreenshot,
    modifier: Modifier = Modifier,
) {
    AppAsyncImage(
        url = screenshot.url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        fadeIn = true,
        modifier = Modifier
            .height(PREVIEW_ITEM_HEIGHT)
            .aspectRatio(screenshotAspectRatio(screenshot.orientation))
            .then(modifier)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

// 全屏截图查看层：变换阶段绘制独立图层，浏览阶段是纯 Pager，二者在进度端点处像素对齐无缝切换
@Composable
private fun ScreenshotViewer(
    screenshots: List<AppScreenshot>,
    packageName: String,
    cardBounds: Map<String, Rect>,
    initialPage: Int,
    onPageChange: (Int) -> Unit,
    onSaveImage: (String, String) -> Unit,
    onClosed: () -> Unit,
) {
    val platformContext = LocalPlatformContext.current
    val viewerRatios = remember(screenshots) { mutableStateMapOf<String, Float>() }
    suspend fun ensureRatio(shot: AppScreenshot) {
        if (viewerRatios.containsKey(shot.url)) return
        val imageLoader = SingletonImageLoader.get(platformContext)
        val image = withTimeoutOrNull(SCREENSHOT_VIEWER_RATIO_TIMEOUT_MS.milliseconds) {
            imageLoader.execute(
                ImageRequest.Builder(platformContext)
                    .data(shot.url)
                    .size(SCREENSHOT_RATIO_SAMPLE_PX)
                    .build()
            ).image
        }
        viewerRatios[shot.url] = if (image != null && image.width > 0 && image.height > 0) {
            image.width.toFloat() / image.height
        } else {
            screenshotAspectRatio(shot.orientation)
        }
    }

    val pagerState = rememberPagerState(initialPage = initialPage) { screenshots.size }
    val currentOnPageChange by rememberUpdatedState(onPageChange)
    LaunchedEffect(pagerState, screenshots) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            currentOnPageChange(page)
            listOf(page, page - 1, page + 1)
                .filter { it in screenshots.indices }
                .forEach { index ->
                    launch { ensureRatio(screenshots[index]) }
                }
        }
    }

    val progress = remember { Animatable(0f) }
    var browsing by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(screenshots, initialPage) {
        ensureRatio(screenshots[initialPage])
        progress.animateTo(1f, tween(SCREENSHOT_VIEWER_ANIM_MS))
        browsing = true
    }
    val animationScope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        if (!closing) {
            closing = true
            browsing = false
            animationScope.launch {
                progress.animateTo(0f, tween(SCREENSHOT_VIEWER_ANIM_MS))
                onClosed()
            }
        }
    }

    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = !closing,
        onBackCompleted = dismiss,
    )

    var viewerOrigin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { viewerOrigin = it.positionInRoot() }
            .pointerInput(Unit) { detectTapGestures { dismiss() } },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                .background(Color.Black),
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (browsing) 1f else 0f },
            userScrollEnabled = browsing,
        ) { page ->
            val shot = screenshots[page]
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AppAsyncImage(
                    url = shot.expandedUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    placeholderMemoryCacheUrl = shot.url,
                    modifier = Modifier.aspectRatio(
                        viewerRatios[shot.url] ?: screenshotAspectRatio(shot.orientation)
                    ),
                )
            }
        }

        if (browsing) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val activeShot = screenshots.getOrNull(pagerState.currentPage)
                if (activeShot != null) {
                    IconButton(
                        onClick = {
                            onSaveImage(
                                activeShot.expandedUrl,
                                "${packageName}_screenshot_${pagerState.currentPage + 1}",
                            )
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(Res.string.save_image),
                            tint = Color.White,
                        )
                    }
                }
                IconButton(
                    onClick = dismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.video_close),
                        tint = Color.White,
                    )
                }
            }
        }

        if (!browsing) {
            val shot = screenshots[pagerState.currentPage]
            val ratio = viewerRatios[shot.url] ?: screenshotAspectRatio(shot.orientation)
            val containerWidth = constraints.maxWidth.toFloat()
            val containerHeight = constraints.maxHeight.toFloat()
            val fitWidth = minOf(containerWidth, containerHeight * ratio)
            val fitRect = Rect(
                Offset((containerWidth - fitWidth) / 2f, (containerHeight - fitWidth / ratio) / 2f),
                Size(fitWidth, fitWidth / ratio),
            )
            val cardRect = cardBounds[shot.url]?.translate(-viewerOrigin)
                ?: offscreenCardRect(screenshots, pagerState.currentPage, cardBounds, containerWidth, viewerOrigin)
                ?: fitRect
            val cornerDp by remember(progress) {
                derivedStateOf { (SCREENSHOT_CORNER_DP * (1f - progress.value)).roundToInt() }
            }
            AppAsyncImage(
                url = shot.expandedUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderMemoryCacheUrl = shot.url,
                modifier = Modifier
                    .animatedRect { lerp(cardRect, fitRect, progress.value) }
                    .clip(RoundedCornerShape(cornerDp.dp)),
            )
        }
    }
}

private fun offscreenCardRect(
    screenshots: List<AppScreenshot>,
    targetIndex: Int,
    cardBounds: Map<String, Rect>,
    containerWidth: Float,
    viewerOrigin: Offset,
): Rect? {
    val known = screenshots.withIndex().mapNotNull { (index, shot) ->
        cardBounds[shot.url]?.let { index to it.translate(-viewerOrigin) }
    }
    val nearest = known.minByOrNull { abs(it.first - targetIndex) } ?: return null
    val reference = nearest.second
    val left = if (targetIndex > nearest.first) containerWidth else -reference.width
    return Rect(Offset(left, reference.top), Size(reference.width, reference.height))
}

internal fun screenshotAspectRatio(orientation: ScreenshotOrientation): Float =
    when (orientation) {
        ScreenshotOrientation.PORTRAIT -> PORTRAIT_SCREENSHOT_RATIO
        ScreenshotOrientation.LANDSCAPE -> LANDSCAPE_SCREENSHOT_RATIO
    }

@Composable
private fun CommentContent(comment: AppComment) {
    val body = remember(comment.content) {
        comment.content.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CommentHeader(comment)
        Text(
            text = body,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
        )
    }
}

@Composable
private fun CommentHeader(comment: AppComment) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = comment.userName,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (comment.score > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val filled = remember(comment.score) { comment.score.roundToInt().coerceIn(1, 5) }
                repeat(5) { index ->
                    if (index < filled) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_star_fill),
                            contentDescription = null,
                            tint = Color(0xFFFFB800),
                            modifier = Modifier.size(15.dp),
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.ic_star),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatRating(score: Double): String =
    ((score * 10).roundToInt() / 10.0).toString()
