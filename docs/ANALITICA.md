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
  visitante. Sin datos personales no hay perfiles ni consentimiento de cookies que gestionar.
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
- El frontend marca como prueba lo que llega desde previsualizaciones de Vercel o desarrollo (`VERCEL_ENV` ≠ `production`).
- Informes y rankings excluyen la prueba; el informe del panel permite incluirla con una casilla para comprobar que la medición funciona.

## 4. Limitaciones (decirlo así en cualquier informe)

- Las cifras son un **mínimo**: no cuentan a quien bloquea JavaScript, usa GPC/DNT o desactivó la medición, ni las visitas que el
  navegador no llega a enviar.
- No hay usuarios únicos ni sesiones (no se puede, por diseño). «Vistas» no son «personas».
- Los clics en «Llamar» o «WhatsApp» miden intención, no llamadas realizadas.
- Los robots que se hacen pasar por navegadores pueden colarse; el límite por visitante acota el daño.
- Es complementaria de Search Console (impresiones y consultas de Google) y, si se activa, de Cloudflare Web Analytics.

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
con más actividad, categorías buscadas, municipios y canales. `/admin/campanas` muestra impresiones e interacciones por campaña.

## 7. Comprobación tras desplegar

1. Con `ANALITICA_PRODUCCION=true`, abre una ficha desde un navegador sin GPC y pulsa «Llamar» (cancela la llamada).
2. En `/admin/analitica` del día deben aparecer `VISTA_COMERCIO` y `CLIC_LLAMAR`.
3. Activa GPC (o «No medir» en `/privacidad`) y repite: no debe sumar.
