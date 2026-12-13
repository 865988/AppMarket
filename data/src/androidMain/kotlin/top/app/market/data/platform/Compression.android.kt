package top.app.market.data.platform

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val MAX_GUNZIP_BYTES = 32 * 1024 * 1024
private const val GUNZIP_BUFFER_SIZE = 8 * 1024

actual fun gzip(data: ByteArray): ByteArray = ByteArrayOutputStream().use { output ->
    GZIPOutputStream(output).use { it.write(data) }
    output.toByteArray()
}

actual fun gunzip(data: ByteArray): ByteArray =
    GZIPInputStream(ByteArrayInputStream(data)).use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(GUNZIP_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_GUNZIP_BYTES) {
                throw IOException("GZIP payload exceeds maximum allowed size ($MAX_GUNZIP_BYTES bytes)")
            }
            output.write(buffer, 0, read)
        }
        output.toByteArray()
    }
