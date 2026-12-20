# Analítica y ranking de popularidad

Estado: implementado en el código (hito E). **No está desplegado**, así que no hay ningún dato real todavía y este documento no
contiene cifras. No se generan visitas ficticias: la tabla nace vacía (lo comprueba `MigracionActualizacionIntegrationTest`).

## 1. Qué se mide

| Tipo | Cuándo |
|---|---|
| `VISTA_PAGINA` | Cada navegación pública (no `/admin`). Sin la ruta. |
| `VISTA_COMERCIO`, `VISTA_EVENTO`, `VISTA_MUNICIPIO` | Al abrir una ficha, un evento o la guía municipal. |
| `BUSQUEDA` | Búsqueda en `/comercios` con texto o filtros. **Solo se guardan la categoría y el municipio elegidos; el texto nunca.** |
| `CLIC_LLAMAR`, `CLIC_WHATSAPP`, `CLIC_COMO_LLEGAR`, `CLIC_WEB` | Botones de contacto de la ficha y de las tarjetas. |
| `CLIC_INSCRIPCION` | «Entradas e inscripción» o «Más información» de un evento. |
| `CLIC_COMPARTIR` | Compartir por WhatsApp una ficha o un evento. |
| `IMPRESION_PROMOCION` | Una posición promocionada se ha mostrado. |

Además, cada vista guarda el **canal declarado** del enlace (`?o=whatsapp|facebook|instagram|qr|cartel|boletin`; cualquier otro
valor cuenta como `otro`, sin parámetro cuenta como `directo`). Los enlaces compartidos desde la web ya llevan `?o=whatsapp`. Para los
QR de escaparate usa `?o=qr` y para carteles `?o=cartel`.

## 2. Privacidad

- **Solo contadores diarios** (`metrica_diaria`): fecha, tipo, identificadores de negocio/evento/municipio/categoría/campaña, canal,
  marca de prueba y total. No hay IP, agente de usuario, ruta completa, referer, texto buscado, cookies ni identificadores de
  visitante. Sin datos personales no hay perfiles ni cookies propias. (Las cookies **opcionales** de Google Analytics 4 son un
  sistema aparte, con consentimiento previo: ver §9.)
- La IP se usa **solo en memoria** para el límite de abuso (`LimiteSolicitudesFilter`, 300 eventos por visitante cada 10 minutos por
  defecto; IPv6 agrupada por /64) y no se guarda.
- **Tope por visitante**: cada visitante suma como mucho **una vez al día** por tipo y objetivo (50 vistas de página). Para ello se
  guarda en memoria una huella SHA-256 de (visitante, tipo, objetivo) con una sal aleatoria que se regenera y se descarta cada día
  (máx. 100 000 huellas). Nunca se escribe en disco ni en la base de datos. Por eso «vistas de una ficha» equivale, en la práctica,
  a «visitantes distintos ese día».
- **Solo a través del frontend**: si el backend tiene `SOLICITUDES_TOKEN_FRONTEND` (obligatorio en producción), descarta la
  analítica que no llega desde `/api/metrica` con el visitante identificado. Llamar directamente a la API no suma nada.
- No se mide si el navegador envía **Global Privacy Control** o **Do Not Track**, ni si la persona lo desactiva en `/privacidad`
  (se guarda una marca solo en su navegador).
- Los robots conocidos (por agente de usuario) y las peticiones de otros sitios (`Sec-Fetch-Site`) se descartan en `/api/metrica`.
- Retención: los contadores se borran a los **25 meses** (`ANALITICA_RETENCION_MESES`), cada noche a las 03:40.
- La política de privacidad (versión 2026-12-10) lo explica en «Medición propia de uso».

## 3. Tráfico de prueba

- Si el backend no tiene `ANALITICA_PRODUCCION=true`, **todo** se guarda con `prueba = true`.
- El frontend marca como prueba lo que llega desde previsualizaciones de Vercel o desarrollo (`VERCEL_ENV` ≠ `production`) y todo
  lo que llega a la instancia del panel (`ADMIN_HABILITADO=true`), p. ej. las fichas públicas que abre el administrador en el homelab.
- Informes y rankings excluyen la prueba; el informe del panel permite incluirla con una casilla para comprobar que la medición funciona.

## 4. Limitaciones (decirlo así en cualquier informe)

