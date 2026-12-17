package com.taocrypt.micmask

import com.taocrypt.micmask.cloud.CloudEngine
import com.taocrypt.micmask.models.CatalogEntry
import com.taocrypt.micmask.models.EngineCatalog
import com.taocrypt.micmask.online.OnlineEngine
import com.taocrypt.micmask.online.Providers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 23: catálogo Local/Online/NUBE, sin grupo sin API y sin Hermes. */
class Fase23CatalogoTest {

    @Test
    fun onlineProveedoresConApiRealYGratuitoPrecio() {
        val ids = Providers.ALL.map { it.id }
        assertEquals(18, ids.size)
        assertTrue(ids.containsAll(listOf(
            "elevenlabs", "fish", "cartesia", "azure", "google", "resemble",
            "playht", "hume", "deepgram", "openai", "assemblyai",
            "speechmatics", "gladia", "amazon", "speechace", "behavioral",
            "inworld", "claude")))
        assertFalse(ids.any { it.contains("hermes", ignoreCase = true) })
        Providers.ALL.forEach {
            assertTrue(it.functionKey.isNotEmpty())
            assertTrue(it.freeKey.isNotEmpty())
            assertTrue(it.priceKey.isNotEmpty())
        }
        // Sin plan gratuito se dice, no se inventa.
        assertTrue(Providers.byId("openai").freeKey.contains("Sin plan gratuito"))
        assertTrue(Providers.byId("claude").freeKey.contains("Sin plan gratuito"))
        assertTrue(Providers.byId("claude").noteKey.contains("no reconoce"))
        assertEquals(3, Providers.CLAUDE_MODELS.size)
    }

    @Test
    fun puertaDePagoDetieneSinConfirmacion() {
        assertTrue(OnlineEngine.payGateReason("claude", false)!!.contains("confirma", true))
        assertNull(OnlineEngine.payGateReason("claude", true))
        val body = OnlineEngine.claudeAnalyzeBody("claude-sonnet-4-5", "hola \"mundo\"")
        assertTrue(body.contains("claude-sonnet-4-5"))
        assertTrue(body.contains("hola \\\"mundo\\\""))
    }

    @Test
    fun localInfoNoViableNoOfreceDescarga() {
        val names = EngineCatalog.LOCAL_INFO.map { it.name }
        assertTrue(names.containsAll(listOf(
            "RVC", "Applio", "Vosk", "CREPE", "WavLM", "ContentVec", "Resemblyzer")))
        val e = CatalogEntry("info:applio", "Applio", 0, downloaded = false,
            downloadable = false)
        assertFalse(e.canDownload)
        assertEquals(6, EngineCatalog.LOCAL_FUNCTIONS.size)
    }

    @Test
    fun nubeModulosYEstadoRealDelServidor() {
        assertEquals(21, EngineCatalog.CLOUD_MODULES.size)
        val ids = EngineCatalog.CLOUD_MODULES.map { it.id }
        assertTrue(ids.containsAll(listOf(
            "xtts", "openvoice", "gpt-sovits", "cosyvoice", "f5-tts",
            "fish-speech", "spark-tts", "styletts2", "melotts", "seed-vc",
            "speechbrain", "nemo", "praat", "opensmile", "librosa",
            "whisperx", "mfa", "world", "hifigan", "bigvgan", "vocos")))
        val json = """{"version":"1.1.0","gpu":{"available":true,"name":"RTX"},
            "ram":{"total_bytes":17179869184,"available_bytes":8589934592},
            "modules":[{"id":"librosa","installed":true},{"id":"xtts","installed":false}],
            "engines":{"asr":{"available":false},"translate":{"available":false},
            "tts":{"available":false}},"models":[]}"""
        val st = CloudEngine.parseStatus(json)
        assertEquals(setOf("librosa"), st.modulesInstalled)
        assertEquals(17179869184L, st.ramTotalBytes)
        assertTrue(st.gpuAvailable)
    }
}
