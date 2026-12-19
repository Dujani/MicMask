package com.taocrypt.micmask.online

/**
 * No. 34: varias claves pegadas separadas por coma. Identificación por
 * prefijo/formato conocido; lo ambiguo NO se adivina: queda pendiente
 * de confirmación del usuario o de validación segura en el endpoint.
 */
object KeyParser {
    /** Separa por coma, punto y coma o salto de línea; sin duplicados. */
    fun parse(input: String): List<String> =
        input.split(',', ';', '\n', '\r').map { it.trim() }
            .filter { it.length >= 8 }.distinct()

    /**
     * No. 49 (B46): tabla única de prefijos de clave. Antes vivía tres
     * veces (candidatos, cierta y plataforma FreeLLMAPI en FreeLlmApi) y
     * podía desincronizarse. Orden = de más específico a genérico
     * ("sk-or-"/"sk-proj-" antes que "sk-"). Campo null = esa fila no
     * opina en ese eje y se sigue a la siguiente que coincida: p. ej.
     * "sk-or-" es plataforma openrouter pero, como proveedor MicMask,
     * sigue siendo el genérico ambiguo "sk-".
     */
    data class PrefixRule(
        val prefix: String,
        /** Proveedor MicMask inequívoco, si lo hay. */
        val certain: String?,
        /** Candidatos MicMask por prefijo, si la fila opina. */
        val candidates: List<String>?,
        /** Plataforma FreeLLMAPI, si la fila opina. */
        val platform: String?,
    )

    val PREFIX_RULES = listOf(
        PrefixRule("sk-ant-", "claude", listOf("claude"), "anthropic"),
        PrefixRule("sk-or-", null, null, "openrouter"),
        PrefixRule("sk-proj-", "openai", listOf("openai"), "openai"),
        PrefixRule("gsk_", null, null, "groq"),
        PrefixRule("AIza", "google", listOf("google"), "google"),
        PrefixRule("hf_", null, null, "huggingface"),
        PrefixRule("xai-", null, null, "xai"),
        PrefixRule("pplx-", null, null, "perplexity"),
        PrefixRule("nvapi-", null, null, "nvidia"),
        PrefixRule("csk-", null, null, "cerebras"),
        PrefixRule("fw_", null, null, "fireworks"),
        PrefixRule("ghp_", null, null, "github"),
        PrefixRule("github_pat_", null, null, "github"),
        PrefixRule("sk_", null, listOf("elevenlabs"), null),
        PrefixRule("sk-", null,
            listOf("openai", "elevenlabs", "fish", "cartesia", "inworld"), null),
    )

    /**
     * Candidatos por prefijo conocido, en orden de certeza.
     * Vacío = formato genérico ambiguo entre los seleccionados.
     */
    fun candidates(key: String): List<String> =
        PREFIX_RULES.firstOrNull { key.startsWith(it.prefix) && it.candidates != null }
            ?.candidates ?: emptyList()

    /** Prefijo inequívoco: se puede asignar sin validar ni preguntar. */
    fun certain(key: String): String? =
        PREFIX_RULES.firstOrNull { key.startsWith(it.prefix) && it.certain != null }
            ?.certain

    /** Plataforma FreeLLMAPI por prefijo; "" si ambiguo o desconocido. */
    fun platform(key: String): String =
        PREFIX_RULES.firstOrNull { key.startsWith(it.prefix) && it.platform != null }
            ?.platform ?: ""

    /** Máscara sin revelar: solo últimos 4. */
    fun mask(key: String): String =
        if (key.length <= 4) "••••" else "••••" + key.takeLast(4)

    data class Assignment(val providerId: String, val masked: String, val verified: Boolean)
    data class Pending(val masked: String, val candidateIds: List<String>)

    /**
     * Clasifica sin red: cierta si prefijo inequívoco y está seleccionada;
     * si no, pendiente con candidatos (intersección con seleccionados,
     * o todos los seleccionados si el formato es genérico).
     */
    fun classify(key: String, selected: Collection<String>): Pair<Assignment?, Pending?> {
        val cert = certain(key)
        if (cert != null && cert in selected)
            return Assignment(cert, mask(key), verified = false) to null
        val byPrefix = candidates(key).filter { it in selected }
        val cands = byPrefix.ifEmpty { selected.toList() }
        return null to Pending(mask(key), cands)
    }
}
