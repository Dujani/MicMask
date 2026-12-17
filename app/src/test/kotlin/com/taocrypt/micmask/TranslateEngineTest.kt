package com.taocrypt.micmask

import com.taocrypt.micmask.translate.TranslateEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 7: lógica pura de traducción local (sin red ni modelos). */
class TranslateEngineTest {

    @Test
    fun opusSoloEspanolIngles() {
        assertTrue(TranslateEngine.opusSupports("es", "en"))
        assertTrue(TranslateEngine.opusSupports("en", "es"))
        assertFalse(TranslateEngine.opusSupports("es", "pt"))
        assertFalse(TranslateEngine.opusSupports("es", "es"))
        assertTrue(TranslateEngine.opusFiles("es", "pt").isEmpty())
    }

    @Test
    fun paquetesConTamanoYHashFijados() {
        assertEquals(160_609_290L, TranslateEngine.whisperBytes)
        assertEquals(119_375_228L, TranslateEngine.opusBytes("es", "en"))
        assertEquals(119_375_228L, TranslateEngine.opusBytes("en", "es"))
        val all = TranslateEngine.WHISPER_FILES +
            TranslateEngine.opusFiles("es", "en") + TranslateEngine.opusFiles("en", "es")
        for (f in all) {
            assertTrue(f.url.startsWith("https://huggingface.co/"))
            assertTrue(f.sizeBytes > 0)
            assertTrue(f.sha256.matches(Regex("[0-9a-f]{64}")))
        }
    }

    @Test
    fun adivinaEspanolIngles() {
        assertEquals("es", TranslateEngine.guessEsEn("hola, gracias por tu ayuda"))
        assertEquals("en", TranslateEngine.guessEsEn("hello, thanks for your help"))
        assertEquals("es", TranslateEngine.guessEsEn("¿Cómo estás?"))
    }

    @Test
    fun unigramCodificaYDecodifica() {
        val vocab = listOf(
            "</s>" to 0f, "<unk>" to 0f, "," to -3f, "." to -3f,
            "▁hola" to -2f, "▁mundo" to -2f, "▁hello" to -2f, "▁world" to -2f,
            "h" to -5f, "o" to -5f, "l" to -5f, "a" to -5f,
        )
        val tok = TranslateEngine.UnigramTokenizer(vocab)
        val ids = tok.encode("hola mundo")
        assertEquals(listOf(4L, 5L, 0L), ids.toList())
        assertEquals("hola mundo", tok.decode(ids.dropLast(1)))
        // Desconocido no atasca: sale <unk> y sigue.
        val ids2 = tok.encode("hola xyz")
        assertTrue(ids2.isNotEmpty())
        assertEquals(0L, ids2.last())
    }
}
