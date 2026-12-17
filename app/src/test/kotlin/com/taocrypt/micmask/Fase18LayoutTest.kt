package com.taocrypt.micmask

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Fase 18: orden pedido en Extraer voz y Eliminar en Whisper. */
class Fase18LayoutTest {
    private fun src(path: String): String {
        val candidates = listOf(File(path), File("app/$path"), File("../$path"))
        return candidates.first { it.isFile }.readText()
    }

    @Test fun botonesBajoGrabadoraYModelosSobreCodificador() {
        val page = src("src/main/kotlin/com/taocrypt/micmask/ui2/Mv2ExtractPage.kt")
        val grabadora = page.indexOf("QuickRecButton")
        val botones = page.indexOf("VoiceAnalysisButtonsCard(vm)")
        val modelos = page.indexOf("VoiceAnalysisModelsCard(vm)")
        val codificador = page.indexOf("Text(tr(\"说话人编码器\")")
        assertTrue(grabadora in 0 until botones)
        assertTrue(botones < modelos)
        assertTrue(modelos in 0 until codificador)
    }

    @Test fun recomendablesSobreWhisperYEliminarConConfirmacion() {
        val ui = src("src/main/kotlin/com/taocrypt/micmask/ui2/VoiceAnalysisUi.kt")
        val modelsFn = ui.substring(ui.indexOf("fun VoiceAnalysisModelsCard"))
        assertTrue(modelsFn.indexOf("Modelos recomendables") < modelsFn.indexOf("for (m in AnalysisModels.MODELS)"))
        assertTrue(modelsFn.contains("whisperDelAsk = true"))
        assertTrue(modelsFn.contains("¿Eliminar Whisper?"))
        val buttonsFn = ui.substring(ui.indexOf("fun VoiceAnalysisButtonsCard"), ui.indexOf("fun VoiceAnalysisModelsCard"))
        assertTrue(buttonsFn.contains("Analizar voz extraída"))
        assertTrue(buttonsFn.contains("Agregar IA localmente"))
        assertTrue(!buttonsFn.contains("Modelos recomendables"))
    }
}
