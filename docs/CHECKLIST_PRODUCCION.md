# Lista de comprobación de producción (fase final)

Procedimiento para el propietario. **Nada de esto se ha ejecutado desde el repositorio**: no se ha desplegado, ni se ha
hecho push, ni se han tocado la base de datos, el homelab, Vercel, n8n o Caddy. Detalle de cada paso en `DESPLIEGUE.md`,
`SEGURIDAD.md` («Revisión de seguridad final»), `N8N_PRODUCCION.md` y `FUENTES_EVENTOS.md`.

Rama: `fase-4-administracion-agenda`. Migraciones nuevas respecto a producción: V12–V18 (si producción está en V11) o solo
V18 (si ya tiene la fase 4 validada en vista previa). Todas son aditivas.

## 0. Antes de desplegar (homelab, con Docker; nunca contra producción)

```bash
cd /srv/proyectos/proximolar            # o donde esté el repositorio
git switch fase-4-administracion-agenda
cd backend && ./mvnw verify             # unitarios + integración (Testcontainers). Deben pasar TODOS
cd ../frontend && npm ci && npm run lint && npm run typecheck && npm test && npm run build
cd .. && scripts/probar-rollback.sh 5905952   # fase 4 validada (V17) contra el esquema V18
scripts/probar-rollback.sh ce31609            # solo si producción sigue en V11
```

- [ ] `./mvnw verify` en verde. Incluye los casos no ejecutados todavía: `MigracionActualizacionIntegrationTest` (V11 → V18),
  `IngestaIntegrationTest` (operaciones masivas, clasificación, aprobación masiva a borrador y aprobaciones simultáneas),
  `AnaliticaIntegrationTest` (vistas sin doble conteo, límite de 366 días) y las suites de la fase 4.
- [ ] Ensayo de rollback correcto.
- [ ] Checksums V1–V11 iguales a producción (`OPERACIONES.md` §2).

## 1. Copia de seguridad

```bash
umask 077
docker exec proximolar-postgres pg_dump -U "$DATABASE_USERNAME" -Fc "$POSTGRES_DB" > proximolar-$(date +%F).dump
tar -czf proximolar-media-$(date +%F).tgz -C /ruta/del/volumen/media .   # si MEDIA_DIR ya existe
```

- [ ] Copia cifrada (`age`/`gpg`) y guardada fuera del servidor. Contiene hashes y datos de contacto.

## 2. Migraciones y backend

- [ ] Variables de backend (`DESPLIEGUE.md` §3): `MEDIA_DIR=/data/media` con volumen persistente, `MEDIA_URL_PUBLICA`,
  `ANALITICA_PRODUCCION=true` (solo producción), `INGESTA_PUBLICACION_AUTOMATICA=false`, `SOLICITUDES_TOKEN_FRONTEND`.
- [ ] Desplegar: `docker compose build backend && docker compose up -d backend`. En el log, Flyway aplica las migraciones
  pendientes sin error y Hibernate valida el esquema.
- [ ] `curl -i https://api.proximolar.es/api/comercios` → 200; `/api/eventos` → 200; `/api/admin/sesion` → 404 tras el
  cambio de Caddy (401 antes).
- [ ] Si la base de datos de producción no tiene administradores:
  `docker exec -it proximolar-backend java -jar app.jar --crear-administrador=<usuario> --nombre="<nombre>"` (la contraseña
  aparece una vez y el panel obliga a cambiarla).
- [ ] En el panel, **Candidatos → Reclasificar** una vez: los candidatos anteriores a V18 quedan «Sin clasificar» y la
  aprobación masiva los rechaza hasta entonces (siguen pudiendo aprobarse uno a uno).

## 3. Caddy (fichero del propietario; texto exacto en `SEGURIDAD.md`)

- [ ] Bloque `api.proximolar.es`: filtro de log que borra `X-Frontend-Token` y `X-Cliente-Ip` (F1), `respond 404` para
  `/api/admin*` y `/api/ingesta*` (I6), `request_body max_size 12MB`.
- [ ] Antes de cerrar `/api/ingesta`: n8n conectado a la red interna del backend.
- [ ] Bloque del panel (si se sirve con Caddy): solo LAN/Tailscale, HTTPS, `header_up X-Forwarded-For {remote_host}` y `header_up X-Real-IP {remote_host}` sin `trusted_proxies`, `max_size 16MB`. Nunca
  exponer `next start` del panel directamente (la IP del visitante sería falsificable).
