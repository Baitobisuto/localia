# PROXIMOLAR — Progreso

## Vertical de carreras `/carreras` (rama local `carreras-running`, 2026-12-20)

En curso y sin desplegar. Estado, decisiones, pruebas, bloqueos y lista de despliegue en `docs/CARRERAS.md` (segunda
iteración P1-P7 en su §9: carreras sin distancia incluidas, geografía INE, fuentes verificadas, landings nuevas,
recordatorios con entrega simulada, panel y GPX). Pendiente: `./mvnw verify` en el host con Docker.

## Biblioteca local de fotografías reales (2026-12-12)

Las fotos reales sustituyen a las ilustraciones como recurso visual principal, sin rediseñar lo anterior. Detalle, créditos y foto por plan en `docs/FOTOS_TEMATICAS.md`.

- **Biblioteca.**
  - 45 fotos temáticas en 16 subtipos: carreras populares, conciertos, villancicos, belenes vivientes, mercadillos, mercadillos navideños, teatro, cine, senderismo, fiestas, cabalgata, gastronomía, actividades infantiles, exposiciones, lectura y gimnasia.
  - 12 fotos de pueblos.
  - Todas son de Wikimedia Commons con licencia CC0, dominio público, CC BY o CC BY-SA, y se documentan con autor, licencia, URL de licencia, página de origen y fecha de consulta.
  - Formato WebP de 1280 y 640 px, sin metadatos, servido desde `frontend/public/fotos/` (11 MB en total). Sin hotlinks ni servicios de pago.
  - Se descartaron 2 fotos marcadas con *personality rights*.
- **Jerarquía de imagen.**
  1. Imagen propia o cartel oficial con reutilización autorizada, subido al panel. Hoy ningún plan lo tiene.
  2. Foto temática con la etiqueta «Foto ilustrativa». En la ficha se aclara que no corresponde al plan y se da el crédito completo.
  3. Ilustración propia como último recurso. Hoy solo la usa «Electronic Play Ground», que no tiene descripción.
- **Dónde se ven las fotos.**
  - Tarjetas y fichas de planes.
  - Cabeceras de la agenda (general: La Pedriza; municipal: foto del pueblo; por categoría).
  - Miniaturas «Planes por tipo».
  - Portada.
  - Tarjetas de `/pueblos`.
- **Sin cambios.** JSON-LD (sin imagen ilustrativa) y `og:image` (tarjeta generada).
- **Créditos.** Nueva página `/creditos-fotos`, enlazada en el pie.
- **Validación.**
  - `npm run lint`, `npm run typecheck` y `npm test` (16 pruebas, 4 nuevas en `tests/fotos.test.mjs`) pasan, y `npm run build` termina sin errores.
  - Servidor local contra la API pública: `/`, `/agenda`, `/pueblos`, `/el-molar/agenda`, `/agenda/categoria/musica`, `/creditos-fotos` y la ficha del Belén devuelven 200.
  - Ninguna URL de wikimedia.org aparece como `src`.
- **Despliegue (incluye también el rediseño 1cd7235):** `cd /srv/proyectos/proximolar && git push origin HEAD:main`.

## Rediseño visual de planes y eventos (`PROMPT_REDISENO_VISUAL_EVENTOS.md`, 2026-12-12)

**Alcance: solo el frontend.** Sin cambios en backend, base de datos, n8n, credenciales ni infraestructura, y sin
dependencias nuevas.

**Estrategia de imágenes:**
1. Imagen real del plan (cartel o foto) solo si está alojada en ProxiMolar con derechos de uso: `MEDIA_URL_PUBLICA` o
   `/images/`. La validación es la existente, `imagenEvento`. No se enlazan carteles de webs ajenas.
2. Si no hay imagen real, una **escena ilustrada propia de la categoría**:
   - 12 escenas originales en SVG: sierra, fiesta (banderines), música (escenario y luces), teatro (telón), cine,
     mercado (puestos con toldos), gastronomía (mesa), galería, infantil (globos), deporte (pista), pueblo (silueta
     con campanario; de noche con estrella para Tradiciones) y letras (libros y lámpara);
   - 3 paletas y 4 variaciones por escena, elegidas de forma estable por el id del plan, para que una rejilla no
     repita la misma imagen.
   - Son ilustraciones, no fotos: `alt=""` y nada indica que sean el evento.
3. Las escenas son ficheros estáticos versionados (`public/escenas/*.svg`, 144 ficheros, de 2 a 8 KB):
   - se generan desde `components/EscenaEvento.tsx` con `npm run escenas`;
   - se cargan con `loading="lazy"` y un día de caché;
   - un test comprueba que existen todas y que no contienen scripts, enlaces ni recursos externos.
   - Inline, el HTML de `/agenda` subía a 467 KB; como ficheros queda en 110 KB (14 KB con gzip).
4. **Siguiente fase para imágenes reales:** subir el cartel desde el panel al almacén de medios (como las fotos de
   comercios) y guardar su URL en `imagenUrl` con `imagenCredito`. Las tarjetas y la ficha ya lo muestran sin más
   cambios. Requiere backend (endpoint de subida para eventos), fuera de esta entrega.

**Tarjetas de plan:**
- Imagen dominante 4:3 con etiqueta de fecha (día de la semana, día, mes y «al N» si dura varios días), la categoría
  con icono y «Gratis» en amarillo.
- Debajo: cuándo, título en serif con un máximo de 3 líneas, lugar · pueblo y precio solo si se conoce.
- En escritorio, al pasar el ratón la tarjeta se eleva y la imagen se amplía (respeta `prefers-reduced-motion`).
- Variante **destacada**, con el texto sobre la imagen, para la portada y el primer plan de `/agenda`.
- En el móvil (≤560 px) la tarjeta pasa a ser compacta y horizontal: más planes por pantalla. Los carruseles se
  deslizan de borde a borde.

**Agenda:**
- Cabecera ilustrada a todo el ancho:
  - escena de la categoría, del pueblo o de la sierra;
  - migas, título, número real de planes y filtros (Próximos, Hoy, Este fin de semana, Gratis, Con niños).
- Tira «Planes por tipo» con miniaturas ilustradas.
- Resultados agrupados por mes (por día en el fin de semana).
- Estado vacío ilustrado con salidas útiles y bloque «¿Organizas algo en tu pueblo?».

**Ficha de plan:**
- Cabecera en dos columnas: imagen o escena grande con fecha y «Gratis»; al lado, la categoría (enlazada), el título,
  el resumen y los datos clave (cuándo, dónde, precio).
- Botones a la vista: «Entradas» o «Más información», WhatsApp destacado, «Copiar enlace» y el menú nativo.
- Debajo: «Sobre este plan», organizador y accesibilidad, y la fuente.
- Panel lateral con «Guárdalo» (.ics y Google Calendar), «Cómo llegar» (búsqueda en el mapa con el lugar publicado)
  y enlaces del pueblo.
- Al final, carrusel «Más planes».
- El JSON-LD Event, las migas, el canonical y la tarjeta social no cambian.

**Portada:**
- Cabecera ilustrada (pueblo al atardecer) con el titular «Qué hacer en los pueblos del norte de Madrid».
- Accesos Hoy / Este finde / Gratis / Con niños, el dato real de planes y pueblos, y el plan destacado.
- Después:
  1. carrusel del finde;
  2. «¿Qué te apetece?», una rejilla de tipos ilustrada;
  3. próximos planes;
  4. «Planes pueblo a pueblo», con tarjetas de pueblo ilustradas;
  5. comercios y servicios, sin cambios.
- `/pueblos` usa las mismas tarjetas de pueblo.

**Revisión consolidada (Reality Checker: UI, UX, accesibilidad, SEO y seguridad):** veredicto inicial «necesita
trabajo». Corregido todo:
- **Bloqueante:** la agrupación por mes hacía un grupo por plan porque comparaba el título ya con mayúscula. Ahora
  `agruparPlanes` está en `lib/agenda.ts`, con test.
- Contraste de la tarjeta destacada: degradado oscuro desde arriba y sombra de texto.
- Foco visible dentro de las tiras con scroll: contorno interior.
- `sizes` adecuado para la foto real en la tarjeta destacada.
- Marca «Ilustración» sobre la escena en la ficha.
- Encabezados sin saltos: la etiqueta de la destacada es `h2` y las listas sin agrupar llevan `h2` oculto.
- En la tarjeta compacta del móvil la categoría aparece junto a la fecha.
- «Destacado» como etiqueta cuando la redacción lo marca.
- Fuera el bloque de acciones vacío y el `role="status"` estático.
- `aria-label` en «Comercios y servicios» de cada pueblo.
- Escenas mejoradas: público en el concierto (Música), camino entre colinas (Deporte), cubiertos reconocibles
  (Gastronomía) y luna al atardecer (la estrella queda para Tradiciones).

**Pruebas:**
- `npm run lint`, `npm run typecheck`, `npm test` (12 tests) y `npm run build`: correctos.
- Contra la API pública: 200 en portada, agenda, hoy, pueblos, agenda municipal, ficha, comercios y El Molar.
- Un único h1, canonical y JSON-LD Event y BreadcrumbList sin cambios.
- No se pudieron hacer capturas en navegador: el entorno bloqueó el arranque de Chromium. La revisión visual se hizo
  sobre el CSS, el HTML y hojas de contacto de las escenas.

