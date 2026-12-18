package com.taocrypt.micmask.voicedl

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.taocrypt.micmask.I18n
import com.taocrypt.micmask.L
import com.taocrypt.micmask.R
import com.taocrypt.micmask.repo.FgStopGate
import com.taocrypt.micmask.tr
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Descargas de voces en segundo plano (fase 24): servicio en primer plano
 * tipo dataSync, como FileVcService/DownloadService, para que la cola
 * ([VoiceDownloadQueue]) siga bajando aunque se salga de la pantalla o de
 * la app. La notificación muestra el progreso agregado y permite
 * pausar/reanudar/cancelar todo sin abrir la app.
 *
 * Si el sistema mata el proceso y lo relanza (START_STICKY), onStartCommand
 * restaura la cola persistida y las descargas continúan (reanudables por
 * `.part`); la instalación espera a que la interfaz registre el instalador
 * con el ViewModel, sin perder lo ya descargado.
 */
class VoiceDownloadService : Service() {
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        I18n.init(applicationContext)
        when (intent?.action) {
            ACTION_PAUSE_ALL -> VoiceDownloads.queue(applicationContext).pauseAll()
            ACTION_RESUME_ALL -> VoiceDownloads.queue(applicationContext).resumeAll()
            ACTION_CANCEL_ALL -> VoiceDownloads.queue(applicationContext).cancelAll()
        }
        instance = this
        runCatching {
            ServiceCompat.startForeground(
                this, NID, note(applicationContext, VoiceDownloads.jobsSnapshot()),
                if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
            )
        }.onFailure {
            L.w("descargar voces: servicio en primer plano no arrancó: ${it.message}")
            gate.onDestroyed(); instance = null; stopSelf(); return START_NOT_STICKY
        }
        // Restaurar/continuar la cola (también tras muerte del proceso).
        VoiceDownloads.init(applicationContext)
        refreshWake(VoiceDownloads.jobsSnapshot())
        // Si ya no queda nada sin terminar (p. ej. cancelar todo desde la
        // notificación), parar tras haber entrado en primer plano.
        if (gate.onForeground() || !VoiceDownloads.hasUnfinished()) {
            L.i("descargar voces: sin trabajos pendientes, servicio detenido")
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        runCatching { wake?.release() }; wake = null
        gate.onDestroyed()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    /** WakeLock solo mientras haya algo bajando/instalando (no en pausa). */
    internal fun refreshWake(jobs: List<VoiceDownloadJob>) {
        val active = jobs.any {
            it.state == VoiceJobState.DOWNLOADING || it.state == VoiceJobState.QUEUED ||
                it.state == VoiceJobState.INSTALLING
        }
        if (active) {
            if (wake?.isHeld != true) runCatching {
                wake = (getSystemService(POWER_SERVICE) as PowerManager)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "micmask:voice-download")
                    .apply { setReferenceCounted(false); acquire(2 * 60 * 60_000L) }
            }
        } else {
            runCatching { wake?.release() }; wake = null
        }
    }

    companion object {
        private const val CH = "voice_downloads"
        private const val NID = 7312
        private const val ACTION_PAUSE_ALL = "com.taocrypt.micmask.VOICEDL_PAUSE_ALL"
        private const val ACTION_RESUME_ALL = "com.taocrypt.micmask.VOICEDL_RESUME_ALL"
        private const val ACTION_CANCEL_ALL = "com.taocrypt.micmask.VOICEDL_CANCEL_ALL"

        /** Emparejar startForegroundService con startForeground/stop (round5). */
        private val gate = FgStopGate()
        @Volatile private var instance: VoiceDownloadService? = null
        @Volatile private var running = false
        @Volatile private var lastNotifyMs = 0L
        @Volatile private var lastStartAttemptMs = 0L
        @Volatile private var lastSignature = ""

        private fun nm(ctx: Context): NotificationManager {
            val m = ctx.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26 && m.getNotificationChannel(CH) == null) {
                m.createNotificationChannel(
                    NotificationChannel(
                        CH, tr("界面：Descargas de voces"), NotificationManager.IMPORTANCE_LOW,
                    ).apply { setShowBadge(false) },
                )
            }
            return m
        }

