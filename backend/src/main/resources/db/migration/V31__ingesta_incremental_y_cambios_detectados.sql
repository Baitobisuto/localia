-- V31: ingesta incremental y cambios detectados en eventos ya aprobados. Solo añade columnas que admiten null: no cambia
-- ningún dato existente ni el comportamiento de la guía o la agenda.
--   · fuente_evento.huella_contenido: SHA-256 de los eventos extraídos en la última ejecución correcta. Si la fuente devuelve
--     exactamente lo mismo, la ingesta programada no vuelve a procesarlo (como máximo durante 7 días; las ejecuciones
--     manuales desde el panel siempre procesan).
--   · candidato_evento.cambio_detectado(_en): cuando un elemento ya APROBADO vuelve a llegar de su fuente con otra fecha de
--     inicio, o como cancelado o aplazado, se anota aquí para revisión. Nunca se cambia el evento publicado automáticamente.
-- Reversión: las columnas pueden quedarse (nadie las exige); para retirarlas, una migración nueva con DROP COLUMN.
ALTER TABLE fuente_evento ADD COLUMN huella_contenido CHAR(64);
ALTER TABLE candidato_evento ADD COLUMN cambio_detectado VARCHAR(500);
ALTER TABLE candidato_evento ADD COLUMN cambio_detectado_en TIMESTAMPTZ;
CREATE INDEX ix_candidato_evento_cambio ON candidato_evento (evento_id) WHERE cambio_detectado IS NOT NULL;
