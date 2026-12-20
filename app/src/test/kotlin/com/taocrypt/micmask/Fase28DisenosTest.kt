package com.taocrypt.micmask

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.taocrypt.micmask.ui2.DesignCta
import com.taocrypt.micmask.ui2.DesignMaterial
import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.DesignPattern
import com.taocrypt.micmask.ui2.DesignTypeface
import com.taocrypt.micmask.ui2.PersConfig
import com.taocrypt.micmask.ui2.resolve
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/**
 * No. 28: paquete oficial de 20 diseños numerados 01–20 clonados de las
 * imágenes de Dujani (inventario en docs/diseno-28-inventario.md).
 * Validación medible: numeración, unicidad, contraste real texto/fondo y
 * atenuado/fondo, rangos de resplandor/tipografía y resolución de colores
 * con y sin ajustes de Personalización. No afirma perfección visual: la
 * comparación final es en el dispositivo.
 */
class Fase28DisenosTest {

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance(); val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    @Test fun paqueteOficialNumerado01a20() {
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
        assertEquals(0, DesignPalettes[0].number)
        assertEquals("", DesignPalettes[0].numberLabel)
        assertEquals((1..20).toList(), DesignPalettes.drop(1).take(20).map { it.number })
        assertEquals(
            listOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10",
                "11", "12", "13", "14", "15", "16", "17", "18", "19", "20"),
            DesignPalettes.drop(1).take(20).map { it.numberLabel })
        // Orden y nombres exactos del paquete (01 Cian Violeta Neón … 20 Gris Titanio).
        assertTrue(DesignPalettes[1].name.endsWith("Cian Violeta Neón"))
        assertTrue(DesignPalettes[20].name.endsWith("Gris Titanio Amarillo Seguridad"))
        assertEquals(32, DesignPalettes.map { it.name }.toSet().size)
    }

    @Test fun cadaDisenoCompletoYUnico() {
        val pack = DesignPalettes.drop(1).take(20)
        // Combinación completa distinta: estructura + patrón + material + CTA + héroe.
        assertEquals(20, pack.map {
            listOf(it.structure, it.pattern, it.material, it.cta, it.hero, it.typeface)
        }.toSet().size)
        // Paletas medidas distintas (fondo, acento y secundario).
        assertEquals(20, pack.map { Triple(it.bg, it.primary, it.secondary) }.toSet().size)
        // Variedad real de patrones, materiales, CTA y tipografías.
        assertTrue(pack.map { it.pattern }.toSet().size >= 6)
        assertTrue(pack.all { it.material.name == "NEON_GLASS" }) // No.52 cristal futurista
        assertTrue(pack.map { it.cta }.toSet().size >= 4)
        assertTrue(pack.map { it.typeface }.toSet().size >= 3)
        assertTrue(pack.all { it.pattern != DesignPattern.NONE })
        assertEquals(0, pack.count { it.light }) // No.52
    }

    @Test fun contrasteMedibleSinTextoIlegible() {
        DesignPalettes.forEach { pal ->
            assertTrue("${pal.number} texto/fondo ${contrast(pal.text, pal.bg)}",
                contrast(pal.text, pal.bg) >= 7f)
            assertTrue("${pal.number} texto/fondoFinal ${contrast(pal.text, pal.bgEnd)}",
                contrast(pal.text, pal.bgEnd) >= 6f)
            assertTrue("${pal.number} atenuado/fondo ${contrast(pal.muted, pal.bg)}",
                contrast(pal.muted, pal.bg) >= 3.5f)
            // El acento es contorno/resplandor, no texto: basta que se distinga.
            assertTrue("${pal.number} acento/fondo ${contrast(pal.primary, pal.bg)}",
                contrast(pal.primary, pal.bg) >= 2f)
            assertTrue(pal.glowAlpha in 0.10f..0.60f)
            assertTrue(pal.letterSpacingEm in 0f..0.03f)
        }
    }

    @Test fun geometriaAcordeALaImagen() {
        // 01/02/03/04/05/07/10/11/20: botón principal angulado (cheurón).
        listOf(1, 2, 3, 4, 5, 7, 10, 11).forEach {
            assertEquals("$it", DesignCta.ANGLED, DesignPalettes[it].cta)
        }
        // 09/12/13/15/16/18/19: píldora degradada.
        listOf(9, 12, 13, 15, 16, 18, 19).forEach {
            assertEquals("$it", DesignCta.PILL, DesignPalettes[it].cta)
        }
        assertEquals(DesignCta.SHARP, DesignPalettes[14].cta)
        assertEquals(DesignCta.SHARP, DesignPalettes[20].cta)
        assertEquals(DesignPattern.HAZARD, DesignPalettes[10].pattern)
        assertEquals(DesignPattern.HAZARD, DesignPalettes[20].pattern)
        assertEquals(DesignPattern.CARBON, DesignPalettes[7].pattern)
        assertEquals(DesignMaterial.NEON_GLASS, DesignPalettes[7].material) // No.52
        assertEquals(DesignTypeface.MONO, DesignPalettes[10].typeface)
        assertEquals(DesignTypeface.MONO, DesignPalettes[20].typeface)
        assertEquals(DesignTypeface.SERIF, DesignPalettes[15].typeface)
        assertEquals(DesignTypeface.ITALIC_SANS, DesignPalettes[11].typeface)
    }

    @Test fun resolucionConPersonalizacion() {
        val pal = DesignPalettes[1]
        val base = PersConfig().resolve(pal)
        assertEquals(pal.bg, base.bg)
        assertEquals(pal.bgEnd, base.bgEnd)
        assertEquals(pal.glow, base.glow)
        assertEquals(pal.primary, base.accent)
        // Fondo fijado por el usuario: el degradado deriva de su fondo.
        val custom = PersConfig(bg = 0xFF101010).resolve(pal)
        assertEquals(Color(0xFF101010), custom.bg)
        assertTrue(custom.bgEnd != pal.bgEnd)
        // Botones sin fondo por defecto (No. 25) también en el paquete nuevo.
        assertEquals(0f, base.buttonBg.alpha, 0.001f)
    }

    @Test fun disenoActualIntacto() {
        val pal = DesignPalettes[0]
        assertEquals(DesignPattern.NONE, pal.pattern)
        assertEquals(pal.bg, pal.bgEnd)
        assertFalse(pal.structure.gradient)
    }

    @Test fun es28EsMasNuevaQueEs27() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.28", "2.1.4-alpha.13-es.27"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.27", "2.1.4-alpha.13-es.28"))
    }
}
