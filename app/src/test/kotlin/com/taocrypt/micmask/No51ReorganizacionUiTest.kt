package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.LangDstAll
import com.taocrypt.micmask.ui2.LangSrcAll
import com.taocrypt.micmask.ui2.cpuPercent
import com.taocrypt.micmask.ui2.ramPercent
import com.taocrypt.micmask.ui2.uniformRowSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** No. 51 frente D: reorganización UI según capturas de Dujani. */
class No51ReorganizacionUiTest {
    private fun src(path: String): String {
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(4) {
            val f = File(dir, path)
            if (f.isFile) return f.readText()
            dir = dir.parentFile ?: dir
        }
        error("no encontrado: $path")
    }
    private val cloud get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/CloudPage.kt")
    private val online get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/OnlinePage.kt")
    private val translate get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/TranslatePage.kt")
    private val app get() = src("app/src/main/kotlin/com/taocrypt/micmask/ui2/V2App.kt")
    private val vm get() = src("app/src/main/kotlin/com/taocrypt/micmask/MainViewModel.kt")

    @Test fun rejillaUniforme4Columnas() {
        assertEquals(listOf(4, 4, 1), uniformRowSizes(9))   // Desde
        assertEquals(listOf(4, 4), uniformRowSizes(8))      // Hacia
        assertEquals(listOf(3), uniformRowSizes(3))         // Casa/Rentado/Sin servidor
        assertEquals(listOf(4, 1), uniformRowSizes(5))      // prioridad 1..5
        assertEquals(listOf(4, 4, 4, 1), uniformRowSizes(13)) // 12 modelos + «+N más»
        assertEquals(emptyList<Int>(), uniformRowSizes(0))
        // Grupos pedidos usan la rejilla uniforme.
        assertTrue(cloud.split("UniformChipGrid(").size >= 8)
        assertTrue(online.contains("modelos más"))
        assertTrue(online.contains("cellHeight = 52.dp"))
    }

    @Test fun idiomasUnSoloSelectorUniversal() {
        assertEquals(listOf("auto", "es", "en", "pt", "fr", "de", "it", "ja", "zh"), LangSrcAll)
        assertEquals(listOf("es", "en", "pt", "fr", "de", "it", "ja", "zh"), LangDstAll)
        // Selector completo solo en Traducción; Online/Nube resumen + botón.
        assertTrue(translate.contains("UniversalLangSelector("))
        assertFalse(online.contains("UniversalLangSelector("))
        assertFalse(cloud.contains("UniversalLangSelector("))
        assertTrue(online.contains("UniversalLangSummary(on.srcLang, on.dstLang)"))
        assertTrue(cloud.contains("UniversalLangSummary(cl.srcLang, cl.dstLang)"))
        assertFalse(online.contains("onSetSrc"))
        assertFalse(cloud.contains("clSetSrc"))
        // Arranque unificado: los tres estados nacen del mismo par.
        assertEquals(3, vm.split("srcLang = universalLangSrc()").size - 1)
        assertEquals(3, vm.split("dstLang = universalLangDst()").size - 1)
    }

    @Test fun modulosOcultosPeroAccesibles() {
        assertTrue(cloud.contains("var showModules by remember { mutableStateOf(false) }"))
        assertTrue(cloud.contains("Ver módulos de tu servidor ({0})"))
        assertTrue(cloud.contains("if (showModules)"))
        assertTrue(cloud.contains("CLOUD_MODULES.forEach"))
        assertTrue(cloud.contains("Sin comprobar"))
    }

    @Test fun cpuRamEnCambiarVozNoEnOnline() {
        assertEquals(25, cpuPercent(2000, 1000, 8))
        assertNull(cpuPercent(10, 0, 8))
        assertEquals(70, ramPercent(1000, 300))
        assertNull(ramPercent(0, 0))
        assertTrue(app.contains("item(key = \"cpu_ram\")"))
        assertTrue(app.contains("CpuRamGauges("))
        assertFalse(online.contains("Gauge(\"CPU\""))
        assertFalse(online.contains("Gauge(\"RAM\""))
    }

    @Test fun repositorioOcultoYMasEnOtros() {
        val repoTitle = app.substringAfter("item(key = \"repo_title\")")
            .substringBefore("if (st.repoMsg.isNotEmpty()")
        assertFalse(repoTitle.contains("MiuixIcons.Refresh"))
        assertFalse(repoTitle.contains("SmallTitle(tr(\"模型仓库\")"))
        // Gestión sigue en Ajustes (Actualizar todo / Añadir repositorio).
        assertTrue(app.contains("刷新全部"))
        // «Más» fuera de la lista de voces; entradas en Ajustes -> Otros.
        assertFalse(app.contains("SmallTitle(tr(\"更多\"))"))
        assertTrue(app.contains("open(\"others\")"))
        assertTrue(app.contains("private fun OtrosPage"))
        listOf("localstudio", "importer", "mv2extract", "file", "translate",
            "online", "cloud", "tts2", "tts").forEach { route ->
            assertTrue(route, app.contains("open(\"$route\")"))
        }
    }

    @Test fun cabeceraFijaConFondoOpaco() {
        assertTrue(app.contains("cabecera fija con fondo OPACO"))
        assertTrue(app.contains("persColors().bg.copy(alpha = 1f)"))
    }
}
