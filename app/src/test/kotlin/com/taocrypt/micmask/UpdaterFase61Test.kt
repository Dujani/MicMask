package com.taocrypt.micmask

import com.sun.net.httpserver.HttpServer
import com.taocrypt.micmask.repo.FastDownload
import com.taocrypt.micmask.update.Updater
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files

/**
 * No. 61: descarga de actualización es.60 falló en el RedMagic con
 * «Content-Range no válido: bytes 0-652/653 (pedido 0-30109682/120438730)»
 * contra https://api.github.com/repos/Dujani/MicMask/releases/assets/960667575
 * porque el parser prefería `url` (API) sobre `browser_download_url`
 * (pública directa) y sin `Accept: application/octet-stream` la API
 * devuelve el JSON del asset (653 bytes), no la APK. Además el
 * update.json publicado en la es.60 era mínimo (solo nombre, sin URL ni
 * tamaño), así que la vía Atom/update.json caía a la API.
 */
class UpdaterFase61Test {

    // Forma real del asset es.60 en la API (id, nombre con puntos, label
    // con espacios, tamaño y digest reales de la release publicada).
    private val apiEs60 = """
        {
          "tag_name": "v2.1.4-alpha.13-es.60",
          "html_url": "https://github.com/Dujani/MicMask/releases/tag/v2.1.4-alpha.13-es.60",
          "body": "No. 60",
          "assets": [
            {"url": "https://api.github.com/repos/Dujani/MicMask/releases/assets/960667575",
             "id": 960667575,
             "name": "MicMask.Fork.Alpha.v2.1.4.-.No.60.apk",
             "label": "MicMask Fork Alpha v2.1.4 - No. 60.apk",
             "size": 120438730,
             "digest": "sha256:4d65d6b17ebbe5e975012b4a1d382dab49df38d923bed69496924d898baeb4ee",
             "browser_download_url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.60/MicMask.Fork.Alpha.v2.1.4.-.No.60.apk"},
            {"url": "https://api.github.com/repos/Dujani/MicMask/releases/assets/960667576",
             "name": "update.json", "size": 160,
             "browser_download_url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.60/update.json"}
          ]
        }
    """.trimIndent()

    @Test fun apiPrefiereBrowserDownloadUrlPublica() {
        val r = Updater.parseApiRelease(JSONObject(apiEs60))
        assertTrue(r.usable)
        val apk = r.apk()!!
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.60/MicMask.Fork.Alpha.v2.1.4.-.No.60.apk",
            apk.url)
        assertFalse(Updater.isApiAssetUrl(apk.url))
        assertEquals(120438730L, apk.size)
        assertEquals("4d65d6b17ebbe5e975012b4a1d382dab49df38d923bed69496924d898baeb4ee", apk.sha256)
    }

    @Test fun updateJsonMinimoEs60ConstruyeUrlPublica() {
        // update.json real publicado en la es.60: solo nombre, sin URL/tamaño.
        val r = Updater.parseUpdateJson(
            """{"versionCode":265,"versionName":"2.1.4-alpha.13-es.60",""" +
            """"asset":"MicMask Fork Alpha v2.1.4 - No. 60.apk",""" +
            """"assets":[{"name":"MicMask Fork Alpha v2.1.4 - No. 60.apk"}]}""")
        // Sin etiqueta en el JSON la vía Atom la rellena; con ella, utilizable.
        val conTag = r.copy(tag = "v2.1.4-alpha.13-es.60")
        assertEquals(265, r.versionCode)
        assertEquals(1, r.assets.size)
        // La URL se construye al parsear con etiqueta: se prueba el esquema completo.
        val r2 = Updater.parseUpdateJson(
            """{"versionCode":265,"tag":"v2.1.4-alpha.13-es.60",""" +
            """"asset":"MicMask Fork Alpha v2.1.4 - No. 60.apk",""" +
            """"assets":[{"name":"MicMask Fork Alpha v2.1.4 - No. 60.apk"}]}""")
        assertTrue(r2.usable)
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.60/MicMask.Fork.Alpha.v2.1.4.-.No.60.apk",
            r2.apk()!!.url)
        assertTrue(conTag.tag.isNotBlank())
        // Tal cual se publicó: sin tag, solo versionName.
        assertEquals("v2.1.4-alpha.13-es.60", r.tag)
        assertTrue(r.usable)
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.60/MicMask.Fork.Alpha.v2.1.4.-.No.60.apk",
            r.apk()!!.url)
    }

    @Test fun soloUrlApiQuedaConAcceptOctetStream() {
        val r = Updater.parseApiRelease(JSONObject("""
            {"tag_name":"v2.1.4-alpha.13-es.61","body":"x","assets":[
              {"url":"https://api.github.com/repos/Dujani/MicMask/releases/assets/123",
               "name":"a-arm64.apk","size":10}]}
        """.trimIndent()))
        assertTrue(r.usable)
        assertTrue(Updater.isApiAssetUrl(r.apk()!!.url))
        assertEquals("application/octet-stream", Updater.acceptFor(r.apk()!!.url))
        assertEquals("application/octet-stream", FastDownload.acceptFor(r.apk()!!.url))
        assertEquals("*/*", Updater.acceptFor("https://github.com/Dujani/MicMask/releases/download/v1/a.apk"))
        assertFalse(Updater.isApiAssetUrl("https://api.github.com/repos/Dujani/MicMask/releases?per_page=20"))
    }

    @Test fun nombreGithubEspaciosAPuntos() {
        assertEquals("MicMask.Fork.Alpha.v2.1.4.-.No.61.apk",
            Updater.githubAssetFileName("MicMask Fork Alpha v2.1.4 - No. 61.apk"))
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.61/MicMask.Fork.Alpha.v2.1.4.-.No.61.apk",
            Updater.publicAssetUrl(Updater.REPO, "v2.1.4-alpha.13-es.61",
                "MicMask Fork Alpha v2.1.4 - No. 61.apk"))
    }

    @Test fun sinEspejosIntegrados() {
        assertTrue(Updater.BUILTIN_MIRRORS.isEmpty())
    }

    /** Servidor que imita la API sin octet-stream: JSON de 653 bytes con
     *  Content-Range sobre el JSON. Ni un byte debe entrar al parcial. */
    @Test fun jsonDeLaApiNoEntraAlParcialYErrorCompleto() {
        val json = ("{\"url\":\"https://api.github.com/repos/Dujani/MicMask/releases/assets/960667575\"," +
            "\"name\":\"MicMask.Fork.Alpha.v2.1.4.-.No.60.apk\",\"size\":120438730}").toByteArray()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/f") { ex ->
            ex.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            ex.responseHeaders.add("Content-Range", "bytes 0-${json.size - 1}/${json.size}")
            ex.sendResponseHeaders(206, json.size.toLong())
            ex.responseBody.use { it.write(json) }
        }
        server.start()
        val dir = Files.createTempDirectory("fastdl61").toFile()
        try {
            val part = File(dir, "x.apk.part")
            try {
                FastDownload.download("http://127.0.0.1:${server.address.port}/f",
                    part, 120438730L)
                fail("debió fallar con el JSON de la API")
            } catch (e: Exception) {
                val m = e.message.orEmpty()
                assertTrue(m, m.contains("application/json"))
                assertTrue(m, m.contains("960667575"))
                assertTrue(m, m.contains("127.0.0.1"))
            }
            // Sin bytes JSON en ningún tramo ni en el parcial.
            dir.listFiles()!!.forEach { assertEquals("${it.name} con bytes", 0L, it.length()) }
        } finally { server.stop(0); dir.deleteRecursively() }
    }
}
