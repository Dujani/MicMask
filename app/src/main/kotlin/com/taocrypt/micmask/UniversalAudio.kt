package com.taocrypt.micmask

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

/** Entrada universal local (fase 15): audio o vídeo; Android decodifica, nada se sube. Puro JVM. */
object UniversalAudio {
    /** SAF: audio y vídeo, más contenedores que Android a veces marca genéricos (MKV/Opus/AMR). */
    val PICKER_MIME_TYPES = arrayOf(
        "audio/*", "video/*", "application/ogg", "application/x-matroska",
        "application/octet-stream",
    )

    fun codecLabel(mime: String): String = when (mime.lowercase()) {
        "audio/mpeg" -> "MP3"; "audio/mp4a-latm", "audio/mp4" -> "AAC/M4A"
        "audio/flac" -> "FLAC"; "audio/vorbis" -> "OGG Vorbis"; "audio/opus" -> "Opus"
        "audio/amr" -> "AMR"; "audio/amr-wb" -> "AMR-WB"; "audio/x-ms-wma" -> "WMA"
        "audio/raw", "audio/x-wav", "audio/wav" -> "WAV/PCM"; "audio/ac3" -> "AC-3"
        "audio/eac3" -> "E-AC-3"; "audio/alac" -> "ALAC"
        else -> mime.substringAfter('/', mime).uppercase()
    }

    class Segment(val start: Int, val end: Int, val voicedMs: Int)

    /**
     * Mejor tramo limpio de 5–30 s dentro de lo decodificado: ventana deslizante (paso 1 s)
     * que premia voz presente y nivel útil y penaliza silencio y saturación. Si dura
     * menos de 30 s se devuelve entero. No inventa audio: solo recorta.
     */
    fun bestSegment(x: FloatArray, sampleRate: Int, maxSec: Int = 30): Segment {
        if (x.isEmpty() || sampleRate <= 0) return Segment(0, 0, 0)
        val frame = max(1, sampleRate / 50) // 20 ms
        val frames = x.size / frame
        if (frames == 0) return Segment(0, x.size, 0)
        val db = FloatArray(frames); val clip = FloatArray(frames)
        var top = -120f
        for (f in 0 until frames) {
            var e = 0.0; var c = 0
            for (i in f * frame until (f + 1) * frame) {
                val v = x[i]; e += v.toDouble() * v; if (abs(v) >= 0.999f) c++
            }
            db[f] = (10 * log10(e / frame + 1e-12)).toFloat()
            clip[f] = c.toFloat() / frame
            if (db[f] > top) top = db[f]
        }
        val th = max(top - 35f, -55f)
        fun voiced(a: Int, b: Int) = (a until b).count { db[it] > th } * 20
        val win = min(frames, maxSec * 50)
        if (win >= frames) return Segment(0, x.size, voiced(0, frames))
        // Prefijos para puntuar cada ventana en O(1)
        val pv = DoubleArray(frames + 1); val pe = DoubleArray(frames + 1); val pc = DoubleArray(frames + 1)
        for (f in 0 until frames) {
            pv[f + 1] = pv[f] + if (db[f] > th) 1.0 else 0.0
            pe[f + 1] = pe[f] + min(db[f], -6f).toDouble()
            pc[f + 1] = pc[f] + clip[f]
        }
        var bestStart = 0; var bestScore = Double.NEGATIVE_INFINITY
        var s = 0
        while (s + win <= frames) {
            val v = (pv[s + win] - pv[s]) / win
            val level = (pe[s + win] - pe[s]) / win // -55..-6 aprox
            val sat = (pc[s + win] - pc[s]) / win
            val score = v * 100 + level - sat * 200
            if (score > bestScore) { bestScore = score; bestStart = s }
            s += 50
        }
        val a = bestStart * frame; val b = min(x.size, (bestStart + win) * frame)
        return Segment(a, b, voiced(bestStart, bestStart + win))
    }
}
