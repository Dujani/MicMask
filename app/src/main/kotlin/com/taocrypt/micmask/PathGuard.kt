package com.taocrypt.micmask

import java.io.File

/**
 * No. 49 (B39): única guarda anti zip-slip por ruta canónica. Antes estaba
 * copiada en PiperProvider.extractEspeak (lanza), BackupCodec.unpack
 * (lanza BadBackup) y BackupManager.restore (salta la entrada); cada
 * llamante conserva su reacción, la comprobación es una sola.
 *
 * Semántica conservada: el hijo debe quedar estrictamente dentro de la
 * base (hijo == base no pasa, hace falta el separador tras la base), con
 * rutas canónicas en ambos lados (resuelve ".." y enlaces).
 *
 * El resto de extractores ZIP no usa esta guarda a propósito y no se toca:
 * ZipImport valida por nombre base con límites de tamaño, SoundBoard por
 * nombre base + safe(), PthConvert por lista blanca de nombres exactos de
 * assets propios y LocalAnalysisModels por nombre base .onnx. Fusionar esas
 * políticas cambiaría qué paquetes se aceptan.
 */
object PathGuard {
    fun inside(base: File, child: File): Boolean =
        child.canonicalPath.startsWith(base.canonicalPath + File.separator)
}
