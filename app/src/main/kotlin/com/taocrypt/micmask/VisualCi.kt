package com.taocrypt.micmask

/**
 * No. 30: modo captura visual de CI (solo emulador efímero de GitHub
 * Actions). Se activa únicamente con extras de intent
 * `visual_ci`/`visual_design`/`visual_screen` al lanzar la actividad;
 * sin esos extras no cambia nada en uso real. Aplica el diseño pedido,
 * fija español y suprime diálogos de novedades/actualización para que
 * la captura sea comparable 1:1 con la referencia.
 */
object VisualCi {
    @Volatile var active = false
    @Volatile var screen: String? = null
    @Volatile var tab: Int = 0

    fun handle(ctx: android.content.Context, i: android.content.Intent?) {
        if (i?.getBooleanExtra("visual_ci", false) != true) return
        active = true
        screen = i.getStringExtra("visual_screen")
        tab = i.getIntExtra("visual_tab", 0).coerceIn(0, 3)
        I18n.set(ctx, 3) // español, como las referencias
        com.taocrypt.micmask.update.WhatsNew.accept(ctx)
        // No. 33: sin diálogo legal en la captura (oscurecía toda la pantalla
        // y contaminaba SSIM/DeltaE en las No. 31/32); solo modo CI.
        BeaconHub.acceptConsent(ctx, false)
        val design = i.getIntExtra("visual_design", -1)
        if (design >= 0) com.taocrypt.micmask.ui2.CurrentDesign.apply(ctx, design)
    }
}
