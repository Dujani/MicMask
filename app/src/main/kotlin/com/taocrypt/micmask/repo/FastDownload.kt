package com.taocrypt.micmask.repo

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * No. 57: motor común de descarga rápida para actualización, voces y modelos.
 *
 * - Archivo grande con tamaño conocido: se parte en tramos y bajan EN
 *   PARALELO con `Range` (cada tramo en su `<part>.segN`, reanudable: al
 *   reintentar se pide desde lo ya bajado de ese tramo y se valida
 *   `Content-Range`). Al completar se concatenan en orden sobre el `.part`.
 * - Si el servidor ignora el Range (200 en un tramo que no empieza en 0),
 *   se cae a una sola conexión secuencial reanudable, nunca se concatena
 *   encima de bytes que no corresponden.
 * - Fuente lenta: si tras la gracia inicial la velocidad sostenida queda
 *   bajo el umbral y quedan fuentes alternativas ([abortIfSlow]), se corta
 *   con [SlowSourceException] conservando lo bajado para que la siguiente
 *   fuente reanude desde ahí. La última fuente nunca se corta por lenta.
 * - Buffers grandes (256 KB) y progreso real por bytes en disco.
 *
 * Sin Android: pruebas JVM en FastDownloadTest con servidor local.
 */
object FastDownload {

    /** Umbral de fuente lenta: por debajo, con alternativa, se cambia. */
    const val SLOW_BPS = 128L * 1024
    /** Gracia antes de juzgar la velocidad (conexión, TLS, arranque). */
    const val SLOW_GRACE_MS = 20_000L
    /** Ventana de medición de velocidad sostenida. */
    const val SLOW_WINDOW_MS = 4_000L
    /** Sin bytes este tiempo: conexión colgada, se corta y reintenta. */
    const val STALL_MS = 15_000L
    /** Desde este tamaño merece tramos en paralelo. */
    const val SEGMENT_MIN_BYTES = 8L * 1024 * 1024

    class SlowSourceException(val bps: Long) :
        IOException("Fuente lenta: ${bps / 1024} KB/s sostenidos; se cambia de fuente")

    /** Tramos según tamaño: 1 si pequeño/desconocido, 4–8 si grande. */
    fun segmentsFor(size: Long): Int = when {
        size < SEGMENT_MIN_BYTES -> 1
        else -> 4
    }

    /** [start, end] inclusivos de cada tramo; cubren [0, size) sin huecos. */
    fun ranges(size: Long, segments: Int): List<LongRange> {
        if (size <= 0 || segments <= 1) return listOf(0L until size.coerceAtLeast(0L))
        val step = (size + segments - 1) / segments
        return (0 until segments).mapNotNull { i ->
            val s = i * step
            if (s >= size) null else s until minOf(size, s + step)
        }
    }

    /** ¿La velocidad sostenida manda cambiar de fuente? Decisión pura. */
    fun shouldSwitchSource(
        abortIfSlow: Boolean, elapsedMs: Long, windowBps: Long,
        remainingBytes: Long, thresholdBps: Long = SLOW_BPS,
    ): Boolean = abortIfSlow && elapsedMs >= SLOW_GRACE_MS &&
        remainingBytes > SEGMENT_MIN_BYTES && windowBps in 0 until thresholdBps

    /** URL de asset de la API de GitHub: sin `Accept:
     *  application/octet-stream` devuelve el JSON del asset, no el archivo
     *  (causa No. 61: Range sobre 653 bytes de JSON en la es.60). */
    fun isGithubApiAssetUrl(url: String): Boolean =
        Regex("""^https://api\.github\.com/repos/[^/]+/[^/]+/releases/assets/\d+""").containsMatchIn(url)

    fun acceptFor(url: String): String =
        if (isGithubApiAssetUrl(url)) "application/octet-stream" else "*/*"

