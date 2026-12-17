package com.taocrypt.micmask.models

/**
 * Catálogo de motores No. 23: Local, Online y NUBE.
 *
 * Solo entran motores con API pública real (Online), paquete Android/ONNX
 * viable con licencia clara (Local) o módulo de servidor instalable uno por
 * uno (NUBE). Lo que no es viable se muestra con su causa honesta en vez de
 * fingir una descarga o una función. Sin servicios sin API pública y sin
 * Hermes (orden expresa de Dujani, 2026-12-17).
 */
object EngineCatalog {

    // ------------------------------------------------------------- Local
    /** Funciones del catálogo local, en orden de pantalla. */
    val LOCAL_FUNCTIONS = listOf(
        "Clonación y conversión de voz",
        "Reconocimiento de voz",
        "Análisis de voz y hablante",
        "Acento, pronunciación y prosodia",
        "Emoción y expresividad",
        "Texto a voz clonada",
    )

    /**
     * Motor local informativo: incluido en la app, parte de un paquete
     * descargable existente o no viable en Android con su causa.
     * [downloaded] null = estado según el paquete indicado en [packageId].
     */
    data class LocalInfo(
        val id: String,
        val name: String,
        val functionKey: String,
        val stateKey: String,
        val noteKey: String,
        val ramMb: Int,
        val compatPercent: Int,
        val processorKey: String,
        val license: String,
    )

    val LOCAL_INFO = listOf(
        LocalInfo("rvc", "RVC", LOCAL_FUNCTIONS[0], "Incluido en la aplicación",
            "Conversión en tiempo real con HuBERT + RMVPE/FCPE; las voces se importan por ZIP.",
            600, 95, "CPU/GPU/NPU", "MIT"),
        LocalInfo("applio", "Applio", LOCAL_FUNCTIONS[0], "No viable en el teléfono",
            "Applio entrena en computadora; sus voces RVC sí se importan por ZIP y se usan con RVC local.",
            0, 0, "—", "MIT"),
        LocalInfo("vosk", "Vosk", LOCAL_FUNCTIONS[1], "Sin paquete verificado para esta aplicación",
            "Hay modelos Android, pero sin paquete fijado y verificado para MicMask; Whisper local cubre el reconocimiento.",
            300, 60, "CPU", "Apache-2.0"),
        LocalInfo("crepe", "CREPE", LOCAL_FUNCTIONS[3], "Sin paquete verificado para esta aplicación",
            "Sin ONNX oficial verificado para Android; el tono se mide con RMVPE/FCPE ya integrados.",
            200, 50, "CPU", "MIT"),
        LocalInfo("wavlm", "WavLM", LOCAL_FUNCTIONS[2], "Incluido en MeanVC2",
            "WavLM-Large + ECAPA-TDNN es el codificador de hablante de MeanVC2 (descargable).",
            800, 85, "CPU/NPU", "MIT / CC BY-SA 3.0"),
        LocalInfo("contentvec", "ContentVec", LOCAL_FUNCTIONS[2],
            "Sin paquete verificado para esta aplicación",
            "Sin paquete ONNX fijado y verificado; HuBERT cumple esa función en RVC.",
            400, 50, "CPU", "MIT"),
        LocalInfo("resemblyzer", "Resemblyzer", LOCAL_FUNCTIONS[2],
            "No viable en el teléfono",
            "Es PyTorch sin ONNX oficial para Android; ECAPA-TDNN y CAM++ cubren el timbre local.",
            0, 0, "—", "Apache-2.0"),
        LocalInfo("accent", "Acento probable", LOCAL_FUNCTIONS[3], "Incluido en la aplicación",
            "Heurística con Whisper + CAM++/ECAPA/WeSpeaker y pyannote descargados; es probable, nunca seguro.",
            300, 90, "CPU", "—"),
        LocalInfo("emotion", "Emoción (emotion2vec)", LOCAL_FUNCTIONS[4],
            "No viable en el teléfono",
            "Sin ONNX oficial viable para Android y con licencia limitada; no se finge detección de emoción local.",
            0, 0, "—", "—"),
    )

