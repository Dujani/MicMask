# No. 57 — Descargas rápidas

## Causa (captura de Dujani, 2026-12-20)
La actualización bajaba vía espejo `tvv.tw` a 193 KB/s sostenidos (114,8 MB,
~10 min). El plan anterior sondeaba directo + espejos con 64 KB y elegía por
ese sondeo: un espejo puede ganar el sondeo (latencia/TLS) y luego sostener
poco. Además el directo solo mandaba si superaba 300 KB/s en el sondeo o al
mejor espejo.

## Corrección
1. **GitHub directo primero**, sin sondeo previo (arranque inmediato);
   espejos integrados solo de respaldo, tvv.tw al final. Espejos del usuario
   siguen mandando; modo «siempre directo» intacto.
2. **Cambio de fuente por rendimiento sostenido**: si tras 6 s de gracia la
   ventana de 4 s rinde <256 KB/s y queda mucho por bajar, se corta esa
   fuente y la siguiente reanuda lo bajado. La última fuente nunca se corta.
3. **Motor común `FastDownload`** (actualización, voces/modelos del
   repositorio, Descargar voces con tamaño conocido): tramos en paralelo
   (4 desde 8 MB, 8 desde 64 MB) con Range validado por tramo, reanudación
   por tramo tras corte/cierre/cambio de fuente, buffers de 256 KB,
   progreso por bytes reales. Si el servidor ignora Range, una conexión
   secuencial reanudable. Verificación final tamaño+SHA como antes.
4. **Directo primero también en**: Hugging Face (Alkove, CAM++) antes que
   hf-mirror; Maven Central antes que espejos QNN y sin ranking por sondeo
   de 1 KB. Buffers grandes en el bucle común de copia.

## Medición (esta máquina, no el teléfono)
- Antes (un tramo, 8 MB de la APK es.56): directo GitHub 1,93 MB/s;
  tvv.tw 1,65 MB/s. En el RedMagic de Dujani tvv.tw sostuvo 193 KB/s.
- 4 tramos en paralelo (32 MB): 14,7 s ≈ 2,28 MB/s agregados.
La velocidad real en el RedMagic depende de su red; queda su comprobación.