- [ ] `caddy validate`, recarga y comprobación de que el log ya no contiene el token.
- [ ] **Rotar `SOLICITUDES_TOKEN_FRONTEND`** (los logs anteriores lo contienen): mismo valor en backend, Vercel y panel.

## 4. Panel de administración privado (homelab)

- [ ] Variables: `ADMIN_HABILITADO=true`, `API_URL=http://backend:8080/api`, `MEDIA_URL_PUBLICA`, `NODE_ENV=production`,
  `SOLICITUDES_TOKEN_FRONTEND`. Sin `NEXT_PUBLIC_GA_MEASUREMENT_ID`.
- [ ] `ORIGENES_DESARROLLO` solo afecta a `next dev` (por defecto `192.168.1.10`); no es necesaria en `next start`.
- [ ] Solo por HTTPS y red privada (la cookie `__Host-` exige `Secure`).
- [ ] Comprobar: acceso, cambio de contraseña, una fuente (Detalles/Editar/Ejecutar), un candidato, un informe y su CSV.

## 5. Web pública (Vercel)

- [ ] `ADMIN_HABILITADO` sin definir (el panel responde 404), `MEDIA_URL_PUBLICA`, `NEXT_PUBLIC_SITE_URL=https://proximolar.es`,
  `SOLICITUDES_TOKEN_FRONTEND` (rotado).
- [ ] `NEXT_PUBLIC_GA_MEASUREMENT_ID=G-LW58894E52` **solo en Production**, después de configurar la propiedad GA4
  (`SEARCH_CONSOLE_Y_GA4.md` §B: sin «cambios de página basados en el historial», retención 2 meses, sin Google Signals).
- [ ] Desplegar el backend **antes** que el frontend.

## 6. GA4 y analítica

- [ ] Ventana privada sin GPC: aviso de cookies visible y **ninguna** petición a Google antes de aceptar (pestaña Red).
- [ ] Tras aceptar: una sola vista por navegación en DebugView; `page_location` sin parámetros salvo `o`/`c`.
- [ ] Retirar en `/privacidad#cookies` borra `_ga`. Sin aviso en previsualizaciones de Vercel ni en el panel.

## 7. n8n (misma instancia; detalle en `N8N_PRODUCCION.md`)

- [ ] `PROXIMOLAR_API_URL=http://backend:8080/api` (red interna), sin ejecuciones de IAZUM en curso al reiniciar.
- [ ] Credenciales nuevas creadas en el panel de producción: una solo `EJECUTAR`, otra solo `LEER_INFORMES`.
- [ ] Reimportar los JSON es opcional; si se hace, como copia y nunca con dos copias activas.
- [ ] Probar primero los informes y luego la ingesta a mano; activar después. Revocar las credenciales de vista previa.

## 8. Activación de fuentes aprobadas (`FUENTES_EVENTOS.md`)

- [ ] Ninguna fuente se activa sola. En `/admin/ingesta/fuentes`, habilitar de pocas en pocas las clasificadas como «lista»
  (RSS de El Molar, San Agustín, Venturada, La Cabrera, Buitrago, Rascafría, Lozoyuela tras ver su aviso legal; API y RSS de
  Bustarviejo).
- [ ] Deshabilitar si estaban habilitadas: API de El Molar, RSS de Miraflores y RSS de Torrelaguna. No habilitar Sierra Norte,
  VisitMadrid ni organizadores deportivos sin permiso escrito.
- [ ] Tras una semana: revisar las fuentes marcadas como improductivas y los candidatos «Fuera del área».

## 9. Validación tras desplegar

- [ ] Ficha de un negocio, `/agenda`, `/agenda/enviar`, `/privacidad`, `/sitemap.xml` y `/robots.txt` (bloquea `/admin` y `/api/`).
- [ ] Un candidato aprobado queda como **borrador**; nada se publica sin revisión.
- [ ] Logs del backend sin errores durante la primera ingesta programada.

## 10. Vuelta atrás

- **Código**: volver a desplegar la imagen anterior (5905952 para la fase 4 validada; ce31609 si producción venía de V11).
  Las migraciones son aditivas: la versión anterior arranca contra el esquema nuevo (lo comprueba `probar-rollback.sh`).
- **Panel/Vercel**: «Promote» del despliegue anterior en Vercel; imagen anterior del panel en el homelab.
- **n8n**: desactivar el flujo nuevo, reactivar el anterior y revocar la credencial nueva.
- **Esquema** (solo si fuera imprescindible): `pg_restore --clean` de la copia del paso 1; se pierden los datos posteriores.
  Nunca borrar filas de `flyway_schema_history` ni usar `flyway repair` para ocultar diferencias.
