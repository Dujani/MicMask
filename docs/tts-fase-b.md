# Texto a voz clonada — Fase B (Pocket TTS en español)

Segunda de las tres fases aprobadas el 2026-12-16. Verificación hecha el
2026-12-16 en fuentes primarias antes de implementar:

## Qué se verificó y qué resultó

**Pocket TTS original (Kyutai) sí clona**, pero no en el paquete Android
disponible:

- Código: `kyutai-labs/pocket-tts` en GitHub, licencia **MIT**. El CLI/Python
  acepta un WAV de referencia (`--voice archivo.wav`) y clona; idiomas
  en/fr/de/pt/it/es/nl; voz española predefinida `lola`.
- Pesos: `kyutai/pocket-tts` en Hugging Face, licencia **CC BY 4.0**, pero
  **gated** (`gated: auto` en la API): para descargarlos hay que tener cuenta
  y aceptar el aviso de uso prohibido (sin suplantación/clonación sin
  consentimiento explícito y legal, sin desinformación, etc.). La app no
  puede descargarlos en silencio ni redistribuirlos; tampoco se meten en el
  repositorio. El repo hermano `kyutai/pocket-tts-without-voice-cloning` no
  está gated, pero trae el codificador de voz a ceros: solo voces predefinidas.
- Paquete Android: `litert-community/pocket-tts` (no gated, CC BY 4.0),
  `pocket_tts_es_int8.litertlm`, **126.033.928 bytes**, SHA-256
  `5100595c1baf614539738dfef90105511fe59c47308ef27ad886c790e247a267`,
  revisión fijada `00c866f2397788f514ab6bbcb931be22afc3b58f`. Su tarjeta dice
  que el paquete contiene el condicionador de texto, el FlowLM de 6 capas,
  la red de flow-matching y el decodificador Mimi, más **embeddings de voz
  precodificados** (`lola` es-ES por defecto y `alba`). No lista ningún
  codificador de audio de referencia ni API para pasar una grabación:
  **solo voces predefinidas, sin clonación nativa en Android** con este paquete.
- Voces: `lola` procede de Mozilla Common Voice en español (CC0) y `alba`
  de Alba MacKenna (CC BY 4.0), según `kyutai/tts-voices`. Atribución de los
  pesos: Kyutai, CC BY 4.0 (se muestra en la app y aquí).
- Runtime: MediaPipe `tasks-audio` **1.4.0** (Google Maven, Apache-2.0),
  tarea `TextToSpeech` con `.litertlm`, salida PCM mono 24 kHz. Su AAR
  declara `minSdk 28`: en Android 8/8.1 el motor se marca no disponible
  (la app sigue instalando desde Android 8 con `overrideLibrary` y Piper/
  sistema funcionan igual).

## Qué quedó implementado (lo viable honesto)

Nuevo proveedor `tts/PocketProvider.kt` en la arquitectura de la fase A:

- Motor «Pocket TTS» en la pantalla Texto a voz clonada, junto a Piper y
  sistema. Voces base `lola` y `alba` (es-ES), mismo paquete descargable
  compartido de 126.033.928 bytes con tamaño y SHA-256 verificados antes de
  usar; nunca en la APK ni en el repo. Estados: sin descargar, descargando
  con %, lista, error, borrado del paquete.
- La app dice tal cual que el paquete Android solo trae voces predefinidas y
  no clona desde una grabación; la clonación sigue haciéndose convirtiendo
  el resultado a la voz clonada activa (RVC importada o huella MeanVC2),
  con el mismo flujo de la fase A: escuchar, exportar WAV/M4A/OGG y enviar
  al micrófono virtual (`sendOrArm`/SoundBoard/Shizuku). Tiempo medido al
  terminar; sin promesas de velocidad ni calidad hasta medir en el RedMagic.
- i18n completo es/en (claves nuevas en chino como el resto), versión
  2.1.4-alpha.13-es.3 (versionCode 208), pruebas unitarias del manifiesto,
  las voces, el registro del proveedor y la puerta de Android 9+.

## Qué no quedó y por qué

- **Clonación nativa Pocket desde grabación en el teléfono:** el paquete
  LiteRT no incluye el codificador de referencia y los pesos completos con
  clonación están gated tras aceptar términos con cuenta de Hugging Face.
  Una vía futura sería descarga guiada: el usuario acepta los términos en su
  navegador, descarga el modelo y lo selecciona en la app; además haría
  falta un runtime Android que ejecute ese codificador (hoy no hay paquete
  oficial). No se simula ni se promete.
- Español mexicano: `lola` es es-ES; no consta una voz es-MX en el paquete.

## Comprobación pendiente en el RedMagic 10 Pro

Instalar la APK de esta fase aparte (firma temporal, no encima de la
oficial), abrir Texto a voz clonada, elegir Pocket TTS, descargar el
paquete (~120 MB), generar una frase con Lola sin conversión y con
conversión a su voz clonada, escuchar, exportar y enviar al micrófono, y
reportar tiempo medido y calidad. Nada de esto está probado en dispositivo.
