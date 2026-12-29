package com.taocrypt.micmask

import com.taocrypt.micmask.update.NotesTranslator
import com.taocrypt.micmask.update.Updater
import com.taocrypt.micmask.update.UpstreamNotice
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 50 frente D: actualizador.
 *
 * Fixtures REDUCIDOS de las releases reales diagnosticadas el 2026-12-19:
 * el update.json del fork es.49/es.48 trae "asset" SINGULAR + versionCode
 * (el parser solo leía "assets"[] y la release llegaba sin APK), el
 * workflow genera "assets"[] y la API de GitHub usa
 * "browser_download_url". Etiquetas, versionCode y esquema son los reales;
 * las notas van recortadas.
 */
class UpdaterFase50dTest {

    // update.json real del fork, es.49 (asset singular + versionCode).
    private val forkEs49 = """
        {
          "version": "2.1.4-alpha.13-es.49",
          "tag": "v2.1.4-alpha.13-es.49",
          "versionCode": 254,
          "notes": "No. 49: código interno de riesgo.",
          "asset": {
            "name": "MicMask-2.1.4-alpha.13-es.49-android-arm64-v8a.apk",
            "size": 119000000,
            "url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.49/MicMask-2.1.4-alpha.13-es.49-android-arm64-v8a.apk"
          }
        }
    """.trimIndent()

    // update.json real del fork, es.48 (mismo esquema singular).
    private val forkEs48 = """
        {
          "version": "2.1.4-alpha.13-es.48",
          "tag": "v2.1.4-alpha.13-es.48",
          "versionCode": 253,
          "notes": "No. 48: resto de repetidos visibles.",
          "asset": {
            "name": "MicMask-2.1.4-alpha.13-es.48-android-arm64-v8a.apk",
            "size": 119290953,
            "url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.48/MicMask-2.1.4-alpha.13-es.48-android-arm64-v8a.apk"
          }
        }
    """.trimIndent()

    @Test fun forkAssetSingularEs49Es48Utilizable() {
        val r49 = Updater.parseUpdateJson(forkEs49)
        assertEquals("v2.1.4-alpha.13-es.49", r49.tag)
        assertEquals(254, r49.versionCode)
        assertTrue(r49.usable)
        assertEquals("MicMask-2.1.4-alpha.13-es.49-android-arm64-v8a.apk", r49.apk()?.name)
        assertTrue(r49.apk()!!.url.startsWith("https://github.com/Dujani/MicMask/releases/download/"))

        val r48 = Updater.parseUpdateJson(forkEs48)
        assertEquals(253, r48.versionCode)
        assertTrue(r48.usable)
        assertEquals(119290953L, r48.apk()?.size)
        // es.49 sobre es.48, y salto de números: instalada es.40 ve es.49.
        assertTrue(Updater.isNewerRelease(r49.tag, r49.versionCode, "2.1.4-alpha.13-es.48", 253))
        assertTrue(Updater.isNewerRelease(r49.tag, r49.versionCode, "2.1.4-alpha.13-es.40", 245))
        assertFalse(Updater.isNewerRelease(r49.tag, r49.versionCode, "2.1.4-alpha.13-es.49", 254))
    }

    @Test fun esquemaWorkflowAssetsYVersionCode() {
        // Lo que emite build.yml tras la corrección: assets[] + asset +
        // versionCode; y variantes url/browser_download_url, version_code.
        val workflow = """
            {
              "version": "2.1.4-alpha.13-es.50",
              "tag": "v2.1.4-alpha.13-es.50",
              "versionCode": 255,
              "notes": "No. 50.",
              "asset": {"name": "MicMask-x-android-arm64-v8a.apk", "size": 10,
                        "url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.50/MicMask-x-android-arm64-v8a.apk"},
              "assets": [
                {"name": "MicMask-x-android-arm64-v8a.apk", "size": 10,
                 "url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.50/MicMask-x-android-arm64-v8a.apk"},
                {"name": "update.json", "size": 1,
                 "url": "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.50/update.json"}
              ]
            }
        """.trimIndent()
        val r = Updater.parseUpdateJson(workflow)
        assertEquals(255, r.versionCode)
        assertTrue(r.usable)
        assertEquals(2, r.assets.size) // singular duplicado no se repite

        val variante = Updater.parseUpdateJson("""
            {"tag_name": "v2.1.4-alpha.13-es.50", "version_code": "255", "body": "notas",
             "assets": [{"name": "a-arm64.apk", "size": 5,
                         "browser_download_url": "https://example.com/a-arm64.apk"}]}
        """.trimIndent())
        assertEquals("v2.1.4-alpha.13-es.50", variante.tag)
        assertEquals(255, variante.versionCode)
        assertTrue(variante.usable)
        assertEquals("notas", variante.notes)
    }

