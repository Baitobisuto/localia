# ProxiMolar Running (`/carreras`): progreso, decisiones y entrega

Documento único de la vertical de carreras. Fecha: 2026-12-20. Rama local `carreras-running` (worktree `.worktrees/carreras`,
excluido de Git en `.git/info/exclude`). Base: `2dbe096`. **Nada está desplegado ni publicado; no se ha hecho push.**

## 0. Estado para retomar

| Fase / prioridad | Estado |
|---|---|
| A. Auditoría | Hecha (§1) |
| B. Competidores | Hecha, acotada (§2) |
| C. Contrato SEO | Implementado y comprobado en local con datos de prueba (§3, §9.3) |
| D. Datos | V22-V28. Geografía INE completa (8.132 municipios), 10 fuentes de carreras verificadas, cobertura medida (§4, §9.2) |
| E. Buscador y fichas | Implementado; «Dónde» acepta cualquier población oficial (§5, §9.6) |
| F. Comparador | Implementado (§5) |
| G. Calendario y recordatorios | Calendario implementado. Recordatorios por email implementados con **entrega simulada** (§9.5) |
| H. Rendimiento y analítica | Parcial: sin mediciones de campo ni eventos nuevos (§7) |
| I. Pruebas | Unitarias, de HTML y de SEO en local; integración con Docker **sin ejecutar** (§6, §9.4) |
| P1 Carreras sin distancia | Hecho: incluidas como «Distancia pendiente de confirmar» (§9.1) |
| P7 Panel y GPX | Panel de carreras y análisis de GPX hechos; **mapa no implementado** (bloqueo, §9.7) |
| Automatización y crecimiento SEO | Hecho en local: imagen propia antes que la ilustrativa, ingesta de toda España con municipios solo de carreras, cambios detectados, activación automática, ingesta incremental, salud de fuentes; **ninguna fuente habilitada** por falta de permiso; plan de despliegue (§12) |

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

**Panel** (pantalla en `/admin/eventos/{id}/carrera`, §9.7). `PUT /api/admin/eventos/{id}/carrera`:
- sustitución idempotente, con auditoría `EDITAR_CARRERA`;
- conserva el id (y el UID de calendario) de los recorridos con el mismo nombre;
- es la vía de las correcciones manuales con autor.

`DELETE` retira la capa sin tocar el evento. `GET` devuelve la situación (revisada, detectada, excluida o no detectada).

**Búsqueda pública.** `GET /api/carreras`:
- filtros: comunidad, provincia, municipio, núcleo, serie, disciplina, tramo de distancia, km mínimo y máximo, temática,
  periodo, fechas e inscripción abierta;
- radio de 10, 25, 50, 100 o 200 km desde un municipio o desde un punto redondeado a 2 decimales;
- el radio cruza comunidades y provincias;
- `sinUbicacion` cuenta lo que no se puede situar.

Otros endpoints: `/indice`, `/comparar` y `/municipios/{m}/eventos/{e}/carrera`. El filtrado se hace en memoria sobre las
ediciones vigentes: vale para miles, pero para la escala nacional hay que pasarlo a SQL con índices (P1).

**Cobertura real** (actualizada en §9.2):
- 8 ediciones de Iberika Trail con capa revisada, más la Carrera de Montaña Reino de Patones (V27) en esta rama;
- las 3 San Silvestres publicadas aparecen ahora como carreras detectadas, con «Distancia pendiente de confirmar» (§9.1);
- muestra FAM: 0 de 13 cubiertas en producción y 1 de 13 en la rama. No se afirma cobertura de Madrid ni nacional.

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
- mapa incrustado (necesita un proveedor de teselas autorizado, §9.7);
- perfil de elevación público (el GPX solo se analiza en el panel, §9.7);
- enlace a `/carreras` en la navegación global (§7).

## 6. Pruebas (comandos y resultados reales)

Resultados de la primera iteración. Los de la segunda (P1-P7), que los sustituyen, están en §9.4.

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
1. **Recordatorios por email:** implementados por encargo expreso del propietario (segundo mensaje, P5), con entrega
   **simulada**. Quedan dos decisiones (§9.5):
   - autorizar un proveedor de envío (Resend u otro) para este uso;
   - añadir `/api/recordatorios` a la excepción de escritura pública de AGENTS.md (hoy solo cita solicitudes y analítica).
2. **Enlace global a `/carreras`** en la cabecera y el pie: está en `layout.tsx`, que tiene cambios sin commitear del propietario.
   Hacerlo tras integrar sus cambios (una línea en el pie y otra en la cabecera).
3. **Nuevos tipos de medición** (comparar, calendario, guardar): requieren V24 para ampliar el CHECK de `metrica_diaria.tipo`.
   Hoy solo se mide `CLIC_INSCRIPCION` y las vistas; el resto no está instrumentado.

**P0 pendientes:**
- `./mvnw verify` en el host (§9.4);
- datos revisados de las 3 San Silvestres (distancias con fuente oficial) y ampliación de Madrid con las 12 carreras FAM que faltan;
- revisar las condiciones de uso de las 10 fuentes verificadas antes de activar ninguna ingesta.

**P1:**
- filtrado de `/api/carreras` en SQL;
- coordenadas del IGN (Nomenclátor) para los municipios oficiales: sin ellas, una población sin carreras no admite radio;
- `fin_efectivo` con la zona de Canarias (hoy se calcula en hora peninsular: una hora de desfase en Canarias);
- mapa opcional (tras autorizar proveedor);
- campos para patrocinio futuro claramente rotulado (sin implementar).

## 8. Despliegue y reversión (para el propietario; **no ejecutado**)

1. En el host: `git fetch` desde el worktree o integrar la rama `carreras-running` en `main` (merge local) y revisar el diff.
2. `cd backend && ./mvnw verify`, con Docker: debe pasar `CarrerasIntegrationTest` y `MigracionActualizacionIntegrationTest`.
3. Copia de seguridad de la base (el script de despliegue ya la hace en `backups/`).
4. **Backend primero.**
   - Flyway aplica V22 a V28: tablas nuevas, columnas nulas en `municipio`, 8.132 municipios oficiales en `municipio_ine`
     (V25, unos 530 KB de SQL), 10 fuentes de carreras sin ingesta (V26), capas de Iberika y Reino de Patones si las
     ediciones existen y tablas de recordatorios vacías.
   - Variables nuevas (opcionales; por defecto todo desactivado): `RECORDATORIOS_HABILITADO`, `RECORDATORIOS_MODO`,
     `RECORDATORIOS_PROVEEDOR_AUTORIZADO`, `RECORDATORIOS_SECRETO`, `RECORDATORIOS_URL_BASE`, `RECORDATORIOS_INTERVALO`.
   - Comprobar `GET /api/carreras/indice` (19 comunidades) y `GET /api/carreras?provincia=madrid` (8 ediciones).
   - El frontend actual no usa estos endpoints.