**Despliegue:** solo frontend. `cd /srv/proyectos/proximolar && git push origin HEAD:main` (Vercel construye
`main`).

## UX, SEO y presentación pública (`PROMPT_UX_SEO_PROXIMOLAR.md`, 2026-12-12)

**Alcance: solo el frontend** (Vercel). Sin cambios en backend, base de datos, n8n, credenciales, Caddy ni IAZUM.

**Posicionamiento y navegación:**
- Marca: «Planes, eventos y comercios del norte de Madrid». Se conservan las URL (`/agenda`, fichas, landings).
- Menú: Planes y eventos · Comercios y servicios · Abierto ahora · Pueblos.
- En móvil, barra inferior fija: Inicio · Planes · Explorar · Pueblos (`NavegacionInferior.tsx`, oculta en `/admin`).
- Portada nueva, primero los planes:
  - accesos Hoy / Fin de semana / Gratis / Todos;
  - categorías: Con niños, Mercados, Música, Fiestas…, solo si existen;
  - pueblos con planes próximos;
  - carrusel del fin de semana y próximos planes con botón «Ver todos los planes»;
  - después, comercios y servicios: buscador, categorías y Abierto ahora.
- Fuera de la portada: las cifras internas y la frase de cobertura de horarios.
- Nueva página `/pueblos`: los pueblos visibles con su número real de planes próximos, el enlace a su agenda y a su
  guía (si existe). Se indexa y entra en el sitemap solo si al menos 3 pueblos tienen planes.

**Mensajes públicos retirados o simplificados:**
- Fuera las insignias «Revisado» y «Datos revisados» (tarjeta, ficha y filtro de `/comercios`). El campo `verificado`
  sigue en datos y panel.
- Fuera de la ficha la frase de verificación; se mantiene la lista de fuentes.
- Horario desconocido: «Horario no disponible» / «No disponible», nunca «cerrado».
- En Abierto ahora, el banner «X de Y tienen horario verificado» pasa a una nota breve: «que uno no salga no significa
  que esté cerrado».
- Agenda vacía: «No hay planes para estas fechas».
- Aviso de cookies compacto, con Aceptar y Rechazar del mismo peso. GA4 sigue sin cargarse hasta aceptar.
- Se mantienen la fuente de cada evento, la privacidad y los avisos legales.

**Tarjetas e imágenes de evento:**
- La tarjeta lleva imagen o ilustración, día/mes, fecha corta, título (toda la tarjeta es enlace), lugar · pueblo,
  categoría, la marca «Gratis» y el precio solo si se conoce.
- Jerarquía de imagen:
  1. una imagen con derechos alojada en ProxiMolar (`/images/…` o `MEDIA_URL_PUBLICA`);
  2. si no, una **ilustración original por categoría** (icono sobre degradado, `aria-hidden`, nunca presentada como
     foto).
- Las URL externas de `imagenUrl` ya **no se muestran** (antes la ficha hacía hotlink) ni van al JSON-LD.
- No se extraen carteles automáticamente:
  - los derechos de reutilización de cada ayuntamiento no están establecidos;
  - la descarga desde n8n exigiría endurecer SSRF, tamaño y tipo en el backend.
  - Queda como bloqueo; la opción segura futura es subir la imagen desde el panel, como ya se hace con las fotos de
    comercios.

**SEO local:**
- Auditoría de producción (solo lectura):
  - robots y sitemap correctos;
  - canonical en todas las páginas;
  - 404 reales;
  - SSR (`force-dynamic`): los eventos nuevos entran en el sitemap y en los listados sin reconstruir;
  - los terminados salen de los próximos y su ficha pasa a `noindex` (política existente).
- **Corregido el horario del Belén Viviente:** «sábado y domingo · 18:00–21:00» confundía, porque el sábado cierra a
  las 22:00.
  - Ahora los eventos de varios días se muestran «Del sábado, 19 de diciembre (18:00) al domingo, 20 de diciembre»: la
    hora de inicio va ligada al primer día y el horario de cada día queda en la descripción.
  - El JSON-LD (inicio del primer día y fin del último) ya era correcto; lo cubre un test.
- Títulos por intención de búsqueda, sin páginas puerta:
  - «Qué hacer en {pueblo}: planes y eventos»;
  - «Planes y eventos en la Sierra Norte y el norte de Madrid»;
  - «Qué hacer hoy…»;
  - «{Categoría}: planes en el norte de Madrid».
  - Portada: «ProxiMolar · Planes, eventos y comercios del norte de Madrid».
- Tarjeta social propia por evento (`/{pueblo}/agenda/{evento}/tarjeta.png`, generada con `next/og` y los datos
  publicados) y genérica en `/tarjeta.png`. Sustituyen a `opengraph-image`, que se imponía sobre la del evento.
- Ficha de evento: compartir nativo (si el navegador lo ofrece), WhatsApp, copiar enlace y hasta 3 planes relacionados
  (mismo pueblo y después misma categoría). Se mantienen el JSON-LD Event y el BreadcrumbList; no hay valoraciones.
- Se mantienen los slugs largos de eventos ya publicados: cambiarlos rompería URL y no hay sistema de redirecciones.

**Google Search Console:**
- En producción **no hay meta `google-site-verification`**: la variable `GOOGLE_SITE_VERIFICATION` no está definida en
  Vercel.
- No hay evidencia de si la propiedad está verificada por DNS, ni de qué páginas están indexadas.
- Pasos del propietario:
  1. En Search Console, añadir la propiedad de dominio `proximolar.es` (registro TXT en DNS) o la de prefijo de URL con
     etiqueta HTML.
  2. Con la etiqueta HTML: copiar solo el valor `content` en la variable `GOOGLE_SITE_VERIFICATION` de Vercel
     (Production) y volver a desplegar.
  3. Enviar `https://proximolar.es/sitemap.xml` en Sitemaps.
  4. Inspeccionar la portada y una ficha de evento con «Inspección de URLs».
- No se usa la Indexing API, que no admite este tipo de contenido.

**Cobertura regional (auditoría, sin cambios de datos):**
- 12 municipios registrados (V14); 9 visibles con planes: El Molar, San Agustín, Venturada, La Cabrera, Bustarviejo,
  Miraflores, Lozoyuela, Buitrago y Rascafría.
- Inactivos sin contenido: Pedrezuela, El Vellón y Torrelaguna.
- Municipios de la Sierra Norte aún sin registrar, candidatos a añadir uno a uno (migración nueva con web oficial
  comprobada y fuente fiable de eventos):
  - Lozoya, Pinilla del Valle, Alameda del Valle, Canencia, Garganta de los Montes y Gargantilla del Lozoya;
  - Navalafuente, Cabanillas de la Sierra, Valdemanco, Redueña, Torremocha de Jarama, Patones y El Berrueco;
  - Montejo de la Sierra, Horcajuelo, La Hiruela, Puebla de la Sierra, Somosierra, Robregordo, Braojos, La Acebeda,
    Piñuécar-Gandullas y Gascones.
- No se crean páginas vacías: un municipio solo es visible con contenido real.

**Métricas de éxito**, ya disponibles en la analítica agregada del panel o en Search Console; no hay valores
iniciales inventados:
- vistas de ficha de evento por semana;
- clics en «Compartir» (`CLIC_COMPARTIR`);
- clics en «Más información» y en inscripción;
- proporción de entradas en la agenda desde la portada;
- impresiones y clics orgánicos de «qué hacer en {pueblo}» en GSC, cuando esté verificada.

**Revisión consolidada (Reality Checker: UX/accesibilidad, SEO y seguridad):** sin bloqueantes. Corregido:
- La hora de inicio de un evento de varios días ya no parece un horario diario.
- `imagenEvento` exige un fichero de imagen dentro de la ruta de `MEDIA_URL_PUBLICA` (no cualquier ruta del host de la
  API), sin query, hash ni credenciales, y valida estrictamente `/images/…`.
- Un único criterio de indexación para `/pueblos`, compartido por la página y el sitemap (`pueblosIndexable`).
- Tarjeta social:
  - genérica cacheable solo si el plan no existe; ante otro fallo de la API, `no-store`;
  - se eliminan los glifos no latinos para que `next/og` no descargue nada de CDN externos.
- `/pueblos` muestra un estado de error si la API falla.
- La imagen propia en la ficha del evento tiene texto alternativo.
- Portada: un único `<nav>` «Buscar planes».
- La sección de relacionados se llama «Más planes».
- Retirado el filtro oculto `?verificado` de `/comercios`.
- El margen de la barra móvil solo se aplica donde está la barra.
- Calendario (ya existía): sin hora de fin ya no se inventa una duración de 2 h.

**Pruebas:**
- `npm run lint`, `npm run typecheck`, `npm test` (10 tests; nuevo `tests/agenda.test.mjs` para fechas de varios días,
  JSON-LD del Belén, imágenes solo propias, calendario sin duración inventada e ilustraciones) y `npm run build`:
  correctos.