        private fun note(ctx: Context, jobs: List<VoiceDownloadJob>): Notification {
            nm(ctx)
            val unfinished = jobs.filter { it.unfinished }
            val downloading = unfinished.filter { it.state == VoiceJobState.DOWNLOADING }
            val queued = unfinished.count { it.state == VoiceJobState.QUEUED }
            val paused = unfinished.count { it.state == VoiceJobState.PAUSED }
            val installing = unfinished.filter { it.state == VoiceJobState.INSTALLING }
            val known = unfinished.filter { (it.totalBytes ?: 0) > 0 }
            val pct = if (known.isNotEmpty() && known.size == unfinished.size) {
                val done = known.sumOf { it.doneBytes }
                val total = known.sumOf { it.totalBytes ?: 0L }
                if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else -1
            } else -1
            val title = when {
                downloading.isNotEmpty() ->
                    tr("界面：Descargando «{0}»", downloading.first().voice.name)
                installing.isNotEmpty() ->
                    tr("界面：Instalando «{0}»", installing.first().voice.name)
                paused > 0 && queued == 0 && downloading.isEmpty() ->
                    tr("界面：Descargas de voces en pausa")
                else -> tr("界面：Descargas de voces")
            }
            val parts = ArrayList<String>()
            if (pct >= 0) parts += "$pct%"
            if (downloading.size > 1) parts += tr("界面：{0} descargando", downloading.size)
            if (queued > 0) parts += tr("界面：{0} en cola", queued)
            if (paused > 0) parts += tr("界面：{0} en pausa", paused)
            if (installing.isNotEmpty()) parts += tr("界面：{0} instalando", installing.size)
            val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
                PendingIntent.getActivity(
                    ctx, 0, it.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }
            fun action(code: Int, act: String): PendingIntent = PendingIntent.getService(
                ctx, code, Intent(ctx, VoiceDownloadService::class.java).setAction(act),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val builder = NotificationCompat.Builder(ctx, CH)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(title)
                .setContentText(parts.joinToString(" · ").ifEmpty { tr("界面：Preparando…") })
                .setOnlyAlertOnce(true).setOngoing(true).setSilent(true).setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setProgress(100, pct.coerceAtLeast(0), pct < 0)
            if (open != null) builder.setContentIntent(open)
            if (downloading.isNotEmpty() || queued > 0) {
                builder.addAction(0, tr("界面：Pausar todo"), action(1, ACTION_PAUSE_ALL))
            } else if (paused > 0) {
                builder.addAction(0, tr("界面：Reanudar todo"), action(2, ACTION_RESUME_ALL))
            }
            builder.addAction(0, tr("界面：Cancelar todo"), action(3, ACTION_CANCEL_ALL))
            return builder.build()
        }

        /** Arranca el servicio si no corría; si ya corría, refresca la notificación. */
        internal fun startOrUpdate(ctx: Context, jobs: List<VoiceDownloadJob>) {
            instance?.refreshWake(jobs)
            if (!running) {
                // Si Android rechazó el arranque en segundo plano, no
                // reintentarlo con cada avance de progreso.
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastStartAttemptMs < 10_000) return
                lastStartAttemptMs = nowMs
                running = true
                gate.onStartRequested()
                runCatching {
                    val i = Intent(ctx, VoiceDownloadService::class.java)
                    if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i)
                    else ctx.startService(i)
                }.onFailure {
                    // En segundo plano Android puede rechazarlo: la cola sigue
                    // en el proceso y la notificación aparecerá al volver.
                    L.w("descargar voces: no se pudo arrancar el servicio: ${it.message}")
                    running = false
                    gate.onDestroyed()
                }
                return
            }
            // Refresco como mucho cada 500 ms y solo si cambió lo visible.
            val signature = jobs.filter { it.unfinished }
                .joinToString("|") { "${it.id}:${it.state}:${it.percent}" }
            val now = System.currentTimeMillis()
            if (signature == lastSignature && now - lastNotifyMs < 500) return
            lastSignature = signature
            lastNotifyMs = now
            runCatching { nm(ctx).notify(NID, note(ctx, jobs)) }
        }

        internal fun stop(ctx: Context) {
            if (!running) return
            running = false
            lastSignature = ""
            if (gate.onStopRequested()) {
                runCatching { ctx.stopService(Intent(ctx, VoiceDownloadService::class.java)) }
            }
            runCatching { nm(ctx).cancel(NID) }
        }
    }
}

