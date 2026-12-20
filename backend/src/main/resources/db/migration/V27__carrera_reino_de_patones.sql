-- V27: capa de carrera de la XI Carrera de Montaña Reino de Patones (27-2-2027), solo si la revisión editorial ya ha dado de
-- alta el evento (mismo municipio, título y fecha); en otra base no hace nada. Idempotente.
-- Fuente: https://patonessemueve.es/web/carrera-de-montana-reino-de-patones/ (organizador, consultada el 2026-12-20).
-- Precios: primer plazo (hasta el 15 de enero) y segundo plazo. Pequetrail: 1 km infantil, sin precio publicado.
-- Andarines: marcha no competitiva. Sin enlace de inscripción publicado en la página.
INSERT INTO carrera (evento_id, disciplina, infantil, fecha_confirmada, estado_inscripcion, nota, fuente_url, fecha_verificacion, actualizado_por)
SELECT e.id, 'TRAIL', TRUE, TRUE, 'DESCONOCIDO', 'Límite de 300 corredores entre las dos distancias. Dorsales el mismo día desde las 8:00 (DNI).',
       'https://patonessemueve.es/web/carrera-de-montana-reino-de-patones/', DATE '2026-12-20', 'migracion:V27'
FROM evento e JOIN municipio m ON m.id = e.municipio_id
WHERE m.slug = 'patones' AND e.titulo = 'Carrera de Montaña Reino de Patones' AND e.fecha_inicio = DATE '2027-02-27'
ON CONFLICT (evento_id) DO NOTHING;

INSERT INTO recorrido_carrera (evento_id, nombre, orden, modalidad, distancia_m, desnivel_positivo_m, hora_salida, precio_min, precio_max, nota_precio, nota)
SELECT c.evento_id, r.nombre, r.orden, r.modalidad, r.distancia, r.desnivel, TIME '10:00', r.pmin, r.pmax, r.nota_precio, r.nota
FROM carrera c JOIN evento e ON e.id = c.evento_id JOIN municipio m ON m.id = e.municipio_id
CROSS JOIN (VALUES
    ('Larga', 1, 'CARRERA', 17000, 1000, 22.00, 25.00, '22 € hasta el 15 de enero; 25 € después.', 'Tiempo máximo: 4 horas, con controles en el km 5 y el 13,5.'),
    ('Corta', 2, 'CARRERA', 11500, 550, 20.00, 23.00, '20 € hasta el 15 de enero; 23 € después.', 'Tiempo máximo: 2 horas y 30 minutos.'),
    ('Andarines', 3, 'MARCHA', 9000, 365, 14.00, 15.00, '14 € hasta el 15 de enero; 15 € después.', 'Ruta no competitiva; tiempo máximo: 3 horas y 30 minutos.'),
    ('Pequetrail', 4, 'CARRERA', 1000, NULL, NULL, NULL, NULL, 'Para niños de 6 a 12 años; inscripción el mismo día, tras la salida de los adultos.')
) AS r(nombre, orden, modalidad, distancia, desnivel, pmin, pmax, nota_precio, nota)
WHERE m.slug = 'patones' AND e.titulo = 'Carrera de Montaña Reino de Patones' AND e.fecha_inicio = DATE '2027-02-27'
ON CONFLICT (evento_id, nombre) DO NOTHING;
