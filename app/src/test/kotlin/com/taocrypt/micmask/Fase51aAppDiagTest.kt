package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 51 frente A: diagnóstico por aplicación. Lógica pura de [AppDiag]:
 * estado real de Shizuku, micrófono objetivo, latencia medida o sin medir,
 * persistencia del resultado guiado e informe sin secretos.
 * Sin JDK en el entorno del frente: se ejecutan al integrar (CI).
 */
class Fase51aAppDiagTest {

    @Test fun destinosCoincidenConAutoAppRules() {
        val auto = AutoAppRules.TARGETS.associate { it.id to it.pkg }
        assertEquals(5, AppDiag.TARGETS.size)
        for (t in AppDiag.TARGETS) assertEquals(t.id, auto[t.id], t.pkg)
        assertEquals("com.whatsapp", AppDiag.target("whatsapp")?.pkg)
        assertEquals("com.discord", AppDiag.target("discord")?.pkg)
        assertEquals("org.telegram.messenger", AppDiag.target("telegram")?.pkg)
        assertEquals("com.activision.callofduty.shooter", AppDiag.target("cod")?.pkg)
        assertNull(AppDiag.target("llamada_normal")?.pkg)
        assertNull(AppDiag.target("inventado"))
    }

    @Test fun shizukuEstadoRealPorPrioridad() {
        fun id(installed: Boolean = true, running: Boolean = true, preV11: Boolean = false,
               permitted: Boolean = true, compat: Boolean = false, noRoute: Boolean = false) =
            AppDiag.shizukuId(installed, running, preV11, permitted, compat, noRoute)
        assertEquals("not_installed", id(installed = false, running = false, permitted = false))
        assertEquals("not_running", id(running = false, permitted = false))
        // Sui/tercero en marcha sin paquete oficial: manda que responde.
        assertEquals("granted", id(installed = false))
        assertEquals("pre_v11", id(preV11 = true, permitted = false))
        assertEquals("not_permitted", id(permitted = false))
        assertEquals("compat_blocked", id(compat = true))
        assertEquals("shell_no_route", id(noRoute = true))
        assertEquals("compat_blocked", id(compat = true, noRoute = true))
        assertEquals("granted", id())
    }

    @Test fun modoSeparadoDelEstadoShizuku() {
        assertEquals("priv", AppDiag.modeId(priv = true, root = true, forceNormal = true))
        assertEquals("normal", AppDiag.modeId(priv = false, root = true, forceNormal = true))
        assertEquals("root", AppDiag.modeId(priv = false, root = true, forceNormal = false))
        assertEquals("shizuku", AppDiag.modeId(priv = false, root = false, forceNormal = false))
    }

    @Test fun microfonoObjetivo() {
        val wa = "com.whatsapp"
        assertEquals("call_system", AppDiag.micId(null, true, listOf(wa), listOf(wa)))
        assertEquals("auto", AppDiag.micId(wa, true, emptyList(), emptyList()))
        assertEquals("selected", AppDiag.micId(wa, false, listOf("com.discord", wa), emptyList()))
        assertEquals("selected", AppDiag.micId(wa, false, listOf("$wa@10"), emptyList()))
        assertEquals("zygisk", AppDiag.micId(wa, false, emptyList(), listOf("$wa@0")))
        assertEquals("selected_zygisk", AppDiag.micId(wa, false, listOf(wa), listOf(wa)))
        assertEquals("not_selected", AppDiag.micId(wa, false, listOf("com.whatsappx"), emptyList()))
        assertEquals("not_selected", AppDiag.micId(wa, false, emptyList(), emptyList()))
    }

    @Test fun latenciaSoloSiMedidaEnVivo() {
        assertEquals(320L, AppDiag.measuredLatencyMs(liveOn = true, perfRtf = 0.8f, perfEstMs = 320L))
        assertNull(AppDiag.measuredLatencyMs(liveOn = false, perfRtf = 0.8f, perfEstMs = 320L))
        assertNull(AppDiag.measuredLatencyMs(liveOn = true, perfRtf = -1f, perfEstMs = 320L))
        assertNull(AppDiag.measuredLatencyMs(liveOn = true, perfRtf = 0.8f, perfEstMs = 0L))
    }

    private fun entry(target: String = "whatsapp", result: AppDiag.Result = AppDiag.Result.WORKED,
                      at: Long = 1000L, lat: Long = -1L, note: String = "") =
        AppDiag.Entry(target, result, at, lat, "granted", "auto", note)