- Servidor local contra la API pública:
  - 200 en `/`, `/agenda`, `/agenda/hoy`, `/pueblos`, `/la-cabrera/agenda`, `/el-molar`, abierto-ahora, `/comercios` y la
    ficha del Belén;
  - 404 en un evento inexistente;
  - `tarjeta.png` 200 image/png y `og:image` propia de cada evento.

**Despliegue:** solo frontend. Vercel construye `main` de GitHub, así que basta con publicar el commit:
`cd /srv/proyectos/proximolar && git pull --ff-only && git push origin HEAD:main`, o `git push origin main` desde
el clon que tenga el commit.
- Después, comprobar en `https://proximolar.es` la portada, `/pueblos`, la ficha del Belén y su `tarjeta.png`.

**Bloqueos pendientes:**
- Verificación de Search Console (la hace el propietario; ver arriba).
- Imágenes reales de eventos: falta una subida desde el panel con derechos de uso.
- Ampliar municipios de la Sierra Norte con fuentes fiables (migración nueva por municipio).

## Publicación en producción (`PROMPT_PUBLICACION_PRODUCCION.md`, 2026-12-12)

**Estado de producción comprobado desde la red interna `proximolar_proximolar`, solo lectura:**
- `https://proximolar.es` (Vercel) y `https://api.proximolar.es` responden con HTTPS.
- `/api/eventos` devuelve **0 eventos publicados**.
- El backend, PostgreSQL, Caddy, n8n y el panel están en marcha.
- Las escrituras (panel, credencial de ingesta, n8n y PostgreSQL) necesitan credenciales que este agente no tiene, y no
  las ha intentado adivinar. Lo que requiere Docker en el host va en un único script revisable:
  `scripts/desplegar-produccion.sh`.

**Cambios (commits `7a0fb20` y siguiente):**
- **Publicación automática ampliada a lo leído del texto de la propia fuente,** con estas condiciones:
  - la política base: global activada, fuente verificada con confianza ALTA y publicación automática, sin riesgo de
    seguridad, próximo, con municipio, fecha, lugar y enlace, programado y calidad de al menos 80;
  - el evento empieza en los próximos 30 días;
  - las fechas leídas son un día o un intervalo continuo (nunca días sueltos ni recurrencias);
  - el lugar leído tiene nombre propio.

  El JSON-LD de la página sigue sin publicarse solo.
- **Un pendiente de ejecuciones anteriores que vuelve a llegar y ya cumple la política se publica una sola vez,** si no
  hay ya un evento equivalente en la agenda.
- **Revisión del Reality Checker:** su veredicto fue «necesita trabajo», con 9 defectos. Corregidos los 7 primeros:
  - las fechas del JSON-LD con el lugar leído del texto no se publican solas;
  - un pendiente equivalente a otro ya aprobado tampoco;
  - los textos con varias fechas de actividades distintas (programas) tampoco: se añade el campo `variasFechas`;
  - en el script: reversión si falla el build o el arranque, nombre de imagen fijo con `compose config --images`,
    `umask 077` y `git push` sin pedir contraseña.

  El 8 (token visible en `ps` mientras dura la llamada) queda mitigado porque la credencial se revoca al terminar, también
  si el script falla. El 9 (rollback de fuentes cambiadas a mano) está documentado en el propio rollback.
- **Tests:** 5 nuevos y 96/96 unitarios. Las dos protecciones nuevas contra la publicación indebida se han comprobado en
  los dos sentidos: el test falla sin cada una y pasa con ella. Los tests de integración compilan, pero aquí no se
  ejecutan (no hay Docker).
- **El script `scripts/desplegar-produccion.sh`, en este orden:**
  1. copia `pg_dump`, CSV de las fuentes, imagen anterior del backend etiquetada y flujos de n8n exportados;
  2. genera `backups/<fecha>/rollback.sh`;
  3. añade `compose.override.yml` con `INGESTA_PUBLICACION_AUTOMATICA=true` y reconstruye **solo** `proximolar-backend`,
     volviendo solo a la imagen anterior si no arranca;
  4. habilita las fuentes fiables;
  5. hace una primera ingesta con una credencial temporal que revoca al terminar;
  6. valida eventos de los próximos 30 días, caducados, duplicados, candidatos, HTTPS y n8n;
  7. hace `git push`.

**Fuentes:**
- **Con publicación automática:** RSS de San Agustín, Venturada, Lozoyuela y Bustarviejo, la API de Bustarviejo y el RSS
  de la agenda de Buitrago (pasa de HTML a su feed oficial).
- **Solo ingesta, con revisión:**
  - El Molar (RSS y API): su fuente lleva anotado un RIESGO por spam inyectado en la portada y el backend la excluye de la
    publicación automática por seguridad;
  - La Cabrera, Actualidad de Buitrago y Rascafría.
- **Sin cambios:** Miraflores, Torrelaguna, Sierra Norte, las fuentes HTML y las manuales.

**Script revisado a petición del propietario:**
- **Validación previa, sin cambiar nada:** toma el Compose **real** de las etiquetas del contenedor en marcha y comprueba
  que es válido y que no faltan variables. Comprueba también que el backend recreado recibirá las mismas variables que el
  actual (compara nombres y huellas, sin imprimir valores) y que el contexto de build tiene el código nuevo.
- **Rollback a la imagen exacta anterior:** se guarda por su ID `sha256` y se comprueba después de restaurarla.
- **n8n:** comprueba `PROXIMOLAR_API_URL`, `N8N_BLOCK_ENV_ACCESS_IN_NODE`, la red, el flujo de ingesta y la credencial de
  ingesta del backend. Activa solo ese flujo por la API de n8n (con `N8N_API_KEY`), sin reiniciar n8n ni tocar IAZUM.
- **Solo declara ÉXITO, y solo entonces hace `git push`, si:**
  - ninguna ingesta falla;
  - hay al menos un evento publicado en los próximos 30 días;
  - no hay duplicados;
  - la API y la web responden 200;
  - n8n queda listo.
- **Se puede repetir:** en una segunda ejecución reutiliza su propio override.
- **Compose real con `image` y sin `build`** (`/srv/docker/proximolar/compose.yml`): el primer intento falló en el paso 0
  con `KeyError: build`. Ahora el script construye `<repositorio>:<commit>-<fecha>` desde `backend/` del workspace con
  `docker build`. La despliega con un override del Compose real que solo cambia `image` y añade las tres variables de la
  publicación. Antes de desplegar comprueba que el override deja intactos el resto de variables, las redes, los volúmenes
  y los puertos. Después hace `up --no-build --pull never` y verifica que el contenedor corre el ID de la imagen nueva.
  El rollback restaura el ID exacto de la imagen anterior.

- **Revisión integral (2026-12-12).** El script tomaba `postgres:17-alpine` como imagen del backend: ahora lee solo
  `services.backend.image`. Además:
  - repara las etiquetas de postgres y caddy que no apunten a la imagen que corre su contenedor, e invalida los
    `rollback.sh` que retiquetaban otra imagen;
  - al repetir, parte del estado del primer intento sin éxito (imagen original, fuentes, inicio y flujos de n8n), y
    `backups/ultimo-exito` marca el último despliegue correcto;
  - compara la configuración de arranque de la imagen nueva con la original;
  - exige que no haya cambios sin commit;
  - comprueba la API contra el Caddy local, con tiempo límite;
  - cuenta como duplicados solo los eventos vigentes.
- **n8n sin `$env`, sin reinicio y sin tocar la configuración global.** Los tres flujos usan la URL interna fija
  `http://proximolar-backend:8080/api` (el `container_name`, único aunque n8n comparta red con IAZUM) y credenciales
  nativas `httpHeaderAuth`. `scripts/n8n-proximolar.js` corre con el `node` del contenedor de n8n contra su API pública
  y recibe los secretos por stdin. Solo admite flujos «ProxiMolar · …»: crea las credenciales, desactiva, actualiza y
  reactiva los flujos, y los restaura en el rollback.
- **Secretos:**
  - la clave de n8n se pide sin mostrarla y no se hereda en otros procesos;
  - la primera ingesta se hace desde n8n con el token por stdin, así que no aparece en `ps`;
  - las credenciales nuevas se revocan si falla n8n y las de despliegues anteriores se revocan con éxito;
  - se comprueba que la credencial temporal queda revocada.
- **Probado aquí sin Docker:**
  - el JS contra una API simulada de n8n, con el flujo de IAZUM intacto y los flujos ajenos rechazados;
  - la ingesta por node contra un backend simulado (reintento tras 409 y detección de ERROR);
  - el `rollback.sh` generado, con un CSV hostil;
  - las validaciones en Python.

