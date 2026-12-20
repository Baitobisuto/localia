# ProxiMolar Running (`/carreras`): progreso, decisiones y entrega

Documento único de la vertical de carreras. Fecha: 2026-12-20. Rama local `carreras-running` (worktree `.worktrees/carreras`,
excluido de Git en `.git/info/exclude`). Base: `2dbe096`. **Nada está desplegado ni publicado; no se ha hecho push.**

## 0. Estado para retomar

| Fase | Estado |
|---|---|
| A. Auditoría | Hecha (§1) |
| B. Competidores | Hecha, acotada (§2) |
| C. Contrato SEO | Implementado y comprobado en local con datos de prueba (§3) |
| D. Datos | Modelo, geografía oficial y capa de Iberika Trail (V22-V23); ingesta nacional **pendiente** (§4) |
| E. Buscador y fichas | Implementado (§5) |
| F. Comparador | Implementado, sin GPX procesado (§5) |
| G. Calendario | Implementado. **Recordatorios por email bloqueados** (§7) |
| H. Rendimiento y analítica | Parcial: sin mediciones de campo ni eventos nuevos (§7) |
| I. Pruebas | Unitarias y de HTML en local; integración con Docker **sin ejecutar** (§6) |

Commits locales: ver `git log --oneline 2dbe096..carreras-running` (backend, frontend y este documento).
Recuperación: la rama no toca `main`. Descartarla: `git worktree remove .worktrees/carreras && git branch -D carreras-running`.

## 1. Auditoría (fase A)

**Arquitectura real.** Next.js 16.3.4 (App Router, React 19, todo `force-dynamic` con SSR), Spring Boot 3.5.16 con Java 21,
PostgreSQL 17 con Flyway (V1-V21 antes de esta rama), Caddy, n8n para la ingesta y Docker Compose en el homelab. Capa única de
acceso a la API en `frontend/src/lib/api.ts`.

**Eventos deportivos.** Antes de esta rama no había modelo de carreras: un evento con la categoría «Deporte». En producción
(API pública, 2026-12-20), los 17 eventos próximos de «Deporte» mezclan carreras con torneos de mus y de pádel, una pista de
hielo y gimnasia rítmica. Las carreras a pie publicadas son:
- 8 ediciones de Iberika Trail 2027, dadas de alta por revisión editorial desde `datos/deportes/eventos-deportivos-2026-12.json`;
- 3 San Silvestres (Manzanares el Real y dos en Pinilla del Valle), de agendas municipales.

**Recorrido de un dato real (Iberika Trail Torrelaguna):**
1. Reglamento oficial consultado el 2026-12-17.
2. JSON editorial con evidencia.
3. `scripts/editorial-eventos.js` en el despliegue.
4. `evento` publicado.
5. Ficha `/torrelaguna/agenda/iberika-trail-torrelaguna-2027`, en `/sitemap.xml`, con JSON-LD `SportsEvent` desde `ec82595`/`facfd83`.

GoTrail (agregador) solo genera candidatos y la deduplicación editorial se hace por título, claves y hora (`b39087f`).

**Incidencias históricas** (evidencia en Git y en `PROXIMOLAR_PROGRESS.md`):

| Incidencia | Evidencia |
|---|---|
| Fuentes sin conexión que detenían el despliegue | `bb772e1`: clasificar fallos y reintento acotado |
| Revisión editorial incompleta y plan pasado como argumento | `2dbe096`: plan por fichero y stdin, reanudación |
| Duplicados por municipio, día o enlace | `b39087f`: identidad por título, claves y hora |
| SportsEvent anidados no leídos | `08a5569` |
| JSON-LD con datos supuestos o incompletos | `51296fb`, `ec82595` |
| Fechas de publicación tomadas como fecha del evento | `b8b76b1`, `c44066b` |
| Agenda vacía por municipios inactivos | `968f39e` |
| Despliegue: Compose, rollback y n8n | `4cc9aca` … `dcd12bd` |

Lecciones aplicadas aquí: nada se publica solo, la identidad no se deduce del día o del lugar, los fallos de una fuente no
borran datos y el JSON-LD solo lleva lo que consta.

