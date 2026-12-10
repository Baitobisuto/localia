# Crecimiento de Proximolar: plan regional sin monetización

Fecha: 2026-12-10. Ámbito: El Molar, Pedrezuela, San Agustín del Guadalix, El Vellón, Venturada, Torrelaguna, La Cabrera, Bustarviejo, Miraflores de la Sierra, Lozoyuela, Buitrago del Lozoya y Rascafría.
Convenciones: **[V]** dato verificado en `docs/ESTRATEGIA.md` o `PROXIMOLAR_PROGRESS.md`; **[Supuesto]** hipótesis sin datos propios. No hay cifras de tráfico actuales salvo las de Search Console ya documentadas. Todos los objetivos son **relativos a la línea base** que se mida en las semanas 1 y 2.
Marca **(producto)**: la acción requiere un cambio de producto o código. El resto es trabajo editorial u operativo.

## 1. Tesis de crecimiento regional

1. **El directorio se consulta una vez; la agenda, cada semana.** Una ficha resuelve una necesidad puntual («horario BM El Molar»). «Qué hacer este fin de semana» se renueva cada jueves y da una razón para volver. Con 12 municipios hay oferta suficiente para cada semana aunque cada pueblo tenga pocos eventos [Supuesto].
2. **La intención de búsqueda existe y está mal cubierta.** Las consultas del tipo «fiestas Torrelaguna 2027», «carrera Miraflores» o «mercadillo El Molar» suelen llevar a PDF municipales, carteles en Facebook o webs sin fechas estructuradas [Supuesto, hay que validarlo en GSC]. Una página por evento, con fechas, lugar, enlace a la fuente y datos estructurados `Event`, puede competir.
3. **«Abierto ahora» y la agenda se refuerzan entre sí.** Quien va a un evento en La Cabrera necesita dónde comer o una farmacia. Los enlaces internos entre evento, municipio, negocios y abierto ahora reparten la autoridad y alargan la sesión.
4. **El cuello de botella actual es la autoridad y el CTR, no la técnica** (CTR del 0,1 % en posición ~8 [V]). El crecimiento pasa por enlaces locales legítimos y por contenido que la gente comparte.

### Bucles de crecimiento legítimos

| Bucle | Mecánica | Qué lo alimenta |
|---|---|---|
| **Negocio → ficha → vecinos** | El negocio enlaza su ficha desde su web, su Instagram o Google Business Profile («Estamos en Proximolar»). Llegan visitas y autoridad, y los negocios que lo ven piden el alta. | Kit sencillo para el negocio: enlace, texto y QR **(producto: generar QR por ficha)** |
| **QR en escaparate** | Pegatina «Horario y cómo llegar» en el escaparate, **solo con permiso del titular**. Quien pasa con el local cerrado escanea y ve el horario y el abierto ahora. | Visitas presenciales en la ronda de fotos y horarios |
| **Organizador → evento → difusión** | El club, la asociación o el ayuntamiento envía su evento por el formulario. Se publica una página con fuente y el organizador la comparte porque le es útil. | Formulario de envío de eventos y enlace «Comparte tu evento» **(producto, ya previsto en la fase 4)** |
| **Vecino → WhatsApp → vecino** | Alguien comparte el plan del fin de semana o un evento concreto en su grupo familiar. El receptor entra, ve más planes y vuelve. | Botón de compartir y vista previa OG cuidada en eventos y en la página de fin de semana **(producto)** |
| **Resumen semanal → canal → retorno** | El propietario publica cada jueves el resumen en su canal de WhatsApp y en su página de Facebook. Los seguidores se apuntan voluntariamente. | Plantilla de la sección 3, publicada a mano |

## 2. Canales priorizados

