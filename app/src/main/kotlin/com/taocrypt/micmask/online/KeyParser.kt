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
     * Candidatos por prefijo conocido, en orden de certeza.
     * Vacío = formato genérico ambiguo entre los seleccionados.
     */
    fun candidates(key: String): List<String> = when {
        key.startsWith("sk-ant-") -> listOf("claude")
        key.startsWith("AIza") -> listOf("google")
        key.startsWith("sk-proj-") -> listOf("openai")
        key.startsWith("sk_") -> listOf("elevenlabs")
        key.startsWith("sk-") -> listOf("openai", "elevenlabs", "fish", "cartesia", "inworld")
        else -> emptyList()
    }

    /** Prefijo inequívoco: se puede asignar sin validar ni preguntar. */
    fun certain(key: String): String? = when {
        key.startsWith("sk-ant-") -> "claude"
        key.startsWith("AIza") -> "google"
        key.startsWith("sk-proj-") -> "openai"
        else -> null
    }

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
