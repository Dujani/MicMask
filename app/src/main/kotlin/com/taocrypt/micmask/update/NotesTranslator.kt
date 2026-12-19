package com.taocrypt.micmask.update

import android.content.Context
import com.taocrypt.micmask.I18n
import com.taocrypt.micmask.L
import com.taocrypt.micmask.translate.TranslateEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Notas de versión traducidas al idioma activo con el ML Kit que ya trae
 * la app ([TranslateEngine.translateMlkit]), por bloques para no pasar el
 * límite de una sola llamada ni mezclar apartados.
 *
 * - Caché por etiqueta + idioma + huella SHA-256 de las notas: si las
 *   notas cambian, la huella cambia y no se sirve una traducción vieja.
 * - Si la traducción falla, se devuelve el error completo y la interfaz
 *   muestra el original; nunca se inventa una traducción.
 * - Si el idioma detectado ya es el activo (notas del fork en español),
 *   se devuelve el original sin tocar ML Kit.
 */
object NotesTranslator {

    private const val PREFS = "notes_translation_cache"
    private const val MAX_BLOCK = 1200
    private const val MAX_CACHE_ENTRIES = 40

    /** Huella SHA-256 (hex) del texto exacto de las notas. */
    fun fingerprint(notes: String): String =
        MessageDigest.getInstance("SHA-256").digest(notes.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** Clave de caché: etiqueta + idioma + huella. */
    fun cacheKey(tag: String, lang: String, notes: String): String =
        "$tag|$lang|${fingerprint(notes)}"

    /**
     * Bloques traducibles: se corta por párrafos (línea en blanco) y los
     * párrafos largos por líneas, sin partir una línea salvo que ella sola
     * pase el máximo. Los bloques de código y las URL sueltas se marcan
     * como no traducibles y pasan tal cual.
     */
    fun blocks(notes: String, maxChars: Int = MAX_BLOCK): List<String> {
        if (notes.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        for (para in notes.split(Regex("\n\\s*\n"))) {
            val p = para.trim('\n')
            if (p.isBlank()) continue
            if (p.length <= maxChars) { out += p; continue }
            var cur = StringBuilder()
            fun flush() { if (cur.isNotEmpty()) { out += cur.toString(); cur = StringBuilder() } }
            for (line in p.lines()) {
                if (line.length > maxChars) {
                    flush()
                    var i = 0
                    while (i < line.length) {
                        val end = minOf(i + maxChars, line.length)
                        out += line.substring(i, end); i = end
                    }
                    continue
                }
                if (cur.isNotEmpty() && cur.length + 1 + line.length > maxChars) flush()
                if (cur.isNotEmpty()) cur.append('\n')
                cur.append(line)
            }
            flush()
        }
        return out
    }

    /** ¿Merece traducción este bloque? Código, URL suelta o sin letras, no. */
    fun isTranslatable(block: String): Boolean {
        val t = block.trim()
        if (t.isEmpty() || t.startsWith("```")) return false
        if (t.startsWith("http://") || t.startsWith("https://")) {
            if (!t.contains(' ') && !t.contains('\n')) return false
        }
        return t.any { it.isLetter() }
    }

    /** Error completo con su cadena de causas, sin resumir. */
    fun formatError(e: Throwable): String = buildString {
        var cur: Throwable? = e
        var first = true
        while (cur != null) {
            if (!first) append("\nCausa: ")
            append(cur.javaClass.name)
            cur.message?.takeIf { it.isNotBlank() }?.let { append(": ").append(it) }
            first = false
            cur = cur.cause?.takeIf { it !== cur }
        }
    }

    /**
     * Traduce [notes] al idioma activo. Éxito con el mismo texto si ya está
     * en ese idioma; fallo con el error completo si ML Kit no puede.
     */
    suspend fun translate(ctx: Context, tag: String, notes: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (notes.isBlank()) return@withContext Result.success(notes)
            val target = I18n.code
            val key = cacheKey(tag, target, notes)
            val prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getString(key, null)?.takeIf { it.isNotBlank() }?.let {
                return@withContext Result.success(it)
            }
            try {
                val sample = notes.filter { it.isLetter() || it.isWhitespace() }.take(600)
                val source = TranslateEngine.detectLanguage(sample)
                if (source.isBlank())
                    throw IllegalStateException("ML Kit no detectó el idioma de las notas de $tag")
                if (source == target) return@withContext Result.success(notes)
                val parts = blocks(notes).map { block ->
                    if (isTranslatable(block)) TranslateEngine.translateMlkit(block, source, target)
                    else block
                }
                val translated = parts.joinToString("\n\n")
                if (translated.isBlank())
                    throw IllegalStateException("ML Kit devolvió una traducción vacía para $tag ($source->$target)")
                if (prefs.all.size >= MAX_CACHE_ENTRIES) prefs.edit().clear().apply()
                prefs.edit().putString(key, translated).apply()
                L.i("Notas $tag traducidas $source->$target (${parts.size} bloques, caché $key)")
                Result.success(translated)
            } catch (e: Exception) {
                L.w("Notas $tag: traducción a $target falló: ${formatError(e)}")
                Result.failure(e)
            }
        }
}
