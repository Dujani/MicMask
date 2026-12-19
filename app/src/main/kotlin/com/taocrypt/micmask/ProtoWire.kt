package com.taocrypt.micmask

import java.io.OutputStream

/**
 * No. 49 (B25): único lector/escritor protobuf (varint + campos) para los
 * reescritores ONNX. Antes: PhaseLock y QnnHubert con fields() idénticos
 * salvo el respaldo (mmap frente a ByteArray) y el mensaje de error,
 * MtkHubert con su varint con estado, ModelCheck con la variante acotada
 * que devuelve null al truncar, y wv() copiado en PhaseLock/QnnHubert/
 * QnnVocoder. Una divergencia aquí corrompe el modelo reescrito en silencio.
 *
 * Semántica conservada: sin límite de desplazamiento en [varint] (los
 * reescritores ya lanzaban por índice fuera de rango con datos corruptos),
 * [varintOrNull] con la guarda exacta de ModelCheck (p >= to o sh > 63
 * antes de leer), y el error de wire inválido lo sigue lanzando cada
 * llamante con su mensaje.
 *
 * link/MicYouWire no se fusiona: es el protocolo de enlace propio, con su
 * búfer con ensure() y lectura acotada a la trama; no es protobuf ONNX.
 */
object ProtoWire {
    class Field(val num: Int, val wire: Int, val start: Int, val end: Int, val vStart: Int, val vEnd: Int)

    /** Varint sin acotar desde [p0]; devuelve valor y posición siguiente. */
    fun varint(get: (Int) -> Byte, p0: Int): Pair<Long, Int> {
        var p = p0; var r = 0L; var sh = 0
        while (true) {
            val x = get(p++).toInt() and 0xff
            r = r or ((x and 0x7f).toLong() shl sh)
            if (x < 0x80) break
            sh += 7
        }
        return r to p
    }

    /** Varint acotado a [p0, to): null si se sale o el desplazamiento pasa de 63. */
    fun varintOrNull(get: (Int) -> Byte, p0: Int, to: Int): Pair<Long, Int>? {
        var p = p0; var r = 0L; var sh = 0
        while (true) {
            if (p >= to || sh > 63) return null
            val x = get(p++).toInt() and 0xff
            r = r or ((x and 0x7f).toLong() shl sh)
            if (x < 0x80) return r to p
            sh += 7
        }
    }

    /** Campos de [from, to); [badWire] lanza el error propio de cada llamante. */
    fun fields(get: (Int) -> Byte, from: Int, to: Int, badWire: (Int) -> Nothing): List<Field> {
        val out = ArrayList<Field>(); var p = from
        while (p < to) {
            val s = p; val (tag, p1) = varint(get, p); p = p1
            val num = (tag ushr 3).toInt(); val w = (tag and 7).toInt()
            when (w) {
                0 -> { val (_, p2) = varint(get, p); out += Field(num, w, s, p2, p, p2); p = p2 }
                1 -> { out += Field(num, w, s, p + 8, p, p + 8); p += 8 }
                5 -> { out += Field(num, w, s, p + 4, p, p + 4); p += 4 }
                2 -> { val (len, p2) = varint(get, p); val e = p2 + len.toInt(); out += Field(num, w, s, e, p2, e); p = e }
                else -> badWire(w)
            }
        }
        return out
    }

    /** Escribe [v] como varint (antes wv() en tres reescritores). */
    fun writeVarint(o: OutputStream, v: Long) {
        var x = v
        while (x and 0x7fL.inv() != 0L) { o.write(((x and 0x7f) or 0x80).toInt()); x = x ushr 7 }
        o.write(x.toInt())
    }
}