| # | Canal | Esfuerzo | Impacto esperado | Por qué y cómo |
|---|---|---|---|---|
| 1 | **SEO local de eventos y fin de semana** | Medio, y continuo | Alto, acumulativo | Páginas `/agenda`, `/agenda/fin-de-semana`, `/{municipio}/agenda` y una por evento, con `Event` JSON-LD veraz, título con municipio y fecha, y enlace a la fuente oficial. No indexar municipios ni categorías sin contenido. |
| 2 | **SEO local del directorio (CTR)** | Bajo | Medio | Seguir la línea de `ESTRATEGIA.md`: títulos con «horario, teléfono y cómo llegar» y horarios verificados de los negocios con impresiones. |
| 3 | **WhatsApp: compartir manual** | Bajo, ya existe en las fichas | Medio | Extender el botón de compartir a eventos y al fin de semana, con un texto prellenado corto y el enlace **(producto)**. |
| 4 | **Canal propio de difusión en WhatsApp** | Bajo, unos 20 min por semana | Medio-alto en retorno | Canal público al que la gente **se suma voluntariamente** desde la web («Recibe los planes del finde»). Una publicación por semana como máximo, más avisos excepcionales. Nunca se añaden números a mano ni se envían mensajes privados. |
| 5 | **Grupos vecinales (Facebook o WhatsApp)** | Medio, manual | Medio, irregular | Publicación manual, **identificándose como responsable de Proximolar**, solo donde las normas lo permitan o con permiso del administrador. Como máximo una vez por semana y por grupo, con contenido útil (el resumen), no promocional. |
| 6 | **Ayuntamientos y asociaciones** | Medio, relación personal | Alto (autoridad y fuentes) | Proponer: «publicamos vuestra agenda con enlace a vuestra web; ¿nos enlazáis desde agenda, turismo o comercio?». Prioridad para los municipios con agenda propia activa. Pedir permiso antes de reutilizar textos o imágenes. |
| 7 | **Organizadores deportivos** (carreras, trail, BTT, senderismo) | Bajo-medio | Medio-alto | Comparten mucho y necesitan difusión. Ofrecer la página del evento gratis con enlace de inscripción y medir los clics de inscripción. |
| 8 | **Prensa local y comarcal** | Bajo, puntual | Medio (enlaces y marca) | Una nota de prensa al lanzar la agenda regional, con datos propios y no inventados (número de eventos y municipios cubiertos). Ofrecerse como fuente: «la agenda de la Sierra Norte este puente». |

Orden de arranque: 1 → 3 → 4 → 6 → 7. Los grupos vecinales (5) y la prensa (8) entran cuando la agenda tenga al menos 4 semanas seguidas con contenido en varios municipios.

## 3. Plantilla del resumen semanal (publicación MANUAL)

Se publica el jueves por la tarde o el viernes por la mañana [Supuesto, a validar en el experimento E3]. Solo eventos **publicados y verificados** en la web; nunca se anuncia algo que no tenga ficha con fuente. El propietario copia, revisa y publica a mano. No hay envíos automáticos ni mensajes a quien no se ha suscrito.

```text
*Planes del finde en el norte de Madrid y Sierra Norte*
{fecha_inicio_finde} – {fecha_fin_finde}

*Recomendado*
{titulo} · {municipio}
{fecha} · {hora} · {precio_o_gratis}
{enlace}

*Fiestas y cultura*
• {titulo} — {municipio}, {fecha} → {enlace}
• {titulo} — {municipio}, {fecha} → {enlace}

*Deporte y naturaleza*
• {titulo} — {municipio}, {fecha} → {enlace}

*En familia*
• {titulo} — {municipio}, {fecha} → {enlace}

Toda la agenda: {enlace_fin_de_semana}
¿Organizas algo? Envíalo: {enlace_enviar_evento}

Info basada en fuentes oficiales; confirma en el enlace antes de ir.
{etiqueta_patrocinado_si_aplica}
```

Reglas de uso:
- Entre 5 y 8 eventos y no más de 3 por municipio, para que no domine siempre el mismo pueblo.
- En `{precio_o_gratis}` va «Gratis» solo si la fuente lo confirma. Si no se sabe, se omite.
- Los enlaces van con un parámetro de origen, por ejemplo `?o=wa-canal` o `?o=fb-grupo` **(producto: el contador de vistas debe registrar este parámetro de forma agregada, sin cookies)**.
- Cualquier evento promocionado lleva «Patrocinado» o «Promoción» junto a su título. El bloque «Recomendado» es una elección editorial y no se paga. Los asteriscos sirven para la negrita de WhatsApp; en Facebook se pueden quitar.
- **(Producto, opcional):** botón en el panel «Copiar resumen del finde» que rellene esta plantilla con los eventos publicados. Solo copia al portapapeles y no publica nada.

## 4. Experimentos de 90 días

