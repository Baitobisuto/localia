# SEO regional de Proximolar: municipios y agenda de eventos (fase 4)

Fecha de revisión: 2026-12-10. Rama: `fase-4-administracion-agenda`. Revisión del código del repositorio. No se ha consultado producción, Search Console ni ninguna herramienta de volúmenes. **[Supuesto]** marca lo que no está verificado. No figura ningún volumen de búsqueda: las prioridades siguen criterios cualitativos explícitos.

## 1. Estado actual (revisión del código)

### 1.1 Lo que está bien y hay que conservar
- Origen único para canonical, sitemap, OG y JSON-LD, validado en `frontend/src/lib/seo.ts:6-14`. La política de indexación depende del entorno (`seo.ts:15-17`); las previews no se indexan.
- `crearMetadata` (`seo.ts:26-34`) centraliza el canonical limpio, `robots` y OG/Twitter. Robots permite rastrear todo y expresa el noindex en la metadata (`app/robots.ts:5-6`), que es lo correcto.
- Hay un criterio de contenido mínimo compartido entre fichas, landings y sitemap: `esComercioIndexable` (`seo.ts:20-23`) y `obtenerCatalogoLocal` (`lib/seo-local.ts:29-41`), con un umbral de 2 negocios por categoría (`seo-local.ts:37`).
- El sitemap no lleva `lastmod` inventado (`app/sitemap.ts:7-12`) y queda vacío fuera de producción (`sitemap.ts:9`).
- `LocalBusiness` solo se genera con dirección y fuente pública, sin reseñas, puntuaciones ni subtipos inferidos (`seo.ts:37-54`). Las FAQ de la ficha son visibles pero no llevan `FAQPage` (`FichaComercio.tsx:79-83`). Es correcto, porque Google restringe ese resultado enriquecido.
- Metadata en el `<head>` sin streaming (`next.config.ts:12`), fuentes del sistema y casi ningún JS de cliente (`docs/SEO.md` §8).

### 1.2 Oportunidades de Search Console ya documentadas
Según `docs/ESTRATEGIA.md` §1-2, comprobado el 2026-12-10:
- **CTR de 0,1 % en posición media ~8.** El cuello de botella es el CTR y la autoridad, no un fallo técnico.
- Varias URLs aparecen como «Descubierta, no indexada»: `/el-molar/comercios`, `/el-molar/tiendas` y 5 fichas. La causa es la baja autoridad y el contenido escaso.
- Los 3 `/comercios?…categoria=` con noindex son intencionados.
- Hay intención real del tipo «horario [negocio] el molar». Ya se respondió con títulos «horario, teléfono y cómo llegar» (`FichaComercio.tsx:26,34`).
- El directorio municipal de elmolar.org tiene un enlace spam a un casino (ESTRATEGIA §3). Conviene no enlazarlo como fuente de autoridad mientras siga así **[Supuesto: estado actual no reverificado]**.

