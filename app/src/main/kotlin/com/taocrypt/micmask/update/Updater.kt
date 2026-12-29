package com.taocrypt.micmask.update

import com.taocrypt.micmask.tr

import com.taocrypt.micmask.R
import com.taocrypt.micmask.Prefs

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.taocrypt.micmask.BuildConfig
import com.taocrypt.micmask.L
import com.taocrypt.micmask.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * 应用内更新（移植自 PureConnect 的 updater / update_mirrors）。
 *
 * Comprobación (No. 50 frente D): Atom de releases → update.json de la
 * etiqueta mayor → API de GitHub → espejos integrados, validando en cada
 * vía que la release sea utilizable (etiqueta + APK) y acumulando el error
 * completo (HTTP + cuerpo + URL) de cada intento. Parser de ambos
 * esquemas: "asset" singular + versionCode (releases reales es.48/es.49)
 * y "assets"[] con url/browser_download_url (workflow y API).
 * Descarga: espejos del usuario en orden (directo al final); en «auto»,
 * directo y espejos integrados medidos y ordenados por velocidad, con
 * progreso 0–100, bytes, velocidad y ETA en diálogo y notificación. Al
 * terminar se ofrece «Instalar»; nunca se instala solo.
 * 强制更新：发布说明里的「最低支持版本: x」，低于它时更新对话框不能关闭。
 */
object Updater {
    // Fork en español (Dujani/MicMask): las actualizaciones se buscan en el fork, no en el upstream,
    // para que una versión del upstream no borre el español. Hasta que el fork publique su primera
    // release, la comprobación responderá que no hay versiones publicadas.
    const val REPO = "https://github.com/Dujani/MicMask"
    const val RELEASES = "$REPO/releases"
    private const val API_LIST = "https://api.github.com/repos/Dujani/MicMask/releases?per_page=20"
    /** Etiqueta histórica del feed: se excluye de la API; sus rutas
     *  (`update-feed/beta.json`, `releases/latest/...`) responden 404 en el
     *  fork (todas las releases son pre-releases) y ya no se consultan. */
    const val FEED_TAG = "update-feed"
    /**
     * No. 28 (corrección de detección): todas las releases del fork son
     * pre-releases, así que `releases/latest` responde 404 y el
     * `update.json` de «latest» nunca existió; el feed `update-feed`
     * tampoco existe (404). La única vía que funcionaba era la API de
     * GitHub sin autenticar (60 peticiones/hora por IP): con comprobación
     * al abrir + cada 3 min + primer plano/cambio de pantalla se agota y
     * la detección fallaba en silencio (403) sin diálogo. El Atom de
     * releases incluye pre-releases, no consume cuota de API y trae la
     * etiqueta más nueva; con ella se lee el `update.json` real de esa
     * release. La API queda como respaldo.
     */
    const val RELEASES_ATOM = "$RELEASES.atom"
    fun updateJsonUrl(tag: String) = "$RELEASES/download/$tag/update.json"

    /** Etiquetas de versión del Atom de releases, en orden de publicación.
     *  Se descartan las de Windows (`win-v0.1.0` del oficial) y cualquier
     *  etiqueta que no empiece por número de versión. */
    fun parseAtomTags(atom: String): List<String> =
        Regex("""releases/tag/([A-Za-z0-9._\-]+)""").findAll(atom)
            .map { it.groupValues[1] }
            .filter { verTag.containsMatchIn(it) && !it.startsWith("win-", ignoreCase = true) }
            .distinct().toList()

    /** Mejor etiqueta según canal: en estable se ignoran alpha/beta/rc. */
    fun bestTag(tags: List<String>, beta: Boolean): String? =
        tags.filter { beta || !isPre(it) }
            .maxWithOrNull { a, b -> if (isNewer(a, b)) 1 else if (isNewer(b, a)) -1 else 0 }
    private const val MIRROR_LIST_API = "https://git.mxg.pub/api/github/list"
    // No. 59: sin espejos integrados. En el RedMagic el directo era
    // abandonado por lento en el arranque y la descarga quedaba colgada
    // en gh-proxy.com al 0 % (antes tvv.tw a 193 KB/s). GitHub directo
    // manda; solo quedan los espejos que el usuario configure, de respaldo.
    val BUILTIN_MIRRORS = emptyList<String>()
    private const val CH = "micmask_update"
    const val NID = 7301
    private const val NID_DONE = 7302

