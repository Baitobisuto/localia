#!/usr/bin/env bash
# Ensayo de rollback, SOLO en el host de desarrollo con Docker. Nunca contra producción.
# 1) Levanta un PostgreSQL 17 efímero en 127.0.0.1 con un puerto aleatorio.
# 2) Arranca el backend de esta rama: Flyway migra hasta la última versión.
# 3) Arranca el backend anterior (por defecto ce31609, el commit en producción con V1–V11, o el que se pase) desde un git
#    worktree temporal contra ese mismo esquema (con V12–V18 aplicadas) y comprueba que GET /api/comercios responde 200
#    (Flyway ignora las migraciones futuras y Hibernate valida solo las columnas que conoce; V12–V18 son aditivas).
# 4) Comprueba además que la versión anterior sigue aceptando una solicitud pública (inserción en tablas ampliadas en V13).
# Para ensayar la vuelta de la fase final a la fase 4 validada en vista previa (V17), pasa 5905952.
# Uso: scripts/probar-rollback.sh [commit-anterior]   (requiere Docker, Java 21 y curl)
set -euo pipefail

raiz="$(cd "$(dirname "$0")/.." && pwd)"
# Por defecto, el commit desplegado en producción al empezar la fase 4 (V1–V11); pasa otro si producción ejecuta otro.
anterior="${1:-ce31609}"
nombre="proximolar-rollback-$$"
trabajo="$(mktemp -d)"
clave="$(head -c 18 /dev/urandom | od -An -tx1 | tr -d ' \n')"
pid_backend=""

# Detiene lo que haya arrancado este script: el backend, el contenedor efímero y el worktree temporal.
limpiar() {
  [ -n "$pid_backend" ] && kill "$pid_backend" 2>/dev/null || true
  docker rm -f "$nombre" >/dev/null 2>&1 || true
  git -C "$raiz" worktree remove --force "$trabajo/anterior" >/dev/null 2>&1 || true
  rm -rf "$trabajo"
}
trap limpiar EXIT

# Espera hasta que el backend responda en la API pública o falla tras el tiempo indicado.
esperar_api() {
  local puerto="$1" segundos=0
  until curl -fsS -o /dev/null "http://127.0.0.1:$puerto/api/comercios"; do
    segundos=$((segundos + 2)); [ "$segundos" -gt 180 ] && { echo "El backend no respondió en 180 s; log en $2"; tail -40 "$2"; return 1; }
    kill -0 "$pid_backend" 2>/dev/null || { echo "El backend terminó al arrancar; log:"; tail -60 "$2"; return 1; }
    sleep 2
  done
}

# Construye y arranca un backend desde un directorio, apuntando a la base efímera.
arrancar_backend() {
  local dir="$1" puerto="$2" log="$3"
  (cd "$dir/backend" && sh ./mvnw -q -B package -DskipTests)
  local jar; jar="$(ls "$dir"/backend/target/*.jar | grep -v plain | head -1)"
  DATABASE_URL="jdbc:postgresql://127.0.0.1:$puerto_bd/proximolar" DATABASE_USERNAME=proximolar DATABASE_PASSWORD="$clave" \
    PORT="$puerto" MAIL_ENABLED=false java -jar "$jar" > "$log" 2>&1 &
  pid_backend=$!
  esperar_api "$puerto" "$log"
}

echo "== PostgreSQL efímero ($nombre)"
docker run -d --rm --name "$nombre" -e POSTGRES_DB=proximolar -e POSTGRES_USER=proximolar -e POSTGRES_PASSWORD="$clave" \
  -p 127.0.0.1::5432 postgres:17-alpine >/dev/null
puerto_bd="$(docker port "$nombre" 5432/tcp | head -1 | sed 's/.*://')"
until docker exec "$nombre" pg_isready -U proximolar -d proximolar >/dev/null 2>&1; do sleep 1; done

echo "== Backend nuevo ($(git -C "$raiz" rev-parse --short HEAD), árbol de trabajo actual) migra el esquema"
arrancar_backend "$raiz" 18081 "$trabajo/nuevo.log"
docker exec "$nombre" psql -U proximolar -d proximolar -Atc "SELECT string_agg(version, ',' ORDER BY installed_rank) FROM flyway_schema_history WHERE success"
kill "$pid_backend"; wait "$pid_backend" 2>/dev/null || true; pid_backend=""

echo "== Backend anterior ($anterior) contra el esquema nuevo"
git -C "$raiz" worktree add --detach "$trabajo/anterior" "$anterior" >/dev/null
arrancar_backend "$trabajo/anterior" 18082 "$trabajo/anterior.log"
estado="$(curl -s -o /dev/null -w '%{http_code}' "http://127.0.0.1:18082/api/comercios")"
total="$(curl -s "http://127.0.0.1:18082/api/comercios" | grep -o '"slug"' | wc -l)"
echo "GET /api/comercios -> $estado ($total comercios en la respuesta)"
[ "$estado" = "200" ] || { echo "ROLLBACK FALLIDO: la API pública no responde"; exit 1; }
solicitud='{"nombreNegocio":"Ensayo de rollback","personaContacto":"Ensayo","email":"ensayo@example.com","telefono":"600000000","categoria":"Prueba","direccion":"Calle de prueba 1","descripcion":"Solicitud ficticia del ensayo de rollback","consentimientoPrivacidad":true,"sitioWeb":""}'
alta="$(curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' -d "$solicitud" "http://127.0.0.1:18082/api/solicitudes-comercio")"
echo "POST /api/solicitudes-comercio (versión anterior) -> $alta"
[ "$alta" = "201" ] || { echo "ROLLBACK FALLIDO: la versión anterior no puede escribir en el esquema nuevo"; exit 1; }
echo "ROLLBACK OK: la versión anterior arranca, lee y escribe contra el esquema nuevo. Los datos de las migraciones posteriores quedan intactos pero sin uso."
