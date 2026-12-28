# No. 60 — Base oficial alpha.16 y alpha.17 integrada

Merge de upstream v2.1.4-alpha.17 (09f3a61, incluye alpha.16 e43202b)
sobre fase59 8ef560b. es.60/vc265.

1. Importar agudos: Importar modelo acepta lavasr_v2.fp16.onnx,
   lavasr_v2.int8.onnx y novasr.onnx sueltos, varios o en ZIP, solo
   oficiales verificados; importados no pide descargarlos.
2. Escucha reubicada: Escucha en tiempo real y volumen bajo Grabacion
   compatible, solo cambia de sitio.
3. Denoise: segmentos por longitud real, voz/canto sostenidos no se
   aprenden como ruido, zumbidos constantes si se suprimen, espectro
   mas rapido mismo resultado.
4. FCPE/NPU: FCPE Snapdragon reutiliza calculo, vocoder NPU en pausa se
   libera al cambiar/detener, Dimensity valida salida completa.
5. Estabilidad alpha.16: reinicio inmediato, deteccion de grabacion,
   indice por similitud, resultados viejos no pisan eleccion, escucha
   de prueba silencia al instante.
6. Parametros sin cuelgue alpha.17: recargas encoladas, tono espera
   cambio anterior; volumen escucha final al soltar; aviso de escucha
   como informacion normal.
7. NPU Dimensity: atasco pasa a CPU sin tragar palabras, reintenta NPU
   siguiente sesion; vocoder reintenta tras actualizar, elige NEON o
   inferencia completa, menor latencia, autodiagnostico con boton Auto.
8. ByteDance modulo 6: carga compatible sin duplicar ShadowHook;
   inyeccion dentro del proceso exige reinstalar modulo y reiniciar,
   modo permisos del sistema intacto.
9. Muro agradecimientos: lista guardada diaria o ultima local con fecha
   si el servidor no responde, sin datos privados.
10. Fork conservado: espanol, OTROS unico, sin Futurista, disenios,
    samples por voz, descarga directa GitHub, deteccion original.
    El aviso de version no oficial del upstream reconoce el certificado
    de Dujani como firma valida de este fork.
