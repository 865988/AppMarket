package top.app.market.data.install.network

import top.app.market.data.install.DeltaFallbackBus
import top.app.market.data.install.InstallPipelineException
import top.app.market.data.install.patch.DeltaPatchEngine
import top.app.market.data.install.storage.MediaStorePackageStore
import top.app.market.data.platform.debugLog
import top.app.market.domain.model.install.InstallArtifact
import top.app.market.domain.model.install.InstallFailureCode
import top.app.market.domain.model.install.InstallSource
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

/** 暂存数据与远端不一致（Range 被拒 / 校验失败），需要清空重下。 */
private class StaleStagingException : Exception()

/** 分片并发下载不可用或被限流，无感回退单连接下载。 */
private class ParallelFallbackException(message: String) : Exception(message)

internal class ArtifactSourceReader(
    private val http: InstallHttpClient,
    private val packageStore: MediaStorePackageStore,
    private val deltaFallbacks: DeltaFallbackBus,
) {
    /**
     * 确保 [artifact] 完整落在 [target]（增量补丁暂存在 [patchTarget]）；已有字节走 Range 续传。
     * [onProgress] 同时回调已传输字节与当前分母——增量降级为全量时分母会从补丁大小切到整包大小。
     */
    suspend fun stage(
        artifact: InstallArtifact,
        target: File,
        patchTarget: File,
        onProgress: suspend (transferred: Long, total: Long) -> Unit,
    ) {
        when (val source = artifact.source) {
            is InstallSource.Remote -> stageRemote(source, target, artifact.size, artifact.checksum) { bytes ->
                onProgress(bytes, artifact.size)
            }

            is InstallSource.Delta -> stageDelta(source, artifact, target, patchTarget, onProgress)
            is InstallSource.Local -> Unit
        }
    }

    /** 将已暂存的 [staged]（本地源则直接读源）流拷贝到 [outputs]。 */
    suspend fun copyTo(
        artifact: InstallArtifact,
        staged: File?,
        outputs: List<OutputStream>,
        onBytes: suspend (Long) -> Unit = {},
    ) {
        when (val source = artifact.source) {
            is InstallSource.Local -> copyLocal(source, outputs, onBytes)
            else -> copyFile(
                staged ?: throw InstallPipelineException(
                    InstallFailureCode.STORAGE,
                    "Staged artifact ${artifact.name} is missing",
                ),
                outputs,
                onBytes,
            )
        }
    }

    private suspend fun stageRemote(
        source: InstallSource.Remote,
        target: File,
        expectedSize: Long,
        checksum: String,
        onBytes: suspend (Long) -> Unit,
    ) {
        val candidates = (listOf(source.url) + source.fallbackUrls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val httpsCandidates = candidates.filter { it.startsWith("https://", ignoreCase = true) }
        if (httpsCandidates.isEmpty()) {
            throw InstallPipelineException(InstallFailureCode.NETWORK, "Only HTTPS package URLs are allowed")
        }
        var lastError: InstallPipelineException? = null
        for ((index, url) in httpsCandidates.withIndex()) {
            val candidateSource = if (url == source.url) source else source.copy(url = url, fallbackUrls = emptyList())
            try {
                stageRemoteSingleUrl(candidateSource, target, expectedSize, checksum, onBytes)
                return
            } catch (error: InstallPipelineException) {
                if (error.code != InstallFailureCode.NETWORK || index == httpsCandidates.lastIndex) {
                    throw error
                }
                lastError = error
                debugLog("ArtifactDownload") {
                    "CDN host failed for ${target.name} (${error.message}), switching to fallback #${index + 1}"
                }
            }
        }
        throw lastError ?: InstallPipelineException(InstallFailureCode.NETWORK, "Package download failed")
    }

    private suspend fun stageRemoteSingleUrl(
        source: InstallSource.Remote,
        target: File,
        expectedSize: Long,
        checksum: String,
        onBytes: suspend (Long) -> Unit,
    ) {
        try {
            stageRemoteAttempt(source, target, expectedSize, checksum, onBytes)
        } catch (_: StaleStagingException) {
            // 暂存与远端不一致：清空重下一次；仍不一致按完整性错误上抛
            target.delete()
            onBytes(0L)
            try {
                stageRemoteAttempt(source, target, expectedSize, checksum, onBytes)
            } catch (_: StaleStagingException) {
                target.delete()
                throw InstallPipelineException(
                    InstallFailureCode.INTEGRITY,
                    "Checksum mismatch for ${target.name}",
                )
            }
        }
    }

    /** 全新大文件优先走 4 线程 Range 分片并发（完成后整文件校验）；小文件与续传走单连接。 */
    private suspend fun stageRemoteAttempt(
        source: InstallSource.Remote,
        target: File,
        expectedSize: Long,
        checksum: String,
        onBytes: suspend (Long) -> Unit,
    ) {
        if (expectedSize in 1..<target.length()) throw StaleStagingException()
        val existing = target.takeIf { it.isFile }?.length() ?: 0L
        val verifiesChecksum = checksum.isNotBlank()
        var transferred = existing
        if (existing > 0L) onBytes(existing)

        var rollingDigest: MessageDigest? = null
        if (expectedSize <= 0L || transferred < expectedSize) {
            val useParallel = existing == 0L && expectedSize >= PARALLEL_MIN_SIZE_BYTES
            if (useParallel) {
                val parallelResult = try {
                    fetchRemoteParallel(source, target, expectedSize, onBytes)
                } catch (fallback: ParallelFallbackException) {
                    debugLog("ArtifactDownload") {
                        "Parallel download fallback to single stream for ${target.name}: ${fallback.message}"
                    }
                    target.delete()
                    onBytes(0L)
                    null
                }
                if (parallelResult != null) {
                    transferred = parallelResult
                } else {
                    rollingDigest = checksum.takeIf { verifiesChecksum }?.let(::messageDigest)
                    transferred = fetchRemoteSingle(source, target, 0L, expectedSize, rollingDigest, onBytes)
                }
            } else {
                rollingDigest = checksum.takeIf { verifiesChecksum && existing == 0L }?.let(::messageDigest)
                transferred = fetchRemoteSingle(source, target, transferred, expectedSize, rollingDigest, onBytes)
            }
        }
        if (expectedSize > 0L && transferred != expectedSize) {
            throw InstallPipelineException(
                InstallFailureCode.INTEGRITY,
                "Incomplete artifact ${target.name}: $transferred/$expectedSize",
            )
        }
        if (!verifiesChecksum) return
        val digest = rollingDigest ?: messageDigest(checksum).also { streamThroughDigest(target, it) }
        if (!digestMatches(digest, checksum)) throw StaleStagingException()
    }

    /**
     * 温和 4 线程 HTTP Range 分片并发下载：
     * - 先用 `Range: bytes=0-0` 探测最终 HTTPS 地址与 Range 支持；
     * - 不支持 206 或任一片段触发 403/429/503 时立即抛出 [ParallelFallbackException]，由上层无感退回单连接。
     */
    private suspend fun fetchRemoteParallel(
        source: InstallSource.Remote,
        target: File,
        expectedSize: Long,
        onBytes: suspend (Long) -> Unit,
    ): Long {
        val initialOrigin = originOf(source.url)
        val resolved = resolveParallelTarget(source, initialOrigin, expectedSize)
        val totalSize = resolved.totalSize
        target.parentFile?.mkdirs()
        RandomAccessFile(target, "rw").use { raf ->
            raf.setLength(totalSize)
        }

        val chunkCount = PARALLEL_CONNECTIONS
        val chunkSize = (totalSize + chunkCount - 1L) / chunkCount
        val totalTransferred = AtomicLong(0L)
        val lastReported = AtomicLong(0L)
        val reportMutex = Mutex()
        val sameOrigin = originOf(resolved.finalUrl) == initialOrigin

        try {
            coroutineScope {
                val jobs = (0 until chunkCount).mapNotNull { chunkIndex ->
                    val start = chunkIndex * chunkSize
                    if (start >= totalSize) return@mapNotNull null
                    val end = minOf(totalSize - 1L, start + chunkSize - 1L)
                    async(Dispatchers.IO) {
                        downloadChunk(
                            url = resolved.finalUrl,
                            headers = source.headers,
                            sameOrigin = sameOrigin,
                            target = target,
                            start = start,
                            end = end,
                            totalTransferred = totalTransferred,
                            lastReported = lastReported,
                            reportMutex = reportMutex,
                            onBytes = onBytes,
                        )
                    }
                }
                jobs.awaitAll()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: ParallelFallbackException) {
            throw error
        } catch (error: Throwable) {
            throw ParallelFallbackException(error.message ?: "Chunk download error")
        }

        val finalBytes = totalTransferred.get()
        onBytes(finalBytes)
        return finalBytes
    }

    private data class ResolvedParallelTarget(
        val finalUrl: String,
        val totalSize: Long,
    )

    private suspend fun resolveParallelTarget(
        source: InstallSource.Remote,
        initialOrigin: String?,
        expectedSize: Long,
    ): ResolvedParallelTarget {
        var currentUrl = source.url
        var redirects = 0
        while (true) {
            val sameOrigin = originOf(currentUrl) == initialOrigin
            var nextRedirect: String? = null
            var resolvedTotal = -1L
            try {
                http.client.prepareGet(currentUrl) {
                    applySafeHeaders(source.headers, sameOrigin)
                    header(HttpHeaders.AcceptEncoding, "identity")
                    header(HttpHeaders.Range, "bytes=0-0")
                }.execute { response ->
                    if (response.status.value in REDIRECT_STATUS_CODES) {
                        val location = response.headers[HttpHeaders.Location]
                            ?: throw ParallelFallbackException("Redirect missing Location")
                        val resolved = java.net.URI(currentUrl).resolve(location).toString()
                        if (!resolved.startsWith("https://", ignoreCase = true)) {
                            throw InstallPipelineException(InstallFailureCode.NETWORK, "Package redirect left HTTPS")
                        }
                        nextRedirect = resolved
                        return@execute
                    }
                    if (response.request.url.protocol != URLProtocol.HTTPS) {
                        throw InstallPipelineException(InstallFailureCode.NETWORK, "Package redirect left HTTPS")
                    }
                    if (response.status != HttpStatusCode.PartialContent) {
                        throw ParallelFallbackException("Server returned HTTP ${response.status.value} for Range probe")
                    }
                    val contentRange = response.headers[HttpHeaders.ContentRange].orEmpty()
                    val parsedTotal = contentRange.substringAfter('/', "").trim().toLongOrNull() ?: -1L
                    if (parsedTotal <= 0L || (expectedSize > 0L && parsedTotal != expectedSize)) {
                        throw ParallelFallbackException("Unexpected Content-Range: $contentRange")
                    }
                    resolvedTotal = parsedTotal
                }
            } catch (error: InstallPipelineException) {
                throw error
            } catch (error: ParallelFallbackException) {
                throw error
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (InstallHttpClient.isUnreachableHostError(error)) {
                    throw InstallPipelineException(
                        InstallFailureCode.NETWORK,
                        error.message ?: "Package download failed",
                        error,
                    )
                }
                throw ParallelFallbackException(error.message ?: "Range probe failed")
            }

            val redirectTarget = nextRedirect
            if (redirectTarget != null) {
                redirects += 1
                if (redirects > MAX_REDIRECTS) {
                    throw InstallPipelineException(InstallFailureCode.NETWORK, "Too many redirects")
                }
                currentUrl = redirectTarget
                continue
            }
            return ResolvedParallelTarget(currentUrl, resolvedTotal)
        }
    }

    private suspend fun downloadChunk(
        url: String,
        headers: Map<String, String>,
        sameOrigin: Boolean,
        target: File,
        start: Long,
        end: Long,
        totalTransferred: AtomicLong,
        lastReported: AtomicLong,
        reportMutex: Mutex,
        onBytes: suspend (Long) -> Unit,
    ) {
        val expectedLength = end - start + 1L
        http.client.prepareGet(url) {
            applySafeHeaders(headers, sameOrigin)
            header(HttpHeaders.AcceptEncoding, "identity")
            header(HttpHeaders.Range, "bytes=$start-$end")
        }.execute { response ->
            if (response.status != HttpStatusCode.PartialContent) {
                throw ParallelFallbackException("Chunk HTTP ${response.status.value}")
            }
            if (response.request.url.protocol != URLProtocol.HTTPS) {
                throw InstallPipelineException(InstallFailureCode.NETWORK, "Package redirect left HTTPS")
            }
            RandomAccessFile(target, "rw").use { raf ->
                raf.seek(start)
                val channel = response.bodyAsChannel()
                val buffer = ByteArray(IO_BUFFER_SIZE)
                var chunkRead = 0L
                while (chunkRead < expectedLength) {
                    coroutineContext.ensureActive()
                    val toRead = minOf(buffer.size.toLong(), expectedLength - chunkRead).toInt()
                    val read = channel.readAvailable(buffer, 0, toRead)
                    if (read < 0) break
                    if (read == 0) continue
                    raf.write(buffer, 0, read)
                    chunkRead += read
                    val now = totalTransferred.addAndGet(read.toLong())
                    val prev = lastReported.get()
                    if (now - prev >= PROGRESS_REPORT_STEP_BYTES && lastReported.compareAndSet(prev, now)) {
                        reportMutex.withLock { onBytes(totalTransferred.get()) }
                    }
                }
                if (chunkRead != expectedLength) {
                    throw ParallelFallbackException("Incomplete chunk: $chunkRead/$expectedLength")
                }
            }
        }
    }

    private suspend fun fetchRemoteSingle(
        source: InstallSource.Remote,
        target: File,
        offset: Long,
        expectedSize: Long,
        digest: MessageDigest?,
        onBytes: suspend (Long) -> Unit,
    ): Long = try {
        var currentUrl = source.url
        val initialOrigin = originOf(currentUrl)
        var redirects = 0
        var finalBytes = offset
        while (true) {
            val sameOrigin = originOf(currentUrl) == initialOrigin
            var nextRedirect: String? = null
            http.client.prepareGet(currentUrl) {
                applySafeHeaders(source.headers, sameOrigin)
                header(HttpHeaders.AcceptEncoding, "identity")
                if (offset > 0L) header(HttpHeaders.Range, "bytes=$offset-")
            }.execute { response ->
                if (response.status.value in REDIRECT_STATUS_CODES) {
                    val location = response.headers[HttpHeaders.Location]
                        ?: throw InstallPipelineException(InstallFailureCode.NETWORK, "Redirect missing Location header")
                    val resolved = java.net.URI(currentUrl).resolve(location).toString()
                    if (!resolved.startsWith("https://", ignoreCase = true)) {
                        throw InstallPipelineException(InstallFailureCode.NETWORK, "Package redirect left HTTPS")
                    }
                    nextRedirect = resolved
                    return@execute
                }
                if (offset > 0L && response.status == HttpStatusCode.RequestedRangeNotSatisfiable) {
                    // 服务器已无更多字节：大小未知视为已完整，否则按过期数据重来
                    if (expectedSize <= 0L) {
                        finalBytes = offset
                        return@execute
                    }
                    throw StaleStagingException()
                }
                if (!response.status.isSuccess()) {
                    throw InstallPipelineException(
                        InstallFailureCode.NETWORK,
                        "Package download failed: HTTP ${response.status.value}",
                    )
                }
                if (response.request.url.protocol != URLProtocol.HTTPS) {
                    throw InstallPipelineException(InstallFailureCode.NETWORK, "Package redirect left HTTPS")
                }
                // 服务器忽略 Range 返回全量：丢弃暂存重下
                if (offset > 0L && response.status != HttpStatusCode.PartialContent) throw StaleStagingException()
                target.parentFile?.mkdirs()
                var transferred = offset
                var lastReported = offset
                FileOutputStream(target, offset > 0L).buffered(IO_BUFFER_SIZE).use { output ->
                    val channel = response.bodyAsChannel()
                    val buffer = ByteArray(IO_BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read < 0) break
                        if (read == 0) continue
                        output.write(buffer, 0, read)
                        digest?.update(buffer, 0, read)
                        transferred += read
                        if (transferred - lastReported >= PROGRESS_REPORT_STEP_BYTES) {
                            lastReported = transferred
                            onBytes(transferred)
                        }
                    }
                }
                if (transferred != lastReported) onBytes(transferred)
                finalBytes = transferred
            }
            val redirectTarget = nextRedirect
            if (redirectTarget != null) {
                redirects += 1
                if (redirects > MAX_REDIRECTS) {
                    throw InstallPipelineException(InstallFailureCode.NETWORK, "Too many redirects")
                }
                currentUrl = redirectTarget
                continue
            }
            break
        }
        finalBytes
    } catch (error: InstallPipelineException) {
        throw error
    } catch (error: StaleStagingException) {
        throw error
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        throw InstallPipelineException(
            InstallFailureCode.NETWORK,
            error.message ?: "Package download failed",
            error,
        )
    }

    private fun HttpRequestBuilder.applySafeHeaders(headers: Map<String, String>, sameOrigin: Boolean) {
        headers.forEach { (name, value) ->
            val isSensitive = name.equals(HttpHeaders.Authorization, ignoreCase = true) ||
                name.equals(HttpHeaders.Cookie, ignoreCase = true)
            if ((!isSensitive || sameOrigin) &&
                !name.equals(HttpHeaders.Host, ignoreCase = true) &&
                !name.equals(HttpHeaders.ContentLength, ignoreCase = true) &&
                !name.equals(HttpHeaders.Range, ignoreCase = true)
            ) {
                header(name, value)
            }
        }
    }

    private fun originOf(url: String): String? = runCatching {
        val uri = java.net.URI(url)
        val scheme = uri.scheme?.lowercase() ?: return@runCatching null
        val host = uri.host?.lowercase() ?: return@runCatching null
        val port = if (uri.port > 0) uri.port else if (scheme == "https") 443 else 80
        "$scheme://$host:$port"
    }.getOrNull()

    /**
     * 增量失败一律降级全量：缺 so、base APK 被 ROM 重打包、协议版本变更在真机上都是常态。
     * 网络/存储类失败不降级——全量同样会失败，且会丢掉已续传的补丁数据。
     */
    private suspend fun stageDelta(
        source: InstallSource.Delta,
        artifact: InstallArtifact,
        target: File,
        patchTarget: File,
        onProgress: suspend (transferred: Long, total: Long) -> Unit,
    ) {
        val baseApk = File(source.baseApkPath)
        if (baseApk.isFile && baseApk.canRead()) {
            // 合成产物已完整（进程重启后恢复）：进度直接记满
            if (isStagedComplete(target, artifact.size, artifact.checksum)) {
                patchTarget.delete()
                onProgress(source.patchSize.coerceAtLeast(0L), source.patchSize)
                return
            }
            val failure = try {
                synthesizeDelta(source, artifact, target, patchTarget, onProgress)
                return
            } catch (error: CancellationException) {
                throw error
            } catch (error: InstallPipelineException) {
                if (error.code != InstallFailureCode.INTEGRITY) throw error
                error
            }
            debugLog("DeltaPatch") { "Falling back to full download for ${artifact.name}: ${failure.message}" }
            deltaFallbacks.emit(artifact.name, failure.message.orEmpty())
        } else {
            debugLog("DeltaPatch") { "Base APK unreadable for ${artifact.name}, downloading full package" }
            deltaFallbacks.emit(artifact.name, "base APK unreadable")
        }
        // 只丢补丁：target 装的是上次降级留下的整包续传进度（合成走 .delta.tmp，不会是半成品）
        patchTarget.delete()
        onProgress(0L, artifact.size)
        stageRemote(source.full, target, artifact.size, artifact.checksum) { bytes ->
            onProgress(bytes, artifact.size)
        }
    }

    private suspend fun synthesizeDelta(
        source: InstallSource.Delta,
        artifact: InstallArtifact,
        target: File,
        patchTarget: File,
        onProgress: suspend (transferred: Long, total: Long) -> Unit,
    ) {
        stageRemote(source.patch, patchTarget, source.patchSize, source.patchChecksum) { bytes ->
            onProgress(bytes, source.patchSize)
        }
        val synthesized = File(target.parentFile, "${target.name}.delta.tmp")
        try {
            DeltaPatchEngine.synthesize(source, patchTarget, synthesized)
            verifySynthesized(synthesized, artifact)
            target.delete()
            if (!synthesized.renameTo(target)) {
                throw InstallPipelineException(InstallFailureCode.STORAGE, "Unable to finalize synthesized APK")
            }
        } finally {
            synthesized.delete()
        }
        patchTarget.delete()
    }

    private suspend fun isStagedComplete(target: File, size: Long, checksum: String): Boolean {
        if (size <= 0L || !target.isFile || target.length() != size) return false
        val digest = checksum.takeIf { it.isNotBlank() }?.let(::messageDigest) ?: return true
        streamThroughDigest(target, digest)
        return digestMatches(digest, checksum)
    }

    private suspend fun verifySynthesized(file: File, artifact: InstallArtifact) {
        if (artifact.size > 0L && file.length() != artifact.size) {
            throw InstallPipelineException(
                InstallFailureCode.INTEGRITY,
                "Incomplete artifact ${artifact.name}: ${file.length()}/${artifact.size}",
            )
        }
        val digest = artifact.checksum.takeIf { it.isNotBlank() }?.let(::messageDigest) ?: return
        streamThroughDigest(file, digest)
        if (!digestMatches(digest, artifact.checksum)) {
            throw InstallPipelineException(
                InstallFailureCode.INTEGRITY,
                "Checksum mismatch for ${artifact.name}",
            )
        }
    }

    private suspend fun streamThroughDigest(file: File, digest: MessageDigest) {
        try {
            file.inputStream().use { input ->
                val buffer = ByteArray(IO_BUFFER_SIZE)
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
        } catch (error: IOException) {
            throw InstallPipelineException(
                InstallFailureCode.STORAGE,
                error.message ?: "Unable to read staged artifact",
                error,
            )
        }
    }

    private suspend fun copyLocal(
        source: InstallSource.Local,
        outputs: List<OutputStream>,
        onBytes: suspend (Long) -> Unit,
    ) = try {
        packageStore.openInput(source.uri).use { input ->
            val buffer = ByteArray(IO_BUFFER_SIZE)
            while (true) {
                coroutineContext.ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                outputs.forEach { it.write(buffer, 0, read) }
                onBytes(read.toLong())
            }
        }
    } catch (error: IOException) {
        throw InstallPipelineException(
            InstallFailureCode.STORAGE,
            error.message ?: "Unable to read saved package",
            error,
        )
    }

    private suspend fun copyFile(
        file: File,
        outputs: List<OutputStream>,
        onBytes: suspend (Long) -> Unit,
    ) = try {
        file.inputStream().use { input ->
            val buffer = ByteArray(IO_BUFFER_SIZE)
            while (true) {
                coroutineContext.ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                outputs.forEach { it.write(buffer, 0, read) }
                onBytes(read.toLong())
            }
        }
    } catch (error: IOException) {
        throw InstallPipelineException(
            InstallFailureCode.STORAGE,
            error.message ?: "Unable to stream staged artifact",
            error,
        )
    }

    private fun digestMatches(digest: MessageDigest, checksum: String): Boolean =
        digest.digest().joinToString("") { byte -> "%02x".format(byte) } == checksum.trim().lowercase()

    private fun messageDigest(checksum: String): MessageDigest = MessageDigest.getInstance(
        when (checksum.trim().length) {
            64 -> "SHA-256"
            40 -> "SHA-1"
            else -> "MD5"
        }
    )

    private companion object {
        const val IO_BUFFER_SIZE = 256 * 1024
        const val PROGRESS_REPORT_STEP_BYTES = 256L * 1024L
        const val PARALLEL_MIN_SIZE_BYTES = 10L * 1024L * 1024L
        const val PARALLEL_CONNECTIONS = 4
        const val MAX_REDIRECTS = 10
        val REDIRECT_STATUS_CODES = setOf(301, 302, 303, 307, 308)
    }
}
