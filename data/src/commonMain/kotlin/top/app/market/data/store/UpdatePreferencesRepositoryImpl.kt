package top.app.market.data.store

import top.app.market.data.local.PreferenceChanges
import top.app.market.data.local.PreferencesDataSource
import top.app.market.data.local.StringPreferenceKey
import top.app.market.data.local.preferences.UpdatePreferenceKeys
import top.app.market.data.platform.debugLog
import top.app.market.domain.model.market.AppSource
import top.app.market.domain.model.market.MarketAppInfo
import top.app.market.domain.model.preference.HomePage
import top.app.market.domain.model.update.IgnoredUpdate
import top.app.market.domain.repository.UpdatePreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put


internal class UpdatePreferencesRepositoryImpl(
    private val preferences: PreferencesDataSource,
    private val scope: CoroutineScope,
    private val json: Json
) : UpdatePreferencesRepository {

    private val _initialized = MutableStateFlow(false)
    override val initialized: StateFlow<Boolean> = _initialized.asStateFlow()
    private val ignoreMutex = Mutex()
    private val _showSystemUpdates = MutableStateFlow(UpdatePreferenceKeys.ShowSystemUpdates.default)
    override val showSystemUpdates: StateFlow<Boolean> = _showSystemUpdates.asStateFlow()
    private val _removeSearchAds = MutableStateFlow(UpdatePreferenceKeys.RemoveSearchAds.default)
    override val removeSearchAds: StateFlow<Boolean> = _removeSearchAds.asStateFlow()
    private val _filterQuickGames = MutableStateFlow(UpdatePreferenceKeys.FilterQuickGames.default)
    override val filterQuickGames: StateFlow<Boolean> = _filterQuickGames.asStateFlow()
    private val _filterReservationApps = MutableStateFlow(UpdatePreferenceKeys.FilterReservationApps.default)
    override val filterReservationApps: StateFlow<Boolean> = _filterReservationApps.asStateFlow()
    private val _showAppComments = MutableStateFlow(false)
    override val showAppComments: StateFlow<Boolean> = _showAppComments.asStateFlow()
    private val _showSameDeveloper = MutableStateFlow(false)
    override val showSameDeveloper: StateFlow<Boolean> = _showSameDeveloper.asStateFlow()
    private val _showPromotions = MutableStateFlow(false)
    override val showPromotions: StateFlow<Boolean> = _showPromotions.asStateFlow()
    private val _detectClipboardLinks = MutableStateFlow(UpdatePreferenceKeys.DetectClipboardLinks.default)
    override val detectClipboardLinks: StateFlow<Boolean> = _detectClipboardLinks.asStateFlow()
    private val _prefetchAppDetails = MutableStateFlow(UpdatePreferenceKeys.PrefetchAppDetails.default)
    override val prefetchAppDetails: StateFlow<Boolean> = _prefetchAppDetails.asStateFlow()
    private val _stripAppNameSubtitle = MutableStateFlow(false)
    override val stripAppNameSubtitle: StateFlow<Boolean> = _stripAppNameSubtitle.asStateFlow()

    private val _homePage = MutableStateFlow(HomePage.TODAY)
    override val homePage: StateFlow<HomePage> = _homePage.asStateFlow()
    private val _searchSources = MutableStateFlow(AppSource.Default)
    override val searchSources: StateFlow<Set<AppSource>> = _searchSources.asStateFlow()
    private val _todaySource = MutableStateFlow(AppSource.DefaultTodaySource)
    override val todaySource: StateFlow<AppSource> = _todaySource.asStateFlow()
    private val _categorySource = MutableStateFlow(AppSource.DefaultCategorySource)
    override val categorySource: StateFlow<AppSource> = _categorySource.asStateFlow()
    private val _updateSource = MutableStateFlow(AppSource.DefaultUpdateSource)
    override val updateSource: StateFlow<AppSource> = _updateSource.asStateFlow()
    private val _fdroidMirror = MutableStateFlow(top.app.market.domain.model.preference.FDroidMirror.Default)
    override val fdroidMirror: StateFlow<top.app.market.domain.model.preference.FDroidMirror> = _fdroidMirror.asStateFlow()
    private val _permanentIgnores = MutableStateFlow<List<IgnoredUpdate>>(emptyList())
    override val permanentIgnores: StateFlow<List<IgnoredUpdate>> = _permanentIgnores.asStateFlow()
    private val _onceIgnores = MutableStateFlow<List<IgnoredUpdate>>(emptyList())
    override val onceIgnores: StateFlow<List<IgnoredUpdate>> = _onceIgnores.asStateFlow()

    init {
        // observe 的首个发射即当前值，无需再串行读一遍
        val arrivals = listOf(
            observe("showSystemUpdates", preferences.observe(UpdatePreferenceKeys.ShowSystemUpdates)) { _showSystemUpdates.value = it },
            observe("removeSearchAds", preferences.observe(UpdatePreferenceKeys.RemoveSearchAds)) { _removeSearchAds.value = it },
            observe("filterQuickGames", preferences.observe(UpdatePreferenceKeys.FilterQuickGames)) { _filterQuickGames.value = it },
            observe(
                "filterReservationApps",
                preferences.observe(UpdatePreferenceKeys.FilterReservationApps)
            ) { _filterReservationApps.value = it },
            observe("showAppComments", preferences.observe(UpdatePreferenceKeys.ShowAppComments)) { _showAppComments.value = it },
            observe("showSameDeveloper", preferences.observe(UpdatePreferenceKeys.ShowSameDeveloper)) { _showSameDeveloper.value = it },
            observe("showPromotions", preferences.observe(UpdatePreferenceKeys.ShowPromotions)) { _showPromotions.value = it },
            observe("detectClipboardLinks", preferences.observe(UpdatePreferenceKeys.DetectClipboardLinks)) {
                _detectClipboardLinks.value = it
            },
            observe("prefetchAppDetails", preferences.observe(UpdatePreferenceKeys.PrefetchAppDetails)) {
                _prefetchAppDetails.value = it
            },
            observe("stripAppNameSubtitle", preferences.observe(UpdatePreferenceKeys.StripAppNameSubtitle)) {
                _stripAppNameSubtitle.value = it
            },
            observe("homePage", preferences.observe(UpdatePreferenceKeys.HomePage)) { _homePage.value = HomePage.fromToken(it) },
            observe("searchSources", preferences.observe(UpdatePreferenceKeys.SearchSources)) {
                _searchSources.value = AppSource.parse(it)
            },
            observe("todaySource", preferences.observe(UpdatePreferenceKeys.TodaySource)) {
                _todaySource.value = AppSource.fromToken(it).todayOrDefault()
            },
            observe("categorySource", preferences.observe(UpdatePreferenceKeys.CategorySource)) {
                _categorySource.value = AppSource.fromToken(it).categoryOrDefault()
            },
            observe("updateSource", preferences.observe(UpdatePreferenceKeys.UpdateSource)) {
                _updateSource.value = AppSource.fromToken(it) ?: AppSource.DefaultUpdateSource
            },
            observe("fdroidMirror", preferences.observe(UpdatePreferenceKeys.FDroidMirror)) {
                _fdroidMirror.value = top.app.market.domain.model.preference.FDroidMirror.fromToken(it)
            },
            observe("permanentIgnores", preferences.observe(UpdatePreferenceKeys.PermanentIgnores)) {
                _permanentIgnores.value = parseIgnored(it)
            },
            observe("onceIgnores", preferences.observe(UpdatePreferenceKeys.OnceIgnores)) { _onceIgnores.value = parseIgnored(it) },
        )
        scope.launch {
            arrivals.forEach { it.await() }
            _initialized.value = true
        }
    }

    /** 收集 [flow] 到状态，返回一个在首个值到达（或读取失败）时完成的信号。 */
    private fun <T> observe(name: String, flow: Flow<T>, collect: (T) -> Unit): CompletableDeferred<Unit> {
        val firstValue = CompletableDeferred<Unit>()
        scope.launch {
            try {
                flow.collect {
                    collect(it)
                    firstValue.complete(Unit)
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                debugLog("UpdatePreferencesRepository") { "observe $name failed: $error" }
            } finally {
                firstValue.complete(Unit)
            }
        }
        return firstValue
    }

    override suspend fun setShowSystemUpdates(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.ShowSystemUpdates, value)

    override suspend fun setRemoveSearchAds(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.RemoveSearchAds, value)

    override suspend fun setFilterQuickGames(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.FilterQuickGames, value)

    override suspend fun setFilterReservationApps(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.FilterReservationApps, value)

    override suspend fun setShowAppComments(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.ShowAppComments, value)

    override suspend fun setShowSameDeveloper(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.ShowSameDeveloper, value)

    override suspend fun setDetectClipboardLinks(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.DetectClipboardLinks, value)

    override suspend fun setPrefetchAppDetails(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.PrefetchAppDetails, value)

    override suspend fun lastClipboardLink(): String =
        preferences.read(UpdatePreferenceKeys.LastClipboardLink).orEmpty()

    override suspend fun setLastClipboardLink(value: String) =
        preferences.put(UpdatePreferenceKeys.LastClipboardLink, value)

    override suspend fun setShowPromotions(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.ShowPromotions, value)

    override suspend fun setStripAppNameSubtitle(value: Boolean) =
        preferences.put(UpdatePreferenceKeys.StripAppNameSubtitle, value)

    override suspend fun setHomePage(value: HomePage) =
        preferences.put(UpdatePreferenceKeys.HomePage, value.token)

    override suspend fun setSearchSources(value: Set<AppSource>) =
        preferences.put(UpdatePreferenceKeys.SearchSources, AppSource.serialize(value.ifEmpty { AppSource.Default }))

    override suspend fun setTodaySource(value: AppSource) =
        preferences.put(UpdatePreferenceKeys.TodaySource, value.todayOrDefault().token)

    override suspend fun setCategorySource(value: AppSource) =
        preferences.put(UpdatePreferenceKeys.CategorySource, value.categoryOrDefault().token)

    override suspend fun setUpdateSource(value: AppSource) =
        preferences.put(UpdatePreferenceKeys.UpdateSource, value.token)

    override suspend fun setFDroidMirror(value: top.app.market.domain.model.preference.FDroidMirror) =
        preferences.put(UpdatePreferenceKeys.FDroidMirror, value.token)

    override fun isIgnored(app: MarketAppInfo): Boolean {
        if (_permanentIgnores.value.any { it.packageName == app.packageName }) return true
        return _onceIgnores.value.any { it.packageName == app.packageName && it.versionCode == app.versionCode }
    }

    override suspend fun ignorePermanently(app: MarketAppInfo) = ignoreMutex.withLock {
        val once = readIgnored(UpdatePreferenceKeys.OnceIgnores).filterNot { it.packageName == app.packageName }
        val permanent = upsert(readIgnored(UpdatePreferenceKeys.PermanentIgnores), app)
        persistIgnores(permanent, once)
    }

    override suspend fun ignoreOnce(app: MarketAppInfo) = ignoreMutex.withLock {
        val permanent = readIgnored(UpdatePreferenceKeys.PermanentIgnores)
        if (permanent.none { it.packageName == app.packageName }) {
            val once = upsert(readIgnored(UpdatePreferenceKeys.OnceIgnores), app)
            persistIgnores(permanent, once)
        }
    }

    override suspend fun removePermanent(packageName: String) = ignoreMutex.withLock {
        val permanent = readIgnored(UpdatePreferenceKeys.PermanentIgnores).filterNot { it.packageName == packageName }
        persistIgnores(permanent, readIgnored(UpdatePreferenceKeys.OnceIgnores))
    }

    override suspend fun removeOnce(packageName: String) = ignoreMutex.withLock {
        val once = readIgnored(UpdatePreferenceKeys.OnceIgnores).filterNot { it.packageName == packageName }
        persistIgnores(readIgnored(UpdatePreferenceKeys.PermanentIgnores), once)
    }

    private suspend fun persistIgnores(permanent: List<IgnoredUpdate>, once: List<IgnoredUpdate>) {
        preferences.update(
            UpdatePreferenceKeys.PermanentIgnores.namespace,
            PreferenceChanges(
                strings = mapOf(
                    UpdatePreferenceKeys.PermanentIgnores to encodeIgnored(permanent),
                    UpdatePreferenceKeys.OnceIgnores to encodeIgnored(once),
                )
            ),
        )
    }

    private suspend fun readIgnored(key: StringPreferenceKey): List<IgnoredUpdate> =
        parseIgnored(preferences.read(key))

    private fun upsert(existing: List<IgnoredUpdate>, app: MarketAppInfo): List<IgnoredUpdate> =
        (existing.filterNot { it.packageName == app.packageName } + IgnoredUpdate(
            appId = app.appId,
            packageName = app.packageName,
            displayName = app.displayName,
            versionName = app.versionName,
            versionCode = app.versionCode,
            icon = app.icon,
            isSystemApp = app.isSystemApp,
            source = app.source,
        )).sortedIgnores()

    private fun List<IgnoredUpdate>.sortedIgnores(): List<IgnoredUpdate> =
        sortedWith(compareBy<IgnoredUpdate> { !it.isSystemApp }.thenBy { it.displayName })

    private fun parseIgnored(value: String?): List<IgnoredUpdate> {
        val raw = value?.takeIf { it.isNotBlank() } ?: return emptyList()
        val arr = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { element ->
            val o = element as? JsonObject ?: return@mapNotNull null
            val pkg = o.str("packageName")
            if (pkg.isBlank()) return@mapNotNull null
            IgnoredUpdate(
                appId = o.long("appId"),
                packageName = pkg,
                displayName = o.str("displayName", pkg),
                versionName = o.str("versionName"),
                versionCode = o.long("versionCode"),
                icon = o.str("icon"),
                isSystemApp = o.bool("isSystemApp"),
                source = AppSource.fromToken(o.str("source")),
            )
        }
    }

    private fun encodeIgnored(items: List<IgnoredUpdate>): String {
        val sorted = items.sortedWith(compareBy<IgnoredUpdate> { !it.isSystemApp }.thenBy { it.displayName })
        val arr = buildJsonArray {
            sorted.forEach { item ->
                add(
                    buildJsonObject {
                        put("appId", item.appId)
                        put("packageName", item.packageName)
                        put("displayName", item.displayName)
                        put("versionName", item.versionName)
                        put("versionCode", item.versionCode)
                        put("icon", item.icon)
                        put("isSystemApp", item.isSystemApp)
                        item.source?.let { put("source", it.token) }
                    }
                )
            }
        }
        return arr.toString()
    }

    override suspend fun loadCachedUpdates(): List<MarketAppInfo> = withContext(Dispatchers.Default) {
        val raw = preferences.read(UpdatePreferenceKeys.CachedUpdates)?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()
        val arr = runCatching { json.parseToJsonElement(raw) as? JsonArray }.getOrNull() ?: return@withContext emptyList()
        arr.mapNotNull { (it as? JsonObject)?.toCachedMarketAppInfo() }
    }

    // 编码整份更新列表（含 changeLog 全文）不能留在调用方的主线程上，与 loadCachedUpdates 对称
    override suspend fun saveCachedUpdates(updates: List<MarketAppInfo>) = withContext(Dispatchers.Default) {
        val arr = buildJsonArray { updates.forEach { add(it.toCacheJson()) } }
        preferences.put(UpdatePreferenceKeys.CachedUpdates, arr.toString())
    }

    override suspend fun loadCachedTodayFeed(source: AppSource): top.app.market.domain.model.today.TodayFeedPage? =
        withContext(Dispatchers.Default) {
            val key = StringPreferenceKey(FEED_CACHE_NS, "today_${source.token}")
            val raw = preferences.read(key)?.takeIf { it.isNotBlank() } ?: return@withContext null
            val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return@withContext null
            val itemsArr = obj["items"] as? JsonArray ?: return@withContext null
            val items = itemsArr.mapNotNull { element ->
                val o = element as? JsonObject ?: return@mapNotNull null
                val app = (o["app"] as? JsonObject)?.toCachedMarketAppInfo()
                val apps = (o["apps"] as? JsonArray)?.mapNotNull { (it as? JsonObject)?.toCachedMarketAppInfo() }
                    ?: app?.let(::listOf).orEmpty()
                top.app.market.domain.model.today.TodayFeaturedItem(
                    rId = o.str("rId"),
                    title = o.str("title"),
                    summary = o.str("summary"),
                    coverImage = o.str("coverImage"),
                    app = app,
                    articleLink = o.str("articleLink"),
                    apps = apps,
                    awardName = o.str("awardName"),
                    showTitleLabel = o.bool("showTitleLabel", true),
                    showCoverText = o.bool("showCoverText", true),
                )
            }
            if (items.isEmpty()) return@withContext null
            top.app.market.domain.model.today.TodayFeedPage(
                items = items,
                hasMore = obj.bool("hasMore", true),
            )
        }

    override suspend fun saveCachedTodayFeed(
        source: AppSource,
        page: top.app.market.domain.model.today.TodayFeedPage,
    ) = withContext(Dispatchers.Default) {
        if (page.items.isEmpty()) return@withContext
        val key = StringPreferenceKey(FEED_CACHE_NS, "today_${source.token}")
        val payload = buildJsonObject {
            put("hasMore", page.hasMore)
            put(
                "items",
                buildJsonArray {
                    page.items.take(MAX_CACHED_TODAY_ITEMS).forEach { item ->
                        add(
                            buildJsonObject {
                                put("rId", item.rId)
                                put("title", item.title)
                                put("summary", item.summary)
                                put("coverImage", item.coverImage)
                                item.app?.let { put("app", it.toCacheJson()) }
                                put("articleLink", item.articleLink)
                                if (item.apps.isNotEmpty()) {
                                    put("apps", buildJsonArray { item.apps.forEach { add(it.toCacheJson()) } })
                                }
                                put("awardName", item.awardName)
                                put("showTitleLabel", item.showTitleLabel)
                                put("showCoverText", item.showCoverText)
                            }
                        )
                    }
                }
            )
        }
        preferences.put(key, payload.toString())
    }

    override suspend fun loadCachedCategoryApps(cacheKey: String): top.app.market.domain.model.market.SearchPage? =
        withContext(Dispatchers.Default) {
            if (cacheKey.isBlank()) return@withContext null
            val key = StringPreferenceKey(FEED_CACHE_NS, "cat_$cacheKey")
            val raw = preferences.read(key)?.takeIf { it.isNotBlank() } ?: return@withContext null
            val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return@withContext null
            val itemsArr = obj["items"] as? JsonArray ?: return@withContext null
            val items = itemsArr.mapNotNull { (it as? JsonObject)?.toCachedMarketAppInfo() }
            if (items.isEmpty()) return@withContext null
            top.app.market.domain.model.market.SearchPage(
                items = items,
                hasMore = obj.bool("hasMore", true),
            )
        }

    override suspend fun saveCachedCategoryApps(
        cacheKey: String,
        page: top.app.market.domain.model.market.SearchPage,
    ) = withContext(Dispatchers.Default) {
        if (cacheKey.isBlank() || page.items.isEmpty()) return@withContext
        val key = StringPreferenceKey(FEED_CACHE_NS, "cat_$cacheKey")
        val payload = buildJsonObject {
            put("hasMore", page.hasMore)
            put(
                "items",
                buildJsonArray {
                    page.items.take(MAX_CACHED_CATEGORY_ITEMS).forEach { add(it.toCacheJson()) }
                }
            )
        }
        preferences.put(key, payload.toString())
    }

    private fun JsonObject.toCachedMarketAppInfo(): MarketAppInfo? {
        val pkg = str("packageName")
        if (pkg.isBlank()) return null
        return MarketAppInfo(
            appId = long("appId"),
            packageName = pkg,
            displayName = str("displayName", pkg),
            publisherName = str("publisherName"),
            versionName = str("versionName"),
            versionCode = long("versionCode"),
            icon = str("icon"),
            apkSize = long("apkSize"),
            deltaSize = long("deltaSize"),
            ratingScore = double("ratingScore"),
            changeLog = str("changeLog"),
            isSystemApp = bool("isSystemApp"),
            openLink = str("openLink"),
            installedVersionName = str("installedVersionName"),
            installedVersionCode = long("installedVersionCode"),
            installedOldApkHash = str("installedOldApkHash", "0"),
            installedBaseApkPath = str("installedBaseApkPath"),
            installedSplits = str("installedSplits", "0"),
            type = str("type"),
            category = str("category"),
            source = AppSource.entries.firstOrNull { it.token == str("source") } ?: AppSource.XIAOMI,
        )
    }

    private fun MarketAppInfo.toCacheJson(): JsonObject = buildJsonObject {
        put("appId", appId)
        put("packageName", packageName)
        put("displayName", displayName)
        put("publisherName", publisherName)
        put("versionName", versionName)
        put("versionCode", versionCode)
        put("icon", icon)
        put("apkSize", apkSize)
        put("deltaSize", deltaSize)
        put("ratingScore", ratingScore)
        put("changeLog", changeLog)
        put("isSystemApp", isSystemApp)
        put("openLink", openLink)
        put("installedVersionName", installedVersionName)
        put("installedVersionCode", installedVersionCode)
        put("installedOldApkHash", installedOldApkHash)
        put("installedBaseApkPath", installedBaseApkPath)
        put("installedSplits", installedSplits)
        put("type", type)
        put("category", category)
        put("source", source.token)
    }

    // 这三个值已有常驻热 StateFlow；每次搜索/翻页再往磁盘跑一趟纯属浪费
    override suspend fun currentRemoveSearchAds(): Boolean = current(_removeSearchAds)

    override suspend fun currentFilterQuickGames(): Boolean = current(_filterQuickGames)

    override suspend fun currentFilterReservationApps(): Boolean = current(_filterReservationApps)

    private suspend fun current(state: StateFlow<Boolean>): Boolean {
        initialized.first { it }
        return state.value
    }

    private companion object {
        const val FEED_CACHE_NS = "feed_cache"
        const val MAX_CACHED_TODAY_ITEMS = 24
        const val MAX_CACHED_CATEGORY_ITEMS = 40
    }
}

private fun AppSource?.todayOrDefault(): AppSource =
    this?.takeIf { it.capabilities.supportsTodayFeed } ?: AppSource.DefaultTodaySource

private fun AppSource?.categoryOrDefault(): AppSource =
    this?.takeIf { it in AppSource.CategorySources } ?: AppSource.DefaultCategorySource
