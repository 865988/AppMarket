package top.app.market.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.plugins.retry
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.update.AppReleaseInfo
import top.app.market.domain.repository.AppUpdateRepository

class AppUpdateRepositoryImpl(
    private val client: HttpClient,
    private val json: Json,
) : AppUpdateRepository {

    override suspend fun checkForUpdate(currentVersionName: String): AppReleaseInfo? = withContext(Dispatchers.IO) {
        val cleanLocalVersion = currentVersionName.trimStart('v', 'V')
        var lastError: Throwable? = null

        for (url in API_ENDPOINTS) {
            try {
                val response = client.get(url) {
                    header("Accept", "application/vnd.github+json")
                    header("User-Agent", "AppMarket-App")
                    timeout {
                        connectTimeoutMillis = CONNECT_TIMEOUT_MS
                        socketTimeoutMillis = REQUEST_TIMEOUT_MS
                        requestTimeoutMillis = REQUEST_TIMEOUT_MS
                    }
                    retry { maxRetries = 0 }
                }
                if (response.status.isSuccess()) {
                    val bodyText = response.bodyAsText()
                    val parsed = parseReleaseJson(json, bodyText)
                    if (parsed != null) {
                        return@withContext parsed.toAppReleaseInfoIfNewer(cleanLocalVersion)
                    }
                    lastError = MarketException("Invalid GitHub release JSON")
                } else {
                    lastError = MarketException("GitHub API HTTP ${response.status.value}")
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                lastError = error
            }
        }

        for (url in VERSION_FALLBACK_ENDPOINTS) {
            try {
                val response = client.get(url) {
                    header("User-Agent", "AppMarket-App")
                    timeout {
                        connectTimeoutMillis = CONNECT_TIMEOUT_MS
                        socketTimeoutMillis = REQUEST_TIMEOUT_MS
                        requestTimeoutMillis = REQUEST_TIMEOUT_MS
                    }
                    retry { maxRetries = 0 }
                }
                if (response.status.isSuccess()) {
                    val remoteVersion = parseGradlePropertiesVersion(response.bodyAsText())
                    if (!remoteVersion.isNullOrBlank()) {
                        if (!isNewerVersion(remoteVersion, cleanLocalVersion)) {
                            return@withContext null
                        }
                        val releaseTagUrl = "$RELEASES_TAG_BASE_URL/v$remoteVersion"
                        return@withContext AppReleaseInfo(
                            versionName = remoteVersion,
                            releaseNotes = "",
                            downloadUrl = releaseTagUrl,
                            mirrorDownloadUrl = "$MIRROR_PREFIX$RELEASES_LATEST_URL",
                            htmlUrl = releaseTagUrl,
                            apkSize = 0L,
                            isDirectApk = false,
                        )
                    }
                    lastError = MarketException("Invalid gradle.properties response")
                } else {
                    lastError = MarketException("Fallback HTTP ${response.status.value}")
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                lastError = error
            }
        }

        throw lastError ?: MarketException("Failed to fetch latest release")
    }

    internal data class ParsedGitHubRelease(
        val tagName: String,
        val body: String,
        val htmlUrl: String,
        val apkUrl: String?,
        val apkSize: Long,
    ) {
        fun toAppReleaseInfoIfNewer(cleanLocalVersion: String): AppReleaseInfo? {
            val cleanRemoteVersion = tagName.trimStart('v', 'V')
            if (cleanRemoteVersion.isBlank() || !isNewerVersion(cleanRemoteVersion, cleanLocalVersion)) {
                return null
            }
            val trustedHtmlUrl = htmlUrl.takeIf(::isTrustedGitHubUrl)
                ?: "$RELEASES_TAG_BASE_URL/v$cleanRemoteVersion"
            val trustedApkUrl = apkUrl?.takeIf(::isTrustedGitHubUrl)
            val downloadUrl = trustedApkUrl ?: trustedHtmlUrl
            return AppReleaseInfo(
                versionName = cleanRemoteVersion,
                releaseNotes = body,
                downloadUrl = downloadUrl,
                mirrorDownloadUrl = "$MIRROR_PREFIX$downloadUrl",
                htmlUrl = trustedHtmlUrl,
                apkSize = if (trustedApkUrl != null) apkSize else 0L,
                isDirectApk = trustedApkUrl != null,
            )
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 5_000L
        private const val REQUEST_TIMEOUT_MS = 8_000L
        private const val GITHUB_API_URL = "https://api.github.com/repos/865988/AppMarket/releases/latest"
        private const val RELEASES_TAG_BASE_URL = "https://github.com/865988/AppMarket/releases/tag"
        private const val RELEASES_LATEST_URL = "https://github.com/865988/AppMarket/releases/latest"
        private const val RAW_GRADLE_PROPERTIES_URL =
            "https://raw.githubusercontent.com/865988/AppMarket/main/gradle.properties"
        private const val MIRROR_PREFIX = "https://gh-proxy.com/"

        private val API_ENDPOINTS = listOf(
            GITHUB_API_URL,
            "https://gh-proxy.com/$GITHUB_API_URL",
        )

        private val VERSION_FALLBACK_ENDPOINTS = listOf(
            "https://gh-proxy.com/$RAW_GRADLE_PROPERTIES_URL",
            "https://ghfast.top/$RAW_GRADLE_PROPERTIES_URL",
            "https://cdn.jsdelivr.net/gh/865988/AppMarket@main/gradle.properties",
            "https://fastly.jsdelivr.net/gh/865988/AppMarket@main/gradle.properties",
        )

        private fun isTrustedGitHubUrl(url: String): Boolean =
            url.startsWith("https://github.com/", ignoreCase = true) ||
                url.startsWith("https://objects.githubusercontent.com/", ignoreCase = true)

        internal fun parseReleaseJson(json: Json, bodyText: String): ParsedGitHubRelease? {
            val root = runCatching { json.parseToJsonElement(bodyText) as? JsonObject }.getOrNull() ?: return null
            val tagName = (root["tag_name"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            if (tagName.isBlank()) return null
            val body = (root["body"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val htmlUrl = (root["html_url"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            var apkUrl: String? = null
            var apkSize = 0L
            val assets = root["assets"] as? JsonArray
            if (assets != null) {
                for (element in assets) {
                    val asset = element as? JsonObject ?: continue
                    val name = (asset["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val url = (asset["browser_download_url"] as? JsonPrimitive)?.contentOrNull
                        if (!url.isNullOrBlank()) {
                            apkUrl = url
                            apkSize = ((asset["size"] as? JsonPrimitive)?.longOrNull ?: 0L).coerceAtLeast(0L)
                            break
                        }
                    }
                }
            }
            return ParsedGitHubRelease(
                tagName = tagName,
                body = body,
                htmlUrl = htmlUrl,
                apkUrl = apkUrl,
                apkSize = apkSize,
            )
        }

        internal fun parseGradlePropertiesVersion(content: String): String? =
            content.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.startsWith("APP_VERSION_NAME=") }
                ?.substringAfter("APP_VERSION_NAME=")
                ?.trim()
                ?.trimStart('v', 'V')
                ?.takeIf { it.isNotBlank() }

        internal fun isNewerVersion(remote: String, local: String): Boolean {
            val remoteParts = remote.trimStart('v', 'V').split(".").mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
            val localParts = local.trimStart('v', 'V').split(".").mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
            val maxLength = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLength) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}
