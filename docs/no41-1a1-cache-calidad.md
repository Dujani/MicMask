# No. 41 — Criterio 1:1, caché de resultados y aviso Calidad/Velocidad

Autorizada por Dujani el 2026-12-18: «Autorizo la No. 41 completa: 1:1,
caché y aviso Calidad/Velocidad, CI, firma y publicación». Base No. 40
(es.40, `9cfebfc`, SSIM medio 0,1512, DeltaE 28,2, clase E 30/30).

## 1. Criterio 1:1 — Descripción

- Misma distribución exacta de cada referencia 1–30, pantalla por
  pantalla: la página de diseños 1–30 se compactó (héroe 196→128 dp,
  selector, accesos, monitor y CTA más bajos, huecos 12→8 dp) para que
  héroe, selector de modo, accesos, sliders, monitor, CTA y fila de
  estado quepan en una pantalla como en las láminas; antes el CTA
  quedaba fuera de la captura y el tercio inferior no se comparaba.
- Mismos datos que la referencia solo en capturas de comparación CI:
  en modo `VisualCi` la pantalla muestra voz «Natural», EN VIVO,
  latencia 12 ms, NPU 68 % · 42 °C e Índice 65 % / Protección 35 %.
  En uso real, datos reales o «sin medir», como siempre.
- Comparación honesta sin deformar: `tools/visual_compare.py`
  normaliza a lienzo 504×1120 recortando el centro de la referencia a
  la proporción de la captura (antes diseños como el 18 se estiraban
  un 56 %) y enmascara barra de estado y gesto inferior, que nunca
  coinciden con el emulador. Genera superposición 50 % y mapa de
  diferencias por diseño, con SSIM/PSNR/MAE/RMSE/DeltaE por regiones.
- Fuente e iconos exactos: no identificables en las láminas (son
  ilustraciones generadas, con arte no reproducible con controles
  nativos sin usar la imagen de fondo, prohibido). Sustitución
  documentada: fuente del sistema/Miuix e iconos Material Outlined
  con el material futurista No. 40 conservado.
- Conflicto medido: el material futurista No. 40 (textura, hexágonos,
  glow) aleja el SSIM de las láminas, cuyos interiores son casi
  negros y lisos (No. 33: 0,2274 → No. 40: 0,1512 con la misma
  geometría). Se conserva el material por orden expresa; la cifra se
  reporta tal cual salga, sin afirmar 1:1 ni 100 % si la medición no
  lo demuestra.

## 2. Caché de resultados — Descripción

- Huella SHA-256 de voz, texto exacto, ajustes relevantes, modelo
  (nombre, tamaño y fecha de sus archivos) y modo Calidad/Velocidad.
- Pedir exactamente lo mismo se entrega al instante sin reprocesar,
  misma calidad: samples por voz y modo (Calidad conserva la ruta v3
  histórica; Velocidad va aparte), texto→voz clonada y GPT-SoVITS en
  `gen-cache-v1`.
- Invalidación: si cambia voz, texto, un ajuste, el modelo o el modo,
  la huella cambia y no se reutiliza nada.
- Vaciar en Ajustes → Otros → Caché de resultados, con conteo y
  tamaño reales medidos; no borra voces, modelos ni samples
  originales descargados.

## 3. Aviso honesto Calidad/Velocidad — Descripción

- Antes de una generación larga (samples que faltan ≥ 9, texto→voz
  clonada ≥ 120 caracteres, GPT-SoVITS ≥ 20 caracteres) se muestra
  tiempo y gasto estimado, sin inventar % de batería. El ritmo se
  mide en el propio teléfono tras cada generación; antes de la
  primera se usa un ritmo orientativo declarado como estimado.
- Calidad: más pasos (calibración A/B con 3 candidatos en samples,
  vocoder ORT de grafo completo, bloque estándar 0,3 s, 45 pasos
  mínimos AR en GPT-SoVITS), más fiel en consonantes y naturalidad,
  más lenta y más batería.
- Velocidad: menos pasos (un solo candidato sin sondas, vocoder
  automático más rápido medido, bloque ahorrador 0,5 s, 25 pasos
  mínimos AR), termina antes y gasta menos, algo más plana.
- La elección entra en la huella de caché y se recuerda; las
  generaciones cortas no se bloquean con el aviso y la generación
  larga de samples ya no arranca sola sin preguntar.
