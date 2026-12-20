package top.app.market.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.Image as CoilImage
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.market.isDownloadBlocked
import top.app.market.domain.util.normalizeHttpsImageUrl
import top.app.market.platform.installedAppIconUri
import top.app.market.resources.Res
import top.app.market.resources.collapse_change_log
import top.app.market.resources.expand_change_log
import top.app.market.resources.ignore_once
import top.app.market.resources.ignore_permanent
import top.app.market.resources.no_change_log
import top.app.market.resources.search_ad_tag
import top.app.market.resources.search_quickapp_tag
import top.app.market.ui.model.AppActionKind
import top.app.market.ui.util.allowColorSampling
import top.app.market.ui.util.appDisplayName
import top.app.market.ui.util.appSourceLabel
import top.app.market.ui.util.dominantImageColor
import top.app.market.ui.util.formatSize

@Composable
fun AppAsyncImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    colorFilter: ColorFilter? = null,
    onDominantColor: ((Color) -> Unit)? = null,
    onLoaded: ((CoilImage) -> Unit)? = null,
    onError: (() -> Unit)? = null,
    placeholderMemoryCacheUrl: String? = null,
    fadeIn: Boolean = false,
    showLoadingIndicator: Boolean = false,
    loadingIndicatorAlignment: Alignment = Alignment.Center,
    loadingIndicatorColor: Color = Color.Gray,
) {
    val platformContext = LocalPlatformContext.current
    val model = remember(url, platformContext, onDominantColor != null, placeholderMemoryCacheUrl, fadeIn) {
        if (onDominantColor == null && placeholderMemoryCacheUrl == null && !fadeIn) {
            url
        } else {
            ImageRequest.Builder(platformContext)
                .data(url)
                .apply {
                    if (onDominantColor != null) allowColorSampling()
                    if (placeholderMemoryCacheUrl != null) placeholderMemoryCacheKey(placeholderMemoryCacheUrl)
                    if (fadeIn) crossfade(200)
                }
                .build()
        }
    }
    var loading by remember(url) { mutableStateOf(true) }
    var sampledImage by remember(url) { mutableStateOf<CoilImage?>(null) }
    val currentOnDominantColor by rememberUpdatedState(onDominantColor)
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val currentOnError by rememberUpdatedState(onError)
    LaunchedEffect(sampledImage) {
        val source = sampledImage ?: return@LaunchedEffect
        val color = withContext(Dispatchers.Default) { dominantImageColor(source) }
        color?.let { currentOnDominantColor?.invoke(it) }
    }
    val image = @Composable { imageModifier: Modifier ->
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = imageModifier,
            contentScale = contentScale,
            alignment = alignment,
            colorFilter = colorFilter,
            onSuccess = { state ->
                if (onDominantColor != null) sampledImage = state.result.image
                currentOnLoaded?.invoke(state.result.image)
                loading = false
            },
            onError = {
                loading = false
                currentOnError?.invoke()
            },
        )
    }
    if (showLoadingIndicator) {
        Box(modifier = modifier, contentAlignment = loadingIndicatorAlignment) {
            image(Modifier.matchParentSize())
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = loadingIndicatorColor,
                )
            }
        }
    } else {
        image(modifier)
    }
}

private const val MAX_ICON_REMOTE_RETRIES = 1
private const val ICON_RETRY_DELAY_MS = 800L

private sealed interface AppIconState {
    data class Remote(val attempt: Int = 0) : AppIconState
    data class WaitingRetry(val nextAttempt: Int) : AppIconState
    data object LocalFallback : AppIconState
    data object Placeholder : AppIconState
}