### 1.3 Problemas concretos
| # | Fichero:línea | Problema | Impacto | Código |
|---|---|---|---|---|
| P1 | `components/FichaComercio.tsx:46-49, 64` | Fuera de El Molar, la miga de pan y el enlace de categoría apuntan a `/comercios?municipio=…` (noindex, canonical con query). La `BreadcrumbList` de todas las fichas de los 11 municipios nuevos enlazará a URLs no indexables. | Alto con la expansión | Sí |
| P2 | `app/layout.tsx:37` | El pie enlaza en todo el sitio a 4 URLs de filtro con noindex (`/comercios?municipio=el-molar&categoria=…`), aunque existen landings indexables como `/el-molar/restauracion` o `/el-molar/motor`. Se desperdicia enlazado interno en todas las páginas. | Medio | Sí |
| P3 | `lib/seo-local.ts:31`, `app/[municipioSlug]/page.tsx:15,24,33`, `app/sitemap.ts:11`, `app/layout.tsx:25,29-30,36` | `el-molar` está fijado en el código. Ningún municipio nuevo puede tener guía ni entrar en el sitemap (ya señalado en ESTRATEGIA §6). | Alto (bloqueante) | Sí |
| P4 | `app/comercios/page.tsx:36` frente a `docs/SEO.md:60` | `/comercios` sin filtros es **indexable**, pero SEO.md dice que es noindex. Además no está en el sitemap (`sitemap.ts:11`) y duplica `/el-molar/comercios` (ESTRATEGIA §1). La documentación es incoherente y hay canibalización probable **[Supuesto: falta el informe página+consulta de GSC]**. | Medio | Sí (+ docs) |
| P5 | `lib/seo.ts:7` frente a `README.md:102`, `docs/SEO.md:118,144` | El fallback de código es `https://proximolar.es`, pero la documentación aún cita `localia-ten-bice.vercel.app`. | Bajo (riesgo operativo) | Docs |
| P6 | `lib/seo.ts:31`, `app/opengraph-image.tsx:2,8` | La imagen social es la misma para todo el sitio («negocios de El Molar»). Las fichas con foto real y los futuros eventos se comparten por WhatsApp con una tarjeta genérica que solo menciona El Molar. | Medio (CTR social) | Sí |
| P7 | `app/layout.tsx:10,35`, `app/page.tsx:13,37` | La descripción, el pie y la home solo hablan de El Molar. Cambiarlos afecta a consultas que hoy capta la home (ver §3.4). | Medio | Sí |
| P8 | `lib/seo-local.ts:23-25` frente a `docs/ESTRATEGIA.md:64` | El comentario dice «10 horarios verificados», ESTRATEGIA dice ≥15 y el código cuenta cualquier `horarios.length`, sin exigir verificación. | Bajo | Sí |
| P9 | `components/FichaComercio.tsx:45`, `lib/seo-local.ts:30` | Cada ficha descarga el catálogo completo (`buscarComercios()` sin paginar) con `no-store` y sin streaming (`next.config.ts:12`). Con 12 municipios crece el TTFB (riesgo ya anotado en `docs/SEO.md:162`). | Medio (CWV) | Sí |
| P10 | `app/page.tsx:83`, `app/[municipioSlug]/page.tsx:43` | La agenda es un enlace externo a elmolar.org/eventos. La agenda interna debe sustituirlo y mantener el crédito a la fuente en cada evento. | Medio | Sí |
| P11 | `lib/seo.ts:57-61` | `Organization` no tiene `logo` ni `sameAs`. Es menor, pero ayuda a la entidad de marca regional. | Bajo | Sí |

## 2. Intención de búsqueda: eventos y locales

Criterio cualitativo de prioridad, sin volúmenes:
- **(a)** Intención con fecha concreta y pico predecible.
- **(b)** El resultado actual es pobre (PDF municipal, post de redes, web sin fecha clara) **[Supuesto: revisar cada SERP a mano]**.
- **(c)** Existe fuente oficial verificable.
- **(d)** La intención se repite cada año o cada semana.

Se valida con impresiones reales de GSC y Google Trends (relativo) antes de invertir.

| Intención (patrones) | Qué espera el usuario | Página propietaria | Prioridad y por qué |
|---|---|---|---|
| «fiestas [municipio] 2027», «fiestas patronales [municipio]», «programa fiestas [municipio]», «encierros [municipio]» | Fechas, actos principales con hora, enlace al programa oficial, cómo llegar y aparcar | Ficha del evento `/{m}/agenda/fiestas-patronales-2027` | **Alta**: (a)(b)(c)(d). Se publica solo cuando el Ayuntamiento confirme las fechas. |
| «qué hacer este fin de semana sierra norte», «planes fin de semana norte de madrid», «planes con niños sierra norte» | Una lista corta, fechada y fiable | `/agenda/fin-de-semana` | **Alta**: semanal (d). Ningún municipio la cubre de forma regional (b). |
| «carrera popular [municipio] 2027», «trail [municipio/sierra]», «inscripciones…», «recorrido…» | Fecha, distancias, precio, enlace de inscripción y organizador | Ficha del evento; `/agenda/categoria/carreras-populares` | **Alta**: (a)(c), con organizador e inscripción oficiales. No se alojan clasificaciones: se enlazan. |
| «mercadillo [municipio]», «mercadillo [municipio] qué día», «mercado medieval / feria de artesanía…» | Día de la semana, horario y lugar (permanente) o fechas (feria) | Mercadillo semanal: **una** ficha recurrente. Feria: ficha de edición | **Media-alta**: (d) perenne y poco cubierta (b). |
| «cabalgata reyes [municipio]», «san antón [municipio]», «carnaval [municipio]», «semana santa…» | Hora y recorrido | Ficha del evento | **Alta en los próximos 90 días** (estacional, ver §7) **[Supuesto: confirmar qué municipios lo celebran]**. |
| «agenda [municipio]», «qué hacer en [municipio]», «eventos [municipio] hoy» | Lista de lo próximo en el municipio | `/{m}/agenda` (y `/{m}` para «qué hacer») | Media: depende de que haya eventos de forma continua. |
| «conciertos / teatro / cine de verano [municipio]» | Cartelera | Fichas + categoría regional | Media-baja: volumen probablemente bajo **[Supuesto]**. |
| «horario [negocio] [municipio]», «bares / restaurantes [municipio]», «farmacia de guardia [municipio]» | Datos prácticos | Ficha de comercio, `/{m}/{categoria}`; guardias: enlace al COFM | **Alta** (dato real de GSC, ESTRATEGIA §2) |

