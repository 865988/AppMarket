package top.app.market.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.resources.Res
import top.app.market.resources.download_paused
import top.app.market.resources.downloading_short
import top.app.market.resources.install
import top.app.market.resources.installing_short
import top.app.market.resources.waiting_install_confirmation
import top.app.market.ui.model.AppActionKind

private val CompactActionPillWidth = 76.dp
private val CompactActionPillHeight = 34.dp

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 50.dp,
    minWidth: Dp = 64.dp,
    minHeight: Dp = 40.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
) {
    AppButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        insideMargin = insideMargin,
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 50.dp,
    minWidth: Dp = 64.dp,
    minHeight: Dp = 40.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.widthIn(min = minWidth).heightIn(min = minHeight),
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        colors = colors,
        contentPadding = insideMargin,
        content = content,
    )
}

@Composable
fun AppCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val container = if (primary) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    }
    val content = if (primary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.widthIn(min = 68.dp).height(CompactActionPillHeight),
        shape = RoundedCornerShape(50),
        color = if (enabled) container else container.copy(alpha = 0.45f),
        border = if (primary) null else BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) content else content.copy(alpha = 0.5f),
            )
        }
    }
}

internal fun DownloadState?.isStaleDownloadedFor(expectedVersionCode: Long): Boolean =
    this != null &&
        phase == DownloadPhase.DOWNLOADED &&
        expectedVersionCode > 0L &&
        versionCode > 0L &&
        versionCode < expectedVersionCode

@Composable
fun AppActionButton(
    text: String,
    actionKind: AppActionKind,
    downloadState: DownloadState?,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit = onAction,
    onInstallDownloaded: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
    expectedVersionCode: Long = 0L,
) {
    val effectiveDownloadState = downloadState?.takeUnless { it.isStaleDownloadedFor(expectedVersionCode) }
    val phase = effectiveDownloadState?.phase
    val isDownloadedReady = phase == DownloadPhase.DOWNLOADED
    val active = phase != null && phase != DownloadPhase.FAILED && !isDownloadedReady

    if (!active) {
        val buttonText = if (isDownloadedReady) stringResource(Res.string.install) else text
        val buttonClick: () -> Unit = if (isDownloadedReady) {
            { onInstallDownloaded(effectiveDownloadState.packageName) }
        } else {
            onAction
        }
        val buttonEnabled = if (isDownloadedReady) true else enabled
        val isPrimary = isDownloadedReady || actionKind == AppActionKind.INSTALL || actionKind == AppActionKind.UPDATE
        val btnModifier = if (fullWidth) {
            modifier.fillMaxWidth().height(46.dp)
        } else {
            modifier.width(CompactActionPillWidth)
        }
        if (fullWidth) {
            AppButton(
                text = buttonText,
                onClick = buttonClick,
                enabled = buttonEnabled,
                modifier = btnModifier,
                colors = if (isPrimary) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                },
            )
        } else {
            AppCompactButton(
                text = buttonText,
                onClick = buttonClick,
                enabled = buttonEnabled,
                primary = isPrimary,
                modifier = btnModifier,
            )
        }
        return
    }

    val progress = (effectiveDownloadState.progress ?: 0).coerceIn(0, 100) / 100f
    val label = when (phase) {
        DownloadPhase.QUEUED -> stringResource(Res.string.downloading_short)
        DownloadPhase.DOWNLOADING -> if (effectiveDownloadState.progress != null) "${effectiveDownloadState.progress}%" else stringResource(Res.string.downloading_short)
        DownloadPhase.PAUSED -> stringResource(Res.string.download_paused)
        DownloadPhase.DOWNLOADED -> stringResource(Res.string.install)
        DownloadPhase.INSTALLING -> stringResource(Res.string.installing_short)
        DownloadPhase.AWAITING_USER_ACTION -> stringResource(Res.string.waiting_install_confirmation)
        DownloadPhase.FAILED -> text
    }

    val clickAction: () -> Unit = when (phase) {
        DownloadPhase.QUEUED, DownloadPhase.DOWNLOADING -> onCancel
        DownloadPhase.PAUSED -> onResumeDownload
        DownloadPhase.DOWNLOADED, DownloadPhase.AWAITING_USER_ACTION -> ({ onInstallDownloaded(effectiveDownloadState.packageName) })
        DownloadPhase.INSTALLING -> ({})
        DownloadPhase.FAILED -> onAction
    }

    val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val showProgressFill = phase == DownloadPhase.DOWNLOADING || phase == DownloadPhase.PAUSED
    val textColor = contrastColor(
        foreground = MaterialTheme.colorScheme.onPrimaryContainer,
        background = trackColor,
    )
    val pillHeight = if (fullWidth) 46.dp else CompactActionPillHeight
    val boxModifier = (if (fullWidth) modifier.fillMaxWidth() else modifier.width(CompactActionPillWidth))
        .height(pillHeight)
        .clip(RoundedCornerShape(50))
        .background(trackColor)
        .drawBehind {
            if (showProgressFill) {
                val fraction = progress.coerceAtLeast(0.06f).coerceAtMost(1f)
                drawRect(
                    color = fillColor,
                    size = Size(width = size.width * fraction, height = size.height),
                )
            }
        }
        .clickable(enabled = phase != DownloadPhase.INSTALLING, onClick = clickAction)

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = if (fullWidth) 14.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (progress > 0.55f && showProgressFill) {
                contrastColor(MaterialTheme.colorScheme.onPrimary, fillColor)
            } else {
                textColor
            },
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

internal fun contrastRatio(a: Color, b: Color): Float {
    val l1 = a.luminance()
    val l2 = b.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

internal fun contrastColor(foreground: Color, background: Color): Color {
    if (contrastRatio(foreground, background) >= 3.0f) return foreground
    val whiteContrast = contrastRatio(Color.White, background)
    val blackContrast = contrastRatio(Color.Black, background)
    return if (whiteContrast >= blackContrast) Color.White else Color.Black
}
