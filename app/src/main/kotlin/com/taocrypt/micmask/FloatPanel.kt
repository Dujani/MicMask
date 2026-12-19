package com.taocrypt.micmask

import android.content.res.Resources
import android.os.Build
import android.view.WindowManager

/**
 * No. 50 frente B: helpers compartidos de los paneles flotantes
 * (LiveFloatService, FloatingPlayService y link/LinkOverlayService).
 * Conversiones exactas a las copias anteriores, sin cambio visual:
 * LiveFloat/FloatingPlay truncaban y LinkOverlay redondeaba con +0.5,
 * diferencia intencional que se conserva con [roundHalf].
 */
internal fun floatDp(density: Float, v: Int, roundHalf: Boolean = false): Int =
    if (roundHalf) (v * density + 0.5f).toInt() else (v * density).toInt()

/** Tamaño de pantalla en píxeles (antes copiado en LiveFloat y LinkOverlay). */
internal fun overlayScreenSize(wm: WindowManager, resources: Resources): Pair<Int, Int> =
    if (Build.VERSION.SDK_INT >= 30) wm.currentWindowMetrics.bounds.let { it.width() to it.height() }
    else resources.displayMetrics.let { it.widthPixels to it.heightPixels }
