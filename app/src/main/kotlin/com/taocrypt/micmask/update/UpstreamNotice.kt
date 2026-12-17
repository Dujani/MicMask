package com.taocrypt.micmask.update

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * Aviso de nueva versión del proyecto original Taocrypt/MicMask (fase 16).
 *
 * Al abrir la app se consulta la última release upstream y, si es distinta
 * de la última ya vista, se muestra un diálogo informativo: versión, fecha
 * y cambios, con «Ver cambios» (abre la página upstream) y «Más tarde».
 * Nunca se descarga ni se instala la versión original: instalarla borraría
 * el español y los ajustes del fork; las actualizaciones instalables siguen
 * siendo solo las de Dujani/MicMask ([Updater]).
 *
 * Primera vez: se registra la release actual como base sin mostrar diálogo
 * (no hay «novedad» que anunciar); las siguientes sí avisan. «Más tarde»
 * cierra por esta sesión y vuelve a avisar en la próxima apertura;
 * «Ver cambios» marca la versión como vista.
 */
object UpstreamNotice {

    const val REPO = "https://github.com/Taocrypt/MicMask"
    private const val API_LIST = "https://api.github.com/repos/Taocrypt/MicMask/releases?per_page=5"
    private const val PREF_SEEN = "upstream_seen_tag"

    data class Notice(val tag: String, val name: String, val publishedAt: String, val notes: String, val pageUrl: String)

    val notice = MutableStateFlow<Notice?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var checking = false

    /** Decisión pura (pruebas JVM): avisar solo si hay tag nuevo y ya había base. */
    fun shouldShow(tag: String, seen: String?): Boolean =
        tag.isNotBlank() && !seen.isNullOrBlank() && tag != seen

    /** Fecha ISO de GitHub → yyyy-MM-dd para el diálogo. */
    fun dateOf(iso: String): String = iso.substringBefore('T').ifBlank { iso }

    @Volatile private var laterTag: String? = null
    fun check(ctx: Context) {
        if (checking || notice.value != null) return
        checking = true
        val app = ctx.applicationContext
        scope.launch {
            try {
                val latest = fetchLatest() ?: return@launch
                val seen = Prefs.main(app).getString(PREF_SEEN, null)
                when {
                    seen.isNullOrBlank() -> {
                        Prefs.main(app).edit().putString(PREF_SEEN, latest.tag).apply()
                        L.i("Upstream Taocrypt/MicMask: base registrada ${latest.tag} (sin aviso la primera vez)")
                    }
                    shouldShow(latest.tag, seen) && latest.tag != laterTag -> {
                        L.i("Upstream Taocrypt/MicMask: nueva versión ${latest.tag} (vista antes: $seen); solo aviso, no se instala")
                        notice.value = latest
                    }
                    else -> L.i("Upstream Taocrypt/MicMask: sin novedades (${latest.tag})")
                }
            } catch (e: Exception) {
                L.w("Upstream Taocrypt/MicMask: comprobación falló (${e.message})")
            } finally { checking = false }
        }
    }

    /** «Ver cambios»: marca vista y devuelve la URL a abrir. */
    fun markSeen(ctx: Context): String? {
        val n = notice.value ?: return null
        Prefs.main(ctx.applicationContext).edit().putString(PREF_SEEN, n.tag).apply()
        notice.value = null
        return n.pageUrl
    }

    /** «Más tarde»: cierra por esta sesión; avisará en la próxima apertura. */
    fun later() { laterTag = notice.value?.tag; notice.value = null }

    private fun fetchLatest(): Notice? {
        val c = (URL(API_LIST).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000
            setRequestProperty("User-Agent", "MicMask-upstream-check")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            val arr = JSONArray(c.inputStream.bufferedReader().readText())
            for (i in 0 until arr.length()) {
                val j = arr.getJSONObject(i)
                if (j.optBoolean("draft")) continue
                val tag = j.optString("tag_name")
                if (tag.isBlank()) continue
                return Notice(
                    tag = tag,
                    name = j.optString("name").ifBlank { tag },
                    publishedAt = dateOf(j.optString("published_at")),
                    notes = j.optString("body").trim(),
                    pageUrl = j.optString("html_url", "$REPO/releases"),
                )
            }
            return null
        } finally { c.disconnect() }
    }
}
