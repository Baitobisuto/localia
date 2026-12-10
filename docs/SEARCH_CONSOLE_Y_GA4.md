# Search Console (API de solo lectura) y Google Analytics 4

Estado: **evaluación y lista de comprobación**. No hay nada implementado ni activado para Search Console; no hay credenciales en el
proyecto ni en Git. Este documento no contiene cifras. Lo marcado **[pendiente de confirmar]** no se ha podido comprobar en la
documentación oficial de Google (consultada el 2026-12-10) y debe verificarse antes de implementar.

Fuentes oficiales consultadas: `developers.google.com/webmaster-tools/v1/searchanalytics/query`,
`developers.google.com/webmaster-tools/limits`, `support.google.com/webmasters/answer/7576553` y `/96568`,
`developers.google.com/search/blog/2022/10/performance-data-deep-dive`,
`developers.google.com/analytics/devguides/collection/ga4/views`, `support.google.com/analytics/answer/7667196`, `/13544947` y `/12017362`.

## A. Search Console: integración futura de solo lectura

### A.1 Qué aportaría
Por ficha (`/{municipio}/comercios/{slug}`): impresiones, clics, CTR, posición media, consultas de búsqueda y evolución diaria.
Son métricas **de Google Search**, distintas de la analítica propia (`docs/ANALITICA.md`): una impresión en Google no es una vista
de ficha. Nunca se suman ni se mezclan en un mismo indicador; se muestran en bloques separados y con su origen.

### A.2 Autenticación
- **Ámbito (scope)**: `https://www.googleapis.com/auth/webmasters.readonly` (verificado). No usar `.../auth/webmasters`
  (lectura y escritura): mínimo privilegio.
- **Cuenta de servicio (recomendada)** para una tarea de servidor sin intervención humana: se crea en un proyecto de Google Cloud,
  se habilita la «Google Search Console API» y se añade su email como **usuario** de la propiedad en Search Console
  (Ajustes → Usuarios y permisos). Usar permiso **restringido**, que permite ver datos [pendiente de confirmar que basta para
  `searchanalytics.query`; la documentación consultada solo muestra el alta como propietario delegado para la Indexing API].
- **OAuth 2.0 de usuario**: requiere pantalla de consentimiento y guardar un *refresh token* de una persona; más frágil (caduca
  si se revoca o cambia la contraseña) y liga el servicio a una cuenta personal. Solo como alternativa.
- **Propiedad**: preferir la de dominio `sc-domain:proximolar.es` (cubre `https`/`http`, `www` y subdominios; se verifica por
  DNS). Una de prefijo de URL (`https://proximolar.es/`) solo ve ese prefijo. El `siteUrl` de la API es literalmente
  `sc-domain:proximolar.es` en el primer caso [formato pendiente de confirmar en la referencia de `sites`].
- **Clave**: el JSON de la cuenta de servicio va en un secreto del entorno de despliegue (p. ej. `GSC_CREDENCIALES_JSON` o una
  ruta a fichero montado fuera del repositorio), **nunca en Git** ni en el frontend. Rotarla si se expone. Una clave por entorno;
  previsualizaciones y desarrollo sin clave.

### A.3 Cuotas y límites (verificados salvo indicación)
| Límite | Valor |
|---|---|
| Por sitio | 1 200 consultas/minuto |
| Por usuario | 1 200 consultas/minuto |
| Por proyecto | 40 000 consultas/minuto y 30 000 000 consultas/día |
| Cuota de «carga» | Corto plazo en tramos de 10 min (esperar 15 min y reintentar); largo plazo diaria. Agrupar o filtrar por `page` o `query` (y sobre todo por ambos) y rangos largos cuestan más. No repetir consultas de los mismos datos. |
| Filas por petición | `rowLimit` 1–25 000 (por defecto 1 000); paginar con `startRow` (base 0; pasado el final devuelve 0 filas sin error) |
| Filas exportables | Hasta 50 000 filas por día, sitio y tipo de búsqueda con dimensiones de consulta/URL (blog oficial 2022) |
| Retraso | Datos disponibles normalmente en 2-3 días |
| Datos recientes | `dataState: all` incluye datos «fresh» incompletos (`metadata.first_incomplete_date`); por defecto `final` |
| Histórico | ~16 meses [pendiente de confirmar en la documentación consultada] |

Fechas en hora del Pacífico (PT). Los días sin datos no aparecen al agrupar por `date`. Para El Molar el volumen será muy bajo:
una petición diaria cabe holgadamente en las cuotas.

