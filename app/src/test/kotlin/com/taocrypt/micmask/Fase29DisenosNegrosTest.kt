package com.taocrypt.micmask

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.tokens
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** No. 29: 10 diseños fondo negro 21–30 (inventario docs/diseno-29-inventario.md). */
class Fase29DisenosNegrosTest {
    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance(); val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }
    @Test fun diezNegrosNumerados21a30() {
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
        val pack = DesignPalettes.drop(21).take(10)
        assertEquals((21..30).toList(), pack.map { it.number })
        assertEquals((21..30).map { it.toString() }, pack.map { it.numberLabel })
        assertTrue(pack[0].name.endsWith("Cian Violeta Negro"))
        assertTrue(pack[9].name.endsWith("Menta Zafiro Negro"))
        assertEquals(10, pack.map { it.name }.toSet().size)
        // Fondo negro puro medido en las 10 referencias; no claros.
        assertTrue(pack.all { it.bg.red < 0.15f && it.bg.green < 0.15f && it.bg.blue < 0.2f && !it.light }) // No.52 fondo oscuro medido
        // Tokens completos y distintos: superficie/acento/secundario/estructura.
        assertEquals(10, pack.map { Triple(it.card, it.primary, it.secondary) }.toSet().size)
        assertTrue(pack.all { it.pattern.name != "NONE" && it.glowAlpha in 0.10f..0.60f })
        assertTrue(pack.all { it.structure.borderDp > 0f && it.structure.cornerDp > 0f })
    }
    @Test fun contrasteSobreNegro() {
        DesignPalettes.drop(21).take(10).forEach { pal ->
            assertTrue("${pal.number}", contrast(pal.text, pal.bg) >= 7f)
            assertTrue("${pal.number}", contrast(pal.muted, pal.bg) >= 3.5f)
            assertTrue("${pal.number}", contrast(pal.primary, pal.bg) >= 2f)
        }
    }
    @Test fun tokensUnicosConEstados() {
        DesignPalettes.drop(21).take(10).forEach { pal ->
            val tk = pal.tokens
            assertEquals(pal, tk.palette)
            assertEquals(pal.primary, tk.border)
            assertEquals(pal.secondary, tk.selected)
            assertTrue(tk.pressed.alpha < 1f && tk.disabled.alpha < 0.5f)
            assertTrue(tk.shadow.alpha in 0.05f..0.35f)
        }
    }
    @Test fun es29MasNuevaQueEs28() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.29", "2.1.4-alpha.13-es.28"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.28", "2.1.4-alpha.13-es.29"))
    }
}