Antes de empezar: dos semanas de línea base con la analítica propia (vistas por página, clics de contacto, clics de inscripción, eventos más vistos, búsquedas por categoría) y GSC. Cada experimento se evalúa frente a esa línea base o frente a un grupo de control interno. No se fijan cifras absolutas [Supuesto: el volumen será bajo al principio, así que se aceptan señales direccionales y ventanas de 4 semanas].

| ID | Semanas | Hipótesis | Métrica de éxito | Criterio de parada |
|---|---|---|---|---|
| E1 | 1–12 | Las páginas de fin de semana y de evento captan búsquedas que hoy no llegan. | Impresiones y clics de GSC en URLs `/agenda*`; vistas de esas páginas en la analítica propia. Éxito: crecimiento sostenido 4 semanas seguidas. | Si a las 8 semanas las URLs de agenda siguen sin indexar o sin impresiones: revisar indexación y contenido (¿demasiado escaso?) antes de seguir invirtiendo. |
| E2 | 2–10 | Publicar el resumen semanal crea visitas recurrentes. | Vistas de `/agenda/fin-de-semana` jueves-domingo con `?o=wa-*`/`?o=fb-*` frente a la línea base; semanas consecutivas con visitas de cada origen. | 4 resúmenes sin visitas atribuibles en un canal: dejar ese canal. Quejas de un administrador de grupo: dejar ese grupo de inmediato. |
| E3 | 4–9 | Publicar el jueves a las 19:00 rinde más que el viernes a las 9:00. | Vistas atribuidas en las 48 h siguientes, alternando la hora durante 3 semanas cada una. | Sin diferencia clara tras 6 semanas: quedarse con la hora más cómoda. |
| E4 | 3–12 | Los organizadores deportivos envían eventos y los difunden si les damos una página útil. | Eventos recibidos por el formulario; clics de inscripción por evento; vistas con referer del organizador. Éxito: al menos un organizador repite. | Tras contactar a 10 organizadores sin ningún envío: cambiar el mensaje o el canal (por ejemplo, la federación o la plataforma de inscripción). |
| E5 | 2–12 | El enlace desde la web o el perfil del negocio aporta visitas y autoridad. | Vistas de la ficha con `?o=negocio`; clics de contacto en esas fichas frente a fichas parecidas sin enlace (control). | Si tras 15 peticiones no enlaza ningún negocio: simplificar el kit o pasar a QR presencial. |
| E6 | 5–12 | El QR en el escaparate genera consultas de horario y de cómo llegar. | Vistas con `?o=qr` y clics en «cómo llegar» o «llamar» por ficha con QR. | Si 5 escaparates no generan escaneos en 6 semanas: retirar el experimento y devolver la decisión al titular. |
| E7 | 6–12 | Mostrar «Planes del finde en {municipio}» en la ficha del negocio aumenta las páginas por visita. | Proporción de visitas a fichas que continúan hacia la agenda (clic interno), antes y después **(producto)**. | Si no hay cambio en 4 semanas o empeoran los clics de contacto: retirar el bloque. |
| E8 | 8–12 | Los ayuntamientos enlazan si les publicamos la agenda con atribución. | Enlaces nuevos desde dominios `.es`/`.org` municipales (GSC, «Enlaces»); visitas con ese referer. | Sin respuesta de 3 ayuntamientos contactados: reintentar a través de las concejalías de cultura o de deportes. |

Ritmo: revisión cada lunes (15 min) y decisión «seguir / ajustar / parar» cada 4 semanas. Se anotan en una tabla simple: fecha, experimento, decisión y motivo.

## 5. Métrica norte y panel semanal mínimo

**Métrica norte: visitantes que realizan al menos una acción útil a la semana.** Cuenta cualquier clic de llamar, WhatsApp, cómo llegar, web o inscripción, en un negocio o en un evento. Mide utilidad real, no solo visitas. Sin cookies no se identifican visitantes, así que en la práctica se usa el **total semanal de acciones útiles** como aproximación [Supuesto: limitación de la analítica sin cookies].

Métrica de apoyo para la recurrencia: **vistas de la página de fin de semana de jueves a domingo**, comparadas semana a semana.

Panel semanal (una tabla y 10 minutos los lunes):