Cuidado con la geografía: no se etiqueta un municipio como «Sierra Norte» sin comprobar la comarca oficial. Miraflores de la Sierra, El Molar, Pedrezuela y San Agustín probablemente **no** pertenecen a ella **[Supuesto: verificar]**. Fórmula segura para los textos regionales: «norte de Madrid y Sierra Norte».

## 3. Arquitectura de URLs, enlazado e indexación

### 3.1 URLs
- Las rutas son las previstas en el encargo. **Slugs reservados** (validar en el backend al crear municipios y categorías): `agenda`, `comercios`, `abierto-ahora`, `admin`, `alta-comercio`, `publicidad`, `privacidad`, `sitemap.xml`, `robots.txt`, `opengraph-image`. En Next.js, un segmento estático gana a `[municipioSlug]`/`[categoriaSlug]`, así que una categoría llamada `agenda` sería inaccesible. **Afecta a código.**
- Slug de evento: `{nombre}-{año}` solo en ediciones anuales (`fiestas-patronales-2027`). **Nunca la fecha completa**, para que un aplazamiento no cambie la URL. Recurrentes semanales sin año (`mercadillo-semanal`).
- Un evento que afecta a varios municipios (por ejemplo un trail entre dos pueblos) tiene una sola URL canónica en el municipio de salida u organizador. Las otras agendas lo listan enlazando a esa URL, sin duplicar la ficha.
- No se crean combinaciones `/{m}/agenda/categoria/{c}` ni páginas por fecha (`/agenda/2027-06-14`). Fechas, precio y municipio se manejan como filtros `?…`.
- Cambios de slug y fusiones: 308 a la nueva URL, gestionado desde el panel (encargo §6.1).

### 3.2 Criterios de indexación (umbrales editoriales, no exigidos por Google)
«Evento publicable» = publicado, con fuente oficial y `fecha_verificacion`, fecha de inicio y lugar conocidos, y un resumen propio de al menos 40 palabras.

| Página | Indexable si… | Si no… |
|---|---|---|
| `/{m}` guía | Introducción propia (≥150 palabras, no copiada de Wikipedia ni del Ayuntamiento) **y** (≥10 negocios indexables, ESTRATEGIA §6.1, **o** ≥3 eventos publicables en los próximos 90 días) | 404 (como ahora) y fuera de los enlaces |
| `/{m}/comercios` | ≥10 negocios indexables | 404; las fichas sueltas siguen indexables |
| `/{m}/{categoria}` | ≥2 negocios indexables (regla actual, `seo-local.ts:37`) | 404 (como ahora) |
| `/{m}/agenda` | ≥3 eventos publicables próximos (90 días) **o** ≥8 publicados en los últimos 12 meses, con una sección «Celebrados recientemente». Esta histéresis evita que la página alterne entre index y noindex en invierno. | 200 `noindex,follow` con enlace a `/agenda` |
| `/agenda` | ≥5 eventos próximos en la región | `noindex,follow` |
| `/agenda/fin-de-semana` | ≥3 eventos que tocan el próximo viernes 15:00–domingo, hora de Madrid | `noindex,follow` y muestra los próximos |
| `/agenda/hoy` | **`noindex,follow` siempre**: entre semana estará vacía o pobre a menudo | — |
| `/agenda/gratis` | ≥5 próximos con gratuidad **verificada** | `noindex,follow` |
| `/agenda/categoria/{c}` | ≥4 próximos **o** ≥8 en los últimos 12 meses | `noindex,follow` |
| `/{m}/agenda/{evento}` | Evento publicable no rechazado (ver §3.4) | Borrador, pendiente o rechazado: 404 |