- Las cifras son un **mínimo**: no cuentan a quien bloquea JavaScript, usa GPC/DNT o desactivó la medición, ni las visitas que el
  navegador no llega a enviar.
- No hay usuarios únicos ni sesiones (no se puede, por diseño). «Vistas» no son «personas».
- Los clics en «Llamar» o «WhatsApp» miden intención, no llamadas realizadas.
- Los robots que se hacen pasar por navegadores pueden colarse; el límite por visitante acota el daño.
- Es complementaria de Search Console (impresiones y consultas de Google), de GA4 (solo quien acepta cookies, §9) y, si se
  activa, de Cloudflare Web Analytics. **Nunca se suman cifras de sistemas distintos.**
- La deduplicación es por conexión (IP, IPv6 por /64): varias personas detrás de la misma IP (wifi de un bar, CGNAT de operadores
  móviles) cuentan **una sola vez al día** por ficha. En un municipio pequeño esto puede infravalorar bastante las vistas.
- La deduplicación vive en memoria: un reinicio del backend a mitad del día permite que la misma conexión vuelva a contar ese día.
  Con varias instancias del backend cada una deduplicaría por separado (hoy hay una sola).
- Impresiones: solo existen para **posiciones promocionadas**. No se mide la aparición de un negocio en listados orgánicos.

## 5. Ranking y secciones de descubrimiento (`GET /api/descubrir`)

| Sección | Criterio | Alternativa sin datos suficientes |
|---|---|---|
| Lo más visto | Suma de vistas (peso 1) e interacciones (peso 3) de los últimos 14 días con decaimiento exponencial (vida media 7 días); las altas de los últimos 30 días suman un 25 % más | Selección editorial (negocios marcados como destacados), etiquetada como tal |
| Subiendo esta semana | Más señales en los últimos 7 días que en los 7 anteriores (mínimo 5) | No se muestra |
| Categorías más buscadas | Búsquedas por categoría de los últimos 30 días | Categorías con más negocios («catálogo») |
| Novedades | Altas de los últimos 60 días | No se muestra |
| Eventos que más interesan | Igual que «lo más visto», solo eventos próximos | Próximos eventos por fecha |
| Fin de semana | Destacados primero y después por actividad | — |

«Datos suficientes» = al menos **30 señales** en la ventana (`localia.ranking.minimo-senales`). Todos los parámetros están en
`application.yaml` (`localia.ranking.*`). El decaimiento y la ventana impiden que una ficha antigua domine para siempre.

**Separación estricta**: el tráfico que llega desde una promoción (`?c=` o dentro de un bloque promocionado) se guarda con la
campaña y **no cuenta** para la popularidad orgánica; los elementos promocionados se excluyen de «lo más visto». Cada lista lleva su
criterio en la respuesta (`criterioComercios`, `criterioEventos`, `criterioCategorias`) y la portada solo dice «lo más visto» cuando
el criterio es `POPULARIDAD`.

## 6. Informes del panel

`/admin/analitica`: intervalo de fechas (máx. 1 año) y municipio. Muestra totales por tipo, evolución diaria, negocios y eventos
con más actividad, categorías buscadas, municipios y canales. «Vistas» de la serie diaria y de los canales suma todos los tipos
`VISTA_*` (abrir una ficha cuenta como página y como ficha), así que sirve para ver tendencias, no como número de visitas; la página
lo advierte. `/admin/campanas` muestra, acumulado y sin prueba, impresiones y «actividad desde la campaña» (vistas y pulsaciones con
la campaña atribuida; no son personas).
Los negocios de la tabla enlazan a su informe individual (§8).

## 7. Comprobación tras desplegar

1. Con `ANALITICA_PRODUCCION=true`, abre una ficha desde un navegador sin GPC y pulsa «Llamar» (cancela la llamada).
2. En `/admin/analitica` del día deben aparecer `VISTA_COMERCIO` y `CLIC_LLAMAR`.
3. Activa GPC (o «No medir» en `/privacidad`) y repite: no debe sumar.

## 8. Informe individual de un negocio (`/admin/analitica/comercios/{id}`)

