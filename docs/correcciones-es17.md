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
