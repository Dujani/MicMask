# Texto a voz clonada — Fase A (Piper / sistema + conversión)

Primera de las tres fases aprobadas el 2026-12-16:

1. **Fase A (esta):** voz base en español con Piper (descargable) o TTS del
   sistema → conversión a la voz clonada activa (RVC importada o huella
   MeanVC2) con los motores que ya trae MicMask.
2. Fase B: Pocket TTS en español, clonación nativa.
3. Fase C: Chatterbox es-mx, modo calidad.

La arquitectura es de proveedores enchufables (`tts/TtsProvider.kt`): cada
motor ofrece idiomas, voces, paquete descargable con tamaño/SHA-256/licencia,
síntesis a audio, cancelación y progreso. Pocket y Chatterbox se añadirán
como proveedores nuevos sin rehacer la pantalla; para ellos
`clonesDirectly = true` y la conversión RVC/MeanVC2 pasará a ser opcional.

## Motor elegido y por qué

**Piper vía sherpa-onnx 1.13.8**, AAR oficial *static-link*
(`sherpa-onnx-static-link-onnxruntime-1.13.8.aar`, 38.691.998 bytes,
SHA-256 `b22c3fc1…435471`). Se eligió la variante static-link porque la
normal trae su propio `libonnxruntime.so` y chocaría con el ONNX Runtime
1.29 que ya usa la app; la static-link enlaza ORT dentro de
`libsherpa-onnx-jni.so`. El AAR no se guarda en el repositorio: la tarea
Gradle `downloadSherpaAar` lo baja de la release oficial de
k2-fsa/sherpa-onnx y verifica tamaño y SHA-256 antes de compilar.

- Tamaño añadido a la APK (arm64-v8a, comprimido): `libsherpa-onnx-jni.so`
  24.169.352 bytes → 8.985.687 comprimidos, más `classes.jar` ~222 KB.
  **Total ≈ 9,2 MB.**
- Licencias: sherpa-onnx Apache-2.0, ONNX Runtime MIT, espeak-ng
  GPL-3.0-or-later enlazado en el binario (compatible con MicMask GPL-3.0).
  Se fija la línea 1.13.x porque la 2.x retiró espeak-ng y Piper en español
  necesitaría un lexicon que no existe publicado para español.

**Supertonic 3 descartado en esta fase:** ~398 MB de pesos ONNX (6× una voz
Piper), pesos bajo BigScience OpenRAIL-M (restricciones de uso que deben
viajar con cada copia; no encaja con relicenciar bajo GPL) y proyecto
archivado en 2026 sin mantenimiento. Solo tendría sentido como descarga
experimental opcional, no como motor de la fase.

## Voces en español (descargables, no van en la APK ni en el repo)

Fuente: Hugging Face `rhasspy/piper-voices`, revisión fijada
`614fc090ceb399b07c52e6c9e4c8cc6523a44b9f`. Cada archivo se descarga con
tamaño y SHA-256 fijados en `tts/PiperProvider.kt` y se verifica antes de
usarse (descarga a `.part`, verificación y renombrado, como el resto de
modelos de la app).

| Voz | Sexo | Descarga | Licencia verificada en su MODEL_CARD |
|---|---|---|---|
| `es_ES-sharvard-medium` (hablante 1) | Femenina | 76.753.841 + 6.160 bytes | Dataset Sharvard CC BY 3.0, base hifi_tts_92 CC BY 4.0 |
| `es_ES-davefx-medium` | Masculina | 63.221.984 + 6.175 bytes | Dataset CC0, base rdh CC0 |
| `es_ES-sharvard-medium` (hablante 0) | Masculina | (mismo paquete) | CC BY 3.0 + CC BY 4.0 |

Más el paquete compartido de fonemización `espeak-ng-data.zip`
(9.037.020 bytes, SHA-256 `bc4525ea…baee39`, GPL-3.0) de la release
`tts-models` de sherpa-onnx; se descomprime una vez y el zip se borra.
Primera descarga total: ~86 MB (Sharvard) o ~72 MB (Davefx).

