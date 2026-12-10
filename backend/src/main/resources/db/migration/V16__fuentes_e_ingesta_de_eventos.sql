-- Fase 4, hito D: registro de fuentes de eventos, ejecuciones de ingesta y candidatos pendientes de revisión.
-- Las fuentes se siembran desde datos/fuentes-eventos-2026-12.json (investigación del 2026-12-10, con evidencia).
-- Ninguna fuente queda con la ingesta habilitada: el administrador la activa una a una tras revisar sus condiciones.
-- Los candidatos NUNCA se publican solos: la publicación automática está desactivada por defecto (configuración).

CREATE TABLE fuente_evento (
    id BIGSERIAL PRIMARY KEY,
    municipio_id BIGINT REFERENCES municipio(id),
    nombre VARCHAR(200) NOT NULL,
    tipo VARCHAR(40) NOT NULL,
    grupo VARCHAR(20) NOT NULL DEFAULT 'EVENTOS',
    url VARCHAR(2000) NOT NULL,
    estrategia VARCHAR(30) NOT NULL CHECK (estrategia IN ('ICAL', 'API_WORDPRESS_EVENTOS', 'RSS', 'HTML', 'MANUAL')),
    url_feed VARCHAR(2000),
    frecuencia VARCHAR(20) NOT NULL DEFAULT 'IRREGULAR' CHECK (frecuencia IN ('DIARIA', 'SEMANAL', 'MENSUAL', 'IRREGULAR')),
    confianza VARCHAR(10) NOT NULL DEFAULT 'MEDIA' CHECK (confianza IN ('ALTA', 'MEDIA', 'BAJA')),
    restricciones VARCHAR(1000),
    evidencia VARCHAR(1000),
    verificada BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_revision DATE,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    -- Permite que la ingesta programada la consulte. Requiere revisar antes sus condiciones de uso.
    ingesta_habilitada BOOLEAN NOT NULL DEFAULT FALSE,
    -- Permite publicar sin revisión humana solo si además está activada la política global (desactivada por defecto).
    publicacion_automatica BOOLEAN NOT NULL DEFAULT FALSE,
    ultima_ejecucion TIMESTAMPTZ,
    ultimo_resultado VARCHAR(20),
    errores_consecutivos INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_fuente_evento_feed CHECK (estrategia IN ('MANUAL', 'HTML') OR url_feed IS NOT NULL),
    CONSTRAINT ck_fuente_evento_ingesta CHECK (NOT ingesta_habilitada OR (activa AND estrategia <> 'MANUAL')),
    CONSTRAINT ck_fuente_evento_publicacion CHECK (NOT publicacion_automatica OR (ingesta_habilitada AND verificada AND confianza = 'ALTA'))
);
CREATE INDEX ix_fuente_evento_municipio ON fuente_evento (municipio_id);
CREATE TRIGGER trg_fuente_evento_updated_at BEFORE UPDATE ON fuente_evento FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();

