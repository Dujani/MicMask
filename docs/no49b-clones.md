# No. 49 frente B — clones internos (B46/B43/B42/B19)

Base No. 48 (`cf0eba0`), rama local `fase49b`. Sin push/CI/firma ni
instalación; nunca `emulator-5554`. Sin quitar funciones visibles ni
cambiar versión/novedades (eso lo integra el frente que cierre la 49).

- **B46 tablas de prefijos de clave**: una sola tabla
  `KeyParser.PREFIX_RULES` (prefijo → proveedor cierto, candidatos,
  plataforma FreeLLMAPI). `candidates`/`certain` y
  `FreeLlmApi.detectPlatform` leen de ella. Fila sin opinión en un eje
  no bloquea la siguiente: `sk-or-` sigue siendo el genérico ambiguo
  `sk-` como proveedor MicMask y `openrouter` como plataforma.
- **B43 creación de copia de seguridad**: recolección de prefs/archivos
  y empaquetado únicos en `BackupManager.packBackup(complete,
  stripSecrets)`. Lo usan la copia SAF completa y `BackupPlus.create`
  (completa/ligera, cifrado/meta/historial intactos). Sin contraseña se
  siguen excluyendo las claves que parecen secreto
  (`isSecretPrefKey`, mismo criterio de la No. 48 A62); con contraseña
  van solo dentro del cifrado. Un solo instante para fecha legible y
  manifiesto; listado de archivos canónico (el de SAF) en ambas vías.
- **B42 catálogos de modelos**: `UniversalImport.CATALOG` ya no copia
  pesos a mano; deriva cada tamaño de la única fuente del paquete
  (Piper/Pocket/Chatterbox/`Mv2Import`), la misma que usa el catálogo
  del ViewModel. Corrección visible menor: Piper ahora incluye su
  `.json` (+6.160/+6.175 bytes) que la tabla copiada omitía.
- **B19 Keystore**: única obtención AES-256-GCM en `KeystoreAes`,
  conservando los alias EXACTOS `micmask_online_keys` y
  `micmask-freellmapi-motor` y los mismos parámetros de generación.
  Las claves ya guardadas se siguen descifrando con su misma clave;
  los dos alias no se fusionan entre sí.

Tests: `Fase49bClonesTest` (semántica B46 completa, alias exactos,
filtro de secretos B43, tamaños B42 contra su fuente). En este entorno
no hay JDK/Android SDK y la fase prohíbe CI, así que la suite queda
escrita pero sin ejecutar aquí; equivalencia B46 verificada por
simulación contra la lógica anterior (72 claves, 0 diferencias).
Pendiente al integrar: correr `testDebugUnitTest` en CI y comprobar en
el RedMagic copia con/sin contraseña y claves Online/FreeLLMAPI ya
guardadas tras actualizar.
