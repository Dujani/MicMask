package com.taocrypt.micmask

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.taocrypt.micmask.inject.MicInjector
import com.taocrypt.micmask.inject.ShizukuCompatGate
import com.taocrypt.micmask.inject.TargetSpec
import rikka.shizuku.Shizuku

/**
 * No. 51 frente A: sonda real del diagnóstico por aplicación y su
 * persistencia. Reutiliza el estado existente (MicInjector, Prefs.main,
 * TargetSpec) sin tocar el inyector: solo lee. No lee claves ni tokens.
 *
 * Nota: shellRouteBlocked()/shizukuCompatBlocked() son las comprobaciones
 * existentes del inyector; si el registro guardado caducó (cambio de modo o
 * de versión) lo limpian y dejan una línea en el registro, igual que al
 * pulsar «iniciar». No arrancan nada ni piden permisos.
 */
object AppDiagProbe {

    data class TargetState(
        val target: AppDiag.Target,
        /** null = no aplica (llamada normal, sin paquete) */
        val installed: Boolean?,
        val versionName: String?,
        val micId: String,
    )

    data class Snapshot(
        val atMs: Long,
        val modeId: String,
        val shizukuId: String,
        val shizukuInstalled: Boolean,
        val shizukuRunning: Boolean,
        val shizukuPermitted: Boolean,
        val liveOn: Boolean,
        /** null = sin medir (motor parado o sin bloques de inferencia) */
        val latencyMs: Long?,
        val scopeAuto: Boolean,
        val targets: List<TargetState>,
        val appVersion: String,
        val device: String,
    )

    fun collect(ctx: Context): Snapshot {
        val app = ctx.applicationContext ?: ctx
        val prefs = Prefs.main(app)
        val inj = MicInjector

        val shizukuInstalled = runCatching {
            app.packageManager.getPackageInfo(ShizukuCompatGate.OFFICIAL_PKG, 0); true
        }.getOrDefault(false)
        // Directo a la API de Shizuku: MicInjector.shizukuRunning() mezcla
        // ROOT/sistema, y aquí se quiere el estado real de Shizuku.
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val preV11 = running && runCatching { Shizuku.isPreV11() }.getOrDefault(false)
        val permitted = running && !preV11 && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val compatBlocked = runCatching { inj.shizukuCompatBlocked(app) }.getOrDefault(false)
        val shellNoRoute = runCatching { inj.shellRouteBlocked(app) }.getOrDefault(false)

        val scopeAuto = inj.scopeAuto
        val injectTokens = TargetSpec.tokens(prefs.getString("qqInjectTarget", null).orEmpty())
        val zygTokens = prefs.getStringSet("zyg_targets", emptySet())?.toSet() ?: emptySet()

        val targets = AppDiag.TARGETS.map { t ->
            val pkg = t.pkg
            val pi = pkg?.let { runCatching { app.packageManager.getPackageInfo(it, 0) }.getOrNull() }
            TargetState(
                target = t,
                installed = if (pkg == null) null else pi != null,
                versionName = pi?.versionName,
                micId = AppDiag.micId(pkg, scopeAuto, injectTokens, zygTokens),
            )
        }

        return Snapshot(
            atMs = System.currentTimeMillis(),
            modeId = AppDiag.modeId(inj.privMode, inj.rootMode, inj.forceNormal),
            shizukuId = AppDiag.shizukuId(shizukuInstalled, running, preV11, permitted, compatBlocked, shellNoRoute),
            shizukuInstalled = shizukuInstalled,
            shizukuRunning = running,
            shizukuPermitted = permitted,
            liveOn = inj.liveOn,
            latencyMs = AppDiag.measuredLatencyMs(inj.liveOn, inj.perfRtf, inj.perfEst),
            scopeAuto = scopeAuto,
            targets = targets,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            device = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) " +
                "${Build.MANUFACTURER} ${Build.MODEL}",
        )
    }

    // ------------------------------------------------------------ persistencia

    fun load(ctx: Context): List<AppDiag.Entry> =
        AppDiag.decode(Prefs.main(ctx.applicationContext ?: ctx).getString(AppDiag.PREF_KEY, null))

    fun save(ctx: Context, entries: List<AppDiag.Entry>) {
        Prefs.main(ctx.applicationContext ?: ctx).edit()
            .putString(AppDiag.PREF_KEY, AppDiag.encode(entries)).apply()
    }

    /** Registra el resultado guiado con la foto actual y devuelve el historial. */
    fun record(ctx: Context, snap: Snapshot, targetId: String, result: AppDiag.Result, note: String): List<AppDiag.Entry> {
        val mic = snap.targets.firstOrNull { it.target.id == targetId }?.micId ?: ""
        val entries = AppDiag.add(load(ctx), AppDiag.Entry(
            targetId = targetId, result = result, atMs = System.currentTimeMillis(),
            latencyMs = snap.latencyMs ?: -1L, shizukuId = snap.shizukuId,
            micId = mic, note = note,
        ))
        save(ctx, entries)
        L.i("Diagnóstico por aplicación: $targetId → ${result.id} (shizuku=${snap.shizukuId} mic=$mic " +
            "lat=${snap.latencyMs?.let { "${it}ms" } ?: "sin medir"})")
        return entries
    }

    fun clear(ctx: Context) {
        Prefs.main(ctx.applicationContext ?: ctx).edit().remove(AppDiag.PREF_KEY).apply()
    }
}
