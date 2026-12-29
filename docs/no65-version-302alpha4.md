# No. 65 — Versión del fork cambiada a 3.0.2-alpha.4

es.65/vc270, versionName `3.0.2-alpha.4-es.65`, sobre la No. 64
(`aea0d0cf`, `fase64-v302alpha4`, es.64/vc269), en la rama
`fase65-version-302alpha4`.

## Qué cambia

1. Versión visible: pasa de `2.1.4-alpha.13-es.64` a
   `3.0.2-alpha.4-es.65`, la misma base oficial v3.0.2-alpha.4 que
   la No. 64 ya traía integrada, más la numeración No. 65 del fork.
   Se ve así en la aplicación, en el diálogo de actualización
   («NUEVA VERSIÓN v3.0.2-alpha.4-es.65», «ACTUAL
   v2.1.4-alpha.13-es.64» desde la No. 64), en las novedades una
   sola vez, en la release marcada Latest y en el nombre de la APK
   «MicMask Fork v3.0.2-alpha.4 - No. 65.apk». También en
   `tools/magisk-module/module.prop` y en el manual en español
   (revisión 2026120234).
2. Actualización encima: versionCode 270, mayor que el 269 de la
   No. 64; instala encima conservando ajustes, voces y datos, con la
   misma clave de firma. Desde la No. 64 se detecta como nueva por
   etiqueta y por versionCode, y gana como la más reciente entre las
   etiquetas antiguas del Atom de releases. La descarga sigue
   directa de GitHub con URL pública, tamaño y SHA-256 verificados,
   progreso 0–100 y «Instalar» solo si se acepta.
3. Aviso del proyecto original: la base integrada registrada sigue
   siendo v3.0.2-alpha.4 y ahora el versionName también la declara;
   esa versión y las anteriores no avisan, solo una oficial mayor
   (v3.0.2-alpha.5 en adelante), con diálogo traducido y «Ver
   original», sin descargar ni instalar la oficial.
4. Sin cambios de funciones: español completo, 30 diseños,
   Personalización, botón OTROS único, samples por voz, descarga
   directa, FreeLLMAPI, Online/Nube, TTS, traducción, diagnóstico,
   Bluetooth fuente 7, separación NPU y HuBERT sin fusión quedan
   como en la No. 64. README y `main` intactos.

## Pruebas

`Fase65VersionTest`: detección desde es.64 por etiqueta y
versionCode, etiqueta más reciente entre las antiguas, URL de
`update.json` de la nueva etiqueta y aviso del original sin repetir
la alpha.4.

## Pendiente en el RedMagic

Actualizar desde la No. 64 viendo 3.0.2-alpha.4-es.65 en el
diálogo, novedades una sola vez con Aceptar, versión
3.0.2-alpha.4-es.65 dentro de la aplicación, sin aviso de la
alpha.4 del original y sin regresión en diseños, samples,
Bluetooth y separación NPU. Nada se declara probado en el teléfono
hasta esa comprobación.
