#!/usr/bin/env bash
# Despliegue de ProxiMolar en el homelab. Lo ejecuta el propietario en el host, desde la carpeta del workspace:
#
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh               (primer despliegue, configura n8n)
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh --actualizar  (actualización: n8n no se toca)
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh --actualizar --horario-n8n
#   cd /srv/proyectos/proximolar && bash scripts/desplegar-produccion.sh --reanudar-editorial=<fecha del intento>
#        (actualización que además sustituye el flujo «ProxiMolar · Ingesta programada de eventos» por el de n8n/: horario y
#         tope de fuentes; conserva sus credenciales y su estado activo, no crea credenciales y no toca ningún otro flujo)
#
# --actualizar reutiliza todo el procedimiento salvo n8n: no pide su clave ni cambia sus flujos ni sus credenciales (la
# automatización diaria sigue igual) y conserva el override del Compose anterior para el rollback.
# --reanudar-editorial=<fecha> (implica --actualizar) completa un intento sin éxito cuyo backend ya está en marcha y cuya
# ingesta ya terminó (backups/<fecha>): no reconstruye ni redespliega el backend, no toca las fuentes ni repite la ingesta;
# hace copia y rollback, la revisión editorial (5b) y la validación completa (7) con las ejecuciones de ingesta de aquel
# intento. Exige que el backend en marcha se construyera con el mismo backend/ que HEAD.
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
# 4) Habilita las fuentes fiables (nunca desactiva fuentes). 5) Ingesta con credencial temporal (revocada al terminar).
# 5b) Revisión editorial con un administrador temporal sin contraseña (sesión revocada y administrador desactivado al
#    terminar): reclasifica los candidatos, recategoriza los eventos automáticos que quedaron en «Otros» e incorpora los
#    eventos verificados de $DATOS_EVENTOS (aprobar candidato o crear borrador, completar y publicar; sin duplicados).
#    Activa los municipios con eventos publicados vigentes para que la agenda pública los muestre.
# 6) n8n: por su API pública, sin reiniciar n8n ni cambiar su configuración global, crea credenciales nativas nuevas y
#    crea o actualiza SOLO los tres flujos de ProxiMolar (URL interna fija, sin $env) y activa la ingesta. IAZUM no se toca.
# 7) Validación. Solo declara ÉXITO (y solo entonces hace git push) si ninguna ingesta falla, hay eventos publicados en
#    los próximos 30 días, no hay duplicados, no todos están en «Otros», la API y la web responden, la agenda pública
#    muestra los eventos publicados y n8n queda activo.
# No borra datos ni volúmenes, no toca Caddy, PostgreSQL (solo datos), IAZUM ni otros servicios, y no imprime secretos.
# Se puede repetir tras un FALLO: reutiliza su override y parte del estado guardado por el primer intento sin éxito desde
# el último ÉXITO (imagen, fuentes, inicio y flujos de n8n), de modo que su rollback deja producción como estaba antes.
# Exige que backend/, n8n/ y scripts/ no tengan cambios sin commit (la imagen y el git push se refieren a HEAD).
set -euo pipefail
ACTUALIZAR=false
HORARIO_N8N=false
REANUDAR=false
INGESTA_REANUDADA="" # fecha (backups/<fecha>) del intento cuya ingesta se reutiliza con --reanudar-editorial
for opcion in "$@"; do
  case "$opcion" in
    --actualizar) ACTUALIZAR=true ;;
    --horario-n8n) HORARIO_N8N=true ;;
    --reanudar-editorial=[0-9]*) REANUDAR=true; ACTUALIZAR=true; INGESTA_REANUDADA=${opcion#*=} ;;
    *) echo "uso: bash scripts/desplegar-produccion.sh [--actualizar [--horario-n8n] | --reanudar-editorial=<fecha>]"; exit 2 ;;
  esac
done
$ACTUALIZAR || ! $HORARIO_N8N || { echo "--horario-n8n solo se usa con --actualizar (el despliegue completo ya configura los flujos)"; exit 2; }
! $REANUDAR || ! $HORARIO_N8N || { echo "--reanudar-editorial no cambia n8n: no admite --horario-n8n"; exit 2; }
[[ "$INGESTA_REANUDADA" =~ ^([0-9]{8}-[0-9]{6})?$ ]] || { echo "--reanudar-editorial espera la fecha del intento (p. ej. 20261217-131322)"; exit 2; }
# n8n cambia en el despliegue completo y, en una actualización, solo si se pide --horario-n8n.
N8N_CAMBIA=true; if $ACTUALIZAR && ! $HORARIO_N8N; then N8N_CAMBIA=false; fi
umask 077 # la copia contiene datos personales (envíos públicos) y hashes de administradores

