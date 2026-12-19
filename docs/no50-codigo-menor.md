# No. 50 — Código menor/muerto + actualizador corregido (es.50/vc255)

| Frente | Grupo | Resultado |
|---|---|---|
| A | Formateadores bytes/velocidad 8→1, JSON 5→1, porcentaje 3→1, tiempo 3→1, percentil 2→1, lectura texto 3→1, wrappers SHA 3→0 | Cerrado, textos/locale exactos, tests Fase50aFormateadoresTest |
| B | Chips/sliders, helpers panel flotante, títulos pestañas compartidos | Cerrado sin cambio visual, No50SharedUiTest |
| C | Paquete ui2/glass muerto (1.251 líneas) + 67 definiciones sin referencias | Cerrado, 1.725 líneas borradas, cero referencias verificado |
| D | Actualizador: causa raíz update.json `asset` singular vs parser `assets[]` | Cerrado: parser dual, validación APK, caída a API, oficial Atom sin win-*, notas traducidas ML Kit con original/caché, segundo plano visible, ETA, instalar solo si acepta, errores completos, fixtures releases reales |

No tocado: repetidos intencionales (~25), API beacon pública, plugin Tailscale, protocolo/JNI, candidatos con consumidores posibles (declarados en informes de frente).

## Resumen serie repetidos 46–50
- No. 46 prioritarios visibles: un cuerpo por pestaña, un Iniciar/ALTAVOZ, sliders en vivo, idiomas/consentimiento/clave únicos, QNN.
- No. 47 alpha.14 oficial integrada sin perder funciones del fork.
- No. 48 resto visible + diálogo ZIP dataset.
- No. 49 código de riesgo: descarga/SHA/ZIP/Keystore únicos + Extraer voz desde comprimidos.
- No. 50 código menor/muerto + actualizador corregido con causa raíz real.