- **Segunda verificación de los revisores.** Seguridad: corregidos sus hallazgos 1 a 7, nada bloquea. Reality Checker:
  corregidos los suyos 1 a 5, 7 a 9 y 11; el 10 (proyectos de equipo de n8n, función de pago) queda como riesgo.
  Flecos corregidos después:
  - el rollback reactiva las credenciales que revocó el ÉXITO y revoca las de todos los intentos de la serie;
  - el JS valida los nombres antes de crear credenciales y reactiva el flujo si falla el PUT;
  - si falla la configuración de n8n, primero se restauran los flujos y después se revocan las credenciales nuevas;
  - la API se comprueba contra `127.0.0.1` si Caddy publica en todas las interfaces;
  - postgres y caddy solo se retiquetan si su etiqueta apunta a una imagen de Java;
  - también cuentan como éxito los logs con «RESULTADO: ÉXITO».

  `backend/Dockerfile` sigue siendo del propietario y fuera de git: su SHA-256 queda en una etiqueta de la imagen y en el
  log.

**Pendiente:** que el propietario ejecute el script en el host. «Noticias en Explorar»: «Explorar» es el directorio de
negocios y el código no tiene sección de noticias; no se ha añadido ninguna función nueva.

## Corrección de los tests de integración (`PROMPT_CORRECCION_TESTS.md`, rama `correccion-ingesta`, 2026-12-11)

`./mvnw verify` en el homelab: 155 tests, 2 fallos en `IngestaIntegrationTest`. Tenían **una sola causa**:

- **`:72` (falta `$.duplicados`).** Al reenviar el lote, el candidato ya importado se actualiza (`actualizarPendiente` →
  `reprocesar`). Para ello leía `c.getFuente().getMunicipio()`, pero esa fuente es un proxy perezoso cargado fuera de
  transacción: lanzaba `LazyInitializationException` y la API respondía 500 sin el JSON del resultado.
- **`:198` (409 en vez de 200).** Era un efecto en cascada. Ese fallo dejaba la ejecución en `EN_CURSO`, y el siguiente
  test usaba la misma fuente menos de 10 minutos después: recibía 409, «ya hay una ejecución en curso».

Corrección en `IngestaService`:
- el reproceso usa la fuente de la ejecución, ya cargada con su municipio, y no el proxy del candidato;
- un fallo inesperado en `ejecutar` o `recibirLote` cierra la ejecución como `ERROR` y relanza la misma excepción: no se
  oculta nada y la fuente no queda bloqueada.

El contrato JSON no cambia. No se ha tocado ningún test existente; la aprobación (bloqueo `FOR UPDATE` y 409 al segundo
intento) sigue igual.

Ejecutado aquí:
- dos tests de regresión nuevos en `IngestaRegresionTest`, verificados en los dos sentidos: con el código anterior fallan
  con los síntomas reales (`LazyInitializationException`, y la ejecución en `EN_CURSO` en lugar de `ERROR`) y con la
  corrección pasan;
- 91/91 tests unitarios del backend.

**Sin ejecutar aquí** (no hay Docker): `IngestaIntegrationTest` y `./mvnw verify`. Pendiente del propietario en el host.

## Corrección de la ingesta (`PROMPT_CORRECCION_INGESTA.md`, rama `correccion-ingesta`, 2026-12-11)

Detalle, causa raíz, antes/después, fuentes, evaluación de Gemini y pasos de producción: `docs/INGESTA_CALIDAD.md`.

- **Causa raíz.** Varias causas a la vez:
  - el RSS solo leía `title`, `link` y una `description` recortada, y la fecha del texto nunca pasaba a `fecha_inicio`;
  - los intervalos entre meses no se reconocían (el sorteo del 5/12 al 5/1 salía como pasado);
  - no había filtro de noticias antiguas ni deduplicación por contenido;
  - un NPE descartaba los JSON-LD `Event` que no traían `offers`.
- **Cambios.**
  - `ExtractorTexto`, determinista: fechas, intervalos, horas, lugar y recurrencia, con evidencia y sin deducir años sin base.
  - RSS con `content:encoded`.
  - Página original del artículo: host de la propia fuente, robots.txt, 8 páginas y 45 s como máximo.
  - Estado «en curso».
  - Descarte de noticias de más de 60 días sin fechas.
  - Deduplicación por URL canónica y por equivalencia, sin fusionar ediciones distintas.
  - Actualización de los pendientes ya importados.
  - Reproceso idempotente desde el panel.
  - Los datos leídos del texto se marcan `+TEXTO` / `+LUGAR` y nunca se publican solos.
  - Sin migraciones: el esquema sigue en V18.
- **Tests ejecutados de verdad:**
  - backend: 89/89 unitarios, de ellos 25 nuevos en `IngestaRegresionTest`; los de integración compilan;
  - revisión de seguridad (Application Security Engineer): 2 medios y 2 bajos, corregidos con tests;
  - Reality Checker: «necesita trabajo» por 13 defectos (año deducido, plazos, días sueltos, falsos positivos,
    equivalencias); 1–8 y 10–13 corregidos con tests. El 9 queda atenuado: robots.txt en caché por host y margen de 20 s,
    con el peor caso documentado. Dos falsos positivos más detectados con los feeds reales y corregidos («mano»/«n.º»,
    «representación»/«presentación»);
  - segunda verificación del Reality Checker: los 13 hallazgos corregidos y ningún defecto grave nuevo. Su veredicto para
    producción sigue siendo «necesita trabajo» hasta que pase `./mvnw verify` con Docker. La fecha «Publicado el…» del
    cuerpo de la página también se ignora;
  - frontend: `npm run lint` y `npm run typecheck`;
  - medición con 83 elementos reales de 9 feeds y 10 artículos (11/12/2026): los candidatos con fecha pasan de 0 a 21 solo
    con el feed, y la página original da fecha en 7 de 10 artículos.
- **No ejecutado:**
  - `./mvnw verify` con Docker, que incluye `IngestaIntegrationTest`;
  - prueba contra el backend o n8n reales;
  - `npm run build` (solo cambian textos de tres ficheros del panel; lint y typecheck en verde).
- **Pendiente del propietario:**
  - desplegar siguiendo `docs/INGESTA_CALIDAD.md` § «Actualizar producción»;
  - dar de alta el feed de la agenda de Buitrago si lo aprueba;
  - decidir sobre Gemini u OCR para los carteles en imagen (Rascafría).

## Fase final: estabilización (`PROMPT_FASE_FINAL.md`, rama `fase-4-administracion-agenda`, 2026-12-10)

Punto de partida validado por el propietario en la vista previa del homelab: PostgreSQL 17 con V12–V17, arranque y validación
Hibernate, panel, 35 fuentes, credenciales con ámbitos, n8n (3 flujos) y una ingesta real de 11 fuentes (84 candidatos, sin
errores ni publicación automática). Se conserva la corrección 5905952 y `allowedDevOrigins` (ahora `ORIGENES_DESARROLLO`).

| Área | Resultado | Commit |
|---|---|---|
| Formularios del panel | `FormularioAdmin` con `useActionState` + `action`: sin hidratar envía POST a la acción, nunca GET; confirmaciones deshabilitadas hasta hidratar; sin doble envío con JavaScript (sin JavaScript lo frenan el bloqueo `FOR UPDATE` y el 409 del backend). Sesión caducada dentro de una acción → acceso (antes, error genérico). Texto de bloqueo del acceso corregido (M3). Test de regresión `npm test` | 1d3402f |
| n8n (plantillas del repositorio) | Fallos visibles, resúmenes con «candidatos sin revisar», cancelados fuera del recuento; guía `docs/N8N_PRODUCCION.md` | f9afcb3 |
| Analítica y GA4 | Consentimiento con caducidad de 24 meses, tráfico de la instancia del panel como prueba, terminología honesta, CSV e impresión | a7608bd |
| SEO | Guías municipales sin El Molar fijo (P1, P2, P3, P6, P10), sitemap de agenda, JSON-LD sin precios supuestos, robots `/api/` | 51296fb |
| Ingesta | **V18 aditiva**: clasificación determinista de candidatos (próximo, pasado, aviso administrativo, noticia, fuera del área, revisión manual), pubDate como evidencia y nunca como fecha del evento, incoherencias geográficas sin municipio asignado; filtros, búsqueda y operaciones masivas de fuentes y candidatos (aprobación masiva solo a borrador); origen legible de ejecuciones | b1e4a3c, 4e4bd74, 2b8444a |
| Fuentes | Clasificación de las 35 en `docs/FUENTES_EVENTOS.md` y `datos/clasificacion-fuentes-2026-12.json` (9 listas, 4 mejor extracción, 4 condiciones de uso, 4 seguridad, 10 manuales, 4 improductivas). No se activa nada | 2b8444a |
| Release | Test de migración y `probar-rollback.sh` ampliados a V18 | cf42ca5 |
| Seguridad | Bloqueo `FOR UPDATE` en revisiones de candidatos, limitador con memoria acotada (B3), I4; F2 (IP desde X-Forwarded-For) corregido; F1 (token en logs de Caddy) e I6 pendientes del Caddyfile del propietario | c1c7f17, 1815de2 |
| Panel | Diseño compacto y adaptable (tablas → tarjetas en móvil), sin desbordamiento horizontal, fichas de fuente con historial, selección masiva con confirmación, candidatos filtrables con sugerencias separadas de los datos extraídos, `error.tsx` propio | 5601194, b9a01bc |
| Documentación | `docs/CHECKLIST_PRODUCCION.md` (secuencia de despliegue y vuelta atrás), `DESPLIEGUE.md`, `SEGURIDAD.md`, `ANALITICA.md`, `SEO*.md`, `MANUAL_ADMINISTRACION.md`, `API_ADMIN_INGESTA.md` | varios |

