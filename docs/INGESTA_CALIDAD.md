# Ingesta de eventos: corrección de calidad (diciembre de 2026)

Encargo: `PROMPT_CORRECCION_INGESTA.md`. No requiere migraciones: usa las columnas de V16 y V18.

## Causa raíz

Tras dos ejecuciones en producción entraron 15 candidatos. Ninguno era un próximo evento: los 15 llegaron sin fecha ni
lugar y 9 sin descripción. Las causas:

| Síntoma | Causa |
|---|---|
| 0 próximos eventos, 15 sin `fecha_inicio` | El extractor RSS solo leía `title`, `link` y `description`, nunca `fecha_inicio`. La fecha escrita en el texto quedaba solo como sugerencia (`fecha_detectada`), y la clasificación «próximo» exigía `fecha_inicio`. |
| 9 sin descripción | Varios feeds traen `description` vacía o con una coletilla. San Agustín y Rascafría la traen vacía. La Cabrera solo trae «La entrada X se publicó primero en…». Buitrago trae una imagen y «Leer más». El cuerpo real está en `content:encoded` o en la página del artículo, y no se leía ninguno de los dos. |
| Sorteo «del 5 de diciembre al 5 de enero» clasificado como pasado | La expresión de fechas solo admitía intervalos dentro de un mismo mes. Detectaba el 5/12, que ya había pasado, e ignoraba el 05/01/2027. |
| Noticias de septiembre y octubre | No había filtro por antigüedad de la publicación. |
| La Pastolera de Braojos, 3 veces | Sin fecha, la huella usa la URL, y cada artículo tenía la suya. No había comparación por contenido. |
| JSON-LD `Event` perdidos (defecto previo) | En `eventoJsonLd`, un ternario `boolean`/`Boolean` lanzaba `NullPointerException` cuando el evento no traía `offers` ni `isAccessibleForFree`, y el evento se descartaba en silencio. |

Evidencia: una lectura puntual de los 9 feeds recomendados y de 10 artículos (11/12/2026), respetando robots.txt.

- **Fecha estructurada:** solo la dan la API de Bustarviejo y el feed de la agenda de Buitrago.
- **Lugar en un campo propio:** no lo da ninguna fuente.
- **Feeds RSS de noticias:** la fecha, la hora y el lugar solo aparecen como texto libre.

## Qué hace ahora la ingesta (determinista, sin IA)

1. **RSS completo.** Usa el texto más largo entre `description` y `content:encoded`, sin las coletillas de WordPress («The post…
   appeared first», «La entrada… se publicó primero», «[…]»). Guarda hasta 5000 caracteres (antes 1000).
2. **Página original.** Se lee cuando el artículo RSS llega sin fecha, sin lugar o con poco texto. Condiciones:
   - solo hosts de la propia fuente, robots.txt respetado y el cliente anti-SSRF de siempre;
   - como máximo 8 páginas y 45 s por ejecución;
   - una página hostil o mal formada se omite sin detener la ejecución;
   - nunca para publicaciones de más de 60 días ni para candidatos ya revisados o ya fechados.

   Si la página tiene un único JSON-LD `Event`, sus datos estructurados completan los que falten. Si no, el cuerpo del
   artículo sustituye a la descripción cuando es más completo. Se desactiva con `INGESTA_PAGINAS_ORIGINALES=false` y el
   máximo se ajusta con `INGESTA_MAXIMO_PAGINAS`.
3. **Texto → fechas, horas y lugar** (`ExtractorTexto`). Reconoce:
   - intervalos entre meses y años («del 5 de diciembre al 5 de enero», «desde el 20 de diciembre hasta el 6 de enero de 2027»);
   - listas de días («19, 20 y 21», «sábado 19 y domingo 20 de diciembre de 2026»);
   - fechas numéricas («05/12/2026»);
   - horas («a las 18:00», «de 17:00 a 19:00 h»);
   - lugares con «Lugar:», «📍» o un tipo de recinto («en la Casa de la Cultura», «en la Plaza…»);
   - recurrencias («todos los sábados», que solo genera un aviso).

   Reglas para no inventar:
   - el año se toma del texto o, si falta, de la fecha de publicación (el siguiente si el día cae más de 30 días antes de
     publicarse); sin ninguna de las dos, la fecha queda null;
   - se ignoran las fechas «ya celebradas» («el pasado 3 de…») y, si hay otra, las de trámites (plazos, inscripciones);
   - si solo hay fechas de trámites, ninguna se toma como fecha del evento (queda como evidencia);
   - si hay varias fechas, se prefiere la primera que aún no ha terminado;
   - sin año escrito, se elige el año que deja la fecha más cerca de la publicación, hacia delante o hacia atrás (una crónica
     de octubre sobre agosto habla del agosto pasado);
   - no son fechas los números de nombres y referencias («Plaza 2 de Mayo», «Real Decreto 5/12/2026», «1.2.27»);
   - días sueltos («12, 13, 19 y 20 de diciembre») van del primero al último, con el aviso «días sueltos», para no caducar
     antes de tiempo.
