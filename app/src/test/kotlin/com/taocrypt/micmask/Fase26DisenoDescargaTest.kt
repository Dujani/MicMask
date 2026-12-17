package com.taocrypt.micmask

import com.taocrypt.micmask.repo.ResumableDownload
import com.taocrypt.micmask.ui2.shapeCutPx
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 26: adaptación al diseño, mayúsculas, peso/velocidad/ETA de descarga. */
class Fase26DisenoDescargaTest {

    @Test fun bevelCutIsCappedInDpNotPercentOfWidth() {
        // Tarjeta alta de 340 dp de ancho (densidad 2.625): antes el bisel era
        // 18 % del ancho (~61 dp) y cortaba el título; ahora son 18 dp.
        val cut = shapeCutPx(18f, 2.625f, 340f * 2.625f, 900f * 2.625f)
        assertEquals(18f * 2.625f, cut, 0.01f)
        // En un botón bajo el tope del 22 % del lado menor manda.
        val small = shapeCutPx(18f, 2.625f, 120f * 2.625f, 48f * 2.625f)
        assertEquals(48f * 2.625f * 0.22f, small, 0.01f)
        assertEquals(0f, shapeCutPx(0f, 2.625f, 100f, 100f), 0.001f)
    }

    @Test fun uppercaseProtectsTechnicalTokens() {
        assertEquals(
            "FALTAN MODELOS BASE (hubert_dyn8.onnx, rmvpe_q8.onnx); DESCARGA Y VUELVE.",
            I18n.uppercaseUi("Faltan modelos base (hubert_dyn8.onnx, rmvpe_q8.onnx); descarga y vuelve."),
        )
        assertEquals(
            "ABRE https://example.com/MicMask Y com.taocrypt.micmask AHORA {0}",
            I18n.uppercaseUi("Abre https://example.com/MicMask y com.taocrypt.micmask ahora {0}"),
        )
        assertEquals("SAMPLES DE LA VOZ", I18n.uppercaseUi("Samples de la voz"))
        assertEquals("", I18n.uppercaseUi(""))
    }

    @Test fun downloadWeightSpeedAndEta() {
        assertEquals("123.3", ResumableDownload.mb(123_262_434L))
        assertEquals("0.0", ResumableDownload.mb(0L))
        assertEquals(10L, ResumableDownload.etaSec(0L, 100_000_000L, 10_000_000L))
        assertEquals(0L, ResumableDownload.etaSec(100L, 100L, 10L))
        assertEquals(-1L, ResumableDownload.etaSec(0L, 100L, 0L))
        assertEquals("45 s", ResumableDownload.etaText(45L))
        assertEquals("3 min 20 s", ResumableDownload.etaText(200L))
        assertEquals("—", ResumableDownload.etaText(-1L))
    }

    @Test fun speedSmoothingUsesRealSamples() {
        // 10 MB en 1 s = 10 MB/s; sin avance de reloj se conserva la anterior.
        assertEquals(10_000_000L, ResumableDownload.smoothSpeed(0L, 0L, 0L, 10_000_000L, 1000L))
        assertEquals(5L, ResumableDownload.smoothSpeed(5L, 0L, 1000L, 10L, 1100L))
        val smoothed = ResumableDownload.smoothSpeed(9_000_000L, 0L, 0L, 12_000_000L, 1000L)
        assertTrue(smoothed in 9_000_000L..12_000_000L)
    }
}