Revisión final independiente (Reality Checker): sin defectos críticos; veredicto «necesita trabajo» por 6 defectos menores,
corregidos después: la aprobación masiva rechaza candidatos sin clasificar (anteriores a V18), el municipio sugerido ya no se
preselecciona, el texto sobre sugerencias admite que la masiva usa la categoría sugerida, cabeceras de IP del panel documentadas
(`X-Forwarded-For` sin `trusted_proxies`), limitación de la lista «fuera del área» documentada y «sin doble envío» precisado.

Ejecutado de verdad en este entorno (sin Docker):
- Backend: 64/64 tests unitarios (`-Dtest=!*IntegrationTest`), incluidos `ClasificacionCandidatosTest` 10/10 y
  `LimiteSolicitudesFilterTest` 8/8; `test-compile` de todos los tests de integración.
- Frontend: `npm run lint`, `npm run typecheck`, `npm test` (5/5) y `npm run build` tras el último cambio.
- Validación visual del panel con Chromium sin interfaz, `next start` y una API simulada con datos ficticios: 18 rutas a 1440 y
  390 px sin desbordamiento horizontal ni errores de consola; envío POST sin JavaScript comprobado.

**No ejecutado (pendiente del propietario):** `./mvnw verify` (V18 y todas las consultas nuevas no se han ejecutado nunca contra
PostgreSQL; casos nuevos de `IngestaIntegrationTest`, `AnaliticaIntegrationTest` y `MigracionActualizacionIntegrationTest`),
`scripts/probar-rollback.sh`, prueba del panel contra el backend real, flujos n8n modificados, GA4 real, informes de analítica
y fichas `[id]` del panel con datos, cambios de Caddy. Pasos exactos: `docs/CHECKLIST_PRODUCCION.md`.

## Fase 4 (rama `fase-4-administracion-agenda`) — estado para retomar

Encargo: `PROMPT_FASE_4.md`. Hitos A–F. Entorno: JDK 21 y Maven en el scratchpad; **sin Docker ni PostgreSQL** (el arranque de un PostgreSQL local fue denegado por el control de permisos): los tests de integración (Testcontainers) se ejecutan en el host.

| Hito | Estado |
|---|---|
| A. Autenticación y base del panel | Completado (commit «feat(admin): autenticación…») |
| B. Negocios, imágenes, municipios, categorías, moderación | Completado (commit «feat(admin): gestión del catálogo…»). V13 + V14. Tests unitarios ejecutados; `GestionCatalogoIntegrationTest` y la ampliación del test de migración (V11 → última) **pendientes de ejecutar en el host con Docker** |
| C. Agenda | Completado (commit «feat(agenda)…»). V15 (17 categorías, 0 eventos). Unitarios ejecutados; `AgendaIntegrationTest` pendiente en el host. El enlace desde la guía municipal se añadió en el hito D |
| D. Fuentes, ingesta y n8n | Completado (commit «feat(ingesta)…»). V16: 35 fuentes registradas, **ninguna con ingesta ni publicación automática habilitadas**. Extractores iCal / WordPress Tribe / RSS / JSON-LD, cliente HTTP anti-SSRF con lista cerrada de hosts y robots.txt, candidatos con huella, `/api/ingesta/**` por ámbitos, bandeja en `/admin/ingesta`, propuesta pública en `/agenda/enviar`, 3 flujos n8n (`n8n/`, `active: false`, no probados en una instancia real). `IngestaUnitariaTest` 10/10 ejecutado; `IngestaIntegrationTest` y las aserciones V16 del test de migración, pendientes en el host |
| E. Analítica, ranking, promociones, SEO | Completado (commit «feat(analitica)…»). V17: `metrica_diaria` (contadores diarios sin IP, agente, ruta ni texto buscado; `UNIQUE NULLS NOT DISTINCT`; tráfico de prueba separado, `ANALITICA_PRODUCCION=false` por defecto) y `campana_promocion` (EDITORIAL / PROMOCION / PATROCINADO, sin importes). Medición por `sendBeacon` a `/api/metrica` (Next) → `/api/analitica/eventos`, respeta GPC/DNT y exclusión manual en /privacidad. Ranking con decaimiento (vida media 7 días, ventana 14) y alternativa editorial con menos de 30 señales; lo promocionado se excluye de lo «más visto». Paneles `/admin/analitica` y `/admin/campanas`. `RankingYAnaliticaTest` 4/4 ejecutado; `AnaliticaIntegrationTest` pendiente en el host. SEO: pie con enlaces a landings indexables; resto de puntos de `docs/SEO_REGIONAL.md` (P1, P3, P6, P7, P9–P11) documentados como pendientes |
| F. Revisión de seguridad independiente y documentación | Completado (commit «fix(seguridad)…/docs»). Revisión del agente Application Security Engineer: 1 crítica (C1, salto de autenticación con rutas codificadas), 3 medias, 7 bajas y 6 informativas. Corregidas C1, M1, M2, B1, B4, B5, B6, B7 y parte de I3/B3, con tests de regresión; M3 y el resto, documentados en `docs/SEGURIDAD.md`. Documentación completa en `docs/`. `scripts/probar-rollback.sh` ampliado a V12–V17 (no ejecutado). |

| G. Seguimiento: analítica, GA4 y M3 (`PROMPT_FASE_4_ANALITICA.md`) | Completado en el código (commit «feat(analitica): informes por negocio, GA4 con consentimiento y corrección de M3»). Sin migraciones nuevas. Informe individual `/admin/analitica/comercios/{id}` (fechas, comparación con periodo anterior o año anterior, vistas, llamar, WhatsApp, cómo llegar, web, compartir, impresiones promocionadas, canales, evolución, CSV sin fórmulas e impresión). GA4 `G-LW58894E52` solo con consentimiento expreso, solo en producción de Vercel y en `proximolar.es`, nunca en `/admin`, URL y referrer saneados, retirada en `/privacidad#cookies`. M3 corregido (bloqueo por cuenta y origen, sin bloqueo de la cuenta entera). Search Console: solo evaluación (`docs/SEARCH_CONSOLE_Y_GA4.md`), sin credenciales. Revisión del agente Application Security Engineer: N1, N2, N4 y N5 corregidos; I1 pendiente. Revisión final del Reality Checker: sus defectos, corregidos en un segundo commit |

Decisiones clave (revisión de arquitectura del agente Plan):
- Solo `spring-security-crypto` (BCrypt) y filtro propio `AutorizacionApiFilter`. Sin el starter de Spring Security.
- El panel `/admin` vive en el mismo Next.js, pero solo se habilita con `ADMIN_HABILITADO=true` en una instancia privada del homelab. En Vercel responde 404. Cookie `__Host-` httpOnly SameSite=Strict, y el token va al backend como Bearer.
- Imágenes: se procesan con `sharp` en el servidor Next del panel (WebP, sin EXIF). El backend solo acepta WebP y vuelve a validarlo. Las subidas pendientes van en una tabla aparte hasta su aprobación.
- Hito B: borrado lógico (papelera, fuerza `activo=false` por CHECK); borrado definitivo solo sin fuentes o demo y confirmando el slug. Cambios de slug y fusiones generan `redireccion_comercio` (la ficha pública responde 308). «Verificado» exige fecha y fuente; publicar un negocio real exige fuente. Fotos: `imagen_subida` (pendiente → aprobada/rechazada), ficheros en `MEDIA_DIR` (volumen persistente fuera del contenedor), servidos en `GET /media/{32hex}-{640|1280}.webp` solo si están aprobadas. V14 añade 12 municipios del norte **inactivos**.
- Hito D: la ingesta crea **candidatos**, nunca eventos publicados. Aprobar un candidato crea un BORRADOR. La publicación automática exige a la vez `INGESTA_PUBLICACION_AUTOMATICA=true` (por defecto `false`), la marca de la fuente, fuente verificada con confianza ALTA y candidato completo con calidad ≥ 80. Riesgo residual documentado: *DNS rebinding* entre la validación y la conexión. El `Caddyfile` preexistente **no bloquea** `/api/ingesta`: está protegido por token, pero conviene `respond /api/ingesta* 404` en el host público (no se ha modificado). Política de privacidad: versión 2026-12-10 (añade las propuestas de eventos).
- Alta de administradores por CLI (`--crear-administrador=usuario`): contraseña aleatoria que se muestra una vez y que hay que cambiar.

Última actualización: 2026-12-10 · Rama: `fase-4-administracion-agenda` · **Fase 4 completada en el código (hitos A–F, commits locales sin push). Pendiente del propietario: `./mvnw verify` y `scripts/probar-rollback.sh` con Docker, revisión y despliegue (`docs/DESPLIEGUE.md`).**

## Contexto verificado

