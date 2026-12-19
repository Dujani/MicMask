package com.taocrypt.micmask

import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** No. 47: integración alpha.14 upstream sin adelantar repetidos 48-50. */
class Fase47Alpha14Test {
    private fun src(path: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val f = File(dir, path)
            if (f.isFile) return f.readText()
            dir = dir.parentFile ?: dir
        }
        error("no encontrado: $path")
    }

    @Test fun applioYLatencia() {
        val pth = src("core/src/main/kotlin/micmask/core/PthImport.kt")
        assertTrue(pth.contains("HiFi-GAN"))
        assertTrue(src("app/src/main/kotlin/com/taocrypt/micmask/ui2/LatencyHelp.kt").contains("MV2_HINT_MS"))
        assertTrue(src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt").contains("fun liveVoiceIsRvc()"))
    }

    @Test fun transmitirFeedbackYVoz() {
        val link = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/LinkPage.kt")
        assertTrue(link.indexOf("隧道内不加密") < link.indexOf("传音时不熄屏"))
        val beacon = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/BeaconUi.kt")
        assertTrue(beacon.contains("LogExportCheck.check"))
        assertFalse(beacon.contains("len in 2..2000"))
        assertTrue(File("app/src/main/kotlin/com/taocrypt/micmask/ShotCompress.kt").exists() ||
            src("app/src/main/kotlin/com/taocrypt/micmask/ShotCompress.kt").isNotEmpty())
        assertTrue(src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")
            .contains("val label = ModelStore.voiceLabel(ctx, v)"))
    }

    @Test fun whatsNew47() {
        assertTrue(WhatsNew.notes().any { it.contains("NO. 47") || it.contains("No. 47") })
    }
}
