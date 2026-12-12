# Fuentes de eventos: clasificación y recomendación (2026-12-10)

**Es una recomendación documentada: no activa nada.** Cualquier cambio lo hace el administrador desde `/admin/ingesta/fuentes`
(individual o en bloque). Datos por fuente, en formato máquina: [`datos/clasificacion-fuentes-2026-12.json`](../datos/clasificacion-fuentes-2026-12.json).

## Base y límites de esta clasificación

- Se basa **solo en la evidencia ya registrada** en `datos/fuentes-eventos-2026-12.json` y en V16 (investigación del 2026-12-10).
  Para esta clasificación **no se ha consultado ninguna web**: nada de lo que sigue se ha vuelto a comprobar en línea.
- **No consta en el repositorio qué 11 fuentes habilitó el propietario** en su validación inicial (V16 las deja todas
  deshabilitadas y no hay registro de la validación). Por eso la reevaluación de abajo cubre las 13 fuentes con estrategia
  automática RSS o API (las candidatas a haberse habilitado) y el propietario debe cruzarla con su base de datos. Lo único que
  sí se puede deducir es que la API de Bustarviejo estaba habilitada, porque de ella salió la excursión a Torrejón de Ardoz.
- Que una web sea pública no significa que se pueda raspar o reutilizar su contenido. Casi todos los avisos legales constan
  como «no revisados»: **leer el aviso legal es un paso pendiente antes de habilitar cualquier fuente**, también las «listas».
- Los feeds RSS municipales son un formato pensado para la suscripción. Usar titular, enlace y resumen breve para que un
  humano lo revise, enlazando siempre al original, se considera un uso de bajo riesgo. Aun así, se revisa el aviso legal.

## Categorías

| Clasificación | Nº | Significado |
|---|---|---|
| Lista para ingesta automática | 9 | Feed o API válidos, sin riesgo de seguridad anotado. Sus candidatos siguen pasando por revisión humana |
| Requiere mejor extracción | 4 | Tiene datos útiles, pero sin formato estructurado. Hay una mejora sencilla que comprobar (no un scraper por sitio) |
| Requiere revisión de condiciones de uso | 4 | Las condiciones prohíben o no aclaran la reutilización: hace falta pedir permiso o revisarlas |
| Requiere revisión de seguridad | 4 | Spam inyectado, posible compromiso o TLS incorrecto. No se habilitan |
| Solo manual | 10 | Redes sociales, PDF, JavaScript, directorios o calendarios por temporada |
| Improductiva u obsoleta | 4 | Vacía, sin actualizar o casi sin eventos del ámbito |

## Reevaluación de las fuentes automáticas (RSS y API)

| Fuente | Recomendación |
|---|---|
| Bustarviejo, API de The Events Calendar | **Mantener o habilitar.** Es la mejor fuente estructurada. Trae excursiones fuera del municipio: el clasificador las marca «Fuera del área» y no les asigna Bustarviejo |
| Bustarviejo, RSS | Habilitar como fuente secundaria (puede repetir lo que ya da la API, sin fecha) |
| El Molar, RSS de noticias | Habilitar. Es donde se publica la agenda real de El Molar |
| San Agustín del Guadalix, RSS | Habilitar |
| Venturada, RSS | Habilitar |
| La Cabrera, RSS | Habilitar (muchos avisos: el clasificador los separa) |
| Lozoyuela, RSS | Habilitar después de localizar el aviso legal (no se vio en la portada) |
| Buitrago, RSS | Habilitar |
| Rascafría, RSS | Habilitar (la mayoría son avisos administrativos; frecuencia SEMANAL o MENSUAL) |
| El Molar, API de eventos | **No habilitar o deshabilitar.** Responde con 0 eventos y la portada tiene spam anotado |
| Miraflores de la Sierra, RSS | **No habilitar o deshabilitar.** RIESGO ALTO por spam de casinos en la portada |
| Torrelaguna, RSS | **No habilitar o deshabilitar.** Última entrada de mayo de 2025 |
| Sierra Norte (turismo comarcal), RSS | **No habilitar** hasta tener el consentimiento escrito de la Mancomunidad (su aviso legal prohíbe las obras derivadas) |

Desde esta fase, el backend **impide habilitar** una fuente sin verificar, una fuente manual o inactiva, o una con riesgo de
seguridad anotado: «RIESGO» en las restricciones, o menciones de compromiso o de un certificado TLS incorrecto. La regla es
la misma en la edición individual y en la masiva. Las fuentes que ya estaban habilitadas **no se deshabilitan solas**: hay que
hacerlo desde el panel. Para habilitar una fuente con riesgo, primero hay que resolverlo y actualizar sus restricciones.

## Municipios de atención prioritaria

