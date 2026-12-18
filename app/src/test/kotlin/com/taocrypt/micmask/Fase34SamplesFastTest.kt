package com.taocrypt.micmask

import com.taocrypt.micmask.samples.VoiceSamples
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** No. 34: samples rápidos sin bajar calidad (análisis 4x, no 36x). */
class Fase34SamplesFastTest {
    @Test fun analisisUnaVezPorReferencia() {
        // 36 tonos comparten 4 referencias: HuBERT+índice+RMVPE se hacen 4 veces.
        assertEquals(4, VoiceSamples.analysisGroups(VoiceSamples.KEYS))
        assertEquals(36, VoiceSamples.KEYS.size)
    }
    @Test fun tonoCeroPrimeroEnCadaGrupo() {
        val order = VoiceSamples.generationOrder(VoiceSamples.KEYS)
        assertEquals(listOf(0, -4, 4, -8, 8, -12, 12, -16, 16),
            order.take(9).map { it.pitch })
        assertEquals(VoiceSamples.KEYS.toSet(), order.toSet())
    }
    @Test fun etaDesdeRitmoReal() {
        assertNull(VoiceSamples.etaMs(60_000, 0, 27))
        // 9 en 60 s -> 27 restantes = 180 s (ritmo medido, no inventado)
        org.junit.Assert.assertTrue(VoiceSamples.etaMs(60_000, 9, 27) == 180_000L)
        assertNull(VoiceSamples.etaMs(60_000, 9, 0))
    }
    @Test fun reanudarSoloFaltantes() {
        val done = VoiceSamples.KEYS.take(9)
        val missing = VoiceSamples.KEYS - done.toSet()
        assertEquals(27, missing.size)
        assertEquals(3, VoiceSamples.analysisGroups(missing))
    }
}