    // ---------------------------------------------------------------- 数据
    data class Asset(val name: String, val url: String, val size: Long, val sha256: String = "")
    data class Release(val tag: String, val notes: String, val pageUrl: String, val assets: List<Asset>, val minVersion: String?, val versionCode: Int = 0, val publishedAt: String = "") {
        val version get() = tag.removePrefix("v").removePrefix("V")
        fun forces(current: String = BuildConfig.VERSION_NAME) = minVersion != null && isNewer(minVersion, current)
        fun apk(): Asset? = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) && it.name.contains("arm64") }
            ?: assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        /** Release utilizable para descargar: etiqueta + APK con URL http(s).
         *  Sin esto no se ofrece «Descargar» ni se da la vía por buena:
         *  se cae a la siguiente fuente (API). */
        val usable: Boolean get() = tag.isNotBlank() && apk()?.url?.startsWith("http") == true
    }

    sealed class State {
        data object Idle : State()
        data object Checking : State()
        data class Latest(val tag: String) : State()
        data class Newer(val r: Release) : State()
        data class Fail(val msg: String) : State()
        data class Downloading(val r: Release, val got: Long, val total: Long, val source: String, val bps: Double, val etaSec: Long? = null) : State()
        data class Downloaded(val r: Release, val file: File) : State()
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state
    /** 是否要弹更新对话框（启动自动检查发现新版、或用户点了更新） */
    val dialog = MutableStateFlow(false)
    /** 当前必须安装的强制更新（下载失败/取消后对话框也不消失） */
    val forced = MutableStateFlow<Release?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dlJob: Job? = null
    /** 启动提示（UpdateNoticeDialog） */
    val notice = MutableStateFlow(false)
    @Volatile private var pk: PkgMeta.Kind? = null
    @Volatile private var started = false

    @Synchronized private fun pkgKind(ctx: Context): PkgMeta.Kind {
        pk?.let { return it }
        var info: PkgMeta.Info? = null
        var err: Throwable? = null
        if (!BuildConfig.DEBUG) try { info = PkgMetaSource.read(ctx) } catch (t: Throwable) { err = t }
        val k = PkgMeta.kind(BuildConfig.DEBUG, info)
        if (k == PkgMeta.Kind.U) L.w("更新：" + PkgMeta.line(k, err)) else L.i("更新：" + PkgMeta.line(k))
        pk = k
        return k
    }

    /** 每个进程第一次检查时记一次启动 */
    private fun onStart(ctx: Context) {
        val sp = Prefs.main(ctx)
        val now = System.currentTimeMillis()
        val t = LaunchTally.bump(LaunchTally.T(sp.getInt("upd_lc", 0), sp.getLong("upd_lt", 0L)), now)
        val k = pkgKind(ctx)
        sp.edit().putInt("upd_lc", t.count).putLong("upd_lt", t.first).putString("upd_lk", k.code).apply()
        if (PkgMeta.notice(k, LaunchTally.ready(t, now))) notice.value = true
    }

    // ---------------------------------------------------------------- 设置
    fun mode(ctx: Context) = Prefs.main(ctx).getInt("upd_mode", 0) // 0 自动 1 始终直连
    fun setMode(ctx: Context, m: Int) = Prefs.main(ctx).edit().putInt("upd_mode", m).apply()
    fun userMirrors(ctx: Context): List<String> =
        Prefs.main(ctx).getString("upd_mirrors", "")!!.lines().map { it.trim() }.filter { it.isNotEmpty() }
    fun setUserMirrors(ctx: Context, l: List<String>) = Prefs.main(ctx).edit().putString("upd_mirrors", l.joinToString("\n")).apply()
    /** 测试版 = 带 alpha/beta/rc 的版本 */
    fun isPre(v: String) = Regex("(?i)(alpha|beta|rc)").containsMatchIn(v)
    /** 更新通道：true=测试版（收到所有版本）false=稳定版；默认跟随当前安装的版本 */
    fun betaChannel(ctx: Context) = Prefs.main(ctx).getBoolean("upd_beta", isPre(BuildConfig.VERSION_NAME))
    fun setBetaChannel(ctx: Context, on: Boolean) {
        Prefs.main(ctx).edit().putBoolean("upd_beta", on).apply()
        if (_state.value !is State.Downloading) _state.value = State.Idle
    }
    fun autoCheck(ctx: Context) = Prefs.main(ctx).getBoolean("upd_auto", true)
    fun setAutoCheck(ctx: Context, on: Boolean) = Prefs.main(ctx).edit().putBoolean("upd_auto", on).apply()
    private fun skipped(ctx: Context) = Prefs.main(ctx).getString("upd_skip", "")
    fun skip(ctx: Context, tag: String) { Prefs.main(ctx).edit().putString("upd_skip", tag).apply(); dialog.value = false }
    /** Fase 22: «Más tarde» en esta sesión; no reabrir el diálogo de esa versión hasta la próxima apertura. */
    @Volatile var dismissedTag: String? = null
    fun later(tag: String) { dismissedTag = tag; dialog.value = false }
    /** Decisión pura: mostrar automáticamente si no se saltó ni se pospuso
     *  esta sesión («Más tarde» solo silencia esa versión hasta reabrir;
     *  una posterior sí sale). Con la comprobación automática apagada solo
     *  sale si es forzada. */
    fun shouldAutoShow(tag: String, skipped: String?, dismissed: String?,
                       auto: Boolean = true, forced: Boolean = false): Boolean =
        tag.isNotBlank() && tag != skipped && (forced || (auto && tag != dismissed))
    fun shouldAutoShow(ctx: Context, tag: String, forced: Boolean = false): Boolean =
        shouldAutoShow(tag, skipped(ctx), dismissedTag, autoCheck(ctx), forced)

    /** 用户输入的镜像 → https://host[/path]，不合法返回 null */
    fun normalizeMirror(input: String): String? {
        var s = input.trim()
        if (s.isEmpty() || s.contains(' ')) return null
        if (!s.contains("://")) s = "https://$s"
        val u = runCatching { Uri.parse(s) }.getOrNull() ?: return null
        if (u.scheme != "http" && u.scheme != "https") return null
        val host = u.host ?: return null
        if (!host.contains('.') && host != "localhost") return null
        if (u.query != null || u.fragment != null) return null
        return s.trimEnd('/')
    }

    fun mirrorUrl(base: String?, gh: String) = if (base == null) gh else base.trimEnd('/') + "/" + gh
    private fun nameOf(base: String?) = if (base == null) tr("GitHub 直连") else (Uri.parse(base).host ?: base)

    // ---------------------------------------------------------------- 版本比较
    /** "v2.0-alpha15" → [2,0,0,stage,15]；alpha<beta<rc<正式 */
    private fun verKey(v: String): List<Int> {
        val s = v.trim().removePrefix("v").removePrefix("V").lowercase().substringBefore('+')
        val main = s.substringBefore('-')
        val pre = s.substringAfter('-', "")
        val nums = main.split('.').map { it.toIntOrNull() ?: 0 }.let { it + List((3 - it.size).coerceAtLeast(0)) { 0 } }
        val stage = when { pre.startsWith("alpha") -> 0; pre.startsWith("beta") -> 1; pre.startsWith("rc") -> 2; pre.isEmpty() -> 3; else -> 0 }
        // Todos los números del sufijo: alpha.13-es.12 → [13,12], para que es.12 > es.11
        val ns = Regex("\\d+").findAll(pre).map { it.value.toIntOrNull() ?: 0 }.toList()
        return nums.take(3) + stage + ns
    }

    /** 版本号标签（v2.0.0、v2.0-alpha.111）；qnntest-3 这类测试资产发布不参与更新 */
    private val verTag = Regex("^[vV]?\\d")

    fun isNewer(remote: String, local: String): Boolean {
        val a = verKey(remote); val b = verKey(local)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** No. 39: siempre la más reciente, aunque salte números (35→40,
     *  37→38). Manda el versionCode mayor; sin versionCode en la release
     *  manda la etiqueta mayor. Nunca exige el número siguiente. */
    fun isNewerRelease(remoteTag: String, remoteCode: Int, localTag: String, localCode: Int): Boolean =
        if (remoteCode > 0 && localCode > 0) remoteCode > localCode else isNewer(remoteTag, localTag)

    /** Progreso de descarga 0–100 para el diálogo; sin total conocido, 0. */
    fun percent(got: Long, total: Long): Int = com.taocrypt.micmask.Percent.of(got, total)

    /** Segundos estimados que faltan; null si aún no se puede estimar
     *  (sin total o sin velocidad medida), 0 si ya está completo. */
    fun etaSeconds(got: Long, total: Long, bps: Double): Long? = when {
        total > 0 && got >= total -> 0L
        total <= 0 || bps <= 0.0 -> null
        else -> kotlin.math.ceil((total - got.coerceAtLeast(0)) / bps).toLong()
    }

    /** ETA legible para diálogo y notificación: «45 s», «3 min 05 s», «1 h 02 min». */
    fun fmtEta(sec: Long?): String = when {
        sec == null -> "—"
        sec < 60 -> "$sec s"
        sec < 3600 -> "%d min %02d s".format(sec / 60, sec % 60)
        else -> "%d h %02d min".format(sec / 3600, (sec % 3600) / 60)
    }

    /** Error HTTP completo, sin truncar: código, tipo, URL y cuerpo entero. */
    fun formatHttpError(code: Int, url: String, body: String, contentType: String? = null): String =
        buildString {
            append("HTTP ").append(code)
            if (!contentType.isNullOrBlank()) append(" (").append(contentType).append(')')
            append('\n').append(url)
            if (body.isNotBlank()) append('\n').append(body.trim())
        }

    private val minRe = Regex("""^[ \t]*(?:<!--[ \t]*)?(?:[-*][ \t]*)?(?:最低支持版本|min-version|min_supported_version)[ \t]*[:：][ \t]*[vV]?([0-9][0-9A-Za-z.\-]*)[ \t]*(?:-->)?[ \t]*$""",
        setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
    private fun parseMin(notes: String) = minRe.find(notes)?.groupValues?.get(1)
    private fun stripMin(notes: String) = notes.replace(minRe, "").replace(Regex("\n{3,}"), "\n\n").trim()

    // ---------------------------------------------------------------- 网络
    private class HttpFail(val code: Int, msg: String) : Exception(msg)

    private fun conn(url: String, timeout: Int) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = timeout; readTimeout = timeout; instanceFollowRedirects = true
        // Sin caché: una respuesta guardada de antes de publicar la nueva
        // versión no debe esconder la actualización.
        useCaches = false
        setRequestProperty("Cache-Control", "no-cache")
        setRequestProperty("User-Agent", "MicMask-updater/${BuildConfig.VERSION_NAME}")
    }

    /** GET de texto con error completo: HTTP + cuerpo + URL, o la causa de
     *  red con su URL. Nada de «HTTP 403» a secas ni cuerpos truncados. */
    internal fun getText(url: String, timeout: Int, accept: String? = null): String {
        val c = conn(url, timeout)
        if (accept != null) c.setRequestProperty("Accept", accept)
        try {
            val code = c.responseCode
            if (code != 200) {
                val body = runCatching { (c.errorStream ?: c.inputStream).bufferedReader().readText() }.getOrDefault("")
                throw HttpFail(code, formatHttpError(code, url, body, c.contentType))
            }
            if (c.contentType?.startsWith("text/html") == true) {
                val body = runCatching { c.inputStream.bufferedReader().readText() }.getOrDefault("")
                throw HttpFail(code, formatHttpError(code, url, body, c.contentType) +
                    "\n(Respuesta HTML en vez de datos: espejo o portal cautivo.)")
            }
            return c.inputStream.bufferedReader().readText()
        } catch (e: HttpFail) { throw e
        } catch (e: java.io.IOException) {
            throw java.io.IOException("GET $url\n${e.javaClass.name}: ${e.message}", e)
        } finally { c.disconnect() }
    }

    // ---------------------------------------------------------------- parsers
    // Dos esquemas reales conviven y ambos deben funcionar:
    //  - update.json publicado en las releases del fork (es.48/es.49):
    //    "asset" SINGULAR + "versionCode".
    //  - update.json que genera el workflow build.yml: "assets"[] sin
    //    versionCode (ahora también emite versionCode y asset singular).
    //  - API de GitHub: "assets"[] con "browser_download_url".
    // Antes solo se leía "assets"[] con "url": la release real llegaba sin
    // APK y «Descargar» fallaba con «sin APK» aunque la API sí lo traía.

    private fun intOf(j: JSONObject, vararg keys: String): Int {
        for (k in keys) {
            val v = j.opt(k) ?: continue
            when (v) {
                is Number -> return v.toInt()
                is String -> v.trim().toIntOrNull()?.let { return it }
            }
        }
        return 0
    }

    /** URL de asset de la API de GitHub (`api.github.com/.../releases/assets/<id>`).
     *  Sin `Accept: application/octet-stream` esa URL devuelve el JSON del
     *  asset (653 bytes en la es.60), no la APK: el Range se aplicaba sobre
     *  el JSON y salía «Content-Range no válido: bytes 0-652/653». */
    fun isApiAssetUrl(url: String): Boolean =
        Regex("""^https://api\.github\.com/repos/[^/]+/[^/]+/releases/assets/\d+""").containsMatchIn(url)

    /** Accept correcto para descargar [url]: octet-stream solo en la API de assets. */
    fun acceptFor(url: String): String =
        if (isApiAssetUrl(url)) "application/octet-stream" else "*/*"

    /** Nombre de archivo tal cual lo sirve GitHub en la URL pública: los
     *  espacios del nombre/label se convierten en puntos
     *  («MicMask Fork...No. 60.apk» → «MicMask.Fork...No.60.apk»); con
     *  %20 la descarga pública responde 404 (medido 2026-12-28). */
    fun githubAssetFileName(name: String): String =
        name.trim().replace(' ', '.').replace(Regex("\\.+"), ".")

    /** URL pública directa de un asset de release, sin pasar por la API. */
    fun publicAssetUrl(repoBase: String, tag: String, name: String): String =
        "$repoBase/releases/download/$tag/${githubAssetFileName(name)}"

    private fun shaOf(o: JSONObject): String {
        for (k in listOf("sha256", "digest", "sha")) {
            val v = o.optString(k).trim().removePrefix("sha256:").lowercase()
            if (Regex("^[0-9a-f]{64}$").matches(v)) return v
        }
        return ""
    }

    /**
     * No. 61: manda `browser_download_url` (URL pública directa de GitHub,
     * sin cuota de API y con Range real sobre la APK). Antes mandaba `url`,
     * que en la API es la URL del asset en api.github.com y sin
     * `Accept: application/octet-stream` devuelve JSON. `url` queda solo
     * como último recurso (y entonces se descarga con ese Accept). Si el
     * objeto solo trae nombre (update.json mínimo de la es.60), se construye
     * la URL pública desde la etiqueta.
     */
    private fun assetOf(o: JSONObject, tag: String = "", repoBase: String = REPO): Asset? {
        val name = o.optString("name").takeIf { it.isNotBlank() && it != "null" }
        val url = listOf("browser_download_url", "download_url", "url")
            .firstNotNullOfOrNull { o.optString(it).takeIf { s -> s.isNotBlank() && s != "null" } }
            ?: if (name != null && tag.isNotBlank()) publicAssetUrl(repoBase, tag, name) else return null
        val finalName = name ?: url.substringBefore('?').substringAfterLast('/')
        if (finalName.isBlank()) return null
        return Asset(finalName, url, o.optLong("size", 0L), shaOf(o))
    }

    /** Assets de cualquiera de los esquemas: "assets"[], "asset" singular
     *  (objeto, URL suelta o solo el nombre del archivo, como el
     *  update.json mínimo publicado en la es.60) y "apk_url"/"apkUrl" de
     *  nivel raíz. Sin URL pero con nombre y etiqueta se construye la URL
     *  pública directa; nunca se inventa una URL de la API. */
    private fun assetsOf(j: JSONObject, tag: String = "", repoBase: String = REPO): List<Asset> {
        val out = mutableListOf<Asset>()
        j.optJSONArray("assets")?.let { arr ->
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { assetOf(it, tag, repoBase)?.let { a -> out += a } }
        }
        when (val single = j.opt("asset")) {
            is JSONObject -> assetOf(single, tag, repoBase)?.let { a -> out += a }
            is String -> if (single.isNotBlank() && single != "null") {
                if (single.startsWith("http://") || single.startsWith("https://"))
                    out += Asset(single.substringBefore('?').substringAfterLast('/'), single, 0L)
                else if (tag.isNotBlank())
                    out += Asset(single, publicAssetUrl(repoBase, tag, single), 0L)
            }
        }
        for (k in listOf("apk_url", "apkUrl")) {
            val u = j.optString(k)
            if (u.isNotBlank() && u != "null")
                out += Asset(u.substringBefore('?').substringAfterLast('/'), u, j.optLong("apk_size", 0L),
                    j.optString("apk_sha256").trim().removePrefix("sha256:").lowercase()
                        .takeIf { Regex("^[0-9a-f]{64}$").matches(it) } ?: "")
        }
        // Mismo archivo por dos vías (asset singular + assets[]): una sola
        // entrada, la que traiga tamaño/SHA.
        return out.groupBy { githubAssetFileName(it.name).lowercase() }
            .values.map { group -> group.maxWithOrNull(compareBy({ it.size }, { it.sha256.length }))!! }
    }

    internal fun parseApiRelease(j: JSONObject, repoBase: String = REPO): Release {
        val body = j.optString("body")
        val tag = j.optString("tag_name").ifBlank { j.optString("tag") }
        return Release(tag, stripMin(body),
            j.optString("html_url").takeIf { it.isNotBlank() } ?: "$repoBase/releases/tag/$tag",
            assetsOf(j, tag, repoBase), parseMin(body),
            intOf(j, "versionCode", "version_code"),
            j.optString("published_at"))
    }

    internal fun parseUpdateJson(text: String, repoBase: String = REPO): Release =
        parseUpdateJson(JSONObject(text), repoBase)

    internal fun parseUpdateJson(j: JSONObject, repoBase: String = REPO): Release {
        val notes = j.optString("notes").ifBlank { j.optString("body") }
            .ifBlank { j.optString("changelog") }
        var tag = j.optString("tag").ifBlank { j.optString("tag_name") }
        // "version" (workflow) o "versionName" (update.json mínimo es.60).
        val version = j.optString("version").ifBlank { j.optString("versionName") }
        if (tag.isEmpty() && version.isNotEmpty())
            tag = version.let { if (it.first().isDigit()) "v$it" else it }
        val min = j.optString("min_supported_version")
            .takeIf { it.isNotBlank() && it != "null" }?.removePrefix("v")
        return Release(tag, stripMin(notes),
            j.optString("html_url").takeIf { it.isNotBlank() }
                ?: if (tag.isEmpty()) "$repoBase/releases" else "$repoBase/releases/tag/$tag",
            assetsOf(j, tag, repoBase), min ?: parseMin(notes),
            intOf(j, "versionCode", "version_code"),
            j.optString("published_at"))
    }

    private fun fromApi(j: JSONObject): Release = parseApiRelease(j)
    private fun fromUpdateJson(j: JSONObject): Release = parseUpdateJson(j)

    /** 并发跑 [blocks]，返回第一个非 null 结果 */
    private suspend fun <T> firstOf(blocks: List<suspend () -> T?>): T? = coroutineScope {
        if (blocks.isEmpty()) return@coroutineScope null
        val ch = Channel<T?>(blocks.size)
        val jobs = blocks.map { b -> launch { ch.send(runCatching { b() }.getOrNull()) } }
        var res: T? = null
        repeat(blocks.size) { if (res == null) res = ch.receive() }
        jobs.forEach { it.cancel() }
        res
    }

    internal suspend fun mirrorCandidates(ctx: Context): List<String> {
        val sp = Prefs.main(ctx)
        val fetched = withTimeoutOrNull(7000) {
            runCatching {
                val j = JSONObject(getText(MIRROR_LIST_API, 6000))
                val data = j.optJSONArray("data") ?: JSONArray()
                (0 until data.length()).map { data.getJSONObject(it) }
                    .filter { it.optString("status") == "success" }
                    .mapNotNull { o -> normalizeMirror(o.optString("url"))?.takeIf { it.startsWith("https://") }?.let { it to o.optDouble("latency", 1e9) } }
                    .distinctBy { it.first }.sortedBy { it.second }.map { it.first }
            }.getOrNull()
        }.orEmpty()
        if (fetched.isNotEmpty()) sp.edit().putString("upd_mirror_cache", fetched.joinToString("\n")).apply()
        val cached = sp.getString("upd_mirror_cache", "")!!.lines().filter { it.isNotBlank() }
        return ((fetched.ifEmpty { cached }) + BUILTIN_MIRRORS).distinct().take(10)
    }

    /**
     * Release más reciente del fork, validada como utilizable (etiqueta +
     * APK) en cada vía; si una vía da una release rota se cae a la
     * siguiente en vez de devolverla. Cada intento fallido se acumula con
     * su error completo (HTTP + cuerpo + URL) y se muestra entero.
     * Vías: 1) Atom (pre-releases, sin cuota) + update.json de la etiqueta
     * mayor; 2) API de GitHub; 3) espejos integrados sobre ese mismo
     * update.json. Las rutas muertas `releases/latest` y
     * `update-feed/beta.json` (404) ya no se consultan.
     */
    private suspend fun fetchRelease(ctx: Context): Release {
        val beta = true // No. 39: sin excepción, la más reciente del fork (todas son pre-release es.N)
        val attempts = mutableListOf<String>()
        fun record(what: String, e: Exception) {
            attempts += "• $what\n${e.message ?: e.javaClass.name}"
            L.w("更新：$what falló: ${e.message}")
        }
        fun unusable(what: String, r: Release) {
            attempts += "• $what\nRelease no utilizable: etiqueta='${r.tag}' " +
                "assets=[${r.assets.joinToString { it.name }}] (sin APK descargable)"
            L.w("更新：$what dio release sin APK (${r.tag}); se prueba la siguiente vía")
        }
        var atomTag: String? = null
        // 1) Atom de releases → update.json real de la etiqueta más nueva.
        for (m in listOf<String?>(null) + userMirrors(ctx)) {
            val url = mirrorUrl(m, RELEASES_ATOM) + "?_=" + System.currentTimeMillis()
            try {
                val tags = parseAtomTags(getText(url, 8000))
                atomTag = bestTag(tags, beta)
                if (atomTag != null) break
                attempts += "• Atom $url\nSin etiquetas de versión (recibidas: $tags)"
            } catch (e: Exception) { record("Atom $url", e) }
        }
        val tag = atomTag
        if (tag != null) {
            for (m in userMirrors(ctx) + listOf<String?>(null)) {
                val url = mirrorUrl(m, updateJsonUrl(tag)) + "?_=" + System.currentTimeMillis()
                try {
                    val parsed = parseUpdateJson(getText(url, 6000))
                    val r = if (parsed.tag.isBlank()) parsed.copy(tag = tag) else parsed
                    if (r.usable) return r
                    unusable("update.json $url", r)
                } catch (e: Exception) { record("update.json $url", e) }
            }
        }
        // 2) API de GitHub (respaldo; sin autenticar tiene cuota por IP, el
        //    403 llega con su cuerpo completo en el error, sin resumir).
        try {
            val arr = JSONArray(getText(API_LIST, 8000, "application/vnd.github+json"))
            val rs = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { !it.optBoolean("draft") && it.optString("tag_name") != FEED_TAG }
                .map { fromApi(it) }.filter { verTag.containsMatchIn(it.tag) && (beta || !isPre(it.tag)) }
            val usable = rs.filter { it.usable }
            val bestTagApi = bestTag(usable.map { it.tag }, beta)
            usable.firstOrNull { it.tag == bestTagApi }?.let { return it }
            rs.maxWithOrNull { a, b -> if (isNewer(a.tag, b.tag)) 1 else if (isNewer(b.tag, a.tag)) -1 else 0 }
                ?.let { unusable("API $API_LIST", it) }
                ?: attempts.add("• API $API_LIST\nSin releases públicas en la respuesta (${arr.length()} entradas)")
        } catch (e: Exception) { record("API $API_LIST", e) }
        // 3) Espejos integrados sobre el update.json de la etiqueta del Atom.
        if (tag != null && mode(ctx) != 1) {
            val ms = mirrorCandidates(ctx)
            firstOf(ms.map { m -> suspend {
                val url = mirrorUrl(m, updateJsonUrl(tag))
                val parsed = parseUpdateJson(getText(url, 8000))
                val r = if (parsed.tag.isBlank()) parsed.copy(tag = tag) else parsed
                if (r.usable) r else throw Exception("Release no utilizable vía $url: " +
                    "etiqueta='${r.tag}' assets=[${r.assets.joinToString { it.name }}]")
            } })?.let { return it }
            attempts += "• Espejos integrados (${ms.size}) sobre ${updateJsonUrl(tag)}\nNinguno devolvió una release utilizable"
        }
        throw Exception(tr("No se pudo comprobar la actualización. Intentos:") +
            "\n" + attempts.joinToString("\n"))
    }

    /**
     * round11：拉 GitHub 上的文本并取「最新」的一份（使用教程用）。镜像可能返回缓存的旧文件，所以不取最先返回的：
     * 用户镜像 + 直连依次试，[score] 达到 [enough] 就直接用；否则并发问所有镜像，最多等 [waitMs]，在合格（[valid] 且 score ≥ [minScore]）的结果里取 score 最高的。
     */
    suspend fun fetchGhBest(ctx: Context, url: String, valid: (String) -> Boolean, score: (String) -> Long, minScore: Long,
                            enough: Long = Long.MAX_VALUE, waitMs: Long = 12000): String? = withContext(Dispatchers.IO) {
        var best: String? = null; var bestS = Long.MIN_VALUE
        fun offer(t: String?) { if (t != null && valid(t)) { val s = score(t); if (s >= minScore && s > bestS) { best = t; bestS = s } } }
        for (m in userMirrors(ctx) + listOf<String?>(null)) {
            offer(runCatching { getText(mirrorUrl(m, url), 8000) }.getOrNull())
            if (m == null && best != null && bestS >= enough) return@withContext best   // 直连合格就用（镜像可能是缓存）
        }
        if (mode(ctx) == 1) return@withContext best
        val ms = mirrorCandidates(ctx)
        // 各镜像在后台并发拉（getText 是阻塞 IO，不能靠取消打断），结果进通道；这里最多等 waitMs，收齐或超时就取最好的
        val ch = Channel<String?>(ms.size.coerceAtLeast(1))
        ms.forEach { m -> scope.launch(Dispatchers.IO) { ch.trySend(runCatching { getText(mirrorUrl(m, url), 10000) }.getOrNull()) } }
        val deadline = System.currentTimeMillis() + waitMs
        var n = 0
        while (n < ms.size) {
            val left = deadline - System.currentTimeMillis()
            if (left <= 0) break
            val r = withTimeoutOrNull(left) { ch.receive() } ?: if (System.currentTimeMillis() >= deadline) break else null
            n++
            offer(r)
        }
        if (n < ms.size) L.i("拉取 $url：${waitMs / 1000}s 内 ${ms.size} 个镜像返回了 $n 个，取已拿到的最好结果")
        best
    }

    /** 检查更新；[silent]=启动时自动检查：只在有新版且没被跳过（或强制）时弹框 */
    /** No. 25: comprobación periódica con la app abierta (3 min) y freno
     *  mínimo para primer plano/cambio de pantalla (60 s), para detectar una
     *  actualización subida sin cerrar/reabrir sin saturar GitHub. */
    const val PERIODIC_MS = 180_000L
    const val MIN_INTERVAL_MS = 30_000L
    @Volatile private var lastCheckAt = 0L
    @Volatile private var checkingNow = false

    /** Decisión pura de si toca comprobar ahora. */
    fun shouldCheck(now: Long, last: Long, minInterval: Long, auto: Boolean, busy: Boolean): Boolean =
        auto && !busy && (last <= 0L || now - last >= minInterval)

    /** Tras un fallo, el próximo intento (primer plano/pantalla/periódico)
     *  puede llegar a los 30 s, no esperar todo el intervalo: un 403 o un
     *  corte de red no debe esconder una actualización ya publicada. */
    const val RETRY_AFTER_FAIL_MS = 30_000L
    fun lastCheckAfterFail(startedAt: Long, failedAt: Long): Long =
        minOf(startedAt, failedAt - (MIN_INTERVAL_MS - RETRY_AFTER_FAIL_MS).coerceAtLeast(0L))

    /**
     * Comprobación en segundo plano con la app abierta: periódica, al volver
     * a primer plano o al cambiar de pantalla. Respeta el ajuste de
     * comprobación automática; «Más tarde» no repite esa versión en la sesión,
     * pero una versión posterior sí se detecta y se muestra una vez.
     */
    fun checkIfDue(ctx: Context, screenChange: Boolean = false, foreground: Boolean = false) {
        val now = System.currentTimeMillis()
        val interval = if (screenChange || foreground) MIN_INTERVAL_MS else PERIODIC_MS
        val busy = checkingNow || _state.value is State.Checking || _state.value is State.Downloading
        if (!shouldCheck(now, lastCheckAt, interval, autoCheck(ctx), busy)) return
        check(ctx, silent = true, background = true, automatic = true)
    }

    fun check(ctx: Context, silent: Boolean = false, background: Boolean = false, automatic: Boolean = false) {
        if (automatic && !autoCheck(ctx)) return
        if (BuildConfig.PRUEBAS42) return // clon de pruebas: nunca se actualiza con la oficial
        val s = _state.value
        val app = ctx.applicationContext
        if (!started) { started = true; scope.launch { runCatching { onStart(app) }.onFailure { L.w("更新：启动记录失败 ${it.javaClass.simpleName}") } } }
        if (checkingNow || s is State.Checking || s is State.Downloading) return
        checkingNow = true
        lastCheckAt = System.currentTimeMillis()
        // En segundo plano no se pisa el estado visible (sin parpadeo del diálogo).
        if (!background || s is State.Idle || s is State.Fail) _state.value = State.Checking
        scope.launch {
            try {
                val r = fetchRelease(ctx.applicationContext)
                if (isNewerRelease(r.tag, r.versionCode, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)) {
                    L.i("更新：发现 ${r.tag}${if (r.forces()) "（强制）" else ""}")
                    if (r.forces()) forced.value = r
                    if (shouldAutoShow(ctx, r.tag, forced = r.forces())) dialog.value = true // en la interfaz principal; descargar solo si acepta
                    _state.value = State.Newer(r)
                } else _state.value = State.Latest(r.tag)
            } catch (e: Exception) {
                L.w("更新：检查失败 ${e.message}")
                lastCheckAt = lastCheckAfterFail(lastCheckAt, System.currentTimeMillis())
                // Un fallo silencioso no borra una versión nueva ya detectada.
                if (!background || _state.value is State.Checking)
                    _state.value = State.Fail(e.message ?: tr("检查失败"))
            } finally { checkingNow = false }
        }
    }

    // ---------------------------------------------------------------- 测速
    data class Speed(val base: String?, val ok: Boolean, val bps: Double)

    private fun probe(base: String?, gh: String, limit: Int = 64 * 1024, timeoutMs: Int = 5000): Speed {
        val t0 = System.nanoTime(); var got = 0
        return try {
            val c = conn(mirrorUrl(base, gh), timeoutMs)
            c.setRequestProperty("Accept", acceptFor(gh))
            c.setRequestProperty("Range", "bytes=0-${limit - 1}")
            val code = c.responseCode
            if ((code != 200 && code != 206) || c.contentType?.startsWith("text/html") == true ||
                c.contentType?.startsWith("application/json") == true) return Speed(base, false, 0.0)
            c.inputStream.use { ins ->
                val buf = ByteArray(16384)
                while (got < limit) {
                    if ((System.nanoTime() - t0) / 1e6 > timeoutMs) break
                    val n = ins.read(buf); if (n < 0) break; got += n
                }
            }
            c.disconnect()
            val sec = (System.nanoTime() - t0) / 1e9
            Speed(base, got >= limit || (code == 206 && got > 0), got / sec.coerceAtLeast(1e-3))
        } catch (_: Exception) { Speed(base, false, 0.0) }
    }

    /** 测所有候选（直连 + 用户镜像 + 内置镜像），镜像设置页用。
     *  Se prueba contra el Atom de releases (existe); antes era
     *  `releases/latest/download/update.json`, que en el fork da 404 y
     *  marcaba todas las fuentes como no disponibles. */
    suspend fun speedTestAll(ctx: Context, gh: String = RELEASES_ATOM): List<Speed> = withContext(Dispatchers.IO) {
        val bases = listOf<String?>(null) + userMirrors(ctx) + mirrorCandidates(ctx)
        probeAll(bases.distinct()) { probe(it, gh, 16 * 1024) }
    }

    private suspend fun probeAll(bases: List<String?>, f: (String?) -> Speed): List<Speed> = coroutineScope {
        bases.map { b -> async(Dispatchers.IO) { f(b) } }.awaitAll()
    }

    /**
     * No. 57: GitHub directo PRIMERO, sin sondeo previo. El sondeo de 64 KB
     * elegía espejos que luego sostenían ~193 KB/s (tvv.tw en el RedMagic,
     * 10 min para 114 MB) y además retrasaba el arranque. Los espejos quedan
     * como respaldo: si el directo falla o rinde poco sostenido, la descarga
     * cambia de fuente reanudando lo bajado. Espejos del usuario mandan.
     */
    internal suspend fun plan(ctx: Context, gh: String): List<String?> {
        // Directo primero y sin espejos integrados (No. 59). Una URL de
        // asset de la API no se puede prefijar con un espejo: solo directo
        // (con Accept: application/octet-stream en el motor).
        if (mode(ctx) == 1 || isApiAssetUrl(gh)) return listOf(null)
        return listOf<String?>(null) + userMirrors(ctx)
    }

    // ---------------------------------------------------------------- 下载与安装
    fun download(ctx: Context, r: Release) {
        val app = ctx.applicationContext
        val asset = r.apk() ?: run {
            _state.value = State.Fail(tr("Esta versión no trae APK descargable") +
                "\nEtiqueta: ${r.tag}\nAssets: [${r.assets.joinToString { it.name }}]\n${r.pageUrl}")
            return }
        if (dlJob?.isActive == true) return
        dlJob = scope.launch {
            // No. 48 (A63): copia antes de actualizar, una por versión,
            // sin bloquear la descarga si la copia falla.
            runCatching {
                val sp = app.getSharedPreferences("ui", 0)
                if (sp.getBoolean("bk_before_update", false) &&
                    sp.getString("bk_before_tag", "") != r.tag) {
                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.taocrypt.micmask.backup.BackupPlus.create(app, true, "", "local")
                    }
                    sp.edit().putString("bk_before_tag", r.tag).apply()
                    L.i("Actualización: copia previa creada para ${r.tag}")
                }
            }.onFailure { L.w("Actualización: copia previa falló, se sigue descargando: ${it.message}") }
            val dir = File(app.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.filter { it.name != asset.name && !it.name.startsWith(asset.name + ".part") }?.forEach { it.delete() }
            val file = File(dir, asset.name)
            if (asset.size > 0 && file.length() == asset.size) {
                val shaOk = asset.sha256.isBlank() ||
                    withContext(Dispatchers.IO) { sha256Of(file) == asset.sha256 }
                if (shaOk) { done(app, r, file); return@launch }
                L.w("更新：APK ya descargada con SHA-256 distinto; se borra y se baja de nuevo")
                file.delete()
            }
            noteText = Triple("", 0L, asset.size); noteBps = 0.0
            _state.value = State.Downloading(r, File(dir, asset.name + ".part").length().coerceAtMost(asset.size.coerceAtLeast(0)), asset.size, tr("测速中…"), 0.0)
            UpdateService.start(app)
            // Error completo por fuente intentada (HTTP + cuerpo + URL),
            // no solo el último ni resumido.
            val errors = mutableListOf<String>()
            val sources = plan(app, asset.url)
            for ((srcIdx, b) in sources.withIndex()) {
                ensureActive()
                val name = nameOf(b)
                val url = mirrorUrl(b, asset.url)
                try {
                    fetchTo(url, file, asset.size, asset.sha256, abortIfSlow = srcIdx < sources.lastIndex) { got, total, bps ->
                        _state.value = State.Downloading(r, got, total, name, bps, etaSeconds(got, total, bps))
                        progressNote(app, r.tag, got, total, name, bps)
                    }
                    L.i("更新：从 $name 下载完成 ${file.length()} 字节")
                    done(app, r, file); return@launch
                } catch (e: kotlinx.coroutines.CancellationException) { throw e
                } catch (e: Exception) {
                    errors += "• $name\n$url\n${e.message ?: e.javaClass.name}"
                    L.w("更新：$name falló (${e.message}); se prueba la siguiente fuente")
                }
            }
            UpdateService.stop(app); cancelNote(app)
            val err = tr("Descarga fallida. Intentos:") + "\n" + errors.joinToString("\n")
            _state.value = State.Fail(err)
            failNote(app, r.tag, err)
        }
    }

    fun cancelDownload(ctx: Context) {
        dlJob?.cancel(); dlJob = null; UpdateService.stop(ctx.applicationContext); cancelNote(ctx)
        (_state.value as? State.Downloading)?.let { _state.value = State.Newer(it.r) }
    }

    /** SHA-256 de un archivo (motor único FileHash, No. 49/60). */
    internal fun sha256Of(f: File): String = com.taocrypt.micmask.FileHash.sha256(f)

    /**
     * Descarga reanudable de la APK (fase 16): el `.part` persiste entre
     * intentos, espejos y aperturas; se pide Range desde lo ya bajado, se
     * valida Content-Range y el progreso 0–100 cuenta lo reanudado. Si el
     * servidor ignora el Range (200) se reinicia sin concatenar. Reintentos
     * de red con backoff exponencial; cancelar NO borra el parcial.
     *
     * No. 61: la URL preferente es la pública directa
     * (`browser_download_url`); si solo queda la URL de asset de la API se
     * pide con `Accept: application/octet-stream` (sin él GitHub devuelve
     * el JSON del asset y el Range cae sobre 653 bytes de JSON). Al
     * completar se validan tamaño exacto y, si la release lo publica,
     * SHA-256: si no coincide se borra el parcial y el error sale completo
     * (URL, tamaño, SHA esperado y obtenido), nunca se ofrece instalar.
     */
    private suspend fun fetchTo(url: String, file: File, size: Long, sha256: String = "",
                                abortIfSlow: Boolean = false,
                                onProg: (Long, Long, Double) -> Unit) {
        val part = File(file.path + ".part")
        if (size > 0 && part.length() > size) part.delete()
        // Velocidad suavizada sobre bytes reales; ETA honesto de esa velocidad.
        var markMs = System.currentTimeMillis(); var markBytes = -1L; var bps = 0.0; var lastUi = 0L
        val job = coroutineContext[Job]
        @Synchronized fun report(got: Long) {
            val now = System.currentTimeMillis()
            if (markBytes < 0) { markBytes = got; markMs = now }
            if (now - markMs >= 500) {
                val inst = (got - markBytes) * 1000.0 / (now - markMs).coerceAtLeast(1)
                bps = if (bps <= 0) inst else bps * 0.6 + inst * 0.4
                markMs = now; markBytes = got
            }
            if (now - lastUi >= 250 || got >= size) { lastUi = now; onProg(got, size, bps) }
        }
        var attempt = 0
        while (true) {
            coroutineContext.ensureActive()
            try {
                if (size > 0) {
                    // No. 57: motor común, tramos en paralelo y cambio de
                    // fuente si esta rinde poco sostenido (SlowSource).
                    com.taocrypt.micmask.repo.FastDownload.download(
                        url, part, size, abortIfSlow = abortIfSlow,
                        isCancelled = { job?.isActive != true },
                    ) { got -> report(got) }
                } else {
                    // Tamaño desconocido (update.json mínimo): una conexión
                    // reanudable con Range desde lo ya bajado; si el
                    // servidor responde 200 se reinicia sin concatenar.
                    var have = if (part.isFile) part.length() else 0L
                    val c = conn(url, 30000)
                    c.setRequestProperty("Accept", acceptFor(url))
                    if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
                    try {
                        val code = c.responseCode
                        if (code != 200 && code != 206) {
                            val body = runCatching { (c.errorStream ?: c.inputStream).bufferedReader().readText() }.getOrDefault("")
                            throw Exception(formatHttpError(code, url, body, c.contentType))
                        }
                        if (c.contentType?.startsWith("text/html") == true ||
                            c.contentType?.startsWith("application/json") == true) {
                            val body = runCatching { c.inputStream.bufferedReader().readText() }.getOrDefault("")
                            throw Exception(formatHttpError(code, url, body, c.contentType) +
                                "\n(Respuesta HTML/JSON en vez de la APK: falta Accept: application/octet-stream en la API de assets o es un espejo/portal cautivo.)")
                        }
                        if (code == 206 && have > 0 &&
                            !com.taocrypt.micmask.repo.ResumableDownload.contentRangeOk(
                                c.getHeaderField("Content-Range"), have, 0L))
                            throw Exception("Content-Range no válido: ${c.getHeaderField("Content-Range")} (pedido desde $have)\n$url")
                        if (code == 200 && have > 0) { part.delete(); have = 0L }
                        var got = have
                        report(got)
                        c.inputStream.buffered(1 shl 18).use { ins ->
                            java.io.FileOutputStream(part, have > 0).buffered(1 shl 18).use { out ->
                                val buf = ByteArray(1 shl 18)
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val n = ins.read(buf); if (n < 0) break
                                    out.write(buf, 0, n); got += n; report(got)
                                }
                            }
                        }
                    } finally { c.disconnect() }
                }
                break
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: com.taocrypt.micmask.repo.FastDownload.SlowSourceException) {
                L.w("更新：fuente lenta (${e.bps / 1024} KB/s), se cambia reanudando desde ${part.length()} bytes")
                throw e
            } catch (e: Exception) {
                if (attempt >= com.taocrypt.micmask.repo.ResumableDownload.MAX_RETRIES ||
                    !com.taocrypt.micmask.repo.ResumableDownload.retryable(e)) throw e
                attempt++
                L.w("更新：reintento $attempt desde ${part.length()} bytes (${e.message})")
                kotlinx.coroutines.delay(com.taocrypt.micmask.repo.ResumableDownload.backoffMs(attempt))
            }
        }
        if (size > 0 && part.length() != size)
            throw java.io.EOFException("Descarga incompleta: ${part.length()} de $size bytes\n$url")
        if (part.length() <= 0L) throw java.io.EOFException("Descarga vacía (0 bytes)\n$url")
        if (sha256.isNotBlank()) {
            val actual = sha256Of(part)
            if (actual != sha256) {
                val gotBytes = part.length()
                part.delete()
                throw Exception("SHA-256 no coincide; parcial borrado, no se instala.\n$url\n" +
                    "Tamaño descargado: $gotBytes bytes\n" +
                    "Esperado: $sha256\nObtenido: $actual")
            }
            L.i("更新：SHA-256 verificado ($actual)")
        }
        onProg(part.length(), size, 0.0)
        file.delete()
        if (!part.renameTo(file)) throw Exception(tr("保存失败"))
    }

    /** Descarga terminada: se OFRECE instalar (diálogo + notificación),
     *  nunca se lanza el instalador solo; instala solo si el usuario
     *  pulsa «Instalar». */
    private fun done(ctx: Context, r: Release, f: File) {
        _state.value = State.Downloaded(r, f)
        UpdateService.stop(ctx)
        doneNote(ctx, r.tag)
        dialog.value = true
    }

    /** 拉起系统安装器；没给「安装未知应用」权限时先跳设置页 */
    fun install(ctx: Context, f: File) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { L.e("更新：拉起安装器失败", it) }
    }

    // ---------------------------------------------------------------- 通知
    private fun nm(ctx: Context): NotificationManager {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, tr("应用更新"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        return nm
    }

    private fun openApp(ctx: Context) = PendingIntent.getActivity(ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("open_update", true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private var noteText = Triple("", 0L, 0L)  // 来源, 已下, 总量
    private var noteBps = 0.0

    private fun cancelIntent(ctx: Context) = PendingIntent.getService(ctx, 1,
        Intent(ctx, UpdateService::class.java).setAction(UpdateService.ACTION_CANCEL), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** 进度通知（常驻、不可划掉），前台服务和进度刷新共用 */
    fun progressNotification(ctx: Context): android.app.Notification {
        nm(ctx)
        val tag = (state.value as? State.Downloading)?.r?.tag ?: ""
        val (src, got, total) = noteText
        val pct = percent(got, total)
        val text = if (got <= 0) tr("准备下载…") else
            "$pct% · ${fmtMb(got)}/${fmtMb(total)} · ${fmtSpeed(noteBps)} · " +
            tr("quedan ~{0}", fmtEta(etaSeconds(got, total, noteBps))) +
            if (src.isNotEmpty()) " · $src" else ""
        return NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("正在下载 MicMask {0}", tag)).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOnlyAlertOnce(true).setOngoing(true).setSilent(true).setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, pct, total <= 0 || got <= 0).setContentIntent(openApp(ctx))
            .addAction(0, tr("取消"), cancelIntent(ctx)).build()
    }

    private fun progressNote(ctx: Context, @Suppress("UNUSED_PARAMETER") tag: String, got: Long, total: Long, src: String, bps: Double) = runCatching {
        noteText = Triple(src, got, total)
        noteBps = bps
        nm(ctx).notify(NID, progressNotification(ctx))
    }

    private fun fmtMb(b: Long) = com.taocrypt.micmask.SizeFmt.mbCompact(b)
    private fun fmtSpeed(bps: Double) = com.taocrypt.micmask.SizeFmt.speedCompact(bps)

    private fun doneNote(ctx: Context, tag: String) = runCatching {
        nm(ctx).cancel(NID)
        nm(ctx).notify(NID_DONE, NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("MicMask {0} 下载完成", tag))
            .setContentText(tr("Descarga completa: toca para instalar"))
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(tr("Descarga completa: toca para instalar")))
            .setAutoCancel(true).setContentIntent(openApp(ctx)).build())
    }

    private fun failNote(ctx: Context, tag: String, err: String) = runCatching {
        nm(ctx).notify(NID_DONE, NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("MicMask {0} 下载失败", tag))
            .setContentText(err.lineSequence().firstOrNull() ?: err)
            .setStyle(NotificationCompat.BigTextStyle().bigText(err))
            .setAutoCancel(true).setContentIntent(openApp(ctx)).build())
    }

    private fun cancelNote(ctx: Context) = runCatching { nm(ctx).cancel(NID) }
}
