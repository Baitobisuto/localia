-- V30: capa de carrera de las carreras verificadas el 2026-12-20 en la web o el reglamento oficial de cada organizador
-- (datos/deportes/eventos-deportivos-2026-12.json, con la cita de cada dato en «evidencia»). Solo se completa si la revisión
-- editorial ya ha dado de alta el evento (mismo municipio, título y fecha); en otra base no hace nada. Idempotente.
-- Solo datos publicados: sin hora, precio o distancia publicados, NULL. Distancias de maratón (42.195 m) y medio maratón
-- (21.097 m) por definición reglamentaria. Disciplina ASFALTO solo en pruebas urbanas por calles; NULL si no consta.
-- La San Silvestre Gijón no tiene capa: su web muestra horarios y recorridos de 2025 (solo se publica la fecha de 2026).
-- El calendario de la Federación de Atletismo de Madrid solo se usa como referencia (robots: use=reference): cada dato
-- procede del organizador o del reglamento oficial que enlaza.
INSERT INTO carrera (evento_id, disciplina, solidaria, infantil, san_silvestre, fecha_confirmada, estado_inscripcion, inscripcion_abre,
                     inscripcion_cierra, inscripcion_cierra_hora, url_inscripcion, url_reglamento, nota, fuente_url, fecha_verificacion, actualizado_por)
SELECT e.id, v.disciplina, v.solidaria, v.infantil, v.san_silvestre, TRUE, v.estado, v.abre::date, v.cierra::date, v.cierra_hora::time,
       v.url_inscripcion, v.url_reglamento, v.nota, v.fuente_url, DATE '2026-12-20', 'migracion:V30'
