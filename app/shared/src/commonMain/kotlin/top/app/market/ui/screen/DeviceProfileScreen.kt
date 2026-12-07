package top.app.market.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.AppSource.OPPO
import top.app.market.domain.model.market.AppSource.SAMSUNG
import top.app.market.domain.model.profile.MarketProfile
import top.app.market.domain.model.profile.ProfileSource
import top.app.market.domain.model.profile.ProfileTemplate
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.delete
import top.app.market.resources.device_profile
import top.app.market.resources.profile_delete_template_confirm
import top.app.market.resources.profile_save_template
import top.app.market.resources.profile_source
import top.app.market.resources.profile_source_current_device
import top.app.market.resources.profile_source_custom
import top.app.market.resources.profile_source_device
import top.app.market.resources.profile_source_preset
import top.app.market.resources.profile_template_name
import top.app.market.resources.save
import top.app.market.resources.saved
import top.app.market.ui.component.AppButton
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassChip
import top.app.market.ui.component.GlassOptionSheet
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.LoadingBox
import top.app.market.ui.component.LocalTopToast
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.navigation.PagerNavigationSpringSpec
import top.app.market.ui.util.appSourceLabel
import top.app.market.viewmodel.DeviceProfileViewModel

@Composable
fun DeviceProfileScreen(
    viewModel: DeviceProfileViewModel,
    onBack: () -> Unit,
) {
    val uiPlatform = koinInject<UiPlatform>()
    val topToast = LocalTopToast.current
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val templateNames by viewModel.templateNames.collectAsStateWithLifecycle()
    val overriddenFields by viewModel.overriddenFields.collectAsStateWithLifecycle()
    val canUseDevice by viewModel.canUseDevice.collectAsStateWithLifecycle()
    val oppoRequestContext by viewModel.oppoRequestContext.collectAsStateWithLifecycle()
    val samsungRequestContext by viewModel.samsungRequestContext.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val showSaveTemplateDialog by viewModel.showSaveTemplateDialog.collectAsStateWithLifecycle()
    var deleteTemplateSource by remember { mutableStateOf<AppSource?>(null) }
    val savedMsg = stringResource(Res.string.saved)
    val customLabel = stringResource(Res.string.profile_source_custom)
    val presetLabel = stringResource(Res.string.profile_source_preset)
    val oppoRequestValues = listOf(
        "user-region" to oppoRequestContext.userRegion,
        "system-locale" to oppoRequestContext.systemLocale,
        "supported-locales" to oppoRequestContext.supportedLocales,
        "locale" to oppoRequestContext.locale,
    )
    val samsungRequestValues = listOf(
        "countryCode" to samsungRequestContext.countryCode,
        "lang" to samsungRequestContext.language,
        "mcc" to samsungRequestContext.mcc,
        "mnc" to samsungRequestContext.mnc,
        "csc" to samsungRequestContext.csc,
    )
    val editableSources = DeviceProfileViewModel.EDITABLE_SOURCES
    val tabs = editableSources.map { appSourceLabel(it) }
    val pagerState = rememberPagerState(initialPage = 0) { editableSources.size }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    fun notifySaved() {
        if (topToast != null) {
            topToast.show(savedMsg)
        } else {
            uiPlatform.showToast(savedMsg)
        }
    }

    if (editableSources.any { profiles[it] == null }) {
        MarketScaffold(title = stringResource(Res.string.device_profile), onBack = onBack) { innerPadding ->
            LoadingBox(Modifier.fillMaxSize().padding(innerPadding))
        }
        return
    }

    // 页面切换后旧页仍组合在 pager 里，焦点会留在它的输入框上；切页时统一清掉。
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus()
    }

    MarketScaffold(
        title = stringResource(Res.string.device_profile),
        onBack = onBack,
        bottomContent = {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = PageHorizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(tabs) { index, label ->
                    GlassChip(
                        label = label,
                        selected = pagerState.currentPage == index,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = PagerNavigationSpringSpec,
                                )
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                overscrollEffect = null,
                userScrollEnabled = false,
            ) { page ->
                val appSource = editableSources[page]
                DeviceProfileSourcePage(
                    viewModel = viewModel,
                    appSource = appSource,
                    profile = profiles[appSource] ?: return@HorizontalPager,
                    source = sources[appSource] ?: ProfileSource.PRESET,
                    overridden = overriddenFields[appSource].orEmpty(),
                    selectedTemplate = templateNames[appSource],
                    templates = templates,
                    canUseDevice = canUseDevice[appSource] == true,
                    customLabel = customLabel,
                    presetLabel = presetLabel,
                    deviceLabel = deviceLabel(appSource),
                    oppoRequestValues = oppoRequestValues,
                    samsungRequestValues = samsungRequestValues,
                    hasCustomRequestContext = appSource == SAMSUNG &&
                        DeviceProfileViewModel.hasCustomSamsungRequestContext(
                            samsungRequestContext,
                        ),
                    innerPadding = innerPadding,
                    onSave = {
                        viewModel.save(appSource)
                        notifySaved()
                    },
                    onSaveTemplate = { viewModel.setShowSaveTemplateDialog(appSource) },
                    onRequestDeleteTemplate = { deleteTemplateSource = appSource },
                )
            }

            SaveTemplateDialog(
                show = showSaveTemplateDialog != null,
                defaultName = viewModel.defaultTemplateName(),
                onDismiss = { viewModel.setShowSaveTemplateDialog(null) },
                onSave = { name ->
                    showSaveTemplateDialog?.let { viewModel.saveTemplate(name, it) }
                    notifySaved()
                },
            )
            val currentDeleteName = deleteTemplateSource?.let { templateNames[it] }
            var displayDeleteName by remember { mutableStateOf("") }
            LaunchedEffect(currentDeleteName) {
                if (currentDeleteName != null) displayDeleteName = currentDeleteName
            }
            DeleteTemplateDialog(
                show = deleteTemplateSource != null && currentDeleteName != null,
                templateName = displayDeleteName,
                onDismiss = { deleteTemplateSource = null },
                onDelete = { name ->
                    viewModel.deleteTemplate(name)
                    deleteTemplateSource = null
                },
            )
        }
    }
}