    @Test fun persistenciaIdaYVueltaConNotaDificil() {
        val entries = listOf(
            entry(note = "se oyó | cambiada \\ bien\nsegunda línea"),
            entry("cod", AppDiag.Result.PARTIAL, 2000L, 410L, "equipo: parcial"),
            entry("llamada_normal", AppDiag.Result.FAILED, 3000L, -1L, ""),
        )
        assertEquals(entries, AppDiag.decode(AppDiag.encode(entries)))
        assertEquals(emptyList<AppDiag.Entry>(), AppDiag.decode(null))
        assertEquals(emptyList<AppDiag.Entry>(), AppDiag.decode(""))
        // Líneas dañadas o desconocidas se saltan sin perder las buenas.
        val mixed = "basura\n" + AppDiag.encode(entries) +
            "\nv1|inventado|worked|1|-1|granted|auto|x" +
            "\nv1|discord|inventado|1|-1|granted|auto|x"
        assertEquals(entries, AppDiag.decode(mixed))
    }

    @Test fun historialAcotadoYUltimoPorDestino() {
        var entries = emptyList<AppDiag.Entry>()
        repeat(120) { i -> entries = AppDiag.add(entries, entry(at = i.toLong())) }
        assertEquals(AppDiag.MAX_ENTRIES, entries.size)
        assertEquals(119L, entries.last().atMs)
        entries = AppDiag.add(entries, entry("discord", AppDiag.Result.FAILED, 999L))
        assertEquals(AppDiag.Result.FAILED, AppDiag.lastFor(entries, "discord")?.result)
        assertNull(AppDiag.lastFor(entries, "telegram"))
        val long = AppDiag.add(emptyList(), entry(note = "x".repeat(900)))
        assertEquals(AppDiag.MAX_NOTE, long.single().note.length)
    }

    @Test fun notaSaneadaSinSecretos() {
        val note = "falló con api_key=sk-1234567890abcdef y token: abcdef " +
            "Bearer xyz987 contraseña=hunter2 ghp_1234567890abcdef " +
            "huella 0123456789abcdef0123456789abcdef01234567 fin"
        val clean = AppDiag.sanitizeNote(note)
        for (secret in listOf("sk-1234567890abcdef", "abcdef", "xyz987", "hunter2",
            "ghp_1234567890abcdef", "0123456789abcdef0123456789abcdef"))
            assertFalse("quedó $secret en: $clean", clean.contains(secret))
        assertTrue(clean.contains("[OCULTO]"))
        assertTrue(clean.contains("falló con"))
        // Una nota normal no se toca.
        assertEquals("se oyó cambiada en llamada", AppDiag.sanitizeNote(" se oyó cambiada en llamada "))
    }

    @Test fun informeCompletoSinSecretosYSinMedirHonesto() {
        val labels = AppDiag.Labels(
            title = "Diagnóstico por aplicación", generated = "Generado", app = "Aplicación",
            device = "Dispositivo", mode = "Modo", shizuku = "Shizuku", live = "En vivo",
            latency = "Latencia", unmeasured = "Sin medir", targets = "Aplicaciones",
            installed = "Instalada", notInstalled = "No instalada", mic = "Micrófono",
            lastResult = "Último", noResult = "Sin registrar", history = "Historial",
            note = "Nota", noSecrets = "Sin claves API, tokens ni contraseñas.",
        )
        val entries = listOf(entry(note = "api_key=sk-secreto12345678 se oyó bien"))
        val text = AppDiag.report(
            labels, "2026-12-19 15:30", "2.1.4 (255)", "Android 16 RedMagic",
            "Shizuku", "autorizado", liveOn = false, latencyMs = null,
            targets = listOf(
                AppDiag.TargetLine("WhatsApp", "com.whatsapp", true, "automático", "Funcionó"),
                AppDiag.TargetLine("Llamada normal", null, null, "sistema", null),
            ),
            entries = entries,
            resultText = { it.id }, targetLabel = { it }, formatTime = { "t$it" },
        )
        assertTrue(text.contains("Latencia: Sin medir"))
        assertTrue(text.contains("WhatsApp (com.whatsapp): Instalada"))
        assertTrue(text.contains("Llamada normal: -"))
        assertTrue(text.contains("whatsapp · worked"))
        assertFalse(text.contains("sk-secreto12345678"))
        assertTrue(text.contains("Sin claves API"))
        // Con latencia medida se muestra el número real, no «sin medir».
        val measured = AppDiag.report(labels, "g", "v", "d", "m", "s", true, 320L,
            emptyList(), listOf(entry(lat = 320L)), { it.id }, { it }, { "t$it" })
        assertTrue(measured.contains("Latencia: 320 ms"))
    }
}
