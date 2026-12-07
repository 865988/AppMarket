package top.app.market.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import top.app.market.domain.model.theme.MorandiThemePreset
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.ThemePreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ThemeSettingsUiState(
    val enableBlur: Boolean = false,
    val enableFloatingBottomBar: Boolean = false,
    val enableFloatingBottomBarBlur: Boolean = false,
    val enableNavigationBadge: Boolean = true,
    val enablePredictiveBack: Boolean = false,
    val pageScale: Float = 1f,
    val enabledTabs: Set<String> = setOf("today", "games", "apps", "updates", "search"),
    val tabOrder: List<String> = listOf("updates", "search", "today", "games", "apps", "settings"),
    val colorMode: ThemeColorMode = ThemeColorMode.SYSTEM,
    val colorSource: ThemeColorSource = ThemeColorSource.DEFAULT,
    val seedColor: Long? = null,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.SPEC_2021,
    val amoledDark: Boolean = false,
    val morandiPreset: MorandiThemePreset = MorandiThemePreset.MIST_BLUE,
    val glassBlurDp: Float = 18f,
    val glassCardOpacity: Float = 0.74f,
    val customWallpaperPath: String = "",
)

private data class GlassState(
    val morandiPreset: MorandiThemePreset,
    val glassBlurDp: Float,
    val glassCardOpacity: Float,
    val customWallpaperPath: String,
)

private data class NavTabsState(
    val enabledTabs: Set<String>,
    val tabOrder: List<String>,
)

class ThemeSettingsViewModel(
    private val preferences: ThemePreferencesRepository,
) : ViewModel() {
    private val appearance = combine(
        preferences.enableBlur,
        preferences.enableFloatingBottomBar,
        preferences.enableFloatingBottomBarBlur,
    ) { blur, floating, glass -> Triple(blur, floating, glass) }

    private val navTabsState = combine(
        preferences.enabledTabs,
        preferences.tabOrder,
    ) { tabs, order -> NavTabsState(tabs, order) }

    private val baseState: Flow<ThemeSettingsUiState> = combine(
        appearance,
        preferences.enableNavigationBadge,
        preferences.enablePredictiveBack,
        preferences.pageScale,
        navTabsState,
    ) { (blur, floating, glass), badge, predictiveBack, scale, navTabs ->
        ThemeSettingsUiState(
            enableBlur = blur,
            enableFloatingBottomBar = floating,
            enableFloatingBottomBarBlur = glass,
            enableNavigationBadge = badge,
            enablePredictiveBack = predictiveBack,
            pageScale = scale,
            enabledTabs = navTabs.enabledTabs,
            tabOrder = navTabs.tabOrder,
        )
    }

    private val colorState: Flow<ThemeSettingsUiState> = combine(
        preferences.colorMode,
        preferences.colorSource,
        preferences.seedColor,
        preferences.paletteStyle,
        preferences.colorSpec,
    ) { mode, source, seed, style, spec ->
        ThemeSettingsUiState(
            colorMode = mode,
            colorSource = source,
            seedColor = seed,
            paletteStyle = style,
            colorSpec = spec,
        )
    }

    private val glassState: Flow<GlassState> = combine(
        preferences.morandiPreset,
        preferences.glassBlurDp,
        preferences.glassCardOpacity,
        preferences.customWallpaperPath,
    ) { preset, blur, opacity, wallpaper ->
        GlassState(preset, blur, opacity, wallpaper)
    }

    val uiState: StateFlow<ThemeSettingsUiState> = combine(
        baseState,
        colorState,
        preferences.amoledDark,
        glassState,
    ) { base, color, amoled, glass ->
        base.copy(
            colorMode = color.colorMode,
            colorSource = color.colorSource,
            seedColor = color.seedColor,
            paletteStyle = color.paletteStyle,
            colorSpec = color.colorSpec,
            amoledDark = amoled,
            morandiPreset = glass.morandiPreset,
            glassBlurDp = glass.glassBlurDp,
            glassCardOpacity = glass.glassCardOpacity,
            customWallpaperPath = glass.customWallpaperPath,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeSettingsUiState())

    fun setEnableBlur(value: Boolean) = persist { preferences.setEnableBlur(value) }
    fun setEnableFloatingBottomBar(value: Boolean) = persist { preferences.setEnableFloatingBottomBar(value) }
    fun setEnableFloatingBottomBarBlur(value: Boolean) = persist { preferences.setEnableFloatingBottomBarBlur(value) }
    fun setEnableNavigationBadge(value: Boolean) = persist { preferences.setEnableNavigationBadge(value) }
    fun setEnablePredictiveBack(value: Boolean) = persist { preferences.setEnablePredictiveBack(value) }
    fun setPageScale(value: Float) = persist { preferences.setPageScale(value) }
    fun setColorMode(value: ThemeColorMode) = persist { preferences.setColorMode(value) }
    fun setColorSource(value: ThemeColorSource) = persist { preferences.setColorSource(value) }
    fun setSeedColor(value: Long?) = persist { preferences.setSeedColor(value) }
    fun setPaletteStyle(value: ThemePaletteStyle) = persist { preferences.setPaletteStyle(value) }
    fun setColorSpec(value: ThemeColorSpec) = persist { preferences.setColorSpec(value) }
    fun setAmoledDark(value: Boolean) = persist { preferences.setAmoledDark(value) }
    fun setMorandiPreset(value: MorandiThemePreset) = persist { preferences.setMorandiPreset(value) }
    fun setGlassBlurDp(value: Float) = persist { preferences.setGlassBlurDp(value) }
    fun setGlassCardOpacity(value: Float) = persist { preferences.setGlassCardOpacity(value) }
    fun setCustomWallpaperPath(value: String) = persist { preferences.setCustomWallpaperPath(value) }

    fun setTabEnabled(tabKey: String, enabled: Boolean) = persist {
        if (tabKey in PERMANENT_TAB_KEYS) return@persist
        val current = preferences.enabledTabs.value
        val updated = if (enabled) current + tabKey else current - tabKey
        preferences.setEnabledTabs(updated)
    }

    fun moveTab(tabKey: String, delta: Int) = persist {
        val current = preferences.tabOrder.value.toMutableList()
        val index = current.indexOf(tabKey)
        if (index < 0) return@persist
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return@persist
        current.removeAt(index)
        current.add(target, tabKey)
        preferences.setTabOrder(current)
    }

    private fun persist(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val PERMANENT_TAB_KEYS = setOf("updates", "search", "settings")
    }
}
