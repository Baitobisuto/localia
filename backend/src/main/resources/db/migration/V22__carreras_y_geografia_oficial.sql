-- V22: vertical de carreras a pie (ProxiMolar Running). Solo estructura y geografía oficial; no inserta carreras.
-- 1) Geografía oficial del INE: 17 comunidades y 2 ciudades autónomas (CODAUTO) y 52 provincias (CPRO), comprobadas en la
--    «Relación de municipios y códigos por comunidades autónomas y provincias a 1 de enero de 2026»
--    (https://www.ine.es/daco/daco42/codmun/diccionario26.xlsx, consultada el 2026-12-20). El id es el código INE.
--    Las comunidades uniprovinciales comparten slug con su provincia: tienen una sola página (la de la provincia).
-- 2) municipio.codigo_ine (CPRO+CMUN, 5 cifras) y municipio.provincia_id: se rellenan solo los municipios existentes, cuyo
--    nombre coincide exactamente con el diccionario del INE. Columnas opcionales: un municipio nuevo sin código sigue siendo válido.
-- 3) Núcleos de población (localidades dentro de un municipio, como Mataelpino en El Boalo), solo si están documentados.
-- 4) Carrera = capa deportiva de una edición (un evento de la agenda, 1:1): disciplina, temáticas, inscripción, serie o
--    circuito y procedencia. Recorrido = opción de la edición (10K, corta, larga, marcha) con sus propios datos.
--    La URL pública de la edición sigue siendo la del evento: no cambia ninguna URL existente.
-- Reversión: las tablas nuevas y las columnas añadidas no las usa ningún código anterior; se pueden retirar con DROP sin
-- afectar a la agenda (ver docs/CARRERAS.md, «Reversión»).

CREATE TABLE comunidad_autonoma (
    id INTEGER PRIMARY KEY CHECK (id BETWEEN 1 AND 19),
    codigo_ine VARCHAR(2) NOT NULL UNIQUE CHECK (codigo_ine ~ '^[0-9]{2}$'),
    nombre VARCHAR(80) NOT NULL UNIQUE,
    slug VARCHAR(80) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$')
);

CREATE TABLE provincia (
    id INTEGER PRIMARY KEY CHECK (id BETWEEN 1 AND 52),
    codigo_ine VARCHAR(2) NOT NULL UNIQUE CHECK (codigo_ine ~ '^[0-9]{2}$'),
    comunidad_id INTEGER NOT NULL REFERENCES comunidad_autonoma(id),
    nombre VARCHAR(80) NOT NULL UNIQUE,
    slug VARCHAR(80) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    zona_horaria VARCHAR(40) NOT NULL DEFAULT 'Europe/Madrid' CHECK (zona_horaria IN ('Europe/Madrid', 'Atlantic/Canary'))
);

INSERT INTO comunidad_autonoma (id, codigo_ine, nombre, slug) VALUES
    (1, '01', 'Andalucía', 'andalucia'),
    (2, '02', 'Aragón', 'aragon'),
    (3, '03', 'Principado de Asturias', 'asturias'),
    (4, '04', 'Illes Balears', 'illes-balears'),
    (5, '05', 'Canarias', 'canarias'),
    (6, '06', 'Cantabria', 'cantabria'),
    (7, '07', 'Castilla y León', 'castilla-y-leon'),
    (8, '08', 'Castilla-La Mancha', 'castilla-la-mancha'),
    (9, '09', 'Cataluña', 'cataluna'),
    (10, '10', 'Comunitat Valenciana', 'comunitat-valenciana'),
    (11, '11', 'Extremadura', 'extremadura'),
    (12, '12', 'Galicia', 'galicia'),
    (13, '13', 'Comunidad de Madrid', 'madrid'),
    (14, '14', 'Región de Murcia', 'murcia'),
    (15, '15', 'Comunidad Foral de Navarra', 'navarra'),
    (16, '16', 'País Vasco', 'pais-vasco'),
    (17, '17', 'La Rioja', 'la-rioja'),
    (18, '18', 'Ceuta', 'ceuta'),
    (19, '19', 'Melilla', 'melilla');

