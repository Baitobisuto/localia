# Expansión Sierra Norte: estado del trabajo (persistente)

Encargo: `PROMPT_EXPANSION_SIERRA_NORTE.md` y `PROMPT_CONTINUACION_EXPANSION.md`. Fecha de consulta: 2026-12-12.

## Hecho

- **Inventario.** 34 municipios de la comarca Sierra Norte que no estaban en la base, más 5 vecinos con agenda propia:
  Guadalix de la Sierra, Soto del Real, Manzanares el Real, Talamanca de Jarama y Valdetorres de Jarama.
  - Web oficial (P856) y coordenadas (P625) de Wikidata, a partir de su artículo de la Wikipedia en español: `wikidata-municipios.json`.
- **Sondeo automático de solo lectura** (`sondeo-fuentes-2026-12-12.json`):
  - para cada web: portada, HTTPS, robots.txt, feeds de WordPress y Joomla, API de The Events Calendar e iCal;
  - recuento de elementos, fecha del último y títulos de muestra;
  - las alertas de «spam» eran falsos positivos (atributo `slotamount` de un carrusel): ninguna web tiene spam inyectado;
  - sin respuesta: Piñuécar-Gandullas (el dominio no resuelve) y Prádena del Rincón (tiempo agotado; usa sede electrónica).
- **Código** (sin commit todavía):
  - ámbito del clasificador: los municipios nuevos salen de la lista «fuera del ámbito» y se añaden alias;
  - `MunicipioDto` con coordenadas en `/api/municipios`;
  - bloque «Planes cerca de…» en la agenda municipal;
  - n8n: ingesta a las 06:30, 12:30 y 18:30 y tope de 90 fuentes, con el modo `actualizar` de `scripts/n8n-proximolar.js`,
    que conserva las credenciales;
  - `desplegar-produccion.sh --actualizar --horario-n8n`;
  - la revisión editorial omite los eventos ya terminados.

## Estado final

Hecho: simulación, V20, paso 4 del despliegue, 74 eventos verificados, 17 fotos de pueblos y documentación.
Queda el despliegue, que ejecuta el propietario.