### A.4 Agregación por URL de ficha
- Petición tipo: `dimensions: ["date","page"]` (o `["page","query"]`), `type: "web"`, filtro
  `{dimension:"page", operator:"equals", expression:"https://proximolar.es/el-molar/comercios/meson-elcano"}`. Para todas las
  fichas, una sola petición con `operator:"contains", expression:"/comercios/"` y repartir por URL en el backend (menos carga que
  una petición por comercio). También existen `includingRegex`/`excludingRegex` (RE2).
- `aggregationType`: `byPage` agrega **por URI canónica**; `byProperty` agrega por propiedad y **no se admite** al agrupar o
  filtrar por `page`. En propiedad, dos resultados del mismo sitio en una búsqueda cuentan como una impresión; por página, cada
  URL cuenta la suya. Por eso **la suma de las páginas no coincide con el total de la propiedad** (y no debe presentarse así).
- **Redirecciones y canonical**: `/comercios/[slug]` redirige con 308 a la canónica, y las URLs con `?o=`/`?c=` declaran como
  canónica la ficha sin parámetros; como `byPage` agrega por canónica, los datos deberían concentrarse en la URL canónica.
  Aun así, filtrar por la canónica exacta y vigilar en el informe de páginas si aparecen variantes [atribución exacta pendiente
  de confirmar]. Si cambia un slug, el histórico queda en la URL antigua: guardar por `comercio_id`, no por URL.
- **Imágenes**: con `type: "web"` no se incluyen las búsquedas de Google Imágenes; con `type: "image"` las URLs pueden ser las de
  la página o de la imagen [pendiente de confirmar]. Propuesta: solo `web` al principio.

### A.5 Limitaciones (decirlas en cualquier informe)
- **Consultas anonimizadas**: las muy raras (pocas decenas de usuarios en 2-3 meses) o con datos personales/sensibles se omiten
  de las filas; siguen contando en totales sin filtro por consulta. Con un municipio pequeño, muchas consultas no aparecerán.
- **Truncado**: Search Console guarda solo las filas principales y la API puede devolver las filas superiores, no todas.
- **Posición media**: es una media ponderada por impresiones; en la vista por propiedad es la del resultado más alto del sitio.
  Nunca promediar posiciones sin ponderar.
- **CTR no sumable**: recalcular siempre como clics / impresiones sobre el periodo agregado.
- Solo Google (ni Bing ni otros), sin visitantes, sesiones ni identidad: no atribuible a personas.

### A.6 Diseño mínimo propuesto (no implementar sin autorización)
1. Variable `GSC_HABILITADO=false` por defecto (y `GSC_PROPIEDAD=sc-domain:proximolar.es`, `GSC_CREDENCIALES_JSON`). Sin clave
   o desactivado, la tarea no hace nada y lo registra una vez.
2. Tarea programada diaria en el backend (service, no controller) que pida el día `hoy-4` (margen sobre el retraso de 2-3 días)
   y vuelva a pedir los 3 días anteriores para corregir datos tardíos (escritura idempotente: *upsert* por fecha y comercio).
3. Tabla nueva en una **migración Flyway versionada futura**, p. ej. `gsc_metrica_diaria(fecha, comercio_id, impresiones, clics,
   suma_posicion_ponderada, PRIMARY KEY(fecha, comercio_id))`, donde `suma_posicion_ponderada = Σ posición × impresiones`
   (posición del periodo = suma / impresiones). Opcional: `gsc_consulta_diaria(fecha, comercio_id, consulta, impresiones, clics)`
   solo con el top N (p. ej. 10).
4. Correspondencia URL → `comercio_id` contra la base de datos; URLs sin comercio se descartan.
5. **Sin datos personales**: no guardar nada que no venga agregado; mostrar consultas solo con un mínimo de impresiones en el
   periodo (p. ej. ≥ 10) y descartar las que parezcan contener teléfonos o emails.
6. Reintentos con *backoff* exponencial ante 429/5xx (respetar la espera de 15 min de la cuota de carga); sin reintentos ante 403.
7. Retención alineada con la analítica propia (`ANALITICA_RETENCION_MESES`).
8. Panel: bloque «Google Search» separado en la ficha de `/admin`, con fecha del último dato y las limitaciones de A.5.

