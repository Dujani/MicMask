# No. 47 — Base oficial alpha.14 en el fork

Base: No. 46 `96d61e0` (es.46/vc251). Esta fase: es.47/vc252, rama `fase47-alpha14`.
El versionName del fork sigue `2.1.4-alpha.13-es.47`; la base de código queda
actualizada a la alpha.14 oficial de Taocrypt/MicMask (17 commits / 23 archivos).
No se tomó la versión, el CHANGELOG ni los patrocinadores del oficial; `main`
y el README del fork quedan intactos.

## Integrado

1. **Applio RVC .pth** (`c6fd689`): modelos de un solo hablante (`emb_g` de
   1 fila) se rellenan a las 109 del molde; la conversión baja de ~224 MB a
   ~24–32 MB de montón en la prueba JVM del oficial; vocoder MRF/RefineGAN
   avisa que solo HiFi-GAN es importable; error de memoria con el límite.
   Incluye sus 8 tests. No choca con importar ZIP del fork (otra capa);
   pendiente probar ZIP con .pth Applio dentro en el RedMagic.
2. **Capturas de comentarios** (`f4df4b2`): compresión local antes de subir
   (lado largo 2560, JPEG 92, GIF intacto; límites 8/12 MB tras comprimir).
3. **Comentarios sin relleno** (`a23b29f`, adaptado): la descripción usa la
   misma regla `LogExportCheck` de exportar registros (mínimo 20 caracteres
   válidos, sin repetir para rellenar), con los mensajes ya traducidos.
4. **Botón MeanVC2 por latencia** (`44417ed`): con voz RVC y retraso
   medido ≥ 2500 ms en «¿Latencia alta?» aparece «Probar MeanVC2», que salta
   a Extraer voz y muestra la comparación MeanVC2/RVC.
5. **No apagar pantalla al transmitir** (`e012728`+`aaefe84`): interruptor
   en Transmitir → Avanzado, justo bajo «Túnel sin cifrar», apagado por
   defecto; solo con MicMask en primer plano y transmisión activa, con el
   límite declarado en el texto.
6. **Voz consecutiva y Bluetooth** (`a3c28ef`): si el objetivo grabó en los
   últimos 10 s, la toma de llamada espera 8 s antes de retirar la inyección
   (notas de voz seguidas tipo QQ/WhatsApp); fuera de llamada, si el objetivo
   queda en el micrófono real se re-toma máximo 2 veces por apertura y avisa
   si sigue fijado. El oficial lo marca sin probar en dispositivo.
7. **Nombre visible de voz** (`46f112b`, adaptado): el aviso de cambio en
   vivo usa el nombre visible con alias, no el número vp; el de eliminar ya
   lo hacía en el fork.
8. **Frase kit MeanVC2**: texto final del oficial sobre el aviso del fork.

Textos nuevos en español y los otros 9 idiomas (16 claves); sin chino visible
en español. Sin PRÓXIMAMENTE: todo es capacidad real, falta la comprobación
en el RedMagic. No se adelantaron los repetidos de las No. 48–50.

## Pendiente en el RedMagic

Notas de voz consecutivas en WhatsApp, Bluetooth con micrófono real,
pantalla encendida transmitiendo y su consumo, .pth Applio real (suelto y
en ZIP), botón MeanVC2 con latencia alta real y diseños/Personalización
sin regresión.
