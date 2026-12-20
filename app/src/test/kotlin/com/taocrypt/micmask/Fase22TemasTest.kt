package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 22: 21 diseños y diálogo de actualización automático en la interfaz principal. */
class Fase22TemasTest {
    @Test fun veintiunDisenosUnicos() {
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
        assertEquals(32, DesignPalettes.map { it.name }.toSet().size)
        assertTrue(DesignPalettes.all { it.desc.isNotBlank() })
        assertEquals(0, DesignPalettes.count { it.light }) // No.52: cristal oscuro futurista en los 30
    }

    @Test fun modeloComercialRedMagic() {
        assertEquals("10 Pro (NX789J)", DeviceBrand.modelName("NX789J"))
        assertEquals("SM-S928B", DeviceBrand.modelName("SM-S928B"))
    }

    @Test fun automaticoPrivacidadPrimero() {
        assertEquals(AutoEnv.Choice.LOCAL,
            AutoEnv.decide(true, true, true, "casa", "h", true, 100).choice)
        assertEquals(AutoEnv.Choice.LOCAL,
            AutoEnv.decide(false, false, true, "casa", "h", true, 100).choice)
        assertEquals(AutoEnv.Choice.NUBE,
            AutoEnv.decide(false, true, true, "casa", "h", true, 100).choice)
        assertEquals(AutoEnv.Choice.ONLINE,
            AutoEnv.decide(false, true, true, "sin-servidor", "", false, -1, priority = 1).choice)
        assertEquals(AutoEnv.Choice.LOCAL,
            AutoEnv.decide(false, true, false, "sin-servidor", "", false, -1).choice)
    }

    @Test fun dialogoAutomaticoSalvoSaltadoOPospuesto() {
        assertTrue(Updater.shouldAutoShow("v2.1.4-alpha.13-es.22", null, null))
        assertFalse(Updater.shouldAutoShow("v2.1.4-alpha.13-es.22", "v2.1.4-alpha.13-es.22", null))
        assertFalse(Updater.shouldAutoShow("v2.1.4-alpha.13-es.22", null, "v2.1.4-alpha.13-es.22"))
        assertTrue(Updater.shouldAutoShow("v2.1.4-alpha.13-es.23", null, "v2.1.4-alpha.13-es.22"))
        assertFalse(Updater.shouldAutoShow("", null, null))
    }
}
