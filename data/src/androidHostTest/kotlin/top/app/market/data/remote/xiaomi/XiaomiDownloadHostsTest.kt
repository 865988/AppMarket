package top.app.market.data.remote.xiaomi

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class XiaomiDownloadHostsTest {

    @Test
    fun `extracts primary and backup CDN hosts in order without duplicates`() {
        val json = Json.parseToJsonElement(
            """
            {
              "hosts": [
                "https://pfga016.market.xiaomi.com/download/",
                "https://fgb0.market.xiaomi.com/download/",
                "https://pfga016.market.xiaomi.com/download/",
                ""
              ],
              "host": "https://f3.market.xiaomi.com/download/"
            }
            """.trimIndent(),
        ).jsonObject

        val hosts = resolveXiaomiDownloadHosts(json)
        assertEquals(
            listOf(
                "https://pfga016.market.xiaomi.com/download/",
                "https://fgb0.market.xiaomi.com/download/",
                "https://f3.market.xiaomi.com/download/",
            ),
            hosts,
        )

        val urls = resolveXiaomiDownloadUrls(hosts, "AppStore/abc123/base.apk")
        assertEquals(
            listOf(
                "https://pfga016.market.xiaomi.com/download/AppStore/abc123/base.apk",
                "https://fgb0.market.xiaomi.com/download/AppStore/abc123/base.apk",
                "https://f3.market.xiaomi.com/download/AppStore/abc123/base.apk",
            ),
            urls,
        )
    }

    @Test
    fun `keeps single URL when apk path is already absolute`() {
        val hosts = listOf(
            "https://pfga016.market.xiaomi.com/download/",
            "https://fgb0.market.xiaomi.com/download/",
        )
        val urls = resolveXiaomiDownloadUrls(hosts, "https://cdn.example.com/app.apk")
        assertEquals(listOf("https://cdn.example.com/app.apk"), urls)
    }

    @Test
    fun `falls back to default Xiaomi host when response omits hosts`() {
        val json = Json.parseToJsonElement("{}").jsonObject
        assertEquals(
            listOf("https://fgb0.market.xiaomi.com/download/"),
            resolveXiaomiDownloadHosts(json),
        )
    }
}