REPO=$(cd "$(dirname "$0")/.." && pwd)
cd "$REPO"
TS=$(date +%Y%m%d-%H%M%S)
DIR="$REPO/backups/$TS"
INGESTA_TS=${INGESTA_REANUDADA:-$TS} # ejecuciones de ingesta que valida el paso 7 (las de este intento o las reutilizadas)
mkdir -p "$DIR"
exec > >(tee -a "$DIR/despliegue.log") 2>&1
BACKEND=proximolar-backend
N8N=n8n
FLUJOS=(n8n/ingesta-programada.json n8n/informe-calidad.json n8n/resumen-fin-de-semana.json)
FLUJO_INGESTA="ProxiMolar · Ingesta programada de eventos"
DATOS_EVENTOS=datos/deportes/eventos-deportivos-2026-12.json # eventos verificados uno a uno para la revisión editorial
# Ficheros anteriores: se reprocesan sin duplicar por si alguno no llegó a publicarse (cada evento conserva la fecha de
# consulta de su fichero).
DATOS_ANTERIORES=(datos/eventos-verificados-2026-12-sierra-norte.json datos/eventos-verificados-2026-12.json)
PG=(docker exec -i proximolar-postgres sh -c 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' psql)
API_INTERNA=http://proximolar-backend:8080/api # container_name: único aunque n8n esté también en la red de IAZUM
FALLOS=()
AVISOS_EXTERNOS=()
# Errores de ingesta que solo dependen de la web de la fuente (conexión, DNS, lentitud, HTTP 408/429/5xx): mismos textos
# que ClienteHttpSeguro. Cualquier otro error de una ejecución es una regresión interna.
ERROR_EXTERNO='^(No se ha podido conectar con la fuente|No se puede resolver el host|La descarga tardó demasiado|La fuente respondió HTTP (408|429|5[0-9][0-9]))'
REINTENTOS_EXTERNOS=2 # rondas de reintento acotadas para las fuentes sin conexión (60 s y 120 s de espera)
paso() { printf '\n== %s\n' "$*"; }
falla() { printf '\nERROR: %s\n' "$*"; exit 1; }
# Fallo que impide el éxito, con su tipo: aplicación, base de datos, ingesta interna o seguridad.
anotar() { local tipo=$1; shift; echo "FALLO [$tipo]: $*"; FALLOS+=("[$tipo] $*"); }
# Fallo temporal de conectividad externa con la aplicación sana: se avisa de forma explícita, no bloquea.
avisar_externo() { echo "AVISO [conectividad externa]: $*"; AVISOS_EXTERNOS+=("$*"); }
# Petición desde la red interna (Caddy trae wget de busybox; el backend no publica puertos).
interno() { docker exec proximolar-caddy wget -q -T 150 -O - "$@" 2>/dev/null; }
etiqueta() { docker inspect -f "{{index .Config.Labels \"com.docker.compose.$1\"}}" "$BACKEND"; }
id_de() { docker image inspect -f '{{.Id}}' "$1" 2>/dev/null || true; }
# Los datos de la revisión editorial nunca van como argumento de un programa: un solo argumento no puede superar 128 KiB
# en Linux (MAX_ARG_STRLEN; el plan del despliegue 20261217-131322 lo superó: «Argument list too long»). Van en ficheros
# o por stdin, que no tienen ese límite.
# Línea de psql que define :datos con el contenido de un fichero JSON (en base64: sin comillas ni barras que escapar).
datos_psql() { printf '\\set datos '"'"'%s'"'"'\n' "$(base64 -w0 < "$1")"; }
# Comprueba el plan editorial (fichero JSON): no vacío y con municipio y categoría resueltos en cada entrada; si no, nombra
# cada slug desconocido.
validar_plan_editorial() {
  python3 - "$1" <<'PY'
import json, sys
texto = open(sys.argv[1], encoding="utf-8").read()
if not texto.strip():
    print("la consulta del plan no devolvió datos (error de psql en el log)"); sys.exit(1)
try:
    plan = json.loads(texto)
except ValueError as e:
    print("plan ilegible: %s" % e); sys.exit(1)
if not plan:
    print("plan vacío"); sys.exit(1)
faltan = sorted({"municipio «%s»" % p["datos"].get("municipio") for p in plan if not p.get("municipioId")}
                | {"categoría «%s»" % p["datos"].get("categoria") for p in plan if not p.get("categoriaId")})
if faltan:
    print("desconocidos en la base de datos: " + ", ".join(faltan)); sys.exit(1)
print("plan editorial: %d eventos, todos con municipio y categoría" % len(plan))
PY
}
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
if ! $N8N_CAMBIA; then echo "modo actualización: n8n (flujos, credenciales y configuración) no se modifica"
elif $ACTUALIZAR; then echo "modo actualización con --horario-n8n: solo se sustituye «$FLUJO_INGESTA» conservando sus credenciales"; pedir_clave
else pedir_clave; fi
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
[ -z "$(git status --porcelain --untracked-files=no -- backend n8n scripts datos)" ] || falla "hay cambios sin commit en backend/, n8n/, scripts/ o datos/: haz commit antes de desplegar"
for f in "$DATOS_EVENTOS" "${DATOS_ANTERIORES[@]}" scripts/editorial-eventos.js; do git ls-files --error-unmatch "$f" > /dev/null 2>&1 || falla "$f no está en el commit"; done
python3 -c 'import json,sys; d=json.load(open(sys.argv[1])); assert d["eventos"] and d["fechaConsulta"]' "$DATOS_EVENTOS" || falla "$DATOS_EVENTOS no es válido"
[ -f "$REPO/backend/Dockerfile" ] || falla "no existe $REPO/backend/Dockerfile"
grep -q "DIAS_PUBLICACION_AUTOMATICA" "$REPO/backend/src/main/java/es/localia/plataforma/service/IngestaService.java" || falla "el workspace no incluye la publicación automática nueva"
for f in "${FLUJOS[@]}"; do
  [ -f "$REPO/$f" ] || falla "falta $f"
  if grep -q '\$env' "$REPO/$f"; then falla "$f todavía usa \$env"; fi
done
NUEVA="$REPOSITORIO:$(git rev-parse --short HEAD)-$TS"
if $REANUDAR; then
  # Reanudación: el backend en marcha debe ser el que desplegó aquel intento, con el mismo backend/ que HEAD, y su
  # ingesta debe haber terminado (credencial temporal revocada); si no, hace falta un despliegue normal.
  PREVIO="$REPO/backups/$INGESTA_REANUDADA"
  [ -f "$PREVIO/despliegue.log" ] || falla "no existe $PREVIO/despliegue.log"
  ! grep -q "RESULTADO: ÉXITO" "$PREVIO/despliegue.log" || falla "el intento $INGESTA_REANUDADA ya terminó con ÉXITO: no hay nada que reanudar"
  grep -q "^credencial temporal revocada" "$PREVIO/despliegue.log" || falla "la ingesta del intento $INGESTA_REANUDADA no terminó: despliega con --actualizar"
  IMAGEN_PREVIA=$(sed -n 's/^backend en marcha con \([^ ]*\) y publicación automática$/\1/p' "$PREVIO/despliegue.log" | tail -1)
  [ -n "$IMAGEN_PREVIA" ] && [ "$(id_de "$IMAGEN_PREVIA")" = "$IMAGEN_ACTUAL" ] || falla "el backend en marcha no es el que desplegó $INGESTA_REANUDADA (${IMAGEN_PREVIA:-desconocido})"
  COMMIT_PREVIO=$(docker image inspect -f '{{index .Config.Labels "es.proximolar.commit"}}' "$IMAGEN_ACTUAL")
  git cat-file -e "$COMMIT_PREVIO^{commit}" 2>/dev/null || falla "la imagen en marcha no indica un commit conocido ($COMMIT_PREVIO)"
  git diff --quiet "$COMMIT_PREVIO" HEAD -- backend || falla "backend/ ha cambiado desde $COMMIT_PREVIO: hace falta un despliegue con --actualizar"
  docker exec "$BACKEND" printenv INGESTA_PUBLICACION_AUTOMATICA | grep -qx true || falla "el backend en marcha no tiene la publicación automática"
  [ "$("${PG[@]}" -At -c "SELECT count(*) FROM ejecucion_ingesta WHERE iniciada_por = 'credencial:despliegue-$INGESTA_REANUDADA'")" -gt 0 ] \
    || falla "no hay ejecuciones de ingesta del intento $INGESTA_REANUDADA"
  echo "reanudación de $INGESTA_REANUDADA: backend $IMAGEN_PREVIA (backend/ de ${COMMIT_PREVIO:0:7}, igual que HEAD $(git rev-parse --short HEAD)); se reutilizan su despliegue y su ingesta"
else
echo "código: $(git rev-parse --short HEAD) · imagen nueva: $NUEVA"
fi
# n8n: llega al backend, la API pública responde con la clave y cada flujo de ProxiMolar existe como mucho una vez.
docker exec "$N8N" node -e "require('http').get('$API_INTERNA/eventos?tamano=1', r => process.exit(r.statusCode === 200 ? 0 : 1)).on('error', () => process.exit(1))" \
  || falla "n8n no llega a $API_INTERNA por la red interna"
if $N8N_CAMBIA; then
if $ACTUALIZAR; then NOMBRES=$(python3 -c 'import json,sys; print(json.dumps([sys.argv[1]]))' "$FLUJO_INGESTA")
else NOMBRES=$(python3 -c 'import json,sys; print(json.dumps([json.load(open(f))["name"] for f in sys.argv[1:]]))' "${FLUJOS[@]}"); fi
N8N_ANTES=$(N8N_API_KEY="$CLAVE_N8N" python3 -c 'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "comprobar", "nombres": json.loads(sys.argv[1])}))' "$NOMBRES" | n8n_api) \
  || falla "API de n8n: $N8N_ANTES"
if [ -n "$PARTIDA" ] && [ -f "$PARTIDA/n8n-flujos-antes.json" ]; then
  cp "$PARTIDA/n8n-flujos-antes.json" "$DIR/n8n-flujos-antes.json" # los flujos como estaban antes del primer intento
else
  printf '%s' "$N8N_ANTES" > "$DIR/n8n-flujos-antes.json"
fi
python3 -c 'import json,sys; [print("n8n:", w["name"], "->", "no existe (se creará)" if w.get("ausente") else "id %s, activo=%s" % (w["id"], w["active"])) for w in json.load(open(sys.argv[1]))["flujos"]]' "$DIR/n8n-flujos-antes.json"
fi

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
# Override del Compose con el que corre el backend ahora (el de un despliegue anterior con éxito): el rollback y la
# reversión lo restauran en vez de borrarlo, para no perder la publicación automática ya configurada.
if [ -n "$PARTIDA" ]; then
  [ -f "$PARTIDA/compose.override.antes.yml" ] && cp "$PARTIDA/compose.override.antes.yml" "$DIR/compose.override.antes.yml"
elif [ -f "$OVERRIDE" ]; then
  cp "$OVERRIDE" "$DIR/compose.override.antes.yml"
fi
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
  printf 'docker tag %q %q\n' "$ORIGINAL" "$IMAGEN_REF"
  if [ -f "$DIR/compose.override.antes.yml" ]; then
    printf 'cp %q %q\n' "$DIR/compose.override.antes.yml" "$OVERRIDE"
    printf '"${BASE[@]}" -f %q up -d --pull never --no-deps --no-build --force-recreate backend\n' "$OVERRIDE"
  else
    printf 'rm -f %q\n' "$OVERRIDE"
    echo '"${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend'
  fi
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
  echo '# Eventos que publicó la revisión editorial (paso 5b) y municipios que activó esta ejecución: los eventos se archivan'
  echo '# (no se borran) y los municipios vuelven a quedar inactivos. Los eventos que ya estaban publicados no se tocan.'
  printf 'if [ -s %q ]; then echo "UPDATE evento SET estado_publicacion = '"'"'ARCHIVADO'"'"' WHERE estado_publicacion = '"'"'PUBLICADO'"'"' AND id IN ($(cat %q));" | docker exec -i proximolar-postgres sh -c %q; fi\n' \
    "$DIR/eventos-editoriales" "$DIR/eventos-editoriales" 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
  printf 'if [ -s %q ]; then echo "UPDATE municipio SET activo = FALSE WHERE id IN ($(cat %q));" | docker exec -i proximolar-postgres sh -c %q; fi\n' \
    "$DIR/municipios-activados" "$DIR/municipios-activados" 'psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
  if ! $N8N_CAMBIA; then echo "echo 'Rollback $TS aplicado (n8n no se tocó en esta actualización).'"; else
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
  fi
} > "$DIR/rollback.sh"
chmod 700 "$DIR/rollback.sh"
bash -n "$DIR/rollback.sh" || falla "el rollback generado no es válido"
echo "rollback: bash $DIR/rollback.sh"

