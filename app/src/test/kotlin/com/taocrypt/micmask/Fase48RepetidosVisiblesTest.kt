package com.taocrypt.micmask

import com.taocrypt.micmask.tts.TtsFlowState
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** No. 48: resto de repetidos visibles, sin adelantar código interno 49-50. */
class Fase48RepetidosVisiblesTest {
    private fun src(path: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val f = File(dir, path)
            if (f.isFile) return f.readText()
            dir = dir.parentFile ?: dir
        }
        error("no encontrado: $path")
    }
    private fun vm() = src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")
    private fun ui() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/UiDesign.kt")

    @Test fun entornoUnicoYAnclas() {
        assertTrue(ui().contains("env_sel"))
        assertTrue(ui().contains("SubJump.go(\"cloud-auto\")"))
        assertTrue(ui().contains("SubJump.go(\"studio-presets\")"))
        assertTrue(ui().contains("SettingsJump.go(\"backup\")"))
        assertFalse(ui().contains("AccessTile(Icons.Outlined.PhoneAndroid, \"LOCAL\""))
    }

    @Test fun transmitirUnQrUnInterruptor() {
        val link = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/LinkPage.kt")
        assertFalse(link.contains("QrImage(qr, Modifier.size(176.dp))"))
        assertTrue(ui().contains("LinkHub.setReceive(it)"))
        assertFalse(link.contains("SwitchPreference(checked = ls.rxWant"))
    }

    @Test fun descargasSinDuplicar() {
        assertTrue(vm().contains("fun pkgClaim"))
        assertTrue(vm().contains("pkgClaim(pkgId)"))
        assertTrue(vm().contains("AnalysisPack.missingBytes(ctx)"))
        val cat = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/ModelCatalogUi.kt")
        assertTrue(cat.contains("st.dlId?.startsWith(\"base\")") || vm().contains("dlId?.startsWith(\"base\")"))
    }

    @Test fun ttsOrigenYCompartidos() {
        val done = TtsFlowState.Done(File("x.wav"), 1f, 10L, true, "online", "hola")
        assertEquals("online", done.origin)
        assertEquals("hola", done.text)
        assertTrue(vm().contains("tts_shared_text"))
        assertTrue(vm().contains("origin = \"translate\""))
        assertFalse(vm().contains("tts2SetText(out)"))
        assertTrue(vm().contains("putFloat(\"tts2_speed\", v).putFloat(\"ttsSpeed\", v)"))
    }

    @Test fun freeLlmCifrasUnaVezEHibridoHonesto() {
        val on = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/OnlinePage.kt")
        assertFalse(on.contains("Datos catálogo {0}"))
        assertFalse(on.contains("Utilizables con tu clave: {0}"))
        assertTrue(on.contains("modelos utilizables"))
        assertTrue(on.contains("Local aún no conectado"))
        assertTrue(on.contains("vm.onTestConnection(prov.id)"))
        assertTrue(on.contains("vm.onDeleteKey(prov.id)"))
    }

    @Test fun temaCopiaActualizacion() {
        val pers = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/Personalization.kt")
        assertTrue(pers.contains("bg == -1L && inheritedBg.luminance()"))
        val backup = src("app/src/main/kotlin/com/taocrypt/micmask/backup/BackupPlus.kt")
        assertTrue(backup.contains("!it.name.endsWith(\".meta\")"))
        assertTrue(backup.contains("startsWith(\"https://\""))
        val upd = src("app/src/main/kotlin/com/taocrypt/micmask/update/Updater.kt")
        assertTrue(upd.contains("bk_before_tag"))
        assertTrue(upd.contains("automatic && !autoCheck"))
    }

    @Test fun panelFlotanteUnIniciar() {
        val f = src("app/src/main/kotlin/com/taocrypt/micmask/LiveFloatService.kt")
        assertTrue(f.contains("vm.pickMode(i)"))
        assertFalse(f.contains("chip(tr(\"界面：Monitorización\")"))
        assertTrue(f.contains("pendingSub = \"tts2\""))
    }

    @Test fun zipDatasetDeAudiosSinModelo() {
        fun e(n: String) = ZipImport.EntryInfo(n, n.substringAfterLast('/'), 1000)
        assertTrue(ZipImport.isAudioDataset(listOf(e("voz/001.wav"), e("voz/002.wav"), e("voz/003.mp3"))))
        assertEquals(2, ZipImport.audioCount(listOf(e("a.wav"), e("b.flac"), e("c.txt"))))
        assertFalse(ZipImport.isAudioDataset(listOf(e("voz.pth"), e("a.wav"))))
        assertFalse(ZipImport.isAudioDataset(listOf(e("modelo.onnx"))))
        assertFalse(ZipImport.isAudioDataset(emptyList()))
        assertTrue(vm().contains("datasetZipDialog"))
        val v2 = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/V2App.kt")
        assertTrue(v2.contains("Ir a Extraer timbre"))
        assertTrue(v2.contains("dataset de voz, no un modelo"))
    }

    @Test fun whatsNew48() {
        assertTrue(WhatsNew.notes().count { it.contains("NO. 48") || it.contains("No. 48") } >= 4)
    }
}
