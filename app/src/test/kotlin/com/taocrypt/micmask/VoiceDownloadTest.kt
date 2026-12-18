package com.taocrypt.micmask

import com.taocrypt.micmask.voicedl.VoiceDownload
import com.taocrypt.micmask.voicedl.VoiceDownloadNet
import com.taocrypt.micmask.voicedl.driveConfirmUrl
import com.taocrypt.micmask.voicedl.driveDirectUrl
import com.taocrypt.micmask.voicedl.driveFileId
import com.taocrypt.micmask.voicedl.fileNameOfUrl
import com.taocrypt.micmask.voicedl.CustomSource
import com.taocrypt.micmask.voicedl.customDirectVoice
import com.taocrypt.micmask.voicedl.formatOfUrl
import com.taocrypt.micmask.voicedl.parseCustomSource
import com.taocrypt.micmask.voicedl.formatVoiceSize
import com.taocrypt.micmask.voicedl.isMegaUrl
import com.taocrypt.micmask.voicedl.looksLikeHtml
import com.taocrypt.micmask.voicedl.parseHfTree
import com.taocrypt.micmask.voicedl.parsePublishedSize
import com.taocrypt.micmask.voicedl.parseVoiceModelDetail
import com.taocrypt.micmask.voicedl.parseVoiceModelsList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 14: parsers de «Descargar voces» (HF, voice-models.com, Drive). */
class VoiceDownloadTest {

    private val sha = "a".repeat(64)

    @Test fun hfTreeGroupsZipAndPthIndex() {
        val json = """
            [
              {"type":"directory","path":"Voces"},
              {"type":"file","path":"Voces/Maria.zip","size":1000,
               "lfs":{"oid":"$sha","size":12345678}},
              {"type":"file","path":"Voces/Juan/Juan.pth","size":50000000,
               "lfs":{"oid":"${"b".repeat(64)}","size":50000000}},
              {"type":"file","path":"Voces/Juan/added_IVF_Juan.index","size":3000000},
              {"type":"file","path":"Voces/Suelta/suelta.index","size":10},
              {"type":"file","path":"README.md","size":5}
            ]
        """.trimIndent()
        val voices = parseHfTree(json)
        assertEquals(2, voices.size)
        val juan = voices.first { it.name == "Juan" }
        assertEquals("PTH + INDEX", juan.format)
        assertEquals(53_000_000L, juan.sizeBytes)
        assertTrue(juan.sizeExact)
        assertEquals(2, juan.files.size)
        assertEquals("b".repeat(64), juan.files[0].sha256)
        assertNull(juan.files[1].sha256)
        assertTrue(juan.files[0].url.contains("/resolve/${VoiceDownload.HF_REVISION}/"))
        val maria = voices.first { it.name == "Maria" }
        assertEquals("ZIP", maria.format)
        assertEquals(12_345_678L, maria.sizeBytes)
        assertEquals(sha, maria.files[0].sha256)
        assertEquals("Voces", maria.detail)
    }

    @Test fun hfPthWithoutIndexAndBadOid() {
        val json = """[{"type":"file","path":"solo.pth","size":42,
            "lfs":{"oid":"no-es-sha","size":42}}]"""
        val voices = parseHfTree(json)
        assertEquals(1, voices.size)
        assertEquals("PTH", voices[0].format)
        assertNull(voices[0].files[0].sha256)
        assertEquals(42L, voices[0].sizeBytes)
    }

    @Test fun hfResolveEncodesPath() {
        val url = VoiceDownload.hfResolveUrl("Voces en español/María José.zip")
        assertTrue(url.startsWith("https://huggingface.co/juuxn/RVCModels/resolve/"))
        assertFalse(url.contains(" "))
        assertTrue(url.endsWith(".zip"))
    }

    @Test fun voiceModelsListParsesNameSizeAndLink() {
        val html = """
            <div class="card">
              <a href="/model/aiW">Voz de Ejemplo</a>
              <span>123.4 MB</span>
              <a href="https://huggingface.co/alguien/modelo/resolve/main/ejemplo.zip">HF</a>
            </div>
            <div class="card">
              <a href="https://voice-models.com/model/xyz9">Otra Voz &amp; Más</a>
              <span>1.2 GB</span>
            </div>
            <a href="/model/aiW">Voz de Ejemplo</a>
        """.trimIndent()
        val voices = parseVoiceModelsList(html)
        assertEquals(2, voices.size)
        assertEquals("Voz de Ejemplo", voices[0].name)
        assertEquals(123_400_000L, voices[0].sizeBytes)
        assertFalse(voices[0].sizeExact)
        assertEquals("ZIP", voices[0].format)
        assertEquals("https://voice-models.com/model/aiW", voices[0].pageUrl)
        assertEquals("Otra Voz & Más", voices[1].name)
        assertEquals(1_200_000_000L, voices[1].sizeBytes)
        assertEquals("", voices[1].format)
    }