INSERT INTO provincia (id, codigo_ine, comunidad_id, nombre, slug, zona_horaria) VALUES
    (1, '01', 16, 'Araba/Álava', 'alava', 'Europe/Madrid'),
    (2, '02', 8, 'Albacete', 'albacete', 'Europe/Madrid'),
    (3, '03', 10, 'Alicante/Alacant', 'alicante', 'Europe/Madrid'),
    (4, '04', 1, 'Almería', 'almeria', 'Europe/Madrid'),
    (5, '05', 7, 'Ávila', 'avila', 'Europe/Madrid'),
    (6, '06', 11, 'Badajoz', 'badajoz', 'Europe/Madrid'),
    (7, '07', 4, 'Illes Balears', 'illes-balears', 'Europe/Madrid'),
    (8, '08', 9, 'Barcelona', 'barcelona', 'Europe/Madrid'),
    (9, '09', 7, 'Burgos', 'burgos', 'Europe/Madrid'),
    (10, '10', 11, 'Cáceres', 'caceres', 'Europe/Madrid'),
    (11, '11', 1, 'Cádiz', 'cadiz', 'Europe/Madrid'),
    (12, '12', 10, 'Castellón/Castelló', 'castellon', 'Europe/Madrid'),
    (13, '13', 8, 'Ciudad Real', 'ciudad-real', 'Europe/Madrid'),
    (14, '14', 1, 'Córdoba', 'cordoba', 'Europe/Madrid'),
    (15, '15', 12, 'A Coruña', 'a-coruna', 'Europe/Madrid'),
    (16, '16', 8, 'Cuenca', 'cuenca', 'Europe/Madrid'),
    (17, '17', 9, 'Girona', 'girona', 'Europe/Madrid'),
    (18, '18', 1, 'Granada', 'granada', 'Europe/Madrid'),
    (19, '19', 8, 'Guadalajara', 'guadalajara', 'Europe/Madrid'),
    (20, '20', 16, 'Gipuzkoa', 'gipuzkoa', 'Europe/Madrid'),
    (21, '21', 1, 'Huelva', 'huelva', 'Europe/Madrid'),
    (22, '22', 2, 'Huesca', 'huesca', 'Europe/Madrid'),
    (23, '23', 1, 'Jaén', 'jaen', 'Europe/Madrid'),
    (24, '24', 7, 'León', 'leon', 'Europe/Madrid'),
    (25, '25', 9, 'Lleida', 'lleida', 'Europe/Madrid'),
    (26, '26', 17, 'La Rioja', 'la-rioja', 'Europe/Madrid'),
    (27, '27', 12, 'Lugo', 'lugo', 'Europe/Madrid'),
    (28, '28', 13, 'Madrid', 'madrid', 'Europe/Madrid'),
    (29, '29', 1, 'Málaga', 'malaga', 'Europe/Madrid'),
    (30, '30', 14, 'Murcia', 'murcia', 'Europe/Madrid'),
    (31, '31', 15, 'Navarra', 'navarra', 'Europe/Madrid'),
    (32, '32', 12, 'Ourense', 'ourense', 'Europe/Madrid'),
    (33, '33', 3, 'Asturias', 'asturias', 'Europe/Madrid'),
    (34, '34', 7, 'Palencia', 'palencia', 'Europe/Madrid'),
    (35, '35', 5, 'Las Palmas', 'las-palmas', 'Atlantic/Canary'),
    (36, '36', 12, 'Pontevedra', 'pontevedra', 'Europe/Madrid'),
    (37, '37', 7, 'Salamanca', 'salamanca', 'Europe/Madrid'),
    (38, '38', 5, 'Santa Cruz de Tenerife', 'santa-cruz-de-tenerife', 'Atlantic/Canary'),
    (39, '39', 6, 'Cantabria', 'cantabria', 'Europe/Madrid'),
    (40, '40', 7, 'Segovia', 'segovia', 'Europe/Madrid'),
    (41, '41', 1, 'Sevilla', 'sevilla', 'Europe/Madrid'),
    (42, '42', 7, 'Soria', 'soria', 'Europe/Madrid'),
    (43, '43', 9, 'Tarragona', 'tarragona', 'Europe/Madrid'),
    (44, '44', 2, 'Teruel', 'teruel', 'Europe/Madrid'),
    (45, '45', 8, 'Toledo', 'toledo', 'Europe/Madrid'),
    (46, '46', 10, 'Valencia/València', 'valencia', 'Europe/Madrid'),
    (47, '47', 7, 'Valladolid', 'valladolid', 'Europe/Madrid'),
    (48, '48', 16, 'Bizkaia', 'bizkaia', 'Europe/Madrid'),
    (49, '49', 7, 'Zamora', 'zamora', 'Europe/Madrid'),
    (50, '50', 2, 'Zaragoza', 'zaragoza', 'Europe/Madrid'),
    (51, '51', 18, 'Ceuta', 'ceuta', 'Europe/Madrid'),
    (52, '52', 19, 'Melilla', 'melilla', 'Europe/Madrid');

