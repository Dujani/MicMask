package com.taocrypt.micmask

import com.taocrypt.micmask.samples.VoiceSamples
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 24: samples por voz — referencias sintetizadas, calidad medida y caché. */
class Fase24SamplesTest {

    @Test fun pitchesAndKeys() {
        assertEquals(listOf(-16, -12, -8, -4, 0, 4, 8, 12, 16), VoiceSamples.PITCHES)
        assertEquals(36, VoiceSamples.TOTAL)
        assertEquals(36, VoiceSamples.KEYS.distinct().size)
        // Orden canónico: hablado M, hablado F, cantado M, cantado F; tono ascendente.
        assertEquals(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, -16),
            VoiceSamples.KEYS.first())
        assertEquals(VoiceSamples.SampleKey(VoiceSamples.Kind.SINGING, VoiceSamples.Sex.FEMALE, 16),
            VoiceSamples.KEYS.last())
    }

    @Test fun cacheNamesArePerVoiceKindSexPitch() {
        assertEquals("speaking_male_m16.wav",
            VoiceSamples.fileName(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, -16)))
        assertEquals("singing_female_p16.wav",
            VoiceSamples.fileName(VoiceSamples.SampleKey(VoiceSamples.Kind.SINGING, VoiceSamples.Sex.FEMALE, 16)))
        assertEquals("speaking_female_p0.wav",
            VoiceSamples.fileName(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE, 0)))
        assertEquals("mi_voz_1", VoiceSamples.sanitizeVoice("mi voz/1"))
        assertEquals("_", VoiceSamples.sanitizeVoice(".."))
    }

    @Test fun referencesAreRealDeterministicAudio() {
        for (kind in VoiceSamples.Kind.entries) for (sex in VoiceSamples.Sex.entries) {
            val a = VoiceSamples.reference(kind, sex)
            val b = VoiceSamples.reference(kind, sex)
            assertTrue("$kind/$sex duración", a.size in (2 * 16000)..(5 * 16000))
            assertTrue("$kind/$sex determinista", a.contentEquals(b))
            val peak = a.maxOf { abs(it) }
            assertTrue("$kind/$sex pico $peak", peak in 0.5f..0.85f)
            val rms = kotlin.math.sqrt(a.sumOf { it.toDouble() * it } / a.size)
            assertTrue("$kind/$sex rms $rms", rms > 0.02)
            // No es un tono puro ni silencio: hay pausas y señal.
            val env = VoiceSamples.envelope(a, VoiceSamples.REF_SR)
            assertTrue("$kind/$sex envolvente varía", env.max() > env.min() * 4)
        }
        // Masculina y femenina difieren; hablado y cantado también.
        assertTrue(!VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)
            .contentEquals(VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE)))
        assertTrue(!VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)
            .contentEquals(VoiceSamples.reference(VoiceSamples.Kind.SINGING, VoiceSamples.Sex.MALE)))
    }

    private fun sine(freq: Double, sec: Double, sr: Int, amp: Double): FloatArray =
        FloatArray((sec * sr).toInt()) { (amp * sin(2 * PI * freq * it / sr)).toFloat() }

    @Test fun qualityRewardsCleanMatchingSignal() {
        val ref = VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)
        // La propia referencia (a 40 kHz por repetición simple) debe puntuar alto.
        val up = FloatArray(ref.size * 5 / 2) { ref[(it * 2 / 5).coerceAtMost(ref.lastIndex)] }
        val q = VoiceSamples.qualityOf(up, 40000, ref, 16000)
        assertTrue("score=${q.score} rms=${q.rmsDb} corr=${q.envelopeCorr}", q.score > 3.5f)
        assertTrue(q.envelopeCorr > 0.9f)
        assertEquals(0f, q.clipRatio, 0.001f)
    }

    @Test fun qualityPunishesSilenceClippingAndMismatch() {
        val ref = VoiceSamples.reference(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)
        assertEquals(0f, VoiceSamples.qualityOf(FloatArray(40000), 40000, ref, 16000).score, 0.001f)
        assertEquals(0f, VoiceSamples.qualityOf(FloatArray(0), 40000, ref, 16000).score, 0.001f)

        val clipped = sine(220.0, 2.5, 40000, 3.0).map { it.coerceIn(-1f, 1f) }.toFloatArray()
        val qc = VoiceSamples.qualityOf(clipped, 40000, ref, 16000)
        assertTrue("clip=${qc.clipRatio}", qc.clipRatio > 0.3f)
        assertTrue("score recortado=${qc.score}", qc.score < 2.5f)

        // Tono continuo sin pausas: envolvente plana, no sigue a la frase.
        val flat = sine(220.0, 2.5, 40000, 0.2)
        val qf = VoiceSamples.qualityOf(flat, 40000, ref, 16000)
        assertTrue("corr plana=${qf.envelopeCorr}", qf.envelopeCorr < 0.3f)

        // Muy bajo de nivel también penaliza.
        val quiet = sine(220.0, 2.5, 40000, 0.002)
        assertTrue(VoiceSamples.qualityOf(quiet, 40000, ref, 16000).score <
            VoiceSamples.qualityOf(sine(220.0, 2.5, 40000, 0.2), 40000, ref, 16000).score)
    }

    @Test fun envelopeCorrelationBasics() {
        val a = floatArrayOf(0f, 1f, 0f, 1f, 0f, 1f)
        assertEquals(1f, VoiceSamples.envelopeCorrelation(a, a), 0.001f)
        assertEquals(0f, VoiceSamples.envelopeCorrelation(a, floatArrayOf(1f, 0f, 1f, 0f, 1f, 0f)), 0.001f)
        assertEquals(0f, VoiceSamples.envelopeCorrelation(a, FloatArray(6) { 0.5f }), 0.001f)
    }

    @Test fun bestInGroupPicksHighestMeasured() {
        fun info(kind: VoiceSamples.Kind, sex: VoiceSamples.Sex, pitch: Int, score: Float?) =
            VoiceSamples.SampleInfo(VoiceSamples.SampleKey(kind, sex, pitch), File("x.wav"),
                score?.let { VoiceSamples.Quality(it, -16f, 0f, 0.1f, 0.9f) }, 2500)
        val m = listOf(
            info(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, -4, 3.1f),
            info(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 4, 4.2f),
            info(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 8, null),
            info(VoiceSamples.Kind.SINGING, VoiceSamples.Sex.MALE, 4, 4.9f),
        ).associateBy { it.key }
        assertEquals(4, VoiceSamples.bestInGroup(m, VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE)?.pitch)
        assertNull(VoiceSamples.bestInGroup(m, VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE))
    }
}
