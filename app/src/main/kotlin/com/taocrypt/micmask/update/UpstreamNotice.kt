package com.taocrypt.micmask.update

import android.content.Context
import com.taocrypt.micmask.BuildConfig
import com.taocrypt.micmask.L
import com.taocrypt.micmask.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * Aviso de nueva versión del proyecto original Taocrypt/MicMask.
 *
 * Vías, en orden: Atom de releases del oficial (incluye pre-releases, sin
 * cuota de API; se filtran las etiquetas `win-*` de Windows y manda la
 * mayor) → `update.json` de esa etiqueta para las notas → API de GitHub
 * como respaldo. Antes solo se usaba la API sin autenticar (403 silencioso
 * al agotar la cuota), solo al abrir, sin filtrar `win-v0.1.0`, y la
 * primera vez se registraba la base sin avisar: así la alpha.14 oficial
 * quedó «vista» sin diálogo.
 *
 * No. 62: la base oficial integrada se registra en [INTEGRATED_BASE]
 * porque el versionName del fork seguía siendo 2.1.4-alpha.13-es.NN y
 * comparar la oficial contra la instalada avisaba como nueva una base
 * ya integrada. No. 64: base integrada v3.0.2-alpha.4; No. 65: el
 * versionName visible del fork pasa a 3.0.2-alpha.4-es.65, la misma
 * base oficial que trae dentro más la numeración del fork; esa y anteriores
 * nunca avisan; solo avisa una oficial mayor (v3.0.2-alpha.5+),
 * aunque sea la primera vez. No repite una ya vista («Ver cambios») ni
 * una pospuesta en esta sesión («Más tarde»). Mismos disparadores que el
 * fork: al abrir, a los 2 s, cada 3 min, al cambiar de pantalla y al
 * volver a primer plano ([checkIfDue]). Al integrar una base oficial
 * nueva hay que subir [INTEGRATED_BASE] en esa misma versión.
 *
 * Nunca se descarga ni se instala la versión original: instalarla
 * borraría el español y los ajustes del fork; las actualizaciones
 * instalables siguen siendo solo las de Dujani/MicMask ([Updater]).
 */
object UpstreamNotice {

    const val REPO = "https://github.com/Taocrypt/MicMask"
    /** Base oficial ya integrada en este fork (No. 64: v3.0.2-alpha.4).
     *  El aviso del original solo sale si publica una mayor que esta. */
    const val INTEGRATED_BASE = "v3.0.2-alpha.4"
    const val RELEASES_ATOM = "$REPO/releases.atom"
    private const val API_LIST = "https://api.github.com/repos/Taocrypt/MicMask/releases?per_page=20"
    private const val PREF_SEEN = "upstream_seen_tag"

    data class Notice(val tag: String, val name: String, val publishedAt: String, val notes: String, val pageUrl: String)

    val notice = MutableStateFlow<Notice?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var checking = false
    @Volatile private var lastCheckAt = 0L
    @Volatile private var laterTag: String? = null

    /**
     * Decisión pura (pruebas JVM): avisar solo si la oficial es mayor que
     * la base integrada ([base], v3.0.2-alpha.4 desde la No. 64) y mayor que la
     * instalada, aunque nunca se hubiera visto ninguna (primera vez), y no
     * repetir la ya vista ni la pospuesta en esta sesión. Si ya se vio una
     * mayor, una menor no vuelve a avisar. v3.0.2-alpha.4 o anterior: nunca,
     * porque ya viene dentro del fork y el versionName
     * 3.0.2-alpha.4-es.65 ya lo declara.
     */
    fun shouldShow(tag: String, seen: String?, installed: String, later: String? = null,
                   base: String = INTEGRATED_BASE): Boolean {
        if (tag.isBlank() || tag == later) return false
        if (!seen.isNullOrBlank() && !Updater.isNewer(tag, seen)) return false
        return Updater.isNewer(tag, base) && Updater.isNewer(tag, installed)
    }

    /** Fecha ISO de GitHub → yyyy-MM-dd para el diálogo. */
    fun dateOf(iso: String): String = iso.substringBefore('T').ifBlank { iso }

    fun updateJsonUrl(tag: String) = "$REPO/releases/download/$tag/update.json"

    /**
     * Entradas del Atom oficial: etiqueta, título y fecha por release,
     * filtrando `win-*` y etiquetas que no son versión Android.
     */
    fun parseAtomEntries(atom: String): List<Notice> {
        val entryRe = Regex("""<entry>(.*?)</entry>""", setOf(RegexOption.DOT_MATCHES_ALL))
        val tagRe = Regex("""releases/tag/([A-Za-z0-9._\-]+)""")
        val titleRe = Regex("""<title>(.*?)</title>""", setOf(RegexOption.DOT_MATCHES_ALL))
        val updatedRe = Regex("""<updated>(.*?)</updated>""")
        fun unescape(s: String) = s.replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&").trim()
        return entryRe.findAll(atom).mapNotNull { m ->
            val body = m.groupValues[1]
            val tag = tagRe.find(body)?.groupValues?.get(1) ?: return@mapNotNull null
            if (tag.startsWith("win-", ignoreCase = true)) return@mapNotNull null
            if (!Regex("^[vV]?\\d").containsMatchIn(tag)) return@mapNotNull null
            Notice(
                tag = tag,
                name = titleRe.find(body)?.groupValues?.get(1)?.let(::unescape)?.ifBlank { tag } ?: tag,
                publishedAt = dateOf(updatedRe.find(body)?.groupValues?.get(1)?.trim() ?: ""),
                notes = "",
                pageUrl = "$REPO/releases/tag/$tag",
            )
        }.distinctBy { it.tag }.toList()
    }

