#!/usr/bin/env bash
# Despliegue de ProxiMolar en el homelab. Lo ejecuta el propietario en el host, desde la carpeta del workspace:
#
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh
#
# Pide la clave de la API de n8n sin mostrarla (o la toma de N8N_API_KEY, que se retira del entorno). Usa una clave
# dedicada a este despliegue y bórrala en n8n al terminar: la API de n8n tiene alcance sobre todos los flujos.
#
# 0) Valida SIN modificar nada: el Compose real del backend en marcha (etiquetas de Compose; con image o con build), sus
#    variables, el código del workspace, la API de n8n y los flujos de ProxiMolar. Repara etiquetas de imagen dañadas por
#    la versión anterior del script.
# 1) Copia de seguridad: base de datos, fuentes, imagen ORIGINAL del backend (por ID) y flujos de ProxiMolar en n8n.
# 2) Genera backups/<fecha>/rollback.sh.
# 3) Construye una imagen versionada desde backend/ del workspace y la despliega con un override del Compose real que solo
#    cambia services.backend.image y añade la publicación automática (variables, redes, volúmenes y puertos verificados
#    iguales). Si el backend nuevo no responde, vuelve solo a la imagen original.
# 4) Habilita las fuentes fiables. 5) Primera ingesta con credencial temporal (revocada al terminar).
# 6) n8n: por su API pública, sin reiniciar n8n ni cambiar su configuración global, crea credenciales nativas nuevas y
#    crea o actualiza SOLO los tres flujos de ProxiMolar (URL interna fija, sin $env) y activa la ingesta. IAZUM no se toca.
# 7) Validación. Solo declara ÉXITO (y solo entonces hace git push) si ninguna ingesta falla, hay eventos publicados en
#    los próximos 30 días, no hay duplicados, la API y la web responden y n8n queda activo.
# No borra datos ni volúmenes, no toca Caddy, PostgreSQL (solo datos), IAZUM ni otros servicios, y no imprime secretos.
# Se puede repetir tras un FALLO: reutiliza su override y parte del estado guardado por el primer intento sin éxito desde
# el último ÉXITO (imagen, fuentes, inicio y flujos de n8n), de modo que su rollback deja producción como estaba antes.
# Exige que backend/, n8n/ y scripts/ no tengan cambios sin commit (la imagen y el git push se refieren a HEAD).
set -euo pipefail
umask 077 # la copia contiene datos personales (envíos públicos) y hashes de administradores

