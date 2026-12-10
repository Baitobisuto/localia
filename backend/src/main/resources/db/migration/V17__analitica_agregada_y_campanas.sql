-- Fase 4, hito E: analítica agregada sin datos personales y campañas de promoción sin cobro.
-- metrica_diaria solo guarda contadores por día y dimensión: ni IP, ni agente de usuario, ni ruta completa, ni texto
-- buscado, ni identificadores de visitante. No se insertan datos: las métricas nacen vacías.

CREATE TABLE campana_promocion (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(160) NOT NULL,
    -- EDITORIAL: recomendación propia; PROMOCION: promoción gratuita a un negocio o evento;
    -- PATROCINADO: reservado para un futuro patrocinio (se etiqueta siempre como «Patrocinado»). Sin importes ni cobros.
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('EDITORIAL', 'PROMOCION', 'PATROCINADO')),
    comercio_id BIGINT REFERENCES comercio(id) ON DELETE CASCADE,
    evento_id BIGINT REFERENCES evento(id) ON DELETE CASCADE,
    ubicacion VARCHAR(20) NOT NULL CHECK (ubicacion IN ('INICIO', 'MUNICIPIO', 'CATEGORIA', 'AGENDA')),
    municipio_id BIGINT REFERENCES municipio(id),
    categoria_id BIGINT REFERENCES categoria(id),
    prioridad INTEGER NOT NULL DEFAULT 50 CHECK (prioridad BETWEEN 0 AND 100),
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT FALSE,
    notas VARCHAR(1000),
    creada_por VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_campana_objetivo CHECK (num_nonnulls(comercio_id, evento_id) = 1),
    CONSTRAINT ck_campana_fechas CHECK (fecha_fin >= fecha_inicio AND fecha_fin <= fecha_inicio + 366),
    CONSTRAINT ck_campana_municipio CHECK (ubicacion <> 'MUNICIPIO' OR municipio_id IS NOT NULL),
    CONSTRAINT ck_campana_categoria CHECK (ubicacion <> 'CATEGORIA' OR categoria_id IS NOT NULL),
    CONSTRAINT ck_campana_agenda CHECK (ubicacion <> 'AGENDA' OR evento_id IS NOT NULL)
);

CREATE INDEX ix_campana_vigente ON campana_promocion (ubicacion, fecha_inicio, fecha_fin) WHERE activa;

CREATE TRIGGER trg_campana_promocion_updated_at BEFORE UPDATE ON campana_promocion
    FOR EACH ROW EXECUTE FUNCTION actualizar_updated_at();

CREATE TABLE metrica_diaria (
    id BIGSERIAL PRIMARY KEY,
    fecha DATE NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('VISTA_PAGINA', 'VISTA_COMERCIO', 'VISTA_EVENTO', 'VISTA_MUNICIPIO', 'BUSQUEDA',
        'CLIC_LLAMAR', 'CLIC_WHATSAPP', 'CLIC_COMO_LLEGAR', 'CLIC_WEB', 'CLIC_INSCRIPCION', 'CLIC_COMPARTIR', 'IMPRESION_PROMOCION')),
    comercio_id BIGINT REFERENCES comercio(id) ON DELETE CASCADE,
    evento_id BIGINT REFERENCES evento(id) ON DELETE CASCADE,
    municipio_id BIGINT REFERENCES municipio(id) ON DELETE CASCADE,
    categoria_id BIGINT REFERENCES categoria(id) ON DELETE CASCADE,
    campana_id BIGINT REFERENCES campana_promocion(id) ON DELETE CASCADE,
    -- Canal de llegada declarado en el enlace (?o=whatsapp…), de una lista cerrada; nunca el referer completo.
    origen VARCHAR(20) NOT NULL DEFAULT 'directo' CHECK (origen IN ('directo', 'whatsapp', 'facebook', 'instagram', 'qr', 'cartel', 'boletin', 'otro')),
    -- Tráfico de previsualizaciones, desarrollo o pruebas: nunca se mezcla con las métricas de producción.
    prueba BOOLEAN NOT NULL DEFAULT FALSE,
    total INTEGER NOT NULL DEFAULT 0 CHECK (total >= 0),
    CONSTRAINT uq_metrica_diaria UNIQUE NULLS NOT DISTINCT (fecha, tipo, comercio_id, evento_id, municipio_id, categoria_id, campana_id, origen, prueba)
);

CREATE INDEX ix_metrica_fecha ON metrica_diaria (fecha) WHERE NOT prueba;
CREATE INDEX ix_metrica_comercio ON metrica_diaria (comercio_id, fecha) WHERE comercio_id IS NOT NULL;
CREATE INDEX ix_metrica_evento ON metrica_diaria (evento_id, fecha) WHERE evento_id IS NOT NULL;
CREATE INDEX ix_metrica_campana ON metrica_diaria (campana_id, fecha) WHERE campana_id IS NOT NULL;