/**
 * Punto único de acceso a la cola de descargas de voces para la interfaz.
 * La cola vive en el proceso (retroceder de pantalla no cancela nada) y
 * los trabajos no terminados se guardan en prefs para restaurarlos al
 * iniciar la app o el servicio.
 */
object VoiceDownloads {
    private const val PREFS = "voice_download_queue"
    private const val KEY_JOBS = "jobs_v1"

    @Volatile private var queueRef: VoiceDownloadQueue? = null
    @Volatile private var appCtx: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Crea la cola si hace falta, restaura los trabajos persistidos y
     * arranca el servicio si queda algo sin terminar. Idempotente:
     * llamarlo al abrir Descargar voces y al mostrar las barras en Voz.
     */
    @Synchronized
    fun init(ctx: Context): VoiceDownloadQueue {
        val app = ctx.applicationContext ?: ctx
        appCtx = app
        queueRef?.let { return it }
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val queue = VoiceDownloadQueue(
            baseDir = File(app.cacheDir, "voice-downloads"),
            store = object : VoiceJobStore {
                override fun load(): String? = prefs.getString(KEY_JOBS, null)
                override fun save(text: String) {
                    // commit: si el proceso muere, la cola guardada debe estar.
                    prefs.edit().putString(KEY_JOBS, text).commit()
                }
            },
        )
        queueRef = queue
        queue.restore()
        // El servicio sigue a la cola: arranca con trabajos pendientes,
        // refresca la notificación con el progreso y para al terminar.
        scope.launch {
            queue.jobs.collect { jobs ->
                val c = appCtx ?: return@collect
                if (jobs.any { it.unfinished }) VoiceDownloadService.startOrUpdate(c, jobs)
                else VoiceDownloadService.stop(c)
            }
        }
        return queue
    }

    fun queue(ctx: Context): VoiceDownloadQueue = init(ctx)

    /** Cola ya creada o null (sin forzar creación, p. ej. desde el servicio). */
    fun peek(): VoiceDownloadQueue? = queueRef

    internal fun jobsSnapshot(): List<VoiceDownloadJob> = queueRef?.jobs?.value.orEmpty()

    internal fun hasUnfinished(): Boolean = queueRef?.hasUnfinished == true

    /**
     * Registra el instalador (la interfaz lo crea con el ViewModel:
     * importModelFiles(activateNewVoice = true) esperando a `importing`).
     * Queda registrado aunque se salga de la pantalla.
     */
    fun setInstaller(
        ctx: Context,
        installer: suspend (RemoteVoice, List<File>, List<File>) -> Unit,
    ) {
        init(ctx).installer = installer
    }

    /** Encola una voz (tras el consentimiento) y arranca el segundo plano. */
    fun enqueue(ctx: Context, voice: RemoteVoice): VoiceDownloadJob =
        init(ctx).enqueue(voice)

    fun pause(id: String): Boolean = queueRef?.pause(id) == true
    fun resume(id: String): Boolean = queueRef?.resume(id) == true
    fun retry(id: String): Boolean = queueRef?.retry(id) == true
    fun cancel(id: String): Boolean = queueRef?.cancel(id) == true
    fun dismiss(id: String): Boolean = queueRef?.dismiss(id) == true
    fun pauseAll() { queueRef?.pauseAll() }
    fun resumeAll() { queueRef?.resumeAll() }
    fun cancelAll() { queueRef?.cancelAll() }
}
