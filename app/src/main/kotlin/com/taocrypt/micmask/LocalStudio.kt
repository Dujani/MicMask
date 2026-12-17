package com.taocrypt.micmask

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Local sólido (fase 5): lógica pura, sin Android ni tr(), probada en JVM.
 * Grabadora guiada (análisis de tomas), perfiles autorizados, presets por
 * juego/app, calibración de tono y línea UI-MEDICION de rendimiento.
 * Nada aquí inventa cifras: todo sale de las muestras o de valores medidos
 * que le pasa la UI; lo no medido se representa con null («sin medir»).
 */
object LocalStudio {

    /** Guion de lectura en español para la grabadora guiada (claves i18n). */
    val SCRIPT_KEYS = listOf(
        "稿子一",
        "稿子二",
        "稿子三",
        "稿子四",
        "稿子五",
    )

    data class TakeAnalysis(
        val seconds: Float,
        val rmsDb: Float,
        val peakDb: Float,
        /** fracción de muestras saturadas (|x| >= 0.985) */
        val clippedRatio: Float,
        /** ruido de fondo estimado: percentil bajo de energía por ventana, dBFS */
        val noiseDb: Float,
        /** relación señal/ruido aproximada, dB */
        val snrDb: Float,
        /** fracción de ventanas con voz (sobre ruido + 10 dB) */
        val voicedRatio: Float,
        /** recorte de silencios inicial/final en muestras */
        val trimStart: Int,
        val trimEnd: Int,
        /** 0..100, mayor = mejor toma para extraer huella */
        val score: Int,
    )

    private fun db(v: Float): Float = if (v <= 1e-7f) -120f else (20.0 * log10(v.toDouble())).toFloat()

    /**
     * Analiza una toma mono. Ventanas de 20 ms: ruido = percentil 10 de RMS,
     * voz = ventanas sobre ruido+10 dB. Recorte: primera/última ventana con voz
     * con 100 ms de margen. Puntuación penaliza saturación, ruido y poca voz.
     */
    fun analyze(x: FloatArray, sampleRate: Int): TakeAnalysis {
        require(sampleRate > 0)
        if (x.isEmpty()) return TakeAnalysis(0f, -120f, -120f, 0f, -120f, 0f, 0f, 0, 0, 0)
        var peak = 0f; var sum2 = 0.0; var clipped = 0
        for (v in x) {
            val a = abs(v); if (a > peak) peak = a
            sum2 += v.toDouble() * v
            if (a >= 0.985f) clipped++
        }
        val rms = sqrt(sum2 / x.size).toFloat()
        val win = max(1, sampleRate / 50) // 20 ms
        val nWin = max(1, x.size / win)
        val winDb = FloatArray(nWin)
        for (w in 0 until nWin) {
            var s = 0.0; val base = w * win
            for (i in base until min(x.size, base + win)) s += x[i].toDouble() * x[i]
            winDb[w] = db(sqrt(s / win).toFloat())
        }
        val sorted = winDb.sortedArray()
        val noiseDb = sorted[(nWin * 0.10f).toInt().coerceIn(0, nWin - 1)]
        val voiceThresh = max(noiseDb + 10f, -55f)
        var voiced = 0; var first = -1; var last = -1
        for (w in 0 until nWin) if (winDb[w] >= voiceThresh) {
            voiced++; if (first < 0) first = w; last = w
        }
        val margin = sampleRate / 10 // 100 ms
        val trimStart = if (first < 0) 0 else max(0, first * win - margin)
        val trimEnd = if (last < 0) x.size else min(x.size, (last + 1) * win + margin)
        val voicedRatio = voiced.toFloat() / nWin
        val snr = db(rms) - noiseDb
        val clippedRatio = clipped.toFloat() / x.size
        var score = 100f
        score -= min(60f, clippedRatio * 4000f)              // saturación: lo peor
        if (snr < 25f) score -= (25f - snr) * 1.6f           // ruido de fondo
        if (voicedRatio < 0.5f) score -= (0.5f - voicedRatio) * 60f
        val secs = x.size.toFloat() / sampleRate
        if (secs < 5f) score -= (5f - secs) * 6f             // huella: 5–10 s
        if (peak < 0.05f) score -= 25f                       // demasiado lejos
        return TakeAnalysis(
            seconds = secs, rmsDb = db(rms), peakDb = db(peak),
            clippedRatio = clippedRatio, noiseDb = noiseDb, snrDb = snr,
            voicedRatio = voicedRatio, trimStart = trimStart, trimEnd = trimEnd,
            score = score.roundToInt().coerceIn(0, 100),
        )
    }