@Composable
fun AppIcon(
    url: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    fallbackPackageName: String? = null,
) {
    val primaryUrl = remember(url) { normalizeHttpsImageUrl(url) }
    val isRemotePrimary = remember(primaryUrl) {
        primaryUrl.startsWith("https://", ignoreCase = true) ||
            primaryUrl.startsWith("http://", ignoreCase = true)
    }
    val localFallbackUrl = remember(fallbackPackageName, primaryUrl) {
        fallbackPackageName
            ?.takeIf { it.isNotBlank() }
            ?.let(::installedAppIconUri)
            ?.takeIf { it != primaryUrl }
    }
    var iconState by remember(primaryUrl, localFallbackUrl) {
        mutableStateOf<AppIconState>(
            when {
                primaryUrl.isNotBlank() -> AppIconState.Remote(attempt = 0)
                localFallbackUrl != null -> AppIconState.LocalFallback
                else -> AppIconState.Placeholder
            }
        )
    }

    LaunchedEffect(iconState) {
        val waiting = iconState as? AppIconState.WaitingRetry ?: return@LaunchedEffect
        delay(ICON_RETRY_DELAY_MS)
        iconState = AppIconState.Remote(attempt = waiting.nextAttempt)
    }

    val shape = RoundedCornerShape(size * 0.24f)
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        when (val current = iconState) {
            AppIconState.Placeholder -> Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    modifier = Modifier.size(size * 0.52f),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }

            is AppIconState.WaitingRetry -> Unit

            is AppIconState.Remote -> key(primaryUrl, current.attempt) {
                AppAsyncImage(
                    url = primaryUrl,
                    contentDescription = null,
                    modifier = Modifier.size(size).clip(shape),
                    contentScale = ContentScale.Crop,
                    onError = {
                        iconState = when {
                            isRemotePrimary && current.attempt < MAX_ICON_REMOTE_RETRIES ->
                                AppIconState.WaitingRetry(nextAttempt = current.attempt + 1)
                            localFallbackUrl != null -> AppIconState.LocalFallback
                            else -> AppIconState.Placeholder
                        }
                    },
                )
            }

            AppIconState.LocalFallback -> {
                val fallbackUrl = localFallbackUrl.orEmpty()
                AppAsyncImage(
                    url = fallbackUrl,
                    contentDescription = null,
                    modifier = Modifier.size(size).clip(shape),
                    contentScale = ContentScale.Crop,
                    onError = { iconState = AppIconState.Placeholder },
                )
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun MarketEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!actionText.isNullOrBlank() && onAction != null) {
                    Spacer(Modifier.height(6.dp))
                    AppCompactButton(text = actionText, onClick = onAction, primary = true)
                }
            }
        }
    }
}

