# No. 50 frente D — Actualizador

## Causa raíz (diagnóstico 2026-12-19, releases reales)

1. El `update.json` real del fork (es.49/es.48) trae `"asset"` **singular**
   + `versionCode`; `Updater.fromUpdateJson` solo leía el array `"assets"`,
   así que la release llegaba con `apk() = null` y «Descargar» fallaba con
   «sin APK». La vía Atom devolvía esa release rota sin validarla y nunca
   caía a la API de GitHub, que sí traía la APK. El workflow `build.yml`
   generaba `assets[]` sin `versionCode`: dos esquemas nunca contrastados
   y tests sin fixture real.
2. Oficial Taocrypt alpha.14: `UpstreamNotice` solo usaba la API sin
   autenticar (403 silencioso al agotar cuota), solo al abrir, no filtraba
   `win-v0.1.0`, la primera vez registraba la base sin avisar (alpha.14
   quedó vista sin diálogo) y las notas en chino no se traducían.
   `releases/latest` oficial apunta a la v2.1.3 vieja.
3. Fork: `releases/latest` y `update-feed/beta.json` responden 404 (vías
   muertas); al terminar la descarga se lanzaba el instalador solo;
   «Descargar en segundo plano» solo existía durante la descarga, sin ETA;
   errores HTTP truncados/genéricos; la prueba de espejos medía contra
   `releases/latest` (404).

## Corrección

1. Parser de ambos esquemas (`asset` singular y `assets[]`,
   `url`/`browser_download_url`, `versionCode`/`version_code`); release
   utilizable = etiqueta + APK con URL http(s); si Atom/update.json da una
   release rota se cae a la API y luego a espejos integrados sobre el
   mismo `update.json`. El workflow emite `versionCode` (de
   `app/build.gradle.kts`) y `asset` singular además de `assets[]`. Las
   rutas muertas ya no se consultan; la prueba de espejos mide contra el
   Atom de releases.
2. Oficial por Atom filtrando `win-*`, manda la mayor, notas del
   `update.json` de la etiqueta y API de respaldo; mismos disparadores
   que el fork (abrir, 2 s, 3 min, cambio de pantalla, primer plano).
   Avisa si la oficial es mayor que la instalada aunque sea la primera
   vez, sin repetir vista ni pospuesta en la sesión. Nunca descarga ni
   instala la oficial.
3. Notas traducidas al idioma activo con el ML Kit existente, por
   bloques, con «Ver original» a un toque y caché
   etiqueta+idioma+huella SHA-256; si falla, error completo y original.
4. Diálogo con «Descargar actualización» y «Descargar en segundo plano»
   visibles desde el inicio; progreso 0–100 con bytes, velocidad y ETA en
   diálogo y notificación; al terminar se ofrece «Instalar», nunca solo.
5. Errores completos HTTP + cuerpo + URL por intento, con scroll en el
   diálogo y `BigTextStyle` en la notificación.
6. Tests JVM con fixtures reducidos de es.49/es.48 y alpha.14 oficial,
   Atom con `win-*`, salto de números, ETA y aviso oficial
   (`UpdaterFase50dTest`, `org.json` real en testImplementation).

## Límites

- Sin compilar ni ejecutar tests en este entorno (sin Java/Android SDK):
  quedan para CI. Nada instalado, sin push ni firma en este frente.
- La traducción ML Kit puede descargar el paquete de idioma la primera
  vez (comportamiento existente de `TranslateEngine`); sin red ni paquete,
  se muestra el original con el error completo.
- La comprobación real en el RedMagic (diálogo es.49→siguiente, aviso
  alpha.14, ETA en descarga real) queda pendiente de Dujani.
