-- V20: expansión a toda la Sierra Norte de Madrid y cinco municipios vecinos con agenda propia (Guadalix de la Sierra, Soto del
-- Real, Manzanares El Real, Talamanca de Jarama y Valdetorres de Jarama). Datos comprobados el 2026-12-12
-- (datos/expansion-sierra-norte/): nombre, web municipal que responde con HTTPS válido (sondeo de solo lectura; NULL si no
-- responde: Piñuécar-Gandullas no resuelve y Prádena del Rincón agota el tiempo) y coordenadas de Wikidata (P625) enlazadas
-- desde el artículo de la Wikipedia en español. Los municipios se crean INACTIVOS: el despliegue activa solo los que tengan
-- eventos publicados vigentes. Las fuentes se registran verificadas y con la ingesta y la publicación automática
-- DESACTIVADAS, como en V16 y V19; el paso 4 del despliegue habilita las de la lista evaluada. Idempotente: no duplica nada.

INSERT INTO municipio (nombre, slug, activo, web_oficial, latitud, longitud, fuente_datos_url, fecha_consulta_datos, orden)
SELECT v.nombre, v.slug, FALSE, v.web, v.lat, v.lon, v.fuente, DATE '2026-12-12', v.orden
FROM (VALUES
    ('La Acebeda', 'la-acebeda', 'https://laacebeda.org/', 41.083056, -3.616667, 'https://es.wikipedia.org/wiki/La_Acebeda', 12),
    ('Alameda del Valle', 'alameda-del-valle', 'https://www.alamedadelvalle.es/', 40.921944, -3.845833, 'https://es.wikipedia.org/wiki/Alameda_del_Valle', 13),
    ('El Atazar', 'el-atazar', 'https://elatazar.org/', 40.934444, -3.471944, 'https://es.wikipedia.org/wiki/El_Atazar', 14),
    ('Berzosa del Lozoya', 'berzosa-del-lozoya', 'https://www.berzosadelozoya.com/', 40.975278, -3.524444, 'https://es.wikipedia.org/wiki/Berzosa_del_Lozoya', 15),
    ('El Berrueco', 'el-berrueco', 'https://www.elberrueco.org/', 40.888056, -3.560556, 'https://es.wikipedia.org/wiki/El_Berrueco', 16),
    ('Braojos', 'braojos', 'https://www.braojos.org/', 41.04, -3.643056, 'https://es.wikipedia.org/wiki/Braojos_de_la_Sierra', 17),
    ('Cabanillas de la Sierra', 'cabanillas-de-la-sierra', 'https://www.cabanillasdelasierra.es/', 40.821389, -3.625833, 'https://es.wikipedia.org/wiki/Cabanillas_de_la_Sierra', 18),
    ('Canencia', 'canencia', 'https://www.canencia.es/', 40.909444, -3.7375, 'https://es.wikipedia.org/wiki/Canencia', 19),
    ('Cervera de Buitrago', 'cervera-de-buitrago', 'https://www.cerveradebuitrago.org/', 40.920556, -3.530556, 'https://es.wikipedia.org/wiki/Cervera_de_Buitrago', 20),
    ('Garganta de los Montes', 'garganta-de-los-montes', 'https://www.gargantadelosmontes.es/', 40.921667, -3.686667, 'https://es.wikipedia.org/wiki/Garganta_de_los_Montes', 21),
    ('Gargantilla del Lozoya y Pinilla de Buitrago', 'gargantilla-del-lozoya-y-pinilla-de-buitrago', 'https://gargantillaypinilla.madrid/', 40.965556, -3.716944, 'https://es.wikipedia.org/wiki/Gargantilla_del_Lozoya_y_Pinilla_de_Buitrago', 22),
    ('Gascones', 'gascones', 'https://www.gascones.com/', 41.0175, -3.642222, 'https://es.wikipedia.org/wiki/Gascones', 23),
    ('La Hiruela', 'la-hiruela', 'https://ayuntamientolahiruela.es/', 41.078611, -3.454444, 'https://es.wikipedia.org/wiki/La_Hiruela', 24),
    ('Horcajo de la Sierra-Aoslos', 'horcajo-de-la-sierra-aoslos', 'https://www.horcajodelasierra-aoslos.es/', 41.068056, -3.585833, 'https://es.wikipedia.org/wiki/Horcajo_de_la_Sierra-Aoslos', 25),
    ('Horcajuelo de la Sierra', 'horcajuelo-de-la-sierra', 'https://horcajuelodelasierra.es/', 41.06, -3.545278, 'https://es.wikipedia.org/wiki/Horcajuelo_de_la_Sierra', 26),
    ('Lozoya', 'lozoya', 'https://www.lozoya.es/', 40.955833, -3.796667, 'https://es.wikipedia.org/wiki/Lozoya_%28Madrid%29', 27),
    ('Madarcos', 'madarcos', 'https://www.madarcos.madrid/', 41.047222, -3.581944, 'https://es.wikipedia.org/wiki/Madarcos', 28),
    ('Montejo de la Sierra', 'montejo-de-la-sierra', 'https://www.montejodelasierra.net/', 41.059167, -3.53, 'https://es.wikipedia.org/wiki/Montejo_de_la_Sierra', 29),
    ('Navalafuente', 'navalafuente', 'https://www.navalafuente.org/', 40.823056, -3.673056, 'https://es.wikipedia.org/wiki/Navalafuente', 30),
    ('Navarredonda y San Mamés', 'navarredonda-y-san-mames', 'https://navarredondaysanmames.org/', 40.992747, -3.708756, 'https://es.wikipedia.org/wiki/Navarredonda_y_San_Mam%C3%A9s', 31),
    ('Patones', 'patones', 'https://www.patones.net/', 40.854722, -3.485278, 'https://es.wikipedia.org/wiki/Patones', 32),
    ('Pinilla del Valle', 'pinilla-del-valle', 'https://www.pinilladelvalle.org/', 40.928056, -3.824444, 'https://es.wikipedia.org/wiki/Pinilla_del_Valle', 33),
    ('Piñuécar-Gandullas', 'pinuecar-gandullas', NULL, 41.033056, -3.597778, 'https://es.wikipedia.org/wiki/Pi%C3%B1u%C3%A9car-Gandullas', 34),
    ('Prádena del Rincón', 'pradena-del-rincon', NULL, 41.043889, -3.54, 'https://es.wikipedia.org/wiki/Pr%C3%A1dena_del_Rinc%C3%B3n', 35),
    ('Puebla de la Sierra', 'puebla-de-la-sierra', 'https://puebladelasierra.es/', 41.0125, -3.444722, 'https://es.wikipedia.org/wiki/Puebla_de_la_Sierra', 36),
    ('Puentes Viejas', 'puentes-viejas', 'https://www.puentesviejas.org/', 40.965, -3.584167, 'https://es.wikipedia.org/wiki/Puentes_Viejas', 37),
    ('Redueña', 'reduena', 'https://www.reduena.com/', 40.816389, -3.603611, 'https://es.wikipedia.org/wiki/Redue%C3%B1a', 38),
    ('Robledillo de la Jara', 'robledillo-de-la-jara', 'https://www.robledillodelajara.es/', 40.9525, -3.525556, 'https://es.wikipedia.org/wiki/Robledillo_de_la_Jara', 39),
    ('Robregordo', 'robregordo', 'https://robregordo.com/', 41.104444, -3.595, 'https://es.wikipedia.org/wiki/Robregordo', 40),
    ('La Serna del Monte', 'la-serna-del-monte', 'http://www.lasernadelmonte.org/', 41.031389, -3.624722, 'https://es.wikipedia.org/wiki/La_Serna_del_Monte', 41),
    ('Somosierra', 'somosierra', 'https://www.aytosomosierra.es/', 41.1325, -3.581667, 'https://es.wikipedia.org/wiki/Somosierra_%28Madrid%29', 42),
    ('Torremocha de Jarama', 'torremocha-de-jarama', 'https://torremochadejarama.es/', 40.834421, -3.496873, 'https://es.wikipedia.org/wiki/Torremocha_de_Jarama', 43),
    ('Valdemanco', 'valdemanco', 'https://www.valdemanco.org/', 40.8725, -3.663056, 'https://es.wikipedia.org/wiki/Valdemanco', 44),
    ('Villavieja del Lozoya', 'villavieja-del-lozoya', 'https://villaviejadellozoya.es/', 41.005833, -3.671111, 'https://es.wikipedia.org/wiki/Villavieja_del_Lozoya', 45),
    ('Guadalix de la Sierra', 'guadalix-de-la-sierra', 'https://www.guadalixdelasierra.com/', 40.785, -3.695, 'https://es.wikipedia.org/wiki/Guadalix_de_la_Sierra', 46),
    ('Soto del Real', 'soto-del-real', 'https://www.ayto-sotodelreal.es/', 40.754167, -3.783333, 'https://es.wikipedia.org/wiki/Soto_del_Real', 47),
    ('Manzanares el Real', 'manzanares-el-real', 'https://manzanareselreal.es/', 40.727222, -3.861111, 'https://es.wikipedia.org/wiki/Manzanares_el_Real', 48),
    ('Talamanca de Jarama', 'talamanca-de-jarama', 'https://www.talamancadejarama.org/', 40.744444, -3.508056, 'https://es.wikipedia.org/wiki/Talamanca_de_Jarama', 49),
    ('Valdetorres de Jarama', 'valdetorres-de-jarama', 'https://www.ayto-valdetorresdejarama.es/', 40.695264, -3.513631, 'https://es.wikipedia.org/wiki/Valdetorres_de_Jarama', 50)
) AS v(nombre, slug, web, lat, lon, fuente, orden)
WHERE NOT EXISTS (SELECT 1 FROM municipio x WHERE x.slug = v.slug);

