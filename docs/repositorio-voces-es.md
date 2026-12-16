# Repositorio de voces en español para MicMask

Guía para publicar tu propio repositorio de voces y añadirlo en MicMask
(**Ajustes → Repositorio de modelos → Añadir repositorio**). Sirve cualquier
sitio que sirva archivos por HTTPS: un repositorio de GitHub, Hugging Face,
ModelScope, CNB o tu propio servidor.

> Publica solo voces que hayas creado tú o para las que tengas permiso de
> distribución. Este fork no incluye ni distribuye modelos de voz de terceros.

## Estructura

En la raíz del repositorio va un único archivo `models.json` con el catálogo.
Los archivos de cada voz pueden ir en subcarpetas; las URLs pueden ser
relativas a la carpeta del `models.json` o absolutas.

Ejemplo completo y válido en
[`docs/ejemplo-repositorio-voces/models.json`](ejemplo-repositorio-voces/models.json).

## Formato de `models.json`

```json
{
  "version": 1,
  "models": [
    {
      "id": "mi-voz",
      "name": "Mi voz",
      "author": "Tu nombre",
      "desc": "Voz natural en español, grabada y entrenada por mí.",
      "license": "Uso personal",
      "gender": "female",
      "language": "es",
      "country": "MX",
      "type": "natural",
      "files": [
        {
          "name": "mi-voz_stream_b50_qdq.onnx",
          "url": "mi-voz/mi-voz_stream_b50_qdq.onnx",
          "sha256": "PON_AQUI_EL_SHA256_DEL_ARCHIVO",
          "size": 41800000
        }
      ]
    }
  ]
}
```

Campos de cada voz:

| Campo | Obligatorio | Qué es |
|---|---|---|
| `id` | sí | Identificador único, sin espacios (p. ej. `mi-voz`). |
| `name` | no | Nombre visible. Si falta, se usa el `id`. |
| `author` | no | Autor o procedencia de la voz. |
| `desc` | no | Descripción breve; se puede buscar por este texto. |
| `license` | no | Licencia o condiciones de uso de la voz. |
| `gender` | no | `male`, `female` o `anime`; cualquier otro valor cae en «Otros». |
| `language` | no | Idioma: `es`, `es-MX`, `en`… Activa el filtro por idioma en la app. |
| `country` | no | País: `MX`, `ES`, `AR`… Se puede buscar por este texto. |
| `type` | no | Tipo libre: `natural`, `grave`, `aguda`… Se puede buscar por este texto. |
| `files` | sí | Archivos del modelo (ver abajo). Sin `files` la voz no se puede descargar. |

Campos de cada archivo:

| Campo | Obligatorio | Qué es |
|---|---|---|
| `name` | sí | Nombre del archivo tal como lo espera MicMask, p. ej. `<id>_stream_b50_qdq.onnx` (estándar) o `<id>_stream_qdq.onnx` (ahorro). |
| `url` | sí | Ruta relativa al `models.json` o URL absoluta HTTPS. |
| `sha256` | recomendado | SHA-256 del archivo; la app lo verifica al descargar. |
| `size` | recomendado | Tamaño en bytes; se usa para el progreso y la integridad. |
| `parts` | no | Lista de URLs de trozos que se concatenan en orden (archivos muy grandes). `sha256`/`size` son del archivo ya unido. |

Secciones opcionales del catálogo, además de `models`: `base` (modelos base
compartidos HuBERT/RMVPE), `pitch` (modelo FCPE), `sounds` (paquetes de
sonidos), `tts` y `file`. Si tu repositorio es solo de voces, no las necesitas:
la app descarga los modelos base del repositorio oficial.

## Cómo obtener los archivos de una voz

- Si ya usas la voz en MicMask, expórtala desde la app: genera un ZIP con el
  modelo en formato MicMask (`.onnx` de flujo). Descomprime ese ZIP y sube el
  `.onnx` a tu repositorio.
- Si tienes un modelo RVC clásico (`.pth` + `.index`), impórtalo primero en
  MicMask (acepta el ZIP con ambos archivos) y luego expórtalo como arriba.
- Calcula el `sha256` y el `size` de cada archivo antes de publicar, por
  ejemplo con `sha256sum archivo.onnx` y `stat -c%s archivo.onnx`.

## Añadirlo en la app

En MicMask: **Ajustes → Repositorio de modelos → Añadir repositorio** y pega
la dirección del repositorio (p. ej. `https://github.com/tu-usuario/tu-repo`
o directamente la URL del `models.json`). La app comprueba el catálogo al
añadirlo y avisa si falta `sha256`, `size` o `files`.

También puedes compartirlo con el texto que genera la propia app
(«Repositorio de voces de MicMask: nombre» + dirección); al pegarlo en otro
teléfono, la app lo detecta desde el portapapeles.