API: `GET /api/admin/analitica/comercios/{id}?desde&hasta&comparar=ANTERIOR|ANIO_ANTERIOR|NINGUNA&incluirPrueba` (solo con sesión
de administrador; intervalo máximo de un año; `comparar` de lista cerrada). Se abre desde `/admin/analitica/comercios`
(buscador), desde la tabla de negocios más activos y desde la ficha del panel.

| Bloque | Contenido | Naturaleza |
|---|---|---|
| Vistas de la ficha | `VISTA_COMERCIO` | **Vista** (aperturas; máx. 1 por conexión y día). No son visitantes |
| Pulsaciones en Llamar, WhatsApp, Cómo llegar, Web | `CLIC_*` | **Intención de contacto**; no prueba que el contacto ocurriera |
| Pulsaciones en «Compartir» | `CLIC_COMPARTIR` | Difusión (intención; no confirma que se enviara) |
| Impresiones en posiciones promocionadas | `IMPRESION_PROMOCION` de sus campañas | **Impresión** (se mostró; no implica que se viera ni se abriera) |
| Desde promociones | Parte de cada total llegada con `?c=` o desde un bloque promocionado | Separada de lo orgánico |
| Canal de llegada | `?o=` de las vistas de la ficha; «directo» agrupa buscadores, enlaces sin etiqueta y accesos directos | — |
| Comparación | Periodo anterior de igual duración o mismas fechas del año anterior. Con una base menor que 10 se da la diferencia en unidades («+2 (antes 1)»), no un porcentaje engañoso; un periodo anterior al inicio de la medición sale a 0 | — |
| Evolución | Barras diarias de vistas y de intenciones de contacto (días sin datos a 0), con tabla equivalente | — |

**Visitantes**: no existen en la analítica propia (por diseño, sin identificadores). El informe lo dice en «Cómo leer este informe».
Si algún día se quisieran visitantes, solo GA4 (con consentimiento y cobertura parcial) o Search Console (clics desde Google)
podrían dar una aproximación, siempre en un bloque separado.

- **Estado vacío**: si todo es 0 en ambos periodos se muestra «No hay actividad medida…» y se explica que no significa cero visitas.
- **Periodo abierto**: si el periodo llega hasta hoy, el informe y el CSV avisan de que el último día aún no está completo.
- **CSV**: botón «Descargar CSV» (`…/csv`), UTF-8 con BOM y separador `;` (Excel en español), con fecha de generación. Los textos
  que empiezan (también tras espacios) por `=`, `+`, `-`, `@`, tabulador o retorno se prefijan con `'` para que una hoja de cálculo
  no los ejecute como fórmula.
- **Impresión**: «Imprimir o guardar como PDF» (A4) oculta el menú, los filtros y los botones; incluye cabecera, periodo, fecha de
  generación, cifras, gráficos y notas de lectura. La tabla diaria solo se imprime si se ha desplegado.
- Con «Incluir tráfico de prueba» la cabecera lo advierte: ese informe **no** debe presentarse a un negocio.
- Pensado para un futuro plan comercial (ver `MODELO_NEGOCIO.md`), sin cobros, suscripciones ni acceso de negocios: hoy solo lo
  ve el administrador, que decide si lo imprime y lo entrega.

## 9. Google Analytics 4 (complementario, con consentimiento)

- Se activa solo si se cumplen **todas**: `NEXT_PUBLIC_GA_MEASUREMENT_ID` con formato `G-…` (valor previsto: `G-LW58894E52`),
  `NODE_ENV=production`, `VERCEL_ENV=production` si se despliega en Vercel (en Docker/`next start`, sin `VERCEL_ENV`, basta
  `NODE_ENV`), `ADMIN_HABILITADO` distinto de `true` y el navegador está en el dominio de
  `NEXT_PUBLIC_SITE_URL` (`proximolar.es`). Quedan fuera desarrollo, previsualizaciones de Vercel, el alias `*.vercel.app`, la
  instancia del panel y cualquier ruta `/admin` o `/api`.
- **Desactivado por defecto**: hasta que la persona pulsa «Aceptar» en el aviso no se carga ningún script de Google ni se crea
  ninguna cookie. «Rechazar» tiene el mismo peso visual. GPC, Do Not Track o «No medir» de `/privacidad` equivalen a un rechazo y
  ni siquiera se muestra el aviso.
