package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.installer.InstallerAttributionMode
import top.app.market.domain.model.installer.InstallerFallbackMode
import top.app.market.domain.model.installer.InstallerMode
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.installer_attribution
import top.app.market.resources.installer_attribution_auto
import top.app.market.resources.installer_attribution_auto_summary
import top.app.market.resources.installer_attribution_custom
import top.app.market.resources.installer_attribution_custom_hint
import top.app.market.resources.installer_attribution_custom_summary
import top.app.market.resources.installer_attribution_custom_title
import top.app.market.resources.installer_attribution_google_play
import top.app.market.resources.installer_attribution_google_play_summary
import top.app.market.resources.installer_attribution_none
import top.app.market.resources.installer_attribution_none_summary
import top.app.market.resources.installer_auto_launch_confirm
import top.app.market.resources.installer_auto_launch_confirm_summary
import top.app.market.resources.installer_delete_after_install
import top.app.market.resources.installer_delete_after_install_summary
import top.app.market.resources.installer_fallback
import top.app.market.resources.installer_fallback_none
import top.app.market.resources.installer_fallback_none_summary
import top.app.market.resources.installer_fallback_standard
import top.app.market.resources.installer_fallback_standard_summary
import top.app.market.resources.installer_fallback_third_party
import top.app.market.resources.installer_fallback_third_party_pick_hint
import top.app.market.resources.installer_fallback_third_party_pick_title
import top.app.market.resources.installer_fallback_third_party_summary
import top.app.market.resources.installer_mode_default
import top.app.market.resources.installer_mode_default_summary
import top.app.market.resources.installer_mode_root
import top.app.market.resources.installer_mode_root_summary
import top.app.market.resources.installer_mode_shizuku
import top.app.market.resources.installer_mode_shizuku_summary
import top.app.market.resources.installer_mode_third_party
import top.app.market.resources.installer_mode_third_party_summary
import top.app.market.resources.installer_no_user_action
import top.app.market.resources.installer_no_user_action_summary
import top.app.market.resources.installer_none
import top.app.market.resources.installer_pick
import top.app.market.resources.installer_save_to_downloads
import top.app.market.resources.installer_save_to_downloads_summary
import top.app.market.resources.installer_section
import top.app.market.resources.save
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassConfirmDialog
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.GlassOptionSheet
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.GlassSwitchRow
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.viewmodel.InstallerPickerTarget
import top.app.market.viewmodel.InstallerSettingsViewModel

