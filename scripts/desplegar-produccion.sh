#!/usr/bin/env bash
# Despliegue de ProxiMolar en el homelab. Lo ejecuta el propietario en el host, desde la carpeta del proyecto:
#
#   bash scripts/desplegar-produccion.sh                  (N8N_API_KEY=… delante solo si hay que activar el flujo de n8n)
#
# Se puede repetir tras un FALLO (p. ej. con N8N_API_KEY): reutiliza su propio compose.override.yml. El rollback que
# devuelve la imagen original es el de la PRIMERA ejecución (backups/<fecha más antigua>/rollback.sh).
#
# Pasos: 0) valida el Compose real del backend en marcha (con build o solo con image), sus variables, el código y n8n SIN
# modificar nada; 1) copia de seguridad e imagen exacta anterior; 2) rollback.sh; 3) construye una imagen versionada desde
# este workspace (docker build de backend/) y la despliega con un override del Compose real que solo cambia image y añade
# la publicación automática: variables, redes y volúmenes del Compose real se conservan (solo ese contenedor;
# vuelve a la imagen anterior si falla); 4) fuentes fiables; 5) primera ingesta; 6) n8n: activa solo el flujo de ingesta
# de ProxiMolar por su API, sin reiniciar n8n (IAZUM no se toca); 7) validación. Solo declara ÉXITO (y solo entonces hace
# git push) si la ingesta no falla, hay eventos publicados en los próximos 30 días y n8n queda listo. No borra datos ni
# volúmenes, no toca Caddy, PostgreSQL (solo datos), IAZUM ni otros servicios, y no imprime secretos.
set -euo pipefail
umask 077 # la copia contiene datos personales (envíos públicos) y hashes de administradores

REPO=$(cd "$(dirname "$0")/.." && pwd)
cd "$REPO"
TS=$(date +%Y%m%d-%H%M%S)
DIR="$REPO/backups/$TS"
mkdir -p "$DIR"
exec > >(tee -a "$DIR/despliegue.log") 2>&1
BACKEND=proximolar-backend
FLUJO="ProxiMolar · Ingesta programada de eventos"
PG=(docker exec -i proximolar-postgres sh -c 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql)
API_INTERNA=http://backend:8080/api
FALLOS=()
paso() { printf '\n== %s\n' "$*"; }
falla() { printf '\nERROR (no se ha modificado nada más): %s\n' "$*"; exit 1; }
anotar() { echo "FALLO: $*"; FALLOS+=("$*"); }
# Petición desde la red interna (Caddy trae wget de busybox; el backend y n8n no publican puertos).
interno() { docker exec proximolar-caddy wget -q -T 150 -O - "$@" 2>/dev/null; }
etiqueta() { docker inspect -f "{{index .Config.Labels \"com.docker.compose.$1\"}}" "$BACKEND"; }

paso "0. Validación previa (sin cambios en producción)"
command -v python3 > /dev/null || falla "hace falta python3 en el host para validar el Compose"
for c in proximolar-postgres "$BACKEND" proximolar-caddy; do
  [ "$(docker inspect -f '{{.State.Running}}' "$c" 2>/dev/null)" = true ] || falla "el contenedor $c no está en marcha"
done
# Compose REAL: el que creó el contenedor en marcha (etiquetas de Compose), no una copia.
PROYECTO=$(etiqueta project); WD=$(etiqueta project.working_dir); SERVICIO=$(etiqueta service); FICHEROS=$(etiqueta project.config_files)
[ -n "$PROYECTO" ] && [ -n "$WD" ] && [ "$SERVICIO" = backend ] && [ -n "$FICHEROS" ] || falla "$BACKEND no fue creado por Docker Compose (servicio backend)"
BASE=(docker compose -p "$PROYECTO" --project-directory "$WD")
OVERRIDE="$WD/compose.override.yml"
IFS=',' read -r -a LISTA <<< "$FICHEROS"
for f in "${LISTA[@]}"; do
  [ "$f" = "$OVERRIDE" ] && continue # el override de este script se gestiona aparte (repetición tras un FALLO)
  [ -f "$f" ] || falla "no existe el fichero de Compose $f"; BASE+=(-f "$f")