REPO=$(cd "$(dirname "$0")/.." && pwd)
cd "$REPO"
TS=$(date +%Y%m%d-%H%M%S)
DIR="$REPO/backups/$TS"
mkdir -p "$DIR"
exec > >(tee -a "$DIR/despliegue.log") 2>&1
BACKEND=proximolar-backend
N8N=n8n
FLUJOS=(n8n/ingesta-programada.json n8n/informe-calidad.json n8n/resumen-fin-de-semana.json)
FLUJO_INGESTA="ProxiMolar · Ingesta programada de eventos"
PG=(docker exec -i proximolar-postgres sh -c 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql)
API_INTERNA=http://proximolar-backend:8080/api # container_name: único aunque n8n esté también en la red de IAZUM
FALLOS=()
paso() { printf '\n== %s\n' "$*"; }
falla() { printf '\nERROR: %s\n' "$*"; exit 1; }
anotar() { echo "FALLO: $*"; FALLOS+=("$*"); }
# Petición desde la red interna (Caddy trae wget de busybox; el backend no publica puertos).
interno() { docker exec proximolar-caddy wget -q -T 150 -O - "$@" 2>/dev/null; }
etiqueta() { docker inspect -f "{{index .Config.Labels \"com.docker.compose.$1\"}}" "$BACKEND"; }
id_de() { docker image inspect -f '{{.Id}}' "$1" 2>/dev/null || true; }
# API pública de n8n: la misma URL que responde en el host (curl http://127.0.0.1:5678/api/v1/workflows). Se puede
# cambiar con N8N_API_BASE. scripts/n8n-proximolar.js corre con el node de la imagen local de n8n (sin descargar nada) en
# un contenedor temporal con la red del host; el contenedor n8n no se toca. La clave y los tokens van solo por stdin.
N8N_API_BASE=${N8N_API_BASE:-http://127.0.0.1:5678/api/v1}
n8n_api() {
  docker run --rm -i --pull=never --network host --entrypoint node "$(docker inspect -f '{{.Image}}' "$N8N")" \
    -e "$(cat "$REPO/scripts/n8n-proximolar.js")" "$N8N_API_BASE"
}
# Ejecuta fuentes del backend desde el contenedor de n8n (red interna) con el token por stdin: nunca aparece en ps.
# Entrada: {url, token, ids}. Un reintento por fuente a los 20 s (p. ej. 409 si n8n la estaba ejecutando).
INGESTA_JS='const leer = async () => { let s = ""; for await (const c of process.stdin) s += c; return JSON.parse(s); };
(async () => { const d = await leer();
  const una = async id => { const c = new AbortController(); const t = setTimeout(() => c.abort(), 150000);
    try { const r = await fetch(d.url, { method: "POST", headers: { Authorization: "Bearer " + d.token, "Content-Type": "application/json" },
            body: JSON.stringify({ fuenteId: id }), signal: c.signal }); return { http: r.status, cuerpo: (await r.text()).slice(0, 2000) }; }
    catch (e) { return { http: 0, cuerpo: String(e.message) }; } finally { clearTimeout(t); } };
  for (const id of d.ids) { let r = await una(id); if (r.http !== 200) { await new Promise(z => setTimeout(z, 20000)); r = await una(id); }
    console.log(JSON.stringify({ id, ...r })); } })();'
# Clave de la API de n8n: de N8N_API_KEY (que se retira del entorno para que no la hereden docker, git ni curl) o pedida.
# Se limpian retornos de carro, espacios y marcas de pegado del terminal (ESC[200~ / ESC[201~) que invalidarían la clave,
# y se muestra solo su longitud y el inicio de su SHA-256 (compárala con: printf %s "$CLAVE" | sha256sum).
pedir_clave() {
  CLAVE_N8N=${N8N_API_KEY:-}; unset N8N_API_KEY
  if [ -z "$CLAVE_N8N" ] && [ -r /dev/tty ]; then read -rsp "Clave de la API de n8n (no se muestra): " CLAVE_N8N < /dev/tty; echo; fi
  CLAVE_N8N=$(printf '%s' "$CLAVE_N8N" | sed -e 's/\x1b\[20[01]~//g' | tr -d '\r\n\t ')
  [ -n "$CLAVE_N8N" ] || falla "falta la clave de la API de n8n (n8n > Settings > n8n API)"
  echo "clave de n8n: ${#CLAVE_N8N} caracteres, sha256 $(printf '%s' "$CLAVE_N8N" | sha256sum | cut -c1-12)… · API: $N8N_API_BASE"
}

paso "0. Validación previa (sin cambios en producción)"
command -v python3 > /dev/null || falla "hace falta python3 en el host"
pedir_clave
for c in proximolar-postgres "$BACKEND" proximolar-caddy "$N8N"; do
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
  [ -f "$f" ] || falla "no existe el fichero de Compose $f"
  BASE+=(-f "$f")
done
if [ -e "$OVERRIDE" ] && ! grep -q "Añadido por scripts/desplegar-produccion.sh" "$OVERRIDE"; then falla "ya existe $OVERRIDE ajeno a este script: revísalo a mano"; fi
echo "Compose real: proyecto=$PROYECTO dir=$WD ficheros=$FICHEROS"
AVISOS=$("${BASE[@]}" config -q 2>&1) || falla "el Compose no es válido: $AVISOS"
if grep -qi "variable is not set" <<< "$AVISOS"; then falla "faltan variables del Compose: $(grep -i 'not set' <<< "$AVISOS" | tr '\n' ' ')"; fi
CONFIG=$("${BASE[@]}" config --format json 2>/dev/null) || falla "no se pudo leer el Compose en JSON"
# Imagen del servicio backend: exclusivamente services.backend.image (o el nombre por defecto de Compose si solo hay build).
IMAGEN_REF=$(python3 -c '
import json, sys
c = json.loads(sys.argv[1]); s = c["services"]["backend"]
ref = s.get("image") or "%s-backend" % c.get("name", sys.argv[2])
print(ref if ":" in ref.rsplit("/", 1)[-1] else ref + ":latest")' "$CONFIG" "$PROYECTO") || falla "el Compose real no tiene servicio backend"
REPOSITORIO=${IMAGEN_REF%:*}
echo "imagen del servicio backend: $IMAGEN_REF"
# El contenedor recreado debe recibir exactamente las mismas variables que el actual (solo se comparan nombres y valores,
# sin imprimirlos). Las tres de la publicación automática las añade este script.
IMAGEN_ACTUAL=$(docker inspect -f '{{.Image}}' "$BACKEND")
if ! python3 - <(docker inspect "$BACKEND") <(docker image inspect "$IMAGEN_ACTUAL") <(printf '%s' "$CONFIG") <<'PY'
import json, sys
actual = dict(v.split("=", 1) for v in json.load(open(sys.argv[1]))[0]["Config"]["Env"])
imagen = dict(v.split("=", 1) for v in (json.load(open(sys.argv[2]))[0]["Config"].get("Env") or []))
servicio = json.load(open(sys.argv[3]))["services"]["backend"]
nuevo = {k: ("" if v is None else str(v)) for k, v in (servicio.get("environment") or {}).items()}
propias_script = {"INGESTA_PUBLICACION_AUTOMATICA", "INGESTA_PAGINAS_ORIGINALES", "INGESTA_MAXIMO_PAGINAS"}
propias = {k: v for k, v in actual.items() if imagen.get(k) != v and k not in propias_script}
faltan = sorted(k for k in propias if k not in nuevo)
distintas = sorted(k for k in propias if k in nuevo and nuevo[k] != propias[k])
vacias = sorted(k for k in ("DATABASE_URL", "DATABASE_USERNAME", "DATABASE_PASSWORD", "FRONTEND_URL") if not nuevo.get(k))
if servicio.get("container_name") != "proximolar-backend":
    print("container_name del servicio backend distinto de proximolar-backend"); sys.exit(1)
for nombre, lista in (("faltan en el Compose", faltan), ("con otro valor en el Compose", distintas), ("vacías", vacias)):
    if lista: print("Variables " + nombre + ": " + ", ".join(lista))
if faltan or distintas or vacias: sys.exit(1)
print("variables del backend: %d coinciden con el contenedor en marcha" % len(propias))
PY
then falla "el Compose real no reproduce la configuración del backend en marcha"; fi
# Reparación de la versión anterior del script, que tomó postgres:17-alpine como imagen del backend (y su reversión pudo
# retiquetarla con la imagen del backend): si la etiqueta de un servicio que no es el backend apunta a una imagen del
# backend, vuelve a apuntar a la que de verdad corre su contenedor. Así un «docker compose up» posterior no recrea
# PostgreSQL ni Caddy con otra imagen.
for svc in $(python3 -c 'import json,sys; print(" ".join(k for k in json.loads(sys.argv[1])["services"] if k != "backend"))' "$CONFIG"); do
  ref=$(python3 -c 'import json,sys; print(json.loads(sys.argv[1])["services"][sys.argv[2]].get("image") or "")' "$CONFIG" "$svc")
  cont=$(python3 -c 'import json,sys; print(json.loads(sys.argv[1])["services"][sys.argv[2]].get("container_name") or "")' "$CONFIG" "$svc")
  [ -n "$ref" ] && [ -n "$cont" ] || continue
  corre=$(docker inspect -f '{{.Image}}' "$cont" 2>/dev/null || true)
  [ -n "$corre" ] || continue
  # Solo si la etiqueta apunta a una imagen de Java (la del backend): un pull legítimo de otra versión no se toca.
  if [ "$(id_de "$ref")" != "$corre" ] && docker image inspect -f '{{json .Config.Entrypoint}}{{json .Config.Cmd}}' "$ref" 2>/dev/null | grep -qi 'java'; then
    docker tag "$corre" "$ref"
    echo "reparado: $ref vuelve a apuntar a la imagen que corre $cont ($corre)"
  fi
done
# Las copias de rollback de la versión anterior que retiquetan una imagen que no es la del backend son peligrosas.
for r in "$REPO"/backups/*/rollback.sh; do
  [ -f "$r" ] || continue
  if grep -Eq '^docker tag sha256:[0-9a-f]+ ' "$r" && ! grep -Eq "^docker tag sha256:[0-9a-f]+ $(printf '%q' "$IMAGEN_REF")\$" "$r"; then
    mv "$r" "$r.invalido"; echo "invalidado (retiquetaba otra imagen): $r -> $r.invalido"
  fi
done
# Estado de PARTIDA: si hubo ejecuciones sin éxito desde el último ÉXITO (backups/ultimo-exito), la primera de ellas
# guarda cómo estaba producción antes de tocarla (imagen, fuentes, momento de inicio y flujos de n8n). El rollback de
# esta ejecución vuelve a ese estado y no al que dejó un intento fallido.
ULTIMO_EXITO=$(cat "$REPO/backups/ultimo-exito" 2>/dev/null || true)
for d in "$REPO"/backups/*/; do # también cuentan las ejecuciones cuyo log terminó en ÉXITO
  d=${d%/}; n=${d##*/}
  if grep -q "RESULTADO: ÉXITO" "$d/despliegue.log" 2>/dev/null && [[ "$n" > "$ULTIMO_EXITO" ]]; then ULTIMO_EXITO=$n; fi
done
PARTIDA=""
for d in "$REPO"/backups/*/; do
  d=${d%/}; n=${d##*/}
  [ "$n" = "$TS" ] && continue
  if [ -n "$ULTIMO_EXITO" ] && ! [[ "$n" > "$ULTIMO_EXITO" ]]; then continue; fi
  if [ -f "$d/fuentes-antes.csv" ]; then PARTIDA=$d; break; fi
done
ORIGINAL=""; INICIO=""
if [ -n "$PARTIDA" ]; then
  echo "estado de partida: $PARTIDA (primera ejecución sin éxito desde el último despliegue correcto)"
  [ -f "$PARTIDA/imagen-original" ] && ORIGINAL=$(cat "$PARTIDA/imagen-original")
  [ -f "$PARTIDA/inicio" ] && INICIO=$(cat "$PARTIDA/inicio")
  for r in "$PARTIDA"/rollback.sh "$PARTIDA"/rollback.sh.invalido; do
    [ -f "$r" ] || continue
    [ -n "$ORIGINAL" ] || ORIGINAL=$(grep -Eo '^docker tag sha256:[0-9a-f]{64}' "$r" | head -1 | cut -d' ' -f3 || true)
    [ -n "$INICIO" ] || INICIO=$(grep -Eo "revisado_en >= TIMESTAMPTZ '[^']+'" "$r" | head -1 | cut -d"'" -f2 || true)
  done
  [ -n "$ORIGINAL" ] && [ -n "$INICIO" ] || falla "no se pudo recuperar el estado de partida de $PARTIDA (imagen o inicio)"
else
  ORIGINAL=$IMAGEN_ACTUAL
fi
docker image inspect "$ORIGINAL" > /dev/null 2>&1 || falla "no existe localmente la imagen original del backend $ORIGINAL"
echo "imagen original del backend: $ORIGINAL · en marcha: $IMAGEN_ACTUAL"
# Lo que se despliega tiene que estar en el commit: la etiqueta de la imagen y el git push final se refieren a HEAD.
[ -z "$(git status --porcelain --untracked-files=no -- backend n8n scripts)" ] || falla "hay cambios sin commit en backend/, n8n/ o scripts/: haz commit antes de desplegar"
[ -f "$REPO/backend/Dockerfile" ] || falla "no existe $REPO/backend/Dockerfile"
grep -q "DIAS_PUBLICACION_AUTOMATICA" "$REPO/backend/src/main/java/es/localia/plataforma/service/IngestaService.java" || falla "el workspace no incluye la publicación automática nueva"
for f in "${FLUJOS[@]}"; do
  [ -f "$REPO/$f" ] || falla "falta $f"
  if grep -q '\$env' "$REPO/$f"; then falla "$f todavía usa \$env"; fi
done
NUEVA="$REPOSITORIO:$(git rev-parse --short HEAD)-$TS"
echo "código: $(git rev-parse --short HEAD) · imagen nueva: $NUEVA"
# n8n: llega al backend, la API pública responde con la clave y cada flujo de ProxiMolar existe como mucho una vez.
docker exec "$N8N" node -e "require('http').get('$API_INTERNA/eventos?tamano=1', r => process.exit(r.statusCode === 200 ? 0 : 1)).on('error', () => process.exit(1))" \
  || falla "n8n no llega a $API_INTERNA por la red interna"
NOMBRES=$(python3 -c 'import json,sys; print(json.dumps([json.load(open(f))["name"] for f in sys.argv[1:]]))' "${FLUJOS[@]}")
N8N_ANTES=$(N8N_API_KEY="$CLAVE_N8N" python3 -c 'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "comprobar", "nombres": json.loads(sys.argv[1])}))' "$NOMBRES" | n8n_api) \
  || falla "API de n8n: $N8N_ANTES"
if [ -n "$PARTIDA" ] && [ -f "$PARTIDA/n8n-flujos-antes.json" ]; then
  cp "$PARTIDA/n8n-flujos-antes.json" "$DIR/n8n-flujos-antes.json" # los flujos como estaban antes del primer intento
else
  printf '%s' "$N8N_ANTES" > "$DIR/n8n-flujos-antes.json"
fi
python3 -c 'import json,sys; [print("n8n:", w["name"], "->", "no existe (se creará)" if w.get("ausente") else "id %s, activo=%s" % (w["id"], w["active"])) for w in json.load(open(sys.argv[1]))["flujos"]]' "$DIR/n8n-flujos-antes.json"

paso "1. Copia de seguridad"
ARRANQUE=$(date -Iseconds) # momento en que ESTA ejecución empieza a cambiar producción
docker exec proximolar-postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$DIR/proximolar.dump"
docker exec -i proximolar-postgres pg_restore -l < "$DIR/proximolar.dump" > /dev/null || falla "la copia no es válida"
echo "base de datos: $DIR/proximolar.dump ($(du -h "$DIR/proximolar.dump" | cut -f1))"
if [ -n "$PARTIDA" ]; then
  cp "$PARTIDA/fuentes-antes.csv" "$DIR/fuentes-antes.csv" # las fuentes como estaban antes del primer intento
else
  "${PG[@]}" -c "\copy (SELECT id, activa, ingesta_habilitada, publicacion_automatica, estrategia, url_feed, frecuencia FROM fuente_evento) TO STDOUT WITH CSV" > "$DIR/fuentes-antes.csv"
  INICIO=$(date -Iseconds)
fi
printf '%s\n' "$ORIGINAL" > "$DIR/imagen-original"
printf '%s\n' "$INICIO" > "$DIR/inicio"
docker tag "$ORIGINAL" "$REPOSITORIO:original-$TS" # la etiqueta impide que la imagen original se pierda con un prune
echo "imagen original etiquetada: $REPOSITORIO:original-$TS · flujos de n8n: $DIR/n8n-flujos-antes.json · eventos desde $INICIO"

paso "2. Script de rollback"
{
  echo '#!/usr/bin/env bash'
  echo "# Deshace el despliegue $TS: backend con la imagen ORIGINAL ($ORIGINAL) y sin publicación automática, fuentes como"
  echo "# estaban, eventos publicados solos desde entonces archivados (no se borran), credenciales de n8n de este despliegue"
  echo "# revocadas y flujos de ProxiMolar en n8n como estaban (pide la clave de n8n). Base de datos completa: proximolar.dump."
  echo "# Si alguien cambió a mano la verificación o la confianza de una fuente, la restauración de fuentes puede fallar"
  echo "# (restricción ck_fuente_evento_publicacion) sin aplicar nada de SQL: en ese caso ajusta esas fuentes en el panel."
  echo 'set -euo pipefail'
  printf 'BASE=(%s)\n' "$(printf '%q ' "${BASE[@]}")"
  printf 'rm -f %q\n' "$OVERRIDE"
  printf 'docker tag %q %q\n' "$ORIGINAL" "$IMAGEN_REF"
  echo '"${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend'
  printf '[ "$(docker inspect -f "{{.Image}}" %s)" = %q ] || { echo "ERROR: el backend no corre la imagen original"; exit 1; }\n' "$BACKEND" "$ORIGINAL"
  echo '# El CSV de fuentes se lee de su fichero (no va incrustado en el script).'
  echo "{ cat <<'SQL'"
  echo 'BEGIN;'
  echo 'CREATE TEMP TABLE antes (id BIGINT, activa BOOLEAN, ingesta_habilitada BOOLEAN, publicacion_automatica BOOLEAN, estrategia VARCHAR(30), url_feed VARCHAR(2000), frecuencia VARCHAR(20));'
  echo '\copy antes FROM STDIN WITH CSV'
  echo 'SQL'
  printf 'cat %q\n' "$DIR/fuentes-antes.csv"
  echo "printf '%s\\n' '\\.'"
  echo "cat <<'SQL'"
  echo 'UPDATE fuente_evento f SET activa = a.activa, ingesta_habilitada = a.ingesta_habilitada, estrategia = a.estrategia, url_feed = a.url_feed,'
  echo '       frecuencia = a.frecuencia, publicacion_automatica = a.publicacion_automatica FROM antes a WHERE f.id = a.id;'
  echo "UPDATE evento SET estado_publicacion = 'ARCHIVADO' WHERE id IN (SELECT evento_id FROM candidato_evento"
  echo "       WHERE evento_id IS NOT NULL AND revisado_por LIKE 'credencial:%' AND revisado_en >= TIMESTAMPTZ '$INICIO');"
  echo "-- Credenciales de n8n creadas por los intentos de esta serie: revocadas. Las anteriores que revocó el ÉXITO de esta"
  echo "-- ejecución vuelven a estar activas: son las que usan los flujos de n8n que se restauran a continuación."
  echo "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE activa AND (nombre LIKE 'n8n-ejecutar-%' OR nombre LIKE 'n8n-informes-%')"
  echo "       AND creada_en >= TIMESTAMPTZ '$INICIO';"
  echo "UPDATE credencial_ingesta SET activa = TRUE, revocada_en = NULL WHERE NOT activa AND (nombre LIKE 'n8n-ejecutar-%' OR nombre LIKE 'n8n-informes-%')"
  echo "       AND creada_en < TIMESTAMPTZ '$INICIO' AND revocada_en >= TIMESTAMPTZ '$ARRANQUE';"
  echo 'COMMIT;'
  echo 'SQL'
  echo "} | docker exec -i proximolar-postgres sh -c 'psql -X -v ON_ERROR_STOP=1 -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\"'"
  echo 'CLAVE_N8N=${N8N_API_KEY:-}; unset N8N_API_KEY'
  echo 'if [ -z "$CLAVE_N8N" ] && [ -r /dev/tty ]; then read -rsp "Clave de la API de n8n para restaurar los flujos (vacío para omitir): " CLAVE_N8N < /dev/tty; echo; fi'
  echo 'CLAVE_N8N=$(printf "%s" "$CLAVE_N8N" | sed -e "s/\x1b\[20[01]~//g" | tr -d "\r\n\t ")'
  echo 'if [ -n "$CLAVE_N8N" ]; then'
  printf '  N8N_API_KEY="$CLAVE_N8N" python3 -c %q %q | docker run --rm -i --pull=never --network host --entrypoint node "$(docker inspect -f "{{.Image}}" %s)" -e "$(cat %q)" %q\n' \
    'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "restaurar", "flujos": json.load(open(sys.argv[1]))["flujos"]}))' \
    "$DIR/n8n-flujos-antes.json" "$N8N" "$REPO/scripts/n8n-proximolar.js" "$N8N_API_BASE"
  echo 'else'
  echo '  echo "AVISO: sin la clave de n8n no se restauran los flujos (repite el rollback para hacerlo)"'
  echo 'fi'
  echo "echo 'Rollback $TS aplicado.'"
} > "$DIR/rollback.sh"
chmod 700 "$DIR/rollback.sh"
bash -n "$DIR/rollback.sh" || falla "el rollback generado no es válido"
echo "rollback: bash $DIR/rollback.sh"

paso "3. Backend nuevo (imagen versionada desde el workspace)"
DOCKERFILE_SHA=$(sha256sum "$REPO/backend/Dockerfile" | cut -d' ' -f1) # el Dockerfile es del propietario y no está en git
echo "backend/Dockerfile sha256=$DOCKERFILE_SHA"
docker build -t "$NUEVA" --label "es.proximolar.commit=$(git rev-parse HEAD)" --label "es.proximolar.dockerfile=$DOCKERFILE_SHA" "$REPO/backend" || falla "no se ha podido construir $NUEVA (producción sin cambios)"
NUEVA_ID=$(id_de "$NUEVA")
echo "imagen nueva: $NUEVA ($NUEVA_ID)"
# La imagen nueva debe arrancar igual que la original: mismas variables propias de la imagen, Entrypoint, Cmd, usuario,
# directorio de trabajo y puertos expuestos (la base de Java puede cambiar PATH, JAVA_HOME, JAVA_VERSION y LANG).
if ! python3 - <(docker image inspect "$ORIGINAL") <(docker image inspect "$NUEVA_ID") <<'PY'
import json, sys
a = json.load(open(sys.argv[1]))[0]["Config"]; b = json.load(open(sys.argv[2]))[0]["Config"]
base = {"PATH", "JAVA_HOME", "JAVA_VERSION", "LANG", "LANGUAGE", "LC_ALL"}
env = lambda c: {k: v for k, v in (x.split("=", 1) for x in (c.get("Env") or [])) if k not in base}
dif = [k for k in ("Entrypoint", "Cmd", "User", "WorkingDir", "ExposedPorts") if (a.get(k) or None) != (b.get(k) or None)]
if env(a) != env(b): dif.append("Env (%s)" % ", ".join(sorted(set(env(a)) ^ set(env(b)) | {k for k in env(a) if k in env(b) and env(a)[k] != env(b)[k]})))
if dif: print("la imagen nueva arranca distinto de la original: " + "; ".join(dif)); sys.exit(1)
print("imagen nueva compatible con la original (Env, Entrypoint, Cmd, User, WorkingDir, ExposedPorts)")
PY
then falla "imagen incompatible (producción sin cambios; revisa backend/Dockerfile)"; fi
cat > "$OVERRIDE" <<YAML
# Añadido por scripts/desplegar-produccion.sh ($TS): imagen versionada construida desde $REPO y política global de
# publicación automática. Solo cambia image y añade estas variables: lo demás (variables, redes, volúmenes) es del Compose
# real. Cada fuente necesita además estar verificada, con confianza ALTA y con publicación automática.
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
if ! python3 - <(printf '%s' "$CONFIG") <("${COMPOSE[@]}" config --format json 2>/dev/null) "$NUEVA" <<'PY'
import json, sys
a = json.load(open(sys.argv[1]))["services"]["backend"]; b = json.load(open(sys.argv[2]))["services"]["backend"]
nuevas = {"INGESTA_PUBLICACION_AUTOMATICA", "INGESTA_PAGINAS_ORIGINALES", "INGESTA_MAXIMO_PAGINAS"}
ea = {k: v for k, v in (a.get("environment") or {}).items() if k not in nuevas}
eb = {k: v for k, v in (b.get("environment") or {}).items() if k not in nuevas}
otras = sorted(k for k in set(a) | set(b) if k not in ("image", "environment") and a.get(k) != b.get(k))
if b.get("image") != sys.argv[3] or ea != eb or otras:
    print("diferencias: " + ", ".join(otras + (["environment"] if ea != eb else []) + ([] if b.get("image") == sys.argv[3] else ["image"]))); sys.exit(1)
print("override verificado: mismas variables, redes, volúmenes y puertos; solo cambia la imagen")
PY
then
  rm -f "$OVERRIDE"
  falla "el override cambiaría algo más que la imagen y la publicación automática (producción sin cambios)"
fi
# Vuelve a la imagen ORIGINAL, sin publicación automática, si el backend nuevo no arranca o no responde.
revertir_backend() {
  docker logs --tail 60 "$BACKEND" 2>/dev/null || true
  echo "El backend nuevo no está operativo: se vuelve a la imagen original."
  rm -f "$OVERRIDE"
  docker tag "$ORIGINAL" "$IMAGEN_REF"
  "${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend || true
  if [ "$(docker inspect -f '{{.Image}}' "$BACKEND" 2>/dev/null)" = "$ORIGINAL" ]; then echo "backend restaurado con $ORIGINAL"; else echo "ATENCIÓN: ejecuta bash $DIR/rollback.sh"; fi
  falla "despliegue revertido; revisa el log de arriba"
}
"${COMPOSE[@]}" up -d --pull never --no-deps --no-build backend || revertir_backend
for _ in $(seq 1 60); do interno "$API_INTERNA/eventos?tamano=1" > /dev/null && break; sleep 3; done
interno "$API_INTERNA/eventos?tamano=1" > /dev/null || revertir_backend
docker exec "$BACKEND" printenv INGESTA_PUBLICACION_AUTOMATICA | grep -qx true || revertir_backend
[ "$(docker inspect -f '{{.Image}}' "$BACKEND")" = "$NUEVA_ID" ] || revertir_backend
echo "backend en marcha con $NUEVA y publicación automática"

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

# Token aleatorio (base64url, sin relleno) y su huella SHA-256 en hexadecimal, igual que TokenSeguro del backend.
nuevo_token() { head -c 32 /dev/urandom | base64 | tr '+/' '-_' | tr -d '=\n'; }
huella() { printf '%s' "$1" | sha256sum | cut -d' ' -f1; }

paso "5. Primera ingesta (credencial temporal, revocada al terminar)"
TOKEN=$(nuevo_token)
revocar() { "${PG[@]}" -c "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE nombre = 'despliegue-$TS' AND activa" > /dev/null || true; }
trap revocar EXIT
"${PG[@]}" -c "INSERT INTO credencial_ingesta (nombre, hash_token, ambitos) VALUES ('despliegue-$TS', '$(huella "$TOKEN")', 'EJECUTAR')"
IDS=$("${PG[@]}" -At -c "SELECT id FROM fuente_evento WHERE ingesta_habilitada AND activa ORDER BY id" | paste -sd, -)
RESULTADOS=$(T="$TOKEN" python3 -c 'import json,os,sys; print(json.dumps({"url": sys.argv[1], "token": os.environ["T"], "ids": [int(x) for x in sys.argv[2].split(",") if x]}))' \
  "$API_INTERNA/ingesta/ejecuciones" "$IDS" | docker exec -i "$N8N" node -e "$INGESTA_JS") || true
while IFS= read -r linea; do
  [ -n "$linea" ] || continue
  echo "fuente: $linea"
  python3 -c 'import json,sys; r=json.loads(sys.argv[1]); sys.exit(0 if r["http"] == 200 and json.loads(r["cuerpo"]).get("estado") == "OK" else 1)' "$linea" 2>/dev/null \
    || anotar "la ingesta de la fuente $(python3 -c 'import json,sys; print(json.loads(sys.argv[1])["id"])' "$linea" 2>/dev/null || echo '?') ha fallado"
done <<< "$RESULTADOS"
[ "$(grep -c . <<< "$RESULTADOS" || true)" = "$(tr ',' '\n' <<< "$IDS" | grep -c . || true)" ] || anotar "la ingesta no devolvió resultado de todas las fuentes ($IDS)"
revocar; trap - EXIT
if [ "$("${PG[@]}" -At -c "SELECT count(*) FROM credencial_ingesta WHERE nombre = 'despliegue-$TS' AND activa")" = 0 ]; then echo "credencial temporal revocada"
else anotar "la credencial temporal despliegue-$TS sigue activa: revócala en el panel"; fi

paso "6. n8n: credenciales nativas y flujos de ProxiMolar (sin reiniciar n8n ni tocar otros flujos)"
T_EJECUTAR=$(nuevo_token); T_INFORMES=$(nuevo_token)
"${PG[@]}" -c "INSERT INTO credencial_ingesta (nombre, hash_token, ambitos) VALUES ('n8n-ejecutar-$TS', '$(huella "$T_EJECUTAR")', 'EJECUTAR'), ('n8n-informes-$TS', '$(huella "$T_INFORMES")', 'LEER_INFORMES')"
SALIDA=$(N8N_API_KEY="$CLAVE_N8N" T_EJECUTAR="$T_EJECUTAR" T_INFORMES="$T_INFORMES" python3 -c '
import json, os, sys
print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "configurar", "activar": [sys.argv[1]],
  "credenciales": {"ejecutar": {"nombre": "ProxiMolar ingesta (producción %s)" % sys.argv[2], "token": os.environ["T_EJECUTAR"]},
                   "informes": {"nombre": "ProxiMolar informes (producción %s)" % sys.argv[2], "token": os.environ["T_INFORMES"]}},
  "flujos": [json.load(open(f)) for f in sys.argv[3:]]}))' "$FLUJO_INGESTA" "$TS" "${FLUJOS[@]}" | n8n_api) || true
