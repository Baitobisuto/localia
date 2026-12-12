-- V19: fuente nueva encontrada en la revisión de cobertura del 2026-12-12 (docs/COBERTURA_AGENDA_2026-12.md): el RSS de la
-- sección «Actividades y Eventos» del Ayuntamiento de La Cabrera, que solo publica actividades (el RSS general, fuente ya
-- registrada, mezcla plenos, licitaciones y avisos). Se registra verificada y con confianza ALTA, pero con la ingesta y
-- la publicación automática desactivadas, como todas: se habilitan en el despliegue o desde el panel.
-- Idempotente: no se duplica si ya existe una fuente con el mismo feed.
INSERT INTO fuente_evento (municipio_id, nombre, tipo, grupo, url, estrategia, url_feed, frecuencia, confianza, restricciones, evidencia, verificada, fecha_revision)
SELECT (SELECT id FROM municipio WHERE slug = 'la-cabrera'), 'Actividades y eventos del Ayuntamiento de La Cabrera (RSS)', 'WEB_MUNICIPAL', 'EVENTOS',
       'https://lacabrera.es/portfolio-types/actividades-y-eventos/', 'RSS', 'https://www.lacabrera.es/portfolio-types/actividades-y-eventos/feed/',
       'SEMANAL', 'ALTA', 'Aviso legal en https://lacabrera.es/aviso-legal (contenido no revisado). El feed solo trae el título: los datos están en la ficha de cada actividad (mismo dominio).',
       'RSS 2.0 válido comprobado el 2026-12-12 con 10 actividades (concierto de Navidad del 19 de diciembre, Mercabrera del 20, exposición del 26 y 27, proyección del 2 de enero, cabalgata del 5 de enero); cada ficha indica fecha, hora y lugar.',
       TRUE, DATE '2026-12-12'
WHERE EXISTS (SELECT 1 FROM municipio WHERE slug = 'la-cabrera')
  AND NOT EXISTS (SELECT 1 FROM fuente_evento WHERE url_feed = 'https://www.lacabrera.es/portfolio-types/actividades-y-eventos/feed/');
