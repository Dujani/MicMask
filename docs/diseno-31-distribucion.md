# No. 31 — Distribución Cambiar voz diseños 01–30 (vía A)

Referencias: ZIP de 20 diseños (01–20) + ZIP de 10 negros (21–30),
reducidas a 504 px en `docs/referencias/disenos-1-30/` con manifiesto
(dimensiones, SHA-256 y recorte de pantalla interior cuando la imagen
traía marco de teléfono o lámina). Ninguna captura se usa de fondo.

Distribución reconstruida en código modular (`UiDesign.kt`,
`ReferenceVoicePage`) para diseños 01–30 en modo Normal; el diseño 0
conserva su distribución. Orden medido en las referencias: cabecera,
héroe grande con onda y forma del diseño (01–04, 06 y 11 ponen el
selector de modo primero), selector LOCAL/ONLINE/NUBE/AUTOMÁTICO,
tarjetas Shizuku/Monitorización/Preset/Efectos/SoundBoard, sliders
Índice/Protección/Tono, monitor NPU y CTA ancho Iniciar/Detener.
Todas las acciones son las reales; datos reales o «sin medir».

Visual CI captura los 30 diseños en emulador efímero y compara con
SSIM/PSNR/MAE/RMSE/DeltaE LAB por regiones. Línea base (antes de la
reconstrucción, corrida 50185297605): SSIM medio 0,1973, DeltaE medio
32,47, clase E en los 30; las capturas 01–04 y 07 salieron en la
pantalla de carga blanca (media RGB ≈241 en la 01), corregida la
espera hasta ver INICIAR/DETENER en la interfaz real. El 100 % solo
se afirma con SSIM=1 y DeltaE=0 medidos; la comprobación en el
RedMagic sigue siendo la prueba final.
