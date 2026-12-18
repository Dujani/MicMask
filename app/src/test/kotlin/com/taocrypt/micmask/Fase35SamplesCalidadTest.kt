package com.taocrypt.micmask

import com.taocrypt.micmask.samples.VoiceSamples
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/** No. 35: calidad/claridad samples, A/B y caché versionada. */
class Fase35SamplesCalidadTest {
    private fun sine(hz: Double, sec: Double, sr: Int, amp: Double) =
        FloatArray((sec * sr).toInt()) { (amp * sin(2 * PI * hz * it / sr)).toFloat() }

    @Test fun candidatosAbIncluyenUsuarioClaridadYTimbre() {
        val c = VoiceSamples.calibrationCandidates(0.3f, 0.33f, true)
        assertEquals(3, c.size)
        assertTrue(c.all { it.overlapFrames == 5 }) // No.36: crossfade 50 ms LiveRvc
        assertEquals(0.18f, c[1].indexRate, 0.001f)
        assertEquals(0.42f, c[1].protect, 0.001f)
        assertTrue(VoiceSamples.calibrationCandidates(0.3f, 0.33f, false).all { it.indexRate == 0f })
    }
    @Test fun tonosUtilesSinEliminarOpciones() {
        assertEquals(9, VoiceSamples.PITCHES.size)
        assertTrue(VoiceSamples.recommendedPitch(-8)); assertTrue(VoiceSamples.recommendedPitch(8))
        assertFalse(VoiceSamples.recommendedPitch(-16)); assertFalse(VoiceSamples.recommendedPitch(16))
    }
    @Test fun claridadPenalizaDistorsionYRecorte() {
        val ref = VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)
        val clean = sine(220.0, 2.5, 40000, 0.2)
        val clipped = FloatArray(100000) { if (it % 2 == 0) 1f else -1f }
        assertTrue(VoiceSamples.clarityOf(clean, 40000, ref, 16000) >
            VoiceSamples.clarityOf(clipped, 40000, ref, 16000))
        assertTrue(VoiceSamples.qualityOf(clipped, 40000, ref, 16000).score < 2.5f)
    }
    @Test fun normalizacionYlimpiezaSinRecorte() {
        val loud = sine(220.0, 1.0, 16000, 2.0)
        val ref = VoiceSamples.normalizeReference(loud)
        assertTrue(ref.maxOf { kotlin.math.abs(it) } <= 0.801f)
        val out = VoiceSamples.cleanOutput(sine(220.0, 1.0, 40000, 2.0))
        assertTrue(out.maxOf { kotlin.math.abs(it) } <= 0.891f)
        assertEquals(0f, out.first(), 0.001f)
    }
    @Test fun version35MayorQue34() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.35", "2.1.4-alpha.13-es.34"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.34", "2.1.4-alpha.13-es.35"))
    }
}
