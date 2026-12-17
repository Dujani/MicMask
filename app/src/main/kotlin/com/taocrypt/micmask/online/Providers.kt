package com.taocrypt.micmask.online

/**
 * Catálogo Online No. 23: proveedores con API pública real. Cada tarjeta
 * muestra solo las funciones que su API ofrece de verdad, su gratuito/cuota
 * y precio orientativo (verificados en páginas públicas el 2026-12-17;
 * pueden cambiar), y prueba de conexión sin enviar audio cuando el
 * proveedor tiene un GET seguro. Lo no verificado se dice tal cual.
 * Sin servicios sin API pública y sin Hermes.
 */
object Providers {

    data class Provider(
        val id: String,
        val name: String,
        val functionKey: String,
        val freeKey: String,
        val priceKey: String,
        /** GET seguro para probar la clave (null = no hay verificado). */
        val testUrl: String?,
        /** Cabecera de autenticación: nombre to prefijo del valor. */
        val authHeader: String,
        val authPrefix: String,
        val extraHeaders: Map<String, String> = emptyMap(),
        /** true si la frase ya se procesa en la app con este proveedor. */
        val phraseReady: Boolean = false,
        val noteKey: String = "",
    )

    val ALL: List<Provider> = listOf(
        Provider("elevenlabs", "ElevenLabs", "Clonación, conversión y texto a voz",
            "Gratuito: unos 10.000 créditos al mes.",
            "Después: aprox. 0,04–0,08 USD por 1.000 caracteres según modelo.",
            "https://api.elevenlabs.io/v1/user", "xi-api-key", ""),
        Provider("fish", "Fish Audio", "Clonación y texto a voz",
            "Cuota gratuita de API no verificada; consúltala en tu cuenta.",
            "Después: aprox. 15 USD por millón de bytes UTF-8 en modelos principales.",
            "https://api.fish.audio/apikey/self", "Authorization", "Bearer "),
        Provider("cartesia", "Cartesia", "Clonación y texto a voz en tiempo real",
            "Gratuito: unos 20.000 créditos al mes (uso no comercial).",
            "Después: planes desde 5 USD/mes; aprox. 1 crédito por carácter.",
            "https://api.cartesia.ai/voices", "X-API-Key", "",
            mapOf("Cartesia-Version" to "2024-06-10")),
        Provider("azure", "Microsoft Azure Speech",
            "Reconocimiento, texto a voz y pronunciación",
            "Gratuito F0: 5 horas de reconocimiento y 0,5 millones de caracteres al mes.",
            "Después: reconocimiento aprox. 1 USD/hora; voz neural aprox. 16 USD por millón de caracteres.",
            null, "Ocp-Apim-Subscription-Key", "",
            noteKey = "Necesita además la región de tu recurso de Azure; la prueba de conexión se hará con esa región."),
        Provider("google", "Google Cloud Speech",
            "Reconocimiento y texto a voz",
            "Gratuito: 60 minutos de reconocimiento y 1–4 millones de caracteres al mes según voz.",
            "Después: reconocimiento desde 0,016 USD/min; voz 4–30 USD por millón de caracteres.",
            "https://texttospeech.googleapis.com/v1/voices", "x-goog-api-key", "",
            noteKey = "Necesita proyecto de Google Cloud con facturación activada para pasar del gratuito."),
        Provider("resemble", "Resemble AI", "Clonación y texto a voz",
            "Cuota gratuita no verificada; hoy su foco público es detección de deepfake.",
            "Precio: consulta el vigente en tu cuenta.",
            "https://app.resemble.ai/api/v2/voices?page=1&page_size=1",
            "Authorization", "Bearer ",
            noteKey = "La vigencia de su API generativa no está verificada; confirma en tu consola."),
        Provider("playht", "PlayHT", "Clonación y texto a voz",
            "Gratuito reportado de 12.500 caracteres al mes, no verificado hoy.",
            "Precio: consulta el vigente en tu cuenta.",
            "https://api.play.ht/api/v2/voices", "Authorization", "Bearer ",
            noteKey = "Necesita además tu X-USER-ID y su estado actual no está verificado."),
        Provider("hume", "Hume AI", "Emoción y expresividad",
            "Gratuito reportado no verificado hoy.",
            "Precio: consulta el vigente en tu cuenta.",
            null, "X-Hume-Api-Key", "",
            noteKey = "Sin GET seguro verificado para probar la clave sin gasto."),
        Provider(OnlineEngine.DEEPGRAM, "Deepgram", "Reconocimiento y voz Aura-2",
            "Crédito inicial de 200 USD para cuentas nuevas.",
            "Después: reconocimiento 0,0043 USD/min; Aura-2 0,030 USD por 1.000 caracteres.",
            "https://api.deepgram.com/v1/projects", "Authorization", "Token ",
            phraseReady = true),
        Provider(OnlineEngine.OPENAI, "OpenAI", "Reconocimiento y traducción de texto",
            "Sin plan gratuito de audio.",
            "Reconocimiento 0,0045 USD/min; traducción gpt-4o-mini 0,15/0,60 USD por millón de tokens.",
            "https://api.openai.com/v1/models", "Authorization", "Bearer ",
            phraseReady = true),
        Provider("assemblyai", "AssemblyAI", "Reconocimiento y análisis de transcripción",
            "Crédito inicial de 50 USD sin tarjeta.",
            "Después: aprox. 0,15–0,21 USD/hora según modelo.",
            "https://api.assemblyai.com/v2/transcript?limit=1", "Authorization", ""),
        Provider("speechmatics", "Speechmatics", "Reconocimiento de voz",
            "Crédito inicial de 100 USD sin tarjeta.",
            "Después: aprox. 0,16–0,50 USD/hora según modelo y modo.",
            "https://eu1.asr.api.speechmatics.com/v2/jobs?limit=1",
            "Authorization", "Bearer "),
        Provider("gladia", "Gladia", "Reconocimiento y análisis de audio",
            "Crédito inicial reportado de 50 EUR.",
            "Después: desde aprox. 0,16 EUR/hora por lotes; 0,68 EUR/hora en tiempo real.",
            "https://api.gladia.io/v2/pre-recorded?limit=1", "x-gladia-key", ""),
        Provider("amazon", "Amazon Transcribe / Polly",
            "Reconocimiento (Transcribe) y texto a voz (Polly)",
            "Cuentas nuevas: hasta 200 USD en créditos AWS según condiciones.",
            "Después: Transcribe desde 0,006 USD/min; Polly 4–30 USD por millón de caracteres.",
            null, "Authorization", "",
            noteKey = "Usa firma AWS SigV4 con Access Key, Secret y región: no es una sola clave."),
        Provider("speechace", "Speechace", "Pronunciación y fluidez (incluye español)",
            "Prueba gratuita en sus planes; cuota no publicada.",
            "Desde aprox. 40 USD/mes por 5.000 solicitudes.",
            null, "key", "",
            noteKey = "Sin GET seguro verificado: su clave va como parámetro y validar consumiría una evaluación."),
        Provider("behavioral", "Behavioral Signals", "Emoción y análisis conductual de voz",
            "30 minutos gratuitos para cuentas nuevas.",
            "Después: análisis aprox. 0,10 USD/min por lotes y 0,15 USD/min en tiempo real.",
            null, "X-Auth-Token", "",
            noteKey = "Sin GET general verificado para probar la clave sin procesar audio."),
        Provider("inworld", "Inworld AI", "Clonación instantánea y texto a voz",
            "Plan On-Demand 0 USD/mes; uso incluido reportado no verificado como cuota permanente.",
            "Después: aprox. 15–20 USD por millón de caracteres según modelo.",
            "https://api.inworld.ai/voices/v1/voices", "Authorization", "Basic "),
        Provider("claude", "Anthropic Claude", "Análisis auxiliar de texto (Sonnet, Opus, Haiku)",
            "Sin plan gratuito de API; créditos desde aprox. 5 USD.",
            "Por tokens según modelo; consulta el precio vigente. Se detiene y pregunta antes de pagar.",
            "https://api.anthropic.com/v1/models", "x-api-key", "",
            mapOf("anthropic-version" to "2023-06-01"), phraseReady = true,
            noteKey = "Claude analiza la transcripción y recomienda ajustes; por sí solo no reconoce, clona ni convierte voz."),
    )

    fun byId(id: String): Provider = ALL.firstOrNull { it.id == id } ?: ALL.first()

    /** Modelos Claude seleccionables (análisis auxiliar). */
    val CLAUDE_MODELS = listOf(
        "claude-sonnet-4-5" to "Claude Sonnet",
        "claude-opus-4-1" to "Claude Opus",
        "claude-haiku-4-5" to "Claude Haiku",
    )
}
