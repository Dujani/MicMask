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
 * 检查：GitHub API releases/latest 直连 → 用户镜像/直连取 release 附带的 update.json → 内置镜像并发取 update.json。
 * 下载：用户镜像按顺序（最后直连）；否则「自动」模式下直连与内置镜像并发测速，按速度排序逐个尝试，失败自动换下一个。
 * 强制更新：发布说明里的「最低支持版本: x」，低于它时更新对话框不能关闭。
 */
object Updater {
    // Fork en español (Dujani/MicMask): las actualizaciones se buscan en el fork, no en el upstream,
    // para que una versión del upstream no borre el español. Hasta que el fork publique su primera
    // release, la comprobación responderá que no hay versiones publicadas.
    const val REPO = "https://github.com/Dujani/MicMask"
    const val RELEASES = "$REPO/releases"
    private const val API_LIST = "https://api.github.com/repos/Dujani/MicMask/releases?per_page=20"
    /** 滚动发布 update-feed 里的通道清单：stable.json（只含正式版）/ beta.json（含测试版） */
    const val FEED_TAG = "update-feed"
    private fun feedJson(beta: Boolean) = "$RELEASES/download/$FEED_TAG/${if (beta) "beta" else "stable"}.json"
    private const val UPDATE_JSON = "$RELEASES/latest/download/update.json"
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

    /** Etiquetas de versión del Atom de releases, en orden de publicación. */
    fun parseAtomTags(atom: String): List<String> =
        Regex("""releases/tag/([A-Za-z0-9._\-]+)""").findAll(atom)
            .map { it.groupValues[1] }.filter { verTag.containsMatchIn(it) }
            .distinct().toList()

    /** Mejor etiqueta según canal: en estable se ignoran alpha/beta/rc. */
    fun bestTag(tags: List<String>, beta: Boolean): String? =
        tags.filter { beta || !isPre(it) }
            .maxWithOrNull { a, b -> if (isNewer(a, b)) 1 else if (isNewer(b, a)) -1 else 0 }
    private const val MIRROR_LIST_API = "https://git.mxg.pub/api/github/list"
    val BUILTIN_MIRRORS = listOf(
        "https://gh-proxy.com", "https://fastgit.cc", "https://ghfile.geekertao.top", "https://tvv.tw", "https://git.yylx.win",
    )
    private const val CH = "micmask_update"
    const val NID = 7301
    private const val NID_DONE = 7302

    // ---------------------------------------------------------------- 数据
    data class Asset(val name: String, val url: String, val size: Long)
    data class Release(val tag: String, val notes: String, val pageUrl: String, val assets: List<Asset>, val minVersion: String?, val versionCode: Int = 0) {
        val version get() = tag.removePrefix("v").removePrefix("V")
        fun forces(current: String = BuildConfig.VERSION_NAME) = minVersion != null && isNewer(minVersion, current)
        fun apk(): Asset? = assets.firstOrNull { it.name.endsWith(".apk") && it.name.contains("arm64") } ?: assets.firstOrNull { it.name.endsWith(".apk") }
    }

    sealed class State {
        data object Idle : State()
        data object Checking : State()
        data class Latest(val tag: String) : State()
        data class Newer(val r: Release) : State()
        data class Fail(val msg: String) : State()
        data class Downloading(val r: Release, val got: Long, val total: Long, val source: String, val bps: Double) : State()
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
    fun percent(got: Long, total: Long): Int =
        if (total <= 0) 0 else ((got.coerceIn(0, total) * 100) / total).toInt()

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

    private fun getText(url: String, timeout: Int, accept: String? = null): String {
        val c = conn(url, timeout)
        if (accept != null) c.setRequestProperty("Accept", accept)
        try {
            val code = c.responseCode
            if (code != 200) throw HttpFail(code, "HTTP $code")
            if (c.contentType?.startsWith("text/html") == true) throw HttpFail(0, tr("返回网页而不是数据"))
            return c.inputStream.bufferedReader().readText()
        } finally { c.disconnect() }
    }

    private fun fromApi(j: JSONObject): Release {
        val body = j.optString("body")
        val arr = j.optJSONArray("assets") ?: JSONArray()
        return Release(j.optString("tag_name"), stripMin(body), j.optString("html_url", RELEASES),
            (0 until arr.length()).map { arr.getJSONObject(it) }.map { Asset(it.optString("name"), it.optString("browser_download_url"), it.optLong("size")) },
            parseMin(body))
    }

