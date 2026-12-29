# No. 61 — Descarga de actualización: URL pública directa y octet-stream

es.61/vc266. Fallo reportado en el RedMagic al descargar la es.60:
`Content-Range no válido: bytes 0-652/653 (pedido 0-30109682/120438730)`
contra `https://api.github.com/repos/Dujani/MicMask/releases/assets/960667575`.

## Causa raíz (dos partes)

1. `Updater.assetOf` prefería el campo `url` sobre `browser_download_url`.
   En la API de GitHub `url` es la URL del asset en `api.github.com` y sin
   `Accept: application/octet-stream` devuelve el JSON del asset (653
   bytes), no la APK: el `Range` de los tramos se aplicaba sobre el JSON.
2. El `update.json` publicado en la es.60 era mínimo (solo el nombre del
   archivo, sin URL ni tamaño), así que la vía Atom/update.json daba una
   release no utilizable y se caía a la API, donde ocurría lo anterior.

## Corrección

1. Manda `browser_download_url` (URL pública directa de GitHub, sin cuota
   de API, Range real sobre la APK); después `download_url`; `url` de la
   API solo como último recurso y entonces se descarga con
   `Accept: application/octet-stream` en cada salto de redirección
   (`Updater.acceptFor`, `FastDownload.acceptFor`, sonda de velocidad y
   ruta sin tamaño conocido incluidos).
2. Asset solo con nombre (update.json mínimo): se construye la URL pública
   `releases/download/<etiqueta>/<nombre>` con el nombre tal cual lo sirve
   GitHub (espacios → puntos; con `%20` responde 404, medido).
3. Sin espejos integrados (No. 59 se conserva): directo primero, espejos
   solo los configurados por el usuario y nunca prefijando una URL de la
   API. Reanudación por tramos con Content-Range validado y corte sin
   bytes 15 s (readTimeout del motor común también 15 s): sin 0 % colgado.
4. JSON/HTML en vez del archivo se rechaza antes de escribir un solo byte
   al parcial; el error sale completo (código, tipo, Content-Range, URL y
   cuerpo).
5. Validación al completar: tamaño exacto y SHA-256 si la release lo
   publica (`sha256`/`digest` en update.json o API). Si no coincide se
   borra el parcial, no se ofrece instalar y el error muestra URL, tamaño
   y ambas huellas. La APK ya descargada de antes también se verifica.
6. El `update.json` de esta release se publica completo (asset singular y
   `assets[]` con nombre, tamaño, URL pública directa y SHA-256, más
   `versionCode` 266), para que también las versiones anteriores (es.59/
   es.60, con el parser viejo) descarguen directo sin pasar por la API.

## Auditoría de rutas de descarga de actualización

- `Updater.fetchRelease`: Atom → update.json → API → espejos del usuario;
  todas parsean con el mismo `assetOf` corregido.
- `Updater.download/fetchTo/probe/plan`: directo primero, Accept correcto,
  SHA/tamaño validados.
- `FastDownload` (motor común actualización/voces/modelos): Accept
  octet-stream en assets de la API, rechazo JSON/HTML, error completo.
- `UpstreamNotice`: solo aviso del proyecto original, nunca descarga;
  comparte parser corregido.
- Modelos/voces/QNN no construyen URLs de assets de la API de GitHub
  (usan URLs públicas de release o de su repositorio); el motor común les
  aplica igualmente el Accept correcto si alguna vez aparece una.

## Prueba real medida (2026-12-28, contra la release es.60 publicada)

- URL pública `browser_download_url`, Range 0–1048575: HTTP 206,
  1.048.576 bytes, tipo APK.
- Range 30109682–31158257 (el tramo del fallo): HTTP 206, 1.048.576
  bytes idénticos a ese tramo del archivo completo.
- Descarga completa por la URL pública: HTTP 200, 120.438.730 bytes en
  54,4 s (~2,2 MB/s), SHA-256
  `4d65d6b17ebbe5e975012b4a1d382dab49df38d923bed69496924d898baeb4ee`,
  idéntico al de la APK firmada local de la No. 60.
- Nombre con espacios codificado `%20`: HTTP 404; con puntos: 206.
- La API sin autenticar desde la IP de prueba estaba con la cuota agotada
  (403 rate limit) en el momento de medir, así que la ruta
  `Accept: application/octet-stream` sobre el asset de la API no se pudo
  medir en vivo desde aquí; queda cubierta por pruebas unitarias con
  servidor local que imita la respuesta JSON de la API y por ser la vía
  documentada de GitHub. La ruta principal ya no depende de ella.

Pendiente: comprobación en el RedMagic instalando la No. 61 y descargando
la siguiente actualización desde dentro de la aplicación.