done
# Repetición: solo se acepta un override idéntico al que escribe este script.
if [ -e "$OVERRIDE" ] && ! grep -q "Añadido por scripts/desplegar-produccion.sh" "$OVERRIDE"; then falla "ya existe $OVERRIDE ajeno a este script: revísalo a mano"; fi
echo "Compose real: proyecto=$PROYECTO dir=$WD ficheros=$FICHEROS"
AVISOS=$("${BASE[@]}" config -q 2>&1) || falla "el Compose no es válido: $AVISOS"
grep -qi "variable is not set" <<< "$AVISOS" && falla "faltan variables del Compose: $(grep -i 'not set' <<< "$AVISOS" | tr '\n' ' ')"
# El contenedor recreado debe recibir exactamente las mismas variables que el actual (solo se comparan nombres y huellas).
IMAGEN_ID=$(docker inspect -f '{{.Image}}' "$BACKEND")
python3 - <(docker inspect "$BACKEND") <(docker image inspect "$IMAGEN_ID") <("${BASE[@]}" config --format json 2>/dev/null) <<'PY' || falla "el Compose real no reproduce la configuración del backend en marcha"
import json, sys
actual = dict(v.split("=", 1) for v in json.load(open(sys.argv[1]))[0]["Config"]["Env"])
imagen = dict(v.split("=", 1) for v in (json.load(open(sys.argv[2]))[0]["Config"].get("Env") or []))
servicio = json.load(open(sys.argv[3]))["services"]["backend"]
nuevo = {k: ("" if v is None else str(v)) for k, v in (servicio.get("environment") or {}).items()}
override = {"INGESTA_PUBLICACION_AUTOMATICA", "INGESTA_PAGINAS_ORIGINALES", "INGESTA_MAXIMO_PAGINAS"}  # las añade este script
propias = {k: v for k, v in actual.items() if imagen.get(k) != v and k not in override}
faltan = sorted(k for k in propias if k not in nuevo)
distintas = sorted(k for k in propias if k in nuevo and nuevo[k] != propias[k])
vacias = sorted(k for k in ("DATABASE_URL", "DATABASE_USERNAME", "DATABASE_PASSWORD", "FRONTEND_URL") if not nuevo.get(k))
if servicio.get("container_name") != "proximolar-backend": print("container_name distinto de proximolar-backend"); sys.exit(1)
for nombre, lista in (("faltan en el Compose", faltan), ("con otro valor en el Compose", distintas), ("vacías", vacias)):
    if lista: print("Variables " + nombre + ": " + ", ".join(lista))
if faltan or distintas or vacias: sys.exit(1)
print("variables del backend: %d coinciden con el contenedor en marcha" % len(propias))
PY
# La imagen nueva se construye desde ESTE workspace, sea cual sea el Compose real (image o build).
[ -f "$REPO/backend/Dockerfile" ] || falla "no existe $REPO/backend/Dockerfile"
grep -q "DIAS_PUBLICACION_AUTOMATICA" "$REPO/backend/src/main/java/es/localia/plataforma/service/IngestaService.java" \
  || falla "el código de $REPO no incluye la publicación automática nueva"
IMAGEN_REF=$("${BASE[@]}" config --images backend 2>/dev/null | head -1)
[ -n "$IMAGEN_REF" ] || falla "no se pudo saber la imagen del servicio backend"
[[ "${IMAGEN_REF##*/}" == *:* ]] || IMAGEN_REF="$IMAGEN_REF:latest"
REPOSITORIO=${IMAGEN_REF%:*}
VERSION="$(git -C "$REPO" rev-parse --short HEAD)-$TS"
NUEVA="$REPOSITORIO:$VERSION"
echo "código: $(git -C "$REPO" rev-parse --short HEAD) · imagen del Compose: $IMAGEN_REF · en marcha: $IMAGEN_ID · nueva: $NUEVA"
# n8n: solo lectura aquí. Se comprueba la instancia, sus variables, el flujo y la credencial de ingesta del backend.
N8N_LISTO=1; FLUJO_ID=""
if docker inspect n8n > /dev/null 2>&1; then
  [ "$(docker exec n8n printenv PROXIMOLAR_API_URL 2>/dev/null)" = "$API_INTERNA" ] || { N8N_LISTO=0; echo "n8n: PROXIMOLAR_API_URL no es $API_INTERNA"; }
  [ "$(docker exec n8n printenv N8N_BLOCK_ENV_ACCESS_IN_NODE 2>/dev/null)" = false ] || { N8N_LISTO=0; echo "n8n: N8N_BLOCK_ENV_ACCESS_IN_NODE no es false"; }
  docker exec n8n node -e "require('http').get('$API_INTERNA/eventos?tamano=1', r => process.exit(r.statusCode === 200 ? 0 : 1)).on('error', () => process.exit(1))" \
    || { N8N_LISTO=0; echo "n8n: no llega al backend por la red interna"; }
  FLUJO_ID=$(docker exec n8n n8n list:workflow 2>/dev/null | awk -F'|' -v n="$FLUJO" '$2 == n {print $1; exit}')
  [ -n "$FLUJO_ID" ] || { N8N_LISTO=0; echo "n8n: no existe el flujo «$FLUJO»"; }
  echo "n8n: flujo de ingesta ${FLUJO_ID:-ausente}"
