-- Generado por scripts/generar-migracion-comercios.mjs desde datos/comercios-el-molar-2026-12.json. No editar a mano una vez aplicado.
-- Revisión: 2026-12-10. Criterio: Directorio municipal + segunda fuente independiente (web oficial, OpenStreetMap o reseña fechada en 2026). verificado=true solo con web oficial u OSM. Teléfonos y direcciones corregidos con la web oficial cuando difieren del directorio municipal.
-- Idempotente: no inserta slugs existentes ni duplica fuentes u horarios.

-- Hostal Azul
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Hostal Azul', 'hostal-azul', 'Hostal Azul es un hostal de El Molar, en Av. de España.', 'Av. de España, 57', '28710', '918410255',
    'https://www.hostalazul.es', NULL, 'Hostal', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'alojamiento'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'hostal-azul');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-azul'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.hostalazul.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-azul') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-azul') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Hostal Landhaus
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Hostal Landhaus', 'hostal-landhaus', 'Hostal Landhaus es un hostal de El Molar, en Av. de Madrid.', 'Av. de Madrid, 68', '28710', '681313077',
    'https://www.hostallandhaus.es', NULL, 'Hostal', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'alojamiento'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'hostal-landhaus');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-landhaus'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.hostallandhaus.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-landhaus') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'hostal-landhaus') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- La Posada de Lola
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'La Posada de Lola', 'la-posada-de-lola', 'La Posada de Lola es una casa rural de El Molar, en C/ Ramón Gabriel.', 'C/ Ramón Gabriel, 28', '28710', '918412795',
    'https://www.posadadelola.com', NULL, 'Casa rural', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'alojamiento'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'la-posada-de-lola');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-posada-de-lola'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.posadadelola.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-posada-de-lola') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-posada-de-lola') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Academy Centro de Enseñanza
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Academy Centro de Enseñanza', 'academy-centro-de-ensenanza', 'Academy Centro de Enseñanza es una academia de apoyo escolar de El Molar, en C/ Jacoba Díaz Benito. Apoyo escolar de primaria, ESO y bachillerato; clases para adultos.', 'C/ Jacoba Díaz Benito, 46', '28710', '618988001',
    'https://www.centroacademy.com/', NULL, 'Academia de apoyo escolar', 'Apoyo escolar de primaria, ESO y bachillerato; clases para adultos', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'formacion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'academy-centro-de-ensenanza');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'academy-centro-de-ensenanza'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.centroacademy.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'academy-centro-de-ensenanza') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'academy-centro-de-ensenanza') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Autoescuela El Chaparral
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Autoescuela El Chaparral', 'autoescuela-el-chaparral', 'Autoescuela El Chaparral es una autoescuela de El Molar, en Av. de España.', 'Av. de España, 30', '28710', '918410491',
    'https://autoescuelachaparral.es/', NULL, 'Autoescuela', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'formacion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'autoescuela-el-chaparral');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'autoescuela-el-chaparral'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://autoescuelachaparral.es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'autoescuela-el-chaparral') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'autoescuela-el-chaparral') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Escuela Infantil Con Tus Manitas
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Escuela Infantil Con Tus Manitas', 'escuela-infantil-con-tus-manitas', 'Escuela Infantil Con Tus Manitas es una escuela infantil de El Molar, en C/ Las Viñas.', 'C/ Las Viñas, 4', '28710', '918440198',
    'https://www.escuelainfantilcontusmanitas.com', NULL, 'Escuela infantil', NULL, 40.734623, -3.580221,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'formacion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'escuela-infantil-con-tus-manitas');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-con-tus-manitas'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497579', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-con-tus-manitas') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-con-tus-manitas') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Escuela Infantil la casita de Muriel
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Escuela Infantil la casita de Muriel', 'escuela-infantil-la-casita-de-muriel', 'Escuela Infantil la casita de Muriel es una escuela infantil de El Molar, en Av. de Madrid. Primer ciclo de 0 a 3 años, comedor con cocina propia.', 'Av. de Madrid, 23', '28710', '916288338',
    NULL, NULL, 'Escuela infantil', 'Primer ciclo de 0 a 3 años, comedor con cocina propia', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'formacion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'escuela-infantil-la-casita-de-muriel');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-la-casita-de-muriel'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.micole.net/madrid/el-molar/escuela-infantil-la-casita-de-muriel', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-la-casita-de-muriel') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-la-casita-de-muriel') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Escuela Infantil Santa Cecilia
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Escuela Infantil Santa Cecilia', 'escuela-infantil-santa-cecilia', 'Escuela Infantil Santa Cecilia es una escuela infantil de El Molar, en Av. de la Constitución.', 'Av. de la Constitución, 7', '28710', '918411182',
    'https://escuelainfantil-santacecilia.com', NULL, 'Escuela infantil', NULL, 40.737262, -3.579677,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'formacion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'escuela-infantil-santa-cecilia');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-santa-cecilia'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://escuelainfantil-santacecilia.com', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/266170646', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-santa-cecilia') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-infantil-santa-cecilia') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Cerrajería Oñoro
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Cerrajería Oñoro', 'cerrajeria-onoro', 'Cerrajería Oñoro es una cerrajería de El Molar, en C/ Fuente del Toro.', 'C/ Fuente del Toro, 21', '28710', '918410063',
    'https://www.cerrajeriaonoro.com/', NULL, 'Cerrajería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'cerrajeria-onoro');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cerrajeria-onoro'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.cerrajeriaonoro.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cerrajeria-onoro') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cerrajeria-onoro') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Los Castaños Jardinería
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Los Castaños Jardinería', 'los-castanos-jardineria', 'Los Castaños Jardinería es una empresa de jardinería de El Molar, en C/ Las Arcas.', 'C/ Las Arcas, 2', '28710', '679446417',
    'https://jardineria-loscastanos.com', NULL, 'Jardinería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'los-castanos-jardineria');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'los-castanos-jardineria'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://jardineria-loscastanos.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'los-castanos-jardineria') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'los-castanos-jardineria') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Mafer
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Mafer', 'mafer', 'Mafer es un almacén de materiales de construcción de El Molar, en C/ Regimiento Asturias.', 'C/ Regimiento Asturias, 19', '28710', '918410970',
    'https://www.mafermat.es', NULL, 'Almacén de materiales de construcción', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'mafer');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mafer'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.mafermat.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mafer') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mafer') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Pinturas Isaval
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Pinturas Isaval', 'pinturas-isaval', 'Pinturas Isaval es una tienda de pinturas de El Molar, en C/ Fuente del Toro.', 'C/ Fuente del Toro, 21, nave 2', '28710', '682450352',
    'https://www.isaval.es/tiendas/isaval-el-molar', NULL, 'Tienda de pinturas', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'pinturas-isaval');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pinturas-isaval'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.isaval.es/tiendas/isaval-el-molar', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pinturas-isaval') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pinturas-isaval') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Piscina y Spa
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Piscina y Spa', 'piscina-y-spa', 'Piscina y Spa es una empresa de piscinas y spas de El Molar, en Ctra. N-I.', 'Ctra. N-I, km 37,5', '28710', '918412000',
    'https://www.piscinayspa.com/es/', NULL, 'Piscinas y spas', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'piscina-y-spa');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'piscina-y-spa'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.piscinayspa.com/es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'piscina-y-spa') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'piscina-y-spa') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Proner Electricidad
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Proner Electricidad', 'proner-electricidad', 'Proner Electricidad es una empresa de instalaciones eléctricas de El Molar, en C/ Pilar.', 'C/ Pilar, 8', '28710', '693404192',
    'https://pronerelectricidad.com/', NULL, 'Electricista', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'proner-electricidad');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'proner-electricidad'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://pronerelectricidad.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'proner-electricidad') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'proner-electricidad') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- PVC El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'PVC El Molar', 'pvc-el-molar', 'PVC El Molar es una carpintería de PVC de El Molar, en C/ La Paloma.', 'C/ La Paloma, 10', '28710', '699072733',
    'https://pvcmolar.es', NULL, 'Carpintería de PVC', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'pvc-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pvc-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://pvcmolar.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pvc-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pvc-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- SVM Materiales
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'SVM Materiales', 'svm-materiales', 'SVM Materiales es una empresa de materiales de construcción de El Molar, en C/ La Perdiz.', 'C/ La Perdiz, 14', '28710', '918410171',
    'https://www.svmmateriales.com', NULL, 'Materiales de construcción', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'svm-materiales');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'svm-materiales'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.svmmateriales.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'svm-materiales') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'svm-materiales') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- TECVentana
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'TECVentana', 'tecventana', 'TECVentana es una empresa de ventanas y cerramientos de El Molar, en C/ Fuente del Toro.', 'C/ Fuente del Toro, 21, nave 10', '28710', '916288407',
    'https://www.tecventana.com', NULL, 'Ventanas y cerramientos', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'hogar-y-reparaciones'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'tecventana');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tecventana'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.tecventana.com', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.tecventana.com/contacto', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tecventana') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tecventana') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Atika Inversiones Inmobiliaria
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Atika Inversiones Inmobiliaria', 'atika-inversiones-inmobiliaria', 'Atika Inversiones Inmobiliaria es una inmobiliaria de El Molar, en C/ Real.', 'C/ Real, 13', '28710', '918411277',
    'https://www.atikainversiones.com', NULL, 'Inmobiliaria', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'inmobiliaria'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'atika-inversiones-inmobiliaria');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'atika-inversiones-inmobiliaria'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.atikainversiones.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'atika-inversiones-inmobiliaria') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'atika-inversiones-inmobiliaria') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Centro Clínico Veterinario Soraya Sebastián
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Centro Clínico Veterinario Soraya Sebastián', 'centro-clinico-veterinario-soraya-sebastian', 'Centro Clínico Veterinario Soraya Sebastián es una clínica veterinaria de El Molar, en C/ Almirante Martell.', 'C/ Almirante Martell, 1', '28710', '918410669',
    'https://veterinariasorayasebastian.com', NULL, 'Clínica veterinaria', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'mascotas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'centro-clinico-veterinario-soraya-sebastian');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-clinico-veterinario-soraya-sebastian'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://veterinariasorayasebastian.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-clinico-veterinario-soraya-sebastian') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-clinico-veterinario-soraya-sebastian') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Durcan-Montelúa Escuela de Adiestramiento
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Durcan-Montelúa Escuela de Adiestramiento', 'durcan-montelua-escuela-de-adiestramiento', 'Durcan-Montelúa Escuela de Adiestramiento es una escuela de adiestramiento canino de El Molar, en Camino de los Rosales.', 'Camino de los Rosales, s/n', '28710', '626890603',
    'https://www.durcanmontelua.com/', NULL, 'Adiestramiento canino', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'mascotas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'durcan-montelua-escuela-de-adiestramiento');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'durcan-montelua-escuela-de-adiestramiento'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.durcanmontelua.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'durcan-montelua-escuela-de-adiestramiento') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'durcan-montelua-escuela-de-adiestramiento') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Residencia Canina Jasmi
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Residencia Canina Jasmi', 'residencia-canina-jasmi', 'Residencia Canina Jasmi es una residencia canina de El Molar, en Camino Madrid-Burgos.', 'Camino Madrid-Burgos, 604', '28710', '636985022',
    'https://www.jasmi.es/', NULL, 'Residencia canina', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'mascotas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'residencia-canina-jasmi');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-canina-jasmi'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.jasmi.es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-canina-jasmi') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-canina-jasmi') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Cristalbox El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Cristalbox El Molar', 'cristalbox-el-molar', 'Cristalbox El Molar es un taller de lunas de automóvil de El Molar, en C/ La Paloma. Reparación y cambio de lunas.', 'C/ La Paloma, 12', '28710', '918795751',
    'https://www.cristalbox.es/', NULL, 'Lunas de automóvil', 'Reparación y cambio de lunas', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'cristalbox-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cristalbox-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.ocu.org/reclamar/lista-reclamaciones-publicas/defectuoso-cambio-de-la-luna-d/d4a0631a7044991aed', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cristalbox-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cristalbox-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Estación de Servicio Repsol A-1 km 41
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Estación de Servicio Repsol A-1 km 41', 'estacion-de-servicio-repsol-a-1-km-41', 'Estación de Servicio Repsol A-1 km 41 es una estación de servicio de El Molar, en Autovía A-1. Cafetería, tienda con pan y aparcamiento para camiones.', 'Autovía A-1, km 41', '28710', '918411733',
    'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/a-1-41/', NULL, 'Gasolinera', 'Cafetería, tienda con pan y aparcamiento para camiones', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'estacion-de-servicio-repsol-a-1-km-41');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/a-1-41/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41') AND f.url = v.url AND f.tipo_fuente = v.tipo);
INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41'), v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES (1, TIME '07:00', TIME '23:00', FALSE), (2, TIME '07:00', TIME '23:00', FALSE), (3, TIME '07:00', TIME '23:00', FALSE), (4, TIME '07:00', TIME '23:00', FALSE), (5, TIME '07:00', TIME '23:00', FALSE), (6, TIME '07:00', TIME '23:00', FALSE), (7, TIME '07:00', TIME '23:00', FALSE)) AS v(dia, apertura, cierre, cerrado)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-a-1-km-41'));

-- Estación de Servicio Repsol N-I km 40,2
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Estación de Servicio Repsol N-I km 40,2', 'estacion-de-servicio-repsol-n-i-km-40-2', 'Estación de Servicio Repsol N-I km 40,2 es una estación de servicio de El Molar, en Ctra. N-I.', 'Ctra. N-I, km 40,2', '28710', NULL,
    'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/cr-n-1-402/', NULL, 'Gasolinera', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'estacion-de-servicio-repsol-n-i-km-40-2');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.repsol.es/buscador-eess-y-puntos-de-recarga/madrid/molar-el/cr-n-1-402/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2') AND f.url = v.url AND f.tipo_fuente = v.tipo);
INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2'), v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES (1, TIME '00:00', TIME '23:59', FALSE), (2, TIME '00:00', TIME '23:59', FALSE), (3, TIME '00:00', TIME '23:59', FALSE), (4, TIME '00:00', TIME '23:59', FALSE), (5, TIME '00:00', TIME '23:59', FALSE), (6, TIME '00:00', TIME '23:59', FALSE), (7, TIME '00:00', TIME '23:59', FALSE)) AS v(dia, apertura, cierre, cerrado)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'estacion-de-servicio-repsol-n-i-km-40-2'));

