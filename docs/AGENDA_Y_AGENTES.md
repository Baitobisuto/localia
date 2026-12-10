# Agenda y agentes

Estado: código completo (hitos C y D), **no desplegado**. La agenda nace vacía: V15 no inserta eventos y ningún evento se ha
publicado. No se ha ejecutado ninguna ingesta real ni se ha contactado con ninguna fuente desde este entorno.

## 1. Reglas de publicación de eventos

1. Un evento solo se publica con **fuente** (URL https) y **fecha de consulta** (lo exige la base de datos).
2. Fechas y horas tal como las anuncia la fuente, en hora de Madrid. Si la fuente no da la hora, se deja vacía (no se inventa).
3. Precio: «gratuito», un texto de precio de la fuente, o «no consta». Nunca se deduce.
4. Imagen solo si hay derechos (propia, cedida o con licencia), con crédito.
5. Cancelado, aplazado o con nueva fecha: se cambia el **estado** (no se borra) y se muestra el aviso; la fecha anterior se conserva.
6. Los eventos pasados salen solos de la agenda; su página queda con el aviso «ya se celebró».
7. `.ics`, Google Calendar, WhatsApp (`?o=whatsapp`) y el JSON-LD `Event` usan solo datos verificados.
8. Una página de agenda se indexa solo con al menos 3 eventos próximos (`UMBRAL_INDEXACION_AGENDA`).

## 2. De dónde llegan los eventos

| Origen | Cómo entra | Qué pasa después |
|---|---|---|
| Manual | `/admin/eventos/nuevo` | Borrador → publicar |
| Público | `/agenda/enviar` (`POST /api/solicitudes-evento`, con límite de abuso y consentimiento) | Candidato `PUBLICO` pendiente; el contacto solo se ve en el panel |
| Ingesta | n8n o «Ejecutar ahora» en el panel → `IngestaService` | Candidatos `INGESTA` pendientes |

Aprobar un candidato (`/admin/ingesta`) **crea un borrador**; publicarlo es otro paso manual en Agenda.

## 3. Proceso de ingesta

1. Solo fuentes **activas con ingesta habilitada** (ninguna lo está tras V16) y estrategia automática (`ICAL`,
   `API_WORDPRESS_EVENTOS`, `RSS`, `HTML`). Las `MANUAL` (redes sociales, PDF, webs sin estructura) se revisan a mano.
2. `ClienteHttpSeguro` descarga: solo http/https, puertos 80/443, sin credenciales en la URL, host dentro de la **lista cerrada**
   de hosts de las fuentes registradas, todas las IP resueltas públicas (bloquea redes privadas, loopback, metadatos de nube,
   CGNAT, IPv6 local), como máximo 3 redirecciones revalidadas, 2 MB, respeta `robots.txt` y se identifica como
   `ProxiMolarAgenda/1.0 (+https://proximolar.es)`. Riesgo residual: *DNS rebinding* entre validación y conexión (documentado).
3. `ExtractorEventos` interpreta iCalendar, la API de The Events Calendar (WordPress), RSS (parser sin DTD ni entidades externas)
   y bloques JSON-LD `schema.org/Event` de páginas HTML. Todo el texto es **dato no fiable**: se quitan etiquetas, caracteres de
   control y de dirección, se recorta y **nunca se interpreta como instrucciones** (un título que diga «ignora las instrucciones…» se
   guarda como texto para revisión humana; hay un test que lo comprueba).
4. Deduplicación: id externo por fuente, huella SHA-256 (título normalizado + fecha + municipio o fuente) y coincidencia con
   eventos ya registrados del mismo municipio y día. Se descartan eventos pasados y a más de 2 años.
5. Calidad 0–100 con avisos («sin hora», «sin lugar», «sin fecha: revisa el enlace»…).
6. Cada ejecución queda en `ejecucion_ingesta` (también los errores); la fuente acumula errores consecutivos.