    @Test fun releaseSinApkNoUtilizable() {
        // La vía Atom con una release así debe caer a la API, no ofrecerse.
        val sinApk = Updater.parseUpdateJson("""
            {"tag": "v2.1.4-alpha.13-es.49", "versionCode": 254, "notes": "x",
             "assets": [{"name": "update.json", "size": 1, "url": "https://example.com/update.json"}]}
        """.trimIndent())
        assertFalse(sinApk.usable)
        assertNull(sinApk.apk())
        val vacia = Updater.parseUpdateJson("""{"tag": "v1", "assets": []}""")
        assertFalse(vacia.usable)
        val sinEtiqueta = Updater.parseUpdateJson("""
            {"asset": {"name": "a.apk", "url": "https://example.com/a.apk", "size": 1}}
        """.trimIndent())
        assertFalse(sinEtiqueta.usable)
    }

    // API de GitHub del oficial, alpha.14 (browser_download_url).
    private val oficialAlpha14Api = """
        {
          "tag_name": "v2.1.4-alpha.14",
          "name": "MicMask 2.1.4-alpha.14",
          "published_at": "2026-12-18T10:00:00Z",
          "html_url": "https://github.com/Taocrypt/MicMask/releases/tag/v2.1.4-alpha.14",
          "body": "更新内容：修复若干问题。",
          "assets": [
            {"name": "MicMask-2.1.4-alpha.14-android-arm64-v8a.apk", "size": 110000000,
             "browser_download_url": "https://github.com/Taocrypt/MicMask/releases/download/v2.1.4-alpha.14/MicMask-2.1.4-alpha.14-android-arm64-v8a.apk"}
          ]
        }
    """.trimIndent()