5. **Frontend después.** Con el backend antiguo, `/carreras` daría error 500. Con producción indexable:
   - ejecutar `node scripts/comprobar-seo-carreras.mjs https://proximolar.es --indexable`;
   - incluye que `robots.txt` liste `/carreras/sitemap.xml`.
6. Search Console: pasos de §3, solo con aprobación.

**Reversión:**
- Frontend: volver a la imagen o commit anterior (las fichas siguen funcionando).
- Backend: volver a la imagen anterior. V22 a V28 son aditivas y el código anterior las ignora, así que no hace falta revertir el
  esquema (`main` no conoce ninguna de estas tablas).
- Si se quisiera retirar el esquema, una migración nueva:
  `DROP TABLE envio_recordatorio, suscripcion_recordatorio, exclusion_carrera, recorrido_carrera, carrera, serie_carrera, nucleo_poblacion; DELETE FROM fuente_evento WHERE vertical = 'CARRERAS'; ALTER TABLE fuente_evento DROP COLUMN vertical, DROP COLUMN ambito_territorial, DROP COLUMN comunidad_id, DROP COLUMN provincia_id; ALTER TABLE municipio DROP CONSTRAINT fk_municipio_codigo_ine, DROP COLUMN provincia_id, DROP COLUMN codigo_ine; DROP TABLE municipio_ine, provincia, comunidad_autonoma;`
- Nunca editar V22-V28 una vez aplicadas.

**Impacto en recursos:** 2 tablas de referencia pequeñas, 4 tablas nuevas casi vacías y 2 columnas. Las landings hacen 2-3
llamadas a la API por petición y el sitemap de carreras una por landing candidata. Sin dependencias nuevas.

## 9. Segunda iteración (P1-P7, 2026-12-20)

Commits: `c5c886c` … `9b53768` (`git log --oneline 772b24a..carreras-running`). Nada desplegado, publicado ni enviado, y sin push.

### 9.1 P1: carreras sin distancia (corregido)

Causa: `/carreras` solo mostraba eventos con capa de carrera revisada, y las 3 San Silvestres no la tenían.

- **Detección.** `ClasificadorCarreras` reconoce carreras a pie por el título y el resumen de eventos deportivos publicados:
  - patrones positivos: San Silvestre, trail, cross, maratón, «carrera popular», «10k»…;
  - lista negativa: bici, natación, triatlón, senderismo, pádel, mus…
- **Carreras detectadas.** Se muestran como capa en memoria (no se guarda nada):
  - con «Distancia pendiente de confirmar»;
  - sin tipo salvo que el título lo diga expresamente;
  - sin precios ni plazos;
  - con «Evento consultado» en lugar de «Datos de carrera comprobados».
- **Exclusión.** `exclusion_carrera` (V24) permite retirar una detección errónea con un motivo; queda auditada.
- **Filtros.**
  - Una carrera sin distancia **no** entra en filtros de distancia (10k, km mínimo o máximo) ni de tipo.
  - **Sí** entra en las búsquedas generales, geográficas, por radio y por temática.
- **Indexación.** La falta de distancia, precio o desnivel no saca una carrera de las landings ni de los recuentos que deciden
  la indexación.
- **Pruebas.** Regresiones en `CarreraServiceTest`, `CarrerasIntegrationTest` (San Silvestre sin distancia visible, y retirada
  y readmisión por exclusión) y en el comprobador SEO (la ficha detectada sigue teniendo `SportsEvent` y el texto pendiente).

### 9.2 P2: cobertura nacional (base hecha; cobertura real todavía mínima)

**Geografía.** V25 carga los 8.132 municipios oficiales del INE (diccionario a 1-1-2026) en `municipio_ine`, con
autocompletado público `GET /api/geografia/municipios?q=`. Se mantiene separada de `municipio`, porque la ingesta usa
`municipio` como ámbito. El alta guiada crea el municipio inactivo, para revisarlo y activarlo a mano.

**Fuentes.** `scripts/verificar-fuentes-carreras.mjs` hizo una petición por fuente con pausa de 1,5 s. Antes comprueba
`robots.txt` (RFC 9309) y después confirma la identidad por el título. Resultado (`datos/carreras/fuentes-carreras-verificacion.json`):

| Resultado | Fuentes |
|---|---|
| VERIFICADA (10, en V26 sin ingesta) | RFEA (calendario), FEDME, federaciones de Aragón, Castilla-La Mancha, Cataluña, C. Valenciana, Galicia, Madrid, Murcia y Navarra |
| SIN_RESPUESTA (7) | Andalucía, Illes Balears, Canarias, Cantabria, País Vasco, La Rioja y Federación Madrileña de Montañismo |
| IDENTIDAD_NO_CONFIRMADA (3) | Asturias, Castilla y León y Extremadura: el dominio candidato pertenece a otra entidad o no se pudo confirmar |
| SIN_URL (2) | Ceuta y Melilla: no se encontró una fuente oficial propia |

Ninguna fuente tiene la ingesta activada: antes hay que revisar las condiciones de uso y la licencia de los datos. La
ingesta reutiliza el sistema existente:
- marca los candidatos que parecen carreras;
- sugiere el municipio oficial probable;
- la revisión editorial decide.

El informe `/admin/carreras` (`GET /api/admin/carreras/cobertura`) incluye:
- recuentos por comunidad, provincia, municipio, tipo y distancia;
- fichas por revalidar (más de 45 días sin verificar, o detectadas);
- posibles duplicados (mismo municipio y día, títulos parecidos);
- salud de cada fuente.

**Cobertura medida** (`datos/carreras/auditoria-cobertura-madrid-2026-12-20.json`):
- denominador: 13 carreras próximas del «Calendario Popular» de la Federación de Atletismo de Madrid;
- es parcial: solo incluye pruebas de su calendario;
- **0 de 13** en producción y **1 de 13** en la rama (Carrera de Montaña Reino de Patones, V27, con evidencia en la web del
  organizador).

**Cobertura nacional: no hay.** Solo hay carreras en la Comunidad de Madrid.

### 9.3 P3: SEO

Landings nuevas, todas con regla anti-duplicado común a la página, la metadata y el sitemap (`datosLanding`):
- `/carreras/{san-silvestre|nocturnas|solidarias|infantiles|este-fin-de-semana}`, nacionales y por ámbito;
- `/carreras/{año}` y `/carreras/{año}/{mes}`: del año actual a +2 y meses no terminados; el resto da 404;
- municipio: «Carreras en y cerca de X», con las de otros municipios a 25 km en línea recta. Es indexable con al menos una
  carrera propia y 3 en total.