else
  N8N_LISTO=0; echo "n8n: no hay contenedor n8n"
fi
CRED_N8N=$("${PG[@]}" -At -c "SELECT count(*) FROM credencial_ingesta WHERE activa AND ambitos LIKE '%EJECUTAR%' AND nombre NOT LIKE 'despliegue-%'")
[ "$CRED_N8N" -gt 0 ] || { N8N_LISTO=0; echo "backend: no hay credencial de ingesta activa con EJECUTAR para n8n"; }
[ "$N8N_LISTO" = 1 ] && echo "n8n: configuración correcta" || echo "n8n: configuración incompleta (se informará al final; requiere reiniciar n8n o crear credencial, que este script no hace)"

paso "1. Copia de seguridad e imagen exacta anterior"
docker exec proximolar-postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$DIR/proximolar.dump"
docker exec -i proximolar-postgres pg_restore -l < "$DIR/proximolar.dump" > /dev/null || falla "la copia no es válida"
echo "base de datos: $DIR/proximolar.dump ($(du -h "$DIR/proximolar.dump" | cut -f1))"
"${PG[@]}" -c "\copy (SELECT id, activa, ingesta_habilitada, publicacion_automatica, estrategia, url_feed, frecuencia FROM fuente_evento) TO STDOUT WITH CSV" > "$DIR/fuentes-antes.csv"
docker tag "$IMAGEN_ID" "$REPOSITORIO:rollback-$TS" # la etiqueta impide que la imagen anterior se pierda con un prune
echo "imagen anterior: $IMAGEN_ID (etiquetada $REPOSITORIO:rollback-$TS)"
if [ -n "$FLUJO_ID" ]; then
  docker exec n8n n8n export:workflow --id="$FLUJO_ID" --output=/tmp/proximolar-flujo-$TS.json > /dev/null 2>&1 \
    && docker cp "n8n:/tmp/proximolar-flujo-$TS.json" "$DIR/n8n-flujo.json" > /dev/null && echo "flujo de n8n: $DIR/n8n-flujo.json" || echo "aviso: no se pudo exportar el flujo de n8n"
fi
INICIO=$(date -Iseconds)