if $REANUDAR; then
paso "3. Backend: se reutiliza el desplegado por $INGESTA_REANUDADA ($IMAGEN_PREVIA, sin reconstruir)"
interno "$API_INTERNA/eventos?tamano=1" > /dev/null || anotar "aplicación" "el backend en marcha no responde"
else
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
  if [ -f "$DIR/compose.override.antes.yml" ]; then cp "$DIR/compose.override.antes.yml" "$OVERRIDE"; else rm -f "$OVERRIDE"; fi
  falla "el override cambiaría algo más que la imagen y la publicación automática (producción sin cambios)"
fi
# Vuelve a la imagen ORIGINAL, sin publicación automática, si el backend nuevo no arranca o no responde.
revertir_backend() {
  docker logs --tail 60 "$BACKEND" 2>/dev/null || true
  if docker logs --tail 400 "$BACKEND" 2>&1 | grep -qE 'FlywayException|FlywayValidateException|Migration .* failed|Validate failed|SchemaManagementException|PSQLException|Connection to .* refused'; then
    echo "TIPO DE FALLO: base de datos o migración (Flyway/PostgreSQL); la copia está en $DIR/proximolar.dump"
  else echo "TIPO DE FALLO: aplicación (el backend nuevo no arranca o no responde)"; fi
  echo "El backend nuevo no está operativo: se vuelve a la imagen original."
  docker tag "$ORIGINAL" "$IMAGEN_REF"
  if [ -f "$DIR/compose.override.antes.yml" ]; then
    cp "$DIR/compose.override.antes.yml" "$OVERRIDE"
    "${BASE[@]}" -f "$OVERRIDE" up -d --pull never --no-deps --no-build --force-recreate backend || true
  else
    rm -f "$OVERRIDE"
    "${BASE[@]}" up -d --pull never --no-deps --no-build --force-recreate backend || true
  fi
  if [ "$(docker inspect -f '{{.Image}}' "$BACKEND" 2>/dev/null)" = "$ORIGINAL" ]; then echo "backend restaurado con $ORIGINAL"; else echo "ATENCIÓN: ejecuta bash $DIR/rollback.sh"; fi
  falla "despliegue revertido; revisa el log de arriba"
}
"${COMPOSE[@]}" up -d --pull never --no-deps --no-build backend || revertir_backend
for _ in $(seq 1 60); do interno "$API_INTERNA/eventos?tamano=1" > /dev/null && break; sleep 3; done
interno "$API_INTERNA/eventos?tamano=1" > /dev/null || revertir_backend
docker exec "$BACKEND" printenv INGESTA_PUBLICACION_AUTOMATICA | grep -qx true || revertir_backend
[ "$(docker inspect -f '{{.Image}}' "$BACKEND")" = "$NUEVA_ID" ] || revertir_backend
echo "backend en marcha con $NUEVA y publicación automática"
fi
FALLIDAS_FLYWAY=$("${PG[@]}" -At -c "SELECT count(*) FROM flyway_schema_history WHERE NOT success" 2>/dev/null || echo '?')
[ "$FALLIDAS_FLYWAY" = 0 ] || anotar "base de datos" "flyway_schema_history tiene migraciones fallidas o no se puede leer ($FALLIDAS_FLYWAY)"

if $REANUDAR; then
paso "4. Fuentes fiables: sin cambios (ya aplicadas por $INGESTA_REANUDADA)"
else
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
        'https://www.rascafria.org/feed/', 'https://www.buitrago.org/inicio/agenda?format=feed&type=rss', 'https://elmolar.org/wp-json/tribe/events/v1/events',
        'https://www.lacabrera.es/portfolio-types/actividades-y-eventos/feed/')
     OR url_feed LIKE 'https://www.ayuntamientodebustarviejo.org/wp-json/tribe/%'
     OR url_feed LIKE 'https://www.buitrago.org/inicio/actualidad-de-buitrago%');
