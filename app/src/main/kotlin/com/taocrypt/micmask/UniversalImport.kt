package com.taocrypt.micmask

/**
 * Importador universal honesto (fase 6). Detección por cabecera, nunca solo
 * por extensión: la extensión es una pista y si la cabecera dice otra cosa,
 * manda la cabecera. Puro JVM para poder probarlo.
 *
 * Seguridad: un pickle (.pt/.ckpt/.bin legado) es código ejecutable; aquí
 * solo se inspecciona la cabecera de forma acotada y NUNCA se ejecuta. La
 * única conversión de pickle es el .pth RVC conocido, que ya hace
 * PthConvert extrayendo tensores con límites, sin ejecutar nada.
 * Lo incompatible se rechaza en español y el original se preserva intacto:
 * la app no lo copia, no lo borra y no lo modifica.
 */
object UniversalImport {

    enum class Format { ZIP, PTH_RVC, FAISS_INDEX, ONNX, SAFETENSORS, GGUF, PICKLE, UNKNOWN }

    enum class Verdict {
        /** ZIP de voz: flujo principal, se descomprime y procesa dentro. */
        ZIP_PACKAGE,
        /** .pth RVC: conversión válida conocida (PthConvert). */
        CONVERT_PTH,
        /** .index FAISS: conversión válida conocida (IndexConvert). */
        CONVERT_INDEX,
        /** .onnx: entra solo si pasa la comprobación de compatibilidad real. */
        CHECK_ONNX,
        /** Detectado pero sin conversión válida en Android: se rechaza. */
        INCOMPATIBLE,
        UNKNOWN,
    }

    data class Detection(
        val format: Format,
        val verdict: Verdict,
        /** Arquitectura/motor detectado, texto técnico corto (no traducido). */
        val architecture: String,
        val sizeBytes: Long,
        /** Memoria estimada para cargarlo/convertirlo, bytes. Estimación declarada. */
        val memoryBytes: Long,
        /** Clave i18n (zh) del motivo/compatibilidad para mostrar al usuario. */
        val reasonKey: String,
        /** La extensión no coincide con la cabecera. */
        val extensionMismatch: Boolean,
    )

    private fun startsWith(head: ByteArray, vararg bytes: Int): Boolean =
        head.size >= bytes.size && bytes.indices.all { head[it].toInt() and 0xFF == bytes[it] }

    private fun ascii(head: ByteArray, s: String): Boolean =
        head.size >= s.length && s.indices.all { head[it] == s[it].code.toByte() }

    /** FAISS escribe su tipo como 4 caracteres: IwFl, IxF2, IxMp, INPx, IxNf… */
    private fun isFaiss(head: ByteArray): Boolean {
        if (head.size < 4) return false
        val t = String(head, 0, 4, Charsets.US_ASCII)
        return t in setOf("IwFl", "IxF2", "IxMp", "INPx", "IxNf", "IwFd", "IxFD", "IxFP", "IxFI", "IxFL", "IxFS", "IxRQ", "IxIT", "IxLQ")
    }

    /** safetensors: u64 LE con la longitud del JSON de cabecera, que empieza por '{'. */
    private fun safetensorsHeaderLen(head: ByteArray, sizeBytes: Long): Long? {
        if (head.size < 9) return null
        var len = 0L
        for (i in 7 downTo 0) len = (len shl 8) or (head[i].toLong() and 0xFF)
        if (len < 2 || len > 100_000_000L) return null
        if (sizeBytes in 1 until len + 8) return null
        return if (head[8] == '{'.code.toByte()) len else null
    }

    /** ONNX es protobuf sin magia: campo 1 varint (ir_version) o campo 7/8 mensaje. Heurística acotada. */
    private fun looksOnnx(head: ByteArray): Boolean {
        if (head.size < 4) return false
        val b0 = head[0].toInt() and 0xFF
        // 0x08 = campo 1 varint (ir_version, típico 6..10); 0x3a = campo 7 mensaje (graph)
        return (b0 == 0x08 && (head[1].toInt() and 0xFF) in 1..20) || b0 == 0x3A
    }

