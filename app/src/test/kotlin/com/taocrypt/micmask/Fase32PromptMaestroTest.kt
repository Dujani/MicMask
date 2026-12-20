package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 32: diseños reales 1–30, fondo/tarjeta al dominante medido (oscuro). */
class Fase32PromptMaestroTest {
    @Test fun fondosOscurosMedidos() {
        // Dominante medido de píxeles: diseños oscuros con fondo casi negro.
        DesignPalettes.drop(1).filter { !it.light }.forEach { p ->
            val lum = 0.2126f * p.bg.red + 0.7152f * p.bg.green + 0.0722f * p.bg.blue
            assertTrue("diseño ${p.number} fondo $lum", lum < 0.17f) // No.52 fondo medido
            val cardLum = 0.2126f * p.card.red + 0.7152f * p.card.green + 0.0722f * p.card.blue
            assertTrue("diseño ${p.number} tarjeta $cardLum", cardLum < 0.20f)
        }
    }
    @Test fun es32MasNuevaQueEs31() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.32", "2.1.4-alpha.13-es.31"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.31", "2.1.4-alpha.13-es.32"))
    }
}
