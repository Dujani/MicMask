# No. 38 — Samples originales de cualquier fuente

Toda voz descargada descarga también sus samples ORIGINALES, sin importar
la página, fuente o enlace agregado:

- **voice-models.com**: URLs de audio de la ficha (embebidas en JSON,
  masculino/femenino y tonos), descargadas y reproducidas tal cual.
- **Hugging Face**: audio del repo en la carpeta de la voz o con su nombre.
- **Enlace agregado**: repo HF, ficha voice-models, archivo directo o
  cualquier página HTTPS; se buscan su enlace de descarga y sus samples.
- **ZIP**: el audio que traiga dentro se guarda como samples originales.

Se guardan en `official-samples/<voz>/` con `origin.txt` (fuente y ficha)
y se reproducen sin convertir en «Samples originales de la fuente».
Si la fuente no expone samples se declara en la interfaz y quedan los
generados localmente (No. 36), etiquetados «Samples generados localmente».
Las voces ya instaladas se vinculan por nombre exacto; si hay varias
fichas, la persona elige cuál. Eliminar la voz borra también sus
samples originales.

Botón **Descargar de nuevo** en la fila Activar/Usar | Descargar de nuevo |
Eliminar (mismo tamaño/estilo, centrado), con estado OFICIALES n / SIN
SAMPLES ORIGINALES y progreso en la tarjeta: confirmación, borrado completo
sin residuos y descarga desde la fuente guardada; sin fuente guardada pide
vincular el enlace y no borra nada si no se resuelve. El aviso de modelos base de Samples deja solo Descargar de nuevo
(reinstala modelos base y verifica voz+samples); no hay botón Corregir.
