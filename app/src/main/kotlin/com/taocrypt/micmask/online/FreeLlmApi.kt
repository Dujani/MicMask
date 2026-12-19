package com.taocrypt.micmask.online

import com.taocrypt.micmask.tr
import java.net.HttpURLConnection
import java.net.URL

/**
 * No. 43: FreeLLMAPI autoalojado (tashfeenahmed/freellmapi, MIT).
 * Router OpenAI-compatible en el servidor del usuario (casa o rentado)
 * que suma niveles gratuitos con SUS claves; no es una bolsa automática
 * de cuota. Solo se usa con el interruptor activado, servicios externos
 * desbloqueados y consentimiento; la clave unificada se guarda cifrada
 * con Keystore (OnlineEngine.saveKey) y nunca se registra.
 * Audio: rutas de audio /v1 no se conecta (el reconocimiento sigue con el
 * proveedor elegido); se declara en la UI, sin simular.
 */
object FreeLlmApi {
    const val PROVIDER_ID = "freellmapi"

    data class UrlCheck(val ok: Boolean, val base: String, val warning: String)

    /** Valida URL: HTTPS, o HTTP solo localhost/LAN explícito con aviso. */
    fun checkUrl(raw: String): UrlCheck {
        val t = raw.trim().trimEnd('/')
        if (t.isEmpty()) return UrlCheck(false, "", tr("Escribe la URL de tu servidor FreeLLMAPI."))
        val u = runCatching { URL(t) }.getOrNull()
            ?: return UrlCheck(false, "", tr("URL no válida. Ejemplo: https://tu-servidor/v1"))
        val host = u.host.lowercase()
        if (host.isEmpty()) return UrlCheck(false, "", tr("URL sin servidor. Ejemplo: https://tu-servidor/v1"))
        val local = host == "localhost" || host == "127.0.0.1" || host == "::1" ||
            host.startsWith("192.168.") || host.startsWith("10.") ||
            Regex("^172\\.(1[6-9]|2\\d|3[01])\\.").containsMatchIn(host) ||
            host.endsWith(".local")
        if (u.protocol != "https" && !local)
            return UrlCheck(false, "", tr("Usa HTTPS. HTTP solo se admite en localhost o tu red local."))
        val base = if (t.endsWith("/v1")) t else "$t/v1"
        val warn = if (u.protocol != "https")
            tr("HTTP sin cifrar en red local: tu clave y tu texto viajan en claro en esa red.") else ""
        return UrlCheck(true, base, warn)
    }

    fun chatBody(model: String, system: String, user: String): String =
        "{\"model\":\"" + OnlineEngine.jsonEscape(model.ifBlank { "auto" }) +
        "\",\"temperature\":0,\"messages\":[{\"role\":\"system\",\"content\":\"" +
        OnlineEngine.jsonEscape(system) +
        "\"},{\"role\":\"user\",\"content\":\"" +
        OnlineEngine.jsonEscape(user) + "\"}]}"

    fun parseModelIds(json: String): List<String> =
        Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(json)
            .map { it.groupValues[1] }.distinct().toList()

    fun httpError(code: Int): String = when (code) {
        401, 403 -> tr("FreeLLMAPI rechazó tu clave unificada ({0}). Revísala en tu servidor.", code)
        404 -> tr("FreeLLMAPI no encontró la ruta o el modelo (404). Revisa la URL /v1 y el modelo.")
        429 -> tr("FreeLLMAPI: límite alcanzado en tus proveedores gratuitos (429). Espera o revisa tu servidor.")
        in 500..599 -> tr("Tu servidor FreeLLMAPI falló ({0}). Revisa que esté encendido y sus claves.", code)
        else -> tr("FreeLLMAPI respondió con error {0}.", code)
    }

    private fun request(base: String, key: String, method: String,
                        path: String, body: String? = null): String {
        val check = checkUrl(base)
        if (!check.ok) throw IllegalStateException(check.warning)
        val conn = URL(check.base + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 90_000
            conn.setRequestProperty("Authorization", "Bearer $key")
            if (body != null) {
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException(httpError(code))
            return conn.inputStream.use { String(it.readBytes(), Charsets.UTF_8) }
        } catch (e: java.io.IOException) {
            throw IllegalStateException(tr(
                "Sin conexión con tu servidor FreeLLMAPI. Revisa la URL, que esté encendido y tu red."))
        } finally { conn.disconnect() }
    }

    /** Prueba real: GET /v1/models; devuelve modelos reales del servidor. */
    fun listModels(base: String, key: String): List<String> =
        parseModelIds(request(base, key, "GET", "/models"))

    /** Chat completions OpenAI-compatible. */
    fun chat(base: String, key: String, model: String,
             system: String, user: String): String {
        val resp = request(base, key, "POST", "/chat/completions",
            chatBody(model, system, user))
        return OnlineEngine.extractJsonString(resp, "content")?.trim()
            ?: throw IllegalStateException(tr("FreeLLMAPI no devolvió texto."))
    }

    fun translate(base: String, key: String, model: String,
                  text: String, srcLang: String, dstLang: String): String =
        chat(base, key, model,
            "Translate the user text from $srcLang to $dstLang. " +
            "Reply with only the translation, no quotes, no explanation.", text)

    fun analyze(base: String, key: String, model: String, text: String): String =
        chat(base, key, model,
            "Analiza esta transcripción de voz en español: acento probable " +
            "(con cautela), pronunciación descrita, expresividad y ajustes " +
            "recomendados para clonación. Responde en español, breve y en lista.", text)
}
