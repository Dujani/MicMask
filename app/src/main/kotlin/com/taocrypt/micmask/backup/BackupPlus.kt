package com.taocrypt.micmask.backup

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Copia de seguridad completa (fase 22), sin Dropbox:
 * - Completa (ajustes + sonidos + huella + biblioteca) o ligera (solo ajustes).
 * - Cifrado opcional con contraseña: AES-256-GCM + PBKDF2-HMAC-SHA256.
 *   Las claves de cuentas nunca van en claro: solo dentro del paquete cifrado
 *   si el usuario pone contraseña; sin contraseña no se incluyen secretos.
 * - Historial local con fecha, peso y destino; verificar (SHA-256), restaurar,
 *   compartir y borrar, con límite 3/5/10.
 * - Destinos: local, WebDAV/Nextcloud y servidor Casa/Rentado por HTTPS PUT
 *   (credenciales que introduce Dujani), Drive y Telegram mediante compartir
 *   con la cuenta que él tenga conectada en esas apps.
 * - Automática: frecuencia, solo WiFi, solo si hay cambios, antes de actualizar
 *   y recordatorio; se comprueba al abrir la app.
 */
object BackupPlus {
    private val MAGIC = "MMBK1".toByteArray()
    const val DEST_LOCAL = "local"
    val DESTINATIONS = listOf("local", "drive", "telegram", "casa", "rentado", "webdav", "nextcloud")

    fun historyDir(ctx: Context) = File(ctx.filesDir, "backups").apply { mkdirs() }
    fun history(ctx: Context): List<File> =
        historyDir(ctx).listFiles()?.filter { it.isFile && !it.name.endsWith(".meta") && !it.name.endsWith(".tmp") }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun sha256(f: File): String {
        val d = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { ins -> val b = ByteArray(65536); while (true) { val n = ins.read(b); if (n < 0) break; d.update(b, 0, n) } }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    /** Crea la copia en el historial local y aplica el límite. Devuelve el archivo. */
    fun create(ctx: Context, complete: Boolean, password: String, destination: String): File {
        val name = "MicMask-copia-" + java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS", java.util.Locale.US)
            .format(java.util.Date()) + if (complete) "-completa" else "-ligera"
        val tmp = File(historyDir(ctx), "$name.zip.tmp")
        val prefs = BackupCodec.PREF_FILES.associateWith { f ->
            val all = ctx.getSharedPreferences(f, 0).all
            // No. 48 (A62): sin contraseña no van secretos en claro.
            if (password.isNotEmpty()) all else all.filterKeys { k ->
                val lk = k.lowercase()
                !lk.contains("key") && !lk.contains("token") && !lk.contains("pass") &&
                    !lk.contains("secret") && !lk.contains("credential")
            }
        }
        val files = if (!complete) emptyList() else BackupCodec.ROOTS.flatMap { r ->
            val d = BackupManager.rootDir(ctx, r) ?: return@flatMap emptyList()
            if (!d.isDirectory) emptyList() else d.walkTopDown().filter { it.isFile }.map { f ->
                BackupCodec.FileItem(r, f.relativeTo(d).path.replace(File.separatorChar, '/'), f)
            }.toList()
        }
        val created = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US).format(java.util.Date())
        tmp.outputStream().use { o ->
            BackupCodec.pack(o, com.taocrypt.micmask.BuildConfig.VERSION_NAME,
                com.taocrypt.micmask.BuildConfig.VERSION_CODE.toLong(),
                System.currentTimeMillis(), created, prefs, files)
        }
        val out = File(historyDir(ctx), name + if (password.isNotEmpty()) ".mmbk" else ".zip")
        if (password.isNotEmpty()) {
            out.writeBytes(encrypt(tmp.readBytes(), password)); tmp.delete()
        } else tmp.renameTo(out)
        File(historyDir(ctx), out.name + ".meta").writeText(
            "destino=$destination\nsha256=${sha256(out)}\ncompleta=$complete\ncifrada=${password.isNotEmpty()}\n")
        prune(ctx)
        return out
    }

