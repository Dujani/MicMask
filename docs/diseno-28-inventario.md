# No. 28 — Paquete oficial de 20 diseños: inventario y clonación

Entrada: ZIP de Dujani con 20 imágenes únicas numeradas 01 «Cian Violeta
Neón» a 20 «Gris Titanio Amarillo Seguridad» (SHA-256 del ZIP
`a32d12a1f2166d700fccb6504c2e9bed2eb7baf3dcff21faf4413199424e6711`).
Implementación en Apariencia → Diseños sobre el diseño actual (0, intacto):
cada diseño se dibuja con código modular (fondo con degradado y patrón,
tarjetas, iconos, héroe con onda, botón principal, navegación, diálogos y
panel flotante); ninguna captura se usa como fondo y ningún valor de
ejemplo de las imágenes se copia como dato.

## Método de medición

- Inventario: 20 archivos, dimensiones y hash SHA-256 (12 primeros
  caracteres) por imagen, en la tabla.
- Color: fondo y tarjeta desde los colores dominantes cuantizados de la
  imagen; acento principal y secundario desde el núcleo brillante saturado
  (percentil alto por tono), que es el color del contorno/resplandor en la
  imagen, no el promedio apagado del degradado.
- Geometría/material/luz/tipografía/iconos/etiquetas: leídos de cada
  imagen (forma de tarjeta e icono, héroe central, forma del botón
  «Iniciar», patrón de fondo, material y familia tipográfica) y codificados
  en `DesignThemes.kt` (`DesignPattern`, `DesignMaterial`, `DesignCta`,
  `hero`, `typeface`, `glowAlpha`, `letterSpacingEm`).
- Mayúsculas y justificado de la No. 26 se conservan: la tipografía del
  diseño solo manda si Personalización no elige otra familia/estilo.

## Tabla 01–20

