# No. 40 — Diseños futuristas realistas 300 %

Orden de Dujani (2026-12-18): los diseños/temas se veían planos y simples;
corregirlo sin simplificar nada, futuristas realistas al 300 %.

1. **Textura real** — cristal y metal con reflejos, no relleno liso:
   micro-hexágonos, vetas de metal cepillado y dos bandas de reflejo
   diagonal de cristal en cada superficie (`FuturisticMaterial.kt`).
2. **Gradientes multicapa** — luz arriba, cuerpo, tinte de acento,
   profundidad abajo y borde degradado resplandor→contorno→acento.
3. **Relieve fuerte** — sombra profunda de acento (18–26 dp), bisel con
   luz superior/izquierda y sombra inferior/derecha, glow acumulado en
   contornos e iconos (doble halo + relleno de cristal).
4. **Fondo con profundidad** — capas de hexágonos grandes con glow,
   haces de luz diagonales, partículas, rejilla fina y el patrón propio
   de cada diseño, también en el diseño 0 (antes fondo plano).
5. **Todo sin excepción** — pantallas, icono (glow carmesí/verde +
   reflejo, misma forma y colores), navegación, diálogos, botones,
   chips/selectores, tarjetas, campos, interruptores, sliders, progreso
   y panel flotante, con las mismas funciones y datos reales.
   Ninguna captura se usa de fondo.

Colores medidos de cada diseño y Personalización se conservan: cambia el
material, no la identidad. Capturas y SSIM en CI visual (honesto: el
material nuevo se aleja de las referencias planas; la cifra se reporta
tal cual salga, sin prometer 1:1).

## Criterio 1:1 (orden 2026-12-18, para No. 41)

La No. 40 aplica el material futurista; no afirma clon 1:1. El criterio
completo queda para la No. 41, pantalla por pantalla contra las 30
imágenes de referencia:

1. Misma distribución exacta: posición y tamaño de cada bloque, tarjeta,
   icono, texto y control medidos de la imagen de referencia.
2. Mismos datos de la imagen solo en capturas de comparación de CI; en
   uso real, datos reales medidos, nunca inventados.
3. Fuente e iconos exactos cuando sean identificables y su licencia lo
   permita; si no, sustitución documentada, no inventada como exacta.
4. Bucle en CI: capturar en emulador efímero, superponer sobre la
   referencia, mapa de diferencias, corregir píxel a píxel y repetir
   hasta SSIM cercano a 1.0; la cifra se reporta tal cual, clase A–E,
   sin afirmar 1:1 no medido.
5. Sin encimes: la navegación inferior va sobre fondo opaco (corregido
   en la No. 40 tras la captura del RedMagic con IA/Normal/Tarjeta
   transparentándose sobre los iconos).

## Correcciones de capturas integradas en la No. 40

1. **Progreso Descargar voces estable** — bytes/total monótonos, % que
   nunca retrocede, 100 solo al terminar (descargando 99), sin total
   inventado cuando varios archivos no publican tamaño.
2. **Coincidencia de ficha** — `TojiFushiguroLatino` casa con títulos
   con espacios/sufijos; si ya descarga/instala no sale «no encontrada».
3. **Samples originales en botones de tono** — sin lista de nombres;
   `samples/` masculina y `samples2/` femenina por tono `.p±n`, botón
   etiquetado Original; huecos generados localmente etiquetados Local.
4. **Repetir / voz alta reales** — persisten y mandan también sobre lo
   que ya suena en paquete de sonidos, audio local y flotante; repetir
   en bucle hasta detener; voz alta local solo si su interruptor está
   activo (también en modo altavoz sin canal de micrófono).
5. **Eliminar en audio local** — botones ENVIAR AL MICRÓFONO, NO ENVIAR AL
   MICRÓFONO (detiene ese envío) y ELIMINAR, en ese orden y mismo
   diseño/tamaño, en cada tarjeta, confirmación, borra archivo/copia/
   tarjeta/registros sin residuos; el original externo no se toca
   porque al importar solo se guardó una copia, y se declara.
