package com.taocrypt.micmask

import com.taocrypt.micmask.gen.GenCacheStore
import com.taocrypt.micmask.gen.GenEstimate
import com.taocrypt.micmask.gen.GenMode
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.update.WhatsNew
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 41: caché de resultados, aviso Calidad/Velocidad y criterio 1:1. */
class Fase41CacheCalidadTest {

    private fun wav(dir: File, name: String, bytes: Int = 200): File =
        File(dir, name).apply { writeBytes(ByteArray(bytes) { 1 }) }

    @Test fun aciertoDeCacheSinReprocesar() {
        val dir = Files.createTempDirectory("gencache").toFile()
        val store = GenCacheStore(File(dir, "cache"))
        val parts = listOf("tts2-41", "piper", "voz", "Hola, esta es mi voz",
            "speed=1.0", "convert=true", "target=Toji", "mode=QUALITY")
        assertNull(store.get(parts))
        val src = wav(dir, "out.wav")
        val stored = store.put(parts, src)
        assertNotNull(stored)
        // Exactamente lo mismo: acierto, mismo contenido, sin regenerar.
        val hit = store.get(parts)
        assertNotNull(hit)
        assertEquals(src.length(), hit!!.length())
        assertEquals(1, store.count())
        assertTrue(store.sizeBytes() > 0)
    }

    @Test fun invalidacionPorVozTextoAjustesModeloYModo() {
        val dir = Files.createTempDirectory("gencache").toFile()
        val store = GenCacheStore(File(dir, "cache"))
        val base = listOf("tts2-41", "piper", "voz", "Hola", "speed=1.0",
            "target=Toji", "modelo.onnx:100:1", "mode=QUALITY")
        store.put(base, wav(dir, "out.wav"))
        assertNotNull(store.get(base))
        // Cambia la voz destino.
        assertNull(store.get(base.map { if (it == "target=Toji") "target=Canserbero" else it }))
        // Cambia el texto exacto.
        assertNull(store.get(base.map { if (it == "Hola") "Hola." else it }))
        // Cambia un ajuste.
        assertNull(store.get(base.map { if (it == "speed=1.0") "speed=1.1" else it }))
        // Cambia el modelo (tamaño/fecha).
        assertNull(store.get(base.map { if (it.startsWith("modelo")) "modelo.onnx:200:2" else it }))
        // Cambia el modo Calidad/Velocidad.
        assertNull(store.get(base.map { if (it == "mode=QUALITY") "mode=SPEED" else it }))
    }

    @Test fun vaciadoLiberaYDejaSinAciertos() {
        val dir = Files.createTempDirectory("gencache").toFile()
        val store = GenCacheStore(File(dir, "cache"))
        val parts = listOf("gsv-41", "texto", "mode=SPEED")
        store.put(parts, wav(dir, "out.wav", 500))
        val before = store.sizeBytes()
        assertTrue(before >= 500)
        val freed = store.clear()
        assertEquals(before, freed)
        assertEquals(0L, store.sizeBytes())
        assertEquals(0, store.count())
        assertNull(store.get(parts))
    }

    @Test fun avisoSoloEnGeneracionLarga() {
        assertFalse(GenEstimate.isLong(GenRoute.SAMPLES, 8))
        assertTrue(GenEstimate.isLong(GenRoute.SAMPLES, 9))
        assertTrue(GenEstimate.isLong(GenRoute.SAMPLES, 36))
        assertFalse(GenEstimate.isLong(GenRoute.TTS2, 119))
        assertTrue(GenEstimate.isLong(GenRoute.TTS2, 120))
        assertFalse(GenEstimate.isLong(GenRoute.GSV, 19))
        assertTrue(GenEstimate.isLong(GenRoute.GSV, 20))
    }

    @Test fun calidadYVelocidadCambianPasosReales() {
        // Vocoder ORT completo vs automático; bloque estándar vs ahorrador.
        assertEquals(1, GenMode.QUALITY.vocoder)
        assertEquals(0, GenMode.SPEED.vocoder)
        assertEquals(1, GenMode.QUALITY.tier)
        assertEquals(2, GenMode.SPEED.tier)
        // Sondas A/B en samples: Calidad convierte más que Velocidad.
        assertEquals(38, GenEstimate.sampleConversions(GenMode.QUALITY, 36))
        assertEquals(36, GenEstimate.sampleConversions(GenMode.SPEED, 36))
        // Pasos mínimos AR en GPT-SoVITS.
        assertTrue(GenMode.QUALITY.gsvMinSteps > GenMode.SPEED.gsvMinSteps)
        // Estimación: Velocidad estima menos tiempo que Calidad.
        for (route in GenRoute.entries) {
            val q = GenEstimate.estimateMs(route, GenMode.QUALITY, 36, null)
            val v = GenEstimate.estimateMs(route, GenMode.SPEED, 36, null)
            assertTrue("$route calidad=$q velocidad=$v", v < q)
        }
        // Ritmo medido manda sobre el orientativo.
        assertEquals(36_000L, GenEstimate.estimateMs(GenRoute.SAMPLES, GenMode.QUALITY, 36, 1_000L))
    }

    @Test fun whatsNew41Numerado() {
        val notes = WhatsNew.notes()
        assertTrue(notes.any { it.contains("41") && it.contains("1:1") })
        assertTrue(notes.any { it.contains("41") && it.contains("CACHÉ") || it.contains("CACHE") })
    }
}
