package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalImportTest {
    private fun head(vararg b: Int) = ByteArray(b.size) { b[it].toByte() }

    @Test fun zipEsFlujoPrincipal() {
        val d = UniversalImport.detect("voz.zip", head(0x50, 0x4B, 3, 4, 0, 0), 1000)
        assertEquals(UniversalImport.Verdict.ZIP_PACKAGE, d.verdict)
    }
    @Test fun zipDisfrazadoMandaCabecera() {
        val d = UniversalImport.detect("voz.bin", head(0x50, 0x4B, 3, 4, 0, 0), 1000)
        assertEquals(UniversalImport.Verdict.ZIP_PACKAGE, d.verdict)
        assertTrue(d.extensionMismatch)
    }
    @Test fun pthContenedorConvierte() {
        val d = UniversalImport.detect("voz.pth", head(0x50, 0x4B, 3, 4, 0, 0), 1000)
        assertEquals(UniversalImport.Verdict.CONVERT_PTH, d.verdict)
    }
    @Test fun ggufIncompatible() {
        val d = UniversalImport.detect("modelo.gguf", "GGUF".toByteArray() + head(3, 0, 0, 0), 1000)
        assertEquals(UniversalImport.Format.GGUF, d.format)
        assertEquals(UniversalImport.Verdict.INCOMPATIBLE, d.verdict)
    }
    @Test fun safetensorsIncompatible() {
        val json = "{\"w\":{\"dtype\":\"F32\"}}".toByteArray()
        val h = ByteArray(8) { ((json.size.toLong() shr (8 * it)) and 0xFF).toByte() } + json
        val d = UniversalImport.detect("voz.safetensors", h, (8 + json.size + 400).toLong())
        assertEquals(UniversalImport.Format.SAFETENSORS, d.format)
        assertEquals(UniversalImport.Verdict.INCOMPATIBLE, d.verdict)
    }
    @Test fun faissIndexConvierte() {
        val d = UniversalImport.detect("voz.index", "IxF2".toByteArray() + head(0, 0, 0, 0), 1000)
        assertEquals(UniversalImport.Verdict.CONVERT_INDEX, d.verdict)
    }
    @Test fun indexFalsoRechazado() {
        val d = UniversalImport.detect("voz.index", head(1, 2, 3, 4, 5), 1000)
        assertEquals(UniversalImport.Verdict.INCOMPATIBLE, d.verdict)
    }
    @Test fun pickleCkptNuncaSeEjecutaNiConvierte() {
        val d = UniversalImport.detect("modelo.ckpt", head(0x80, 4, 0x95, 0), 1000)
        assertEquals(UniversalImport.Format.PICKLE, d.format)
        assertEquals(UniversalImport.Verdict.INCOMPATIBLE, d.verdict)
    }
    @Test fun onnxSeComprueba() {
        val d = UniversalImport.detect("voz.onnx", head(0x08, 8, 0x12, 0), 1000)
        assertEquals(UniversalImport.Verdict.CHECK_ONNX, d.verdict)
    }
    @Test fun catalogoPesosReales() {
        assertTrue(UniversalImport.CATALOG.all { it.sizeBytes > 0 })
        assertEquals(828_667_325L, UniversalImport.CATALOG.first { it.engine.startsWith("Chatterbox") }.sizeBytes)
        assertEquals(73_853_418L, UniversalImport.CATALOG.first { it.nameKey.contains("实时") }.sizeBytes)
    }
}
