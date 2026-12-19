# No. 50 frente A — formateadores/helpers menores

Base No. 49 (`6a6fbab`), rama local `fase50a`. Sin push/CI/firma ni
instalación; nunca `emulator-5554`. Sin cambio visual ni de funciones:
cada variante conserva el texto y el locale exactos de la copia que
sustituye. No se tocó la UI compartida del frente B
(SharedUi/Cloud/Online/Perf/Translate/Tts/V2App/FloatPanel) ni código
muerto amplio (frente C).

Grupos fusionados (implementaciones antes → después):

- **Bytes/velocidad 8 → 1** (`SizeFmt`): `of` ya existía; se añaden
  `ceilKbOrMb` (BeaconUi.fmtSize = BackupUi.sizeText, idénticas),
  `binary` GiB/MiB/KiB/B (ImporterPage.fmt), `mb`/`speed` con espacio
  (UpdateUi), `mbCompact`/`speedCompact` sin espacio en US
  (Updater.fmtMb/fmtSpeed) y `decimalMbOrGb` con «≈»
  (VoiceDownload.formatVoiceSize, que delega). Los nombres locales
  quedan como delegados de una línea para no tocar llamantes.
- **JSON 5 → 1** (`JsonText`): `quote` (VoiceCfg.str =
  VoiceDownloadQueue.str idénticas), `appendQuoted` con
  `escapeLineSeparators` (BackupCodec.str, U+2028/U+2029) y `escape`
  con/sin tab (VoiceAnalysis.esc / Personalization.esc).
  `OnlineEngine.jsonEscape` queda para el frente B (Online) y
  `LocalStudio.esc` no es JSON (tab/salto a espacio): no tocados. Los
  dos parsers JSON (VoiceCfg.Json, BackupCodec) no se fusionan: son
  grandes y con guardas distintas (profundidad, errores).
- **Porcentaje 3 → 1** (`Percent.of`, escala parametrizable):
  ResumableDownload.percent = Updater.percent idénticos;
  ZipImport.percent usa escala 80 y conserva su monotonía. El inline de
  la notificación de Updater (`got * 100 / total` sin recorte) no se
  tocó: recortarlo a 100 cambiaría el texto si got > total.
- **Tiempo 3 → 1** (`TimeFmt`): `mmSsPadded` (dos copias inline de
  QuickRecService) y `mSsRoundedMs` (VoiceSamplesUi.fmtTime).
  FreeLlmApi.formatUptime (Online, frente B) y los inline de
  V2App/FilePage/LiveFloatService no se tocaron.
- **Percentil 2 → 1** (`Percentile`): `nearestRank`
  (RvcReplayClock.percentile, vacío = 0) y `permilleSorted`
  (VpSuggest.percentile, lista ya ordenada). BenchResult.percentile
  vive en PerfEngine (frente B): puede delegar en
  `nearestRank(..., emptyValue = -1)` al integrar.
- **Lectura de texto 3 → 1**: las tres copias locales `rd()` de
  InjectorService pasan a un miembro privado.
- **Wrappers SHA privados 3 → 0**: AnalysisModels, ModelRepo y
  MeanVc2Store llaman directo a `FileHash.sha256`. Los wrappers
  públicos (BackupPlus, VoicePreview, QnnPack, BaseModels,
  ResumableDownload.sha256Hex) se conservan: son API con llamantes y
  tests.

Ya fusionados en la No. 49 y verificados sin duplicar de nuevo: coseno
por frames (`Cosine`; SpeakerFbank/VoiceAnalysis siguen separados a
propósito, ver su doc), cabecera WAV (`AudioIo.wavHeader`) y SHA-256
de archivo (`FileHash`).

Tests: `Fase50aFormateadoresTest` (límites de cada variante de bytes,
JSON con U+2028/U+2029 y tab sí/no, porcentaje y sus tres llamantes,
mm:ss, percentil y sus dos llamantes). En este entorno no hay
JDK/Android SDK y la fase prohíbe CI, así que la suite queda escrita
pero sin ejecutar aquí; equivalencia de porcentaje/JSON verificada por
simulación contra la lógica anterior (0 diferencias). Pendiente al
integrar: correr `testDebugUnitTest` en CI.
