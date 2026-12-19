# No. 42 — OMEGA 300 Visual Only (diseños 01–30)

Autorizada por Dujani el 2026-12-18: «Autorizo la No. 42 OMEGA 300
completa con los 30 diseños: CI, firma y publicación» y, tras pausa por
aviso de seguridad sin modificar nada, «Autorizo seguir pese al aviso
con la No. 42 OMEGA 300 completa: procesar el clon, crear la rama
fase42-omega300, implementar, push, CI, firmar y publicar». Añadido
posterior: validación visual imagen por imagen de las 30 referencias.

Base: No. 41/es.41/vc246 (`b636f47`, SSIM medio 0,1432, DeltaE 29,67,
clase E 30/30, sin 1:1). Referencias: ZIP unificado de 30 diseños
(10.328.099 bytes, SHA-256
`45ab66e34eccc1c3e84da44058eac1332ecd37f1d36af30eb10d8e22ece47f8b`);
inventario individual en `docs/no42-inventario-referencias.md`.

## 1. Modo A — Visual Only — Descripción

- No se modifica lógica de negocio, funciones, datos, API, servicios,
  bases de datos, autenticación, sincronización ni comportamiento.
- Solo capa visual y adaptadores: material, cristal, animación del
  héroe, fondo 2.5D, navegación/top bar/desplegables y documentación.
- Se conservan caché de resultados, aviso Calidad/Velocidad y las
  correcciones de las No. 40/41. Datos reales en uso real; datos de
  referencia solo en capturas CI. Ninguna captura se usa de fondo.
- Diseño 0 y Personalización se conservan; los perfiles de material
  se derivan de los colores medidos de cada diseño y de
  Personalización.

## 2. Motores externos integrados físicamente — Descripción

Selección mínima real para Kotlin/Compose (compileSdk 37, target 34,
minSdk 26, ARM64), registrada en
`docs/omega-300-dependency-manifest.json`:

1. **Haze 1.7.3** — Descripción: blur de cristal Compose
   (RenderEffect en Android 12+, tinte de reserva antes), ya presente
   y reutilizado en navegación, top bar y desplegables.
2. **Haze Materials 1.7.3** — Descripción: presets de material de
   cristal del mismo motor, nuevos en No. 42, usados mediante el
   adaptador `omegaHazeStyle()` en barra inferior/lateral, top bar,
   botón atrás y superficies desplegables.
3. **Miuix Blur 0.9.4** — Descripción: vidrio líquido/backdrop y
   efectos RuntimeShader/AGSL ya integrados en la navegación flotante.
4. **Lottie Compose 6.7.1** — Descripción: motor externo de animación
   vectorial, nuevo en No. 42; renderiza la composición local
   `res/raw/omega_wave.json` en el héroe de los diseños 01–30, sin red
   ni descarga posterior. Se pausa si la voz no está activa o la app
   no está en primer plano; en Visual CI usa fotograma fijo.

Tamaños AAR medidos en Maven Central: Haze 211.124, Haze Materials
13.400, Miuix Blur 185.342, Lottie Compose 133.598 y Lottie transitivo
433.503 bytes; agregado seleccionado 976.967 bytes, de los que
580.501 son nuevos en No. 42. La integración física se verifica en la
APK final con `tools/omega_verify_apk.py` (descriptores DEX de cada
motor, recurso `omega_wave`, ABI `.so`, tamaño y SHA-256). Ningún
motor se declara `EMBEDDED_AND_VERIFIED` antes de esa inspección.

5. **SceneView 4.81.0 + Google Filament 1.77.3** — Descripción:
   motor 3D externo real (Apache-2.0) físicamente en la APK con sus
   bibliotecas nativas; escena visible en el héroe de los diseños
   01–30 con cámara, dos luces puntuales además de la principal/de
   relleno, materiales PBR metálicos, anillos toroidales
   contrarrotantes, prisma hexagonal, núcleo esférico y onda de
   barras volumétricas. Render bajo demanda con tope de 30 fps;
   anima solo con voz activa y primer plano, fotograma fijo en
   Visual CI/calidad estática y contorno Compose como reserva.
   AAR SceneView medido: 4.363.554 bytes; Filament/gltfio/utils:
   5.274.425 + 5.841.261 + 2.604.282 bytes.