### A.7 Pasos que debe hacer el propietario (autorización)
- [ ] Verificar la propiedad de dominio `proximolar.es` en Search Console (registro TXT en el DNS).
- [ ] Crear un proyecto en Google Cloud y habilitar la Google Search Console API (sin facturación ni servicios de pago).
- [ ] Crear una cuenta de servicio sin roles de IAM y generar una clave JSON.
- [ ] En Search Console → Ajustes → Usuarios y permisos, añadir el email de la cuenta de servicio con permiso **restringido**.
- [ ] Guardar la clave como secreto del entorno de producción del backend; nunca en Git, chat ni correo.
- [ ] Autorizar expresamente la implementación y la migración, y después poner `GSC_HABILITADO=true`.

## B. Google Analytics 4 (propiedad con ID de medición `G-LW58894E52`)

Cómo envía datos la web: carga gtag **solo tras consentimiento explícito**; Consent Mode v2 con `analytics_storage`,
`ad_storage`, `ad_user_data` y `ad_personalization` denegados por defecto (los tres de anuncios nunca se conceden);
`send_page_view: false` y un `page_view` manual en cada navegación del App Router con la ruta sin parámetros de consulta salvo
`o` (canal) y `c` (campaña); sin señales de Google ni personalización de anuncios. GA4 es complementario de la analítica propia
y de Search Console; sus cifras no se comparan directamente (solo cubre a quien acepta).

### B.1 Medición mejorada (Administrar → Recopilación y modificación de datos → Flujos de datos → flujo web → engranaje)
| Opción | Estado | Motivo |
|---|---|---|
| Páginas vistas | Activada, pero **desactivar «Cambios de página basados en eventos del historial del navegador»** (Configuración avanzada) | Con la medición mejorada, los `page_view` del historial se envían aunque `send_page_view` sea `false` (verificado): habría duplicados con el manual |
| Desplazamientos | Opcional (activada) | Solo umbral del 90 %; sin datos personales |
| Clics salientes | Activada | Mide salidas a webs de negocios; complementa `CLIC_WEB` propio |
| Búsqueda en el sitio | **Desactivada** | El texto de `?q=`/`buscar=` puede contener datos personales; la analítica propia nunca guarda el texto |
| Interacciones con formularios | **Desactivada** | Formularios de solicitudes con datos personales; no aporta |
| Interacciones con vídeos | Desactivada | No hay vídeos de YouTube incrustados |
| Descargas de archivos | Opcional | Sin descargas relevantes hoy |

### B.2 Lista de comprobación en la interfaz de GA4
- [ ] **Retención**: Administrar → Configuración de datos → Conservación de datos → «Conservación de datos de eventos» =
  **2 meses** (opciones estándar: 2 o 14 meses). Guardar (rol Editor).
- [ ] **Google Signals**: Administrar → Configuración de datos → Recogida de datos → Señales de Google **desactivado**.
- [ ] **Personalización de anuncios**: en la misma pantalla, desactivar para todas las regiones [ubicación exacta del control
  pendiente de confirmar].
- [ ] **Ubicación y dispositivo granulares**: en Recogida de datos, desactivar para todas las regiones si se desea (deja de
  recoger ciudad, modelo de dispositivo, resolución, versiones menores, User-Agent; reduce las conversiones modeladas).
- [ ] **Vínculos de productos**: no vincular Google Ads, Search Ads 360, Merchant Center ni BigQuery.
- [ ] **Redacción de datos**: Flujos de datos → flujo web → Eventos → «Redactar datos»: activar **email** (activo por defecto en
  propiedades nuevas) y **parámetros de consulta** con `q`, `buscar`, `email`, `telefono`, `nombre`. Probar con «Vista previa de
  los datos ocultados». Se aplica en el navegador antes del envío.
- [ ] **Tráfico interno**: Flujo web → Configurar etiqueta → Definir tráfico interno (IP de la oficina/casa, `traffic_type=internal`);
  después Administrar → Configuración de datos → Filtros de datos → filtro «Tráfico interno» en **Activo** (tras probarlo en
  «Prueba»). Activar también el filtro de **tráfico de desarrolladores**.
- [ ] **Exclusión de referencias**: Configurar etiqueta → Mostrar todo → «Lista de referencias no deseadas»: añadir pasarelas
  externas si llegan a usarse (hoy no hay pagos); no hace falta `proximolar.es`.
- [ ] **IP**: no hay opción de anonimizar IP en GA4; Google indica que para usuarios de la UE, Suiza y Reino Unido no registra
  ni almacena IP individuales y solo deriva la ubicación aproximada (verificado).
- [ ] **Comprobar**: en DebugView/Tiempo real, una navegación = un `page_view`, sin eventos antes de aceptar y con
  `page_location` sin parámetros distintos de `o`/`c`.

Los nombres de menú en español pueden variar ligeramente de la traducción oficial [pendiente de confirmar en la interfaz].