**Línea base SEO de producción** (lectura pública, 2026-12-20):
- `robots.txt` permite todo salvo `/admin` y `/api/` y declara `/sitemap.xml`;
- el sitemap tiene 217 URL, de ellas 105 de agenda y 11 de carreras (8 de Iberika y 3 San Silvestres);
- `/carreras` responde 404 (ruta libre; las rutas estáticas de Next tienen prioridad sobre `/[municipioSlug]`).

**Sin datos:**
- Search Console: impresiones, clics, cobertura y consultas;
- GA4: entradas orgánicas;
- Core Web Vitals de campo.

No hay acceso autorizado desde aquí. Exportaciones que debe aportar el propietario:
- Search Console, Rendimiento: consultas y páginas de los últimos 3 meses, con filtro de página «/agenda/» y «/carreras»;
- Search Console, Indexación de páginas: el informe completo y el de sitemaps;
- Search Console, Core Web Vitals: móvil y ordenador;
- GA4: páginas de destino con canal «Organic Search».

**Entorno de trabajo.** Sin Docker, PostgreSQL ni navegador. Hay JDK 21 temporal y caché de Maven, así que los tests unitarios
del backend se ejecutan aquí; los de integración (Testcontainers) no.

**Conflictos con las normas del repositorio (requieren decisión, §7):**
- Recordatorios por email: AGENTS.md limita la API pública a lectura, salvo solicitudes y analítica.
- La navegación global vive en `frontend/src/app/layout.tsx`, que tiene cambios del propietario sin commitear (GA4): no se ha tocado.

## 2. Competidores (fase B, acotada)

Lectura de una página pública por sitio el 2026-12-20, con robots.txt comprobado y solo metadatos (title, H1, canonical,
meta robots, tipos de JSON-LD). No se copió contenido. Sin navegador, así que no se midieron interacciones ni UX móvil.

| Sitio (URL) | Verificado | Desconocido | Oportunidad |
|---|---|---|---|
| Runedia (`/calendario-carreras/espana/madrid/`) | 200. Title genérico «Carreras \| Runedia». **Canonical a `/calendario-carreras/`**: la página de Madrid no es canónica de sí misma. Sin JSON-LD de eventos | Tráfico; filtros en JS | Landings geográficas autocanónicas con H1 y title del ámbito |
| RUNNEA (`/carreras-populares/calendario/madrid/`) | 200. H1 «Carreras Populares Madrid», canonical propio, JSON-LD `Event` en el listado (5 en Madrid, 24 en el general) | Calidad de los datos; recorridos | Recorridos por edición (distancia, desnivel, precio) y comparador |
| Tiempazo (portada) | 200. `WebSite` + `SearchAction`. robots.txt bloquea `?view=`, `?date_from=` y `?date_to=` (facetas de fecha) | Páginas de detalle | Misma prudencia con facetas: aquí, búsquedas libres en noindex y solo landings curadas |
| Social Trail | Red social con app (`MobileApplication`) | — | Fuera de alcance (red social) |
| RockTheSport (`/es/calendario`) | Responde «Página no encontrada» | — | — |
| Runero | 429 «Vercel Security Checkpoint»: **no se ha evaluado** (no se elude un control de acceso) | Todo | — |
| RunNear (gorunnear.com) | Sin respuesta: **no evaluado** | Todo | — |

Decisiones:
1. Competir con datos por recorrido verificados en la fuente oficial, comparación y calendario, sin texto de relleno.
2. Landings autocanónicas solo cuando hay contenido.
3. Ningún diseño, texto ni dato copiado.

**Mapa de intenciones** (demanda cualitativa: no hay datos de volumen autorizados):

| Búsqueda | Ruta |
|---|---|
| «carreras populares Madrid» | `/carreras/madrid` |
| «trail Madrid 2027» | `/carreras/madrid/trail`, indexable cuando acote |
| «Iberika Trail Torrelaguna 2027» | Ficha existente |
| «Iberika Trail 2027» | `/carreras/circuito/iberika-trail` |
| «carreras cerca de El Molar» | `/carreras/madrid/el-molar` y búsqueda por radio |
| «carreras este fin de semana» | Búsqueda en noindex; landing de periodo **pendiente** (P1) |
| «carreras 10 km», «San Silvestre» | `/carreras/10k`; temática en la búsqueda, landing pendiente (P1) |

