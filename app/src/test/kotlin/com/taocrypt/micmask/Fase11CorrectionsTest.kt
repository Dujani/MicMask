package com.taocrypt.micmask

import com.taocrypt.micmask.repo.BaseModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Correcciones es.11 (2026-12-16): modelos base fijados, presets por paquete, progreso real. */
class Fase11CorrectionsTest {

    @Test fun baseModelsPinned() {
        assertEquals(2, BaseModels.FILES.size)
        assertEquals(221842176L, BaseModels.totalSize)
        val hubert = BaseModels.FILES[0]
        assertEquals("hubert_dyn8.onnx", hubert.name)
        assertEquals(123262434L, hubert.size)
        assertEquals(64, hubert.sha256.length)
        assertEquals(8, hubert.sources[0].size)
        val rmvpe = BaseModels.FILES[1]
        assertEquals("rmvpe_q8.onnx", rmvpe.name)
        assertEquals(98579742L, rmvpe.size)
        assertEquals(6, rmvpe.sources[0].size)
        // Cada archivo tiene espejo entero de respaldo
        assertTrue(BaseModels.FILES.all { it.sources.size == 2 && it.sources[1].size == 1 })
    }

    @Test fun packageValidation() {
        assertTrue(LocalStudio.isPackageName("com.whatsapp"))
        assertTrue(LocalStudio.isPackageName("com.activision.callofduty.shooter"))
        assertTrue(LocalStudio.isPackageName("com.discord"))
        assertFalse(LocalStudio.isPackageName("WhatsApp"))
        assertFalse(LocalStudio.isPackageName("COD Mobile"))
        assertFalse(LocalStudio.isPackageName("com whatsapp"))
        assertFalse(LocalStudio.isPackageName(""))
        assertEquals("com.whatsapp", LocalStudio.normalizePackage("  com.whatsapp "))
        assertNull(LocalStudio.normalizePackage("whatsapp"))
    }

    @Test fun suggestedPackagesAreReal() {
        val m = LocalStudio.SUGGESTED_PACKAGES.toMap()
        assertEquals("com.activision.callofduty.shooter", m["COD Mobile"])
        assertEquals("com.whatsapp", m["WhatsApp"])
        assertEquals("com.discord", m["Discord"])
        assertTrue(m.values.all { LocalStudio.isPackageName(it) })
    }

    @Test fun presetRoundTripWithLabelAndLegacy() {
        val list = listOf(LocalStudio.AppPreset("com.whatsapp", "voz", 1f, 0.3f, 0.33f, "WhatsApp"))
        assertEquals(list, LocalStudio.decodeAppPresets(LocalStudio.encodeAppPresets(list)))
        // Formato antiguo sin etiqueta sigue leyéndose
        val legacy = LocalStudio.decodeAppPresets("COD Mobile\tvoz\t0.0\t0.3\t0.33")
        assertEquals(1, legacy.size); assertEquals("", legacy[0].label)
    }

    @Test fun deviceBrandDetected() {
        assertEquals("RedMagic", DeviceBrand.brand("nubia", "nubia", "NX769J"))
        assertEquals("Samsung", DeviceBrand.brand("samsung", "samsung", "SM-S928B"))
        assertEquals("Xiaomi", DeviceBrand.brand("Xiaomi", "Redmi", "2312DRA50G"))
        assertEquals("Huawei", DeviceBrand.brand("HUAWEI", "HUAWEI", "ALN-AL00"))
        assertEquals("Android", DeviceBrand.brand("", "", ""))
    }

    @Test fun importPercentRealAndMonotonic() {
        assertEquals(0, ZipImport.percent(0, 1000, 0))
        assertEquals(47, ZipImport.percent(500, 1000, 0))
        assertEquals(95, ZipImport.percent(1000, 1000, 0))
        assertEquals(95, ZipImport.percent(2000, 1000, 0))
        assertEquals(60, ZipImport.percent(100, 1000, 60))  // nunca retrocede
        assertEquals(33, ZipImport.percent(100, 0, 33))      // sin total, conserva
    }
}
