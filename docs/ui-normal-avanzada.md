# Interfaz Normal / Avanzada

Diseño ordenado por Dujani el 2026-12-16 a partir de ocho imágenes de referencia:
las imágenes 1–4 son la opción **Normal** y las 5–8 la opción **Avanzada**, en las
cuatro pestañas Cambiar voz, Transmitir, Voz y Ajustes. Estilo tal cual: negro
grafito, bordes rojo suave/apagado, todos los iconos verdes en contorno hexagonal
sin fondo, tarjetas de esquinas recortadas y barra inferior flotante.

## Cómo intercalar

Botón «Normal / Avanzada» en la cabecera de las cuatro pestañas. El modo se guarda
en preferencias (`ui`/`uimode_adv`), por defecto Normal, y se aplica a las cuatro
pestañas sin perder voz activa, sliders ni pestaña actual. Debajo de la pantalla de
diseño de cada pestaña sigue el contenido completo anterior, para no perder ninguna
función existente.

## Qué se implementó de cada imagen

- **1 Cambiar voz Normal**: selector LOCAL|ONLINE|NUBE|AUTOMÁTICO, botón circular
  central Iniciar/Detener real, Índice y Protección a los lados con sliders reales,
  accesos Shizuku/Monitorización/Preset RedMagic/Efectos/SoundBoard reales y tarjeta
  de voz activa con latencia real o «sin medir».
- **2 Transmitir Normal**: QR real de vinculación y código real de la app, Este
  teléfono envía/recibe reales, Escanear/Crear enlace/Aplicaciones objetivo/Ventana
  flotante, estado de red local real.
- **3 Voz Normal**: Importar ZIP real, buscar y filtros Todos/Español/Masculina/
  Femenina sobre las voces locales, tarjetas Texto a voz clonada/Extraer timbre/
  Cambiar voz de archivo/Grabación rápida y voces con botón Usar real.
- **4 Ajustes Normal**: Entorno LOCAL con externos bloqueados y tarjetas en dos
  columnas por grupos Voz/Aplicación/Ayuda, todas abriendo ajustes reales.
- **5 Panel profesional Avanzada**: motor/NPU/latencia («sin medir» hasta medir),
  onda solo con nivel real de audio (sin datos, estado vacío honesto), Índice/
  Protección/Tono reales, Alkove Focus real, Efectos/SoundBoard/Monitorización e
  Iniciar/Detener.
- **6 Transmitir Avanzada**: lo de la 2 más Calidad de audio cableada al códec real
  (Alta=PCM, Equilibrada/Ahorro=Opus), latencia de red real y Solo red local.
- **7 Voz Avanzada**: lo de la 3 más Repositorio de voces y Exportar WAV·M4A·OGG
  reales.
- **8 Ajustes Avanzada**: lo de la 4 más Panel profesional y Diagnóstico (registros).

## «En preparación» honesto (misma tarjeta, sin fingir)

- ONLINE, NUBE y AUTOMÁTICO del selector de entorno: visibles, al tocarlos avisan
  «En preparación»; LOCAL es el único activo y los externos siguen bloqueados.
- Perfiles de voz, Comparador A/B y Presets por juego (imagen 7) y Rendimiento
  (imagen 8): pertenecen a la fase local sólido de la hoja de ruta; su tarjeta se
  muestra igual y al tocarla avisa «En preparación». Ningún botón decorativo.
- Los valores de ejemplo de las imágenes (hora, batería, versión, código de
  vinculación, dB, porcentajes) no se copiaron: versión y código son los reales de
  la app y las cifras son reales o «sin medir».

## Versión

`2.1.4-alpha.13-es.2-ui` (versionCode 207) para no colisionar con la fase B Pocket
(`es.3`/208) que avanza en paralelo en su rama; al fusionar ramas se renumera.

## Medición en el RedMagic (preparada)

Dujani autorizó el 2026-12-16 medir en su RedMagic con ADB y Shizuku leyendo
registros, sin instalar por ADB ni capturas. El panel avanzado muestra la latencia
real del motor cuando hay datos (`livePerf`) o «sin medir», y la pantalla Cambiar
voz deja en el registro una línea `UI-MEDICION` sin datos personales con modo,
motor, NPU, estado Shizuku, en vivo y latencia, lista para leerse luego por ADB.

## Corrección tras comprobación real de Dujani (es.2-ui.1)
Insets de barra de estado respetados, márgenes 20dp, scroll vertical completo con
espacio final, iconos hexagonales uniformes 52dp, neón carmesí/verde con brillo
(fuera rosa; selección cruzada rojo↔verde), Iniciar hexagonal funcional con guía
si falta voz, barra inferior con contorno hexagonal individual por acción y
descargas automáticas al tocar Descargar (sin diálogo «Entendido»; sin
repositorio no hay fuente y lleva directo a configurarlo).

## Unificación es.9 (2026-12-16)

La interfaz Normal/Avanzada corregida se fusionó sobre la cadena es.5–es.8
(local sólido, importador universal, traducción local y ONLINE) en la rama
`fase9-ui-unificada`, versión es.9. Las pantallas nuevas son accesibles en
Normal y Avanzada desde Voz (Traducción local, Importador universal, ONLINE y
Local sólido); Perfiles, Comparador A/B, Presets por juego y Rendimiento abren
Local sólido, donde ya están implementados. El selector de entorno abre ONLINE
real; NUBE y AUTOMÁTICO siguen «En preparación». El interruptor de externos de
Ajustes refleja y controla el mismo bloqueo maestro de ONLINE.