Descartado con motivo: Rive queda
fuera porque no existe un `.riv` con licencia clara para MicMask y su
exportación puede implicar cuenta/plan/splash; Lottie cubre la onda
vectorial local redistribuible. El código propio es solo adaptador,
tokens y componentes, no un motor encubierto.

## 3. Reconstrucción y material por diseño — Descripción

- Tokens HEX/geometría/patrón/material/héroe/CTA/tipografía/glow de
  cada diseño se conservan de la medición previa y se inventarían por
  ID `MICMASK-REF-01`…`MICMASK-REF-30`.
- Perfiles OMEGA por familia (neón cristal, cristal, metal, carbono,
  perla, pastel, madera, mate) ajustan densidad de textura,
  micro-hexágonos, reflejo, bisel y glow en tarjetas, botones, chips,
  diálogos y superficies que ya usan el material futurista.
- Fondo 2.5D en diseños 01–30: horizonte de luz y suelo en
  perspectiva sobre el patrón/depth existentes, sin tapar texto ni
  convertir la referencia en fondo.
- Perfiles de calidad visual: completo en Android 13+, reducido en
  Android 12 y estático antes/CI; reducir efectos no desactiva
  ninguna función.

## 4. Validación imagen por imagen — Descripción

Ciclo: analizar → implementar → capturar en emulador efímero CI →
comparar → detectar discrepancias → corregir críticas/altas →
recapturar → validar. Nunca en el RedMagic ni en `emulator-5554`.

`tools/visual_compare.py` genera por cada ID: original normalizado,
captura normalizada, superposición 50 %, mapa de diferencias,
`informe-NN.md` e `informe.json` con SSIM, PSNR, MAE, RMSE, DeltaE
medio y por regiones 4×6, porcentaje de píxeles DeltaE>12/>30,
discrepancias clasificada crítica/alta/media/baja, correcciones y
estado. Normalización sin deformar a 504×1120 (recorte central),
barra de estado y gesto enmascarados.

`VISUAL_VALIDATED` solo sin diferencias importantes; si no,
`VALIDATED_WITH_DOCUMENTED_LIMITATIONS` o `DIFFERENCES_DETECTED`.
No se afirma 100 % ni 1:1 salvo SSIM=1 y DeltaE=0 medidos. La fuente
e iconos exactos de las láminas siguen sin ser identificables con
licencia verificable; la sustitución sistema/Miuix + Material queda
documentada como discrepancia media.

## 5. Pruebas, tamaño y rendimiento — Descripción

- Pruebas unitarias nuevas `Fase42Omega300Test`: motores fijados,
  perfiles de calidad/material, diseños 0–30 y novedades numeradas.
- Build CI ejecuta la suite completa y empaqueta la APK ARM64;
  Visual CI captura los 30 diseños en emulador efímero.
- Tamaño: base No. 41 de 76.333.042 bytes; el delta real de No. 42 se
  mide sobre la APK final firmada y se reporta con su SHA-256.
- Rendimiento/batería: Lottie solo anima en primer plano con voz
  activa, Haze/Miuix conservan la opción existente de apagar blur en
  ahorro de energía y la textura sigue cacheada en bitmap. No se
  prometen FPS sin medición en el RedMagic.

## 6. Licencias — Descripción

Haze, Haze Materials, Miuix y Lottie Compose son Apache-2.0 y se
redistribuyen dentro de la APK con atribución en `NOTICE.md` y en
Acerca de → Referencias. La composición `omega_wave.json` es local y
generada para MicMask; no contiene assets de terceros.


## Verificación final No. 42

- Build CI 50443621754 y Visual CI 50443605570 (emulador API 36) verdes en HEAD 6035be9.
- APK CI arm64: 83.435.023 bytes, SHA-256 d46fee668287aabca5383a8adaebaba4a9a0eb37ba64cbf366beaf810c619419; verificador OMEGA verified:true (motores en DEX, .so Filament/gltfio, omega_wave).
- Capturas reales 01-30: SSIM medio 0,143, DeltaE medio 29,93, clase E, DIFFERENCES_DETECTED; sin 1:1.
- Filament en GPU por software aborta (fxaa/blitLow); respaldo solo emulador, 3D completo en hardware ARM64 pendiente de comprobación en RedMagic.