-- Publicación automática: solo fuentes municipales verificadas y de confianza ALTA con eventos propios bien fechados.
-- El backend añade sus filtros (próximos 30 días, fecha y lugar fiables, sin duplicados) y excluye las fuentes con
-- RIESGO de seguridad anotado (El Molar: spam inyectado en la portada), que siguen pasando por revisión.
UPDATE fuente_evento SET publicacion_automatica = TRUE
 WHERE ingesta_habilitada AND verificada AND confianza = 'ALTA' AND COALESCE(restricciones, '') NOT LIKE '%RIESGO%'
   AND (url_feed IN ('https://sanagustindelguadalix.net/feed/', 'https://venturada.org/feed/', 'https://www.lozoyuela.com/feed/',
        'https://www.ayuntamientodebustarviejo.org/feed/', 'https://www.buitrago.org/inicio/agenda?format=feed&type=rss',
        'https://www.lacabrera.es/portfolio-types/actividades-y-eventos/feed/')
     OR url_feed LIKE 'https://www.ayuntamientodebustarviejo.org/wp-json/tribe/%');
-- V20 (Sierra Norte y vecinos): ingesta de los feeds municipales evaluados el 2026-12-12 con su frecuencia registrada
-- (datos/expansion-sierra-norte/fuentes-nuevas.json) y publicación automática de las que tienen agenda o actividades propias.
UPDATE fuente_evento SET activa = TRUE, ingesta_habilitada = TRUE
 WHERE estrategia <> 'MANUAL' AND url_feed IN ('https://www.ayto-sotodelreal.es/wp-json/tribe/events/v1/events?per_page=50',
        'https://manzanareselreal.es/wp-json/tribe/events/v1/events?per_page=50',
        'https://www.pinilladelvalle.org/wp-json/tribe/events/v1/events?per_page=50',
        'https://www.cabanillasdelasierra.es/agenda?format=feed&type=rss', 'https://www.canencia.es/agenda?format=feed&type=rss',
        'https://www.madarcos.madrid/agenda?format=feed&type=rss', 'https://gargantillaypinilla.madrid/feed/',
        'https://www.reduena.com/feed/', 'https://www.elberrueco.org/feed/', 'https://www.lozoya.es/feed/',
        'https://elatazar.org/feed/', 'https://www.puentesviejas.org/feed/', 'https://www.valdemanco.org/feed/',
        'https://villaviejadellozoya.es/feed/', 'https://www.navalafuente.org/feed/', 'https://robregordo.com/feed/',
        'https://horcajuelodelasierra.es/feed/', 'https://www.ayto-sotodelreal.es/feed/', 'https://manzanareselreal.es/feed/',
        'https://www.guadalixdelasierra.com/?format=feed&type=rss', 'https://laacebeda.org/feed/',
        'https://navarredondaysanmames.org/feed/', 'https://ayuntamientolahiruela.es/feed/',
        'https://www.lasernadelmonte.org/feed/', 'https://www.braojos.org/agenda?format=feed&type=rss',
        'https://www.cerveradebuitrago.org/feed/', 'https://www.alamedadelvalle.es/feed/',
        'https://www.talamancadejarama.org/feed/');
UPDATE fuente_evento SET publicacion_automatica = TRUE
 WHERE ingesta_habilitada AND verificada AND confianza = 'ALTA' AND COALESCE(restricciones, '') NOT LIKE '%RIESGO%'
   AND url_feed IN ('https://www.ayto-sotodelreal.es/wp-json/tribe/events/v1/events?per_page=50',
        'https://manzanareselreal.es/wp-json/tribe/events/v1/events?per_page=50',
        'https://www.pinilladelvalle.org/wp-json/tribe/events/v1/events?per_page=50',
        'https://www.cabanillasdelasierra.es/agenda?format=feed&type=rss', 'https://www.canencia.es/agenda?format=feed&type=rss',
        'https://www.madarcos.madrid/agenda?format=feed&type=rss', 'https://gargantillaypinilla.madrid/feed/',
        'https://www.reduena.com/feed/', 'https://www.elberrueco.org/feed/', 'https://www.lozoya.es/feed/',
        'https://elatazar.org/feed/', 'https://www.puentesviejas.org/feed/', 'https://www.valdemanco.org/feed/',
        'https://villaviejadellozoya.es/feed/', 'https://www.navalafuente.org/feed/', 'https://robregordo.com/feed/',
        'https://horcajuelodelasierra.es/feed/');
-- V21 (deportes): ingesta semanal de los calendarios de GoTrail (JSON-LD SportsEvent; agregador, confianza MEDIA). Nunca
-- se publican solos: sus candidatos se revisan y el backend los marca duplicados si la prueba ya está publicada.
UPDATE fuente_evento SET activa = TRUE, ingesta_habilitada = TRUE, frecuencia = 'SEMANAL'
 WHERE estrategia = 'HTML' AND grupo = 'DEPORTES' AND url LIKE 'https://gotrail.run/calendario-montana/espana/comunidad-de-madrid/%';
COMMIT;
SELECT id, left(nombre, 55) AS fuente, estrategia, frecuencia, publicacion_automatica AS auto FROM fuente_evento WHERE ingesta_habilitada ORDER BY id;
SQL
fi

cuenta_sql() { "${PG[@]}" -At -c "$1"; }
# Token aleatorio (base64url, sin relleno) y su huella SHA-256 en hexadecimal, igual que TokenSeguro del backend.
nuevo_token() { head -c 32 /dev/urandom | base64 | tr '+/' '-_' | tr -d '=\n'; }
huella() { printf '%s' "$1" | sha256sum | cut -d' ' -f1; }

