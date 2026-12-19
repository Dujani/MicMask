# Manual completo en español de MicMask (fork Dujani)

> Versión del fork: 2.1.4-alpha.13-es.51 (No. 51). Este documento es el manual
> completo en español del fork. Dentro de la aplicación se lee en
> **Ajustes → Otros → Tutorial de uso**, con buscador: escribe una palabra
> (por ejemplo «descargas», «nube» o «privacidad») y solo se muestran los
> apartados que la contienen, sin importar mayúsculas ni acentos; borra el
> texto para volver al manual entero. El manual funciona sin conexión: va
> incluido en la APK y en español nunca se sustituye por una versión de red.
>
> La fuente que se empaqueta en la APK es `docs/manual.es.md`; este archivo
> (`docs/manual-es.md`) contiene el mismo contenido completo. Al editar uno,
> hay que aplicar el mismo cambio en el otro y subir el número
> `manual-rev` de la cabecera.

## Índice del fork

1. [Voz: cambiar, ajustar y comprobar](#voz-cambiar-ajustar-y-comprobar)
2. [Extraer timbre y extraer voz](#extraer-timbre-y-extraer-voz)
3. [Descargas: voces, modelos y fuentes](#descargas-voces-modelos-y-fuentes)
4. [Online: proveedores con tu clave](#online-proveedores-con-tu-clave)
5. [Nube: Casa, Rentado o Sin servidor](#nube-casa-rentado-o-sin-servidor)
6. [Actualización del fork y del proyecto original](#actualización-del-fork-y-del-proyecto-original)
7. [Diagnóstico: qué mirar cuando algo falla](#diagnóstico-qué-mirar-cuando-algo-falla)
8. [Seed-VC solo en servidor](#seed-vc-solo-en-servidor)
9. [Privacidad: qué sale del teléfono y qué no](#privacidad-qué-sale-del-teléfono-y-qué-no)

Las secciones base del proyecto original (primeros pasos, modo de
funcionamiento Shizuku/ROOT, cambio de voz con IA en tiempo real, importar
voces, ventana flotante, transmitir, problemas frecuentes y exportación de
registros) siguen en el manual incluido en la aplicación, antes de estas
secciones del fork.

---

## Voz: cambiar, ajustar y comprobar

1. Elige la voz en la pestaña **Voz** (toca **Usar**; la activa se marca
   **Activa**) y en **Cambiar voz** toca **Iniciar**. Habla con auriculares:
   con altavoz es fácil que haya eco y pitidos.
2. **Índice** (0–1, habitual ≈0,30) controla cuánto se parece el timbre al de
   la voz elegida; **protección de consonantes** (habitual ≈0,33) cuida las
   consonantes. Los deslizadores de Cambiar voz actúan en vivo sobre la voz
   en directo; los de Archivo solo afectan a los archivos generados.
3. Antes de una llamada, mantén pulsado **Mantén pulsado para grabar una
   vista previa**, di una frase y escúchala. Los **Samples** de cada voz se
   generan con el modelo y el índice propios de esa voz; si la fuente traía
   samples originales, se reproducen tal cual y se etiquetan como
   **Original**.
4. **Eliminar** borra la voz definitivamente, sin residuos. **Descargar de
   nuevo** la borra por completo y la vuelve a descargar con sus samples;
   si no hay fuente guardada, te pedirá el enlace.
5. La latencia cero no existe: en un Snapdragon 8 Gen 3 el nivel estándar
   medido ronda los 300 ms. Si la línea de estado marca retraso alto,
   ejecuta la **Prueba de rendimiento** y revisa el apartado de diagnóstico.

## Extraer timbre y extraer voz

- **Extraer timbre** crea una voz a partir de un audio o vídeo tuyo: elige
  el archivo, la pista si hay varias, y la aplicación busca el tramo limpio
  más largo. Con MeanVC2 no hace falta entrenar en el teléfono; entrenar un
  RVC completo en el teléfono no es realista, para eso importa un ZIP ya
  entrenado o usa un servidor.
- **Extraer voz** acepta audio, vídeo y archivos comprimidos: ZIP, TAR y GZ
  se detectan y se adaptan con inventario de su contenido; 7z y RAR se
  muestran como **PRÓXIMAMENTE** en rojo con el motivo, sin fingir que se
  abren.
- Si importas un ZIP de dataset (muchos audios de entrenamiento y ningún
  modelo), la aplicación lo explica en un diálogo completo y ofrece **Ir a
  Extraer timbre**; no es un error truncado ni se pierde el archivo.
- Usa solo voces para las que tengas autorización. El acento que muestra el
  análisis es **probable**, no una certeza, y ninguna clonación es el 100 %.

## Descargas: voces, modelos y fuentes

1. En **Descargar voces** puedes añadir fuentes y enlaces; lo descargado se
   importa automáticamente. Varias descargas pueden ir a la vez, con cola,
   en segundo plano y con barras 0–100 sincronizadas con porcentaje, MB,
   velocidad y tiempo restante reales: sin parpadeos ni 100 anticipado.
2. **Cancelar** aparece donde estaba **Descargar**, detiene solo esa
   descarga y borra su archivo parcial sin residuos. Nada se descarga dos
   veces: Whisper, Opus-MT, modelos base y análisis comparten una única
   descarga.
3. Si faltan modelos base, usa **Reparar** (recomendado) o **Descargar**
   para una reinstalación limpia. Cada descarga verifica su huella; si la
   verificación falla, se dice con el error completo y no se instala nada
   a medias.
4. Las descargas de voces también traen los samples originales de la página,
   repositorio o ZIP cuando la fuente los expone; si no los expone, se
   declara y quedan los generados localmente, etiquetados.

## Online: proveedores con tu clave

- **ONLINE** trabaja con proveedores reales (Deepgram, OpenAI y el equipo
  multiproveedor) usando **tus** claves, guardadas cifradas por proveedor
  con Keystore. Cada tarjeta muestra si es gratuito, su cuota y su precio,
  con **Probar conexión** y parada antes de pagar: nada se cobra sin que lo
  aceptes.
- El catálogo de endpoints **no** son agentes utilizables: sin una clave
  compatible guardada no hay agente que responda, y la aplicación lo dice
  sin inventar cuota. El repositorio no contiene tokens.
- **FreeLLMAPI** interno: al activar el interruptor, el motor arranca dentro
  de MicMask, detecta los agentes de tus claves guardadas y, si uno se
  queda sin tokens, pasa automáticamente al siguiente. Apagado, el motor se
  detiene y tus proveedores quedan como antes. El audio sigue yendo al
  proveedor que elijas; el texto y el análisis pueden ir por FreeLLMAPI.
- Antes de enviar nada se respeta el consentimiento y se muestra quién
  procesa qué. Si un proveedor devuelve 401, 429 o un error 5xx, se muestra
  el error real, no un mensaje genérico.

## Nube: Casa, Rentado o Sin servidor

- **NUBE** tiene tres modos: **Casa** (tu servidor en tu red), **Rentado**
  (un servidor que contratas) y **Sin servidor** (todo local). Cada módulo
  de servidor muestra su estado real de instalación, GPU, RAM y latencia
  medida; sin servidor se dice «sin servidor», sin simular.
- La dirección y la clave de tu servidor se guardan cifradas. Se exige
  HTTPS salvo en red local, con aviso. Sin servidor no hay procesamiento
  24/7 con la aplicación cerrada: eso requiere tu servidor encendido.
- Traducción, análisis y generación en nube solo ocurren con tu
  consentimiento y con vista previa de lo que se envía cuando aplica.

## Actualización del fork y del proyecto original

1. La aplicación detecta la versión nueva al abrir, al volver a primer plano
   y periódicamente, también con la aplicación ya abierta, aunque se salten
   números de versión. El diálogo aparece en la interfaz principal.
2. Nada se actualiza solo: el diálogo ofrece **Descargar** y **Descargar en
   segundo plano**, con progreso 0–100, bytes, velocidad y tiempo estimado
   en el diálogo y en la notificación. Al terminar se ofrece **Instalar**;
   solo se instala si aceptas. Los errores se muestran completos.
3. Se avisa tanto de las versiones de este fork como de las del proyecto
   original. Las notas oficiales se traducen al idioma activo con ML Kit,
   con **Ver original** a un toque y caché; si la traducción falla, se
   muestra el original con el error completo.
4. Antes de actualizar puedes hacer copia de seguridad en **Ajustes →
   Otros → Copia de seguridad y restauración**; guárdala fuera de
   `Android/data` (por ejemplo en Descargas) para que sobreviva a una
   desinstalación. Instalar encima conserva voces y ajustes.
5. Al abrir tras actualizar, el diálogo de novedades se muestra una sola
   vez por versión, con **Aceptar**.

## Diagnóstico: qué mirar cuando algo falla

1. **Línea de estado de rendimiento**: retraso, bloques perdidos y carga por
   etapa. Si el retraso medido con RVC es de 2500 ms o más, aparece
   **Probar MeanVC2**.
2. **Autocomprobación**: en Ajustes → Otros → Registros puedes exportar el
   paquete de registros con título y descripción del problema (mínimo 20
   caracteres válidos, sin relleno repetido). Incluye registros de la
   aplicación y, con Shizuku/ROOT, logcat filtrado; nunca grabaciones.
3. Si la otra parte no oye la voz cambiada: comprueba que Iniciar sigue
   activo, que la aplicación de destino no quedó fijada al micrófono real
   (Bluetooth) y que no estás en altavoz con eco. Notas de voz seguidas ya
   no deberían soltar la inyección.
4. Si una descarga falla, el error completo y la causa (red, huella,
   espacio) se muestran en la propia tarjeta; reintentar no duplica la
   descarga. Si la actualización no se detecta, abre **Ajustes → Otros →
   Acerca de MicMask → Buscar actualizaciones** y revisa la conexión.
5. El diagnóstico ampliado de la No. 51 (informe en un toque con estado de
   voz, descargas, online, nube y actualización) se documenta en
   `docs/no51-diagnostico-seedvc.md`; hasta que esté comprobado en el
   dispositivo, cualquier apartado sin capacidad real se muestra como
   **PRÓXIMAMENTE** en rojo con el motivo.

## Seed-VC solo en servidor

- Seed-VC es un motor de conversión de voz que en este fork se plantea
  **solo en servidor** (Casa o Rentado), no dentro del teléfono: su coste
  de cálculo y memoria no encaja con el cambio de voz en tiempo real en el
  dispositivo, y no se promete latencia de llamada con él.
- Cuando esté disponible, se elegirá desde NUBE como un módulo más, con su
  estado real de instalación, GPU/RAM del servidor y latencia medida de ida
  y vuelta. Sin servidor configurado se mostrará como **PRÓXIMAMENTE** en
  rojo con el motivo, igual que el resto de funciones sin capacidad real.
- El audio que se envíe a Seed-VC saldrá del teléfono hacia **tu** servidor;
  revisa el apartado de privacidad antes de activarlo. El diseño y los
  criterios de aceptación están en `docs/no51-diagnostico-seedvc.md`.

## Privacidad: qué sale del teléfono y qué no

- **Local por defecto**: el cambio de voz con IA, la extracción de timbre
  con MeanVC2, la traducción con ML Kit/Opus-MT y los samples se procesan
  en el teléfono. Las grabaciones no se suben.
- **Sale solo si tú lo activas**: ONLINE envía el audio o texto al proveedor
  cuya clave guardaste; NUBE envía al servidor que configuraste; FreeLLMAPI
  interno enruta texto y análisis a los agentes de tus claves. Cada envío
  respeta el consentimiento y declara quién procesa.
- **Claves**: se guardan cifradas con Keystore, nunca van a ningún
  repositorio ni se muestran en registros. La copia de seguridad no incluye
  modelos, grabaciones, registros ni consentimientos.
- **Actualizaciones y manual**: buscar actualizaciones consulta el
  repositorio del fork y el oficial; el manual en español va incluido en la
  APK y no se descarga. Las estadísticas anónimas, anuncios y comentarios
  se explican en **Ajustes → Otros → Explicación de privacidad**.
- **Voces de terceros**: usa solo modelos con autorización del titular de la
  voz. Está prohibido suplantar a otras personas, estafar o acosar.