    fun meta(f: File): Map<String, String> {
        val m = File(f.parentFile, f.name + ".meta")
        if (!m.isFile) return emptyMap()
        return m.readLines().mapNotNull { it.split("=", limit = 2).takeIf { a -> a.size == 2 } }
            .associate { it[0] to it[1] }
    }

    fun verify(f: File): Boolean {
        val expected = meta(f)["sha256"] ?: return false
        return sha256(f) == expected
    }

    fun limit(ctx: Context) = ctx.getSharedPreferences("ui", 0).getInt("bk_limit", 5)
    fun setLimit(ctx: Context, n: Int) =
        ctx.getSharedPreferences("ui", 0).edit().putInt("bk_limit", n).apply()

    fun prune(ctx: Context) {
        history(ctx).drop(limit(ctx).coerceIn(1, 50)).forEach { delete(it) }
    }

    fun delete(f: File) { File(f.parentFile, f.name + ".meta").delete(); f.delete() }

    /** Descifra a un zip temporal para restaurar; sin contraseña devuelve el propio archivo. */
    fun decryptToTemp(ctx: Context, f: File, password: String): File {
        val bytes = f.readBytes()
        if (!bytes.startsWith(MAGIC)) return f
        val out = File(ctx.cacheDir, "copia-restaurar.zip")
        out.writeBytes(decrypt(bytes, password))
        return out
    }

    fun encrypt(data: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        return MAGIC + salt + iv + cipher.doFinal(data)
    }

    fun decrypt(data: ByteArray, password: String): ByteArray {
        require(data.startsWith(MAGIC)) { "no cifrada" }
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + 16)
        val iv = data.copyOfRange(MAGIC.size + 16, MAGIC.size + 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
        return cipher.doFinal(data.copyOfRange(MAGIC.size + 28, data.size))
    }

    private fun key(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }

    private fun ByteArray.startsWith(p: ByteArray) =
        size >= p.size && copyOfRange(0, p.size).contentEquals(p)

    /** Subida HTTPS PUT a WebDAV/Nextcloud o servidor Casa/Rentado. */
    fun upload(url: String, user: String, pass: String, f: File): Int {
        require(url.trim().startsWith("https://", ignoreCase = true)) {
            com.taocrypt.micmask.tr("La subida exige HTTPS; no se envían credenciales en claro.")
        }
        val c = (URL(url.trim().trimEnd('/') + "/" + f.name).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"; doOutput = true
            connectTimeout = 15000; readTimeout = 60000
            if (user.isNotEmpty()) setRequestProperty("Authorization", "Basic " +
                android.util.Base64.encodeToString("$user:$pass".toByteArray(), android.util.Base64.NO_WRAP))
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        c.outputStream.use { out -> f.inputStream().use { it.copyTo(out) } }
        return c.responseCode
    }

    // ---- Automática ----
    fun autoFreqDays(ctx: Context) = ctx.getSharedPreferences("ui", 0).getInt("bk_auto_days", 0)
    fun setAuto(ctx: Context, days: Int, wifiOnly: Boolean, onlyChanges: Boolean,
                beforeUpdate: Boolean, reminder: Boolean) {
        ctx.getSharedPreferences("ui", 0).edit().putInt("bk_auto_days", days)
            .putBoolean("bk_wifi", wifiOnly).putBoolean("bk_changes", onlyChanges)
            .putBoolean("bk_before_update", beforeUpdate).putBoolean("bk_reminder", reminder).apply()
    }

    fun isWifi(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    /** ¿Toca copia automática o recordatorio al abrir? */
    fun due(ctx: Context, now: Long = System.currentTimeMillis()): Boolean {
        val days = autoFreqDays(ctx); if (days <= 0) return false
        val sp = ctx.getSharedPreferences("ui", 0)
        if (sp.getBoolean("bk_wifi", false) && !isWifi(ctx)) return false
        val last = history(ctx).firstOrNull()?.lastModified() ?: 0L
        if (now - last < days * 86_400_000L) return false
        if (sp.getBoolean("bk_changes", false) && last > 0) {
            val newest = BackupCodec.PREF_FILES.maxOf {
                File(ctx.applicationInfo.dataDir, "shared_prefs/$it.xml").lastModified()
            }
            if (newest <= last) return false
        }
        return true
    }
}
