# Audio universal local (es.15)

En **Extraer timbre → Elegir audio o vídeo** y en **Cambiar voz de archivo** se puede
elegir cualquier archivo local con voz, incluido vídeo. Todo se procesa en el teléfono;
no se sube audio a ningún servidor.

- Selector: `audio/*` y `video/*`, más contenedores que Android a veces marca genéricos
  (MKV, OGG/Opus, AMR).
- Decodificación con `MediaExtractor`/`MediaCodec` por descriptor de archivo (un vídeo
  grande no se carga entero en memoria) a PCM mono 16 kHz. Salida PCM16, float u 8 bits
  según el códec.
- Formatos según códec real del dispositivo: WAV, MP3, M4A/AAC, FLAC, OGG Vorbis/Opus,
  AMR/AWB y pista de audio de MP4/MKV/WebM/MOV/3GP. WMA, AC-3 o ALAC solo si el
  teléfono trae ese códec; si no, error claro en español con la alternativa de convertir
  a MP3/M4A/WAV/OGG. No se promete un códec que Android no decodifique.
- Varias pistas de audio (p. ej. vídeo con dos idiomas): diálogo para elegir pista,
  con códec, idioma si viene, canales y frecuencia.
- Extraer timbre escanea hasta 180 s y recorta el mejor tramo limpio de 5–30 s
  (premia voz presente y nivel útil, penaliza silencio y saturación); el codificador
  de hablante usa como máximo sus 20 s. Voz efectiva mínima: 3 s.
- Cambiar voz de archivo e importar a historial comparten el mismo lector, con su
  límite de duración ya existente para conversión completa.
