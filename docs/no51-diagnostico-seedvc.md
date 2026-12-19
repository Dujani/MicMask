# No. 51 — Diagnóstico + Seed-VC en servidor + manual + reorganización (es.51/vc256)

Base: No. 50 `efdb1c5` (es.50/vc255). Autorizada por Dujani pese al aviso.
Rama `fase51-diagnostico-seedvc`, integrada por cherry-pick de los cuatro
frentes locales conservando todo; conflictos solo en `i18n/en.json` y
`i18n/es.json` (unión de claves, sin perder ninguna: 3.941 claves ES/EN).
`main` y README intactos; nada instalado; nunca `emulator-5554`.

| Frente | Commit origen | Integrado | Resultado |
|---|---|---|---|
| A | `23f900c` | `dec4208` | Diagnóstico por aplicación (WhatsApp/Discord/Telegram/COD/llamada): estado real de Shizuku/micrófono, latencia medida o «sin medir», prueba guiada con resultado registrado por el usuario, historial e informe sin secretos. Detalle: `docs/no51-diagnostico-aplicacion.md` |
| B | `cfd3721` | `55351d8` | Seed-VC solo servidor NUBE Casa/Rentado: endpoint backend real, cliente con progreso por bytes y errores completos; sin servidor, PRÓXIMAMENTE en rojo con motivo. Nunca local ni en llamadas. Detalle: `docs/no51b-seedvc.md` |
| C | `413504c` | `68fd059` | Manual español completo buscable en la app (insensible a acentos) + `docs/manual-es.md` + guía de sincronización upstream + bump es.51/vc256 + WhatsNew No. 51 |
| D | `2d9bf6d` | `586e360` | Reorganización UI: botones uniformes en 4 columnas, CPU/RAM reales en la pantalla principal Cambiar voz, un único selector universal de idiomas, Más+Otros unificados en Ajustes → Otros, módulos del servidor colapsados, cabecera de subpágina opaca. Detalle: `docs/no51d-reorganizacion-ui.md` |

## Límites honestos

- El diagnóstico no prueba nada por sí solo: el resultado por aplicación lo
  registra el usuario tras probarlo; la latencia es la estimada por el motor
  en vivo, no extremo a extremo.
- Seed-VC es experimental (repositorio archivado) y no se ha probado contra
  un servidor real de Dujani ni con pesos reales; sin servidor configurado
  se muestra PRÓXIMAMENTE en rojo y no se envía nada.
- Textos nuevos de A/B/D solo en español e inglés; el resto de idiomas cae
  a inglés por la cadena existente de `I18n`.

## Pendiente en el RedMagic

Diagnóstico por aplicación con prueba real en cada destino, Seed-VC con
servidor Casa/Rentado real si lo hay, manual buscable (buscar «nube»,
«privacidad», sin resultados), reorganización (4 columnas, CPU/RAM en
principal, idiomas único, Ajustes → Otros) y diseños/Personalización sin
regresión.
