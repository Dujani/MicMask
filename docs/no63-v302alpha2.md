# No. 63 — Base oficial v3.0.2-alpha.2 integrada

es.63/vc268, versionName `2.1.4-alpha.13-es.63`. Merge de upstream
Taocrypt/MicMask `v3.0.2-alpha.2`
(`fc6c967c51836370271588d55a9535a7567156ec`, 263 commits / 877 archivos
desde alpha.17 `09f3a61`) sobre la No. 62 (`cba2d39`,
`fase62-base-oficial-alpha17`), en la rama `fase63-v302alpha2`.

## Qué entra del original

1. AstraF0: algoritmo de tono experimental solo CPU en vivo y en
   archivo (RVC/SVC), RMVPE por defecto; modelo ~4,4 MB desde el
   repositorio de modelos o importando `astraf0_fp32.onnx` verificado
   por tamaño y SHA-256, igual que FCPE. Borrar FCPE/AstraF0 solo con
   ese algoritmo elegido.
2. Archivo con tres motores: voz RVC, voz de huella MeanVC2 y modelo
   SVC so-vits-svc (G_xxx.pth + config, ONNX exportado o ZIP, varios
   hablantes, clúster/retrieval opcional), fp32/int8, segmentos largos,
   NPU opcional. El antiguo motor de frase fijo sale; sus modelos se
   limpian una sola vez al actualizar.
3. Separar voz y acompañamiento: estándar y alta calidad, NPU
   experimental opcional con vuelta a CPU si la precisión no pasa,
   mezcla con volúmenes propios, guardar mezcla/voz/acompañamiento/
   original, reutilizar separación y exportar WAV/M4A/OGG con progreso
   y cancelación.
4. Tarjeta de sonido: rack kX con pieles y mezclador flotante,
   JamesDSP, 84 efectos airwindows, consola envío/escucha con
   acompañamiento importado o capturado, reproductor con letras,
   ducking y avisos de rack sin sonido o con ruido elevado.
5. Denoise y articulación: GTCRN, DeepFilterNet3 opcional, AEC3,
   postproceso de tono, consonantes, fricativas, SOLA y contexto tras
   pausa.
6. Estabilidad: escucha que se recupera, fuente de grabación que
   retrocede, aviso de reducción de ruido del sistema no aplicada,
   sugerencia de baja latencia con juegos, WorkManager sin cierre al
   abrir, diagnósticos con causa.
7. Entrada e historial: historial de entrada sin copiar externos,
   onda buscable, caché de decodificación, resultados por tipo,
   exportación múltiple.
8. Prueba de rendimiento sin voz importada avisa y ofrece importar.

## Qué se conserva del fork

Español completo, 30 diseños, Personalización, botón OTROS único sin
apartado «Más» duplicado, samples por voz con originales, descarga
directa de GitHub sin espejos integrados, actualizador del fork con
URL pública directa y verificación de tamaño/SHA-256, FreeLLMAPI,
Online/Nube, TTS, traducción, diagnóstico por aplicación, GPU QNN del
fork, opciones de latencia, importar a historial, exportación OGG,
grupos al añadir a audio local y novedades numeradas una sola vez.

No se toma del original: su número de versión, su README, su
CHANGELOG ni sus patrocinadores. `main` y el README del fork quedan
intactos. La base integrada queda registrada en
`UpstreamNotice.INTEGRATED_BASE = "v3.0.2-alpha.2"`: el aviso del
original solo sale si publica una mayor; nunca se descarga ni se
instala la versión original.

## Pendiente de comprobación en el RedMagic

Instalar la No. 63 encima de la No. 62 sin perder ajustes ni voces;
novedades una sola vez con Aceptar; que no salga aviso de
v3.0.2-alpha.2 ni anteriores; AstraF0 en vivo y en archivo; SVC
importado; separación estándar, alta calidad y NPU; kX, JamesDSP y
airwindows; consola y acompañamiento; escucha con auriculares;
juegos; diseños 01–30 y Personalización sin regresión; siguiente
actualización del fork bajando directo 0–100 ofreciendo Instalar sin
instalarse sola. Nada se instaló por Muse y nunca se usó
`emulator-5554`.
