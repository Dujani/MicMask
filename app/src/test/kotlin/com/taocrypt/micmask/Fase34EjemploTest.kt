package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.EjemploTokens
import com.taocrypt.micmask.ui2.tokens
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 34: patrón del Ejemplo aplicado a los diseños 01–30. */
class Fase34EjemploTest {
    @Test fun tokensEjemploEnLos30() {
        assertEquals((1..30).toList(), DesignPalettes.map{it.number}.filter{it in 1..30}.sorted())
        DesignPalettes.drop(1).forEach { p ->
            val t = p.tokens
            assertEquals(EjemploTokens.CARD_ALPHA, t.cardSurface.alpha, 0.01f)
            assertEquals(EjemploTokens.LINE_ALPHA, t.line.alpha, 0.01f)
            assertEquals(EjemploTokens.LINE_FAINT_ALPHA, t.lineFaint.alpha, 0.01f)
            assertEquals(p.primary.red, t.line.red, 0.01f)
        }
        // No. 40: glow acumulado 24 dp (antes 14 en la No. 34)
        assertEquals(24f, EjemploTokens.GLOW_BLUR_DP, 0.01f)
        assertEquals(14f, EjemploTokens.RADIUS_CARD_DP, 0.01f)
        assertEquals(9f, EjemploTokens.RADIUS_CHIP_DP, 0.01f)
        assertEquals(12f, EjemploTokens.RADIUS_BTN_DP, 0.01f)
    }
    @Test fun es34MasNuevaQueEs33() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.34", "2.1.4-alpha.13-es.33"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.33", "2.1.4-alpha.13-es.34"))
    }
}
