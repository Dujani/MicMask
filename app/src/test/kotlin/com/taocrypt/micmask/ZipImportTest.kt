package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Importación ZIP validada (fork en español): ZIP válido, zip-slip, sin modelo, corrupto y límites. */
class ZipImportTest {

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, data) in entries) {
                z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test fun validVoiceZip() {
        val bytes = zip(
            "mi-voz/mi-voz.pth" to ByteArray(100) { 1 },
            "mi-voz/mi-voz.index" to ByteArray(50) { 2 },
            "mi-voz/leeme.txt" to "hola".toByteArray(),
        )
        assertTrue(ZipImport.looksLikeZip(bytes.copyOf(4)))
        val ins = ZipImport.inspect(ByteArrayInputStream(bytes))
        assertEquals(3, ins.entries.size)
        assertTrue(ins.unsafe.isEmpty())
        assertEquals(listOf("mi-voz.pth", "mi-voz.index", "leeme.txt"), ins.entries.map { it.base })
        // Tamaños reales descomprimidos, aunque el ZIP no los declare en la cabecera local
        assertEquals(listOf(100L, 50L, 4L), ins.entries.map { it.size })
        assertEquals(ZipImport.Kind.PTH, ZipImport.kind(ins.entries[0].base))
        assertEquals(ZipImport.Kind.INDEX, ZipImport.kind(ins.entries[1].base))
    }

    @Test fun zipWithSubfoldersSpacesAndAccents() {
        val bytes = zip(
            "Mi voz ñandú/modelo final.pth" to ByteArray(100) { 1 },
            "Mi voz ñandú/índice de búsqueda.index" to ByteArray(50) { 2 },
            "otra carpeta/voz extra.onnx" to ByteArray(80) { 3 },
            "micmask-voice.json" to "{}".toByteArray(),
            "Mi voz ñandú/leeme.txt" to "hola".toByteArray(),
        )
        val ins = ZipImport.inspect(ByteArrayInputStream(bytes))
        assertTrue(ins.unsafe.isEmpty())
        assertEquals(
            listOf("modelo final.pth", "índice de búsqueda.index", "voz extra.onnx", "micmask-voice.json", "leeme.txt"),
            ins.entries.map { it.base })
        assertEquals(
            listOf(ZipImport.Kind.PTH, ZipImport.Kind.INDEX, ZipImport.Kind.ONNX, ZipImport.Kind.MANIFEST, ZipImport.Kind.OTHER),
            ins.entries.map { ZipImport.kind(it.base) })
    }

    @Test fun zipSlipRejected() {
        val bytes = zip(
            "../fuera.pth" to ByteArray(10),
            "voz/../../fuera2.index" to ByteArray(10),
            "/absoluto.onnx" to ByteArray(10),
            "voz/bueno.pth" to ByteArray(10),
        )
        val ins = ZipImport.inspect(ByteArrayInputStream(bytes))
        assertEquals(3, ins.unsafe.size)
        assertEquals(listOf("bueno.pth"), ins.entries.map { it.base })
        assertNull(ZipImport.safeBaseName("..\\windows.pth"))
        assertNull(ZipImport.safeBaseName("C:/voz.pth"))
        assertEquals("modelo.pth", ZipImport.safeBaseName("carpeta/sub/modelo.pth"))
    }

    @Test fun zipWithoutModel() {
        val bytes = zip("foto.png" to ByteArray(10), "notas.txt" to ByteArray(5))
        val ins = ZipImport.inspect(ByteArrayInputStream(bytes))
        assertTrue(ins.entries.none { ZipImport.kind(it.base) != ZipImport.Kind.OTHER })
    }

    @Test fun corruptZip() {
        val garbage = "esto no es un zip".toByteArray()
        assertFalse(ZipImport.looksLikeZip(garbage.copyOf(4)))
        try {
            ZipImport.inspect(ByteArrayInputStream(garbage))
            fail("debió lanzar CorruptException")
        } catch (e: ZipImport.CorruptException) {
            // esperado
        }
        // ZIP vacío válido (solo fin de directorio): sin entradas también es corrupto para importar
        try {
            ZipImport.inspect(ByteArrayInputStream(zip()))
            fail("debió lanzar CorruptException")
        } catch (e: ZipImport.CorruptException) {
            // esperado
        }
    }

    @Test fun limits() {
        val many = zip(*(1..5).map { "f$it.onnx" to ByteArray(4) }.toTypedArray())
        try {
            ZipImport.inspect(ByteArrayInputStream(many), maxEntries = 3)
            fail("debió lanzar LimitException por entradas")
        } catch (e: ZipImport.LimitException) {
            // esperado
        }
        val big = zip("grande.pth" to ByteArray(2048))
        try {
            ZipImport.inspect(ByteArrayInputStream(big), maxEntryBytes = 1024)
            fail("debió lanzar LimitException por tamaño")
        } catch (e: ZipImport.LimitException) {
            // esperado
        }
        // El límite total también suma bytes reales entre entradas
        val twoBig = zip("a.pth" to ByteArray(600), "b.index" to ByteArray(600))
        try {
            ZipImport.inspect(ByteArrayInputStream(twoBig), maxEntryBytes = 4096, maxTotalBytes = 1024)
            fail("debió lanzar LimitException por tamaño total")
        } catch (e: ZipImport.LimitException) {
            // esperado
        }
        // El contador de extracción corta aunque el ZIP no declare tamaños
        val counter = ZipImport.Counter(maxEntryBytes = 100, maxTotalBytes = 1000)
        counter.beginEntry()
        try {
            counter.wrap(ByteArrayInputStream(ByteArray(500))).readBytes()
            fail("debió lanzar LimitException al leer")
        } catch (e: ZipImport.LimitException) {
            // esperado
        }
    }
}
