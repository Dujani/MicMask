package com.taocrypt.micmask.online

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.taocrypt.micmask.tr
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Entorno ONLINE (fase 8): Deepgram y OpenAI, ambos seleccionables por el
 * usuario. La clave la introduce él en la app y se guarda cifrada con una
 * clave AES del Android Keystore (nunca en claro, nunca en registros, nunca
 * en el código ni en el repositorio). Por defecto los servicios externos
 * están bloqueados: no sale ni un byte hasta desbloquear y consentir el
 * envío de audio. Precios públicos verificados el 2026-12-16 en las páginas
 * oficiales de cada proveedor; pueden cambiar.
 */
object OnlineEngine {

    const val DEEPGRAM = "deepgram"
    const val OPENAI = "openai"
    /** Proveedores seleccionables (catálogo completo en Providers). */
    val PROVIDERS: List<String> get() = Providers.ALL.map { it.id }

    // Modelos vigentes (sin retirada anunciada al 2026-12-16):
    // Deepgram Nova-3 (reconocimiento) + Aura-2 (voz es/en).
    // OpenAI gpt-transcribe (reconocimiento; los gpt-4o-*-transcribe y
    // whisper-1 se retiran el 2027-02-26) + traducción de texto con
    // gpt-4o-mini. La lectura OpenAI /v1/audio/speech se retira el
    // 2027-01-06 (tts-1, tts-1-hd, gpt-4o-mini-tts): no se usa; la lectura
    // va por el flujo local de voz clonada existente.
    const val DEEPGRAM_STT_MODEL = "nova-3"
    const val OPENAI_STT_MODEL = "gpt-transcribe"
    const val OPENAI_TRANSLATE_MODEL = "gpt-4o-mini"

    /** Voz Aura-2 según idioma destino (es-mx femenina/masculina, en). */
    fun deepgramVoice(dstLang: String, feminine: Boolean): String = when (dstLang) {
        "es" -> if (feminine) "aura-2-estrella-es" else "aura-2-javier-es"
        else -> "aura-2-thalia-en"
    }

    // ---------------------------------------------------------------- claves