INSERT INTO fuente_evento (municipio_id, nombre, tipo, grupo, url, estrategia, url_feed, frecuencia, confianza, restricciones, evidencia, verificada, fecha_revision)
SELECT m.id, v.nombre, 'WEB_MUNICIPAL', 'EVENTOS', v.url, v.estrategia, v.feed, v.frecuencia, v.confianza,
       'Aviso legal de la web municipal (contenido no revisado). Solo se publica un resumen propio con enlace a la ficha original.',
       v.evidencia || ' Comprobado el 2026-12-12.', TRUE, DATE '2026-12-12'
FROM (VALUES
    ('soto-del-real', 'Agenda del Ayuntamiento de Soto del Real (The Events Calendar)', 'https://www.ayto-sotodelreal.es/', 'API_WORDPRESS_EVENTOS', 'https://www.ayto-sotodelreal.es/wp-json/tribe/events/v1/events?per_page=50', 'DIARIA', 'ALTA', 'API REST de The Events Calendar con 44 eventos futuros (fecha, hora y lugar estructurados). La simulación de la política automática publicaría 35 (actividades de juventud, mayores, Navidad, concierto y cabalgata).'),
    ('manzanares-el-real', 'Agenda del Ayuntamiento de Manzanares El Real (The Events Calendar)', 'https://manzanareselreal.es/', 'API_WORDPRESS_EVENTOS', 'https://manzanareselreal.es/wp-json/tribe/events/v1/events?per_page=50', 'DIARIA', 'ALTA', 'API REST de The Events Calendar con 41 eventos futuros (la respuesta lleva una marca BOM, admitida desde esta versión). La simulación publicaría 9 (belén viviente, conciertos, San Silvestre, talleres) y deja en revisión trámites y actividades sin lugar.'),
    ('pinilla-del-valle', 'Agenda del Ayuntamiento de Pinilla del Valle (The Events Calendar)', 'https://www.pinilladelvalle.org/', 'API_WORDPRESS_EVENTOS', 'https://www.pinilladelvalle.org/wp-json/tribe/events/v1/events?per_page=50', 'DIARIA', 'ALTA', 'API REST de The Events Calendar con 3 eventos futuros (bingo navideño y dos San Silvestres); iCal equivalente en /?ical=1.'),
    ('cabanillas-de-la-sierra', 'Agenda del Ayuntamiento de Cabanillas de la Sierra (RSS)', 'https://www.cabanillasdelasierra.es/agenda', 'RSS', 'https://www.cabanillasdelasierra.es/agenda?format=feed&type=rss', 'DIARIA', 'ALTA', 'RSS de la agenda municipal (Joomla) con 10 actividades del 17 al 30 de diciembre; cada ficha trae fecha, hora y a menudo el lugar. La simulación publicaría 2 y deja el resto en revisión.'),
    ('canencia', 'Agenda del Ayuntamiento de Canencia (RSS)', 'https://www.canencia.es/agenda', 'RSS', 'https://www.canencia.es/agenda?format=feed&type=rss', 'DIARIA', 'ALTA', 'RSS de la agenda municipal (Joomla) con 10 entradas hasta el 27 de enero de 2027 (teatro, taller DJ, multiaventura, circo, bibliobús). Sin lugar en la ficha: quedan en revisión.'),
    ('madarcos', 'Agenda del Ayuntamiento de Madarcos (RSS)', 'https://www.madarcos.madrid/agenda', 'RSS', 'https://www.madarcos.madrid/agenda?format=feed&type=rss', 'DIARIA', 'ALTA', 'RSS de la agenda municipal (Joomla) con 4 entradas de diciembre (programa de Navidad, campamento, semana de la soledad no deseada).'),
    ('gargantilla-del-lozoya-y-pinilla-de-buitrago', 'Noticias y actividades del Ayuntamiento de Gargantilla del Lozoya y Pinilla de Buitrago (RSS)', 'https://gargantillaypinilla.madrid/', 'RSS', 'https://gargantillaypinilla.madrid/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-12, casi todas actividades (talleres, Paje Real, programa de Navidad). La simulación publicaría el Taller de Dulces Navideños (19 de diciembre, Sala Polivalente).'),
    ('reduena', 'Noticias y actividades del Ayuntamiento de Redueña (RSS)', 'https://www.reduena.com/', 'RSS', 'https://www.reduena.com/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-11 (fiestas de Santa Lucía, torneo de hockey, Elfo Mágico, concurso de fachadas). La simulación publicaría 3 con fecha, hora y lugar propios.'),
    ('el-berrueco', 'Noticias del Ayuntamiento de El Berrueco (RSS)', 'https://www.elberrueco.org/', 'RSS', 'https://www.elberrueco.org/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-01 (XXVI Belén Viviente, encendido navideño, certamen de fachadas).'),
    ('lozoya', 'Noticias y actividades del Ayuntamiento de Lozoya (RSS)', 'https://www.lozoya.es/', 'RSS', 'https://www.lozoya.es/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-09 (Gramola Navideña, Masterchef Junior, programación de Navidad).'),
    ('el-atazar', 'Noticias y actividades del Ayuntamiento de El Atazar (RSS)', 'https://elatazar.org/', 'RSS', 'https://elatazar.org/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-11, casi todas actividades (programación navideña, bingo musical, talleres); las fechas suelen ir en cartel.'),
    ('puentes-viejas', 'Noticias y actividades del Ayuntamiento de Puentes Viejas (RSS)', 'https://www.puentesviejas.org/', 'RSS', 'https://www.puentesviejas.org/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-11 (actividades y avisos mezclados; los avisos se clasifican como tales).'),
    ('valdemanco', 'Noticias del Ayuntamiento de Valdemanco (RSS)', 'https://www.valdemanco.org/', 'RSS', 'https://www.valdemanco.org/feed/', 'DIARIA', 'ALTA', 'RSS con 10 entradas, la última del 2026-12-04 (programación de Navidad 2026/2027 y concursos).'),
    ('villavieja-del-lozoya', 'Noticias del Ayuntamiento de Villavieja del Lozoya (RSS)', 'https://villaviejadellozoya.es/', 'RSS', 'https://villaviejadellozoya.es/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-11 (Navidad, campamento, Paje Real, bibliobús y avisos).'),
    ('navalafuente', 'Noticias del Ayuntamiento de Navalafuente (RSS)', 'https://www.navalafuente.org/', 'RSS', 'https://www.navalafuente.org/feed/', 'DIARIA', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-09 (programa de fiestas de Navidad, encendido, campamento).'),
    ('robregordo', 'Noticias del Ayuntamiento de Robregordo (RSS)', 'https://robregordo.com/', 'RSS', 'https://robregordo.com/feed/', 'SEMANAL', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-10 (teatro, escuela de montaña y avisos).'),
    ('horcajuelo-de-la-sierra', 'Noticias del Ayuntamiento de Horcajuelo de la Sierra (RSS)', 'https://horcajuelodelasierra.es/', 'RSS', 'https://horcajuelodelasierra.es/feed/', 'SEMANAL', 'ALTA', 'RSS de WordPress con 10 entradas, la última del 2026-12-10 (Pueblos con Vida en Navidad y avisos municipales).'),
    ('soto-del-real', 'Noticias del Ayuntamiento de Soto del Real (RSS)', 'https://www.ayto-sotodelreal.es/', 'RSS', 'https://www.ayto-sotodelreal.es/feed/', 'SEMANAL', 'MEDIA', 'RSS de noticias (mezcla actualidad, plenos y programas); la agenda estructurada es la fuente principal.'),
    ('manzanares-el-real', 'Noticias del Ayuntamiento de Manzanares El Real (RSS)', 'https://manzanareselreal.es/', 'RSS', 'https://manzanareselreal.es/feed/', 'SEMANAL', 'MEDIA', 'RSS de noticias con 20 entradas (agendas semanales y resúmenes); la agenda estructurada es la fuente principal.'),
    ('guadalix-de-la-sierra', 'Noticias del Ayuntamiento de Guadalix de la Sierra (RSS)', 'https://www.guadalixdelasierra.com/', 'RSS', 'https://www.guadalixdelasierra.com/?format=feed&type=rss', 'SEMANAL', 'MEDIA', 'RSS de Joomla con 6 entradas, la última del 2026-12-11, sobre todo plenos y empleo; sin agenda legible.'),
    ('la-acebeda', 'Noticias del Ayuntamiento de La Acebeda (RSS)', 'https://laacebeda.org/', 'RSS', 'https://laacebeda.org/feed/', 'SEMANAL', 'MEDIA', 'RSS de WordPress con 10 entradas, la última del 2026-11-10 (festival del boletus y avisos).'),
    ('navarredonda-y-san-mames', 'Noticias del Ayuntamiento de Navarredonda y San Mamés (RSS)', 'https://navarredondaysanmames.org/', 'RSS', 'https://navarredondaysanmames.org/feed/', 'SEMANAL', 'MEDIA', 'RSS de WordPress con 10 entradas, la última del 2026-12-02, sobre todo servicios y avisos.'),
    ('la-hiruela', 'Noticias del Ayuntamiento de La Hiruela (RSS)', 'https://ayuntamientolahiruela.es/', 'RSS', 'https://ayuntamientolahiruela.es/feed/', 'SEMANAL', 'MEDIA', 'RSS de WordPress con 10 entradas, la última del 2026-11-10 (actividades culturales con fecha en el título).'),
    ('la-serna-del-monte', 'Noticias del Ayuntamiento de La Serna del Monte (RSS)', 'https://www.lasernadelmonte.org/', 'RSS', 'https://www.lasernadelmonte.org/feed/', 'MENSUAL', 'MEDIA', 'RSS con 8 entradas, la última del 2026-12-11; pocas actividades.'),
    ('braojos', 'Agenda del Ayuntamiento de Braojos (iCagenda, RSS)', 'https://www.braojos.org/agenda', 'RSS', 'https://www.braojos.org/agenda?format=feed&type=rss', 'SEMANAL', 'MEDIA', 'Feed RSS de la agenda iCagenda (Joomla), válido pero sin entradas el 2026-12-12.'),
    ('cervera-de-buitrago', 'Noticias del Ayuntamiento de Cervera de Buitrago (RSS)', 'https://www.cerveradebuitrago.org/', 'RSS', 'https://www.cerveradebuitrago.org/feed/', 'MENSUAL', 'MEDIA', 'RSS de WordPress con 7 entradas, la última del 2026-08-13.'),
    ('alameda-del-valle', 'Noticias del Ayuntamiento de Alameda del Valle (RSS)', 'https://www.alamedadelvalle.es/', 'RSS', 'https://www.alamedadelvalle.es/feed/', 'MENSUAL', 'MEDIA', 'RSS de WordPress con 10 entradas, la última del 2026-07-21.'),
    ('talamanca-de-jarama', 'Noticias del Ayuntamiento de Talamanca de Jarama (RSS)', 'https://www.talamancadejarama.org/', 'RSS', 'https://www.talamancadejarama.org/feed/', 'MENSUAL', 'MEDIA', 'RSS de WordPress con 195 entradas, la última del 2026-10-13, casi todas administrativas.'),
    ('montejo-de-la-sierra', 'Web del Ayuntamiento de Montejo de la Sierra', 'https://www.montejodelasierra.net/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'Su RSS (/feed/) tiene 30 entradas, la última del 2026-09-17, y su robots.txt excluye los feeds de sección: revisión manual.'),
    ('berzosa-del-lozoya', 'Web del Ayuntamiento de Berzosa del Lozoya', 'https://www.berzosadelozoya.com/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'RSS con una sola entrada sin título (2026-10-13): revisión manual.'),
    ('garganta-de-los-montes', 'Web del Ayuntamiento de Garganta de los Montes', 'https://www.gargantadelosmontes.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'El único feed (/index.php/feed/) es de 2020.'),
    ('gascones', 'Web del Ayuntamiento de Gascones', 'https://www.gascones.com/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'La agenda Joomla tiene feed, pero la última entrada es de 2021.'),
    ('horcajo-de-la-sierra-aoslos', 'Web del Ayuntamiento de Horcajo de la Sierra-Aoslos', 'https://www.horcajodelasierra-aoslos.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'Sin feed legible el 2026-12-12.'),
    ('somosierra', 'Web del Ayuntamiento de Somosierra', 'https://www.aytosomosierra.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'Sin feed legible el 2026-12-12.'),
    ('torremocha-de-jarama', 'Web del Ayuntamiento de Torremocha de Jarama', 'https://torremochadejarama.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'Sin feed legible el 2026-12-12.'),
    ('valdetorres-de-jarama', 'Web del Ayuntamiento de Valdetorres de Jarama', 'https://www.ayto-valdetorresdejarama.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'Web Umbraco sin feed legible el 2026-12-12.'),
    ('patones', 'Web municipal de Patones', 'https://www.patones.net/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'El RSS tiene una sola entrada de 2021.'),
    ('puebla-de-la-sierra', 'Web del Ayuntamiento de Puebla de la Sierra', 'https://puebladelasierra.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'El RSS tiene 2 entradas, la última de 2024.'),
    ('robledillo-de-la-jara', 'Web del Ayuntamiento de Robledillo de la Jara', 'https://www.robledillodelajara.es/', 'MANUAL', NULL, 'MENSUAL', 'MEDIA', 'El RSS tiene 2 entradas, la última de 2018.')
) AS v(slug, nombre, url, estrategia, feed, frecuencia, confianza, evidencia)
JOIN municipio m ON m.slug = v.slug
WHERE NOT EXISTS (SELECT 1 FROM fuente_evento x WHERE x.municipio_id = m.id AND x.url = v.url AND x.estrategia = v.estrategia
                  AND COALESCE(x.url_feed, '') = COALESCE(v.feed, ''));
