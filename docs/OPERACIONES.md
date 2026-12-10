# Operaciones: pruebas, migraciones, importación y configuración

Revisión: 2026-12-10. Todo lo que sigue se ejecuta **en tu host de desarrollo o en el homelab, por ti**. Este workspace no tiene Docker ni base de datos y no ha tocado producción.

## 1. Pruebas del backend (Testcontainers)

Requieren Docker en la máquina donde se ejecutan. Levantan un PostgreSQL efímero propio; **nunca usan la base de datos de producción** (no leen `DB_URL`).

```bash
cd backend
./mvnw verify                                  # todos los tests (unitarios + integración con Testcontainers)
./mvnw test -Dtest=LimiteSolicitudesFilterTest # solo el límite de solicitudes (no necesita Docker)
./mvnw test -Dtest=CatalogoIntegrationTest     # migraciones V1–V9 + API de catálogo
./mvnw package -DskipTests                     # solo compilación
```

En Windows: `./mvnw.cmd verify`. Si `./mvnw` no tiene permiso de ejecución: `sh ./mvnw verify`.

`CatalogoIntegrationTest.migracionAmpliacionImportaComerciosConFuentes` comprueba que, tras V8, hay 81 negocios reales y todos tienen fuente; que Café Plaza tiene 13 franjas y Repsol N-I 7; que existen las categorías nuevas, y que V7 asigna subcategorías.

## 2. Verificar checksums de Flyway antes de desplegar

Flyway rechaza arrancar si una migración aplicada cambió (`validateOnMigrate`). Para comprobarlo antes, consulta el historial de producción **en modo lectura**:

```sql
SELECT installed_rank, version, description, checksum, success
FROM flyway_schema_history ORDER BY installed_rank;
```

Compara con los checksums de esta rama, calculados con `ChecksumCalculator` de Flyway 11.7.2:

| Versión | Fichero | Checksum |
|---|---|---|
| 1 | V1__esquema_inicial.sql | 407287364 |
| 2 | V2__municipio_y_categorias.sql | -1916104190 |
| 3 | V3__comercios_reales_el_molar.sql | 814845901 |
| 4 | V4__solicitudes_comercio_y_publicidad.sql | 1914754190 |
| 5 | V5__supermercados_confirmados_el_molar.sql | -1966829767 |
| 6 | V6__horario_oficial_bm_urban.sql | -20416303 |
| 7 | V7__procedencia_imagenes_y_datos_ampliados.sql | -927085275 |
| 8 | V8__comercios_el_molar_ampliacion_2026_12.sql | 1601059057 |
| 9 | V9__primera_fotografia_y_candidatas.sql | -1539328907 |

- Las versiones 1–5 deben coincidir exactamente con producción. Si V5 no aparece o su checksum difiere, **no despliegues**: revisa qué V5 está aplicada.
- 6–9 aún no deberían existir en producción. Se aplicarán en orden al arrancar.
- **Nunca** edites una migración aplicada ni uses `flyway repair` sin entender la causa.

Ensayo recomendado sin riesgo: restaurar un `pg_dump` de producción en un contenedor PostgreSQL temporal y arrancar el backend nuevo contra él. Así se comprueba que V6–V9 se aplican limpias sobre los datos reales.

## 3. Estrategia de recuperación de datos

1. **Antes de cada despliegue:** `pg_dump -Fc` de la base de producción, fechado, guardado fuera del contenedor.
2. Si una migración falla a mitad, PostgreSQL revierte la transacción de esa migración (DDL transaccional) y Flyway la marca como fallida. Corrige con una migración nueva tras restaurar o reparar; no edites la fallida.
3. Si un dato importado es erróneo, no borres a mano: añade una **migración compensatoria** (`UPDATE comercio SET activo = FALSE WHERE slug = …` o corrige el campo), con su fuente y su fecha.
4. Restauración completa (último recurso): `pg_restore --clean` del volcado previo y desplegar la versión anterior del backend.

## 4. Importar un nuevo lote de negocios

1. Añade un JSON en `datos/` con el mismo formato que `comercios-el-molar-2026-12.json`. Cada negocio necesita al menos dos fuentes con URL y fecha. `verificado: true` solo con evidencia (web oficial u OSM) y siempre con `fechaVerificacion`.
2. Genera la migración (el script valida y se niega a sobrescribir):
   ```bash
   node scripts/generar-migracion-comercios.mjs datos/<lote>.json backend/src/main/resources/db/migration/V<n>__<descripcion>.sql
   ```
3. Revisa el SQL y ejecuta `./mvnw verify`.

La migración es idempotente: no inserta slugs ya existentes en el municipio, no duplica fuentes y solo crea horarios si el negocio no tiene ninguno. Nunca sobrescribe datos existentes.

## 5. Variables de entorno nuevas

| Variable | Dónde | Efecto | Por defecto |
|---|---|---|---|
| `SOLICITUDES_TOKEN_FRONTEND` | Backend **y** Vercel (mismo valor, secreto aleatorio ≥ 32 caracteres) | Permite limitar por visitante real: el backend solo acepta `X-Cliente-IP` si llega con este token | Vacío: se limita por IP de origen (Vercel) + límite global |
| `SOLICITUDES_LIMITE_CLIENTE` | Backend | Solicitudes por visitante y ventana | 5 |
| `SOLICITUDES_LIMITE_ORIGEN` | Backend | Solicitudes por IP de origen y ventana | 20 |
| `SOLICITUDES_LIMITE_GLOBAL` | Backend | Solicitudes totales por ventana | 100 |
| `SOLICITUDES_LIMITE_VENTANA` | Backend | Duración ISO-8601 de la ventana | `PT10M` |
| `CLOUDFLARE_WEB_ANALYTICS_TOKEN` | Vercel | Activa el beacon de Cloudflare Web Analytics, la CSP correspondiente y el aviso en `/privacidad` | Vacío: desactivado |

Genera el token con `openssl rand -hex 32`. No lo guardes en Git.

**Cabeceras del proxy:** el backend usa `server.forward-headers-strategy: native`. Tomcat solo confía en `X-Forwarded-For` si la conexión viene de una red privada o loopback (Caddy en la red Docker). Caddy, por defecto, **reemplaza** la cabecera `X-Forwarded-For` que envía el cliente, así que no hay que tocar el Caddyfile. Si algún día el backend se expone sin Caddy, desactiva esa opción.
