# Base de datos

PostgreSQL 17. El esquema solo cambia con migraciones Flyway versionadas (`backend/src/main/resources/db/migration`) y Hibernate
valida el mapeo al arrancar (`ddl-auto=validate`). **Nunca** se editan migraciones aplicadas ni se usa `flyway repair` para ocultar
diferencias. V1–V11 estaban en producción al empezar la fase 4; V12–V17 son nuevas y **aditivas** (ninguna borra ni renombra
columnas existentes, solo añade columnas con nulos o con valor por defecto, tablas y restricciones).

## Migraciones de la fase 4

| Versión | Contenido | Datos que inserta |
|---|---|---|
| V12 `administracion_y_auditoria` | `administrador`, `sesion_administrador`, `auditoria_administracion`, `credencial_ingesta` | Ninguno (sin administrador ni contraseña por defecto) |
| V13 `gestion_catalogo_y_moderacion` | `comercio.eliminado_en` y `facebook`; `redireccion_comercio`; `horario_especial_comercio`; `subcategoria`; `categoria.orden`/descripción; campos editoriales de `municipio`; `imagen_comercio.autorizacion_publicacion`; `imagen_subida`; revisión de solicitudes (`motivo`, `ficha_slug`, `nota_interna`, `revisada_*`, `comercio_id`) | Subcategorías a partir de las ya usadas |
| V14 `municipios_norte_de_madrid` | — | 12 municipios del norte de Madrid **inactivos** (no se muestran hasta activarlos) |
| V15 `agenda_de_eventos` | `categoria_evento`, `evento` (con CHECK: publicado ⇒ fuente; eliminado ⇒ no publicado; REPROGRAMADO ⇒ fecha anterior) | 17 categorías de evento; **0 eventos** |
| V16 `fuentes_e_ingesta_de_eventos` | `fuente_evento`, `ejecucion_ingesta`, `candidato_evento` | 35 fuentes investigadas (`datos/fuentes-eventos-2026-12.json`), **ninguna con ingesta ni publicación automática** |
| V17 `analitica_agregada_y_campanas` | `campana_promocion`, `metrica_diaria` (`UNIQUE NULLS NOT DISTINCT`) | Ninguno (no se generan visitas) |

## Tablas nuevas, en una línea

- `administrador`: usuario, nombre visible, hash BCrypt, intentos fallidos, bloqueo temporal, `debe_cambiar_contrasena`.
- `sesion_administrador`: huella SHA-256 del token, creación, última actividad, expiración, revocación.
- `auditoria_administracion`: quién, qué acción, sobre qué entidad, cuándo y detalle (sin contraseñas ni tokens).
- `credencial_ingesta`: nombre, huella del token, ámbitos (`EJECUTAR`, `CANDIDATOS`, `LEER_INFORMES`), último uso, revocación.
- `redireccion_comercio`: slug antiguo → ficha vigente (308 en la web pública).
- `horario_especial_comercio`: cierres y horarios de festivos por rango de fechas.
- `imagen_subida`: fotos subidas desde el panel pendientes de aprobación, con autoría y autorización.
- `evento`: fecha/hora local, `fin_efectivo`, estado del evento (PROGRAMADO, CANCELADO, APLAZADO, REPROGRAMADO),
  estado de publicación (BORRADOR, PUBLICADO, ARCHIVADO), fuente y fecha de consulta, origen (MANUAL, INGESTA, SOLICITUD).
- `fuente_evento`: estrategia (ICAL, API_WORDPRESS_EVENTOS, RSS, HTML, MANUAL), frecuencia, confianza, evidencia, flags de ingesta.
- `ejecucion_ingesta`: cada ejecución con contadores y error.
- `candidato_evento`: evento propuesto por ingesta o por el público, con huella única, calidad 0–100, avisos y estado de revisión.
  Los datos de contacto de propuestas públicas solo se ven en el panel.
- `campana_promocion`: negocio **o** evento, ubicación, ámbito, prioridad, fechas, activa/pausada. Sin importes.
- `metrica_diaria`: contador por (fecha, tipo, negocio, evento, municipio, categoría, campaña, origen, prueba). Sin datos personales.

## Rollback

Las migraciones son aditivas: la versión anterior del backend (ce31609) puede arrancar contra el esquema V17, porque Flyway ignora
las migraciones futuras y Hibernate solo valida las columnas que conoce. El ensayo está automatizado en
`scripts/probar-rollback.sh` (requiere Docker en el host de desarrollo; **no se ha podido ejecutar en este entorno**). El
procedimiento completo está en `DESPLIEGUE.md` §5.

## Copias de seguridad

Antes de desplegar V12–V17 en producción: `pg_dump -Fc` de la base y copia del volumen `MEDIA_DIR` (a partir de V13). Ver
`MANTENIMIENTO.md`.
