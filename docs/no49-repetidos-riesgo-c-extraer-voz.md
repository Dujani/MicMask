# No. 49 frente C — Repetidos de riesgo + Extraer voz desde comprimidos

Base: No. 48 (`cf0eba0`). Clon `MicMask-fase49c`, rama `fase49c`.
Commit local solamente: sin push, CI, firma ni instalación (orden del frente).
Las definiciones B de la auditoría de repetidos no están en docs: los grupos
se infirieron por duplicados reales de riesgo en el código, no por el código
menor/muerto de la No. 50 ni por repeticiones intencionales.

## Grupos B auditados y decisión

| Grupo | Qué era según el código | Decisión |
|---|---|---|
| B18 | `sha256(File)` copiado 7 veces (MeanVc2Store, QnnPack, AnalysisModels, BackupPlus, BaseModels, ModelRepo, VoicePreview) y formato hex `"%02x"` en cada verificación (descargas, caché, identidad de enlace, clave FreeLLMAPI) | Fusionado en `FileHash` (sha256 en flujo + hex minúscula); fachadas públicas conservadas delegando. |
| B12 | Cabecera WAV PCM16 mono de 44 bytes copiada en AudioIo.buildWav, MeanVc2Clip, QuickRecService, SoundBoard y OnlineEngine.wavBytes | Fusionada en `AudioIo.wavHeader(sr, dataLen)`, bytes idénticos. |
| B13 | Coseno medio por frames ×4 en validación NPU (MtkHubert, MtkRmvpe, QnnHubStatic, QnnRmvpe) decidiendo aceptación de modelos compilados | Fusionado en `Cosine.meanFramed/meanFramedRows`. No se tocan SpeakerFbank/VoiceAnalysis: vector único con guardas distintas a propósito (denominador <1e-12 frente a norma ≤0, recorte [-1,1] solo en análisis); unificar cambiaría puntuaciones cerca de cero. |
| B25 | Protobuf varint/campos en PhaseLock y QnnHubert (fields idénticos salvo respaldo y mensaje), varint con estado en MtkHubert, variante acotada en ModelCheck, `wv()` ×3 | Fusionado en `ProtoWire` (varint, varintOrNull con la guarda exacta de ModelCheck, fields con error del llamante, writeVarint). `link/MicYouWire` no: protocolo de enlace propio con búfer ensure(). |
| B39 | Guarda anti zip-slip por ruta canónica ×3 (PiperProvider lanza, BackupCodec lanza BadBackup, BackupManager salta) | Fusionada en `PathGuard.inside`, cada llamante conserva su reacción. Resto de extractores ZIP intactos: políticas distintas a propósito (ZipImport nombre base+límites, SoundBoard nombre base+safe(), PthConvert lista blanca de assets, LocalAnalysisModels nombre base .onnx). |
| B40 | Setup HTTP/descarga: 15 sitios HttpURLConnection con timeouts/UA/redirect distintos y bucles de copia con reanudación/progreso/verificación propios | **No tocado.** Los valores difieren por endpoint a propósito (descarga reanudable sin redirect frente a API con redirect, timeouts 1,5–120 s); unificar valores cambia comportamiento y unificar solo el mecanismo es código menor (No. 50), no riesgo. |

Tampoco tocados, por la misma razón: nombres de prefs `"ui"`/`"live"`
literales en 63 sitios (consistentes hoy; tocarlos es menor y choca con
otros frentes) y conversión PCM16 32767/32768 en ruta caliente (78 sitios,
semántica por motor).

## Extraer voz: ELEGIR AUDIO, VÍDEO O ARCHIVO COMPRIMIDO

- Botón único en Extraer voz; selector con audio/vídeo/ZIP/TAR/GZ/7z/RAR.
- Viables: ZIP, TAR (ustar/GNU longname/pax path), GZ y TAR.GZ con motor
  propio `ExtractArchive` puro JVM. 7z/RAR: detectados por firma y
  **PRÓXIMAMENTE en rojo con motivo** en la página y al elegirlos (la APK no
  trae decodificador 7z/RAR; no se finge soporte).
- Detección por firma, no solo extensión. Inventario al terminar de extraer:
  audios/vídeos/archivos de modelo/otros y tamaño, con veredicto modelo /
  audios / vídeos / mixto / sin voz.
- Seguridad unificada con importación de modelos: límites de `ZipImport`
  (entradas, bytes reales por entrada y total), `safeBaseName` (absoluta,
  `..`, unidad Windows = rechazo entero), escritura solo por nombre base en
  staging privado con `PathGuard.inside`, enlaces TAR nunca creados, nada
  se ejecuta ni sale del staging hasta validar completo.
- Media: mejor tramo por archivo (`UniversalAudio.bestSegment`), ranking por
  fracción con voz y voz efectiva, concatenación de los mejores hasta 20 s
  para MeanVC2; mínimo 3 s de voz efectiva o mensaje «sin voz suficiente»
  con cifras. Vídeos dentro del comprimido se decodifican por su pista de
  audio por defecto (sin elección de pista dentro del archivo).
- Modelo `.pth/.index/.onnx` suelto o dentro del comprimido (también mixto
  con media): se importa con el importador de modelos existente.
- Progreso real: % por bytes comprimidos leídos al extraer (0–50) y por
  archivos decodificados al analizar (50–90), barra determinada; sin tamaño
  conocido, indeterminada. Cancelable con el botón existente.

## Tests

- `Fase49RepetidosRiesgoCTest`: hex = `"%02x"` en los 256 bytes, vectores
  SHA-256, cabecera WAV exacta 16/48 kHz, coseno por frames/filas, varint
  ida/vuelta + acotado + campos + error del llamante, PathGuard
  (dentro/fuera/prefijo hermano/igual a base) y ausencia de copias
  (`"%02x"` solo en FileHash, un solo escritor RIFF).
- `ExtractArchiveTest`: detección por firma, **dataset sintético de 61 WAV**
  (40 con voz, 21 silencio) inventario y tramos, TAR/TAR.GZ/GZ simple,
  mixto modelo+audios, sin voz, zip-slip/tar-slip y límite total rechazados,
  progreso por bytes reales.
- Sin Java en esta máquina y sin CI autorizado en este frente: los tests no
  se ejecutaron aquí; la lógica se espejó en Python (hex, WAV, coseno,
  varint) y queda pendiente la suite en CI y la prueba en el RedMagic
  (dataset real, ZIP/TAR.GZ con vídeos, modelo mixto, 7z/RAR aviso).
- i18n: claves nuevas en los 10 JSON; es/en traducidas, el resto con texto
  en español de reserva hasta traducir.