ALTER TABLE municipio
    ADD COLUMN codigo_ine VARCHAR(5) UNIQUE CHECK (codigo_ine ~ '^[0-9]{5}$'),
    ADD COLUMN provincia_id INTEGER REFERENCES provincia(id),
    ADD CONSTRAINT ck_municipio_codigo_provincia CHECK (codigo_ine IS NULL OR provincia_id IS NULL OR substring(codigo_ine, 1, 2)::INTEGER = provincia_id);

-- Códigos del diccionario del INE (2026) de los municipios ya registrados (todos de la provincia de Madrid).
UPDATE municipio m SET codigo_ine = v.codigo, provincia_id = 28
FROM (VALUES
    ('alameda-del-valle', '28003'),
    ('berzosa-del-lozoya', '28020'),
    ('braojos', '28024'),
    ('buitrago-del-lozoya', '28027'),
    ('bustarviejo', '28028'),
    ('cabanillas-de-la-sierra', '28029'),
    ('canencia', '28034'),
    ('cervera-de-buitrago', '28039'),
    ('el-atazar', '28016'),
    ('el-berrueco', '28021'),
    ('el-boalo', '28023'),
    ('el-molar', '28086'),
    ('el-vellon', '28168'),
    ('garganta-de-los-montes', '28062'),
    ('gargantilla-del-lozoya-y-pinilla-de-buitrago', '28063'),
    ('gascones', '28064'),
    ('guadalix-de-la-sierra', '28067'),
    ('horcajo-de-la-sierra-aoslos', '28070'),
    ('horcajuelo-de-la-sierra', '28071'),
    ('la-acebeda', '28001'),
    ('la-cabrera', '28030'),
    ('la-hiruela', '28069'),
    ('la-serna-del-monte', '28138'),
    ('lozoya', '28076'),
    ('lozoyuela', '28901'),
    ('madarcos', '28078'),
    ('manzanares-el-real', '28082'),
    ('miraflores-de-la-sierra', '28085'),
    ('montejo-de-la-sierra', '28088'),
    ('navalafuente', '28094'),
    ('navarredonda-y-san-mames', '28097'),
    ('patones', '28107'),
    ('pedrezuela', '28108'),
    ('pinilla-del-valle', '28112'),
    ('pinuecar-gandullas', '28114'),
    ('pradena-del-rincon', '28117'),
    ('puebla-de-la-sierra', '28118'),
    ('puentes-viejas', '28902'),
    ('rascafria', '28120'),
    ('reduena', '28121'),
    ('robledillo-de-la-jara', '28124'),
    ('robregordo', '28126'),
    ('san-agustin-del-guadalix', '28129'),
    ('somosierra', '28143'),
    ('soto-del-real', '28144'),
    ('talamanca-de-jarama', '28145'),
    ('torrelaguna', '28151'),
    ('torremocha-de-jarama', '28153'),
    ('valdemanco', '28158'),
    ('valdetorres-de-jarama', '28164'),
    ('venturada', '28169'),
    ('villavieja-del-lozoya', '28182')
) AS v(slug, codigo)
WHERE m.slug = v.slug AND m.codigo_ine IS NULL;

CREATE TABLE nucleo_poblacion (
    id BIGSERIAL PRIMARY KEY,
    municipio_id BIGINT NOT NULL REFERENCES municipio(id),
    nombre VARCHAR(120) NOT NULL,
    slug VARCHAR(120) NOT NULL CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    latitud NUMERIC(9, 6) CHECK (latitud BETWEEN -90 AND 90),
    longitud NUMERIC(9, 6) CHECK (longitud BETWEEN -180 AND 180),
    fuente_url VARCHAR(2000) NOT NULL,
    fecha_consulta DATE NOT NULL,
    CONSTRAINT uq_nucleo_municipio_slug UNIQUE (municipio_id, slug),
    CONSTRAINT ck_nucleo_coordenadas CHECK ((latitud IS NULL) = (longitud IS NULL))
);

-- Mataelpino: núcleo de El Boalo (V21 y su fuente). Sin coordenadas propias comprobadas: null.
INSERT INTO nucleo_poblacion (municipio_id, nombre, slug, fuente_url, fecha_consulta)
SELECT m.id, 'Mataelpino', 'mataelpino', 'https://es.wikipedia.org/wiki/El_Boalo', DATE '2026-12-17'
FROM municipio m WHERE m.slug = 'el-boalo'
  AND NOT EXISTS (SELECT 1 FROM nucleo_poblacion n WHERE n.municipio_id = m.id AND n.slug = 'mataelpino');

