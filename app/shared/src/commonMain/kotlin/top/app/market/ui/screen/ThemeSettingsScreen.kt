package top.app.market.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.theme.MorandiThemePreset
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.platform.UiPlatform
import top.app.market.platform.isPredictiveBackSupported
import top.app.market.resources.Res
import top.app.market.resources.nav_apps
import top.app.market.resources.nav_games
import top.app.market.resources.nav_search
import top.app.market.resources.nav_today
import top.app.market.resources.nav_updates
import top.app.market.resources.theme
import top.app.market.resources.theme_color_source_custom_summary
import top.app.market.resources.theme_color_source_default_summary
import top.app.market.resources.theme_color_source_monet_summary
import top.app.market.resources.theme_dark_mode
import top.app.market.resources.theme_dark_mode_dark
import top.app.market.resources.theme_dark_mode_light
import top.app.market.resources.theme_dark_mode_system
import top.app.market.resources.theme_navigation_badge
import top.app.market.resources.theme_navigation_badge_summary
import top.app.market.resources.theme_page_scale
import top.app.market.resources.theme_page_scale_summary
import top.app.market.resources.theme_palette_content
import top.app.market.resources.theme_palette_expressive
import top.app.market.resources.theme_palette_fidelity
import top.app.market.resources.theme_palette_fruit_salad
import top.app.market.resources.theme_palette_monochrome
import top.app.market.resources.theme_palette_neutral
import top.app.market.resources.theme_palette_rainbow
import top.app.market.resources.theme_palette_tonal_spot
import top.app.market.resources.theme_palette_vibrant
import top.app.market.resources.theme_predictive_back
import top.app.market.resources.theme_predictive_back_summary
import top.app.market.resources.theme_section_appearance
import top.app.market.resources.theme_section_interaction
import top.app.market.resources.theme_section_navigation
import top.app.market.resources.theme_tab_apps_summary
import top.app.market.resources.theme_tab_games_summary
import top.app.market.resources.theme_tab_search_summary
import top.app.market.resources.theme_tab_today_summary
import top.app.market.resources.theme_tab_updates_summary
import top.app.market.resources.nav_settings
import top.app.market.ui.component.GlassCard
import top.app.market.ui.component.GlassChip
import top.app.market.ui.component.GlassDivider
import top.app.market.ui.component.GlassPreferenceRow
import top.app.market.ui.component.GlassSectionTitle
import top.app.market.ui.component.GlassSwitchRow
import top.app.market.ui.component.MarketScaffold
import top.app.market.ui.component.PageHorizontalPadding
import top.app.market.ui.component.PageVerticalPadding
import top.app.market.ui.theme.MorandiPalettes
import top.app.market.ui.theme.rememberWallpaperPicker
import top.app.market.viewmodel.ThemeSettingsUiState
import top.app.market.viewmodel.ThemeSettingsViewModel

private data class NavigationTabOption(
    val key: String,
    val titleRes: StringResource,
    val summaryRes: StringResource?,
    val permanent: Boolean = false,
)

@Composable
fun ThemeSettingsScreen(
    viewModel: ThemeSettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uiPlatform = koinInject<UiPlatform>()
    val launchWallpaperPicker = rememberWallpaperPicker { path ->
        viewModel.setCustomWallpaperPath(path)
    }

    ThemeSettingsContent(
        state = state,
        onBack = onBack,
        onColorMode = viewModel::setColorMode,
        onMorandiPreset = viewModel::setMorandiPreset,
        onGlassBlurDp = viewModel::setGlassBlurDp,
        onGlassCardOpacity = viewModel::setGlassCardOpacity,
        onPickWallpaper = launchWallpaperPicker,
        onClearWallpaper = { viewModel.setCustomWallpaperPath("") },
        onPageScale = viewModel::setPageScale,
        onEnableNavigationBadge = viewModel::setEnableNavigationBadge,
        onEnablePredictiveBack = viewModel::setEnablePredictiveBack,
        onTabEnabled = viewModel::setTabEnabled,
        onMoveTab = viewModel::moveTab,
        predictiveBackSupported = isPredictiveBackSupported(),
        appManagementSupported = uiPlatform.packageInstallationSupported,
        modifier = modifier,
    )
}

