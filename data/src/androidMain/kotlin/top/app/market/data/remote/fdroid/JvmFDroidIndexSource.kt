package top.app.market.data.remote.fdroid

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.URLProtocol
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import top.app.market.domain.exception.MarketException
import top.app.market.domain.model.preference.FDroidMirror
import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.jar.JarEntry
import java.util.jar.JarFile
import kotlin.coroutines.coroutineContext

private const val IndexJarName = "index-v1.jar"
private const val IndexJsonEntry = "index-v1.json"
private const val CacheFileName = "index-v2.jsonl"
private const val MetaFileName = "index.meta"

/** 官方 F-Droid 仓库签名证书 SHA-256 指纹，用于校验各镜像源下发的 index-v1.jar。 */
private const val OfficialFDroidCertSha256 =
    "43238d512c1e5eb2d6569f4a3afbf5523418b82e0a3ed1552770abb9a9c9ccab"
private const val MaxIndexJarBytes = 64L * 1024 * 1024
private const val MaxIndexJsonBytes = 128L * 1024 * 1024
private const val DownloadBufferSize = 64 * 1024

/** 缓存多久内不再向镜像确认更新（镜像约每天同步一次）。 */
private const val RecheckIntervalMillis = 12L * 60 * 60 * 1000

/**
 * 从镜像源下载 `index-v1.jar`（约 16MB，内含完整仓库索引），校验官方签名并解析成精简索引后落盘缓存。
 *
 * 缓存与镜像无关（各镜像索引内容一致），只有下载时才用到所选镜像；
 * 超过 [RecheckIntervalMillis] 后先读几 KB 的 `entry.json` 比对时间戳，未更新则不重新下载。
 */