    fun detect(name: String, head: ByteArray, sizeBytes: Long): Detection {
        val ext = name.substringAfterLast('.', "").lowercase()
        fun mem(factor: Double) = (sizeBytes.coerceAtLeast(0) * factor).toLong()
        fun d(f: Format, v: Verdict, arch: String, memBytes: Long, reason: String, exts: Set<String>) =
            Detection(f, v, arch, sizeBytes, memBytes, reason, ext.isNotEmpty() && ext !in exts)

        return when {
            ZipImport.looksLikeZip(head) -> {
                // Un .pth/.pt moderno también es un ZIP (contenedor PyTorch con data.pkl).
                // Sin listar entradas aquí no se puede distinguir: si la extensión dice
                // pth/pt/ckpt se trata como contenedor PyTorch y lo valida PthConvert.
                if (ext in setOf("pth", "pt", "ckpt"))
                    d(Format.PTH_RVC, Verdict.CONVERT_PTH, "PyTorch (RVC .pth)", mem(2.5),
                        "检测为 RVC .pth 容器，将用已知流程转换；不会执行其中的代码。", setOf("pth", "pt", "ckpt"))
                else
                    d(Format.ZIP, Verdict.ZIP_PACKAGE, "ZIP", mem(1.2),
                        "ZIP de voz: se descomprime, se detecta el contenido y se importa lo compatible.", setOf("zip"))
            }
            ascii(head, "GGUF") ->
                d(Format.GGUF, Verdict.INCOMPATIBLE, "GGUF", mem(1.1),
                    "Es un modelo GGUF (normalmente de lenguaje): no es un modelo de voz y MicMask no puede convertirlo. El original queda intacto.", setOf("gguf"))
            safetensorsHeaderLen(head, sizeBytes) != null ->
                d(Format.SAFETENSORS, Verdict.INCOMPATIBLE, "safetensors", mem(1.5),
                    "Es safetensors: no hay conversión válida a RVC/MeanVC2 en el teléfono. Importa el ZIP de voz o el .pth RVC. El original queda intacto.", setOf("safetensors"))
            isFaiss(head) ->
                d(Format.FAISS_INDEX, Verdict.CONVERT_INDEX, "FAISS", mem(1.2),
                    "Índice FAISS de RVC: se convierte con el límite de memoria del teléfono.", setOf("index"))
            startsWith(head, 0x80) && head.size > 1 && (head[1].toInt() and 0xFF) in 2..5 ->
                // Pickle legado: código ejecutable. Solo inspección, jamás ejecución.
                if (ext == "pth")
                    d(Format.PTH_RVC, Verdict.CONVERT_PTH, "PyTorch legado (RVC .pth)", mem(2.5),
                        "检测为旧版 RVC .pth，将只提取张量转换；不会执行其中的代码。", setOf("pth"))
                else
                    d(Format.PICKLE, Verdict.INCOMPATIBLE, "pickle", mem(2.0),
                        "Es un pickle ejecutable sin arquitectura de voz conocida: por seguridad no se ejecuta ni se convierte. El original queda intacto.", setOf("pt", "ckpt", "bin", "pkl"))
            looksOnnx(head) || ext == "onnx" ->
                d(Format.ONNX, Verdict.CHECK_ONNX, "ONNX", mem(1.8),
                    "ONNX: solo se importa si pasa la comprobación real de compatibilidad RVC/MeanVC2.", setOf("onnx"))
            ext == "index" ->
                d(Format.UNKNOWN, Verdict.INCOMPATIBLE, "?", mem(1.0),
                    "La cabecera no es un índice FAISS válido: no se importa. El original queda intacto.", setOf("index"))
            ext in setOf("safetensors", "gguf", "ckpt", "pt", "bin") ->
                d(Format.UNKNOWN, Verdict.INCOMPATIBLE, "?", mem(1.0),
                    "La cabecera no coincide con un formato de voz conocido: no se importa. El original queda intacto.", setOf(ext))
            else ->
                d(Format.UNKNOWN, Verdict.UNKNOWN, "?", mem(1.0),
                    "No se reconoce el formato por su cabecera. El flujo principal es el ZIP de voz.", setOf(ext))
        }
    }

    /** ¿Puede pasar al importador real (que vuelve a validar)? */
    fun importable(v: Verdict): Boolean =
        v == Verdict.ZIP_PACKAGE || v == Verdict.CONVERT_PTH || v == Verdict.CONVERT_INDEX || v == Verdict.CHECK_ONNX

    // ---- Catálogo local de modelos/dependencias: descarga de un toque
    // por los flujos existentes (SHA-256 verificado). No. 49 (B42): los
    // pesos ya no se copian aquí a mano (clonaban las especificaciones de
    // cada proveedor y podían desincronizarse, p. ej. Piper omitía su
    // .json); se derivan de la única fuente de cada paquete, la misma
    // que usa el catálogo de modelos del ViewModel. ----
    data class CatalogEntry(
        val nameKey: String, val engine: String, val sizeBytes: Long,
        /** Ruta interna: "tts2" (Piper/Pocket/Chatterbox) o "mv2" (MeanVC2). */
        val route: String,
    )

    val CATALOG = listOf(
        CatalogEntry("Piper 西班牙语女声 Sharvard", "Piper + RVC/MeanVC2",
            com.taocrypt.micmask.tts.PiperProvider.catalog()
                .first { it.id == "es_ES-sharvard-medium-f" }.downloadBytes, "tts2"),
        CatalogEntry("Piper 西班牙语男声 Davefx", "Piper + RVC/MeanVC2",
            com.taocrypt.micmask.tts.PiperProvider.catalog()
                .first { it.id == "es_ES-davefx-medium" }.downloadBytes, "tts2"),
        CatalogEntry("Pocket TTS 西班牙语包", "Pocket + RVC/MeanVC2",
            com.taocrypt.micmask.tts.PocketProvider.PACK_SIZE, "tts2"),
        CatalogEntry("Chatterbox 西班牙语质量包", "Chatterbox ONNX q4 + RVC/MeanVC2",
            com.taocrypt.micmask.tts.ChatterboxProvider.PACK_BYTES, "tts2"),
        CatalogEntry("MeanVC2 实时套装", "MeanVC2",
            Mv2Import.STREAM.sumOf { it.size }, "mv2"),
        CatalogEntry("MeanVC2 说话人编码器", "MeanVC2",
            Mv2Import.SPEAKER.size, "mv2extract"),
    )
}