## 3. Contrato SEO (fase C)

Guía consultada: Google Search Central, datos estructurados de eventos (versión en español, actualizada el 2026-12-10).
Propiedades obligatorias `name`, `startDate` y `location` (`Place` con `name` y `address`); con `EventCancelled` no se quita
`startDate`. La página de navegación por facetas redirige a `/crawling/docs/faceted-navigation`.

| URL | Indexación | Canonical | Sitemap |
|---|---|---|---|
| `/carreras` | ≥3 carreras próximas | propia | sí, si es indexable |
| `/carreras/{provincia}` y `/carreras/{comunidad con varias provincias}` | ≥3 | propia | sí, si es indexable |
| `/carreras/{provincia}/{municipio}` | ≥3 | propia | sí, si es indexable |
| `/carreras/{tipo o distancia}` y `/carreras/{ámbito}/{tipo o distancia}` | ≥3 **y menos que su ámbito padre** (si no, duplicaría) | propia | sí, si es indexable |
| `/carreras/circuito/{serie}` | ≥3 | propia | sí, si es indexable |
| `?pagina=N` de una landing | como la landing; N fuera de rango → **404** | propia (`?pagina=N`) | no (se enlaza con `<a>` numerados) |
| `/carreras/buscar?...` | nunca (`noindex, follow`) | `/carreras` | no. Si equivale a una landing → **308**; parámetros sucios → redirección a la URL limpia |
| `/carreras/comparar`, `/carreras/mis-carreras` | nunca | propia | no |
| Ficha `/{municipio}/agenda/{slug}` | sin cambios (hasta 30 días después de terminar) | sin cambios | sigue en `/sitemap.xml` |
| Rutas desconocidas y slugs inválidos | 404 | — | — |

Reglas:
1. **Una URL por edición:** la ficha existente. Los recorridos viven en ella; no hay URL por recorrido ni redirecciones nuevas.
2. **Comunidades uniprovinciales:** Madrid, Asturias, Cantabria, Navarra, La Rioja, Murcia, Illes Balears, Ceuta y Melilla
   comparten slug con su provincia y tienen una sola página.
3. **Colisiones:** las facetas se resuelven antes que los municipios. `colisionesDeSlugs` las detecta y el sitemap las excluye.
4. **Mismo nombre de municipio:** en la expansión nacional, el slug será `nombre-provincia` si ya existe. El buscador muestra
   siempre la provincia.
5. **HTML inicial:**
   - H1, recuento, tarjetas con `<a href>` a las fichas, migas con `BreadcrumbList` y paginación numerada;
   - nada depende de JavaScript para el descubrimiento;
   - el buscador es un formulario GET.
6. **JSON-LD de la ficha:**
   - `SportsEvent` con `superEvent` (`EventSeries`) y un `subEvent` por recorrido (las marchas como `Event`), con la hora de salida y la zona de su provincia;
   - `offers` solo con precio publicado;
   - sin valoraciones ni imágenes inventadas.
7. **Ciclo de vida:** cancelado, aplazado y reprogramado se reflejan como en la agenda. No se crea una edición futura a
   partir de una pasada.
8. **Sitemap:** `/carreras/sitemap.xml` (landings). `lastmod` es el último `updated_at` de evento o carrera. Fuera de
   producción responde 404. `robots.txt` declara los dos sitemaps.

**Pasos en Search Console tras un despliegue aprobado (no ejecutados):**
1. Enviar `https://proximolar.es/carreras/sitemap.xml`.
2. Inspeccionar `/carreras/madrid`, `/carreras/circuito/iberika-trail` y una ficha de Iberika.
3. Pasar la ficha por la prueba de resultados enriquecidos. Aquí **no se ha ejecutado**: un analizador JSON no la sustituye.
4. Anotar la fecha como línea base y segmentar el rendimiento por la página «/carreras».

No se acreditará ninguna mejora SEO antes de medirla.

## 4. Datos (fase D)

