# Texto a voz clonada — Fase C (Chatterbox, modo calidad)

Tercera de las tres fases aprobadas el 2026-12-16. Verificación hecha el
2026-12-16 en fuentes primarias (Resemble AI en GitHub/Hugging Face y las
tarjetas de los paquetes) antes de implementar:

## Qué se verificó y qué resultó

**No hay paquete Android del ajuste fino es-mx-latam.** El repositorio
oficial `ResembleAI/Chatterbox-Multilingual-es-mx-latam` (MIT, no gated)
solo trae pesos PyTorch/safetensors: `t3_es_mx_latam.safetensors`
(2.143.990.280 bytes) y `s3gen_v3.safetensors` (1.056.381.804 bytes),
sin ONNX ni GGUF. Ejecutarlo en Android exigiría portar el modelo entero.

**GGUF es más ligero pero sin runtime Kotlin.** El paquete
`BricksDisplay/Chatterbox-Multilingual-TTS-GGUF` (MIT) en q4_k_m suma
496.257.344 bytes exactos (`chatterbox-mtl-q4_k_m.gguf` 304.406.976 +
`codec-q4_k_m.gguf` 191.850.368, revisión
`fe6b7d973a511d869b2a11ccd1d06d3d2483f0b3`). Su tarjeta dice que necesita
codec.cpp (desde 2026-10-21) o un llama.cpp con su parche de tokenizador,
y que en móvil se carga vía **llama.rn (React Native)**. MicMask es Kotlin/
Compose: no hay librería reutilizable; integrarlo sería compilar
llama.cpp+codec.cpp nativos dentro de la app, otra fase entera.

**ONNX q4 sí corre con lo que la app ya trae.** MicMask ya incluye ONNX
Runtime Android (motor RVC). El paquete
`ipsilondev/chatterbox-multilingual-ONNX-q4` (MIT; cuantización q4 de la
exportación `onnx-community/chatterbox-multilingual-ONNX` del modelo
multilingüe V2 de Resemble AI, revisión fijada
`aa4a29a4535badd08b38d55e17112a2bce9a84f0`) trae un archivo por grafo, sin
datos externos:

| Archivo | Bytes |
|---|---:|
| `onnx/speech_encoder.onnx` | 180.077.492 |
| `onnx/embed_tokens.onnx` | 68.420.479 |
| `onnx/language_model.onnx` | 353.810.438 |
| `onnx/conditional_decoder.onnx` | 225.572.798 |
| `tokenizer.json` | 71.798 |
| `default_voice.wav` | 714.320 |
| **Total** | **828.667.325** |

Cada archivo se descarga con tamaño y SHA-256 fijados (los de la API de
Hugging Face) y se verifica antes de usarse; nada va en la APK ni en el
repo. La tarjeta ONNX documenta el flujo completo: codificador de voz de
referencia a 24 kHz, tokenizador con etiqueta `[es]`, `embed_tokens` con
`position_ids` y exageración 0,5, modelo de lenguaje autorregresivo con
KV-cache (30 capas, 16 cabezas, dim 64), penalización de repetición 1,2 y
decodificador condicional con los embeddings del hablante. Salida mono
24 kHz. La salida ONNX **no** lleva la marca de agua Perth del paquete
Python de Resemble AI.

**Licencia y estado:** MIT en código y pesos. Resemble AI retiró
Chatterbox como investigación en agosto de 2026: el código queda como
archivo sin mantenimiento ni soporte.

**Memoria/velocidad:** sin inventar. Son ~829 MB de pesos q4 y un modelo
de 0,5B autorregresivo más decodificador de flujo: en el teléfono será
pesado y por frases preparadas, no tiempo real. Tiempo, memoria y
calidad en español se medirán en el RedMagic; la tarjeta de la exportación
V3 (no usada aquí por pesar ~1,56 GB con solo el LM en q4) reporta para
el V2 en español peores cifras que el V3, así que la calidad real de este
paquete V2 q4 queda por comprobar en dispositivo antes de recomendarlo
sobre Piper/Pocket.

## Qué quedó implementado

Nuevo proveedor `tts/ChatterboxProvider.kt` en la arquitectura existente:

- Motor «Chatterbox (modo calidad)» en Texto a voz clonada, junto a
  Piper, Pocket y sistema. Una voz base en español genérico (no es-MX
  dedicado, y así se dice en la app).
- Descarga de un toque: los seis archivos en secuencia con progreso
  ponderado por bytes, cancelable entre archivos, verificación tamaño +
  SHA-256 por archivo antes de usar; estados sin descargar / descargando
  % / lista / error / borrado, reutilizando la pantalla y el servicio de
  descarga existentes.
- Síntesis real en el teléfono con ONNX Runtime: condición desde la voz
  por defecto del paquete, tokenizador BPE propio leyendo
  `tokenizer.json` (minúsculas + NFKD + `[es]`, plantilla con
  EXAGGERATION/BOS/EOS/START_SPEECH), bucle KV-cache con argmax y
  penalización de repetición 1,2, decodificador condicional y recorte de
  las últimas 960 muestras. Sesiones abiertas por etapas para no tener
  los cuatro grafos residentes a la vez más de lo necesario.
- La clonación a la voz del usuario sigue haciéndose convirtiendo el
  resultado a la voz clonada activa (RVC importada o huella MeanVC2),
  con el mismo flujo: escuchar, exportar WAV/M4A/OGG y enviar al
  micrófono virtual (`sendOrArm`/SoundBoard/Shizuku). Tiempo medido al
  terminar; sin promesas de velocidad ni calidad.
- i18n completo es/en (3 claves nuevas), versión
  2.1.4-alpha.13-es.4 (versionCode 209), pruebas unitarias del
  manifiesto fijado, texto preparado, `position_ids`, penalización de
  repetición, BPE y tope de tokens.

## Qué no quedó y por qué

- **es-MX dedicado:** sin paquete Android (solo safetensors ~3,2 GB).
  Si aparece una exportación ONNX/GGUF del ajuste es-mx-latam, se cambia
  el manifiesto fijado y la etiqueta.
- **Clonación directa Chatterbox desde una grabación del usuario:** el
  grafo lo permite (codificador de referencia), pero la arquitectura de
  proveedores actual no pasa una grabación de referencia; hoy la
  referencia es la voz por defecto y la clonación la hace RVC/MeanVC2.
  Queda como mejora posible con selector de referencia.
- **GGUF 496 MB:** descartado en esta fase por runtime (codec.cpp/
  llama.rn, sin librería Kotlin), no por peso.

## Comprobación pendiente en el RedMagic 10 Pro

Instalar la APK de esta fase aparte (firma temporal, no encima de la
oficial), abrir Texto a voz clonada, elegir Chatterbox, descargar el
paquete (~829 MB, mejor con Wi-Fi), generar una frase corta en español
sin conversión y con conversión a su voz clonada, escuchar, exportar y
enviar al micrófono, y reportar tiempo medido, memoria/temperatura y
calidad frente a Piper/Pocket con la misma frase. Nada de esto está
probado en dispositivo.