| N.º | Diseño | Imagen | Hash | Fondo → final | Tarjeta | Acento | Secundario | Texto / atenuado | Patrón | Material | Héroe | Botón | Letra | Resplandor |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 01 | Cian Violeta Neón | 1008×2240 | `d805a25d65a5` | `#050818`→`#0B0630` | `#0D1230` | `#8256F6` | `#39D3F9` | `#F4F7FF` / `#A8B4D8` | HEX_GRID | NEON_GLASS | OCTAGON | ANGLED | SANS | 0.45 |
| 02 | Esmeralda Lima OLED | 1008×2240 | `e41638de3b42` | `#000000`→`#061206` | `#071207` | `#C2F12D` | `#47D569` | `#F2F7E8` / `#A9B89A` | CIRCUIT | MATTE | HEXAGON | ANGLED | SANS | 0.35 |
| 03 | Ámbar Cobre Grafito | 1008×2240 | `74cabca2b491` | `#0D0B09`→`#1A0F08` | `#171310` | `#F68928` | `#FEB54B` | `#F7EFE6` / `#B8A696` | WAVES | MATTE | HEXAGON | ANGLED | SANS | 0.35 |
| 04 | Holográfico Plata Azul Hielo | 1008×2240 | `3ce3ece859ed` | `#03101F`→`#071E33` | `#0A1E33` | `#4ECBF6` | `#D9F2FF` | `#EEF7FF` / `#A9C2D6` | DIAGONAL | GLASS | HEXAGON | ANGLED | SANS | 0.4 |
| 05 | Rojo Magenta Gaming | 2288×1088 | `16f98a1daae3` | `#0D0310`→`#1C0518` | `#180818` | `#F52A5C` | `#F647C1` | `#FFF0F5` / `#C4A3B4` | DIAGONAL | NEON_GLASS | HEXAGON | ANGLED | ITALIC_SANS | 0.5 |
| 06 | Blanco Perla Claro | 1008×2240 | `2f61194e58ca` | `#EAF0FA`→`#F7FAFF` | `#FFFFFF` | `#4384FC` | `#2BA5FC` | `#17202B` / `#5B6B7C` | WAVES | PEARL | CIRCLE | HEX | SANS | 0.18 |
| 07 | Carbono Dorado Negro | 1008×2240 | `5d265f4dfa89` | `#070605`→`#171106` | `#14110B` | `#FBC85E` | `#E8C98A` | `#F7EEDD` / `#B3A58C` | CARBON | CARBON | HEXAGON | ANGLED | SERIF | 0.4 |
| 08 | Océano Profundo Turquesa Coral | 1008×2240 | `69f834222976` | `#031425`→`#04263A` | `#072338` | `#37D0DA` | `#FA7A66` | `#EAFBFF` / `#9FC0CC` | WAVES | GLASS | HEXAGON | HEX | SANS | 0.42 |
| 09 | Violeta Ultravioleta Rosa Neón | 1008×2128 | `dd111fe6e0ee` | `#07021C`→`#1B0538` | `#140A33` | `#C049EE` | `#F651C7` | `#F8F0FF` / `#BBA8D8` | HEX_GRID | NEON_GLASS | OCTAGON | PILL | SANS | 0.5 |
| 10 | Verde Militar Arena Táctico | 1008×2240 | `08a3991dabaf` | `#0A0E08`→`#141A0E` | `#141A10` | `#ADD74A` | `#D8C49A` | `#F0F3E4` / `#A8B096` | HAZARD | MATTE | HEXAGON | ANGLED | MONO | 0.3 |
| 11 | Azul Eléctrico Deportivo | 1008×2240 | `d00b010d90b8` | `#030914`→`#061A38` | `#08182E` | `#0E72F2` | `#38B3FD` | `#EDF5FF` / `#A3B8D4` | DIAGONAL | METAL | CIRCLE | ANGLED | ITALIC_SANS | 0.45 |
| 12 | Atardecer Naranja Fucsia Morado | 1152×2048 | `3d8b2957329d` | `#12042C`→`#3A0E33` | `#22102E` | `#FD3359` | `#FF773B` | `#FFF2EC` / `#C9A8BC` | WAVES | NEON_GLASS | HEXAGON | PILL | SANS | 0.45 |
| 13 | Menta Pastel Rosa Claro | 1152×2048 | `f92a37d8ab18` | `#EAF6F2`→`#FDF0F5` | `#FFFFFF` | `#1FA88F` | `#FB77A8` | `#1C2B27` / `#5F726B` | DOTS | PASTEL | CIRCLE | PILL | SANS | 0.15 |
| 14 | Negro Rojo Samurái | 1152×2048 | `9ad5da54f0ea` | `#070304`→`#180607` | `#14090A` | `#F53336` | `#FF8A80` | `#F7ECEA` / `#B89A98` | DIAGONAL | MATTE | SQUARE | SHARP | ITALIC_SANS | 0.4 |
| 15 | Cobre Rosa Oro Champagne | 1152×2048 | `5410c3ec785e` | `#140C0B`→`#241512` | `#201614` | `#D4755A` | `#F3D9B8` | `#F8EDE6` / `#BFA79C` | DOTS | METAL | CIRCLE | PILL | SERIF | 0.3 |
| 16 | Verde Menta Blanco Clínico | 1152×2048 | `f7b1e81f8564` | `#EAF7F1`→`#F7FCFA` | `#FFFFFF` | `#17B58A` | `#35999C` | `#16302A` / `#5C726B` | HEX_GRID | GLASS | HEXAGON | PILL | SANS | 0.18 |
| 17 | Azul Marino Plata Ejecutivo | 1008×2240 | `5df24aee9dad` | `#020E27`→`#071A3D` | `#0A1B38` | `#3C82E7` | `#C7D2E0` | `#EDF3FB` / `#A5B4C9` | CIRCUIT | METAL | HEXAGON | ROUND | SANS | 0.3 |
| 18 | Lavanda Blanco Lila Claro | 1152×2048 | `4435779c94df` | `#F1EDFC`→`#FAF8FF` | `#FFFFFF` | `#8C6DF5` | `#B874F4` | `#2A2140` / `#6E6390` | DOTS | PASTEL | HEXAGON | PILL | SANS | 0.18 |
| 19 | Verde Bosque Madera Cobre | 1008×2240 | `351013329bfc` | `#04170C`→`#12200F` | `#0E2114` | `#F3A36F` | `#43A047` | `#F2F5E9` / `#A9B8A0` | DIAGONAL | WOOD | OCTAGON | PILL | SERIF | 0.32 |
| 20 | Gris Titanio Amarillo Seguridad | 1008×2240 | `320554f70258` | `#17181A`→`#26241E` | `#222326` | `#FDB907` | `#B0BEC5` | `#F5F3EC` / `#ABA89E` | HAZARD | METAL | HEXAGON | SHARP | MONO | 0.35 |

## Dónde se aplica cada parte

- Fondo y patrón: `DesignBackdrop.kt`, en la raíz de la app (pantallas,
  subpáginas y diálogos con superficie degradada).
- Tarjetas, botones, interruptores, deslizadores y progreso:
  `PersonalizationComponents.kt` (degradado diagonal del material,
  acento→secundario, botones sin fondo por defecto solo contorno).
- Héroe «Iniciar» con forma y onda, iconos con contorno y resplandor,
  cabecera y navegación inferior: `UiDesign.kt`.
- Vista previa numerada 01–20 en Apariencia → Diseños:
  `DesignPreviewThumbnail` (miniatura modular con la geometría real).
- Panel flotante: `personalizationAndroid` lleva degradado, resplandor y
  forma de héroe; `LiveFloatService` y `HexMicView` los aplican.
- Personalización (No. 25) sigue mandando si el usuario fija colores,
  letra, formas o transparencias; el diseño aporta el resto.

## Validación medible (sin afirmar perfección)

- Pruebas `Fase28DisenosTest`: numeración 01–20 y orden exactos, 20
  combinaciones completas únicas, contraste texto/fondo ≥ 7,
  texto/fondo-final ≥ 6, atenuado/fondo ≥ 3,5 y acento/fondo ≥ 2,
  rangos de resplandor y espaciado, geometría por imagen y resolución con
  Personalización. `Fase22TemasTest`/`Fase24DesignsTest` siguen verdes.
- No se declara clonación perfecta ni SSIM/PSNR: sin captura del
  dispositivo no hay comparación píxel a píxel honesta. Queda la
  comprobación de Dujani en el RedMagic diseño por diseño (fondo, héroe,
  botón, diálogos y flotante, sin cortes) y, si un diseño difiere, su
  número exacto para corregir la causa.
