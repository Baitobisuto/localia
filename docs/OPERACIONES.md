# Operaciones: pruebas, migraciones, importación y configuración

Revisión: 2026-12-10. Todo lo que sigue se ejecuta **en tu host de desarrollo o en el homelab, por ti**. Este workspace no tiene Docker ni base de datos y no ha tocado producción.

## 0. Versiones

- **Java 21:** `<java.version>21</java.version>` en `backend/pom.xml`.
- **Spring Boot 3.5.16**, con Flyway 11.7.2 y Hibernate gestionados por el parent.
- **Maven:** el Maven Wrapper 3.3.4 (`distributionType=only-script`) descarga Maven 3.9.16; no hace falta instalar Maven.
- **Node.js:** para el frontend; usa `npm ci` (el `package-lock.json` está sincronizado). La validación se hizo con Next.js 16.3.4.

## 1. Pruebas del backend (Testcontainers)

Requieren Docker en la máquina donde se ejecutan. Levantan un PostgreSQL efímero propio; **nunca usan la base de datos de producción** (no leen `DB_URL`).

```bash
cd backend
./mvnw verify                                  # todos los tests (unitarios + integración con Testcontainers)
./mvnw test -Dtest=LimiteSolicitudesFilterTest # solo el límite de solicitudes (no necesita Docker)
./mvnw test -Dtest=CatalogoIntegrationTest     # migraciones V1–V11 en limpio + API de catálogo
./mvnw test -Dtest=MigracionActualizacionIntegrationTest # actualización V5 → V11 con datos previos
./mvnw package -DskipTests                     # solo compilación
```

En Windows: `./mvnw.cmd verify`. Si `./mvnw` no tiene permiso de ejecución: `sh ./mvnw verify`.

`MigracionActualizacionIntegrationTest` reproduce el estado de producción:
- migra solo hasta V5 e inserta una solicitud;
- aplica el resto y comprueba que la versión final es 11, que `validate()` pasa y que la solicitud y los negocios anteriores a V6 no cambian;
- comprueba que hay 81 negocios reales;
- reejecuta V8 y V11 para demostrar que son idempotentes.

`CatalogoIntegrationTest.migracionesRevisionYHorariosVerificados` comprueba:
- 22 negocios con horario;
- las notas de horario;
- Taller Miguel pendiente de revisión;
- el teléfono corregido de Molar Gym;
- la fecha de captura de la foto de 2002.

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
| 8 | V8__comercios_el_molar_ampliacion_2026_12.sql | -784014882 |
| 9 | V9__primera_fotografia_y_candidatas.sql | -1539328907 |
| 10 | V10__nota_horario_fecha_captura_y_revision_datos.sql | 486693537 |
| 11 | V11__horarios_verificados_el_molar_2026_12.sql | -1793118399 |

**V8 se regeneró en la fase 3.** Su checksum anterior era 1601059057. Corrige teléfonos y direcciones con las webs oficiales (Hostal Azul, Hostal Landhaus, Pinturas Isaval, Tecventana, La Dehesilla, Once Olivos y Molar Gym) y cambia el cierre de las 24:00 a las 23:59.

Esto solo es aceptable porque V8 **no se ha aplicado en ningún entorno**: producción está en V5. Si la hubieras aplicado en una base local, recréala; no uses `flyway repair` en producción.

- Las versiones 1–5 deben coincidir exactamente con producción. Si V5 no aparece o su checksum difiere, **no despliegues**: revisa qué V5 está aplicada.
- 6–11 aún no deberían existir en producción. Se aplicarán en orden al arrancar.
- **Nunca** edites una migración aplicada ni uses `flyway repair` sin entender la causa.

Ensayo recomendado sin riesgo: restaurar un `pg_dump` de producción en un contenedor PostgreSQL temporal y arrancar el backend nuevo contra él. Así se comprueba que V6–V11 se aplican limpias sobre los datos reales.