**V22.**
- `comunidad_autonoma` (19) y `provincia` (52) con el código INE como id, desde el diccionario del INE a 1-1-2026, consultado
  el 2026-12-20. Provincias con su zona horaria (`Atlantic/Canary` en 35 y 38).
- `municipio.codigo_ine` y `provincia_id` para los 52 municipios existentes, por coincidencia exacta de nombre con el diccionario
  (por ejemplo, El Molar 28086 y El Boalo 28023).
- `nucleo_poblacion`: Mataelpino, sin coordenadas propias.
- `serie_carrera`.
- `carrera`, 1:1 con `evento`:
  - disciplina: asfalto, trail, cross, obstáculos, pista o mixta;
  - temáticas como facetas independientes;
  - `fecha_confirmada`, estado y plazos de inscripción y enlaces;
  - fuente y `fecha_verificacion` obligatorias.
- `recorrido_carrera`: modalidad CARRERA o MARCHA, distancia, desnivel, salida, precio mínimo y máximo con nota, terreno, GPX y nota.
- Todo opcional es null; las marchas no cuentan como carreras.

**V23.** Capa de carrera de las 9 ediciones de Iberika Trail (8 próximas y Pedrezuela 2026, ya celebrada) con 28 recorridos,
solo si el evento existe (mismo municipio, título y fecha). Es idempotente. Datos sin publicar:
- El Molar 2027: distancias de corta y larga y precio de la marcha → null;
- Mataelpino: el reglamento cita 20 y 21 km; se guarda 20 con la discrepancia en la nota;
- estado de inscripción: DESCONOCIDO (no se ha comprobado hoy).

**Panel.** `PUT /api/admin/eventos/{id}/carrera`:
- sustitución idempotente, con auditoría `EDITAR_CARRERA`;
- conserva el id (y el UID de calendario) de los recorridos con el mismo nombre;
- es la vía de las correcciones manuales con autor.

`DELETE` retira la capa sin tocar el evento. **Falta la pantalla del panel** (P1): hoy se usa la API con sesión de administrador.

**Búsqueda pública.** `GET /api/carreras`:
- filtros: comunidad, provincia, municipio, núcleo, serie, disciplina, tramo de distancia, km mínimo y máximo, temática,
  periodo, fechas e inscripción abierta;
- radio de 10, 25, 50, 100 o 200 km desde un municipio o desde un punto redondeado a 2 decimales;
- el radio cruza comunidades y provincias;
- `sinUbicacion` cuenta lo que no se puede situar.

Otros endpoints: `/indice`, `/comparar` y `/municipios/{m}/eventos/{e}/carrera`. El filtrado se hace en memoria sobre las
ediciones vigentes: vale para miles, pero para la escala nacional hay que pasarlo a SQL con índices (P1).

**Cobertura real.**
- 8 ediciones próximas con capa de carrera (Iberika Trail), en 1 provincia y 1 disciplina, y 0 duplicados en la muestra.
- Las 3 San Silvestres publicadas **no** tienen capa de carrera: no hay distancias verificadas, así que no aparecen en `/carreras`.
- **No se ha medido** la cobertura del 95 % de Madrid: falta enumerar un calendario oficial independiente como denominador
  (por ejemplo, el de la Federación de Atletismo de Madrid, que no tiene JSON-LD ni iCal). No se afirma cobertura nacional.

**Ingesta.** No se ha cambiado. Plan:
1. Mantener candidatos → revisión, como hoy.
2. Al aprobar un candidato deportivo, completar la capa de carrera con `PUT /carrera`.
3. Ampliar por provincias en lotes, priorizando organizadores, federaciones y ayuntamientos.
4. Cargar el resto de municipios del INE y sus coordenadas (Nomenclátor del IGN) en un lote revisado, no en esta rama.

## 5. Páginas y flujos implementados

