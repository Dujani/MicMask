# No. 51 — Diagnóstico + Seed-VC en servidor + manual (es.51/vc256)

Base: No. 50 `efdb1c5` (es.50/vc255). Serie posterior a la 46–50 ya cerrada:
diagnóstico ampliado, Seed-VC solo en servidor si viable, manual completo
en español y guía de sincronización con el proyecto original. Autorizada por
Dujani pese al aviso. Cada frente en su clon/rama; `main` y README intactos;
nada instalado ni publicado sin autorización expresa de la versión.

| Frente | Alcance | Estado |
|---|---|---|
| A | Diagnóstico ampliado en la aplicación | En marcha (frente A) |
| B | Seed-VC solo en servidor (Casa/Rentado), viabilidad y módulo NUBE | En marcha (frente B) |
| C | Manual español completo buscable en la app + `docs/manual-es.md` + guía upstream + bump es.51/vc256 + WhatsNew No. 51 | Este frente (`fase51c-manual`) |

## Frente A — Diagnóstico (esqueleto)

- [ ] Informe de diagnóstico en un toque: versión, voz activa, modo de
      funcionamiento, latencia y bloques perdidos, estado de descargas,
      ONLINE (proveedor activo, sin claves), NUBE (modo y latencia medida),
      actualizador (última comprobación y resultado) y espacio libre.
- [ ] Sin secretos: nunca claves, tokens ni grabaciones en el informe;
      exportable junto al paquete de registros existente.
- [ ] Cada dato medido de verdad o marcado «sin medir»; nada simulado.
- [ ] Tests de redacción (sin claves) y de formato; comprobación en el
      RedMagic pendiente de declarar.

## Frente B — Seed-VC solo en servidor (esqueleto)

- [ ] Viabilidad escrita antes de prometer: requisitos de GPU/RAM del
      servidor, licencia, latencia de ida y vuelta esperada y por qué no va
      en el teléfono ni en llamadas en tiempo real.
- [ ] Módulo en NUBE (Casa/Rentado) con estado real de instalación,
      GPU/RAM y latencia medida; sin servidor, **PRÓXIMAMENTE** en rojo con
      el motivo.
- [ ] Consentimiento y aviso de privacidad: el audio sale hacia el servidor
      del usuario; nada se envía sin activarlo.
- [ ] Prueba con servidor real del usuario antes de afirmar que funciona;
      sin servidor de prueba, se declara no comprobado.

## Frente C — Manual y guías (este frente)

- Manual en español completo dentro de la app (Ajustes → Otros → Tutorial
  de uso) con buscador insensible a mayúsculas y acentos; cubre voz,
  extraer, descargas, online, nube, actualización, diagnóstico, Seed-VC en
  servidor y privacidad, además de las secciones base.
- `docs/manual-es.md`: mismo contenido completo en el repositorio.
- `docs/guia-sincronizar-upstream.md`: método alpha.14, conflictos típicos
  y reglas para no perder el fork.
- Bump es.51/vc256 y WhatsNew No. 51 numerado ES/EN (diagnóstico, Seed-VC
  servidor, manual).

## Pendiente en el RedMagic

Manual buscable (buscar «nube», «privacidad», sin resultados, borrar),
diagnóstico del frente A, Seed-VC del frente B con servidor real si lo hay,
y diseños/Personalización sin regresión.
