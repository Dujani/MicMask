package com.taocrypt.micmask.repo

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.ModelStore
import java.io.File

/**
 * Modelos base RVC (HuBERT + RMVPE) descargables de un toque dentro de la app
 * (corrección Dujani 2026-12-16: nada de mandar a la web ni importación manual
 * como flujo principal).
 *
 * Fuente: repositorio comunitario Taocrypt/MicMask (el mismo que la app
 * reconoce como仓库 oficial en [OfficialRepo]), manifiesto models.json
 * verificado el 2026-12-16. Tamaño y SHA-256 fijados aquí: si lo descargado
 * no cuadra, se rechaza. Espejos: CNB por partes LFS y ModelScope entero.
 */
object BaseModels {

    data class Pinned(
        val name: String, val size: Long, val sha256: String,
        val sources: List<List<String>>,
    )

    private const val CNB = "https://cnb.build"
    private const val MS = "https://www.modelscope.ai/models/Taocrypt/MicMask/resolve/master/base"

    val FILES: List<Pinned> = listOf(
        Pinned(
            "hubert_dyn8.onnx", 123262434L,
            "a2e68d92b6f172c5bbffcae0c957c21e2edfd638f91bd1833ecdd6c176f65cd0",
            listOf(
                listOf(
                    "$CNB/taocrypt/MicMask/-/lfs/88b24f987d2e17bc4579af0aaf0b20b13cde697553be79b1f97bdc42bc42fe43?name=base__hubert_dyn8.onnx.p00",
                    "$CNB/taocrypt/MicMask/-/lfs/1443234cd445970c2ee8f0dcebbf7e457133882f9272a811f220bd5e0cc59645?name=base__hubert_dyn8.onnx.p01",
                    "$CNB/taocrypt/MicMask/-/lfs/0e6d82789b3c3de6d197a2301c2f4d0d0e3ac8fcc952efcb94347e0603f03129?name=base__hubert_dyn8.onnx.p02",
                    "$CNB/taocrypt/MicMask/-/lfs/be1df4ffc5067e1452e748c1fe5618d1b2daecb263a968bb5ad9332f7fb9dd53?name=base__hubert_dyn8.onnx.p03",
                    "$CNB/taocrypt/MicMask/-/lfs/171f903003a9ef7653e461e3856d9a7fff4798a10bf6b3b7c22fdfb5d8d49c75?name=base__hubert_dyn8.onnx.p04",
                    "$CNB/taocrypt/MicMask/-/lfs/cbb90755b687e848fe8b1f22f75a89a0f9f764f1cbede2a0f153402a6ab988de?name=base__hubert_dyn8.onnx.p05",
                    "$CNB/taocrypt/MicMask/-/lfs/a5aff004c1eed75c8dfc51e115e7fe1bfe5cf85a5f69ccb87a911d96e19a5588?name=base__hubert_dyn8.onnx.p06",
                    "$CNB/taocrypt/MicMask/-/lfs/bfbd25149af35731c9461fbc92d8c79a9fb91f566a107e51400777b4b0f5cccc?name=base__hubert_dyn8.onnx.p07",
                ),
                listOf("$MS/hubert_dyn8.onnx"),
            ),
        ),
        Pinned(
            "rmvpe_q8.onnx", 98579742L,
            "ef3d4ffedb4da891b5535c055211d39918fd45839159191e7588c847bbb84129",
            listOf(
                listOf(
                    "$CNB/taocrypt/MicMask/-/lfs/8b65c8b06f536213eccd58108ae64ef19953b7ffb86ef0705f585fa0ac9f6424?name=base__rmvpe_q8.onnx.p00",
                    "$CNB/taocrypt/MicMask/-/lfs/a3317e919cd36b3b7a392054e32ed900bf38aded6a5c43f307160c88f02e6305?name=base__rmvpe_q8.onnx.p01",
                    "$CNB/taocrypt/MicMask/-/lfs/23688b6a15eed0528383d73fb75c468fc62a4f2276fb73a99c0abc14de84bb94?name=base__rmvpe_q8.onnx.p02",
                    "$CNB/taocrypt/MicMask/-/lfs/4e69873a04075487b9eda721e23e94468eea67c150eb574d46b6a5a7840d2d4a?name=base__rmvpe_q8.onnx.p03",
                    "$CNB/taocrypt/MicMask/-/lfs/935dc312abf98d76977d7c3293354cf4839b57fb132bd45c0a531224a4ab40d1?name=base__rmvpe_q8.onnx.p04",
                    "$CNB/taocrypt/MicMask/-/lfs/fe43342d7bc9eadd05d3470f897079a31f8ffbe5d1178467a28d60fa6ea15ef7?name=base__rmvpe_q8.onnx.p05",
                ),
                listOf("$MS/rmvpe_q8.onnx"),
            ),
        ),
    )

    val totalSize: Long get() = FILES.sumOf { it.size }

    /** Archivos que faltan o no cuadran en tamaño con lo fijado. */
    fun missing(ctx: Context): List<Pinned> = FILES.filter { f ->
        val cur = ModelStore.locate(ctx, f.name)
        cur == null || cur.length() != f.size
    }

    /**
     * Descarga solo lo que falta, con progreso real 0..1 sobre el total fijado
     * (lo ya presente cuenta como hecho). Verificación tamaño + SHA-256 por
     * archivo vía [ModelRepo.downloadPinned]; si un espejo falla prueba el otro.
     */
    fun download(ctx: Context, progress: (Float, String) -> Unit) {
        val dir = ModelStore.internalDir(ctx).also { it.mkdirs() }
        var done = 0L
        for (f in FILES) {
            val dst = File(dir, f.name)
            val cur = ModelStore.locate(ctx, f.name)
            if (cur != null && cur.length() == f.size) {
                done += f.size; progress(done.toFloat() / totalSize, f.name); continue
            }
            ModelRepo.downloadPinned(f.sources, dst, f.sha256, f.size) { frac ->
                progress(((done + (frac * f.size).toLong()).toFloat() / totalSize).coerceAtMost(1f), f.name)
            }
            done += dst.length()
            ModelStore.dropExternal(ctx, f.name, "modelos base")
            L.i("Modelos base: ${f.name} ${dst.length()} bytes verificado")
        }
        progress(1f, "")
    }
}
