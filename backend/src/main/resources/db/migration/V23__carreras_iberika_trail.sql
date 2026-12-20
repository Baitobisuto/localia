-- V23: capa de carrera de las ediciones del circuito Iberika Trail ya publicadas en la agenda (datos factuales comprobados el
-- 2026-12-17 en el reglamento y el programa oficiales de cada edición; evidencia en datos/deportes/FUENTES_DEPORTIVAS.md y
-- datos/deportes/eventos-deportivos-2026-12.json). No crea eventos: solo completa los que existen con el mismo municipio,
-- título y fecha. En una base sin esas ediciones (pruebas, staging) no inserta nada. Idempotente (ON CONFLICT DO NOTHING).
-- Precio: precio_min = federado en montaña en el primer plazo; precio_max = no federado en el último plazo (+3 € y +5 €),
-- según el reglamento. Gastos de gestión aparte. La marcha solo tiene un importe publicado.
-- Estado de inscripción: DESCONOCIDO (no se ha comprobado si está abierta hoy). Horarios provisionales según el programa.

INSERT INTO serie_carrera (nombre, slug, organizador, url_oficial, fuente_url, fecha_consulta)
SELECT 'Circuito Iberika Trail', 'iberika-trail', 'Enphorma Ocio Salud y Deporte SL', 'https://www.iberikatrail.es/',
       'https://www.iberikatrail.es/', DATE '2026-12-17'
WHERE NOT EXISTS (SELECT 1 FROM serie_carrera WHERE slug = 'iberika-trail');

WITH ed(muni, titulo, fecha, nocturna, san_silvestre, nucleo, nota, reglamento, inscripcion) AS (VALUES
    ('pedrezuela', 'Iberika Trail San Silvestre Pedrezuela', DATE '2026-12-19', FALSE, TRUE, NULL, 'Horario provisional según el programa oficial.',
     'https://iberikatrail.es/info/san-silvestre-pedrezuela/reglamento-2026', 'https://iberikatrail.es/info/san-silvestre-pedrezuela/inscripcion-2026'),
    ('torrelaguna', 'Iberika Trail Torrelaguna', DATE '2027-01-31', FALSE, FALSE, NULL, 'Horario provisional según el programa oficial.',
     'https://iberikatrail.es/info/torrelaguna/reglamento-2027', 'https://iberikatrail.es/info/torrelaguna/inscripcion-2027'),
    ('guadalix-de-la-sierra', 'Iberika Trail Guadalix de la Sierra', DATE '2027-02-21', FALSE, FALSE, NULL, 'Horario provisional según el programa oficial.',
     'https://iberikatrail.es/info/guadalix-la-sierra/reglamento-2027', 'https://iberikatrail.es/info/guadalix-la-sierra/inscripcion-2027'),
    ('el-boalo', 'Iberika Trail Mataelpino', DATE '2027-03-06', FALSE, FALSE, 'mataelpino',
     'Horario provisional. El recorrido largo puntúa para la Copa de Carreras por Montaña de la FMM.',
     'https://iberikatrail.es/info/mataelpino/reglamento-2027', 'https://iberikatrail.es/info/mataelpino/inscripcion-2027'),
    ('san-agustin-del-guadalix', 'Iberika Trail San Agustín del Guadalix', DATE '2027-04-18', FALSE, FALSE, NULL,
     'Horario provisional. Máximo de 450 dorsales por distancia.',
     'https://iberikatrail.es/info/san-agustin-del-guadalix/reglamento-2027', 'https://iberikatrail.es/info/san-agustin-del-guadalix/inscripcion-2027'),
    ('lozoyuela', 'Iberika Trail Lozoyuela', DATE '2027-05-30', FALSE, FALSE, NULL, 'Horario provisional. Máximo de 400 dorsales.',
     'https://iberikatrail.es/info/lozoyuela/reglamento-2027', 'https://iberikatrail.es/info/lozoyuela/inscripcion-2027'),
    ('valdemanco', 'Iberika Trail Nocturna Valdemanco', DATE '2027-06-19', TRUE, FALSE, NULL,
     'No puntuable para el circuito. Horario provisional. Máximo de 800 dorsales.',
     'https://iberikatrail.es/info/nocturna-valdemanco/reglamento-2027', 'https://iberikatrail.es/info/nocturna-valdemanco/inscripcion-2027'),
    ('la-cabrera', 'Iberika Trail La Cabrera', DATE '2027-10-24', FALSE, FALSE, NULL, 'Horario provisional. Máximo de 800 dorsales.',
     'https://iberikatrail.es/info/la-cabrera/reglamento-2027', 'https://iberikatrail.es/info/la-cabrera/inscripcion-2027'),
    ('el-molar', 'Iberika Trail El Molar', DATE '2027-11-20', FALSE, FALSE, NULL,
     'Horario provisional. El reglamento 2027 aún no indica las distancias de los recorridos corto y largo.',
     'https://iberikatrail.es/info/-molar/reglamento-2027', 'https://iberikatrail.es/info/-molar/inscripcion-2027')
)
INSERT INTO carrera (evento_id, serie_id, nucleo_id, disciplina, nocturna, san_silvestre, fecha_confirmada, estado_inscripcion,
                     url_inscripcion, url_reglamento, nota, fuente_url, fecha_verificacion, actualizado_por)