    /** La mayor de las entradas (salto de números incluido), o null. */
    fun bestEntry(entries: List<Notice>): Notice? {
        val best = Updater.bestTag(entries.map { it.tag }, beta = true) ?: return null
        return entries.firstOrNull { it.tag == best }
    }

    /** Comprobación al abrir / a los 2 s, con freno de 30 s entre intentos. */
    fun check(ctx: Context) {
        val now = System.currentTimeMillis()
        if (checking || notice.value != null) return
        if (lastCheckAt > 0 && now - lastCheckAt < Updater.MIN_INTERVAL_MS) return
        checking = true
        lastCheckAt = now
        val app = ctx.applicationContext
        scope.launch {
            try {
                val latest = fetchLatest()
                if (latest == null) {
                    L.w("Upstream Taocrypt/MicMask: ninguna vía devolvió una release")
                    return@launch
                }
                val seen = Prefs.main(app).getString(PREF_SEEN, null)
                if (shouldShow(latest.tag, seen, BuildConfig.VERSION_NAME, laterTag)) {
                    L.i("Upstream Taocrypt/MicMask: nueva versión ${latest.tag} " +
                        "(instalada ${BuildConfig.VERSION_NAME}, base integrada $INTEGRATED_BASE, vista antes: ${seen ?: "ninguna"}); solo aviso, no se instala")
                    notice.value = latest
                } else {
                    L.i("Upstream Taocrypt/MicMask: sin aviso (${latest.tag}, instalada ${BuildConfig.VERSION_NAME}, base integrada $INTEGRATED_BASE, vista: ${seen ?: "ninguna"})")
                }
            } catch (e: Exception) {
                L.w("Upstream Taocrypt/MicMask: comprobación falló (${e.message})")
            } finally { checking = false }
        }
    }

    /**
     * Mismos disparadores que el fork con la app abierta: periódico (3 min),
     * cambio de pantalla y primer plano (freno 30 s), respetando el ajuste
     * de comprobación automática.
     */
    fun checkIfDue(ctx: Context, screenChange: Boolean = false, foreground: Boolean = false) {
        val interval = if (screenChange || foreground) Updater.MIN_INTERVAL_MS else Updater.PERIODIC_MS
        val busy = checking || notice.value != null
        if (!Updater.shouldCheck(System.currentTimeMillis(), lastCheckAt, interval,
                Updater.autoCheck(ctx), busy)) return
        // check() aplica su propio freno de 30 s; para el periódico ya
        // pasaron 3 min, así que no bloquea.
        check(ctx)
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

    /**
     * Atom → update.json de la etiqueta mayor → API de respaldo. Si Atom da
     * la etiqueta pero ni update.json ni API responden, el aviso sale igual
     * con título/fecha del Atom y enlace a la release (sin notas), y los
     * errores completos quedan en el registro.
     */
    private fun fetchLatest(): Notice? {
        val attempts = mutableListOf<String>()
        var fromAtom: Notice? = null
        try {
            val atom = Updater.getText("$RELEASES_ATOM?_=${System.currentTimeMillis()}", 8000)
            fromAtom = bestEntry(parseAtomEntries(atom))
            if (fromAtom == null) attempts += "• Atom $RELEASES_ATOM\nSin etiquetas Android (win-* filtradas)"
        } catch (e: Exception) {
            attempts += "• Atom $RELEASES_ATOM\n${e.message ?: e.javaClass.name}"
        }
        val entry = fromAtom
        if (entry != null) {
            // Notas desde el update.json de esa etiqueta (esquema oficial).
            try {
                val r = Updater.parseUpdateJson(Updater.getText(updateJsonUrl(entry.tag), 6000), REPO)
                if (r.notes.isNotBlank() || r.tag == entry.tag) {
                    return entry.copy(
                        notes = r.notes,
                        publishedAt = dateOf(r.publishedAt).ifBlank { entry.publishedAt },
                        pageUrl = r.pageUrl.ifBlank { entry.pageUrl },
                    )
                }
                attempts += "• update.json ${updateJsonUrl(entry.tag)}\nEtiqueta '${r.tag}' distinta de '${entry.tag}' y sin notas"
            } catch (e: Exception) {
                attempts += "• update.json ${updateJsonUrl(entry.tag)}\n${e.message ?: e.javaClass.name}"
            }
        }
        // Respaldo: API de GitHub, filtrando borradores y win-*.
        try {
            val arr = JSONArray(Updater.getText(API_LIST, 8000, "application/vnd.github+json"))
            val releases = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { !it.optBoolean("draft") }
                .map { Updater.parseApiRelease(it, REPO) }
                .filter { Regex("^[vV]?\\d").containsMatchIn(it.tag) &&
                    !it.tag.startsWith("win-", ignoreCase = true) }
            val bestTag = Updater.bestTag(releases.map { it.tag }, beta = true)
            val best = releases.firstOrNull { it.tag == bestTag }
            if (best != null) {
                // Si el Atom ya dio una mayor, manda el Atom (la API puede
                // venir de caché); si es la misma, la API trae las notas.
                if (entry == null || !Updater.isNewer(entry.tag, best.tag)) {
                    return Notice(
                        tag = best.tag,
                        name = entry?.name ?: best.tag,
                        publishedAt = dateOf(best.publishedAt).ifBlank { entry?.publishedAt ?: "" },
                        notes = best.notes,
                        pageUrl = best.pageUrl,
                    )
                }
                return entry
            }
            attempts += "• API $API_LIST\nSin releases Android en la respuesta (${arr.length()} entradas)"
        } catch (e: Exception) {
            attempts += "• API $API_LIST\n${e.message ?: e.javaClass.name}"
        }
        if (attempts.isNotEmpty())
            L.w("Upstream Taocrypt/MicMask: intentos fallidos:\n" + attempts.joinToString("\n"))
        return entry
    }
}