    private fun fromUpdateJson(j: JSONObject): Release {
        val notes = j.optString("notes")
        var tag = j.optString("tag")
        if (tag.isEmpty() && j.optString("version").isNotEmpty()) tag = "v" + j.optString("version")
        val arr = j.optJSONArray("assets") ?: JSONArray()
        val min = j.optString("min_supported_version").takeIf { it.isNotBlank() && it != "null" }?.removePrefix("v")
        return Release(tag, stripMin(notes), if (tag.isEmpty()) RELEASES else "$RELEASES/tag/$tag",
            (0 until arr.length()).map { arr.getJSONObject(it) }.map { Asset(it.optString("name"), it.optString("url"), it.optLong("size")) },
            min ?: parseMin(notes), j.optInt("versionCode", j.optInt("version_code", 0)))
    }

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

    private suspend fun fetchRelease(ctx: Context): Release {
        val beta = true // No. 39: sin excepción, la más reciente del fork (todas son pre-release es.N)
        val noStable = Exception(tr("还没有发布稳定版，可在设置里切到测试版"))
        var last: Exception = Exception(tr("网络不通"))
        // 1) Atom de releases (incluye pre-releases, sin cuota de API) →
        //    update.json real de la etiqueta más nueva del canal.
        try {
            val tag = bestTag(parseAtomTags(getText("$RELEASES_ATOM?_=${System.currentTimeMillis()}", 8000)), beta)
            if (tag != null) {
                for (m in userMirrors(ctx) + listOf<String?>(null)) {
                    try {
                        val r = fromUpdateJson(JSONObject(getText(mirrorUrl(m, updateJsonUrl(tag)) + "?_=" + System.currentTimeMillis(), 6000)))
                        if (r.tag.isNotEmpty()) return r
                    } catch (e: Exception) { last = e }
                }
                L.i("更新：Atom dio $tag pero su update.json no se pudo leer (${last.message}); se prueba la API")
            }
        } catch (e: Exception) {
            last = e
            L.i("更新：Atom de releases no disponible (${e.message}); se prueba la API")
        }
        // 2) API de GitHub (respaldo; sin autenticar tiene cuota por IP).
        try {
            val arr = JSONArray(getText(API_LIST, 8000, "application/vnd.github+json"))
            val rs = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { !it.optBoolean("draft") && it.optString("tag_name") != FEED_TAG }
                .map { fromApi(it) }.filter { verTag.containsMatchIn(it.tag) && (beta || !isPre(it.tag)) }
            val bestTagApi = bestTag(rs.map { it.tag }, beta)
            val best = rs.firstOrNull { it.tag == bestTagApi }
            if (best != null) return best
            if (arr.length() > 0) throw if (beta) Exception(tr("暂无公开发布版本")) else noStable
            throw Exception(tr("暂无公开发布版本"))
        } catch (e: HttpFail) {
            last = if (e.code == 403 || e.code == 429) Exception(tr("GitHub 请求太频繁")) else e
        } catch (e: org.json.JSONException) { last = e
        } catch (e: java.io.IOException) { last = e }
        L.i("更新：GitHub API 不通（${last.message}），改走通道清单（${if (beta) "测试版" else "稳定版"}）")
        // 测试版：先读通道清单，旧发布没有清单时退回 latest 的 update.json
        val urls = listOf(feedJson(beta)) + if (beta) listOf(UPDATE_JSON) else emptyList()
        fun parse(t: String) = fromUpdateJson(JSONObject(t)).also { if (it.tag.isEmpty()) throw Exception(tr("清单为空")) }
        val users = userMirrors(ctx)
        for (u in urls) for (m in users + listOf<String?>(null)) {
            try { return parse(getText(mirrorUrl(m, u), 6000)) }
            catch (e: HttpFail) { if (e.code == 404 && !beta) last = noStable else last = e }
            catch (e: Exception) { last = e }
        }
        if (mode(ctx) == 1) throw last
        val ms = mirrorCandidates(ctx)
        for (u in urls) firstOf(ms.map { m -> suspend { parse(getText(mirrorUrl(m, u), 8000)) } })?.let { return it }
        throw if (last === noStable) noStable else Exception(tr("GitHub 和镜像都连不上"))
    }