paso "2. Script de rollback"
{
  echo '#!/usr/bin/env bash'
  echo "# Deshace el despliegue $TS: backend con la imagen EXACTA anterior ($IMAGEN_ID) y sin publicación automática, fuentes"
  echo "# como estaban y eventos publicados solos desde entonces archivados (no se borran). Base de datos completa: proximolar.dump."
  echo "# Si alguien cambió a mano la verificación o la confianza de una fuente, la restauración de fuentes puede fallar (restricción"
  echo "# ck_fuente_evento_publicacion) sin aplicar nada de SQL: en ese caso ajusta esas fuentes en el panel."
  echo 'set -euo pipefail'
  printf 'BASE=(%s)\n' "$(printf '%q ' "${BASE[@]}")"
  printf 'rm -f %q\n' "$OVERRIDE"
  printf 'docker tag %q %q\n' "$IMAGEN_ID" "$IMAGEN_REF"
  echo '"${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend'
  printf '[ "$(docker inspect -f "{{.Image}}" %s)" = %q ] || { echo "ERROR: el backend no corre la imagen anterior"; exit 1; }\n' "$BACKEND" "$IMAGEN_ID"
  echo "docker exec -i proximolar-postgres sh -c 'psql -X -v ON_ERROR_STOP=1 -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\"' <<'SQL'"
  echo 'BEGIN;'
  echo 'CREATE TEMP TABLE antes (id BIGINT, activa BOOLEAN, ingesta_habilitada BOOLEAN, publicacion_automatica BOOLEAN, estrategia VARCHAR(30), url_feed VARCHAR(2000), frecuencia VARCHAR(20));'
  echo '\copy antes FROM STDIN WITH CSV'
  cat "$DIR/fuentes-antes.csv"
  echo '\.'
  echo 'UPDATE fuente_evento f SET activa = a.activa, ingesta_habilitada = a.ingesta_habilitada, estrategia = a.estrategia, url_feed = a.url_feed,'
  echo '       frecuencia = a.frecuencia, publicacion_automatica = a.publicacion_automatica FROM antes a WHERE f.id = a.id;'
  echo "UPDATE evento SET estado_publicacion = 'ARCHIVADO' WHERE id IN (SELECT evento_id FROM candidato_evento"
  echo "       WHERE evento_id IS NOT NULL AND revisado_por LIKE 'credencial:%' AND revisado_en >= TIMESTAMPTZ '$INICIO');"
  echo 'COMMIT;'
  echo 'SQL'
  echo "echo 'Rollback $TS aplicado (el flujo de n8n, si se activó, sigue activo: desactívalo en n8n si lo necesitas).'"
} > "$DIR/rollback.sh"
chmod 700 "$DIR/rollback.sh"
bash -n "$DIR/rollback.sh" || falla "el rollback generado no es válido"
echo "rollback: bash $DIR/rollback.sh"

paso "3. Backend nuevo con publicación automática (solo $BACKEND)"
[ -e "$OVERRIDE" ] && echo "repetición: se reutiliza el override de una ejecución anterior; el rollback de esa ejecución vuelve a la imagen original"
docker build -t "$NUEVA" --label "es.proximolar.commit=$(git -C "$REPO" rev-parse HEAD)" "$REPO/backend" \
  || falla "no se ha podido construir la imagen $NUEVA (producción sin cambios)"
NUEVA_ID=$(docker image inspect -f '{{.Id}}' "$NUEVA")
echo "imagen nueva: $NUEVA ($NUEVA_ID)"
cat > "$OVERRIDE" <<YAML
# Añadido por scripts/desplegar-produccion.sh: imagen versionada construida desde $REPO y política global de publicación
# automática. Solo cambia image y añade estas variables: el resto (variables, redes, volúmenes) viene del Compose real.
# Cada fuente necesita además estar verificada, con confianza ALTA y con publicación automática (ver docs/INGESTA_CALIDAD.md).
services:
  backend:
    image: $NUEVA
    environment:
      INGESTA_PUBLICACION_AUTOMATICA: "true"
      INGESTA_PAGINAS_ORIGINALES: "true"
      INGESTA_MAXIMO_PAGINAS: "8"
YAML
COMPOSE=("${BASE[@]}" -f "$OVERRIDE")
# El override no puede alterar nada más del servicio: se comparan las configuraciones resueltas con y sin él.
if ! python3 - <("${BASE[@]}" config --format json 2>/dev/null) <("${COMPOSE[@]}" config --format json 2>/dev/null) "$NUEVA" <<'PY'
import json, sys
a = json.load(open(sys.argv[1]))["services"]["backend"]; b = json.load(open(sys.argv[2]))["services"]["backend"]
nuevas = {"INGESTA_PUBLICACION_AUTOMATICA", "INGESTA_PAGINAS_ORIGINALES", "INGESTA_MAXIMO_PAGINAS"}
ea = {k: v for k, v in (a.get("environment") or {}).items() if k not in nuevas}
eb = {k: v for k, v in (b.get("environment") or {}).items() if k not in nuevas}
otras = sorted(k for k in set(a) | set(b) if k not in ("image", "environment", "build") and a.get(k) != b.get(k))
if b.get("image") != sys.argv[3] or ea != eb or otras:
    print("diferencias: " + ", ".join(otras + (["environment"] if ea != eb else []) + ([] if b.get("image") == sys.argv[3] else ["image"]))); sys.exit(1)