| Municipio | Situación | Acción |
|---|---|---|
| El Molar | La API está vacía; la agenda real sale en el RSS de noticias | RSS: sí. API: no |
| Pedrezuela | `/feed/` da 500, la API da 401 y la agenda solo funciona con JavaScript | Manual; volver a probar `/feed/` |
| San Agustín del Guadalix | El RSS es válido; la agenda es dinámica | RSS: sí. Agenda: investigar si hay endpoint de datos |
| Venturada | El RSS es válido; VENTURADapp, sin comprobar | RSS: sí. Comprobar `/page-rss` y quién gestiona la app |
| Torrelaguna | El RSS está obsoleto, la agenda vacía y la web de turismo, con spam | Nada automático. La web de turismo, solo cuando esté limpia |
| La Cabrera | El RSS es válido; las actividades solo tienen fecha de publicación | RSS: sí. Probar el feed de la taxonomía de WordPress |
| Bustarviejo | API estructurada y RSS | Ambos: sí. Revisar los candidatos «Fuera del área» |
| Lozoyuela | El RSS es válido; la web de turismo solo funciona con JavaScript | RSS: sí (tras ver el aviso legal). Turismo: manual |
| Buitrago del Lozoya | El RSS es válido; la agenda está fechada pero no tiene feed | RSS: sí. Probar `?format=feed&type=rss` en la agenda (Joomla) |
| Rascafría | El RSS es válido, con muchos avisos; no tiene agenda propia (remite a VisitMadrid) | RSS: sí |

## Fuentes regionales y deportivas (prioridad)

- **VisitMadrid** (turismo regional oficial): robots.txt permite rastrear. Antes de usarla hay que revisar el aviso legal y
  comprobar si sus fichas publican JSON-LD `Event`. Si las dos cosas lo permiten, se puede probar con la estrategia HTML ya
  existente, sin código nuevo.
- **Sierra Norte de Madrid**: su RSS es válido, pero hace falta el consentimiento escrito. Es la mejor candidata regional
  si lo conceden.
- **Iberika Trail**: tiene pruebas en 6 municipios del ámbito, pero exige permiso escrito. Se puede pedir a la organizadora
  y, mientras tanto, dar de alta las pruebas a mano con fecha, nombre y enlace.
- **Federación de Atletismo de Madrid**: revisión manual por temporada (exporta a Excel). **FMM**: está sin verificar.
  **GoTrail** y **YouEvent**: solo como señal, y se confirma cada prueba con el organizador.

## Mejora de extracción sin scrapers por sitio

No se ha añadido ningún extractor específico de un sitio. Las mejoras viables son **cambios de configuración** de la fuente
(estrategia RSS y `url_feed`) sobre extractores ya existentes, y antes hay que comprobarlas con una lectura puntual que
respete robots.txt:

1. La Cabrera, actividades: feed de la taxonomía de WordPress (`…/portfolio-types/actividades-y-eventos/feed/`).
2. Buitrago, agenda: el parámetro de feed de Joomla que ya usa su sección de actualidad.
3. VENTURADapp: el enlace `/page-rss` que se vio en la página.
4. VisitMadrid: la estrategia HTML actual, si sus páginas llevan JSON-LD `Event`.

Las agendas que solo funcionan con JavaScript (San Agustín, Lozoyuela turismo y Pedrezuela) necesitarían automatizar un navegador.
Las redes sociales (Telegram) necesitarían integrarse con cada red. Las dos cosas se **posponen** por complejidad y fragilidad.

## Limitación conocida del clasificador

La detección de «fuera del área» usa una **lista cerrada** de municipios (`ClasificadorCandidatos.FUERA_DEL_AMBITO`) y los
municipios del ámbito. Un lugar que no esté en ninguna de las dos listas (p. ej. Toledo o un barrio de Madrid capital) no se
detecta y el candidato conserva el municipio de la fuente. No publica nada (todo pasa por revisión), pero el revisor debe
comprobar el lugar en el enlace original. Ampliar la lista es un cambio de una línea cuando aparezca un caso real.

## Calidad de los candidatos (resumen)

Cada candidato de ingesta se clasifica de forma determinista, por palabras clave explicables y sin IA de pago. Más detalle
en `docs/API_ADMIN_INGESTA.md`:

- Próximo evento.
- Evento pasado.
- Aviso administrativo municipal.
- Noticia general.
- Fuera del área geográfica.
- Requiere verificación manual.

Reglas que aplica:

- La `pubDate` de un RSS se guarda como evidencia, **nunca como fecha del evento**.
- Una fecha que aparece en el texto se guarda como «fecha detectada», es solo una sugerencia y nunca rellena `fecha_inicio`.
- Si el texto menciona un municipio fuera del ámbito, o uno distinto del de la fuente, el candidato **queda sin municipio**
  y con un aviso; no se le asigna el de la fuente.
- La categoría se sugiere solo si el titular coincide con una única categoría.

## Sierra Norte completa (V20, 2026-12-12)

Hay 39 fuentes nuevas, una por municipio y dos en Soto del Real y Manzanares El Real (agenda estructurada y RSS de
noticias). La relación completa, con su evidencia, el modo y la frecuencia, está en
`datos/expansion-sierra-norte/fuentes-nuevas.json`.

- **Modos.**
  - Publicación automática: 17 fuentes.
  - Solo ingesta con revisión: 11.
  - Referencia manual: 11.
- **Criterio de publicación automática.** Fuente municipal verificada, de confianza ALTA y sin spam, cuyos elementos
  son mayoritariamente actividades propias. Se comprobó ejecutando la ingesta real del backend sobre el feed en vivo.
- **Feeds de noticias mixtos.** Van con confianza MEDIA y solo ingesta.
- **Fuentes MANUAL.** Feeds vacíos desde hace meses o años, webs sin feed, o feeds de sección vetados por robots.txt
  (Montejo de la Sierra).
