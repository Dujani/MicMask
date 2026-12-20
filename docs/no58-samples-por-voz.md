# No. 58 — Samples hablados/cantados por voz, originales en cada descarga

Reporte de Dujani (vídeo 2026-12-20): con Toji los samples funcionan; al
elegir otra voz (Canserbero) dejan de funcionar correctamente. Orden:
corregir por voz sin mezclar estado/caché y que cada voz nueva
descargada/importada incluya sus samples originales hablados y cantados
sin excepción si la fuente los expone; si no, locales etiquetados.

## Causas encontradas (mezcla entre voces)

1. Carpetas de originales y caché local por nombre saneado: dos voces
   que saneaban igual compartían carpeta.
2. Caché local sin huella se reutilizaba como si fuera del modelo
   actual.
3. Instalador de descargas: si no identificaba la voz instalada,
   asignaba los originales a la voz activa (la anterior).
4. Importación manual por ZIP: el audio del ZIP se saltaba; la voz
   importada quedaba sin originales.
5. ZIP: se perdían carpetas (`samples2/` femenina, `singing/` cantados)
   y archivos con el mismo nombre se pisaban.
6. HF: cualquier audio de la carpeta compartida o con nombre corto
   contenido en el de la voz entraba como original de esa voz.
7. Cola: un `.part` podía guardarse como original (no reproducible) y
   tras reiniciar se perdían los originales ya bajados al instalar.
8. UI: descargas/cargas de la voz anterior podían pisar el estado de
   la voz elegida después; guardar originales mezclaba con los de una
   descarga anterior en vez de reemplazar.

## Correcciones

1. Carpeta por voz exacta con huella del id (`voiceDirName`), lectura
   de la carpeta antigua solo como migración, borrado de ambas.
2. Caché local solo con huella exacta y WAV RIFF/WAVE válido; sin
   huella se regenera.
3. Instalador sin respaldo a la voz activa: sin identificación segura
   no se asigna a otra voz. Temporal ZIP por voz y limpio.
4. ZIP manual: su audio se guarda como originales de la voz nueva
   exacta (nueva única, `.pth` único o manifiesto único), conservando
   carpetas en el nombre.
5. `extractFromZip` conserva carpetas y desduplica nombres.
6. HF estricto: subcarpeta samples/samples2/singing de la voz, nombre
   con el de la voz o carpeta dedicada; nombre con carpeta.
7. Cola: solo originales completos; restauración recupera los ya
   bajados en disco.
8. UI con token por voz; al elegir una voz sin originales se buscan
   sin excepción en su fuente guardada o su ficha exacta del catálogo
   (una vez por voz y sesión). Cobertura declarada: originales
   hablados/cantados con conteo; sin cantados de la fuente se dice y
   quedan locales etiquetados Local, nunca Original.
9. Guardar originales reemplaza, nunca mezcla; temporal de descarga
   por voz exacta y limpio.

## Límites honestos

- Si la fuente no expone originales (o no expone cantados), no se
  inventan: se declara y quedan los generados localmente etiquetados.
- La búsqueda automática usa ficha exacta única; si hay varias
  candidatas, el botón Descargar samples originales deja elegir.
- Pendiente comprobación de Dujani en el RedMagic: Toji y otra voz
  alternando, hablados y cantados en cada tono.
