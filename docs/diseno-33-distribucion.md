# No. 33 — Distribución de cada referencia 01–30, pantalla por pantalla

Fuente: ZIP 20 diseños + ZIP 10 negros (manifiesto en
docs/referencias/disenos-1-30/). Anatomía medida en las 30 láminas:
cabecera → héroe con onda y micrófono en la forma del diseño →
selector de modo → cuadrícula de efectos/accesos → sliders →
monitor NPU → CTA ancho → estado/navegación.

Correcciones No. 33:
- Héroe con onda en los 30 diseños (01–04, 06 y 11 no lo tenían).
- Accesos en cuadrícula 3x2 (Shizuku, Monitorización, Preset /
  Efectos, SoundBoard, Voz activa), como la cuadrícula de efectos
  de las referencias, en vez de una fila de 5 tarjetas estrechas.
- Fila de estado tras el CTA con datos reales (Shizuku, LOCAL, NPU).
- Captura CI sin contaminación: el diálogo legal de primer arranque
  y el ANR de Pixel Launcher tapaban y oscurecían las capturas de
  las No. 31/32 (SSIM 0,2166, DeltaE 31,55, clase E, medidos con
  velo). VisualCi acepta el consentimiento solo en CI y el script
  oculta diálogos de error y deshabilita el launcher del emulador.

Funciones y datos reales conservados; código modular, sin captura
de fondo. Validación: Build + Visual CI (emulador efímero,
1008x2240) con SSIM/PSNR/MAE/RMSE/DeltaE por regiones y
superposición. Idéntico/100 % solo si las métricas lo demuestran.
Sin instalar ni capturar en el RedMagic.
