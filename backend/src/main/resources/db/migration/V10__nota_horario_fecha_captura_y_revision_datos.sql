-- V10: soporte para horarios con matices verificados y fotos históricas, y revisión de datos del 2026-12-10.
-- Cambios aditivos: dos columnas nulables. Las versiones anteriores del backend las ignoran (ddl-auto=validate
-- solo comprueba las columnas que mapean).

-- Matiz literal publicado por el negocio (horario de verano, cita previa...). No sustituye a horario_comercio.
ALTER TABLE comercio ADD COLUMN nota_horario VARCHAR(300);

-- Fecha en que se tomó la fotografía, para no presentar como actual una imagen antigua.
ALTER TABLE imagen_comercio ADD COLUMN fecha_captura DATE;

UPDATE imagen_comercio SET fecha_captura = DATE '2002-07-11'
WHERE url = '/images/comercios/meson-elcano-plaza-mayor-2002-1280.webp' AND fecha_captura IS NULL;

-- Mesón Elcano: reseñas públicas fechadas en mayo, junio y julio de 2026 indican actividad reciente.
-- La sospecha de cierre de la fase 2 procedía de un comentario sobre otro local; se mantiene activo.
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT c.id, 'OTRO', 'https://gastroranking.es/r/meson-elcano_254581/', DATE '2026-12-10'
FROM comercio c JOIN municipio m ON m.id = c.municipio_id
WHERE m.slug = 'el-molar' AND c.slug = 'meson-elcano'
  AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = c.id AND f.url = 'https://gastroranking.es/r/meson-elcano_254581/');

-- Taller Miguel: el directorio municipal asigna el mismo teléfono (918410691) y dirección (C/ Tejera Vieja, 11)
-- a «Talleres Romero». El nombre publicado solo se apoyaba en una búsqueda de Google Maps, así que deja de
-- figurar como revisado hasta confirmarlo con el titular. No se renombra ni se borra sin evidencia.
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT c.id, 'AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'
FROM comercio c JOIN municipio m ON m.id = c.municipio_id
WHERE m.slug = 'el-molar' AND c.slug = 'taller-miguel'
  AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = c.id AND f.url = 'https://elmolar.org/municipio/directorio-de-comercios/');

UPDATE comercio SET verificado = FALSE, fecha_verificacion = NULL
WHERE slug = 'taller-miguel' AND municipio_id = (SELECT id FROM municipio WHERE slug = 'el-molar');