print("override verificado: mismas variables, redes, volúmenes y puertos; solo cambia la imagen")
PY
then
  rm -f "$OVERRIDE"
  falla "el override cambiaría algo más que la imagen y la publicación automática (producción sin cambios)"
fi
# Vuelve a la imagen EXACTA anterior, sin publicación automática, si el backend nuevo no se construye, no arranca o no responde.
revertir_backend() {
  docker logs --tail 60 "$BACKEND" 2>/dev/null || true
  echo "El backend nuevo no está operativo: se vuelve a la imagen anterior."
  rm -f "$OVERRIDE"
  docker tag "$IMAGEN_ID" "$IMAGEN_REF"
  "${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend || true
  [ "$(docker inspect -f '{{.Image}}' "$BACKEND" 2>/dev/null)" = "$IMAGEN_ID" ] && echo "backend restaurado con $IMAGEN_ID" || echo "ATENCIÓN: ejecuta bash $DIR/rollback.sh"
  falla "despliegue revertido; revisa el log de arriba"
}
"${COMPOSE[@]}" up -d --pull never --no-deps --no-build backend || revertir_backend
for i in $(seq 1 60); do interno "$API_INTERNA/eventos?tamano=1" > /dev/null && break; sleep 3; done
interno "$API_INTERNA/eventos?tamano=1" > /dev/null || revertir_backend
docker exec "$BACKEND" printenv INGESTA_PUBLICACION_AUTOMATICA | grep -qx true || revertir_backend
[ "$(docker inspect -f '{{.Image}}' "$BACKEND")" = "$NUEVA_ID" ] || revertir_backend # corre la imagen versionada recién construida
echo "backend en marcha con la imagen nueva $(docker inspect -f '{{.Image}}' "$BACKEND") y publicación automática"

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

paso "5. Primera ingesta (credencial temporal, revocada al terminar)"
TOKEN=$(head -c 32 /dev/urandom | base64 | tr '+/' '-_' | tr -d '=\n')
HASH=$(printf '%s' "$TOKEN" | sha256sum | cut -d' ' -f1)
revocar() { "${PG[@]}" -c "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE nombre = 'despliegue-$TS' AND activa" > /dev/null || true; }
trap revocar EXIT
"${PG[@]}" -c "INSERT INTO credencial_ingesta (nombre, hash_token, ambitos) VALUES ('despliegue-$TS', '$HASH', 'EJECUTAR')"
ejecutar() { docker exec -e T="$TOKEN" proximolar-caddy sh -c "wget -q -T 150 -O - --header \"Authorization: Bearer \$T\" --header 'Content-Type: application/json' \
      --post-data '{\"fuenteId\":$1}' $API_INTERNA/ingesta/ejecuciones" 2>/dev/null; }
for id in $("${PG[@]}" -At -c "SELECT id FROM fuente_evento WHERE ingesta_habilitada AND activa ORDER BY id"); do
  r=$(ejecutar "$id") || { sleep 20; r=$(ejecutar "$id") || r=""; } # un reintento (p. ej. 409 si n8n la estaba ejecutando)
  echo "fuente $id: ${r:-sin respuesta o error HTTP}"
  grep -q '"estado":"OK"' <<< "$r" || anotar "la ingesta de la fuente $id ha fallado"
done
revocar; trap - EXIT
echo "credencial temporal revocada"

paso "6. n8n: activación del flujo de ingesta (sin reiniciar n8n ni tocar otros flujos)"
if [ -n "$FLUJO_ID" ]; then
  if docker exec n8n n8n list:workflow --active=true 2>/dev/null | cut -d'|' -f1 | grep -qx "$FLUJO_ID"; then
    echo "el flujo ya está activo"
  elif [ -n "${N8N_API_KEY:-}" ]; then
    docker exec -e K="$N8N_API_KEY" proximolar-caddy sh -c "wget -q -T 30 -O /dev/null --header \"X-N8N-API-KEY: \$K\" --post-data '' http://n8n:5678/api/v1/workflows/$FLUJO_ID/activate" \
      && echo "flujo activado por la API de n8n" || anotar "la API de n8n no ha activado el flujo (revisa N8N_API_KEY)"
  else
    anotar "el flujo de ingesta de n8n está inactivo: repite con N8N_API_KEY=<clave de la API de n8n> (Settings > n8n API)"
  fi
  docker exec n8n n8n list:workflow --active=true 2>/dev/null | cut -d'|' -f1 | grep -qx "$FLUJO_ID" || anotar "el flujo de ingesta de n8n no consta activo"