if $REANUDAR; then
paso "5. Ingesta: se reutilizan las ejecuciones de $INGESTA_REANUDADA (no se repite)"
IDS=$("${PG[@]}" -At -c "SELECT id FROM fuente_evento WHERE ingesta_habilitada AND activa ORDER BY id" | paste -sd, -)
# Última ejecución de cada fuente en aquel intento, clasificada igual que clasificar_ingesta: OK, EXTERNO o INTERNO.
CLASIFICADOS=$("${PG[@]}" -At -F $'\t' -c "SELECT fuente_id, CASE WHEN estado = 'OK' THEN 'OK' WHEN COALESCE(error, '') ~ '$ERROR_EXTERNO' THEN 'EXTERNO' ELSE 'INTERNO' END,
  regexp_replace(COALESCE(error, 'estado ' || estado), '\s+', ' ', 'g') FROM (SELECT DISTINCT ON (fuente_id) fuente_id, estado, error FROM ejecucion_ingesta
  WHERE iniciada_por = 'credencial:despliegue-$INGESTA_REANUDADA' ORDER BY fuente_id, id DESC) u ORDER BY fuente_id")
else
paso "5. Ingesta de las fuentes habilitadas (credencial temporal, revocada al terminar)"
TOKEN=$(nuevo_token)
revocar() { "${PG[@]}" -c "UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE nombre = 'despliegue-$TS' AND activa" > /dev/null || true; }
trap revocar EXIT
"${PG[@]}" -c "INSERT INTO credencial_ingesta (nombre, hash_token, ambitos) VALUES ('despliegue-$TS', '$(huella "$TOKEN")', 'EJECUTAR')"
IDS=$("${PG[@]}" -At -c "SELECT id FROM fuente_evento WHERE ingesta_habilitada AND activa ORDER BY id" | paste -sd, -)
# Cada resultado es OK, EXTERNO (la web de la fuente no responde) o INTERNO (cualquier otro: respuesta de nuestra API
# distinta de 200, error de extracción o de datos). Las fuentes EXTERNO se reintentan en rondas acotadas.
clasificar_ingesta() {
  python3 -c '
import json, re, sys
for linea in filter(str.strip, sys.stdin):
    try:
        r = json.loads(linea); c = json.loads(r["cuerpo"]) if r["http"] == 200 else {}
        tipo = "OK" if c.get("estado") == "OK" else "EXTERNO" if r["http"] == 200 and re.match(sys.argv[1], c.get("error") or "") else "INTERNO"
        detalle = c.get("error") or ("HTTP %s %s" % (r["http"], r["cuerpo"][:200]) if r["http"] != 200 else "estado %s" % c.get("estado"))
        print("%s\t%s\t%s" % (r["id"], tipo, " ".join(str(detalle).split())))
    except Exception as e: print("?\tINTERNO\tresultado ilegible: %s" % e)' "$ERROR_EXTERNO"
}
ingesta_de() { T="$TOKEN" python3 -c 'import json,os,sys; print(json.dumps({"url": sys.argv[1], "token": os.environ["T"], "ids": [int(x) for x in sys.argv[2].split(",") if x]}))' \
  "$API_INTERNA/ingesta/ejecuciones" "$1" | docker exec -i "$N8N" node -e "$INGESTA_JS"; }
RESULTADOS=$(ingesta_de "$IDS") || true
while IFS= read -r linea; do [ -n "$linea" ] && echo "fuente: $linea"; done <<< "$RESULTADOS"
CLASIFICADOS=$(clasificar_ingesta <<< "$RESULTADOS")
for ronda in $(seq 1 "$REINTENTOS_EXTERNOS"); do
  EXTERNAS=$(awk -F'\t' '$2 == "EXTERNO" {print $1}' <<< "$CLASIFICADOS" | paste -sd, -)
  [ -n "$EXTERNAS" ] || break
  echo "reintento $ronda/$REINTENTOS_EXTERNOS de las fuentes sin conexión ($EXTERNAS) dentro de $((ronda * 60)) s"
  sleep $((ronda * 60))
  REINTENTO=$(ingesta_de "$EXTERNAS") || true
  while IFS= read -r linea; do [ -n "$linea" ] && echo "fuente (reintento $ronda): $linea"; done <<< "$REINTENTO"
  NUEVOS=$(clasificar_ingesta <<< "$REINTENTO")
  [ "$(grep -c . <<< "$NUEVOS" || true)" = "$(tr ',' '\n' <<< "$EXTERNAS" | grep -c .)" ] || anotar "ingesta interna" "el reintento $ronda no devolvió resultado de todas las fuentes ($EXTERNAS)"
  CLASIFICADOS=$(awk -F'\t' 'NR == FNR {nuevo[$1] = $0; next} ($1 in nuevo) {print nuevo[$1]; next} {print}' <(printf '%s\n' "$NUEVOS") <(printf '%s\n' "$CLASIFICADOS"))
done
fi
N_EXTERNAS=0
while IFS=$'\t' read -r id tipo error; do
  case "$tipo" in
    OK) ;;
    EXTERNO) N_EXTERNAS=$((N_EXTERNAS + 1)); avisar_externo "la fuente $id sigue sin responder tras $REINTENTOS_EXTERNOS reintentos ($error); la ingesta programada la reintentará" ;;
    *) anotar "ingesta interna" "la ingesta de la fuente $id ha fallado: $error" ;;
  esac
done <<< "$CLASIFICADOS"
# Muchas fuentes sin conexión a la vez apuntan a la red del servidor, no a las fuentes: entonces sí es un fallo.
N_FUENTES=$(tr ',' '\n' <<< "$IDS" | grep -c . || true)
[ "$N_EXTERNAS" -le $(( N_FUENTES / 5 > 2 ? N_FUENTES / 5 : 2 )) ] || anotar "aplicación" "$N_EXTERNAS de $N_FUENTES fuentes sin conexión: revisa la red saliente del servidor"
[ "$(grep -c . <<< "$CLASIFICADOS" || true)" = "$N_FUENTES" ] || anotar "ingesta interna" "la ingesta no devolvió resultado de todas las fuentes ($IDS)"
if ! $REANUDAR; then
revocar; trap - EXIT
if [ "$("${PG[@]}" -At -c "SELECT count(*) FROM credencial_ingesta WHERE nombre = 'despliegue-$TS' AND activa")" = 0 ]; then echo "credencial temporal revocada"
else anotar "seguridad" "la credencial temporal despliegue-$TS sigue activa: revócala en el panel"; fi
fi

paso "5b. Revisión editorial: reclasificación y eventos verificados ($DATOS_EVENTOS)"
# Administrador temporal sin contraseña utilizable (no admite inicio de sesión) con una sesión de 15 minutos cuyo token
# solo existe en memoria y llega por stdin a un node temporal (imagen local de n8n en la red interna de ProxiMolar; el
# contenedor n8n compartido no lo recibe); al terminar se borran sus sesiones y queda desactivado. La
# auditoría del backend conserva a su nombre cada cambio.
EDITOR="editorial-$TS"
T_EDITOR=$(nuevo_token)
cerrar_editorial() {
  "${PG[@]}" -c "DELETE FROM sesion_administrador WHERE administrador_id IN (SELECT id FROM administrador WHERE usuario = '$EDITOR')" \
    -c "UPDATE administrador SET activo = FALSE WHERE usuario = '$EDITOR' AND activo" > /dev/null || true
}
trap cerrar_editorial EXIT
"${PG[@]}" -c "INSERT INTO administrador (usuario, nombre_visible, hash_contrasena, activo, debe_cambiar_contrasena) VALUES ('$EDITOR', 'Revisión editorial del despliegue $TS', '!sin-contrasena', TRUE, FALSE)" \
  -c "INSERT INTO sesion_administrador (administrador_id, hash_token, expira_en) SELECT id, '$(huella "$T_EDITOR")', now() + interval '15 minutes' FROM administrador WHERE usuario = '$EDITOR'" > /dev/null