    /** Recorta silencios según el análisis; nunca devuelve vacío si había audio. */
    fun trimmed(x: FloatArray, a: TakeAnalysis): FloatArray =
        if (a.trimEnd > a.trimStart && a.trimStart >= 0 && a.trimEnd <= x.size)
            x.copyOfRange(a.trimStart, a.trimEnd) else x

    /** Índice de la mejor toma (mayor puntuación; empate = la más larga). */
    fun bestTake(list: List<TakeAnalysis>): Int {
        var best = -1
        for (i in list.indices) {
            if (best < 0 || list[i].score > list[best].score ||
                (list[i].score == list[best].score && list[i].seconds > list[best].seconds)) best = i
        }
        return best
    }

    // ---- Perfiles de voz autorizados -------------------------------------
    /** Perfil: nombre, voz asociada y consentimiento explícito registrado. */
    data class VoiceProfile(val name: String, val voice: String, val consented: Boolean, val createdMs: Long)

    fun encodeProfiles(list: List<VoiceProfile>): String =
        list.joinToString("\n") { listOf(esc(it.name), esc(it.voice), if (it.consented) "1" else "0", it.createdMs.toString()).joinToString("\t") }

    fun decodeProfiles(s: String?): List<VoiceProfile> {
        if (s.isNullOrBlank()) return emptyList()
        return s.lines().mapNotNull { line ->
            val p = line.split("\t"); if (p.size < 4) return@mapNotNull null
            VoiceProfile(unesc(p[0]), unesc(p[1]), p[2] == "1", p[3].toLongOrNull() ?: 0L)
        }
    }

    // ---- Presets por juego/app -------------------------------------------
    /**
     * Preset universal por NOMBRE DE PAQUETE exacto (corrección Dujani
     * 2026-12-16): [app] es el paquete (ej. com.whatsapp), válido para
     * cualquier juego, app o red social con mayor precisión que el nombre
     * visible; [label] es el nombre visible opcional para mostrarlo.
     */
    data class AppPreset(
        val app: String, val voice: String,
        val semis: Float, val index: Float, val protect: Float,
        val label: String = "",
    ) {
        fun sane() = copy(
            semis = fin(semis, 0f).coerceIn(-24f, 24f),
            index = fin(index, 0.3f).coerceIn(0f, 1f),
            protect = fin(protect, 0.33f).coerceIn(0f, 0.5f),
        )
    }

    fun encodeAppPresets(list: List<AppPreset>): String =
        list.joinToString("\n") {
            listOf(esc(it.app), esc(it.voice), it.semis.toString(), it.index.toString(), it.protect.toString(), esc(it.label)).joinToString("\t")
        }

    fun decodeAppPresets(s: String?): List<AppPreset> {
        if (s.isNullOrBlank()) return emptyList()
        return s.lines().mapNotNull { line ->
            val p = line.split("\t"); if (p.size < 5) return@mapNotNull null
            AppPreset(unesc(p[0]), unesc(p[1]), p[2].toFloatOrNull() ?: 0f,
                p[3].toFloatOrNull() ?: 0.3f, p[4].toFloatOrNull() ?: 0.33f,
                if (p.size > 5) unesc(p[5]) else "").sane()
        }
    }