**Siempre noindex** (y fuera del sitemap): cualquier URL con parámetros de filtro (`?municipio`, `?desde`, `?precio`, `?categoria`, paginación de filtros), `/comercios?…`, `/admin/*` (además autenticado; el noindex no es seguridad), vistas `.ics` y de exportación a calendario, y fichas demo. Canonical: el propio limpio en las landings. En los filtros, canonical propio y noindex, como hace hoy `app/comercios/page.tsx:32-37`.

### 3.3 Eventos pasados, cancelados y aplazados
- **Pasado** (fin < ahora, en hora de Madrid): sale de los listados de «próximos», de la home y del sitemap en el mismo momento. La URL sigue con **200** y muestra una franja visible «Este evento se celebró el …». Si existe, se enlaza **a la próxima edición** y al resto de la agenda municipal. Queda indexable **30 días** tras su fin (las búsquedas de crónica y fotos siguen vivas unos días) y después pasa a `noindex,follow` sin dejar de estar accesible **[Supuesto: plazo editorial, revisar con GSC]**. Nunca se redirige a la nueva edición: quien busca «fiestas 2026» quiere 2026.
- **Ediciones anuales:** cuando el Ayuntamiento confirma la siguiente edición, se crea la ficha nueva y la antigua enlaza a ella de forma destacada. No se crean fichas «2028» especulativas.
- **Cancelado:** **no se borra**. Se mantiene 200 e indexable hasta la fecha original, con aviso visible «Cancelado» y la fuente de la cancelación. Se quita de las recomendaciones y del bloque de fin de semana, pero sigue en el sitemap hasta la fecha original (para que Google relea el estado) y lleva `eventStatus: EventCancelled`. Después sigue la política de pasados.
- **Aplazado sin fecha:** `EventPostponed`, se mantiene la `startDate` original y se avisa visiblemente. **Reprogramado:** misma URL, nueva `startDate`, `previousStartDate` con la original y `EventRescheduled`.

### 3.4 Enlazado interno y propiedad de consultas (anticanibalización)
- **Propietarios:**
  - `/` → marca y región («guía local norte de Madrid»).
  - `/{m}` → «[municipio]», «qué hacer en [municipio]».
  - `/{m}/comercios` → «negocios/comercios [municipio]».
  - `/{m}/agenda` → «agenda/eventos [municipio]».
  - Ficha de evento → «[evento] [año]».
  - `/agenda/fin-de-semana` → «este fin de semana…».

  No se repite la palabra clave primaria de un propietario en el título o el H1 de otra página.
- **Riesgo actual:** la home (`page.tsx:13`, «Comercios, bares y servicios en El Molar») y `/el-molar` (`[municipioSlug]/page.tsx:24`) compiten por «negocios El Molar», y `/comercios` compite con `/el-molar/comercios` (P4). **Antes de cambiar títulos**, hay que exportar de GSC el informe con dimensiones página + consulta filtrado por «molar», asignar cada consulta a la página que ya tiene más clics y regionalizar la home de forma gradual, solo si el informe confirma que `/el-molar` puede heredar esas consultas.
- **Recomendación para `/comercios`:** mientras haya un solo municipio publicado, `noindex,follow`, en coherencia con SEO.md. Con ≥2 municipios publicados, indexable como «Directorio del norte de Madrid» y dentro del sitemap.
- **Rutas de enlace:**
  - Home → `/agenda/fin-de-semana` (bloque de planes) y municipios indexables.
  - `/agenda` → agendas municipales y categorías indexables.
  - `/{m}` → agenda, comercios, categorías y los 3 próximos eventos.
  - Ficha de evento → agenda municipal, guía, categoría, edición anterior/siguiente y «Dónde comer cerca» (solo si existe `/{m}/restauracion`).
  - Ficha de comercio → próximos eventos de su municipio o que organiza.
- **Reglas:** solo se enlazan páginas indexables. Hay que arreglar P1 y P2: la miga de pan y el pie nunca deben apuntar a `?filtros`. La miga de pan del evento sigue la URL: Inicio › {Municipio} › Agenda › {Evento}. Los municipios no publicados no aparecen en la navegación global.

