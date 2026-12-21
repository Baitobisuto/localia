-- Generado por scripts/generar-migracion-comercios.mjs desde datos/comercios-el-molar-belleza-2026-12.json. No editar a mano una vez aplicado.
-- Revisión: 2026-12-21. Criterio: Peluquerías, barberías y estética de El Molar. Se publica solo con dos fuentes públicas concordantes en nombre y teléfono (directorio municipal, ficha pública de Santy's, Treatwell o barberias.com). Ninguna tiene web oficial ni nodo de OpenStreetMap comprobado, así que verificado=false. Direcciones en conflicto: se toma la coincidente en dos fuentes y el conflicto queda en datos/revision-comercios/el-molar-belleza-2026-12.json. Horarios de agregadores no publicados.
-- Idempotente: no inserta negocios con slug, nombre normalizado o teléfono ya presentes en el municipio ni duplica fuentes u horarios.

-- Zebra Barber
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Zebra Barber', 'zebra-barber', 'Zebra Barber es una barbería de El Molar situada en la C/ Ramón Gabriel.', 'C/ Ramón Gabriel', '28710', '637840323',
    NULL, NULL, 'Barbería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'zebra-barber' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'zebrabarber' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '637840323'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'zebra-barber'), v.tipo, v.url, v.fecha FROM (VALUES ('OTRO', 'https://santys.es/zebra-barber/', DATE '2026-12-21'), ('OTRO', 'https://jobtoday.com/es/company/zebra-barber-Jm2QnA', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'zebra-barber') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'zebra-barber') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Peluquería de Caballeros Javier
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Peluquería de Caballeros Javier', 'peluqueria-de-caballeros-javier', 'Peluquería de Caballeros Javier es una peluquería masculina de El Molar, en la Avenida de España.', 'Av. de España, 49', '28710', '629607543',
    NULL, NULL, 'Peluquería de caballeros', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'peluqueria-de-caballeros-javier' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'peluqueriadecaballerosjavier' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '629607543'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-javier'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-21'), ('OTRO', 'https://santys.es/peluqueria-de-caballeros-javier/', DATE '2026-12-21'), ('OTRO', 'https://www.fresha.com/lp/en/bt/hair-salons/in/es-madrid/el-molar', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-javier') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-javier') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Peluquería del Norte
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Peluquería del Norte', 'peluqueria-del-norte', 'Peluquería del Norte es una peluquería de El Molar situada en la C/ Paraíso Bajo.', 'C/ Paraíso Bajo, 3', '28710', '631175317',
    NULL, NULL, 'Peluquería', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'peluqueria-del-norte' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'peluqueriadelnorte' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '631175317'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-del-norte'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-21'), ('OTRO', 'https://santys.es/peluqueria-del-norte/', DATE '2026-12-21'), ('OTRO', 'https://barberias.com/barberias/comunidad-de-madrid/el-molar/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-del-norte') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-del-norte') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Nuria Peluquería y Estética
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Nuria Peluquería y Estética', 'nuria-peluqueria-y-estetica', 'Nuria Peluquería y Estética es un salón de peluquería y estética de El Molar, en la C/ Gumersindo Ruiz.', 'C/ Gumersindo Ruiz, 14', '28710', '918410771',
    NULL, NULL, 'Peluquería y estética', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'nuria-peluqueria-y-estetica' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'nuriapeluqueriayestetica' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '918410771'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nuria-peluqueria-y-estetica'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-21'), ('OTRO', 'https://santys.es/nuria-peluqueria-y-estetica/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nuria-peluqueria-y-estetica') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'nuria-peluqueria-y-estetica') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Salón D'Patty
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Salón D''Patty', 'salon-d-patty', 'Salón D''Patty es un salón de peluquería y estética de El Molar, en la C/ Real.', 'C/ Real, 13', '28710', '675734733',
    NULL, NULL, 'Peluquería y estética', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'salon-d-patty' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'salondpatty' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '675734733'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'salon-d-patty'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-21'), ('OTRO', 'https://santys.es/salon-dpatty/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'salon-d-patty') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'salon-d-patty') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Peluquería de Caballeros El Molar 43
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Peluquería de Caballeros El Molar 43', 'peluqueria-de-caballeros-el-molar-43', 'Peluquería de Caballeros El Molar 43 es una peluquería masculina de El Molar, en la Avenida de España.', 'Av. de España, 70', '28710', '635471351',
    NULL, NULL, 'Peluquería de caballeros', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'peluqueria-de-caballeros-el-molar-43' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'peluqueriadecaballeroselmolar43' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '635471351'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-el-molar-43'), v.tipo, v.url, v.fecha FROM (VALUES ('OTRO', 'https://santys.es/peluqueria-de-caballeros-el-molar-43/', DATE '2026-12-21'), ('OTRO', 'https://barberias.com/barberias/comunidad-de-madrid/el-molar/peluqueria-de-caballeros-el-molar-43/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-el-molar-43') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'peluqueria-de-caballeros-el-molar-43') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Mayra Centeno Centro de Estética
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Mayra Centeno Centro de Estética', 'mayra-centeno-centro-de-estetica', 'Mayra Centeno Centro de Estética es un centro de estética de El Molar, en la C/ la Fuente.', 'C/ la Fuente, 7', '28710', '642854080',
    NULL, NULL, 'Centro de estética', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'mayra-centeno-centro-de-estetica' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'mayracentenocentrodeestetica' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '642854080'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mayra-centeno-centro-de-estetica'), v.tipo, v.url, v.fecha FROM (VALUES ('OTRO', 'https://santys.es/mayra-centeno-centro-de-estetica/', DATE '2026-12-21'), ('OTRO', 'https://www.treatwell.es/establecimiento/mayra-centeno-centro-de-estetica/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mayra-centeno-centro-de-estetica') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'mayra-centeno-centro-de-estetica') AND f.url = v.url AND f.tipo_fuente = v.tipo);

