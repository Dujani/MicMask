package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignCardShape
import com.taocrypt.micmask.ui2.DesignIconShape
import com.taocrypt.micmask.ui2.DesignNavShape
import com.taocrypt.micmask.ui2.DesignPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 24: los 21 diseños son completos (estructura), no solo color. */
class Fase24DesignsTest {

    @Test fun veintiunaCombinacionesEstructuralesUnicas() {
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
        // Combinación estructural completa distinta en cada diseño.
        assertTrue(DesignPalettes.map { it.structure }.toSet().size >= 21)
        // Y también el triple forma de tarjeta + forma de icono + navegación.
        assertTrue(DesignPalettes.map {
            Triple(it.structure.cardShape, it.structure.iconShape, it.structure.navShape)
        }.toSet().size >= 21)
    }

    @Test fun disenoCeroActualIntacto() {
        val s = DesignPalettes[0].structure
        assertEquals(DesignCardShape.CUT, s.cardShape)
        assertEquals(DesignIconShape.HEXAGON, s.iconShape)
        assertEquals(DesignNavShape.HEX_ITEMS, s.navShape)
        assertEquals(1.0f, s.borderDp, 0.0f)
        assertEquals(14f, s.cardPaddingDp, 0.0f)
        assertEquals(1.0f, s.densityScale, 0.0f)
        assertEquals(1.0f, s.typeScale, 0.0f)
        assertEquals(1.0f, s.titleScale, 0.0f)
        assertEquals(700, s.titleWeight)
        assertFalse(s.gradient)
    }

    @Test fun estructuraAcordeAlNombre() {
        // Índices según el orden de DesignPalettes (fase 22).
        val gaming = DesignPalettes[5].structure
        assertEquals(DesignCardShape.SHARP, gaming.cardShape)
        assertEquals(900, gaming.titleWeight)

        val cristalClaro = DesignPalettes[6].structure
        assertEquals(DesignCardShape.ROUND, cristalClaro.cardShape)
        assertEquals(DesignIconShape.CIRCLE, cristalClaro.iconShape)
        assertFalse(DesignPalettes[6].light) // No.52 imagen cristal oscuro

        val militar = DesignPalettes[10].structure
        assertEquals(DesignCardShape.SHARP, militar.cardShape)
        // No. 28: en la imagen táctica los iconos van en hexágono.
        assertEquals(DesignIconShape.HEXAGON, militar.iconShape)
        assertEquals(DesignNavShape.SHARP_BAR, militar.navShape)
        assertTrue(militar.gradient) // No.52 degradado cristal

        val pastel = DesignPalettes[13].structure
        assertEquals(DesignCardShape.PILL, pastel.cardShape)
        assertEquals(DesignNavShape.PILL_BAR, pastel.navShape)
        assertFalse(DesignPalettes[13].light) // No.52

        val samurai = DesignPalettes[14].structure
        assertEquals(DesignCardShape.SHARP, samurai.cardShape)
        assertTrue(samurai.gradient) // No.52

        val ejecutivo = DesignPalettes[17].structure
        assertTrue(ejecutivo.gradient) // No.52
        assertTrue(ejecutivo.titleWeight <= 700)
        // No. 28: tarjetas biseladas como en la imagen ejecutiva.
        assertTrue(ejecutivo.cornerDp <= 16f)
    }

    @Test fun variedadRealDeFormas() {
        assertTrue(DesignPalettes.map { it.structure.cardShape }.toSet().size >= 7)
        assertTrue(DesignPalettes.map { it.structure.iconShape }.toSet().size >= 8)
        assertTrue(DesignPalettes.map { it.structure.navShape }.toSet().size >= 6)
        assertTrue(DesignPalettes.any { it.structure.gradient })
        assertTrue(DesignPalettes.any { !it.structure.gradient })
    }

    @Test fun rangosSanosSinRomperLetraUniforme() {
        DesignPalettes.forEach { pal ->
            val s = pal.structure
            assertTrue(s.borderDp in 0.5f..2.5f)
            assertTrue(s.cardPaddingDp in 10f..20f)
            // Variación leve: ni la densidad ni la letra base se disparan.
            assertTrue(s.densityScale in 0.90f..1.10f)
            assertTrue(s.typeScale in 0.95f..1.05f)
            assertTrue(s.titleScale in 0.90f..1.10f)
            assertTrue(s.titleWeight in 400..900 && s.titleWeight % 100 == 0)
            assertTrue(s.cornerDp in 0f..32f)
        }
    }
}