## 4. Datos estructurados `Event`

**Dónde:** solo en la ficha canónica `/{m}/agenda/{evento}`. En los listados se usa `ItemList` con URLs, como `crearSchemaListado` (`seo.ts:65-69`), sin repetir el `Event` completo.

| Propiedad | Regla |
|---|---|
| `name`, `startDate`, `location` | **Obligatorias para Google.** Sin fuente registrada **no se emite** `Event`. Sin lugar concreto, `location` es el municipio (lo mismo que muestra la ficha en «Dónde»). |
| `startDate`/`endDate` | ISO 8601 con desfase de Madrid calculado por fecha (`+01:00` en invierno, `+02:00` en verano, nunca fijo). Eventos de día completo: solo fecha (`2027-08-15`). Multidía: `startDate` y `endDate`. |
| `eventStatus` | `EventScheduled` por defecto; `EventCancelled`, `EventPostponed`, `EventRescheduled` (+ `previousStartDate`), `EventMovedOnline`. Siempre coherente con el aviso visible. |
| `eventAttendanceMode` | `OfflineEventAttendanceMode`; `Mixed` solo si la retransmisión está verificada. |
| `location` | `Place` con `name` y `address` `PostalAddress` (`streetAddress` si se conoce, `addressLocality`, `postalCode`, `addressRegion: "Comunidad de Madrid"`, `addressCountry: "ES"`). Si solo se conoce «casco urbano», `addressLocality` sin calle **[Supuesto: puede generar advertencia no bloqueante]**. `geo` solo con coordenadas verificadas. |
| `description` | Resumen propio, igual en esencia al visible. Sin resumen (la ingesta automática no copia textos de terceros): frase compuesta solo con los datos visibles (`descripcionEvento`: categoría, título, fecha, lugar y precio conocido). |
| `organizer` | `Organization` (o `Person` solo si es un organizador público) con `name` y `url` oficiales. Se omite si se desconoce. |
| `offers` | **Solo con precio conocido y con fuente:** `price` numérico, `priceCurrency: "EUR"`, `url` de inscripción oficial y `validFrom` si se conoce. Tramos: `AggregateOffer` (`lowPrice`/`highPrice`). No se pone `availability` salvo que la fuente la indique. |
| `isAccessibleForFree` | `true` (y `offers.price: 0`) **solo si la gratuidad está verificada** en la fuente. Si se desconoce, se omiten las dos cosas. |
| `image` | La imagen propia de la ficha (alojada en ProxiMolar, con derechos) o, si no hay, la tarjeta generada para ese plan (`/{m}/agenda/{evento}/tarjeta.png`, 1200×630, con título, fecha y lugar; es también su `og:image`). Nunca carteles externos ni fotos ilustrativas ajenas al plan. |
| `performer` | Solo si el artista o club consta en la fuente. Hoy no hay campo de intérprete: se omite (advertencia no bloqueante y justificada). |

**Qué NO marcar:**
- Promociones, ofertas o menús de comercios como `Event`.
- El horario de apertura de un negocio.
- Un mercadillo semanal como 52 eventos. Se usa una ficha con el día visible y un único `Event` para la **próxima** sesión, actualizado de forma automática **[Supuesto: criterio conservador]**.
- `aggregateRating`/`review`.
- `performer` inventado o precios «desde» sin fuente.
- `EventScheduled` en eventos sin confirmar.
- Un `Event` por cada acto de unas fiestas: un único `Event` multidía y, si acaso, `subEvent` para actos con entrada propia.

Que haya marcado no garantiza un resultado enriquecido; la disponibilidad de la experiencia de eventos en España es un **[Supuesto]**. Se valida con Rich Results Test y Schema Markup Validator.