| Ruta | Qué hay |
|---|---|
| `/carreras` | Buscador; próximas carreras por mes; enlaces por comunidad y provincia, tipo, distancia y circuito; navegación propia «Explorar · Comparar · Mis carreras» |
| `/carreras/...` | Landings del contrato §3, con estado vacío útil (sin carreras: 200 y noindex) |
| `/carreras/buscar` | Ver abajo |
| Ficha de evento | Bloque «La carrera»: disciplina, circuito, temáticas, fecha confirmada o provisional, inscripción, botón «Inscripción oficial» (medido como `CLIC_INSCRIPCION`), reglamento, resultados, «Guardar» y por cada recorrido sus cifras («No publicado» si faltan), desnivel por km rotulado «calculado», «Comparar» y calendario. Fuente y fecha de verificación visibles |
| Calendario | Un clic desde la ficha: `.ics?recorrido=ID` (UID `recorrido-{id}@proximolar.es`, TZID de península o Canarias, día completo sin hora, sin fin inventado, escape y plegado RFC 5545), `&avisos=1` (VALARM 7 días y 1 día antes), Google Calendar y Outlook. Avisa de que el .ics no se actualiza solo |
| `/carreras/comparar?r=1,2,3` | Tabla de 2-3 recorridos (fecha, salida, lugar, tipo, distancia, desnivel, desnivel por km calculado, terreno, precio, inscripción, GPX oficial, verificación). Sin puntuación de dificultad: no hay método ni datos suficientes |
| `/carreras/mis-carreras` | Guardadas en `localStorage`, próximas y pasadas, quitar y borrar todo. Sin cuenta |

`/carreras/buscar` ofrece:
- lugar con filtro sin tildes, con los núcleos como alias y la provincia como contexto;
- radio de 25, 50 o 100 km, en línea recta y explicado;
- «Usar mi ubicación», solo a petición, redondeada y nunca guardada;
- periodo (fin de semana, 7 o 30 días), tipo y distancia;
- en «Más filtros»: temática, fechas, orden e inscripción abierta;
- recuerda en el navegador la última búsqueda (sin coordenadas), con «Repetir» y «Olvidar»;
- funciona sin JavaScript.

**No implementado:**
- mapa (opcional en el encargo; necesita un proveedor de teselas autorizado);
- procesado de GPX (solo enlace al oficial);
- landings de periodo y temática;
- enlace a `/carreras` en la navegación global (§7).

## 6. Pruebas (comandos y resultados reales)

| Comando | Resultado |
|---|---|
| `backend: sh ./mvnw -q -o test -Dtest='!*IntegrationTest'` (JDK 21 temporal) | **OK**: 110 tests, 0 fallos (7 nuevos en `CarreraServiceTest`: tramos sin marchas, estado de inscripción honesto, radio entre Madrid y Guadalajara, sin ubicación contada, dos carreras del mismo pueblo y día sin fusionar, paginación, filtros, redondeo de la ubicación y validación del panel) |
| `backend: ./mvnw verify` (incluye `CarrerasIntegrationTest`: geografía, API, idempotencia del panel y de V23, 401 sin sesión) | **NO VERIFICADO**: requiere Docker. Ejecutar en el host |
| `frontend: npm run lint`, `npm run typecheck` | **OK** |
| `frontend: npm test` | **OK**: 28 tests (8 nuevos en `tests/carreras.test.mjs`: contrato de URLs, indexación, búsqueda normalizada, lugares sin tildes, formato de lo que falta, ICS con DST y Canarias, JSON-LD) |
| `frontend: npm run build` | **OK** |
| `NODE_ENV=production INDEXABLE=true npm run build` y después `node scripts/comprobar-seo-carreras.mjs http://127.0.0.1:3100 --indexable` contra `next start` y `tests/fixtures/api-simulada.mjs` (datos de prueba locales) | **OK**, código de salida 0: 12 páginas con title único, sitemap con 3 URL y robots.txt con los dos sitemaps |
| El mismo comprobador sin `--indexable` contra un servidor sin `INDEXABLE` (staging) | **OK**: todo en noindex y `/carreras/sitemap.xml` responde 404 |

El comprobador SEO verifica:
- HTTP 200 y 404;
- un H1, title único, canonical, meta robots y JSON-LD válido;
- `SportsEvent.subEvent` visible en la página;
- ICS del recorrido;
- 308 a la landing curada y limpieza de parámetros;
- sitemap: XML, cada URL indexable y autocanónica, y **indexable ⇔ incluida en el sitemap**.

