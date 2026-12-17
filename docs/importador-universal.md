# Importador universal honesto (fase 6)

Detección por cabecera, nunca solo por extensión: si la extensión miente,
manda la cabecera y la app lo dice. Pantalla «Importador universal» en Voz:
elige archivos, se leen solo los primeros 64 KB y se muestra formato real,
arquitectura/motor, tamaño, memoria estimada y compatibilidad antes de
importar nada. El ZIP de voz sigue siendo el flujo principal.

| Formato detectado | Cabecera | Resultado |
|---|---|---|
| ZIP de voz | `PK\x03\x04` | Se descomprime, se detecta el contenido y se importa lo compatible (límites y zip-slip de la fase 1) |
| RVC `.pth` (contenedor o legado) | ZIP PyTorch / pickle con extensión `.pth` | Conversión válida conocida (PthConvert): solo extracción de tensores con límites, **nunca se ejecuta código** |
| `.index` FAISS | `IwFl`/`IxF2`/`IxMp`… | Conversión válida conocida (IndexConvert) con límite de memoria |
| `.onnx` | protobuf ONNX | Solo entra si pasa la comprobación real de compatibilidad RVC/MeanVC2 |
| `.safetensors` | longitud u64 + JSON | Rechazado en español: sin conversión válida a RVC/MeanVC2 en el teléfono |
| `.gguf` | `GGUF` | Rechazado: modelo de lenguaje, no de voz |
| `.pt`/`.ckpt`/`.bin` pickle | `0x80` + protocolo | Rechazado: pickle ejecutable sin arquitectura de voz conocida; por seguridad no se ejecuta ni se convierte |
| Desconocido / cabecera falsa | — | Rechazado en español |

Lo incompatible no se copia, no se borra y no se modifica: el original se
preserva intacto donde estaba.

## Catálogo local

Peso real fijado en código (`UniversalImport.CATALOG`), descarga de un
toque por los flujos existentes con verificación de tamaño y SHA-256:
Piper Sharvard femenina (76.753.841 + 9.037.020 compartidos), Piper Davefx
masculina (63.221.984 + 9.037.020), Pocket español (126.033.928),
Chatterbox español calidad (828.667.325), MeanVC2 tiempo real
(73.853.418) y codificador de hablante MeanVC2 (387.106.790).

## Límites honestos

- Un `.pth` contenedor y un ZIP de voz comparten cabecera: se distinguen
  por extensión y lo valida el conversor; si no es RVC válido, se rechaza
  con el motivo del conversor.
- La memoria mostrada es una estimación declarada por formato, no una
  medición.
- Nada de esto se ha probado en el RedMagic: falta elegir un ZIP real, un
  `.pth`+`.index`, un `.gguf` y un `.safetensors` y comprobar mensajes.
