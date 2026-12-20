package top.app.market.data.platform

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import okhttp3.Dispatcher

/** Android uses the platform TLS stack required by vendor risk control. */
fun createAndroidHttpClient(): HttpClient = HttpClient(OkHttp) {
    installSharedHttp()
}

/** Dedicated HTTP client for Coil image loading with higher per-host concurrency and no API cookie contention. */
fun createAndroidImageHttpClient(): HttpClient = HttpClient(OkHttp) {
    engine {
        config {
            dispatcher(
                Dispatcher().apply {
                    maxRequests = 64
                    maxRequestsPerHost = 16
                }
            )
        }
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 20_000
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 15_000
    }
    install(HttpRequestRetry) {
        retryOnExceptionOrServerErrors(maxRetries = 2)
        exponentialDelay(base = 1.5, maxDelayMs = 2_000)
    }
}
