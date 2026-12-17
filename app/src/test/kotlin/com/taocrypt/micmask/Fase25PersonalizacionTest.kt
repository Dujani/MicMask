package com.taocrypt.micmask

import com.taocrypt.micmask.repo.BaseModels
import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.PERS_CAT_BUTTON
import com.taocrypt.micmask.ui2.PERS_CAT_DESC
import com.taocrypt.micmask.ui2.PERS_CAT_TITLE
import com.taocrypt.micmask.ui2.PersConfig
import com.taocrypt.micmask.ui2.PersProfile
import com.taocrypt.micmask.ui2.PersSection
import com.taocrypt.micmask.ui2.androidCornerDp
import com.taocrypt.micmask.ui2.compactionFactor
import com.taocrypt.micmask.ui2.effectiveWeight
import com.taocrypt.micmask.ui2.resolve
import com.taocrypt.micmask.ui2.scaledSp
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 25: Personalización unificada, actualización con la app abierta y
 *  Corregir/Descargar modelos base de Samples. */
class Fase25PersonalizacionTest {

    @Test fun defaultsButtonsHaveNoBackground() {
        val cfg = PersConfig()
        assertEquals(0, cfg.buttonBgAlpha)
        val colors = cfg.resolve(DesignPalettes[0])
        assertEquals(0f, colors.buttonBg.alpha, 0.001f)
        // Al subir el relleno a 100 el fondo es sólido; a 50, mitad.
        assertEquals(1f, cfg.copy(buttonBgAlpha = 100).resolve(DesignPalettes[0]).buttonBg.alpha, 0.001f)
        assertEquals(0.5f, cfg.copy(buttonBgAlpha = 50).resolve(DesignPalettes[0]).buttonBg.alpha, 0.01f)
    }

    @Test fun normalizationClampsEveryControl() {
        val cfg = PersConfig(
            fontFamily = 99, fontStyle = -1, fontWeight = 5000, generalScale = 500,
            titleScale = 1, descScale = 999, buttonScale = 0, letterSpacing = 999,
            compaction = 9, shape = 9, roundness = 250, borderScale = 9999,
            buttonBgAlpha = 250, cardAlpha = -5, surfaceAlpha = 101,
        ).normalized()
        assertEquals(4, cfg.fontFamily); assertEquals(0, cfg.fontStyle)
        assertEquals(900, cfg.fontWeight); assertEquals(140, cfg.generalScale)
        assertEquals(70, cfg.titleScale); assertEquals(150, cfg.descScale)
        assertEquals(70, cfg.buttonScale); assertEquals(25, cfg.letterSpacing)
        assertEquals(2, cfg.compaction); assertEquals(4, cfg.shape)
        assertEquals(100, cfg.roundness); assertEquals(300, cfg.borderScale)
        assertEquals(100, cfg.buttonBgAlpha); assertEquals(0, cfg.cardAlpha)
        assertEquals(100, cfg.surfaceAlpha)
    }

    @Test fun configCodecRoundTripAndRejectsGarbage() {
        val cfg = PersConfig(
            fontFamily = 2, fontStyle = 3, fontWeight = 650, generalScale = 110,
            titleScale = 120, descScale = 90, buttonScale = 130, letterSpacing = 8,
            compaction = 0, shape = 4, roundness = 75, borderScale = 180,
            bg = 0xFF101018, accent = 0xFF00FF9D, buttonBg = 0xFFFF1F4D,
            buttonBgAlpha = 35, cardAlpha = 80, surfaceAlpha = 60,
        )
        assertEquals(cfg, PersConfig.decode(cfg.encode()))
        assertNull(PersConfig.decode(null))
        assertNull(PersConfig.decode(""))
        assertNull(PersConfig.decode("basura"))
        assertNull(PersConfig.decode("1,2,3;-1;0,100,100"))
    }

    @Test fun fontCategoriesCompactionAndWeight() {
        val cfg = PersConfig(titleScale = 150, descScale = 50, buttonScale = 120, fontWeight = 600)
        assertEquals(30f, cfg.scaledSp(20f, PERS_CAT_TITLE), 0.001f)
        assertEquals(7f, cfg.scaledSp(14f, PERS_CAT_DESC), 0.001f)
        assertEquals(20.4f, cfg.scaledSp(17f, PERS_CAT_BUTTON), 0.001f)
        // Automático: descripciones pequeñas, títulos grandes.
        assertEquals(7f, cfg.scaledSp(14f), 0.001f)
        assertEquals(30f, cfg.scaledSp(20f), 0.001f)
        assertEquals(0.88f, PersConfig(compaction = 0).compactionFactor(), 0.001f)
        assertEquals(1f, PersConfig(compaction = 1).compactionFactor(), 0.001f)
        assertEquals(1.14f, PersConfig(compaction = 2).compactionFactor(), 0.001f)
        assertEquals(600, cfg.effectiveWeight(400))
        assertEquals(900, cfg.effectiveWeight(700))
        // Negrita / negrita cursiva fuerzan al menos 700.
        assertTrue(PersConfig(fontStyle = 2).effectiveWeight(400) >= 700)
        assertTrue(PersConfig(fontStyle = 3).effectiveWeight(400) >= 700)
    }

