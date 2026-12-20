package top.app.market.domain.util

/**
 * Normalizes remote image URLs so cleartext `http://` and protocol-relative `//` URLs
 * are upgraded to `https://` (Android blocks cleartext HTTP traffic by default).
 */
fun normalizeHttpsImageUrl(url: String): String {
    val trimmed = url.trim()
    return when {
        trimmed.isEmpty() -> ""
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.startsWith("http://", ignoreCase = true) -> "https://${trimmed.substring(7)}"
        else -> trimmed
    }
}
