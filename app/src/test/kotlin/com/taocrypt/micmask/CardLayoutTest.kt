package com.taocrypt.micmask

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * No. 28, captura es.27 de Dujani: en «Ajustes del cambio de voz» y «Otro»
 * los títulos y descripciones salían encimados. Causa raíz: la tarjeta
 * propia (No. 25) metía su contenido en un Box, que apila los hijos uno
 * encima de otro; las tarjetas con varias filas switch/selector se
 * solapaban. La tarjeta debe apilar en columna y crecer en altura con su
 * contenido, uniforme en toda la app y los 20 diseños. Sin infraestructura
 * de pruebas Compose en el proyecto, se fija la estructura en el código
 * (mismo criterio que Fase18LayoutTest); la comprobación visual es en el
 * dispositivo.
 */
class CardLayoutTest {
    private fun src(path: String): String {
        val candidates = listOf(File(path), File("app/$path"), File("../$path"))
        return candidates.first { it.isFile }.readText()
    }

    @Test fun tarjetaApilaEnColumnaNoEnBox() {
        val comp = src("src/main/kotlin/com/taocrypt/micmask/ui2/PersonalizationComponents.kt")
        val card = comp.substring(comp.indexOf("fun Card("), comp.indexOf("fun IconButton("))
        assertTrue(card.contains("Column { content() }"))
        assertFalse(card.contains("Box(m.padding(persSafeInset()).padding(insideMargin)) { content() }"))

        val ui = src("src/main/kotlin/com/taocrypt/micmask/ui2/UiDesign.kt")
        val designCard = ui.substring(ui.indexOf("fun DesignCardBox"), ui.indexOf("fun DesignHeader"))
        assertTrue(designCard.contains("Column { content() }"))

        val voice = src("src/main/kotlin/com/taocrypt/micmask/ui2/VoiceDownloadPage.kt")
        val voiceCard = voice.substring(voice.indexOf("fun VoiceCard"))
        assertTrue(voiceCard.contains("Column { content() }"))
    }

    @Test fun filasSwitchYFlechaReservanControl() {
        val comp = src("src/main/kotlin/com/taocrypt/micmask/ui2/PersonalizationComponents.kt")
        val arrow = comp.substring(comp.indexOf("fun ArrowPreference"), comp.indexOf("fun SwitchPreference"))
        val switch = comp.substring(comp.indexOf("fun SwitchPreference"))
        // Altura mínima, texto con peso que crece y descripción justificada.
        assertTrue(arrow.contains("heightIn(min = 56.dp)"))
        assertTrue(switch.contains("heightIn(min = 56.dp)"))
        assertTrue(arrow.contains("Modifier.weight(1f).padding(end = 12.dp)"))
        assertTrue(switch.contains("Modifier.weight(1f).padding(end = 12.dp)"))
        assertTrue(arrow.contains("TextAlign.Justify"))
        assertTrue(switch.contains("TextAlign.Justify"))
        // Espacio reservado del control a la derecha.
        assertTrue(arrow.contains("Modifier.width(24.dp)"))
        assertTrue(comp.contains("Modifier.width(52.dp).height(32.dp)")) // interruptor
    }
}
