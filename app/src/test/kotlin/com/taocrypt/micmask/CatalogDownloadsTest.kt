package com.taocrypt.micmask

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * No. 28: descargas de modelos simultáneas con CANCELAR en el mismo sitio
 * que DESCARGAR, progreso independiente y parcial eliminado sin residuos.
 * Fija la estructura (sin infraestructura Compose UI en el proyecto).
 */
class CatalogDownloadsTest {
    private fun src(path: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val f = File(dir, path)
            if (f.isFile) return f.readText()
            dir = dir.parentFile ?: dir
        }
        error("no encontrado: $path")
    }

    @Test fun colaConcurrenteEIndependiente() {
        val vm = src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")
        assertTrue(vm.contains("catalogDownloads"))
        assertTrue(vm.contains("Semaphore(CATALOG_MAX_CONCURRENT)"))
        assertTrue(vm.contains("const val CATALOG_MAX_CONCURRENT = 3"))
        // Ya no bloquea por otra descarga del catálogo ni de voces.
        assertTrue(!vm.contains("catalogDlId"))
        // Progreso independiente: bytes hechos/total/velocidad por entrada.
        assertTrue(vm.contains("doneBytes") && vm.contains("bytesPerSec"))
        assertTrue(vm.contains("smoothSpeed"))
    }

    @Test fun cancelarDetieneYEliminaParcial() {
        val vm = src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")
        assertTrue(vm.contains("fun catalogCancelDownload"))
        assertTrue(vm.contains("catalogThreads[id]?.interrupt()"))
        assertTrue(vm.contains("catalogDeletePartial(id)"))
        val repo = src("app/src/main/kotlin/com/taocrypt/micmask/repo/ModelRepo.kt")
        assertTrue(repo.contains("fun deleteWithPartial"))
        assertTrue(repo.contains("\".part\"") && repo.contains("\".part.meta\""))
        assertTrue(repo.contains("\".seg\""))
        val tr = src("app/src/main/kotlin/com/taocrypt/micmask/translate/TranslateEngine.kt")
        assertTrue(tr.contains("fun deleteOpus"))
    }

    @Test fun cancelarEnElMismoSitioQueDescargar() {
        val ui = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/ModelCatalogUi.kt")
        assertTrue(ui.contains("vm.catalogCancelDownload(e.id)"))
        assertTrue(ui.contains("TextButton(tr(\"取消\")"))
        assertTrue(ui.contains("dlInfoText(dl.doneBytes, dl.totalBytes, dl.bytesPerSec)"))
        assertTrue(ui.contains("En cola"))
        assertTrue(!ui.contains("uno por uno"))
    }
}
