# No. 48 — Resto de repetidos visibles

Base: No. 47 (`fase47-alpha14`, `8b12857`, es.47/vc252). Rama
`fase48-repetidos-visibles`, es.48/vc253. `main` y README intactos.
Nada instalado por Muse; nunca `emulator-5554`. No se adelanta el
código interno de las No. 49-50 ni se quitan funciones/descargas únicas.
Las repeticiones intencionales (≈25) se conservan.

## Re-auditoría sobre No. 47

Quedaban los grupos A6-A10, A12-A27, A30-A37, A39, A40, A43,
A45-A58 y A61-A68. A7-A10 seguían reales en forma alterada.

## Tabla grupo por grupo

| Grupo | Estado | Corrección |
|---|---|---|
| A6 entorno | Cerrado | Selección única persistida; LOCAL selecciona, AUTOMÁTICO ancla en su sección de NUBE; fuera de Transmitir. |
| A7 recibir | Cerrado | Interruptor real en cabecera; fuera el duplicado de abajo. |
| A8 QR | Cerrado | Un solo QR, solo recibiendo; escanear ancla a Enviar. |
| A9 enviar | Cerrado | Acceso Enviar/Escanear con ancla a su sección. |
| A10 tiles Transmitir | Cerrado | Fuera Apps/Ventana flotante y tarjeta de estado repetida. |
| A11 ventana flotante | Cerrado | Una entrada en Ajustes; tiles sustituidos por accesos únicos. |
| A12 Shizuku | Cerrado | Tile pide autorización real; fuera el segundo y el LOCAL inerte. |
| A13 SoundBoard | Cerrado | Ancla a la sección SoundBoard. |
| A14 archivo/exportar | Cerrado | Exportar ancla a Resultados de Archivo. |
| A15 grabación rápida | Cerrado | Ancla a QuickRec en Extraer timbre. |
| A16 Estudio local | Cerrado | Perfiles/A-B/Presets anclan a su sección. |
| A17 Apariencia | Cerrado | Ancla a Diseños. |
| A18 Idioma | Cerrado | Ancla a Idioma, distinta de Apariencia. |
| A19 Registros/Diagnóstico | Cerrado | Diagnóstico abre la autocomprobación en Registros. |
| A20 Manual | Cerrado | Fuera la entrada clásica duplicada; queda el acceso de Ayuda. |
| A21 Actualizaciones | Cerrado | Ancla a Versión en Acerca de. |
| A22 Calidad/Panel/Rendimiento | Cerrado | Panel/Rendimiento anclan a Avanzado/Rendimiento real y lo despliegan. |
| A23 Apps objetivo | Cerrado | Misma guarda de vivo que Ajustes; Zygisk etiquetado aparte. |
| A24 Copia tile | Cerrado | Ancla y desplaza a Copia de seguridad en Ajustes. |
| A25 Panel flotante | Cerrado | Modos solo seleccionan, un Iniciar, fuera Monitorización duplicada, chips a su apartado. |
| A26 Estilo barra inferior | Cerrado | Declarado: en móvil manda el diseño y la barra opaca; estilo solo pantalla ancha. |
| A27 Diálogos apilables | Cerrado parcial | Puerta única ampliada: consentimiento/novedades esperan a diálogos mayores, actualización e importación. |
| A30 Whisper | Cerrado | Registro único de paquetes en descarga entre Traducción, catálogo y análisis. |
| A31 Opus-MT | Cerrado | Mismo registro por dirección. |
| A32 HuBERT/RMVPE | Cerrado | Registro `base`, catálogo reconoce reparación/reinstalación y análisis usa bytes que faltan. |
| A33 Texto TTS | Cerrado | Texto compartido y persistido; la lectura de traducción no pisa el texto del usuario. |
| A34 Velocidad TTS | Cerrado | Una velocidad compartida GPT/clonada con migración. |
| A35 Generación simultánea | Cerrado | Una generación pesada a la vez con aviso honesto. |
| A36 Escuchar/enviar | Cerrado | Resultado con origen; cada apartado actúa solo sobre el suyo. |
| A37 Exportar | Cerrado | Exportación con guarda de origen. |
| A39 Frase | Cerrado | Frase de entrada sincronizada Traducción/Online/NUBE. |
| A40 Resultado | Cerrado | Done/Error/progreso llevan origen y texto; cada Resultado pinta solo el suyo. |
| A43 Clave por proveedor | Cerrado | Probar/borrar por tarjeta con confirmación, sin tocar el campo único. |
| A45-A47 FreeLLMAPI cifras | Cerrado | Cada cifra una vez; modelos utilizables y «+N más»; catálogo ≠ agentes. |
| A48 Estado voz base | Cerrado parcial | Catálogo reconoce descargas en curso de otros apartados; MB de catálogo desde el paquete. |
| A49 Progreso descargas | Cerrado | Registro único por paquete y fuera el diálogo modal de modelos base. |
| A50 Automático/Híbrido | Cerrado | Híbrido honesto Online ahora + PRÓXIMAMENTE local; regla por app declara que manda. |
| A51 Selector apartado | Cerrado | Apartado recordado al girar. |
| A52 Personalizar apartado | Sin cambio | Ya era real, sin doble toque. |
| A53 Exportar perfil | Cerrado | Exportación pendiente guardada y aviso si se pierde. |
| A54 Compactación | Cerrado | Fuera título duplicado; densidad nombrada. |
| A55 Personalización duplicada | Cerrado | Fuera título repetido en Tema y en la página. |
| A56 Tema/color/fondo | Cerrado | Precedencia declarada; OLED ya no pisa fondo elegido; claro/oscuro declara su alcance. |
| A57 Forma/bordes | Cerrado | Icono flotante sigue la forma de Personalización; héroe del diseño. |
| A58 Barras | Cerrado | Estilo solo pantalla ancha declarado; velo superior respeta transparencia. |
| A61 Abrir Transmitir x2 | Cerrado | Un solo botón en el diálogo de latencia. |
| A62 Copia crear/restaurar | Cerrado | Historial sin `.meta`, nombre con milisegundos, sin secretos en claro, subida solo HTTPS. |
| A63 Antes de actualizar | Cerrado | Copia completa local una por versión antes de descargar, sin bloquear si falla. |
| A64 Disparadores actualización | Cerrado | Automático apagado frena reintentos; Acerca de ya no comprueba en silencio; manual y forzada intactas. |
| A65 Grupo/canal | Cerrado | Etiquetados comunidad/canal original de Taocrypt en QQ. |
| A66 Ver solución | Sin cambio | Anclas del manual en español verificadas en No. 47. |
| A67 Preset RedMagic | Cerrado | Monitorización con aviso de altavoz; fuera preset de Ajustes. |
| A68 Ruido/eco | Cerrado parcial | Etiqueta honesta del micrófono sin reducción; algoritmo intacto sin prueba de altavoz/auriculares. |