    @Test fun voiceModelsDetailPrefersDownloadModel() {
        val mega = "https://" + "mega" + ".nz/file/abc#clave"
        val html = """
            <a href="$mega">Mirror</a>
            <a href="https://drive.google.com/file/d/1AbC_dEfGhIjKlMnOp/view">Drive</a>
            <a href="https://huggingface.co/x/y/resolve/main/voz.zip">Download model</a>
            <a href="/model/otro">Otro</a>
        """.trimIndent()
        val links = parseVoiceModelDetail(html)
        assertEquals("https://huggingface.co/x/y/resolve/main/voz.zip", links[0])
        assertTrue(links.last().contains("mega"))
    }

    @Test fun driveLinksBecomeDirect() {
        val view = "https://drive.google.com/file/d/1AbC_dEfGhIjKlMnOpQrStUv/view?usp=sharing"
        assertEquals("1AbC_dEfGhIjKlMnOpQrStUv", driveFileId(view))
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbC_dEfGhIjKlMnOpQrStUv",
            driveDirectUrl(view),
        )
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbC_dEfGhIjKlMnOpQrStUv",
            driveDirectUrl("https://drive.google.com/open?id=1AbC_dEfGhIjKlMnOpQrStUv"),
        )
        assertNull(driveDirectUrl("https://example.com/archivo.zip"))
    }

    @Test fun driveConfirmPageUrlExtracted() {
        val html = """<a href="/uc?export=download&amp;id=1AbC&amp;confirm=t">Download anyway</a>"""
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbC&confirm=t",
            driveConfirmUrl(html),
        )
        assertNull(driveConfirmUrl("<p>sin enlace</p>"))
    }

    @Test fun megaAndHtmlDetection() {
        assertTrue(isMegaUrl("https://" + "mega" + ".nz/file/abc"))
        assertTrue(isMegaUrl("https://" + "mega" + ".co.nz/#!abc"))
        assertFalse(isMegaUrl("https://huggingface.co/x/y.zip"))
        assertTrue(looksLikeHtml("text/html; charset=utf-8", ByteArray(0)))
        assertTrue(looksLikeHtml(null, "<!DOCTYPE html><html>".toByteArray()))
        assertFalse(looksLikeHtml("application/zip", "PK".toByteArray()))
    }

    @Test fun sizesAndNames() {
        assertEquals(55_500_000L, parsePublishedSize("pesa 55.5 MB en total"))
        assertEquals(2_000_000_000L, parsePublishedSize("2 GB"))
        assertNull(parsePublishedSize("sin tamaño"))
        assertEquals("≈ 123.4 MB", formatVoiceSize(123_400_000L, exact = false))
        assertEquals("123.4 MB", formatVoiceSize(123_400_000L, exact = true))
        assertNull(formatVoiceSize(null, exact = true))
        assertEquals("ZIP", formatOfUrl("https://x.test/voz.zip?download=1"))
        assertEquals("", formatOfUrl("https://drive.google.com/file/d/abc/view"))
        assertEquals("María.zip", fileNameOfUrl("https://x.test/Mar%C3%ADa.zip", "voz"))
        assertEquals("Mi Voz.zip", fileNameOfUrl("https://drive.google.com/uc?id=1", "Mi Voz"))
    }

    @Test fun hfBlobBecomesResolve() {
        assertEquals(
            "https://huggingface.co/x/y/resolve/main/voz.zip",
            VoiceDownloadNet.hfBlobToResolve("https://huggingface.co/x/y/blob/main/voz.zip"),
        )
        assertEquals(
            "https://example.com/blob/voz.zip",
            VoiceDownloadNet.hfBlobToResolve("https://example.com/blob/voz.zip"),
        )
    }

    @Test fun customSourcesParsedAndValidated() {
        val hf = parseCustomSource("https://huggingface.co/usuario/RepoVoces/tree/abc123")
        assertTrue(hf is CustomSource.HfRepo)
        hf as CustomSource.HfRepo
        assertEquals("usuario/RepoVoces", hf.repo); assertEquals("abc123", hf.revision)
        assertTrue(hf.treeUrl().contains("/api/models/usuario/RepoVoces/tree/abc123"))
        val vm = parseCustomSource("https://voice-models.com/model/xyz9")
        assertTrue(vm is CustomSource.VoiceModels)
        assertEquals("xyz9", (vm as CustomSource.VoiceModels).modelId)
        val direct = parseCustomSource("https://ejemplo.com/voces/voz.zip")
        assertTrue(direct is CustomSource.DirectFile)
        assertEquals("voz", customDirectVoice(direct!!)?.name)
        assertNull(parseCustomSource("http://ejemplo.com/voz.zip"))
        assertTrue(parseCustomSource("https://ejemplo.com/pagina") is com.taocrypt.micmask.voicedl.CustomSource.Page) // No. 38: cualquier página HTTPS
        assertNull(parseCustomSource("no es un enlace"))
    }
}
