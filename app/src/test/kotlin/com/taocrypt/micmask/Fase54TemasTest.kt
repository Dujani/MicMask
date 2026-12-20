package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.FUTURISTIC_DESIGN_INDEX
import com.taocrypt.micmask.ui2.PersConfig
import com.taocrypt.micmask.ui2.resolve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 54: los temas se aplican de verdad (causa: Monet/OLED/Personalización). */
class Fase54TemasTest {
    @Test fun everyDesignResolvesToItsOwnPalette() {
        val cfg = PersConfig()
        val bgs = DesignPalettes.map { cfg.resolve(it).bg }
        val accents = DesignPalettes.map { cfg.resolve(it).accent }
        // 01-30 + Futurista: fondos y acentos propios, no uno solo pisando.
        assertTrue(bgs.toSet().size >= 28)
        assertTrue(accents.toSet().size >= 28)
        assertEquals(DesignPalettes[1].bg, cfg.resolve(DesignPalettes[1]).bg)
        assertEquals(
            DesignPalettes[FUTURISTIC_DESIGN_INDEX].primary,
            cfg.resolve(DesignPalettes[FUTURISTIC_DESIGN_INDEX]).accent,
        )
    }

    @Test fun applyingDesignClearsOverridingLayersKeepsTypography() {
        val custom = PersConfig(
            fontWeight = 700, generalScale = 110, shape = 4, roundness = 90,
            bg = 0xFF112233, card = 0xFF223344, accent = 0xFF556677,
            icon = 0xFF667788, buttonBg = 0xFF8899AA, buttonBgAlpha = 100,
            cardAlpha = 40, surfaceAlpha = 40,
        )
        val cleared = custom.forDesign()
        assertEquals(700, cleared.fontWeight)
        assertEquals(110, cleared.generalScale)
        assertEquals(0, cleared.shape)
        assertEquals(-1L, cleared.bg); assertEquals(-1L, cleared.card)
        assertEquals(-1L, cleared.accent); assertEquals(-1L, cleared.icon)
        assertEquals(0, cleared.buttonBgAlpha)
        assertEquals(100, cleared.cardAlpha); assertEquals(100, cleared.surfaceAlpha)
        // Tras limpiar, el diseño elegido manda en los colores resueltos.
        assertEquals(DesignPalettes[5].bg, cleared.resolve(DesignPalettes[5]).bg)
        assertNotEquals(custom.resolve(DesignPalettes[5]).bg, cleared.resolve(DesignPalettes[5]).bg)
    }

    @Test fun design01AssetsExist() {
        val ids = listOf(
            R.drawable.design01_logo, R.drawable.design01_gear,
            R.drawable.design01_hero_wave, R.drawable.design01_hero_mic,
            R.drawable.design01_shizuku, R.drawable.design01_cube,
            R.drawable.design01_headphones, R.drawable.design01_preset,
            R.drawable.design01_efectos, R.drawable.design01_bubbles,
            R.drawable.design01_soundboard, R.drawable.design01_sb_buttons,
            R.drawable.design01_ic_indice, R.drawable.design01_ic_proteccion,
            R.drawable.design01_ic_tono,
        )
        assertTrue(ids.all { it != 0 })
        assertEquals(ids.size, ids.toSet().size)
    }
}
