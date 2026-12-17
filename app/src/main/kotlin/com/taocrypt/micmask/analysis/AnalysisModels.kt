package com.taocrypt.micmask.analysis

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.translate.TranslateEngine
import java.io.File
import java.security.MessageDigest

/**
 * Motores de análisis descargables uno por uno (fase 17), en el orden pedido:
 * Whisper, ECAPA-TDNN, WeSpeaker ResNet y pyannote (solo viables en
 * Android con licencia clara; MMS LID, XLS-R y emotion2vec no tienen ONNX
 * oficial viable y NO se agregan). Fuente oficial fijada, tamaño real y
 * SHA-256 verificados en vivo el 2026-12-17; si ya está descargado por
 * otra parte de la app se detecta y se enlaza sin re-descargar ni duplicar.
 * Además: modelos locales agregados por el usuario (archivo o ZIP ONNX).
 */
object AnalysisModels {

    enum class Id { WHISPER, ECAPA, RESNET, PYANNOTE, MMS_LID, XLS_R, EMOTION2VEC }

    data class Model(
        val id: Id,
        val name: String,
        val purposeKey: String,
        val fileName: String,
        val sizeBytes: Long,
        val sha256: String,
        val url: String,
        /** null = viable; si no, causa honesta de no disponible. */
        val unavailableKey: String? = null,
    )