-- Lázaro Martín Toyota
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Lázaro Martín Toyota', 'lazaro-martin-toyota', 'Lázaro Martín Toyota es un concesionario con taller oficial de El Molar, en Av. de España.', 'Av. de España, 70', '28710', '918412555',
    'https://lazaromartin.toyota.es/', NULL, 'Concesionario y taller oficial', NULL, 40.736932, -3.584762,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'lazaro-martin-toyota');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'lazaro-martin-toyota'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/9334510315', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'lazaro-martin-toyota') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'lazaro-martin-toyota') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Motos & Cars
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Motos & Cars', 'motos-cars', 'Motos & Cars es un taller de motos y coches de El Molar, en C/ La Perdiz.', 'C/ La Perdiz, 5', '28710', '918411345',
    'https://www.motos-cars.com', NULL, 'Taller de motos y coches', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'motos-cars');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'motos-cars'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.motos-cars.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'motos-cars') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'motos-cars') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Power Regeneration
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Power Regeneration', 'power-regeneration', 'Power Regeneration es una tienda de baterías de El Molar, en C/ Monja.', 'C/ Monja, 1', '28710', '675687088',
    'https://powerregeneration.es/', NULL, 'Baterías', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'power-regeneration');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'power-regeneration'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://powerregeneration.es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'power-regeneration') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'power-regeneration') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Talleres Fran
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Talleres Fran', 'talleres-fran', 'Talleres Fran es un taller mecánico de El Molar, en C/ Tejera Vieja.', 'C/ Tejera Vieja, 11', '28710', '918410384',
    NULL, NULL, 'Taller mecánico', NULL, 40.735884, -3.579408,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'talleres-fran');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-fran'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497581', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-fran') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-fran') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Talleres M. Sato
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Talleres M. Sato', 'talleres-m-sato', 'Talleres M. Sato es un taller mecánico de El Molar, en Av. de Madrid.', 'Av. de Madrid, 17', '28710', '918411121',
    'https://www.msato.es', NULL, 'Taller mecánico', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'motor'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'talleres-m-sato');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-m-sato'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.msato.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-m-sato') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'talleres-m-sato') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Centro Hípico La Dehesilla
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Centro Hípico La Dehesilla', 'centro-hipico-la-dehesilla', 'Centro Hípico La Dehesilla es un centro hípico de El Molar, en Camino de San Roque.', 'Camino de San Roque, 109', '28710', '629642663',
    'https://fincaladehesillamadrid.com', NULL, 'Centro hípico', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'ocio-y-actividades'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'centro-hipico-la-dehesilla');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-hipico-la-dehesilla'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://fincaladehesillamadrid.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-hipico-la-dehesilla') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-hipico-la-dehesilla') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Escuela de Vuelo en Ultraligeros
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Escuela de Vuelo en Ultraligeros', 'escuela-de-vuelo-en-ultraligeros', 'Escuela de Vuelo en Ultraligeros es una escuela de vuelo en ultraligero de El Molar, en Ctra. N-I.', 'Ctra. N-I, km 32', '28710', '608822914',
    'https://www.aterriza.org/loring-el-molar-esc/', NULL, 'Escuela de vuelo en ultraligero', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'ocio-y-actividades'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'escuela-de-vuelo-en-ultraligeros');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-de-vuelo-en-ultraligeros'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.aterriza.org/loring-el-molar-esc/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-de-vuelo-en-ultraligeros') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'escuela-de-vuelo-en-ultraligeros') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Granja Escuela Once Olivos
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Granja Escuela Once Olivos', 'granja-escuela-once-olivos', 'Granja Escuela Once Olivos es una granja escuela de El Molar, en C/ Canal-Arrevueltas.', 'C/ Canal-Arrevueltas, 11', '28710', '656448438',
    'https://www.granjaescuelaonceolivos.com', NULL, 'Granja escuela', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'ocio-y-actividades'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'granja-escuela-once-olivos');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'granja-escuela-once-olivos'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.granjaescuelaonceolivos.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'granja-escuela-once-olivos') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'granja-escuela-once-olivos') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Molar Gym
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Molar Gym', 'molar-gym', 'Molar Gym es un gimnasio de El Molar, en C/ La Paloma.', 'C/ La Paloma, 6', '28710', '615845172',
    'https://www.molargym.es', NULL, 'Gimnasio', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'ocio-y-actividades'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'molar-gym');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molar-gym'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.molargym.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molar-gym') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molar-gym') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- TRQM Rutas en Quad y Buggy Madrid
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'TRQM Rutas en Quad y Buggy Madrid', 'trqm-rutas-en-quad-y-buggy-madrid', 'TRQM Rutas en Quad y Buggy Madrid es una empresa de rutas en quad y buggy de El Molar, en Paseo Camino de Francia.', 'Paseo Camino de Francia, s/n', '28710', '669753966',
    'https://www.rutasenquadmadrid.com', NULL, 'Rutas en quad y buggy', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'ocio-y-actividades'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'trqm-rutas-en-quad-y-buggy-madrid');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'trqm-rutas-en-quad-y-buggy-madrid'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.rutasenquadmadrid.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'trqm-rutas-en-quad-y-buggy-madrid') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'trqm-rutas-en-quad-y-buggy-madrid') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Asador El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Asador El Molar', 'asador-el-molar', 'Asador El Molar es un asador de pollos de El Molar, en C/ San Roque. Pollos asados y comida casera para llevar.', 'C/ San Roque, 4A', '28710', '918411340',
    NULL, NULL, 'Asador de pollos', 'Pollos asados y comida casera para llevar', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'asador-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'asador-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/asador-el-molar_214380/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'asador-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'asador-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bar El Puerto
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bar El Puerto', 'bar-el-puerto', 'Bar El Puerto es una cervecería de El Molar, en C/ Real.', 'C/ Real, 12', '28710', '638333745',
    NULL, NULL, 'Cervecería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bar-el-puerto');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-el-puerto'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/el-puerto-cerveceria_221177/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-el-puerto') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-el-puerto') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bar Malibu
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bar Malibu', 'bar-malibu', 'Bar Malibu es un bar de El Molar, en Pl. de Pedro Gabriel.', 'Pl. de Pedro Gabriel, 1', '28710', '642769606',
    NULL, NULL, 'Bar', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bar-malibu');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-malibu'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/bar-malibu_275190/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-malibu') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bar-malibu') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bodega El Espada
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bodega El Espada', 'bodega-el-espada', 'Bodega El Espada es un restaurante en una bodega tradicional de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 7', '28710', '918411155',
    'https://www.restaurantebodegaelespada.com', NULL, 'Restaurante en bodega', NULL, 40.734853, -3.579176,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bodega-el-espada');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-espada'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.restaurantebodegaelespada.com', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497573', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-espada') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-espada') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bodega El Matador
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bodega El Matador', 'bodega-el-matador', 'Bodega El Matador es un restaurante en una bodega tradicional de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta', '28710', '918410393',
    'https://www.bodegaselmatador.com', NULL, 'Restaurante en bodega', NULL, 40.734745, -3.579165,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bodega-el-matador');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-matador'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.bodegaselmatador.com', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497584', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-matador') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-matador') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bodega El Tascón
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bodega El Tascón', 'bodega-el-tascon', 'Bodega El Tascón es una bodega restaurante de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 18', '28710', '607776004',
    NULL, NULL, 'Bodega y restaurante', NULL, 40.734444, -3.579756,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bodega-el-tascon');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-tascon'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497574', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-tascon') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-el-tascon') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Bodega La Parra
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Bodega La Parra', 'bodega-la-parra', 'Bodega La Parra es una bodega restaurante de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 72-A', '28710', '623068477',
    NULL, NULL, 'Bodega y restaurante', NULL, 40.734779, -3.578794,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'bodega-la-parra');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-la-parra'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497582', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-la-parra') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'bodega-la-parra') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Café Plaza
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Café Plaza', 'cafe-plaza', 'Café Plaza es una cafetería de El Molar, en C/ Real. Desayunos, meriendas, bollería, tartas y helados.', 'C/ Real, 4', '28710', '910699547',
    'https://cafeplaza.eatbu.com/', NULL, 'Cafetería', 'Desayunos, meriendas, bollería, tartas y helados', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'cafe-plaza');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://cafeplaza.eatbu.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza') AND f.url = v.url AND f.tipo_fuente = v.tipo);
INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza'), v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES (1, NULL::time, NULL::time, TRUE), (2, TIME '08:00', TIME '15:00', FALSE), (2, TIME '17:00', TIME '22:30', FALSE), (3, TIME '08:00', TIME '15:00', FALSE), (3, TIME '17:00', TIME '22:30', FALSE), (4, TIME '08:00', TIME '15:00', FALSE), (4, TIME '17:00', TIME '22:30', FALSE), (5, TIME '08:00', TIME '15:00', FALSE), (5, TIME '17:00', TIME '22:30', FALSE), (6, TIME '09:00', TIME '16:00', FALSE), (6, TIME '17:30', TIME '23:00', FALSE), (7, TIME '09:00', TIME '16:00', FALSE), (7, TIME '17:30', TIME '23:00', FALSE)) AS v(dia, apertura, cierre, cerrado)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'cafe-plaza'));

-- El Bodegón de Olivares
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'El Bodegón de Olivares', 'el-bodegon-de-olivares', 'El Bodegón de Olivares es un restaurante en una bodega tradicional de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 6', '28710', '918411034',
    NULL, NULL, 'Restaurante en bodega', NULL, 40.73481, -3.579386,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'el-bodegon-de-olivares');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-bodegon-de-olivares'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497580', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-bodegon-de-olivares') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-bodegon-de-olivares') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- El Patio de los Olivos
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'El Patio de los Olivos', 'el-patio-de-los-olivos', 'El Patio de los Olivos es un restaurante de El Molar, en C/ San Roque.', 'C/ San Roque, 8', '28710', '609020228',
    'https://www.elpatiodelosolivos.es', NULL, 'Restaurante', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'el-patio-de-los-olivos');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-patio-de-los-olivos'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.elpatiodelosolivos.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-patio-de-los-olivos') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'el-patio-de-los-olivos') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Finca Monteviejo
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Finca Monteviejo', 'finca-monteviejo', 'Finca Monteviejo es un restaurante con salones para celebraciones de El Molar, en Ctra. N-I.', 'Ctra. N-I, km 37', '28710', '918412099',
    'https://www.fincamonteviejo.com/', NULL, 'Restaurante y celebraciones', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'finca-monteviejo');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'finca-monteviejo'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.fincamonteviejo.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'finca-monteviejo') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'finca-monteviejo') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- La Bodega del Picoteo
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'La Bodega del Picoteo', 'la-bodega-del-picoteo', 'La Bodega del Picoteo es una bodega de tapas de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 12', '28710', '634038330',
    'https://la-bodega-del-picoteo.ueniweb.com/', NULL, 'Bodega y tapas', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'la-bodega-del-picoteo');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-bodega-del-picoteo'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://la-bodega-del-picoteo.ueniweb.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-bodega-del-picoteo') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-bodega-del-picoteo') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- La Cueva de Krusty
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'La Cueva de Krusty', 'la-cueva-de-krusty', 'La Cueva de Krusty es un restaurante en una cueva tradicional de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 58', '28710', '630060659',
    'https://la-cueva-de-krusty.eatbu.com/', NULL, 'Restaurante en cueva', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'la-cueva-de-krusty');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-de-krusty'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://la-cueva-de-krusty.eatbu.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-de-krusty') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-de-krusty') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- La Cueva del Lobo
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'La Cueva del Lobo', 'la-cueva-del-lobo', 'La Cueva del Lobo es un restaurante en una cueva tradicional de El Molar, en C/ Santa María de la Cuesta.', 'C/ Santa María de la Cuesta, 14', '28710', '918410128',
    'https://www.lacuevadelobo.com', NULL, 'Restaurante en cueva', NULL, 40.734384, -3.579902,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'la-cueva-del-lobo');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-del-lobo'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12526497569', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-del-lobo') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-cueva-del-lobo') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Las Nuevas Bruxas
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Las Nuevas Bruxas', 'las-nuevas-bruxas', 'Las Nuevas Bruxas es un asador de pollos de El Molar, en C/ Almirante Martell.', 'C/ Almirante Martell, 1', '28710', '649154396',
    NULL, NULL, 'Asador de pollos', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'las-nuevas-bruxas');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'las-nuevas-bruxas'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/las-nuevas-bruxas_169723/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'las-nuevas-bruxas') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'las-nuevas-bruxas') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Mesón la Plazuela
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Mesón la Plazuela', 'meson-la-plazuela', 'Mesón la Plazuela es un mesón de El Molar, en Pl. Paraíso. Menú del día, pinchos y terraza.', 'Pl. Paraíso, 2', '28710', NULL,
    NULL, NULL, 'Mesón', 'Menú del día, pinchos y terraza', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'meson-la-plazuela');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'meson-la-plazuela'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/meson-la-plazuela_254771/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'meson-la-plazuela') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'meson-la-plazuela') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Normandie Ondarreta
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Normandie Ondarreta', 'normandie-ondarreta', 'Normandie Ondarreta es un restaurante con salones para celebraciones de El Molar, en Ctra. N-I.', 'Ctra. N-I, km 36,4', '28710', '918410053',
    'https://ondarreta.es', NULL, 'Restaurante y celebraciones', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'normandie-ondarreta');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'normandie-ondarreta'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://ondarreta.es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'normandie-ondarreta') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'normandie-ondarreta') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Nostra Pizza
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Nostra Pizza', 'nostra-pizza', 'Nostra Pizza es una pizzería de El Molar, en C/ Real.', 'C/ Real, 5', '28710', '918410696',
    NULL, NULL, 'Pizzería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'nostra-pizza');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nostra-pizza'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/nostra-pizza-4_256659/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nostra-pizza') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nostra-pizza') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Pizzería Toscana
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Pizzería Toscana', 'pizzeria-toscana', 'Pizzería Toscana es una pizzería de El Molar, en Pl. Palacio. Pizzas y pedidos online.', 'Pl. Palacio, 7', '28710', NULL,
    'https://pizzatoscana.es/', NULL, 'Pizzería', 'Pizzas y pedidos online', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'pizzeria-toscana');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pizzeria-toscana'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://pizzatoscana.es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pizzeria-toscana') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'pizzeria-toscana') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Restaurante Las Cubas
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Restaurante Las Cubas', 'restaurante-las-cubas', 'Restaurante Las Cubas es un restaurante de El Molar, en Ctra. N-I. Menú del día y cocina castellana.', 'Ctra. N-I, km 37', '28710', '918411046',
    NULL, NULL, 'Restaurante', 'Menú del día y cocina castellana', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'restaurante-las-cubas');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'restaurante-las-cubas'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/restaurante-las-cubas_62615/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'restaurante-las-cubas') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'restaurante-las-cubas') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Sidrería Paraíso Asturies
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Sidrería Paraíso Asturies', 'sidreria-paraiso-asturies', 'Sidrería Paraíso Asturies es una sidrería de El Molar, en Pl. Paraíso. Menú del día y cocina asturiana.', 'Pl. Paraíso, 10', '28710', '918411365',
    NULL, NULL, 'Sidrería', 'Menú del día y cocina asturiana', NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'restauracion'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'sidreria-paraiso-asturies');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'sidreria-paraiso-asturies'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://gastroranking.es/r/sidreria-paraiso-asturies_134352/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'sidreria-paraiso-asturies') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'sidreria-paraiso-asturies') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Centro Psicotécnico COQ El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Centro Psicotécnico COQ El Molar', 'centro-psicotecnico-coq-el-molar', 'Centro Psicotécnico COQ El Molar es un centro de reconocimiento de conductores de El Molar, en C/ Real.', 'C/ Real, 24', '28710', '918410123',
    'https://www.certificados-medicos.com/el-molar/', NULL, 'Centro de reconocimiento de conductores', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'salud'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'centro-psicotecnico-coq-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-psicotecnico-coq-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.certificados-medicos.com/el-molar/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-psicotecnico-coq-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'centro-psicotecnico-coq-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Farmacia El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Farmacia El Molar', 'farmacia-el-molar', 'Farmacia El Molar es una farmacia de El Molar, en Av. de España.', 'Av. de España, 54', '28710', '918410322',
    'https://www.farmaciaelmolar.com/', NULL, 'Farmacia', NULL, 40.73495, -3.582932,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'salud'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'farmacia-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'farmacia-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.farmaciaelmolar.com/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/1624468439', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'farmacia-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'farmacia-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Molardent
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Molardent', 'molardent', 'Molardent es una clínica dental de El Molar, en Av. de España.', 'Av. de España, 64', '28710', '918412833',
    'https://www.molardent.eu/', NULL, 'Clínica dental', NULL, 40.736277, -3.584146,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'salud'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'molardent');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molardent'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.molardent.eu/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/12407466620', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molardent') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'molardent') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Residencia Isla de Kos
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Residencia Isla de Kos', 'residencia-isla-de-kos', 'Residencia Isla de Kos es una residencia de mayores de El Molar, en Av. de Madrid.', 'Av. de Madrid, 8', '28710', '918410812',
    'https://isladekos.com/', NULL, 'Residencia de mayores', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'salud'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'residencia-isla-de-kos');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-isla-de-kos'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://isladekos.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-isla-de-kos') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'residencia-isla-de-kos') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Coprent
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Coprent', 'coprent', 'Coprent es una empresa de alquiler de maquinaria de El Molar, en C/ Arrevueltas. Alquiler y venta de maquinaria pesada y ligera.', 'C/ Arrevueltas, 63 (A-1 km 41)', '28710', '918412307',
    'https://www.coprent.es/', NULL, 'Alquiler de maquinaria', 'Alquiler y venta de maquinaria pesada y ligera', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'servicios-profesionales'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'coprent');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'coprent'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.coprent.es/contacta-coprent.php', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'coprent') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'coprent') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- GonerStudio Creative Agency
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'GonerStudio Creative Agency', 'gonerstudio-creative-agency', 'GonerStudio Creative Agency es una agencia de marketing y diseño web de El Molar, en C/ San Roque. Webs y apps, branding, SEO y redes sociales.', 'C/ San Roque, 4', '28710', '910600511',
    'https://gonerstudio.com/', NULL, 'Agencia de marketing y diseño web', 'Webs y apps, branding, SEO y redes sociales', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'servicios-profesionales'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'gonerstudio-creative-agency');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://gonerstudio.com/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency') AND f.url = v.url AND f.tipo_fuente = v.tipo);
INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency'), v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES (1, TIME '10:00', TIME '14:00', FALSE), (1, TIME '15:00', TIME '19:00', FALSE), (2, TIME '10:00', TIME '14:00', FALSE), (2, TIME '15:00', TIME '19:00', FALSE), (3, TIME '10:00', TIME '14:00', FALSE), (3, TIME '15:00', TIME '19:00', FALSE), (4, TIME '10:00', TIME '14:00', FALSE), (4, TIME '15:00', TIME '19:00', FALSE), (5, TIME '10:00', TIME '14:00', FALSE), (5, TIME '15:00', TIME '19:00', FALSE)) AS v(dia, apertura, cierre, cerrado)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'gonerstudio-creative-agency'));

-- Mapfre El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Mapfre El Molar', 'mapfre-el-molar', 'Mapfre El Molar es una oficina de seguros de El Molar, en Pl. Mayor. Seguros de coche, moto, hogar, salud y vida.', 'Pl. Mayor, 12', '28710', '918411022',
    'https://www.mapfre.es/oficina/es_ES/el-molar/L6500/', NULL, 'Seguros', 'Seguros de coche, moto, hogar, salud y vida', NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'servicios-profesionales'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'mapfre-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mapfre-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.mapfre.es/oficina/es_ES/el-molar/L6500/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mapfre-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mapfre-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Taxis Norte
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Taxis Norte', 'taxis-norte', 'Taxis Norte es un servicio de taxi de El Molar, en C/ Peña la Pala.', 'C/ Peña la Pala, 55', '28710', '670036035',
    'https://www.taxisnorte.com/es', NULL, 'Taxi', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'servicios-profesionales'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'taxis-norte');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'taxis-norte'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.taxisnorte.com/es', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'taxis-norte') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'taxis-norte') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Viajes Zafiro Tours
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Viajes Zafiro Tours', 'viajes-zafiro-tours', 'Viajes Zafiro Tours es una agencia de viajes de El Molar, en Av. de España.', 'Av. de España, 24', '28710', '918410044',
    'https://booking.elmolar.zafirotours.es/', NULL, 'Agencia de viajes', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'servicios-profesionales'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'viajes-zafiro-tours');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'viajes-zafiro-tours'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://booking.elmolar.zafirotours.es/', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'viajes-zafiro-tours') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'viajes-zafiro-tours') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Herbolario la Vid
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Herbolario la Vid', 'herbolario-la-vid', 'Herbolario la Vid es un herbolario de El Molar, en Av. de España.', 'Av. de España, 3', '28710', '918411952',
    'https://www.herbolariolavid.com', NULL, 'Herbolario', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'tiendas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'herbolario-la-vid');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'herbolario-la-vid'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('WEB_OFICIAL', 'https://www.herbolariolavid.com', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'herbolario-la-vid') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'herbolario-la-vid') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- La Frutería
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'La Frutería', 'la-fruteria', 'La Frutería es una frutería de El Molar, en Av. de España.', 'Av. de España, 33 bis', '28710', '918440307',
    NULL, NULL, 'Frutería', NULL, 40.734643, -3.582984,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'tiendas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'la-fruteria');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-fruteria'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/13111071584', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-fruteria') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'la-fruteria') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Tinta Castiza
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Tinta Castiza', 'tinta-castiza', 'Tinta Castiza es una bodega de El Molar, en C/ Fuente del Toro. Vinos de elaboración local.', 'C/ Fuente del Toro, 20', '28710', '616763353',
    'https://tintacastiza.com', NULL, 'Bodega y vinos', 'Vinos de elaboración local', 40.738621, -3.577928,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'tiendas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'tinta-castiza');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tinta-castiza'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/14157617584', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tinta-castiza') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'tinta-castiza') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Unide Market El Molar
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Unide Market El Molar', 'unide-market-el-molar', 'Unide Market El Molar es un supermercado de El Molar, en Av. de España.', 'Av. de España, 41', '28710', '918411199',
    NULL, NULL, 'Supermercado', NULL, 40.734887, -3.583137,
    FALSE, TRUE, FALSE, TRUE, DATE '2026-12-10'
