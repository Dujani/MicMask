package com.taocrypt.micmask

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import java.io.File

/**
 * Fase 21: métricas reales del sistema para Ajustes → Rendimiento y la tarjeta
 * Cambiar voz. Muestreo ligero (1 s, lecturas sysfs/proc) en hilo de fondo para
 * no afectar la latencia de inferencia. Lo que el sistema no expone a una app
 * normal queda null y la interfaz muestra «sin medir / no expuesto»: nunca se
 * inventa un porcentaje.
 */
data class PerfSample(
    val atMs: Long,
    /** % CPU del proceso de la app (sobre todos los núcleos). */
    val procCpuPct: Float? = null,
    /** % CPU del sistema (/proc/stat; en muchos teléfonos SELinux lo bloquea). */
    val sysCpuPct: Float? = null,
    /** % GPU Adreno (kgsl gpu_busy_percentage) si es legible. */
    val gpuBusyPct: Float? = null,
    /** Frecuencia GPU actual/máxima (devfreq kgsl) si es legible. */
    val gpuFreqPct: Float? = null,
    /** Frecuencia NPU/CDSP actual/máxima (devfreq) si el fabricante la expone. */
    val npuFreqPct: Float? = null,
    val batteryTempC: Float? = null,
    /** Zona térmica más caliente legible (CPU/SoC), si alguna es legible. */
    val socTempC: Float? = null,
    /** PowerManager thermal status (-1 = no expuesto). */
    val thermalStatus: Int = -1,
    /** PowerManager thermal headroom (1.0 = SEVERE), null si no expuesto. */
    val thermalHeadroom: Float? = null,
)

object PerfMetrics {
    val history = MetricHistory<PerfSample>(60)

    @Volatile var latest: PerfSample? = null
        private set

    private var prevProcCpuMs = -1L
    private var prevAtMs = -1L
    private var prevStat: Pair<Long, Long>? = null
    private var gpuDevfreq: File? = null
    private var npuDevfreq: File? = null
    private var devfreqScanned = false

    private fun read(f: File): String? = runCatching { f.readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
    private fun readLong(f: File): Long? = read(f)?.toLongOrNull()

    /** Busca devfreq de GPU (kgsl) y de NPU/CDSP una sola vez; en la mayoría de teléfonos no son legibles. */
    private fun scanDevfreq() {
        if (devfreqScanned) return
        devfreqScanned = true
        val base = File("/sys/class/devfreq")
        val dirs = runCatching { base.listFiles()?.toList() }.getOrNull().orEmpty()
        for (d in dirs) {
            val n = d.name.lowercase()
            if (gpuDevfreq == null && ("kgsl" in n || "gpu" in n)) gpuDevfreq = d
            if (npuDevfreq == null && ("cdsp" in n || "npu" in n || "htp" in n)) npuDevfreq = d
        }
        // Ruta clásica Adreno aunque no aparezca en devfreq
        if (gpuDevfreq == null) File("/sys/class/kgsl/kgsl-3d0/devfreq").takeIf { it.isDirectory }?.let { gpuDevfreq = it }
    }

    private fun devfreqPct(dir: File?): Float? {
        if (dir == null) return null
        val cur = readLong(File(dir, "cur_freq"))
        val max = readLong(File(dir, "max_freq"))
            ?: read(File(dir, "available_frequencies"))?.split(Regex("\\s+"))?.mapNotNull { it.toLongOrNull() }?.maxOrNull()
        return MetricsParse.devfreqPct(cur, max)
    }

    private fun socTemp(): Float? {
        var best: Float? = null
        for (i in 0 until 40) {
            val z = File("/sys/class/thermal/thermal_zone$i")
            if (!z.isDirectory) continue
            val type = read(File(z, "type"))?.lowercase().orEmpty()
            if (type.isNotEmpty() && !listOf("cpu", "soc", "tsens", "cluster", "big", "little", "prime").any { it in type }) continue
            val c = MetricsParse.thermalZoneC(read(File(z, "temp"))) ?: continue
            if (best == null || c > best) best = c
        }
        return best
    }

    /** Una muestra. Bloquea solo lecturas de ficheros pequeños; llamar fuera del hilo principal. */
    @Synchronized
    fun sample(ctx: Context): PerfSample {
        scanDevfreq()
        val now = System.currentTimeMillis()
        val procMs = android.os.Process.getElapsedCpuTime()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val procPct = if (prevAtMs > 0 && now > prevAtMs && procMs >= prevProcCpuMs)
            ((procMs - prevProcCpuMs) * 100f / ((now - prevAtMs) * cores)).coerceIn(0f, 100f) else null
        prevProcCpuMs = procMs; prevAtMs = now

        val stat = MetricsParse.procStat(runCatching {
            File("/proc/stat").bufferedReader().use { it.readLine() }
        }.getOrNull())
        val sysPct = MetricsParse.cpuPct(prevStat, stat)
        if (stat != null) prevStat = stat

        val gpuBusy = MetricsParse.kgslBusy(read(File("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage")))
            ?: MetricsParse.kgslBusy(read(File("/sys/class/kgsl/kgsl-3d0/gpubusy"))?.split(Regex("\\s+"))
                ?.let { p -> if (p.size >= 2) {
                    val busy = p[0].toLongOrNull(); val total = p[1].toLongOrNull()
                    if (busy != null && total != null && total > 0) (busy * 100f / total).toString() else null
                } else null })

        val app = ctx.applicationContext
        val batt = runCatching { app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val battTemp = batt?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE && it > 0 }?.let { it / 10f }
        val pm = runCatching { app.getSystemService(Context.POWER_SERVICE) as PowerManager }.getOrNull()
        val thermal = if (pm != null && Build.VERSION.SDK_INT >= 29)
            runCatching { pm.currentThermalStatus }.getOrDefault(-1) else -1
        val headroom = if (pm != null && Build.VERSION.SDK_INT >= 30)
            runCatching { pm.getThermalHeadroom(10) }.getOrNull()?.takeIf { !it.isNaN() && it >= 0f } else null

        val s = PerfSample(
            atMs = now, procCpuPct = procPct, sysCpuPct = sysPct,
            gpuBusyPct = gpuBusy, gpuFreqPct = devfreqPct(gpuDevfreq), npuFreqPct = devfreqPct(npuDevfreq),
            batteryTempC = battTemp, socTempC = socTemp(),
            thermalStatus = thermal, thermalHeadroom = headroom,
        )
        latest = s
        history.add(s)
        return s
    }

    /** Calor actual para el selector automático (sin muestrear de nuevo si hay muestra reciente). */
    fun heat(ctx: Context): HeatState {
        val s = latest?.takeIf { System.currentTimeMillis() - it.atMs < 5_000 } ?: runCatching { sample(ctx) }.getOrNull()
        return HeatState(s?.thermalHeadroom, s?.batteryTempC)
    }
}