Añadido por captura de Dujani: ZIP dataset de audios (WAV) sin modelo
muestra diálogo completo en español —material de entrenamiento, no
modelo; Importar ZIP necesita .pth+.index/.onnx— con Ir a Extraer
timbre (MeanVC2 desde un audio) y Entendido, sin truncar la causa.

## Verificación

- Tests `Fase48RepetidosVisiblesTest` y suite unitaria en CI Build.
- Visual CI: diseños 1-30 y capturas `no48-pestana-0..3`, Online y Tema
  en emulador efímero de GitHub Actions, nunca el RedMagic.
- i18n: claves nuevas en los 10 JSON; `tools/i18n_check.py` sin
  desajustes de marcadores (quedan 9 claves antiguas ajenas a esta fase).

## Pendiente en el RedMagic de Dujani

1. Instalar/actualizar él mismo y confirmar novedades No. 48 una vez.
2. Cuatro pestañas: un cuerpo, atajos que aterrizan en su sección,
   Transmitir con un QR solo recibiendo y Enviar/Escanear correctos.
3. Descargar Whisper/Opus/base desde dos apartados: no duplica.
4. Traducción/Online/NUBE: frase compartida y Resultado solo propio;
   texto TTS no se pisa; velocidad sincronizada con GPT-SoVITS.
5. FreeLLMAPI: cifras una vez, híbrido PRÓXIMAMENTE local, agentes
   sin clave y con clave; probar/borrar clave de un apoyo.
6. Personalización/tema: fondo elegido no lo pisa OLED; diseños 1-30,
   Personalización y 3D sin regresión.
7. Copia antes de actualizar con una actualización real y copia
   automática; historial sin `.meta`; subida HTTPS.
8. Panel flotante: modos solo seleccionan, un Iniciar, chips a su
   apartado; preset con aviso si va por altavoz.