RED_INTERNA=$(docker inspect -f '{{range $k, $v := .NetworkSettings.Networks}}{{println $k}}{{end}}' "$BACKEND" | head -1)
[ -n "$RED_INTERNA" ] || falla "no se pudo leer la red del backend"
editorial() {
  docker run --rm -i --pull=never --network "$RED_INTERNA" --entrypoint node "$(docker inspect -f '{{.Image}}' "$N8N")" \
    -e "$(cat "$REPO/scripts/editorial-eventos.js")"
}
# 1) Reclasificación de los candidatos pendientes y recategorización de los eventos automáticos que quedaron en «Otros».
RECLASIFICACION=$(T="$T_EDITOR" python3 -c 'import json,os,sys; print(json.dumps({"api": sys.argv[1], "token": os.environ["T"], "reclasificar": True}))' "$API_INTERNA" | editorial) || true
echo "$RECLASIFICACION"
python3 -c 'import json,sys; sys.exit(0 if json.loads(sys.argv[1]).get("ok") else 1)' "$RECLASIFICACION" 2>/dev/null || anotar "ingesta interna" "la reclasificación de candidatos ha fallado"
# 2) Plan sin duplicados: para cada evento verificado, los eventos vigentes del mismo municipio con fechas solapadas
#    (existentes) y el candidato pendiente del mismo enlace. Qué evento es el mismo lo decide asignarEventos en
#    scripts/editorial-eventos.js por título, claves del fichero y hora (municipio, día o enlace compartidos nunca bastan:
#    un programa municipal publica varias actividades el mismo día con el mismo enlace).
#    Se procesan el fichero de deportes y los anteriores (lo ya publicado no se duplica). Los eventos que ya han terminado (fecha de Madrid) se omiten: no se publica nada pasado.
#    Los eventos vigentes y el plan van en ficheros de $DIR y llegan a psql y python por stdin o por ruta (ver datos_psql).
FICHERO_VIGENTES="$DIR/eventos-vigentes.json"; FICHERO_PLAN="$DIR/plan-editorial.json"
python3 -c '
import json, sys, datetime, zoneinfo
hoy = datetime.datetime.now(zoneinfo.ZoneInfo("Europe/Madrid")).date().isoformat()
ficheros = [json.load(open(f)) for f in sys.argv[1:]]
d = {"eventos": [dict(e, fechaConsulta=e.get("fechaConsulta") or f["fechaConsulta"]) for f in ficheros for e in f["eventos"]]}
pasados = [e for e in d["eventos"] if (e.get("fechaFin") or e["fechaInicio"]) < hoy]
for e in pasados: print("  omitido (ya terminado): %s · %s · %s" % (e["fechaInicio"], e["municipio"], e["titulo"]), file=sys.stderr)
print(json.dumps({"eventos": [e for e in d["eventos"] if e not in pasados]}, ensure_ascii=False))' "$REPO/$DATOS_EVENTOS" "${DATOS_ANTERIORES[@]/#/$REPO/}" > "$FICHERO_VIGENTES"
{ datos_psql "$FICHERO_VIGENTES"; cat <<'SQL'; } | "${PG[@]}" -At > "$FICHERO_PLAN" || : > "$FICHERO_PLAN"
WITH d AS (SELECT t.i, t.e FROM jsonb_array_elements(convert_from(decode(:'datos', 'base64'), 'UTF8')::jsonb -> 'eventos') WITH ORDINALITY AS t(e, i)),
p AS (
  SELECT d.i, d.e AS datos, m.id AS municipio_id, c.id AS categoria_id,
         -- eventoRevisado: alguna persona actuó sobre el evento en el panel (la auditoría solo registra a la ingesta como credencial:).
         (SELECT COALESCE(json_agg(json_build_object('id', ev.id, 'titulo', ev.titulo, 'fechaInicio', ev.fecha_inicio,
                    'horaInicio', ev.hora_inicio, 'lugar', ev.lugar, 'fuenteUrl', ev.fuente_url, 'urlInformacion', ev.url_informacion,
                    'estadoPublicacion', ev.estado_publicacion,
                    'revisado', EXISTS (SELECT 1 FROM auditoria_administracion a WHERE a.entidad = 'EVENTO' AND a.entidad_id = ev.id
                                          AND a.usuario NOT LIKE 'credencial:%')) ORDER BY ev.id), '[]'::json)
            FROM evento ev
           WHERE ev.municipio_id = m.id AND ev.eliminado_en IS NULL AND ev.estado_publicacion <> 'ARCHIVADO'
             AND ev.fecha_inicio <= COALESCE((d.e ->> 'fechaFin')::date, (d.e ->> 'fechaInicio')::date)
             AND COALESCE(ev.fecha_fin, ev.fecha_inicio) >= (d.e ->> 'fechaInicio')::date) AS existentes,
         (SELECT min(ca.id) FROM candidato_evento ca WHERE ca.estado = 'PENDIENTE' AND ca.url_original = d.e ->> 'fuenteUrl') AS candidato_id
    FROM d LEFT JOIN municipio m ON m.slug = d.e ->> 'municipio' LEFT JOIN categoria_evento c ON c.slug = d.e ->> 'categoria')
SELECT json_agg(json_build_object('datos', datos, 'municipioId', municipio_id, 'categoriaId', categoria_id, 'existentes', existentes,
                                  'candidatoId', candidato_id) ORDER BY i) FROM p;
SQL
if ! COMPROBACION_PLAN=$(validar_plan_editorial "$FICHERO_PLAN"); then
  anotar "ingesta interna" "no se pudo preparar la revisión editorial: $COMPROBACION_PLAN (plan: $FICHERO_PLAN)"
else
  echo "$COMPROBACION_PLAN"
  # 3) Cada evento: completar el existente, aprobar el candidato o crear el borrador, y publicar.
  EDITORIAL=$(T="$T_EDITOR" python3 -c 'import json,os,sys; print(json.dumps({"api": sys.argv[1], "token": os.environ["T"],
    "fechaConsulta": json.load(open(sys.argv[2]))["fechaConsulta"], "plan": json.load(open(sys.argv[3]))}))' "$API_INTERNA" "$REPO/$DATOS_EVENTOS" "$FICHERO_PLAN" | editorial) || true
  printf '%s\n' "$EDITORIAL" > "$DIR/editorial.jsonl"
  PUBLICADOS_AHORA=$(python3 -c 'import json,sys; print(",".join(str(int(f["eventoId"])) for f in map(json.loads, filter(str.strip, open(sys.argv[1]))) if f.get("publicadoAhora")))' "$DIR/editorial.jsonl" || true)
  [ -z "$PUBLICADOS_AHORA" ] || printf '%s\n' "$PUBLICADOS_AHORA" > "$DIR/eventos-editoriales"
  python3 - "$DIR/editorial.jsonl" "$(python3 -c 'import json,sys; print(len(json.load(open(sys.argv[1]))))' "$FICHERO_PLAN")" <<'PY' || anotar "ingesta interna" "la revisión editorial no ha incorporado todos los eventos verificados (detalle en $DIR/editorial.jsonl)"