FROM municipio m JOIN categoria cat ON cat.slug = 'tiendas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'unide-market-el-molar');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.openstreetmap.org/node/1624468452', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar') AND f.url = v.url AND f.tipo_fuente = v.tipo);
INSERT INTO horario_comercio (comercio_id, dia_semana, hora_apertura, hora_cierre, cerrado)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar'), v.dia, v.apertura, v.cierre, v.cerrado FROM (VALUES (1, TIME '09:00', TIME '21:00', FALSE), (2, TIME '09:00', TIME '21:00', FALSE), (3, TIME '09:00', TIME '21:00', FALSE), (4, TIME '09:00', TIME '21:00', FALSE), (5, TIME '09:00', TIME '21:00', FALSE), (6, TIME '09:00', TIME '21:00', FALSE)) AS v(dia, apertura, cierre, cerrado)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM horario_comercio h WHERE h.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-market-el-molar'));

-- Unide Supermercado C/ Murga
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Unide Supermercado C/ Murga', 'unide-supermercado-c-murga', 'Unide Supermercado C/ Murga es un supermercado de El Molar, en C/ Murga.', 'C/ Murga, 34', '28710', '918411210',
    NULL, NULL, 'Supermercado', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'tiendas'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND x.slug = 'unide-supermercado-c-murga');
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-supermercado-c-murga'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-10'), ('OTRO', 'https://www.tiendeo.com/Tiendas/el-molar/unide-supermercados-murga/199132', DATE '2026-12-10')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-supermercado-c-murga') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'unide-supermercado-c-murga') AND f.url = v.url AND f.tipo_fuente = v.tipo);