Atribución Sharvard (CC BY): dataset «Sharvard» de la Universidad de
Edimburgo (https://datashare.ed.ac.uk/handle/10283/574, CC BY 3.0) y base
hifi_tts_92 / Hi-Fi TTS (CC BY 4.0). Davefx: dataset de
OHF-Voice/voice-datasets (CC0) y base rdh (CC0).

### Por qué es-ES y no es-MX, y por qué no los paquetes de sherpa

- Hoy no hay una voz mexicana con licencia limpia en el catálogo oficial:
  `es_MX-claude-high` (Apache-2.0) no documenta su voz base de ajuste, y
  `es_MX-ald-medium` tiene derechos del hablante dudosos. `es_AR-daniela-high`
  y las `es_ES-mls_*` arrastran bases no comerciales (Lessac / Ryan
  CC BY-NC-SA). Se dice tal cual en la app: español de España.
- Los paquetes `vits-piper-es_ES-*` de sherpa-onnx traen copias **viejas**
  de davefx/sharvard ajustadas desde Lessac (licencia de investigación no
  comercial, según su MODEL_CARD). No se usan; los modelos se bajan de
  Hugging Face en su versión actual con base limpia (rdh / hifi_tts_92) y
  el `tokens.txt` se genera desde el `phoneme_id_map` del JSON de la voz.
  De sherpa solo se toman el runtime y el espeak-ng-data genérico.

## Respaldo sin descarga: TTS del sistema

`tts/SystemTtsProvider.kt` usa `android.speech.tts.TextToSpeech`: español
primero y demás idiomas/vozes instalados en el teléfono, con selector.
Algunas voces del sistema necesitan conexión (se marca en la etiqueta).
La calidad y entonación dependen de esa voz.

## Flujo

Pantalla «Texto a voz clonada» (en Más, encima de la de GPT-SoVITS, que no
se toca):

1. Motor (Piper / sistema) y voz base, con estado de descarga real:
   sin descargar (tamaño y licencia), descargando con %, lista, borrado del
   paquete desde la app.
2. Caja de texto con normalización española (`tts/SpanishText.kt`):
   abreviaturas (Sr., Dra., etc.…), números en palabras, decimales con
   coma, porcentajes, moneda, horas («3:30» → «tres y media»), ordinales y
   troceo por frases respetando la puntuación.
3. Conversión opcional a la voz clonada **activa** (la seleccionada en la
   pestaña de voz: modelo RVC importado o huella MeanVC2) reutilizando
   `LiveRvc.offline`, el mismo camino que la grabación rápida, con índice
   0.30 / protección 0.33 por defecto (ajustes AI actuales). Sin voz elegida
   o con la conversión en vivo activa, error claro en español y no se genera.
4. Resultado: escuchar, enviar al micrófono virtual por el camino real de
   SoundBoard/Shizuku (`sendFileToMic`, igual que la botonera y que el
   resultado GPT-SoVITS) y exportar WAV/M4A/OGG con el exportador existente
   a Música/MicMask.

No es tiempo real: tarda unos segundos por frase según el teléfono. La app
muestra el tiempo medido al terminar; la cifra real en el RedMagic 10 Pro
queda pendiente de la comprobación en dispositivo.

## Límites conocidos

- Acento es-ES en Piper; la entonación viene de la voz base y la conversión
  cambia el timbre, no la forma de hablar.
- Borrar Sharvard femenina/masculina borra el paquete compartido de ambas.
  El espeak-ng-data compartido se queda al borrar una voz (~17 MB extraídos).
- La síntesis Piper crea una instancia por generación (carga del modelo
  incluida en el tiempo medido); si en el RedMagic se nota lenta, se puede
  cachear la instancia en una fase siguiente.
