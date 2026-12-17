# Descargar voces (fase 14, es.14)

En **Voz**, el antiguo buscador local se sustituye por el botón ancho
**«Descargar voces»** (mismo formato que «Importar ZIP»). Abre una página con
lista larga desplazable, buscador propio y, por cada voz, fuente, tamaño y
formato cuando la fuente los publica. Los filtros locales
(Todos/Español/Masculina/Femenina) siguen en la biblioteca.

## Fuentes

1. **Hugging Face `juuxn/RVCModels`**, revisión fijada
   `73fd415cf21948da431916ea3286551ae9450345`. Se usa la API estándar de
   árbol recursivo y URLs `resolve` con esa revisión. Cada `.zip` es una voz;
   cada `.pth` se empareja con el `.index` de su misma carpeta. El tamaño y el
   SHA-256 LFS se toman de la API cuando vienen y se verifican tras descargar.
   **Honestidad:** la verificación en vivo de esta fuente durante el desarrollo
   devolvió **HTTP 429** (límite de peticiones) y no se repitió la petición;
   el cliente sigue la API documentada pero **no está verificado contra el
   repositorio real**. Si HF limita o responde otra cosa, la página muestra el
   error de esa fuente y voice-models.com sigue funcionando.
2. **voice-models.com**, sin API oficial: se parsea el HTML público. Sin
   búsqueda se lee la portada (recientes); buscando se usa
   `v2.voice-models.com/?search=…` (verificado en vivo el 2026-12-16: la raíz
   con `?search=` devolvió vacío y v2 sí lista nombre/tamaño/enlace; la ficha
   de un modelo trae «Download model» hacia el archivo). **El parseo HTML puede
   romperse** si el sitio cambia su diseño; en ese caso la lista saldrá vacía o
   con error de esa fuente, sin inventar voces.

## Flujo

- Nada se descarga al abrir la página ni al buscar: solo se listan metadatos.
- Al tocar una voz aparece el aviso de **voces de terceros**: MicMask no las
  incluye ni las redistribuye en su repositorio; se descargan directamente de
  la fuente al teléfono y solo deben descargarse con permiso o derecho a usar
  esa voz. Botones **Descargar / Cancelar**.
- La descarga empieza solo tras aceptar, con **progreso real por bytes**
  (porcentaje si el total se conoce; MB bajados si no).
- Se verifica el **tamaño exacto y el SHA-256 cuando la fuente los publica**
  (Hugging Face). El tamaño de voice-models.com es el publicado en MB, así que
  se muestra como aproximado («≈») y no se usa como verificación exacta.
- Google Drive se convierte a descarga directa (`uc?export=download`), con
  reintento si Drive devuelve su página de confirmación. **MEGA no se puede
  descargar directamente**: se muestra un error honesto en español con opción
  de abrir la ficha y luego importar con «Importar ZIP». Si la fuente devuelve
  una página HTML en vez del archivo, también se dice y no se importa nada.
- Al completar, la voz se **importa automáticamente** con el flujo validado de
  importación (ZIP o `.pth`+`.index`) y, si aparece como voz nueva, **queda
  activa**.

## Pendiente de comprobación en el RedMagic

- Que la lista de Hugging Face carga (sin 429) y una voz ZIP y una
  PTH+INDEX descargan, verifican e importan.
- Que la portada y el buscador de voice-models.com listan voces reales y una
  ficha con enlace HF y otra con Drive descargan e importan.
- Que una voz solo-MEGA muestra el error y «Abrir ficha» funciona.
- Que la voz nueva queda activa y suena en cambio de voz.
