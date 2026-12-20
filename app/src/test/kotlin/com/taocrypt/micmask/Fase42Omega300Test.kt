package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignMaterial
import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.OmegaQuality
import com.taocrypt.micmask.ui2.OmegaVisual
import com.taocrypt.micmask.ui2.omegaMaterialProfile
import com.taocrypt.micmask.ui2.omegaQuality
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 42 OMEGA 300: adaptador visual, perfiles y novedades. */
class Fase42Omega300Test {

    @Test fun motoresExternosFijadosEIntegrados() {
        assertEquals(5, OmegaVisual.embeddedEngines.size)
        assertTrue(OmegaVisual.embeddedEngines.any { it == "dev.chrisbanes.haze:haze-materials:1.7.3" })
        assertTrue(OmegaVisual.embeddedEngines.any { it == "top.yukonga.miuix.kmp:miuix-blur:0.9.4" })
        assertTrue(OmegaVisual.embeddedEngines.any { it == "com.airbnb.android:lottie-compose:6.7.1" })
        assertTrue(OmegaVisual.embeddedEngines.any { it == "io.github.sceneview:sceneview:4.81.0" })
    }

    @Test fun calidadVisualSeReduceSinTocarFunciones() {
        assertEquals(OmegaQuality.FULL, omegaQuality(sdkInt = 36, visualCi = false))
        assertEquals(OmegaQuality.REDUCED, omegaQuality(sdkInt = 31, visualCi = false))
        assertEquals(OmegaQuality.STATIC, omegaQuality(sdkInt = 26, visualCi = false))
        assertEquals(OmegaQuality.STATIC, omegaQuality(sdkInt = 36, visualCi = true))
    }

    @Test fun cadaMaterialTienePerfilPropio() {
        val profiles = DesignMaterial.entries.map { omegaMaterialProfile(it) }
        assertEquals(DesignMaterial.entries.size, profiles.toSet().size)
        assertTrue(profiles.all { it.textureAlpha > 0f && it.sheenAlpha > 0f && it.bevelAlpha > 0f })
        // Los 30 diseños oficiales siguen presentes, más el diseño 0.
        assertEquals((0..30).toList() + 162, DesignPalettes.map { it.number })
    }

    @Test fun whatsNew42Numerado() {
        val notes = WhatsNew.notes()
        assertTrue(notes.any { it.contains("42") && it.contains("OMEGA 300") })
        assertTrue(notes.any { it.contains("42") && (it.contains("LOTTIE") || it.contains("CRISTAL")) })
    }
}