SELECT e.id, s.id, n.id, 'TRAIL', ed.nocturna, ed.san_silvestre, TRUE, 'DESCONOCIDO', ed.inscripcion, ed.reglamento, ed.nota,
       ed.reglamento, DATE '2026-12-17', 'migracion:V23'
FROM ed
JOIN municipio m ON m.slug = ed.muni
JOIN evento e ON e.municipio_id = m.id AND e.titulo = ed.titulo AND e.fecha_inicio = ed.fecha AND e.eliminado_en IS NULL
JOIN serie_carrera s ON s.slug = 'iberika-trail'
LEFT JOIN nucleo_poblacion n ON n.municipio_id = m.id AND n.slug = ed.nucleo
ON CONFLICT (evento_id) DO NOTHING;

WITH rc(muni, titulo, fecha, nombre, orden, modalidad, distancia, desnivel, hora, pmin, pmax, nota) AS (VALUES
    ('pedrezuela', 'Iberika Trail San Silvestre Pedrezuela', DATE '2026-12-19', 'Larga 22 km', 1, 'CARRERA', 22000, 930, TIME '10:00', 32.00, 40.00, 'Mayores de edad.'),
    ('pedrezuela', 'Iberika Trail San Silvestre Pedrezuela', DATE '2026-12-19', 'Corta 9 km', 2, 'CARRERA', 9000, 330, TIME '10:50', 24.00, 32.00, 'Desde categoría cadete.'),
    ('torrelaguna', 'Iberika Trail Torrelaguna', DATE '2027-01-31', 'Larga 25 km', 1, 'CARRERA', 25000, 1258, TIME '10:20', 32.00, 40.00, 'Mayores de edad.'),
    ('torrelaguna', 'Iberika Trail Torrelaguna', DATE '2027-01-31', 'Corta 9 km', 2, 'CARRERA', 9000, 300, TIME '10:55', 24.00, 32.00, 'Desde categoría cadete.'),
    ('torrelaguna', 'Iberika Trail Torrelaguna', DATE '2027-01-31', 'Fast Trail', 3, 'CARRERA', NULL, NULL, TIME '10:45', 22.00, 30.00, 'Entre 4 y 8 km según el reglamento.'),
    ('torrelaguna', 'Iberika Trail Torrelaguna', DATE '2027-01-31', 'Marcha senderista', 4, 'MARCHA', NULL, NULL, TIME '10:46', 19.00, NULL, NULL),
    ('guadalix-de-la-sierra', 'Iberika Trail Guadalix de la Sierra', DATE '2027-02-21', 'Larga 28,2 km', 1, 'CARRERA', 28200, 889, TIME '10:15', 32.00, 40.00, 'Mayores de edad.'),
    ('guadalix-de-la-sierra', 'Iberika Trail Guadalix de la Sierra', DATE '2027-02-21', 'Corta 12,56 km', 2, 'CARRERA', 12560, 195, TIME '10:45', 24.00, 32.00, 'Desde categoría cadete.'),
    ('guadalix-de-la-sierra', 'Iberika Trail Guadalix de la Sierra', DATE '2027-02-21', 'Fast Trail', 3, 'CARRERA', NULL, NULL, TIME '10:50', 22.00, 30.00, 'Entre 4 y 8 km según el reglamento.'),
    ('guadalix-de-la-sierra', 'Iberika Trail Guadalix de la Sierra', DATE '2027-02-21', 'Marcha senderista', 4, 'MARCHA', NULL, NULL, TIME '10:55', 19.00, NULL, NULL),
    ('el-boalo', 'Iberika Trail Mataelpino', DATE '2027-03-06', 'Larga 20 km', 1, 'CARRERA', 20000, 1300, TIME '10:00', 32.00, 40.00, 'Mayores de edad. El reglamento también la cita como de 21 km.'),
    ('el-boalo', 'Iberika Trail Mataelpino', DATE '2027-03-06', 'Corta 8,5 km', 2, 'CARRERA', 8500, 280, TIME '10:30', 24.00, 32.00, 'Desde categoría cadete.'),
    ('el-boalo', 'Iberika Trail Mataelpino', DATE '2027-03-06', 'Fast Trail', 3, 'CARRERA', NULL, NULL, TIME '10:20', 22.00, 30.00, 'Entre 4 y 8 km según el reglamento.'),
    ('el-boalo', 'Iberika Trail Mataelpino', DATE '2027-03-06', 'Marcha senderista', 4, 'MARCHA', NULL, NULL, TIME '10:05', 19.00, NULL, NULL),
    ('san-agustin-del-guadalix', 'Iberika Trail San Agustín del Guadalix', DATE '2027-04-18', 'Larga 19 km', 1, 'CARRERA', 19000, 850, TIME '10:15', 32.00, 40.00, 'Mayores de edad.'),
    ('san-agustin-del-guadalix', 'Iberika Trail San Agustín del Guadalix', DATE '2027-04-18', 'Corta 11 km', 2, 'CARRERA', 11000, 400, TIME '09:45', 24.00, 32.00, 'Desde categoría cadete.'),
    ('lozoyuela', 'Iberika Trail Lozoyuela', DATE '2027-05-30', 'Larga 25 km', 1, 'CARRERA', 25000, 1100, TIME '10:00', 32.00, 40.00, 'Mayores de edad.'),
    ('lozoyuela', 'Iberika Trail Lozoyuela', DATE '2027-05-30', 'Corta 11 km', 2, 'CARRERA', 11000, 400, TIME '10:25', 24.00, 32.00, 'Desde categoría cadete.'),
    ('lozoyuela', 'Iberika Trail Lozoyuela', DATE '2027-05-30', 'Marcha senderista', 3, 'MARCHA', NULL, NULL, TIME '10:30', 19.00, NULL, NULL),
    ('valdemanco', 'Iberika Trail Nocturna Valdemanco', DATE '2027-06-19', 'Larga 16,5 km', 1, 'CARRERA', 16500, 959, TIME '21:45', 32.00, 40.00, 'Mayores de edad.'),
    ('valdemanco', 'Iberika Trail Nocturna Valdemanco', DATE '2027-06-19', 'Corta 11,4 km', 2, 'CARRERA', 11400, 569, TIME '22:10', 24.00, 32.00, 'Desde categoría cadete.'),
    ('valdemanco', 'Iberika Trail Nocturna Valdemanco', DATE '2027-06-19', 'Marcha senderista', 3, 'MARCHA', NULL, NULL, TIME '22:15', 19.00, NULL, NULL),
    ('la-cabrera', 'Iberika Trail La Cabrera', DATE '2027-10-24', 'Larga 23,5 km', 1, 'CARRERA', 23500, 1500, TIME '09:00', 32.00, 40.00, 'Mayores de edad.'),
    ('la-cabrera', 'Iberika Trail La Cabrera', DATE '2027-10-24', 'Corta 15,7 km', 2, 'CARRERA', 15700, 685, TIME '10:05', 24.00, 32.00, 'Desde categoría cadete.'),
    ('el-molar', 'Iberika Trail El Molar', DATE '2027-11-20', 'Larga', 1, 'CARRERA', NULL, NULL, TIME '10:15', 32.00, 40.00, 'Mayores de edad. Distancia aún no publicada.'),
    ('el-molar', 'Iberika Trail El Molar', DATE '2027-11-20', 'Corta', 2, 'CARRERA', NULL, NULL, TIME '10:45', 24.00, 32.00, 'Desde categoría cadete. Distancia aún no publicada.'),
    ('el-molar', 'Iberika Trail El Molar', DATE '2027-11-20', 'Fast Trail', 3, 'CARRERA', NULL, NULL, TIME '10:50', 22.00, 30.00, 'Entre 4 y 8 km según el reglamento.'),
    ('el-molar', 'Iberika Trail El Molar', DATE '2027-11-20', 'Marcha senderista', 4, 'MARCHA', NULL, NULL, TIME '10:50', NULL, NULL, 'Precio no publicado en el reglamento 2027.')
)
INSERT INTO recorrido_carrera (evento_id, nombre, orden, modalidad, distancia_m, desnivel_positivo_m, hora_salida, precio_min, precio_max, nota_precio, nota)
SELECT c.evento_id, rc.nombre, rc.orden, rc.modalidad, rc.distancia, rc.desnivel, rc.hora, rc.pmin, rc.pmax,
       CASE WHEN rc.pmin IS NULL THEN NULL
            WHEN rc.modalidad = 'MARCHA' THEN 'Importe publicado en el reglamento; más gastos de gestión.'
            ELSE 'De federado en montaña en el primer plazo a no federado en el último (+3 € y +5 €); más gastos de gestión.' END,
       rc.nota
FROM rc
JOIN municipio m ON m.slug = rc.muni
JOIN evento e ON e.municipio_id = m.id AND e.titulo = rc.titulo AND e.fecha_inicio = rc.fecha AND e.eliminado_en IS NULL
JOIN carrera c ON c.evento_id = e.id
ON CONFLICT (evento_id, nombre) DO NOTHING;