4. **Copia al candidato.** Si no hay fecha estructurada, lo leído del texto se copia a `fecha_inicio`, `fecha_fin`,
   `hora_inicio`, `hora_fin` y `lugar`, con dos garantías:
   - se marca en `estrategia_extraccion` (`+TEXTO`, `+LUGAR`), con el fragmento como evidencia y los avisos «compruébalo»;
   - la publicación automática **nunca** se aplica a estos datos ni a los leídos de la página (`+PAGINA`), cuyo JSON-LD podría
     ser de otro evento.

   Así, los candidatos con fecha pueden aprobarse en bloque a **borrador**, como antes.
5. **Clasificación.**
   - Un evento que empezó y no ha terminado es «Próximo o en curso» (motivo «En curso hasta…»), nunca pasado.
   - La pubDate no es la fecha del evento.
   - Una publicación de más de 60 días sin fechas futuras se descarta al importar. Al reprocesar se clasifica como
     pasado o como noticia.
   - Se añaden palabras de actividad: sorteo, gala, certamen, títeres y similares.
6. **Deduplicación.** Por orden:
   - mismo id externo: si el candidato sigue `PENDIENTE`, se actualiza con los datos nuevos; aprobados y rechazados no se tocan;
   - huella con URL canónica (sin `utm_*`, `fbclid`, `www.`, fragmento ni barra final);
   - equivalencia: mismo municipio o misma fuente, palabras significativas del título casi idénticas, fechas que se
     solapan o ausentes, y **mismos números y ordinales**. «VIII» frente a «IX» o 2026 frente a 2027 son ediciones distintas
     y no se fusionan.

   Con la misma URL también se exigen los mismos números y fechas compatibles (una agenda puede repetir la URL en todos sus
   eventos). Un candidato sin fecha nunca se fusiona con uno ya aprobado salvo por la URL.

   Se conserva el candidato más completo. El otro queda `DUPLICADO` con su motivo y nunca se borra. Un candidato que un
   administrador ya revisó y dejó pendiente no se vuelve a marcar.
7. **Reproceso** (`POST /api/admin/candidatos/reclasificar`, botón «Reprocesar pendientes»). Aplica las reglas 3 a 6 a los
   pendientes ya importados, sin descargar nada. Es idempotente y no toca candidatos revisados ni eventos.

## Antes y después con los feeds reales (lectura del 11/12/2026, 83 elementos, `hoy` = 11/12/2026)

| Feed | Elementos | Con fecha antes | Con fecha ahora | Con lugar ahora | Descartables (pasados o antiguos) |
|---|---|---|---|---|---|
| El Molar | 10 | 0 | 4 | 2 | 6 |
| San Agustín | 10 | 0 | 2 | 1 | 4 |
| Venturada | 10 | 0 | 6 | 1 | 0 |
| La Cabrera | 10 | 0 | 0 (feed sin texto) | 0 | 1 |
| Bustarviejo (RSS) | 10 | 0 | 5 | 2 | 6 |
| Lozoyuela | 5 | 0 | 3 | 2 | 0 |
| Buitrago (actualidad) | 10 | 0 | 0 (feed sin texto) | 0 | 2 |
| Rascafría | 10 | 0 | 0 (carteles en imagen) | 0 | 0 |
| Buitrago (agenda, feed) | 8 | 0 | 1 | 1 | 0 |

Con la página original, en 10 artículos probados:
- **Con fecha:** 7 de 10, entre ellos el sorteo de San Agustín (05/12/2026–05/01/2027), el Belén de El Molar
  (19–20/12, 18:00, Bodegas de El Charcón), el mercado de Lozoyuela (19/12, 12:00, Casa de Cultura) y el taller de Buitrago
  (16/12, 17:00, Sala de Exposiciones de la Biblioteca).
- **Sin texto:** los 2 de Rascafría solo tienen un cartel en imagen. **No se fabrica nada.**

El sorteo pasa de «Evento pasado» a «Próximo o en curso».

## Fuentes: recomendación (sin activar nada)

- **Mantener o habilitar:** API de Bustarviejo (9 eventos futuros, `venue` vacío: el lugar se lee de la descripción), y los
  RSS de El Molar, Venturada, Lozoyuela, Bustarviejo y San Agustín. San Agustín depende de la página original.
