# Despliegue de la fase 4 (procedimiento para el propietario)

> Fase final: la secuencia resumida y actualizada (V18, Caddy, n8n, fuentes) está en `CHECKLIST_PRODUCCION.md`.

**Nada de esto se ha ejecutado.** Este repositorio no despliega, no hace push y no toca producción. Los ficheros `compose.yml`,
`Caddyfile` y `backend/Dockerfile` del homelab son del propietario, no están versionados y **no se han modificado**: abajo se
proponen los cambios como texto para que el propietario decida.

## 1. Antes de desplegar (en el host de desarrollo, con Docker)

```bash
cd backend && ./mvnw verify                  # unitarios + integración (Testcontainers). Deben pasar TODOS.
cd ../frontend && npm ci && npm run lint && npm run typecheck && npm run build
cd .. && scripts/probar-rollback.sh ce31609  # la versión de producción arranca, lee y escribe contra el esquema V18
scripts/probar-rollback.sh 5905952           # la fase 4 validada en vista previa (V17) contra el esquema V18
```

Pruebas de integración escritas en la fase 4 y **no ejecutadas todavía** (este entorno no tiene Docker):
`AdministracionIntegrationTest`, `GestionCatalogoIntegrationTest`, `AgendaIntegrationTest`, `IngestaIntegrationTest`,
`AnaliticaIntegrationTest` y la ampliación de `MigracionActualizacionIntegrationTest` (V11 → V17 conservando datos).

Comprueba también los checksums de V1–V11 frente a producción (`OPERACIONES.md` §2): no deben haber cambiado.

## 2. Copia de seguridad

```bash
docker exec proximolar-postgres pg_dump -U "$DATABASE_USERNAME" -Fc "$POSTGRES_DB" > proximolar-antes-fase4-$(date +%F).dump
```

Guárdala fuera del servidor. A partir de V13 haz también copia del volumen de medios (`MEDIA_DIR`).

## 3. Variables de entorno nuevas

### Backend

| Variable | Valor recomendado en producción | Notas |
|---|---|---|
| `MEDIA_DIR` | `/data/media` | Directorio persistente de fotos subidas. Debe ser un **volumen** (fuera del contenedor y de Git). |
| `MEDIA_URL_PUBLICA` | `https://api.proximolar.es/media` | Base de las URLs públicas de las fotos. |
| `INGESTA_PUBLICACION_AUTOMATICA` | `false` | Déjalo en `false`. Ver `AGENDA_Y_AGENTES.md`. |
| `INGESTA_MAXIMO_BYTES` | `2097152` (por defecto) | Tamaño máximo por descarga de una fuente. |
| `ANALITICA_PRODUCCION` | `true` **solo en producción** | Si es `false` (por defecto), todo se registra como tráfico de prueba y no cuenta. |
| `ANALITICA_RETENCION_MESES` | `25` (por defecto) | Borrado automático de contadores antiguos. |
| `SOLICITUDES_TOKEN_FRONTEND` | secreto aleatorio largo (ya existía) — **obligatorio** | Mismo valor en Vercel. Con él, el límite es por visitante y la analítica solo acepta lo que llega por `/api/metrica`; sin él, cualquiera podría inflar el ranking llamando a la API. |

### Frontend público (Vercel)

| Variable | Valor | Notas |
|---|---|---|
| `MEDIA_URL_PUBLICA` | `https://api.proximolar.es/media` | Añade el origen a la CSP de imágenes. |
| `ADMIN_HABILITADO` | **sin definir** | El panel debe responder 404 en Vercel. |

| `NEXT_PUBLIC_GA_MEASUREMENT_ID` | `G-LW58894E52` **solo en el entorno Production** | Google Analytics 4 con consentimiento previo. Es pública (va en el JavaScript), no es un secreto. Al ser `NEXT_PUBLIC_*` se fija **en el build**: tras cambiarla hay que redesplegar. No la definas en Preview ni Development (aunque el código también exige `VERCEL_ENV=production` en Vercel y el dominio `proximolar.es`). En un despliegue Docker debe pasarse como **argumento de build** (`ARG`/`ENV` antes de `next build`), no solo en tiempo de ejecución. |
| `NEXT_PUBLIC_SITE_URL` | `https://proximolar.es` (ya existía) | GA4 solo actúa en este dominio. |

**Obligatorio** antes de definir `NEXT_PUBLIC_GA_MEASUREMENT_ID` (la política de privacidad lo afirma): configura la propiedad
de GA4 según `SEARCH_CONSOLE_Y_GA4.md` §B (sobre todo:
desactivar «cambios de página basados en el historial del navegador», retención de 2 meses, Google Signals desactivado y
redacción de parámetros). Search Console API: **no** se configura (no hay credenciales ni código).

