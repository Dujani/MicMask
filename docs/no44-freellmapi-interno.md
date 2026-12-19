# No. 44 — Motor FreeLLMAPI interno en MicMask

Motor de tashfeenahmed/freellmapi (MIT) embebido físicamente en la APK:
Node ARM64 (`jniLibs/arm64-v8a/libnode_exec.so` + librerías) y servidor
(`assets/freellmapi/server.mjs`, certificados y licencias). Escucha solo en
127.0.0.1:3217 (distinto del 3001 de la app FreeLLMAPI standalone), SQLite
local cifrada con clave generada en el dispositivo (Keystore), Foreground
Service ligado al interruptor, un solo proceso y sin reinicios en bucle.

Sin URL ni clave unificada que escribir: la cuenta local del motor y su
clave unificada se generan automáticamente y viven cifradas en el teléfono,
nunca en pantalla, chat ni logs. Al activar ACTIVAR FREELLMAPI el motor
arranca solo, detecta los agentes desde las claves ya guardadas en Online
(OpenAI, Claude/Anthropic, Google y detección por prefijo: Groq, OpenRouter,
Hugging Face, xAI, Perplexity, NVIDIA, Cerebras, Fireworks, GitHub), los
sincroniza en el motor y lista modelos reales de /v1/models. Texto y
análisis ONLINE van por /v1/chat/completions modelo auto; si un agente
agota tokens/cuota (429/5xx), el motor pasa automáticamente al siguiente
agente/modelo. Al añadir o borrar una clave en Online con el motor activo,
se resincroniza. Interruptor apagado: motor detenido y cero llamadas.

Límites honestos: FreeLLMAPI no crea cuota; suma los niveles gratuitos de
las claves del usuario. Sin claves compatibles no hay agentes y la UI lo
dice sin inventar. Solo ARM64 (igual que el resto de la APK). El audio sigue
con el proveedor elegido; audio FreeLLMAPI no conectado. Tamaño: el motor
añade ~97 MB sin comprimir (Node+ICU+servidor); el delta real de APK se
mide en la release. Pendiente comprobación en RedMagic: arranque, agentes
detectados con claves reales, relevo al agotar un agente y batería.
