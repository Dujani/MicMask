package com.taocrypt.micmask.update

import android.content.Context
import com.taocrypt.micmask.BuildConfig
import com.taocrypt.micmask.I18n

/** Novedades una sola vez por versionCode, también en instalación desde cero. */
object WhatsNew {
    private const val KEY = "whats_new_seen_version_code"
    fun shouldShow(seen: Int, current: Int = BuildConfig.VERSION_CODE): Boolean = seen < current
    fun pending(ctx: Context): Boolean =
        shouldShow(ctx.getSharedPreferences(I18n.PREFS, 0).getInt(KEY, 0))
    fun accept(ctx: Context) {
        ctx.getSharedPreferences(I18n.PREFS, 0).edit()
            .putInt(KEY, BuildConfig.VERSION_CODE).apply()
    }
    fun notes(): List<String> = (if (I18n.code == "es") ES else EN).map { I18n.uppercaseUi(it) }
    private val ES = listOf(
        "Español completo en interfaz, guías, manual, sonidos y mensajes.",
        "Diseño Normal/Avanzada grafito, carmesí y verde neón.",
        "Texto con voz clonada: Piper, Pocket y Chatterbox.",
        "Clonación local con grabadora guiada, perfiles, A/B y presets.",
        "Importador universal validado con progreso real.",
        "Descargar voces y añadir fuentes, con importación automática.",
        "Extraer timbre desde audio o vídeo, con pista y mejor tramo limpio.",
        "Análisis con Whisper, CAM++, ECAPA-TDNN, WeSpeaker y pyannote; acento probable.",
        "Agregar IA localmente con compatibilidad, RAM y aviso de calor/lentitud.",
        "Traducción local con ML Kit u Opus-MT.",
        "ONLINE con Deepgram u OpenAI y claves cifradas.",
        "NUBE Casa, Rentado o Sin servidor.",
        "Descargas dentro de la aplicación, reanudables y con progreso 0–100.",
        "Avisos de actualización del proyecto original y de este fork.",
        "Icono No. 19 sin fondo ni contornos blancos.",
        "Publicación de versiones en el repositorio de este fork.",
        "Multidioma No. 20: automático según el idioma del teléfono, selector manual y README en español.",
        "Latencia No. 21: selector Automático/CPU/GPU/NPU en Rendimiento, con benchmark real p95 por modelo y fallback honesto.",
        "GPU real con QNN (libQnnGpu.so opcional, ~2 MB): vocoder, HuBERT y RMVPE; NPU QNN HTP y CPU NEON/ORT como antes.",
        "Métricas reales cada 1 s (CPU proceso/sistema, GPU/NPU si el sistema los expone, temperaturas) en Rendimiento y en Cambiar voz; lo no expuesto se muestra sin medir.",
        "Opciones de latencia extrema Automático/Manual/Apagado con ganancia, coste y estado real; protección de calidad y latencia por etapa en el panel.",
        "Temas → Diseño No. 22: 21 diseños completos con vista previa, descripción y Aplicar, guardados y aplicados a toda la aplicación.",
        "El diálogo de actualización ahora sale automáticamente en la interfaz principal al abrir, también el aviso del proyecto original.",
        "Preset con el icono de la marca detectada (RedMagic, Samsung, Xiaomi y demás) y nombre y modelo del teléfono.",
        "Icono principal más pequeño y en alta calidad: hexágono completo, mitad carmesí y mitad verde, sin fondo ni blanco.",
        "Catálogo de motores No. 23: Local por función con peso, RAM, compatibilidad, procesador y licencia; descarga uno por uno y causa honesta de lo no viable.",
        "Online No. 23: tarjetas de proveedores con API real, gratuito/cuota y precio, clave cifrada por proveedor, prueba de conexión y parada antes de pagar; Claude Sonnet/Opus/Haiku como análisis auxiliar.",
        "NUBE No. 23: módulos de servidor uno por uno con estado real de instalación, GPU, RAM y latencia medida; sin servidor se dice sin servidor.",
        "No. 24: botón Eliminar junto a Usar/Activa borra la voz definitivamente, sin residuos.",
        "No. 24: descargar voces en segundo plano, varias a la vez, con barras 0–100 sincronizadas en Descargar voces y en Voz.",
        "No. 24: los 21 diseños cambian la interfaz completa (formas, iconos, tarjetas, navegación), no solo el color.",
        "No. 24: Samples y modificaciones por voz activa, hablados y cantados en tonos −16 a +16 con calidad medida.",
        "No. 25: Apariencia → Personalización unificada con vista previa en vivo para toda la interfaz: letra, compactación, contornos y formas, colores y fondos, por apartado y perfiles.",
        "No. 25: botones sin fondo por defecto, solo contorno; fondo opcional con color y transparencia 0–100 y redondez 0–100.",
        "No. 25: una actualización subida se detecta aunque la app ya esté abierta, con diálogo automático y progreso 0–100.",
        "No. 25: Samples de la voz encima de Paquete de sonidos | Audio local; si faltan modelos base, Corregir (recomendado) o Descargar para reinstalar limpio.",
        "No. 26: todas las opciones se adaptan al diseño aplicado sin letras cortadas, desplazadas ni encimadas; márgenes seguros por forma.",
        "No. 26: toda la interfaz en mayúsculas, descripciones justificadas y títulos, botones y tonos centrados.",
        "No. 26: la descarga de modelos muestra porcentaje, MB descargados y totales, velocidad y tiempo restante, con partes en paralelo.",
        "No. 26: la vista previa de Personalización funciona de verdad: barra, interruptor y botones responden con su estado visible.",
        "No. 27: corregido el cierre al abrir de la No. 26 (regex de mayúsculas incompatible con Android); la aplicación vuelve a abrir conservando datos y ajustes.",
        "No. 28: paquete oficial de 20 diseños numerados 01 a 20 en Apariencia → Diseños, clonados de las imágenes con colores medidos de los píxeles, fondo con patrón, héroe con onda, iconos, botón principal y tipografía de cada diseño en toda la interfaz, diálogos y panel flotante.",
        "No. 28: vista previa numerada de cada diseño dibujada por código con su geometría real, sin capturas de fondo; el diseño actual se conserva intacto.",
        "No. 28: corregidas las tarjetas con varias filas encimadas (Ajustes del cambio de voz, Otro y demás): la tarjeta crece en altura con su contenido sin encimar ni recortar, en toda la interfaz y los 20 diseños.",
        "No. 28: corregida la detección automática de actualización: al abrir, cada 3 minutos y al volver a primer plano se detecta la versión nueva y sale el diálogo en la interfaz principal con Descargar y progreso 0–100, sin depender de la cuota de la API de GitHub.",
        "No. 28: descargas de modelos simultáneas en Catálogo y Recursos, varias a la vez con cola y progreso independiente de porcentaje, MB, velocidad y tiempo; en el mismo sitio que Descargar aparece Cancelar, que detiene esa descarga y elimina su parcial sin residuos.",
    )
    private val EN = listOf(
        "Complete Spanish interface, guides, manual, sounds and messages.",
        "Normal/Advanced graphite, crimson and neon-green design.",
        "Cloned-voice text with Piper, Pocket and Chatterbox.",
        "Local cloning with guided recorder, profiles, A/B and presets.",
        "Validated universal importer with real progress.",
        "Voice downloads and addable sources with automatic import.",
        "Timbre extraction from audio or video, track choice and best clean segment.",
        "Analysis with Whisper, CAM++, ECAPA-TDNN, WeSpeaker and pyannote; probable accent.",
        "Add local AI with compatibility, RAM and heat/slowdown warnings.",
        "Local translation with ML Kit or Opus-MT.",
        "ONLINE Deepgram or OpenAI with encrypted keys.",
        "CLOUD Home, Rented or No server.",
        "In-app resumable downloads with 0–100 progress.",
        "Update notices for the original project and this fork.",
        "No. 19 icon with no background or white outlines.",
        "Releases published in this fork repository.",
        "No. 20 multilingual UI: automatic phone language, manual selector and Spanish README.",
        "No. 21 latency: Automatic/CPU/GPU/NPU selector in Performance, with real per-model p95 benchmark and honest fallback.",
        "Real GPU via QNN (optional libQnnGpu.so, ~2 MB): vocoder, HuBERT and RMVPE; QNN HTP NPU and CPU NEON/ORT as before.",
        "Real 1 s metrics (process/system CPU, GPU/NPU if exposed, temperatures) in Performance and the voice-change card; unexposed values show as not measured.",
        "Extreme-latency options Automatic/Manual/Off with gain, cost and real state; quality protection and per-stage latency in the panel.",
        "Themes → Design No. 22: 21 complete designs with preview, description and Apply, saved and applied across the whole app.",
        "The update dialog now appears automatically on the main interface when opening, including the original-project notice.",
        "Preset with the detected brand icon (RedMagic, Samsung, Xiaomi and more) plus phone name and model.",
        "Smaller high-quality main icon: complete hexagon, half crimson and half green, no background or white.",
        "No. 23 engine catalog: Local by function with size, RAM, compatibility, processor and license; one-by-one downloads and honest reasons for non-viable engines.",
        "No. 23 Online: provider cards with real APIs, free tier/quota and price, encrypted key per provider, connection test and stop-before-paying; Claude Sonnet/Opus/Haiku as auxiliary analysis.",
        "No. 23 CLOUD: server modules one by one with real installed state, GPU, RAM and measured latency; no server says no server.",
        "No. 24: Delete button beside Use/Active permanently deletes the voice with no leftovers.",
        "No. 24: background voice downloads, several at once, with synced 0–100 bars in Download voices and Voice.",
        "No. 24: the 21 designs change the whole interface (shapes, icons, cards, navigation), not just color.",
        "No. 24: Samples and modifications per active voice, spoken and singing at pitches −16 to +16 with measured quality.",
        "No. 25: Appearance → unified Personalization with live preview for the whole interface: font, compaction, outlines and shapes, colors and backgrounds, per section and profiles.",
        "No. 25: buttons have no background by default, outline only; optional background color and 0–100 transparency, 0–100 roundness.",
        "No. 25: an uploaded update is detected even while the app is already open, with automatic dialog and 0–100 progress.",
        "No. 25: voice Samples above Sound pack | Local audio; if base models are missing, Repair (recommended) or Download for a clean reinstall.",
        "No. 26: every option adapts to the applied design with no cut, shifted or overlapping text; safe margins per shape.",
        "No. 26: the whole interface in uppercase, justified descriptions and centered titles, buttons and pitches.",
        "No. 26: model downloads show percent, downloaded and total MB, speed and remaining time, with parallel parts.",
        "No. 26: the Personalization preview really works: slider, switch and buttons respond with visible state.",
        "No. 27: fixed the No. 26 crash on opening (uppercase regex incompatible with Android); the app opens again keeping data and settings.",
        "No. 28: official pack of 20 numbered designs 01 to 20 in Appearance → Designs, cloned from the images with pixel-measured colors, patterned background, waveform hero, icons, main button and typography of each design across the whole interface, dialogs and floating panel.",
        "No. 28: numbered preview of each design drawn in code with its real geometry, no screenshot backgrounds; the current design stays untouched.",
        "No. 28: fixed multi-row cards overlapping (Voice change settings, Other and more): cards grow in height with their content without overlapping or clipping, across the whole interface and the 20 designs.",
        "No. 28: fixed automatic update detection: on opening, every 3 minutes and when returning to the foreground the new version is detected and the dialog appears on the main interface with Download and 0–100 progress, without depending on the GitHub API quota.",
        "No. 28: simultaneous model downloads in Catalog and Resources, several at once with a queue and independent percent, MB, speed and time progress; Cancel appears in the same place as Download, stops that download and removes its partial file with no leftovers.",
    )
}
