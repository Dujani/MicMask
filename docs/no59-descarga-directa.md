# No. 59 — Descarga directa sin espejo lento ni 0 % colgado

Medido 2026-12-20 contra la APK es.58 real de GitHub Releases:
- Range tras redirección: 206, Content-Range correcto, Accept-Ranges bytes.
- 8 MB secuencial: TTFB 1,77 s, 1,57 MB/s. 8 tramos x 1 MB en paralelo:
  TTFB 1,8-2,1 s por tramo, total 5,26 s: el paralelo no gana y multiplica
  TLS/redirecciones en el arranque.
- Causa del 0 % en gh-proxy.com: el vigilante abandonaba el directo a los
  ~8 s si la ventana rendía <256 KB/s (arranque lento en móvil) y caía a
  espejos integrados lentos; readTimeout 60 s dejaba el 0 % colgado.

Correcciones: sin espejos integrados (solo los del usuario, de respaldo,
directo primero), máximo 4 tramos, gracia 20 s y umbral 128 KB/s con dos
ventanas seguidas, corte por cuelgue sin bytes 15 s con reintento
reanudando, connect 15 s / read 30 s.