    /** Atajos con su paquete real verificado (2026-12-16): rellenan el paquete exacto. */
    val SUGGESTED_PACKAGES = listOf(
        "COD Mobile" to "com.activision.callofduty.shooter",
        "WhatsApp" to "com.whatsapp",
        "Discord" to "com.discord",
        "Telegram" to "org.telegram.messenger",
    )

    private val PACKAGE_RE = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    /** Nombre de paquete Android válido: segmentos con punto, ej. com.whatsapp. */
    fun isPackageName(s: String): Boolean {
        val t = s.trim()
        return t.length in 3..255 && PACKAGE_RE.matches(t)
    }

    /** Normaliza un paquete escrito a mano (espacios fuera); null si no es válido. */
    fun normalizePackage(s: String): String? = s.trim().takeIf { isPackageName(it) }

    // ---- Calibración de tono ---------------------------------------------
    /**
     * Semitonos sugeridos para acercar tu tono medio al de la voz objetivo.
     * null si falta alguna medición (no se inventa). Limitado a ±12.
     */
    fun suggestSemis(myF0Hz: Float?, targetF0Hz: Float?): Float? {
        if (myF0Hz == null || targetF0Hz == null || myF0Hz <= 20f || targetF0Hz <= 20f) return null
        val semis = (12.0 * log10((targetF0Hz / myF0Hz).toDouble()) / log10(2.0)).toFloat()
        return semis.coerceIn(-12f, 12f)
    }

    /**
     * F0 medio por autocorrelación simple sobre ventanas con voz (60–400 Hz).
     * null si no hay voz suficiente: la UI muestra «sin medir».
     */
    fun estimateF0(x: FloatArray, sampleRate: Int): Float? {
        if (x.size < sampleRate / 2 || sampleRate <= 0) return null
        val win = sampleRate / 4 // 250 ms
        val minLag = sampleRate / 400; val maxLag = sampleRate / 60
        val found = ArrayList<Float>()
        var base = 0
        while (base + win <= x.size && found.size < 12) {
            var energy = 0.0
            for (i in base until base + win) energy += x[i].toDouble() * x[i]
            if (sqrt(energy / win) > 0.02) {
                var bestLag = -1; var bestCorr = 0.0
                for (lag in minLag..maxLag) {
                    var c = 0.0
                    for (i in base until base + win - lag) c += x[i].toDouble() * x[i + lag]
                    val norm = c / energy
                    if (norm > bestCorr) { bestCorr = norm; bestLag = lag }
                }
                if (bestLag > 0 && bestCorr > 0.5) found.add(sampleRate.toFloat() / bestLag)
            }
            base += win
        }
        if (found.size < 2) return null
        found.sort()
        return found[found.size / 2]
    }

    // ---- Rendimiento ------------------------------------------------------
    data class Perf(
        val latencyMs: Long? = null,      // null = sin medir
        val memUsedMb: Long? = null,
        val memTotalMb: Long? = null,
        val batteryTempC: Float? = null,  // null = sin medir
        val engine: String = "",
        val npu: Boolean? = null,
        val shizuku: Boolean? = null,
        val live: Boolean = false,
    )

    /** Línea de registro UI-MEDICION para ADB, sin datos personales. */
    fun medicionLine(p: Perf): String = buildString {
        append("UI-MEDICION")
        append(" motor=").append(p.engine.ifBlank { "sin-motor" })
        append(" npu=").append(p.npu?.toString() ?: "sin-medir")
        append(" shizuku=").append(p.shizuku?.toString() ?: "sin-medir")
        append(" vivo=").append(p.live)
        append(" latencia_ms=").append(p.latencyMs?.toString() ?: "sin-medir")
        append(" memoria_mb=").append(p.memUsedMb?.toString() ?: "sin-medir")
        append(" temp_c=").append(p.batteryTempC?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "sin-medir")
    }

    private fun fin(v: Float, d: Float) = if (v.isNaN() || v.isInfinite()) d else v
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ")
    private fun unesc(s: String) = s.replace("\\\\", "\\")
}
