#!/usr/bin/env bash
# Despliegue de ProxiMolar en el homelab: copia de seguridad, backend nuevo con publicación automática, fuentes fiables
# habilitadas, primera ingesta y validación. Lo ejecuta el propietario en el host, desde la carpeta del proyecto:
#
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh
#
# Solo toca proximolar-backend (reconstruye y reinicia ese contenedor) y la base de datos de ProxiMolar. No toca Caddy,
# PostgreSQL (solo lo consulta y escribe datos), n8n, IAZUM ni otros servicios. No borra datos ni volúmenes. Genera
# backups/<fecha>/rollback.sh para deshacerlo. No imprime secretos.
set -euo pipefail
umask 077 # la copia contiene datos personales (envíos públicos) y hashes de administradores

cd "$(dirname "$0")/.."
TS=$(date +%Y%m%d-%H%M%S)
DIR="backups/$TS"
mkdir -p "$DIR"
exec > >(tee -a "$DIR/despliegue.log") 2>&1
COMPOSE=(docker compose -f compose.yml -f compose.override.yml)
PG=(docker exec -i proximolar-postgres sh -c 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql)
API_INTERNA=http://backend:8080/api
paso() { printf '\n== %s\n' "$*"; }
falla() { printf '\nERROR: %s\n' "$*"; exit 1; }

# Consulta interna al backend desde la red proximolar (Caddy trae wget de busybox; el backend no publica puertos).
interno() { docker exec proximolar-caddy wget -q -T 150 -O - "$@" 2>/dev/null; }

paso "0. Comprobaciones previas"
[ -f compose.yml ] && grep -q "proximolar-backend" compose.yml || falla "ejecuta el script desde la carpeta del proyecto (compose.yml)"
grep -q "DIAS_PUBLICACION_AUTOMATICA" backend/src/main/java/es/localia/plataforma/service/IngestaService.java \
  || falla "el código no incluye la publicación automática nueva: haz git pull o revisa la rama"
[ -e compose.override.yml ] && falla "ya existe compose.override.yml: revísalo a mano antes de seguir (no se sobrescribe)"
for c in proximolar-postgres proximolar-backend proximolar-caddy; do
  [ "$(docker inspect -f '{{.State.Running}}' "$c" 2>/dev/null)" = true ] || falla "el contenedor $c no está en marcha"
done
echo "commit: $(git rev-parse --short HEAD) ($(git log -1 --format=%s))"

paso "1. Copia de seguridad"
docker exec proximolar-postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$DIR/proximolar.dump"
docker exec -i proximolar-postgres pg_restore -l < "$DIR/proximolar.dump" > /dev/null || falla "la copia no es válida"
echo "base de datos: $DIR/proximolar.dump ($(du -h "$DIR/proximolar.dump" | cut -f1))"
"${PG[@]}" -c "\copy (SELECT id, activa, ingesta_habilitada, publicacion_automatica, estrategia, url_feed, frecuencia FROM fuente_evento) TO STDOUT WITH CSV" > "$DIR/fuentes-antes.csv"
IMAGEN=$(docker compose -f compose.yml config --images backend | head -1)
IMAGEN=${IMAGEN%%:*}
[ -n "$IMAGEN" ] || falla "no se pudo saber el nombre de la imagen del backend"
docker tag "$(docker inspect -f '{{.Image}}' proximolar-backend)" "$IMAGEN:rollback-$TS"
echo "imagen anterior del backend: $IMAGEN:rollback-$TS"
if docker inspect n8n > /dev/null 2>&1; then
  docker exec n8n n8n export:workflow --all --output=/tmp/proximolar-flujos-$TS.json > /dev/null 2>&1 \
    && docker cp "n8n:/tmp/proximolar-flujos-$TS.json" "$DIR/n8n-flujos.json" > /dev/null && echo "flujos de n8n: $DIR/n8n-flujos.json" \
    || echo "aviso: no se pudieron exportar los flujos de n8n (no bloquea: n8n no se modifica)"
fi