Ejemplo (**ficticio, solo ilustrativo, no publicar**):
```json
{
  "@context": "https://schema.org",
  "@type": "Event",
  "@id": "https://proximolar.es/el-molar/agenda/carrera-popular-ejemplo-2027#evento",
  "name": "Carrera popular de ejemplo 2027",
  "description": "Resumen propio: carrera de 10 km por el casco urbano, con salida desde la plaza.",
  "url": "https://proximolar.es/el-molar/agenda/carrera-popular-ejemplo-2027",
  "startDate": "2027-05-16T10:00:00+02:00",
  "endDate": "2027-05-16T13:00:00+02:00",
  "eventStatus": "https://schema.org/EventRescheduled",
  "previousStartDate": "2027-05-09T10:00:00+02:00",
  "eventAttendanceMode": "https://schema.org/OfflineEventAttendanceMode",
  "location": { "@type": "Place", "name": "Plaza de ejemplo",
    "address": { "@type": "PostalAddress", "streetAddress": "Plaza de Ejemplo, 1", "postalCode": "28710",
      "addressLocality": "El Molar", "addressRegion": "Comunidad de Madrid", "addressCountry": "ES" } },
  "organizer": { "@type": "Organization", "name": "Club de ejemplo", "url": "https://example.org" },
  "offers": { "@type": "Offer", "price": 12, "priceCurrency": "EUR", "url": "https://example.org/inscripcion" }
}
```
Implementación: una función `crearSchemaEvento(e)` en `lib/seo.ts`, junto a `crearSchemaComercio`, que devuelva `null` si falta un obligatorio, con tests de: cancelado, reprogramado, gratis sin verificar (sin `offers`), sin lugar (`null`) y desfase en el cambio de hora (último domingo de marzo/octubre). **Afecta a código.**

## 5. Sitemap
- **Qué entra:** `/`; guías, comercios, categorías y agendas municipales que cumplan §3.2; páginas regionales indexables (`/agenda`, `/agenda/fin-de-semana`, `/agenda/gratis`, categorías); fichas de comercio indexables; fichas de evento próximas o en curso, y canceladas hasta su fecha original.
- **Qué no entra:** pasados, `/agenda/hoy`, filtros, noindex, demos, `/admin`, `.ics`. Sitemap y páginas deben usar **las mismas funciones de criterio**, como ya ocurre con `obtenerCatalogoLocal`.
- **`lastmod` honesto:** las fichas de evento usan el `updated_at` del evento (ya existe en BD con triggers, `README.md:174`), expuesto en el DTO público **solo** si cambia por ediciones de contenido (fecha, estado, lugar, precio, descripción), no por recálculos técnicos. Landings, guías y home: sin `lastmod`, como ahora (`docs/SEO.md:70`). No se usa la fecha de build ni `fecha_verificacion`. No se usan `changefreq`/`priority` (Google los ignora).
- **Tamaño:** muy lejos del límite de 50.000 URLs / 50 MB **[Supuesto: <2.000 URLs en 12 meses]**. Aun así conviene dividir con `generateSitemaps` en `comercios` y `eventos`, para diagnosticar en GSC la indexación de cada tipo por separado. Los sitemaps se anuncian en `robots.ts`.
- No se usa la Indexing API de Google (solo admite empleo y retransmisiones). Tampoco se hace ping.

## 6. Core Web Vitals y móvil (baratas y concretas)
1. **TTFB primero** (P9). Con `no-store` y sin streaming, la latencia API→Vercel domina el LCP. Medidas:
   - Endpoints acotados por municipio en lugar de `buscarComercios()` global en cada ficha.
   - Región de la función de Vercel lo más cerca posible del homelab y de Madrid **[Supuesto: revisar regiones del plan]**.
   - Para la agenda, `revalidate` corto (≈300 s) solo si el panel puede invalidar por etiqueta al cancelar. Si no, `no-store`: un evento cancelado mostrado como vigente es peor que 200 ms extra.
2. **Imágenes:**
   - `images.unoptimized: true` (`next.config.ts:14`) obliga a generar variantes en la subida: WebP a 480/960/1280 px, ≤150 KB la principal y sin EXIF (ya previsto en el encargo §6.2).
   - `width`/`height` siempre y `sizes` correctos.
   - `priority` solo en la imagen LCP. Sin `priority` en las tarjetas de listados.
   - Carteles verticales con `aspect-ratio` fijo para evitar CLS.
3. **Fuentes:** mantener las del sistema. Ninguna fuente web ni de iconos remota.
4. **JS mínimo (INP):**
   - Filtros de agenda como `<form method="get">` y enlaces, igual que en el buscador actual (`comercios/page.tsx:64`).
   - Compartir con `wa.me` y enlaces normales. La Web Share API solo como mejora progresiva en un componente cliente diminuto.
   - Añadir al calendario mediante un enlace de Google Calendar y una ruta `.ics` en el servidor, sin librerías de calendario en el cliente.
   - Nada de mapas embebidos: enlace «Cómo llegar» (la CSP ya tiene `frame-src 'none'`, `next.config.ts:3`).
