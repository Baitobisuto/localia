-- V26: registro de fuentes de la vertical de carreras en el mismo registro de la ingesta (fuente_evento).
-- vertical: AGENDA (todas las existentes) o CARRERAS. ambito_territorial y comunidad/provincia permiten fuentes
-- supramunicipales (federaciones, circuitos) sin municipio propio; el municipio de cada carrera se resuelve después
-- contra municipio_ine y siempre con revisión.
-- Fuentes insertadas: solo las VERIFICADAS en datos/carreras/fuentes-carreras-verificacion.json (identidad por título y
-- dominio, robots.txt permite la ruta). Estrategia MANUAL e ingesta deshabilitada: falta revisar condiciones de uso y
-- localizar un formato estructurado (ICS, RSS, JSON-LD). Activarlas es una decisión del propietario.
ALTER TABLE fuente_evento
    ADD COLUMN vertical VARCHAR(20) NOT NULL DEFAULT 'AGENDA' CHECK (vertical IN ('AGENDA', 'CARRERAS')),
    ADD COLUMN ambito_territorial VARCHAR(20) CHECK (ambito_territorial IN ('MUNICIPAL', 'PROVINCIAL', 'AUTONOMICO', 'NACIONAL')),
    ADD COLUMN comunidad_id INTEGER REFERENCES comunidad_autonoma(id),
    ADD COLUMN provincia_id INTEGER REFERENCES provincia(id);
CREATE INDEX ix_fuente_evento_vertical ON fuente_evento (vertical);

INSERT INTO fuente_evento (nombre, url, ambito_territorial, comunidad_id, evidencia, tipo, grupo, estrategia, frecuencia, confianza,
                           restricciones, verificada, fecha_revision, activa, ingesta_habilitada, publicacion_automatica, vertical)
SELECT v.nombre, v.url, v.ambito, v.comunidad, v.evidencia, 'FEDERACION_DEPORTIVA', 'DEPORTES', 'MANUAL', 'MENSUAL', 'ALTA',
       'Condiciones de uso y licencia de los datos sin revisar: no activar la ingesta hasta revisarlas.', TRUE, DATE '2026-12-20',
       TRUE, FALSE, FALSE, 'CARRERAS'
FROM (VALUES
    ('Real Federación Española de Atletismo (calendario)', 'https://atletismorfea.es/calendario', 'NACIONAL', NULL::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://atletismorfea.es/calendario, título «Calendario | RFEA», robots.txt: permite la ruta.'),
    ('Federación Aragonesa de Atletismo', 'https://www.federacionaragonesadeatletismo.com/', 'AUTONOMICO', 2::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.federacionaragonesadeatletismo.com/, título «Federación Aragonesa de Atletismo - Atletismo Aragonés», robots.txt: permite la ruta.'),
    ('Federación de Atletismo de Castilla-La Mancha', 'https://www.faclm.com/', 'AUTONOMICO', 8::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.faclm.com/, título «FACLM | Federaci&oacute;n de Atletismo de Castilla-La Mancha», robots.txt: robots.txt no disponible (404).'),
    ('Federació Catalana d''Atletisme', 'https://fcatletisme.cat/', 'AUTONOMICO', 9::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://fcatletisme.cat/, título «FEDERACIÓ CATALANA ATLETISME - Federació Catalana Atletisme», robots.txt: permite la ruta.'),
    ('Federació d''Atletisme de la Comunitat Valenciana', 'https://www.facv.es/home/', 'AUTONOMICO', 10::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.facv.es/home/, título «FEDERACIÓN DE ATLETISMO DE LA COMUNIDAD VALENCIANA», robots.txt: robots.txt no disponible (404).'),
    ('Federación Galega de Atletismo', 'https://atletismo.gal/', 'AUTONOMICO', 12::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://atletismo.gal/, título «Inicio - Federación Galega de Atletismo», robots.txt: robots.txt no disponible (404).'),
    ('Federación de Atletismo de Madrid', 'https://www.atletismomadrid.com/', 'AUTONOMICO', 13::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.atletismomadrid.com/, título «FAM», robots.txt: permite la ruta.'),
    ('Federación de Atletismo de la Región de Murcia', 'https://www.famu.es/', 'AUTONOMICO', 14::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.famu.es/, título «FAMU &#8211; Federación de Atletismo de la Región de Murcia», robots.txt: permite la ruta.'),
    ('Federación Navarra de Atletismo', 'https://www.fnaf.es/', 'AUTONOMICO', 15::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://www.fnaf.es/, título «Federación Navarra de Atletismo», robots.txt: robots.txt no disponible (404).'),
    ('Federación Española de Deportes de Montaña y Escalada (carreras por montaña)', 'https://fedme.es/', 'NACIONAL', NULL::INTEGER, 'Comprobada el 2026-12-20 con scripts/verificar-fuentes-carreras.mjs: HTTP 200 en https://fedme.es/, título «FEDME - Federación Española de Deportes de Montaña y Escalada», robots.txt: permite la ruta.')
) AS v(nombre, url, ambito, comunidad, evidencia)
WHERE NOT EXISTS (SELECT 1 FROM fuente_evento f WHERE f.url = v.url);
