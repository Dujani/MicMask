# No. 50 frente B — UI compartida (sin cambio visual)

Copia de `MicMask-fase50`, rama `fase50b`. Mismos textos, colores, tamaños y orden.

## Compartido
- `ui2/SharedUi.kt` (nuevo):
  - `LangChip`: chip idéntico copiado en CloudPage/OnlinePage/TranslatePage
    (Translate conservaba además `enabled`; queda como parámetro, y `busy`
    deshabilita igual: `enabled && !busy`). Cada página mantiene un `Chip`
    local de una línea que delega con su `busy`.
  - `langName` + filas `LangSrcExtra`/`LangDstRow1`/`LangDstRow2`: idénticos
    en las 3 páginas, mismo orden.
  - `OptionChips`: `PerfChips` (PerfUi) y `SchedChips` (V2App) eran la misma
    fila salvo `enabled` (defecto true); 6 llamadas renombradas.
  - `TabTitles`: títulos de las 4 pestañas repetidos en V2App (`Tabs` +
    `TabTitles` muerta), UiDesign `DesignHeader` y `DesignBottomBar`.
    Iconos intactos (Miuix en V2App, Outlined en UiDesign) vía `zip`.
  - `LabeledSlider`: movido tal cual desde TtsPage (lo usan File/Tts/Tts2).
- `FloatPanel.kt` (nuevo): helpers de panel flotante.
  - `overlayScreenSize`: copiado en LiveFloatService y LinkOverlayService.
  - `floatDp`: LiveFloat/FloatingPlay truncaban; LinkOverlay redondeaba
    +0.5. Diferencia intencional conservada con `roundHalf`.

## Intencionales intactos
- Sliders con visual propio: `PersSliderRow`, `BigSlider`, `FxSlider`,
  fila local de FloatLookSettings y el `Slider` de PersonalizationComponents.
- `sdp` de LiveFloat (escala de panel), drag/place de cada overlay,
  `foreground()` muerta de LiveFloat (frente de código muerto, no B).

## Verificación
- Test nuevo `No50SharedUiTest` (floatDp truncado/redondeado, orden de filas).
- Sin Java/Android SDK en esta máquina y sin CI en este frente: compilación
  y `testDebugUnitTest` pendientes al integrar. Revisión estática del diff.
- Sin push, firma, instalación ni emulator-5554.
