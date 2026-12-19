# Guía: sincronizar el fork con el proyecto original (upstream)

Fork: `Dujani/MicMask`. Original: `Taocrypt/MicMask` (GPL-3.0).
Método probado en la No. 47 con la alpha.14 oficial (17 commits / 23
archivos integrados sin perder español, diseños ni funciones del fork;
detalle en `docs/no47-alpha14.md`). Esta guía fija ese método para las
próximas versiones oficiales.

## Principios que no se negocian

1. **Nunca se pierde el fork**: español completo, diseños 1–30,
   Personalización, ONLINE/NUBE/FreeLLMAPI, descargas únicas, actualizador
   del fork y WhatsNew numerado sobreviven a cada sincronización.
2. **`main` y el README no se tocan** en una sincronización; cada número
   (No. NN) va en su rama `faseNN-...` con CI verde antes de publicar, y
   publicar/instalar solo con autorización expresa de esa versión.
3. **No se toma del oficial**: su número de versión (el fork sigue
   `2.1.4-alpha.13-es.NN` hasta que Dujani decida otra cosa), su CHANGELOG
   ni sus patrocinadores. Sí se toma el código y sus tests.
4. Nada se declara funcionando sin prueba: CI verde + lista de comprobación
   en el RedMagic; lo no comprobado se declara pendiente, y una función sin
   capacidad real va con **PRÓXIMAMENTE** en rojo y el motivo.

## Método paso a paso (como en la alpha.14)

1. **Inventario antes de tocar código.** Lista los commits oficiales desde
   la última base integrada (`git log <base>..<upstream>` en un clon de
   lectura) y clasifica cada uno: integrar tal cual / adaptar / no tomar
   (versión, CHANGELOG, patrocinadores, textos que pisen el español).
   Anota hash corto, archivos y si trae tests.
2. **Rama nueva desde la última No. publicada**, nunca desde `main`:
   `faseNN-upstream` (o el nombre del número en curso). Clon de trabajo
   separado por frente si hay frentes en paralelo; un solo frente integra
   upstream para no duplicar conflictos.
3. **Cherry-pick commit a commit**, en orden, no merge ciego: así cada
   conflicto se resuelve conociendo qué cambio oficial lo causa y qué
   función del fork protege. Si un commit oficial mezcla código con
   versión/CHANGELOG, se toma solo el código (`git cherry-pick -n` y se
   descarta lo no tomado, declarándolo en el informe).
4. **Adaptar, no pisar.** Donde el oficial y el fork hacen lo mismo de forma
   distinta (ejemplos alpha.14: nombre visible de voz, frase kit MeanVC2,
   mensajes de comentarios ya traducidos), se conserva el comportamiento
   del fork y se incorpora la mejora oficial encima. Toda adaptación queda
   escrita en `docs/noNN-*.md` con el hash oficial.
5. **Textos nuevos**: cada cadena nueva del oficial entra con clave i18n y
   traducción a español y los otros 9 idiomas; sin chino visible en
   español. Si el oficial cambia un texto existente, se actualiza la clave
   y sus traducciones, no se deja la antigua huérfana.
6. **Tests del oficial incluidos** y adaptados si chocan con capas del fork
   (ejemplo: los 8 tests de Applio `.pth` entraron tal cual; el ZIP del
   fork es otra capa y no chocó). Se añaden tests del fork para lo
   adaptado.
7. **Bump y novedades**: `versionCode` +1, `versionName` a `es.NN`,
   WhatsNew No. NN numerado en ES/EN describiendo lo integrado y lo
   pendiente de comprobar en el dispositivo.
8. **Verificación**: CI de compilación y visual en verde, capturas sin
   regresión de diseños/Personalización, y lista explícita de comprobación
   en el RedMagic (en alpha.14: notas consecutivas, Bluetooth, pantalla
   encendida transmitiendo, `.pth` Applio real suelto y en ZIP, botón
   MeanVC2 con latencia alta real). Hasta esa comprobación no se afirma
   que funciona en el teléfono.

## Conflictos típicos y cómo resolverlos

| Zona | Conflicto probable | Resolución |
|---|---|---|
| `WhatsNew.kt` | El oficial no tiene novedades numeradas del fork | Se conserva la lista del fork y se añade el bloque No. NN ES/EN |
| `app/build.gradle.kts` | Versión y assets (manual) | Versión del fork; `copyManual` sigue empaquetando `docs/manual.md` + `docs/manual.es.md` |
| i18n (`assets/i18n/*.json`) | Claves nuevas o cambiadas | Añadir clave + 10 idiomas; nunca dejar chino visible en español |
| UI (`ui2/`) | El oficial toca pantallas que el fork rediseñó (diseños 1–30) | Se toma la lógica, se mantiene la presentación del fork; un solo cuerpo por pestaña |
| Descargas / SHA / ZIP | El fork ya unificó motores (No. 49) | No reintroducir duplicados: la mejora oficial se aplica sobre el motor único |
| Actualizador | Avisos del fork y del oficial conviven (No. 50) | No romper el parser dual ni la detección automática; notas oficiales traducidas con original a un toque |
| Manual (`docs/manual*.md`) | El oficial actualiza su manual | Se integra el contenido en `manual.es.md`/`manual-es.md` en español y se sube `manual-rev`; en español nunca se sirve el de red |
| README / CHANGELOG / sponsors | El oficial los actualiza | No se toman; README del fork intacto desde la No. 20 |

## Si algo no encaja

- Si un cambio oficial exige quitar una función del fork, **se para y se
  pregunta** con la explicación concreta: qué se quita, qué se reduce y
  qué se pierde. No se decide en silencio.
- Si el oficial marca algo «sin probar en dispositivo» (como voz consecutiva
  y Bluetooth en alpha.14), se integra igual pero se declara así y entra en
  la lista de comprobación del RedMagic.
- Si la sincronización se atasca, se entrega el avance con la lista de
  commits integrados, adaptados y pendientes; nunca se fuerza un merge que
  deje el fork a medias sin declararlo.

## Registro de sincronizaciones

| No. | Base oficial | Commits / archivos | Documento |
|---|---|---|---|
| 47 | alpha.14 | 17 / 23 | `docs/no47-alpha14.md` |
| 51 | — (esta guía; sin nueva base oficial) | — | `docs/no51-diagnostico-seedvc.md` |