INSERT INTO fuente_evento (municipio_id, nombre, tipo, grupo, url, estrategia, url_feed, frecuencia, confianza, restricciones, evidencia, verificada, fecha_revision) VALUES
    ((SELECT id FROM municipio WHERE slug = 'el-molar'), 'Agenda del Ayuntamiento de El Molar (The Events Calendar)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://elmolar.org/eventos', 'API_WORDPRESS_EVENTOS', 'https://elmolar.org/wp-json/tribe/events/v1/events', 'IRREGULAR', 'ALTA', 'Aviso legal en https://elmolar.org/aviso-legal/ (contenido no revisado). RIESGO: la portada muestra en el bloque ''Agenda del mes'' enlaces de apuestas en ucraniano (spam inyectado); no confiar en enlaces externos de la portada.', 'La API REST de The Events Calendar responde con 0 eventos y el iCal (https://elmolar.org/eventos/?ical=1) es válido pero sin VEVENT; la página de eventos indica que no hay próximos eventos. La agenda real se publica como noticias (ver RSS).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'el-molar'), 'Noticias del Ayuntamiento de El Molar (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://elmolar.org/noticias/', 'RSS', 'https://elmolar.org/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://elmolar.org/aviso-legal/ (contenido no revisado).', 'RSS 2.0 válido ''Ayuntamiento El Molar'' con entradas de noviembre-diciembre 2026 (mercadillo de segunda mano del 12 de diciembre, Belén Viviente 19-20 de diciembre, plenos). Sin spam en el feed; mezcla avisos administrativos y eventos.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'pedrezuela'), 'Web del Ayuntamiento de Pedrezuela (agenda y noticias)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://pedrezuela.info/', 'HTML', NULL, 'IRREGULAR', 'ALTA', 'Aviso legal en https://pedrezuela.info/aviso-legal/ (contenido no revisado).', 'Portada con widget ''Agenda de Eventos'' y noticias (p. ej. torneo de balonmano, agenda de julio 2026). /feed/ devuelve HTTP 500 y /wp-json/tribe/events/v1/events HTTP 401; /eventos/ no muestra entradas sin JavaScript y presenta avisos PHP visibles. Requiere revisión manual.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'san-agustin-del-guadalix'), 'Agenda de eventos del Ayuntamiento de San Agustín del Guadalix', 'WEB_MUNICIPAL', 'EVENTOS', 'https://sanagustindelguadalix.net/agenda-de-eventos/', 'HTML', NULL, 'SEMANAL', 'ALTA', 'Aviso legal en https://sanagustindelguadalix.net/aviso-legal/ (contenido no revisado).', 'Página de agenda con cabecera ''Mes actual'' de diciembre 2026, pero los eventos se cargan dinámicamente y no aparecen en el HTML; existe también /calendario/. La API de The Events Calendar devuelve 404.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'san-agustin-del-guadalix'), 'Noticias del Ayuntamiento de San Agustín del Guadalix (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://sanagustindelguadalix.net/noticias/', 'RSS', 'https://sanagustindelguadalix.net/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://sanagustindelguadalix.net/aviso-legal/ (contenido no revisado).', 'RSS 2.0 válido ''San Agustín del Guadalix'' con entradas del 26 de noviembre al 4 de diciembre de 2026 (sorteo navideño de comercio local, fiesta de Año Nuevo, presupuestos).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'san-agustin-del-guadalix'), 'Concejalía de Deportes de San Agustín del Guadalix', 'DEPORTES_MUNICIPAL', 'DEPORTES', 'https://sanagustindelguadalix.net/deportes/', 'HTML', NULL, 'MENSUAL', 'ALTA', 'Aviso legal en https://sanagustindelguadalix.net/aviso-legal/ (contenido no revisado).', 'Noticias deportivas (Premios del Deporte, piscina de verano), PDF de escuelas deportivas 2026-2027 y PDF con listado de clubes; no hay calendario de eventos ni webs de clubes.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'el-vellon'), 'Web del Ayuntamiento de El Vellón', 'WEB_MUNICIPAL', 'EVENTOS', 'https://elvellon.es/', 'MANUAL', NULL, 'IRREGULAR', 'ALTA', NULL, 'No se pudo abrir: el certificado TLS no corresponde al dominio (está emitido para *.eadministracion.es). El dominio consta como web/sede municipal en anuncios del BOCM y en Wikipedia. El antiguo elvellon.org es ahora un blog de viajes ajeno al Ayuntamiento: no usar.', FALSE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'venturada'), 'Noticias y programación del Ayuntamiento de Venturada (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://venturada.org/', 'RSS', 'https://venturada.org/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://venturada.org/aviso-legal/ (contenido no revisado).', 'RSS 2.0 válido ''Ayuntamiento de Venturada'' con entradas del 7 al 10 de diciembre de 2026 (Programación Navidad en Venturada, ruta senderista). La portada enlaza secciones de deportes y cultura.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'venturada'), 'Agenda de actividades VENTURADapp', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.appventurada.org/agenda', 'HTML', NULL, 'MENSUAL', 'MEDIA', NULL, 'Enlazada como ''Agenda de actividades'' desde venturada.org. Es una app de servicios locales con ''Agenda Mensual'' y ''Agenda Diaria'', pero las entradas no aparecen en el HTML. Hay un enlace /page-rss no comprobado; no consta explícitamente quién la gestiona.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'torrelaguna'), 'Noticias del Ayuntamiento de Torrelaguna (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://torrelaguna.es/', 'RSS', 'https://torrelaguna.es/rss', 'IRREGULAR', 'ALTA', 'Aviso legal en https://torrelaguna.es/aviso-legal/ (contenido no revisado).', 'RSS 2.0 válido ''Ayuntamiento de Torrelaguna'', pero la entrada más reciente es de mayo de 2025: la web parece poco actualizada. Usar solo como fuente secundaria.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'torrelaguna'), 'Próximos eventos del Ayuntamiento de Torrelaguna', 'WEB_MUNICIPAL', 'EVENTOS', 'https://torrelaguna.es/eventos/', 'HTML', NULL, 'IRREGULAR', 'ALTA', 'Aviso legal en https://torrelaguna.es/aviso-legal/ (contenido no revisado).', 'Calendario de diciembre de 2026 con todos los días ''Sin eventos''; sin enlace de exportación iCal y la API de The Events Calendar devuelve 404.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'torrelaguna'), 'Agenda de Turismo de Torrelaguna', 'PORTAL_TURISMO', 'EVENTOS', 'https://turismo.torrelaguna.es/agenda/', 'HTML', NULL, 'IRREGULAR', 'MEDIA', 'Aviso legal en https://turismo.torrelaguna.es/aviso-legal/ (contenido no revisado). RIESGO: el pie de la portada contiene enlaces de spam en vietnamita hacia dominios ajenos (posible web comprometida).', 'Web de turismo del Ayuntamiento (pie ''© 2023 Turismo Ayuntamiento de Torrelaguna''); la agenda de diciembre de 2026 muestra ''No hay eventos''. Contacto de la oficina de turismo indicado en la página.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'la-cabrera'), 'Actividades y eventos del Ayuntamiento de La Cabrera', 'WEB_MUNICIPAL', 'EVENTOS', 'https://lacabrera.es/portfolio-types/actividades-y-eventos/', 'HTML', NULL, 'SEMANAL', 'ALTA', 'Aviso legal en https://lacabrera.es/aviso-legal (contenido no revisado).', 'Listado con publicaciones recientes (Mercabrera Navidad, exposición de pintura, concierto de Navidad, 7-8 de diciembre de 2026). Solo muestra la fecha de publicación, no la del evento: hay que abrir cada ficha. La API de The Events Calendar devuelve 404.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'la-cabrera'), 'Noticias del Ayuntamiento de La Cabrera (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.lacabrera.es/noticias-la-cabrera/', 'RSS', 'https://www.lacabrera.es/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://lacabrera.es/aviso-legal (contenido no revisado).', 'RSS 2.0 válido ''Ayuntamiento de La Cabrera'' con entradas del 3 al 10 de diciembre de 2026 (campamento de Navidad, avisos por nevadas, licitaciones).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'la-cabrera'), 'Deporte en La Cabrera (Polideportivo Julián Berrendero)', 'DEPORTES_MUNICIPAL', 'DEPORTES', 'https://www.lacabrera.es/deporte-en-la-cabrera/', 'HTML', NULL, 'MENSUAL', 'ALTA', 'Aviso legal en https://lacabrera.es/aviso-legal (contenido no revisado).', 'Página municipal de deportes con instalaciones, actividades y tarjetas de eventos (p. ej. ''XXII TCS Subida a La Cabrera'', torneo de pádel) sin fechas visibles; horarios publicados como imágenes.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'bustarviejo'), 'Agenda del Ayuntamiento de Bustarviejo (The Events Calendar)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.ayuntamientodebustarviejo.org/agenda/', 'API_WORDPRESS_EVENTOS', 'https://www.ayuntamientodebustarviejo.org/wp-json/tribe/events/v1/events', 'SEMANAL', 'ALTA', 'Aviso legal en https://www.ayuntamientodebustarviejo.org/aviso-legal/ (contenido no revisado).', 'La API devuelve 9 eventos futuros (12-dic-2026 a 5-ene-2027: carrera navideña, baile, cuentacuentos, coro, pista de hielo, cabalgata) y el iCal https://www.ayuntamientodebustarviejo.org/?post_type=tribe_events&ical=1&eventDisplay=list devuelve 10 VEVENT. Campos de lugar vacíos; incluye alguna excursión fuera del municipio (Torrejón de Ardoz): filtrar.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'bustarviejo'), 'Actualidad del Ayuntamiento de Bustarviejo (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.ayuntamientodebustarviejo.org/actualidad/', 'RSS', 'https://www.ayuntamientodebustarviejo.org/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://www.ayuntamientodebustarviejo.org/aviso-legal/ (contenido no revisado).', 'RSS 2.0 válido ''Ayuntamiento de Bustarviejo'' con entradas de noviembre de 2026 (pleno de diciembre, concursos de Navidad, aprovechamiento micológico).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'bustarviejo'), 'Clubes deportivos de Bustarviejo', 'DEPORTES_MUNICIPAL', 'DEPORTES', 'https://www.ayuntamientodebustarviejo.org/clubes-deportivos/', 'MANUAL', NULL, 'IRREGULAR', 'ALTA', NULL, 'Directorio municipal de clubes; solo uno tiene web propia (club de parapente en clubparapentebustarviejo.weebly.com, no abierta), el resto solo email o teléfono. Existe además la sección /bustardeporte/ (no abierta).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'bustarviejo'), 'Canal de Telegram del Ayuntamiento de Bustarviejo', 'RED_SOCIAL', 'EVENTOS', 'https://t.me/ayuntamientobustarviejo', 'MANUAL', NULL, 'SEMANAL', 'ALTA', NULL, 'Enlace visto en el aviso de consentimiento de la web municipal; no se abrió el canal (red social, solo revisión manual).', FALSE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'miraflores-de-la-sierra'), 'Noticias del Ayuntamiento de Miraflores de la Sierra (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.mirafloresdelasierra.es/noticias/', 'RSS', 'https://www.mirafloresdelasierra.es/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://www.mirafloresdelasierra.es/aviso-legal/ (contenido no revisado). RIESGO ALTO: la portada contiene grandes bloques de spam de casinos/apuestas en italiano con enlaces externos (web probablemente comprometida). Validar cada ítem y descartar enlaces externos.', 'RSS 2.0 válido ''Miraflores de la Sierra'' con entradas del 30-nov al 9-dic-2026 (Rally Comunidad de Madrid, ''Miraflores brilla en Navidad''); en la parte revisada del feed no apareció spam. API de The Events Calendar responde con 0 eventos.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'miraflores-de-la-sierra'), 'Agenda del Ayuntamiento de Miraflores de la Sierra', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.mirafloresdelasierra.es/agenda/', 'HTML', NULL, 'IRREGULAR', 'ALTA', 'Mismo riesgo de spam que la portada del dominio (en esta página concreta no se vio).', 'Lista titulares de noticias e información sin fechas de evento; sin enlaces iCal/RSS propios. Requiere revisión manual.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'lozoyuela'), 'Noticias del Ayuntamiento de Lozoyuela-Navas-Sieteiglesias (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.lozoyuela.com/category/noticias/', 'RSS', 'https://www.lozoyuela.com/feed/', 'SEMANAL', 'ALTA', 'No se vio enlace a aviso legal en la portada.', 'RSS 2.0 válido ''Lozoyuela-Navas-Sieteiglesias'' con entradas del 2 al 10 de diciembre de 2026 (gimnasia rítmica navideña en el polideportivo, planes de la Casa de la Juventud). La web tiene categorías de deporte y cultura.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'lozoyuela'), 'Actividades municipales 2026/2027 de Lozoyuela-Navas-Sieteiglesias', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.lozoyuela.com/actividades-municipales/', 'MANUAL', NULL, 'IRREGULAR', 'ALTA', NULL, 'Anuncio de la temporada cultural 2026/2027 con plazos de inscripción y dossier PDF de horarios; es programación de cursos, no agenda de eventos puntuales.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'lozoyuela'), 'Agenda de Turismo de Lozoyuela', 'PORTAL_TURISMO', 'EVENTOS', 'https://turismolozoyuela.com/area/agenda', 'MANUAL', NULL, 'IRREGULAR', 'MEDIA', NULL, 'Enlazada como agenda municipal desde lozoyuela.com, pero al abrirla solo se obtuvo el título ''Aplicaciones Turisticas en Movilidad'' (contenido por JavaScript); no se pudo comprobar el gestor ni los eventos.', FALSE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'buitrago-del-lozoya'), 'Agenda del Ayuntamiento de Buitrago del Lozoya', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.buitrago.org/inicio/agenda', 'HTML', NULL, 'SEMANAL', 'ALTA', 'Aviso legal en https://www.buitrago.org/aviso-legal (contenido no revisado).', 'Agenda con eventos fechados y categoría (Programación Navidad 2-dic-2026 a 7-ene-2027, cine juvenil 11-dic, Belén Viviente 12-dic en Casa de la Cultura/pueblo). Sin exportación iCal; parámetros filter_from/filter_category (sitio aparentemente Joomla).', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'buitrago-del-lozoya'), 'Actualidad de Buitrago (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.buitrago.org/inicio/actualidad-de-buitrago', 'RSS', 'https://www.buitrago.org/inicio/actualidad-de-buitrago/?format=feed&type=rss', 'SEMANAL', 'ALTA', 'Aviso legal en https://www.buitrago.org/aviso-legal (contenido no revisado).', 'RSS 2.0 válido con entradas del 3 al 10 de diciembre de 2026 (taller de Navidad, excursión de patinaje, XIX San Silvestre de Buitrago). La web publica también feeds de tablón y empleo.', TRUE, DATE '2026-12-10'),
    ((SELECT id FROM municipio WHERE slug = 'rascafria'), 'Tablón y noticias del Ayuntamiento de Rascafría (RSS)', 'WEB_MUNICIPAL', 'EVENTOS', 'https://www.rascafria.org/category/entradas-anuncios/', 'RSS', 'https://www.rascafria.org/feed/', 'SEMANAL', 'ALTA', 'Aviso legal en https://www.rascafria.org/aviso-legal/ (contenido no revisado).', 'RSS 2.0 con entradas del 7 al 10 de diciembre de 2026 (III Mercadillo de segunda mano y artesanal, expedientes administrativos). El título del canal es anómalo (nombre de una entrada). La web no tiene agenda propia y remite a la de VisitMadrid.', TRUE, DATE '2026-12-10'),
    (NULL, 'Agenda de Turismo Sierra Norte de Madrid', 'PORTAL_TURISMO', 'EVENTOS', 'https://www.sierranortemadrid.org/agenda', 'RSS', 'https://www.sierranortemadrid.org/eventos/feed/', 'SEMANAL', 'ALTA', 'Titular: Mancomunidad de Servicios del Valle Norte del Lozoya. El aviso legal (https://www.sierranortemadrid.org/aviso-legal/) prohíbe copiar, distribuir o crear obras derivadas de sus contenidos sin consentimiento: usar solo datos básicos y enlazar al original.', 'Agenda de diciembre de 2026 con eventos fechados por municipio (sendas guiadas en La Cabrera y El Atazar, Pastolera de Braojos). Feed RSS de eventos del plugin Modern Events Calendar válido, aunque con pubDate vacíos y algún enlace inconsistente.', TRUE, DATE '2026-12-10'),
    (NULL, 'Agenda VisitMadrid (Turismo de la Comunidad de Madrid)', 'PORTAL_TURISMO', 'EVENTOS', 'https://www.visitmadrid.es/agenda-madrid', 'HTML', NULL, 'SEMANAL', 'ALTA', 'robots.txt permite rastrear todo salvo /my-itinerary/. Aviso legal en https://www.visitmadrid.es/aviso-legal (contenido no revisado).', 'Agenda regional con filtros de fecha, categoría y ''Población'' (183 actividades el 10-dic-2026). Incluye eventos de la zona, p. ej. el VII Cross ''Los 10.000 de la Dehesa'' de El Vellón (27-sep-2026). Sin RSS/iCal visible.', TRUE, DATE '2026-12-10'),
    (NULL, 'Buscador de actividades de la Comunidad de Madrid', 'OTRO', 'EVENTOS', 'https://www.comunidad.madrid/actividades', 'HTML', NULL, 'SEMANAL', 'ALTA', 'Aviso legal en https://www.comunidad.madrid/atencion-ciudadano/aviso-legal-privacidad (contenido no revisado).', 'Agenda oficial con filtro por municipio, tipo y fechas; la mayoría de actividades son de Madrid capital y grandes municipios. Sin iCal/API; el RSS general del portal no consta que cubra esta agenda. En datos.comunidad.madrid no se encontró un dataset de agenda de eventos (solo ''Agenda de Gobierno'').', TRUE, DATE '2026-12-10'),
    (NULL, 'Calendario de carreras populares de la Federación de Atletismo de Madrid', 'OTRO', 'DEPORTES', 'https://www.atletismomadrid.com/calendario/carreras-populares', 'HTML', NULL, 'MENSUAL', 'ALTA', 'Aviso legal en PDF enlazado en el pie (contenido no revisado).', 'Calendario oficial con fecha, nombre, localidad y tipo (ruta, cross, trail) y exportación a Excel por temporada. En 2026 no figura ninguna prueba en los 12 municipios (sí Patones y Cercedilla).', TRUE, DATE '2026-12-10'),
    (NULL, 'Carreras por montaña de la Federación Madrileña de Montañismo', 'OTRO', 'DEPORTES', 'https://fmm.es/carreras-por-montana/', 'HTML', NULL, 'MENSUAL', 'ALTA', 'Aviso legal en https://fmm.es/aviso-legal/ (contenido no revisado).', 'Sección enlazada desde una entrada de fmm.es (Gran Trail Peñalara, con salida en Miraflores de la Sierra); la sección en sí no se abrió.', FALSE, DATE '2026-12-10'),
    (NULL, 'Iberika Trail (circuito de trail en la zona norte)', 'ORGANIZADOR_CARRERAS', 'DEPORTES', 'https://www.iberikatrail.es/', 'HTML', NULL, 'MENSUAL', 'ALTA', 'El pie indica que los contenidos no pueden copiarse ni reproducirse sin permiso escrito de Enphorma: usar solo fecha, nombre y enlace.', 'Calendario con pruebas en El Molar (21-nov-2026), San Silvestre de Pedrezuela (19-dic-2026), Torrelaguna (31-ene-2027), San Agustín del Guadalix (18-abr-2027), Lozoyuela (30-may-2027) y La Cabrera (24-oct-2027). Inscripciones mayoritariamente en YouEvent.', TRUE, DATE '2026-12-10'),
    (NULL, 'YouEvent (plataforma de inscripciones deportivas)', 'PLATAFORMA_INSCRIPCION', 'DEPORTES', 'https://www.youevent.es/', 'MANUAL', NULL, 'IRREGULAR', 'MEDIA', NULL, 'Se presenta como ''portal de inscripciones deportivas'' y la usan las pruebas de Iberika Trail; el contenido obtenido es mínimo y no se pudo comprobar calendario público, filtros ni condiciones.', TRUE, DATE '2026-12-10'),
    (NULL, 'GoTrail: calendario de trail cerca de Torrelaguna', 'OTRO', 'DEPORTES', 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/torrelaguna', 'HTML', NULL, 'SEMANAL', 'BAJA', 'Pie con ''Todos los derechos reservados''; no se vio aviso legal ni condiciones de uso. Agregador no oficial: solo como señal, confirmar en el organizador.', 'Agregador con 31 pruebas cercanas (p. ej. Carrera la Cabrereña 20-dic-2026, Cross Solidario San Silvestre de San Agustín del Guadalix 27-dic-2026, Iberika Trail Torrelaguna 31-ene-2027). Existen páginas equivalentes por municipio; sin feed ni API.', TRUE, DATE '2026-12-10');

CREATE TABLE ejecucion_ingesta (
    id BIGSERIAL PRIMARY KEY,
    fuente_id BIGINT NOT NULL REFERENCES fuente_evento(id),
    iniciada_por VARCHAR(80) NOT NULL,
    iniciada_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    finalizada_en TIMESTAMPTZ,
    estado VARCHAR(20) NOT NULL DEFAULT 'EN_CURSO' CHECK (estado IN ('EN_CURSO', 'OK', 'ERROR')),
    recibidos INTEGER NOT NULL DEFAULT 0,
    nuevos INTEGER NOT NULL DEFAULT 0,
    duplicados INTEGER NOT NULL DEFAULT 0,
    descartados INTEGER NOT NULL DEFAULT 0,
    publicados INTEGER NOT NULL DEFAULT 0,
    error VARCHAR(500)
);
CREATE INDEX ix_ejecucion_ingesta_fuente ON ejecucion_ingesta (fuente_id, iniciada_en DESC);

CREATE TABLE candidato_evento (
    id BIGSERIAL PRIMARY KEY,
    origen VARCHAR(20) NOT NULL CHECK (origen IN ('INGESTA', 'PUBLICO')),
    fuente_id BIGINT REFERENCES fuente_evento(id),
    ejecucion_id BIGINT REFERENCES ejecucion_ingesta(id) ON DELETE SET NULL,
    -- Huella determinista (título normalizado + fecha + municipio o fuente) para no duplicar entre ejecuciones.
    huella CHAR(64) NOT NULL,
    id_externo VARCHAR(300),
    titulo VARCHAR(200) NOT NULL,
    descripcion VARCHAR(5000),
    municipio_id BIGINT REFERENCES municipio(id),
    fecha_inicio DATE,
    hora_inicio TIME,
    fecha_fin DATE,
    hora_fin TIME,
    lugar VARCHAR(200),
    direccion VARCHAR(300),
    gratuito BOOLEAN,
    precio VARCHAR(120),
    organizador VARCHAR(200),
    url_original VARCHAR(2000),
    estado_evento VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADO' CHECK (estado_evento IN ('PROGRAMADO', 'CANCELADO', 'APLAZADO', 'REPROGRAMADO')),
    calidad INTEGER NOT NULL DEFAULT 0 CHECK (calidad BETWEEN 0 AND 100),
    avisos VARCHAR(1000),
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE', 'APROBADO', 'RECHAZADO', 'DUPLICADO', 'CADUCADO')),
    motivo_revision VARCHAR(300),
    evento_id BIGINT REFERENCES evento(id) ON DELETE SET NULL,
    -- Solo envíos públicos: contacto para dudas, con consentimiento expreso. Nunca se publica.
    contacto_nombre VARCHAR(120),
    contacto_email VARCHAR(254),
    consentimiento_privacidad BOOLEAN,
    version_privacidad VARCHAR(20),
    recibido_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    revisado_en TIMESTAMPTZ,
    revisado_por VARCHAR(60),
    CONSTRAINT uq_candidato_evento_huella UNIQUE (huella),
    CONSTRAINT ck_candidato_evento_origen CHECK ((origen = 'INGESTA' AND fuente_id IS NOT NULL)
        OR (origen = 'PUBLICO' AND contacto_email IS NOT NULL AND consentimiento_privacidad)),
    CONSTRAINT ck_candidato_evento_fechas CHECK (fecha_fin IS NULL OR fecha_inicio IS NULL OR fecha_fin >= fecha_inicio)
);
CREATE UNIQUE INDEX uq_candidato_evento_externo ON candidato_evento (fuente_id, id_externo) WHERE id_externo IS NOT NULL;
CREATE INDEX ix_candidato_evento_estado ON candidato_evento (estado, fecha_inicio);
