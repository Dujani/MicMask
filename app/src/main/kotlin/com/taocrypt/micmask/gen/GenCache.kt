package com.taocrypt.micmask.gen

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.Prefs
import java.io.File
import java.security.MessageDigest

/**
 * No. 41, puntos 5 y 6 de optimización de batería (sin quitar funciones):
 *
 * 5. Caché de resultados: cada generación se guarda con su huella (voz,
 *    texto exacto, ajustes relevantes, modelo/versión y modo). Si se pide
 *    exactamente lo mismo se entrega lo guardado al instante, sin
 *    reprocesar y con la misma calidad. Si cambia voz, texto, un ajuste,
 *    el modelo o el modo, la huella cambia y no se reutiliza nada.
 *    Se puede vaciar desde Ajustes con tamaño honesto.
 *
 * 6. Aviso honesto antes de una generación larga: tiempo y gasto
 *    estimado (sin inventar % de batería) y elección Calidad/Velocidad.
 *    La elección cambia pasos reales de procesamiento:
 *    - Calidad: calibración A/B con 3 candidatos (samples), vocoder ORT
 *      de grafo completo, bloque estándar 0,3 s y más pasos mínimos AR
 *      en GPT-SoVITS. Más fiel en consonantes y naturalidad, más lenta.
 *    - Velocidad: un solo candidato sin sondas A/B, vocoder automático
 *      (el más rápido medido en el teléfono), bloque ahorrador 0,5 s y
 *      menos pasos mínimos AR. Termina antes, gasta menos y suena algo
 *      más plana.
 *    Las generaciones cortas no se bloquean con el aviso: usan el modo
 *    recordado.
 */
enum class GenMode {
    QUALITY, SPEED;

    /** Vocoder LiveRvc: 1 = ORT grafo completo, 0 = automático más rápido medido. */
    val vocoder: Int get() = if (this == QUALITY) 1 else 0

    /** Tier LiveRvc: 1 = estándar 0,3 s, 2 = ahorrador 0,5 s. */
    val tier: Int get() = if (this == QUALITY) 1 else 2

    /** Candidatos de calibración A/B en samples (sondas reales de conversión). */
    val abCandidates: Int get() = if (this == QUALITY) 3 else 1

    /** Pasos mínimos AR en GPT-SoVITS. */
    val gsvMinSteps: Int get() = if (this == QUALITY) 45 else 25

    companion object {
        fun fromName(name: String?): GenMode =
            entries.firstOrNull { it.name == name } ?: QUALITY
    }
}

/** Rutas de generación larga conocidas, con su unidad de coste. */
enum class GenRoute(val id: String) {
    SAMPLES("samples"),      // unidad: sample que falta
    TTS2("tts2"),            // unidad: carácter (texto → voz clonada)
    GSV("gsv"),              // unidad: carácter (GPT-SoVITS)
}

object GenEstimate {
    /** Umbral de «generación larga» por ruta: por debajo no hay aviso. */
    fun longThreshold(route: GenRoute): Int = when (route) {
        GenRoute.SAMPLES -> 9
        GenRoute.TTS2 -> 120
        GenRoute.GSV -> 20
    }

    fun isLong(route: GenRoute, units: Int): Boolean = units >= longThreshold(route)

    /**
     * Ritmo orientativo por unidad y modo cuando aún no hay medición en
     * este teléfono. Es una estimación declarada como tal en el aviso;
     * en cuanto una generación termina, el ritmo real medido lo sustituye.
     */
    fun defaultMsPerUnit(route: GenRoute, mode: GenMode): Long = when (route) {
        GenRoute.SAMPLES -> if (mode == GenMode.QUALITY) 9_000L else 6_000L
        GenRoute.TTS2 -> if (mode == GenMode.QUALITY) 90L else 55L
        GenRoute.GSV -> if (mode == GenMode.QUALITY) 1_400L else 900L
    }

    /** Tiempo estimado total en ms para [units] con el ritmo dado. */
    fun estimateMs(route: GenRoute, mode: GenMode, units: Int, measuredMsPerUnit: Long?): Long {
        val rate = measuredMsPerUnit?.takeIf { it > 0 } ?: defaultMsPerUnit(route, mode)
        return rate * units.coerceAtLeast(0)
    }

    /**
     * Pasos reales de conversión que hará cada modo en samples: Calidad
     * añade las sondas A/B (candidatos − 1 conversiones extra, la ganadora
     * se reutiliza); Velocidad no hace sondas.
     */
    fun sampleConversions(mode: GenMode, missing: Int): Int =
        missing.coerceAtLeast(0) + (mode.abCandidates - 1).coerceAtLeast(0)
}

/**
 * Almacén de resultados por huella en un directorio. Puro (sin Android)
 * para poder probarlo en JVM: acierto, invalidación y vaciado.
 */
