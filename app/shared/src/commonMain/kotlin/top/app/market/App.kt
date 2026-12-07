package top.app.market

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import top.app.market.domain.model.download.DownloadMeta
import top.app.market.domain.model.install.InstallUserAction
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.repository.DownloadRepository
import top.app.market.domain.repository.InstallerPreferencesRepository
import top.app.market.domain.repository.ProfileRepository
import top.app.market.domain.repository.ThemePreferencesRepository
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.ApplyPredictiveBackPreference
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.already_latest_version
import top.app.market.resources.cancel
import top.app.market.resources.check_update_failed
import top.app.market.resources.confirm
import top.app.market.resources.go_to_settings
import top.app.market.resources.install_failed_title
import top.app.market.resources.install_permission_message
import top.app.market.resources.install_permission_settings_unavailable
import top.app.market.resources.install_permission_title
import top.app.market.resources.installer_delta_fallback_toast
import top.app.market.ui.component.AppUpdateDialog
import top.app.market.ui.component.GlassConfirmDialog
import top.app.market.ui.component.LocalTopToast
import top.app.market.ui.component.TopFloatingToastHost
import top.app.market.ui.component.TopToastState
import top.app.market.ui.navigation.AppNavigation
import top.app.market.ui.theme.AppMarketTheme
import top.app.market.ui.theme.GlassBackdrop
import top.app.market.ui.theme.LocalEnableNavigationBadge
import top.app.market.ui.util.AppLocaleProvider
import top.app.market.ui.util.LocalStripAppNameSubtitle
import top.app.market.viewmodel.AppUpdateEvent
import top.app.market.viewmodel.AppUpdateViewModel

internal const val SELF_PACKAGE_NAME = "top.nkbe.appmarket"