Primer hallazgo corregido: con los datos actuales, `/carreras/trail` y `/carreras/madrid/trail` duplicaban a su ámbito. Ahora
son noindex hasta que acoten.

**Sin verificar:**
- prueba de resultados enriquecidos;
- Core Web Vitals (no hay navegador ni datos de campo);
- teclado y lectores de pantalla en un navegador real;
- flujos móviles con interacción;
- fichas sin capa de carrera contra la API simulada (el código trata el 404 como «no es carrera» y cualquier error como ausencia).

## 7. Bloqueos, dependencias y pendientes

**Necesitan decisión del propietario:**
1. **Recordatorios por email** (apertura de inscripción, 48 h antes del cierre, 7 días y 24 h antes, cambios): suponen un POST
   público con datos personales y consentimiento, en conflicto con AGENTS.md (API pública solo de lectura, salvo solicitudes y
   analítica), y un servicio de envío autorizado (hay rastro de Resend en `8ea57d7`, sin autorización para este uso). **No
   implementado.** El calendario con avisos cubre «recordar» sin datos personales.
2. **Enlace global a `/carreras`** en la cabecera y el pie: está en `layout.tsx`, que tiene cambios sin commitear del propietario.
   Hacerlo tras integrar sus cambios (una línea en el pie y otra en la cabecera).
3. **Nuevos tipos de medición** (comparar, calendario, guardar): requieren V24 para ampliar el CHECK de `metrica_diaria.tipo`.
   Hoy solo se mide `CLIC_INSCRIPCION` y las vistas; el resto no está instrumentado.

**P0 pendientes:**
- `./mvnw verify` en el host;
- capa de carrera para las 3 San Silvestres (con fuente oficial) y ampliación de Madrid;
- medición de cobertura con un denominador oficial;
- pantalla del panel para la capa de carrera.

**P1:**
- filtrado de `/api/carreras` en SQL;
- municipios del INE y coordenadas del IGN;
- `fin_efectivo` con la zona de Canarias (hoy se calcula en hora peninsular: una hora de desfase en Canarias);
- landings de periodo y temática con regla de unicidad;
- mapa opcional;
- GPX acotado;
- campos para patrocinio futuro claramente rotulado (sin implementar).

## 8. Despliegue y reversión (para el propietario; **no ejecutado**)

1. En el host: `git fetch` desde el worktree o integrar la rama `carreras-running` en `main` (merge local) y revisar el diff.
2. `cd backend && ./mvnw verify`, con Docker: debe pasar `CarrerasIntegrationTest` y `MigracionActualizacionIntegrationTest`.
3. Copia de seguridad de la base (el script de despliegue ya la hace en `backups/`).
4. **Backend primero.**
   - Flyway aplica V22 y V23: tablas nuevas, columnas nulas en `municipio` y datos de Iberika si las ediciones existen.
   - Comprobar `GET /api/carreras/indice` (19 comunidades) y `GET /api/carreras?provincia=madrid` (8 ediciones).
   - El frontend actual no usa estos endpoints.
5. **Frontend después.** Con el backend antiguo, `/carreras` daría error 500. Con producción indexable:
   - ejecutar `node scripts/comprobar-seo-carreras.mjs https://proximolar.es --indexable`;
   - incluye que `robots.txt` liste `/carreras/sitemap.xml`.
6. Search Console: pasos de §3, solo con aprobación.

**Reversión:**
- Frontend: volver a la imagen o commit anterior (las fichas siguen funcionando).
- Backend: volver a la imagen anterior. V22 y V23 son aditivas y el código anterior las ignora, así que no hace falta revertir el
  esquema.
- Si se quisiera retirar el esquema, una migración nueva:
  `DROP TABLE recorrido_carrera, carrera, serie_carrera, nucleo_poblacion; ALTER TABLE municipio DROP COLUMN provincia_id, DROP COLUMN codigo_ine; DROP TABLE provincia, comunidad_autonoma;`
- Nunca editar V22 ni V23 una vez aplicadas.

**Impacto en recursos:** 2 tablas de referencia pequeñas, 4 tablas nuevas casi vacías y 2 columnas. Las landings hacen 2-3
llamadas a la API por petición y el sitemap de carreras una por landing candidata. Sin dependencias nuevas.
