package com.taocrypt.micmask

import com.taocrypt.micmask.analysis.VoiceAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.ZipInputStream
import kotlin.math.PI
import kotlin.math.sin

class VoiceAnalysisTest {

    private fun tone(hz: Double, seconds: Double, sr: Int = 16000): FloatArray =
        FloatArray((sr * seconds).toInt()) { (0.5 * sin(2 * PI * hz * it / sr)).toFloat() }

    @Test fun pitchOfPureTone() {
        val p = VoiceAnalysis.pitch(tone(120.0, 2.0))
        assertNotNull(p)
        assertTrue("mediana ${p!!.medianHz}", p.medianHz in 110f..130f)
        val p2 = VoiceAnalysis.pitch(tone(220.0, 2.0))
        assertTrue("mediana ${p2!!.medianHz}", p2.medianHz in 200f..240f)
    }

    @Test fun pitchOfSilenceIsNull() {
        assertNull(VoiceAnalysis.pitch(FloatArray(16000)))
        assertNull(VoiceAnalysis.pitch(FloatArray(100)))
    }

    @Test fun rhythmCountsSyllableBursts() {
        // 10 ráfagas de 120 ms separadas por 80 ms de silencio en 2 s.
        val sr = 16000
        val x = FloatArray(sr * 2)
        for (burst in 0 until 10) {
            val start = burst * sr / 5
            for (i in 0 until sr * 120 / 1000) {
                x[start + i] = (0.5 * sin(2 * PI * 150.0 * i / sr)).toFloat()
            }
        }
        val r = VoiceAnalysis.rhythm(x)
        assertNotNull(r)
        assertTrue("síl/s ${r!!.syllablesPerSec}", r.syllablesPerSec in 5f..14f)
        assertNull(VoiceAnalysis.rhythm(FloatArray(sr * 2)))
    }

    @Test fun cosineSimilarity() {
        val a = floatArrayOf(1f, 0f, 0f)
        assertEquals(1f, VoiceAnalysis.cosine(a, a), 1e-6f)
        assertEquals(0f, VoiceAnalysis.cosine(a, floatArrayOf(0f, 1f, 0f)), 1e-6f)
        assertEquals(0f, VoiceAnalysis.cosine(a, floatArrayOf(1f, 0f)), 1e-6f)
        assertEquals(0f, VoiceAnalysis.cosine(FloatArray(0), FloatArray(0)), 1e-6f)
    }

    @Test fun accentTop3HonestAndLexical() {
        val mx = VoiceAnalysis.accentTop3("es", "órale güey, qué onda, ahorita platicamos")
        assertEquals(3, mx.size)
        assertEquals("es-MX", mx[0].code)
        assertTrue(mx.all { it.confidence < 1f })
        assertEquals(1f, mx.sumOf { it.confidence.toDouble() }.toFloat(), 0.01f)
        val es = VoiceAnalysis.accentTop3("es", "vale tío, el ordenador y el móvil, vosotros")
        assertEquals("es-ES", es[0].code)
        val plain = VoiceAnalysis.accentTop3("es", "hola, buenas tardes")
        assertEquals(3, plain.size)
        assertTrue(plain[0].confidence < 0.9f)
        val unknown = VoiceAnalysis.accentTop3("ja", "こんにちは")
        assertEquals(1, unknown.size)
    }

    @Test fun profileZipAndSaveRules() {
        val p = VoiceAnalysis.Profile(
            name = "Mi voz", consent = true, language = "es", transcript = "hola",
            accentTop3 = VoiceAnalysis.accentTop3("es", "órale"),
            accentCorrected = "es-AR", pitch = VoiceAnalysis.Pitch(120f, 100f, 150f, 0.8f),
            rhythm = VoiceAnalysis.Rhythm(4.5f, 0.1f, 300),
            embedding = FloatArray(192) { it / 192f }, voicedMs = 5000, createdMs = 123L,
        )
        assertEquals("es-AR", p.accent)   // la corrección manda
        val json = VoiceAnalysis.profileJson(p)
        assertTrue(json.contains("\"accent\":\"es-AR\""))
        assertTrue(json.contains("probable"))
        val zip = VoiceAnalysis.profileZip(p)
        val names = ArrayList<String>()
        ZipInputStream(zip.inputStream()).use { z ->
            while (true) { val e = z.nextEntry ?: break; names += e.name }
        }
        assertEquals(listOf("perfil.json", "embedding.txt", "LEEME.txt"), names)
        assertEquals(192, VoiceAnalysis.parseEmbedding(VoiceAnalysis.embeddingText(p.embedding)).size)
        assertTrue(VoiceAnalysis.canSave("Mi voz", true, p.embedding))
        assertFalse(VoiceAnalysis.canSave("", true, p.embedding))
        assertFalse(VoiceAnalysis.canSave("Mi voz", false, p.embedding))
        assertEquals("perfil-voz-mi-voz.zip", VoiceAnalysis.zipFileName("Mi voz"))
    }

    @Test fun analysisPackPinned() {
        // Whisper reutilizado: el total fijado en traducción, sin duplicar.
        assertEquals(160_609_290L, com.taocrypt.micmask.translate.TranslateEngine.whisperBytes)
        assertEquals(29_596_979L, com.taocrypt.micmask.analysis.AnalysisPack.CAM_SIZE)
        assertEquals(
            "98daf9bcf1c8abf3db374fec4c27a5eda7c58705bb3f180d057b085a72a88bb5",
            com.taocrypt.micmask.analysis.AnalysisPack.CAM_SHA256)
        assertTrue(com.taocrypt.micmask.analysis.AnalysisPack.CAM_URL.startsWith(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/"))
        assertEquals(160_609_290L + 29_596_979L, com.taocrypt.micmask.analysis.AnalysisPack.totalBytes)
    }

    @Test fun accentRankedAllOrderedWithNames() {
        val ranked = VoiceAnalysis.accentRanked("es", "órale güey, qué onda, ahorita platicamos, no manches")
        assertTrue(ranked.size > 10)
        assertEquals("es-MX", ranked[0].code)
        assertEquals("México", VoiceAnalysis.accentName(ranked[0].code))
        assertTrue(ranked.zipWithNext().all { (a, b) -> a.confidence >= b.confidence })
        assertTrue(ranked.all { it.confidence < 1f })
        val ar = VoiceAnalysis.accentRanked("es", "che, vos tenés que venir, mirá el laburo")
        assertEquals("es-AR", ar[0].code)
        val es = VoiceAnalysis.accentRanked("es", "vale tío, vosotros tenéis el coche y el móvil")
        assertEquals("es-ES", es[0].code)
    }
}
