package top.app.market.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.about_aurora_summary
import top.app.market.resources.about_open_source_licenses
import top.app.market.resources.about_project
import top.app.market.resources.about_title
import top.app.market.resources.already_latest_version
import top.app.market.resources.check_for_updates
import top.app.market.resources.check_for_updates_summary
import top.app.market.resources.check_update_failed
import top.app.market.resources.checking_for_updates
import top.app.market.resources.ic_launcher
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.LocalTopToast
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.viewmodel.AppUpdateEvent
import top.app.market.viewmodel.AppUpdateViewModel

@Composable
fun AboutScreen(
    updateViewModel: AppUpdateViewModel,
    onBack: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
) {
    val isChecking by updateViewModel.isChecking.collectAsStateWithLifecycle()
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val auroraSummary = stringResource(Res.string.about_aurora_summary)
    val licenses = remember(auroraSummary) {
        listOf(
            Triple("AndroidX Activity", "developer.android.com/jetpack/androidx/releases/activity", "https://developer.android.com/jetpack/androidx/releases/activity"),
            Triple("AndroidX Core", "developer.android.com/jetpack/androidx/releases/core", "https://developer.android.com/jetpack/androidx/releases/core"),
            Triple("AndroidX DataStore", "developer.android.com/jetpack/androidx/releases/datastore", "https://developer.android.com/jetpack/androidx/releases/datastore"),
            Triple("AndroidX Lifecycle", "developer.android.com/jetpack/androidx/releases/lifecycle", "https://developer.android.com/jetpack/androidx/releases/lifecycle"),
            Triple("AndroidX Navigation Event", "developer.android.com/jetpack/androidx/releases/navigationevent", "https://developer.android.com/jetpack/androidx/releases/navigationevent"),
            Triple("AndroidX SplashScreen", "developer.android.com/jetpack/androidx/releases/core", "https://developer.android.com/jetpack/androidx/releases/core"),
            Triple("Aurora Store", auroraSummary, "https://auroraoss.com"),
            Triple("coil", "github.com/coil-kt/coil", "https://github.com/coil-kt/coil"),
            Triple("Compose Media Player", "github.com/kdroidFilter/ComposeMediaPlayer", "https://github.com/kdroidFilter/ComposeMediaPlayer"),
            Triple("Compose Multiplatform", "github.com/JetBrains/compose-multiplatform", "https://github.com/JetBrains/compose-multiplatform"),
            Triple("HDiffPatch", "github.com/sisong/HDiffPatch", "https://github.com/sisong/HDiffPatch"),
            Triple("HiddenApiBypass", "github.com/LSPosed/AndroidHiddenApiBypass", "https://github.com/LSPosed/AndroidHiddenApiBypass"),
            Triple("HyperNotification", "github.com/xzakota/HyperNotification", "https://github.com/xzakota/HyperNotification"),
            Triple("Koin", "github.com/InsertKoinIO/koin", "https://github.com/InsertKoinIO/koin"),
            Triple("kotlinx-datetime", "github.com/Kotlin/kotlinx-datetime", "https://github.com/Kotlin/kotlinx-datetime"),
            Triple("kotlinx.collections.immutable", "github.com/Kotlin/kotlinx.collections.immutable", "https://github.com/Kotlin/kotlinx.collections.immutable"),
            Triple("kotlinx.coroutines", "github.com/Kotlin/kotlinx.coroutines", "https://github.com/Kotlin/kotlinx.coroutines"),
            Triple("kotlinx.serialization", "github.com/Kotlin/kotlinx.serialization", "https://github.com/Kotlin/kotlinx.serialization"),
            Triple("ktor", "github.com/ktorio/ktor", "https://github.com/ktorio/ktor"),
            Triple("Shizuku", "github.com/HSSkyBoy/Shizuku", "https://github.com/HSSkyBoy/Shizuku"),
        )
    }

    MarketScaffold(
        title = stringResource(Res.string.about_title),
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + navBottom + 24.dp,
            ),
        ) {
            item(key = "hero") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            modifier = Modifier.size(84.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 4.dp,
                        ) {
                            Image(
                                painter = painterResource(Res.drawable.ic_launcher),
                                contentDescription = misc.VersionInfo.APP_NAME,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = misc.VersionInfo.APP_NAME,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        ) {
                            Text(
                                text = "v${misc.VersionInfo.VERSION_NAME} (${misc.VersionInfo.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            item(key = "section-project") {
                GlassSectionTitle(text = stringResource(Res.string.about_project))
            }

            item(key = "project-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassPreferenceRow(
                        title = stringResource(Res.string.check_for_updates),
                        summary = if (isChecking) {
                            stringResource(Res.string.checking_for_updates)
                        } else {
                            stringResource(Res.string.check_for_updates_summary)
                        },
                        icon = Icons.Rounded.SystemUpdate,
                        trailing = if (isChecking) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            if (!isChecking) {
                                updateViewModel.checkForUpdate(misc.VersionInfo.VERSION_NAME, manual = true)
                            }
                        },
                    )
                    GlassDivider()
                    GlassPreferenceRow(
                        title = "GitHub",
                        summary = "github.com/865988/AppMarket",
                        icon = Icons.Rounded.Code,
                        onClick = { onOpenUrl("https://github.com/865988/AppMarket") },
                    )
                }
            }

            item(key = "section-licenses") {
                GlassSectionTitle(text = stringResource(Res.string.about_open_source_licenses))
            }

            item(key = "licenses-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    licenses.forEachIndexed { index, (title, summary, url) ->
                        if (index > 0) GlassDivider()
                        GlassPreferenceRow(
                            title = title,
                            summary = summary,
                            onClick = { onOpenUrl(url) },
                        )
                    }
                }
            }
        }
    }
}
