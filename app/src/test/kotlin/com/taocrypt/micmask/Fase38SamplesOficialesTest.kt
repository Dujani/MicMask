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
}
