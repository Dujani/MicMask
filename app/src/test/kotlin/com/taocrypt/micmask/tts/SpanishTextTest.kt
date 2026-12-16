package com.taocrypt.micmask.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpanishTextTest {

    @Test fun numbersToWords() {
        assertEquals("cero", SpanishText.numberToWords(0))
        assertEquals("dieciséis", SpanishText.numberToWords(16))
        assertEquals("veintitrés", SpanishText.numberToWords(23))
        assertEquals("cuarenta y dos", SpanishText.numberToWords(42))
        assertEquals("cien", SpanishText.numberToWords(100))
        assertEquals("ciento uno", SpanishText.numberToWords(101))
        assertEquals("quinientos", SpanishText.numberToWords(500))
        assertEquals("mil", SpanishText.numberToWords(1000))
        assertEquals("dos mil veintiséis", SpanishText.numberToWords(2026))
        assertEquals("un millón", SpanishText.numberToWords(1_000_000))
        assertEquals("tres millones quinientos mil", SpanishText.numberToWords(3_500_000))
    }

    @Test fun normalizeNumbersAndAbbreviations() {
        assertEquals(
            "El doctor Pérez llega a las tres y media con 250 pesos".replace("250", "doscientos cincuenta"),
            SpanishText.normalize("El Dr. Pérez llega a las 3:30 con $250"),
        )
        assertEquals("La señora Ana tiene cuarenta y dos años", SpanishText.normalize("La Sra. Ana tiene 42 años"))
        assertEquals("cuesta tres coma cinco euros", SpanishText.normalize("cuesta 3,5 €"))
        assertEquals("el cincuenta por ciento", SpanishText.normalize("el 50%"))
        assertEquals("mil doscientos cincuenta personas", SpanishText.normalize("1.250 personas"))
        assertEquals("primero de enero", SpanishText.normalize("1º de enero"))
        assertEquals("pan y vino", SpanishText.normalize("pan & vino"))
        assertEquals("a las tres en punto", SpanishText.normalize("a las 3:00"))
        assertEquals("a las tres y cuarto", SpanishText.normalize("a las 3:15"))
    }

    @Test fun chunkBySentences() {
        val chunks = SpanishText.prepare("Hola, ¿cómo estás? Muy bien, gracias. Hoy es un día perfecto para jugar.")
        assertEquals(2, chunks.size) // las frases cortas se fusionan con la siguiente
        assertTrue(chunks[0].contains("Hola"))
        assertTrue(chunks.all { it.length <= SpanishText.MAX_CHUNK })
    }

    @Test fun chunkLongSentence() {
        val long = "Esta es una frase muy larga, ".repeat(20).trim().trimEnd(',') + "."
        val chunks = SpanishText.chunk(long, maxChars = 120)
        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 121 })
    }

    @Test fun prepareEmpty() {
        assertTrue(SpanishText.prepare("   ").isEmpty())
        assertEquals("", SpanishText.normalize("  "))
    }
}
