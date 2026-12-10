-- Fase 4, hito C: agenda regional de eventos.
-- Solo estructura y taxonomía editorial de categorías: esta migración NO inserta eventos.
-- Fechas y horas se guardan en hora local de Madrid (como se anuncian); fin_efectivo es el instante en que el evento
-- deja de estar «próximo», calculado por el backend al guardar (no por un trigger) para mantener una única regla.

CREATE TABLE categoria_evento (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    slug VARCHAR(80) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    orden INTEGER NOT NULL DEFAULT 0,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO categoria_evento (nombre, slug, orden) VALUES
    ('Fiestas populares', 'fiestas', 10),
    ('Música y conciertos', 'musica', 20),
    ('Teatro y danza', 'teatro-y-danza', 30),
    ('Cine', 'cine', 40),
    ('Exposiciones', 'exposiciones', 50),
    ('Infantil y familiar', 'infantil', 60),
    ('Deporte', 'deporte', 70),
    ('Senderismo y naturaleza', 'naturaleza', 80),
    ('Gastronomía', 'gastronomia', 90),
    ('Mercados y ferias', 'mercados-y-ferias', 100),
    ('Talleres y formación', 'talleres', 110),
    ('Patrimonio y visitas guiadas', 'patrimonio', 120),
    ('Literatura y charlas', 'literatura-y-charlas', 130),
    ('Mayores', 'mayores', 140),
    ('Juventud', 'juventud', 150),
    ('Tradiciones y fiestas religiosas', 'tradiciones', 160),
    ('Otros', 'otros', 999);

CREATE TABLE evento (
    id BIGSERIAL PRIMARY KEY,
    municipio_id BIGINT NOT NULL REFERENCES municipio(id),
    categoria_evento_id BIGINT NOT NULL REFERENCES categoria_evento(id),
    titulo VARCHAR(200) NOT NULL,
    slug VARCHAR(180) NOT NULL CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    resumen VARCHAR(300),
    descripcion VARCHAR(5000),
    fecha_inicio DATE NOT NULL,
    hora_inicio TIME,
    fecha_fin DATE,
    hora_fin TIME,
    fin_efectivo TIMESTAMPTZ NOT NULL,
    lugar VARCHAR(200),
    direccion VARCHAR(300),
    latitud NUMERIC(9, 6) CHECK (latitud BETWEEN -90 AND 90),
    longitud NUMERIC(9, 6) CHECK (longitud BETWEEN -180 AND 180),
    -- NULL = no consta. TRUE solo si la fuente dice expresamente que es gratuito.
    gratuito BOOLEAN,
    precio VARCHAR(120),
    organizador VARCHAR(200),
    url_informacion VARCHAR(2000),
    url_entradas VARCHAR(2000),
    imagen_url VARCHAR(2000),
    imagen_credito VARCHAR(300),
    accesibilidad VARCHAR(500),
    estado_publicacion VARCHAR(20) NOT NULL DEFAULT 'BORRADOR' CHECK (estado_publicacion IN ('BORRADOR', 'PUBLICADO', 'ARCHIVADO')),
    estado_evento VARCHAR(20) NOT NULL DEFAULT 'PROGRAMADO' CHECK (estado_evento IN ('PROGRAMADO', 'CANCELADO', 'APLAZADO', 'REPROGRAMADO')),
    fecha_inicio_anterior DATE,
    nota_estado VARCHAR(300),
    -- Trazabilidad obligatoria: de dónde sale el evento y cuándo se consultó.
    fuente_nombre VARCHAR(200),
    fuente_url VARCHAR(2000),
    fecha_consulta DATE,
    origen VARCHAR(20) NOT NULL DEFAULT 'MANUAL' CHECK (origen IN ('MANUAL', 'INGESTA', 'SOLICITUD')),
    destacado BOOLEAN NOT NULL DEFAULT FALSE,
    eliminado_en TIMESTAMPTZ,
    creado_por VARCHAR(60),
    actualizado_por VARCHAR(60),
    publicado_en TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_evento_municipio_slug UNIQUE (municipio_id, slug),
    CONSTRAINT ck_evento_fechas CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio),
    CONSTRAINT ck_evento_horas CHECK (hora_fin IS NULL OR hora_inicio IS NOT NULL),
    CONSTRAINT ck_evento_coordenadas CHECK ((latitud IS NULL) = (longitud IS NULL)),
    CONSTRAINT ck_evento_publicado_con_fuente CHECK (estado_publicacion <> 'PUBLICADO' OR (fuente_url IS NOT NULL AND fecha_consulta IS NOT NULL)),
    CONSTRAINT ck_evento_eliminado_no_publicado CHECK (eliminado_en IS NULL OR estado_publicacion <> 'PUBLICADO'),
    CONSTRAINT ck_evento_reprogramado CHECK (estado_evento <> 'REPROGRAMADO' OR fecha_inicio_anterior IS NOT NULL)
);

CREATE INDEX ix_evento_publicados ON evento (fin_efectivo, fecha_inicio) WHERE estado_publicacion = 'PUBLICADO';
CREATE INDEX ix_evento_municipio_fecha ON evento (municipio_id, fecha_inicio);
CREATE INDEX ix_evento_categoria ON evento (categoria_evento_id);

CREATE TRIGGER trg_evento_updated_at BEFORE UPDATE ON evento
    FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();
