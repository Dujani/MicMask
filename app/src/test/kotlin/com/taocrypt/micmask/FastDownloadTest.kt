package com.taocrypt.micmask

import com.sun.net.httpserver.HttpServer
import com.taocrypt.micmask.repo.FastDownload
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.random.Random

/** No. 57: motor común de descarga rápida, con servidor local real. */
class FastDownloadTest {

    @Test fun segmentCountsAndRanges() {
        assertEquals(1, FastDownload.segmentsFor(1024))
        assertEquals(4, FastDownload.segmentsFor(16L * 1024 * 1024))
        assertEquals(4, FastDownload.segmentsFor(120L * 1024 * 1024))
        val rs = FastDownload.ranges(1000, 4)
        assertEquals(0L, rs.first().first)
        assertEquals(999L, rs.last().last)
        for (i in 1 until rs.size) assertEquals(rs[i - 1].last + 1, rs[i].first)
        assertEquals(1000L, rs.sumOf { it.last - it.first + 1 })
    }

    @Test fun slowSourceDecision() {
        // Gracia inicial: no se juzga.
        assertFalse(FastDownload.shouldSwitchSource(true, 1000, 100_000, 100_000_000))
        // Sostenido bajo umbral con mucho por bajar y alternativa: cambiar.
        assertTrue(FastDownload.shouldSwitchSource(true, 30_000, 100L * 1024, 100_000_000))
        // Arranque lento (TLS/redirección): a los 10 s aún no se abandona.
        assertFalse(FastDownload.shouldSwitchSource(true, 10_000, 100L * 1024, 100_000_000))
        // Última fuente: nunca se corta por lenta.
        assertFalse(FastDownload.shouldSwitchSource(false, 30_000, 100_000, 100_000_000))
        // Ya casi termina: no merece cambiar.
        assertFalse(FastDownload.shouldSwitchSource(true, 30_000, 100_000, 1_000_000))
        // Rinde bien: se queda.
        assertFalse(FastDownload.shouldSwitchSource(true, 30_000, 2_000_000, 100_000_000))
    }

    private fun serve(data: ByteArray, honorRange: Boolean = true): Pair<HttpServer, String> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/f") { ex ->
            val range = ex.requestHeaders.getFirst("Range")
            if (honorRange && range != null) {
                val m = Regex("""bytes=(\d+)-(\d*)""").matchEntire(range.trim())!!
                val start = m.groupValues[1].toLong()
                val end = m.groupValues[2].toLongOrNull() ?: (data.size - 1L)
                val body = data.copyOfRange(start.toInt(), (end + 1).toInt())
                ex.responseHeaders.add("Content-Range", "bytes $start-$end/${data.size}")
                ex.sendResponseHeaders(206, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            } else {
                ex.sendResponseHeaders(200, data.size.toLong())
                ex.responseBody.use { it.write(data) }
            }
        }
        server.start()
        return server to "http://127.0.0.1:${server.address.port}/f"
    }

    @Test fun segmentedDownloadAssemblesExactBytes() {
        val data = Random(57).nextBytes(16 * 1024 * 1024 + 12345)
        val (server, url) = serve(data)
        val dir = Files.createTempDirectory("fastdl").toFile()
        try {
            val part = File(dir, "x.apk.part")
            var last = 0L
            FastDownload.download(url, part, data.size.toLong()) { last = maxOf(last, it) }
            assertArrayEquals(data, part.readBytes())
            assertEquals(data.size.toLong(), last)
            assertTrue(dir.listFiles()!!.none { it.name.contains(".seg") })
        } finally { server.stop(0); dir.deleteRecursively() }
    }

    @Test fun segmentedResumeKeepsDownloadedRanges() {
        val data = Random(58).nextBytes(16 * 1024 * 1024)
        val (server, url) = serve(data)
        val dir = Files.createTempDirectory("fastdl").toFile()
        try {
            val part = File(dir, "x.apk.part")
            // Tramo 0 ya bajado entero y tramo 1 a medias, como tras un corte.
            val ranges = FastDownload.ranges(data.size.toLong(), FastDownload.segmentsFor(data.size.toLong()))
            File(dir, "x.apk.part.seg0").writeBytes(
                data.copyOfRange(ranges[0].first.toInt(), (ranges[0].last + 1).toInt()))
            File(dir, "x.apk.part.seg1").writeBytes(
                data.copyOfRange(ranges[1].first.toInt(), ranges[1].first.toInt() + 100_000))
            FastDownload.download(url, part, data.size.toLong())
            assertArrayEquals(data, part.readBytes())
        } finally { server.stop(0); dir.deleteRecursively() }
    }

    @Test fun rangeIgnoredFallsBackToSequential() {
        val data = Random(59).nextBytes(16 * 1024 * 1024 + 7)
        val (server, url) = serve(data, honorRange = false)
        val dir = Files.createTempDirectory("fastdl").toFile()
        try {
            val part = File(dir, "x.apk.part")
            FastDownload.download(url, part, data.size.toLong())
            assertArrayEquals(data, part.readBytes())
        } finally { server.stop(0); dir.deleteRecursively() }
    }
}
