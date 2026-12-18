package com.taocrypt.micmask

import com.taocrypt.micmask.samples.VoiceSamples
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** No. 36: samples con modelo propio de la voz, caché v3, 48 kHz. */
class Fase36SamplesVoiceModelsTest {
    private fun src(path: String): String {
        val f = listOf(File(path), File("app/$path"), File("../$path")).firstOrNull { it.isFile }
        return f?.readText() ?: ""
    }
    @Test fun salida48kYcacheV3() {
        assertEquals(48000, VoiceSamples.OUT_SR)
        val s = src("src/main/kotlin/com/taocrypt/micmask/samples/VoiceSamples.kt")
        if (s.isNotEmpty()) {
            assertTrue(s.contains("voice-samples-v3"))
            assertTrue(s.contains("LiveRvc"))
            assertTrue(s.contains("engineLocate"))
            assertFalse(s.contains("VcEngine("))
            assertFalse(s.contains("ModelStore.locate(ctx, ModelStore.INDEX)"))
        }
    }
    @Test fun candidatosSinIndicePropioIndiceCero() {
        assertTrue(VoiceSamples.calibrationCandidates(0.3f, 0.33f, false).all { it.indexRate == 0f })
        assertEquals(3, VoiceSamples.calibrationCandidates(0.3f, 0.33f, true).size)
    }
    @Test fun version36MayorQue35() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.36", "2.1.4-alpha.13-es.35"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.35", "2.1.4-alpha.13-es.36"))
    }
}