@Composable
private fun DeviceProfileSourcePage(
    viewModel: DeviceProfileViewModel,
    appSource: AppSource,
    profile: MarketProfile,
    source: ProfileSource,
    overridden: Set<String>,
    selectedTemplate: String?,
    templates: List<ProfileTemplate>,
    canUseDevice: Boolean,
    customLabel: String,
    presetLabel: String,
    deviceLabel: String,
    oppoRequestValues: List<Pair<String, String>>,
    samsungRequestValues: List<Pair<String, String>>,
    hasCustomRequestContext: Boolean,
    innerPadding: PaddingValues,
    onSave: () -> Unit,
    onSaveTemplate: () -> Unit,
    onRequestDeleteTemplate: () -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSourceSheet by remember { mutableStateOf(false) }

    val templateNamesForSource = remember(templates) { templates.map { it.name } }
    val sourceItems = remember(customLabel, presetLabel, templateNamesForSource, canUseDevice, deviceLabel) {
        buildList {
            add(customLabel)
            add(presetLabel)
            addAll(templateNamesForSource)
            if (canUseDevice) add(deviceLabel)
        }
    }
    val selectedTemplateIndex = selectedTemplate?.let { name ->
        templateNamesForSource.indexOf(name).takeIf { it >= 0 }?.plus(2)
    }
    val selectedIndex = when {
        hasCustomRequestContext || overridden.isNotEmpty() -> 0
        selectedTemplateIndex != null -> selectedTemplateIndex
        source == ProfileSource.DEVICE && canUseDevice -> sourceItems.lastIndex
        else -> 1
    }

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
        item(key = "source") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                GlassPreferenceRow(
                    title = stringResource(Res.string.profile_source),
                    value = sourceItems.getOrElse(selectedIndex) { presetLabel },
                    onClick = { showSourceSheet = true },
                )
            }
        }

        item(key = "fields") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (appSource == OPPO) {
                        oppoRequestValues.forEach { (name, value) ->
                            ProfileFieldInput(
                                label = name,
                                value = value,
                                onValueChange = { viewModel.updateOppoRequestContext(name, it) },
                            )
                        }
                    }
                    if (appSource == SAMSUNG) {
                        samsungRequestValues.forEach { (name, value) ->
                            ProfileFieldInput(
                                label = name,
                                value = value,
                                onValueChange = { viewModel.updateSamsungRequestContext(name, it) },
                            )
                        }
                    }
                    DeviceProfileViewModel.fieldsFor(appSource).forEach { name ->
                        ProfileFieldInput(
                            label = name,
                            value = DeviceProfileViewModel.valueOf(profile, name),
                            onValueChange = { viewModel.update(appSource, name, it) },
                        )
                    }
                }
            }
        }

        item(key = "save") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(
                    text = stringResource(Res.string.save),
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = onSaveTemplate,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.profile_save_template))
                }
                if (selectedTemplate != null) {
                    TextButton(
                        onClick = onRequestDeleteTemplate,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(Res.string.delete))
                    }
                }
            }
        }
    }

    GlassOptionSheet(
        visible = showSourceSheet,
        title = stringResource(Res.string.profile_source),
        options = sourceItems,
        selectedIndex = selectedIndex,
        onSelect = { itemIndex ->
            when {
                itemIndex == 0 -> viewModel.useCustom(appSource)
                itemIndex == 1 -> viewModel.setSource(ProfileSource.PRESET, appSource)
                itemIndex in 2 until 2 + templateNamesForSource.size ->
                    viewModel.applyTemplate(templateNamesForSource[itemIndex - 2], appSource)
                canUseDevice && itemIndex == sourceItems.lastIndex ->
                    viewModel.setSource(ProfileSource.DEVICE, appSource)
            }
        },
        onDismiss = { showSourceSheet = false },
    )
}

@Composable
private fun ProfileFieldInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun deviceLabel(appSource: AppSource): String = stringResource(
    if (appSource == OPPO) {
        Res.string.profile_source_current_device
    } else {
        Res.string.profile_source_device
    },
)

@Composable
private fun SaveTemplateDialog(
    show: Boolean,
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    if (!show) return
    var name by remember(show, defaultName) { mutableStateOf(defaultName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(Res.string.profile_save_template),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.profile_template_name)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}

@Composable
private fun DeleteTemplateDialog(
    show: Boolean,
    templateName: String,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
) {
    if (!show) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(Res.string.delete),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.profile_delete_template_confirm, templateName),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onDelete(templateName) },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(stringResource(Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}
