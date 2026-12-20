-- V24: carreras a pie con datos opcionales pendientes.
-- 1) La disciplina pasa a ser opcional: una carrera con identidad, fecha y lugar verificados no se excluye porque la
--    organización no haya publicado el tipo de terreno. NULL = no consta (nunca se deduce).
-- 2) exclusion_carrera: decisión editorial de que un evento deportivo detectado como carrera a pie no lo es. La
--    detección automática (solo lectura, por título) nunca lo vuelve a incluir mientras exista la exclusión.
ALTER TABLE carrera ALTER COLUMN disciplina DROP NOT NULL;

CREATE TABLE exclusion_carrera (
    evento_id BIGINT PRIMARY KEY REFERENCES evento(id) ON DELETE CASCADE,
    motivo VARCHAR(300) NOT NULL,
    creado_por VARCHAR(60) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