## 2 bis. Ensayo de rollback (versión anterior con el esquema nuevo)

```bash
scripts/probar-rollback.sh            # por defecto: ce31609 (producción al empezar la fase 4, V1–V11)
scripts/probar-rollback.sh <commit>   # si producción ejecuta otro commit
```

Necesita Docker, Java 21 y curl en el host. El script:
1. Levanta un PostgreSQL 17 efímero, accesible solo en 127.0.0.1 y con un puerto aleatorio.
2. Arranca el backend de esta rama, que migra hasta la última versión (V17 en la fase 4).
3. Arranca el backend anterior desde un `git worktree` temporal contra ese mismo esquema y exige que `GET /api/comercios` devuelva 200
   y que `POST /api/solicitudes-comercio` devuelva 201 (la versión anterior sigue escribiendo en las tablas ampliadas).
4. Al terminar lo elimina todo.

Nunca usa la base de producción.

Por qué debería funcionar:
- Los cambios de V6–V11 son aditivos: columnas nulables o con valor por defecto, una tabla nueva y filas nuevas.
- Hibernate `validate` admite columnas que la entidad no conoce.
- Flyway 11 ignora por defecto las migraciones aplicadas que la versión antigua no tiene (`ignoreMigrationPatterns = *:future`).

El script es la prueba real. Si falla, no despliegues.

**Procedimiento de despliegue:**
1. `pg_dump -Fc` de producción.
2. Comparar `flyway_schema_history` con la tabla anterior.
3. `./mvnw verify` y `scripts/probar-rollback.sh`.
4. Desplegar el backend, que aplica V6–V11 al arrancar.
5. Desplegar el frontend.
6. Comprobar `/api/comercios`, `/el-molar/abierto-ahora` y una ficha.

**Rollback:**
- Desplegar la imagen anterior del backend y del frontend. El esquema nuevo es compatible, así que no hace falta restaurar.
- Solo si los datos nuevos son incorrectos: añadir una migración compensatoria o, como último recurso, `pg_restore` del volcado.

## 2 ter. Integración frontend + backend en local

```bash
docker compose up -d                                         # PostgreSQL de desarrollo (nunca producción)
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
cd frontend && npm ci && API_URL=http://localhost:8080/api npm run dev
```

Validación del frontend: `npm run lint && npm run typecheck && npm run build`.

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

## 4 bis. Importar horarios verificados

1. Añade los horarios a un JSON con el formato de `datos/horarios-el-molar-2026-12.json`:
   - franjas `HH:MM` crecientes y sin solapes;
   - `"cerrado"` solo si la fuente lo dice;
   - el cierre a medianoche se escribe como `23:59` y la web lo muestra como 24:00;
   - una fuente `WEB_OFICIAL` con su fecha.
   Los días que no publica la fuente se dejan sin dato.
2. Genera la migración: `node scripts/generar-migracion-comercios.mjs --horarios datos/<lote>.json backend/src/main/resources/db/migration/V<n>__<descripcion>.sql`. Solo inserta horario en negocios que no lo tengan.

Para importar fotos autorizadas, sigue [FOTOS_CHECKLIST.md](FOTOS_CHECKLIST.md), que usa `scripts/generar-migracion-imagenes.mjs`.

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

## 6. Fase 4 (V12–V17)

- Variables nuevas, cambios propuestos en `compose.yml`/`Caddyfile` y procedimiento de despliegue y rollback: `DESPLIEGUE.md`.
- Esquema y migraciones: `BASE_DATOS.md`. Tareas periódicas: `MANTENIMIENTO.md`.
- Pruebas de integración nuevas que hay que ejecutar en el host con Docker antes de desplegar: `AdministracionIntegrationTest`,
  `GestionCatalogoIntegrationTest`, `AgendaIntegrationTest`, `IngestaIntegrationTest`, `AnaliticaIntegrationTest` y la ampliación
  de `MigracionActualizacionIntegrationTest` (V11 → V17).
