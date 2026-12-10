# Agenda y agentes

## Flujos de n8n

Flujos exportables de n8n que orquestan la API de ingesta (`/api/ingesta/**`) por la red interna. Se entregan con `"active": false` y no se han probado en una instancia real de n8n. Ninguno publica eventos ni envía mensajes a terceros: los candidatos quedan pendientes de revisión manual en `/admin`.

- [`n8n/ingesta-programada.json`](../n8n/ingesta-programada.json): diario 06:30; ejecuta, una a una, las fuentes que tocan según su frecuencia y deja un resumen para revisión (ámbito `EJECUTAR`).
- [`n8n/resumen-fin-de-semana.json`](../n8n/resumen-fin-de-semana.json): jueves 18:00; deja `textoSugerido` como borrador para publicar a mano (ámbito `LEER_INFORMES`).
- [`n8n/informe-calidad.json`](../n8n/informe-calidad.json): lunes 08:00; informe de calidad con email opcional al administrador, desactivado (ámbito `LEER_INFORMES`).
- [`n8n/README.md`](../n8n/README.md): importación, credenciales, variables de entorno, pruebas manuales, activación, riesgos y qué no hacen los flujos.