| Bloque | Indicador | Fuente |
|---|---|---|
| Norte | Acciones útiles totales, y por tipo | Analítica propia |
| Recurrencia | Vistas de fin de semana (jueves-domingo); vistas con `?o=wa-canal` | Analítica propia |
| Oferta | Eventos publicados para el próximo finde, por municipio; municipios sin ningún evento | Panel de administración |
| Frescura | Eventos con fuente revisada hace más de 14 días; eventos caducados todavía visibles (debe ser 0) | Panel de administración |
| SEO | Impresiones, clics, CTR y posición media (sitio, `/agenda*` y fichas) | Search Console |
| Demanda | Top 10 eventos más vistos; top categorías buscadas; búsquedas sin resultados por categoría | Analítica propia |
| Comunidad | Eventos y solicitudes de alta recibidos; enlaces nuevos de negocios o instituciones | Bandeja de administración; GSC |

**(Producto)**: el panel de analítica debería mostrar la comparación con la semana anterior y separar el tráfico de prueba.

## 6. Líneas rojas

- **Nada de spam:** ni mensajes privados masivos, ni añadir números a listas o canales sin consentimiento, ni publicaciones repetidas en grupos ni contra sus normas.
- **Nada de tráfico artificial:** ni bots, ni granjas de clics, ni autovisitas para inflar los rankings de «más visto». El tráfico propio y el de prueba se excluyen de las métricas.
- **Nada de reseñas ni valoraciones falsas**, ni pedir a negocios que se valoren entre ellos. No hay puntuaciones en los datos estructurados.
- **Nada de compra, intercambio masivo o redes de enlaces.** Solo enlaces que un tercero da porque le resultamos útiles.
- **Nada de scraping de Facebook o Instagram sin permiso**, ni saltarse logins, CAPTCHAs o condiciones de uso. Los carteles de redes solo se usan con el permiso del organizador, y su información queda pendiente de revisión.
- **Nada de inventar eventos, fechas, precios ni «gratis»** para rellenar la agenda o el resumen.
- **Nada de copiar textos ni imágenes de terceros sin autorización:** resumen propio, enlace a la fuente e ilustración de categoría si no hay foto autorizada.
- **Etiquetado claro:** «Patrocinado» o «Promoción» para lo promocionado, «Recomendado» para lo editorial y «Popular» solo si viene de datos reales. Lo patrocinado nunca se presenta como popular.
- La marca de verificado no implica calidad ni relación comercial (norma de `AGENTS.md`).

## 7. Riesgos y mitigaciones

| Riesgo | Mitigación |
|---|---|
| **Contenido escaso en municipios pequeños** (Venturada, El Vellón, Lozoyuela…) y páginas vacías | Agenda **regional** como página principal y municipal solo con un mínimo de eventos futuros (`noindex` por debajo). Mostrar «Cerca de {municipio}» con los municipios vecinos en lugar de un estado vacío **(producto)**. |
| **Eventos desactualizados o cancelados** que dañan la confianza | Caducidad automática; revisión de la fuente antes de cada resumen; aviso «confirma en el enlace»; indicador de frescura en el panel; marca visible de cancelado. |
| **Resumen semanal pobre** en semanas sin oferta (invierno) | Completar con contenido útil permanente: farmacias de guardia (enlace al COFM), «abierto ahora» el domingo y rutas o mercadillos recurrentes con fuente. Si no hay al menos 3 eventos, no se publica resumen. |
| **Dependencia de una sola persona** para publicar | Plantilla y botón «Copiar resumen» **(producto)**; 20 minutos por semana; se acepta saltarse alguna semana. |
| **Rechazo en grupos vecinales** por parecer publicidad | Transparencia, como máximo una publicación por semana, contenido sin promociones, pedir permiso al administrador y retirarse si hay quejas. |
| **Datos de analítica insuficientes** para decidir | Ventanas de 4 semanas; decisiones direccionales; no presentar los porcentajes de volúmenes muy bajos como concluyentes. |
| **Marca «Proximolar» poco reconocible** fuera de El Molar | Subtítulo «Agenda y guía local del norte de Madrid y Sierra Norte» en el OG y en el resumen; revisar el dominio más adelante (ver `ESTRATEGIA.md`). |
| **Canibalización o contenido escaso en SEO** al crear muchas URLs | Una URL por evento real, canonical estable en los eventos recurrentes y sin landings de combinaciones vacías (criterio ya aplicado en el directorio). |
| **Derechos de imagen** de carteles | Usar solo el cartel con permiso explícito del organizador y guardar la autorización; si no, ilustración de categoría. |
