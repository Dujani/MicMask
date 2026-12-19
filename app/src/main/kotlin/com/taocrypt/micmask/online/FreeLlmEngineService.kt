package com.taocrypt.micmask.online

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
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.taocrypt.micmask.MainActivity
import com.taocrypt.micmask.tr
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * No. 44: motor FreeLLMAPI (tashfeenahmed/freellmapi, MIT) embebido en la
 * APK de MicMask: Node ARM64 (jniLibs) + server.mjs (assets/freellmapi),
 * escucha solo en 127.0.0.1:3217 (distinto del 3001 de la app standalone),
 * SQLite local cifrada con clave generada en el dispositivo (Keystore).
 * Arranca/parada ligados al interruptor; un solo proceso, sin reinicios
 * automáticos en bucle. Sin URL ni clave que escribir: la cuenta local y
 * la clave unificada se generan solas (FreeLlmInternal).
 */
class FreeLlmEngineService : Service() {
    companion object {
        const val PORT = 3217
        const val BASE = "http://127.0.0.1:$PORT"
        private const val CHANNEL = "freellmapi_motor"
        private const val NOTIF_ID = 3217
        private val NATIVAS = arrayOf(
            "libnode_exec.so", "libzfl.so", "libcares.so", "libsqlite3.so",
            "libcryptofl.so", "libsslfl.so", "libicui18nfl.so",
            "libicuucfl.so", "libicudatafl.so", "libc++_shared.so")

        @Volatile var estado: String = "DETENIDO"
        @Volatile var ultimoError: String = ""
        /** No. 45 panel: arranque real para tiempo activo. */
        @Volatile var iniciadoEnElapsedMs: Long = 0L
        fun tiempoActivoSeg(): Long = if (estado == "ACTIVO" && iniciadoEnElapsedMs > 0)
            ((android.os.SystemClock.elapsedRealtime() - iniciadoEnElapsedMs) / 1000)
                .coerceAtLeast(0) else 0L
        /** Latencia real del ping local en ms; -1 sin respuesta. */
        fun pingMs(): Long = runCatching {
            val t0 = System.nanoTime()
            if (!ping()) -1L else (System.nanoTime() - t0) / 1_000_000
        }.getOrDefault(-1L)

        fun start(ctx: Context) {
            val i = Intent(ctx, FreeLlmEngineService::class.java)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FreeLlmEngineService::class.java))
        }

        fun ping(): Boolean = runCatching {
            val c = URL("$BASE/api/ping").openConnection() as HttpURLConnection
            c.connectTimeout = 1500; c.readTimeout = 1500
            val code = c.responseCode; c.disconnect(); code == 200
        }.getOrDefault(false)
    }

    private var proceso: Process? = null
    private var supervisor: Thread? = null
    @Volatile private var detener = false
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        estado = "INICIANDO"; ultimoError = ""; iniciadoEnElapsedMs = 0L
        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL, tr("Motor FreeLLMAPI interno"), NotificationManager.IMPORTANCE_LOW))
            val abrir = PendingIntent.getActivity(this, 0,
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val n = Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("FreeLLMAPI")
                .setContentText(tr("Motor interno activo en el teléfono"))
                .setContentIntent(abrir).setOngoing(true).build()
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else startForeground(NOTIF_ID, n)
        } catch (e: Exception) {
            estado = "ERROR"; ultimoError = e.message ?: e.javaClass.simpleName
            stopSelf(); return START_NOT_STICKY
        }
        if (supervisor?.isAlive != true) {
            detener = false
            supervisor = Thread({ supervisar() }, "freellmapi-motor").apply { start() }
        }
        return START_NOT_STICKY
    }

    private fun supervisar() {
        try {
            val dir = prepararArchivos()
            verificarNativas()
            if (ping()) throw IllegalStateException(
                tr("El puerto interno ya responde: hay un motor anterior vivo. Desactiva y vuelve a activar FreeLLMAPI."))
            proceso = lanzar(dir)
            val p = proceso!!
            Thread({
                runCatching {
                    p.inputStream.bufferedReader().forEachLine { /* logs sin secretos: se descartan */ }
                }
            }, "freellmapi-logs").apply { isDaemon = true; start() }
            Thread({
                val inicio = System.currentTimeMillis()
                while (!detener && p.isAlive) {
                    if (ping()) { estado = "ACTIVO"; ultimoError = ""
                        if (iniciadoEnElapsedMs == 0L)
                            iniciadoEnElapsedMs = android.os.SystemClock.elapsedRealtime()
                        break }
                    if (System.currentTimeMillis() - inicio > 60_000) break
                    Thread.sleep(1000)
                }
            }, "freellmapi-salud").apply { isDaemon = true; start() }
            val codigo = p.waitFor()
            if (proceso === p) proceso = null
            if (detener) estado = "DETENIDO"
            else {
                estado = "ERROR"
                ultimoError = tr("El motor interno terminó (código {0}). Desactiva y vuelve a activar FreeLLMAPI.", codigo)
            }
        } catch (e: Exception) {
            if (detener) estado = "DETENIDO"
            else { estado = "ERROR"; ultimoError = e.message ?: e.javaClass.simpleName }
        }
        liberarWakeLock()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun prepararArchivos(): File {
        val dir = File(filesDir, "freellmapi-motor")
        File(dir, "data").mkdirs()
        val marca = File(dir, ".version-es44")
        if (!marca.exists()) {
            copiarAsset("freellmapi/server.mjs", File(dir, "server.mjs"))
            copiarAsset("freellmapi/cert.pem", File(dir, "cert.pem"))
            marca.writeText("es44")
        }
        check(File(dir, "server.mjs").length() > 0) { tr("No se pudo extraer el motor FreeLLMAPI interno.") }
        return dir
    }

    private fun copiarAsset(nombre: String, salida: File) {
        val tmp = File(salida.parentFile, salida.name + ".tmp")
        assets.open(nombre).use { input ->
            tmp.outputStream().use { out -> input.copyTo(out) }
        }
        if (salida.exists()) salida.delete()
        check(tmp.renameTo(salida)) { tr("No se pudo guardar el motor FreeLLMAPI interno.") }
    }

    private fun verificarNativas() {
        val dir = File(applicationInfo.nativeLibraryDir)
        val faltan = NATIVAS.filter { File(dir, it).length() == 0L }
        check(faltan.isEmpty()) {
            tr("Faltan librerías del motor interno ({0}). Este dispositivo puede no ser ARM64.", faltan.joinToString())
        }
    }

    private fun lanzar(dir: File): Process {
        val node = File(applicationInfo.nativeLibraryDir, "libnode_exec.so")
        val pb = ProcessBuilder(node.absolutePath, File(dir, "server.mjs").absolutePath)
        pb.directory(dir); pb.redirectErrorStream(true)
        pb.environment().apply {
            put("LD_LIBRARY_PATH", applicationInfo.nativeLibraryDir)
            put("HOME", dir.absolutePath)
            put("TMPDIR", cacheDir.absolutePath)
            put("HOST", "127.0.0.1"); put("PORT", PORT.toString())
            put("NODE_ENV", "production")
            put("ENCRYPTION_KEY", claveCifrado(dir))
            put("FREEAPI_DB_PATH", File(dir, "data/freeapi.db").absolutePath)
            put("FREEAPI_ENV_PATH", File(dir, "no.env").absolutePath)
            put("IMAGE_NORMALIZE", "off")
            put("SSL_CERT_FILE", File(dir, "cert.pem").absolutePath)
            put("NODE_EXTRA_CA_CERTS", File(dir, "cert.pem").absolutePath)
            put("PATH", applicationInfo.nativeLibraryDir + ":/system/bin")
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MicMask:FreeLlmMotor")
            .apply { setReferenceCounted(false); acquire(12L * 60 * 60 * 1000) }
        return pb.start()
    }

    private fun claveCifrado(dir: File): String {
        val archivo = File(dir, "clave-cifrado.bin")
        val clave = claveKeystore()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (archivo.exists()) {
            val todo = archivo.readBytes()
            cipher.init(Cipher.DECRYPT_MODE, clave, GCMParameterSpec(128, todo.copyOfRange(0, 12)))
            return String(cipher.doFinal(todo, 12, todo.size - 12), Charsets.UTF_8)
        }
        val hex = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        cipher.init(Cipher.ENCRYPT_MODE, clave)
        archivo.writeBytes(cipher.iv + cipher.doFinal(hex.toByteArray(Charsets.UTF_8)))
        return hex
    }

    private fun claveKeystore(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "micmask-freellmapi-motor"
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(KeyGenParameterSpec.Builder(alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return gen.generateKey()
    }

    private fun liberarWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
    }

    override fun onDestroy() {
        detener = true
        proceso?.let { p ->
            if (p.isAlive) {
                p.destroy()
                if (!p.waitFor(5, TimeUnit.SECONDS)) p.destroyForcibly()
            }
        }
        proceso = null
        liberarWakeLock()
        iniciadoEnElapsedMs = 0L
        if (estado != "ERROR") estado = "DETENIDO"
        super.onDestroy()
    }
}
