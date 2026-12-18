# No. 36 — Samples como voice-models

## Auditoría cadena app vs servidor (vídeos Toji)
| Etapa | voice-models (servidor) | MicMask hasta No. 35 | No. 36 |
|---|---|---|---|
| Modelo | .pth propio de Toji | `atri_net_g_t1024_q8.onnx` GENÉRICO de archivo (otra voz) | sintetizador stream propio de la voz activa (`engineLocate`) |
| Índice FAISS | .index propio | `index_mobile.bin` genérico | índice propio `<voz>_stream_index.bin` si existe; si no, índice 0 |
| Fuente | audio limpio | TTS instalado o síntesis (No. 35) | igual que No. 35 |
| Tasas | 16k→40k modelo | 16k→40k genérico | referencia 16k→48k, salida 48k del modelo propio, sin remuestreo de salida |
| HuBERT/RMVPE | fp32 servidor | INT8 ONNX | INT8 ONNX (igual que voz en vivo; no fp32) |
| Chunk/overlap | archivo completo | bloques net_g solape 96 | bloques stream, crossfade 50 ms (5 tramas) |
| Cuantización | ninguna | INT8 | modelo propio qdq + vocoder ORT grafo completo (sin NEON fp16/NPU) |
| FX extra | ninguno | ninguno | formante/RMS/phase-lock/denoise apagados, puerta -80 dB |
| Normalización | servidor | RMS -18/techo 0.89 | igual |
| Reproducción | web | MediaPlayer WAV 40k | MediaPlayer WAV 48k |

Causa principal de la robotización: los samples NO se generaban con Toji,
sino con el sintetizador genérico de conversión de archivos y su índice.
La No. 35 mejoró la referencia pero no el modelo: por eso seguía robotizado.

## Corrección
- `VoiceSamples.generate` usa `LiveRvc.offline` con `ModelStore.engineLocate`
  de la voz activa, mismo camino que texto→voz clonada.
- A/B mismo input/settings en tono 0: solo índice/protección; la sonda
  ganadora se reutiliza como ese sample.
- Caché `voice-samples-v3`; v1/v2 robotizadas no se reutilizan y se borran
  al eliminar la voz. Ya no se exige el NET_G genérico en `check()`.
- Velocidad: motor cargado una vez, referencias una vez, tono 0 primero,
  cada sample visible al terminar, ETA real, cancelar conserva y reanuda
  solo faltantes. Honesto: LiveRvc re-analiza por conversión (no hay
  Prepared reutilizable como en No. 34); cada clip es de ~3 s de audio.

## Pendiente
Comprobación en RedMagic con Toji: tono 0 hablado masculino frente a
voice-models, tiempo total de los 36 y si algún tono sigue robotizado.