fi
[ "$N8N_LISTO" = 1 ] || anotar "n8n no está listo para producción (ver paso 0)"

paso "7. Validación"
"${PG[@]}" -v ts="$TS" <<'SQL'
SELECT e.fecha_inicio, e.fecha_fin, left(e.titulo, 60) AS titulo, m.slug AS municipio FROM evento e JOIN municipio m ON m.id = e.municipio_id
 WHERE e.estado_publicacion = 'PUBLICADO' AND COALESCE(e.fecha_fin, e.fecha_inicio) >= current_date ORDER BY e.fecha_inicio;
SELECT estado, clasificacion, count(*) FROM candidato_evento GROUP BY 1, 2 ORDER BY 1, 2;
SELECT f.id, left(f.nombre, 40) AS fuente, x.estado, x.recibidos, x.nuevos, x.duplicados, x.descartados, x.publicados, left(x.error, 60) AS error
 FROM ejecucion_ingesta x JOIN fuente_evento f ON f.id = x.fuente_id WHERE x.iniciada_por = 'credencial:despliegue-' || :'ts' ORDER BY f.id;
SQL
cuenta() { "${PG[@]}" -At -c "$1"; }
PROXIMOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date AND fecha_inicio <= current_date + 30")
CADUCADOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) < current_date")
DUPLICADOS=$(cuenta "SELECT count(*) FROM (SELECT 1 FROM evento WHERE estado_publicacion = 'PUBLICADO' GROUP BY municipio_id, fecha_inicio, lower(titulo) HAVING count(*) > 1) d")
ERRORES=$(cuenta "SELECT count(*) FROM ejecucion_ingesta WHERE iniciada_por = 'credencial:despliegue-$TS' AND estado <> 'OK'")
AUTO=$(cuenta "SELECT count(*) FROM fuente_evento WHERE publicacion_automatica")
ACTIVAS=$(cuenta "SELECT count(*) FROM fuente_evento WHERE ingesta_habilitada AND activa")
API=$(curl -s -o /dev/null -w '%{http_code}' https://api.proximolar.es/api/eventos || true)
WEB=$(curl -s -o /dev/null -w '%{http_code}' https://proximolar.es/agenda || true)
echo "publicados próximos 30 días=$PROXIMOS caducados publicados=$CADUCADOS duplicados=$DUPLICADOS ejecuciones con error=$ERRORES"
echo "fuentes con ingesta=$ACTIVAS con publicación automática=$AUTO · API pública HTTP $API · web HTTP $WEB"
[ "$PROXIMOS" -gt 0 ] || anotar "no hay eventos publicados en los próximos 30 días"
[ "$ERRORES" = 0 ] || anotar "$ERRORES ejecuciones de ingesta terminaron con error"
[ "$DUPLICADOS" = 0 ] || anotar "hay $DUPLICADOS posibles eventos publicados duplicados"
[ "$API" = 200 ] || anotar "la API pública responde HTTP $API"
[ "$WEB" = 200 ] || anotar "la web pública responde HTTP $WEB"
[ "$CADUCADOS" = 0 ] || echo "aviso: $CADUCADOS eventos publicados ya terminados (la API pública no los muestra)"

paso "Resultado"
if [ ${#FALLOS[@]} -gt 0 ]; then
  echo "RESULTADO: FALLO. No se hace git push. Motivos:"; printf ' - %s\n' "${FALLOS[@]}"
  echo "El backend nuevo sigue en marcha. Para deshacerlo todo: bash $DIR/rollback.sh · log: $DIR/despliegue.log"
  exit 1
fi
GIT_TERMINAL_PROMPT=0 git -C "$REPO" push origin HEAD:main || echo "aviso: no se pudo hacer git push; repítelo con: git push origin HEAD:main"
echo "RESULTADO: ÉXITO · $PROXIMOS eventos publicados en los próximos 30 días · rollback: bash $DIR/rollback.sh · log: $DIR/despliegue.log"
