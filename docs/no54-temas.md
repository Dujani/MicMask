# No. 54 — Temas que se aplican + Opción 3 primera imagen

## Causa raíz (reporte RedMagic: «los temas no se aplican»)
La selección y persistencia (`design22`) funcionaban —en CI el diseño
cambia por intent—, pero tres capas pisaban el tema elegido al pintar:
1. **Monet** sustituía fondo/tarjeta/acento/texto del diseño en
   `PersConfig.resolve()` (precedencia Monet > diseño).
2. **OLED** forzaba fondo negro puro sobre cualquier diseño.
3. **Colores/forma explícitos de Personalización** mandaban sobre el
   diseño en global y por apartado.
Además solo aplicaba el botón pequeño «Aplicar», no la tarjeta.

## Corrección
- Un diseño elegido (01–30/Futurista) manda sobre Monet y OLED
  (Monet/OLED solo alimentan el diseño actual 0).
- Al aplicar: Monet/OLED apagados y persistidos con `commit()`,
  colores/forma de Personalización vuelven a heredar del diseño
  (letra/escalas del usuario se conservan), toda la tarjeta aplica.
- Persistencia con `commit()`; al reiniciar se lee `design22`.

## Opción 3 — primera imagen reconstruida
Diseño 01 Cian Violeta Neón, Cambiar voz, desde cero
(`Design01VoicePage.kt`, layout en `docs/no54/layout-01.json`):
assets recortados exactos de la imagen y módulo real dentro de su
organización (entorno, Shizuku, monitorización, preset, efectos,
SoundBoard, sliders e Iniciar/Detener reales; latencia real o
«sin medir»).

**Salió de la primera pantalla:** cabecera anterior (logo/Normal-
Avanzada/notificaciones), título de pestaña, CPU/RAM de la cabecera
(pasa tras el CTA), accesos Descargar voces/Voz activa/NPU/Altavoz
de la distribución anterior (siguen en sus apartados/scroll).
**Entró:** cabecera MIC MASK/CAMBIA TU VOZ con engranaje a Ajustes,
héroe TU VOZ TRANSFORMADA con onda/micrófono recortados, tarjetas
Shizuku/Monitorización, Preset/Efectos, SoundBoard y sliders con
iconos recortados, CTA INICIAR hexagonal.
**Conservado debajo en el mismo scroll:** secciones únicas
IA/Normal/Tarjeta y demás funciones (nada se pierde).

## Cola una por una (Opción 3)
Diseños 02–30 Cambiar voz, después Futurista 001–162 por pantalla,
cada una con superposición y tabla SSIM/PSNR/DeltaE/MAE/RMSE
(`docs/no54/compare.py`). Sin afirmar 1:1 sin medición que lo respalde.