- Retirada: en `/privacidad#cookies` (enlazado desde el pie). Deniega `analytics_storage`, activa `ga-disable-<ID>` y borra
  `_ga` y `_ga_<ID>`. La elección se guarda solo en `localStorage` (`proximolar-cookies-estadistica`, formato
  `versión:elección:marca de tiempo`). **Caduca a los 24 meses** (plazo recomendado por la AEPD): entonces vuelve a «pendiente»,
  se borran las cookies `_ga` y se pregunta de nuevo. Un valor sin fecha (formato anterior) también cuenta como pendiente.
- Consent Mode v2: `ad_storage`, `ad_user_data` y `ad_personalization` siempre denegados; `allow_google_signals: false` y
  `allow_ad_personalization_signals: false`.
- **Sin vistas duplicadas**: `send_page_view: false` y un `page_view` manual por cambio de ruta del App Router, con
  deduplicación de la última URL enviada. Exige **desactivar en GA4** «Cambios de página basados en eventos del historial del
  navegador» (ver `SEARCH_CONSOLE_Y_GA4.md` §B.1). Los cambios solo de parámetros (filtros de `/comercios`) no generan otra vista.
- **Sin datos personales en la URL**: `page_location` se reescribe (también con `gtag('set')`, para que los eventos de la medición
  mejorada la usen) conservando solo `?o=` y `?c=`. El texto buscado, filtros y cualquier otro parámetro nunca se envían.
- GA4 **no** recibe los clics de contacto: esos los mide la analítica propia (evita un sistema redundante). GA4 aporta lo que la
  propia no puede: sesiones, usuarios estimados, páginas de entrada, dispositivo y fuentes de tráfico de quien acepta.
- Configuración necesaria en la propiedad (retención 2 meses, Signals desactivado, medición mejorada, redacción de datos,
  tráfico interno…): lista de comprobación en `docs/SEARCH_CONSOLE_Y_GA4.md` §B.2.

## 10. Search Console

Evaluación de una integración futura de solo lectura (autenticación, cuotas, agregación por URL y limitaciones) en
`docs/SEARCH_CONSOLE_Y_GA4.md` §A. **No está implementada ni hay credenciales**; requiere autorización expresa.

## 11. Revisión de la medición propia (2026-12-10)

| Aspecto | Conclusión |
|---|---|
| Deduplicación | Correcta para su propósito (1 por conexión, día, tipo y objetivo; 50 vistas de página). Limitaciones de NAT/CGNAT y reinicios documentadas en §4 |
| Privacidad | Se mantiene: ninguna columna personal (lo comprueba `AnaliticaIntegrationTest`); huellas con sal diaria solo en memoria. El informe individual solo agrega contadores |
| Abuso del ranking | Sin el token del frontend no cuenta nada; con él, cada IP suma 1 al día por objetivo. Riesgo residual: muchas IP (proxies residenciales) pueden superar el umbral de 30 señales. Mitigación: decaimiento, ventana de 14 días, revisión editorial; vigilar subidas bruscas en «Subiendo esta semana» |
| Saturación | Con 100 000 huellas en un día deja de contar entradas nuevas (falla «cerrado»). Alguien con muchas IP podría suprimir la medición ese día; no infla nada |
| Redundancia | GA4 no duplica eventos de contacto; Cloudflare Web Analytics sigue desactivado salvo token |

## 12. Revisión de la fase final (2026-12-10)

Revisado en el código (sin navegador ni despliegue): consentimiento desactivado por defecto, aceptar/rechazar/retirar, sin
peticiones a Google antes de aceptar (el script se inserta solo en `cargar()`), exclusión de `/admin`, `/api`, previsualizaciones,
desarrollo y la instancia del panel, deduplicación de `page_view` (módulo con la última URL enviada; inmune al doble efecto de
StrictMode) y URL/referrer saneados. Cambios: caducidad del consentimiento (§9), tráfico de la instancia del panel como prueba
(§3), terminología («pulsaciones», no «visitas» ni «veces compartida»), variaciones con base pequeña en unidades, aviso de día
incompleto, CSV más robusto y gráficos sin estilos en línea en `/admin/analitica`.

Pendiente de comprobar en producción: que el `page_title` de cada `page_view` corresponde a la página nueva (el título del App
Router puede actualizarse después del efecto; `page_location`, que es lo que se analiza, sí es correcto) y el resto de §7 y
`DESPLIEGUE.md` §5.7.