Reglas: una faceta debe acotar su ámbito, un mes a su año, y una faceta nacional o una comunidad debe abarcar al menos dos
provincias. Con los datos de prueba, el sitemap de carreras tiene 17 URL y no incluye los duplicados detectados en la primera
pasada (`/carreras/trail`, `/carreras/2026/diciembre`, `san-silvestre` nacional frente a la de Madrid).

Se mantiene:
- una URL por edición (la ficha);
- búsquedas libres en noindex;
- `SportsEvent` igual a lo visible.

### 9.4 P4 y validación final

**Base de datos.** No hay Docker en este contenedor. El intento de arrancar un PostgreSQL embebido aislado fue denegado por
el control de permisos y no se ha reintentado. **V24-V28 no se han ejecutado contra PostgreSQL.** La revisión estática encontró
y corrigió tres fallos que habrían aparecido allí:
1. `MigracionActualizacionIntegrationTest` esperaba 84 fuentes; con V26 son 94 (`0e388d2`).
2. Las huellas `CHAR(64)` de V28 necesitaban `@JdbcTypeCode(SqlTypes.CHAR)` para que `ddl-auto=validate` arranque (`262b78e`).
3. La ejecución programada de los recordatorios no abría transacción (`b99228b`).

También se comprobó que los 52 códigos INE de V22 existen en V25: la nueva FK no puede fallar.

**Comando en el host** (Testcontainers crea un `postgres:17-alpine` desechable; no toca la base de producción):

```
cd .worktrees/carreras/backend && ./mvnw verify
```

Para empezar por lo nuevo:

