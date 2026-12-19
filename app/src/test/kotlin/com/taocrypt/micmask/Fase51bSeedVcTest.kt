package com.taocrypt.micmask

import com.taocrypt.micmask.cloud.CloudEngine
import com.taocrypt.micmask.models.EngineCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Base64

/** No. 51 B: Seed-VC solo servidor NUBE Casa/Rentado, nunca local/estable. */
class Fase51bSeedVcTest {

    private fun unavailable(
        mode: String = CloudEngine.CASA, hasToken: Boolean = true,
        host: String = "192.168.1.50", port: Int = 8765, https: Boolean = false,
        connected: Boolean = false, modules: Set<String> = emptySet(),
    ) = CloudEngine.seedVcUnavailableReason(
        mode, hasToken, host, port, https, connected, modules)

    @Test
    fun sinServidorEsProximamenteConMotivo() {
        // Sin servidor: PRÓXIMAMENTE con motivo, nunca local.
        val r = unavailable(mode = CloudEngine.SIN_SERVIDOR)
        assertNotNull(r)
        assertTrue(r!!.contains("Casa o Rentado", ignoreCase = true))
        assertTrue(r.contains("nunca en el teléfono", ignoreCase = true))
        // Casa/Rentado sin configurar (sin dirección o sin token): igual.
        assertNotNull(unavailable(host = ""))
        assertNotNull(unavailable(hasToken = false))
        assertNotNull(unavailable(
            mode = CloudEngine.RENTADO, host = "nube.example.com",
            port = 443, https = true, hasToken = false))
    }

    @Test
    fun servidorConfiguradoDisponibleYModuloAusenteNo() {
        // Configurado sin comprobar: se intenta y el servidor decide.
        assertNull(unavailable())
        assertNull(unavailable(
            mode = CloudEngine.RENTADO, host = "nube.example.com",
            port = 443, https = true))
        // Conectado y módulo detectado: disponible.
        assertNull(unavailable(connected = true, modules = setOf("seed-vc")))
        // Conectado sin módulo: PRÓXIMAMENTE con motivo de instalación.
        val r = unavailable(connected = true, modules = setOf("xtts"))
        assertNotNull(r)
        assertTrue(r!!.contains("MICMASK_SEEDVC_DIR"))
    }

    @Test
    fun bloqueoYConsentimientoSeRespetan() {
        fun block(blocked: Boolean, consent: Boolean, src: Boolean = true, ref: Boolean = true) =
            CloudEngine.seedVcBlockReason(
                CloudEngine.CASA, blocked, consent, hasToken = true,
                host = "192.168.1.50", port = 8765, https = false,
                connected = true, modulesInstalled = setOf("seed-vc"),
                hasSource = src, hasReference = ref)
        assertNotNull(block(blocked = true, consent = true))
        assertNotNull(block(blocked = false, consent = false))
        assertNotNull(block(blocked = false, consent = true, src = false))
        assertNotNull(block(blocked = false, consent = true, ref = false))
        assertNull(block(blocked = false, consent = true))
        // Sin servidor manda el motivo PRÓXIMAMENTE aunque todo lo demás esté bien.
        assertNotNull(CloudEngine.seedVcBlockReason(
            CloudEngine.SIN_SERVIDOR, blocked = false, consent = true, hasToken = true,
            host = "192.168.1.50", port = 8765, https = false,
            connected = false, modulesInstalled = emptySet(),
            hasSource = true, hasReference = true))
    }

    @Test
    fun parametrosValidadosYCuerpoEndpoint() {
        assertNull(CloudEngine.seedVcParamsError(CloudEngine.SeedVcParams()))
        assertNotNull(CloudEngine.seedVcParamsError(
            CloudEngine.SeedVcParams(diffusionSteps = 0)))
        assertNotNull(CloudEngine.seedVcParamsError(
            CloudEngine.SeedVcParams(lengthAdjust = 3.0)))
        assertNotNull(CloudEngine.seedVcParamsError(
            CloudEngine.SeedVcParams(inferenceCfgRate = 1.5)))
        assertNotNull(CloudEngine.seedVcParamsError(
            CloudEngine.SeedVcParams(semiToneShift = 13)))
        assertEquals("/api/v1/modules/seed-vc/convert", CloudEngine.SEED_VC_ENDPOINT)
        assertEquals("seed-vc", CloudEngine.SEED_VC_MODULE)
        val body = CloudEngine.seedVcBody("QUJD", "REVG", CloudEngine.SeedVcParams())
        assertTrue(body.contains("\"source_b64\":\"QUJD\""))
        assertTrue(body.contains("\"reference_b64\":\"REVG\""))
        assertTrue(body.contains("\"diffusion_steps\":25"))
        assertTrue(body.contains("\"f0_condition\":false"))
    }

    @Test
    fun resultadoRealYErrorCompletoSinAudio() {
        val wav = ByteArray(44) { 0 }
        "RIFF".toByteArray().copyInto(wav, 0)
        "WAVE".toByteArray().copyInto(wav, 8)
        assertTrue(CloudEngine.isWav(wav))
        val b64 = Base64.getEncoder().encodeToString(wav)
        val ok = CloudEngine.parseSeedVcResult(
            "{\"module\":\"seed-vc\",\"experimental\":true,\"audio_b64\":\"$b64\"," +
                "\"elapsed_ms\":1234,\"note\":\"experimental\"}")
        assertEquals(44, ok.audioWav.size)
        assertEquals(1234L, ok.elapsedMs)
        assertEquals("experimental", ok.note)
        try {
            CloudEngine.parseSeedVcResult("{\"audio_b64\":\"\"}")
            fail("sin audio debe ser error")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains("Seed-VC", ignoreCase = true))
        }
    }

    @Test
    fun catalogoSoloNubeExperimentalNoEstable() {
        val seed = EngineCatalog.CLOUD_MODULES.single { it.id == "seed-vc" }
        assertTrue(seed.noteKey.contains("solo en servidor"))
        assertTrue(seed.noteKey.contains("no estable"))
        // Nunca aparece como motor local.
        assertTrue(EngineCatalog.LOCAL_INFO.none { it.id == "seed-vc" })
    }
}