CREATE TABLE serie_carrera (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(160) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    organizador VARCHAR(200),
    url_oficial VARCHAR(2000),
    fuente_url VARCHAR(2000) NOT NULL,
    fecha_consulta DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE carrera (
    evento_id BIGINT PRIMARY KEY REFERENCES evento(id) ON DELETE CASCADE,
    serie_id BIGINT REFERENCES serie_carrera(id),
    nucleo_id BIGINT REFERENCES nucleo_poblacion(id),
    disciplina VARCHAR(20) NOT NULL CHECK (disciplina IN ('ASFALTO', 'TRAIL', 'CROSS', 'OBSTACULOS', 'PISTA', 'MIXTA')),
    -- Temáticas: TRUE solo si la fuente lo dice; FALSE = no consta.
    nocturna BOOLEAN NOT NULL DEFAULT FALSE,
    solidaria BOOLEAN NOT NULL DEFAULT FALSE,
    infantil BOOLEAN NOT NULL DEFAULT FALSE,
    san_silvestre BOOLEAN NOT NULL DEFAULT FALSE,
    -- TRUE solo si el organizador ha publicado la fecha de esta edición (nunca deducida de ediciones anteriores).
    fecha_confirmada BOOLEAN NOT NULL DEFAULT FALSE,
    estado_inscripcion VARCHAR(20) NOT NULL DEFAULT 'DESCONOCIDO'
        CHECK (estado_inscripcion IN ('DESCONOCIDO', 'PROXIMAMENTE', 'ABIERTA', 'CERRADA', 'COMPLETA')),
    inscripcion_abre DATE,
    inscripcion_cierra DATE,
    inscripcion_cierra_hora TIME,
    url_inscripcion VARCHAR(2000),
    url_reglamento VARCHAR(2000),
    url_resultados VARCHAR(2000),
    nota VARCHAR(300),
    fuente_url VARCHAR(2000) NOT NULL,
    fecha_verificacion DATE NOT NULL,
    actualizado_por VARCHAR(60),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_carrera_plazo CHECK (inscripcion_abre IS NULL OR inscripcion_cierra IS NULL OR inscripcion_cierra >= inscripcion_abre),
    CONSTRAINT ck_carrera_hora_cierre CHECK (inscripcion_cierra_hora IS NULL OR inscripcion_cierra IS NOT NULL)
);

CREATE TABLE recorrido_carrera (
    id BIGSERIAL PRIMARY KEY,
    evento_id BIGINT NOT NULL REFERENCES carrera(evento_id) ON DELETE CASCADE,
    nombre VARCHAR(120) NOT NULL,
    orden INTEGER NOT NULL DEFAULT 0,
    -- MARCHA: opción no competitiva a pie; se muestra en la ficha pero no cuenta como carrera en filtros ni comparador.
    modalidad VARCHAR(12) NOT NULL DEFAULT 'CARRERA' CHECK (modalidad IN ('CARRERA', 'MARCHA')),
    distancia_m INTEGER CHECK (distancia_m BETWEEN 100 AND 400000),
    desnivel_positivo_m INTEGER CHECK (desnivel_positivo_m BETWEEN 0 AND 30000),
    hora_salida TIME,
    precio_min NUMERIC(7, 2) CHECK (precio_min >= 0),
    precio_max NUMERIC(7, 2),
    nota_precio VARCHAR(300),
    terreno VARCHAR(120),
    url_gpx VARCHAR(2000),
    nota VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_recorrido_nombre UNIQUE (evento_id, nombre),
    CONSTRAINT ck_recorrido_precio CHECK (precio_max IS NULL OR (precio_min IS NOT NULL AND precio_max >= precio_min))
);

CREATE INDEX ix_provincia_comunidad ON provincia (comunidad_id);
CREATE INDEX ix_municipio_provincia ON municipio (provincia_id);
CREATE INDEX ix_carrera_serie ON carrera (serie_id);
CREATE INDEX ix_recorrido_evento ON recorrido_carrera (evento_id);

CREATE TRIGGER trg_serie_carrera_updated_at BEFORE UPDATE ON serie_carrera FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();
CREATE TRIGGER trg_carrera_updated_at BEFORE UPDATE ON carrera FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();
CREATE TRIGGER trg_recorrido_carrera_updated_at BEFORE UPDATE ON recorrido_carrera FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();
