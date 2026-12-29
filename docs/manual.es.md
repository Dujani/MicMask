# Manual de uso de MicMask
<!-- manual-rev: 2026120233 -->

> Manual completo en español del fork 2.1.4-alpha.13-es.64 (No. 64, base oficial v3.0.2-alpha.4 integrada), incluido en la APK: en la app se lee en «Ajustes → Otros → Tutorial de uso», con buscador insensible a mayúsculas y acentos, y en español nunca se sustituye por una versión de red.
> La fuente que se empaqueta en la APK es `docs/manual.es.md`; `docs/manual-es.md` recoge las secciones del fork en el repositorio. Al editar las secciones del fork, hay que aplicar el mismo cambio en ambos archivos y subir el número `manual-rev` de esta cabecera.

## Índice

1. [Empieza en tres pasos](#empieza-en-tres-pasos)
2. [¿Cuál me conviene?](#cuál-me-conviene)
3. [Introducción](#introducción)
4. [Requisitos del sistema](#requisitos-del-sistema)
5. [Instalación y actualización](#instalación-y-actualización)
6. [Modo de funcionamiento](#modo-de-funcionamiento) (cómo llega la voz a otras aplicaciones)
7. [Tres formas de cambiar la voz](#tres-formas-de-cambiar-la-voz)
8. [Primer uso paso a paso](#primer-uso-paso-a-paso)
9. [Cambio de voz con IA en tiempo real](#cambio-de-voz-con-ia-en-tiempo-real)
10. [Importar voces](#importar-voces)
11. [Cambio de voz normal y tarjeta de sonido](#cambio-de-voz-normal-y-tarjeta-de-sonido)
12. [Ventana flotante](#ventana-flotante)
13. [Cambio de voz de archivos, texto a voz y paquetes de efectos de sonido](#cambio-de-voz-de-archivos-texto-a-voz-y-paquetes-de-efectos-de-sonido)
14. [Compartir y abrir con](#compartir-y-abrir-con)
15. [Transmitir](#transmitir) (intercambiar sonido con una computadora / otro teléfono)
16. [Usar en QQ / WeChat / juegos](#usar-en-qq--wechat--juegos)
17. [Cómo leer la línea de estado de rendimiento](#cómo-leer-la-línea-de-estado-de-rendimiento)
18. [Problemas frecuentes y solución](#problemas-frecuentes-y-solución)
19. [Exportar registros y enviar comentarios](#exportar-registros-y-enviar-comentarios)
20. [Apoyar con una donación](#apoyar-con-una-donación)
21. [Aviso legal y licencia de los modelos](#aviso-legal-y-licencia-de-los-modelos)
22. [Licencia de código abierto](#licencia-de-código-abierto)
23. [Voz: cambiar, ajustar y comprobar](#voz-cambiar-ajustar-y-comprobar)
24. [Extraer timbre y extraer voz](#extraer-timbre-y-extraer-voz)
25. [Descargas: voces, modelos y fuentes](#descargas-voces-modelos-y-fuentes)
26. [Online: proveedores con tu clave](#online-proveedores-con-tu-clave)
27. [Nube: Casa, Rentado o Sin servidor](#nube-casa-rentado-o-sin-servidor)
28. [Actualización del fork y del proyecto original](#actualización-del-fork-y-del-proyecto-original)
29. [Diagnóstico: qué mirar cuando algo falla](#diagnóstico-qué-mirar-cuando-algo-falla)
30. [Seed-VC solo en servidor](#seed-vc-solo-en-servidor)
31. [Privacidad: qué sale del teléfono y qué no](#privacidad-qué-sale-del-teléfono-y-qué-no)

---

## Empieza en tres pasos

Si es la primera vez que lo usas, sigue estos tres pasos y lee los detalles después.

1. **Instálalo**: descarga `MicMask-<versión>-android-arm64-v8a.apk` desde [GitHub Releases](https://github.com/Taocrypt/MicMask/releases/latest) e instálalo. Instala también [Shizuku](https://shizuku.rikka.app/) e inícialo siguiendo sus indicaciones (si tu teléfono ya tiene ROOT puedes no instalarlo; consulta [Modo de funcionamiento](#modo-de-funcionamiento)). Abre MicMask, ve a **Ajustes → Modo de funcionamiento**, elige «Modo Shizuku» (o «Modo ROOT») y toca Permitir en el cuadro de autorización que aparece.
2. **Prepara una voz (modelo)**: MicMask no incluye voces. En **Ajustes → Repositorio de modelos** añade un repositorio en el que confíes, vuelve a la barra inferior **Cambiar voz → Cambio de voz con IA** y descarga una voz en «Repositorio de modelos»; si ya tienes un archivo de modelo, toca «Importar modelo» o comparte el archivo con «Importar a MicMask» (si no puedes descargarlo en línea, puedes ir a la [página de descargas de recursos](https://micmask.taocrypt.com/resources/) del sitio oficial y descargar el modelo base y las voces desde un disco en la nube). Después de descargarla o importarla, tócala para seleccionarla.
3. **Toca Iniciar**: en **Cambiar voz → Cambio de voz con IA**, toca «Iniciar» en la tarjeta superior y luego cambia a WeChat, QQ o un juego y habla con normalidad: la otra persona oirá la voz ya cambiada. Si quieres escuchar primero el efecto, mantén pulsado «Mantén pulsado para grabar una vista previa», di una frase y suelta para reproducirla.

> La primera vez se recomienda tocar una vez «Prueba de rendimiento» (encima de la lista de voces locales) para que la app ajuste automáticamente los parámetros a tu teléfono. Latencia de referencia: en un Snapdragon 8 Gen 3, el nivel estándar medido es de unos 300 ms.

---

## ¿Cuál me conviene?

Primero mira dónde quieres cambiar la voz y luego ajusta la combinación de la tabla. El «modo de funcionamiento» decide cómo llega la voz a otras aplicaciones, la «forma de cambiar la voz» decide cómo suena, y «Transmitir» sirve para trabajar con una computadora u otro teléfono.

| Qué quieres hacer | Modo de funcionamiento | Forma de cambiar la voz / Transmitir | Qué más necesitas |
| --- | --- | --- | --- |
| Llamadas de voz y mensajes de voz en WeChat / QQ | Modo Shizuku o ROOT | Cambio de voz con IA (para ahorrar batería, cambio de voz normal) | Con altavoz es fácil que haya eco; se recomienda usar auriculares |
| Hablar por micrófono en juegos como Honor of Kings | Modo Shizuku o ROOT | Cambio de voz con IA | Se recomienda usar auriculares; si el rendimiento no alcanza, mira las dos últimas filas |
| Directos en TikTok, grabar vídeo, otras aplicaciones de grabación | Modo Shizuku o ROOT | Cambio de voz con IA / normal; para cantar, tarjeta de sonido virtual | — |
| Grabar la voz cambiada con la grabadora del sistema | Modo Shizuku o ROOT | Cambio de voz con IA | En algunos teléfonos vivo / iQOO no funciona; usa la fila siguiente |
| Grabadora del sistema de vivo / iQOO, aplicaciones que el sistema silencia al abrir el micrófono del teléfono | Teléfono: Shizuku / ROOT | Transmitir: el software de cambio de voz de la computadora (RVC, etc.) cambia la voz, MicMask para computadora la envía al teléfono y el teléfono solo activa «Recibir» ([uso 5](#8-formas-de-uso-dos-dispositivos--dónde-está-el-micrófono)) | Computadora con MicMask para computadora y software de cambio de voz, en la misma red o con conexión remota |
| Tu teléfono va lento y quieres que otro teléfono haga el cálculo | Este teléfono: modo Shizuku / ROOT / permisos del sistema | En el otro, activa «Cambiar la voz para la otra parte» en Avanzado; en este, activa «Recibir» + «Enviar» y tócalo ([uso 2](#8-formas-de-uso-dos-dispositivos--dónde-está-el-micrófono)) | El otro teléfono puede ejecutar el cambio de voz con IA; ambos en la misma red, o con conexión remota |
| Tu teléfono va lento y quieres que la computadora cambie la voz | Teléfono: Shizuku / ROOT | El teléfono activa «Enviar» + «Recibir» y se conecta a la computadora; el software de cambio de voz de la computadora lo procesa y lo devuelve ([uso 6](#8-formas-de-uso-dos-dispositivos--dónde-está-el-micrófono)) | Computadora con MicMask para computadora y software de cambio de voz como RVC |
| Usar el teléfono como micrófono con cambio de voz para la computadora | Cualquiera | El teléfono cambia la voz + «Enviar»; la computadora abre la recepción ([uso 3](#8-formas-de-uso-dos-dispositivos--dónde-está-el-micrófono)) | Computadora con MicMask para computadora (también hace falta VB-CABLE) o MicYou para computadora |
| Sin Shizuku y sin ROOT | Modo normal | Grabar una frase y reproducirla (por altavoz) | La otra persona oirá también tu voz original; el efecto es limitado |
| Teléfono con ROOT donde shell no tiene permisos de audio (p. ej., algunos Xiaomi con Android 11) | Modo de permisos del sistema (instala el módulo de MicMask) | Cambio de voz con IA / normal | Magisk / KernelSU / APatch |

---

## Introducción

MicMask es un **software nativo de cambio de voz con IA en tiempo real para Android**. Convierte localmente tu voz en otra en tiempo real y la envía directamente al micrófono de aplicaciones como QQ, WeChat y juegos, de modo que la otra persona oye la voz ya cambiada.

Características principales:

- **Sin Root**: con ayuda de [Shizuku](https://shizuku.rikka.app/) envía la voz directamente al micrófono de otras aplicaciones; en teléfonos con ROOT tampoco hace falta instalar Shizuku (modo ROOT, módulo de permisos del sistema).
- **Sin máquinas virtuales ni contenedores de clonación**: la aplicación de destino se instala y se abre con normalidad.
- **Inferencia de IA realmente local**: basada en la conversión de voz RVC, con ONNX Runtime ejecutándose en la CPU del teléfono; las grabaciones no se suben a ningún servidor.
- **Latencia**: en un Snapdragon 8 Gen 3, el nivel estándar medido es de unos 300 ms.
- **Gratuito y de código abierto**: licencia GPL-3.0, código fuente público en GitHub.

Además del cambio de voz con IA en tiempo real, MicMask ofrece cambio de voz normal (subir/bajar el tono + efectos de timbre), tarjeta de sonido virtual, envío de paquetes de efectos al micrófono, cambio de voz de archivos, texto a voz y «Transmitir» (intercambio de sonido entre el teléfono y una computadora / otro teléfono).

---

## Requisitos del sistema

| Elemento | Requisito |
| --- | --- |
| Versión de Android | Para instalar se necesita Android 8.0 o superior; **el modo de inyección con Shizuku necesita Android 10 o superior** |
| Arquitectura del procesador | Solo **arm64-v8a** (ARM de 64 bits); no admite teléfonos de 32 bits ni emuladores x86 |
| Chip | El cambio de voz con IA en tiempo real exige bastante CPU; los dispositivos medidos son el Snapdragon 8 Gen 3 (nivel estándar, unos 300 ms) y el Dimensity 9400 / 9500 (con la NPU activada, la latencia de la línea de estado es comparable a la del Snapdragon 8 Gen 3, unos 610–690 ms). Con otros chips, ejecuta primero una «Prueba de rendimiento»; si no da abasto, usa el nivel de ahorro de 0,5 segundos, o usa «Transmitir» para que otro teléfono cambie la voz por ti |
| Espacio de almacenamiento | El instalador ocupa unas decenas de MB; cada voz necesita además decenas de MB; el modelo por frases para cambio de voz de archivos, unos 75 MB; el modelo de texto a voz se descarga por separado |
| Otros | La inyección en tiempo real necesita Shizuku, ROOT o el módulo de permisos del sistema; se recomienda usar auriculares |

> Desde la versión de prueba 2.1, en la plataforma Snapdragon el vocoder y HuBERT pueden pasarse a la NPU para acelerarlos (consulta [Parámetros avanzados](#parámetros-avanzados)); desde 2.1.4-alpha.7, en Dimensity (Android 12 o superior) el vocoder puede pasarse a la NPU, y después también HuBERT / el tono (en pruebas). Con todo activado, la latencia medida en la línea de estado es: Dimensity 9400 (MT6991) 688 ms en primer plano / 666 ms en segundo plano, Dimensity 9500 (MT6993) 682 / 668 ms, comparable al Snapdragon 8 Gen 3 (610–646 ms en primer plano); antes de activar la NPU era, respectivamente, 827–986 ms y 857 ms en primer plano. Otros chips usan solo la CPU. No se usa la GPU.

---

## Instalación y actualización

### Descargar e instalar

1. Abre [GitHub Releases](https://github.com/Taocrypt/MicMask/releases/latest).
2. Descarga el archivo llamado `MicMask-<versión>-android-arm64-v8a.apk`.
3. Abre el APK en el teléfono para instalarlo. Cuando el sistema avise de «origen desconocido», permite según las indicaciones que el navegador o el gestor de archivos instalen aplicaciones.

### Actualización dentro de la app

Abre **Ajustes → Otros → Acerca de MicMask**:

- **Buscar actualizaciones**: tócalo para buscar de inmediato; si hay una versión nueva se mostrará el contenido de la actualización y, al terminar la descarga, toca «Toca aquí para instalar».
- **Recibir versiones de prueba**: al activarlo se enviarán versiones de prueba alpha / beta / rc y versiones estables; las funciones nuevas llegan antes, pero pueden ser inestables; al desactivarlo solo se envían versiones estables.
- **Buscar al iniciar**: aunque lo desactives, se seguirán buscando actualizaciones obligatorias.
- **Espejos de descarga**: si no se puede conectar a GitHub, se medirá la velocidad y se elegirá un espejo automáticamente; también puedes añadir espejos manualmente aquí.

### Notas sobre la actualización

- Basta instalar encima para actualizar; las voces, los ajustes preestablecidos y la configuración se conservan.
- Si después de actualizar el cambio de voz en tiempo real se comporta de forma anómala, detén primero el cambio de voz y vuelve a iniciarlo (la nueva versión reiniciará el servicio de inyección). Si al salir de la app la voz sigue cambiada y no se detiene, toca **Ajustes → Otros → Detener la inyección**.

### Copia de seguridad y restauración

Antes de cambiar de teléfono, desinstalar y reinstalar o borrar los datos, puedes guardar en un archivo todo lo que has ajustado y restaurarlo después con un toque. Ubicación: **Ajustes → Otros → Copia de seguridad y restauración** (debajo de «Lista blanca de batería»).

- **Hacer copia en un archivo**: elige dónde guardarla (nombre de archivo predeterminado `MicMask-copia-AAAAMMDD-HHMM.zip`) y se generará un zip. El archivo solo existe donde tú elijas; **no se conecta a la red ni se sube**. Al desinstalar la app se borra su propio directorio, así que guárdalo en un directorio público como «Descargas» (o cópialo tú a una computadora / disco en la nube), no en `Android/data`.
- **Incluye**: todos los ajustes (parámetros de cambio de voz, parámetros avanzados de IA, modo de funcionamiento, ámbito de aplicación, ventana flotante, apariencia e idioma, ajustes de Transmitir y dispositivos guardados, ajustes de actualización, etc.), ajustes preestablecidos del usuario, direcciones de repositorios de modelos, alias / orden / fijados de voces, efectos de sonido añadidos por ti (los 9 efectos preestablecidos integrados no se copian; una instalación nueva ya los trae), registro de huella de voz (umbral de huella de voz y enfoque de huella de voz) y las «voces frecuentes» de texto a voz.
- **No incluye**: archivos de modelos y voces (ocupan mucho; después de restaurar, vuelve a descargarlos del repositorio de modelos o a importarlos; los nombres de voz, alias y demás ajustes se conservan y se enlazarán automáticamente cuando la voz vuelva), registros, informes de fallos, grabaciones, salidas del cambio de voz de archivos, caché del tutorial de uso, el complemento de conexión remota, ni estados que solo pertenecen a este teléfono como resultados de medición de velocidad, identificador del dispositivo local o consentimiento de privacidad (tras cambiar de teléfono, vuelve a medir la velocidad).
- **Restaurar desde un archivo**: elige el zip de copia anterior; primero se muestran la hora de la copia, la versión y un resumen del contenido y, tras confirmar, **sobrescribe** los ajustes, ajustes preestablecidos, efectos de sonido, huella de voz y voces frecuentes actuales de este teléfono (los modelos descargados no se ven afectados); al terminar, reinicia la app según las indicaciones. Si el cambio de voz está en marcha, se detendrá automáticamente antes.
- Al restaurar en una versión antigua una copia hecha con una versión nueva se avisará; los ajustes que la versión antigua no reconozca se ignorarán y el resto se restaurará con normalidad. Los archivos que no sean copias de MicMask o que estén dañados se rechazarán directamente, sin escribir nada.

---

## Modo de funcionamiento

Se cambia en **Ajustes → Modo de funcionamiento**. No se puede cambiar mientras el cambio de voz está en marcha; primero hay que desactivarlo.

El modo de funcionamiento decide cómo envía MicMask la voz cambiada al «micrófono» de aplicaciones como WeChat, QQ y juegos. Si puedes usar Shizuku o ROOT, no uses el modo normal.

### Modo Shizuku (recomendado)

- **Para quién**: teléfonos sin ROOT; casi todos los escenarios: llamadas de WeChat / QQ, micrófono en juegos, directos, grabación, etc.
- **Necesitas**: Android 10 o superior, e instalar e iniciar Shizuku.
- **Resultado**: la otra persona solo oye la voz cambiada, no la original. Admite **cambio de voz con IA en tiempo real, cambio de voz normal y tarjeta de sonido virtual**.

Pasos de preparación:

1. Instala Shizuku: descárgalo desde el [sitio oficial de Shizuku](https://shizuku.rikka.app/) o una tienda de aplicaciones (también puedes descargar la última versión desde un disco en la nube en la [página de descargas de recursos](https://micmask.taocrypt.com/resources/#shizuku) del sitio oficial de MicMask).
2. Inicia Shizuku:
   - **Android 11 o superior**: activa «Depuración inalámbrica» en las opciones de desarrollador, en Shizuku elige «Iniciar mediante depuración inalámbrica» y empareja siguiendo las indicaciones.
   - **Android 10**: hay que conectar una computadora y ejecutar con adb el comando de inicio que da Shizuku.
   - En teléfonos con Root también puedes iniciar Shizuku directamente con Root.
3. Vuelve a MicMask, toca **Ajustes → Modo de funcionamiento → Modo Shizuku** y elige Permitir en el cuadro de autorización de Shizuku que aparece.

> Tras iniciar Shizuku con depuración inalámbrica, **al reiniciar el teléfono hay que volver a iniciar Shizuku**. En algunos sistemas también se detiene al apagar el WLAN o desconectar la depuración inalámbrica, y hay que reiniciarlo.

Problemas frecuentes: tras reiniciar el teléfono el cambio de voz no responde → abre primero Shizuku y vuelve a iniciarlo; no aparece el cuadro de autorización → en la «Gestión de aplicaciones» de Shizuku, activa la autorización para MicMask.

### Modo ROOT

- **Para quién**: teléfonos que ya tienen ROOT (Magisk / KernelSU / APatch) y no quieren instalar Shizuku.
- **Necesitas**: permisos ROOT.
- **Cómo se usa**: **Ajustes → Modo de funcionamiento → Modo ROOT** y permite en el cuadro de autorización que muestra el gestor de ROOT. Las funciones son las mismas que en el modo Shizuku y, tras reiniciar el teléfono, no hay que hacer nada más.
- **ROOT: prioridad en primer plano para la inferencia** (solo se muestra en modo ROOT, activado por defecto): al arrancar el servicio de inyección, el proceso que hace la inferencia con IA se coloca primero en el grupo en primer plano del sistema (top-app) y luego baja a identidad shell. Así, al cambiar a otra aplicación, la inferencia sigue pudiendo usar los núcleos grandes y no se atasca por quedar en un grupo en segundo plano con solo núcleos pequeños. Si el sistema lo saca del grupo en primer plano, MicMask lo devuelve con ROOT (máximo 3 veces por minuto; si no puede, avisa una vez y no fuerza). Cambiar este interruptor se aplica la próxima vez que inicie el servicio de inyección.
  - Si el grupo original del proceso ya incluye todos los núcleos grandes, no se cambia de grupo (el registro dice que ya incluye núcleos grandes); tras ser movido, solo se devuelve si al nuevo grupo le faltan núcleos grandes.
  - **Protección térmica**: si durante el cambio de voz el control térmico del sistema llega a «grave» (o, sin dato térmico, la CPU llega a 48 °C o más), MicMask devuelve el proceso de inferencia a su grupo original para reducir el calor; cuando baja de «moderado» durante 60 segundos seguidos, puede volver al grupo en primer plano. En ese tiempo puede haber más tirones, es normal.
- Es una función experimental; si no funciona bien, vuelve al modo Shizuku.

### Modo normal (sin autorización)

- **Para quién**: quien de momento no tiene Shizuku ni ROOT y quiere probar el efecto.
- **Necesitas**: nada.

El cambio de voz y los efectos de sonido salen por el **altavoz**:

- El cambio de voz con IA y el normal pasan a ser un modo de grabación y reproducción de «**grabar una frase y reproducirla**»: mantén pulsado el botón para grabar una frase y, al soltar, se convierte automáticamente y se reproduce por el altavoz. En la ventana flotante también puedes mantener pulsado para grabar. Los «efectos posteriores» del cambio de voz con IA no tienen efecto aquí.
- La tarjeta de sonido virtual no está disponible.
- Como sale por el altavoz, **la otra persona puede oír también tu voz original**. Sirve para usarlo temporalmente cuando no hay condiciones para usar Shizuku.

### Módulo de MicMask (opcional en equipos con ROOT)

En la Release de cada versión se incluye `MicMask-<versión>-privapp-module.zip`; instálalo «desde almacenamiento local» en Magisk / KernelSU / APatch y reinicia el teléfono; también puedes leer completo el aviso legal en la página de descarga del módulo del sitio oficial (https://micmask.taocrypt.com/module/) y descargarlo allí. Al tocar «Descargar módulo» en el cuadro «Este teléfono no puede usar la inyección de Shizuku» se abre directamente esa página. El módulo ofrece dos funciones:

- **Modo de permisos del sistema**: para equipos donde shell no tiene permiso de enrutamiento de audio (por ejemplo, algunos Xiaomi con Android 11). Tras instalarlo, debajo de «Ajustes → Modo de funcionamiento» aparece el desplegable «Modo de permisos del sistema» (la primera vez que se detecta se activa automáticamente); la inyección se ejecuta en el propio proceso de la app y ya no hacen falta Shizuku ni su. En algunos sistemas hay que reiniciar una vez más para que surta efecto.
- **Suministro de sonido dentro del proceso (módulo 2.0)**: actívalo en «Ajustes → Modo de funcionamiento» y marca en «Aplicaciones de destino del suministro de sonido dentro del proceso» las aplicaciones cuya voz quieres cambiar (por defecto no hay ninguna marcada; si no marcas ninguna, se sigue usando la inyección normal). La voz cambiada se envía directamente al lugar donde estas aplicaciones leen la grabación.
  - **Tras marcarlas hay que reiniciar estas aplicaciones para que surta efecto**: el módulo solo se carga al iniciar la aplicación; las aplicaciones residentes en segundo plano como WeChat y QQ ya estaban en marcha antes de marcarlas y, si no se reinician, seguirán con la voz original. Al marcar o entrar en esa lista, MicMask enumerará las aplicaciones que «hay que reiniciar para que surta efecto»; toca «Reiniciar todo con un toque» para cerrarlas (necesita ROOT) y, al abrirlas de nuevo, surtirá efecto.
  - Si durante el cambio de voz hay una aplicación grabando pero no conectada, la línea de estado la nombrará y pedirá reiniciarla.
  - El antitrampas de los juegos puede detectar el código cargado dentro del proceso; antes de marcar un juego, piénsalo bien.
- **El módulo debe ser de la misma versión que la app**: tras actualizar la app, si debajo de «Suministro de sonido dentro del proceso (módulo)» o en la línea de estado aparece «La versión del módulo no coincide con la app», vuelve a instalar el zip del módulo de la misma Release y reinicia el teléfono (desde 2.1.1-alpha.23 el módulo es la compilación 3; desde 2.1.4-alpha.5, la compilación 4). Un módulo antiguo con una app nueva puede carecer de correcciones y mostrar estadísticas con caracteres corruptos.
- **Actualizar el módulo en el gestor** (desde la compilación 4): el módulo lleva una dirección de actualización; cuando en la lista de módulos de Magisk / KernelSU / APatch aparezca «Actualizar», **actualiza primero la app a la misma versión**, luego toca actualizar y reinicia (al instalarse, el módulo copia la app ya instalada en el teléfono). Los módulos de prueba solo avisan de actualizaciones de prueba y los estables solo de actualizaciones estables.
- **Protección contra quedarse en el arranque (desde la compilación 4)**: el módulo registra el proceso de cada arranque y, si hay un problema al arrancar, se retira automáticamente sin necesidad de entrar en modo seguro:
  - Si el arranque anterior **no se completó** (se quedó en la pantalla de arranque durante más de 45 segundos y luego se forzó el reinicio, o durante el arranque el proceso del sistema system_server / zygote se reinició repetidamente 2 veces o más), en el siguiente arranque el módulo **desactivará automáticamente «Permisos del sistema» y «Suministro de sonido dentro del proceso»** (no montará la aplicación privilegiada del sistema ni cargará el suministro de sonido dentro del proceso); el resto seguirá igual y el teléfono arrancará con normalidad. En Magisk, este paso surte efecto en ese mismo arranque, antes de que el propio Magisk «desactive todos los módulos y apague Zygisk a la tercera vez tras dos arranques incompletos seguidos».
  - Si tras desactivar estas dos cosas el arranque **sigue fallando**, en el siguiente arranque el módulo se **desactivará por completo** (en el gestor aparecerá como desactivado).
  - Si se queda siempre en la pantalla de arranque y los procesos del sistema se reinician repetidamente (se reinició 3 veces sin terminar de arrancar), el módulo **reiniciará el teléfono una vez por iniciativa propia** y en el siguiente arranque se tratará como arriba; como máximo 2 reinicios por iniciativa propia en 1 hora. Si está totalmente bloqueado sin moverse, no se reiniciará solo: tendrás que mantener pulsado el botón de encendido (o encendido + subir volumen) para forzar un reinicio.
  - Al abrir MicMask aparecerá «El arranque anterior fue anómalo y el módulo se degradó automáticamente», con la hora y una conjetura de la causa; puedes: **exportar registros para enviar comentarios**, **restaurar solo los permisos del sistema**, **restaurar solo el suministro de sonido dentro del proceso**, **restaurar todo** o **mantener desactivado**. Restaurar necesita autorización ROOT y surte efecto tras reiniciar el teléfono; se recomienda restaurar una sola cosa cada vez y confirmar que puede arrancar antes de restaurar la otra. Después también puedes volver a abrir este cuadro en «Ajustes → Modo de funcionamiento → Autorrescate del módulo». Al reinstalar el módulo en el gestor se restaura todo.
  - El módulo solo puede tratar problemas posteriores a que él mismo pueda ejecutarse: si se queda en una etapa anterior (núcleo, montaje de particiones) o la causa no está en MicMask (por ejemplo, dos Zygisk activados a la vez), seguirá haciendo falta el modo seguro del gestor; consulta [Problemas frecuentes](#se-queda-en-el-arranque--reinicios-infinitos-el-módulo-se-desactivó-solo).
- **El suministro de sonido dentro del proceso no se cargará en aplicaciones críticas del sistema** (desde la compilación 4): interfaz del sistema (SystemUI), pantalla de inicio, servicios de Google Play y sus procesos, marco de servicios de Google, Play Store, teléfono, gestión de llamadas, ajustes, controlador de permisos, pila de red, Bluetooth, NFC, proveedores de contenido del sistema, etc.; ya no aparecen en la lista de aplicaciones de destino, las ya seleccionadas se marcan en rojo pidiendo cancelarlas y el módulo también las saltará directamente.

---

## Tres formas de cambiar la voz

En la parte superior de la página **Cambiar voz** de la barra inferior puedes cambiar entre tres formas. **Solo se usa una a la vez**: si con el cambio de voz con IA activado cambias a la página «Cambio de voz normal» o «Tarjeta de sonido virtual», solo estás pasando de página; la página avisará de que «otro modo está en marcha» y el botón de inicio estará atenuado; para cambiar de forma, vuelve primero a la página original, detén, y luego inicia en la nueva; o toca directamente otra forma en la ventana flotante y cambiará en caliente automáticamente. Delante del título del segmento que está en marcha hay un punto pequeño. Los parámetros de las tres formas se guardan por separado y no se sobrescriben entre sí.

Truco: toca dos veces la pestaña actual de la barra inferior y la página volverá arriba y recogerá a su estado predeterminado el contenido expandido temporalmente (como «Expandir todo» en voces, ajustes avanzados y funciones experimentales); los grupos que hayas plegado en Ajustes mantendrán tu elección.

Si quieres «cambio de voz con IA + efectos como reverberación / ecualización», no hace falta activar dos formas a la vez: en la página de cambio de voz con IA, elige **Efectos posteriores** como «Cambio de voz normal» o «Tarjeta de sonido virtual» y, tras la salida de la IA, se aplicará otra capa con el efecto actual de esa página (consulta [Efectos posteriores](#efectos-posteriores)).

### Cambio de voz con IA

- **Para quién**: quien quiere convertirse en la voz de otra persona (de hombre a mujer, de mujer a hombre, una voz concreta); sirve para llamadas de WeChat / QQ, micrófono en juegos y directos.
- **Necesitas**: un modelo de voz (descargado del repositorio de modelos o importado por ti); cuanto mejor sea el rendimiento del teléfono, más fluido irá. Latencia de referencia: en un Snapdragon 8 Gen 3, el nivel estándar medido es de unos 300 ms.
- **Cómo se usa**: selecciona una voz → ajusta el «desplazamiento de tono» (una voz masculina con una voz femenina suele usar +12; mismo sexo, 0) → toca «Iniciar».
- **Problemas frecuentes**: se entrecorta → ejecuta primero la «Prueba de rendimiento» y, si sigue igual, elige en «Avanzado» el nivel de ahorro de 0,5 s, o usa Transmitir para que otro teléfono / una computadora cambie la voz por ti; se traga las primeras palabras → baja el «umbral de silencio». Más detalles en [Cambio de voz con IA en tiempo real](#cambio-de-voz-con-ia-en-tiempo-real).

### Cambio de voz normal

- **Para quién**: teléfonos con rendimiento normal que quieren un cambio de voz casi sin latencia (subir/bajar el tono, niña, hombre mayor, robot, etc.) sin necesitar parecerse a una persona concreta.
- **Necesitas**: ningún modelo.
- **Cómo se usa**: elige un ajuste preestablecido de línea de voz o ajusta tú el tono y el timbre → toca «Iniciar».
- **Problemas frecuentes**: suena parecido a la voz original → mira si elegiste el ajuste preestablecido «Voz original» y si el tono está en 0.

### Tarjeta de sonido virtual

- **Para quién**: cantar y hacer directos, añadiendo efectos como reverberación, ecualización y compresión/limitación sin cambiar de quién es la voz.
- **Necesitas**: modo Shizuku / ROOT (no disponible en modo normal); se recomienda usar auriculares.
- **Cómo se usa**: elige un ajuste preestablecido de escenario, ajusta los mandos y deslizadores según necesites → toca «Iniciar». Toca dos veces un mando o deslizador para restablecerlo.
- **Problemas frecuentes**: pitidos al activar el retorno de auriculares → usa auriculares o apaga el retorno.

---

## Primer uso paso a paso

1. **Acepta las instrucciones de uso**: al abrirla por primera vez aparecerán la explicación de recopilación de información y el aviso legal; léelos y acéptalos (puedes elegir si participas en las estadísticas anónimas).
2. **Concede el permiso de micrófono**: al iniciar el cambio de voz o grabar, permite la grabación según las indicaciones del sistema.
3. **Elige el modo de funcionamiento**: prepara Shizuku y autorízalo según la sección anterior (o usa el modo ROOT); si de momento no tienes ninguno, usa el modo normal.
4. **Consigue una voz**:
   - En **Ajustes → Repositorio de modelos**, toca «Añadir repositorio» y rellena la dirección de un repositorio en el que confíes (admite enlaces a models.json, la página principal de un repositorio de GitHub o la dirección de un repositorio de CNB).
     Al añadir el repositorio oficial (la dirección contiene `Taocrypt/MicMask`) aparecerá una explicación una vez: las voces del repositorio oficial las mantiene la comunidad, solo sirven para probarlas y no se garantiza el efecto del cambio de voz; este proyecto no ofrece ningún modelo de voz adicional (especialmente modelos no autorizados o con derechos de autor); si tienes una voz ya autorizada, eres bienvenido a enviar un PR al repositorio para contribuir, y también puedes crear tu propio repositorio siguiendo sus normas. El aviso legal completo está en el README del repositorio.
   - Vuelve a la barra inferior **Cambiar voz → Cambio de voz con IA** y descarga una voz en la lista «Repositorio de modelos»; o toca «Importar modelo» para importar un modelo del teléfono (consulta [Importar voces](#importar-voces)).
5. **Ajusta el ámbito de aplicación**: **Ajustes → Ajustes de cambio de voz → Ámbito de aplicación**; por defecto basta «Detección automática».
6. **Inicia el cambio de voz**: en **Cambiar voz → Cambio de voz con IA**, selecciona una voz y toca «Iniciar» en la tarjeta superior.
7. **Escucha la prueba**: tras iniciar el cambio de voz, mantén pulsado «Mantén pulsado para grabar una vista previa» para grabar un fragmento y suelta para reproducirlo y confirmar el efecto; también puedes activar el «Retorno en tiempo real» para monitorizar con auriculares.

---

## Cambio de voz con IA en tiempo real

Ubicación: barra inferior **Cambiar voz** → en la parte superior cambia a **Cambio de voz con IA**.

### Descargar voces y repositorio de modelos

- En la parte inferior de la página, «Repositorio de modelos» enumera las voces de los repositorios añadidos; puedes clasificarlas por «Voz masculina / Voz femenina / Anime / Otros», buscar y filtrar por repositorio. Toca para descargar y, al terminar, aparecerá en «Voces locales».
- **Escuchar una muestra** (solo se muestra cuando el repositorio ofrece muestras): debajo de las categorías elige «Material original de voz masculina» o «Material original de voz femenina» (recordará tu última elección) y luego toca «▶ Escuchar muestra» en la tarjeta de la voz para oír el efecto de convertir la misma grabación con esa voz, sin descargar primero la voz entera.
  - En la tarjeta aparece algo como «Material original de voz masculina +12»: el número del final es el tono (semitonos) usado al generar la muestra. El material masculino con una voz femenina suele ser +12, el material femenino con una voz masculina suele ser −12 y el mismo sexo es 0; al usarla tú, puedes tomarlo como referencia para ajustar el «desplazamiento de tono».
  - Arriba a la derecha, «▶ Voz original» reproduce la grabación antes de la conversión, para comparar.
  - Al reproducir se muestra el progreso y tocar otra vez detiene; solo suena un fragmento a la vez, y tocar otra muestra, salir de la página de cambio de voz con IA o pasar a segundo plano lo detendrá.
  - La muestra se reproduce en este teléfono por el altavoz o los auriculares con el volumen multimedia y **no se envía al micrófono**; también se puede escuchar mientras el cambio de voz está en marcha (con altavoz el micrófono puede captarla; se recomienda usar auriculares).
  - La primera vez que tocas se descarga ese fragmento del repositorio (unos 90 KB), se verifica el sha256 y el tamaño y se guarda en la caché de la app; después se reproduce directamente; si el repositorio actualiza la muestra, se volverá a descargar automáticamente. Si la descarga falla se indicará el motivo y puedes tocar otra vez para reintentarlo. Si has añadido varios repositorios, la misma muestra recurrirá a cada repositorio por orden.
  - Las muestras las genera sin conexión el mantenedor del repositorio con los parámetros predeterminados de la app y pueden diferir ligeramente del efecto del cambio de voz en tiempo real en tu teléfono (vocoder NEON / NPU, tono FCPE, reducción de ruido, recuperación, etc.); solo sirven de referencia para elegir voz.
- Los repositorios se gestionan en **Ajustes → Repositorio de modelos**:
  - «Añadir repositorio»: rellena un nombre de nota (puede quedar vacío) y la dirección del repositorio o el enlace a models.json. Al tocar Guardar se comprueba primero la lista: una ✕ roja significa que no se puede usar (no se abre, es una página web, el formato JSON es incorrecto, faltan campos, la lista está vacía o ya está añadido) y una ⚠ amarilla significa que se puede usar pero no es conforme (id de voz repetido, falta sha256 / size, etc.); si confirmas que está bien, puedes tocar «Añadir de todos modos». Los espacios de más, la puntuación china y los encabezados de protocolo mal escritos en la dirección se corregirán automáticamente.
    - Al abrirlo, si el portapapeles contiene texto de repositorio compartido por otra persona o un enlace de repositorio, se rellenará automáticamente (debajo del cuadro de entrada se mostrará «Rellenado desde el portapapeles»); si ya está añadido no se rellenará y se avisará de que «El repositorio del portapapeles ya está añadido».
    - Al añadir o cambiar a un repositorio no oficial aparecerá primero «Añadir repositorio no oficial»: MicMask no puede revisar el contenido de repositorios de terceros; solo se guardará si confirmas «Entiendo los riesgos, seguir añadiendo».
  - Mantén pulsado ⋮⋮ y arrastra para ordenar; los repositorios de arriba tienen prioridad; toca un elemento para cambiar su nombre de nota, eliminarlo o «Compartir» / «Copiar» para otra persona (tras copiarlo, a la otra persona se le rellenará automáticamente en «Añadir repositorio»); el interruptor de la derecha lo activa o desactiva.
  - «Actualizar todo» vuelve a obtener las listas. Tocarlo de nuevo mientras se está obteniendo no lo repetirá; tocarlo dentro de los 10 segundos posteriores a obtenerlas solo avisará de que lo intentes más tarde; tras obtenerlas con éxito se mostrará cuántas voces se consiguieron y, tocando «Ver», irás directamente a **Cambiar voz → Cambio de voz con IA**.
  - El modelo de tono FCPE opcional (página de IA «Avanzado → Motor de inferencia → Algoritmo de tono») también se descarga de los repositorios de aquí y no se descargará automáticamente con las voces.
- Los repositorios los mantiene la comunidad; añade solo repositorios en los que confíes y que tengas derecho a usar.

### Voces locales

- Toca una voz para seleccionarla; **también puedes cambiar de voz directamente mientras el cambio de voz está en marcha**: la línea de estado mostrará «Cambiando a X…» y surtirá efecto al terminar el cambio. Cuando el vocoder está en NPU, primero se preparará en segundo plano el vocoder NPU para la nueva voz (mientras tanto seguirá sonando la voz antigua y la línea de estado mostrará «Preparando el vocoder…»); cuando esté listo, se cambiará junto con el vocoder, sin pasar primero por el gráfico completo de CPU de calidad más tosca; espera como máximo 20 segundos y, si se agota el tiempo, sonará primero con el gráfico completo de CPU y se cambiará cuando esté listo.
- Mantén pulsado ⋮⋮ a la izquierda y arrastra para ordenar; a la derecha están «Fijar / Desfijar» y tres iconos: editar (cambiar el nombre mostrado), compartir (exportar la voz) y eliminar.
- Las voces con la marca «Modo de compatibilidad» son ONNX en formato w-okada importados directamente y son más lentas (consulta [Importar voces](#importar-voces)).
- Tras activar la «Configuración independiente por voz», las voces que ya tienen su propio conjunto de ajustes llevan «Configurada» en el texto gris pequeño debajo del nombre; consulta más abajo [Configuración independiente por voz](#configuración-independiente-por-voz). Si el nombre es largo se mostrará en varias líneas (máximo 3 líneas).
- Cuando hay más de 8 voces se pliegan automáticamente: solo se muestran las 6 primeras (la voz actualmente seleccionada siempre se muestra) y debajo puedes tocar «Expandir todo» para verlas todas o «Recoger» para volver a plegarlas. Las voces fijadas van primero y también se ven cuando está plegado.
- Botón «Prueba de rendimiento»: tarda unos 1–2 minutos y, tras medir este teléfono, adopta automáticamente: el nivel se pone en automático, el vocoder (ORT / NEON / NPU) y el motor HuBERT toman el más rápido y luego, dentro del rango de «la suma de las dos etapas no supera el número de núcleos grandes», prueba varios conjuntos de hilos de características / síntesis y toma el más estable (mide como se ejecuta normalmente: con «Permitir que la medición de velocidad compare la asignación de núcleos» activado, se fija a los núcleos grandes; la configuración de hilos actual se compara también como línea base y, en serie, se cuenta la suma de los tiempos de las dos etapas). Al terminar de medir el vocoder y HuBERT, una ventana muestra qué ajustes se adoptaron y los hilos se siguen probando en segundo plano (el botón muestra «Probando hilos…» y la línea de estado muestra qué conjunto se está probando); al terminar se adopta automáticamente el conjunto más rápido: si la ventana de resultados sigue abierta se actualizará en la ventana y, si ya la cerraste, aparecerá un aviso sin abrir otra ventana. Si tocas «Iniciar» mientras aún se están probando los hilos, esperará a que termine de medirse el conjunto actual, finalizará la optimización y luego iniciará automáticamente el cambio de voz (adoptando el conjunto más rápido de los ya medidos); durante ese tiempo no se puede cambiar de voz. Durante la prueba no pases a segundo plano. En equipos Dimensity (MediaTek) este botón hace una «medición de velocidad conjunta» (compara varias configuraciones con una voz humana integrada; consulta la explicación en [Parámetros avanzados](#parámetros-avanzados)) y debajo hay además «Borrar la configuración actual de medición de velocidad».

### Configuración independiente por voz

**Interruptor general (desactivado por defecto)**: el interruptor «Configuración independiente por voz» que está encima de «Restablecer valores predeterminados» en «IA → Avanzado». Desde 2.1.4-alpha.5 está desactivado por defecto, y también lo está para quienes actualizan.

- **Cuando está desactivado** (como antes de que existiera esta función): todas las voces comparten el mismo conjunto de ajustes de tono, ganancia, formantes, recuperación, etc.; cambiar de voz no cambiará estos valores ni mostrará avisos de configuración; en la lista de voces no se muestra «Configurada»; al exportar una voz no se adjunta la configuración (en el cuadro de exportación no está esa opción); al importar un paquete de voz con configuración, si esta voz en este teléfono aún no tiene configuración se guardará (sin aplicarla) y, si ya la tiene, se conservará la de este teléfono sin preguntar; «Restablecer valores predeterminados» solo restablece este conjunto compartido y no ofrece «Borrar al mismo tiempo la configuración independiente de todas las voces». Los ajustes de cada voz guardados anteriormente **se conservan sin borrarse** y seguirán ahí al volver a activarlo (al eliminar una voz, sus ajustes se seguirán eliminando con ella).
- **Cuando está activado**: si la voz actual tiene sus propios ajustes, se aplican de inmediato; si aún no los tiene, se toman tus ajustes de este momento y se guardan como suyos. Después funciona según las reglas siguientes.
- **Al pasar de activado a desactivado**: se conservan los valores que se están usando en este momento (es decir, los ajustes de la voz actual antes de desactivarlo) como ajustes compartidos por todas las voces.

Una vez activado, cada voz recuerda por separado su propio conjunto de ajustes y al cambiar de voz se aplica automáticamente:

- **Se recuerda por voz**: desplazamiento de tono, ganancia de volumen, formantes (incluido el algoritmo de formantes), proporción de recuperación, protección de segmentos sin voz, seguimiento de sonoridad, algoritmo de tono (RMVPE / FCPE) y bloqueo de fase.
- **Compartido por todas las voces**: nivel, umbral de silencio, hilos de características / síntesis, vocoder, NPU, reducción de ruido de entrada / salida, fijar a núcleos grandes, diagnóstico de planificación, efectos posteriores y demás ajustes.
- **Al cambiar de voz**: primero se guardan los ajustes de la voz actual en ella misma; si la nueva voz tiene sus propios ajustes se cargan automáticamente y se avisa «Se ha cargado automáticamente la configuración de esta voz»; si aún no los tiene, se heredan los ajustes actuales de la voz anterior y se guardan como sus ajustes iniciales, avisando «Esta voz aún no tiene configuración independiente; se han heredado los ajustes de la voz anterior». Después, cada voz se modifica por su lado sin afectarse. Lo mismo ocurre al cambiar mientras el cambio de voz está en marcha: en cuanto suena la nueva voz se aplican los ajustes (si el bloqueo de fase o la proporción de recuperación difieren de la voz anterior y se está usando una configuración de medición de velocidad, se volverá a cargar una vez, con una pausa de unos 1–3 segundos).
- **Marca «Configurada»**: en la lista de voces locales, las voces que ya tienen sus propios ajustes muestran «Configurada» en el texto pequeño debajo del nombre (la línea del tamaño, «En uso», etc.). La primera vez que se abre tras actualizar a esta versión, solo la voz actualmente seleccionada creará su configuración con tus ajustes actuales; las demás la crearán la primera vez que cambies a ellas según las reglas anteriores.
- Al eliminar una voz, sus ajustes se eliminan con ella. Los ajustes se guardan con la «Copia de seguridad y restauración».
- Los ajustes preestablecidos de línea de voz (los ajustes ★ de las páginas de cambio de voz normal / tarjeta de sonido) solo cambian el tono y los efectos del cambio de voz normal y no afectan a los ajustes de cada voz del cambio de voz con IA.

**Restablecer valores predeterminados** (lo siguiente es con el interruptor activado; desactivado, consulta arriba): «Restablecer valores predeterminados» al final de la página avanzada mostrará primero un cuadro de confirmación. Tras confirmar, los parámetros avanzados vuelven a los valores predeterminados como siempre; los formantes (incluido el algoritmo), la proporción de recuperación, la protección de segmentos sin voz, el seguimiento de sonoridad, el bloqueo de fase y el algoritmo de tono de la voz actual vuelven a sus valores predeterminados y se guardan en la voz actual, **el desplazamiento de tono y la ganancia de volumen no cambian** y los ajustes de las demás voces no se tocan. Si en el cuadro de confirmación marcas «Borrar al mismo tiempo la configuración independiente de todas las voces» (sin marcar por defecto), se borrarán los ajustes de todas las voces; la voz actual volverá a crear de inmediato sus propios ajustes con los valores restablecidos anteriores (sin cambiar el desplazamiento de tono ni la ganancia de volumen) y después los deslizadores se seguirán registrando con normalidad; la etiqueta «Configurada» solo quedará en la voz actual y las demás voces, al cambiar a ellas después, se crearán de nuevo por «herencia».

**Exportar e importar** (lo siguiente es con el interruptor activado): al compartir (exportar) una voz, «Adjuntar la configuración de esta voz» está desactivado por defecto; actívalo manualmente cuando lo necesites para escribir también los ajustes de esta voz en el paquete exportado (si la voz aún no tiene sus propios ajustes, este interruptor estará atenuado). Al importar este paquete en otro teléfono, los ajustes se guardarán como configuración de esa voz (si la importada es justamente la voz actual, se aplicarán de inmediato); si en ese teléfono esta voz ya tiene ajustes diferentes, aparecerá un cuadro para que elijas «Sobrescribir» o «Conservar los de este teléfono». Una versión antigua de MicMask, al importar un paquete exportado nuevo, ignorará estos ajustes sin que afecte a la importación del modelo.

### Desplazamiento de tono (semitonos)

El deslizador va de -12 a +12 semitonos y ofrece tres botones rápidos:

| Botón | Valor | Para quién |
| --- | --- | --- |
| Voz masculina→femenina | +12 | Voz masculina con una voz femenina. Si suena grave, +12; si suena aguda, vuelve a +10 |
| Mismo sexo | 0 | Tu voz y la voz son del mismo sexo. Si suena apagada o aguda, ajusta ±1–3 |
| Voz femenina→masculina | -12 | Voz femenina con una voz masculina |

De +4 a +9 está entre ambos y sirve para líneas de voz neutras o para un efecto de joven / mujer grave.

### Ganancia de volumen

Si la otra persona te oye demasiado bajo, súbela; si el sonido satura o se rompe, bájala. También se puede ajustar en tiempo real con el cambio de voz activado; toca «Restablecer» para recuperarla.

### Efectos posteriores

Ubicación: debajo de «Ganancia de volumen» en la página de cambio de voz con IA. Tres opciones, por defecto **Ninguno**:

- **Ninguno**: a la salida de la IA no se le añade ningún efecto (como antes).
- **Cambio de voz normal**: aplica los parámetros de timbre actuales de la página «Cambio de voz normal» (grosor, claridad, brillo, quitar lo apagado, ronquera, sensación de espacio, supresión de ruido de fondo y otros efectos del ajuste preestablecido de línea de voz elegido). **Solo usa el timbre, sin el tono**: ni el «tono» ni la ganancia de volumen del cambio de voz normal participan; para el tono usa el «desplazamiento de tono» de la página de IA y para el volumen la «ganancia de volumen» de la página de IA.
- **Tarjeta de sonido virtual**: aplica todos los mandos y deslizadores actuales de la página «Tarjeta de sonido virtual» (reverberación, eco, ecualización, compresión/limitación, etc.); el volumen añade, sobre la salida de la tarjeta de sonido, la «ganancia de volumen» de la página de IA.

No hay parámetros aparte: tras elegir, debajo se mostrará el nombre del ajuste preestablecido que se está aplicando y tocando «Ir a ajustar ›» saltarás a la página correspondiente para ajustarlo (solo cambia de página, no cambia la forma de cambiar la voz). Cambiar la opción durante el cambio de voz con IA o modificar parámetros en la página correspondiente **surtirá efecto de inmediato**, sin volver a cargar el modelo.

- Si la fuente elegida tiene activada la **puerta de ruido** (supresión de ruido de fondo), se avisará de que «puede cortar el final de las palabras»: el final de las palabras en la salida de la IA es bastante suave y la puerta de ruido puede cortarlo fácilmente; si no lo necesitas, lleva la puerta de ruido en la página correspondiente hasta la izquierda del todo (apagada). No se apagará automáticamente por ti.
- En modo IA, la ventana flotante tiene un botón «Posterior»: cada toque alterna entre «Posterior» (ninguno) → «Normal» (cambio de voz normal) → «Tarjeta» (tarjeta de sonido virtual); el texto del botón es la opción actual y el color claro indica que se está aplicando. Al elegir «Normal» o «Tarjeta», debajo de la fila de la voz aparecerá una fila más con el ajuste preestablecido correspondiente (incluidos los ajustes ★ creados por ti); tócalo para aplicarlo de inmediato a la salida de la IA.
- **No compatible**: el modo normal (sin Shizuku, «grabar una frase y reproducirla») y «Cambiar la voz para la otra parte» de Transmitir (el extremo que cambia la voz por la otra parte) no usan efectos posteriores. Los modos Shizuku, ROOT y de permisos del sistema (incluido el suministro de sonido dentro del proceso) sí son compatibles.
- Los ajustes se guardarán con la «Copia de seguridad y restauración».

### Parámetros avanzados

Toca «Avanzado Expandir ▾». Los elementos modificados mostrarán «Personalizado» y «Restablecer valores predeterminados» los restaura con un toque (incluidas las funciones experimentales recogidas; primero aparece un cuadro de confirmación y el tono y la ganancia no cambian; con la «Configuración independiente por voz» activada, varios elementos relacionados con la voz solo restablecen la voz actual; consulta [Configuración independiente por voz](#configuración-independiente-por-voz)).

Al expandirse se divide en cuatro grupos por función, con lo más usado delante y, dentro del grupo, también ordenado por frecuencia de uso:

| Grupo | Incluye (de arriba abajo) |
| --- | --- |
| Rendimiento y latencia | Nivel, hilos de características / hilos de síntesis |
| Calidad de sonido y timbre | Umbral de silencio, proporción de recuperación (index), protección de segmentos sin voz, reducción de ruido de entrada, reducción de ruido de salida, límite de elementos de recuperación (al importar) |
| Motor de inferencia | Vocoder (en Dimensity / Snapdragon hay un «NPU» más), algoritmo de tono, «HuBERT / tono con NPU» (tanto en Snapdragon como en Dimensity) y componentes NPU (solo se muestran en la plataforma Snapdragon) |
| Funciones experimentales (recogidas por defecto) | Diagnóstico de planificación (forma de planificación, tratamiento de la acumulación de entrada, fijar la inferencia a núcleos grandes, objetivo de ajuste de la pista de rendimiento (ADPF), retroceder a NEON cuando la verificación NPU no basta), seguimiento de sonoridad, formantes, bloqueo de fase, protección de búfer de la primera frase (experimental, solo se muestra en Snapdragon), cálculo combinado NEON (experimental), experimental: medición de velocidad conjunta CPU/NEON (solo se muestra en equipos no Dimensity con la planificación PR #3). Si hay cambios dentro cuando está recogido, junto al título se mostrará «Personalizado» |

A continuación se explica elemento por elemento.

**Nivel**

| Nivel | Descripción |
| --- | --- |
| Automático (predeterminado) | Según la medición de velocidad elige el nivel de menor latencia que pueda funcionar con estabilidad; si hay cortes frecuentes baja automáticamente al nivel de ahorro |
| Avanzado 0,25 s | Unos 0,1 segundos más rápido que el estándar: con el modelo del nivel estándar infiere cada 0,25 segundos, con alrededor de un 20 % más de cálculo; solo se recomienda para buques insignia de gama alta; si no da abasto volverá automáticamente al estándar 0,3 s |
| Estándar 0,3 s | La latencia más baja; si el teléfono no da abasto habrá cortes y **no bajará de nivel automáticamente** |
| Ahorro 0,5 s | Unos 0,2 segundos más de latencia, menos cálculo y menos calentamiento |

> Bajada automática de nivel: en el nivel «Automático», si la inferencia sigue sin dar abasto (por ejemplo, el teléfono se calienta y baja la frecuencia, o al pasar la app a segundo plano baja la frecuencia de la CPU), cambiará automáticamente al nivel de ahorro 0,5 s para evitar cortes.
>
> Tras bajar de nivel, primero lo «probará» un rato comparando si el nivel 0,5 s realmente da más abasto: si es más lento o tiene más interrupciones, volverá al nivel original. Si durante la prueba justamente no hablas mucho (no se reúnen suficientes segmentos continuos de habla y no se puede comparar), antes siempre volvía al nivel original; ahora primero mirará si el nivel original ya no daba abasto de forma continuada antes de la prueba (más de la mitad de los bloques de inferencia recientes superan la longitud del bloque, o en el último minuto hubo 3 o más interrupciones / bloques perdidos y más de una cuarta parte de los bloques superan la longitud del bloque); si es así, conservará el nivel 0,5 s y no volverá.
>
> Si en un mismo cambio de voz ya se bajó de nivel con éxito y después, al cambiar parámetros en «Avanzado» (por ejemplo, hilos o cálculo combinado NEON), hay que volver a cargar el modelo, se seguirá usando directamente el nivel 0,5 s, sin empezar de nuevo desde 0,3 s y atascarse un rato antes de bajar; al tocar «Detener» para terminar este cambio de voz (o cambiar de voz) se recuperará la elección de nivel según el resultado de la medición de velocidad. En el registro se anota respectivamente como «RVC_TIER_TRIAL action=KEEP reason=insufficient-speech-standard-overloaded» y «RVC_TIER_RESUME».

**Umbral de silencio**: el sonido por debajo de él no se envía al modelo (ahorra batería y quita ruido de fondo). Por defecto -60. Si se traga las primeras palabras, bájalo; si el entorno es ruidoso y hay sonidos extraños, súbelo.

**Proporción de recuperación (index)**: 0 es desactivado y por defecto 0,3. Cuanto más alta, más se parece a la voz original y menos se filtran el acento y la voz original, pero la dicción puede volverse borrosa. Solo se puede ajustar en voces que al importar traían un índice de recuperación `.index`; sin índice se avisará «La voz actual no tiene índice de recuperación».

**Protección de segmentos sin voz**: 0–0,5, por defecto 0,33 y 0,5 es desactivado. Con la recuperación activada, los inicios de palabra sin tono, las consonantes y la respiración usan menos características de recuperación y conservan más las originales, reduciendo que la dicción se vuelva borrosa y que el sonido de aire se «cante» con tono; cuanto menor, más fuerte la protección. Cuando la proporción de recuperación es 0 no tiene efecto. Al arrastrar y soltar surte efecto, sin volver a cargar. La «protección de segmentos sin voz» del cambio de voz de archivos es otro ajuste independiente y no se afectan entre sí.

**Reducción de ruido de entrada / salida** (funciones experimentales, ambas desactivadas por defecto): la reducción de ruido de entrada, antes de enviar al modelo, atenúa primero el ruido de fondo continuo (ventilador, zumbido eléctrico) para que el modelo no lo «cante», especialmente útil cuando, tras cambiar a la grabación de accesibilidad, la reducción de ruido del sistema deja de surtir efecto; la reducción de ruido de salida reduce otra vez el ruido de la voz ya cambiada, quitando el siseo sintetizado, aunque puede hacer el sonido algo apagado. Ambas se pueden activar y desactivar directamente durante el cambio de voz. Estas dos cosas no son lo mismo que el «modo de reducción de ruido» (cancelación de eco del sistema + reducción de ruido) de «Ajustes → Ajustes de cambio de voz».

**Límite de elementos de recuperación (al importar)**: al importar un `.index`, cuántos vectores de recuperación conservar como máximo; se puede elegir 10 000 (predeterminado) / 30 000 / todos. Cuantos más, más se parece a la voz original y más memoria ocupa (en v2, unos 30 MB por cada 10 000); «todos» se limitará automáticamente según la memoria de este teléfono. Solo afecta a las importaciones posteriores; tras cambiarlo hay que volver a importar el `.index` para que surta efecto, y en el aviso de importación completada se mostrará cuántos se conservaron realmente.

Los **hilos de características / hilos de síntesis** controlan respectivamente con cuántos hilos se extraen las características de la voz humana y se sintetiza el sonido; debajo se mostrará «El sistema de este teléfono informa de N núcleos disponibles». Manteniendo el valor predeterminado 3 / 4, la app los reducirá automáticamente según los núcleos de este teléfono (la suma de las dos etapas no supera «número de núcleos grandes + 1») y en general no hay que cambiarlos. Si quieres cambiarlos manualmente: las dos etapas funcionan a la vez, así que **la suma no debe superar el número de núcleos grandes**, o se apretará en los núcleos pequeños y en cambio irá más lento; si no estás seguro, toca «Prueba de rendimiento» para que lo compare. Los valores ajustados manualmente se usan tal cual y ya no se ajustan automáticamente. Ajustar el nivel o los hilos durante el cambio de voz volverá a cargar el modelo, con una pausa de unos segundos.

En equipos Dimensity puedes, en «IA → Prueba de rendimiento», comparar CPU y NEON con la misma voz humana integrada. El resultado se guarda según la voz actual, la versión del modelo y los núcleos disponibles. Mide la velocidad con el cambio de voz detenido. En otras plataformas por defecto no hace falta y la prueba de rendimiento original se usa como siempre; si quieres probarlo, expande «Avanzado → Funciones experimentales» y en «Experimental: medición de velocidad conjunta CPU/NEON (no hace falta por defecto)» toca «Medición de velocidad experimental CPU/NEON»; en el mismo sitio puedes borrar el resultado (en equipos Dimensity, «Borrar la configuración actual de medición de velocidad» está debajo de «Prueba de rendimiento»). La primera medición individual solo sirve para filtrar; al final el nivel se elige según la emisión continua de sonido, la acumulación pendiente de mezcla y el rendimiento.

La configuración medida solo está relacionada con el nivel, los hilos de características / síntesis, «Permitir que la medición de velocidad compare la asignación de núcleos», el vocoder (incluidos HuBERT con NPU y el cálculo combinado NEON), si la recuperación está activada o no y la versión del modelo: cambiar estas cosas invalidará la configuración y volverá a cargar. El umbral de silencio, la proporción de recuperación, el seguimiento de sonoridad, los formantes, el bloqueo de fase, la reducción de ruido, el umbral de huella de voz / enfoque de huella de voz, la cancelación de eco, la fuente de grabación y el algoritmo de tono se pueden ajustar directamente durante el cambio de voz y no invalidarán la configuración. Con una configuración de medición de velocidad, cambiar de voz durante el cambio de voz también es un cambio en caliente sin costuras: si la nueva voz no se ha medido se seguirá usando la configuración actual y, si se ha medido y el resultado es diferente, se detendrá un momento y se recargará según la nueva configuración. Actualizar la app no invalidará el resultado de la medición de velocidad; solo habrá que volver a medir tras una actualización del sistema o un cambio de versión de ONNX Runtime (excepción: esta versión ajustó las reglas de medición de velocidad, así que tras actualizar la configuración de medición anterior quedará invalidada una vez, la app avisará y, cuando haga falta, vuelve a medir la velocidad).

El «Cálculo combinado NEON (experimental)» de «IA → Avanzado → Funciones experimentales» (se usa junto con «Motor de inferencia → Vocoder») está desactivado por defecto y en general no hace falta activarlo. Combina varios pasos de cálculo de la síntesis de sonido en uno y puede atascarse un poco menos y tener algo menos de latencia. Surte efecto al elegir «Automático» o «NEON», si el dispositivo admite FP16 y la verificación del sonido pasa. Si el dispositivo no lo admite o la verificación falla, retrocederá. La longitud de bloque, el tiempo de inferencia y el tiempo pendiente de mezcla en la interfaz son independientes entre sí; la latencia desde que abres la boca hasta que el extremo de destino recibe el sonido necesita grabar en ambos extremos para medirse.

La «Protección de búfer de la primera frase (experimental)» de «IA → Avanzado → Funciones experimentales» solo se muestra en teléfonos Snapdragon, está desactivada por defecto y es un ajuste compartido por todas las voces (no se recuerda por voz). Si tras un rato de silencio abres la boca y la primera frase se traga, puedes probarla: durante el silencio el búfer de salida conserva un poco más (aproximadamente el tiempo de «características + síntesis» más 70 ms, como máximo una longitud de bloque), para que cuando la inferencia de la primera frase llegue tarde no haya interrupción. El coste es que la latencia al abrir la boca tras el silencio aumenta ligeramente, como máximo alrededor de una longitud de bloque. Surte efecto de inmediato; «Restablecer valores predeterminados» la apagará. Al final de la línea «Parámetros de voz» del registro aparece «Protección de búfer de la primera frase=activada / desactivada».

**Diagnóstico de planificación** (desde 2.1.1-alpha.31, en «Avanzado → Funciones experimentales»): sirve para investigar atascos, aumento de latencia y empeoramiento de la dicción; en general no hay que tocarlo. **Los valores predeterminados de Snapdragon y Dimensity son diferentes**:

| Elemento | Predeterminado en Snapdragon y otros (no Dimensity) | Predeterminado en Dimensity |
| --- | --- | --- |
| Forma de planificación | Automática → planificación de la versión 27 | Automática → planificación PR #3 |
| Tratamiento de la acumulación de entrada | Desactivado | 3 bloques |
| Fijar la inferencia a núcleos grandes | Activado (surte efecto con la planificación de la versión 27) | Activado (con la planificación PR #3 normalmente no se usa; se deja al sistema) |
| Objetivo de ajuste de la pista de rendimiento (ADPF) | Desactivado (el objetivo es el bloque completo) | Activado (60 % de la longitud del bloque) |
| Retroceder a NEON cuando la verificación NPU no basta | Desactivado | Activado (en Dimensity solo surte efecto cuando el vocoder elige NPU) |

- **Forma de planificación**: automática / planificación de la versión 27 / planificación PR #3. La «planificación de la versión 27» es igual que 2.1.1-alpha.27: se fija a los núcleos grandes y asigna los hilos según las reglas de alpha.27; cuando el procesamiento no da abasto descarta ese bloque y añade un fragmento de silencio (la latencia no se acumula cada vez más); no usa la configuración de medición de velocidad; en el lado de la inyección no hace el recorte de silencio de grabación ni el búfer de inicio de PR #3. La «planificación PR #3» es la optimización para Dimensity: se deja a la planificación del sistema, usa la configuración de medición de velocidad conjunta, el tratamiento de acumulación de grabación y búfer de inicio y la protección contra sobrecarga. En alpha.28–30, Snapdragon también usó parte de los cambios de PR #3 y algunos usuarios informaron de que en Snapdragon la latencia aumentaba y la dicción empeoraba, así que desde alpha.31 Snapdragon vuelve por defecto a la planificación de la versión 27. Cambiar la forma de planificación volverá a cargar el modelo; tras cambiar a la planificación de la versión 27, la «Prueba de rendimiento» de Dimensity también volverá a la medición antigua y la configuración de medición dejará de usarse (no se borrará; al volver a la planificación PR #3 se usará como siempre).
- **Tratamiento de la acumulación de entrada**: qué hacer cuando la inferencia no da abasto y la grabación se acumula cada vez más. Desactivado = no tratarlo (comportamiento de la versión 27; con la planificación PR #3 la latencia puede crecer cada vez más). 1,5 bloques / 3 bloques = cuando la acumulación supera 1,5 bloques / 3 bloques, primero comprime las pausas entre frases de la acumulación (solo elimina pausas por debajo del umbral de silencio y de más de 0,2 segundos, dejando 60 ms en cada extremo de cada segmento) y, si aún supera el límite, descarta el segmento de habla más antiguo (en la unión hay un fundido de salida y entrada muy corto). Si el umbral de silencio se mantiene en -60 dB y el entorno tiene ruido de fondo, las pausas suelen estar por encima del umbral y no se pueden comprimir; entonces solo se pueden descartar segmentos de habla; ajustar el umbral de silencio a -45~-40 dB puede hacer que la compresión de pausas surta efecto.
- **Fijar la inferencia a núcleos grandes**, **ADPF** y **Retroceder a NEON cuando la verificación NPU no basta**: consulta los elementos siguientes. Los valores predeterminados siguen a la «forma de planificación realmente en vigor»: por ejemplo, si en Snapdragon fuerzas «Planificación PR #3», los elementos que no hayas cambiado por separado usarán los valores predeterminados de la columna de Dimensity. «Restablecer valores predeterminados» restaurará también estos elementos a automático y a los valores predeterminados de este teléfono.

**Fijar la inferencia a núcleos grandes (permitir que la medición de velocidad compare la asignación de núcleos)** (antes «Fijar la inferencia a núcleos grandes», el mismo ajuste; tras actualizar se conserva el estado del interruptor y por defecto está activado) controla dos cosas. Normalmente (sin configuración de medición de velocidad): si está activado, fija la inferencia a los núcleos grandes, como en alpha.27 y anteriores, reduciendo los atascos por ser planificada en núcleos pequeños, y surte efecto la próxima vez que inicies el cambio de voz; con la planificación PR #3 (predeterminada en Dimensity) normalmente sigue dejándose al sistema (con otro ajuste automático). En alpha.28 y alpha.29 este paso no surtió efecto y ahora se ha restaurado. Al medir la velocidad: solo si está activado se compararán además en la prueba de rendimiento (Dimensity) y en la «Medición de velocidad experimental CPU/NEON» las opciones «fijar a núcleos más rápidos», «características y síntesis usan núcleos diferentes por separado» y la planificación del sistema; en equipos no Dimensity también se tomará «la fijación habitual a núcleos grandes» en sí como candidata (la configuración medida al menos no será peor que la habitual) y la que sea más estable se guardará en la configuración de medición; con configuración de medición se seguirá la asignación de núcleos de la configuración. Si lo apagas, todo se dejará a la planificación del sistema y la configuración de medición existente dejará de ser aplicable. Cuando no se pueden distinguir núcleos grandes y pequeños (por ejemplo, chips donde todos son núcleos de rendimiento) también se usa la planificación del sistema.

**Vocoder**: la forma de ejecutar la última etapa del sintetizador.

| Opción | Descripción |
| --- | --- |
| Automático (predeterminado) | Mide varias formas y toma la más rápida |
| ORT | El gráfico completo se ejecuta con ONNX Runtime en la CPU; es lo más compatible |
| NEON | Núcleo fp16 nativo; necesita que la CPU admita instrucciones de media precisión ARMv8.2 |
| NPU | Se pasa a la NPU Snapdragon; cada voz debe compilarse la primera vez que se usa y, si hay un error, se cambia automáticamente a CPU. Solo se muestra en la plataforma Snapdragon. En Dimensity (Android 12 o superior) es la NPU Dimensity (en pruebas, sin descargar componentes; consulta abajo) |

La primera vez que cada voz usa la NPU se compara una vez el sonido con el modelo original (verificación). Si difiere demasiado (por debajo de 15 dB) no se usará la NPU y se cambiará a CPU de la forma original; si difiere un poco (15–20 dB) y está activado «Retroceder a NEON cuando la verificación NPU no basta» (en el diagnóstico de planificación, activado por defecto con la planificación PR #3 y desactivado por defecto con la planificación de la versión 27), primero se probará NEON y, si al cargar se mide que da abasto (el tiempo de síntesis no supera el 75 % de la longitud del bloque), se usará NEON, con una calidad de sonido casi igual a la del modelo original pero mayor carga de CPU; si no da abasto, se usará el gráfico completo ORT. En ambos casos aparecerá una línea más de aviso debajo de la línea de estado y, al usar el gráfico completo ORT, se indicará «La calidad de sonido puede bajar».

**Objetivo de ajuste de la pista de rendimiento (ADPF)** (en el diagnóstico de planificación; desactivado por defecto con la planificación de la versión 27 y activado por defecto con la planificación PR #3): durante el cambio de voz se le dice al sistema «en cuánto tiempo se espera terminar la inferencia de cada bloque» y el sistema ajusta en consecuencia la frecuencia de la CPU. Activado, el objetivo es el 60 % de la longitud del bloque (180 ms en el nivel estándar) y el sistema baja menos la frecuencia por iniciativa propia porque «aún hay margen», conservando margen cuando el teléfono se calienta; desactivado se recupera el bloque completo de la versión antigua (300 ms), que puede ahorrar más batería pero es más fácil que no dé abasto. Surte efecto de inmediato y no afecta a la configuración de medición de velocidad. Si la versión del sistema es inferior a Android 12, este elemento no surte efecto.

**Algoritmo de tono**: RMVPE (predeterminado) o FCPE.

| Opción | Descripción |
| --- | --- |
| RMVPE (predeterminado) | El más estable, coherente con el usado al entrenar la mayoría de las voces RVC |
| FCPE | Extrae el tono más rápido (medido en un equipo anfitrión, aproximadamente 1/4 de RMVPE; en el teléfono se espera ahorrar 25–40 ms por bloque) y el modelo solo ocupa unos 15 MB, con arranque en frío más rápido; la forma de determinar el tono no es exactamente igual que RMVPE y algunas voces pueden sonar ligeramente diferentes (subidas y bajadas de tono, sonido de aire); si no te convence, vuelve a RMVPE |

La primera vez que elijas FCPE se pedirá descargar el modelo (unos 15 MB, licencia MIT, procedente de [CNChTu/FCPE](https://github.com/CNChTu/FCPE), convertido a ONNX y cuantizado por MicMask). Igual que los modelos base HuBERT / RMVPE, FCPE solo se descarga de los repositorios que hayas añadido en **Ajustes → Repositorio de modelos** (el repositorio oficial ya lo ofrece; con varios repositorios tienen prioridad los de arriba y, si no se puede descargar, se prueba el siguiente); tras descargarlo se verifica su integridad y solo se guarda en este teléfono; si aún no has añadido ningún repositorio o en los añadidos no hay FCPE, se pedirá añadir primero el repositorio oficial de modelos y se seguirá usando RMVPE. Si ya no lo quieres, puedes tocar «Eliminar el modelo FCPE» (volverá a RMVPE). Cambiar durante el cambio de voz surte efecto de inmediato, sin pausa y sin volver a cargar la voz; si termina de descargarse justo durante el cambio de voz, la app primero entregará el modelo al proceso de inyección y luego cambiará. Si falta el modelo FCPE o falla al cargar, se usará RMVPE automáticamente y quedará indicado en el registro. Solo afecta al cambio de voz en tiempo real (incluidos la grabación y reproducción y el cambio de voz por la otra parte en Transmitir); el cambio de voz de archivos sigue usando RMVPE.

**Vocoder NPU Dimensity** (desde 2.1.4-alpha.7, en pruebas): cuando en un equipo Dimensity eliges «NPU», la última etapa del sintetizador se pasa a la NPU Dimensity, usando Google LiteRT y el entorno de ejecución de MediaTek incluido con la app, sin descargar nada más. La primera vez que se usa cada voz (y cada longitud de bloque), la app primero genera el modelo en el teléfono y lo compila (unos 5 segundos) y luego compara una vez el sonido con el modelo original, con las mismas reglas que en Snapdragon; después se carga desde la caché en menos de 1 segundo. Si la generación falla, la compilación falla o la comparación no pasa, se cambiará automáticamente a NEON / ORT y la línea de estado mostrará como siempre qué vocoder se está usando. En la fase de pruebas, «Automático» no elegirá la NPU Dimensity; solo se usará si eliges manualmente «NPU»; si encuentras un problema, exporta los registros y envía comentarios.

**HuBERT / tono con NPU (Dimensity, en pruebas)**: en equipos Dimensity, en «Motor de inferencia» hay el interruptor «HuBERT / tono con NPU». Al activarlo, la extracción de características de contenido (HuBERT) y el tono (la parte convolucional de RMVPE; la GRU sigue en la CPU; si el algoritmo de tono elegido es FCPE, no interviene) se pasan a la NPU Dimensity: la primera vez que inicies el cambio de voz se generará y compilará el modelo en el teléfono, en unos 10–40 segundos (medido en Dimensity 9400+, unos 13 segundos; en Dimensity 9500, unos 36 segundos); durante ese tiempo no sonará nada y la línea de estado mostrará «Preparando el modelo de características NPU»; ocupará además unos 1,2 GB de almacenamiento. Tras generarlo se compara una vez con la versión de CPU y, si no alcanza el nivel o hay un error, se usará la CPU automáticamente; después se carga desde la caché en menos de 1 segundo. Sirve principalmente para aliviar los cortes al abrir la boca en los niveles de 0,25 / 0,3 segundos. Detener el cambio de voz, salir o deslizar para cerrar la app durante la preparación no pasa nada; la próxima vez seguirá recompilando y no se considerará «este teléfono no lo admite»; solo si la compilación hace que el proceso de cambio de voz se bloquee de verdad dos veces seguidas, la app recordará que este teléfono no lo admite y dejará de intentarlo.

**HuBERT / tono con NPU (Snapdragon)** (desactivado por defecto, en pruebas): la extracción de características de contenido se pasa a la NPU Snapdragon; cuando el algoritmo de tono es RMVPE, su parte convolucional también se pasa a la NPU Snapdragon (la GRU sigue en la CPU). La primera vez hay que generar y compilar el modelo en el teléfono, en unos 10–40 segundos (medido en 8 Gen3, el tono tarda unos 15 segundos), ocupando además unos 400 MB de almacenamiento; si es claramente más lento que la CPU o la verificación no pasa, se quedará automáticamente en la CPU.

**Componentes NPU**: la aceleración NPU necesita la biblioteca de ejecución Qualcomm QNN. Se publica bajo la propia licencia de Qualcomm, no forma parte del código abierto de MicMask ni se distribuye con el instalador; la primera vez que se activa aparecerá la licencia de Qualcomm y, tras aceptarla, la app descargará el paquete oficial desde Maven Central o su espejo nacional y lo verificará uno por uno, admitiendo reanudación de la descarga. Los componentes se guardan en `Android/data/com.taocrypt.micmask/files/qnn-<versión>-<arquitectura>`; si este directorio lo borra un programa de limpieza y no se puede volver a crear, la descarga avisará directamente «No se puede crear el directorio de componentes NPU» con el motivo del sistema y bastará reiniciar el teléfono y volver a descargar (en modo de permisos del sistema se guardará automáticamente en el directorio interno de la app). Tras borrar los componentes y volver a la app, aquí se mostrará de nuevo «Sin descargar».

**Seguimiento de sonoridad** (experimental, desactivado por defecto): hace que las subidas y bajadas de volumen de la voz cambiada sigan a la voz original, para que hablar en voz baja también suene bajo. 0 es desactivado y cuanto más alto, más se pega a la voz original; al subirlo, el volumen general puede bajar y puede combinarse con la ganancia de volumen.

**Formantes** (experimental, por defecto 0): el tono no cambia, solo cambia el grosor de la voz. Hacia la derecha, más fina y brillante; hacia la izquierda, más gruesa y grave; rango ±6. Al arrastrar surte efecto de inmediato, sin volver a cargar.

**Algoritmo de formantes** (debajo del deslizador, por defecto PSOLA):

- **PSOLA** (predeterminado): solo procesa la parte con voz, casi no consume CPU ni añade latencia; las consonantes sordas (s, sh, f, etc.) no cambian.
- **Envolvente (experimental)**: estima toda la envolvente espectral (la forma del tracto vocal) y la desplaza en conjunto, moviendo solo los formantes sin mover el tono; las consonantes sordas también cambian y la voz es más uniforme. El coste es mayor consumo de CPU (por cada bloque de 0,3 segundos hay que calcular decenas de transformaciones más; el tiempo en un equipo real está por medir) y unos 30 ms más de latencia (ya incluidos en la «latencia aproximada» de la línea de estado). Cuando los formantes están en 0 no funciona ni añade latencia. Si hay atascos o cortes, vuelve primero a PSOLA para comparar. El cambio surte efecto de inmediato, sin volver a cargar.

**Bloqueo de fase** (experimental, desactivado por defecto): hace que la fase del principio y el final de cada segmento de sonido sintetizado encaje, aliviando el ligero «clic» entre bloques. Al cambiarlo se volverá a cargar el modelo; la primera vez que se active para cada voz, el modelo se reescribirá una vez en este teléfono.

### Ámbito de aplicación

Ubicación: **Ajustes → Ajustes de cambio de voz → Ámbito de aplicación** (no se puede modificar durante el cambio de voz).

- **Detección automática** (predeterminado en instalaciones nuevas): cualquier aplicación que empiece a grabar (llamadas de voz, mensajes de voz, voz en juegos, reconocimiento de voz, etc.) tendrá la voz cambiada, sin elegir aplicaciones. La propia grabación de MicMask quedará excluida.
- **Selección manual**: solo se cambia la voz para las «aplicaciones de destino» seleccionadas. Toca «Aplicaciones de destino» para entrar en la lista y marcarlas; puedes buscar, ordenar por nombre / hora de instalación y mostrar aplicaciones del sistema. Si no se selecciona ninguna aplicación, solo se hará escucha local.

### Otros interruptores de los ajustes de cambio de voz

Ubicación: **Ajustes → Ajustes de cambio de voz**.

- **Canal de entrada**: automático (si hay auriculares con cable / USB conectados, usa el micrófono de los auriculares) / micrófono del equipo / micrófono de los auriculares / auriculares Bluetooth.
  - Al elegir «Auriculares Bluetooth», el sistema hará que los auriculares entren en **modo llamada**: durante ese tiempo, el vídeo y la música que reproduzca el teléfono pasarán a **mono** (canales izquierdo y derecho combinados) y la calidad de sonido también bajará claramente (la llamada Bluetooth solo tiene unos 16 kHz). Es una limitación del protocolo de llamada Bluetooth. La primera vez que lo elijas aparecerá una explicación. **Se recomienda usar el micrófono del equipo como entrada y los auriculares solo para escuchar.**
  - **Ocupación según necesidad** (solo se muestra si elegiste auriculares Bluetooth, desactivado por defecto): al activarlo, el enlace de llamada Bluetooth solo se ocupa cuando la aplicación de destino graba; 3 segundos después de que el destino deje de grabar se libera y el vídeo / la música recuperan el estéreo. Cuando el destino abre el micrófono, primero se aguanta con el micrófono del equipo y, cuando el dispositivo de comunicación Bluetooth está listo y pasan 0,5 segundos más (máximo unos 3 segundos), se cambia al micrófono Bluetooth, así que **el primer momento al mantener pulsado para hablar es el sonido del micrófono del equipo** y en algunos auriculares al cambiar también habrá un tono de aviso o el sonido multimedia se cortará un momento. Actívalo si a menudo cambias la voz mientras ves vídeos; si principalmente envías mensajes de voz manteniendo pulsado para hablar y quieres que el principio también sea del micrófono de los auriculares, déjalo desactivado.
  - Si elegiste auriculares Bluetooth pero no están conectados / no se encuentra el micrófono Bluetooth, esta vez retrocederá automáticamente y retirará el enlace de llamada abierto para Bluetooth (no dejará los auriculares siempre en modo llamada).
  - **Android 12 o superior**: el micrófono Bluetooth solo se puede obtener con grabación de llamada; MicMask fija esa forma de grabación y ya no la cambia para evitar que otra aplicación se quede con el micrófono. Al empezar el cambio de voz espera a que el enlace de llamada Bluetooth esté listo (máximo unos 3 segundos) y, tras empezar a grabar, los auriculares tardan aún 2–3 segundos en dar sonido; durante ese tiempo la línea de estado muestra «Esperando el micrófono Bluetooth…», es normal. Si en 8 segundos no se lee ni un fotograma, esta vez cambia al micrófono del teléfono y avisa «El micrófono Bluetooth no abrió el enlace de llamada; se cambió al micrófono del teléfono», sin volver a probar Bluetooth esta vez.
  - Si están conectados a la vez el coche y unos auriculares, se prefiere el auricular que está reproduciendo contenido multimedia (Android 13 o superior). Con auriculares LE Audio, al empezar a grabar se reproduce un silencio de 3 segundos para ayudar a algunos auriculares a establecer el enlace; no se oye.
  - Si en los 8 segundos tras empezar a grabar hay datos pero nunca sonido, no cambia al micrófono del teléfono: solo avisa «Sin sonido del micrófono Bluetooth durante 8 s. Prueba a hablar; si sigue en silencio, pon la entrada en el micrófono del teléfono»; solo cambia si no llega ni un fotograma.
  - Si la aplicación destino está grabando y el micrófono Bluetooth lleva 8 segundos seguidos sin sonido, la línea de estado de inicio avisa «El micrófono Bluetooth lleva 8 s en silencio mientras la aplicación destino graba» y tocando «Usar micrófono del equipo» de al lado la entrada pasa al micrófono del equipo. Si la destino no graba, no avisa.
  - Si la aplicación destino (por ejemplo una llamada de voz) también usa grabación de llamada y comparte la misma entrada con el micrófono Bluetooth, puede colarse la voz de la otra parte o el sonido inyectado. La línea de estado avisa «El micrófono Bluetooth comparte la grabación de llamada con la aplicación destino; puede colarse audio», también con «Usar micrófono del equipo» al lado; máximo un aviso por cambio de voz y MicMask no cambia la forma de grabación por su cuenta (el micrófono Bluetooth solo admite esa).
  - **Micrófono Bluetooth con grabación de llamada (fuente 7)** (solo se muestra si elegiste auriculares Bluetooth, debajo de «Ocupación según necesidad», activado por defecto): es todo lo anterior para Android 12 o superior. Al desactivarlo, el micrófono Bluetooth se graba como antes: fuente original, reconstrucción una vez si todo es cero y, si sigue en cero, cambio al micrófono del teléfono; en teléfonos que solo aceptan grabación de llamada, como Android 17, desactivarlo puede dejarlo siempre en silencio. Se aplica la próxima vez que inicies el cambio de voz.
- **Modo de reducción de ruido**: activado = cancelación de eco + reducción de ruido (grabación de llamada); desactivado = micrófono original, prioridad a la calidad de sonido. Cambiarlo durante el cambio de voz reiniciará el cambio de voz.
- **Retorno en tiempo real**: envía la voz cambiada a los auriculares. **Con altavoz habrá pitidos; usa auriculares**; si lo activas sin auriculares, primero se pedirá confirmación.
- **Grabación compatible**: en algunos equipos la grabación de MicMask fallará y entonces se activará automáticamente la grabación compatible; al activar este interruptor se usará siempre la forma compatible. Si te encuentras con «tras iniciar el cambio de voz no hay datos de micrófono», puedes probarlo.
- **Interruptor de ventana flotante**: consulta [Ventana flotante](#ventana-flotante).

### Reconocimiento de huella de voz

Ubicación: **Ajustes → Reconocimiento de huella de voz**; solo actúa sobre el cambio de voz con IA en tiempo real. Tres modos a elegir: desactivado (predeterminado) / umbral de huella de voz / enfoque de huella de voz (Alkove).

- **Umbral de huella de voz**: primero registra tu huella de voz (unos 10 segundos; registrarla con el cambio de voz activado es más preciso, porque usa la misma vía de sonido que el cambio de voz real). Después, cada segmento de habla se comparará en similitud con tu huella de voz: por encima del **umbral de paso** se considera que eres tú y la voz se cambia con normalidad; por debajo del umbral de atenuación (paso − 0,07) se considera otra persona y la voz cambiada se atenúa 20 dB; entre ambos se mantiene el juicio anterior y, cuando terminas de hablar, se sigue dejando pasar 0,7 segundos.
- **Umbral recomendado**: la similitud de la propia persona varía mucho según el teléfono y el entorno (en algunos equipos la propia persona solo tiene 0,4–0,6). Tras registrar la huella de voz, habla con normalidad con el umbral de huella de voz activado y, cuando se acumulen 20 similitudes de tu propia voz, debajo del umbral de paso se mostrará el «umbral de paso recomendado»: toma el tramo bajo de esas similitudes (percentil 10), réstale 0,05, redondea hacia abajo a 0,05 y el rango es 0,25–0,70. Solo al tocar «Adoptar» cambiará al valor recomendado; **no cambiará automáticamente el umbral que hayas ajustado**; cuando ya sea el valor recomendado se mostrará «Adoptado». El valor recomendado solo se calcula con las primeras 120 similitudes tras el registro; si en ese tiempo habla mucho otra persona, el valor recomendado quedará bajo; si llega al límite inferior 0,25 significa que tu propia similitud ya es baja y se recomienda volver a registrar con el cambio de voz activado en el entorno que uses normalmente. Tras volver a registrar la huella de voz, el valor recomendado se recalcula.
- Si tus palabras se atenúan a menudo: mira primero si hay un umbral recomendado y adóptalo, o baja manualmente el umbral de paso. Si se filtra la voz de otra persona: súbelo.

---

## Importar voces

MicMask **no incluye ningún modelo de voz**. Hay tres formas de conseguirlos:

### 1. Descargar desde el repositorio de modelos (recomendado)

Consulta la sección anterior. Las voces del repositorio ya están convertidas al formato de transmisión adecuado para la inferencia en tiempo real en el teléfono; se descargan y se usan, y es lo más rápido.

### 2. Importar directamente en el teléfono un RVC .pth (puede llevar .index)

Sirve cuando solo tienes los archivos `.pth` (y `.index`) producidos por el entrenamiento RVC.

1. Pon los archivos `.pth` y el `.index` correspondiente en el teléfono.
2. En **Cambiar voz → Cambio de voz con IA**, toca «Importar modelo» y en el selector de archivos **selecciona a la vez el `.pth` y el `.index`** (mantén pulsado para selección múltiple).
3. La app generará en este teléfono dos voces en tiempo real, «nivel estándar» y «nivel de ahorro», y convertirá el `.index` en un índice de recuperación reducido (por defecto conserva 10 000 elementos; puedes cambiarlo a 30 000 o todos en «Límite de elementos de recuperación» de «Avanzado» en la página de IA). En general tarda de decenas de segundos a uno o dos minutos; durante ese tiempo no salgas.

También puedes, en QQ / WeChat / el gestor de archivos, usar «Compartir» o «Abrir con» sobre el archivo `.pth` y elegir «Importar a MicMask» (consulta [Compartir y abrir con](#compartir-y-abrir-con)).

Alcance admitido y limitaciones:

- Admite RVC v1 / v2, frecuencias de muestreo de 32k / 40k / 48k, y **debe ser un modelo con tono (f0)**.
- Los modelos sin tono y las estructuras no convencionales (como una tasa de sobremuestreo personalizada) avisarán de que no son compatibles.
- Los `.pth` antiguos (formato no zip) deben volver a guardarse primero en una computadora con una versión nueva de PyTorch.
- Sin `.index` también se puede usar, solo que la «proporción de recuperación» no se podrá ajustar. Al importar un `.index` por separado, el nombre de archivo debe contener el nombre de la voz para que la app sepa a qué voz pertenece.

### 3. Importar un zip de modelo u ONNX

- **Zip de modelo / .onnx de transmisión**: el modelo de transmisión convertido en una computadora con `tools/convert_rvc.py`, incluido en el proyecto (nombres de archivo como `<voz>_stream_qdq.onnx`, `<voz>_stream_b50_qdq.onnx`), empaquetado en zip o seleccionado directamente para importar. Es el formato más rápido y recomendado.
- **ONNX compatible**: el RVC ONNX exportado por w-okada voice-changer también se puede importar directamente y la voz llevará la marca «Modo de compatibilidad». Es el modelo original de inferencia por segmentos completos y **mucho más lento que la versión de transmisión**: sirve para el cambio de voz grabado y reproducido, y en tiempo real solo se recomienda en teléfonos de alto rendimiento. Se recomienda convertirlo a la versión de transmisión con `convert_rvc.py`.

| Forma | Velocidad | Recuperación (index) | Recomendación |
| --- | --- | --- | --- |
| Descarga del repositorio | La más rápida | Según lo que ofrezca el repositorio | ★★★ |
| Importar .pth (+ .index) en el teléfono | Rápida (cuantización en este teléfono) | Compatible | ★★★ |
| Zip / .onnx de transmisión convertido en computadora | La más rápida | Según si se incluyó al convertir | ★★ |
| ONNX compatible (w-okada) | Lenta | No compatible | ★ |

> Importa solo tu propia voz o modelos ya autorizados; más detalles en [Aviso legal y licencia de los modelos](#aviso-legal-y-licencia-de-los-modelos).

---

## Cambio de voz normal y tarjeta de sonido

### Cambio de voz normal

Ubicación: barra inferior **Cambiar voz** → en la parte superior cambia a **Cambio de voz normal**. Subida/bajada de tono de baja latencia más efectos de timbre, sin necesidad de modelo de IA y con pocos requisitos de rendimiento del teléfono.

- **Ajustes preestablecidos de línea de voz**: voz original, de hombre a mujer, niña, mujer madura, de mujer a hombre, hombre mayor, monstruo, robot, sonido de teléfono. Puedes cambiar la visualización entre «▦ Cuadrícula / ☰ Lista».
- **Tono y volumen**: tono (semitonos) y ganancia de volumen.
- **Timbre**: grosor (frecuencias bajas), claridad (frecuencias medias), brillo (frecuencias altas), quitar lo apagado (corte de graves), ronquera (excitación), sensación de espacio (reverberación), supresión de ruido de fondo (puerta de ruido).
- **Guardar como ajuste preestablecido**: guarda los parámetros actuales como tu propio ajuste preestablecido (★). Mantén pulsado un ajuste ★ para compartirlo, renombrarlo o eliminarlo; el código para compartir empieza por `MICMASK-PRESET:` y se puede pegar directamente en un chat para enviárselo a un amigo, que solo tiene que tocar «Importar». A los ajustes preestablecidos con el mismo nombre se les añadirá automáticamente (2)(3).

Estos parámetros solo actúan en el modo de cambio de voz normal y no se afectan con la tarjeta de sonido. Cuando en «Efectos posteriores» de la página de cambio de voz con IA se elige «Cambio de voz normal», la salida de la IA también aplicará el timbre de aquí (sin el tono).

### Tarjeta de sonido virtual

Ubicación: barra inferior **Cambiar voz** → en la parte superior cambia a **Tarjeta de sonido virtual**. **Necesita el modo Shizuku**. Ofrece ajustes preestablecidos de escenario y mandos y deslizadores de espacio, dinámica, ecualización / bus, etc., adecuados para cantar, hacer directos y otros escenarios. Toca dos veces un mando o deslizador para restablecerlo. El interruptor de retorno de auriculares está en Ajustes; con altavoz habrá pitidos, usa auriculares. Cuando en «Efectos posteriores» de la página de cambio de voz con IA se elige «Tarjeta de sonido virtual», la salida de la IA también aplicará los parámetros de aquí.

---

## Ventana flotante

Para abrirla: **Ajustes → Ajustes de cambio de voz → Interruptor de ventana flotante** (la primera vez hay que conceder el permiso de «ventana flotante / mostrar sobre otras aplicaciones»).

- **Toca** la bola flotante para expandir la ventana de control: cambiar de modo (IA / normal / tarjeta), elegir ajustes preestablecidos y ver el rendimiento; **toca dos veces** para abrir la app; **mantén pulsado** para cerrar la ventana flotante.
- Toca el botón de modo para iniciar y tócalo otra vez para detener; arrastra la bola flotante para pegarla al borde.
- En la ventana de control puedes activar y desactivar rápidamente «Retorno» y «Reducción de ruido» (en modo IA también hay el botón «Posterior»; consulta [Efectos posteriores](#efectos-posteriores)), reproducir paquetes de efectos de sonido y audio local (toca un material para enviarlo al micrófono) y ver la temperatura de la batería, la memoria, el número de interrupciones, etc. Tras desactivar todos los paquetes de efectos de sonido en la página «Voz», toda la columna «Paquetes de efectos de sonido» de la ventana de control se ocultará (sin dejar hueco); al activar cualquier paquete volverá a mostrarse.
- Mantén pulsado «⤡» en la esquina inferior derecha de la ventana de control y arrastra para ajustar libremente el ancho y el alto; toca dos veces «⤡» para recuperar el tamaño predeterminado.
- Ajustes de apariencia (se muestran tras activar el interruptor de ventana flotante): tamaño de la bola flotante, opacidad de la bola flotante, escala del contenido de la ventana de control, opacidad de la ventana de control, «al recogerla, pegarse automáticamente al borde semioculta» (tras 3 segundos sin operar, la bola flotante se retrae hasta la mitad del borde de la pantalla) y «Restablecer valores predeterminados» para restaurarlo con un toque.
- En modo normal, en la ventana flotante también puedes mantener pulsado para grabar una frase y, al soltar, se convertirá y saldrá por el altavoz.

### Mosaico de ajustes rápidos

Desliza hacia abajo la barra de notificaciones → edita los ajustes rápidos y arrastra el mosaico «MicMask» (el icono es la máscara con micrófono de MicMask) al panel. Tócalo una vez para iniciar / detener el cambio de voz en tiempo real; si el mosaico está encendido significa que la voz se está cambiando y el texto pequeño de debajo muestra «Cambiando la voz» o «Desactivado».

- Detener: se detiene directamente, sin abrir la app.
- Iniciar: el sistema exige que el servicio en primer plano de micrófono se inicie en primer plano, así que primero se abrirá MicMask y luego se iniciará; si el inicio tiene éxito y no hay ningún aviso que debas tratar, unos 1,5 segundos después volverá automáticamente a la aplicación anterior. En casos como falta de modelo o Shizuku sin autorizar, se quedará en la app mostrando el aviso original.
- Usa el modo de cambio de voz y la voz actualmente seleccionados, igual que el botón «Iniciar» de la página Cambiar voz.

---

## Cambio de voz de archivos, texto a voz y paquetes de efectos de sonido

### Cambio de voz de archivos

Ubicación: parte inferior de la página **Cambiar voz → Cambio de voz con IA**, «Más → Cambio de voz de archivos». Convierte un audio completo, basado en síntesis RVC, con mejor calidad de sonido que el cambio de voz en tiempo real.

1. **Modelo por frases**: la primera vez hay que «Descargar en línea el modelo por frases» (unos 75 MB, sintetizador + índice de recuperación) o «Importar el modelo desde el teléfono» (zip o .onnx / .bin) y luego tocar «Cargar modelo». Una vez cargado permanecerá en memoria y tocándolo otra vez se puede liberar la memoria.
2. **Entrada**: «Seleccionar audio» (admite wav / mp3 / m4a / flac / ogg) o directamente «Grabar»; también puedes compartir un audio desde QQ / WeChat / el gestor de archivos a «Importar a MicMask» y luego elegir «Cambio de voz de archivos». Los audios grabados e importados se guardarán en «Grabaciones históricas». Las voces SILK de QQ / WeChat se reconocerán y se pedirá convertirlas primero.
3. **Parámetros**: cambio de tono (de voz masculina a femenina suele ser +8 ~ +12), recuperación de voz (más parecido a la voz de destino, un poco más lento), proporción de mezcla de recuperación, protección de segmentos sin voz (por defecto 0,33). En «Parámetros avanzados» están el ID del hablante, la superposición de empalme y los hilos de inferencia; si no los conoces, déjalos por defecto.
4. Toca «Iniciar cambio de voz». Los audios largos se dividirán automáticamente por el punto más silencioso para procesarlos, la barra de notificaciones mostrará el progreso y puedes «Cancelar la conversión» en cualquier momento.
5. **Resultado**: escuchar la prueba, exportar (se guarda en «Música/MicMask», se puede elegir WAV o M4A), añadir a un paquete de efectos de sonido, establecer como pendiente de envío, enviar al micrófono. Los resultados recientes se guardan en «Resultados históricos».

Cuando no necesites el cambio de voz de archivos, puedes «Eliminar el modelo por frases» para liberar espacio; los modelos de características / tono compartidos con el cambio de voz en tiempo real se conservarán.

### Texto a voz

Ubicación: «Más → Texto a voz». Introduce texto para sintetizar voz, basado en GPT-SoVITS, todo calculado en el teléfono; una frase tarda decenas de segundos.

- La primera vez hay que descargar el modelo de síntesis desde el repositorio (solo se descargan los archivos que faltan) o importarlo desde el teléfono.
- **Solo admite chino**; el inglés y los números se ignorarán.
- Se puede elegir el «tono emocional» (cada tono emocional lleva un fragmento de voz original de referencia e imita sus subidas y bajadas y su ritmo) y la «velocidad de habla»; los parámetros avanzados incluyen temperatura de muestreo, Top-K, Top-P y penalización por repetición, y los valores predeterminados son los más estables.
- El resultado sintetizado se puede escuchar y enviar al micrófono; los usados entrarán en «Voces frecuentes» y los poco usados se limpiarán automáticamente.

### Paquetes de efectos de sonido y audio local

Ubicación: barra inferior **Voz**.

- **Paquetes de efectos de sonido**: 9 efectos de sonido preestablecidos integrados (licencia CC0). «Añadir efecto de sonido» admite audios comunes como mp3, m4a, wav, ogg y flac, y puedes elegir el grupo; «Importar paquete de efectos de sonido» importa un `.mim3` compartido por otra persona (también puedes compartir directamente el `.mim3` a «Importar a MicMask»); «Crear paquete de efectos de sonido» empaqueta audios del teléfono en un `.mim3` (se guarda en `Download/MicMask/<nombre del grupo>.mim3`); a la derecha del título de cada grupo, «Exportar» puede empaquetarlo para compartir.
- **Audio local**: importa música o grabaciones del teléfono; también puedes «compartir» un audio en WeChat / QQ / el gestor de archivos a «Importar a MicMask» y elegir «Importar audio local» (primero se copiará al directorio privado de la app y el nombre tomará el nombre de archivo original).
- **Materiales del repositorio**: efectos de sonido ofrecidos en la lista del repositorio de modelos, que se pueden descargar directamente.
- Toca una tarjeta para escuchar la prueba (altavoz) y toca «Enviar al micrófono» para reproducirlo para la otra persona. El envío al micrófono se superpondrá después del cambio de voz; si no estás cambiando la voz, abrirá automáticamente el canal del micrófono con el modo tarjeta de sonido. Puedes ajustar el volumen, «repetir al enviar al micrófono» y «Detener todo» con un toque.
- Mantén pulsado un material para entrar en selección múltiple y poder eliminarlo o renombrarlo.
- «Reproducir por altavoz al enviar al micrófono» (un interruptor para paquetes de efectos de sonido y otro para audio local): al mismo tiempo que se envía a la otra persona, en este teléfono se reproduce otra copia con el volumen multimedia (altavoz o auriculares actuales). **En el retorno en tiempo real solo está tu voz humana, sin efectos de sonido**; si quieres oír en este teléfono el efecto enviado, actívalo; aunque el retorno esté activado, se seguirá reproduciendo por altavoz con normalidad. El altavoz puede ser captado por el micrófono; se recomienda usar auriculares.

> En modo normal no hay inyección de micrófono y los efectos de sonido saldrán por el altavoz.

---

## Compartir y abrir con

Al tocar «Compartir» o «Abrir con» sobre un archivo en QQ / WeChat / el gestor de archivos, MicMask solo tiene una entrada: **Importar a MicMask**. La app lo derivará automáticamente según el tipo de archivo:

| Archivo | Destino |
| --- | --- |
| Paquete de efectos de sonido `.mim3` | Importa el paquete de efectos de sonido y abre la página «Voz» |
| Archivos de modelo (`.zip` / `.pth` / `.onnx` / `.index` / `.bin`) | Importa la voz (igual que «Importar modelo») |
| Audio normal (mp3 / wav / m4a / ogg / flac, etc.) | Aparece un cuadro para elegir: **Cambio de voz de archivos** (un fragmento cada vez; si hay varios, abre el primero), **Importar audio local** (selección múltiple, se importa a «Voz → Audio local») o **Añadir a un paquete de efectos de sonido** (se añade al grupo «Mis efectos de sonido») |
| Otros | Avisa de que no se puede reconocer |

> Las voces SILK de QQ / WeChat no las puede decodificar el sistema; tras elegir «Cambio de voz de archivos» o «Importar audio local» se pedirá convertirlas primero a mp3 / wav.

---

## Transmitir

Ubicación: barra inferior **Transmitir**. Intercambia sonido entre el teléfono y una computadora (MicMask para computadora o MicYou para computadora) o entre dos teléfonos. La página, de arriba abajo, es: **Enviar**, **Recibir**, Avanzado (incluido «Cambiar la voz para la otra parte») y conexión remota.

> Desde 2.1.1-alpha.25, la página Transmitir vuelve a las dos tarjetas «Enviar» y «Recibir», y **las dos se pueden activar a la vez** (el «modo de elegir uno de cuatro» de alpha.19–24 se ha eliminado). Al actualizar, los ajustes antiguos se convierten automáticamente: enviar voz cambiada → enviar; recibir e inyectar → recibir; pedir a la otra parte que cambie la voz por ti → enviar + recibir; cambiar la voz para la otra parte → solo activar «Cambiar la voz para la otra parte» en Avanzado.

### Enviar, recibir, cambiar la voz para la otra parte

- **Enviar**: toca un dispositivo en la tarjeta de envío (o escanea un código / introduce la dirección a mano) y empezará a enviar. **Lo que se envía se elige automáticamente**:
  1. Cuando la recepción está inyectando → se envía el **micrófono real** (obtenido mediante el servicio de inyección; nunca se devolverá el sonido recibido, no se formará un bucle);
  2. si no, si este teléfono está cambiando la voz → se envía la **voz ya cambiada** (la otra parte oye el resultado del cambio de voz);
  3. si no hay ninguno de los dos → la propia app graba el **micrófono original**.
- **Recibir**: tras activar el interruptor, este teléfono empezará a escuchar y en la tarjeta se mostrarán el código de emparejamiento, el código QR y la dirección de este teléfono. El sonido recibido **sustituye al micrófono y se envía a la aplicación de destino de este teléfono** (necesita el modo Shizuku / ROOT / permisos del sistema; en modo normal solo puede salir por el altavoz). Cuando este teléfono está cambiando la voz, el sonido recibido pasará a salir por el altavoz y, al detener el cambio de voz de este teléfono, volverá automáticamente a inyectarse.
- **Cambiar la voz para la otra parte** (en «Avanzado»): este teléfono actúa como nodo de inferencia; cuando un dispositivo conectado (otro teléfono o una computadora) lo solicita, usa la voz actual de este teléfono para cambiarle la voz y la devuelve por la misma conexión. **Solo ayuda a la otra parte a cambiar la voz; no inyectará la voz de la otra parte en este teléfono**; si este teléfono debe inyectar el sonido recibido, activa además «Recibir». Activarlo a la vez que el cambio de voz de este teléfono competirá por el cálculo y la página avisará, pero no lo prohibirá.
- **Pedir automáticamente a la otra parte que cambie la voz** (en «Avanzado», activado por defecto): cuando «Recibir» de este teléfono está activado, al conectarse a un dispositivo con «Cambiar la voz para la otra parte» activado le pedirá automáticamente que cambie la voz por ti: este teléfono envía la voz original, la otra parte la cambia y la devuelve, y este teléfono la inyecta en la aplicación de destino. Cuando la otra parte apague «Cambiar la voz para la otra parte», esté ocupada o la inferencia falle, pasará automáticamente a envío normal y se explicará en la tarjeta de envío. Si no lo quieres, puedes apagarlo.

**Método de conexión (general)**: conecta los dos dispositivos al mismo Wi-Fi (se recomienda 5 GHz) o que uno comparta un punto de acceso. La parte que recibe la conexión activa «Recibir» (o «Cambiar la voz para la otra parte») y en la página aparecerán un código QR y un código de emparejamiento; la parte que se conecta lo toca en la lista de dispositivos de la tarjeta de envío (si falta el código de emparejamiento, introdúcelo) o toca «Escanear código». Los dispositivos conectados una vez se recordarán y la próxima vez que abras la app se conectarán automáticamente («Recibir» también se restaurará automáticamente). Si no están en la misma red, usa la [Conexión remota](#conexión-remota-contraída-por-defecto) de abajo.

**Si no se encuentra / la computadora se conecta al punto de acceso de este teléfono** (desde 2.1.4-alpha.7): cuando «Recibir» de este teléfono está activado, se anunciará en la red local (mDNS). El servicio de difusión del sistema a veces se atasca y no responde; la app lo reintentará automáticamente 2 veces; si sigue sin funcionar, la tarjeta «Recibir» avisará «La difusión en la red local no ha surtido efecto; la computadora puede escanear el código QR o introducir manualmente la IP de este teléfono». Cuando este teléfono tiene el punto de acceso activado y la computadora está conectada a ese punto de acceso, la difusión suele ser inestable y la tarjeta también dará directamente la misma sugerencia. En ese caso, en la versión para computadora escanea el código QR de este teléfono, pega el enlace o rellena manualmente la dirección de este teléfono que aparece en la tarjeta; tras conectarse una vez, la versión para computadora, al escanear, también sondeará directamente la dirección anterior.

**Conectar la computadora por USB**: si en la computadora está instalado adb y el teléfono tiene activada la depuración USB, en MicMask para computadora toca «Conexión USB con un toque» (o ten activada la «Conexión automática USB»; también puedes ejecutar tú `adb reverse tcp:47310 tcp:47310`). Después, en «Enviar» del teléfono rellena a mano **127.0.0.1** (en el código de emparejamiento pon el que muestra la computadora). Por USB solo hay esta conexión y **las dos direcciones pasan por ella**:

- Teléfono → computadora: basta con que «Enviar» del teléfono se conecte a 127.0.0.1.
- Computadora → teléfono: la asignación USB ocupará el puerto de recepción 47310 del teléfono, así que «Recibir» del teléfono ya no escuchará por sí mismo y la tarjeta mostrará «La asignación USB ha ocupado el puerto 47310: conéctate a 127.0.0.1 en "Enviar"…». Mantén «Recibir» del teléfono activado y «Enviar» conectado a 127.0.0.1 y luego, en la versión para computadora, toca enviar a este teléfono; el sonido de la computadora se devolverá al teléfono por la misma conexión y se inyectará (igual que en «enviar y recibir a la vez», el envío del teléfono en ese momento toma el micrófono real y no habrá bucle).
- Tras desenchufar el cable USB, «Recibir» del teléfono volverá automáticamente a la escucha normal en unos segundos y la conexión Wi‑Fi se podrá usar como siempre.

> En versiones anteriores, con USB conectado, «Recibir» del teléfono siempre avisaba «El puerto 47310 está ocupado» y lo reintentaba cada 5 segundos; era por este motivo. Cuando el puerto está realmente ocupado por otro programa, los reintentos automáticos se irán haciendo más lentos (5, 10, 30, 60 segundos) y tras 10 veces se detendrán; apagar y volver a encender «Recibir» permite reintentarlo.

### Qué vía se oye en el retorno

El retorno de Transmitir (Avanzado → Retorno de Transmitir) reproduce **la vía que finalmente se envía a la aplicación de destino**; usa auriculares:

- **Al recibir e inyectar**: reproduce el sonido recibido e inyectado. Por ejemplo, tras procesarlo el software de cambio de voz de la computadora y devolverlo al teléfono, en el retorno se oirá la voz cambiada por la computadora, no la propia del teléfono.
- **Solo enviando y este teléfono cambiando la voz**: reproduce el resultado del cambio de voz de este teléfono (el retorno del servicio de inyección).
- **Solo enviando y este teléfono sin cambiar la voz**: pide a la otra parte que devuelva el sonido que ha recibido (tasa de bits baja); si la otra parte es una versión antigua o no lo devuelve, se puede reproducir la voz original local (se marcará como «voz original»).
- **Al pedir a la otra parte que cambie la voz por ti**: reproduce la voz cambiada devuelta por la otra parte.

Si el retorno se oye bajo, en **Volumen de retorno**, debajo de «Retorno de Transmitir», ajústalo a +6 / +12 / +18 dB (tras amplificar se limita suavemente de forma automática). Solo cambia el retorno que oyes tú; no cambia el sonido enviado a la aplicación de destino ni a la otra parte. Si en la otra parte suena muy alto y aquí muy bajo, exporta los registros y mira el «nivel» en la línea «Transmitir: recibir ←»: si los segmentos con sonido están por debajo de −30 dBFS, el sonido enviado por la otra parte ya es bajo en sí y hay que revisar el volumen de salida del software de la otra parte o del dispositivo de captura.

### 8 formas de uso (dos dispositivos × dónde está el micrófono)

Primero determina **quién habla (dónde está el micrófono)**, **quién cambia la voz** y **a qué aplicación de qué dispositivo debe llegar finalmente el sonido**, y luego ajusta según la tabla. «Inyectar» necesita que ese teléfono tenga el modo Shizuku / ROOT / permisos del sistema (o el módulo de MicMask).

| # | Dos dispositivos | Micrófono en | Quién cambia la voz | Ajustes de A | Ajustes de B | El sonido llega finalmente a |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Teléfono A → teléfono B | A | A (MicMask) | Inicia el cambio de voz en la página Cambiar voz; en Transmitir, «Enviar» toca B | «Recibir» | La aplicación de destino de B |
| 2 | Teléfono A ↔ teléfono B | B | A (MicMask) | En Avanzado, «Cambiar la voz para la otra parte» | «Recibir» + «Enviar» toca A (pedir automáticamente a la otra parte que cambie la voz) | La aplicación de destino de B |
| 3 | Teléfono A → computadora B | Teléfono | Teléfono (MicMask) | Inicia el cambio de voz; «Enviar» toca la computadora | Versión para computadora «Recibir», «Reproducir en» CABLE Input | El software de la computadora que elija «CABLE Output» como micrófono |
| 4 | Teléfono A ↔ computadora B | Computadora | Teléfono (MicMask) | En Avanzado, «Cambiar la voz para la otra parte» | Versión para computadora «Pedir al teléfono que cambie la voz por ti» + conectarse al teléfono; «Recibir» reproduce en CABLE Input | El software de la computadora que elija «CABLE Output» |
| 5 | Computadora A → teléfono B | Computadora | Software de cambio de voz de la computadora (RVC, etc.) | Versión para computadora «Enviar», «Canal de entrada» = salida del software de cambio de voz | «Recibir» | La aplicación de destino del teléfono B |
| 6 | Computadora A ↔ teléfono B | Teléfono | Software de cambio de voz de la computadora | Versión para computadora «Recibir» (reproducir en = entrada del software) + «Enviar» (canal de entrada = salida del software) | «Enviar» toca la computadora + «Recibir» | La aplicación de destino del teléfono B |
| 7 | Computadora A → computadora B | A | Software de A (opcional) | Versión para computadora «Enviar», canal de entrada = micrófono o salida del software | Versión para computadora «Recibir», reproducir en CABLE Input | El software de B que elija «CABLE Output» |
| 8 | Computadora A ↔ computadora B | B | Software de A | Versión para computadora «Recibir» (reproducir en = entrada del software) + «Enviar» (canal de entrada = salida del software) conectarse a B | Versión para computadora «Enviar» conectarse a A + «Recibir» reproducir en CABLE Input | El software de B que elija «CABLE Output» |

Explicación una por una:

1. **Teléfono A → teléfono B, A habla, A cambia la voz, B inyecta**: A inicia el cambio de voz en la página Cambiar voz y en «Enviar» de Transmitir toca B; B activa «Recibir». Lo que A envía es la voz ya cambiada y B la envía a su WeChat / QQ / juego / grabadora. Retorno: A oye el cambio de voz de este teléfono; B no necesita retorno (el sonido no es de B).
2. **Teléfono A ↔ teléfono B, B habla, A cambia la voz por B, B inyecta** (cuando B va lento): A activa en «Avanzado» «Cambiar la voz para la otra parte» (A elige bien la voz y puede ejecutar el cambio de voz con IA); B activa «Recibir» y luego en «Enviar» toca A. Cuando «Pedir automáticamente a la otra parte que cambie la voz» de B está activado, pedirá automáticamente a A que cambie la voz: B envía la voz original → A cambia la voz → se devuelve a B → B la inyecta en la aplicación de destino. En el retorno de B se oirá la voz cambiada devuelta por A. A solo ayuda a cambiar la voz y no inyectará la voz de B en el propio A.
3. **Teléfono A → computadora B, el teléfono habla, el teléfono cambia la voz** (el teléfono como micrófono con cambio de voz para la computadora): el teléfono inicia el cambio de voz y en «Enviar» toca la computadora; la versión para computadora activa «Recibir» y en «Reproducir en» elige **CABLE Input** (VB-CABLE; en la versión para computadora se puede instalar con un toque). El software de chat / juego / grabación de la computadora elige como micrófono **CABLE Output**.
4. **Teléfono A ↔ computadora B, la computadora habla, el teléfono cambia la voz por la computadora**: el teléfono activa en «Avanzado» «Cambiar la voz para la otra parte»; la versión para computadora activa «**Pedir al teléfono que cambie la voz por ti**», en «Canal de entrada» elige el micrófono de la computadora y se conecta al teléfono (el teléfono debe tener activado «Cambiar la voz para la otra parte» y en la lista se marcará «Puede cambiar la voz para la otra parte»). La computadora envía la voz original → el teléfono cambia la voz → se devuelve a la computadora y se reproduce en el dispositivo de «Reproducir en» (elige CABLE Input); el micrófono del software de la computadora elige CABLE Output. En el retorno de la computadora se oirá la voz cambiada devuelta por el teléfono.
5. **Computadora A → teléfono B, la computadora habla, el software de cambio de voz de la computadora cambia la voz, el teléfono inyecta**: MicMask para computadora **no cambia la voz por sí mismo**; el cambio de voz se deja al software que hayas instalado, como RVC o w-okada. La entrada del software elige el micrófono de la computadora y la salida una línea virtual (o cualquier altavoz); el «Canal de entrada» de «Enviar» de la versión para computadora elige esa línea virtual (o «Aplicación: nombre del software» para capturar el sonido por proceso). El teléfono activa «Recibir» y el sonido se inyecta en la aplicación de destino del teléfono (necesita Shizuku / ROOT / permisos del sistema / módulo). Sirve para casos como la grabadora del sistema de vivo / iQOO, donde al abrir el micrófono del teléfono el sistema lo silencia: en ese momento el teléfono **no debe** activar «Enviar» (si lo activa usará el micrófono del teléfono).
6. **Computadora A ↔ teléfono B, el teléfono habla, el software de cambio de voz de la computadora cambia la voz, el teléfono inyecta** (uso bidireccional de alpha.17): el teléfono activa «Recibir» y luego en «Enviar» toca la computadora (el teléfono envía la voz original del micrófono real). La versión para computadora activa a la vez «Recibir» y «Enviar» y el cableado (puente) se conecta así: **«Reproducir en» de la versión para computadora = entrada del software de cambio de voz** (por ejemplo, reproducir en CABLE Input y la entrada del software elige CABLE Output) y **la salida del software de cambio de voz = «Canal de entrada» de la versión para computadora** (otra línea virtual o «Aplicación: nombre del software»). Voz original del teléfono → el software de la computadora cambia la voz → se devuelve al teléfono → el teléfono la inyecta en la aplicación de destino. En el retorno del teléfono se oirá la voz cambiada por la computadora. El propio teléfono **no debe** iniciar el cambio de voz (si no, el sonido recibido pasará a salir por el altavoz). El «Diagrama de referencia de dispositivos de sonido» de la versión para computadora puede ayudarte a cotejar cómo conectar estos dos cables.
7. **Computadora A → computadora B, A habla**: ambas tienen instalado MicMask para computadora. A «Enviar» se conecta a B y en «Canal de entrada» elige el micrófono (o la salida del software de cambio de voz de A); B «Recibir», «Reproducir en» CABLE Input, y el micrófono del software de B elige CABLE Output. Entre versiones para computadora solo se hace de puente y el procesamiento se deja a tu propio software.
8. **Computadora A ↔ computadora B, B habla, el software de A procesa**: B «Enviar» se conecta a A (canal de entrada = micrófono de B) y a la vez B «Recibir» reproduce en CABLE Input; A «Recibir» reproduce en la entrada del software de cambio de voz, A «Enviar» se conecta a B y el canal de entrada = salida del software de cambio de voz. El micrófono del software de B elige CABLE Output.

> Consejo: cuando enviar y recibir están activados a la vez y la otra parte usa altavoz, la otra parte puede oír eco; usa auriculares; cuando el teléfono envía y recibe a la vez abrirá el micrófono de este teléfono y algunas aplicaciones pueden ser silenciadas por el sistema (consulta abajo la sección de vivo / iQOO).

### Avanzado (contraído por defecto)

Toca «Avanzado Expandir ▾» y los elementos, en orden, son:

1. **Conexión automática** (activada por defecto): al abrir la app restaura la recepción, se conecta a los dispositivos emparejados y, tras desconectarse, se reconecta automáticamente. Tras tocar manualmente «Detener envío» ya no enviará automáticamente hasta que vuelvas a conectarte manualmente una vez.
2. **Nombre de este dispositivo**: el nombre que ve la otra parte al buscar y conectarse en la red local.
3. **Protocolo de transmisión**: propio de MicMask (cifrado, recomendado) o compatible con MicYou (texto plano, solo envía PCM). No se puede cambiar mientras el envío y la recepción están en marcha.
4. **Preferencia de codificación**: Opus (ahorra datos, resistente a la pérdida de paquetes) o PCM (USB / conexión directa por punto de acceso). La preferencia del receptor tiene prioridad: cuando este teléfono recibe, la otra parte le enviará con la codificación de aquí; cuando este teléfono envía, lo hará según el ajuste del receptor, sin mirar aquí. Cuando el teléfono envía a la versión para computadora se usa la «Codificación de recepción (teléfono → computadora)» de la versión para computadora (Opus por defecto); si quieres usar PCM, cámbialo en la versión para computadora (en la versión para computadora publicada actualmente hay que cerrar primero la recepción para cambiarlo). La codificación realmente usada se ve en la línea de estado de envío y en el registro «Transmitir: codificación de envío → … según la preferencia de recepción de la otra parte se usa X». Desde 2.1.4-alpha.6 también se puede cambiar mientras el envío y la recepción están en marcha: al cambiarlo se avisa de inmediato a los dispositivos conectados y la otra parte (teléfono / versión para computadora 2.1.1-alpha.13 o posterior) cambiará en el acto a la nueva codificación para enviar a este teléfono, sin desconectar y reconectar; una otra parte más antigua seguirá según su propio ajuste.
5. **Retorno de Transmitir**: consulta arriba «Qué vía se oye en el retorno»; usa auriculares.
6. **Envío estéreo** (solo protocolo propio de MicMask, desactivado por defecto): solo cuando se envía el micrófono original grabado por la propia app (sin cambio de voz activado y sin pedir a la otra parte que cambie la voz por ti) y la otra parte admite recibir estéreo (nueva versión para computadora, aún sin publicar) se enviará en dos canales, adecuado para grabar música o sonido ambiente. Si la otra parte es una versión antigua para computadora o un teléfono, se enviará automáticamente en mono, sin dar error. El micrófono de muchos teléfonos ya es mono en sí y, aunque lo actives, puede que no se note el estéreo; con codificación PCM los datos estéreo son mayores y pasará a TCP.
7. **Ventana flotante de rendimiento**: una pequeña cápsula en la parte superior de la pantalla que muestra la latencia de extremo a extremo, la fluctuación / búfer, la pérdida de paquetes, la tasa de bits, el tiempo de inferencia de la otra parte y la CPU; toca para alternar entre completo / simplificado y mantén pulsado y arrastra. La primera vez que se abre hay que permitir «Mostrar sobre otras aplicaciones».
8. **Sin cifrar dentro del túnel**: solo surte efecto en conexiones mediante túneles VPN como Tailscale / WireGuard / ZeroTier / EasyTier, y solo si ambas partes lo activan; la red local y la conexión directa por red pública siempre van cifradas.
9. **Permitir que los dispositivos emparejados cambien la voz de este teléfono** (solo protocolo propio de MicMask, desactivado por defecto): al activarlo, una computadora ya conectada con código de emparejamiento puede ver la lista de voces de este teléfono y cambiar la voz actual (necesita una versión para computadora que admita esta función, aún sin publicar). Solo surte efecto en conexiones cifradas («Sin cifrar dentro del túnel» también solo libera el audio; este tipo de mensajes de control sigue cifrado); cada vez que se cambie, el teléfono mostrará el aviso «"Nombre de la computadora" ha cambiado la voz a X»; los cambios seguidos demasiado rápidos (en 1,5 segundos) se rechazarán. Cuando este teléfono está cambiando la voz con IA es un cambio en caliente, sin interrupción; cuando este teléfono está «cambiando la voz para la otra parte», cambiar de voz volverá a cargar el modelo y habrá unos segundos sin sonido. Cuando está desactivado, la computadora no puede ver los nombres de las voces de este teléfono y las solicitudes se rechazan siempre. Activarlo y desactivarlo avisa de inmediato a los dispositivos conectados.
10. **Cambiar la voz para la otra parte** (solo protocolo propio de MicMask): consulta arriba. Tras activarlo aparecerán debajo tres tratamientos previos a la inferencia: reducción de ruido de la voz original de la otra parte, no inferir cuando la otra parte está en silencio y usar la huella de voz de la otra parte para filtrar a terceros.
11. **Pedir automáticamente a la otra parte que cambie la voz** (solo protocolo propio de MicMask, activado por defecto): consulta arriba.

Al enviar, el aviso «**La computadora ya está llena y no ha recibido este teléfono**» (desde 2.1.4-alpha.6): la versión para computadora tiene activado «Recibir varios teléfonos a la vez» y ya está llena; este teléfono no se reconectará automáticamente, así que en la computadora aumenta el límite o desconecta primero otro teléfono. Un teléfono con una versión antigua, en la misma situación, muestra «La otra parte ha dejado de recibir».

Al final están las «Instrucciones de uso», incluidos los métodos de conexión del extremo de la computadora, USB y entre redes.

### Conexión remota (contraída por defecto)

Está en la parte inferior de la página Transmitir. Se usa cuando los dos dispositivos no están en la misma red: tras activarla, descarga el complemento siguiendo las indicaciones, inicia sesión en la misma cuenta de Tailscale y luego elige a la otra parte en la lista. El nodo se ejecuta en el proceso de la app y, cuando el sistema congela o cierra la app, la conexión remota se desconectará. Al crear una red con EasyTier, ZeroTier o WireGuard, basta rellenar a mano la dirección de la otra parte marcada como VPN; la versión para computadora, desde 0.1.0-alpha.6, también puede reconocer estas tarjetas de red virtuales por el nombre mostrado de la tarjeta («Sin cifrar dentro del túnel» surtirá efecto en consecuencia).

### Grabadora del sistema en vivo / iQOO

En algunos modelos vivo / iQOO, en cuanto MicMask usa el micrófono del teléfono, la grabadora del sistema será silenciada por el sistema y no se podrá desbloquear por mucho que cambies la forma de grabar; la línea de estado pedirá usar en su lugar Transmitir. En ese caso sigue el [uso 5](#8-formas-de-uso-dos-dispositivos--dónde-está-el-micrófono): en la computadora cambia la voz con el software de cambio de voz, MicMask para computadora lo envía al teléfono y el teléfono solo activa «Recibir», sin activar «Enviar» (cuando el teléfono no abre su propio micrófono, la grabadora del sistema puede grabar con normalidad).

---

## Usar en QQ / WeChat / juegos

Tomando como ejemplo el modo Shizuku:

1. Confirma que Shizuku está en marcha, que el modo de funcionamiento de MicMask es «Modo Shizuku» y muestra «Autorizado» (o usa el modo ROOT / modo de permisos del sistema).
2. Mantén el ámbito de aplicación en «Detección automática»; o elige «Selección manual» y marca QQ / WeChat / el juego en «Aplicaciones de destino».
3. En MicMask elige bien la voz y toca «Iniciar». Se recomienda activar también la ventana flotante para cambiar y detener fácilmente en otras aplicaciones.
4. Cambia a QQ / WeChat / el juego e inicia con normalidad una llamada de voz, envía un mensaje de voz o abre la voz dentro del juego. La otra persona oirá la voz ya cambiada.
5. Si quieres oír el efecto de tu voz cambiada, ponte auriculares y activa el «Retorno en tiempo real».
6. Al terminar, toca «Detener» en la ventana flotante o en la app. Si tras detener alguna aplicación se queda sin sonido, consulta [Problemas frecuentes](#problemas-frecuentes-y-solución).

Consejos:

- Si en un juego o llamada notas mucha latencia, puedes probar el nivel «Estándar 0,3 s» en los parámetros avanzados de IA (siempre que el teléfono pueda con él).
- Si la otra persona dice que el sonido es bajo o se rompe, ajústalo con la «ganancia de volumen».
- Si notas la calidad de sonido apagada, puedes probar a desactivar el «modo de reducción de ruido» en Ajustes → Ajustes de cambio de voz (pasar al micrófono original).

En modo normal: mantén pulsado «Mantén pulsado para grabar una frase» para grabar y, al soltar, se convertirá y saldrá por el altavoz; hay que acercar el teléfono a otro dispositivo o reproducirlo por altavoz durante la llamada, y la otra persona oirá también la voz original, con un efecto limitado.

---

## Cómo leer la línea de estado de rendimiento

Cuando el cambio de voz con IA en tiempo real está en marcha, la tarjeta superior mostrará una línea de resumen de rendimiento, por ejemplo:

```text
Latencia aprox. 516 ms · Tasa en tiempo real 0,55
```

| Campo | Significado |
| --- | --- |
| Latencia aprox. | Tiempo aproximado desde que hablas hasta que el sonido se entrega al mezclador del sistema = **longitud de bloque + de bloque listo a envío + búfer de salida** (los tres están en el detalle expandido). En 2.1.2-alpha.6 y anteriores, tras abrir el micrófono se usaba «pendiente de reproducir hasta el mezclador» en lugar del búfer de salida y la longitud de bloque y el tiempo de procesamiento se contaban dos veces, mostrando unos cientos de milisegundos de más, hasta que al cambiar de voz en caliente volvía al valor normal; la latencia real del sonido no se veía afectada. No incluye el procesamiento propio ni el tiempo de red de la aplicación de la otra parte (QQ/WeChat, etc.) |
| Tasa en tiempo real | **Carga de etapa ÷ longitud de bloque**, es decir, el «×longitud de bloque» del detalle. **Al acercarse a 1 habrá cortes**; cuando supere 0,9 aparecerá ⚠ al final de la línea |

En el ejemplo anterior: longitud de bloque 300 ms + de bloque listo a envío 96 ms + búfer de salida 120 ms ≈ 516 ms; carga de etapa 166 ms ÷ 300 ms ≈ 0,55.

Toca la línea de estado para expandir el detalle:

- **Pendiente de reproducir hasta el mezclador X ms · Carga de etapa Y ms (R×longitud de bloque)**: pendiente de reproducir = longitud del sonido ya inferido que aún está en el búfer de salida esperando a que el mezclador del sistema lo tome (calculada según el progreso de muestreo de esta captura y del mezclador); carga de etapa = tiempo de la etapa más lenta entre la extracción de características y la síntesis de voz (en serie, la suma de las dos etapas); R = carga de etapa ÷ longitud de bloque. Cuando una versión antigua del servicio no informa de lo pendiente de reproducir, esta línea muestra «Carga de etapa X ms · Longitud de bloque Y ms».
- **Características X / Y ms (mediana/p95)**: tiempo de la extracción de características HuBERT + extracción de tono (incluida la recuperación). Cuando el algoritmo de tono elegido es FCPE, este elemento suele reducirse claramente.
- **Síntesis X / Y ms (mediana/p95)**: tiempo del sintetizador de voz.
- **De bloque listo a envío X / Y ms (mediana/p95) · Longitud de bloque Z ms**: tiempo desde que un bloque de grabación se completa hasta que la inferencia termina y se envía a la cola de salida (antes se llamaba «de extremo a extremo»).
- **Sobre presupuesto / Bloques perdidos / Bloques de silencio**: número de bloques cuya inferencia supera la longitud de bloque, número de bloques descartados y número de bloques por debajo del umbral de silencio que se saltan. Con la planificación de la versión 27, cuando el procesamiento no da abasto se descarta directamente el bloque y se añade silencio (comportamiento de alpha.27); con la planificación PR #3 se sigue el «tratamiento de la acumulación de entrada»: si la acumulación supera el límite primero se comprimen las pausas entre frases y, si aún lo supera, se descarta el segmento de habla más antiguo (en la unión hay un fundido de salida y entrada muy corto), y el descarte de segmentos de habla cuenta en los bloques perdidos: suena como que de vez en cuando falta media palabra, en lugar de ir cada vez más medio tiempo por detrás y al final tragarse aleatoriamente un fragmento. Perder bloques con frecuencia significa que este teléfono en ese momento no da abasto; cambia al nivel de ahorro o deja que el teléfono se enfríe.
- **Búfer de salida / Interrupciones / Nivel de micrófono / Destino grabando**: longitud de la cola de salida, número de interrupciones, nivel del micrófono y número de aplicaciones de destino que están grabando.
- **Entrada en cola / Cobertura de esta captura**: longitud de la grabación que la inferencia aún no ha tomado y longitud total cubierta por grabaciones nuevas cuando la inferencia no da abasto (solo se muestra en versiones del servicio compatibles).

La duración pendiente de reproducir solo llega hasta el mezclador del sistema; el momento en que la aplicación de destino (QQ/WeChat, etc.) recibe realmente el sonido necesita medirse aparte grabando en ambos extremos.

Cuando no hablas se muestra «Esperando a que hables… · Longitud de bloque X ms».

Cómo juzgarlo:

- Si la «tasa en tiempo real» (es decir, «×longitud de bloque») está mucho tiempo > 0,9 y las interrupciones siguen aumentando → cambia al nivel de ahorro 0,5 s, o reduce las aplicaciones en segundo plano y enfría el teléfono; en equipos Dimensity puedes detener el cambio de voz y ejecutar una «Prueba de rendimiento».
- El aviso de «sobre presupuesto» solo aparece cuando una sola etapa, características o síntesis, supera la longitud de bloque, o cuando de bloque listo a envío supera 2 veces la longitud de bloque, como máximo uno en 5 segundos.

### ¿Latencia demasiado alta? (autocomprobación en un toque)

El cambio de voz con IA se ejecuta por completo localmente en el teléfono (no se sube a la nube) y consume mucho rendimiento; se recomienda usar un teléfono buque insignia. En escenarios de alto consumo como jugar a juegos grandes, se recomienda usar [Transmitir](#transmitir) para dejar el cambio de voz a una computadora u otro teléfono y que este teléfono solo envíe y reciba sonido.

Toca «¿Latencia demasiado alta?» a la derecha de la línea de estado y se enumerarán los factores comunes y se comprobará este teléfono: chip, temperatura, batería y ahorro de energía, memoria, CPU, estado de funcionamiento (nivel / longitud de bloque / motor / tasa en tiempo real), dispositivo de salida y la comparación de latencia «dentro de MicMask / tras cambiar a otra aplicación». Cada elemento se marca como «Normal / Atención / Impacto grande» y debajo están las sugerencias deduplicadas; las que se pueden tratar con un toque llevan botón (cambiar de nivel, optimización de batería, ajustes de ahorro de energía, abrir Transmitir).

- **Tasa en tiempo real baja (< 0,7) pero latencia alta**: hay cálculo suficiente y la latencia viene de la longitud de bloque y el búfer; cambia a un nivel más rápido.
- **Tasa en tiempo real cercana o superior a 1, o bloques perdidos recientes**: el teléfono está al límite y ajustar a un nivel más rápido no sirve; enfríalo, apaga el ahorro de energía, cárgalo, limpia el segundo plano, cambia a una voz ligera o usa Transmitir.
- **Al grabar una aplicación se limita la frecuencia**: cada vez que la aplicación de destino deja de grabar, MicMask cuenta los bloques perdidos y la frecuencia de los núcleos grandes de ese tramo. Si al grabar una aplicación (por ejemplo, mantener pulsado para hablar en mensajes privados de Kuaishou) los bloques perdidos son ≥ 20 % y la frecuencia de los núcleos grandes es solo la mitad o menos del pico, la línea de estado avisará «Al grabar X se limita la frecuencia» y la primera sugerencia de la autocomprobación también lo indicará: es el sistema limitando la frecuencia de CPU de esta aplicación (común en políticas de consumo por aplicación como las de HyperOS) y, si el cambio de voz no da abasto, se tragará palabras alternas. Se recomienda cambiar la forma de planificación en IA → Avanzado → Funciones experimentales → Diagnóstico de planificación a «Automática», elegir en el tratamiento de la acumulación de entrada «3 bloques» (en la autocomprobación se puede cambiar con un toque), activar el modo de rendimiento en los ajustes del sistema y, al terminar de hablar, mantener pulsado 1–2 segundos más antes de soltar. Después, cuando esa aplicación grabe un tramo con normalidad, el aviso desaparecerá automáticamente.
- **El teléfono se calienta y baja la frecuencia**: si el control térmico del sistema está en «moderado» o más, el margen de control térmico se acerca al límite o la temperatura de la CPU durante el cambio de voz es muy alta (unos 95 °C o más), la primera sugerencia avisará «El teléfono se calienta y baja la frecuencia»: enfríalo primero (quita la funda, no juegues mientras se carga), cierra las aplicaciones en segundo plano que no uses y luego mira la latencia.
- **Chip**: medido, Snapdragon 8 Gen 3 o superior y Dimensity 9400 o superior (con NPU activada) pueden lograr una latencia en la línea de estado inferior a 1000 ms (unos 610–690 ms); Snapdragon y Dimensity de gama más baja y otros procesadores pueden tenerla más alta; en equipos Dimensity activa primero la NPU en «Avanzado → Motor de inferencia» y luego mira; la forma más eficaz es cambiar a un teléfono con mayor rendimiento.
- **Se vuelve más lento tras cambiar a un juego u otra aplicación**: el sistema bajará la prioridad de MicMask y el juego además competirá por CPU / GPU. Puedes bloquear MicMask en tareas recientes, desactivar la optimización de batería, tener activada la ventana flotante y bajar la calidad gráfica y la tasa de fotogramas del juego.

En la parte inferior de la ventana, «Aun así me parece alta»: la latencia solo afecta a la continuidad al hablar y no a la calidad de sonido que oye la otra parte; al jugar en equipo y chatear por voz, en su mayoría no hace falta preocuparse. Tras confirmar, la línea de estado pasará a mostrar «Fluido / Algo lento» (fluido si la tasa en tiempo real < 0,85 y no ha habido bloques perdidos en los últimos 30 segundos); mantén pulsado para ver temporalmente los números; en IA «Avanzado → Rendimiento y latencia → Mostrar el valor de latencia» puedes recuperarlo. El registro seguirá anotando los números con normalidad y, al exportar los registros, se adjuntará el resultado de la autocomprobación más reciente.

---

## Problemas frecuentes y solución

### Tras detener el cambio de voz, una aplicación se queda sin sonido

Toca **Ajustes → Otros → Restaurar audio** («Toca aquí para restaurar cuando una aplicación no tenga sonido»). Detendrá la inyección, restaurará el micrófono real y volverá a permitir el permiso `PLAY_AUDIO` que estuviera establecido como prohibido.

> Cuando en el registro aparece «`PLAY_AUDIO` está establecido como prohibido», significa que el permiso de reproducción de alguna aplicación ha sido desactivado por el sistema u otra herramienta (**no lo ha escrito MicMask**); con «Restaurar audio» se puede recuperar con un toque.

### Tras iniciar el cambio de voz, la otra parte no oye / oye la voz original

- Confirma que el modo de funcionamiento es el modo Shizuku y está autorizado, y que Shizuku sigue en marcha (tras reiniciar el teléfono hay que volver a iniciar Shizuku).
- Si tienes activado el «Suministro de sonido dentro del proceso (módulo)», toca «Reiniciar todo con un toque» en «Aplicaciones de destino del suministro de sonido dentro del proceso», o fuerza la detención de la aplicación de destino en los ajustes del sistema y vuelve a abrirla.
- La grabadora del sistema de vivo / iQOO no graba la voz cambiada: consulta [Transmitir](#grabadora-del-sistema-en-vivo--iqoo).
- Si el ámbito de aplicación elegido es «Selección manual», confirma que la aplicación de destino está marcada.
- Inicia primero el cambio de voz y luego inicia la llamada en la aplicación de destino; si ya estás en una llamada, cuelga y vuelve a marcar una vez.
- Cuando en la línea de estado aparezca un aviso de micrófono (no se reciben datos de micrófono, silencio puro, silenciado por el sistema), prueba a activar la «Grabación compatible».
- Si el micrófono de entrada elegido es «Auriculares Bluetooth», en algunas combinaciones de teléfono y auriculares no se graba sonido (el sistema no establece el enlace de llamada Bluetooth). Tras empezar a grabar se espera máximo 8 segundos (la línea de estado muestra «Esperando el micrófono Bluetooth…»); si no llega ni un fotograma, esta vez cambia al micrófono del teléfono y avisa «El micrófono Bluetooth no abrió el enlace de llamada; se cambió al micrófono del teléfono»; en ese caso vuelve a poner el micrófono de entrada en «Automático». Para no cortar el enlace Bluetooth, durante la espera no se reinicia la grabación.
- Si al salir de la app la voz sigue cambiada o el cambio de voz no se detiene, toca **Ajustes → Otros → Detener la inyección**.
- Si una aplicación siempre avisa «Silenciado por el sistema» o «Usa Transmitir», o al abrir el micrófono en una llamada nunca se puede usar la forma de grabación de llamada, y ya has cambiado de auriculares o actualizado el sistema: toca **Ajustes → Otros → Restablecer el cambio de fuente** y en el próximo cambio de voz se volverá a juzgar.
- En algunos equipos el sistema no admite la inyección; puedes exportar los registros y enviar comentarios. Si al tocar Iniciar aparece «Este teléfono no puede usar la inyección de Shizuku», consulta [la sección siguiente](#al-tocar-iniciar-aparece-el-sistema-no-permite-que-shizuku--adb-inyecte-el-micrófono).
- Si cada vez que tocas Iniciar da el error «Error al transmitir el modelo: llamada fallida» o «Servicio de inyección desconectado», o aparece «La versión actual de Shizuku no es la oficial»: consulta [esta sección](#aviso-la-versión-actual-de-shizuku-no-es-la-oficial).

### Al tocar Iniciar aparece «El sistema no permite que Shizuku / adb inyecte el micrófono»

En el registro es «Error al iniciar el cambio de voz en tiempo real: shell de la ROM actual no tiene el permiso MODIFY_AUDIO_ROUTING». El sistema de este teléfono no ha dado a shell (el servicio iniciado por Shizuku o adb tiene identidad shell) permiso de enrutamiento de audio y MicMask no puede enviar la voz cambiada al micrófono de otras aplicaciones. Es una limitación del sistema (ROM) y **tocar Iniciar repetidamente o reiniciar Shizuku no lo arreglará** (ya se ha visto en algunos Huawei con Android 12 y algunos Xiaomi con Android 11).

- **Teléfono con ROOT**: instala el [módulo de MicMask](#módulo-de-micmask-opcional-en-equipos-con-root) y reinicia, y activa el «Modo de permisos del sistema» en «Ajustes → Modo de funcionamiento». Activar solo el «Modo ROOT» normalmente tampoco sirve: al lanzar el servicio de inyección, el modo ROOT también baja a identidad shell.
- **Sin ROOT**: solo se puede usar el [modo normal](#modo-normal-sin-autorización) (grabación y reproducción por altavoz, la otra parte puede oír la voz original) o usar [Transmitir](#transmitir) para que una computadora / otro teléfono cambie la voz y la envíe (el receptor también necesita poder inyectar).

La primera vez que MicMask se encuentre con este error mostrará una explicación y recordará el resultado según «este teléfono + modo de funcionamiento actual + versión actual de la app»: después, al tocar Iniciar en el mismo modo mostrará directamente la explicación y ya no iniciará la inyección. Al cambiar de modo de funcionamiento, activar o desactivar el «Suministro de sonido dentro del proceso (módulo)», actualizar la app o actualizar el sistema, se volverá a detectar automáticamente; también puedes tocar **Ajustes → Otros → Restablecer el cambio de fuente** para borrar manualmente este registro.

### Aviso «La versión actual de Shizuku no es la oficial»

En el registro, el servicio de inyección se desconecta decenas de milisegundos después de conectarse («Servicio de inyección conectado: uid=2000») y en la «cola de stdout/stderr del proceso de inyección» está `ClassNotFoundException: moe.shizuku.api.BinderContainer`, o aparece la palabra `shizukucompat`; en la interfaz es «Error al transmitir el modelo: llamada fallida», igual por mucho que toques Iniciar repetidamente.

Causa: en este teléfono está instalada una **versión compatible de Shizuku de terceros**, no el Shizuku oficial de RikkaApps. El código de la versión compatible encargado de iniciar el proceso de inyección tiene un defecto: después de entregar el servicio de inyección, al leer datos por sí mismo se produce un error e inmediatamente hace que todo el proceso salga, y el proceso de inyección también desaparece con él. No es un problema de MicMask ni del sistema del teléfono y reiniciar Shizuku o reinstalar MicMask no lo arreglará.

La primera vez que MicMask reconozca esta situación, avisará «Se ha detectado una versión compatible de Shizuku de terceros: se ha cambiado a iniciar el proceso de inyección por cuenta propia; toca Iniciar otra vez» y la próxima vez iniciará el proceso de inyección por sí mismo (sin pasar por el código de inicio de la versión compatible). Si así funciona, después en modo Shizuku siempre se iniciará así; si el inicio por cuenta propia tampoco funciona, aparecerá «La versión actual de Shizuku no es la oficial» y se recordará el resultado según «este teléfono + modo de funcionamiento + versión de la app + Shizuku»: después, al tocar Iniciar se mostrará directamente la explicación y ya no se iniciará la inyección.

Solución:

1. Desinstala la versión compatible de Shizuku de terceros.
2. Instala el Shizuku oficial: de RikkaApps, descárgalo desde [GitHub](https://github.com/RikkaApps/Shizuku/releases) o Google Play (también puedes entrar desde el [sitio oficial de Shizuku](https://shizuku.rikka.app/)) e inícialo siguiendo los pasos del [Modo Shizuku](#modo-shizuku-recomendado).
3. Vuelve a MicMask y vuelve a autorizar Shizuku. Tras cambiar a la versión oficial y volver a autorizar, cambiar de modo de funcionamiento o actualizar la app, el registro anterior se borrará automáticamente; también puedes tocar **Ajustes → Otros → Restablecer el cambio de fuente** para borrarlo manualmente.

### Aviso «No se puede escribir en el directorio de datos externo de la app» / error al importar una voz

Al abrir la app aparece «No se puede escribir en el directorio de datos externo de la app (Android/data/com.taocrypt.micmask)» o, al importar una voz .pth, una grabación pendiente de envío de QQ, TTS, etc., da «Acceso denegado»: ese directorio sigue existiendo, pero ya no pertenece a MicMask (común al borrar datos, reinstalar o haber sido escrito por root / adb) y la app no puede escribir en él.

- Con un gestor de archivos (o root) borra todo el directorio `Android/data/com.taocrypt.micmask` y luego reinicia MicMask; el sistema lo volverá a crear. Las grabaciones, salidas y modelos puestos fuera que haya dentro se borrarán con él; si los necesitas, cópialos antes.
- Desde 2.1.4-alpha.4, importar una voz .pth ya no fallará por esto: el modelo se instala en el directorio interno de la app y los archivos externos antiguos que no se puedan borrar se ignorarán. Este aviso solo aparece una vez.

### Pitidos, eco

- Con altavoz, el sonido del altavoz volverá a grabarse por el micrófono y producirá pitidos. **Usa auriculares** o apaga el «Retorno en tiempo real». Si activas el «Retorno en tiempo real» sin auriculares, primero aparecerá una confirmación (en la ventana flotante es tocar otra vez en 4 segundos).
- Activar el «modo de reducción de ruido» (cancelación de eco) puede aliviar el eco.
- **La voz de la otra parte, tras cambiarla tú, se devuelve y cada vez es más aguda** (ambos con altavoz y micrófono abierto a la vez, por ejemplo, micrófono libre en una sala de voz de QQ): con altavoz, la voz de la otra parte será captada por el micrófono, se le cambiará la voz y se devolverá, formando un eco; cada vuelta cambia el tono otra vez, así que cada vez es más aguda. Cuando MicMask detecte «altavoz + la aplicación de destino grabando siempre + otra aplicación reproduciendo» avisará una vez (se puede elegir «No volver a avisar»). Soluciones:
  - **Usa auriculares** (con cable o Bluetooth). Con que una parte los use, el ciclo de cada vez más agudo se romperá; mejor si los usan ambos.
  - Con altavoz, apaga el «Retorno en tiempo real».
  - Sube el umbral de silencio (por ejemplo -45 dB; si el eco sigue siendo evidente, ajústalo hacia -40 dB y, si se traga palabras, vuelve a bajarlo); baja el volumen de la aplicación de destino y no pongas el teléfono sobre la mesa de cara al micrófono.
  - Registra bien la huella de voz del **umbral de huella de voz** y actívalo; las voces que no se parezcan a la tuya se atenuarán. Si usas el enfoque de huella de voz pero el teléfono no da abasto (en el registro, «voz humana cercana»), con altavoz se cambiará automáticamente al umbral de huella de voz ya registrado.
  - El interruptor de «cancelación de eco» solo puede eliminar el eco del retorno / la grabación de vista previa y **no puede eliminar la voz de la otra parte reproducida por altavoz en aplicaciones como QQ**.
- Con altavoz, la ganancia automática es como máximo +6 dB (con auriculares sigue siendo +30 dB), para evitar amplificar también el eco; si con altavoz tu propia voz se vuelve demasiado baja y se considera silencio, baja un poco el umbral de silencio.

### En modo normal la otra parte oye la voz original (fuga de la grabación y reproducción)

El modo normal solo puede reproducir por el altavoz el resultado del cambio de voz y el micrófono de la aplicación de destino seguirá grabando tu voz original. Es una limitación inherente del modo normal; para sustituir por completo la voz original usa el modo Shizuku.

### Cortes, atascos, aumento de la latencia

- Mira la «tasa en tiempo real» de la línea de estado; si se acerca a 1 usa el nivel de ahorro 0,5 s o mantén el nivel «Automático» para que baje de nivel automáticamente.
- Usa primero los hilos predeterminados. En equipos Dimensity puedes, tras detener el cambio de voz, comparar formas de planificación con la voz actual en la «Prueba de rendimiento» y ver los resultados de emisión continua y acumulación.
- Cuando el teléfono se calienta mucho, la CPU bajará la frecuencia; puedes quitar la funda y bajar el brillo de la pantalla.
- Al pasar MicMask a segundo plano, algunos sistemas le bajarán la frecuencia, el tiempo de síntesis aumentará claramente y puede desencadenar la bajada automática de nivel.
- Toca la autocomprobación «¿Latencia demasiado alta?» de la línea de estado; consulta [¿Latencia demasiado alta? (autocomprobación en un toque)](#latencia-demasiado-alta-autocomprobación-en-un-toque).

### Tras funcionar un rato en segundo plano, el cambio de voz se detiene

- 2.1.1-alpha.19~alpha.21, en teléfonos vivo, Xiaomi, etc., al cambiar a otra aplicación durante unos 20 segundos se detenía por sí mismo; es un problema ya corregido, actualiza a alpha.22 o una versión más nueva. Desde alpha.23, en teléfonos donde no se puede ver la información del proceso de MicMask (como algunos OPPO) tampoco se retirará el cambio de voz porque la app lleve mucho tiempo sin responder.
- Algunos sistemas (ROM) recuperan las aplicaciones en segundo plano. En los ajustes del sistema, permite para **MicMask y Shizuku** el inicio automático / inicio asociado, pon la optimización de batería en «Sin restricciones» y bloquea MicMask en tareas recientes; en vivo hay que activar además «Alto consumo en segundo plano».
- En **Ajustes → Otros → Lista blanca de batería** se puede añadir con un toque (solo afecta al proceso de la app, es decir, la interfaz, la ventana flotante y Transmitir; no afecta a la inferencia del cambio de voz en el proceso de inyección).

### Se traga las primeras palabras

- Baja el «umbral de silencio» de los parámetros avanzados (por defecto -60; se puede bajar más, a -65 ~ -70).
- En cuanto una aplicación de terceros (WeChat, QQ, etc.) abre el micrófono, la grabación de MicMask puede ser silenciada por el sistema (límite de grabación simultánea). Desde 2.1.4-alpha.2, al descubrir esta situación se retomará de inmediato, sin esperar 2 segundos; al abrir el micrófono también se recortará más el silencio acumulado antes de pulsar, para que la primera frase entre antes. Si sigue tragándose el principio, exporta los registros y envía comentarios (busca en el registro «Destino abre el micrófono»).
- En teléfonos Snapdragon, si tras un rato de silencio la primera frase al abrir la boca se traga, puedes probar «Avanzado → Funciones experimentales → Protección de búfer de la primera frase (experimental)»; la latencia al abrir la boca aumentará ligeramente (como máximo alrededor de una longitud de bloque); consulta [Parámetros avanzados](#parámetros-avanzados).
- Si el canal de entrada elegido es auriculares Bluetooth y está activada la «ocupación según necesidad», el principio, durante unos 0,5–3 segundos, es el sonido del micrófono del equipo; consulta [Otros interruptores de los ajustes de cambio de voz](#otros-interruptores-de-los-ajustes-de-cambio-de-voz).

### Error al importar un .pth

- Confirma que es un modelo RVC v1 / v2 con tono (f0) y frecuencia de muestreo de 32k / 40k / 48k.
- Los `.pth` antiguos deben volver a guardarse en una computadora con una versión nueva de PyTorch.
- El mensaje de error se mostrará en el aviso del resultado de la importación y también se escribirá en el registro.

### Descarga lenta o interrumpida

Normalmente es un problema de red, sin relación con la app. Cuando la descarga es continuamente lenta (promedio de menos de 100 KB/s durante 15 segundos seguidos) o la red se interrumpe, la app mostrará una explicación una vez (solo una vez en la misma descarga) y puedes:

1. Cambiar a un repositorio alternativo: añádelo o cámbialo en «Ajustes → Repositorio de modelos»; la dirección se puede obtener en el grupo de QQ o en el canal de Tencent.
2. Cambiar de red, por ejemplo usar datos móviles (muchos usuarios informan de que va más rápido).
3. Ir a la [página de descargas de recursos](https://micmask.taocrypt.com/resources/) del sitio oficial y descargar desde el disco en la nube de Quark / Xunlei, y volver a la app para importarlo. «Abrir la página de descargas de recursos» del aviso de descarga se ubicará directamente en el recurso correspondiente según la entrada de descarga (la página se desplazará automáticamente y resaltará esa tarjeta):
   - Cambio de voz con IA / cambio de voz de archivos (ambos comparten): el modelo base (hubert_dyn8.onnx, rmvpe_q8.onnx y el modelo de tono FCPE fcpe_q8.onnx) está en «[Modelo base RVC](https://micmask.taocrypt.com/resources/#rvc-base)» y las voces en «[Modelos de voz RVC](https://micmask.taocrypt.com/resources/#rvc-voice)»; tras descargarlos, en **Cambiar voz → Cambio de voz con IA** toca «Importar modelo»;
   - MeanVC2: el conjunto en tiempo real y el codificador de hablante están en «[Modelo base MeanVC2](https://micmask.taocrypt.com/resources/#meanvc2-base)» y las voces de huella extraídas en «[Modelos de voz MeanVC2](https://micmask.taocrypt.com/resources/#meanvc2-voice)»;
   - Texto a voz (GPT-SoVITS): «[Modelo base GPT-SoVITS](https://micmask.taocrypt.com/resources/#gptsovits-base)» y «[Modelos de voz GPT-SoVITS](https://micmask.taocrypt.com/resources/#gptsovits-voice)»; tras descargarlos, en la página de texto a voz toca «Importar desde el teléfono»;
   - «[Paquetes de efectos de sonido](https://micmask.taocrypt.com/resources/#soundpack)»; tras descargarlos, en la página **Voz** toca «Importar paquete de efectos de sonido».

### Se queda en el arranque / reinicios infinitos, el módulo se desactivó solo

Tras instalar el módulo de MicMask (desde la compilación 4, el zip del módulo de 2.1.4-alpha.5):

- **En general no tienes que hacer nada**: si la vez anterior no terminó de arrancar, en el siguiente arranque el módulo desactivará automáticamente «Permisos del sistema» y «Suministro de sonido dentro del proceso»; si aun así no puede arrancar, en el siguiente desactivará el módulo por completo. Cuando los procesos del sistema se reinician repetidamente y se queda en la pantalla de arranque, el módulo reiniciará el teléfono una vez por iniciativa propia; si está totalmente bloqueado sin moverse, mantén pulsado el botón de encendido (o encendido + subir volumen) para forzar un reinicio una vez.
- Tras arrancar, abre MicMask y verás «El arranque anterior fue anómalo y el módulo se degradó automáticamente». Toca primero «**Exportar registros para enviar comentarios**» (el paquete exportado lleva `module-diag/`: registros de etapas de los últimos 4 arranques, instantáneas del accidente y, con ROOT, también el diagnóstico completo y los registros de arranque propios de KernelSU / APatch) y luego restaura una cosa cada vez. También puedes «Mantener desactivado» y restaurarlo después en «Ajustes → Modo de funcionamiento → Autorrescate del módulo».
- Si tras la retirada automática sigue sin poder arrancar, la causa probablemente no está en MicMask (por ejemplo, conflicto de implementación de Zygisk u otros módulos). Entra en el modo seguro del gestor: al arrancar, cuando veas el logotipo del fabricante mantén pulsado «bajar volumen» hasta entrar en el sistema (Magisk, KernelSU y APatch desactivarán todos los módulos; Magisk además apagará Zygisk) y luego elimina o desactiva el módulo de MicMask en el gestor.
- Si tras reiniciar entra en recovery y avisa «No se puede cargar el sistema Android / Restaurar de fábrica», **elige «Reintentar / Reiniciar», no elijas restaurar de fábrica**.
- Al enviar comentarios indica el modelo, la versión del sistema, la versión de Android, el gestor y su versión, qué Zygisk usas (integrado de Magisk / Zygisk Next / ReZygisk / NeoZygisk), qué otros módulos has instalado y qué aplicaciones marcaste en el suministro de sonido dentro del proceso.

### Limitaciones conocidas

- Solo admite teléfonos arm64; el cambio de voz con IA en tiempo real exige mucha CPU y los equipos de gama media-baja puede que solo puedan ejecutar el nivel de ahorro.
- Los modelos cuantizados tienen cierta pérdida de calidad de sonido respecto al extremo de la computadora.
- La política de audio de algunos equipos o versiones del sistema no admite la inyección y el cambio de voz en tiempo real no está disponible (se puede usar el modo normal; con ROOT se puede probar el modo de permisos del sistema del módulo de MicMask).
- La grabadora del sistema de algunos modelos vivo / iQOO será silenciada por el sistema cuando MicMask abra el micrófono y solo se podrá usar Transmitir (el software de cambio de voz de la computadora cambia la voz, la versión para computadora envía y el teléfono solo activa la recepción).
- Con altavoz es fácil que haya pitidos; usa auriculares.
- Shizuku iniciado con depuración inalámbrica debe volver a iniciarse tras reiniciar el teléfono.
- Las versiones de prueba tempranas (antes de 2.0-alpha7) usaban el nombre de paquete antiguo, que no es la misma aplicación que el actual `com.taocrypt.micmask`; no se puede actualizar instalando encima, hay que desinstalar la versión antigua y volver a instalar, y los datos de la versión antigua no se conservarán.

---

## Exportar registros y enviar comentarios

Cuando hay un problema, los registros ayudan a localizarlo rápidamente.

1. Tras reproducir el problema, abre **Ajustes → Otros → Registros**.
2. Puedes filtrar por nivel (error / advertencia / información / depuración / métricas), buscar y pausar.
3. Toca «Exportar» y rellena el **título** (se usa como nombre de archivo; si eliges un tipo de problema, delante del nombre de archivo se añadirá «[Tipo]») y **el problema concreto que has encontrado** (describe con el mayor detalle posible la situación o los pasos para reproducirlo: qué hiciste, qué apareció, cuándo empezó; al menos 20 caracteres, sin contar puntuación ni espacios, y rellenar con caracteres o frases repetidas no cuenta). Se recomienda rellenar además el **número de QQ** opcional (5–12 dígitos) para poder contactar; si no, los comentarios pueden ser ignorados; si lo rellenas se escribirá en el report.txt del paquete exportado. Después se guarda en `Descargas/MicMask` y se puede compartir directamente; o toca «Compartir» para enviar directamente el texto del registro actualmente mostrado. Con Shizuku / ROOT, el logcat.txt del paquete exportado llevará registros del sistema filtrados (relacionados con fallos, módulos, audio y Bluetooth), sin grabaciones.
   En la parte superior de la ventana de exportación se puede elegir el **tipo de problema** (latencia alta / descarga lenta o interrumpida / cortes y atascos / la otra parte no oye / otros) y se escribirá en el registro y en report.txt. Al elegir «Latencia alta» se puede hacer primero una [autocomprobación de latencia](#latencia-demasiado-alta-autocomprobación-en-un-toque) y el resultado se adjuntará automáticamente al registro; al elegir «Descarga lenta o interrumpida» se mostrará primero la [explicación de red](#descarga-lenta-o-interrumpida) y, tras leerla, se podrá seguir exportando.
4. Sin Shizuku o si sospechas un problema de compatibilidad del sistema, puedes tocar «Autocomprobación», copiar el comando de autocomprobación adb, ejecutarlo en una computadora y enviar la salida junto con los registros al desarrollador.
5. Para problemas de atascos puedes enviar los registros junto con el [mensaje de análisis de atascos](https://github.com/Taocrypt/MicMask/blob/main/docs/lag-prompt.md) a una IA como Doubao para revisarlos primero por tu cuenta.

Canales de comentarios (**Ajustes → Otros → Acerca de MicMask → Comunicación y comentarios**):

- **Informar de un problema**: describe el problema dentro de la app y puedes adjuntar registros y capturas de pantalla.
- **Grupo de QQ de comunicación**: 780988679 (grupo de comunicación de usuarios de MicMask).
- **Canal de Tencent**: MicMask001 (el único de MicMask, [página para compartir el canal](https://pd.qq.com/qqweb/qunpro/share?_wv=3&_wwv=128&appChannel=share&attaContentID=52e2f61d5f1b4354a3fc33b79c39a447&biz=ka&businessType=9&from=246610&inviteCode=2ShAXwM1bvp&mainSourceId=share&subSourceId=others)); si el grupo de QQ está lleno puedes unirte al canal. Al tocar «Unirse al canal» primero se abrirá directamente QQ y, si QQ no está instalado o no se puede abrir, se abrirá en su lugar la página web del canal en el navegador.
- **GitHub Issues**: <https://github.com/Taocrypt/MicMask/issues>; en el título escribe el modelo y el chip.

Al enviar comentarios, indica en lo posible: modelo del teléfono, versión de Android, versión de MicMask, modo de funcionamiento, voz y nivel usados, y los pasos en los que ocurrió el problema.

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

---

## Apoyar con una donación

MicMask es completamente gratuito y de código abierto. Si te ha ayudado, eres bienvenido a apoyar al autor en [Afdian](https://afdian.com/a/taocrypt).

- En **Ajustes → Otros → Acerca de MicMask → Apoyar el desarrollo → Apoyar con una donación** saltarás a Afdian, se asociará automáticamente este dispositivo y durante el periodo de patrocinio se cerrarán todas las promociones dentro de la app.
- Tras pagar en la página web, cambiar de teléfono o reinstalar, puedes asociarlo con el número de pedido (cada patrocinador, como máximo 3 dispositivos).
- Los patrocinadores aparecerán en el muro de donaciones de la app.

---

## Aviso legal y licencia de los modelos

> Lo siguiente es un recordatorio de uso y **no constituye asesoramiento legal**. Si tienes dudas, consulta a un profesional.

- Este proyecto es solo para aprendizaje y entretenimiento. **Está prohibido usarlo para suplantar a otras personas, estafar, acosar o cualquier uso ilegal**; el usuario asume toda la responsabilidad.
- MicMask no incluye ningún modelo de voz. Los repositorios de modelos y los modelos de terceros los mantiene la comunidad y no tienen relación con este proyecto.
- **Antes de usar el modelo de voz de otra persona, debes obtener la autorización del titular de los derechos de la voz**. Entrenar o usar modelos con la voz de personas reales (incluidos streamers, famosos y personas de tu entorno) puede implicar derechos de imagen, derechos sobre la voz, derechos de personalidad, etc.; usar la voz de personajes de anime o juegos puede implicar los derechos de los actores de doblaje y de los titulares de derechos de autor.
- No uses el cambio de voz para suplantar la identidad de otra persona al comunicarte, comerciar o autenticarte.
- El contenido sintetizado por IA que legalmente deba etiquetarse (por ejemplo, audio y vídeo publicados públicamente) debe etiquetarse según lo exigido.
- Toda la inferencia se completa localmente en el teléfono y las grabaciones no se suben. La explicación de datos de las estadísticas anónimas, los anuncios y los comentarios está en «Acerca de → Otros → Explicación de privacidad» dentro de la app.

---

## No. 63: base oficial v3.0.2-alpha.2

- **AstraF0**: algoritmo de tono experimental solo CPU en «Avanzado → Algoritmo de tono», junto a RMVPE (por defecto) y FCPE. Su modelo (~4,4 MB) se descarga del repositorio de modelos o se importa `astraf0_fp32.onnx` verificado por tamaño y SHA-256. También se puede elegir en archivo (RVC/SVC).
- **Archivo con tres motores**: voz RVC, voz de huella MeanVC2 o modelo SVC so-vits-svc. SVC se importa en la página de archivo con `G_xxx.pth` + su `config.json`, con ONNX exportado + json, o en ZIP; admite varios hablantes y clúster/retrieval opcional. El antiguo motor de frase fijo ya no está y sus modelos se limpian una sola vez.
- **Separar voz y acompañamiento**: en parámetros de archivo, con modelo estándar o de alta calidad (descarga o importación verificada), NPU experimental opcional con vuelta a CPU si la precisión no pasa, volúmenes de voz y acompañamiento, guardar mezcla/voz/acompañamiento/original y exportar WAV, M4A u OGG con progreso y cancelación.
- **Tarjeta de sonido**: rack kX con pieles y mezclador flotante, JamesDSP, efectos airwindows, consola de envío/escucha con acompañamiento importado o capturado y reproductor con letras. Si el rack deja sin sonido o sube el ruido, la tarjeta lo avisa con la causa.
- **Denoise y articulación**: GTCRN en entrada, DeepFilterNet3 opcional en salida, AEC3, postproceso de tono, consonantes, fricativas, SOLA y contexto tras pausa, en Avanzado.
- **Aviso del original**: solo sale si Taocrypt/MicMask publica una versión mayor que v3.0.2-alpha.2; es solo aviso con «Ver original», nunca se descarga ni se instala la versión original. Tus actualizaciones llegan de Dujani/MicMask y se instalan solo si aceptas.


## No. 64: base oficial v3.0.2-alpha.4

- **Micrófono Bluetooth (fuente 7)**: en Android 12 o superior se fija la grabación de llamada, se espera el enlace (línea de estado «Esperando el micrófono Bluetooth…») y solo se cambia al micrófono del teléfono si en 8 segundos no llega ni un fotograma. Interruptor «Micrófono Bluetooth con grabación de llamada (fuente 7)» debajo de «Ocupación según necesidad», activado por defecto; desactivarlo vuelve a la forma anterior. Avisos con «Usar micrófono del equipo» si lleva 8 segundos en silencio grabando la destino o si comparte grabación de llamada con ella. Sin verificar en teléfono real por el proyecto original.
- **Grupo de CPU de la inferencia**: el registro anota grupo, núcleos permitidos, núcleo real de los hilos, frecuencias y estado térmico al empezar, al abrir/cerrar micrófono la destino y cada 10 segundos. Si solo puede usar núcleos pequeños o menos de la mitad que en la prueba de rendimiento, la línea de estado muestra «Proceso de inferencia limitado en núcleos (X/Y núcleos utilizables)», distinto de «limitado por frecuencia». En modo ROOT, «ROOT: prioridad en primer plano para la inferencia» (activado por defecto) lo coloca en top-app con protección térmica. Sin verificar en teléfono real por el proyecto original.
- **Separación con NPU en Snapdragon**: la forma por defecto pasa a polinomio de quinto grado en la parte de máscara + Sigmoid de alta precisión, con un componente de configuración de grafo QNN integrado (unos 10 KB) que abre la Sigmoid de alta precisión en la primera compilación. En un Snapdragon 8 Gen 3 el proyecto original midió SNR 31,1 dB y 101 ms por ventana (antes 29,1 dB y 116 ms); la primera compilación tarda unos 100 segundos y luego usa caché. Si el componente no está disponible, la compilación con configuración falla o tarda demasiado, esta vez vuelve automáticamente a la forma anterior y el registro dice el motivo. El diagnóstico de precisión añade las formas con configuración de grafo; mantén pulsado «Usar NPU para separar» para mostrar u ocultar su entrada de prueba.
- **HuBERT NPU sin fusión de activación (experimental)**: interruptor nuevo, desactivado por defecto, solo afecta a HuBERT en la NPU Snapdragon (en vivo y en archivo); al compilar desactiva la fusión de convolución y activación, puede ser más preciso o más lento, la primera vez recompila y el resultado queda en el registro.
- **Aviso del original**: solo sale si Taocrypt/MicMask publica una versión mayor que v3.0.2-alpha.4; es solo aviso con «Ver original», nunca se descarga ni se instala la versión original. Tus actualizaciones llegan de Dujani/MicMask y se instalan solo si aceptas.

## Licencia de código abierto

MicMask es de código abierto bajo la licencia [GPL-3.0](https://github.com/Taocrypt/MicMask/blob/main/LICENSE). Las declaraciones de los proyectos ascendentes y componentes de terceros están en [NOTICE.md](https://github.com/Taocrypt/MicMask/blob/main/NOTICE.md) del repositorio.

Código fuente: <https://github.com/Taocrypt/MicMask>
