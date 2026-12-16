# MicMask — fork en español

[中文](README.md) | [English](README.en.md) | Español

Este es un **fork en español** de [Taocrypt/MicMask](https://github.com/Taocrypt/MicMask),
con licencia **GPL-3.0** (ver [LICENSE](LICENSE) y [NOTICE.md](NOTICE.md)).
MicMask convierte tu voz en tiempo real, en el propio teléfono, con modelos
RVC locales, y la envía al micrófono de otras aplicaciones (juegos, llamadas,
chats de voz) mediante Shizuku, sin root y sin subir tu voz a ningún servidor.

## Qué añade esta rama (`fase1-espanol`)

- **Interfaz completa en español**: Ajustes → Idioma → **Español**. Si el
  sistema está en español, se elige solo. Lo que falte en español cae al
  inglés, nunca al chino.
- **Repositorio de voces con filtro por idioma**: el catálogo `models.json`
  acepta los campos opcionales `language`, `country` y `type` por voz
  (retrocompatible con catálogos anteriores), y la app filtra por idioma
  además de buscar por nombre, autor, descripción, país y tipo. Guía para
  publicar tu propio repositorio en
  [docs/repositorio-voces-es.md](docs/repositorio-voces-es.md), con un
  ejemplo válido en
  [docs/ejemplo-repositorio-voces/models.json](docs/ejemplo-repositorio-voces/models.json).
- **Importación ZIP validada**: un ZIP con `.pth` + `.index`, con `.onnx` de
  RVC o un paquete de voz de MicMask se valida antes de instalar (rutas
  inseguras tipo zip-slip rechazadas, límites de entradas y de tamaño,
  errores claros en español). Nada de lo que trae el ZIP se ejecuta.
- **Preset RedMagic 10 Pro**: en AI → Avanzado → Calidad y voz, un botón deja
  RMVPE + índice 0.30 + protección de consonantes 0.33 + monitorización
  (usa auriculares), en tiempo real y en conversión de archivo.
- **Actualizaciones desde este fork**: el comprobador apunta a
  `Dujani/MicMask`, no al proyecto original, para que una actualización del
  original no borre el español. Hasta que este fork publique su primera
  versión, la comprobación dirá que no hay versiones publicadas.

## Lo que no incluye

- **Ningún modelo de voz.** Las voces se descargan de repositorios de
  modelos o se importan desde tus archivos (ZIP, `.pth` + `.index`, `.onnx`).
  Publica o comparte solo voces que hayas creado o para las que tengas permiso.
- El repositorio oficial de modelos base (HuBERT/RMVPE/FCPE) sigue siendo el
  del proyecto original; este fork no lo sustituye.

## Compilar

Requiere JDK 17 y el Android SDK (compileSdk 37, NDK 28.2.13676358):

```bash
./gradlew :app:assembleDebug
```

La APK es solo `arm64-v8a`. Sin secretos de firma, la CI firma con una clave
de depuración temporal: esa APK no puede instalarse encima de la versión
oficial firmada por el proyecto original.

## Créditos

Proyecto original: [Taocrypt/MicMask](https://github.com/Taocrypt/MicMask)
(GPL-3.0). Este fork solo añade la capa en español descrita arriba; el motor
de conversión, la inyección por Shizuku y el resto de funciones son del
proyecto original y de sus dependencias, citadas en [NOTICE.md](NOTICE.md).

## Hablar en tiempo real por Shizuku

Es el núcleo de MicMask y esta rama no lo cambia: con Shizuku iniciado y
autorizado, la voz convertida se inyecta en el micrófono de la aplicación que
esté grabando (juegos como COD Mobile, WhatsApp, Discord, llamadas), sin root.
Sin Shizuku queda el modo normal por altavoz. La comprobación real de cada
juego/app depende del teléfono y de la app destino: hay que probarla en el
dispositivo, con auriculares para evitar eco.

## Formatos de audio

- **Entrada** (conversión de archivo, extracción de voz): WAV, MP3, M4A, AAC,
  FLAC y OGG, decodificados con el sistema.
- **Exportación**: WAV sin pérdida, M4A (AAC 128 kbps) y **OGG/Opus 64 kbps**
  (Android 10 o superior, codificador del sistema, sin librerías de terceros).
- **FLAC no se exporta todavía**: Android no ofrece un muxer FLAC en
  `MediaMuxer`, así que no se puede empaquetar de forma fiable solo con el
  sistema. Queda para una fase 2 si se revisa un codificador con licencia
  compatible. Para máxima calidad ya está WAV sin pérdida.

## Qué ya trae el proyecto original

- **RVC en tiempo real**: HuBERT + RMVPE/FCPE + índice de recuperación
  (FAISS), inferencia ONNX local, aceleración NPU en Snapdragon (QNN) y
  vocoder NEON.
- **MeanVC2 zero-shot**: extrae la huella de una grabación corta (unos
  5–10 s) y convierte en tiempo real sin entrenar un modelo. El extractor es
  una descarga aparte grande.
- **Texto a voz GPT-SoVITS**: incluido, pero su frontend es chino/japonés;
  leer texto en español con la voz clonada necesita una fase 2 (por ejemplo,
  TTS en español del sistema + conversión con RVC/MeanVC2).
- **Entrenar un modelo RVC propio** no se hace en el teléfono: se entrena
  fuera y se importa el ZIP (`.pth` + `.index`), o se usa MeanVC2 zero-shot.
- Efectos (FxChain), paquetes de sonidos (SoundBoard), Alkove Focus,
  ventana flotante y modo normal sin Shizuku.
