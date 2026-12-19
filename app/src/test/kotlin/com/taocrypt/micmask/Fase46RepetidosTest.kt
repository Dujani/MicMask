package com.taocrypt.micmask

import com.taocrypt.micmask.online.EffectiveExecutor
import com.taocrypt.micmask.online.ProviderTeam
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** No. 46: repetidos prioritarios A1-A5/A11/A28/A29/A38/A41/A42/A44/A59/A60. */
class Fase46RepetidosTest {
    private fun src(path: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val f = File(dir, path)
            if (f.isFile) return f.readText()
            dir = dir.parentFile ?: dir
        }
        error("no encontrado: $path")
    }
    private val vm get() = src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")
    private val ui get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/UiDesign.kt")
    private val app get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/V2App.kt")

    @Test fun unSoloCuerpoEIniciar() {
        assertTrue(app.contains("un solo cuerpo por pestaña"))
        assertFalse(app.contains("onClick = { vm.startMode(mode) }")) // HeroCard sin 2º botón
        assertFalse(ui.contains("Box(Modifier.size(128.dp).clickable")) // héroe = estado
        assertTrue(ui.contains("un solo Iniciar/Detener, nunca los dos a la vez"))
        assertTrue(ui.contains("startMode(st.voiceTab)"))
    }

    @Test fun altavozUnicoEIndiceProteccionEnVivo() {
        assertFalse(ui.contains("setIndexRate"))
        assertFalse(ui.contains("setProtect"))
        assertTrue(ui.contains("vm.setAiIndex"))
        assertTrue(ui.contains("vm.setAiProtect"))
        assertTrue(ui.contains("0f..0.5f"))
        assertTrue(app.contains("Índice y protección en vivo: sliders de arriba"))
        // Archivo conserva los suyos, separados.
        val file = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/FilePage.kt")
        assertTrue(file.contains("setIndexRate") && file.contains("setProtect"))
    }

    @Test fun codecUnicoSinAhorroFalso() {
        assertFalse(ui.contains("Ahorro"))
        assertFalse(ui.contains("setCodecPref"))
        val link = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/LinkPage.kt")
        assertTrue(link.contains("setCodecPref"))
    }

    @Test fun gptSovitsUnaDescargaYCancelarReal() {
        val tts = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/TtsPage.kt")
        assertFalse(tts.contains("vm.downloadTts()"))
        assertTrue(vm.contains("if (dlCancel) throw java.util.concurrent.CancellationException()"))
        assertTrue(vm.contains("Descarga cancelada; el parcial se conserva"))
    }

    @Test fun piperPocketChatterboxSinDobleDescarga() {
        assertTrue(vm.contains("tts2CatalogId() == id"))
        assertTrue(vm.contains("catalogDownloads.value.containsKey(catId)"))
        assertTrue(vm.contains("tts2Job?.cancel()"))
        assertTrue(vm.split("catalogTick.value++").size >= 4)
    }

    @Test fun idiomasYConsentimientoCompartidos() {
        assertTrue(vm.contains("private fun setSharedLangs"))
        assertTrue(vm.contains("putString(\"tr_src\"") && vm.contains("putString(\"on_src\"") &&
            vm.contains("putString(\"cl_src\""))
        assertTrue(vm.contains("fun clSetConsent(v: Boolean) = onSetConsent(v)"))
        assertTrue(vm.contains("_cloud.value = _cloud.value.copy(consent = false)"))
    }

    @Test fun guardarClaveUnicoYResync() {
        val on = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/OnlinePage.kt")
        assertEquals(1, on.split("Guardar clave cifrada").size - 1)
        assertFalse(on.contains("vm.onSaveKey("))
        assertTrue(vm.split("resyncFreeLlm()").size >= 5)
    }

    @Test fun principalMandaYQuienProcesa() {
        assertTrue(vm.contains("Slot.PRINCIPAL) onSetProvider(id)"))
        val solo = EffectiveExecutor.resolve("deepgram", emptyMap(), false, "auto") { true }
        assertFalse(solo.recognitionIsTeam)
        assertEquals("Aura-2 (Deepgram)", solo.voice)
        val equipo = EffectiveExecutor.resolve("deepgram",
            mapOf("deepgram" to ProviderTeam.Slot.PRINCIPAL,
                  "openai" to ProviderTeam.Slot.APOYO), true, "auto") { true }
        assertTrue(equipo.recognitionIsTeam)
        assertTrue(equipo.textIsFreeLlm)
        assertTrue(equipo.text.startsWith("FreeLLMAPI"))
        val sinClaves = EffectiveExecutor.resolve("openai",
            mapOf("deepgram" to ProviderTeam.Slot.PRINCIPAL,
                  "openai" to ProviderTeam.Slot.APOYO), false, "auto") { false }
        assertFalse(sinClaves.recognitionIsTeam)
        assertEquals("local", sinClaves.voice)
    }

    @Test fun motorFijoNoPisaEnSilencio() {
        assertTrue(app.contains("engineFixed"))
        assertTrue(app.contains("enabled = !engineFixed"))
        assertTrue(app.contains("Motor de cálculo fijo"))
        // Las preferencias no se borran: solo se pausan.
        assertTrue(vm.contains("perf_compute_mode") && vm.contains("ai_vocoder"))
    }

    @Test fun qnnLicenciaEnTodaVia() {
        assertTrue(vm.contains("qnn_license_ok"))
        assertTrue(vm.contains("descarga rechazada sin aceptar la licencia"))
        val perf = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/PerfUi.kt")
        assertTrue(perf.contains("qnnLicenseAccepted()"))
        assertTrue(perf.contains("setQnnLicenseAccepted()"))
        assertTrue(app.contains("setQnnLicenseAccepted()"))
    }

    @Test fun whatsNew46Numerado() {
        assertTrue(WhatsNew.notes().count { it.contains("46") } >= 3)
    }
}
