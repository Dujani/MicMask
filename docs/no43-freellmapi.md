# No. 43 FreeLLMAPI en Online

Autorizada por Dujani el 2026-12-18: interruptor en Online, CI, firma y
publicación, después de cerrar la No. 42.

## Qué es

FreeLLMAPI (tashfeenahmed/freellmapi, MIT) es un router autoalojado
OpenAI-compatible (`/v1`) que suma los niveles gratuitos de proveedores
con las claves del usuario en SU servidor (casa o rentado). No es una
bolsa automática de cuota; la cifra teórica de tokens del proyecto no se
promete. Uso personal/experimental según su repositorio.

## Integración

- Online → tarjeta FREELLMAPI con UN interruptor persistido.
- Desactivado: proveedores actuales intactos, cero llamadas FreeLLMAPI.
- Activado: traducción de texto y análisis ONLINE usan
  `/v1/chat/completions` de tu servidor; `/v1/models` prueba la conexión
  y lista modelos reales; modelo `auto` o uno elegido de esa lista.
- URL configurable (HTTPS; HTTP solo localhost/LAN con aviso) y clave
  unificada `freellmapi-…` introducida por Dujani en la app, cifrada con
  Android Keystore; nunca en chat, logs, repo ni APK.
- Bloqueo de servicios externos y consentimiento se respetan igual.
  Errores 401/429/5xx con mensaje claro; sin fallback silencioso: si tu
  servidor falla se muestra el error y no se finge respuesta.
- Audio `/v1/audio/speech` y `/transcriptions`: NO conectado; el
  reconocimiento sigue con el proveedor elegido. Declarado en la UI.
- Cuota/uso: solo si tu servidor lo informa en su respuesta; la app no
  inventa cifras.

## Levantar tu servidor (resumen, sin ejecutar nada por ti)

En tu servidor de casa o rentado, sigue el README oficial de
tashfeenahmed/freellmapi: clona el repo, configura tus claves de
proveedores gratuitos en su panel, genera la clave unificada
`freellmapi-…` y expón el endpoint con HTTPS (proxy inverso con
certificado) o úsalo solo en tu red local. Luego pega URL y clave en la
tarjeta FREELLMAPI y pulsa Probar conexión.

## Pruebas

Unitarias: validación URL HTTPS/LAN, cuerpo chat modelo auto sin filtrar
clave, parseo de modelos, errores 401/429/5xx, WhatsNew No. 43.
Pendiente: prueba real contra el servidor de Dujani en su RedMagic.
