package com.taocrypt.micmask

import com.taocrypt.micmask.samples.OfficialSamples
import com.taocrypt.micmask.samples.VoiceSamples
import com.taocrypt.micmask.voicedl.HfEntry
import com.taocrypt.micmask.voicedl.groupHfVoices
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 58: samples por voz sin mezclar estado/caché/originales. */
class Fase58SamplesPorVozTest {

    @Test fun carpetasPorVozExactaNoCompartidas() {
        // Saneaban igual antes: espacios, acentos y símbolos.
        assertEquals(VoiceSamples.sanitizeVoice("Toji Latino"),
            VoiceSamples.sanitizeVoice("Toji_Latino"))
        assertNotEquals(OfficialSamples.voiceDirName("Toji Latino"),
            OfficialSamples.voiceDirName("Toji_Latino"))
        assertNotEquals(OfficialSamples.voiceDirName("Canserbero"),
            OfficialSamples.voiceDirName("TojiFushiguroLatino"))
        // Determinista para la misma voz.
        assertEquals(OfficialSamples.voiceDirName("Canserbero"),
            OfficialSamples.voiceDirName("Canserbero"))
    }

    @Test fun zipConservaCarpetasHabladosCantadosYFemenina() {
        val zip = File.createTempFile("samples58", ".zip")
        val into = File(zip.parentFile, "samples58-out").apply {
            deleteRecursively(); mkdirs()
        }
        ZipOutputStream(zip.outputStream()).use { z ->
            for (name in listOf(
                "samples/voz.p0.mp3", "samples2/voz.p0.mp3",
                "singing/voz.p4.mp3", "cantados/voz.p-4.mp3",
                "otros/voz.p0.mp3", // mismo nombre base: no se pisa
            )) {
                z.putNextEntry(ZipEntry(name)); z.write(byteArrayOf(1, 2, 3)); z.closeEntry()
            }
        }
        val files = OfficialSamples.extractFromZip(zip, into)
        assertEquals(5, files.size)
        val byKey = OfficialSamples.assignToKeys(files)
        assertTrue(VoiceSamples.SampleKey(
            VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 0) in byKey)
        assertTrue(VoiceSamples.SampleKey(
            VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE, 0) in byKey)
        assertTrue(VoiceSamples.SampleKey(
            VoiceSamples.Kind.SINGING, VoiceSamples.Sex.MALE, 4) in byKey)
        assertTrue(VoiceSamples.SampleKey(
            VoiceSamples.Kind.SINGING, VoiceSamples.Sex.MALE, -4) in byKey)
        val (spoken, sung) = OfficialSamples.coverage(files)
        assertTrue(spoken >= 2); assertEquals(2, sung)
        zip.delete(); into.deleteRecursively()
    }

    @Test fun hfNoMezclaAudiosDeOtrasVoces() {
        val voices = groupHfVoices(listOf(
            HfEntry("voces/Toji.zip", 100, null),
            HfEntry("voces/Canserbero.zip", 100, null),
            HfEntry("voces/demo.mp3", 10, null),
            HfEntry("voces/a.mp3", 10, null),
            HfEntry("Toji/samples2/toji.p0.mp3", 10, null),
            HfEntry("Toji/singing/toji.p4.mp3", 10, null),
        ))
        val toji = voices.first { it.name == "Toji" }
        val canserbero = voices.first { it.name == "Canserbero" }
        // Solo los de su carpeta samples2/singing, con carpeta en el nombre.
        assertEquals(setOf("samples2_toji.p0.mp3", "singing_toji.p4.mp3"),
            toji.sampleFiles.map { it.fileName }.toSet())
        // Carpeta compartida sin nombre de la voz: ninguno inventado.
        assertTrue(canserbero.sampleFiles.isEmpty())
    }

    @Test fun wavParcialNoSeOfrece() {
        val f = File.createTempFile("sample58", ".wav")
        f.writeBytes(ByteArray(100))
        assertFalse(VoiceSamples.isWavFile(f))
        f.writeBytes("RIFF".toByteArray() + ByteArray(4) +
            "WAVE".toByteArray() + ByteArray(50))
        assertTrue(VoiceSamples.isWavFile(f))
        f.delete()
    }
}
