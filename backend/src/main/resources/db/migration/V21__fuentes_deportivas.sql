-- V21: cobertura deportiva. Datos comprobados el 2026-12-17 (datos/deportes/FUENTES_DEPORTIVAS.md).
-- 1) El Boalo (Mataelpino es uno de sus núcleos, sede de Iberika Trail): municipio INACTIVO, con web municipal que responde y
--    coordenadas de Wikidata (Q1772163, P625) enlazadas desde la Wikipedia en español. El despliegue lo activa solo si tiene
--    eventos publicados vigentes.
-- 2) Fuentes deportivas registradas verificadas y con la ingesta y la publicación automática DESACTIVADAS, como en V16, V19
--    y V20; el paso 4 del despliegue habilita la ingesta (nunca la publicación automática) de los calendarios de GoTrail,
--    que publican JSON-LD SportsEvent y que la estrategia HTML ya lee. Son agregadores: sus candidatos se revisan siempre.
-- Idempotente: no duplica municipios ni fuentes.
INSERT INTO municipio (nombre, slug, activo, web_oficial, latitud, longitud, fuente_datos_url, fecha_consulta_datos, orden)
SELECT 'El Boalo', 'el-boalo', FALSE, 'https://elboalo-cerceda-mataelpino.org/', 40.718889, -3.920556,
       'https://es.wikipedia.org/wiki/El_Boalo', DATE '2026-12-17', 51
WHERE NOT EXISTS (SELECT 1 FROM municipio WHERE slug = 'el-boalo');

