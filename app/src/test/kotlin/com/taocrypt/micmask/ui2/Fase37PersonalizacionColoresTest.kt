package com.taocrypt.micmask.ui2

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class Fase37PersonalizacionColoresTest {
    private val pal = DesignPalettes[0]
    private val monet = PersColors(
        bg = Color(0xFF101820), bgEnd = Color(0xFF182028), card = Color(0xFF202830),
        surface = Color(0xFF182028), text = Color(0xFFE8F0F8), muted = Color(0xFFA8B8C8),
        accent = Color(0xFF40C8FF), accentDark = Color(0xFF104060), icon = Color(0xFF40C8FF),
        contour = Color(0xFF40C8FF), glow = Color(0xFF40C8FF), buttonBg = Color(0xFF40C8FF),
        buttonText = Color(0xFFE8F0F8), light = false,
    )

    @Test fun customColorsWinOverDesignAndMonet() {
        val cfg = PersConfig(
            bg = 0xFF112233, card = 0xFF223344, text = 0xFF334455, muted = 0xFF445566,
            accent = 0xFF556677, icon = 0xFF667788, contour = 0xFF778899,
            buttonBg = 0xFF8899AA, buttonText = 0xFF99AABB, buttonBgAlpha = 100,
        )
        val c = cfg.resolve(pal, monet)
        assertEquals(Color(0xFF112233), c.bg)
        assertEquals(Color(0xFF223344), c.card)
        assertEquals(Color(0xFF334455), c.text)
        assertEquals(Color(0xFF445566), c.muted)
        assertEquals(Color(0xFF556677), c.accent)
        assertEquals(Color(0xFF667788), c.icon)
        assertEquals(Color(0xFF778899), c.contour)
        assertEquals(Color(0xFF8899AA), c.buttonBg)
        assertEquals(Color(0xFF99AABB), c.buttonText)
    }

    @Test fun inheritUsesMonetWhenEnabledElseDesign() {
        val inheritedMonet = PersConfig().resolve(pal, monet)
        assertEquals(monet.bg, inheritedMonet.bg)
        assertEquals(monet.accent, inheritedMonet.accent)
        assertEquals(monet.text, inheritedMonet.text)
        val inheritedDesign = PersConfig().resolve(pal, null)
        assertEquals(pal.bg, inheritedDesign.bg)
        assertEquals(pal.primary, inheritedDesign.accent)
    }

    @Test fun pureBlackOledOverridesBackground() {
        // No. 48 (A56): OLED solo sobre fondo heredado; el fondo explícito de
        // Personalización manda y ya no lo pisa OLED en silencio.
        val inherited = PersConfig().resolve(pal, monet, oled = true)
        assertEquals(Color.Black, inherited.bg)
        val explicit = PersConfig(bg = 0xFF334455).resolve(pal, monet, oled = true)
        assertEquals(Color(0xFF334455), explicit.bg)
    }

    @Test fun customColorRoundTripsPersistence() {
        val cfg = PersConfig(accent = 0xFF123ABC, buttonBg = 0xFFABC123, buttonBgAlpha = 100)
        assertEquals(cfg, PersConfig.decode(cfg.encode()))
    }
}
