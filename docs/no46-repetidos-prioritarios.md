# No. 46 — Repetidos prioritarios visibles (es.46 / vc251)

Base No. 45 (`d2ab5e3`). Rama `fase46-repetidos-prioritarios`.
Auditoría de repetidos 2026-12-19, puntos A1–A5, A11, A28, A29, A38,
A41, A42, A44, A59, A60. No se adelanta el resto de la lista A (No. 47)
ni el código interno B (No. 48–49). Repetidos intencionales intactos.

## Inventario y decisión por pestaña (A1)

Cada pestaña pintaba dos cuerpos apilados: resumen de diseño y página
clásica completa debajo, con controles duplicados y semántica distinta.
Inventario control por control (resumen):

- **Cambiar voz**: diseño = héroe, entorno, tiles, sliders, monitor,
  CTA, fila inferior. Clásico único = IA/Normal/Tarjeta, tarjeta de
  estado con guardas/grabación/clip, tono/ganancia/post-FX, Avanzado IA
  completo, voces locales, modelos base, repositorio, «Más», Normal y
  Tarjeta completos. Todo eso sigue en el mismo scroll como secciones
  del único cuerpo; se retiran solo los duplicados (segundo
  Iniciar/Detener de la tarjeta clásica, héroe pulsable, sliders
  clásicos de índice/protección, tile Monitorización duplicado).
- **Transmitir**: diseño = QR/código, enviar/recibir, escaneo/enlace
  muertos, códec falso de 3 opciones. Clásico único = envío real
  (descubrimiento, guardados, QR, manual), recepción detallada,
  avanzado y Tailscale. Quedan QR/resumen + accesos sin duplicado y las
  secciones únicas debajo; códec solo en Avanzado (A11).
- **Voz**: diseño = biblioteca de voces; clásico = samples + SoundBoard.
  Eran complementarios: un solo cuerpo biblioteca → samples → SoundBoard.
- **Ajustes**: diseño = bloqueo de externos (único) + atajos; clásico =
  grupos completos. Un solo cuerpo: tarjeta de externos + atajos +
  grupos. Los atajos repetidos de Ajustes son No. 47, no se adelantan.

Diseños 1–30, Personalización y héroe 3D intactos; el héroe pasa a ser
estado visual y el CTA el único Iniciar/Detener (A2), para el submodo
IA/Normal/Tarjeta elegido y con guardas (otro modo, medición, altavoz
sin Shizuku, sin voz). Avanzada: un solo botón, nunca Iniciar y Detener
a la vez. Un solo interruptor de escucha por pantalla: ALTAVOZ (A3).

## A4/A5 Índice/Protección

Los sliders de Cambiar voz escribían los ajustes de **archivo**
(`indexRate/protect`, protección 0–1). Ahora controlan el **en vivo**
(`ai_index/ai_protect`, protección 0–0,5 con 0,5 = apagada), etiquetados
EN VIVO; los de archivo quedan solo en Archivo. Sin migración de valores.

## A28/A29 Descargas sin duplicar

- GPT-SoVITS: fuera el botón heredado de su pantalla; el catálogo de
  abajo es el único Descargar ahí. Cancelar desde el catálogo ahora sí
  cancela (antes seguía y podía terminar con éxito); parcial reanudable.
- Piper/Pocket/Chatterbox: guarda cruzada catálogo ↔ Texto a voz
  clonada (no se lanza la segunda descarga del mismo paquete), estado
  refrescado en ambos sentidos y cancelar en TTS cancela el trabajo de
  verdad (Pocket es un solo fichero). Importador dice «Abrir».

## A38/A41/A42/A44 Online, NUBE, Traducción

- Idiomas Desde/Hacia: un solo par compartido; cualquier cambio escribe
  `tr_/on_/cl_` y actualiza los tres estados. Sin pérdida al actualizar.
- Consentimiento: uno solo de sesión para Online y NUBE, no persistido;
  bloquear externos lo retira en ambos y desbloquear no lo restaura.
- Guardar clave: un solo campo (el multi-clave con identificación);
  la tarjeta del proveedor solo declara estado/probar/borrar. Guardar
  por esa vía ahora resincroniza agentes FreeLLMAPI.
- Proveedor: el Principal del equipo **es** el proveedor seleccionado
  (fuera el botón Seleccionar) y la tarjeta «Quién procesa» declara el
  resolutor único `EffectiveExecutor`: reconocimiento equipo si hay 2+
  ejecutables, texto FreeLLMAPI si activo, voz Aura-2 solo con Deepgram.

## A59/A60 Motor y QNN

- Motor fijo CPU/GPU/NPU: vocoder y HuBERT-NPU se muestran atenuados y
  no se pueden mover en silencio, con aviso; el ajuste guardado se
  respeta al volver a Automático. Nada se borra.
- Licencia QNN: exigida en toda vía (tarjeta NPU y Rendimiento),
  persistida una vez aceptada y comprobada dentro de `npuDownload()`;
  la etiqueta de Rendimiento dice si incluye GPU de verdad.

## Verificación

Tests `Fase46RepetidosTest` (11) + suite completa en Build CI; Visual CI
captura las 4 pestañas (`no46-pestana-0..3.png`) además de diseños.
Pendiente de Dujani en RedMagic: un solo cuerpo/Iniciar/Altavoz por
pestaña, sliders en vivo sin tocar archivo, códec, descargas/cancelar,
idiomas/consentimiento compartidos, clave única, Quién procesa, motor
fijo atenuado, licencia QNN en ambas vías, diseños 1–30/3D sin regresión.
