# MicMask Fork Alpha v2.1.4

**Cambio de voz con IA en tiempo real, directamente en Android.**

Este repositorio es un **fork de [Taocrypt/MicMask](https://github.com/Taocrypt/MicMask)**, el proyecto original. Conserva su motor de conversión de voz y añade las funciones enumeradas abajo. Licencia **GPL-3.0**: ver [LICENSE](LICENSE) y [NOTICE.md](NOTICE.md).

Español | [English](README.en.md)

<table>
<tr>
<td align="center"><img src="docs/images/cambiar-voz.jpg" width="100%"><br><b>Cambiar voz</b></td>
<td align="center"><img src="docs/images/transmitir.jpg" width="100%"><br><b>Transmitir</b></td>
</tr>
<tr>
<td align="center"><img src="docs/images/voz.jpg" width="100%"><br><b>Voz</b></td>
<td align="center"><img src="docs/images/ajustes.jpg" width="100%"><br><b>Ajustes</b></td>
</tr>
</table>

[![Versión](https://img.shields.io/github/v/release/Dujani/MicMask?label=versión)](https://github.com/Dujani/MicMask/releases/latest)
[![Licencia](https://img.shields.io/github/license/Dujani/MicMask)](LICENSE)

MicMask convierte tu voz en otro timbre en el propio teléfono y la envía al micrófono de juegos, llamadas y chats de voz. La otra persona escucha la voz convertida.

## Por qué MicMask

- **Sin root**: mediante [Shizuku](https://shizuku.rikka.app/) se inyecta la voz con permisos de shell.
- **Sin máquina virtual ni contenedor**: la aplicación destino se abre normalmente.
- **IA local en tiempo real**: conversión RVC con ONNX Runtime en el teléfono; la grabación no se sube para convertirla.
- **Baja latencia**: el proyecto original midió unos 300 ms de extremo a extremo en Snapdragon 8 Gen 3 en modo estándar; el resultado depende del teléfono y de la aplicación destino.
- **Código abierto y gratuito**: GPL-3.0, sin suscripción ni compras dentro de la aplicación.

## Idiomas

La interfaz está traducida a **español, inglés, portugués, francés, alemán, italiano, japonés, coreano, ruso, árabe y chino simplificado**. En **Ajustes → Idioma**, **Automático** adapta la aplicación al idioma del teléfono; si ese idioma no está disponible, usa inglés. También puedes elegir cualquier idioma manualmente por su nombre nativo. El árabe usa dirección de derecha a izquierda.

## Lo implementado en este fork

1. **Español completo**: interfaz, guías, manual, sonidos y mensajes en español.
2. **Diseño Normal/Avanzada**: grafito, carmesí y verde neón, hexágonos y cambio de modo junto a IA.
3. **Texto con voz clonada**: Piper, Pocket y Chatterbox, además de la voz del sistema, convertidos con la voz elegida.
4. **Clonación local**: grabadora guiada, perfiles con consentimiento, comparación A/B, presets y calibración.
5. **Importador universal**: ZIP y formatos de modelo detectados por cabecera, con validación y progreso real.
6. **Descargar voces**: catálogo y fuentes añadibles, descarga e importación automática dentro de la aplicación.
7. **Extraer timbre**: desde audio o vídeo universal, elección de pista y mejor tramo limpio.
8. **Análisis de voz**: Whisper, CAM++, ECAPA-TDNN, WeSpeaker y pyannote; acento probable con motores usados.
9. **Agregar IA localmente**: compatibilidad, peso, RAM estimada y aviso de lentitud/calor antes de activar.
10. **Traducción local**: ML Kit u Opus-MT seleccionables, con Whisper descargable.
11. **ONLINE**: Deepgram y OpenAI seleccionables, claves cifradas y bloqueo de servicios externos.
12. **NUBE**: Casa, Rentado o Sin servidor, con backend propio.
13. **Descargas dentro de la aplicación**: un toque, progreso real 0–100, reanudables y sin volver a descargar modelos verificados.
14. **Actualizaciones**: aviso de la versión del proyecto original y actualización de este fork con descarga solo al aceptarla.
15. **Icono No. 19**: M de ecualizador carmesí a verde en hexágono, sin fondo ni contornos blancos.
16. **Publicación en el repositorio**: versiones de este fork publicadas para detectarlas y descargarlas desde la aplicación.
17. **Multidioma No. 20**: adaptación automática al idioma del teléfono, selector manual y README en español.

## Funciones del proyecto original

- **Cambio de voz IA en tiempo real**: modos estándar y ahorro, ajuste de tono, índice de recuperación, umbral de silencio, hilos y cambio de voz durante el uso.
- **Aceleración**: vocoder ORT, NEON fp16 o NPU según el dispositivo; HuBERT puede usar NPU cuando es compatible.
- **Prueba de rendimiento**: mide el teléfono y elige la configuración rápida compatible.
- **Importación de voces**: repositorios de modelos, RVC `.pth` + `.index` y ONNX compatible.
- **Alcance**: detección automática de la aplicación que graba o selección manual.
- **Cambio de voz normal y tarjeta de sonido virtual**: efectos, presets, ecualizador y paquetes de sonidos.
- **Conversión de archivos**: audio completo, exportación o envío al micrófono.
- **Ventana flotante**: modos, presets y rendimiento sin salir del juego o chat.
- **Modo normal sin Shizuku**: reproducción por altavoz, usando auriculares para evitar eco.
- **Actualización dentro de la aplicación** y tutorial integrado.

## Capturas

Las cuatro capturas principales se muestran al inicio: Cambiar voz, Transmitir, Voz y Ajustes.

## Descarga

Descarga la versión más reciente desde [GitHub Releases de este fork](https://github.com/Dujani/MicMask/releases/latest). La aplicación también puede avisar cuando exista una actualización y descargarla solo si aceptas.

## Inicio rápido

1. Instala MicMask, lee el aviso inicial y concede el permiso de micrófono.
2. Instala e inicia Shizuku; en MicMask elige el modo Shizuku y autoriza el acceso.
3. Descarga una voz desde un repositorio de confianza o importa tu modelo.
4. Elige la voz, ajusta el tono y pulsa **Iniciar**.
5. Abre el juego, llamada o chat de voz y habla con auriculares.

Consulta el [manual](docs/manual.md) para parámetros y solución de problemas.

## Requisitos

| Elemento | Requisito |
| --- | --- |
| Android | 8.0 o superior; inyección con Shizuku desde Android 10 |
| Arquitectura | arm64-v8a |
| Procesador | Snapdragon o Dimensity recientes recomendados; equipos modestos pueden necesitar el modo ahorro |
| Otros | Shizuku para inyección en tiempo real y auriculares recomendados |

## Limitaciones conocidas

- La latencia y la compatibilidad dependen del teléfono, del modelo y de la aplicación destino; deben comprobarse en el dispositivo real.
- Los modelos cuantizados pueden perder algo de calidad frente a un ordenador.
- Sin auriculares puede producirse eco o acoplamiento.
- Algunas políticas de audio del fabricante impiden la inyección; queda el modo normal por altavoz.
- Shizuku iniciado por depuración inalámbrica debe volver a iniciarse tras reiniciar el teléfono.

## Modelos

MicMask **no incluye modelos de voz**. Descárgalos de repositorios de confianza o importa los tuyos. Usa solo tu voz o voces para las que tengas autorización. Los modelos base y opcionales se descargan dentro de la aplicación cuando los eliges.

## NPU y aceleración

Según el procesador, parte de la inferencia puede pasar a la NPU Snapdragon o Dimensity. La aplicación comprueba la compatibilidad y vuelve a CPU si la aceleración falla o no mejora el resultado. Algunos componentes NPU se descargan por separado con tu consentimiento y se verifican antes de usarse. Los datos de medición del proyecto original están en [testapps/perftest/results](testapps/perftest/results/README.md).

## Compilar desde el código

```sh
./gradlew :app:assembleDebug
```

Requiere JDK 17 y Android SDK. Los archivos y contraseñas de firma nunca deben guardarse en el repositorio.

## Créditos

Proyecto original: [Taocrypt/MicMask](https://github.com/Taocrypt/MicMask). Dependencias y proyectos de referencia: RVC, MeanVC2, GPT-SoVITS, FCPE, Alkove, LiteRT, ONNX Runtime, Shizuku, Haze y Miuix. Las declaraciones completas están en [NOTICE.md](NOTICE.md).

## Aviso

Uso educativo y de entretenimiento. No lo uses para suplantar a otra persona, estafar, acosar ni cometer actos ilegales. Obtén autorización antes de usar la voz o el modelo de otra persona e identifica el contenido sintético cuando la ley lo exija.

## Licencia

[GPL-3.0](LICENSE). Declaraciones del proyecto original y de terceros en [NOTICE.md](NOTICE.md).
