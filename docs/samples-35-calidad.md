# No. 35 — Calidad de samples

## Diagnóstico (vídeo Toji)
La distorsión no prueba que el modelo Toji sea malo: la referencia era una
síntesis formante local (no grabación/TTS), convertida con índice 0,30,
protección 0,33 y solape 64 fijos, normalizada a pico 0,95, en tonos hasta
±16 semitonos. La nota anterior medía nivel/recorte/silencios/envolvente y
podía dar 4,5/5 aunque sonara distorsionado. Una página oficial suele partir
de audio real/TTS de calidad y parámetros ajustados en servidor.

## Corrección
- Hablados: mejor TTS español ya instalado (Piper por sexo, Pocket femenina,
  Chatterbox o sistema sin red); sin descargar nada por sorpresa. Cantados y
  último recurso: referencia sintetizada suavizada.
- Normalización RMS -18 dBFS con techo 0,80; salida sin DC, techo 0,89 y
  fundidos de extremo.
- A/B en tono 0 del primer grupo: ajuste del usuario/voz, claridad
  (índice 0,18, protección 0,42) y timbre (0,45/0,25), solape 96 en los tres.
  Se elige por claridad estimada y se reutiliza en los 36.
- Claridad 0..5 honesta (no escucha ni transcribe): envolvente, recorte,
  silencios, discontinuidades y energía 300-3400 Hz. La nota total la pondera.
- Tonos recomendados -8..+8; las 9 opciones -16..+16 se conservan.
- Caché `voice-samples-v2`: los samples distorsionados v1 no se reutilizan;
  eliminar la voz borra v1 y v2.
- Velocidad No. 34: un análisis por referencia (4) + 2 análisis extra de
  calibración; nunca 36 análisis. Cada sample visible al terminar y ETA real.

## Pendiente
Comprobación en RedMagic con Toji/Canserbero: tiempo real, claridad audible
frente a la página oficial y calibración elegida mostrada en Samples.
