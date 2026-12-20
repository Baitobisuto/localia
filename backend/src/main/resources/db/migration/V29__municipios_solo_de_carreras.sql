-- V29: municipios solo de carreras. ProxiMolar publica carreras verificadas de toda España, pero su guía local y su agenda
-- siguen siendo las del norte de Madrid. Un municipio con ámbito CARRERAS:
--   · aparece en /carreras (índice, landings, búsqueda) y en la ficha de cada carrera (/{municipio}/agenda/{evento});
--   · no aparece en /api/municipios (inicio, pueblos, filtros, formulario de envío), en la agenda pública, en el resumen de
--     la agenda ni en el ámbito de la ingesta de eventos. Su guía y su agenda municipal responden 404 (sin páginas vacías).
-- Los municipios existentes quedan en GUIA (valor por defecto): nada cambia para ellos.
-- Altas: los municipios de las carreras verificadas el 2026-12-20 (datos/deportes/eventos-deportivos-2026-12.json), con
-- nombre, código y provincia del diccionario oficial del INE (municipio_ine, V25). Nacen inactivos, como cualquier alta: la
-- revisión editorial del despliegue los activa cuando publica su primera carrera. Sin coordenadas: no hay una fuente
-- trazable cargada (quedan fuera de la búsqueda por radio, nunca con una posición inventada). Las altas son idempotentes.
-- Reversión: UPDATE municipio SET activo = FALSE WHERE ambito = 'CARRERAS' oculta sus carreras sin borrar nada.
ALTER TABLE municipio ADD COLUMN ambito VARCHAR(10) NOT NULL DEFAULT 'GUIA' CHECK (ambito IN ('GUIA', 'CARRERAS'));

INSERT INTO municipio (nombre, slug, activo, ambito, codigo_ine, provincia_id, fuente_datos_url, fecha_consulta_datos, orden)
SELECT i.nombre, i.slug, FALSE, 'CARRERAS', i.codigo_ine, i.provincia_id, 'https://www.ine.es/daco/daco42/codmun/diccionario26.xlsx', DATE '2026-12-20', 1000
FROM municipio_ine i
WHERE i.codigo_ine IN (
        '28079', -- Madrid
        '28092', -- Móstoles
        '28161', -- Valdemoro
        '28065', -- Getafe
        '08019', -- Barcelona
        '46250', -- València
        '41091', -- Sevilla
        '50297', -- Zaragoza
        '33024'  -- Gijón
    )
  AND NOT EXISTS (SELECT 1 FROM municipio m WHERE m.codigo_ine = i.codigo_ine OR m.slug = i.slug);
