# Traducción bidireccional local (fase 7)

Pantalla «Traducción local» en Voz: graba o escribe una frase, se reconoce,
se traduce con el motor elegido y se lee con la voz clonada (escuchar,
exportar WAV/M4A/OGG y enviar al micrófono con Shizuku, reutilizando el
flujo texto→voz clonada). **Por frases**: cada una tarda unos segundos según
el teléfono y el tiempo medido se muestra; no se promete tiempo real.

## Dos motores seleccionables

El usuario elige en la pantalla y la elección se guarda:

| Motor | Idiomas | Peso | Detección | Dependencia |
|---|---|---|---|---|
| **ML Kit** (Google) | 59 (la app ofrece es/en/pt/fr/de/it/ja/zh) | ~30 MB por idioma | Automática (Language ID + Whisper) | Paquetes descargados de Google de un toque; offline después. ML Kit no da porcentaje de descarga y la app no inventa uno |
| **Opus-MT abierto** (Helsinki-NLP) | Solo español ⇄ inglés | 119.375.228 bytes por dirección | Whisper al grabar; heurística es/en al escribir | Sin Google. ONNX int8 de Xenova en revisión fijada, SHA-256 verificado por archivo |

Opus-MT con otro par de idiomas se rechaza en español explicando que para
otros idiomas está ML Kit; no hay botones decorativos.

## Reconocimiento de voz

Whisper base multilingüe int8 vía sherpa-onnx (mismo AAR de la fase A),
descargable de un toque: 160.609.290 bytes en total
(`base-encoder.int8.onnx` 29.120.534 + `base-decoder.int8.onnx` 130.672.026
+ `base-tokens.txt` 816.730), desde la revisión fijada
`bb53ee204431c90d314c1cc08d28d23e5b7927cc` de
`csukuangfj/sherpa-onnx-whisper-base`, con tamaño y SHA-256 fijados y
verificados antes de usar. Con origen «Automático» Whisper detecta el idioma
y la app muestra el detectado.

## Opus-MT: archivos fijados

Por dirección: `encoder_model_quantized.onnx` 52.899.742 bytes +
`decoder_model_merged_quantized.onnx` 60.212.804 bytes + `tokenizer.json`
6.262.682 bytes = 119.375.228 bytes. Revisiones fijadas:
`Xenova/opus-mt-es-en` `eadfd7c658a9d8929ac3b8e996b68a68e2c7d480` y
`Xenova/opus-mt-en-es` `4b002a4c7edd54a7ced58877258b87f7efd3f892`.
Inferencia ONNX Runtime con decodificador fusionado y KV-cache, greedy,
tokenizador unigram SentencePiece propio desde `tokenizer.json`.
Modelo OPUS-MT de la Universidad de Helsinki (Apache-2.0 / CC BY 4.0 según
la ficha); conversión ONNX de Xenova.

## Límites honestos

- La lectura usa la voz base elegida en «Texto a voz clonada»: Piper es
  español; para leer en inglés hay que elegir ahí una voz del sistema en
  inglés. La conversión a la voz clonada es la existente (RVC/MeanVC2).
- Whisper base es un modelo pequeño: en ruido o frases largas puede fallar;
  la app muestra lo escuchado para que se vea el error.
- Nada de esto se ha probado aún en el RedMagic: pendiente comprobar la
  misma frase con ambos motores, tiempos por frase, memoria y batería.
- Los paquetes no van en la APK ni en el repositorio; se descargan solo al
  tocar el botón. Con servicios externos bloqueados no se descarga nada
  hasta que el usuario lo pide en esta pantalla.