    // ------------------------------------------------------------- NUBE
    data class CloudModule(
        val id: String,
        val name: String,
        val functionKey: String,
        val noteKey: String,
        val license: String,
        /** Nombre de módulo Python o binario que el servidor detecta. */
        val detect: String,
    )

    val CLOUD_MODULES = listOf(
        CloudModule("xtts", "XTTS", "Clonación y conversión de voz",
            "Clonación multilingüe en servidor; licencia no comercial de Coqui.", "CPML (no comercial)", "TTS"),
        CloudModule("openvoice", "OpenVoice", "Clonación y conversión de voz",
            "Conversión de timbre en servidor.", "MIT", "openvoice"),
        CloudModule("gpt-sovits", "GPT-SoVITS", "Clonación y conversión de voz",
            "Clonación con poca muestra; orientado a chino/japonés.", "MIT", "gpt_sovits"),
        CloudModule("cosyvoice", "CosyVoice", "Clonación y conversión de voz",
            "Clonación multilingüe en servidor, mejor con GPU.", "Apache-2.0", "cosyvoice"),
        CloudModule("f5-tts", "F5-TTS", "Clonación y conversión de voz",
            "Texto a voz clonada en servidor.", "MIT (código)", "f5_tts"),
        CloudModule("fish-speech", "Fish Speech", "Clonación y conversión de voz",
            "Clonación en servidor; revisar licencia de pesos.", "Apache-2.0 / pesos propios", "fish_speech"),
        CloudModule("spark-tts", "Spark-TTS", "Clonación y conversión de voz",
            "Texto a voz clonada en servidor.", "Apache-2.0", "sparktts"),
        CloudModule("styletts2", "StyleTTS 2", "Texto a voz clonada",
            "Texto a voz expresivo en servidor.", "MIT", "styletts2"),
        CloudModule("melotts", "MeloTTS", "Texto a voz clonada",
            "Texto a voz rápido en servidor.", "MIT", "melo"),
        CloudModule("seed-vc", "Seed-VC", "Clonación y conversión de voz",
            "Experimental solo en servidor; repositorio archivado, no estable.", "GPL-3.0", "seed_vc"),
        CloudModule("speechbrain", "SpeechBrain", "Análisis de voz y hablante",
            "Reconocimiento, hablante y análisis en servidor.", "Apache-2.0", "speechbrain"),
        CloudModule("nemo", "NVIDIA NeMo / Riva", "Reconocimiento de voz",
            "Reconocimiento y análisis con GPU NVIDIA.", "Apache-2.0 / Riva propio", "nemo"),
        CloudModule("praat", "Praat", "Acento, pronunciación y prosodia",
            "Análisis acústico y prosodia en servidor.", "GPL-3.0", "parselmouth"),
        CloudModule("opensmile", "openSMILE", "Emoción y expresividad",
            "Rasgos acústicos y emoción en servidor.", "openSMILE (investigación)", "opensmile"),
        CloudModule("librosa", "librosa", "Análisis de voz y hablante",
            "Análisis de audio en servidor.", "ISC", "librosa"),
        CloudModule("whisperx", "WhisperX", "Reconocimiento de voz",
            "Transcripción con tiempos por palabra en servidor.", "BSD-2-Clause", "whisperx"),
        CloudModule("mfa", "Montreal Forced Aligner", "Acento, pronunciación y prosodia",
            "Alineación fonética en servidor.", "MIT", "montreal_forced_aligner"),
        CloudModule("world", "WORLD", "Análisis de voz y hablante",
            "Vocoder y análisis de tono en servidor.", "BSD-3-Clause", "pyworld"),
        CloudModule("hifigan", "HiFi-GAN", "Texto a voz clonada",
            "Vocoder en servidor.", "MIT", "hifigan"),
        CloudModule("bigvgan", "BigVGAN", "Texto a voz clonada",
            "Vocoder en servidor, mejor con GPU.", "MIT", "bigvgan"),
        CloudModule("vocos", "Vocos", "Texto a voz clonada",
            "Vocoder rápido en servidor.", "MIT", "vocos"),
    )
}
