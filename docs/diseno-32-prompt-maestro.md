# No. 32 — Prompt maestro 1:1, diseños reales 01–30

Referencia = fuente de verdad. Inventario: ZIP 20 diseños + ZIP 10 negros,
30 imágenes sin omitir (manifiesto en docs/referencias/disenos-1-30/).
Medición forense de píxeles (dominante, acentos saturados) ejecutada sobre
las 30 referencias; salida completa en el historial de la corrida.

Hallazgo principal: el color dominante de los diseños oscuros es casi
negro (p. ej. 01: #000010 33 % + #000000 22 %; 22: #000000 66 %;
29: #000000 72 %), más oscuro que la paleta anterior. Corrección No. 32:
fondo, fondo degradado y tarjeta oscurecidos al dominante medido en los
26 diseños oscuros; claros 06/13/16/18 conservan su dominante claro.
Relieve calcado en tarjetas: sombra de acento (glowAlpha medido), borde
degradado vertical resplandor→contorno→acento y brillo interior superior
con sombra inferior, en código modular sin captura de fondo.
Geometría/distribución: la reconstruida en No. 31 (héroe, selector,
tarjetas, sliders, monitor, CTA) conservando funciones reales.
Tipografía/iconos/etiquetas: familia por diseño ya medida; sustitución
documentada, sin fuente original identificada en los ZIP.

Validación: Visual CI emulador efímero 1008×2240, SSIM/PSNR/MAE/RMSE/
DeltaE LAB por regiones contra cada referencia, superposición y
diferencias como artefacto. Línea base No. 31: SSIM medio 0,1973,
DeltaE 32,47, clase E 30/30. Idéntico/100 % solo si las métricas lo
demuestran; clasificación A–E por evidencia. Sin instalar ni capturar
en el RedMagic: su comprobación diseño por diseño es la final.