- Frontend Next.js 16 en Vercel (proximolar.es). Backend Spring Boot + PostgreSQL detrás de Caddy (api.proximolar.es).
- Este workspace no es producción: no tiene Docker ni base de datos. Se intentó levantar un PostgreSQL embebido para validar migraciones, pero **el control de permisos lo denegó**, y no se ha sorteado. No se ha desplegado nada ni se ha tocado ningún servicio, ni producción, ni el homelab.
- Los ficheros no versionados preexistentes (`Caddyfile`, `compose.yml`, `backend/Dockerfile`, el borrado de `frontend/.env.example`, `PROMPT_*.md`) **no se han modificado ni versionado**.

## Commits locales (sin push)

| Commit | Contenido |
|---|---|
| a53261b | Lockfile sincronizado (`npm ci` funciona) |
| 92231f6 | V5 recuperada (idéntica a producción) + V6 horario BM + test |
| cc2608b | SEO y UX de fichas, codificación corregida |
| 7dd5fba | Auditoría, imágenes y estrategia (fase 1) |
| 2d2614d | Límite de solicitudes (por visitante, origen y global) |
| bdabf31 | V7 procedencia de imágenes, V8 +69 negocios, V9 primera foto y candidatas, generador de importación |
| 9649ef3 | Frontend: fotos con atribución, 12 ilustraciones, landings nuevas, redirección canónica, analítica preparada |
| 76ccf7f | Documentación de fase 2 y enlaces útiles en la guía |
| 6199618 | Fase 3, API: horarios y fecha de alta en el resumen, búsqueda por categoría, V8 regenerada, V10 (nota de horario, fecha de captura, revisión de datos) y V11 (16 horarios oficiales) |
| d0254af | Fase 3, UI: rediseño, «Abierto ahora», tarjetas, ficha y formularios por motivo |
| f3824c1 | Fase 3, fotos: generador de migraciones de imágenes y lista de control |
| 00ca64b | Fase 3, release: test de actualización V5 → V11, `scripts/probar-rollback.sh` y OPERACIONES |
| (este) | Progreso de la fase 3 |

## Fase 2: tareas completadas

1. **Directorio ampliado de 12 a 81 negocios reales** (`datos/comercios-el-molar-2026-12.json` → V8).
   - Origen: los 238 registros del directorio municipal. Se excluyen personas físicas, servicios públicos, código postal ajeno, entidades cerradas o dudosas, juego y asociaciones.
   - Cada negocio exige una segunda fuente independiente: web oficial activa que menciona El Molar, nodo OSM coincidente o reseña fechada en 2026.
   - 58 de los 69 nuevos tienen `verificado=true` (web oficial u OSM). Los otros 11 quedan con `false`.
   - No se ha inventado ningún dato. Las descripciones son neutras y se basan en la actividad declarada.
2. **Importación validada e idempotente:** `scripts/generar-migracion-comercios.mjs`. Valida slugs, categorías, teléfonos, URL, fuentes y horarios, y no sobrescribe migraciones existentes.
3. **Procedencia de imágenes (V7):** columnas de licencia, autor, permiso, checksum y si la foto muestra el local; tabla interna `candidato_imagen`; restricción que impide fotos sin procedencia.
4. **Primera foto real con licencia:** Mesón Elcano, Commons, CC BY 3.0 ES, de archivo (2002), con atribución visible. Foto CC0 de la Plaza Mayor en la guía. 58 candidatas registradas sin publicar.
5. **12 ilustraciones de categoría** e iconos para Alojamiento y Mascotas. Landings `/el-molar/alojamiento` y `/el-molar/mascotas`, que se activan con 2 o más negocios.
6. **Límite de solicitudes** con cabeceras de proxy seguras: `X-Cliente-IP` solo se acepta con token, y X-Forwarded-For solo desde proxies privados. 4 tests unitarios.
7. **Canonical:** `/comercios/[slug]` redirige con 308 a `/{municipio}/comercios/{slug}`. El listado `/comercios` con filtros ya era `noindex`.
8. **Cloudflare Web Analytics** preparado y desactivado sin token. CSP y aviso de privacidad condicionados al token.
9. **Ficha:** servicios, coordenadas en JSON-LD, crédito de OpenStreetMap (ODbL) y solo fotos reales en `image`.
10. **Guía de El Molar:** enlaces útiles oficiales (farmacias de guardia del COFM, agenda municipal).
11. **Checksums Flyway V1–V9** calculados con la clase de Flyway 11.7.2, procedimiento de verificación, estrategia de recuperación y comandos de test: `docs/OPERACIONES.md`.

## Fase 3: tareas completadas

1. **Diseño.** Nuevo sistema visual:
   - cabecera fija con menú móvil sin JavaScript y pie en cuatro columnas;
   - portada con datos reales (buscador, accesos, abiertos ahora, categorías con recuento, novedades, «Útil para vecinos», panel para negocios);
   - tarjetas con monograma y tono por negocio, «Ilustración» visible y botón de llamada;
   - chips de categoría en el directorio;
   - ficha con atribución bajo la foto, aviso de foto histórica y acciones fijas en móvil;
   - formularios con pasos.
   Se eliminaron unas 240 reglas CSS muertas.
2. **Horarios.** Hay 22 negocios con horario verificado (6 anteriores + 16 de webs oficiales, en V11) y cada fuente queda registrada. Reglas:
   - los días no publicados se dejan sin dato;
   - las notas estacionales van en `nota_horario`;
   - el cierre a medianoche se guarda como 23:59 y se muestra como 24:00.
   Se descartaron 7 negocios por fuentes contradictorias o ambiguas: Farmacia El Molar, Tecventana, El Patio de los Olivos, Bodega El Matador, Residencia Canina Jasmi, Taxis Norte y Pizzería Toscana.
3. **«Abierto ahora».** El cálculo usa la hora de Madrid y nunca marca abierto ni cerrado un negocio sin horario.
   - Página `/el-molar/abierto-ahora` con «abiertos ahora», «abren más tarde hoy» y el recuento explícito de los que no tienen horario. Es indexable con al menos 10 horarios y está en el sitemap.
   - Bloque en la portada.
4. **Fotos.**
   - Formulario de fotos: enlace https, autoría, confirmación de derechos y de ausencia de personas identificables, con los datos de la ficha prellenados.
   - `scripts/generar-migracion-imagenes.mjs`.
   - Lista de control en `docs/FOTOS_CHECKLIST.md` y `datos/fotos-checklist.csv`.
   - Foto de 2002 marcada como histórica.
   - Revisión de Commons: solo aparece la Floristería Seby (CC0, 2021), que no está en el directorio ni tiene una fuente actual, así que no se añade.
5. **Calidad de datos.**
   - 7 teléfonos o direcciones corregidos con webs oficiales. Molar Gym tenía el teléfono de PVC El Molar.
   - Mesón Elcano sigue activo (reseñas de mayo a julio de 2026; la sospecha de cierre venía de un comentario sobre otro local).
   - Taller Miguel y Talleres Romero comparten teléfono y dirección: Taller Miguel pasa a no verificado, sin renombrarlo ni borrarlo.
   - Se confirmó con reseñas recientes la actividad de 8 locales de restauración, que siguen sin verificar por ser fuentes de terceros.
   - No se ha borrado ningún negocio.
6. **Valor recurrente.**
   - Abierto ahora y la búsqueda por categoría o subcategoría.
   - Compartir por WhatsApp desde la barra móvil.
   - Agenda municipal y farmacias de guardia (COFM).
   - Motivos de solicitud «horario» y «menú u oferta»: no se publica nada automáticamente y no hay contenido inventado.
7. **Release.**
   - `MigracionActualizacionIntegrationTest`: V5 → V11 con datos previos e idempotencia.
   - `scripts/probar-rollback.sh`.
   - Checksums V1–V11 en OPERACIONES.
   - **Aviso:** V8 se regeneró y su checksum cambió de 1601059057 a -784014882. Es aceptable solo porque V8 no está aplicada en ningún entorno.

## Resultados de pruebas

- `npm ci`, `npm run lint`, `npm run typecheck`, `npm run build`: OK.
- Backend: `package -DskipTests` compila; `LimiteSolicitudesFilterTest`: 4/4 OK (JDK 21 temporal en el scratchpad).
- Generador: el lote real valida (69). Un lote erróneo de prueba se rechaza con 6 errores y sale con código 1.
- **No ejecutado:** `./mvnw verify` (necesita Docker). V7, V8 y V9 y los tests de integración **no se han ejecutado contra PostgreSQL**. Es obligatorio antes de desplegar.

Fase 3 (10/12/2026):
- Frontend: `npm run lint`, `npm run typecheck`, `npm run build` y `npm ci` en una copia limpia: OK.
- Backend: `test` (compila también los tests de integración nuevos) y `LimiteSolicitudesFilterTest`: 4/4 OK. `package`: OK.
- Generadores:
  - V8 y V11 se regeneran idénticas;
  - se rechazan solapes, 24:00 y franjas invertidas;
  - el generador de imágenes se probó con una imagen sintética: elimina EXIF, no sobrescribe y rechaza permisos `PENDIENTE` o sin autor.
