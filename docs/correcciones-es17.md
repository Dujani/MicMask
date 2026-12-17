# Correcciones es.17

1. **Acento probable**: botón a todo ancho con solo el acento más cercano
   (nombre de país y %); al tocarlo se despliegan todos los acentos
   probables ordenados por cercanía. El análisis combina idioma y
   transcripción de Whisper (léxico regional contado, voseo/vosotros,
   diminutivos) con prosodia medida (ritmo, pausas, rango tonal). Sigue
   siendo heurística probable, sin modelo de acento fiable: nunca certeza.
2. **Importando modelos**: las voces descargadas llegan como `file://` y su
   tamaño no se leía, dejando el progreso en 0 %. Ahora el tamaño se lee del
   archivo; lectura 0-80 % por bytes reales y conversión/instalación 80-99 %
   por tarea, hasta 100 al terminar.
3. **Descargar voces (+)**: botón + entre el buscador y Buscar para agregar
   enlaces de repositorios de Hugging Face, voice-models.com o ZIP directo.
   Las fuentes se guardan en el teléfono, sus voces se anexan a la lista y
   se pueden quitar. Nada se descarga hasta tocar una voz y aceptar el
   aviso de derechos de terceros.

## Motores de análisis uno por uno (arriba del Codificador de hablante)
Solo modelos viables en Android con licencia clara, en orden: Whisper
(reutilizado de traducción, detectado sin re-descargar), ECAPA-TDNN
(WeSpeaker, CC-BY-4.0, 24.861.931 bytes), WeSpeaker ResNet34-LM
(sherpa-onnx, 26.530.589 bytes) y pyannote segmentation-3.0 (MIT,
5.992.913 bytes), cada uno Descargar/Descargado/Eliminar con fuente
oficial fijada y SHA-256. Si un modelo ya está descargado por otra parte
de la app se detecta por nombre+tamaño+hash y se enlaza sin duplicar.
MMS LID, wav2vec2 XLS-R y emotion2vec no tienen ONNX oficial viable en
Android (y XLS-R no trae clasificador de acento): no se agregan.
«Agregar modelo localmente» importa archivo o ZIP ONNX compatible
(embedding de hablante fbank 80 o segmentación), lo valida con ONNX
Runtime y lo usa en la fusión; si no es compatible, error en español.
Al analizar se usan simultáneamente todos los motores descargados y
locales compatibles; se muestran los motores usados. Sin título ni
descripción de análisis ni resultado detallado: queda el botón
«Analizar voz extraída» y el desplegable «Acento probable».