    private const val KEY_ALIAS = "micmask_online_keys"
    private const val PREFS = "online_keys"

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    /** Guarda la clave cifrada (AES-GCM con clave del Keystore). */
    fun saveKey(ctx: Context, provider: String, key: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ct = cipher.doFinal(key.trim().toByteArray(Charsets.UTF_8))
        val stored = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ct, Base64.NO_WRAP)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(provider, stored).apply()
    }

    fun hasKey(ctx: Context, provider: String): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(provider)

    fun deleteKey(ctx: Context, provider: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(provider).apply()
    }

    /** Solo para usarla en la petición; nunca se muestra ni se registra. */
    internal fun loadKey(ctx: Context, provider: String): String? {
        val stored = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(provider, null) ?: return null
        return runCatching {
            val (ivB64, ctB64) = stored.split(":", limit = 2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, secretKey(),
                GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)),
            )
            String(cipher.doFinal(Base64.decode(ctB64, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    // ---------------------------------------------------------------- lógica pura

    /** Máscara para mostrar que hay clave sin revelarla. */
    fun maskKey(key: String): String =
        if (key.length <= 4) "••••" else "••••" + key.takeLast(4)

    fun jsonEscape(s: String): String = buildString {
        for (c in s) when (c) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
        }
    }

    /** Cuerpo de traducción de texto OpenAI (chat completions). */
    fun openAiTranslateBody(text: String, srcLang: String, dstLang: String): String {
        val sys = "Translate the user text from $srcLang to $dstLang. " +
            "Reply with only the translation, no quotes, no explanation."
        return "{\"model\":\"$OPENAI_TRANSLATE_MODEL\",\"temperature\":0,\"messages\":[" +
            "{\"role\":\"system\",\"content\":\"${jsonEscape(sys)}\"}," +
            "{\"role\":\"user\",\"content\":\"${jsonEscape(text)}\"}]}"
    }

    /** Extrae el primer campo string [field] de un JSON (sin librería). */
    fun extractJsonString(json: String, field: String): String? {
        val needle = "\"$field\""
        var i = json.indexOf(needle)
        while (i >= 0) {
            var j = i + needle.length
            while (j < json.length && json[j] in " \t\r\n:") j++
            if (j < json.length && json[j] == '"') return parseJsonString(json, j)
            i = json.indexOf(needle, i + 1)
        }
        return null
    }

    private fun parseJsonString(json: String, start: Int): String? {
        val sb = StringBuilder()
        var i = start + 1
        while (i < json.length) {
            val c = json[i]
            when {
                c == '"' -> return sb.toString()
                c == '\\' && i + 1 < json.length -> {
                    when (val e = json[i + 1]) {
                        'n' -> { sb.append('\n'); i += 2 }
                        'r' -> { sb.append('\r'); i += 2 }
                        't' -> { sb.append('\t'); i += 2 }
                        'u' -> {
                            val hex = json.substring(i + 2, minOf(i + 6, json.length))
                            sb.append(hex.toIntOrNull(16)?.toChar() ?: '?')
                            i += 6
                        }
                        else -> { sb.append(e); i += 2 }
                    }
                }
                else -> { sb.append(c); i++ }
            }
        }
        return null
    }

    /** Mensaje claro en español según código HTTP del proveedor. */
    fun httpError(provider: String, code: Int): String {
        val name = Providers.byId(provider).name
        return when (code) {
            400 -> tr("{0} rechazó la petición (400). Revisa el idioma y la frase.", name)
            401, 403 -> tr("Clave de {0} no válida o sin permiso ({1}). Revísala en la consola del proveedor.", name, code)
            402 -> tr("Sin saldo en {0} (402). Recarga crédito en la consola del proveedor.", name)
            404 -> tr("{0} no encontró el modelo o la ruta (404). Puede haber cambiado su API.", name)
            413 -> tr("La frase es demasiado larga para {0} (413). Graba una frase más corta.", name)
            429 -> tr("Límite de uso alcanzado en {0} (429). Espera un poco o revisa tu cuota.", name)
            in 500..599 -> tr("{0} tiene un fallo temporal ({1}). Inténtalo de nuevo en un momento.", name, code)
            else -> tr("{0} respondió con error {1}.", name, code)
        }
    }

    /** WAV PCM16 mono 16 kHz desde muestras float [-1,1] del grabador. */
    fun wavBytes(samples16k: FloatArray): ByteArray {
        val dataSize = samples16k.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)
        fun u32(v: Int) { for (s in 0..24 step 8) out.write((v shr s) and 0xFF) }
        fun u16(v: Int) { out.write(v and 0xFF); out.write((v shr 8) and 0xFF) }
        out.write("RIFF".toByteArray()); u32(36 + dataSize)
        out.write("WAVEfmt ".toByteArray()); u32(16); u16(1); u16(1)
        u32(16000); u32(32000); u16(2); u16(16)
        out.write("data".toByteArray()); u32(dataSize)
        for (s in samples16k) {
            val v = (s.coerceIn(-1f, 1f) * 32767f).toInt()
            out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
        }
        return out.toByteArray()
    }

    // ---------------------------------------------------------------- red

    private fun request(
        provider: String, key: String, method: String, url: String,
        body: ByteArray? = null, contentType: String? = null,
    ): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 90_000
            val prov = Providers.byId(provider)
            if (prov.authHeader.isNotEmpty() && prov.authHeader != "key")
                conn.setRequestProperty(prov.authHeader, prov.authPrefix + key)
            prov.extraHeaders.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (contentType != null) conn.setRequestProperty("Content-Type", contentType)
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                // No se lee ni se registra el cuerpo de error: puede traer datos.
                throw IllegalStateException(httpError(provider, code))
            }
            return conn.inputStream.use { it.readBytes() }
        } catch (e: java.io.IOException) {
            throw IllegalStateException(
                tr("Sin conexión con {0}. Revisa internet e inténtalo de nuevo.",
                    Providers.byId(provider).name),
            )
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Prueba real de conexión/clave con el GET seguro del proveedor (no
     * envía audio ni debería gastar cuota). Si el proveedor no tiene GET
     * seguro verificado, lo dice en vez de fingir la prueba.
     */
    fun testConnection(provider: String, key: String) {
        val prov = Providers.byId(provider)
        val url = prov.testUrl ?: throw IllegalStateException(
            tr("{0} no tiene una prueba de conexión segura verificada; la clave se comprobará al primer uso con tu consentimiento.", prov.name))
        request(provider, key, "GET", url)
    }

    /**
     * Puerta de pago: sin confirmación expresa de uso de pago no se envía
     * nada a un proveedor de pago. Nunca se pasa de gratuito a pago solo.
     */
    fun payGateReason(provider: String, payConfirmed: Boolean): String? =
        if (payConfirmed) null else tr(
            "Antes de usar {0} confirma el uso de pago: si se acabó lo gratuito, esto puede cobrar a tu cuenta. No se enviará nada sin tu confirmación.",
            Providers.byId(provider).name)

    /** Cuerpo de análisis auxiliar Claude (Messages API). */
    fun claudeAnalyzeBody(model: String, text: String): String {
        val sys = "Analiza esta transcripción de voz en español: acento probable " +
            "(con cautela, es probable y no seguro), pronunciación descrita, " +
            "expresividad y ajustes recomendados para clonación (tono, índice, " +
            "protección de consonantes). Responde en español, breve y en lista."
        return "{\"model\":\"$model\",\"max_tokens\":700,\"system\":\"" +
            jsonEscape(sys) + "\",\"messages\":[{\"role\":\"user\",\"content\":\"" +
            jsonEscape(text) + "\"}]}"
    }

    /** Extrae ids de modelo de la respuesta Models (sin inventar ninguno). */
    fun parseModelIds(json: String): List<String> =
        Regex("\"id\"\\s*:\\s*\"(claude-[^\"]+)\"").findAll(json)
            .map { it.groupValues[1] }.distinct().toList()

    /** Modelos Claude disponibles de verdad vía API oficial Models. */
    fun listClaudeModels(key: String): List<String> {
        val resp = request("claude", key, "GET",
            "https://api.anthropic.com/v1/models?limit=100")
        return parseModelIds(String(resp, Charsets.UTF_8))
    }

    /** Análisis auxiliar con Claude: texto sí; no reconoce ni clona voz. */
    fun analyzeClaude(key: String, model: String, text: String): String {
        val resp = request(
            "claude", key, "POST", "https://api.anthropic.com/v1/messages",
            claudeAnalyzeBody(model, text).toByteArray(Charsets.UTF_8),
            "application/json",
        )
        return extractJsonString(String(resp, Charsets.UTF_8), "text")?.trim()
            ?: throw IllegalStateException(tr("Claude no devolvió el análisis."))
    }

    /** Reconoce una frase grabada. [srcLang] es/en o "auto". */
    fun transcribe(provider: String, key: String, samples16k: FloatArray, srcLang: String): String {
        val wav = wavBytes(samples16k)
        return if (provider == DEEPGRAM) {
            val lang = if (srcLang == "auto") "multi" else srcLang
            val resp = request(
                provider, key, "POST",
                "https://api.deepgram.com/v1/listen?model=$DEEPGRAM_STT_MODEL" +
                    "&smart_format=true&language=$lang",
                wav, "audio/wav",
            )
            extractJsonString(String(resp, Charsets.UTF_8), "transcript")
                ?: throw IllegalStateException(tr("Deepgram no devolvió texto."))
        } else {
            val boundary = "micmask" + System.nanoTime()
            val body = ByteArrayOutputStream()
            fun part(s: String) = body.write(s.toByteArray(Charsets.UTF_8))
            part("--$boundary\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\n$OPENAI_STT_MODEL\r\n")
            if (srcLang != "auto") {
                part("--$boundary\r\nContent-Disposition: form-data; name=\"languages[]\"\r\n\r\n$srcLang\r\n")
            }
            part(
                "--$boundary\r\nContent-Disposition: form-data; name=\"file\"; " +
                    "filename=\"frase.wav\"\r\nContent-Type: audio/wav\r\n\r\n",
            )
            body.write(wav)
            part("\r\n--$boundary--\r\n")
            val resp = request(
                provider, key, "POST", "https://api.openai.com/v1/audio/transcriptions",
                body.toByteArray(), "multipart/form-data; boundary=$boundary",
            )
            extractJsonString(String(resp, Charsets.UTF_8), "text")
                ?: throw IllegalStateException(tr("OpenAI no devolvió texto."))
        }
    }

    /** Traduce texto con OpenAI. Deepgram no ofrece traducción de texto. */
    fun translateOpenAi(key: String, text: String, srcLang: String, dstLang: String): String {
        val resp = request(
            OPENAI, key, "POST", "https://api.openai.com/v1/chat/completions",
            openAiTranslateBody(text, srcLang, dstLang).toByteArray(Charsets.UTF_8),
            "application/json",
        )
        return extractJsonString(String(resp, Charsets.UTF_8), "content")?.trim()
            ?: throw IllegalStateException(tr("OpenAI no devolvió la traducción."))
    }

    /** Voz Aura-2 de Deepgram: devuelve WAV listo para convertir a voz clonada. */
    fun speakDeepgram(key: String, text: String, dstLang: String, feminine: Boolean): ByteArray {
        val model = deepgramVoice(dstLang, feminine)
        return request(
            DEEPGRAM, key, "POST",
            "https://api.deepgram.com/v1/speak?model=$model&encoding=linear16&container=wav",
            "{\"text\":\"${jsonEscape(text)}\"}".toByteArray(Charsets.UTF_8),
            "application/json",
        )
    }
}
