package com.taocrypt.micmask.online

/**
 * No. 46 (A44): un solo resolutor de precedencia para Online.
 * Antes convivían proveedor único, equipo Principal/Apoyo y FreeLLMAPI
 * sin declarar quién manda; la precedencia real vivía implícita en onRun.
 * Aquí queda escrita y testeada, y la pantalla la muestra tal cual:
 *  - Reconocimiento (audio): equipo si hay 2+ pasos ejecutables; si no,
 *    el proveedor Principal seleccionado.
 *  - Texto/análisis: FreeLLMAPI si está activo; si no, el Principal.
 *  - Voz: Deepgram Principal → Aura-2; si no, voz local clonada.
 * El Principal del equipo ES el proveedor seleccionado (un mecanismo).
 */
object EffectiveExecutor {
    data class Result(
        val recognition: String,
        val text: String,
        val voice: String,
        val recognitionIsTeam: Boolean,
        val textIsFreeLlm: Boolean,
    )

    fun resolve(
        provider: String,
        team: Map<String, ProviderTeam.Slot>,
        freeLlmOn: Boolean,
        freeLlmModel: String,
        hasKey: (String) -> Boolean,
    ): Result {
        val runnableRec = ProviderTeam.plan(team, hasKey)
            .filter { it.role == ProviderTeam.Role.RECONOCIMIENTO && it.runnable }
        val teamRec = runnableRec.size >= 2
        val recognition = if (teamRec) {
            runnableRec.sortedBy { it.slot.ordinal }
                .joinToString(" + ") { Providers.byId(it.providerId).name }
        } else {
            Providers.byId(provider).name
        }
        val text = if (freeLlmOn) {
            "FreeLLMAPI · " + freeLlmModel.ifBlank { "auto" }
        } else {
            Providers.byId(provider).name
        }
        val voice = if (provider == "deepgram") "Aura-2 (Deepgram)" else "local"
        return Result(recognition, text, voice, teamRec, freeLlmOn)
    }
}
