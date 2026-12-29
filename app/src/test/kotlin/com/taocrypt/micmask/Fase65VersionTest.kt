package com.taocrypt.micmask

import com.taocrypt.micmask.update.Updater
import com.taocrypt.micmask.update.UpstreamNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 65: la versión visible del fork pasa a 3.0.2-alpha.4-es.65, la
 * misma base oficial integrada desde la No. 64 más la numeración del
 * fork. Desde la No. 64 (2.1.4-alpha.13-es.64, vc269) se detecta como
 * nueva por etiqueta y por versionCode 270, gana como la más reciente
 * entre las etiquetas antiguas del Atom, y el aviso del proyecto
 * original no repite la alpha.4: solo avisa una oficial mayor.
 */
class Fase65VersionTest {

    private val instalada64 = "2.1.4-alpha.13-es.64"
    private val instalada65 = "3.0.2-alpha.4-es.65"
    private val etiqueta65 = "v3.0.2-alpha.4-es.65"

    @Test fun desdeEs64SeDetectaComoNueva() {
        assertTrue(Updater.isNewer(etiqueta65, instalada64))
        assertTrue(Updater.isNewerRelease(etiqueta65, 270, instalada64, 269))
        assertFalse(Updater.isNewerRelease(etiqueta65, 270, instalada65, 270))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.64", instalada65))
    }

    @Test fun ganaComoLaMasRecienteEntreEtiquetasAntiguas() {
        val tags = listOf(
            "v2.1.4-alpha.13-es.64", "v2.1.4-alpha.13-es.63",
            "v2.1.4-alpha.13-es.62", etiqueta65)
        assertEquals(etiqueta65, Updater.bestTag(tags, beta = true))
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v3.0.2-alpha.4-es.65/update.json",
            Updater.updateJsonUrl(etiqueta65))
    }

    @Test fun avisoOriginalNoRepiteAlpha4() {
        assertEquals("v3.0.2-alpha.4", UpstreamNotice.INTEGRATED_BASE)
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.4", seen = null, installed = instalada65))
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = null, installed = instalada65))
        assertTrue(UpstreamNotice.shouldShow("v3.0.2-alpha.5", seen = null, installed = instalada65))
        assertTrue(UpstreamNotice.shouldShow("v3.0.2", seen = null, installed = instalada65))
    }
}