- **Añadir (requiere el alta en el panel por el propietario):** el feed de la agenda de Buitrago,
  `https://www.buitrago.org/inicio/agenda?format=feed&type=rss` (8 elementos hasta el 04/01/2027). Su pubDate coincide con
  el inicio del evento en 7 de 8, pero **no se usa como fecha**: hay que leer la página de cada evento (iCagenda escribe
  «viernes, 11 de diciembre de 2026 18:00 Casa de la Cultura»).
- **Poco productivas sin OCR:**
  - Rascafría: carteles en imagen.
  - La Cabrera: la página contiene los datos, pero en formatos no admitidos («Diciembre: 23, 28, 29 y 30»).
  - Buitrago (actualidad): duplica lo de su agenda.
- **Sin cambios:** Miraflores y el turismo de Torrelaguna (RIESGO de seguridad), Sierra Norte (condiciones de uso) y las
  demás de `docs/FUENTES_EVENTOS.md`. Ningún robots.txt consultado prohíbe los feeds ni los artículos.

## Gemini como extractor complementario: evaluación (no incorporado)

**Decisión: no se incorpora ahora.**

1. Las reglas deterministas ya resuelven los casos con texto. Los que quedan no tienen texto: son carteles en imagen, y
   un LLM de texto no los arregla; haría falta visión y OCR, que es otra decisión.
2. `AGENTS.md` prohíbe los servicios externos o de pago sin autorización expresa.
3. Un LLM no da la trazabilidad del fragmento literal que exigen las reglas de datos.

Diseño, si el propietario lo autoriza:
- solo para candidatos `REVISION_MANUAL` sin fecha y con al menos 200 caracteres de texto;
- salida JSON con esquema (`fechaInicio`, `fechaFin`, `hora`, `lugar` y la `evidencia` literal de cada campo);
- se rechaza cualquier campo cuya evidencia no aparezca literalmente en el texto;
- caché por hash del texto, con un límite diario de peticiones (`GEMINI_MAXIMO_DIARIO`) y una clave solo en `GEMINI_API_KEY`;
- marca `+IA`, que nunca se publica sola;
- una cuenta y una clave distintas de IAZUM.

## Riesgos residuales (revisión final del Reality Checker, baja severidad)

Todos afectan a datos marcados `+TEXTO` / `+LUGAR`, que llevan el aviso «compruébalo» y nunca se publican solos.

1. **Lugar genérico.** El lugar toma la primera mención de un tipo de recinto aunque sea de otra frase («jugaron en el
   parque mientras…» → «parque»).
2. **Misma URL de agenda.** Dos elementos con la misma URL de agenda, sin números en el título y uno sin fecha, se
   consideran el mismo. Es un caso límite y el otro queda `DUPLICADO` con su motivo.
3. **Fecha del primer plazo.** El «Mercadillo Navidad 2026» de Bustarviejo toma el primer plazo citado (19/11), porque el
   feed no da la fecha del mercadillo. Es una publicación antigua: solo aparece al reprocesar, como pasado.
4. **Integración sin probar.** `IngestaIntegrationTest` y el reproceso contra PostgreSQL no se han ejecutado aquí (no hay
   Docker).

## Actualizar producción (lo hace el propietario; aquí no se ha desplegado nada)

1. En el host, con Docker: `cd backend && ./mvnw verify`. Comprueba sobre todo `IngestaIntegrationTest`.
2. Copia de seguridad (`pg_dump`). No hay migración nueva: el esquema sigue en V18.
3. Desplegar el backend y después el frontend (el panel tolera la respuesta antigua del reproceso).
4. Opcional: `INGESTA_PAGINAS_ORIGINALES` (por defecto `true`) e `INGESTA_MAXIMO_PAGINAS` (por defecto 8). Los flujos de
   n8n no cambian. Con hosts normales, la ejecución cabe en el límite de 120 s por fuente de n8n. Con un host muy lento, una
   sola descarga puede tardar hasta unos 135 s, porque los timeouts del cliente HTTP son de 15 s para robots.txt y para cada
   redirección y de 30 s de lectura. No se empieza una página si quedan menos de 20 s del presupuesto de 45 s. Si n8n corta
   la petición, la siguiente recibe «ejecución en curso» y no se pierde nada.
5. Panel → Ingesta → «Reprocesar pendientes». Revisar el resultado: con fecha y duplicados.
6. Ejecutar a mano una fuente (p. ej. San Agustín) y comprobar que el sorteo aparece como «Próximo o en curso».

Vuelta atrás: desplegar la imagen anterior. Sin cambios de esquema, los candidatos completados conservan sus datos,
marcados con `+TEXTO` / `+LUGAR`.
