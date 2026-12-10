-- Horario publicado en la web oficial de BM Supermercados, consultada el 2026-12-10:
-- https://www.bmsupermercados.es/tienda-14290.htm -> "09:00 - 22:00" de lunes a domingo.
-- El horario de DIA no se añade: su web oficial no pudo consultarse (HTTP 403) y no se inventa.
-- Solo inserta si la ficha existe y aún no tiene horarios; no modifica V3 ni V5.

INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT c.id, d.dia, TIME '09:00', TIME '22:00', FALSE
FROM comercio c
JOIN municipio m ON m.id = c.municipio_id
CROSS JOIN generate_series(1, 7) AS d(dia)
WHERE m.slug = 'el-molar'
  AND c.slug = 'bm-urban-el-molar'
  AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = c.id);

-- Registra la nueva revisión de la fuente oficial y de los datos básicos.
UPDATE fuente_comercio f
SET fecha_consulta = DATE '2026-12-10'
FROM comercio c
JOIN municipio m ON m.id = c.municipio_id
WHERE f.comercio_id = c.id
  AND m.slug = 'el-molar'
  AND c.slug = 'bm-urban-el-molar'
  AND f.tipo_fuente = 'WEB_OFICIAL'
  AND f.url = 'https://www.bmsupermercados.es/tienda-14290.htm';

UPDATE comercio c
SET fecha_verificacion = DATE '2026-12-10'
FROM municipio m
WHERE m.id = c.municipio_id
  AND m.slug = 'el-molar'
  AND c.slug = 'bm-urban-el-molar'
  AND c.verificado = TRUE;
