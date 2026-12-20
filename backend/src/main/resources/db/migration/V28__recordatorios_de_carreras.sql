-- V28: recordatorios de carreras por email con doble confirmación (opt-in), baja en un clic e historial de envíos.
-- Solo se guarda lo imprescindible: el email (se borra al darse de baja), su huella para evitar duplicados, los tipos
-- elegidos y el texto de consentimiento aceptado. Los tokens se guardan como huella SHA-256, nunca en claro.
-- La entrega real está desactivada: el modo por defecto es SIMULADO (ver localia.recordatorios.*).
CREATE TABLE suscripcion_recordatorio (
    id BIGSERIAL PRIMARY KEY,
    evento_id BIGINT NOT NULL REFERENCES evento(id) ON DELETE CASCADE,
    email VARCHAR(254),
    email_huella CHAR(64) NOT NULL,
    tipos VARCHAR(120) NOT NULL,
    estado VARCHAR(12) NOT NULL CHECK (estado IN ('PENDIENTE', 'CONFIRMADA', 'BAJA')),
    token_confirmacion CHAR(64),
    token_baja CHAR(64) NOT NULL UNIQUE,
    consentimiento VARCHAR(400) NOT NULL,
    -- Fecha y estado del evento cuando se confirmó o se avisó del último cambio (para detectar cambios confirmados).
    fecha_referencia DATE,
    estado_referencia VARCHAR(20),
    caduca_en TIMESTAMPTZ NOT NULL,
    ultima_confirmacion_enviada TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmada_en TIMESTAMPTZ,
    baja_en TIMESTAMPTZ,
    CONSTRAINT uq_suscripcion_evento_email UNIQUE (evento_id, email_huella),
    CONSTRAINT ck_suscripcion_email CHECK (estado = 'BAJA' OR email IS NOT NULL)
);
CREATE INDEX ix_suscripcion_confirmada ON suscripcion_recordatorio (estado) WHERE estado = 'CONFIRMADA';
CREATE UNIQUE INDEX ux_suscripcion_token_confirmacion ON suscripcion_recordatorio (token_confirmacion) WHERE token_confirmacion IS NOT NULL;

-- Cada aviso tiene una clave única (suscripción, tipo y momento objetivo): un mismo aviso nunca se envía dos veces.
CREATE TABLE envio_recordatorio (
    id BIGSERIAL PRIMARY KEY,
    suscripcion_id BIGINT NOT NULL REFERENCES suscripcion_recordatorio(id) ON DELETE CASCADE,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('CONFIRMACION', 'APERTURA', 'CIERRE_48H', 'CARRERA_7D', 'CARRERA_24H', 'CAMBIO')),
    clave VARCHAR(160) NOT NULL UNIQUE,
    estado VARCHAR(12) NOT NULL CHECK (estado IN ('PENDIENTE', 'SIMULADO', 'ENVIADO', 'ERROR', 'DESCARTADO')),
    intentos INTEGER NOT NULL DEFAULT 0,
    error VARCHAR(300),
    programado_para TIMESTAMPTZ NOT NULL,
    enviado_en TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_envio_recordatorio_pendiente ON envio_recordatorio (estado) WHERE estado IN ('PENDIENTE', 'ERROR');