class GenCacheStore(val dir: File) {

    /** Huella SHA-256 de las partes, con separador que no aparece en textos. */
    fun fingerprint(parts: List<String>): String {
        val md = MessageDigest.getInstance("SHA-256")
        for (p in parts) {
            md.update(p.toByteArray(Charsets.UTF_8))
            md.update(0)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun dataFile(fp: String) = File(dir, "$fp.wav")
    private fun metaFile(fp: String) = File(dir, "$fp.meta")

    /**
     * Resultado guardado para esta huella exacta, o null. La meta debe
     * coincidir con las partes pedidas: si no, no se reutiliza (invalidado).
     */
    fun get(parts: List<String>): File? {
        val fp = fingerprint(parts)
        val f = dataFile(fp)
        if (!f.isFile || f.length() <= 44) return null
        val meta = runCatching { metaFile(fp).readText() }.getOrNull() ?: return null
        return if (meta == parts.joinToString("\u0000")) f else null
    }

    /** Guarda una copia del resultado con su huella; devuelve el archivo en caché. */
    fun put(parts: List<String>, src: File): File? {
        if (!src.isFile || src.length() <= 44) return null
        dir.mkdirs()
        val fp = fingerprint(parts)
        val dst = dataFile(fp)
        val tmp = File(dir, "$fp.part")
        return runCatching {
            src.copyTo(tmp, overwrite = true)
            if (dst.exists()) dst.delete()
            if (!tmp.renameTo(dst)) { tmp.copyTo(dst, overwrite = true); tmp.delete() }
            metaFile(fp).writeText(parts.joinToString("\u0000"))
            dst
        }.onFailure { tmp.delete() }.getOrNull()
    }

    fun sizeBytes(): Long =
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun count(): Int =
        dir.listFiles()?.count { it.isFile && it.name.endsWith(".wav") } ?: 0

    /** Vacía todo; devuelve bytes liberados (medidos antes de borrar). */
    fun clear(): Long {
        val before = sizeBytes()
        if (dir.exists()) dir.deleteRecursively()
        return before
    }
}

/** Fachada Android: directorio real, modo recordado y ritmos medidos. */
object GenCache {
    const val DIR = "gen-cache-v1"
    private const val KEY_MODE = "gen_mode"

    fun store(ctx: Context): GenCacheStore = GenCacheStore(File(ctx.filesDir, DIR))

    /** Tamaño honesto de la caché de resultados: generaciones + samples locales. */
    fun totalSizeBytes(ctx: Context): Long {
        var total = store(ctx).sizeBytes()
        val samples = File(ctx.filesDir, "voice-samples-v3")
        if (samples.exists()) total += samples.walkTopDown()
            .filter { it.isFile }.sumOf { it.length() }
        return total
    }

    fun totalCount(ctx: Context): Int {
        var n = store(ctx).count()
        val samples = File(ctx.filesDir, "voice-samples-v3")
        if (samples.exists()) n += samples.walkTopDown()
            .count { it.isFile && it.name.endsWith(".wav") }
        return n
    }

    /**
     * Vacía la caché de resultados (generaciones y samples generados
     * localmente). No toca voces, modelos ni samples originales
     * descargados de la fuente. Devuelve bytes liberados.
     */
    fun clearAll(ctx: Context): Long {
        var freed = store(ctx).clear()
        val samples = File(ctx.filesDir, "voice-samples-v3")
        if (samples.exists()) {
            freed += samples.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            samples.deleteRecursively()
        }
        L.i("gen-cache: vaciada, liberados $freed bytes")
        return freed
    }

    fun rememberedMode(ctx: Context): GenMode =
        GenMode.fromName(Prefs.main(ctx).getString(KEY_MODE, null))

    fun rememberMode(ctx: Context, mode: GenMode) {
        Prefs.main(ctx).edit().putString(KEY_MODE, mode.name).apply()
    }

    /** Ritmo real medido en este teléfono (ms/unidad), o null si aún no hay. */
    fun measuredMsPerUnit(ctx: Context, route: GenRoute, mode: GenMode): Long? {
        val v = Prefs.main(ctx).getLong("gen_rate_${route.id}_${mode.name}", 0L)
        return v.takeIf { it > 0 }
    }

    /** Registra el ritmo de una generación terminada para estimar la siguiente. */
    fun recordRate(ctx: Context, route: GenRoute, mode: GenMode, elapsedMs: Long, units: Int) {
        if (units <= 0 || elapsedMs <= 0) return
        val rate = (elapsedMs / units).coerceIn(1L, 600_000L)
        Prefs.main(ctx).edit()
            .putLong("gen_rate_${route.id}_${mode.name}", rate).apply()
        L.i("gen-cache: ritmo ${route.id}/${mode.name} = $rate ms/unidad")
    }
}
