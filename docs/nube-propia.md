# NUBE propia (fase 10)

Tres opciones seleccionables en la aplicación (Voz → **NUBE propia**, o el
selector de entorno **NUBE**):

1. **Casa** — el servidor corre en tu computadora; el teléfono llega por tu
   red local o Tailscale, **sin abrir puertos a internet**.
2. **Rentado** — el servidor corre en tu VPS con tu dominio y HTTPS; GPU
   opcional. El gasto del servidor es tuyo: la aplicación no contrata nada.
3. **Sin servidor** — todo queda preparado y **no se envía nada** a ningún
   sitio hasta que elijas Casa o Rentado.

El servidor está en `backend/` (FastAPI + Docker Compose): administración
REST (`/api/v1/status`, `/api/v1/models`, rotación de token, limpieza de
temporales), frase por REST (`/api/v1/phrase`) y audio por WebSocket
(`/ws/audio`), token generado por el servidor, límites por token, borrado
de temporales al terminar cada frase y HTTPS con el proxy inverso incluido
(Caddy). Sin dependencia de una nube comercial.

## Motores del servidor (opcionales y honestos)

El servidor base no inventa resultados: si un motor no está instalado, la
respuesta lo dice en español.

- **Reconocimiento**: `faster-whisper` + `MICMASK_WHISPER_MODEL` (por ejemplo
  `small`). CPU basta para frases; con GPU CUDA va más rápido.
- **Traducción**: `argostranslate` + su paquete de idioma (es↔en, etc.).
- **Voz base**: binario `piper` + un modelo de voz `.onnx` en
  `MICMASK_PIPER_VOICE`. Si no hay Piper, la aplicación lee la traducción
  con tu voz clonada local, y lo dice en pantalla.

Instala los extras que vayas a usar dentro de la imagen o en tu entorno
Python (`backend/requirements-optional.txt`).

## Casa (red local o Tailscale)

```sh
cd backend
cp .env.example .env
# En .env: MICMASK_BIND=<IP local o Tailscale de tu computadora>
docker compose up -d --build
cat data/token.txt   # tu token; pégalo en la aplicación (Casa)
```

En la aplicación: **Casa**, dirección = esa misma IP o nombre Tailscale,
puerto `8765`, HTTPS apagado (red local/Tailscale), pega el token,
desbloquea los servicios externos y prueba la conexión. No abras el puerto
8765 en tu router: no hace falta y no se recomienda.

Sin Docker: `pip install -r requirements.txt` y
`uvicorn app.main:app --host <tu IP local o Tailscale> --port 8765`.

## Rentado (VPS con HTTPS, GPU opcional)

```sh
cd backend
cp .env.example .env
# En .env: MICMASK_DOMAIN=nube.tudominio.example
docker compose --profile https up -d --build
cat data/token.txt
```

Apunta el DNS de tu dominio al servidor; Caddy obtiene el certificado y
pone HTTPS delante. En la aplicación: **Rentado**, dominio sin `https://`,
puerto `443`, HTTPS encendido, pega el token y prueba la conexión. Una GPU
de 6–8 GB de VRAM acelera reconocimiento y voz; sin GPU funciona por
frases en CPU, más lento.

## Seguridad

- El token lo genera el servidor en `data/token.txt` (permisos 0600) o se
  fija con `MICMASK_TOKEN`. En el teléfono se guarda **cifrado con el
  Keystore de Android**, por destino (Casa y Rentado separados); nunca se
  muestra ni se registra. Rótalo con `POST /api/v1/admin/token/rotate`.
- Bloqueo maestro de externos compartido con ONLINE y consentimiento
  explícito de sesión antes de enviar audio.
- Límites por token: `MICMASK_RATE_PER_MIN` frases/minuto y
  `MICMASK_MAX_AUDIO_MB` por frase.
- Los temporales de audio se borran al terminar cada frase.
- No subas tu `.env`, tu token ni tu carpeta `data/` a ningún repositorio.

## Estado real en la aplicación

**Probar conexión** muestra lo que devuelve tu servidor: versión, GPU o
CPU, número de modelos en `data/models`, motores instalados y latencia
medida de ida y vuelta. Sin conectar dice «no conectado · latencia: sin
medir». Nada de esto se ha probado todavía contra un servidor real de
Dujani: esa comprobación es suya, con su computadora o su VPS.

## Módulos NUBE No. 23

El servidor reporta en `/api/v1/status` los módulos instalados de verdad
(detección de módulo Python o binario), GPU, RAM total/disponible y la
aplicación mide la latencia. Módulos instalables uno por uno en tu Casa o
Rentado: XTTS (licencia CPML no comercial), OpenVoice, GPT-SoVITS,
CosyVoice, F5-TTS, Fish Speech, Spark-TTS, StyleTTS 2, MeloTTS, Seed-VC
(experimental, repositorio archivado), SpeechBrain, NVIDIA NeMo/Riva,
Praat (parselmouth), openSMILE, librosa, WhisperX, Montreal Forced Aligner,
WORLD (pyworld), HiFi-GAN, BigVGAN y Vocos. Instala solo los que vayas a
usar en tu servidor (pip/Docker según cada proyecto y su licencia); la
aplicación muestra «Instalado» solo si el servidor lo detecta, «No
instalado» si no, y «Sin servidor» cuando no hay servidor configurado.

## Seed-VC (No. 51 B, solo servidor)

Seed-VC convierte el timbre de un audio al de una referencia **únicamente en
tu servidor Casa o Rentado**: nunca corre en el teléfono, es experimental,
su repositorio está archivado y no se presenta como estable (GPL-3.0). Sin
servidor configurado, la aplicación muestra **PRÓXIMAMENTE** en rojo con el
motivo y no envía nada; con servidor se respetan el bloqueo maestro de
externos y el consentimiento de sesión, con progreso real de subida y
descarga y error completo del servidor si algo falla.

Para activarlo en tu servidor:

1. Clona Seed-VC en tu computadora (Casa) o VPS (Rentado) e instala sus
   dependencias según su propio proyecto (GPU recomendada; en CPU una
   conversión puede tardar minutos y la primera vez puede descargar pesos).
2. En `backend/.env` fija `MICMASK_SEEDVC_DIR=<carpeta del checkout>` (debe
   contener `inference.py`); opcionalmente `MICMASK_SEEDVC_PYTHON` (Python
   del entorno donde instalaste Seed-VC), `MICMASK_SEEDVC_CHECKPOINT`,
   `MICMASK_SEEDVC_CONFIG` y `MICMASK_SEEDVC_TIMEOUT_S` (defecto 600).
3. Reinicia el backend y prueba la conexión en la aplicación: Seed-VC debe
   aparecer «Instalado». El endpoint es
   `POST /api/v1/modules/seed-vc/convert` con tu token (origen hasta 120 s,
   referencia hasta 30 s, WAV; temporales borrados al terminar).