paso "2. Script de rollback"
cat > "$DIR/rollback.sh" <<ROLLBACK
#!/usr/bin/env bash
# Deshace el despliegue $TS: backend anterior sin publicación automática, fuentes como estaban y eventos publicados
# solos desde entonces archivados (no se borran). Para volver a la base de datos completa: pg_restore de proximolar.dump.
# Si entretanto se cambió a mano la verificación o la confianza de una fuente, la restauración de fuentes puede fallar
# (restricción ck_fuente_evento_publicacion) y no aplicar nada de SQL: en ese caso, ajusta esas fuentes en el panel.
set -euo pipefail
cd "\$(dirname "\$0")/../.."
docker tag "$IMAGEN:rollback-$TS" "$IMAGEN:latest"
rm -f compose.override.yml
docker compose -f compose.yml up -d --no-deps --no-build backend
docker exec -i proximolar-postgres sh -c 'psql -X -v ON_ERROR_STOP=1 -U "\$POSTGRES_USER" -d "\$POSTGRES_DB"' <<'SQL'
BEGIN;
CREATE TEMP TABLE antes (id BIGINT, activa BOOLEAN, ingesta_habilitada BOOLEAN, publicacion_automatica BOOLEAN, estrategia VARCHAR(30), url_feed VARCHAR(2000), frecuencia VARCHAR(20));
\copy antes FROM STDIN WITH CSV
$(cat "$DIR/fuentes-antes.csv")
\.
UPDATE fuente_evento f SET activa = a.activa, ingesta_habilitada = a.ingesta_habilitada, estrategia = a.estrategia, url_feed = a.url_feed,
       frecuencia = a.frecuencia, publicacion_automatica = a.publicacion_automatica FROM antes a WHERE f.id = a.id;
UPDATE evento SET estado_publicacion = 'ARCHIVADO' WHERE id IN (SELECT evento_id FROM candidato_evento
       WHERE evento_id IS NOT NULL AND revisado_por LIKE 'credencial:%' AND revisado_en >= TIMESTAMPTZ '$(date -Iseconds)');
COMMIT;
SQL
echo "Rollback $TS aplicado."
ROLLBACK
chmod +x "$DIR/rollback.sh"
echo "rollback: $DIR/rollback.sh"

paso "3. Backend nuevo con publicación automática (solo proximolar-backend)"
cat > compose.override.yml <<'YAML'
# Añadido por scripts/desplegar-produccion.sh: activa la política global de publicación automática del backend.
# Cada fuente necesita además estar verificada, con confianza ALTA y con publicación automática (ver docs/INGESTA_CALIDAD.md).
services:
  backend:
    environment:
      INGESTA_PUBLICACION_AUTOMATICA: "true"
      INGESTA_PAGINAS_ORIGINALES: "true"
      INGESTA_MAXIMO_PAGINAS: "8"
YAML
# Vuelve a la imagen anterior sin publicación automática si el backend nuevo no se construye, no arranca o no responde.
revertir_backend() {
  docker logs --tail 60 proximolar-backend 2>/dev/null || true
  echo "El backend nuevo no está operativo: se vuelve a la imagen anterior."
  rm -f compose.override.yml
  docker tag "$IMAGEN:rollback-$TS" "$IMAGEN:latest"
  docker compose -f compose.yml up -d --no-deps --no-build backend || true
  falla "despliegue revertido; revisa el log de arriba"
}
"${COMPOSE[@]}" build backend || revertir_backend
"${COMPOSE[@]}" up -d --no-deps backend || revertir_backend
for i in $(seq 1 60); do interno "$API_INTERNA/eventos?tamano=1" > /dev/null && break; sleep 3; done
interno "$API_INTERNA/eventos?tamano=1" > /dev/null || revertir_backend
docker exec proximolar-backend printenv INGESTA_PUBLICACION_AUTOMATICA | grep -qx true || revertir_backend
echo "backend en marcha con publicación automática"

paso "4. Fuentes fiables"
"${PG[@]}" <<'SQL'
BEGIN;
-- Agenda de Buitrago: su feed RSS oficial (Joomla) sustituye a la lectura HTML.
UPDATE fuente_evento SET estrategia = 'RSS', url_feed = 'https://www.buitrago.org/inicio/agenda?format=feed&type=rss'
 WHERE url = 'https://www.buitrago.org/inicio/agenda' AND estrategia = 'HTML';
-- Ingesta diaria de los feeds municipales que responden y tienen contenido propio (evaluación en docs/INGESTA_CALIDAD.md).
UPDATE fuente_evento SET activa = TRUE, ingesta_habilitada = TRUE, frecuencia = 'DIARIA'
 WHERE estrategia <> 'MANUAL' AND (url_feed IN ('https://elmolar.org/feed/', 'https://sanagustindelguadalix.net/feed/', 'https://venturada.org/feed/',
        'https://www.lozoyuela.com/feed/', 'https://www.ayuntamientodebustarviejo.org/feed/', 'https://www.lacabrera.es/feed/',
        'https://www.rascafria.org/feed/', 'https://www.buitrago.org/inicio/agenda?format=feed&type=rss', 'https://elmolar.org/wp-json/tribe/events/v1/events')
     OR url_feed LIKE 'https://www.ayuntamientodebustarviejo.org/wp-json/tribe/%'
     OR url_feed LIKE 'https://www.buitrago.org/inicio/actualidad-de-buitrago%');
