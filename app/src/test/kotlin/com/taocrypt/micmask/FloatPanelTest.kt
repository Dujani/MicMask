package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Fase 12: el panel flotante muestra los efectos preestablecidos traducidos, no el nombre de archivo. */
class FloatPanelTest {
    @Test fun efectosPreestablecidosSeTraducen() {
        val raw = listOf("大笑", "鼓掌", "欢呼", "唏嘘", "哇哦", "叮", "失败", "冷笑话", "乌鸦")
        val shown = raw.map { SoundBoard.displayName(it) }
        raw.zip(shown).forEach { (r, s) -> assertNotEquals(r, s) }
        assertEquals(raw.size, shown.toSet().size)
    }
    @Test fun sonidoPropioConservaNombre() {
        assertEquals("Mi sonido", SoundBoard.displayName("Mi sonido"))
    }
}
