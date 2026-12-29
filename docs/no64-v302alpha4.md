# No. 64 — Base oficial v3.0.2-alpha.4 integrada

es.64/vc269, versionName `2.1.4-alpha.13-es.64`. Merge de upstream
Taocrypt/MicMask `v3.0.2-alpha.4`
(`1e2ed408c5976550c7f2be9ff7aded30453ec07e`, 11 commits / 59 archivos
desde `v3.0.2-alpha.2`, incluyendo `v3.0.2-alpha.3`
`bfa78ad4a8069a477134e5d8e80d4d8c8f161ba4`) sobre la No. 63
(`e774603c`, `fase63-v302alpha2`), en la rama `fase64-v302alpha4`.

## Qué entra del original

1. Micrófono Bluetooth con grabación de llamada (fuente 7),
   v3.0.2-alpha.3, sin verificar en teléfono real por el original:
   en Android 12 o superior se fija la grabación de llamada, se
   espera el enlace Bluetooth antes de grabar (máximo unos 3 s y
   0,5 s más), la línea de estado muestra «Esperando el micrófono
   Bluetooth…» mientras los auriculares tardan 2–3 s en dar sonido,
   solo se cambia al micrófono del teléfono si en 8 s no llega ni
   un fotograma, con datos pero silencio solo se avisa, no se
   reconstruye por ceros tras haber sonido, la ocupación según
   necesidad vuelve a Bluetooth al estar listo el enlace, se
   prefiere el auricular que reproduce contenido multimedia frente
   al coche, LE Audio recibe 3 s de silencio para establecer el
   enlace, interruptor «Micrófono Bluetooth con grabación de
   llamada (fuente 7)» activado por defecto para volver a la forma
   anterior y avisos con «Usar micrófono del equipo» si lleva 8 s
   en silencio grabando la destino o si comparte grabación de
   llamada con ella.
2. Grupo de CPU de la inferencia, v3.0.2-alpha.3, sin verificar en
   teléfono real por el original: registro de grupo, núcleos
   permitidos, núcleo real, frecuencias y estado térmico al
   empezar, al abrir/cerrar micrófono la destino y cada 10 s;
   aviso «Proceso de inferencia limitado en núcleos» comparado con
   la prueba de rendimiento; hilos truncados si los núcleos
   permitidos caen a menos de la mitad; en modo ROOT, prioridad en
   primer plano top-app activada por defecto con devolución si el
   sistema lo saca, sin moverlo si ya tiene los núcleos grandes y
   con protección térmica.
3. Separación con NPU en Snapdragon, v3.0.2-alpha.4: forma por
   defecto polinomio de quinto grado en la parte de máscara +
   Sigmoid de alta precisión mediante el componente de
   configuración de grafo QNN integrado (shim de unos 10 KB) en la
   primera compilación; medición del original en Snapdragon 8
   Gen 3: SNR 31,1 dB y 101 ms por ventana frente a 29,1 dB y
   116 ms; primera compilación de unos 100 s y luego caché; si el
   shim no está disponible o la compilación con configuración
   falla o tarda demasiado, esta vez vuelve a la forma anterior
   con el motivo en el registro. Diagnóstico de precisión con las
   cuatro formas con configuración de grafo, resumen por plan con
   «sin ejecutar» y entrada de prueba manteniendo pulsado «Usar
   NPU para separar».
4. HuBERT NPU sin fusión de activación (experimental),
   v3.0.2-alpha.4: interruptor desactivado por defecto, solo
   HuBERT en NPU Snapdragon en vivo y en archivo, recompilación
   con caché separada al cambiarlo y resultado en el registro.

## Conflictos del merge y cómo se resolvieron

Trece archivos en conflicto. CHANGELOG y patrocinadores: se
conserva el fork (no entran CHANGELOG, README ni patrocinadores
del original; `sponsors/contributors.json` y `sponsors/wall.json`
siguen fuera). Versión y módulo: es.64/vc269 del fork, no la
versión del original. `en.json`: claves del fork más las 28 nuevas
del original; `es.json`: las mismas 28 traducidas al español.
QNN: el fork tiene GPU QNN (Adreno) y el original solo HTP con
shim; HuBERT, RMVPE y vocoder combinan ambos, la GPU no usa shim
HTP ni caché de contexto y el HTP usa el shim con su caché
separada por configuración. Empaquetado interno `tuneVoc`: el
selector CPU/GPU/NPU/Automático del fork ocupaba los bits 32/64,
que son AstraF0 (32) y el nuevo HuBERT sin fusión (64); pasa a
128/256 conservando los bits 0–127, con prueba unitaria, porque
con el empaquetado anterior AstraF0 se perdía al viajar al proceso
de inferencia. Interfaz: se conserva la tipografía de
Personalización del fork y entra el interruptor nuevo en el
cálculo de ajustes personalizados.

## Qué se conserva del fork

Español completo, 30 diseños, Personalización, botón OTROS único
sin apartado «Más» duplicado, samples por voz con originales,
descarga directa de GitHub sin espejos integrados, actualizador
del fork con URL pública directa y verificación de tamaño/SHA-256,
FreeLLMAPI, Online/Nube, TTS, traducción, diagnóstico por
aplicación, GPU QNN del fork, opciones de latencia, importar a
historial, exportación OGG y novedades numeradas una sola vez.

No se toma del original: su número de versión, su README, su
CHANGELOG ni sus patrocinadores. `main` y el README del fork quedan
intactos. La base integrada queda registrada en
`UpstreamNotice.INTEGRATED_BASE = "v3.0.2-alpha.4"`: el aviso del
original solo sale si publica una mayor; nunca se descarga ni se
instala la versión original.

## Pendiente de comprobación en el RedMagic

Instalar la No. 64 encima de la No. 63 sin perder ajustes ni voces;
novedades una sola vez con Aceptar; que no salga aviso de
v3.0.2-alpha.4 ni anteriores; micrófono de auriculares Bluetooth
con y sin fuente 7; aviso de núcleos limitados y, si usa ROOT, la
prioridad en primer plano; separación estándar, alta calidad y
NPU con la forma nueva y su primera compilación; HuBERT sin fusión
activado y desactivado; AstraF0 en vivo con cada modo
CPU/GPU/NPU/Automático; diseños 01–30, Personalización y samples
sin regresión; siguiente actualización del fork bajando directo
0–100 ofreciendo Instalar sin instalarse sola. Nada se instaló por
Muse y nunca se usó `emulator-5554`.