import json, sys
filas = [json.loads(l) for l in open(sys.argv[1]) if l.strip()]
eventos = [f for f in filas if f.get("paso") == "evento"]
for f in eventos:
    print("  %s %s · %s · %s -> %s%s" % ("✓" if f.get("ok") else "✗", f["fechaInicio"], f["municipio"], f["titulo"], f.get("accion"),
                                    "" if f.get("ok") else " · " + str(f.get("error"))))
ok = sum(1 for f in eventos if f.get("ok"))
print("eventos verificados incorporados o ya publicados: %d de %s" % (ok, sys.argv[2]))
sys.exit(0 if ok == int(sys.argv[2]) == len(eventos) else 1)
PY
fi
unset T_EDITOR
cerrar_editorial; trap - EXIT
if [ "$(cuenta_sql "SELECT count(*) FROM sesion_administrador s JOIN administrador a ON a.id = s.administrador_id WHERE a.usuario = '$EDITOR'")" = 0 ] \
   && [ "$(cuenta_sql "SELECT count(*) FROM administrador WHERE usuario = '$EDITOR' AND activo")" = 0 ]; then echo "administrador temporal $EDITOR desactivado y sin sesiones"
else anotar "seguridad" "el administrador temporal $EDITOR sigue activo o con sesión: desactívalo en el panel"; fi
# 4) Los municipios con eventos publicados vigentes deben estar activos para que la agenda pública los muestre. También se
#    anotan (para el rollback) los municipios solo de carreras que el backend activó al publicar en ellos desde $INICIO.
ACTIVADOS=$("${PG[@]}" -At -c "WITH r AS (UPDATE municipio SET activo = TRUE WHERE NOT activo AND id IN (SELECT municipio_id FROM evento WHERE estado_publicacion = 'PUBLICADO' AND fin_efectivo >= now()) RETURNING id), a AS (SELECT entidad_id AS id FROM auditoria_administracion WHERE accion = 'ACTIVAR_MUNICIPIO_CARRERAS' AND entidad_id IS NOT NULL AND creada_en >= TIMESTAMPTZ '$INICIO') SELECT COALESCE(string_agg(DISTINCT id::text, ','), '') FROM (SELECT id FROM r UNION SELECT id FROM a) t")
[ -z "$ACTIVADOS" ] || printf '%s\n' "$ACTIVADOS" > "$DIR/municipios-activados"
echo "municipios activados: ${ACTIVADOS:-ninguno}"

if ! $N8N_CAMBIA; then
paso "6. n8n: sin cambios (modo actualización; los flujos y credenciales actuales siguen en uso)"
elif $ACTUALIZAR; then
paso "6. n8n: horario del flujo de ingesta (mismas credenciales, sin tocar otros flujos)"
SALIDA=$(N8N_API_KEY="$CLAVE_N8N" python3 -c 'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "actualizar", "flujos": [json.load(open(sys.argv[1]))]}))' \
  "$REPO/n8n/ingesta-programada.json" | n8n_api) || true
echo "n8n: $SALIDA"
if ! python3 -c 'import json,sys; d=json.loads(sys.argv[1]); sys.exit(0 if d.get("ok") and any(w["name"]==sys.argv[2] and w["active"] for w in d["flujos"]) else 1)' "$SALIDA" "$FLUJO_INGESTA" 2>/dev/null; then
  RESTAURADO=$(N8N_API_KEY="$CLAVE_N8N" python3 -c 'import json,os,sys; print(json.dumps({"apiKey": os.environ["N8N_API_KEY"], "modo": "restaurar", "flujos": json.load(open(sys.argv[1]))["flujos"]}))' \
    "$DIR/n8n-flujos-antes.json" | n8n_api) || true
  echo "n8n restaurado: $RESTAURADO"
  anotar "aplicación" "no se pudo actualizar el horario de «$FLUJO_INGESTA» (se ha intentado dejar como estaba; rollback: bash $DIR/rollback.sh)"
fi
else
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
  anotar "aplicación" "n8n no ha quedado configurado con la ingesta activa ($ESTADO_N8N; credenciales nuevas revocadas; rollback del resto: bash $DIR/rollback.sh)"
fi
fi

paso "7. Validación"
"${PG[@]}" -v ts="$INGESTA_TS" <<'SQL'
SELECT e.fecha_inicio, e.fecha_fin, left(e.titulo, 60) AS titulo, m.slug AS municipio FROM evento e JOIN municipio m ON m.id = e.municipio_id
 WHERE e.estado_publicacion = 'PUBLICADO' AND COALESCE(e.fecha_fin, e.fecha_inicio) >= current_date ORDER BY e.fecha_inicio;
SELECT estado, clasificacion, count(*) FROM candidato_evento GROUP BY 1, 2 ORDER BY 1, 2;
SELECT f.id, left(f.nombre, 40) AS fuente, x.estado, x.recibidos, x.nuevos, x.duplicados, x.descartados, x.publicados, left(x.error, 60) AS error
 FROM ejecucion_ingesta x JOIN fuente_evento f ON f.id = x.fuente_id WHERE x.iniciada_por = 'credencial:despliegue-' || :'ts' ORDER BY f.id;
SELECT nombre, ambitos, ultimo_uso FROM credencial_ingesta WHERE activa ORDER BY creada_en;
SELECT c.slug AS categoria, count(*) AS publicados_vigentes FROM evento e JOIN categoria_evento c ON c.id = e.categoria_evento_id
 WHERE e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now() GROUP BY 1 ORDER BY 2 DESC, 1;
