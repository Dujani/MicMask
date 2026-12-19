# No. 45 — Panel de control FreeLLMAPI en MicMask

Panel dentro de Online → FREELLMAPI adaptado a MicMask (puerto interno 3217):
estado ACTIVO/DETENIDO/INICIANDO/ERROR, CPU del proceso y RAM reales,
dirección interna informativa, tiempo activo, peticiones reales al motor
(no tokens), datos de catálogo, red por ping local, tipo de servidor
persistido (online / Android PRÓXIMAMENTE sin IA local conectada / híbrido
Solo Online) y Familia Endpoints.

Catálogo del repositorio/motor (proveedores/endpoints/modelos listados) no
son agentes utilizables: sin clave compatible guardada en Online de MicMask
no dan tokens ni chat; nunca claves ajenas ni conexión directa al repo que
dé agentes sin clave. Proveedores utilizables solo con claves propias.

Corrección keyless: al activar se auto-registran con el sentinel interno
`no-key` los proveedores sin clave del motor embebido (Kilo, Pollinations,
LLM7, OVH, AI Horde), con modelos gratuitos utilizables y relevo automático
al agotar/limitar; se suman los agentes de claves guardadas en Online. El
panel distingue catálogo, sin clave utilizables y con clave, y muestra
último proveedor/modelo/latencia/tokens si la API los reporta.
