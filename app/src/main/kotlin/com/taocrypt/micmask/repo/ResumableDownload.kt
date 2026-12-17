package com.taocrypt.micmask.repo

/**
 * Reglas puras de descarga reanudable (fase 16), sin Android: las usan
 * [ModelRepo.receive], el componente NPU (QnnPack), el actualizador y la
 * descarga de voces. Pruebas JVM en ResumableDownloadTest.
 *
 * Contrato: el parcial `.part` persiste entre intentos y entre aperturas de
 * la app; al reanudar se pide `Range: bytes=<ya bajado>-` y se valida la
 * cabecera `Content-Range` antes de escribir un solo byte. Si el servidor
 * ignora el Range (200 en vez de 206) se reinicia ese segmento desde cero,
 * nunca se concatena encima de lo ya bajado. Los reintentos de red usan
 * backoff exponencial con techo.
 */
object ResumableDownload {

    /** Reintentos tras el primer intento, por segmento/fuente. */
    const val MAX_RETRIES = 5

    /** Backoff exponencial: 1 s, 2 s, 4 s, 8 s, 16 s (techo 30 s). */
    fun backoffMs(retry: Int): Long {
        if (retry <= 0) return 0L
        val shift = (retry - 1).coerceAtMost(5)
        return (1000L shl shift).coerceAtMost(30_000L)
    }

    /** `Content-Range: bytes <start>-<end>/<total|*>` ya parseado. */
    data class ContentRange(val start: Long, val end: Long, val total: Long?)

    private val CR_RE = Regex("""bytes\s+(\d+)-(\d+)/(\d+|\*)""", RegexOption.IGNORE_CASE)

    fun parseContentRange(header: String?): ContentRange? {
        val m = CR_RE.matchEntire(header?.trim().orEmpty()) ?: return null
        val start = m.groupValues[1].toLongOrNull() ?: return null
        val end = m.groupValues[2].toLongOrNull() ?: return null
        val total = m.groupValues[3].toLongOrNull()
        if (end < start) return null
        if (total != null && (total <= end)) return null
        return ContentRange(start, end, total)
    }

    /**
     * ¿La respuesta 206 es exactamente el trozo pedido?
     * [wantStart] = byte desde el que se pidió; [wantTotal] = tamaño fijado
     * del archivo completo si se conoce (>0), o 0 si no consta (partes).
     */
    fun contentRangeOk(header: String?, wantStart: Long, wantTotal: Long): Boolean {
        val cr = parseContentRange(header) ?: return false
        if (cr.start != wantStart) return false
        if (wantTotal > 0 && cr.total != null && cr.total != wantTotal) return false
        if (wantTotal > 0 && cr.end >= wantTotal) return false
        return true
    }

    /** Qué hacer con un parcial ya en disco al empezar/reanudar. */
    enum class ResumePlan { FRESH, RESUME, COMPLETE, DISCARD }

    /**
     * [partBytes] = bytes del `.part`; [total] = tamaño fijado (>0) o 0 si no
     * consta; [metaMatches] = el parcial corresponde a esta misma fuente
     * (misma URL/tamaño/SHA) según su fichero `.part.meta`.
     */
    fun plan(partBytes: Long, total: Long, metaMatches: Boolean): ResumePlan = when {
        partBytes <= 0L -> ResumePlan.FRESH
        !metaMatches -> ResumePlan.DISCARD
        total > 0 && partBytes > total -> ResumePlan.DISCARD
        total > 0 && partBytes == total -> ResumePlan.COMPLETE
        else -> ResumePlan.RESUME
    }

    /** Porcentaje entero 0–100 ya bajado (para «Reanudar desde el X %»). */
    fun percent(done: Long, total: Long): Int =
        if (total <= 0L) 0 else ((done.coerceIn(0L, total) * 100L) / total).toInt()

    /** ¿Merece reintento con backoff? Red caída, timeouts, 408/429/5xx y cortes a mitad. */
    fun retryable(t: Throwable?): Boolean {
        var e = t; var depth = 0
        while (e != null && depth < 6) {
            if (e is InterruptedException) return false
            val m = e.message.orEmpty()
            val code = Regex("""HTTP (\d{3})""").find(m)?.groupValues?.get(1)?.toIntOrNull()
            if (code != null) return code == 408 || code == 429 || code >= 500
            if (DownloadNetRules.isNetwork(e)) return true
            e = e.cause; depth++
        }
        return false
    }
}