@Composable
fun App(
    externalDetailLink: MarketLink? = null,
    externalDetailQuery: String? = null,
    onExternalDetailConsumed: (MarketLink) -> Unit = {},
    externalSearchKeyword: String? = null,
    onExternalSearchConsumed: (String) -> Unit = {},
    externalOpenDownloads: Boolean = false,
    onExternalDownloadsConsumed: () -> Unit = {},
) {
    val profileStore = koinInject<ProfileRepository>()
    val downloads = koinInject<DownloadRepository>()
    val uiPlatform = koinInject<UiPlatform>()
    val updatePrefs = koinInject<UpdatePreferencesRepository>()
    val themePrefs = koinInject<ThemePreferencesRepository>()
    val appLanguage by themePrefs.appLanguage.collectAsStateWithLifecycle()
    val themeColorMode by themePrefs.colorMode.collectAsStateWithLifecycle()
    val morandiPreset by themePrefs.morandiPreset.collectAsStateWithLifecycle()
    val glassBlurDp by themePrefs.glassBlurDp.collectAsStateWithLifecycle()
    val glassCardOpacity by themePrefs.glassCardOpacity.collectAsStateWithLifecycle()
    val customWallpaperPath by themePrefs.customWallpaperPath.collectAsStateWithLifecycle()
    val enableNavigationBadge by themePrefs.enableNavigationBadge.collectAsStateWithLifecycle()
    val enablePredictiveBack by themePrefs.enablePredictiveBack.collectAsStateWithLifecycle()
    val pageScale by themePrefs.pageScale.collectAsStateWithLifecycle()
    val stripAppNameSubtitle by updatePrefs.stripAppNameSubtitle.collectAsStateWithLifecycle()

    val pendingUserAction by downloads.pendingUserAction.collectAsStateWithLifecycle(
        minActiveState = Lifecycle.State.RESUMED,
    )
    val downloadStates by downloads.states.collectAsStateWithLifecycle()
    val selfDownloadState = downloadStates[SELF_PACKAGE_NAME]

    val failureMessage = (pendingUserAction as? InstallUserAction.InstallationFailed)?.message
    var retainedFailureMessage by remember { mutableStateOf("") }
    LaunchedEffect(failureMessage) {
        if (failureMessage != null) retainedFailureMessage = failureMessage
    }
    val settingsUnavailableMessage = stringResource(Res.string.install_permission_settings_unavailable)
    val installerPrefs = koinInject<InstallerPreferencesRepository>()
    val appUpdateViewModel = koinViewModel<AppUpdateViewModel>()
    val newRelease by appUpdateViewModel.newRelease.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val topToastState = remember { TopToastState() }

    LaunchedEffect(Unit) {
        appUpdateViewModel.checkForUpdate(misc.VersionInfo.VERSION_NAME, manual = false)
    }
    LaunchedEffect(appUpdateViewModel) {
        appUpdateViewModel.events.collect { event ->
            val msg = when (event) {
                is AppUpdateEvent.AlreadyLatest -> getString(Res.string.already_latest_version)
                is AppUpdateEvent.CheckFailed -> getString(Res.string.check_update_failed)
            }
            topToastState.show(msg)
        }
    }
    LaunchedEffect(Unit) {
        downloads.deltaFallbacks.collect { fallback ->
            if (!installerPrefs.deltaFallbackNoticeEnabled()) return@collect
            topToastState.show(
                getString(Res.string.installer_delta_fallback_toast, fallback.artifactName, fallback.reason)
            )
        }
    }
    LaunchedEffect(Unit) { runCatching { profileStore.syncFromServerIfDue() }.let { } }

    ApplyPredictiveBackPreference(enablePredictiveBack)

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, pageScale) {
        Density(
            density = baseDensity.density * pageScale,
            fontScale = baseDensity.fontScale,
        )
    }

    AppLocaleProvider(appLanguage) {
        CompositionLocalProvider(
            LocalDensity provides scaledDensity,
            LocalEnableNavigationBadge provides enableNavigationBadge,
            LocalStripAppNameSubtitle provides stripAppNameSubtitle,
            LocalTopToast provides topToastState,
        ) {
            AppMarketTheme(
                colorMode = themeColorMode,
                morandiPreset = morandiPreset,
                glassBlurDp = glassBlurDp,
                glassCardOpacity = glassCardOpacity,
                customWallpaperPath = customWallpaperPath,
            ) {
                GlassBackdrop {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppNavigation(
                            appUpdateViewModel = appUpdateViewModel,
                            externalDetailLink = externalDetailLink,
                            externalDetailQuery = externalDetailQuery,
                            onExternalDetailConsumed = onExternalDetailConsumed,
                            externalSearchKeyword = externalSearchKeyword,
                            onExternalSearchConsumed = onExternalSearchConsumed,
                            externalOpenDownloads = externalOpenDownloads,
                            onExternalDownloadsConsumed = onExternalDownloadsConsumed,
                        )

                        TopFloatingToastHost(state = topToastState)

                        GlassConfirmDialog(
                            visible = pendingUserAction is InstallUserAction.GrantUnknownSourcesPermission,
                            title = stringResource(Res.string.install_permission_title),
                            text = stringResource(Res.string.install_permission_message),
                            confirmText = stringResource(Res.string.go_to_settings),
                            dismissText = stringResource(Res.string.cancel),
                            onConfirm = {
                                downloads.consumePendingUserAction()
                                if (!uiPlatform.openUnknownSourcesSettings()) {
                                    topToastState.show(settingsUnavailableMessage)
                                }
                            },
                            onDismiss = { downloads.consumePendingUserAction() },
                        )

                        GlassConfirmDialog(
                            visible = failureMessage != null,
                            title = stringResource(Res.string.install_failed_title),
                            text = retainedFailureMessage,
                            confirmText = stringResource(Res.string.confirm),
                            onConfirm = { downloads.consumePendingUserAction() },
                            onDismiss = { downloads.consumePendingUserAction() },
                        )

                        AppUpdateDialog(
                            releaseInfo = newRelease,
                            downloadState = selfDownloadState,
                            onDownload = { release, url ->
                                if (release.isDirectApk && uiPlatform.packageInstallationSupported) {
                                    downloads.start(
                                        DownloadMeta(
                                            appId = 0L,
                                            packageName = SELF_PACKAGE_NAME,
                                            displayName = misc.VersionInfo.APP_NAME,
                                            versionName = release.versionName,
                                            versionCode = misc.VersionInfo.VERSION_CODE.toLong() + 1L,
                                            url = url,
                                            size = release.apkSize,
                                            changeLog = release.releaseNotes,
                                            requestHeaders = mapOf("User-Agent" to "AppMarket-App"),
                                        ),
                                        installAfterDownload = true,
                                    )
                                } else {
                                    uriHandler.openUri(url)
                                    appUpdateViewModel.dismissUpdate()
                                }
                            },
                            onInstall = { downloads.install(SELF_PACKAGE_NAME) },
                            onCancelDownload = { downloads.cancel(SELF_PACKAGE_NAME) },
                            onDismiss = { appUpdateViewModel.dismissUpdate() },
                        )
                    }
                }
            }
        }
    }
}
