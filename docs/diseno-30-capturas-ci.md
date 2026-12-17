# No. 30 — Capturas visuales en CI (emulador efímero)

Workflow `.github/workflows/visual.yml`: emulador Android efímero de
GitHub Actions con KVM (nunca un teléfono real ni `emulator-5554` del
usuario). Compila APK de prueba x86_64 (`-PvisualCi`, sin build nativo
NEON; la APK publicada sigue arm64), la instala solo en el emulador,
fija 1008×2240 / densidad 420 (resolución de las referencias 22–30; la
21 es 1008×2128 y se normaliza al comparar, documentado en el informe)
y captura con extras `visual_ci`/`visual_design`/`visual_screen`:
diseños 21–30 aplicados, lista de diseños (Apariencia) y principal.

Referencias reducidas a 504 px en `docs/referencias/disenos-negros/`
con manifiesto (dimensiones y SHA-256 de los originales del ZIP).
`tools/visual_compare.py` mide SSIM, PSNR, MAE, RMSE y Delta E LAB
global y por regiones 4×6, genera superposición 50 %, mapa de
diferencias e informe con clasificación A–E. Artefacto `visual-ci-*`
con capturas + comparación. El 100 % solo se afirma con SSIM=1 y
DeltaE=0 medidos; la captura en el RedMagic sigue siendo la prueba final.