### Frontend del panel (instancia privada en el homelab)

`ADMIN_HABILITADO=true`, `API_URL=http://backend:8080/api` (red interna), `MEDIA_URL_PUBLICA`, `NODE_ENV=production` y
`SOLICITUDES_TOKEN_FRONTEND` (mismo valor que el backend: sin él, el bloqueo de acceso por conexión no distingue al visitante y
todos los intentos cuentan como el mismo origen). **No** definas `NEXT_PUBLIC_GA_MEASUREMENT_ID` en esta instancia (de todos modos
se ignora con `ADMIN_HABILITADO=true`). El panel se sirve solo detrás de Caddy, que debe sobrescribir `X-Forwarded-For` y `X-Real-IP` con la IP real (`header_up … {remote_host}`, sin `trusted_proxies`; ver `SEGURIDAD.md`, F2). Sirve el panel
solo a través de una red privada (VPN, Tailscale o acceso restringido por IP); no lo publiques en Internet.

## 4. Cambios propuestos (no aplicados) en ficheros del propietario

`compose.yml`, servicio `backend`:

```yaml
    environment:
      # …las existentes…
      MEDIA_DIR: /data/media
      MEDIA_URL_PUBLICA: https://api.proximolar.es/media
      ANALITICA_PRODUCCION: "true"
      INGESTA_PUBLICACION_AUTOMATICA: "false"
      SOLICITUDES_TOKEN_FRONTEND: ${SOLICITUDES_TOKEN_FRONTEND}
    volumes:
      - proximolar_media:/data/media
# y en volumes: proximolar_media:
```

`Caddyfile`, bloque `api.proximolar.es`. Hoy hace `reverse_proxy` de todo: `/api/admin` y `/api/ingesta` están protegidos por
token, pero no hace falta exponerlos en Internet si el panel y n8n llegan por la red interna:

```
api.proximolar.es {
    log { output stdout format json }
    @privado path /api/admin* /api/ingesta*
    respond @privado 404
    reverse_proxy backend:8080
}
```

`backend/Dockerfile`: considera ejecutar como usuario no root (`USER 10001`) y dar a ese usuario permisos sobre `/data/media`.

## 5. Despliegue y verificación

1. Copia de seguridad (§2).
2. Despliega el backend nuevo. Flyway aplica V12–V18 al arrancar (7 migraciones desde V11, o solo V18 desde la vista previa); revisa el log.
3. Comprueba: `GET /api/comercios` (200 y los 81 negocios), `GET /api/eventos` (200, lista vacía), `GET /api/admin/sesion` sin
   token (401), `GET /api/ingesta/fuentes` sin token (401, o 404 si aplicaste el cambio de Caddy).
4. Crea el primer administrador por CLI (no hay administrador ni contraseña por defecto):
   `docker exec -it proximolar-backend java -jar app.jar --crear-administrador=tu-usuario --nombre="Tu nombre"`. La contraseña
   aleatoria aparece una sola vez; el panel obliga a cambiarla en el primer acceso.
5. Despliega el frontend público en Vercel y el panel en el homelab.
6. Verifica la ficha de un negocio, `/agenda`, `/agenda/enviar` y `/privacidad` (versión 2026-12-10, revisión 2).
7. GA4: en una ventana privada sin GPC, el aviso de cookies aparece y **no** hay peticiones a Google antes de aceptar (pestaña
   Red). Tras aceptar, en GA4 → Tiempo real / DebugView: una vista por navegación y `page_location` sin parámetros salvo `o`/`c`.
   «Rechazar o retirar» en `/privacidad#cookies` borra las cookies `_ga`. En una previsualización de Vercel no debe salir el aviso.
8. Panel: abre `/admin/analitica/comercios`, un informe, descarga el CSV e imprime una página de prueba.

## 6. Rollback

- **Solo código**: vuelve a desplegar la imagen anterior (ce31609). El ensayo `scripts/probar-rollback.sh` comprueba que arranca,
  lee y escribe contra el esquema V17. Las tablas nuevas quedan sin uso y sin efecto sobre lo público.
- **Esquema** (solo si fuese imprescindible): restaura la copia de §2 con `pg_restore --clean`. Se pierden los datos creados
  después (eventos, candidatos, métricas, cambios del panel). **No** borres filas de `flyway_schema_history` a mano ni uses
  `flyway repair` para ocultar diferencias.