    @Test fun oficialAlpha14ApiYAtomConWin() {
        val r = Updater.parseApiRelease(JSONObject(oficialAlpha14Api), UpstreamNotice.REPO)
        assertEquals("v2.1.4-alpha.14", r.tag)
        assertTrue(r.usable)
        assertEquals("https://github.com/Taocrypt/MicMask/releases/tag/v2.1.4-alpha.14", r.pageUrl)
        assertEquals("2026-12-18T10:00:00Z", r.publishedAt)

        // Atom oficial con la release de Windows delante: se filtra win-*.
        val atom = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <id>tag:github.com,2008:Repository/1/win-v0.1.0</id>
                <updated>2026-12-19T08:00:00Z</updated>
                <link rel="alternate" type="text/html" href="https://github.com/Taocrypt/MicMask/releases/tag/win-v0.1.0"/>
                <title>MicMask Windows v0.1.0</title>
              </entry>
              <entry>
                <id>tag:github.com,2008:Repository/1/v2.1.4-alpha.14</id>
                <updated>2026-12-18T10:00:00Z</updated>
                <link rel="alternate" type="text/html" href="https://github.com/Taocrypt/MicMask/releases/tag/v2.1.4-alpha.14"/>
                <title>MicMask 2.1.4-alpha.14</title>
              </entry>
              <entry>
                <id>tag:github.com,2008:Repository/1/v2.1.4-alpha.13</id>
                <updated>2026-12-10T10:00:00Z</updated>
                <link rel="alternate" type="text/html" href="https://github.com/Taocrypt/MicMask/releases/tag/v2.1.4-alpha.13"/>
                <title>MicMask 2.1.4-alpha.13</title>
              </entry>
            </feed>
        """.trimIndent()
        assertEquals(listOf("v2.1.4-alpha.14", "v2.1.4-alpha.13"), Updater.parseAtomTags(atom))
        val entries = UpstreamNotice.parseAtomEntries(atom)
        assertEquals(2, entries.size)
        val best = UpstreamNotice.bestEntry(entries)
        assertEquals("v2.1.4-alpha.14", best?.tag)
        assertEquals("2026-12-18", best?.publishedAt)
        assertEquals("https://github.com/Taocrypt/MicMask/releases/download/v2.1.4-alpha.14/update.json",
            UpstreamNotice.updateJsonUrl("v2.1.4-alpha.14"))
    }

    @Test fun avisoOficialAunquePrimeraVez() {
        val instalada = "2.1.4-alpha.13-es.49"
        // Base integrada historica de entonces (la No. 62 registra alpha.17).
        val base = "v2.1.4-alpha.13"
        // Primera vez (sin base vista): alpha.14 oficial SÍ avisa.
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.14", seen = null, installed = instalada, base = base))
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.14", seen = "", installed = instalada, base = base))
        // Ya vista o pospuesta en esta sesión: no repite.
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.14", seen = "v2.1.4-alpha.14", installed = instalada, base = base))
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.14", seen = null, installed = instalada,
            later = "v2.1.4-alpha.14", base = base))
        // Oficial igual o menor que la instalada: no avisa.
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.13", seen = null, installed = instalada, base = base))
        // Ya se vio una mayor: una menor no vuelve a avisar; una mayor sí.
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.14", seen = "v2.1.4-alpha.15", installed = instalada, base = base))
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.16", seen = "v2.1.4-alpha.15", installed = instalada,
            later = "v2.1.4-alpha.15", base = base))
        assertFalse(UpstreamNotice.shouldShow("", seen = null, installed = instalada, base = base))
    }

    @Test fun etaDescarga() {
        assertEquals(5L, Updater.etaSeconds(got = 50, total = 100, bps = 10.0))
        assertEquals(0L, Updater.etaSeconds(got = 100, total = 100, bps = 10.0))
        assertNull(Updater.etaSeconds(got = 50, total = 100, bps = 0.0))
        assertNull(Updater.etaSeconds(got = 50, total = 0, bps = 10.0))
        assertEquals("45 s", Updater.fmtEta(45))
        assertEquals("3 min 05 s", Updater.fmtEta(185))
        assertEquals("1 h 02 min", Updater.fmtEta(3720))
        assertEquals("—", Updater.fmtEta(null))
    }

    @Test fun errorHttpCompletoSinTruncar() {
        val body = """{"message":"API rate limit exceeded","documentation_url":"https://docs.github.com"}"""
        val msg = Updater.formatHttpError(403,
            "https://api.github.com/repos/Dujani/MicMask/releases?per_page=20", body,
            "application/json; charset=utf-8")
        assertTrue(msg.contains("HTTP 403"))
        assertTrue(msg.contains("https://api.github.com/repos/Dujani/MicMask/releases?per_page=20"))
        assertTrue(msg.contains(body))
    }

    @Test fun notasBloquesCacheYHuella() {
        val notas = "## Cambios\n\n- Uno\n- Dos\n\n" + "línea larga ".repeat(200)
        val bloques = NotesTranslator.blocks(notas, maxChars = 300)
        assertTrue(bloques.size > 2)
        assertTrue(bloques.all { it.length <= 300 })
        assertEquals("## Cambios", bloques.first())
        assertFalse(NotesTranslator.isTranslatable("```\ncódigo\n```"))
        assertFalse(NotesTranslator.isTranslatable("https://github.com/Dujani/MicMask"))
        assertTrue(NotesTranslator.isTranslatable("修复若干问题"))
        // Caché etiqueta+idioma+huella: cambia si cambia cualquiera.
        val k = NotesTranslator.cacheKey("v2.1.4-alpha.14", "es", notas)
        assertEquals(k, NotesTranslator.cacheKey("v2.1.4-alpha.14", "es", notas))
        assertNotEquals(k, NotesTranslator.cacheKey("v2.1.4-alpha.14", "en", notas))
        assertNotEquals(k, NotesTranslator.cacheKey("v2.1.4-alpha.15", "es", notas))
        assertNotEquals(k, NotesTranslator.cacheKey("v2.1.4-alpha.14", "es", notas + "x"))
        assertEquals(64, NotesTranslator.fingerprint(notas).length)
    }
}
