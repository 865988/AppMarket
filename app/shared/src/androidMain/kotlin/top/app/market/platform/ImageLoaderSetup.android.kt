package top.app.market.platform

import androidx.core.graphics.drawable.toBitmap
import coil3.PlatformContext
import coil3.asImage
import coil3.disk.DiskCache
import coil3.size.pxOrElse

internal actual fun imageDiskCache(context: PlatformContext): DiskCache? = null

internal actual fun coil3.ComponentRegistry.Builder.registerPlatformImageFetchers() {
    add(InstalledAppIconFetcherFactory())
}

private class InstalledAppIconFetcherFactory : coil3.fetch.Fetcher.Factory<coil3.Uri> {
    override fun create(
        data: coil3.Uri,
        options: coil3.request.Options,
        imageLoader: coil3.ImageLoader,
    ): coil3.fetch.Fetcher? {
        if (data.scheme != INSTALLED_APP_ICON_SCHEME) return null
        val packageName = data.authority?.takeIf { it.isNotBlank() }
            ?: data.path?.trimStart('/')?.takeIf { it.isNotBlank() }
            ?: return null
        return InstalledAppIconFetcher(
            appContext = options.context.applicationContext,
            packageName = packageName,
            options = options,
        )
    }
}

private class InstalledAppIconFetcher(
    private val appContext: android.content.Context,
    private val packageName: String,
    private val options: coil3.request.Options,
) : coil3.fetch.Fetcher {
    override suspend fun fetch(): coil3.fetch.FetchResult? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val drawable = runCatching { appContext.packageManager.getApplicationIcon(packageName) }.getOrNull()
            ?: return@withContext null
        val width = options.size.width.pxOrElse { DEFAULT_ICON_PX }.coerceIn(1, MAX_ICON_PX)
        val height = options.size.height.pxOrElse { DEFAULT_ICON_PX }.coerceIn(1, MAX_ICON_PX)
        val bitmap = drawable.toBitmap(width = width, height = height)
        coil3.fetch.ImageFetchResult(
            image = bitmap.asImage(shareable = true),
            isSampled = false,
            dataSource = coil3.decode.DataSource.DISK,
        )
    }

    private companion object {
        const val DEFAULT_ICON_PX = 192
        const val MAX_ICON_PX = 256
    }
}
