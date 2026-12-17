# Fase 16 (es.16/221): análisis de voz, catálogo, descargas reanudables y aviso upstream

## 1. Extraer timbre: análisis de voz

Paquete descargable opcional, botón «Descargar paquete de análisis» en
Extraer timbre y en el catálogo de Modelos, con progreso real y estado
Descargado sin re-descargar:

- **Whisper reutilizado**: el mismo paquete ya fijado en traducción
  (160.609.290 bytes, `files/translate`), no se duplica.
- **CAM++**: `3dspeaker_speech_campplus_sv_en_voxceleb_16k.onnx` de la
  release oficial `speaker-recongition-models` de k2-fsa/sherpa-onnx,
  29.596.979 bytes, SHA-256
  `98daf9bcf1c8abf3db374fec4c27a5eda7c58705bb3f180d057b085a72a88bb5`
  (verificado descargándolo el 2026-12-17). La copia de Hugging Face
  difiere en 1 byte y otro SHA, así que no se usa como espejo: solo GitHub.
  Apache-2.0.

Análisis en el teléfono sobre la voz recién extraída: idioma y
transcripción (Whisper), timbre (embedding CAM++ de 192 dimensiones),
tono F0 (autocorrelación, mediana y rango), ritmo (sílabas/s aprox. y
pausas) y **acento probable top-3 con confianza**.

Acento honesto: no hay un modelo de acento fiable y abierto que fijar con
SHA-256 en el paquete, así que es una heurística (idioma de Whisper +
rasgos léxicos regionales de la transcripción + ritmo/entonación como
desempate suave) y la interfaz lo dice: «probable, no es una certeza».
La persona puede corregir la variante tocándola; su corrección es la que
se guarda en el perfil.

Perfil: nombre + consentimiento obligatorios, guardar, activar como
referencia de similitud A/B (coseno contra el análisis actual, en %),
exportar ZIP (`perfil.json` + `embedding.txt` + `LEEME.txt`) vía selector
del sistema. Activar un perfil no sustituye a la voz MeanVC2 guardada:
el embedding CAM++ no es una voz MeanVC2.

## 2. Catálogo de modelos (pantalla GPT-SoVITS)

Todos los paquetes descargables con estado real Descargado/No descargado,
peso y botón Descargar solo si falta: GPT-SoVITS, Whisper, paquete de
análisis, HuBERT/RMVPE, MeanVC2, Piper (por paquete de voz), Pocket,
Chatterbox y Opus-MT es→en / en→es. Descarga dentro de la app con
progreso real; lo ya descargado no se vuelve a bajar.

## 3. Descargas reanudables

`ModelRepo.receive` (base de casi todas las descargas: modelos base,
voces de repositorio, GPT-SoVITS, MeanVC2, FCPE, Whisper, Opus-MT,
Piper, Pocket, Chatterbox, análisis, paquetes de sonidos) ahora:

- parcial `.part` persistente + `.part.meta` (fuente y segmentos),
- reanuda con `Range: bytes=<ya bajado>-` validando `Content-Range`,
- si el servidor ignora el Range (200), reinicia el segmento sin
  concatenar encima,
- reintentos de red con backoff exponencial (1/2/4/8/16 s),
- progreso que cuenta lo ya bajado.

También reanudables con validación de Content-Range y backoff: el
componente NPU (QNN, por trozos de 4 MB), la APK del actualizador
(cancelar ya no borra el parcial) y la descarga de voces
(HF/voice-models.com).

Diálogo de descarga lenta/interrumpida: botón principal
«Descargar/Reanudar desde el X %» (o «Seguir descargando desde el X %»
si sigue en curso), sin QQ, web ni descarga manual como vía principal.

## 4. Avisos de versión al abrir

- **Upstream Taocrypt/MicMask**: diálogo informativo con versión, fecha
  y cambios, «Ver cambios» (abre su página) y «Más tarde» (cierra por
  esta sesión; vuelve a avisar en la próxima apertura). Nunca se descarga
  ni instala la versión original. La primera vez se registra la release
  actual como base sin avisar.
- **Dujani/MicMask** (existente): botón «Descargar» y progreso 0–100
  real, ahora también contando lo reanudado.

## Límites honestos

- El acento es probable (heurística), nunca certeza; corregible y la
  corrección manda en el perfil.
- La similitud A/B es coseno entre embeddings CAM++; no es una prueba
  forense de identidad.
- F0 y ritmo son estimaciones locales; con ruido o música pueden fallar
  y entonces no se muestra tono inventado.
- GPT-SoVITS sigue dependiendo del manifiesto del repositorio
  configurado (su peso en el catálogo es el del manifiesto o lo ya
  descargado).
- Sin verificar en el RedMagic: descarga del paquete, análisis real,
  reanudación tras corte y diálogos quedan pendientes de comprobación
  en el dispositivo.