unset T_EJECUTAR T_INFORMES
echo "n8n: $SALIDA"
if ! python3 -c 'import json,sys; d=json.loads(sys.argv[1]); sys.exit(0 if d.get("ok") and any(w["name"]==sys.argv[2] and w["active"] for w in d["flujos"]) else 1)' "$SALIDA" "$FLUJO_INGESTA" 2>/dev/null; then
  # Primero se devuelven los flujos a su estado anterior (por si alguno llegó a guardarse con las credenciales nuevas) y
  # después se revocan esas credenciales: ningún flujo queda activo con un token revocado.
  RESTAURADO=$(N8N_API_KEY="$CLAVE_N8N" python3 -c 'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "restaurar", "flujos": json.load(open(sys.argv[1]))["flujos"]}))' \
    "$DIR/n8n-flujos-antes.json" | n8n_api) || true
  echo "n8n restaurado: $RESTAURADO"
  "${PG[@]}" -c "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE activa AND nombre IN ('n8n-ejecutar-$TS', 'n8n-informes-$TS')" > /dev/null || true
  if python3 -c 'import json,sys; sys.exit(0 if json.loads(sys.argv[1]).get("ok") else 1)' "$RESTAURADO" 2>/dev/null; then ESTADO_N8N="flujos restaurados"; else ESTADO_N8N="LA RESTAURACIÓN DE LOS FLUJOS TAMBIÉN HA FALLADO: revísalos en n8n"; fi
  anotar "n8n no ha quedado configurado con la ingesta activa ($ESTADO_N8N; credenciales nuevas revocadas; rollback del resto: bash $DIR/rollback.sh)"