5. **Fechas:**
   - Calcular «hoy» y «fin de semana» en el servidor con `Intl` y `timeZone: "Europe/Madrid"`, porque Vercel corre en UTC.
   - Mostrar fechas legibles («sáb 15 may, 10:00») y un `<time datetime>` para máquinas.
   - Avisos de cancelado o pasado en el HTML inicial (sin CLS).
6. **Móvil:**
   - Objetivos táctiles de ≥44-48 px en los chips de filtros.
   - La barra `acciones-fijas` (`FichaComercio.tsx:101`) no debe tapar el último contenido: `padding-bottom` en el contenedor.
   - Probar con 360 px de ancho.
   - Medir con PageSpeed Insights y el informe CWV de GSC antes de afirmar mejoras.

## 7. Plan de 90 días (diciembre 2026 – marzo 2027), sin spam

**Semanas 1-2 (técnico, bloquea el resto)**
- Exportar de GSC el informe página + consulta (línea base y mapa de propietarios, §3.4).
- Corregir P1, P2, P3 y P4 y reservar slugs.
- Implementar `crearSchemaEvento` con sus tests, OG por ruta para eventos y fichas (P6) y la política de pasados/cancelados con su sitemap.
- Alinear `docs/SEO.md` y `README.md` con el código (P4, P5).

**Semanas 3-6 (contenido verificable de temporada)**
- Cargar desde fuentes oficiales y con resumen propio los eventos de Navidad, Cabalgata de Reyes, San Antón y Carnaval de los municipios que los celebren **[Supuesto: confirmar cada uno]**.
- Publicar solo las agendas municipales que superen §3.2.
- Hacer cada jueves un **resumen semanal** «Planes del fin de semana» (texto e imagen para redes) y publicarlo **a mano** en grupos vecinales y en las redes propias, indicando que es Proximolar. Nada de envíos masivos.
- Validar 5 fichas de evento en Rich Results Test.

**Semanas 7-12 (expansión controlada y autoridad legítima)**
- Abrir guías municipales en el orden de ESTRATEGIA §6 (San Agustín, Pedrezuela, El Vellón) a medida que alcancen el umbral.
- Formulario «Envía tu evento» para ayuntamientos, asociaciones y clubes deportivos, con moderación.
- Pedir enlaces solo donde aportan: el club enlaza a la ficha de su carrera, la asociación a su feria, el negocio a su ficha («Estamos en Proximolar»).
- Cargar los eventos de Semana Santa (finales de marzo de 2027) y las primeras fechas oficiales de fiestas o carreras de primavera que ya se hayan anunciado.

**KPIs (sin cifras prometidas):**
- URLs de evento enviadas frente a indexadas (sitemap `eventos`).
- Impresiones y CTR de consultas con «fiestas|agenda|fin de semana|carrera|mercadillo».
- CTR de fichas de comercio, partiendo del 0,1 % actual.
- Clics de «Cómo llegar», inscripción y compartir (cuando la analítica esté aprobada, ESTRATEGIA §7).
- Eventos con fuente oficial frente a enviados.

**Fuera del plan:**
- Páginas masivas (municipio × categoría × fecha) y textos genéricos para llenar.
- Copiar programas o textos municipales: se resume y se enlaza.
- Compra o intercambio de enlaces y directorios de enlaces.
- Reseñas propias o ajenas, valoraciones en el marcado y tráfico artificial.
- Publicación automática en redes y eventos sin fecha o lugar verificados.

## 8. Estado tras la fase final (2026-12-10)

Cambios de código revisados pero **no desplegados ni medidos**; lint, typecheck, build y `scripts/verificar-seo.mjs` los ejecuta el coordinador. Nada de esto garantiza indexación ni posiciones.