SQL
cuenta() { "${PG[@]}" -At -c "$1"; }
PROXIMOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date AND fecha_inicio <= current_date + 30")
CADUCADOS=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) < current_date")
DUPLICADOS=$(cuenta "SELECT count(*) FROM (SELECT 1 FROM evento WHERE estado_publicacion = 'PUBLICADO' AND COALESCE(fecha_fin, fecha_inicio) >= current_date GROUP BY municipio_id, fecha_inicio, lower(titulo) HAVING count(*) > 1) d")
# Última ejecución de cada fuente en este despliegue o en el reanudado (los reintentos sustituyen al intento fallido).
ULTIMAS="SELECT DISTINCT ON (fuente_id) estado, COALESCE(error, '') AS error FROM ejecucion_ingesta WHERE iniciada_por = 'credencial:despliegue-$INGESTA_TS' ORDER BY fuente_id, id DESC"
ERRORES=$(cuenta "SELECT count(*) FROM ($ULTIMAS) u WHERE estado <> 'OK' AND error !~ '$ERROR_EXTERNO'")
SIN_CONEXION=$(cuenta "SELECT count(*) FROM ($ULTIMAS) u WHERE estado <> 'OK' AND error ~ '$ERROR_EXTERNO'")
AUTO=$(cuenta "SELECT count(*) FROM fuente_evento WHERE publicacion_automatica")
ACTIVAS=$(cuenta "SELECT count(*) FROM fuente_evento WHERE ingesta_habilitada AND activa")
EN_OTROS=$(cuenta "SELECT count(*) FROM evento e JOIN categoria_evento c ON c.id = e.categoria_evento_id WHERE e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now() AND c.slug = 'otros'")
VIGENTES=$(cuenta "SELECT count(*) FROM evento WHERE estado_publicacion = 'PUBLICADO' AND fin_efectivo >= now()")
OCULTOS=$(cuenta "SELECT count(*) FROM evento e JOIN municipio m ON m.id = e.municipio_id WHERE e.estado_publicacion = 'PUBLICADO' AND e.fin_efectivo >= now() AND NOT m.activo")
# La API se comprueba contra el Caddy local (sin depender del NAT del router); la web está en Vercel.
IP_CADDY=$(docker port proximolar-caddy 443/tcp 2>/dev/null | head -1 | sed 's/:[0-9]*$//' || true)
case "$IP_CADDY" in 0.0.0.0|"[::]"|"::") IP_CADDY=127.0.0.1 ;; esac
RESOLVER=(); [ -n "$IP_CADDY" ] && RESOLVER=(--resolve "api.proximolar.es:443:${IP_CADDY//[\[\]]/}")
API=$(curl -s --max-time 20 "${RESOLVER[@]}" -o /dev/null -w '%{http_code}' https://api.proximolar.es/api/eventos || true)
WEB=$(curl -s --max-time 20 -o /dev/null -w '%{http_code}' https://proximolar.es/agenda || true)
echo "publicados próximos 30 días=$PROXIMOS · caducados publicados=$CADUCADOS · duplicados=$DUPLICADOS · ejecuciones con error interno=$ERRORES · fuentes sin conexión=$SIN_CONEXION"
echo "fuentes con ingesta=$ACTIVAS · con publicación automática=$AUTO · API pública HTTP $API · web HTTP $WEB · ingesta n8n: $(python3 -c 'import json,sys; print([n for n in json.load(open(sys.argv[1]))["nodes"] if n["type"].endswith("scheduleTrigger")][0]["name"].lower())' "$REPO/n8n/ingesta-programada.json")$($N8N_CAMBIA || echo " (si n8n ya tiene esta versión del flujo)")"
echo "publicados vigentes=$VIGENTES · en «Otros»=$EN_OTROS · en municipios inactivos=$OCULTOS"
# Contenido real de la agenda pública: cada evento de la API pública se busca en https://proximolar.es/agenda por su enlace
# (/<municipio>/agenda/<slug>). La agenda se genera en cada petición; se reintenta por si la web tarda en responder.
LISTA=$(curl -s --max-time 20 "${RESOLVER[@]}" "https://api.proximolar.es/api/eventos?tamano=100" \
  | python3 -c 'import json,sys; d=json.load(sys.stdin); print(d["total"]); [print("/%s/agenda/%s\t%s · %s · %s · %s" % (e["municipio"]["slug"], e["slug"], e["fechaInicio"], e["municipio"]["nombre"], e["categoria"]["nombre"], e["titulo"])) for e in d["elementos"]]' || echo 0)
TOTAL_API=$(head -1 <<< "$LISTA"); RUTAS=$(tail -n +2 <<< "$LISTA")
VISIBLES=0
for _ in 1 2 3 4; do
  HTML=$(curl -s --max-time 30 https://proximolar.es/agenda || true)
  VISIBLES=0
  while IFS=$'\t' read -r ruta _; do [ -n "$ruta" ] && grep -qF -- "$ruta" <<< "$HTML" && VISIBLES=$((VISIBLES + 1)); done <<< "$RUTAS"
  DEBEN=$(( TOTAL_API < 24 ? TOTAL_API : 24 )) # /agenda muestra la primera página (24 eventos)
  [ "$VISIBLES" -ge "$DEBEN" ] && break
  sleep 20
done
echo "agenda pública: API con $TOTAL_API eventos · visibles en https://proximolar.es/agenda: $VISIBLES"
cut -f2 <<< "$RUTAS" | sed '/^$/d; s/^/  · /'
[ "$PROXIMOS" -gt 0 ] || anotar "aplicación" "no hay eventos publicados en los próximos 30 días"
[ "$ERRORES" = 0 ] || anotar "ingesta interna" "$ERRORES ejecuciones de ingesta terminaron con un error interno"
[ "$DUPLICADOS" = 0 ] || anotar "base de datos" "hay $DUPLICADOS posibles eventos publicados duplicados"
[ "$API" = 200 ] || anotar "aplicación" "la API pública responde HTTP $API"
[ "$WEB" = 200 ] || anotar "aplicación" "la web pública responde HTTP $WEB"
[ "$CADUCADOS" = 0 ] || echo "aviso: $CADUCADOS eventos publicados ya terminados (la API pública no los muestra)"
[ "$OCULTOS" = 0 ] || anotar "aplicación" "$OCULTOS eventos publicados están en municipios inactivos (no se ven en la agenda)"
[ "$VIGENTES" = 0 ] || [ "$EN_OTROS" -lt "$VIGENTES" ] || anotar "aplicación" "todos los eventos publicados están en la categoría «Otros»"
[ "${TOTAL_API:-0}" -gt 0 ] || anotar "aplicación" "la API pública no devuelve eventos"
[ "$VISIBLES" -ge "${DEBEN:-1}" ] || anotar "aplicación" "la agenda pública muestra $VISIBLES de ${DEBEN:-?} eventos esperados"

paso "Resultado"
[ ${#AVISOS_EXTERNOS[@]} = 0 ] || { echo "Avisos de conectividad externa (no bloquean: la aplicación está sana):"; printf ' - %s\n' "${AVISOS_EXTERNOS[@]}"; }
if [ ${#FALLOS[@]} -gt 0 ]; then
  echo "RESULTADO: FALLO. No se hace git push. Motivos:"; printf ' - %s\n' "${FALLOS[@]}"
  echo "El backend nuevo sigue en marcha. Para deshacerlo todo: bash $DIR/rollback.sh · log: $DIR/despliegue.log"
  exit 1
fi
# Con éxito, las credenciales de n8n de despliegues anteriores ya no las usa ningún flujo: se revocan (los rollbacks de
# esas ejecuciones restaurarían flujos con credenciales revocadas; usa el rollback de ESTA ejecución).
if ! $ACTUALIZAR; then
ANTIGUAS=$("${PG[@]}" -At -c "WITH r AS (UPDATE credencial_ingesta SET activa = FALSE, revocada_en = now() WHERE activa AND (nombre LIKE 'n8n-ejecutar-%' OR nombre LIKE 'n8n-informes-%')
  AND nombre NOT IN ('n8n-ejecutar-$TS', 'n8n-informes-$TS') RETURNING 1) SELECT count(*) FROM r")
echo "credenciales de n8n de despliegues anteriores revocadas: $ANTIGUAS (sus copias en n8n quedan sin uso: puedes borrarlas en n8n)"
fi
GIT_TERMINAL_PROMPT=0 git -C "$REPO" push origin HEAD:main || echo "aviso: no se pudo hacer git push; repítelo con: git push origin HEAD:main"
printf '%s\n' "$TS" > "$REPO/backups/ultimo-exito" # el próximo despliegue parte de aquí
echo "RESULTADO: ÉXITO · $PROXIMOS eventos publicados en los próximos 30 días · rollback: bash $DIR/rollback.sh · log: $DIR/despliegue.log"
