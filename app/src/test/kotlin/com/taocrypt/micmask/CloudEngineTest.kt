package com.taocrypt.micmask

import com.taocrypt.micmask.cloud.CloudEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 10: lógica pura NUBE (sin red ni servidor real). */
class CloudEngineTest {

    @Test
    fun tresOpcionesSeleccionables() {
        assertEquals(listOf("casa", "rentado", "sin-servidor"), CloudEngine.MODES)
        assertEquals(8765, CloudEngine.defaultPort(CloudEngine.CASA))
        assertEquals(443, CloudEngine.defaultPort(CloudEngine.RENTADO))
        assertFalse(CloudEngine.defaultHttps(CloudEngine.CASA))
        assertTrue(CloudEngine.defaultHttps(CloudEngine.RENTADO))
        // Token cifrado separado por destino.
        assertEquals("cloud_casa", CloudEngine.tokenSlot(CloudEngine.CASA))
        assertEquals("cloud_rentado", CloudEngine.tokenSlot(CloudEngine.RENTADO))
    }

    @Test
    fun urlBaseValidada() {
        assertEquals("http://192.168.1.50:8765", CloudEngine.baseUrl("192.168.1.50", 8765, false))
        assertEquals("http://pc.tail1234.ts.net:8765",
            CloudEngine.baseUrl("PC.tail1234.ts.net", 8765, false))
        assertEquals("https://nube.example.com", CloudEngine.baseUrl("nube.example.com", 443, true))
        assertEquals("https://nube.example.com:8443",
            CloudEngine.baseUrl("nube.example.com", 8443, true))
        assertNull(CloudEngine.baseUrl("https://nube.example.com", 443, true))
        assertNull(CloudEngine.baseUrl("nube.example.com/ruta", 443, true))
        assertNull(CloudEngine.baseUrl("usuario@nube.example.com", 443, true))
        assertNull(CloudEngine.baseUrl("", 8765, false))
        assertNull(CloudEngine.baseUrl("192.168.1.50", 0, false))
        assertNull(CloudEngine.baseUrl("192.168.1.50", 70000, false))
    }

    @Test
    fun sinServidorNuncaEnviaYBloqueos() {
        // Sin servidor: preparado honesto, nunca envía aunque todo lo demás esté bien.
        assertNotNull(CloudEngine.sendBlockReason(
            CloudEngine.SIN_SERVIDOR, blocked = false, consent = true, audio = true,
            hasToken = true, host = "192.168.1.50", port = 8765, https = false))
        assertNotNull(CloudEngine.sendBlockReason(
            CloudEngine.CASA, blocked = true, consent = true, audio = false,
            hasToken = true, host = "192.168.1.50", port = 8765, https = false))
        assertNotNull(CloudEngine.sendBlockReason(
            CloudEngine.CASA, blocked = false, consent = false, audio = true,
            hasToken = true, host = "192.168.1.50", port = 8765, https = false))
        assertNotNull(CloudEngine.sendBlockReason(
            CloudEngine.RENTADO, blocked = false, consent = true, audio = false,
            hasToken = false, host = "nube.example.com", port = 443, https = true))
        assertNull(CloudEngine.sendBlockReason(
            CloudEngine.CASA, blocked = false, consent = true, audio = true,
            hasToken = true, host = "192.168.1.50", port = 8765, https = false))
        assertNull(CloudEngine.sendBlockReason(
            CloudEngine.RENTADO, blocked = false, consent = false, audio = false,
            hasToken = true, host = "nube.example.com", port = 443, https = true))
    }

    @Test
    fun cuerpoFraseEscapa() {
        val body = CloudEngine.phraseBodyText("hola \"mundo\"\n", "es", "en")
        assertTrue(body.contains("\"src\":\"es\""))
        assertTrue(body.contains("hola \\\"mundo\\\"\\n"))
        assertTrue(body.contains("\"audio_b64\":\"\""))
    }

    @Test
    fun estadoServidorRealSinInventar() {
        val json = """{"version":"1.0.0","uptime_s":60,"gpu":{"available":false,"name":null},""" +
            """"engines":{"asr":{"available":true,"engine":"faster-whisper","model":"small"},""" +
            """"translate":{"available":false,"engine":null},"tts":{"available":true,"engine":"piper","voice":"es.onnx"}},""" +
            """"models":[{"name":"es.onnx","bytes":123},{"name":"en.onnx","bytes":456}],""" +
            """"limits":{"rate_per_min":30,"max_audio_bytes":10485760}}"""
        val st = CloudEngine.parseStatus(json)
        assertEquals("1.0.0", st.version)
        assertFalse(st.gpuAvailable)
        assertEquals("", st.gpuName)
        assertEquals(2, st.modelCount)
        assertTrue(st.asr)
        assertFalse(st.translate)
        assertTrue(st.tts)
    }

    @Test
    fun erroresHttpEnEspanol() {
        assertTrue(CloudEngine.httpError(401, null).contains("token", true))
        assertTrue(CloudEngine.httpError(429, null).contains("429"))
        assertEquals("detalle del servidor", CloudEngine.httpError(503, "detalle del servidor"))
    }
}
