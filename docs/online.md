# Entorno ONLINE (fase 8): Deepgram y OpenAI seleccionables

Ambos proveedores están implementados y el usuario elige cuál usar en
**Voz → ONLINE (Deepgram u OpenAI)**. La elección queda guardada.

## Seguridad y privacidad

- **Bloqueado por defecto.** El interruptor «Bloquear servicios externos»
  viene activado: ONLINE no envía nada, ni audio ni clave, hasta que el
  usuario lo desactiva.
- **Consentimiento explícito** para enviar audio, por sesión: se retira al
  bloquear o al cerrar la aplicación. El texto escrito también sale del
  teléfono al traducirlo ONLINE (se avisa en pantalla).
- **La clave la introduce el usuario en la app** y se guarda cifrada con
  AES-GCM usando una clave del Android Keystore. Nunca se muestra (solo
  `••••`), nunca se registra en logs, nunca va en el código ni en el
  repositorio. Se puede borrar de un toque.
- Los cuerpos de error del proveedor no se leen ni se registran; los errores
  se explican en español según el código HTTP (clave no válida, sin saldo,
  límite de uso, fallo temporal…).
- Indicador de envío en pantalla mientras el audio/texto va al proveedor.

## Qué hace cada proveedor

| | Deepgram | OpenAI |
|---|---|---|
| Reconocimiento | Nova-3 (`/v1/listen`) | `gpt-transcribe` (`/v1/audio/transcriptions`) |
| Traducción de texto | No ofrece: se usa ML Kit local ya descargado | `gpt-4o-mini` (chat completions) |
| Voz base | Aura-2 es-mx femenina/masculina o en (`/v1/speak`), convertida a la voz clonada | Flujo local texto→voz clonada (su `/v1/audio/speech` se retira el 2027-01-06) |
| Precio público (2026-12-16) | Nova-3 grabado 0,0043 USD/min; Aura-2 0,030 USD/1000 caracteres; crédito inicial 200 USD según su página | gpt-transcribe 0,0045 USD/min; gpt-4o-mini 0,15/0,60 USD por millón de tokens |

Modelos con retirada anunciada que **no** se usan: OpenAI `whisper-1`,
`gpt-4o-transcribe`, `gpt-4o-mini-transcribe` (2027-02-26) y `tts-1`,
`tts-1-hd`, `gpt-4o-mini-tts` (2027-01-06).

Flujo por frase: grabar o escribir → reconocimiento del proveedor elegido →
traducción → lectura con la voz clonada → escuchar / exportar WAV-M4A-OGG /
enviar al micrófono (SoundBoard/Shizuku), con tiempo medido. No es tiempo
real continuo: cada frase tarda unos segundos según la red.

## Comprobación en el dispositivo

Nada se ha probado con una clave real. Para comprobar: desbloquear
externos, pegar la clave propia de cada proveedor, «Probar conexión»,
consentir el envío, grabar una frase en español con destino inglés con
Deepgram y repetir la misma con OpenAI, comparar texto, traducción, tiempo
y voz; después bloquear externos y confirmar que ONLINE ya no envía nada.
