package com.taocrypt.micmask

import kotlin.math.sqrt

/**
 * No. 49 (B13): coseno medio por frames, único para la validación NPU
 * (MtkHubert, MtkRmvpe, QnnHubStatic, QnnRmvpe). Las cuatro copias decidían
 * si un modelo compilado para NPU se acepta comparando contra CPU; una
 * divergencia en el epsilon o en el divisor cambiaba el umbral de una vía.
 * Fórmula conservada tal cual: media por frame de ab/sqrt(aa*bb+1e-30),
 * divisor maxOf(frames, 1).
 *
 * No se fusionan SpeakerFbank.cosine ni VoiceAnalysis.cosine: son vectores
 * únicos con guardas distintas a propósito (denominador < 1e-12 devuelve 0
 * frente a norma <= 0, y solo el de análisis recorta a [-1, 1]); unificarlas
 * cambiaría puntuaciones de hablante cerca de cero.
 */
object Cosine {
    /** [a] y [b] planos [frames*dim]; el llamante fija [frames] como antes. */
    fun meanFramed(a: FloatArray, b: FloatArray, dim: Int, frames: Int): Double {
        var sum = 0.0
        for (i in 0 until frames) {
            var ab = 0.0; var aa = 0.0; var bb = 0.0
            for (j in 0 until dim) {
                val x = a[i * dim + j].toDouble(); val y = b[i * dim + j].toDouble()
                ab += x * y; aa += x * x; bb += y * y
            }
            sum += ab / sqrt(aa * bb + 1e-30)
        }
        return sum / maxOf(frames, 1)
    }

    /** Variante con [b] por filas (salida ORT [frames][dim] de QnnHubStatic). */
    fun meanFramedRows(a: FloatArray, b: Array<FloatArray>, dim: Int, frames: Int): Double {
        var sum = 0.0
        for (i in 0 until frames) {
            var ab = 0.0; var aa = 0.0; var bb = 0.0
            for (j in 0 until dim) {
                val x = a[i * dim + j].toDouble(); val y = b[i][j].toDouble()
                ab += x * y; aa += x * x; bb += y * y
            }
            sum += ab / sqrt(aa * bb + 1e-30)
        }
        return sum / maxOf(frames, 1)
    }
}