FROM (VALUES
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'ASFALTO', TRUE, TRUE, TRUE, 'ABIERTA', '2026-12-09', '2026-12-20', NULL,
     'https://www.mostolesatletismo.com/', 'https://www.atletismomadrid.com/images/stories/ficheros/eventos/reglamentos/san_silvestre_mostoles2026.pdf',
     'Circuito urbano con salida y meta junto al Ayuntamiento. El kilo de alimentos de la inscripción va al Banco de Alimentos. Absoluta: 1.500 plazas.',
     'https://www.atletismomadrid.com/images/stories/ficheros/eventos/reglamentos/san_silvestre_mostoles2026.pdf'),
    ('madrid', 'San Silvestre Vallecana Popular', '2026-12-31', 'ASFALTO', FALSE, FALSE, TRUE, 'ABIERTA', NULL, '2026-12-23', '23:00', NULL,
     'https://www.sansilvestrevallecana.com/reglamento_popular.php',
     'Recorrido homologado de 10 km sobre asfalto, de Concha Espina a Vallecas. Límite de 42.000 participantes; salida en oleadas.',
     'https://www.sansilvestrevallecana.com/reglamento_popular.php'),
    ('madrid', 'San Silvestre Vicalvareña', '2026-12-31', NULL, FALSE, TRUE, TRUE, 'DESCONOCIDO', NULL, NULL, NULL, NULL, NULL,
     'La carrera de 8 km está completa desde el 16 de diciembre; siguen abiertas las de menores y chupetines. Hora de salida no publicada.',
     'https://ssvicalvaro.blogspot.com/'),
    ('valdemoro', 'Cross Popular Trofeo Amigos del Atletismo de Valdemoro', '2027-01-10', 'CROSS', FALSE, FALSE, FALSE, 'ABIERTA', NULL, '2027-01-07', '23:59', NULL,
     'https://www.atletismomadrid.com/images/stories/ficheros/eventos/reglamentos/Cto_absoluto_valdemoro_2027_01_10.pdf',
     'Cross popular sin licencia, para mayores de 16 años, dentro del Campeonato de Madrid de campo a través (el resto de pruebas son federadas).',
     'https://www.atletismomadrid.com/images/stories/ficheros/eventos/reglamentos/Cto_absoluto_valdemoro_2027_01_10.pdf'),
    ('getafe', 'Media Maratón Ciudad de Getafe', '2027-01-31', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL, NULL,
     'Media maratón urbana por las calles de Getafe. 6.000 dorsales.', 'https://www.mediadegetafe.com/'),
    ('madrid', 'Zurich Rock ''n'' Roll Running Series Madrid', '2027-04-25', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL,
     'https://rocknrollmadridrun.com/inscripciones/', NULL,
     'Mínimo 18 años. Licencia obligatoria de la RFEA (4 €) no incluida en la inscripción. Hora de salida no publicada todavía.',
     'https://rocknrollmadridrun.com/madrid-anuncia-su-nuevo-sistema-de-inscripcion-para-la-edicion-2027/'),
    ('barcelona', 'Cursa dels Nassos', '2026-12-31', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://www.cursadenassos.barcelona/es/la-carrera/reglamento2',
     'Chip obligatorio: el desechable cuesta 2 €. Salidas escalonadas a las 17:15, 17:21, 17:28 y 17:35; silla de ruedas a las 17:14.',
     'https://www.cursadenassos.barcelona/es/la-carrera/reglamento2'),
    ('barcelona', 'Zurich Marató Barcelona', '2027-03-14', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://zurichmaratobarcelona.es/es/soy-corredor-a/reglamento/', 'Tiempo máximo oficial: 6 horas desde la salida del último participante.',
     'https://zurichmaratobarcelona.es/es/soy-corredor-a/reglamento/'),
    ('valencia', 'San Silvestre Popular Valenciana', '2026-12-30', 'ASFALTO', TRUE, FALSE, TRUE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://www.valencia.es/documents/d/guest/reglamento_san_silvestre_2026',
     'Modalidad competitiva (300 dorsales preferentes, con requisitos) y no competitiva (18.000 dorsales en El Corte Inglés). Tiempo máximo: 1 h 15 min.',
     'https://www.valencia.es/documents/d/guest/reglamento_san_silvestre_2026'),
    ('valencia', 'Medio Maratón Valencia Trinidad Alfonso', '2027-10-24', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://www.valenciaciudaddelrunning.com/medio/reglamento-21k-valencia-2027/', 'Tiempo máximo oficial: 2 h 45 min. Salida en oleadas por marca acreditada.',
     'https://www.valenciaciudaddelrunning.com/medio/reglamento-21k-valencia-2027/'),
    ('valencia', 'Maratón Valencia Trinidad Alfonso', '2027-12-05', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://www.valenciaciudaddelrunning.com/maraton/reglamento-42k-valencia-2027/', 'Tiempo máximo oficial: 5 h 30 min. Salida en oleadas por marca acreditada.',
     'https://www.valenciaciudaddelrunning.com/maraton/reglamento-42k-valencia-2027/'),
    ('sevilla', 'Zurich Maratón de Sevilla', '2027-02-21', 'ASFALTO', FALSE, FALSE, FALSE, 'COMPLETA', NULL, NULL, NULL, NULL, NULL,
     'Dorsales agotados (20.000 participantes); la organización mantiene lista de espera. Hora de salida no publicada todavía.',
     'https://www.zurichmaratonsevilla.es/'),
    ('zaragoza', 'Maratón de Zaragoza', '2027-04-18', 'ASFALTO', FALSE, FALSE, FALSE, 'DESCONOCIDO', NULL, NULL, NULL, NULL,
     'https://www.zaragozamaraton.com/reglamento_maraton.php', 'Prueba homologada por la RFEA. Límite de 4.000 corredores.',
     'https://www.zaragozamaraton.com/reglamento_maraton.php')
) AS v(municipio, titulo, fecha, disciplina, solidaria, infantil, san_silvestre, estado, abre, cierra, cierra_hora, url_inscripcion, url_reglamento, nota, fuente_url)
JOIN municipio m ON m.slug = v.municipio
JOIN evento e ON e.municipio_id = m.id AND e.titulo = v.titulo AND e.fecha_inicio = v.fecha::date
ON CONFLICT (evento_id) DO NOTHING;