| # | Estado | Qué se hizo / qué falta |
|---|---|---|
| P1 | **Resuelto** | La ficha de comercio, la ficha de evento y las agendas municipales solo incluyen el nivel «municipio» en la miga de pan (visible y `BreadcrumbList`) si la guía `/{m}` está publicada (`tieneGuiaMunicipal`). Ya no apuntan a `/comercios?municipio=…` ni a guías 404. El enlace de categoría de la ficha y «Seguir explorando» siguen yendo al buscador cuando no hay landing (herramienta de usuario, `noindex,follow`). |
| P2 | **Resuelto** | El pie calcula sus categorías con las landings publicadas (`components/PieCategorias.tsx`); los chips «Lo más buscado» de la portada enlazan a la landing si existe. El pie se resuelve en cada petición (`connection()`), lo que convierte en dinámicas las pocas páginas que eran estáticas (p. ej. `/privacidad`, 404). |
| P3 | **Resuelto (con puerta editorial)** | `el-molar` ya no está fijado en las rutas ni en el sitemap: hay una lista `guias` en `lib/seo-local.ts`. Añadir un municipio exige textos propios redactados a mano; no se generan guías automáticamente. La navegación global y la portada siguen orientadas a El Molar (ver P7). |
| P4 | Pendiente | `/comercios` sin filtros sigue indexable (la prueba `verificar-seo.mjs` lo exige). Cambiarlo a `noindex,follow` requiere antes el informe GSC página + consulta (§3.4). |
| P5 | Parcial | `docs/SEO.md` usa ya `https://proximolar.es`. Falta `README.md` (fuera del alcance de esta revisión). |
| P6 | **Resuelto** | `crearMetadata` acepta una imagen: fichas con foto real autorizada (no demo) y eventos con imagen usan la suya en OG/Twitter. Sin ella, la tarjeta genérica, que sigue mencionando El Molar. **[Supuesto]** Las fotos son WebP; algunas apps de mensajería podrían no previsualizarlas. |
| P7 | Pendiente | No se han cambiado título, descripción ni H1 de la portada ni la descripción global: hace falta el informe GSC (§3.4) para no perder las consultas que hoy capta la home. |
| P8 | **Resuelto (comentario)** | El comentario de `abiertoAhoraIndexable` describe ahora lo que hace el código (≥10 negocios con horario publicado, sin exigir marca de verificación). El umbral no cambia. |
| P9 | Pendiente | Las fichas siguen descargando el catálogo completo (una vez por petición, compartido con el pie). Requiere un endpoint acotado por municipio en el backend. |
| P10 | **Resuelto en la portada** | La tarjeta «Agenda y planes» de la portada lleva a `/agenda`. La guía `/{m}` muestra los 3 próximos eventos del municipio y enlaza a su agenda. La agenda oficial del Ayuntamiento se mantiene como enlace útil en la guía de El Molar (fuente oficial). |
| P11 | Pendiente | `Organization` sigue sin `logo` ni `sameAs`: no hay en el repositorio un logo raster comprobado ni perfiles oficiales confirmados; no se inventan. |

Otros cambios:
- `robots.txt` bloquea `/admin` y `/api/` (endpoints técnicos). La instancia con el panel (`ADMIN_HABILITADO=true`) nunca es indexable (`lib/seo.ts`), aunque tenga `INDEXABLE=true`.
- Sitemap (§5): entran `/agenda/fin-de-semana`, `/agenda/gratis` y `/agenda/categoria/{c}` cuando superan el umbral de 3 próximos (el mismo que su metadata; los umbrales de 5/4 de §3.2 no se han aplicado). Los eventos solo entran si su fecha de fin (o inicio) es hoy o posterior en Madrid; los cancelados, hasta su fecha. Los terminados quedan fuera aunque sigan indexables 30 días. No se ha dividido en varios sitemaps.
- `Event` (§4): `offers` solo con precio conocido (gratuidad declarada → 0 €, o un importe único registrado como «12 €»); se elimina la `Offer` sin precio. Se añade `@id`. `organizer` sigue sin `url` porque la API no la expone.
- Ficha de evento: título con «Cancelado:» o «Aplazado:» cuando corresponde, y enlaces a la agenda municipal, a la guía (si existe) y a la agenda regional.
- `LocalBusiness`: `addressRegion: "Comunidad de Madrid"`.

Siguen pendientes:
- La histéresis de §3.2 para `/{m}/agenda`.
- La sección «Celebrados recientemente».
- Los slugs reservados en el backend.
- `lastmod` de eventos.
- Los tests unitarios de `crearSchemaEvento`.
- La validación en Rich Results Test y en Search Console tras el despliegue.
