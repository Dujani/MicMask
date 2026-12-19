# No. 51 frente A: diagnóstico por aplicación

Pantalla «Diagnóstico por aplicación» (Ajustes → Ayuda en diseños, y Ajustes
clásicos → Otro), para WhatsApp, Discord, Telegram, COD Mobile y llamada
normal. Reutiliza los destinos de `AutoAppRules.TARGETS`.

## Qué muestra (estado real, leído al abrir/actualizar/volver a la app)

- Modo de ejecución (Shizuku / ROOT / normal / sistema) y estado real de
  Shizuku directo de su API: no instalado, servicio parado, anterior a v11,
  sin permiso, no oficial bloqueado o shell sin `MODIFY_AUDIO_ROUTING`
  (registros existentes de `ShizukuCompatGate`/`ShellRouteGate`).
- Cambio de voz en vivo sí/no y latencia **medida** por el motor
  (`MicInjector.perfEst`) solo si está activo con bloques de inferencia;
  si no, «sin medir». Nunca se estima.
- Por destino: instalada y versión (la llamada normal no tiene paquete),
  micrófono objetivo (alcance automático, seleccionada en Aplicaciones
  objetivo, suministro en proceso, o no seleccionada) y último resultado.

## Prueba guiada y persistencia

Cada destino trae pasos numerados y botón para abrir la aplicación. El
resultado (Funcionó / Parcial / No funcionó + nota opcional) lo registra el
usuario: MicMask no puede oír lo que escucha la otra persona. Se guarda en
`Prefs.main` (`app_diag_v1`, máximo 100, nota máxima 500 caracteres) con la
foto de Shizuku/micrófono/latencia de ese momento. Historial visible y
borrable con doble toque.

## Informe sin secretos

Compartir / exportar `.txt` / copiar. Solo versión, dispositivo, estados,
resultados y notas saneadas (posibles claves/tokens/contraseñas escritos en
la nota se ocultan al guardar y al exportar). Ninguna clave de MicMask se
lee para el informe.

## Límites honestos

- No prueba nada por sí solo: sin la comprobación del usuario en la otra
  aplicación no hay resultado, y la pantalla lo dice.
- La llamada normal del operador puede no admitir la voz cambiada: la
  aplicación de teléfono del sistema no se puede elegir como objetivo.
- La latencia es la estimada por el motor en vivo, no una medición
  extremo a extremo con grabación externa.
- Textos nuevos solo en español e inglés; el resto de idiomas cae a inglés
  por la cadena existente de `I18n`.