fi

paso "7. Validación"
"${PG[@]}" -v ts="$TS" <<'SQL'
SELECT e.fecha_inicio, e.fecha_fin, left(e.titulo, 60) AS titulo, m.slug AS municipio FROM evento e JOIN municipio m ON m.id = e.municipio_id
 WHERE e.estado_publicacion = 'PUBLICADO' AND COALESCE(e.fecha_fin, e.fecha_inicio) >= current_date ORDER BY e.fecha_inicio;
SELECT estado, clasificacion, count(*) FROM candidato_evento GROUP BY 1, 2 ORDER BY 1, 2;
SELECT f.id, left(f.nombre, 40) AS fuente, x.estado, x.recibidos, x.nuevos, x.duplicados, x.descartados, x.publicados, left(x.error, 60) AS error
 FROM ejecucion_ingesta x JOIN fuente_evento f ON f.id = x.fuente_id WHERE x.iniciada_por = 'credencial:despliegue-' || :'ts' ORDER BY f.id;
SELECT nombre, ambitos, ultimo_uso FROM credencial_ingesta WHERE activa ORDER BY creada_en;
SQL
cuenta() { "${PG[@]}" -At -c "$1"; }
PROXIMOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date AND fecha_inicio <= current_date + 30")
CADUCADOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) < current_date")
DUPLICADOS=$(cuenta "SELECT count(*) FROM (SELECT 1 FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date GROUP BY municipio_id, fecha_inicio, lower(titulo) HAVING count(*) > 1) d")
ERRORES=$(cuenta "SELECT count(*) FROM ejecucion_ingesta WHERE iniciada_por = 'credencial:despliegue-$TS' AND estado <> 'OK'")
AUTO=$(cuenta "SELECT count(*) FROM fuente_evento WHERE publicacion_automatica")
ACTIVAS=$(cuenta "SELECT count(*) FROM fuente_evento WHERE ingesta_habilitada AND activa")
# La API se comprueba contra el Caddy local (sin depender del NAT del router); la web está en Vercel.
IP_CADDY=$(docker port proximolar-caddy 443/tcp 2>/dev/null | head -1 | sed 's/:[0-9]*$//' || true)
case "$IP_CADDY" in 0.0.0.0|"[::]"|"::") IP_CADDY=127.0.0.1 ;; esac
RESOLVER=(); [ -n "$IP_CADDY" ] && RESOLVER=(--resolve "api.proximolar.es:443:${IP_CADDY//[\[\]]/}")
API=$(curl -s --max-time 20 "${RESOLVER[@]}" -o /dev/null -w '%{http_code}' https://api.proximolar.es/api/eventos || true)
WEB=$(curl -s --max-time 20 -o /dev/null -w '%{http_code}' https://proximolar.es/agenda || true)
echo "publicados próximos 30 días=$PROXIMOS · caducados publicados=$CADUCADOS · duplicados=$DUPLICADOS · ejecuciones con error=$ERRORES"
echo "fuentes con ingesta=$ACTIVAS · con publicación automática=$AUTO · API pública HTTP $API · web HTTP $WEB · próxima ingesta n8n: cada día a las 06:30"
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
# Con éxito, las credenciales de n8n de despliegues anteriores ya no las usa ningún flujo: se revocan (los rollbacks de
# esas ejecuciones restaurarían flujos con credenciales revocadas; usa el rollback de ESTA ejecución).
ANTIGUAS=$("${PG[@]}" -At -c "WITH r AS (UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE activa AND (nombre LIKE 'n8n-ejecutar-%' OR nombre LIKE 'n8n-informes-%')
  AND nombre NOT IN ('n8n-ejecutar-$TS', 'n8n-informes-$TS') RETURNING 1) SELECT count(*) FROM r")
echo "credenciales de n8n de despliegues anteriores revocadas: $ANTIGUAS (sus copias en n8n quedan sin uso: puedes borrarlas en n8n)"
GIT_TERMINAL_PROMPT=0 git -C "$REPO" push origin HEAD:main || echo "aviso: no se pudo hacer git push; repítelo con: git push origin HEAD:main"
printf '%s\n' "$TS" > "$REPO/backups/ultimo-exito" # el próximo despliegue parte de aquí
echo "RESULTADO: ÉXITO · $PROXIMOS eventos publicados en los próximos 30 días · rollback: bash $DIR/rollback.sh · log: $DIR/despliegue.log"
