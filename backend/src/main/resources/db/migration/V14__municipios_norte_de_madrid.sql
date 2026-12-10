-- V14: municipios iniciales de la expansión regional (fase 4). Generado a partir de datos/municipios-norte-2026-12.json.
-- Solo datos comprobados el 2026-12-10: nombre, web municipal abierta y verificada y coordenadas del centro urbano según la
-- fuente indicada. La web de El Vellón no pudo verificarse (certificado de otro dominio) y queda a NULL.
-- Los municipios nuevos se crean INACTIVOS: el propietario los activa desde el panel cuando tengan contenido útil.
-- Idempotente y sin sobrescribir: El Molar solo recibe los campos que aún estén vacíos.

INSERT INTO municipio (nombre, slug, activo, web_oficial, latitud, longitud, fuente_datos_url, fecha_consulta_datos, orden)
SELECT v.nombre, v.slug, FALSE, v.web, v.lat, v.lon, v.fuente, DATE '2026-12-10', v.orden
FROM (VALUES
    ('El Molar', 'el-molar', 'https://elmolar.org/', 40.735, -3.581389, 'https://es.wikipedia.org/wiki/El_Molar_(Madrid)', 0),
    ('Pedrezuela', 'pedrezuela', 'https://pedrezuela.info/', 40.743889, -3.600833, 'https://es.wikipedia.org/wiki/Pedrezuela', 1),
    ('San Agustín del Guadalix', 'san-agustin-del-guadalix', 'https://sanagustindelguadalix.net/', 40.678056, -3.615, 'https://es.wikipedia.org/wiki/San_Agust%C3%ADn_del_Guadalix', 2),
    ('El Vellón', 'el-vellon', NULL, 40.766111, -3.581944, 'https://es.wikipedia.org/wiki/El_Vell%C3%B3n', 3),
    ('Venturada', 'venturada', 'https://venturada.org/', 40.798889, -3.621667, 'https://es.wikipedia.org/wiki/Venturada', 4),
    ('Torrelaguna', 'torrelaguna', 'https://torrelaguna.es/', 40.826111, -3.538889, 'https://es.wikipedia.org/wiki/Torrelaguna', 5),
    ('La Cabrera', 'la-cabrera', 'https://www.lacabrera.es/', 40.863889, -3.613333, 'https://es.wikipedia.org/wiki/La_Cabrera_(Madrid)', 6),
    ('Bustarviejo', 'bustarviejo', 'https://www.ayuntamientodebustarviejo.org/', 40.858889, -3.71, 'https://es.wikipedia.org/wiki/Bustarviejo', 7),
    ('Miraflores de la Sierra', 'miraflores-de-la-sierra', 'https://www.mirafloresdelasierra.es/', 40.811389, -3.768611, 'https://es.wikipedia.org/wiki/Miraflores_de_la_Sierra', 8),
    ('Lozoyuela-Navas-Sieteiglesias', 'lozoyuela', 'https://www.lozoyuela.com/', 40.928611, -3.620556, 'https://es.wikipedia.org/wiki/Lozoyuela-Navas-Sieteiglesias', 9),
    ('Buitrago del Lozoya', 'buitrago-del-lozoya', 'https://www.buitrago.org/', 40.991944, -3.638889, 'https://es.wikipedia.org/wiki/Buitrago_del_Lozoya', 10),
    ('Rascafría', 'rascafria', 'https://www.rascafria.org/', 40.904722, -3.879444, 'https://es.wikipedia.org/wiki/Rascafr%C3%ADa', 11)
) AS v(nombre, slug, web, lat, lon, fuente, orden)
WHERE NOT EXISTS (SELECT 1 FROM municipio x WHERE x.slug = v.slug);

UPDATE municipio SET
    web_oficial = COALESCE(web_oficial, 'https://elmolar.org/'),
    latitud = 40.735,
    longitud = -3.581389,
    fuente_datos_url = COALESCE(fuente_datos_url, 'https://es.wikipedia.org/wiki/El_Molar_(Madrid)'),
    fecha_consulta_datos = COALESCE(fecha_consulta_datos, DATE '2026-12-10')
WHERE slug = 'el-molar' AND latitud IS NULL AND longitud IS NULL;
