package top.app.market.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.domain.model.update.AppReleaseInfo
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.install
import top.app.market.resources.retry
import top.app.market.resources.update_default_release_notes
import top.app.market.resources.update_dialog_title
import top.app.market.resources.update_download_mirror
import top.app.market.resources.update_download_official
import top.app.market.resources.update_later
import top.app.market.ui.util.formatSize

@Composable
fun AppUpdateDialog(
    releaseInfo: AppReleaseInfo?,
    downloadState: DownloadState? = null,
    onDownload: (release: AppReleaseInfo, url: String) -> Unit,
    onInstall: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val displayInfo = releaseInfo ?: return
    val activeState = downloadState?.takeIf {
        it.versionName.isBlank() || it.versionName == displayInfo.versionName
    }
    val phase = activeState?.phase
    val isDownloading = phase == DownloadPhase.QUEUED || phase == DownloadPhase.DOWNLOADING
    val isInstalling = phase == DownloadPhase.INSTALLING || phase == DownloadPhase.AWAITING_USER_ACTION
    val isDownloaded = activeState?.isComplete == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.update_dialog_title, displayInfo.versionName),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (displayInfo.apkSize > 0L) {
                    Text(
                        text = formatSize(displayInfo.apkSize),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SelectionContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = displayInfo.releaseNotes.ifBlank { stringResource(Res.string.update_default_release_notes) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(16.dp))

                when {
                    isDownloading -> {
                        val progress = activeState.progress?.coerceIn(0, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (phase == DownloadPhase.QUEUED) "准备下载..." else "正在下载安装包...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (progress != null) {
                                Text(
                                    text = "$progress%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(stringResource(Res.string.cancel), maxLines = 1)
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text("后台下载", maxLines = 1)
                            }
                        }
                    }

                    isInstalling -> {
                        Text(
                            text = "正在安装...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                    }

                    isDownloaded -> {
                        Button(
                            onClick = onInstall,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(stringResource(Res.string.install), maxLines = 1)
                        }
                    }

                    else -> {
                        if (phase == DownloadPhase.FAILED && activeState.errorMessage.isNotBlank()) {
                            Text(
                                text = activeState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onDownload(displayInfo, displayInfo.mirrorDownloadUrl) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (phase == DownloadPhase.FAILED) {
                                        "${stringResource(Res.string.retry)}·${stringResource(Res.string.update_download_mirror)}"
                                    } else {
                                        stringResource(Res.string.update_download_mirror)
                                    },
                                    maxLines = 1,
                                )
                            }
                            Button(
                                onClick = { onDownload(displayInfo, displayInfo.downloadUrl) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(stringResource(Res.string.update_download_official), maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.update_later))
                }
            }
        },
    )
}
