# No. 37 — Personalización de colores

Causa: los colores resueltos de Personalización no incluían fondo negro puro
ni Monet (el fondo y los componentes leían otra resolución), el fondo de
botones elegido quedaba invisible por transparencia 100 por defecto, y un
color general no llegaba a apartados con configuración propia.

Corrección: una sola resolución `PersColors` (diseño → Monet en campos
heredados → color personalizado → negro puro OLED en fondo) compartida por
toda la interfaz vía CompositionLocal; color general propagado a apartados
propios; HEREDAR DISEÑO (-1) también propagado y separado arriba de los
colores; botón final del mismo tamaño con selector libre HSV/RGB/HEX por
apartado; elegir fondo de botones lo hace visible y heredar lo apaga;
ESTE TELÉFONO ENVÍA/RECIBE centrados (icono, título y descripción).