    /**
     * 读 GitHub 上的文本文件（如 raw.githubusercontent.com 的使用手册）：先用户镜像与直连，
     * 不通再按「下载镜像」设置并发试候选镜像（与检查更新同一套）。[valid] 校验内容，不通过视为失败。全失败返回 null。
     */
    suspend fun fetchGhText(ctx: Context, url: String, valid: (String) -> Boolean = { true }): String? = withContext(Dispatchers.IO) {
        for (m in userMirrors(ctx) + listOf<String?>(null)) {
            runCatching { getText(mirrorUrl(m, url), 8000) }.getOrNull()?.takeIf(valid)?.let { return@withContext it }
        }
        if (mode(ctx) == 1) return@withContext null
        val ms = mirrorCandidates(ctx)
        firstOf(ms.map { m -> suspend { getText(mirrorUrl(m, url), 10000).takeIf(valid) } })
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
            c.setRequestProperty("Range", "bytes=0-${limit - 1}")
            val code = c.responseCode
            if ((code != 200 && code != 206) || c.contentType?.startsWith("text/html") == true) return Speed(base, false, 0.0)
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

    /** 测所有候选（直连 + 用户镜像 + 内置镜像），镜像设置页用 */
    suspend fun speedTestAll(ctx: Context, gh: String = UPDATE_JSON): List<Speed> = withContext(Dispatchers.IO) {
        val bases = listOf<String?>(null) + userMirrors(ctx) + mirrorCandidates(ctx)
        probeAll(bases.distinct()) { probe(it, gh, 16 * 1024) }
    }

    private suspend fun probeAll(bases: List<String?>, f: (String?) -> Speed): List<Speed> = coroutineScope {
        bases.map { b -> async(Dispatchers.IO) { f(b) } }.awaitAll()
    }

    internal suspend fun plan(ctx: Context, gh: String): List<String?> {
        val users = userMirrors(ctx)
        if (users.isNotEmpty()) return users + listOf(null)
        if (mode(ctx) == 1) return listOf(null)
        val ms = mirrorCandidates(ctx)
        val res = probeAll(listOf<String?>(null) + ms) { probe(it, gh) }
        val direct = res.first()
        val good = res.drop(1).filter { it.ok }.sortedByDescending { it.bps }
        val bad = res.drop(1).filter { !it.ok }
        L.i("更新：测速 " + res.joinToString { "${nameOf(it.base)}=${if (it.ok) "%.0fKB/s".format(it.bps / 1024) else "×"}" })
        // 直连够快（>300KB/s）优先直连
        return if (direct.ok && (good.isEmpty() || direct.bps >= 300 * 1024 || direct.bps >= good.first().bps))
            listOf<String?>(null) + good.map { it.base } + bad.map { it.base }
        else good.map { it.base } + listOf(null) + bad.map { it.base }
    }

    // ---------------------------------------------------------------- 下载与安装
    fun download(ctx: Context, r: Release) {
        val app = ctx.applicationContext
        val asset = r.apk() ?: run { _state.value = State.Fail(tr("这个版本没有安卓安装包")); return }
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
            dir.listFiles()?.filter { it.name != asset.name && it.name != asset.name + ".part" }?.forEach { it.delete() }
            val file = File(dir, asset.name)
            if (asset.size > 0 && file.length() == asset.size) { done(app, r, file); return@launch }
            noteText = Triple("", 0L, asset.size); noteBps = 0.0
            _state.value = State.Downloading(r, File(dir, asset.name + ".part").length().coerceAtMost(asset.size.coerceAtLeast(0)), asset.size, tr("测速中…"), 0.0)
            UpdateService.start(app)
            var err = tr("下载失败")
            for (b in plan(app, asset.url)) {
                ensureActive()
                val name = nameOf(b)
                try {
                    fetchTo(mirrorUrl(b, asset.url), file, asset.size) { got, total, bps ->
                        _state.value = State.Downloading(r, got, total, name, bps)
                        progressNote(app, r.tag, got, total, name)
                    }
                    L.i("更新：从 $name 下载完成 ${file.length()} 字节")
                    done(app, r, file); return@launch
                } catch (e: kotlinx.coroutines.CancellationException) { throw e
                } catch (e: Exception) { err = "$name：${e.message}"; L.w("更新：$err，换下一个") }
            }
            UpdateService.stop(app); cancelNote(app)
            _state.value = State.Fail(err)
            failNote(app, r.tag, err)
        }
    }

    fun cancelDownload(ctx: Context) {
        dlJob?.cancel(); dlJob = null; UpdateService.stop(ctx.applicationContext); cancelNote(ctx)
        (_state.value as? State.Downloading)?.let { _state.value = State.Newer(it.r) }
    }

