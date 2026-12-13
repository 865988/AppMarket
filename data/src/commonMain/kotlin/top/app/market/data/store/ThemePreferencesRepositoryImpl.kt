package top.app.market.data.store

import top.app.market.data.local.PreferencesDataSource
import top.app.market.data.local.preferences.ThemePreferenceKeys
import top.app.market.data.platform.ThemePlatformPreferences
import top.app.market.data.platform.debugLog
import top.app.market.domain.model.theme.MorandiThemePreset
import top.app.market.domain.model.theme.ThemeColorMode
import top.app.market.domain.model.theme.ThemeColorSource
import top.app.market.domain.model.theme.ThemeColorSpec
import top.app.market.domain.model.theme.ThemePaletteStyle
import top.app.market.domain.repository.ThemePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class ThemePreferencesRepositoryImpl(
    private val preferences: PreferencesDataSource,
    private val scope: CoroutineScope,
    private val platformPreferences: ThemePlatformPreferences,
) : ThemePreferencesRepository {
    private val _initialized = MutableStateFlow(false)
    override val initialized: StateFlow<Boolean> = _initialized.asStateFlow()
    private val _enableBlur = MutableStateFlow(ThemePreferenceKeys.EnableBlur.default)
    override val enableBlur: StateFlow<Boolean> = _enableBlur.asStateFlow()
    private val _enableFloatingBottomBar = MutableStateFlow(false)
    override val enableFloatingBottomBar: StateFlow<Boolean> = _enableFloatingBottomBar.asStateFlow()
    private val _enableFloatingBottomBarBlur = MutableStateFlow(false)
    override val enableFloatingBottomBarBlur: StateFlow<Boolean> = _enableFloatingBottomBarBlur.asStateFlow()
    private val _enableNavigationBadge = MutableStateFlow(ThemePreferenceKeys.EnableNavigationBadge.default)
    override val enableNavigationBadge: StateFlow<Boolean> = _enableNavigationBadge.asStateFlow()
    private val _navRailExpanded = MutableStateFlow(ThemePreferenceKeys.NavRailExpanded.default)
    override val navRailExpanded: StateFlow<Boolean> = _navRailExpanded.asStateFlow()
    private val _enablePredictiveBack = MutableStateFlow(false)
    override val enablePredictiveBack: StateFlow<Boolean> = _enablePredictiveBack.asStateFlow()
    private val _pageScale = MutableStateFlow(1f)
    override val pageScale: StateFlow<Float> = _pageScale.asStateFlow()
    private val _enabledTabs = MutableStateFlow(DEFAULT_TABS)
    override val enabledTabs: StateFlow<Set<String>> = _enabledTabs.asStateFlow()
    private val _tabOrder = MutableStateFlow(DEFAULT_TAB_ORDER)
    override val tabOrder: StateFlow<List<String>> = _tabOrder.asStateFlow()
    private val _appLanguage = MutableStateFlow<String?>(null)
    override val appLanguage: StateFlow<String?> = _appLanguage.asStateFlow()
    private val _colorMode = MutableStateFlow(ThemeColorMode.SYSTEM)
    override val colorMode: StateFlow<ThemeColorMode> = _colorMode.asStateFlow()
    private val _colorSource = MutableStateFlow(ThemeColorSource.DEFAULT)
    override val colorSource: StateFlow<ThemeColorSource> = _colorSource.asStateFlow()
    private val _seedColor = MutableStateFlow<Long?>(null)
    override val seedColor: StateFlow<Long?> = _seedColor.asStateFlow()
    private val _paletteStyle = MutableStateFlow(ThemePaletteStyle.TONAL_SPOT)
    override val paletteStyle: StateFlow<ThemePaletteStyle> = _paletteStyle.asStateFlow()
    private val _colorSpec = MutableStateFlow(ThemeColorSpec.SPEC_2021)
    override val colorSpec: StateFlow<ThemeColorSpec> = _colorSpec.asStateFlow()
    private val _amoledDark = MutableStateFlow(false)
    override val amoledDark: StateFlow<Boolean> = _amoledDark.asStateFlow()
    private val _morandiPreset = MutableStateFlow(MorandiThemePreset.MIST_BLUE)
    override val morandiPreset: StateFlow<MorandiThemePreset> = _morandiPreset.asStateFlow()
    private val _glassBlurDp = MutableStateFlow(18f)
    override val glassBlurDp: StateFlow<Float> = _glassBlurDp.asStateFlow()
    private val _glassCardOpacity = MutableStateFlow(0.74f)
    override val glassCardOpacity: StateFlow<Float> = _glassCardOpacity.asStateFlow()
    private val _customWallpaperPath = MutableStateFlow("")
    override val customWallpaperPath: StateFlow<String> = _customWallpaperPath.asStateFlow()

    init {
        val arrivals = listOf(
            observe("enableBlur", preferences.observe(ThemePreferenceKeys.EnableBlur)) { _enableBlur.value = it },
            observe("enableFloatingBottomBar", preferences.observe(ThemePreferenceKeys.EnableFloatingBottomBar)) {
                _enableFloatingBottomBar.value = it
            },
            observe("enableFloatingBottomBarBlur", preferences.observe(ThemePreferenceKeys.EnableFloatingBottomBarBlur)) {
                _enableFloatingBottomBarBlur.value = it
            },
            observe("enableNavigationBadge", preferences.observe(ThemePreferenceKeys.EnableNavigationBadge)) {
                _enableNavigationBadge.value = it
            },
            observe("navRailExpanded", preferences.observe(ThemePreferenceKeys.NavRailExpanded)) {
                _navRailExpanded.value = it
            },
            observe("enablePredictiveBack", preferences.observe(ThemePreferenceKeys.EnablePredictiveBack)) {
                _enablePredictiveBack.value = it
                platformPreferences.setPredictiveBackEnabled(it)
            },
            observe("pageScale", preferences.observe(ThemePreferenceKeys.PageScale)) {
                _pageScale.value = it?.toFloatOrNull()?.coerceIn(0.8f, 1.1f) ?: 1f
            },
            observe("enabledTabs", preferences.observe(ThemePreferenceKeys.EnabledTabs)) { raw ->
                _enabledTabs.value = parseTabs(raw)
            },
            observe("tabOrder", preferences.observe(ThemePreferenceKeys.TabOrder)) { raw ->
                _tabOrder.value = parseTabOrder(raw)
            },
            observe("appLanguage", preferences.observe(ThemePreferenceKeys.AppLanguage)) {
                _appLanguage.value = it
            },
            observe("colorMode", preferences.observe(ThemePreferenceKeys.ColorMode)) {
                _colorMode.value = ThemeColorMode.fromKey(it)
            },
            observe("colorSource", preferences.observe(ThemePreferenceKeys.ColorSource)) {
                _colorSource.value = ThemeColorSource.fromKey(it)
            },
            observe("seedColor", preferences.observe(ThemePreferenceKeys.SeedColor)) { raw ->
                _seedColor.value = raw?.toLongOrNull()
            },
            observe("paletteStyle", preferences.observe(ThemePreferenceKeys.PaletteStyle)) {
                _paletteStyle.value = ThemePaletteStyle.fromKey(it)
            },
            observe("colorSpec", preferences.observe(ThemePreferenceKeys.ColorSpec)) {
                _colorSpec.value = ThemeColorSpec.fromKey(it)
            },
            observe("amoledDark", preferences.observe(ThemePreferenceKeys.AmoledDark)) {
                _amoledDark.value = it
            },
            observe("morandiPreset", preferences.observe(ThemePreferenceKeys.MorandiPreset)) {
                _morandiPreset.value = MorandiThemePreset.fromKey(it)
            },
            observe("glassBlurDp", preferences.observe(ThemePreferenceKeys.GlassBlurDp)) {
                _glassBlurDp.value = it?.toFloatOrNull()?.coerceIn(0f, 36f) ?: 18f
            },
            observe("glassCardOpacity", preferences.observe(ThemePreferenceKeys.GlassCardOpacity)) {
                _glassCardOpacity.value = it?.toFloatOrNull()?.coerceIn(0.45f, 0.95f) ?: 0.74f
            },
            observe("customWallpaperPath", preferences.observe(ThemePreferenceKeys.CustomWallpaperPath)) {
                _customWallpaperPath.value = it.orEmpty()
            },
        )
        scope.launch {
            arrivals.forEach { it.await() }
            _initialized.value = true
        }
    }

    private fun <T> observe(
        name: String,
        flow: Flow<T>,
        update: (T) -> Unit,
    ): CompletableDeferred<Unit> {
        val firstValue = CompletableDeferred<Unit>()
        scope.launch {
            try {
                flow.collect {
                    update(it)
                    firstValue.complete(Unit)
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                debugLog("ThemePreferencesRepository") { "observe $name failed: $error" }
            } finally {
                firstValue.complete(Unit)
            }
        }
        return firstValue
    }

    override suspend fun setEnableBlur(value: Boolean) = preferences.put(ThemePreferenceKeys.EnableBlur, value)
    override suspend fun setEnableFloatingBottomBar(value: Boolean) = preferences.put(ThemePreferenceKeys.EnableFloatingBottomBar, value)

    override suspend fun setEnableFloatingBottomBarBlur(value: Boolean) =
        preferences.put(ThemePreferenceKeys.EnableFloatingBottomBarBlur, value)

    override suspend fun setEnableNavigationBadge(value: Boolean) = preferences.put(ThemePreferenceKeys.EnableNavigationBadge, value)
    override suspend fun setNavRailExpanded(value: Boolean) = preferences.put(ThemePreferenceKeys.NavRailExpanded, value)
    override suspend fun setEnablePredictiveBack(value: Boolean) {
        platformPreferences.setPredictiveBackEnabled(value)
        preferences.put(ThemePreferenceKeys.EnablePredictiveBack, value)
    }

    override suspend fun setPageScale(value: Float) =
        preferences.put(ThemePreferenceKeys.PageScale, value.coerceIn(0.8f, 1.1f).toString())

    override suspend fun setEnabledTabs(value: Set<String>) {
        val safe = (value + PERMANENT_TABS).intersect(ALL_TOGGLE_AND_PERMANENT_TABS)
        preferences.put(ThemePreferenceKeys.EnabledTabs, safe.joinToString(","))
    }

    override suspend fun setTabOrder(value: List<String>) {
        val normalized = normalizeTabOrder(value)
        preferences.put(ThemePreferenceKeys.TabOrder, normalized.joinToString(","))
    }

    override suspend fun setAppLanguage(value: String?) {
        if (value.isNullOrBlank()) {
            preferences.remove(ThemePreferenceKeys.AppLanguage)
        } else {
            preferences.put(ThemePreferenceKeys.AppLanguage, value)
        }
    }

    override suspend fun setColorMode(value: ThemeColorMode) =
        preferences.put(ThemePreferenceKeys.ColorMode, value.key)

    override suspend fun setColorSource(value: ThemeColorSource) =
        preferences.put(ThemePreferenceKeys.ColorSource, value.key)

    override suspend fun setSeedColor(value: Long?) {
        if (value == null) {
            preferences.remove(ThemePreferenceKeys.SeedColor)
        } else {
            preferences.put(ThemePreferenceKeys.SeedColor, value.toString())
        }
    }

    override suspend fun setPaletteStyle(value: ThemePaletteStyle) =
        preferences.put(ThemePreferenceKeys.PaletteStyle, value.key)

    override suspend fun setColorSpec(value: ThemeColorSpec) =
        preferences.put(ThemePreferenceKeys.ColorSpec, value.key)

    override suspend fun setAmoledDark(value: Boolean) =
        preferences.put(ThemePreferenceKeys.AmoledDark, value)

    override suspend fun setMorandiPreset(value: MorandiThemePreset) =
        preferences.put(ThemePreferenceKeys.MorandiPreset, value.key)

    override suspend fun setGlassBlurDp(value: Float) =
        preferences.put(ThemePreferenceKeys.GlassBlurDp, value.coerceIn(0f, 36f).toString())

    override suspend fun setGlassCardOpacity(value: Float) =
        preferences.put(ThemePreferenceKeys.GlassCardOpacity, value.coerceIn(0.45f, 0.95f).toString())

    override suspend fun setCustomWallpaperPath(value: String) {
        if (value.isBlank()) {
            preferences.remove(ThemePreferenceKeys.CustomWallpaperPath)
        } else {
            preferences.put(ThemePreferenceKeys.CustomWallpaperPath, value)
        }
    }

    private companion object {
        val PERMANENT_TABS = setOf("updates", "search")
        val DEFAULT_TABS = setOf("today", "search", "updates")
        val ALL_TOGGLE_AND_PERMANENT_TABS = setOf("today", "games", "apps", "updates", "search")
        val DEFAULT_TAB_ORDER = listOf("today", "search", "updates", "settings", "games", "apps")

        fun parseTabs(raw: String?): Set<String> {
            if (raw.isNullOrBlank()) return DEFAULT_TABS
            val parsed = raw.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
            return if (parsed.isEmpty()) DEFAULT_TABS else (parsed + PERMANENT_TABS)
        }

        fun parseTabOrder(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return DEFAULT_TAB_ORDER
            val parsed = raw.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }
            return normalizeTabOrder(parsed)
        }

        fun normalizeTabOrder(raw: List<String>): List<String> {
            val valid = DEFAULT_TAB_ORDER.toSet()
            val ordered = raw.filter { it in valid }.distinct().toMutableList()
            DEFAULT_TAB_ORDER.forEach { key ->
                if (key !in ordered) ordered.add(key)
            }
            return ordered
        }
    }
}