INSERT INTO recorrido_carrera (evento_id, nombre, orden, modalidad, distancia_m, hora_salida, precio_min, precio_max, nota_precio, nota)
SELECT c.evento_id, r.nombre, r.orden, 'CARRERA', r.distancia, r.hora::time, r.pmin, r.pmax, r.nota_precio, r.nota
FROM (VALUES
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'Prebenjamín', 1, 300, '17:15', 0.00, NULL::numeric, 'Gratuita.', 'Nacidos en 2019, 2020 y 2021. Distancia aproximada.'),
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'Benjamín', 2, 1100, '17:25', 5.00, NULL, '5 € y 1 kg de alimentos no perecederos.', 'Distancia aproximada.'),
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'Alevín', 3, 1100, '17:40', 5.00, NULL, '5 € y 1 kg de alimentos no perecederos.', 'Distancia aproximada.'),
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'Infantil y cadete', 4, 2200, '18:00', 5.00, NULL, '5 € y 1 kg de alimentos no perecederos.', 'Distancia aproximada.'),
    ('mostoles', 'San Silvestre Mostoleña', '2026-12-28', 'Absoluta', 5, 8000, '18:30', 12.00, NULL, '12 € y 1 kg de alimentos no perecederos.', 'Distancia aproximada.'),
    ('madrid', 'San Silvestre Vallecana Popular', '2026-12-31', '10 km', 1, 10000, '16:50', 27.00, 31.00,
     '27 € (10.000 primeros), 29 € (hasta 20.000) y 31 € (hasta 42.000), más 0,80 € de gestión.', 'Oleadas a las 16:50, 17:00, 17:15, 17:35, 17:55 y 18:20.'),
    ('madrid', 'San Silvestre Vicalvareña', '2026-12-31', '8 km', 1, 8000, NULL, NULL, NULL, NULL, 'Inscripción completa (1.500 dorsales).'),
    ('madrid', 'San Silvestre Vicalvareña', '2026-12-31', 'Menores', 2, NULL, NULL, NULL, NULL, NULL, 'Distancias de 2026 no publicadas.'),
    ('madrid', 'San Silvestre Vicalvareña', '2026-12-31', 'Chupetines', 3, NULL, NULL, NULL, NULL, NULL, 'Distancias de 2026 no publicadas.'),
    ('valdemoro', 'Cross Popular Trofeo Amigos del Atletismo de Valdemoro', '2027-01-10', 'Cross popular', 1, 6000, '09:45', 8.00, NULL,
     'Incluye bolsa del corredor con camiseta técnica.', 'Tres vueltas. Horario provisional. Límite de 150 corredores.'),
    ('getafe', 'Media Maratón Ciudad de Getafe', '2027-01-31', 'Media maratón', 1, 21097, '10:30', NULL, NULL, NULL, 'Salida en Juan de la Cierva.'),
    ('madrid', 'Zurich Rock ''n'' Roll Running Series Madrid', '2027-04-25', 'Maratón', 1, 42195, NULL, NULL, NULL, NULL, NULL),
    ('madrid', 'Zurich Rock ''n'' Roll Running Series Madrid', '2027-04-25', 'Medio maratón', 2, 21097, NULL, NULL, NULL, NULL, NULL),
    ('barcelona', 'Cursa dels Nassos', '2026-12-31', '10 km', 1, 10000, '17:15', NULL, NULL, NULL, 'Salida en la calle Selva de Mar.'),
    ('barcelona', 'Zurich Marató Barcelona', '2027-03-14', 'Maratón', 1, 42195, '08:30', NULL, NULL, NULL, NULL),
    ('valencia', 'San Silvestre Popular Valenciana', '2026-12-30', '5 km', 1, 5000, '20:00', 2.00, NULL,
     'Donativo íntegro para la Asociación Española Cáncer de Mama Metastásico.', 'Recorrido no homologado, de la calle Xàtiva a la plaza del Ayuntamiento.'),
    ('valencia', 'Medio Maratón Valencia Trinidad Alfonso', '2027-10-24', 'Medio maratón', 1, 21097, '08:25', NULL, NULL, NULL, NULL),
    ('valencia', 'Maratón Valencia Trinidad Alfonso', '2027-12-05', 'Maratón', 1, 42195, '08:15', NULL, NULL, NULL, NULL),
    ('sevilla', 'Zurich Maratón de Sevilla', '2027-02-21', 'Maratón', 1, 42195, NULL, NULL, NULL, NULL, NULL),
    ('zaragoza', 'Maratón de Zaragoza', '2027-04-18', 'Maratón', 1, 42195, '08:30', 55.00, 65.00,
     '55 € del 14 de diciembre al 7 de marzo y 65 € desde el 8 de marzo, más un 5 % de gastos de gestión.', NULL)
) AS r(municipio, titulo, fecha, nombre, orden, distancia, hora, pmin, pmax, nota_precio, nota)
JOIN municipio m ON m.slug = r.municipio
JOIN evento e ON e.municipio_id = m.id AND e.titulo = r.titulo AND e.fecha_inicio = r.fecha::date
JOIN carrera c ON c.evento_id = e.id
ON CONFLICT (evento_id, nombre) DO NOTHING;
