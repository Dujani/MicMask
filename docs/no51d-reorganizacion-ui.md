# No. 51 frente D — Reorganización UI según capturas de Dujani

Base No. 50 `efdb1c5`, rama `fase51d-reorganizacion`. Sin perder funciones;
diseños y Personalización intactos (mismos colores/forma vía `persShape`,
`persFontSize` y la paleta del tema elegido).

## Botones del mismo tamaño, 4 columnas

Nuevo `UniformChipGrid` en `ui2/SharedUi.kt`: 4 columnas, filas que hagan
falta, última fila rellenada con huecos para que ningún botón se estire
según su texto. Aplicado a:

- Nube: Casa / Rentado / Sin servidor.
- Automático: prioridad, límite de gasto, bloqueo manual de sesión, perfiles.
- Automático por aplicación: Automático / Local / Online / Nube y prioridad 1–5.
- Idiomas Desde / Hacia (en el único selector, ver abajo).
- Online: tipo de servidor y Familia Endpoints (tarjetas en celdas iguales
  de la rejilla de 4 columnas, altura fija y texto centrado) y modelos
  FreeLLMAPI, incluido el «+334 modelos más» como celda informativa del
  mismo tamaño. Se quitó el «auto» duplicado (iba suelto y otra vez dentro
  de la lista detectada); si aún no hay modelos detectados, «auto» va solo.

## Módulos de tu servidor: ocultos, no perdidos

La lista larga de módulos en Nube queda colapsada tras el botón
«Ver módulos de tu servidor (N)» / «Ocultar módulos de tu servidor».
El resumen sigue visible (sin conectar / conectado con GPU, RAM, latencia
y «X de N módulos instalados») y al abrir se ve módulo por módulo con su
estado (Sin comprobar / Instalado / No instalado), igual que antes.
La comprobación sigue siendo «Probar conexión» en «Tu servidor».

## CPU/RAM reales en Cambiar voz

Los medidores CPU/RAM salieron del panel FreeLLMAPI de Online y están al
principio de la pantalla principal Cambiar voz (`CpuRamGauges` en
`SharedUi.kt`, tarjeta tras la cabecera de diseño). CPU = proceso MicMask
medido cada segundo entre dos muestras de `getElapsedCpuTime`; RAM =
sistema vía `ActivityManager`. Sin primera muestra dice «sin datos» /
«—», nunca un número inventado. En Online se quedan estado del motor,
agentes, tiempo activo, peticiones y Red (ping).

## Idiomas: un solo par universal (por qué había tantos)

Había tres selectores iguales porque cada pantalla nació con el suyo:
Traducción local (fase 7), Online (fase 8) y Nube (fase 10). Desde la
No. 46 el dato ya era uno solo (`setSharedLangs` escribía las tres
claves y los tres estados), pero ver el selector en tres pantallas hacía
parecer tres pares distintos, y al arrancar cada estado leía su propia
clave, así que un par divergente anterior a la No. 46 seguía vivo.

Ahora:

- Selector completo solo en Traducción local (Desde/Hacia en rejilla de
  4 columnas), con la nota «Un solo par universal: vale para Traducción,
  Online y Nube».
- Online y Nube muestran el par vigente (p. ej. «Automático → Inglés»)
  con botón «Cambiar idiomas» que abre Traducción local. Sin selector
  duplicado y sin perder la función.
- Al arrancar, los tres estados nacen del mismo par
  (`universalLangSrc/Dst`: manda Traducción, si no Online, si no Nube).
  Nada se borra de preferencias hasta el primer cambio.

## Repositorio de modelos en la lista de voces

Título «Repositorio de modelos» y círculo de sincronización ocultos en
la lista de voces. La lista de modelos del repositorio se sigue viendo;
la gestión (añadir, reordenar, Actualizar todo) sigue en
Ajustes → Repositorio de modelos. La clave `repo_title` se conserva como
ancla invisible para que «Ir a ver» siga aterrizando en la lista.

## Más + Otros unificados en Ajustes → Otros

La lista «Más» (Local sólido, Importador universal, Extraer voz, Cambio
de voz en archivos, Traducción local, Online, Nube, Texto a voz clonada,
Texto a voz) salió de la lista de voces y está unificada con «Otros» en
Ajustes → Otros, seguida de las entradas que ya había (Apariencia,
Registros, Restaurar audio, Detener la inyección, Restablecer fuentes,
Lista blanca de batería, Respaldo y restauración, Caché de resultados,
Acerca de MicMask). Todas las entradas, sin duplicar. Los accesos de
diseño de la pestaña Voz no se tocaron (diseños intactos).

## Título NUBE/ONLINE encimado al scroll

La cabecera de subpágina era translúcida (banda con degradado/haze) y el
contenido pasaba por debajo encimándose con el título y el botón de
volver. Ahora la cabecera es fija con fondo opaco: mismo degradado del
diseño (`persColors().bg → bgEnd`, alfa 1, como la barra inferior de la
No. 40) detrás de título y botón, en todas las subpáginas.

## Verificación

- Test nuevo `No51ReorganizacionUiTest`: filas de la rejilla (9→4+4+1,
  13→4+4+4+1 con el «+N más»), un solo selector universal, módulos
  colapsados pero accesibles, CPU/RAM fuera de Online y en Cambiar voz,
  repositorio oculto con gestión en Ajustes, Más en Otros y cabecera
  opaca.
- Sin Java/Android SDK en esta máquina y sin CI en este frente:
  compilación y `testDebugUnitTest` pendientes al integrar. Revisión
  estática del diff y de las aserciones contra el código.
- Sin push, firma, instalación ni emulator-5554. `main` y README intactos.
