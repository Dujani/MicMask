# No. 51 frente B — Seed-VC solo servidor NUBE Casa/Rentado

Base No. 50 (`efdb1c5`), rama `fase51b-seedvc`. Commit local, sin
push/CI/firma ni instalación; nunca `emulator-5554`. `main` y README
intactos.

## Qué se implementó

- **Backend** (`backend/app/main.py`, versión 1.2.0): endpoint real
  `POST /api/v1/modules/seed-vc/convert` con token y límite por token.
  Ejecuta `inference.py` del checkout del usuario
  (`MICMASK_SEEDVC_DIR`, opcional `MICMASK_SEEDVC_PYTHON`,
  `MICMASK_SEEDVC_CHECKPOINT`, `MICMASK_SEEDVC_CONFIG`,
  `MICMASK_SEEDVC_TIMEOUT_S`) sin shell, temporales borrados siempre,
  validación WAV/tamaño/parámetros y errores completos en español
  (sin configurar 503 con instrucciones, fallo con código y detalle del
  servidor, tiempo límite 504). `/api/v1/status` reporta Seed-VC
  instalado solo si hay checkout o módulo, con `experimental` y endpoint.
- **Cliente** (`CloudEngine`): motivos PRÓXIMAMENTE
  (`seedVcUnavailableReason`: sin servidor, sin dirección/puerto, sin
  token, o servidor conectado sin módulo) y de bloqueo
  (`seedVcBlockReason`: bloqueo maestro de externos y consentimiento
  respetados, audios elegidos), parámetros validados, cuerpo/resultado
  del endpoint y progreso real (subida/descarga por bytes 0–100,
  procesamiento indeterminado con espera en segundos, 100 solo con el
  resultado válido; error HTTP completo con código y detalle).
- **Pantalla NUBE** (`CloudPage` + `MainViewModel`): sección Seed-VC
  siempre visible, «solo servidor, experimental», nunca local ni estable.
  Sin servidor: PRÓXIMAMENTE en rojo con motivo y botón pulsable que lo
  explica sin enviar nada. Con Casa/Rentado configurado: elegir audio de
  origen (≤120 s) y referencia de timbre (≤30 s), decodificación a WAV
  16 kHz sin recortes silenciosos, conversión en el servidor, progreso,
  error completo y reproducción del resultado.
- Cadenas nuevas en `es.json`/`en.json`; guía en `docs/nube-propia.md`,
  variables en `backend/.env.example` y nota en
  `backend/requirements-optional.txt`.

## Límites honestos

- Seed-VC es experimental y su repositorio está archivado: puede fallar
  con dependencias/pesos de tu servidor; ese fallo se muestra completo.
- No se ha probado contra un servidor real de Dujani ni con pesos reales
  de Seed-VC: el camino de subproceso se prueba con un checkout falso
  local en los tests del backend. Su comprobación en Casa/Rentado y en el
  RedMagic queda pendiente.
- En CPU una conversión puede tardar minutos; la primera vez Seed-VC
  puede descargar sus pesos en el servidor.

## Tests

- `Fase51bSeedVcTest` (Kotlin): PRÓXIMAMENTE sin servidor/sin
  configurar/módulo ausente, disponible Casa/Rentado, bloqueo y
  consentimiento, parámetros, cuerpo/endpoint, resultado y error sin
  audio, catálogo solo NUBE experimental no estable.
- `backend/tests/test_backend.py`: token exigido, sin configurar 503 con
  motivo, conversión con checkout falso (subproceso real), WAV inválido
  400, parámetros 422 y fallo del servidor 503 con detalle.
