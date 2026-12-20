package top.app.market.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals

class ImageUrlNormalizerTest {
    @Test
    fun upgradesCleartextAndProtocolRelativeUrls() {
        assertEquals("https://cdn.example.com/a.png", normalizeHttpsImageUrl("http://cdn.example.com/a.png"))
        assertEquals("https://cdn.example.com/a.png", normalizeHttpsImageUrl("HTTP://cdn.example.com/a.png"))
        assertEquals("https://cdn.example.com/a.png", normalizeHttpsImageUrl("//cdn.example.com/a.png"))
        assertEquals("https://cdn.example.com/a.png", normalizeHttpsImageUrl("  https://cdn.example.com/a.png  "))
        assertEquals("", normalizeHttpsImageUrl("   "))
    }
}