@Composable
fun InstallerSettingsScreen(
    viewModel: InstallerSettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showFallbackSheet by remember { mutableStateOf(false) }
    var showAttributionSheet by remember { mutableStateOf(false) }

    val fallbackModes = remember {
        listOf(
            InstallerFallbackMode.STANDARD,
            InstallerFallbackMode.THIRD_PARTY,
            InstallerFallbackMode.NONE,
        )
    }
    val fallbackItems = listOf(
        stringResource(Res.string.installer_fallback_standard),
        stringResource(Res.string.installer_fallback_third_party),
        stringResource(Res.string.installer_fallback_none),
    )

    val attributionModes = remember {
        listOf(
            InstallerAttributionMode.AUTO_BY_SOURCE,
            InstallerAttributionMode.GOOGLE_PLAY,
            InstallerAttributionMode.CUSTOM,
            InstallerAttributionMode.NONE,
        )
    }
    val attributionItems = listOf(
        stringResource(Res.string.installer_attribution_auto),
        stringResource(Res.string.installer_attribution_google_play),
        stringResource(Res.string.installer_attribution_custom),
        stringResource(Res.string.installer_attribution_none),
    )

    MarketScaffold(
        title = stringResource(Res.string.installer_section),
        onBack = onBack,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + navBottom + 24.dp,
            ),
        ) {
            item(key = "mode") {
                val selectedInstaller = state.installerCandidates.firstOrNull {
                    it.packageName == state.thirdPartyInstallerPackage
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    InstallerModeRow(
                        label = stringResource(Res.string.installer_mode_default),
                        summary = stringResource(Res.string.installer_mode_default_summary),
                        selected = state.mode == InstallerMode.STANDARD,
                        onClick = { viewModel.setMode(InstallerMode.STANDARD) },
                    )
                    GlassDivider()
                    InstallerModeRow(
                        label = stringResource(Res.string.installer_mode_root),
                        summary = stringResource(Res.string.installer_mode_root_summary),
                        selected = state.mode == InstallerMode.ROOT,
                        onClick = { viewModel.setMode(InstallerMode.ROOT) },
                    )
                    GlassDivider()
                    InstallerModeRow(
                        label = stringResource(Res.string.installer_mode_shizuku),
                        summary = stringResource(Res.string.installer_mode_shizuku_summary),
                        selected = state.mode == InstallerMode.SHIZUKU,
                        onClick = { viewModel.setMode(InstallerMode.SHIZUKU) },
                    )
                    GlassDivider()
                    InstallerModeRow(
                        label = stringResource(Res.string.installer_mode_third_party),
                        summary = selectedInstaller?.label
                            ?: stringResource(Res.string.installer_mode_third_party_summary),
                        selected = state.mode == InstallerMode.THIRD_PARTY,
                        onClick = viewModel::showThirdPartyInstallerPicker,
                    )
                }
            }

            if (state.mode == InstallerMode.ROOT || state.mode == InstallerMode.SHIZUKU) {
                item(key = "fallback") {
                    val selectedFallbackInstaller = state.installerCandidates.firstOrNull {
                        it.packageName == state.fallbackThirdPartyPackage
                    }
                    val fallbackSummary = when (state.fallbackMode) {
                        InstallerFallbackMode.NONE ->
                            stringResource(Res.string.installer_fallback_none_summary)
                        InstallerFallbackMode.STANDARD ->
                            stringResource(Res.string.installer_fallback_standard_summary)
                        InstallerFallbackMode.THIRD_PARTY -> {
                            val label = selectedFallbackInstaller?.label
                                ?: state.fallbackThirdPartyPackage.takeIf { it.isNotBlank() }
                            if (label != null) {
                                stringResource(Res.string.installer_fallback_third_party_summary, label)
                            } else {
                                stringResource(Res.string.installer_fallback_third_party_pick_hint)
                            }
                        }
                    }
                    val selectedFallbackIndex = fallbackModes.indexOf(state.fallbackMode).coerceAtLeast(0)
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        GlassPreferenceRow(
                            title = stringResource(Res.string.installer_fallback),
                            summary = fallbackSummary,
                            value = fallbackItems.getOrNull(selectedFallbackIndex),
                            onClick = { showFallbackSheet = true },
                        )
                        if (state.fallbackMode == InstallerFallbackMode.THIRD_PARTY) {
                            GlassDivider()
                            GlassPreferenceRow(
                                title = stringResource(Res.string.installer_fallback_third_party_pick_title),
                                summary = selectedFallbackInstaller?.label
                                    ?: state.fallbackThirdPartyPackage.ifBlank {
                                        stringResource(Res.string.installer_fallback_third_party_pick_hint)
                                    },
                                onClick = viewModel::showFallbackThirdPartyInstallerPicker,
                            )
                        }
                    }
                }

                item(key = "attribution") {
                    val attributionSummary = when (state.attributionMode) {
                        InstallerAttributionMode.AUTO_BY_SOURCE ->
                            stringResource(Res.string.installer_attribution_auto_summary)
                        InstallerAttributionMode.GOOGLE_PLAY ->
                            stringResource(Res.string.installer_attribution_google_play_summary)
                        InstallerAttributionMode.CUSTOM -> {
                            if (state.attributionCustomPackage.isNotBlank()) {
                                stringResource(
                                    Res.string.installer_attribution_custom_summary,
                                    state.attributionCustomPackage,
                                )
                            } else {
                                stringResource(Res.string.installer_attribution_custom_hint)
                            }
                        }
                        InstallerAttributionMode.NONE ->
                            stringResource(Res.string.installer_attribution_none_summary)
                    }
                    val selectedAttributionIndex = attributionModes.indexOf(state.attributionMode).coerceAtLeast(0)
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        GlassPreferenceRow(
                            title = stringResource(Res.string.installer_attribution),
                            summary = attributionSummary,
                            value = attributionItems.getOrNull(selectedAttributionIndex),
                            onClick = { showAttributionSheet = true },
                        )
                        if (state.attributionMode == InstallerAttributionMode.CUSTOM) {
                            GlassDivider()
                            GlassPreferenceRow(
                                title = stringResource(Res.string.installer_attribution_custom_title),
                                summary = state.attributionCustomPackage.ifBlank {
                                    stringResource(Res.string.installer_attribution_custom_hint)
                                },
                                onClick = viewModel::showCustomAttributionDialog,
                            )
                        }
                    }
                }
            }

            item(key = "save") {
                val deleteAfterInstall = state.mode == InstallerMode.THIRD_PARTY
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassSwitchRow(
                        title = stringResource(
                            if (deleteAfterInstall) {
                                Res.string.installer_delete_after_install
                            } else {
                                Res.string.installer_save_to_downloads
                            },
                        ),
                        summary = stringResource(
                            if (deleteAfterInstall) {
                                Res.string.installer_delete_after_install_summary
                            } else {
                                Res.string.installer_save_to_downloads_summary
                            },
                        ),
                        checked = if (deleteAfterInstall) !state.saveToDownloads else state.saveToDownloads,
                        onCheckedChange = { checked ->
                            viewModel.setSaveToDownloads(if (deleteAfterInstall) !checked else checked)
                        },
                    )
                    if (state.mode == InstallerMode.STANDARD) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.installer_auto_launch_confirm),
                            summary = stringResource(Res.string.installer_auto_launch_confirm_summary),
                            checked = state.autoLaunchConfirmUi,
                            onCheckedChange = viewModel::setAutoLaunchConfirmUi,
                        )
                        if (state.userActionNotRequiredConfigurable) {
                            GlassDivider()
                            GlassSwitchRow(
                                title = stringResource(Res.string.installer_no_user_action),
                                summary = stringResource(Res.string.installer_no_user_action_summary),
                                checked = state.userActionNotRequiredEnabled,
                                onCheckedChange = viewModel::setUserActionNotRequiredEnabled,
                            )
                        }
                    }
                }
            }
        }

        GlassOptionSheet(
            visible = showFallbackSheet,
            title = stringResource(Res.string.installer_fallback),
            options = fallbackItems,
            selectedIndex = fallbackModes.indexOf(state.fallbackMode).coerceAtLeast(0),
            onSelect = { index ->
                fallbackModes.getOrNull(index)?.let(viewModel::setFallbackMode)
            },
            onDismiss = { showFallbackSheet = false },
        )

        GlassOptionSheet(
            visible = showAttributionSheet,
            title = stringResource(Res.string.installer_attribution),
            options = attributionItems,
            selectedIndex = attributionModes.indexOf(state.attributionMode).coerceAtLeast(0),
            onSelect = { index ->
                attributionModes.getOrNull(index)?.let(viewModel::setAttributionMode)
            },
            onDismiss = { showAttributionSheet = false },
        )

        val isPickingFallback = state.installerPickerTarget == InstallerPickerTarget.FALLBACK
        val pickerTitle = stringResource(
            if (isPickingFallback) Res.string.installer_fallback_third_party_pick_title else Res.string.installer_pick,
        )
        val selectedPickerPackage = if (isPickingFallback) {
            state.fallbackThirdPartyPackage
        } else {
            state.thirdPartyInstallerPackage
        }
        if (state.installerCandidates.isNotEmpty()) {
            val selectedIndex = state.installerCandidates.indexOfFirst {
                it.packageName == selectedPickerPackage
            }
            GlassOptionSheet(
                visible = state.showInstallerPicker,
                title = pickerTitle,
                options = state.installerCandidates.map { it.label },
                summaries = state.installerCandidates.map { it.packageName },
                selectedIndex = selectedIndex,
                onSelect = { index ->
                    state.installerCandidates.getOrNull(index)?.let(viewModel::selectThirdPartyInstaller)
                },
                onDismiss = viewModel::dismissThirdPartyInstallerPicker,
            )
        } else {
            GlassConfirmDialog(
                visible = state.showInstallerPicker,
                title = pickerTitle,
                text = stringResource(Res.string.installer_none),
                confirmText = stringResource(Res.string.cancel),
                onConfirm = viewModel::dismissThirdPartyInstallerPicker,
                onDismiss = viewModel::dismissThirdPartyInstallerPicker,
            )
        }

        if (state.showCustomAttributionDialog) {
            var customInput by remember(state.showCustomAttributionDialog, state.attributionCustomPackage) {
                mutableStateOf(state.attributionCustomPackage)
            }
            AlertDialog(
                onDismissRequest = viewModel::dismissCustomAttributionDialog,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = stringResource(Res.string.installer_attribution_custom_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it },
                        label = { Text(stringResource(Res.string.installer_attribution_custom_title)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.setAttributionCustomPackage(customInput) },
                        enabled = customInput.isNotBlank(),
                    ) {
                        Text(stringResource(Res.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissCustomAttributionDialog) {
                        Text(stringResource(Res.string.cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun InstallerModeRow(
    label: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    GlassPreferenceRow(
        title = label,
        summary = summary,
        showChevron = false,
        onClick = onClick,
        trailing = {
            RadioButton(
                selected = selected,
                onClick = onClick,
            )
        },
    )
}