**Limitaciones conocidas**: las fuentes `HTML` solo producen candidatos si la página incluye JSON-LD `Event`; muchas webs municipales
no lo hacen y darán 0 candidatos (se revisan a mano). Los RSS son noticias: dan titular y enlace **sin fecha de evento** (calidad baja,
revisión manual obligatoria).

### Publicación automática (desactivada)

Solo ocurriría si se cumplen **todas**: `INGESTA_PUBLICACION_AUTOMATICA=true` en el servidor (por defecto `false`), la fuente tiene
marcada «permitir publicación automática» (requiere ingesta habilitada, fuente verificada y confianza ALTA; lo impone también un
CHECK en la base de datos), y el candidato tiene municipio, fecha, lugar, enlace original, estado PROGRAMADO y calidad ≥ 80. Queda
auditado como `PUBLICAR_EVENTO_AUTOMATICO`. Recomendación: no activarla hasta tener semanas de revisión manual sin errores.

## 4. Fuentes registradas (V16)

35 fuentes investigadas el 2026-12-10 (`datos/fuentes-eventos-2026-12.json`, con evidencia y restricciones de cada una): 16 HTML,
11 RSS, 6 manuales y 2 API de WordPress. 31 marcadas como verificadas (la URL respondía con acceso público y sin login en esa fecha;
no es una certificación) y 4 sin verificar. Confianza: 30 ALTA, 4 MEDIA, 1 BAJA. 27 son de los 12 municipios del ámbito y 8 comarcales o
regionales (turismo, Comunidad de Madrid, federaciones deportivas). Ninguna tiene la
ingesta habilitada. Algunas webs municipales tenían spam inyectado: está anotado en sus restricciones y no deben usarse como enlace
de autoridad.

## 5. Agentes especializados utilizados en la fase 4

Solo se citan agentes que se ejecutaron de verdad en esta sesión de trabajo:

| Agente | Para qué | Resultado |
|---|---|---|
| Plan | Revisión de arquitectura del hito A | Decisiones de `ARQUITECTURA.md` §3 |
| Trend Researcher | Investigación de fuentes de eventos de los 12 municipios | `datos/fuentes-eventos-2026-12.json` → V16 |
| SEO Specialist | SEO regional de municipios y agenda | `docs/SEO_REGIONAL.md` |
| Growth Hacker | Plan de crecimiento regional sin monetización | `docs/CRECIMIENTO.md` |
| Workflow Architect | Flujos de n8n | `n8n/*.json`, `n8n/README.md` y la sección siguiente |
| Application Security Engineer | Revisión de seguridad independiente (hito F) | `docs/SEGURIDAD.md` §Fase 4 |

Los «agentes» de la plataforma en producción son únicamente los flujos de n8n de abajo: **no están desplegados ni activos**.

## Flujos de n8n

Flujos exportables de n8n que orquestan la API de ingesta (`/api/ingesta/**`) por la red interna. Se entregan con `"active": false`. El propietario los importó y probó en su n8n de vista previa (ingesta completa sin errores ni publicación automática; informes correctos); los ajustes posteriores del repositorio no se han probado en n8n. Paso a producción: [`N8N_PRODUCCION.md`](N8N_PRODUCCION.md). Ninguno publica eventos ni envía mensajes a terceros: los candidatos quedan pendientes de revisión manual en `/admin`.

- [`n8n/ingesta-programada.json`](../n8n/ingesta-programada.json): diario 06:30; ejecuta, una a una, las fuentes que tocan según su frecuencia y deja un resumen para revisión (ámbito `EJECUTAR`).
- [`n8n/resumen-fin-de-semana.json`](../n8n/resumen-fin-de-semana.json): jueves 18:00; deja `textoSugerido` como borrador para publicar a mano (ámbito `LEER_INFORMES`).
- [`n8n/informe-calidad.json`](../n8n/informe-calidad.json): lunes 08:00; informe de calidad con email opcional al administrador, desactivado (ámbito `LEER_INFORMES`).
- [`n8n/README.md`](../n8n/README.md): importación, credenciales, variables de entorno, pruebas manuales, activación, riesgos y qué no hacen los flujos.