    /** Error HTTP completo: código, tipo, Content-Range, URL y cuerpo
     *  (hasta 256 KB; si el cuerpo es mayor se declara el corte). Nunca un
     *  «HTTP 403» a secas ni un Content-Range sin contexto. */
    fun httpError(c: HttpURLConnection, url: String, what: String): IOException {
        val code = runCatching { c.responseCode }.getOrDefault(-1)
        val body = runCatching {
            val ins = c.errorStream ?: c.inputStream
            val buf = ByteArray(256 * 1024); var n = 0
            ins.use { while (n < buf.size) { val r = it.read(buf, n, buf.size - n); if (r < 0) break; n += r } }
            String(buf, 0, n, Charsets.UTF_8) +
                if (n == buf.size) "\n(cuerpo cortado a 256 KB en el error)" else ""
        }.getOrDefault("")
        return IOException(buildString {
            append(what).append(": HTTP ").append(code)
            c.contentType?.let { append(" (").append(it).append(')') }
            c.getHeaderField("Content-Range")?.let { append("\nContent-Range: ").append(it) }
            append('\n').append(url)
            if (body.isNotBlank()) append('\n').append(body.trim())
        })
    }

    private fun rejectNonFile(c: HttpURLConnection, url: String) {
        val ct = c.contentType.orEmpty()
        if (ct.startsWith("text/html") || ct.startsWith("application/json"))
            throw httpError(c, url,
                "Respuesta HTML/JSON en vez del archivo (en la API de assets de GitHub falta Accept: application/octet-stream)")
    }

