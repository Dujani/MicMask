package com.taocrypt.micmask

import androidx.compose.ui.graphics.toArgb
import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.EjemploTokens
import com.taocrypt.micmask.ui2.futuristicGlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 40: diseños 0–30 futuristas realistas 300 %, sin planos ni simplificar. */
class Fase40DisenosFuturistasTest {

    @Test fun ningunDisenoPlanoNiApagado() {
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
        // Glow efectivo fuerte en los 31, también en el diseño 0 y en claros.
        assertTrue(DesignPalettes.all { futuristicGlow(it) >= 0.30f })
        assertTrue(DesignPalettes.filter { !it.light }.all { futuristicGlow(it) >= 0.48f })
        assertTrue(futuristicGlow(DesignPalettes[0]) >= 0.48f)
    }

    @Test fun relieveYGlowFuertes() {
        assertTrue(EjemploTokens.GLOW_BLUR_DP >= 24f)
        assertTrue(EjemploTokens.ACTIVE_GLOW_ALPHA >= 0.75f)
        assertTrue(EjemploTokens.INSET_GLOW_ALPHA >= 0.18f)
        assertTrue(EjemploTokens.LINE_ALPHA >= 0.58f)
        assertTrue(EjemploTokens.SCREEN_GLOW_BOTTOM_ALPHA >= 0.20f)
        assertTrue(EjemploTokens.SCREEN_GLOW_TOP_ALPHA >= 0.16f)
    }

    @Test fun coloresMedidosConservados() {
        // El material cambia, no la identidad: diseño 0 carmesí/verde neón.
        assertEquals(0xFFFF1F4D.toInt(), DesignPalettes[0].primary.toArgb())
        assertEquals(0xFF00FF9D.toInt(), DesignPalettes[0].secondary.toArgb())
        // Negros 21–30 siguen con fondo negro puro medido.
        assertTrue(DesignPalettes.drop(21).take(10).all { it.bg.red < 0.15f && it.bg.green < 0.15f && it.bg.blue < 0.2f }) // No.52 fondo oscuro medido
    }
}