internal class JvmFDroidIndexSource(
    private val client: HttpClient,
    cacheDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
) : FDroidIndexSource {
    private val dir = File(cacheDir, "fdroid")
    private val cacheFile = File(dir, CacheFileName)
    private val metaFile = File(dir, MetaFileName)
    private val mutex = Mutex()

    @Volatile
    private var memory: FDroidIndex? = null

    override suspend fun load(mirror: FDroidMirror): FDroidIndex = mutex.withLock {
        val cached = memory ?: readCache()?.also { memory = it }
        if (cached != null && !needsRecheck()) return cached

        try {
            val remoteTimestamp = fetchRemoteTimestamp(mirror)
            if (cached != null && remoteTimestamp == cachedTimestamp()) {
                touchMeta()
                return cached
            }
            downloadAndBuild(mirror, remoteTimestamp).also { memory = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 镜像暂时不可用时宁可用旧索引，也不让搜索整体失败
            cached ?: throw MarketException("F-Droid 索引下载失败：${e.message ?: e::class.simpleName}")
        }
    }

    private fun needsRecheck(): Boolean {
        if (!metaFile.exists()) return true
        return clock() - metaFile.lastModified() >= RecheckIntervalMillis
    }

    private fun cachedTimestamp(): Long = runCatching { metaFile.readText().trim().toLong() }.getOrDefault(-1L)

    private fun touchMeta() {
        metaFile.setLastModified(clock())
    }

    private suspend fun fetchRemoteTimestamp(mirror: FDroidMirror): Long {
        val response = client.get("${mirror.repoBaseUrl}/entry.json")
        if (!response.status.isSuccess()) throw MarketException("HTTP ${response.status.value}")
        if (response.request.url.protocol != URLProtocol.HTTPS) {
            throw MarketException("F-Droid 索引请求被重定向到非 HTTPS 地址")
        }
        return Json.parseToJsonElement(response.bodyAsText()).jsonObject.getValue("timestamp").jsonPrimitive.long
    }

    private suspend fun downloadAndBuild(mirror: FDroidMirror, timestamp: Long): FDroidIndex = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val jar = File(dir, "$IndexJarName.part")
        val tmpCache = File(dir, "$CacheFileName.part")
        try {
            downloadJar(mirror, jar)
            val index = JarFile(jar, true).use { jarFile ->
                val entry = jarFile.getJarEntry(IndexJsonEntry)
                    ?: throw MarketException("索引包缺少 $IndexJsonEntry")
                val parsed = jarFile.getInputStream(entry).use { raw ->
                    val bounded = BoundedInputStream(raw, MaxIndexJsonBytes)
                    val reader = bounded.bufferedReader(Charsets.UTF_8)
                    val result = FDroidIndexParser.parse(reader)
                    // 完整读到 EOF 以触发 JarFile 对整个条目的签名校验
                    val drain = ByteArray(8 * 1024)
                    while (bounded.read(drain) >= 0) {
                        // draining
                    }
                    result
                }
                verifyOfficialSignature(entry)
                parsed
            }
            tmpCache.bufferedWriter(Charsets.UTF_8).use { out ->
                index.apps.forEach { out.appendLine(FDroidIndexParser.encode(it)) }
            }
            // 先写缓存再写 meta：中途失败时 meta 仍是旧时间戳，下次会重新确认
            check(tmpCache.renameTo(cacheFile) || (cacheFile.delete() && tmpCache.renameTo(cacheFile))) {
                "Failed to replace index cache"
            }
            metaFile.writeText(timestamp.toString())
            touchMeta()
            index
        } finally {
            jar.delete()
            tmpCache.delete()
        }
    }

    private fun verifyOfficialSignature(entry: JarEntry) {
        val certs = entry.certificates?.filterIsInstance<X509Certificate>().orEmpty()
        if (certs.isEmpty()) {
            throw MarketException("F-Droid 索引缺少有效数字签名")
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
        val matched = certs.any { cert ->
            val fp = sha256.digest(cert.encoded).joinToString("") { "%02x".format(it) }
            fp.equals(OfficialFDroidCertSha256, ignoreCase = true)
        }
        if (!matched) {
            throw MarketException("F-Droid 索引签名指纹校验失败")
        }
    }

    private suspend fun downloadJar(mirror: FDroidMirror, target: File) {
        client.prepareGet("${mirror.repoBaseUrl}/$IndexJarName") {
            // 16MB 的整包下载不能套用共用客户端的 60s 总超时；仅保留空闲超时
            timeout {
                requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                socketTimeoutMillis = 30_000
            }
        }.execute { response ->
            if (!response.status.isSuccess()) throw MarketException("HTTP ${response.status.value}")
            if (response.request.url.protocol != URLProtocol.HTTPS) {
                throw MarketException("F-Droid 索引下载被重定向到非 HTTPS 地址")
            }
            target.outputStream().buffered().use { out ->
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(DownloadBufferSize)
                var total = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read < 0) break
                    if (read == 0) continue
                    total += read
                    if (total > MaxIndexJarBytes) {
                        throw MarketException("F-Droid 索引包体积超出安全上限")
                    }
                    out.write(buffer, 0, read)
                }
            }
        }
    }

    private class BoundedInputStream(
        input: InputStream,
        private val maxBytes: Long,
    ) : FilterInputStream(input) {
        private var readBytes = 0L

        override fun read(): Int {
            val b = super.read()
            if (b >= 0) account(1)
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            if (n > 0) account(n.toLong())
            return n
        }

        private fun account(count: Long) {
            readBytes += count
            if (readBytes > maxBytes) {
                throw MarketException("F-Droid 索引内容超出安全大小上限")
            }
        }
    }

    private fun readCache(): FDroidIndex? {
        if (!cacheFile.exists()) return null
        return runCatching {
            val apps = cacheFile.bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.map(FDroidIndexParser::decode).toList()
            }
            FDroidIndex(apps).takeIf { apps.isNotEmpty() }
        }.getOrNull() // 缓存损坏当作没有缓存，重新下载
    }
}
