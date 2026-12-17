package com.taocrypt.micmask.models

/**
 * Catálogo de modelos descargables (fase 16), mostrado en la pantalla
 * GPT-SoVITS: cada entrada dice su peso fijado y si está descargada de
 * verdad en el teléfono; el botón Descargar solo aparece si falta o la
 * verificación de tamaño no cuadra, y descarga dentro de la app con
 * progreso real y reanudación. Las entradas las construye el ViewModel
 * desde cada almacén (estado real, nada decorativo).
 */
data class CatalogEntry(
    val id: String,
    /** Clave para tr() con el nombre visible. */
    val labelKey: String,
    /** Peso total fijado en bytes (0 = depende del repositorio). */
    val bytes: Long,
    val downloaded: Boolean,
    /** Detalle corto opcional (clave tr() o texto ya compuesto). */
    val detail: String = "",
    /** No. 23: función del catálogo (clave tr()). */
    val functionKey: String = "",
    /** RAM estimada en MB (0 = no aplica). */
    val ramMb: Int = 0,
    /** Compatibilidad estimada 0–100 (-1 = no aplica). */
    val compatPercent: Int = -1,
    /** Procesador usable: CPU/GPU/NPU (clave tr() si lleva texto). */
    val processorKey: String = "",
    val license: String = "",
    /** Nota o causa honesta (clave tr()). */
    val noteKey: String = "",
    /** Estado visible si no es Descargado/No descargado (clave tr()). */
    val stateKey: String = "",
    /** false = informativo o no viable: nunca ofrece Descargar. */
    val downloadable: Boolean = true,
) {
    /** Descargar solo si falta; si ya está, no se re-descarga. */
    val canDownload: Boolean get() = downloadable && !downloaded
}

object ModelCatalog {
    const val GPT_SOVITS = "gptsovits"
    const val WHISPER = "whisper"
    const val ANALYSIS = "analysis"
    const val BASE = "hubert-rmvpe"
    const val MEANVC2 = "meanvc2"
    const val POCKET = "pocket"
    const val CHATTERBOX = "chatterbox"
    fun piper(voiceId: String) = "piper:$voiceId"
    fun opus(src: String, dst: String) = "opus:$src-$dst"

    /** Orden fijo del catálogo en pantalla. */
    val ORDER = listOf(GPT_SOVITS, WHISPER, ANALYSIS, BASE, MEANVC2, POCKET, CHATTERBOX)

    fun sort(entries: List<CatalogEntry>): List<CatalogEntry> =
        entries.sortedWith(compareBy({ e ->
            val i = ORDER.indexOf(e.id.substringBefore(':'))
            if (i >= 0) i else ORDER.size
        }, { it.id }))
}