    /**
     * Descarga reanudable de la APK (fase 16): el `.part` persiste entre
     * intentos, espejos y aperturas; se pide Range desde lo ya bajado, se
     * valida Content-Range y el progreso 0–100 cuenta lo reanudado. Si el
     * servidor ignora el Range (200) se reinicia sin concatenar. Reintentos
     * de red con backoff exponencial; cancelar NO borra el parcial.
     */
    private suspend fun fetchTo(url: String, file: File, size: Long, onProg: (Long, Long, Double) -> Unit) {
        val part = File(file.path + ".part")
        if (size > 0 && part.length() > size) part.delete()
        var attempt = 0
        while (true) {
            coroutineContext.ensureActive()
            var got = if (part.isFile) part.length() else 0L
            if (size > 0 && got == size) break
            try {
                val c = conn(url, 30000)
                if (got > 0) c.setRequestProperty("Range", "bytes=$got-")
                try {
                    val code = c.responseCode
                    if (code != 200 && code != 206) throw Exception("HTTP $code")
                    if (c.contentType?.startsWith("text/html") == true) throw Exception(tr("返回了网页"))
                    if (code == 206 && !com.taocrypt.micmask.repo.ResumableDownload.contentRangeOk(
                            c.getHeaderField("Content-Range"), got, size))
                        throw Exception("Content-Range no válido: ${c.getHeaderField("Content-Range")} (pedido desde $got)")
                    if (code == 200 && got > 0) { part.delete(); got = 0L }
                    val len = c.contentLengthLong
                    if (size > 0 && len > 0 && got + len != size) throw Exception(tr("大小不对 {0}", got + len))
                    val total = if (size > 0) size else if (len > 0) got + len else 0L
                    val t0 = System.nanoTime(); var lastUi = 0L; var session = 0L
                    onProg(got, total, 0.0)
                    c.inputStream.use { ins ->
                        java.io.FileOutputStream(part, got > 0).buffered().use { out ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val n = ins.read(buf); if (n < 0) break
                                out.write(buf, 0, n); got += n; session += n
                                val now = System.nanoTime()
                                if (now - lastUi > 500_000_000L) {
                                    lastUi = now
                                    onProg(got, total, session / ((now - t0) / 1e9).coerceAtLeast(1e-3))
                                }
                            }
                        }
                    }
                    if (total > 0 && got != total) throw java.io.EOFException(tr("没下完"))
                    onProg(got, total, 0.0)
                } finally { c.disconnect() }
                break
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (e: Exception) {
                if (attempt >= com.taocrypt.micmask.repo.ResumableDownload.MAX_RETRIES ||
                    !com.taocrypt.micmask.repo.ResumableDownload.retryable(e)) throw e
                attempt++
                L.w("更新：reintento $attempt desde ${part.length()} bytes (${e.message})")
                kotlinx.coroutines.delay(com.taocrypt.micmask.repo.ResumableDownload.backoffMs(attempt))
            }
        }
        file.delete()
        if (!part.renameTo(file)) throw Exception(tr("保存失败"))
    }

    private fun done(ctx: Context, r: Release, f: File) {
        _state.value = State.Downloaded(r, f)
        UpdateService.stop(ctx)
        doneNote(ctx, r.tag)
        install(ctx, f)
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
        val pct = if (total > 0) (got * 100 / total).toInt() else 0
        val text = if (got <= 0) tr("准备下载…") else "$pct% · ${fmtMb(got)}/${fmtMb(total)} · ${fmtSpeed(noteBps)}" + if (src.isNotEmpty()) " · $src" else ""
        return NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("正在下载 MicMask {0}", tag)).setContentText(text)
            .setOnlyAlertOnce(true).setOngoing(true).setSilent(true).setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, pct, total <= 0 || got <= 0).setContentIntent(openApp(ctx))
            .addAction(0, tr("取消"), cancelIntent(ctx)).build()
    }

    private fun progressNote(ctx: Context, @Suppress("UNUSED_PARAMETER") tag: String, got: Long, total: Long, src: String) = runCatching {
        noteText = Triple(src, got, total)
        noteBps = (state.value as? State.Downloading)?.bps ?: 0.0
        nm(ctx).notify(NID, progressNotification(ctx))
    }

    private fun fmtMb(b: Long) = String.format(java.util.Locale.US, "%.1fMB", b / 1048576.0)
    private fun fmtSpeed(bps: Double) = if (bps >= 1048576) String.format(java.util.Locale.US, "%.1fMB/s", bps / 1048576) else String.format(java.util.Locale.US, "%.0fKB/s", bps / 1024)

    private fun doneNote(ctx: Context, tag: String) = runCatching {
        nm(ctx).cancel(NID)
        nm(ctx).notify(NID_DONE, NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("MicMask {0} 下载完成", tag)).setContentText(tr("点击安装")).setAutoCancel(true).setContentIntent(openApp(ctx)).build())
    }

    private fun failNote(ctx: Context, tag: String, err: String) = runCatching {
        nm(ctx).notify(NID_DONE, NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr("MicMask {0} 下载失败", tag)).setContentText(err).setAutoCancel(true).setContentIntent(openApp(ctx)).build())
    }

    private fun cancelNote(ctx: Context) = runCatching { nm(ctx).cancel(NID) }
}