-- Monails Esthetic
INSERT INTO comercio (municipio_id, categoria_id, nombre, slug, descripcion, direccion, codigo_postal, telefono, web, instagram,
    subcategoria, servicios, latitud, longitud, destacado, activo, demo, verificado, fecha_verificacion)
SELECT m.id, cat.id, 'Monails Esthetic', 'monails-esthetic', 'Monails Esthetic es un salón de manicura y pedicura de El Molar, en la C/ Lobera.', 'C/ Lobera, 2', '28710', '681258761',
    NULL, NULL, 'Manicura y pedicura', NULL, NULL, NULL,
    FALSE, TRUE, FALSE, FALSE, NULL
FROM municipio m JOIN categoria cat ON cat.slug = 'belleza'
WHERE m.slug = 'el-molar' AND NOT EXISTS (SELECT 1 FROM comercio x WHERE x.municipio_id = m.id AND (x.slug = 'monails-esthetic' OR regexp_replace(translate(lower(x.nombre), 'áàäâéèëêíìïîóòöôúùüûñç', 'aaaaeeeeiiiioooouuuunc'), '[^a-z0-9]', '', 'g') = 'monailsesthetic' OR regexp_replace(coalesce(x.telefono, ''), '\D', '', 'g') = '681258761'));
INSERT INTO fuente_comercio (comercio_id, tipo_fuente, url, fecha_consulta)
SELECT (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'monails-esthetic'), v.tipo, v.url, v.fecha FROM (VALUES ('AYUNTAMIENTO', 'https://elmolar.org/municipio/directorio-de-comercios/', DATE '2026-12-21'), ('OTRO', 'https://santys.es/monails-esthetic/', DATE '2026-12-21')) AS v(tipo, url, fecha)
WHERE (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'monails-esthetic') IS NOT NULL AND NOT EXISTS (SELECT 1 FROM fuente_comercio f WHERE f.comercio_id = (SELECT co.id FROM comercio co JOIN municipio mu ON mu.id = co.municipio_id WHERE mu.slug = 'el-molar' AND co.slug = 'monails-esthetic') AND f.url = v.url AND f.tipo_fuente = v.tipo);