    val MODELS: List<Model> = listOf(
        Model(Id.WHISPER, "Whisper", "Idioma y transcripción de la voz",
            "", TranslateEngine.whisperBytes, "",
            "https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models"),
        Model(Id.ECAPA, "ECAPA-TDNN", "Timbre de la voz (embedding de hablante)",
            "voxceleb_ECAPA512_LM.onnx", 24_861_931L,
            "d71b85d9b48058ef68004f04f1b78acebefb9dfcf542e19b976a12a5ad1f10b0",
            "https://huggingface.co/Wespeaker/wespeaker-ecapa-tdnn512-LM/resolve/a2f3dcb1c8702caccc7a55ceb57f5e8d1842112b/voxceleb_ECAPA512_LM.onnx"),
        Model(Id.RESNET, "WeSpeaker ResNet", "Timbre de la voz (embedding de hablante)",
            "wespeaker_en_voxceleb_resnet34_LM.onnx", 26_530_589L,
            "ce2c5db3fb2c438f1d58de35577c951bc27ea0d41ef74968de4a480a1a59e39b",
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/wespeaker_en_voxceleb_resnet34_LM.onnx"),
        Model(Id.PYANNOTE, "pyannote", "Segmentos de voz y solapamiento de hablantes",
            "pyannote-segmentation-3-0.onnx", 5_992_913L,
            "220ad67ca923bef2fa91f2390c786097bf305bceb5e261d4af67b38e938e1079",
            "https://huggingface.co/csukuangfj/sherpa-onnx-pyannote-segmentation-3-0/resolve/9403a6902bb58e3d5ae8c7e77c3422de279db2e0/model.onnx"),
    )

    fun model(id: Id): Model = MODELS.first { it.id == id }

    private fun ownFile(ctx: Context, m: Model): File = File(AnalysisPack.dir(ctx), m.fileName)

    private fun sha256(f: File): String {
        val d = MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered(1 shl 16).use { ins ->
            val buf = ByteArray(1 shl 16)
            while (true) { val n = ins.read(buf); if (n < 0) break; d.update(buf, 0, n) }
        }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Archivo usable del modelo: primero la copia propia; si no, cualquier
     * archivo ya descargado por otra parte de la app con mismo nombre,
     * tamaño y SHA-256 (enlazado en sitio, sin copiar ni re-descargar).
     */
    fun file(ctx: Context, m: Model): File? {
        if (m.unavailableKey != null || m.fileName.isBlank()) return null
        val own = ownFile(ctx, m)
        if (own.isFile && own.length() == m.sizeBytes) return own
        val found = ctx.filesDir.walkTopDown().maxDepth(4)
            .firstOrNull { it.isFile && it.name == m.fileName && it.length() == m.sizeBytes }
            ?: return null
        return if (runCatching { sha256(found) }.getOrNull() == m.sha256) {
            L.i("Análisis: ${m.name} ya estaba descargado en ${found.parentFile?.name}, se enlaza sin duplicar")
            found
        } else null
    }

    fun installed(ctx: Context, m: Model): Boolean = when (m.id) {
        Id.WHISPER -> TranslateEngine.whisperInstalled(ctx)
        else -> file(ctx, m) != null
    }

    /** Descarga solo si falta; si ya está (propio o enlazado) no baja nada. */
    fun download(ctx: Context, m: Model, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        check(m.unavailableKey == null) { m.unavailableKey ?: "" }
        if (installed(ctx, m)) { onProgress(1f); return }
        if (m.id == Id.WHISPER) {
            TranslateEngine.downloadWhisper(ctx, onProgress, isCancelled); return
        }
        AnalysisPack.dir(ctx).mkdirs()
        ModelRepo.downloadDirect(listOf(m.url), ownFile(ctx, m), m.sha256, m.sizeBytes, onProgress)
        check(installed(ctx, m)) { "descarga incompleta de ${m.name}" }
    }

    /** Elimina la copia propia; Whisper es compartido con traducción y la
     *  interfaz pide confirmación clara antes de borrarlo (fase 18). */
    fun delete(ctx: Context, m: Model): Boolean {
        if (m.id == Id.WHISPER) return TranslateEngine.deleteWhisper(ctx)
        com.taocrypt.micmask.repo.ModelRepo.deleteWithPartial(ownFile(ctx, m))
        return !isOwnCopy(ctx, m)
    }

    fun isOwnCopy(ctx: Context, m: Model): Boolean =
        m.fileName.isNotBlank() && ownFile(ctx, m).isFile
}

/** Modelos de análisis/clonación agregados localmente por el usuario. */
object LocalAnalysisModels {
    enum class Kind { EMBEDDING, SEGMENTATION }
    data class Local(val file: File, val kind: Kind, val dim: Int)

    fun dir(ctx: Context): File = File(AnalysisPack.dir(ctx), "local").apply { mkdirs() }

    /** Inspecciona un ONNX con ONNX Runtime: tipo por forma de entrada/salida. */
    fun inspect(f: File): Local? = runCatching {
        val env = ai.onnxruntime.OrtEnvironment.getEnvironment()
        val sess = env.createSession(f.absolutePath, ai.onnxruntime.OrtSession.SessionOptions())
        sess.use {
            val inp = sess.inputInfo.values.first().info as ai.onnxruntime.TensorInfo
            val out = sess.outputInfo.values.first().info as ai.onnxruntime.TensorInfo
            val shape = inp.shape
            when {
                // Embedding de hablante: fbank [N,T,80] -> vector
                shape.size == 3 && shape[2] == 80L ->
                    Local(f, Kind.EMBEDDING, out.shape.lastOrNull()?.toInt() ?: 0)
                // Segmentación tipo pyannote: onda [N,1,muestras] -> clases
                shape.size == 3 && shape[1] == 1L -> Local(f, Kind.SEGMENTATION, 0)
                else -> null
            }
        }
    }.getOrNull()

    fun list(ctx: Context): List<Local> =
        dir(ctx).listFiles()?.filter { it.isFile && it.name.endsWith(".onnx", true) }
            ?.mapNotNull { inspect(it) } ?: emptyList()

    /**
     * Importa un archivo o ZIP elegido: detecta ONNX por cabecera/sesión,
     * valida y guarda solo modelos compatibles. Devuelve nombres guardados;
     * lanza IOException con mensaje en español si no hay ninguno compatible.
     */
    fun import(ctx: Context, uri: android.net.Uri): List<String> {
        val saved = ArrayList<String>()
        val tmpDir = File(dir(ctx), "tmp").apply { mkdirs() }
        try {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw java.io.IOException(com.taocrypt.micmask.tr("No se pudo leer el archivo elegido."))
            val candidates = ArrayList<Pair<String, ByteArray>>()
            if (bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
                java.util.zip.ZipInputStream(bytes.inputStream()).use { zip ->
                    var e = zip.nextEntry
                    while (e != null) {
                        if (!e.isDirectory && e.name.endsWith(".onnx", true) && e.size in 1..(512L shl 20))
                            candidates += File(e.name).name to zip.readBytes()
                        e = zip.nextEntry
                    }
                }
            } else candidates += "modelo-local.onnx" to bytes
            for ((name, data) in candidates) {
                val tmp = File(tmpDir, name); tmp.writeBytes(data)
                val local = inspect(tmp)
                if (local == null) { tmp.delete(); continue }
                var dst = File(dir(ctx), name)
                var i = 1
                while (dst.exists() && dst.length() != data.size.toLong()) dst = File(dir(ctx), "${name.removeSuffix(".onnx")}-$i.onnx").also { i++ }
                if (!dst.exists()) tmp.copyTo(dst)
                tmp.delete(); saved += dst.name
            }
        } finally { tmpDir.deleteRecursively() }
        if (saved.isEmpty()) throw java.io.IOException(com.taocrypt.micmask.tr(
            "Ese archivo no es un modelo ONNX compatible de análisis o clonación de voz (embedding de hablante o segmentación). No se guardó nada."))
        return saved
    }

    fun delete(local: Local): Boolean = local.file.delete()
}

/** Inspección previa de cualquier IA local antes de activarla (fase 17). */
object LocalAiInspect {
    data class Report(
        val format: String, val sizeBytes: Long, val compatPercent: Int,
        val usable: Boolean, val functionKey: String, val detail: String,
    ) {
        fun ramEstimateMb(): Long = (sizeBytes * 2 / (1024 * 1024)).coerceAtLeast(16)
        fun heatKey(): String = when {
            sizeBytes < 50L shl 20 -> "Ligero: no debería alentarlo ni calentarlo de forma notable."
            sizeBytes < 300L shl 20 -> "Medio: puede alentarlo un poco y calentar en análisis largos (estimado)."
            else -> "Pesado: probablemente lo alentará y calentará el teléfono en uso continuo (estimado)."
        }
    }

    fun detectFormat(head: ByteArray, name: String): String = when {
        head.size > 4 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() -> "ZIP"
        head.size > 4 && String(head, 0, 4) == "Rar!" -> "RAR"
        head.size > 6 && head[0] == '7'.code.toByte() && head[1] == 'z'.code.toByte() -> "7z"
        head.size > 2 && head[0] == 0x1f.toByte() && head[1] == 0x8b.toByte() -> "gzip/tar.gz"
        head.size > 4 && String(head, 0, 4) == "GGUF" -> "GGUF"
        head.size > 8 && String(head, 4, 4) == "TFL3" -> "TFLite"
        name.endsWith(".safetensors", true) -> "Safetensors"
        name.endsWith(".onnx", true) -> "ONNX"
        name.endsWith(".pth", true) || name.endsWith(".pt", true) || name.endsWith(".ckpt", true) -> "PyTorch (pickle)"
        name.endsWith(".bin", true) -> "BIN"
        else -> "desconocido"
    }

    /** Compatibilidad honesta por formato: solo ONNX de embedding/segmentación corre en la app. */
    fun report(format: String, sizeBytes: Long, onnxKind: LocalAnalysisModels.Kind?): Report = when {
        format == "ONNX" && onnxKind == LocalAnalysisModels.Kind.EMBEDDING ->
            Report(format, sizeBytes, 100, true, "Timbre de la voz (embedding de hablante)", "ONNX fbank 80")
        format == "ONNX" && onnxKind == LocalAnalysisModels.Kind.SEGMENTATION ->
            Report(format, sizeBytes, 100, true, "Segmentos de voz y solapamiento de hablantes", "ONNX onda")
        format == "ONNX" ->
            Report(format, sizeBytes, 40, false, "Sin función conocida en la app",
                "ONNX válido pero su entrada no es embedding ni segmentación")
        format == "ZIP" ->
            Report(format, sizeBytes, 60, false, "Paquete: se busca ONNX compatible dentro",
                "Si trae .pth+.index de RVC, impórtalo como voz en Descargar voces/Importar ZIP")
        format == "PyTorch (pickle)" ->
            Report(format, sizeBytes, 20, false, "Modelo RVC posible vía importador de voces",
                "Nunca se ejecuta pickle; conversión solo con procedimiento seguro conocido")
        format == "Safetensors" || format == "GGUF" || format == "TFLite" || format == "BIN" ->
            Report(format, sizeBytes, 10, false, "Sin motor en la app para este formato",
                "Necesita conversión a ONNX compatible fuera del teléfono o servidor")
        format == "RAR" || format == "7z" || format == "gzip/tar.gz" ->
            Report(format, sizeBytes, 30, false, "Comprimido no descomprimible en la app",
                "Descomprímelo y agrega el ONNX, o usa ZIP")
        else -> Report(format, sizeBytes, 0, false, "Formato no reconocido", "Cabecera no identificada")
    }
}
