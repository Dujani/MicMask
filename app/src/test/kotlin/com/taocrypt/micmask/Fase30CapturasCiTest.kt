package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 30: capturas visuales en CI (emulador efímero) diseños 21–30. */
class Fase30CapturasCiTest {
    @Test fun diseños21a30Capturables() {
        // Índices que usa el extra visual_design en el emulador de CI.
        assertEquals((21..30).toList(), DesignPalettes.drop(21).take(10).map { it.number })
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
    }
    @Test fun visualCiInactivoPorDefecto() {
        assertFalse(VisualCi.active)
        assertEquals(null, VisualCi.screen)
    }
    @Test fun es30MasNuevaQueEs29() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.30", "2.1.4-alpha.13-es.29"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.29", "2.1.4-alpha.13-es.30"))
    }
}
