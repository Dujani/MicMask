package com.taocrypt.micmask.ui2

/** Modo de interfaz elegido por Dujani: Normal (imágenes 1-4) / Avanzada (imágenes 5-8). */
enum class UiMode { NORMAL, ADVANCED }

object UiModeLogic {
    /** Valor guardado en prefs "ui"/"uimode_adv"; cualquier valor desconocido = Normal. */
    fun fromStored(advanced: Boolean?): UiMode = if (advanced == true) UiMode.ADVANCED else UiMode.NORMAL
    fun toStored(mode: UiMode): Boolean = mode == UiMode.ADVANCED
    fun toggle(mode: UiMode): UiMode = if (mode == UiMode.NORMAL) UiMode.ADVANCED else UiMode.NORMAL
    /** Entornos del selector: LOCAL y ONLINE implementados; NUBE/AUTOMÁTICO honestos «En preparación». */
    fun environmentEnabled(index: Int): Boolean = index == 0 || index == 1
}
