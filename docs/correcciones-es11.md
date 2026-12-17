# Correcciones es.11 (capturas reales de Dujani, 2026-12-16)

Sobre la fase 10 (NUBE). Versión 2.1.4-alpha.13-es.11 / versionCode 216.

1. **Botón flotante**: el botón morado circular pasa a ser el mismo icono del
   encabezado — micrófono verde neón dentro de contorno hexagonal carmesí, sin
   fondo (`HexMicView`). En vivo brilla con halo verde; en silencio el
   micrófono se tiñe carmesí. También el botón flotante de envío y el centro
   del QR de Transmitir usan el mismo icono.
2. **Modelos base de un toque**: el diálogo «Faltan los modelos base» ya no
   tiene «Entendido» ni manda a la web: arriba está **Descargar**, que lleva
   dentro de la app al apartado «Modelos base» (Cambiar voz › IA) y descarga
   automáticamente HuBERT (123.262.434 bytes) y RMVPE (98.579.742 bytes;
   total 221.842.176) desde el repositorio comunitario Taocrypt/MicMask
   (CNB por partes, espejo ModelScope), con tamaño y SHA-256 fijados y
   progreso real en %. La importación manual queda como opción secundaria.
3. **Importación más rápida con progreso real**: lectura con búferes de 1 MiB,
   porcentaje 0-100 por bytes reales leídos (validación + extracción) y
   contador que avanza por entrada leída, sin quedarse en 0/10. Se mantiene
   toda la validación: rutas inseguras rechazadas antes de guardar, límites
   de entradas/tamaño, detección por cabecera y comprobación ONNX.
4. **Todo en español**: nombres visibles del paquete de sonidos (Risa,
   Aplausos, Vítores, Abucheos, Guau, Ding, Fracaso, Chiste malo, Cuervo)
   sin renombrar archivos ni romper paquetes; manual completo traducido
   (`docs/manual.es.md`, 940 líneas) servido dentro de la app con idioma
   español, sin sustituirlo por el manual chino de red.
5. **Presets por nombre de paquete**: cada preset se guarda por el paquete
   exacto (ej. `com.whatsapp`), válido para cualquier juego, app o red
   social. Selector de aplicaciones instaladas (nombre visible + paquete,
   con buscador), campo manual validado y atajos COD Mobile
   (`com.activision.callofduty.shooter`), WhatsApp (`com.whatsapp`), Discord
   (`com.discord`) y Telegram (`org.telegram.messenger`) que rellenan su
   paquete real. Los presets antiguos sin etiqueta se siguen leyendo.

Comprobación en el RedMagic: botón flotante hexagonal carmesí/verde;
diálogo de modelos base con Descargar arriba y descarga automática con %;
importar un ZIP viendo % y contador avanzar; sonidos y manual en español;
preset guardado eligiendo WhatsApp en el selector (queda `com.whatsapp`).