- Validación visual con Chromium sin interfaz, aislado en el scratchpad, contra `next start` en 127.0.0.1 y una API simulada (solo GET, con datos de la API pública y del repositorio): 8 rutas, en escritorio (1440 px) y móvil (390 px). Sin errores de consola ni desbordamiento horizontal.
  - Defectos corregidos: rejilla con una columna vacía, avisos partidos en columnas y campos del formulario sin prellenar.
- **No ejecutado, pendiente en el host:**
  - `./mvnw verify`, que incluye `MigracionActualizacionIntegrationTest`;
  - `scripts/probar-rollback.sh`.

Fase 4 (10/12/2026), ejecutado de verdad en este entorno (sin Docker):
- Backend, tests unitarios: `AutorizacionApiFilterTest` 6/6, `LimiteSolicitudesFilterTest` 5/5, `RutaCanonicaFilterTest` 3/3,
  `AutenticacionServiceTest` 7/7, `CalendarioEventosTest` 4/4, `IngestaUnitariaTest` 11/11, `RankingYAnaliticaTest` 5/5,
  `ValidacionesCatalogoTest` 7/7 (48 en total, 0 fallos). `test-compile` compila también todos los tests de integración.
- Frontend: `npm run lint` (0 problemas), `npm run typecheck`, `npm run build`: OK.
- Comprobaciones con Node: salida de `sharp` (VP8, sin EXIF, orientación) y funciones de `lib/agenda.ts` (.ics plegado por octetos,
  escape, fin tras medianoche) con datos ficticios.
- Seguimiento G (10/12/2026), ejecutado: `AutenticacionServiceTest` 9/9, `RankingYAnaliticaTest` 6/6, `LimiteSolicitudesFilterTest` 6/6;
  `test-compile` (incluye el nuevo caso de `AnaliticaIntegrationTest`); `npm run lint` y `npm run typecheck` tras el último cambio;
  `npm run build` una vez con `NEXT_PUBLIC_GA_MEASUREMENT_ID` y `VERCEL_ENV=production` (antes de las correcciones N4/N5, que
  solo tocaron dos componentes cliente y una función, validadas con lint, typecheck y Node); `next start` local: CSP con los
  orígenes de Google, ningún script de Google en el HTML antes del consentimiento, ruta CSV del panel con 404 sin
  `ADMIN_HABILITADO`; 19 comprobaciones con Node de URL/referrer saneados, CSV y variaciones (datos ficticios).
  **No ejecutado:** el nuevo caso `informeDeUnNegocioConComparacionYSinDatosInventados` (Docker), prueba en navegador del aviso
  de cookies y de la impresión, y cualquier envío real a GA4 (requiere el despliegue de producción).
- **No ejecutado (requiere Docker en el host):** `AdministracionIntegrationTest`, `GestionCatalogoIntegrationTest`,
  `AgendaIntegrationTest`, `IngestaIntegrationTest`, `AnaliticaIntegrationTest`, `MigracionActualizacionIntegrationTest`
  (V11 → V17), las suites de integración anteriores y `scripts/probar-rollback.sh`. Las migraciones V12–V17 **no se han aplicado
  nunca contra PostgreSQL**. Tampoco se han tomado capturas con navegador en esta fase ni se han probado los flujos de n8n.

## Problemas conocidos y avisos

- Mesón Elcano: activo según reseñas de 2026 (fuente añadida en V10). Falta una foto actual.
- «Taller Miguel» comparte teléfono y dirección con «Talleres Romero». En V10 pasa a no verificado, pendiente de confirmar por teléfono o en persona.
- La portada de elmolar.org contiene spam (casino), y dedaloasesoria.com aloja ahora contenido de apuestas (excluido).
- El directorio municipal está desactualizado (aún lista Bankia). Por eso se exige una segunda fuente.
- El plan Hobby de Vercel no admite uso comercial: hay que tenerlo en cuenta antes de monetizar.

## Cobertura de imágenes

81 negocios: 1 foto real con licencia (histórica, de 2002), 80 con ilustración marcada, 58 candidatas pendientes de permiso y 23 sin fuente. Detalle en `docs/IMAGENES.md` y `docs/FOTOS_CHECKLIST.md`.

## Próximas acciones recomendadas

Fase 4: seguir `docs/DESPLIEGUE.md` (verify, rollback, copia, variables, Caddy, primer administrador). Antes de definir
`NEXT_PUBLIC_GA_MEASUREMENT_ID` en Vercel (solo Production), configurar la propiedad GA4 según `docs/SEARCH_CONSOLE_Y_GA4.md` §B.
Search Console API: decidir si se autoriza (pasos en §A.7). Pendientes de código: B3, I1, I2, I4, I5 (`docs/SEGURIDAD.md`); SEO P1, P3 (municipios fijados a El Molar), P6, P7, P9–P11
(`docs/SEO_REGIONAL.md`); probar los flujos de n8n en una instancia real.

Fases anteriores:

1. En tu host:
   - `cd backend && ./mvnw verify`;
   - `scripts/probar-rollback.sh`;
   - comparar `flyway_schema_history` de producción con la tabla de `docs/OPERACIONES.md`;
   - ensayar V6–V11 sobre una copia (`pg_dump`).
2. Definir `SOLICITUDES_TOKEN_FRONTEND`. Desplegar primero el backend y después el frontend; el frontend tolera la API antigua (`horarios ?? []`).
3. Fotos de prioridad 1 (BM, El Puntito, Aerenisa, Café Plaza y una actual de Mesón Elcano) con el enlace de `datos/fotos-checklist.csv`.
4. Pedir horarios a los 59 negocios sin horario (motivo «horario»). Confirmar Taller Miguel y Talleres Romero.
5. Enviar el sitemap en GSC.

### Agenda pública vacía tras el despliegue (2026-12-12)

- **Causa raíz.** La agenda pública solo muestra eventos de municipios activos (`EventoRepository.buscarPublicados`:
  `m.activo = true`). V14 crea inactivos los municipios de la expansión, y la ingesta publicó en San Agustín, Venturada,
  Lozoyuela, Bustarviejo y Buitrago, así que la API devolvía `total 0`.
- **Descartado:**
  - el frontend (`force-dynamic`, `fetch` con `no-store`);
  - la caché de Vercel (`MISS`, `private, no-store`);
  - la generación estática;
  - la ingesta y la base de datos.
- **Arreglo.** `scripts/activar-municipios-agenda.sh` hace lo mismo que activarlos desde el panel: activa solo los
  municipios con eventos publicados vigentes o con una fuente con publicación automática.
  - Guarda un rollback.
  - Verifica la API interna y la pública.
  - Comprueba que `/agenda` enlaza cada evento.
  - Lo que publique n8n después aparece solo, sin reconstruir el frontend.

### Cobertura de fuentes (2026-12-12, sin cambios en producción)

Diagnóstico completo, eventos reales de los próximos 30 días y propuestas en `docs/COBERTURA_AGENDA_2026-12.md`.
Resumen de causas:
- agendas oficiales vacías o abandonadas;
- titulares que «no parecen actividad» aunque el texto esté completo;
- la agenda iCagenda de Buitrago no se lee;
- carteles sin texto;
- dominios con spam (El Molar, Miraflores) que siguen sin publicación automática.

Fuente nueva encontrada: el RSS «Actividades y Eventos» de La Cabrera.

### Ampliación de la agenda (2026-12-12): cambios 2 a 5, La Cabrera y 15 eventos verificados

Autorizado por el propietario. Detalle de las causas en `docs/COBERTURA_AGENDA_2026-12.md`.

- **Clasificación y extracción (backend):**
  - un lugar que solo nombra el municipio («Miraflores de la Sierra (Madrid)») no cuenta como lugar concreto;
  - fichas de agenda iCagenda (Buitrago): fecha y hora del evento, no el horario de atención;
  - se reconoce la actividad descrita en el cuerpo del texto cuando el titular no la nombra: hace falta una sola fecha
    continua, hora, lugar con nombre propio y una palabra de actividad. La publicación automática conserva todas sus
    condiciones;
  - un anuncio sin actividad en el titular que coincide en municipio y día con otro candidato vigente queda en revisión,
    para evitar duplicados («Pueblos con Vida en Navidad» frente a MerCabrera);
  - lugar como sujeto de la frase («la Plaza de Cotos de Monterrey se llenará…»).
- **Categorías:** prioridad explícita (cine, exposiciones, patrimonio, música… y «fiestas» al final), vocabulario
  ampliado y, si el titular no decide, la primera categoría que aparece en el texto. La publicación automática usa la
  categoría sugerida. La reclasificación del panel recategoriza también los eventos automáticos que quedaron en «Otros»
  y no editó nadie.
- **Fuentes:**
  - V19 registra el RSS «Actividades y Eventos» de La Cabrera, verificado y con confianza ALTA, deshabilitado por defecto;
  - el despliegue le habilita la ingesta y la publicación automática;
  - El Molar y Miraflores (dominios con spam) siguen con revisión manual;
  - no se desactiva ninguna fuente por estar vacía.
