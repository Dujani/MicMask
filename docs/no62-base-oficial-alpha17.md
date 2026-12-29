# No. 62 — Base oficial alpha.17 registrada y Latest siempre

es.62/vc267. Fallo reportado por Dujani: la aplicación seguía avisando
«nueva versión del proyecto original alpha.17» aunque el fork ya la trae
integrada desde la No. 60 (alpha.16 + alpha.17 del original
Taocrypt/MicMask, en español y sin perder funciones del fork).

## Causa raíz

`UpstreamNotice.shouldShow` comparaba la versión oficial contra el
`versionName` instalado del fork, que sigue siendo
`2.1.4-alpha.13-es.NN`. Para el comparador, alpha.17 es mayor que
alpha.13-es.61, así que avisaba alpha.17 como nueva en cada comprobación
(al abrir, a los 2 s, cada 3 min, cambio de pantalla y primer plano),
aunque su contenido ya viniera dentro. La base oficial integrada no
estaba registrada en ninguna parte de la aplicación.

## Corrección

1. Base oficial integrada registrada en la aplicación:
   `UpstreamNotice.INTEGRATED_BASE = "v2.1.4-alpha.17"`. Al integrar una
   base oficial nueva hay que subir esta constante en esa misma versión.
2. El aviso del proyecto original solo sale si la oficial es mayor que
   la base integrada y mayor que la instalada: alpha.17 y cualquier
   anterior nunca avisan; solo una mayor (alpha.18 en adelante) avisa,
   aunque sea la primera vez, sin repetir la ya vista («Ver cambios») ni
   la pospuesta en la sesión («Más tarde»).
3. El diálogo sigue siendo solo aviso, traducido al idioma activo con
   «Ver original» a un toque (notas traducidas con ML Kit y caché; si la
   traducción falla se muestra el original con el error completo):
   nunca se descarga ni se instala la versión original, porque eso
   perdería el español y los ajustes; las actualizaciones instalables
   siguen siendo solo las de Dujani/MicMask.
4. El registro de la comprobación declara la base integrada junto a la
   versión instalada y la vista antes, para diagnosticar sin adivinar.

## Regla Latest (también futuras versiones)

En los lanzamientos de Dujani/MicMask la versión más reciente queda
siempre marcada **Latest** y nunca como pre-release oculta, aunque la
etiqueta lleve `alpha`. Queda aplicada en la publicación de la es.62 y
en `.github/workflows/build.yml` (paso Publish:
`--prerelease=false --latest` para toda etiqueta de versión), para que
las versiones futuras salgan igual sin depender de acordarse.

No rompe el actualizador: la detección del fork sigue por Atom de
releases → `update.json` de la etiqueta mayor → API de respaldo, el
canal beta/estable se decide por el nombre de la etiqueta (alpha/beta/rc)
y no por la marca pre-release, y `releases/latest/update.json` pasa a
responder en vez de dar 404. La release rodante `update-feed` sí queda
pre-release con `--latest=false`: no es una versión y no debe robar el
Latest a la versión vigente.

## Pruebas

`UpdaterFase62Test`: base registrada alpha.17; alpha.17 (con y sin `v`)
y anteriores (alpha.16 a v2.0.0) no avisan ni la primera vez; alpha.18,
2.1.5-alpha.1 y 2.2.0 sí avisan; la mayor ya vista o pospuesta no se
repite y una posterior a la vista sí avisa. La prueba histórica de la
época alpha.13 → alpha.14 (`UpdaterFase50dTest`) pasa su base de
entonces explícita.

Pendiente: comprobación en el RedMagic instalando la No. 62 encima,
novedades una sola vez con Aceptar, que ya no salga el aviso alpha.17 y
que la siguiente actualización del fork baje directo 0–100 ofreciendo
Instalar sin instalarse sola.
