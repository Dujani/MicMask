package com.taocrypt.micmask

import kotlin.math.ceil

/**
 * No. 50 frente A: porcentaje, tiempo mm:ss y percentil únicos, con la
 * semántica exacta de cada copia sustituida.
 */
object Percent {
    /**
     * Entero 0–[scale] de [done]/[total] (ResumableDownload.percent y
     * Updater.percent idénticos; ZipImport.percent usa escala 80 y su
     * monotonía queda en el llamante). Sin total conocido, 0.
     */
    fun of(done: Long, total: Long, scale: Int = 100): Int =
        if (total <= 0L) 0 else ((done.coerceIn(0L, total) * scale) / total).toInt()
}

object TimeFmt {
    /** «mm:ss» con ceros, ROOT (QuickRecService, dos copias inline). */
    fun mmSsPadded(seconds: Long): String =
        "%02d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)

    /** «m:ss» redondeando ms al segundo (VoiceSamplesUi.fmtTime, locale por defecto). */
    fun mSsRoundedMs(ms: Int): String {
        val s = (ms.coerceAtLeast(0) + 500) / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }
}

object Percentile {
    /**
     * Nearest-rank sobre [values] sin ordenar (RvcReplayClock.percentile);
     * vacío devuelve [emptyValue] (0 allí; BenchResult de PerfEngine usa
     * -1 y queda para el frente B, dueño de Perf).
     */
    fun nearestRank(values: List<Long>, p: Double, emptyValue: Long = 0L): Long =
        if (values.isEmpty()) emptyValue
        else values.sorted()[(ceil(p * values.size).toInt() - 1).coerceIn(values.indices)]

    /** Índice permille sobre lista YA ordenada (VpSuggest.percentile). */
    fun permilleSorted(sorted: List<Float>, permille: Int): Float {
        require(sorted.isNotEmpty())
        val i = ((sorted.size - 1) * permille.toLong() / 1000).toInt().coerceIn(0, sorted.size - 1)
        return sorted[i]
    }
}
