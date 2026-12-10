-- Fase final: calidad de la ingesta. Migración ADITIVA (solo columnas nulas e índices nuevos; no cambia datos existentes).
-- Separa en candidato_evento las SUGERENCIAS del clasificador determinista (clasificación, municipio y categoría sugeridos,
-- fecha detectada en el texto) de los datos extraídos de la fuente, y guarda la evidencia de extracción para el revisor.
-- No se reutilizan avisos/motivo_revision porque son texto libre: no permiten filtrar por clasificación ni distinguir
-- sugerencia de dato extraído. Los candidatos anteriores quedan con clasificacion NULL («sin clasificar») hasta que el
-- administrador los reclasifique desde el panel (POST /api/admin/candidatos/reclasificar).

ALTER TABLE candidato_evento
    ADD COLUMN clasificacion VARCHAR(30) CHECK (clasificacion IN ('PROXIMO_EVENTO', 'EVENTO_PASADO', 'AVISO_ADMINISTRATIVO',
        'NOTICIA_GENERAL', 'FUERA_DE_AREA', 'REVISION_MANUAL')),
    ADD COLUMN motivo_clasificacion VARCHAR(500),
    -- Sugerencias: nunca se copian solas al evento; el administrador las confirma al aprobar.
    ADD COLUMN municipio_sugerido_id BIGINT REFERENCES municipio(id),
    ADD COLUMN categoria_sugerida_id BIGINT REFERENCES categoria_evento(id),
    -- Fecha mencionada en el texto (p. ej. «12 de diciembre» en un RSS). NO es fecha_inicio: es una pista para revisar.
    ADD COLUMN fecha_detectada DATE,
    -- Evidencia de extracción: fecha de publicación del artículo en el origen (pubDate), estrategia usada y fragmento.
    ADD COLUMN fecha_publicacion_origen TIMESTAMPTZ,
    ADD COLUMN estrategia_extraccion VARCHAR(30),
    ADD COLUMN fragmento_evidencia VARCHAR(300);

CREATE INDEX ix_candidato_evento_clasificacion ON candidato_evento (clasificacion, estado);
CREATE INDEX ix_candidato_evento_fuente ON candidato_evento (fuente_id, estado);