```
./mvnw -Dtest='CarrerasIntegrationTest,MigracionActualizacionIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Resultados reales en este contenedor:**

| Comprobación | Resultado |
|---|---|
| Backend, tests unitarios (`-Dtest='!*IntegrationTest'`) | **OK**: 126 tests, 0 fallos (nuevos: `RecordatorioServiceTest` 7, `AnalizadorGpxTest` 4, `GeografiaYCoberturaTest` 3 y 2 en `CarreraServiceTest`) |
| Backend, compilación de los tests de integración | **OK** (`test-compile`). Su ejecución: **NO VERIFICADA** |
| Frontend: `typecheck` y `lint` | **OK** |
| Frontend: `npm test` | **OK**: 32 tests |
| `scripts/*.test.mjs` (despliegue y editorial) | **OK**: 5 y 7 |
| `npm run build` (`INDEXABLE=true`) | **OK** |
| `comprobar-seo-carreras.mjs --indexable` (producción local con datos de prueba) | **OK**: 39 páginas con title único; indexable ⇔ sitemap |
| El mismo comprobador en staging (sin `INDEXABLE`) | **OK**: 27 páginas en noindex y `/carreras/sitemap.xml` con 404 |
| Auditoría estática de accesibilidad del HTML (lang, viewport, un H1, alt y etiqueta en cada control) | **OK** en 9 páginas |
| SEO previo de ProxiMolar (`scripts/verificar-seo.mjs`) | Falla igual en la base `2dbe096`: fixtures desfasados. Con aserciones no fatales: 8 fallos en la base y 7 en la rama, todos anteriores. **Sin regresiones** |

### 9.5 P5: recordatorios

**Antes de esta iteración** no había recordatorios automáticos: solo las alarmas VALARM del `.ics`.

**Ahora** (V28), un formulario «Avisarme por email» plegado en la ficha permite elegir avisos:
- apertura de la inscripción y 48 h antes del cierre: solo con datos revisados publicados (fecha, y hora en el cierre);
- 7 días y 24 h antes de la salida, en hora local de la provincia (Canarias incluida) y a las 9:00 si no hay hora publicada;
- cambio confirmado de fecha, cancelación o aplazamiento.

**Garantías:**
- consentimiento expreso y doble confirmación: el enlace caduca en 48 h y lo pendiente sin confirmar se borra;
- confirmación y baja solo al pulsar un botón (POST), nunca al abrir el enlace;
- la baja borra el email;
- tokens guardados solo como huella SHA-256; enlace de baja firmado con HMAC;
- respuesta idéntica exista o no el email;
- límite de peticiones como las solicitudes y respuestas sin caché;
- clave única por aviso: nunca se repite;
- un aviso que llega más de 12 h tarde se omite;
- 3 intentos como máximo.

**Entrega:**
- modo `SIMULADO` por defecto: no se envía nada; se registra sin el email;
- el procesado programado está desactivado (`RECORDATORIOS_HABILITADO=false`);
- el modo `RESEND` no arranca sin `RECORDATORIOS_PROVEEDOR_AUTORIZADO=true`, correo habilitado, remitente y secreto.

**Bloqueo:** no hay proveedor de correo autorizado para este uso, así que **no se ha enviado ningún correo real**.

### 9.6 P6: experiencia móvil

**Verificado:**
- el recorrido descubrir → filtrar → comparar → inscribirse → guardar → recordar existe en HTML de servidor;
- el formulario de búsqueda funciona sin JavaScript;
- los filtros secundarios van plegados en «Más filtros» y los avisos, en un desplegable;
- filtros de comunidad, provincia, municipio, núcleo (alias) y radio: tests y comprobador SEO;
- auditoría estática de accesibilidad (§9.4).

**Nuevo:** «Dónde» acepta cualquier población oficial, también sin JavaScript (parámetro `q`):
1. Si el municipio tiene carreras, la búsqueda va a ese municipio.
2. Si no, a su provincia, con un aviso claro.
3. Sin coincidencia clara, no se elige ningún ámbito.

**Limitación:** no hay navegador (ni Chromium, ni Playwright, ni jsdom). **No se ha probado la interacción táctil real, el
teclado ni un lector de pantalla**, y no hay Core Web Vitals.

### 9.7 P7: panel, GPX y mapa

**Panel:**
- `/admin/eventos/{id}/carrera` edita la capa revisada: tipo, circuito, núcleo, temáticas, inscripción, enlaces, hasta 12
  recorridos, y fuente y fecha de verificación obligatorias;
- permite retirar la capa, excluir y readmitir;
- todo pasa por los endpoints auditados;
- `/admin/carreras` reúne la cobertura, las fuentes y el alta INE.

**GPX:** `POST /api/admin/carreras/gpx/analizar` analiza un GPX oficial sin guardarlo:
- lector StAX sin DTD ni entidades externas, con un máximo de 5 MB y 200.000 puntos;
- distancia geodésica;
- desnivel con media móvil y umbral, rotulado «calculado»;
- sin altitudes suficientes, no calcula desnivel.

El editor decide qué cifras publica. No hay perfil público ni GPX ficticio.

**Mapa: no implementado.** Las teselas de OpenStreetMap u otro proveedor son un servicio externo que recibe la IP de cada
visitante (requiere autorización y revisar la política de cookies). Además, la política de uso de `tile.openstreetmap.org`
limita el uso intensivo y no garantiza el servicio. Se mantienen la lista como vista principal y los enlaces existentes «cómo llegar», que abre el usuario.

**Decisión pendiente:** autorizar un proveedor de teselas, o generarlas en el homelab.

### 9.8 Resultado de `./mvnw verify` en el host y corrección (2026-12-20)

**Resultado en el host:** 197 tests, 1 fallo. `CarrerasIntegrationTest.capaDeCarreraDesdeElPanelYApiPublica` (línea 80): el
primer `PUT /api/admin/eventos/{id}/carrera` respondió 500 con `ObjectOptimisticLockingFailureException`.

**Causa raíz.**
1. `Carrera` toma su id del evento con `@MapsId`.
2. En `c5c886c` (P1), el constructor `new Carrera(evento)` empezó a asignar `eventoId`, para las carreras detectadas en memoria.
3. Spring Data decide entre `persist` y `merge` por el id: con el id ya relleno, `carreras.save(c)` trató la capa nueva como
   existente e hizo `merge`.
4. Hibernate 6.6 (6.6.53) no inserta al hacer `merge` de una entidad con id derivado cuya fila no existe: lo rechaza como
   conflicto de bloqueo optimista.

No había ningún campo `@Version` ni concurrencia real. Antes de `c5c886c` el test pasaba porque el id quedaba vacío hasta el
`persist`.

**Corrección (mínima).** El constructor ya no asigna el id. `getEventoId()` devuelve el del evento mientras la capa no se ha
persistido, así que las carreras detectadas siguen funcionando igual. El bloqueo optimista, el test y sus aserciones no han
cambiado.

**Regresión.** `CarreraEntidadTest`: una capa nueva llega a `save()` sin id y expone el del evento. Falla con el código
anterior y pasa con el nuevo.

**Verificación en el contenedor:** 127 tests unitarios, 0 fallos; los tests de integración compilan.

**Pendiente en el host:** confirmar en PostgreSQL. Las líneas de `capaDeCarreraDesdeElPanelYApiPublica` posteriores a la
línea 80 nunca se llegaron a ejecutar: repetición idempotente, API pública, recordatorios, procesado y GPX.

```
cd /home/oscar/proximolar-claude-workspace/.worktrees/carreras/backend && ./mvnw -Dtest=CarrerasIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test
```

## 10. Cobertura ampliada y municipios solo de carreras (2026-12-20, en curso)

- **V29 `municipio.ambito`** (`GUIA` por defecto | `CARRERAS`):
  - Los municipios solo de carreras salen en `/carreras` y en la ficha de cada evento.
  - Quedan fuera de `/api/municipios`, de la agenda pública y su resumen, del ámbito de la ingesta y del formulario público de envío. Su guía y su agenda municipal responden 404.
  - El alta guiada desde el INE crea municipios con ámbito `CARRERAS`.
  - Altas: Madrid, Móstoles, Valdemoro, Getafe, Barcelona, València, Sevilla, Zaragoza y Gijón. Nacen inactivos y sin coordenadas; el despliegue los activa al publicar su primera carrera.
- **14 carreras nuevas verificadas en la web o el reglamento del organizador** (`datos/deportes/eventos-deportivos-2026-12.json`, con cita en `evidencia`):
  - Comunidad de Madrid (6): San Silvestre Mostoleña, Vallecana Popular, Vicalvareña, Cross Popular de Valdemoro, Media Maratón de Getafe y Rock 'n' Roll Madrid.
  - Cataluña (2): Cursa dels Nassos y Zurich Marató Barcelona.
  - Comunitat Valenciana (3): San Silvestre Popular Valenciana, Medio Maratón Valencia y Maratón Valencia.
  - Andalucía (1): Maratón de Sevilla.
  - Aragón (1): Maratón de Zaragoza.
  - Asturias (1): San Silvestre Gijón. Solo la fecha: su web muestra los datos de 2025.
- **V30**: capa de carrera de 13 de ellas, solo con distancias, horas y precios publicados. Es idempotente y solo actúa si el evento existe.
- **FAM**: su robots.txt indica `use=reference`. Se usa solo como denominador; cada dato sale del organizador o del reglamento oficial.
- **Muestra FAM**:
  - Cubiertas ahora: Patones, Móstoles, Vallecana, Vicalvareña y Valdemoro.
  - Pendientes, por falta de una página oficial con los datos de 2027:
    - los cross universitarios de UNED, UCJC y Juan Mayorga;
    - las tres pruebas de Arganda del Rey.
- **Sin verificar (solo agregadores)** y por tanto no publicadas: Media Maratón de Madrid, Gran Canaria, Medio Maratón de Sevilla, Castellón, Murcia, Santa Pola y Behobia 2027.

**Completado en la segunda pasada (2026-12-20)**
- Ficha de evento en un municipio solo de carreras:
  - las migas van a Inicio › Carreras › provincia › municipio (`/carreras/{provincia}/{municipio}`);
  - el panel enlaza a las carreras del municipio, de la provincia y de España;
  - la etiqueta de categoría lleva a `/carreras`;
  - sin agenda, guía, «norte de Madrid» ni «Más planes»;
  - el aviso de carrera terminada lleva a sus próximas carreras.
- SportsEvent: `addressRegion` es la comunidad autónoma de la carrera (antes, siempre «Comunidad de Madrid»), también en cada recorrido.
- `/carreras/sitemap.xml` añade las fichas vigentes de municipios solo de carreras. El sitemap principal solo lista la agenda de la guía.
- Tests de integración (requieren Docker, en el host): `municipiosSoloDeCarrerasFueraDeLaGuiaYAgenda` y `v30CompletaSoloEdicionesExistentesYEsIdempotente`.
  - Comando: `cd backend && ./mvnw -Dtest=CarrerasIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test`, y después `./mvnw verify`.
  - Estado: **no ejecutados aquí** (este contenedor no tiene Docker). Compilan y los tests unitarios pasan.
- Auditoría FAM (`datos/carreras/auditoria-cobertura-madrid-2026-12-20.json`): **5 de 13** cubiertas en la rama (antes 1).
  - Aranjuez y Parla se corren el mismo día de la consulta.
  - Los 3 cross universitarios y las 3 pruebas de Arganda siguen pendientes de una fuente oficial 2027.
- API simulada (`frontend/tests/fixtures`): ampliada con las 15 carreras verificadas, con las capas de V27 y V30.
  - Las carreras sin coordenadas quedan fuera de la búsqueda por radio y se cuentan en `sinUbicacion`, como en el backend.
- Validación SEO con esos datos (build de producción, servidores locales):
  - Producción (`INDEXABLE=true`): `comprobar-seo-carreras.mjs --indexable` sin fallos (67 páginas con title único).
  - Staging: sin fallos (34 páginas); el sitemap de carreras responde 404.
  - Comprobado a mano en la ficha de la Vallecana: `canonical` propio e `index, follow`; SportsEvent con hora de salida, ofertas y región correcta.
  - `/madrid`, `/madrid/agenda` y `/mostoles/agenda` responden 404.
  - `/carreras/barcelona` (2 carreras) queda `noindex`; `/carreras/valencia` y `/carreras/valencia/valencia` (3) son indexables y están en el sitemap.
- Navegación: «Carreras» en la cabecera, el menú móvil y el pie (`frontend/src/app/layout.tsx` de la rama). La barra inferior móvil no cambia.
  - Una fusión simulada con `git merge-file` contra los cambios GA4 sin commit del propietario en main no da conflictos.
  - Al integrar, el propietario debe hacer commit antes de sus cambios de `layout.tsx`: git no fusiona sobre un fichero modificado.

**Staging para inspección visual** (sin backend ni base de datos; datos de prueba locales, no publicables):

```
cd frontend
npm ci
NODE_ENV=production API_URL=http://127.0.0.1:4010/api NEXT_PUBLIC_SITE_URL=https://staging.proximolar.es npm run build
node tests/fixtures/api-simulada.mjs 4010 &
API_URL=http://127.0.0.1:4010/api NEXT_PUBLIC_SITE_URL=https://staging.proximolar.es npx next start -p 3101
```

- Sin `INDEXABLE=true`, todo sale `noindex` y los sitemaps responden 404.
- Páginas que conviene revisar:
  - `/carreras`, `/carreras/madrid`, `/carreras/madrid/madrid` y `/carreras/valencia`;
  - las fichas `/madrid/agenda/san-silvestre-vallecana-popular-2026` (solo carreras), `/patones/agenda/carrera-de-montana-reino-de-patones-2027` (guía) y `/gijon/agenda/san-silvestre-gijon-2026` (sin capa revisada).
- Con el backend real: `API_URL` apunta a la API de staging, que debe tener aplicadas V29 y V30 y publicada la revisión editorial.

**Recuentos de próximas carreras verificables en la rama** (2026-12-20; los mismos datos que la API simulada):
- **Total:** 26, de las que 23 tienen datos revisados y 3 son San Silvestre del norte de Madrid detectadas por el título.
  - Fuera del recuento: las 10 de la muestra FAM que no hay que contar (2 que se corren hoy y 8 sin fuente oficial).
  - Pendiente de publicar: la revisión editorial del despliegue no se ha ejecutado, así que en producción siguen las de antes.
- **Por comunidad:**
  - Comunidad de Madrid: 18;
  - Comunitat Valenciana: 3;
  - Cataluña: 2;
  - Andalucía, Aragón y Principado de Asturias: 1 cada una;
  - el resto de comunidades: 0.
- **Por provincia:** Madrid 18, Valencia/València 3, Barcelona 2, Sevilla 1, Zaragoza 1, Asturias 1.
- **Por disciplina:** asfalto 11, trail 9, cross 1. Sin disciplina publicada: 5, que son las 3 San Silvestre detectadas, la Vicalvareña y Gijón.
- **Por distancia** (carreras con algún recorrido en el tramo): 5K 1, 10K 2, media maratón 3, maratón 5.
- **Por temática:** San Silvestre 8, solidarias 3, infantiles 3, nocturna 1.

**Duplicados:**
- Ninguno entre las entradas del fichero. Lo comprueba el test nuevo de `scripts/editorial-eventos.test.mjs`: ningún par del mismo municipio y fechas solapadas se identifica como el mismo evento.
- V30 casa cada capa por municipio, título y fecha con `ON CONFLICT DO NOTHING`.

**Ingesta y revalidación:**
- Ninguna fuente de carreras tiene la ingesta activa: las 10 fuentes de V26 siguen deshabilitadas, sin revisar condiciones de uso, y FAM es solo de referencia.
- La ingesta incremental existente sigue con su deduplicación de 180 días y su revisión editorial. Solo actúa sobre municipios de la guía.
- Revalidación: cada capa guarda `fuente_url` y `fecha_verificacion`. El informe de cobertura del panel señala las capas antiguas.
- No se ha añadido revalidación automática nueva: haría falta permiso de uso de cada fuente.

**Pendiente**
- Ejecutar `./mvnw verify` en el host (incluye los dos tests de integración nuevos) y desplegar solo con autorización.
- Fuentes oficiales 2027 de los cross universitarios (UNED, UCJC, Juan Mayorga) y de Arganda del Rey.
- Confirmar en las webs de sus organizadores las carreras vistas solo en agregadores (Media Maratón de Madrid, Gran Canaria, Medio Maratón de Sevilla, Castellón, Murcia, Santa Pola, Behobia).
- Coordenadas trazables de los municipios solo de carreras, para la búsqueda por radio y las landings «cerca de».
- Revisar las condiciones de uso de las fuentes de V26 antes de activar cualquier ingesta.

## 11. Rediseño visual de /carreras y fotos por disciplina (2026-12-20)

**Alcance.** Solo cambia la presentación de `/carreras`, las landings geográficas y de faceta, la búsqueda, el comparador,
«Mis carreras» y la ficha de un evento **cuando tiene capa de carrera** (`.ficha-carrera`). Las fichas de planes que no son
carreras, la agenda, la guía y el resto de páginas conservan su diseño. Además, `/creditos-fotos` añade los grupos de fotos
de carreras (lo exigen sus licencias). No cambian rutas, canonical, `robots`, sitemap, lógica de datos ni API.

**Identidad.** Paleta propia acotada a `.cr` y `.ficha-carrera`: noche de pinar `#0f1f19`, acento lima `#d4f25a` (solo
sobre fondo oscuro), verde `#1f5a3f` para enlaces y fondo `#f4f4ef`. Titulares en sans-serif del sistema, peso 800 (sin
fuentes externas: la CSP sigue igual). Móvil primero; sin animaciones salvo una elevación sutil de tarjetas al pasar el
ratón, desactivada con `prefers-reduced-motion`.

**Componentes** (`frontend/src/components/carreras/`):
- `HeroCarreras`: cabecera fotográfica a sangre con degradado para el contraste del texto blanco y crédito visible de la
  foto. Panorámica 21:9 en la portada y en las landings geográficas; foto de la disciplina en las landings de trail,
  asfalto, cross, obstáculos, maratón/media y nocturnas. Es la única imagen con `fetchpriority="high"` (LCP).
- `TarjetaCarrera`: portada 16:9 con un indicador de fecha compacto horizontal (sustituye al bloque vertical verde), tipo,
  temáticas, nombre (único enlace), lugar, fecha, distancias, desnivel positivo publicado («hasta» el mayor si hay varios),
  precio desde y estado de inscripción. Sin datos publicados, no se muestra la cifra.
- `FotoCarrera`: imagen 16:9 con `width`/`height` reservados, `srcset` de 640/1280 px, `loading="lazy"` salvo en la ficha, y
  la etiqueta «Foto ilustrativa» siempre visible. En tarjetas es decorativa (`alt=""`); en la ficha lleva un alt en español
  que avisa de que no es de esa carrera.
- Buscador montado sobre la cabecera; comparador con miniatura por columna y columnas de igual ancho; «Mis carreras» con
  indicador de fecha compacto.

**Estrategia de imagen** (`frontend/src/lib/fotos-carreras.ts`, detalle y créditos en `docs/FOTOS_TEMATICAS.md`):
1. Imagen propia con permiso (cartel o foto oficial subida desde el panel, `imagenUrl` alojada en ProxiMolar): ya la usa
   la ficha. **A 2026-12-20 ninguna carrera tiene foto o cartel oficial con permiso de reutilización verificado**, y
   `/api/carreras` no expone `imagenUrl`, así que las tarjetas usan siempre el nivel 2.
2. Foto ilustrativa de la disciplina: 16 fotos nuevas de Wikimedia Commons (CC0, dominio público, CC BY y CC BY-SA),
   descargadas una vez, recortadas a 16:9, sin EXIF, alojadas en `public/fotos/carreras` (3,7 MB en total, 35 ficheros), y
   las 2 de carreras populares ya existentes. Reglas: temática nocturna → nocturna; trail o mixta → montaña; cross → terreno
   natural; obstáculos → obstáculos; asfalto con algún recorrido ≥ 21 km o «maratón» en el título → maratón; resto → asfalto.
   Sin disciplina, el título decide (trail, cross, obstáculos). Variantes repartidas por id (3-4 por grupo; cross tiene 2
   propias + 1 de pradera de montaña).
3. Ilustración propia (`EscenaEvento` «deporte»): pista, sin fotos adecuadas.

Nunca se presentan como fotos del evento: etiqueta visible, alt explícito en la ficha, crédito en la cabecera, en la ficha
y en `/creditos-fotos`. **No van al JSON-LD ni a `og:image`** (siguen siendo la imagen propia o la tarjeta generada
`tarjeta.png`). Se descartaron fotos de menores, de deportistas de élite reconocibles, con marcas en primer plano o con
restricciones de *personality rights*. Ninguna foto procede de webs de organizadores ni de competidores.

**Rendimiento y SEO comprobados** (build de producción local con la API simulada y Chromium headless, 1366 px y 390 px):
- CLS 0 en `/carreras`, landing de provincia, municipio y trail, búsqueda, ficha de Torrelaguna y de la Vallecana,
  comparador y créditos; 0,046 en «Mis carreras» (estado de carga a lista, por debajo de 0,1). Sin desbordamiento horizontal.
- LCP: la imagen de cabecera (panorámica de 960 px en móvil y 1600 px en escritorio) o la portada de la ficha.
- `comprobar-seo-carreras.mjs`: sin fallos (67 páginas en modo producción; 34 en staging, todas `noindex`).
- Auditoría estática de accesibilidad (`lang`, un `h1`, `alt` en todas las imágenes, etiquetas): sin fallos.
- Canonical, `og:image` y JSON-LD `SportsEvent` sin cambios (`image` = `tarjeta.png`).
- Contraste: texto blanco sobre degradado de al menos el 70 % de opacidad donde va el texto, lima solo sobre `#0f1f19`.
- Tests: 36/36 (`npm test`, 4 nuevos para el catálogo, las dimensiones 16:9, la ausencia de EXIF y las reglas por disciplina).

**Seguridad de dependencias (`npm audit`).** Había 14 avisos (2 críticos). Revisados:
- `next` 16.3.4 (crítico, dependencia directa): RCE en `ImageResponse` de `next/og` (GHSA-vcvr-r3jv-pc5j), que usan las
  tarjetas sociales con títulos de eventos (procedentes de ingesta y envíos públicos), y RCE en la optimización de imágenes
  por `sharp` (GHSA-2464-fhr4-w9xw), entre otros. **Producción está expuesta** mientras sirva 16.3.4.
- `cross-spawn` 7.0.6 (crítico, transitiva de `eslint`): inyección de órdenes solo en Windows; no afecta al servidor.
- Corrección (commit `fb3d8f7`): `next` y `eslint-config-next` 16.5.3 y `sharp` 0.35.6 (subidas menores dentro de 16.x, sin
  `--force`) y `npm audit fix` sin `--force` para las transitivas. Resultado: **0 avisos**; typecheck, lint, tests y build
  correctos. Recomendación: aplicarlo también en `main` y desplegarlo con prioridad, con autorización del propietario.

**Cómo verlo en staging local** (igual que §10): API simulada `node tests/fixtures/api-simulada.mjs 4010`, build con
`API_URL=http://127.0.0.1:4010/api` y `next start -p 3101` sin `INDEXABLE`. Páginas: `/carreras`, `/carreras/madrid`,
`/carreras/trail`, `/carreras/madrid/madrid`, `/torrelaguna/agenda/iberika-trail-torrelaguna-2027`,
`/madrid/agenda/san-silvestre-vallecana-popular-2026`, `/carreras/comparar?r=103,3022`, `/carreras/mis-carreras` y
`/creditos-fotos`.

**Pendiente o no verificado.**
- Fotos o carteles oficiales: hace falta permiso escrito de cada organizador antes de subirlos desde el panel. Para que
  las tarjetas los muestren, `/api/carreras` tendría que exponer `imagenUrl` e `imagenCredito` (cambio de backend no hecho).
- Sin mediciones de campo (CrUX) ni Lighthouse: los valores de CLS y LCP son de laboratorio local.
- No hay fotos libres adecuadas de pista: usa la ilustración.

## 12. Automatización, crecimiento SEO y plan de despliegue (2026-12-20)

Nada desplegado, publicado ni enviado. Sin push. Sin cambios en la interfaz pública salvo la imagen propia en las tarjetas.

### 12.1 Qué se ha hecho

| Punto | Resultado |
|---|---|
| 1. Imagen de cada carrera nueva | Automática y en este orden: (1) imagen propia del evento subida por un administrador con permiso y crédito (`imagen_url`/`imagen_credito`), ahora también en tarjetas y comparador (`CarreraDto` las expone; el frontend solo las acepta si están en el almacén de medios propio, mediante `imagenEvento`); (2) foto ilustrativa de su disciplina (§11), elegida por tipo, temática, distancia o título; (3) ilustración para pista. La edición manual de la imagen en el panel siempre prevalece. JSON-LD y `og:image` siguen sin fotos ilustrativas. **No se descargan imágenes de terceros**: una imagen oficial solo entra cuando un administrador confirma el permiso y la sube |
| 2. Ingesta de toda España | Las fuentes de la vertical `CARRERAS` reconocen también los municipios solo de carreras y no aplican la lista «fuera del área» del norte de Madrid; su municipio oficial lo sigue sugiriendo el INE (`avisosCarrera`). Las fuentes de la agenda clasifican exactamente igual que antes (test) |
| 3. Permisos de las fuentes | Revisión acotada hecha (§12.2). **Ninguna fuente habilitada** |
| 4. Candidatos, duplicados, verificación, inscripción, cambios | Descubrimiento, deduplicación (título, claves y hora) y revisión: los existentes. **Nuevo:** si un elemento ya APROBADO vuelve de su fuente con otra fecha de inicio o como cancelado o aplazado, el candidato anota `cambio_detectado` (V31). El evento publicado **no** se toca: aparece en la bandeja de candidatos y encabeza «Por revalidar» en `/admin/carreras`; el administrador lo confirma con «Cambiar estado», que además avisa a los suscritos. El estado de inscripción ya era automático y prudente (plazo vencido → «Cerrada»; «Próximamente» con la fecha de apertura alcanzada → «Sin confirmar», nunca «Abierta») |
| 5. Municipios solo de carreras | Siguen fuera de `/api/municipios`, de la agenda y de la clasificación de las fuentes de la agenda (test) |
| 6. Aparición automática | Al publicar el primer evento en un municipio `CARRERAS` inactivo, este se activa (auditado: `ACTIVAR_MUNICIPIO_CARRERAS`). Antes había que hacerlo a mano o esperar al paso 5b del despliegue. Búsqueda, landings y sitemap son dinámicos: la carrera sale en la siguiente petición. Los municipios `GUIA` nunca se activan solos |
| 7. Incremental y salud | `fuente_evento.huella_contenido` (V31): SHA-256 de lo extraído, de la semana ISO y de la versión de reglas. Una ejecución programada de una fuente correcta que devuelve lo mismo no lee páginas ni reclasifica (`resultado=sin_cambios` en el log). Como máximo, un reproceso completo semanal. Las ejecuciones manuales del panel siempre procesan. n8n: con 3 o más errores seguidos, la fuente espera 2, 4, 8… días (máximo 14) en vez de reintentarse en cada disparo. **La ingesta no hace ninguna llamada a Claude ni a otro modelo**: es determinista |
| 8. SEO | Comprobador en producción: 67 páginas sin fallos; en staging, 34 en noindex y sitemap de carreras 404; auditoría de accesibilidad OK. Canónicas, `SportsEvent` y HTML de servidor sin cambios |
| 9. 404 de `ListadoAgenda` en staging | **Fixtures incompletos, no regresión** (§12.3) |
| 10. Despliegue y reversión | §12.4 |

**Migración V31** (aditiva, todo admite null): `fuente_evento.huella_contenido CHAR(64)`, `candidato_evento.cambio_detectado VARCHAR(500)`, `candidato_evento.cambio_detectado_en TIMESTAMPTZ` y un índice parcial.

### 12.2 Revisión de permisos de las fuentes

`scripts/revisar-permisos-fuentes-carreras.mjs`:
- revisa solo las 10 fuentes VERIFICADAS;
- como máximo 4 peticiones por fuente (robots.txt, la URL registrada y hasta 2 páginas legales del mismo host), con 1,5 s de pausa;
- respeta robots.txt en cada ruta;
- busca expresiones fijas y trata el contenido como dato no fiable.

Resultado en `datos/carreras/permisos-fuentes-carreras.json`:

| Fuente | Condiciones encontradas | Formatos estructurados |
|---|---|---|
| RFEA (calendario) | Aviso legal y términos sin licencia ni prohibición explícitas | ninguno |
| F. Aragonesa | «Advertencia legal» sin licencia explícita | RSS |
| F. Castilla-La Mancha | Sin aviso legal enlazado | ninguno |
| F. Catalana | Sin aviso legal enlazado | RSS, iCalendar, JSON-LD Event |
| F. C. Valenciana | Sin aviso legal enlazado | ninguno |
| F. Galega | Aviso legal sin licencia explícita | ninguno |
| F. Madrid | Aviso legal y condiciones en PDF (no se analiza su texto) | RSS |
| F. Murcia | Sin aviso legal enlazado | RSS |
| F. Navarra | Aviso legal sin licencia explícita | ninguno |
| FEDME | Aviso legal sin licencia explícita | RSS, iCalendar |

**Decisión: ninguna se habilita.** Ninguna publica una licencia de reutilización. Que no se haya encontrado una prohibición no es
un permiso.

Para habilitar una fuente:
1. Un humano lee sus condiciones completas o pide permiso por escrito a la federación.
2. Anota la evidencia en `fuente_evento.evidencia` y `restricciones`.
3. La habilita en `/admin/ingesta/fuentes` (queda auditado).
4. La publicación automática sigue desactivada: todo pasa por la bandeja.

Las candidatas más prácticas por formato son la Catalana (iCalendar y JSON-LD) y FEDME (iCalendar), una vez haya permiso.

### 12.3 Diagnóstico de los 404 de `ListadoAgenda` en staging

- `ListadoAgenda.tsx`, `src/app/agenda/**` y las rutas de `src/lib/api.ts` que usa son **idénticos a la base `2dbe096`**: no los ha cambiado esta rama.
- El staging local usaba `tests/fixtures/api-simulada.mjs`, una API simulada creada en esta rama solo para `/carreras`. Un proxy con registro mostró las rutas que respondían 404:
  - `/api/eventos/categorias` y `/api/eventos/resumen-municipios` (de `ListadoAgenda`);
  - `/api/categorias`, `/api/comercios`, `/api/promociones` y `/api/descubrir` (guía, promociones e inicio).
- Todas existen en el backend real: `EventoController`, `CatalogoController` y `AnaliticaController`.
- Las páginas ya respondían 200: los 404 eran de lecturas secundarias, que se toleran.
- **Corrección:** la API simulada responde ahora esas rutas con listas vacías, como un backend sin comercios ni campañas.
- **Resultado:** las páginas `/`, `/agenda`, `/agenda/hoy`, `/agenda/fin-de-semana`, `/agenda/gratis`, `/agenda/categoria/deporte`, `/el-molar/agenda` y `/carreras` dan **0 errores de API**.

### 12.4 Plan de despliegue y reversión (lo ejecuta el propietario; **no ejecutado**)

Supuestos **NO VERIFICADOS** desde aquí:
- el commit exacto que ejecuta producción (se asume `2dbe096` o anterior, con migraciones hasta V21);
- que el frontend público se despliega en Vercel (según `docs/DESPLIEGUE.md`).

**A. Antes (host de desarrollo, con Docker)**
```
cd /home/oscar/proximolar-claude-workspace/.worktrees/carreras
(cd backend && ./mvnw verify)                       # 200+ tests: V22-V31 contra PostgreSQL 17 desechable
bash scripts/probar-rollback.sh 2dbe096             # el backend anterior arranca sobre el esquema V31
(cd frontend && npm ci && npm run lint && npm run typecheck && npm test && npm run build)
node --test scripts/*.test.mjs
```
Si `verify` falla, no se sigue.

**B. Integrar**
1. En la copia principal hay cambios del propietario sin commit (GA4 en `frontend/src/app/layout.tsx`, `docs/ANALITICA.md` y `docs/DESPLIEGUE.md`): commitéalos o apártalos tú antes.
2. Después: `git checkout main && git merge --no-ff carreras-running`.
3. `scripts/desplegar-produccion.sh` exige `backend/`, `n8n/` y `scripts/` sin cambios y **hace `git push` al terminar con ÉXITO**: tenlo en cuenta.

**C. Copia de seguridad** (además de la que hace el script)
```
cd /srv/proyectos/proximolar
docker exec proximolar-postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > backups/antes-carreras-$(date +%F).dump
docker image inspect proximolar-backend --format '{{.Id}}' > backups/antes-carreras-imagen.txt
```

**D. Backend y migraciones**
1. Ejecuta: `bash scripts/desplegar-produccion.sh --actualizar`. El script:
   - construye la imagen y Flyway aplica V22-V31;
   - incorpora las carreras verificadas de `datos/deportes/eventos-deportivos-2026-12.json` (paso 5b);
   - activa sus municipios;
   - deja `backups/<fecha>/rollback.sh`, que vuelve a desactivar tanto los municipios que activa el script como los que
     activa el backend al publicar (auditados como `ACTIVAR_MUNICIPIO_CARRERAS`).
2. Comprueba:
```
docker logs proximolar-backend 2>&1 | grep -i "flyway\|migrat" | tail -5   # «now at version v31», sin errores
curl -fsS https://api.proximolar.es/api/carreras/indice | head -c 300      # 19 comunidades
curl -fsS "https://api.proximolar.es/api/carreras?provincia=madrid" | head -c 300
curl -fsS https://api.proximolar.es/api/municipios | grep -c '"slug"'      # mismo número que antes: los municipios de carreras no salen
curl -s -o /dev/null -w '%{http_code}\n' https://api.proximolar.es/api/ingesta/fuentes   # 401 sin token
```
3. Variables nuevas: ninguna obligatoria. Los recordatorios siguen en `SIMULADO` y desactivados.

**E. Frontend** (después del backend: con el backend anterior, `/carreras` daría 500)
1. Despliega el commit integrado en Vercel con `NEXT_PUBLIC_SITE_URL=https://proximolar.es`, `INDEXABLE=true` y el `API_URL` actual.
2. Esto incluye `next` 16.5.3, que corrige los avisos críticos de npm audit. **Producción sigue expuesta con 16.3.4 hasta este paso.**

**F. Ingesta y n8n**
- Ninguna fuente de carreras queda habilitada (§12.2).
- El flujo de ingesta con la espera por errores (`n8n/ingesta-programada.json`) solo se aplica con `--horario-n8n`. Sin esa opción n8n no se toca, y la espera por errores es la única diferencia funcional con el flujo actual.
- Comprobación tras la primera ejecución programada:
  - `/admin/ingesta` muestra las ejecuciones OK;
  - en el log del backend, `resultado=sin_cambios` aparece en las fuentes que no han cambiado desde su ejecución anterior.

**G. SEO**
```
node frontend/scripts/comprobar-seo-carreras.mjs https://proximolar.es --indexable
curl -s https://proximolar.es/robots.txt | grep -i sitemap          # incluye /carreras/sitemap.xml
curl -s https://proximolar.es/carreras/sitemap.xml | grep -c "<loc>"
```
Search Console (enviar el sitemap de carreras): solo con tu aprobación.

**H. Pruebas de humo en producción** (a mano, 10 minutos)
1. Comprueba en móvil y escritorio:
   - `/carreras`, una landing provincial, `/carreras/buscar?distancia=10k`, una ficha de carrera, el comparador con 2 carreras y «Mis carreras».
2. Comprueba que la guía y la agenda originales siguen igual:
   - `/`, `/agenda`, la agenda de un municipio de la guía, un comercio y `/agenda/enviar`.
3. Prueba los recordatorios:
   - envía el formulario de una ficha;
   - debe quedar «pendiente de confirmar» y **no llega correo** (modo simulado).
4. Revisa el panel:
   - `/admin/carreras` muestra cobertura y salud de fuentes;
   - `/admin/ingesta` muestra la bandeja.

**Reversión**
- **Frontend:** en Vercel, «Promote» del despliegue anterior. Las fichas existentes siguen funcionando.
- **Backend:** `bash backups/<fecha>/rollback.sh`, que generó el script y vuelve a la imagen original, las fuentes y los eventos publicados en 5b. Si no, vuelve a desplegar la imagen anotada en C.
  - V22-V31 son aditivas y el backend anterior las ignora. Lo ensaya `probar-rollback.sh` en el paso A.
  - **No** edites ni borres filas de `flyway_schema_history`.
- **Datos** (solo si fuese imprescindible): `pg_restore --clean` de la copia de C. Se pierde lo creado después.
- **Ocultar carreras sin revertir:** `UPDATE municipio SET activo = FALSE WHERE ambito = 'CARRERAS';` (no borra nada).

### 12.5 Pruebas de esta fase (resultados reales en este contenedor)

| Comprobación | Resultado |
|---|---|
| Backend unitarios (`-Dtest='!*IntegrationTest'`) | **OK**: 135 tests. Nuevos: `IngestaCarrerasAutomaticaTest` (8) |
| Backend, compilación de integración | **OK**. Ejecución con PostgreSQL (V31 incluida): **NO VERIFICADA** (sin Docker) |
| Frontend: `typecheck`, `lint`, `npm test` | **OK**: 37 tests |
| `node --test scripts/*.test.mjs` | **OK**: 16 tests |
| `npm run build` (producción, `INDEXABLE=true`) | **OK** |
| Comprobador SEO, producción y staging | **OK**: 67 y 34 páginas |
| Auditoría estática de accesibilidad | **OK** |
| Lógica de selección de n8n (5 casos con errores y frecuencias) | **OK** |

### 12.6 Bloqueos y pendientes

- Ejecutar en el host `./mvnw verify` y `probar-rollback.sh 2dbe096`. **V22-V31 no se han ejecutado nunca contra PostgreSQL.**
- Permiso de uso de cada fuente de carreras antes de habilitar su ingesta: decisión del propietario.
- Imágenes oficiales: solo con permiso confirmado y subidas desde el panel. No hay ninguna todavía.
- Producción con `next` 16.3.4 (avisos críticos) hasta desplegar el frontend.
- Sin detección de cambios para elementos sin identificador externo (por ejemplo, RSS sin `guid` estable): crean un candidato nuevo que revisa un humano.
