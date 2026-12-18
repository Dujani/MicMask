package com.taocrypt.micmask

import com.taocrypt.micmask.voicedl.CustomSource
import com.taocrypt.micmask.voicedl.HfEntry
import com.taocrypt.micmask.voicedl.RemoteVoice
import com.taocrypt.micmask.voicedl.VoiceJobCodec
import com.taocrypt.micmask.voicedl.VoiceSource
import com.taocrypt.micmask.voicedl.PersistedVoiceJob
import com.taocrypt.micmask.voicedl.exactVoiceMatches
import com.taocrypt.micmask.voicedl.groupHfVoices
import com.taocrypt.micmask.voicedl.parseCustomSource
import com.taocrypt.micmask.voicedl.parseOfficialSampleLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import com.taocrypt.micmask.samples.OfficialSamples
import com.taocrypt.micmask.samples.VoiceSamples
import com.taocrypt.micmask.voicedl.VoiceDownloadJob
import com.taocrypt.micmask.voicedl.VoiceJobState
import java.io.File
import org.junit.Test

class Fase38SamplesOficialesTest {

    @Test fun voiceModelsEscapedSampleLinksParsedAsIs() {
        val html = """{"pitch_urls":{"male":{"0":"https:\/\/s3.example.com\/bb\/samples\/Toji.zipdownloadtrue.mp3","-16":"https:\/\/s3.example.com\/bb\/samples\/Toji.zipdownloadtrue.p-16.mp3"},"female":{"0":"https:\/\/s3.example.com\/bb\/samples2\/Toji.zipdownloadtrue.mp3"}}}"""
        val files = parseOfficialSampleLinks(html, "https://voice-models.com/model/x")
        assertEquals(3, files.size)
        assertTrue(files.any { it.fileName == "samples_Toji.zipdownloadtrue.mp3" })
        assertTrue(files.any { it.fileName == "samples2_Toji.zipdownloadtrue.mp3" })
        assertTrue(files.all { it.url.startsWith("https://s3.example.com/") })
    }

    @Test fun genericPageRelativeAudioLinksResolved() {
        val html = """<audio src="/audio/demo.wav"></audio><a href="https://cdn.example.com/a/b.ogg">o</a>"""
        val files = parseOfficialSampleLinks(html, "https://example.com/voz/toji")
        assertEquals(2, files.size)
        assertTrue(files.any { it.url == "https://example.com/audio/demo.wav" })
    }

    @Test fun hfRepoAudioInVoiceFolderBecomesOfficialSamples() {
        val voices = groupHfVoices(listOf(
            HfEntry("Toji/Toji.zip", 100, null),
            HfEntry("Toji/demo.mp3", 10, null),
            HfEntry("Otra/demo.mp3", 10, null),
        ))
        val toji = voices.first { it.name == "Toji" }
        assertEquals(1, toji.sampleFiles.size)
        assertEquals("demo.mp3", toji.sampleFiles[0].fileName)
    }

    @Test fun anyHttpsPageIsCustomSource() {
        assertTrue(parseCustomSource("https://example.com/voz/toji") is CustomSource.Page)
    }

    @Test fun sampleFilesSurviveJobCodec() {
        val voice = RemoteVoice(
            id = "vm:x", name = "Toji", source = VoiceSource.VOICE_MODELS, format = "ZIP",
            pageUrl = "https://voice-models.com/model/x",
            sampleFiles = parseOfficialSampleLinks(
                """<a href="https://cdn.example.com/samples/toji.mp3">s</a>"""),
        )
        val decoded = VoiceJobCodec.decode(VoiceJobCodec.encode(listOf(PersistedVoiceJob(voice))))
        assertEquals(1, decoded.size)
        assertEquals(voice.sampleFiles, decoded[0].voice.sampleFiles)
    }

    @Test fun redownloadExactaTojiVariasYNinguna() {
        fun rv(id: String, name: String) = RemoteVoice(id, name, VoiceSource.VOICE_MODELS, "ZIP")
        val voices = listOf(rv("1", "TojiFushiguroLatino"), rv("2", "Toji"), rv("3", "Canserbero"))
        assertEquals(listOf("1"), exactVoiceMatches("TojiFushiguroLatino", voices).map { it.id })
        assertEquals(2, exactVoiceMatches("Toji", voices + rv("4", "toji")).size)
        assertTrue(exactVoiceMatches("Inexistente", voices).isEmpty())
    }

    @Test fun coincidenciaTojiConEspaciosYSufijos() {
        assertTrue(OfficialSamples.matchesName("TojiFushiguroLatino", "Toji Fushiguro Latino"))
        assertTrue(OfficialSamples.matchesName("TojiFushiguroLatino", "Toji Fushiguro (Latino) RVC"))
        assertTrue(OfficialSamples.matchesName("TojiFushiguroLatino", "Toji Fushiguro Español Latino"))
        assertFalse(OfficialSamples.matchesName("TojiFushiguroLatino", "Toji"))
        assertFalse(OfficialSamples.matchesName("TojiFushiguroLatino", "Canserbero"))
        fun rv(id: String, name: String) = RemoteVoice(id, name, VoiceSource.VOICE_MODELS, "ZIP")
        val m = exactVoiceMatches("TojiFushiguroLatino",
            listOf(rv("1", "Toji Fushiguro (Latino) RVC"), rv("2", "Toji")))
        assertEquals(listOf("1"), m.map { it.id })
    }

    @Test fun originalesAsignadosABotonesDeTono() {
        val files = listOf(
            File("samples_Toji.zipdownloadtrue.mp3"),
            File("samples_Toji.zipdownloadtrue.p-16.mp3"),
            File("samples_Toji.zipdownloadtrue.p4.mp3"),
            File("samples2_Toji.zipdownloadtrue.mp3"),
            File("samples2_Toji.zipdownloadtrue.p12.mp3"),
        )
        val map = OfficialSamples.assignToKeys(files)
        assertEquals(5, map.size)
        assertEquals("samples_Toji.zipdownloadtrue.mp3",
            map[VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 0)]?.name)
        assertTrue(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, -16) in map)
        assertTrue(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 4) in map)
        assertTrue(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE, 0) in map)
        assertTrue(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.FEMALE, 12) in map)
        // Cantados sin original: hueco para generado local, no inventado.
        assertFalse(map.keys.any { it.kind == VoiceSamples.Kind.SINGING })
    }

    @Test fun progresoNunca100AnticipadoNiRetrocede() {
        fun rv() = RemoteVoice("1", "Toji", VoiceSource.VOICE_MODELS, "ZIP")
        val downloading = VoiceDownloadJob("1", rv(), VoiceJobState.DOWNLOADING,
            doneBytes = 100, totalBytes = 100)
        assertEquals(99, downloading.percent)
        val peak = downloading.copy(doneBytes = 10, totalBytes = 1000, peakPercent = 80)
        assertEquals(80, peak.percent)
        val done = downloading.copy(state = VoiceJobState.DONE)
        assertEquals(100, done.percent)
    }
}