INSERT INTO fuente_evento (municipio_id, nombre, tipo, grupo, url, estrategia, url_feed, frecuencia, confianza, restricciones, evidencia, verificada, fecha_revision)
SELECT NULL, v.nombre, v.tipo, 'DEPORTES', v.url, v.estrategia, NULL, v.frecuencia, v.confianza, v.restricciones, v.evidencia, TRUE, DATE '2026-12-17'
FROM (VALUES
    ('GoTrail: calendario de trail cerca de Rascafría', 'OTRO', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/rascafria', 'HTML', 'SEMANAL', 'MEDIA',
     'Agregador no oficial con «Todos los derechos reservados»: solo datos factuales (nombre, fecha, lugar) y enlace; robots.txt permite la ruta. Sus candidatos nunca se publican solos.',
     'Lista ItemList con 13 SportsEvent (JSON-LD) de pruebas cercanas al valle del Lozoya. Fechas coincidentes con el organizador en las 8 pruebas de Iberika Trail comprobadas.'),
    ('GoTrail: calendario de trail cerca de Buitrago del Lozoya', 'OTRO', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/buitrago-del-lozoya', 'HTML', 'SEMANAL', 'MEDIA',
     'Agregador no oficial con «Todos los derechos reservados»: solo datos factuales (nombre, fecha, lugar) y enlace; robots.txt permite la ruta. Sus candidatos nunca se publican solos.',
     'Lista ItemList con 12 SportsEvent (JSON-LD), p. ej. Carpetania Walking Festival y 100 Kilómetros en 24 Horas (Buitrago del Lozoya).'),
    ('GoTrail: calendario de trail cerca de Miraflores de la Sierra', 'OTRO', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/miraflores-de-la-sierra', 'HTML', 'SEMANAL', 'MEDIA',
     'Agregador no oficial con «Todos los derechos reservados»: solo datos factuales (nombre, fecha, lugar) y enlace; robots.txt permite la ruta. Sus candidatos nunca se publican solos.',
     'Lista ItemList con 17 SportsEvent (JSON-LD), p. ej. Trail Mina de la Plata (Bustarviejo) y Carrera Popular de Navidad de Soto del Real.'),
    ('GoTrail: calendario de trail cerca de El Molar', 'OTRO', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/el-molar', 'HTML', 'SEMANAL', 'MEDIA',
     'Agregador no oficial con «Todos los derechos reservados»: solo datos factuales (nombre, fecha, lugar) y enlace; robots.txt permite la ruta. Sus candidatos nunca se publican solos.',
     'Lista ItemList con 16 SportsEvent (JSON-LD), p. ej. Cross Solidario San Silvestre de San Agustín del Guadalix y Carrera de Montaña Reino de Patones.'),
    ('GoTrail: calendario de trail cerca de El Boalo (Mataelpino)', 'OTRO', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/el-boalo', 'HTML', 'SEMANAL', 'MEDIA',
     'Agregador no oficial con «Todos los derechos reservados»: solo datos factuales (nombre, fecha, lugar) y enlace; robots.txt permite la ruta. Sus candidatos nunca se publican solos.',
     'Lista ItemList con 17 SportsEvent (JSON-LD), p. ej. Iberika Trail Mataelpino (6-mar-2027).'),
    ('Federación Madrileña de Orientación (FEMADO)', 'FEDERACION', 'https://femado.org/', 'MANUAL', 'MENSUAL', 'ALTA',
     'Aviso legal no revisado. Revisión manual del calendario.',
     'Web oficial de la federación (WordPress) con calendario de competiciones; sin API de eventos ni JSON-LD Event. El RSS /feed/ es de noticias.'),
    ('Federación Madrileña de Triatlón: calendario', 'FEDERACION', 'https://triatlonmadrid.org/competiciones/calendario/', 'MANUAL', 'MENSUAL', 'ALTA',
     'Aviso legal no revisado. Revisión manual del calendario.',
     'Calendario oficial de triatlón y duatlón de la Comunidad de Madrid; sin API de eventos ni JSON-LD Event.'),
    ('RockTheSport (plataforma de inscripciones deportivas)', 'PLATAFORMA_INSCRIPCION', 'https://www.rockthesport.com/es/calendario', 'MANUAL', 'IRREGULAR', 'MEDIA',
     'Plataforma comercial: solo como señal, confirmar cada prueba con el organizador.',
     'El calendario se carga con JavaScript; la página servida no contiene eventos ni JSON-LD Event.'),
    ('Deporticket (plataforma de inscripciones deportivas)', 'PLATAFORMA_INSCRIPCION', 'https://www.deporticket.com/', 'MANUAL', 'IRREGULAR', 'BAJA',
     'Responde 403 a clientes automáticos: no se consulta de forma automatizada. Solo como señal, confirmar con el organizador.',
     'Sin acceso automatizado (HTTP 403 el 2026-12-17).')
) AS v(nombre, tipo, url, estrategia, frecuencia, confianza, restricciones, evidencia)
WHERE NOT EXISTS (SELECT 1 FROM fuente_evento x WHERE x.url = v.url);

-- Iberika Trail: calendario 2026-2027 comprobado en la web del organizador. La fuente no tiene datos estructurados y su pie
-- prohíbe reproducir contenidos sin permiso escrito: las pruebas se dan de alta por revisión editorial solo con datos
-- factuales (fecha, horario, distancias, precio, lugar) y enlace al reglamento oficial.
UPDATE fuente_evento
   SET evidencia = 'Calendario oficial comprobado el 2026-12-17: San Silvestre Pedrezuela (19-dic-2026), Torrelaguna (31-ene-2027), Guadalix de la Sierra (21-feb-2027), Mataelpino (6-mar-2027), San Agustín del Guadalix (18-abr-2027), Lozoyuela (30-may-2027), Nocturna Valdemanco (19-jun-2027, no puntuable), La Cabrera (24-oct-2027) y El Molar (20-nov-2027, según su reglamento 2027). Inscripción en YouEvent desde cada ficha. Sin JSON-LD ni feed.',
       fecha_revision = DATE '2026-12-17'
 WHERE url = 'https://www.iberikatrail.es/' AND fecha_revision < DATE '2026-12-17';