- **Eventos verificados:**
  - `datos/eventos-verificados-2026-12.json` recoge 15 eventos de Rascafría, Miraflores, Buitrago, Lozoyuela, Venturada,
    La Cabrera y El Molar, comprobados uno a uno en su fuente oficial (página o cartel oficial);
  - sin hora de fin cuando no consta;
  - la cabalgata de La Cabrera sale a las 18:00 desde la plaza del Ayuntamiento (a las 15:00 es la visita a las
    residencias).
- **Despliegue:** `bash scripts/desplegar-produccion.sh --actualizar` reutiliza el procedimiento que ya funcionó:
  - validación, copia (`pg_dump`), rollback y una imagen nueva del backend;
  - Flyway aplica V19;
  - fuentes e ingesta con credencial temporal;
  - nuevo paso 5b de revisión editorial con un administrador temporal sin contraseña y una sesión de 30 minutos
    (revocada y desactivado al terminar). Reclasifica y, para cada evento verificado, completa el ya publicado por la
    ingesta, aprueba el candidato pendiente del mismo enlace o crea el borrador, y lo publica. Omite los editados por
    personas y no duplica: compara el mismo municipio, fechas solapadas y el mismo enlace o un título equivalente;
  - activa los municipios con eventos vigentes;
  - valida la agenda pública real: enlaces en `/agenda`, categorías distintas de «Otros» y ningún municipio oculto;
  - en este modo n8n no se toca: no pide clave, no cambia flujos y no cambia credenciales. El rollback restaura el
    override anterior del Compose y archiva lo publicado por la revisión editorial.
- **Pruebas:** tests unitarios de clasificación, ingesta y extracción en verde. Las de integración necesitan Docker y
  se ajustó la de migraciones a 36 fuentes. El script editorial se probó contra una API simulada en todos sus casos
  (crear, aprobar, completar, omitir y aprobación fallida).

## Expansión a toda la Sierra Norte (2026-12-12)

- **Inventario.** Los 34 municipios de la Sierra Norte que faltaban, más 5 vecinos con agenda propia: Guadalix de la
  Sierra, Soto del Real, Manzanares El Real, Talamanca de Jarama y Valdetorres de Jarama.
  - Web oficial y coordenadas de Wikidata enlazadas desde la Wikipedia en español, más un sondeo de solo lectura de
    cada web (robots.txt, RSS, API de The Events Calendar, iCal). Datos en `datos/expansion-sierra-norte/`.
  - V20 los crea **inactivos**, de forma idempotente. Sin web: Piñuécar-Gandullas (el dominio no resuelve) y Prádena
    del Rincón (no responde).
- **Fuentes.** V20 registra 39 fuentes verificadas, con la ingesta desactivada por defecto
  (`fuentes-nuevas.json`, con su evidencia). El paso 4 del despliegue habilita:
  - la ingesta de 28 (DIARIA, SEMANAL o MENSUAL según la actividad del feed);
  - la publicación automática de 17 feeds municipales con actividades propias (agendas de Soto del Real, Manzanares El
    Real y Pinilla del Valle; RSS de Cabanillas, Canencia, Madarcos, Redueña, Gargantilla, El Berrueco, Lozoya,
    El Atazar…).
  - Las otras 11 quedan como referencia MANUAL: sin feed, feed antiguo o vetado por robots.txt.
- **Comprobación de la política automática.** Se ejecutó la ingesta real del backend sobre los feeds en vivo con
  repositorios simulados (prueba temporal, no versionada). Unos 50 eventos se publicarían solos.
  - La agenda de Manzanares El Real sirve JSON con marca BOM: `ExtractorEventos` ahora la admite.
  - Se clasifican como trámite servicios itinerantes como DNI y pasaporte, oficina móvil u Ofibús, el consejo vecinal
    y las suertes de leña.
- **Ámbito.** Los municipios nuevos salen de la lista «fuera del ámbito» del clasificador. Se añaden alias de núcleos:
  Sieteiglesias, Pinilla de Buitrago, Aoslos, Gandullas, Mangirón, Cinco Villas, Serrada de la Fuente…
- **Eventos verificados.** `datos/eventos-verificados-2026-12-sierra-norte.json` recoge 74 eventos de 19 municipios
  entre el 12-12-2026 y el 11-01-2027, cada uno comprobado en su web oficial o en el cartel publicado en ella.
  - No repite lo que publica la ingesta.
  - El despliegue omite los ya terminados.
  - La cobertura por municipio está en `datos/expansion-sierra-norte/COBERTURA.md`.
- **Automatización.** La ingesta de n8n pasa a las 06:30, 12:30 y 18:30, con un tope de 90 fuentes por ejecución.
  - El backend evita duplicados por huella y por identificador externo.
  - Se aplica con `--horario-n8n`: solo el flujo de ingesta de ProxiMolar y conservando sus credenciales (modo
    `actualizar` de `scripts/n8n-proximolar.js`, probado contra un n8n simulado).
- **Imágenes.** 17 fotos nuevas de pueblos de Wikimedia Commons (CC0, CC BY o CC BY-SA, con autoría y licencia en
  `/creditos-fotos`). Las de Lozoya no eran del pueblo (eran de Buitrago) y se descartaron.
- **SEO local.**
  - Las agendas municipales con 3 o más eventos entran solas en el sitemap con el título «Qué hacer en X».
  - Las que no llegan siguen como `noindex`.
  - Nuevo bloque «Planes cerca de X», que enlaza los pueblos más cercanos con planes según las coordenadas que ya
    sirve `/api/municipios`.
- **Pruebas.**
  - Backend unitarias: 103 en verde.
  - Frontend: lint, typecheck, 17 tests y build en verde.
  - El test de integración de migraciones (requiere Docker) se ajustó a 51 municipios y 75 fuentes, y comprueba que
    V20 es idempotente.

## SEO de eventos: datos estructurados `Event` (2026-12-17)

- **Causa de las advertencias de Search Console.** `crearSchemaEvento` omitía `description` cuando no había resumen (la
  ingesta automática no copia textos de terceros y deja `resumen`/`descripcion` en null), `image` cuando no había imagen
  propia (ningún evento la tiene) y todo el `Event` cuando faltaba el lugar. `organizer`, `offers` y `performer` faltan
  porque la fuente no los indica.
- **Corrección (solo frontend, `frontend/src/lib/agenda.ts`):** `description` compuesta con los datos visibles
  (`descripcionEvento`); `image` = tarjeta generada del plan (la misma que `og:image`); `location` = municipio si no hay
  lugar; tramos explícitos de precio como `AggregateOffer`. Sin cambios en backend, base de datos ni n8n: los eventos
  futuros de la ingesta reciben lo mismo al renderizarse.
- **Cobertura sobre los 113 eventos próximos:** `Event` 98→113, `description` 56→113, `image` 0→113, `offers` 7→8,
  `organizer` 46→60 (por los 15 que antes no tenían marcado), `performer` 0→0.
- **Advertencias restantes justificadas:** `organizer` (53), `offers` (105) y `performer` (113) se omiten porque la fuente
  no los indica; no se deducen ni se inventan.
- **Incidencia detectada:** `api.proximolar.es` rechaza conexiones desde internet (puerto 443), y por eso `/agenda`,
  `/sitemap.xml` y las fichas de producción responden 500. Hay que revisarlo en el homelab (Caddy o redirección de puertos).

## Recuperación de producción y cobertura deportiva (2026-12-17)

- **Caída:** desde el contenedor, el backend interno responde (200) pero `proximolar-caddy` no está en la red y el host no
  escucha en 192.168.1.10:80/443; `iazum.es` (mismo Caddy) da 521. Caddy no volvió a arrancar tras el corte de luz. Causa
  probable: publica sus puertos en la IP concreta 192.168.1.10 y, si Docker arranca antes de que la interfaz tenga esa IP,
  el arranque falla con «cannot assign requested address» y la política `unless-stopped` no lo reintenta (los fallos de
  arranque no son salidas). Se confirma con `docker inspect` en el host. Recuperación: `docker start proximolar-caddy`.
- **SEO (ec82595):** sin cambios; se despliega con el `git push` del script del host. Revisión de Google: `AggregateOffer`
  es subtipo de `Offer` (válido; Google solo documenta `Offer`, sin error), y la ubicación solo con municipio es válida
  (`location.address` con localidad, región y país; `streetAddress` es recomendado, no obligatorio).
- **Deportes:** V21 (El Boalo inactivo + 9 fuentes deportivas), clasificador con disciplinas deportivas y alias
  Mataelpino/Cerceda, horizonte de 365 días para datos estructurados de fuentes DEPORTES, deduplicación de agregadores contra
  eventos publicados, `SportsEvent` en la categoría Deporte, 9 pruebas de Iberika Trail verificadas
  (`datos/deportes/`), paso 4 habilita GoTrail (solo candidatos) y paso 5b publica el fichero de deportes.
- **Pruebas:** unitarias del backend (Clasificación, IngestaRegresion, IngestaUnitaria: 59 en verde, JDK temporal en el
  scratchpad); frontend `agenda.test.mjs` 11/11 y typecheck en verde. Integración (Docker) ajustada a 52 municipios y 84
  fuentes, pendiente de ejecutar en el host.