    @Test fun shapeRoundnessMapsToAndroidCorners() {
        assertEquals(0f, PersConfig(shape = 1, roundness = 0).androidCornerDp(12f), 0.001f)
        assertEquals(4f, PersConfig(shape = 1, roundness = 100).androidCornerDp(12f), 0.001f)
        assertEquals(16f, PersConfig(shape = 2, roundness = 100).androidCornerDp(12f), 0.001f)
        assertEquals(32f, PersConfig(shape = 3, roundness = 100).androidCornerDp(12f), 0.001f)
        assertEquals(12f, PersConfig(shape = 0, roundness = 50).androidCornerDp(12f), 0.001f)
        assertEquals(0f, PersConfig(shape = 0, roundness = 0).androidCornerDp(12f), 0.001f)
    }

    @Test fun profileSaveExportImportRoundTrip() {
        val profile = PersProfile(
            name = "Mi perfil ñ",
            designIndex = 3,
            global = PersConfig(shape = 4, roundness = 80, buttonBgAlpha = 20),
            sections = mapOf(
                PersSection.VOICE to PersConfig(compaction = 0, generalScale = 90),
                PersSection.FLOATING to PersConfig(fontFamily = 3, surfaceAlpha = 70),
            ),
        )
        assertEquals(profile, PersProfile.decode(profile.encode()))
        assertEquals(profile, PersProfile.importText(profile.exportText()))
        assertNull(PersProfile.importText("{}"))
        assertNull(PersProfile.importText("{\"format\":\"otro\",\"version\":1}"))
        assertNull(PersProfile.decode("basura"))
    }

    @Test fun colorInheritVersusOverride() {
        val pal = DesignPalettes[0]
        val inherited = PersConfig().resolve(pal)
        assertEquals(pal.bg, inherited.bg)
        assertEquals(pal.primary, inherited.contour)
        val custom = PersConfig(bg = 0xFF000000, contour = 0xFF00FF9D, cardAlpha = 50).resolve(pal)
        assertEquals(0f, custom.bg.red, 0.001f)
        assertEquals(1f, custom.contour.green, 0.001f)
        assertEquals(0.5f, custom.card.alpha, 0.01f)
    }

    @Test fun updateCheckDueLogic() {
        // Primera vez y tras el intervalo: toca. Antes: no.
        assertTrue(Updater.shouldCheck(1_000_000, 0, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertFalse(Updater.shouldCheck(1_000_000, 990_000, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertTrue(Updater.shouldCheck(1_000_000, 900_000, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        // Automático apagado o descarga/comprobación en curso: nunca.
        assertFalse(Updater.shouldCheck(1_000_000, 0, Updater.MIN_INTERVAL_MS, auto = false, busy = false))
        assertFalse(Updater.shouldCheck(1_000_000, 0, Updater.MIN_INTERVAL_MS, auto = true, busy = true))
        assertEquals(180_000L, Updater.PERIODIC_MS)
        assertEquals(30_000L, Updater.MIN_INTERVAL_MS) // No. 28: primer plano/pantalla a los 30 s
    }

    @Test fun laterDoesNotRepeatButNewerVersionShows() {
        val es25 = "v2.1.4-alpha.13-es.25"
        val es26 = "v2.1.4-alpha.13-es.26"
        assertTrue(Updater.shouldAutoShow(es25, skipped = null, dismissed = null))
        // Más tarde en la sesión: esa versión no se repite…
        assertFalse(Updater.shouldAutoShow(es25, skipped = null, dismissed = es25))
        // …pero una posterior sí se detecta y se muestra.
        assertTrue(Updater.shouldAutoShow(es26, skipped = null, dismissed = es25))
        assertTrue(Updater.isNewer(es26, es25))
        // Saltada por el usuario: no sale.
        assertFalse(Updater.shouldAutoShow(es25, skipped = es25, dismissed = null))
    }

    @Test fun baseRepairPlanOnlyTouchesBrokenUnlessReinstall() {
        val statuses = listOf(
            BaseModels.FileStatus("hubert_dyn8.onnx", ok = true, detail = "ok"),
            BaseModels.FileStatus("rmvpe_q8.onnx", ok = false, detail = "missing"),
            BaseModels.FileStatus(ModelStore.NET_G, ok = false, detail = "sha256"),
        )
        // Corregir: solo faltante/dañado.
        assertEquals(listOf("rmvpe_q8.onnx", ModelStore.NET_G),
            BaseModels.planRepair(statuses, reinstall = false))
        // Descargar: reinstala los tres limpios.
        assertEquals(BaseModels.CONVERSION_NAMES,
            BaseModels.planRepair(statuses, reinstall = true))
        assertEquals(3, BaseModels.CONVERSION_NAMES.size)
        // Todo bien: Corregir no descarga nada.
        assertTrue(BaseModels.planRepair(
            statuses.map { it.copy(ok = true) }, reinstall = false).isEmpty())
    }
}
