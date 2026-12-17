package com.taocrypt.micmask

import android.os.Build

/**
 * Marca/modelo reales del teléfono para la tarjeta Preset (corrección Dujani
 * 2026-12-16): se detectan de Build.MANUFACTURER/BRAND/MODEL y se muestran
 * como texto de marca + símbolo vectorial fiel de la marca en el hexágono
 * (BrandMark.kt; sin incrustar logotipos con licencia de terceros).
 */
object DeviceBrand {

    /** Nombre de marca legible a partir de fabricante/marca/modelo. */
    fun brand(manufacturer: String, brand: String, model: String): String {
        val m = manufacturer.lowercase(); val b = brand.lowercase(); val mo = model.lowercase()
        return when {
            "redmagic" in m || "redmagic" in b || "redmagic" in mo ||
                (("nubia" in m || "nubia" in b) && mo.startsWith("nx")) -> "RedMagic"
            "samsung" in m || "samsung" in b -> "Samsung"
            "xiaomi" in m || "xiaomi" in b || "redmi" in b || "poco" in b -> "Xiaomi"
            "huawei" in m || "huawei" in b -> "Huawei"
            "honor" in m || "honor" in b -> "Honor"
            "google" in m || "google" in b -> "Google Pixel"
            "oneplus" in m || "oneplus" in b -> "OnePlus"
            "oppo" in m || "oppo" in b -> "OPPO"
            "vivo" in m || "vivo" in b -> "vivo"
            "realme" in m || "realme" in b -> "realme"
            "motorola" in m || "motorola" in b -> "Motorola"
            "sony" in m || "sony" in b -> "Sony"
            "asus" in m || "asus" in b -> "ASUS"
            "nubia" in m || "nubia" in b -> "nubia"
            manufacturer.isNotBlank() -> manufacturer.replaceFirstChar { it.uppercase() }
            brand.isNotBlank() -> brand.replaceFirstChar { it.uppercase() }
            else -> "Android"
        }
    }

    fun currentBrand(): String = brand(
        Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty(), Build.MODEL.orEmpty())

    fun currentModel(): String = Build.MODEL.orEmpty()

    /** Nombre comercial conocido + código de modelo; si no se conoce, el código tal cual. */
    fun modelName(model: String): String = when (model.uppercase()) {
        "NX789J" -> "10 Pro (NX789J)"
        else -> model
    }

    fun currentModelName(): String = modelName(currentModel())
}