@Composable
fun SmallTagBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun AppRow(
    app: MarketAppInfo,
    actionText: String,
    actionKind: AppActionKind,
    downloadState: DownloadState?,
    onOpenDetail: () -> Unit,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit = onAction,
    onInstallDownloaded: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
    showChangeLog: Boolean = false,
    showVersionUpgrade: Boolean = false,
    showSearchTags: Boolean = false,
    showSourceTag: Boolean = false,
    onIgnoreOnce: (() -> Unit)? = null,
    onIgnorePermanent: (() -> Unit)? = null,
    onLaunchApp: (() -> Unit)? = null,
    onUninstallApp: (() -> Unit)? = null,
    onViewPackageName: (() -> Unit)? = null,
    onOpenInOtherMarket: (() -> Unit)? = null,
    actionEnabled: Boolean = !app.isDownloadBlocked(),
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var logExpanded by rememberSaveable(app.packageName) { mutableStateOf(false) }
    val hasContextMenu = onIgnoreOnce != null ||
        onIgnorePermanent != null ||
        onLaunchApp != null ||
        onUninstallApp != null ||
        onViewPackageName != null ||
        onOpenInOtherMarket != null

    Box(modifier = modifier.fillMaxWidth()) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpenDetail,
                    onLongClick = if (hasContextMenu) ({ menuExpanded = true }) else null,
                ),
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(url = app.icon, size = 50.dp, fallbackPackageName = app.packageName)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = appDisplayName(app.displayName, app.source),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (showSourceTag) {
                            SmallTagBadge(text = appSourceLabel(app.source))
                        }
                        if (showSearchTags && app.isAd) {
                            SmallTagBadge(
                                text = stringResource(Res.string.search_ad_tag),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (showSearchTags && app.type.equals("quickGame", ignoreCase = true)) {
                            SmallTagBadge(
                                text = stringResource(Res.string.search_quickapp_tag),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    val metaParts = buildList {
                        if (showVersionUpgrade && app.installedVersionName.isNotBlank() && app.versionName.isNotBlank()) {
                            add("${app.installedVersionName} → ${app.versionName}")
                        } else if (app.versionName.isNotBlank()) {
                            add(app.versionName)
                        }
                        if (app.deltaSize in 1L until app.apkSize) {
                            add(formatSize(app.deltaSize))
                        } else if (app.apkSize > 0L) {
                            add(formatSize(app.apkSize))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (app.deltaSize in 1L until app.apkSize) {
                            Text(
                                text = formatSize(app.apkSize),
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (hasContextMenu) {
                    Spacer(Modifier.width(4.dp))
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            DropdownMenuItem(
                                text = { Text("查看") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenDetail()
                                },
                            )
                            if (onLaunchApp != null) {
                                DropdownMenuItem(
                                    text = { Text("打开") },
                                    onClick = {
                                        menuExpanded = false
                                        onLaunchApp()
                                    },
                                )
                            }
                            if (onUninstallApp != null) {
                                DropdownMenuItem(
                                    text = { Text("卸载") },
                                    onClick = {
                                        menuExpanded = false
                                        onUninstallApp()
                                    },
                                )
                            }
                            if (onViewPackageName != null) {
                                DropdownMenuItem(
                                    text = { Text("查看包名") },
                                    onClick = {
                                        menuExpanded = false
                                        onViewPackageName()
                                    },
                                )
                            }
                            if (onIgnoreOnce != null) {
                                DropdownMenuItem(
                                    text = { Text("忽略当前更新") },
                                    onClick = {
                                        menuExpanded = false
                                        onIgnoreOnce()
                                    },
                                )
                            }
                            if (onIgnorePermanent != null) {
                                DropdownMenuItem(
                                    text = { Text("永久忽略更新") },
                                    onClick = {
                                        menuExpanded = false
                                        onIgnorePermanent()
                                    },
                                )
                            }
                            if (onOpenInOtherMarket != null) {
                                DropdownMenuItem(
                                    text = { Text("去其他市场查看") },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenInOtherMarket()
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                } else {
                    Spacer(Modifier.width(10.dp))
                }
                AppActionButton(
                    text = actionText,
                    actionKind = actionKind,
                    downloadState = downloadState,
                    onAction = onAction,
                    onResumeDownload = onResumeDownload,
                    onInstallDownloaded = onInstallDownloaded,
                    onCancel = onCancel,
                    enabled = actionEnabled,
                    expectedVersionCode = app.versionCode,
                )
            }

            if (showChangeLog) {
                val logText = app.changeLog.trim()
                Spacer(Modifier.height(10.dp))
                Surface(
                    onClick = { if (logText.isNotEmpty()) logExpanded = !logExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = logText.ifEmpty { stringResource(Res.string.no_change_log) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (logExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (logText.length > 60 || logText.contains('\n')) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    if (logExpanded) Res.string.collapse_change_log else Res.string.expand_change_log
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

@Composable
fun RelatedAppsCard(
    apps: List<MarketAppInfo>,
    onOpenDetail: (MarketAppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) return
    GlassCard(modifier = modifier.fillMaxWidth()) {
        apps.forEachIndexed { index, app ->
            if (index > 0) GlassDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = { onOpenDetail(app) })
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(url = app.icon, size = 44.dp, fallbackPackageName = app.packageName)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appDisplayName(app.displayName, app.source),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (app.versionName.isNotBlank() || app.apkSize > 0L) {
                        val sub = listOfNotNull(
                            app.versionName.takeIf { it.isNotBlank() },
                            app.apkSize.takeIf { it > 0L }?.let(::formatSize),
                        ).joinToString(" · ")
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