@Composable
private fun ThemeSettingsContent(
    state: ThemeSettingsUiState,
    onBack: () -> Unit,
    onColorMode: (ThemeColorMode) -> Unit,
    onMorandiPreset: (MorandiThemePreset) -> Unit,
    onGlassBlurDp: (Float) -> Unit,
    onGlassCardOpacity: (Float) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onPageScale: (Float) -> Unit,
    onEnableNavigationBadge: (Boolean) -> Unit,
    onEnablePredictiveBack: (Boolean) -> Unit,
    onTabEnabled: (String, Boolean) -> Unit,
    onMoveTab: (String, Int) -> Unit,
    predictiveBackSupported: Boolean,
    appManagementSupported: Boolean,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var blurSlider by remember(state.glassBlurDp) { mutableFloatStateOf(state.glassBlurDp) }
    var opacitySlider by remember(state.glassCardOpacity) { mutableFloatStateOf(state.glassCardOpacity) }
    var scaleSlider by remember(state.pageScale) { mutableFloatStateOf(state.pageScale) }

    val tabOptionMap = remember(appManagementSupported) {
        buildMap {
            if (appManagementSupported) {
                put("updates", NavigationTabOption("updates", Res.string.nav_updates, Res.string.theme_tab_updates_summary, permanent = true))
            }
            put("search", NavigationTabOption("search", Res.string.nav_search, Res.string.theme_tab_search_summary, permanent = true))
            put("today", NavigationTabOption("today", Res.string.nav_today, Res.string.theme_tab_today_summary, permanent = false))
            put("games", NavigationTabOption("games", Res.string.nav_games, Res.string.theme_tab_games_summary, permanent = false))
            put("apps", NavigationTabOption("apps", Res.string.nav_apps, Res.string.theme_tab_apps_summary, permanent = false))
            put("settings", NavigationTabOption("settings", Res.string.nav_settings, null, permanent = true))
        }
    }
    val orderedTabOptions = remember(tabOptionMap, state.tabOrder) {
        buildList {
            state.tabOrder.forEach { key -> tabOptionMap[key]?.let(::add) }
            tabOptionMap.values.forEach { opt -> if (opt !in this) add(opt) }
        }
    }

    MarketScaffold(
        title = stringResource(Res.string.theme),
        onBack = onBack,
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + PageHorizontalPadding,
                end = innerPadding.calculateEndPadding(layoutDirection) + PageHorizontalPadding,
                top = innerPadding.calculateTopPadding() + PageVerticalPadding,
                bottom = innerPadding.calculateBottomPadding() + navBottom + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "section-appearance") {
                GlassSectionTitle(text = stringResource(Res.string.theme_section_appearance))
            }

            item(key = "color-mode-card") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.theme_dark_mode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val modeOptions = listOf(
                            ThemeColorMode.SYSTEM to stringResource(Res.string.theme_dark_mode_system),
                            ThemeColorMode.LIGHT to stringResource(Res.string.theme_dark_mode_light),
                            ThemeColorMode.DARK to stringResource(Res.string.theme_dark_mode_dark),
                        )
                        modeOptions.forEach { (mode, label) ->
                            GlassChip(
                                label = label,
                                selected = state.colorMode == mode,
                                onClick = { onColorMode(mode) },
                            )
                        }
                    }
                }
            }

            item(key = "morandi-presets-card") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = "莫兰迪配色",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MorandiThemePreset.entries.chunked(3).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowPresets.forEach { preset ->
                                    MorandiPresetSwatchCard(
                                        preset = preset,
                                        selected = state.morandiPreset == preset,
                                        onClick = { onMorandiPreset(preset) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "glassmorphism-card") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = "毛玻璃质感",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(14.dp))

                    GlassSliderControl(
                        title = "背景模糊度",
                        valueText = "${blurSlider.toInt()} dp",
                        value = blurSlider,
                        valueRange = 0f..36f,
                        onValueChange = { blurSlider = it },
                        onValueChangeFinished = { onGlassBlurDp(blurSlider) },
                    )

                    Spacer(Modifier.height(12.dp))

                    GlassSliderControl(
                        title = "卡片不透明度",
                        valueText = "${(opacitySlider * 100).toInt()}%",
                        value = opacitySlider,
                        valueRange = 0.45f..0.95f,
                        onValueChange = { opacitySlider = it },
                        onValueChangeFinished = { onGlassCardOpacity(opacitySlider) },
                    )
                }
            }

            item(key = "wallpaper-card") {
                val hasWallpaper = state.customWallpaperPath.isNotBlank()
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    GlassPreferenceRow(
                        title = "自定义背景壁纸",
                        summary = if (hasWallpaper) {
                            "已应用自定义壁纸，点击更换"
                        } else {
                            "选择图片作为全局毛玻璃柔光背景"
                        },
                        icon = Icons.Rounded.Image,
                        onClick = onPickWallpaper,
                    )
                    if (hasWallpaper) {
                        GlassDivider()
                        GlassPreferenceRow(
                            title = "清除自定义壁纸",
                            summary = "恢复当前莫兰迪主题默认渐变背景",
                            icon = Icons.Rounded.DeleteOutline,
                            showChevron = false,
                            onClick = onClearWallpaper,
                        )
                    }
                }
            }

            item(key = "section-interaction") {
                GlassSectionTitle(text = stringResource(Res.string.theme_section_interaction))
            }

            item(key = "display-navigation-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        GlassSliderControl(
                            title = stringResource(Res.string.theme_page_scale),
                            summary = stringResource(Res.string.theme_page_scale_summary),
                            valueText = "${(scaleSlider * 100).toInt()}%",
                            value = scaleSlider,
                            valueRange = 0.8f..1.1f,
                            onValueChange = { scaleSlider = it },
                            onValueChangeFinished = { onPageScale(scaleSlider) },
                        )
                    }
                    GlassDivider()
                    GlassSwitchRow(
                        title = stringResource(Res.string.theme_navigation_badge),
                        summary = stringResource(Res.string.theme_navigation_badge_summary),
                        checked = state.enableNavigationBadge,
                        onCheckedChange = onEnableNavigationBadge,
                    )
                    if (predictiveBackSupported) {
                        GlassDivider()
                        GlassSwitchRow(
                            title = stringResource(Res.string.theme_predictive_back),
                            summary = stringResource(Res.string.theme_predictive_back_summary),
                            checked = state.enablePredictiveBack,
                            onCheckedChange = onEnablePredictiveBack,
                        )
                    }
                }
            }

            item(key = "section-navigation") {
                GlassSectionTitle(text = stringResource(Res.string.theme_section_navigation))
            }

            item(key = "navigation-tabs-card") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    orderedTabOptions.forEachIndexed { index, option ->
                        if (index > 0) GlassDivider()
                        val isChecked = option.permanent || option.key in state.enabledTabs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(option.titleRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val subtitle = if (option.permanent) {
                                    "常驻页面，可上下调整排序"
                                } else {
                                    option.summaryRes?.let { stringResource(it) }.orEmpty()
                                }
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onMoveTab(option.key, -1) },
                                enabled = index > 0,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "上移",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMoveTab(option.key, 1) },
                                enabled = index < orderedTabOptions.lastIndex,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "下移",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (option.permanent) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                ) {
                                    Text(
                                        text = "常驻",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            } else {
                                Switch(
                                    checked = isChecked,
                                    onCheckedChange = { onTabEnabled(option.key, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MorandiPresetSwatchCard(
    preset: MorandiThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = MorandiPalettes.of(preset)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(spec.swatchA, spec.swatchB),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GlassSliderControl(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    summary: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

internal fun colorModeIndex(mode: ThemeColorMode): Int = ThemeColorMode.entries.indexOf(mode)

internal fun colorModeAt(index: Int): ThemeColorMode =
    ThemeColorMode.entries[index.coerceIn(0, ThemeColorMode.entries.lastIndex)]

internal fun colorSourceIndex(source: ThemeColorSource): Int = ThemeColorSource.entries.indexOf(source)

internal fun colorSourceAt(index: Int): ThemeColorSource =
    ThemeColorSource.entries[index.coerceIn(0, ThemeColorSource.entries.lastIndex)]

internal fun colorSourceSummaryRes(source: ThemeColorSource): StringResource = when (source) {
    ThemeColorSource.DEFAULT -> Res.string.theme_color_source_default_summary
    ThemeColorSource.MONET -> Res.string.theme_color_source_monet_summary
    ThemeColorSource.CUSTOM -> Res.string.theme_color_source_custom_summary
}

internal fun colorSpecIndex(spec: ThemeColorSpec): Int = ThemeColorSpec.entries.indexOf(spec)

internal fun colorSpecAt(index: Int): ThemeColorSpec =
    ThemeColorSpec.entries[index.coerceIn(0, ThemeColorSpec.entries.lastIndex)]

internal fun paletteStyleRes(style: ThemePaletteStyle): StringResource = when (style) {
    ThemePaletteStyle.TONAL_SPOT -> Res.string.theme_palette_tonal_spot
    ThemePaletteStyle.NEUTRAL -> Res.string.theme_palette_neutral
    ThemePaletteStyle.VIBRANT -> Res.string.theme_palette_vibrant
    ThemePaletteStyle.EXPRESSIVE -> Res.string.theme_palette_expressive
    ThemePaletteStyle.RAINBOW -> Res.string.theme_palette_rainbow
    ThemePaletteStyle.FRUIT_SALAD -> Res.string.theme_palette_fruit_salad
    ThemePaletteStyle.MONOCHROME -> Res.string.theme_palette_monochrome
    ThemePaletteStyle.FIDELITY -> Res.string.theme_palette_fidelity
    ThemePaletteStyle.CONTENT -> Res.string.theme_palette_content
}
