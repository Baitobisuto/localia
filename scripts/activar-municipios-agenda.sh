#!/usr/bin/env bash
# Hace visibles en la agenda pública los eventos ya publicados por la ingesta automática. Lo ejecuta el propietario:
#
#   cd /srv/proyectos/proximolar && bash scripts/activar-municipios-agenda.sh
#
# Causa: V14 crea los municipios de la expansión INACTIVOS («el propietario los activa cuando tengan contenido útil») y la
# agenda pública solo muestra eventos de municipios activos. La ingesta publica en San Agustín, Venturada, Lozoyuela,
# Bustarviejo y Buitrago, que siguen inactivos: los eventos existen pero no se ven.
# Qué hace: activa SOLO los municipios inactivos que tienen eventos publicados vigentes o una fuente con publicación
# automática (para que lo que publique n8n después aparezca solo). Es lo mismo que activarlos desde el panel. No toca
# eventos, fuentes, ingesta, n8n, contenedores ni el frontend (la agenda es dinámica y sin caché). Activar un municipio no
# crea páginas vacías indexables: su guía y su directorio dan 404 sin comercios y su agenda solo se indexa con 3 eventos.
# Guarda backups/<fecha>-agenda/rollback.sql y verifica la API interna y la agenda pública.
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
TS=$(date +%Y%m%d-%H%M%S)
DIR="backups/$TS-agenda"
mkdir -p "$DIR"
exec > >(tee -a "$DIR/activacion.log") 2>&1
PG=(docker exec -i proximolar-postgres sh -c 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql)
falla() { printf '\nRESULTADO: FALLO · %s\n' "$*"; exit 1; }
for c in proximolar-postgres proximolar-backend proximolar-caddy; do
  [ "$(docker inspect -f '{{.State.Running}}' "$c" 2>/dev/null)" = true ] || falla "el contenedor $c no está en marcha"
done

echo "== Antes: eventos publicados vigentes por municipio"
"${PG[@]}" <<'SQL'
SELECT m.slug, m.activo, count(e.id) AS publicados_vigentes,
       (SELECT count(*) FROM fuente_evento f WHERE f.municipio_id = m.id AND f.publicacion_automatica) AS fuentes_automaticas
  FROM municipio m LEFT JOIN evento e ON e.municipio_id = m.id AND e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now()
 GROUP BY m.id ORDER BY m.orden, m.slug;
SQL
"${PG[@]}" -c "\copy (SELECT id, slug, activo FROM municipio) TO STDOUT WITH CSV" > "$DIR/municipios-antes.csv"

IDS=$("${PG[@]}" -At <<'SQL'
WITH activados AS (
  UPDATE municipio SET activo = TRUE
   WHERE NOT activo AND (id IN (SELECT municipio_id FROM evento WHERE estado_publicacion = 'PUBLICADO' AND fin_efectivo >= now())
                      OR id IN (SELECT municipio_id FROM fuente_evento WHERE publicacion_automatica AND municipio_id IS NOT NULL))
  RETURNING id)
SELECT string_agg(id::text, ',') FROM activados;
SQL
)
if [ -n "$IDS" ]; then
  printf 'UPDATE municipio SET activo = FALSE WHERE id IN (%s);\n' "$IDS" > "$DIR/rollback.sql"
  echo "municipios activados: $IDS · rollback: docker exec -i proximolar-postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\"' < $DIR/rollback.sql"
else
  echo "no había municipios que activar"
fi

echo "== Verificación"
ESPERADOS=$("${PG[@]}" -At -c "SELECT count(*) FROM evento e JOIN municipio m ON m.id = e.municipio_id WHERE e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now() AND e.fecha_inicio <= current_date + 30 AND m.activo")
OCULTOS=$("${PG[@]}" -At -c "SELECT count(*) FROM evento e JOIN municipio m ON m.id = e.municipio_id WHERE e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now() AND NOT m.activo")
INTERNA=$(docker exec proximolar-caddy wget -q -T 20 -O - "http://proximolar-backend:8080/api/eventos?tamano=100" 2>/dev/null | python3 -c 'import json,sys; print(json.load(sys.stdin)["total"])' || echo 0)
PUBLICA=$(curl -s --max-time 20 "https://api.proximolar.es/api/eventos?tamano=100" | python3 -c 'import json,sys; print(json.load(sys.stdin)["total"])' || echo 0)
# Cada evento se busca en la web por su enlace (/<municipio>/agenda/<slug>): ASCII, sin problemas de escapado HTML.
TITULOS=$(curl -s --max-time 20 "https://api.proximolar.es/api/eventos?tamano=100" | python3 -c 'import json,sys; [print("/%s/agenda/%s\t%s %s" % (e["municipio"]["slug"], e["slug"], e["fechaInicio"], e["titulo"])) for e in json.load(sys.stdin)["elementos"]]' || true)
WEB=$(curl -s --max-time 30 https://proximolar.es/agenda || true)
VISIBLES=0
while IFS=$'\t' read -r ruta _; do [ -n "$ruta" ] && grep -qF -- "$ruta" <<< "$WEB" && VISIBLES=$((VISIBLES + 1)); done <<< "$TITULOS"
echo "publicados próximos 30 días en municipios activos=$ESPERADOS · vigentes aún ocultos=$OCULTOS · API interna=$INTERNA · API pública=$PUBLICA · títulos visibles en /agenda=$VISIBLES"
printf '%s\n' "$TITULOS" | cut -f2 | sed 's/^/  · /'
[ "$OCULTOS" = 0 ] || falla "quedan $OCULTOS eventos publicados en municipios inactivos"
[ "$PUBLICA" -gt 0 ] || falla "la API pública sigue sin eventos"
DEBEN=$(( PUBLICA < 24 ? PUBLICA : 24 )) # /agenda muestra la primera página (24 eventos)
[ "$VISIBLES" -ge "$DEBEN" ] || falla "la agenda pública muestra $VISIBLES de $DEBEN eventos esperados (revisa la web)"
echo "RESULTADO: ÉXITO · la agenda pública muestra $VISIBLES eventos reales · log: $DIR/activacion.log"
