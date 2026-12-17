# Local sólido (fase 5, es.5)

Rama `fase5-local-solido` desde fase C (`62c96f2`). Entrada: Voz → Más →
**Local sólido**. Todo reutiliza piezas existentes; sin botones decorativos.

## Implementado

- **Grabadora guiada de clonación**: guion de lectura en español (5 frases),
  grabación con `Recorder` (nivel y pico reales en pantalla, aviso de
  saturación), varias tomas con análisis real por toma (duración, ruido de
  fondo estimado por percentil de energía, señal/ruido, fracción saturada,
  puntuación 0–100), escucha y borrado por toma, elección automática de la
  mejor y envío de esa toma —con silencios inicial/final recortados— al
  extractor MeanVC2 existente para la huella. Si el codificador de hablante
  no está descargado o falta el consentimiento, abre Extraer voz, donde la
  descarga es de un toque automática.
- **Perfiles de voz autorizados**: nombre + voz activa + consentimiento
  explícito obligatorio, guardados localmente; borrar perfil.
- **Comparador A/B**: A = mejor toma original, B = último resultado de
  Cambiar voz de archivo; si falta B abre esa pantalla. Reproducción con
  `VoicePreviewPlayer`.
- **Presets por juego/app**: guarda tono/índice/protección actuales con la voz
  activa para COD Mobile, WhatsApp, etc. (texto libre) y los aplica de un
  toque con los ajustes reales del ViewModel.
- **Calibración de tono**: F0 medio medido por autocorrelación en la mejor
  toma (o «sin medir»), tono objetivo ajustable, semitonos sugeridos y
  aplicación real con `setAiSemis`.
- **Panel de rendimiento**: latencia real solo con directo activo
  (`MicInjector.perfEst`), memoria real del dispositivo, temperatura de
  batería real; lo no leíble se muestra «sin medir», nunca inventado.
  «Actualizar medición» escribe la línea `UI-MEDICION` en el registro para
  la medición ADB autorizada, sin datos personales.
- i18n es/en completo (2424/2424, 72 claves nuevas), versión es.5/210,
  pruebas unitarias de la lógica pura (`LocalStudioTest`, 8 casos).

## Pendiente, con causa

- **NPU/Shizuku en el panel**: quedan «sin medir» en la línea UI-MEDICION;
  la rama de interfaz ya registra esos campos y se unifican al fusionar
  ramas, para no duplicar fuentes de estado.
- **Aplicar preset cambia ajustes, no la voz**: cambiar de voz sigue en la
  lista de voces; el preset guarda qué voz usaba como referencia visible.
- **Latencia por aplicación** (COD Mobile/WhatsApp/llamada): solo se confirma
  con la medición ADB/Shizuku autorizada en el RedMagic durante uso real.
- Nada probado en dispositivo; firma temporal de CI, no instala encima de la
  oficial.
