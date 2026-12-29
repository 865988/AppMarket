package top.app.market.data.install.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

internal class InstallHttpClient {
    val client = HttpClient(OkHttp) {
        expectSuccess = false
        followRedirects = false
        engine {
            config {
                followRedirects(false)
                followSslRedirects(false)
                connectTimeout(8, TimeUnit.SECONDS)
                readTimeout(30, TimeUnit.SECONDS)
                writeTimeout(30, TimeUnit.SECONDS)
                connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
                dispatcher(
                    Dispatcher().apply {
                        maxRequests = 16
                        maxRequestsPerHost = 8
                    },
                )
            }
        }
        install(HttpTimeout) {
            requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
            connectTimeoutMillis = 8_000L
            socketTimeoutMillis = 30_000L
        }
        install(HttpRequestRetry) {
            retryOnServerErrors(maxRetries = 1)
            retryOnExceptionIf(maxRetries = 1) { _, cause ->
                !isUnreachableHostError(cause)
            }
            exponentialDelay(base = 2.0, maxDelayMs = 2_000)
        }
    }

    companion object {
        internal fun isUnreachableHostError(error: Throwable?): Boolean {
            var current = error
            var depth = 0
            while (current != null && depth < 8) {
                if (current is ConnectTimeoutException ||
                    current is SocketTimeoutException ||
                    current is ConnectException ||
                    current is UnknownHostException ||
                    current is NoRouteToHostException
                ) {
                    return true
                }
                current = current.cause
                depth++
            }
            return false
        }
    }
}
