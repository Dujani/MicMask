package com.taocrypt.micmask

import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 27: la No. 26 se cerraba al abrir en el RedMagic (registro 2026-12-17
 * 15:09): Android compila regex con ICU y rechazaba \{\\d+} con
 * PatternSyntaxException en I18n.<clinit>, aunque en JVM las pruebas pasaban.
 * Estas pruebas fijan la sintaxis compatible con ICU: llaves como clases de
 * caracteres y ningún escape de llave en el patrón.
 */
class Fase27CierreTest {

    @Test fun technicalTokenPatternIsIcuCompatible() {
        val p = I18n.technicalTokenPattern
        assertTrue(p.startsWith("[{][0-9]+[}]"))
        assertFalse("ICU rechaza llaves escapadas: $p", p.contains("\\{"))
        assertFalse("ICU rechaza llaves escapadas: $p", p.contains("\\}"))
        // Compila y reconoce marcadores de uno y varios dígitos.
        val re = Regex(p)
        assertEquals("{0}", re.find("valor {0} listo")?.value)
        assertEquals("{12}", re.find("valor {12} listo")?.value)
    }

    @Test fun uppercaseStillProtectsPlaceholdersAndTechnicalTokens() {
        assertEquals(
            "QUEDAN {0} MB DE {1} MB EN hubert_dyn8.onnx Y https://example.com/MicMask",
            I18n.uppercaseUi("Quedan {0} MB de {1} MB en hubert_dyn8.onnx y https://example.com/MicMask"),
        )
        assertEquals("SAMPLES DE LA VOZ", I18n.uppercaseUi("Samples de la voz"))
    }

    @Test fun es27IsNewerThanEs26() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.27", "2.1.4-alpha.13-es.26"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.26", "2.1.4-alpha.13-es.27"))
    }
}