-- Publicación automática: solo fuentes municipales verificadas y de confianza ALTA con eventos propios bien fechados.
-- El backend añade sus filtros (próximos 30 días, fecha y lugar fiables, sin duplicados) y excluye las fuentes con
-- RIESGO de seguridad anotado (El Molar: spam inyectado en la portada), que siguen pasando por revisión.
UPDATE fuente_evento SET publicacion_automatica = TRUE
 WHERE ingesta_habilitada AND verificada AND confianza = 'ALTA' AND COALESCE(restricciones, '') NOT LIKE '%RIESGO%'
   AND (url_feed IN ('https://sanagustindelguadalix.net/feed/', 'https://venturada.org/feed/', 'https://www.lozoyuela.com/feed/',
        'https://www.ayuntamientodebustarviejo.org/feed/', 'https://www.buitrago.org/inicio/agenda?format=feed&type=rss')
     OR url_feed LIKE 'https://www.ayuntamientodebustarviejo.org/wp-json/tribe/%');
COMMIT;
SELECT id, left(nombre, 55) AS fuente, estrategia, frecuencia, publicacion_automatica AS auto FROM fuente_evento WHERE ingesta_habilitada ORDER BY id;
SQL

paso "5. Primera ingesta (credencial temporal de un solo uso, revocada al terminar)"
TOKEN=$(head -c 32 /dev/urandom | base64 | tr '+/' '-_' | tr -d '=\n')
HASH=$(printf '%s' "$TOKEN" | sha256sum | cut -d' ' -f1)
revocar() { "${PG[@]}" -c "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE nombre = 'despliegue-$TS' AND activa" > /dev/null || true; }
trap revocar EXIT
"${PG[@]}" -c "INSERT INTO credencial_ingesta (nombre, hash_token, ambitos) VALUES ('despliegue-$TS', '$HASH', 'EJECUTAR')"
for id in $("${PG[@]}" -At -c "SELECT id FROM fuente_evento WHERE ingesta_habilitada AND activa ORDER BY id"); do
  r=$(docker exec -e T="$TOKEN" proximolar-caddy sh -c "wget -q -T 150 -O - --header \"Authorization: Bearer \$T\" --header 'Content-Type: application/json' \
      --post-data '{\"fuenteId\":$id}' $API_INTERNA/ingesta/ejecuciones" 2>&1) || r="sin respuesta o error HTTP (ver ejecuciones en el panel)"
  echo "fuente $id: $r"
done
revocar; trap - EXIT
echo "credencial temporal revocada"

paso "6. Validación"
"${PG[@]}" -v ts="$TS" <<'SQL'
SELECT count(*) AS publicados_proximos_30_dias FROM evento
 WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date AND fecha_inicio <= current_date + 30;
SELECT e.fecha_inicio, e.fecha_fin, left(e.titulo, 60) AS titulo, m.slug AS municipio FROM evento e JOIN municipio m ON m.id = e.municipio_id
 WHERE e.estado_publicacion = 'PUBLICADO' AND COALESCE(e.fecha_fin, e.fecha_inicio) >= current_date ORDER BY e.fecha_inicio;
SELECT count(*) AS publicados_caducados FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) < current_date;
SELECT count(*) AS posibles_duplicados FROM (SELECT 1 FROM evento WHERE estado_publicacion = 'PUBLICADO'
 GROUP BY municipio_id, fecha_inicio, lower(titulo) HAVING count(*) > 1) d;
SELECT estado, clasificacion, count(*) FROM candidato_evento GROUP BY 1, 2 ORDER BY 1, 2;
SELECT f.id, left(f.nombre, 40) AS fuente, x.estado, x.recibidos, x.nuevos, x.duplicados, x.descartados, x.publicados, left(x.error, 60) AS error
 FROM ejecucion_ingesta x JOIN fuente_evento f ON f.id = x.fuente_id WHERE x.iniciada_por = 'credencial:despliegue-' || :'ts' ORDER BY f.id;
SQL
echo "API pública: HTTP $(curl -s -o /dev/null -w '%{http_code}' https://api.proximolar.es/api/eventos) | web: HTTP $(curl -s -o /dev/null -w '%{http_code}' https://proximolar.es/agenda)"
if docker inspect n8n > /dev/null 2>&1; then
  echo "n8n PROXIMOLAR_API_URL=$(docker exec n8n printenv PROXIMOLAR_API_URL 2>/dev/null || echo '(sin definir)')"
  docker exec n8n n8n list:workflow 2>/dev/null | grep -i proximolar || echo "aviso: no se encontraron flujos de ProxiMolar en n8n"
fi
"${PG[@]}" -c "SELECT iniciada_por, max(iniciada_en) AS ultima FROM ejecucion_ingesta GROUP BY 1 ORDER BY 2 DESC LIMIT 5"

paso "7. Subir el código verificado a GitHub"
GIT_TERMINAL_PROMPT=0 git push origin HEAD:main || echo "aviso: no se pudo hacer push (el despliegue sigue siendo válido); repítelo con: git push origin HEAD:main"

paso "Fin"
echo "Log completo: $DIR/despliegue.log · rollback: bash $DIR/rollback.sh"