    /**
     * Abridor por defecto: sigue redirecciones a mano conservando el Range
     * (GitHub/HF redirigen a su CDN; el Range debe llegar al destino final)
     * y el Accept correcto en cada salto. readTimeout 15 s: sin bytes ese
     * tiempo la conexión se corta y se reintenta reanudando (sin 0 % colgado).
     */
    fun open(url: String, rangeStart: Long, rangeEnd: Long?, userAgent: String = "MicMask (Android)"): HttpURLConnection {
        var current = url
        repeat(8) {
            val c = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = STALL_MS.toInt()
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", acceptFor(current))
                if (rangeStart > 0 || rangeEnd != null)
                    setRequestProperty("Range", "bytes=$rangeStart-${rangeEnd?.toString().orEmpty()}")
            }
            val code = try { c.responseCode } catch (e: IOException) { c.disconnect(); throw e }
            if (code in 300..399) {
                val loc = c.getHeaderField("Location")
                c.disconnect()
                if (loc.isNullOrBlank()) throw IOException("HTTP $code sin destino")
                current = URL(URL(current), loc).toString()
            } else return c
        }
        throw IOException("Demasiadas redirecciones")
    }

    /**
     * Baja [url] (tamaño [size] conocido > 0) sobre [part] ya completo.
     * Reanuda tramos `.segN` existentes y un `.part` secuencial previo se
     * respeta: si ya hay bytes secuenciales sin tramos, sigue secuencial.
     * [onProgress] recibe bytes totales en disco. Lanza [SlowSourceException]
     * si [abortIfSlow] y la fuente rinde poco; lo bajado queda para reanudar.
     */
    fun download(
        url: String, part: File, size: Long,
        abortIfSlow: Boolean = false,
        isCancelled: () -> Boolean = { Thread.currentThread().isInterrupted },
        opener: (String, Long, Long?) -> HttpURLConnection = { u, s, e -> open(u, s, e) },
        onProgress: (Long) -> Unit = {},
    ) {
        require(size > 0) { "FastDownload necesita tamaño conocido" }
        part.parentFile?.mkdirs()
        val segs = segmentsFor(size)
        val segFiles = (0 until segs).map { File(part.parentFile, part.name + ".seg" + it) }
        val haveSegs = segFiles.any { it.isFile && it.length() > 0 }
        if (segs == 1 || (part.isFile && part.length() > 0 && !haveSegs)) {
            downloadSequential(url, part, size, abortIfSlow, isCancelled, opener, onProgress)
            segFiles.forEach { it.delete() }
            return
        }
        try {
            downloadSegmented(url, part, size, segFiles, abortIfSlow, isCancelled, opener, onProgress)
        } catch (e: RangeIgnoredException) {
            // El servidor no honra Range: una conexión, desde lo que haya en .part.
            segFiles.forEach { it.delete() }
            downloadSequential(url, part, size, abortIfSlow, isCancelled, opener, onProgress)
        }
    }

    private class RangeIgnoredException : IOException("El servidor ignoró el Range")

    private fun downloadSegmented(
        url: String, part: File, size: Long, segFiles: List<File>,
        abortIfSlow: Boolean, isCancelled: () -> Boolean,
        opener: (String, Long, Long?) -> HttpURLConnection,
        onProgress: (Long) -> Unit,
    ) {
        val ranges = ranges(size, segFiles.size)
        val done = AtomicLong(0)
        ranges.forEachIndexed { i, r ->
            val want = r.last - r.first + 1
            val have = if (segFiles[i].isFile) segFiles[i].length() else 0L
            if (have > want) segFiles[i].delete()
            else done.addAndGet(have)
        }
        onProgress(done.get())
        val stop = AtomicBoolean(false)
        val failure = AtomicReference<Throwable?>(null)
        val active = java.util.Collections.synchronizedSet(mutableSetOf<HttpURLConnection>())
        val pool = Executors.newFixedThreadPool(ranges.size)
        val t0 = System.currentTimeMillis()
        val startBytes = done.get()
        // Vigilante de fuente lenta: ventana móvil sobre el total bajado.
        val watcher = Thread {
            var markMs = t0; var markBytes = startBytes
            var lastByteMs = t0; var lastSeen = startBytes; var slowWindows = 0
            while (!stop.get()) {
                Thread.sleep(500)
                val now = System.currentTimeMillis()
                if (done.get() != lastSeen) { lastSeen = done.get(); lastByteMs = now }
                if (now - lastByteMs >= STALL_MS && done.get() < size) {
                    failure.compareAndSet(null, IOException("Sin bytes durante ${STALL_MS / 1000} s; se reintenta reanudando"))
                    stop.set(true)
                    synchronized(active) { active.forEach { runCatching { it.disconnect() } } }
                    break
                }
                if (now - markMs >= SLOW_WINDOW_MS) {
                    val bps = (done.get() - markBytes) * 1000 / (now - markMs).coerceAtLeast(1)
                    slowWindows = if (shouldSwitchSource(abortIfSlow, now - t0, bps, size - done.get())) slowWindows + 1 else 0
                    if (slowWindows >= 2) {
                        failure.compareAndSet(null, SlowSourceException(bps))
                        stop.set(true)
                        synchronized(active) { active.forEach { runCatching { it.disconnect() } } }
                        break
                    }
                    markMs = now; markBytes = done.get()
                }
            }
        }.apply { isDaemon = true; start() }
        try {
            val futures = ranges.mapIndexed { i, r ->
                pool.submit<Unit> {
                    downloadRange(url, segFiles[i], r.first, r.last, size, stop, isCancelled, opener, active) { n ->
                        onProgress(done.addAndGet(n))
                    }
                }
            }
            for (f in futures) {
                try { f.get() } catch (e: Exception) {
                    stop.set(true)
                    val cause = e.cause ?: e
                    if (failure.get() == null) failure.set(cause)
                }
            }
        } finally {
            stop.set(true)
            pool.shutdownNow()
        }
        failure.get()?.let { throw it }
        if (isCancelled()) throw InterruptedException("Descarga cancelada")
        // Concatenar tramos en orden sobre el .part.
        FileOutputStream(part).buffered(1 shl 18).use { out ->
            for ((i, r) in ranges.withIndex()) {
                val want = r.last - r.first + 1
                check(segFiles[i].length() == want) { "Tramo $i incompleto: ${segFiles[i].length()} de $want" }
                segFiles[i].inputStream().buffered(1 shl 18).use { it.copyTo(out, 1 shl 18) }
            }
        }
        segFiles.forEach { it.delete() }
        onProgress(size)
    }

    private fun downloadRange(
        url: String, seg: File, start: Long, end: Long, total: Long,
        stop: AtomicBoolean, isCancelled: () -> Boolean,
        opener: (String, Long, Long?) -> HttpURLConnection,
        active: MutableSet<HttpURLConnection>,
        onBytes: (Long) -> Unit,
    ) {
        var have = if (seg.isFile) seg.length() else 0L
        val want = end - start + 1
        if (have == want) return
        val c = opener(url, start + have, end)
        active += c
        try {
            val code = c.responseCode
            if (code == 200) {
                // 200 con JSON/HTML no es «Range ignorado»: es la respuesta
                // equivocada (p. ej. JSON del asset de la API); error
                // completo y ni un byte al tramo.
                rejectNonFile(c, url)
                throw RangeIgnoredException()
            }
            if (code != 206) throw httpError(c, url, "Al bajar tramo $start-$end")
            rejectNonFile(c, url)
            val cr = ResumableDownload.parseContentRange(c.getHeaderField("Content-Range"))
                ?: throw httpError(c, url, "Content-Range ausente al bajar tramo $start-$end (pedido ${start + have}-$end/$total)")
            if (cr.start != start + have || cr.end != end || (cr.total != null && cr.total != total))
                throw httpError(c, url, "Content-Range no válido (pedido ${start + have}-$end/$total)")
            c.inputStream.buffered(1 shl 18).use { input ->
                FileOutputStream(seg, have > 0).buffered(1 shl 18).use { out ->
                    val buf = ByteArray(1 shl 18)
                    while (have < want) {
                        if (stop.get() || isCancelled()) throw InterruptedException("Descarga detenida")
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), want - have).toInt())
                        if (n < 0) throw IOException("Tramo cortado: $have de $want bytes (tramo $start-$end/$total)\n$url")
                        out.write(buf, 0, n); have += n; onBytes(n.toLong())
                    }
                }
            }
        } finally { active -= c; c.disconnect() }
    }

    private fun downloadSequential(
        url: String, part: File, size: Long,
        abortIfSlow: Boolean, isCancelled: () -> Boolean,
        opener: (String, Long, Long?) -> HttpURLConnection,
        onProgress: (Long) -> Unit,
    ) {
        var have = if (part.isFile) part.length() else 0L
        if (have > size) { part.delete(); have = 0L }
        if (have == size) { onProgress(size); return }
        val c = opener(url, have, null)
        try {
            val code = c.responseCode
            if (code != 200 && code != 206) throw httpError(c, url, "Descarga secuencial")
            rejectNonFile(c, url)
            if (code == 206 && !ResumableDownload.contentRangeOk(c.getHeaderField("Content-Range"), have, size))
                throw httpError(c, url, "Content-Range no válido (pedido desde $have/$size)")
            if (code == 200 && have > 0) { part.delete(); have = 0L }
            onProgress(have)
            val t0 = System.currentTimeMillis()
            var markMs = t0; var markBytes = have
            c.inputStream.buffered(1 shl 18).use { input ->
                FileOutputStream(part, have > 0).buffered(1 shl 18).use { out ->
                    val buf = ByteArray(1 shl 18)
                    while (have < size) {
                        if (isCancelled()) throw InterruptedException("Descarga cancelada")
                        val n = input.read(buf, 0, minOf(buf.size.toLong(), size - have).toInt())
                        if (n < 0) throw IOException("Descarga cortada: $have de $size bytes\n$url")
                        out.write(buf, 0, n); have += n; onProgress(have)
                        val now = System.currentTimeMillis()
                        if (now - markMs >= SLOW_WINDOW_MS) {
                            val bps = (have - markBytes) * 1000 / (now - markMs).coerceAtLeast(1)
                            if (shouldSwitchSource(abortIfSlow, now - t0, bps, size - have))
                                throw SlowSourceException(bps)
                            markMs = now; markBytes = have
                        }
                    }
                }
            }
        } finally { c.disconnect() }
    }
}
