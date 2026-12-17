# No. 29 — 10 diseños con fondo negro: inventario y clonación

Entrada: `MicMask-10-disenos-negros.zip`, 10 imágenes únicas, sin
duplicados (hashes distintos), fondo negro puro medido en esquinas
(`#000000`). Mismo formato que No. 28: Apariencia → Diseños, vista
previa izquierda dibujada por código con los mismos tokens/forma real
(`DesignPreviewThumbnail`: fondo+patrón, héroe con onda, iconos,
botón CTA), número · nombre, descripción justificada y
APLICAR/ACTUAL a la derecha con ancho reservado; la tarjeta crece sin
encimar (título sin justificar, sin invadir el botón).

Tokens por diseño en `DesignThemes.kt`: fondo/final, superficie,
acento, acento oscuro, secundario/glow, texto, atenuado, patrón,
material, CTA, héroe, tipografía, glowAlpha, espaciado y estructura
(forma tarjeta/icono/navegación, borde, relleno, densidad, escala,
peso, degradado, radio). Los consumen fondo, tarjetas, botones,
iconos, navegación, diálogos y panel flotante; aplicar repinta al
instante (estado Compose) y persiste (`design22`).

| N.º | Diseño | Imagen | SHA-256 (12) | Fondo→final | Superficie | Acento | Secundario |
|---|---|---|---|---|---|---|---|
| 21 | Cian Violeta Negro | 1008×2128 | `d88e1b25b781` | `#000000`→`#050214` | `#050510` | `#7A5DCB` | `#0ADCF8` |
| 22 | Verde Fosforescente Negro | 1008×2240 | `7706e8780731` | `#000000`→`#020A00` | `#040A02` | `#85D511` | `#BDFF2B` |
| 23 | Carmesí Brasa Negro | 1008×2240 | `81e16695845e` | `#000000`→`#0D0200` | `#0D0503` | `#D85510` | `#FE8B2E` |
| 24 | Dorado Cobre Negro | 1008×2240 | `80bc61520851` | `#000000`→`#0A0600` | `#0C0904` | `#D6BB2D` | `#F3C17D` |
| 25 | Magenta Negro | 1008×2240 | `b53278586cba` | `#000000`→`#0D0010` | `#0D020B` | `#CA0D85` | `#FA3AD6` |
| 26 | Azul Hielo Negro | 1008×2240 | `40d5973ba25e` | `#000000`→`#000A18` | `#020A14` | `#5B9CCE` | `#68E4F9` |
| 27 | Turquesa Coral Negro | 1008×2240 | `925c69bf7a49` | `#000000`→`#00100F` | `#030B0C` | `#05CCCC` | `#FF7A66` |
| 28 | Amarillo Titanio Negro | 1008×2240 | `060b92ab076f` | `#000000`→`#0A0800` | `#0C0B08` | `#FFC602` | `#E2C67A` |
| 29 | Platino Negro | 1008×2240 | `20912d1741cc` | `#000000`→`#070707` | `#0A0A0A` | `#D8DDE3` | `#FFFFFF` |
| 30 | Menta Zafiro Negro | 1008×2240 | `fe02eacc26ed` | `#000000`→`#000A12` | `#030D0B` | `#43E6A6` | `#2B7DDE` |

Medición: dominantes y núcleo saturado brillante por imagen (PIL);
geometría/material/patrón/icono/navegación leídos de cada referencia.
Validación: `Fase29DisenosNegrosTest` (numeración, negro puro, tokens
únicos, contraste). Límite honesto: sin captura de emulador/dispositivo
en esta corrida no hay SSIM/PSNR ni comparación píxel a píxel; no se
afirma perfección. Pendiente comprobación de Dujani en el RedMagic
diseño por diseño; si uno difiere, su número exacto.
