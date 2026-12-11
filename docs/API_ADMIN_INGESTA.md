# API del panel: fuentes, ejecuciones y candidatos (fase final)

Contrato para el frontend del panel (`/admin/ingesta/**`). Todas las rutas van bajo `/api/admin` y requieren
`Authorization: Bearer <token de sesión de administrador>`. El filtro propio `AutorizacionApiFilter` aplica la autorización
en el backend.

**Los ejemplos JSON son ficticios** (nombres, URL e ids de ejemplo con `example.org`): no describen fuentes ni eventos reales.

Errores (formato común): `{"codigo": "...", "mensaje": "..."}`.

| HTTP | codigo | Cuándo |
|---|---|---|
| 400 | `SOLICITUD_INVALIDA` | Validación: parámetros fuera de rango, más ids de los permitidos, falta el motivo o la confirmación, regla de negocio |
| 401 | `NO_AUTENTICADO` | Sin sesión o sesión caducada |
| 403 | `CAMBIO_CONTRASENA_OBLIGATORIO` | Debe cambiar la contraseña antes de operar |
| 404 | `RECURSO_NO_ENCONTRADO` | La fuente o el candidato no existen |
| 409 | `CONFLICTO` | Estado incompatible (aprobar un candidato no pendiente, ejecución en curso, ingesta no habilitada) |

## Compatibilidad con el frontend actual

Todo es **aditivo**. Los endpoints que usa hoy el panel (`ingesta/page.tsx`, `fuentes/page.tsx`, `ejecuciones/page.tsx`,
`acciones.ts`) siguen funcionando sin cambios:

- `GET /fuentes` sigue devolviendo un **array** con los mismos campos, más campos nuevos al final.
- `GET /candidatos?estado=&origen=&pagina=&tamano=` admite los mismos parámetros y añade filtros opcionales. La respuesta
  añade `sugerencias`, `evidencia` y `faltan`.
- `GET /ejecuciones-ingesta` añade el parámetro opcional `fuenteId` y campos nuevos.
- `POST /candidatos/{id}/aprobar` acepta además un `fechaInicio` opcional.
- `PUT /fuentes/{id}` mantiene el cuerpo, pero **habilitar la ingesta ahora exige** una fuente verificada y sin riesgo de
  seguridad anotado (antes solo exigía que fuera activa y no manual). Si no se cumple, responde 400 con el motivo. El campo
  `bloqueoHabilitacion` de cada fuente permite avisar antes de enviar.

Cambios recomendados en `frontend/src/lib/tipos-admin.ts` (solo añadir campos):

```ts
export type EstadisticasFuente = { ejecuciones: number; recibidos: number; candidatosNuevos: number; duplicados: number; descartados: number;
  publicados: number; ejecucionesConError: number; candidatosPendientes: number; candidatosAprobados: number; candidatosRechazados: number;
  ultimoResultadoDetalle: "OK" | "SIN_CANDIDATOS" | "ERROR" | "NUNCA" | null; ultimaDuracionMs: number | null;
  ejecucionesRecientesSinCandidatos: number; ejecucionesRecientesConsideradas: number };
// FuenteEventoAdmin += { estrategiaEtiqueta: string; estadoIngesta: "HABILITADA" | "DESHABILITADA" | "INACTIVA" | "SOLO_MANUAL";
//   estadoIngestaEtiqueta: string; tieneRestricciones: boolean; riesgoSeguridad: boolean; bloqueoHabilitacion: string | null;
//   salud: "CORRECTA" | "IMPRODUCTIVA" | "CON_ERRORES" | "SIN_EJECUTAR"; saludEtiqueta: string; improductiva: boolean; estadisticas: EstadisticasFuente }
// EjecucionAdmin += { origenTipo: "AUTOMATIZACION" | "MANUAL" | "OTRO"; origenLegible: string; origenDetalle: string;
//   duracionMs: number | null; resultadoDetalle: "OK" | "SIN_CANDIDATOS" | "ERROR" | "EN_CURSO" }
// CandidatoAdmin += { sugerencias: SugerenciasCandidato; evidencia: EvidenciaExtraccion; faltan: string[] }
export type SugerenciasCandidato = { clasificacion: string | null; clasificacionEtiqueta: string; motivoClasificacion: string | null;
  municipioSugeridoId: number | null; municipioSugerido: string | null; categoriaSugeridaId: number | null; categoriaSugerida: string | null;
  fechaDetectada: string | null };
export type EvidenciaExtraccion = { urlOriginal: string | null; urlFuente: string | null; estrategia: string | null;
  fechaPublicacionOrigen: string | null; fragmento: string | null; ejecucionId: number | null };
export type ResultadoMasivo = { solicitados: number; correctos: number; fallidos: number;
  resultados: { id: number; correcto: boolean; mensaje: string; eventoId: number | null }[] };
```

Etiquetas que debe usar la interfaz:

- Los candidatos **no son eventos**: «candidatos nuevos», «recibidos», «duplicados», «descartados».
- «Publicados» solo existe si un día se activa la publicación automática, que está desactivada por defecto.
- La estrategia («cómo se extrae») y el estado de ingesta («si la ingesta programada la consulta») se muestran por separado.

## Fuentes

### `GET /fuentes`

Contrato original: un array con todas las fuentes, ordenadas por nombre. Ahora cada fuente lleva también su estado y sus
estadísticas, calculados con 3 consultas agrupadas para toda la lista (sin N+1).

### `GET /fuentes/busqueda`

Listado paginado con filtros. Todos los parámetros son opcionales.

| Parámetro | Valores |
|---|---|
| `q` | Texto (≤ 100) en el nombre o la URL |
| `municipioId` | Id del municipio. `0` = fuentes comarcales o regionales (sin municipio) |
| `estrategia` | `ICAL`, `API_WORDPRESS_EVENTOS`, `RSS`, `HTML`, `MANUAL` |
| `confianza` | `ALTA`, `MEDIA`, `BAJA` |
| `verificada` | `true`, `false` |
| `ingesta` | `true` (habilitada), `false` (deshabilitada) |
| `resultado` | `OK` (la última ejecución aportó candidatos nuevos), `SIN_CANDIDATOS` (la última terminó bien con 0 nuevos), `ERROR`, `NUNCA` |
| `pagina`, `tamano` | Por defecto 0 y 25; `tamano` entre 1 y 100 |

Respuesta (`Pagina<FuenteAdmin>`), ejemplo ficticio:

```json
{
  "elementos": [{
    "id": 101, "nombre": "Noticias de ejemplo (RSS)", "municipioId": 1, "municipio": "Municipio de ejemplo", "tipo": "WEB_MUNICIPAL",
    "grupo": "EVENTOS", "url": "https://example.org/noticias/", "estrategia": "RSS", "urlFeed": "https://example.org/feed/",
    "frecuencia": "SEMANAL", "confianza": "ALTA", "restricciones": "Aviso legal de ejemplo (contenido no revisado).", "evidencia": "Ejemplo",
    "verificada": true, "fechaRevision": "2026-12-10", "activa": true, "ingestaHabilitada": true, "publicacionAutomatica": false,
    "ultimaEjecucion": "2026-12-10T06:31:02Z", "ultimoResultado": "OK", "erroresConsecutivos": 0,
    "estrategiaEtiqueta": "RSS de noticias", "estadoIngesta": "HABILITADA", "estadoIngestaEtiqueta": "Ingesta habilitada",
    "tieneRestricciones": true, "riesgoSeguridad": false, "bloqueoHabilitacion": null,
    "salud": "IMPRODUCTIVA", "saludEtiqueta": "Improductiva: sin candidatos nuevos en las últimas ejecuciones", "improductiva": true,
    "estadisticas": { "ejecuciones": 6, "recibidos": 60, "candidatosNuevos": 9, "duplicados": 51, "descartados": 0, "publicados": 0,
      "ejecucionesConError": 0, "candidatosPendientes": 4, "candidatosAprobados": 2, "candidatosRechazados": 3,
      "ultimoResultadoDetalle": "SIN_CANDIDATOS", "ultimaDuracionMs": 812,
      "ejecucionesRecientesSinCandidatos": 5, "ejecucionesRecientesConsideradas": 5 }
  }],
  "pagina": 0, "tamano": 25, "total": 1, "totalPaginas": 1
}
```

Reglas de los campos calculados:

- **`salud`**:
  - `CON_ERRORES` si `erroresConsecutivos` > 0;
  - `SIN_EJECUTAR` si nunca se ha ejecutado;
  - `IMPRODUCTIVA` si sus últimas 3 a 5 ejecuciones terminadas no aportaron ningún candidato nuevo;
  - `CORRECTA` en el resto de casos.
- **`bloqueoHabilitacion`**: motivo por el que no se podría habilitar la ingesta (null si se puede o si ya está habilitada).
  Bloquean la habilitación:
  - una fuente inactiva;
  - la estrategia `MANUAL`;
  - que falte la URL del feed;
  - una fuente sin verificar;
  - **`riesgoSeguridad`**: «RIESGO» en las restricciones, o menciones de web comprometida o de un certificado TLS incorrecto.

### `GET /fuentes/{id}?tamano=10`

`{"fuente": FuenteAdmin, "ejecuciones": Pagina<EjecucionAdmin>}`, con la primera página del historial de esa fuente. 404 si
no existe.

### `GET /fuentes/{id}/ejecuciones?pagina=0&tamano=25`

`Pagina<EjecucionAdmin>` de esa fuente, la más reciente primero.

### `POST /fuentes/masivo`

Cuerpo:

```json
{ "ids": [101, 102, 103], "accion": "HABILITAR_INGESTA" }
```

- `accion`: `HABILITAR_INGESTA`, `DESHABILITAR_INGESTA` o `CAMBIAR_FRECUENCIA`. Esta última exige
  `"frecuencia": "DIARIA" | "SEMANAL" | "MENSUAL" | "IRREGULAR"`.
- `ids`: de 1 a **100**. Los repetidos se ignoran.
- Cada fuente se valida con la misma regla que la edición individual. Las que no la cumplen no cambian y se informan. Cada
  cambio queda auditado por fuente (`EDITAR_FUENTE_EVENTOS`, «… (operación masiva)»).
- Deshabilitar la ingesta retira también la publicación automática, por la restricción CHECK de V16.

Respuesta 200 (ejemplo):

```json
{ "solicitados": 3, "correctos": 1, "fallidos": 2, "resultados": [
  { "id": 101, "correcto": true, "mensaje": "Ingesta habilitada", "eventoId": null },
  { "id": 102, "correcto": false, "mensaje": "Tiene un riesgo de seguridad anotado (spam, posible compromiso o TLS): resuélvelo y actualiza las restricciones antes de habilitarla", "eventoId": null },
  { "id": 103, "correcto": false, "mensaje": "Fuente de revisión manual: no admite ingesta automática", "eventoId": null } ] }
```

400 si falta `frecuencia` con `CAMBIAR_FRECUENCIA`, si hay más de 100 ids o si la acción no es válida.

### Sin cambios de contrato

- `POST /fuentes`
- `PUT /fuentes/{id}` (con la nueva regla de habilitación).
- `POST /fuentes/{id}/ejecutar`: el detalle de auditoría dice ahora «N candidatos nuevos».

## Ejecuciones

### `GET /ejecuciones-ingesta?pagina=0&tamano=25[&fuenteId=101]`

Ejemplo de `EjecucionAdmin`:

```json
{ "id": 9001, "fuenteId": 101, "fuente": "Noticias de ejemplo (RSS)", "iniciadaPor": "credencial:N8n_Ejemplo",
  "iniciadaEn": "2026-12-10T06:31:01Z", "finalizadaEn": "2026-12-10T06:31:02Z", "estado": "OK",
  "recibidos": 10, "nuevos": 0, "duplicados": 10, "descartados": 0, "publicados": 0, "error": null,
  "origenTipo": "AUTOMATIZACION", "origenLegible": "Automatización (n8n)", "origenDetalle": "credencial:N8n_Ejemplo",
  "duracionMs": 812, "resultadoDetalle": "SIN_CANDIDATOS" }
```

- **Ejecución manual**:
  - `origenTipo` es `MANUAL`;
  - `origenLegible` es «Manual — <nombre visible del administrador>» (o su usuario, si no tiene nombre);
  - `origenDetalle` es `admin:<usuario>`.
- **Seguridad**: `origenDetalle` e `iniciadaPor` contienen el **nombre** de la credencial o del usuario, nunca un token, hash
  ni secreto. Para mostrar, usar `origenLegible`; `origenDetalle` va en el detalle o en un tooltip.
- **Etiquetas recomendadas**: «Recibidos», «Candidatos nuevos», «Duplicados», «Descartados (pasados o sin título)»,
  «Publicados automáticamente» y «Duración».

## Candidatos

### `GET /candidatos`

Todos los parámetros son opcionales y los dos primeros son los de antes.

| Parámetro | Valores |
|---|---|
| `estado` | `PENDIENTE` (por defecto), `APROBADO`, `RECHAZADO`, `DUPLICADO`, `CADUCADO`; cualquier otro valor = todos |
| `origen` | `INGESTA`, `PUBLICO`; vacío = todos |
| `q` | Texto (≤ 100) en el título, el lugar o el organizador |
| `municipioId` | Id del municipio. `0` = sin municipio asignado |
| `fuenteId` | Id de la fuente |
| `desde`, `hasta` | `AAAA-MM-DD`, sobre la fecha del evento. Con rango, se excluyen los candidatos sin fecha |
| `calidadMin`, `calidadMax` | 0–100 |
| `clasificacion` | `PROXIMO_EVENTO`, `EVENTO_PASADO`, `AVISO_ADMINISTRATIVO`, `NOTICIA_GENERAL`, `FUERA_DE_AREA`, `REVISION_MANUAL` o `SIN_CLASIFICAR` |
| `falta` | `FECHA`, `LUGAR`, `MUNICIPIO` |
| `pagina`, `tamano` | 0 y 25 por defecto; `tamano` como máximo 100 |

Orden: fecha del evento ascendente (sin fecha al final) y después los más recientes. Ejemplo de `CandidatoAdmin`, ficticio, con
los campos existentes resumidos:

```json
{ "id": 5001, "origen": "INGESTA", "fuenteId": 102, "fuente": "Agenda de ejemplo (API)", "titulo": "Excursión a Torrejón de Ardoz (ejemplo)",
  "descripcion": null, "municipioId": null, "municipio": null, "fechaInicio": "2026-12-20", "horaInicio": null, "fechaFin": null, "horaFin": null,
  "lugar": null, "direccion": null, "gratuito": null, "precio": null, "organizador": null, "urlOriginal": "https://example.org/excursion",
  "estadoEvento": "PROGRAMADO", "calidad": 45,
  "avisos": "Sin hora · Sin lugar · Sin municipio confirmado: indícalo al aprobar · Menciona Torrejón de Ardoz (fuera del ámbito): comprueba dónde se celebra antes de asignar municipio",
  "estado": "PENDIENTE", "motivoRevision": null, "eventoId": null, "contactoNombre": null, "contactoEmail": null,
  "recibidoEn": "2026-12-10T06:31:02Z", "revisadoEn": null, "revisadoPor": null,
  "sugerencias": { "clasificacion": "FUERA_DE_AREA", "clasificacionEtiqueta": "Fuera del área geográfica",
    "motivoClasificacion": "El texto menciona Torrejón de Ardoz, municipio fuera del ámbito de la agenda",
    "municipioSugeridoId": null, "municipioSugerido": null, "categoriaSugeridaId": null, "categoriaSugerida": null, "fechaDetectada": null },
  "evidencia": { "urlOriginal": "https://example.org/excursion", "urlFuente": "https://example.org/agenda/", "estrategia": "API_WORDPRESS_EVENTOS",
    "fechaPublicacionOrigen": null, "fragmento": "Torrejón de Ardoz", "ejecucionId": 9002 },
  "faltan": ["HORA", "LUGAR", "MUNICIPIO"] }
```

**Datos extraídos frente a sugerencias.** Los campos de primer nivel (`titulo`, `fechaInicio`, `lugar`…) son los datos
extraídos de la fuente. `municipio` es el asignado: el de la fuente, salvo que haya una incoherencia geográfica, en cuyo caso
queda null. `sugerencias` son deducciones del clasificador y **nunca se aplican solas** (única excepción: la aprobación masiva, confirmada expresamente, usa la categoría sugerida si existe y, si no, la `categoriaId` indicada). En concreto, `fechaDetectada` es una
fecha mencionada en el texto, por ejemplo en un RSS. **No es `fechaInicio`**: hay que comprobarla en el enlace original.
`evidencia.fechaPublicacionOrigen` es la fecha del artículo (`pubDate`), no la del evento.

Valores de `evidencia.estrategia`:

- la estrategia de la fuente;
- `LOTE_N8N`, si los candidatos los envió n8n;
- `ENVIO_PUBLICO`, si es una propuesta pública.

Los candidatos anteriores a V18 tienen `clasificacion: null` («Sin clasificar») hasta que se reclasifican.

Reglas de clasificación, deterministas y sin IA:

1. **Aviso administrativo**: el titular tiene una palabra de trámite (pleno, licitación, convocatoria, subvención, nevadas,
   obras…) y ninguna de actividad.
2. **Fuera del área**: el texto menciona un municipio conocido fuera del ámbito; «Madrid» no cuenta. El candidato queda sin
   municipio.
3. **Municipio distinto del de la fuente**: si el texto menciona otro municipio del ámbito y no el de la fuente, queda en
   **revisión manual**, con el municipio sugerido y sin municipio asignado.
4. **Fecha estructurada de la fuente**: si ya pasó, **evento pasado**; si no, **próximo evento**.
5. **Sin fecha estructurada**:
   - si la fecha detectada en el texto ya pasó, **evento pasado**;
   - si hay una fecha detectada o palabras de actividad, **revisión manual**;
   - si no, **noticia general**.
6. **Categoría sugerida**: solo cuando el titular coincide con una única categoría.

### `POST /candidatos/rechazo-masivo`

```json
{ "ids": [5001, 5002], "motivo": "Aviso administrativo, no es un evento" }
```

- `ids`: de 1 a **100**.
- `motivo`: obligatorio, como máximo 300 caracteres. Se guarda en `motivoRevision` de cada candidato.
- Solo se rechazan los candidatos `PENDIENTE`; los demás se informan.
- Cada rechazo se audita (`REVISAR_CANDIDATO`).

Respuesta: `ResultadoMasivo`.

### `POST /candidatos/aprobacion-masiva`

Crea **solo borradores**: nunca publica.

```json
{ "ids": [5003, 5004], "confirmacion": true, "categoriaId": 17 }
```

- `confirmacion` debe ser `true`; si no, responde 400.
- `ids`: de 1 a **25**.
- `categoriaId` es opcional. Se usa en los candidatos sin categoría sugerida; si falta, esos candidatos fallan.
- Cada candidato se valida y se crea en su propia transacción. Fallan los que:
  - no están pendientes;
  - no tienen fecha;
  - tienen una fecha ya pasada;
  - no tienen municipio asignado;
  - el clasificador no ha marcado como «próximo evento». Los candidatos sin clasificar (anteriores a V18) se rechazan con «Sin clasificar»: hay que reclasificarlos antes.
- Los que fallan llevan su motivo y no afectan a los demás.

Respuesta (ejemplo):

```json
{ "solicitados": 2, "correctos": 1, "fallidos": 1, "resultados": [
  { "id": 5003, "correcto": true, "mensaje": "Borrador de evento #321", "eventoId": 321 },
  { "id": 5004, "correcto": false, "mensaje": "Sin fecha de evento: compruébala en el enlace original y apruébalo individualmente", "eventoId": null } ] }
```

### `POST /candidatos/{id}/aprobar` (ampliado)

```json
{ "municipioId": 1, "categoriaId": 17, "fechaInicio": "2026-12-19" }
```

- `fechaInicio` es opcional. Sirve para aprobar un candidato sin fecha estructurada (por ejemplo, de RSS) después de
  **comprobarla** en el enlace original.
- Sin `fechaInicio`, se usa la del candidato; si el candidato tampoco tiene fecha, responde 400.
- Siempre crea un BORRADOR.
- La interfaz puede precargar `municipioId`, `categoriaId` y `fechaInicio` con las sugerencias, pero el administrador debe
  confirmarlas.

### `POST /candidatos/reclasificar`

**Reprocesa** los 500 candidatos de ingesta `PENDIENTE` más recientes, en orden de antigüedad (del más antiguo al más reciente). No descarga nada:

- vuelve a leer en el texto guardado las fechas, horas y lugar (ver `docs/INGESTA_CALIDAD.md`) y, si no hay fecha
  estructurada, los copia al candidato con la marca `+TEXTO` / `+LUGAR` en `evidencia.estrategia`;
- recalcula la clasificación, las sugerencias, los avisos y la calidad, y **retira el municipio** si detecta una
  incoherencia geográfica;
- marca como `DUPLICADO` los **equivalentes** (motivo «Equivalente al candidato #N (reproceso)»); se conserva el más
  completo y, a igualdad, el más antiguo. No borra nada;
- es idempotente: lo leído del texto se recalcula desde los datos originales en cada reproceso;
- **no toca** candidatos aprobados, rechazados ni eventos.

Queda auditado (`RECLASIFICAR_CANDIDATOS`). Respuesta (números de ejemplo):
`{"reclasificados": 84, "conFecha": 20, "duplicados": 3}`. El campo `reclasificados` se mantiene por compatibilidad.

## Rendimiento (homelab de 4 CPU y 7 GiB)

- **Listados**: todos están paginados, con `tamano` como máximo 100.
- **Carga de relaciones**: fuente y municipio se cargan en la misma consulta con `@EntityGraph`. Los nombres de las
  sugerencias salen de dos tablas pequeñas, una consulta por petición.
- **Totales por fuente**: tres consultas agrupadas por página. Las «últimas 5 ejecuciones» se obtienen con una función de
  ventana sobre `ix_ejecucion_ingesta_fuente`.
- **Índices nuevos (V18)**: `candidato_evento (clasificacion, estado)` y `(fuente_id, estado)`.
- **Búsqueda de texto**: `LIKE` en minúsculas sobre tablas de cientos de filas. Si crecieran mucho, se valoraría `pg_trgm`.
- **Límites de las operaciones**:
  - operaciones masivas de fuentes y rechazo masivo: 100 ids;
  - aprobación masiva: 25 ids;
  - reclasificación: 500 candidatos.

## Analítica: cambios de esta fase (sin cambio de contrato)

- **`GET /api/admin/campanas`**: los campos no cambian (`impresiones`, `interacciones`). `interacciones` cuenta ahora
  **solo pulsaciones**: llamar, WhatsApp, cómo llegar, web, inscripción y compartir. Antes sumaba también las vistas de
  página o de ficha atribuidas a la campaña, con doble conteo.
- **Vistas desde una campaña**: el repositorio calcula ya el total (`MetricaRepository.resultadosCampanas`, tercer valor) y
  admite un rango de fechas. Para mostrarlas hay que añadir un campo `vistas` a `CampanaAdminDto` en `AdminCampanaService`;
  no se ha hecho en esta fase.
- **`GET /api/admin/analitica`**: `porDia[].vistas` y `origenes` ya no suman dos veces la misma ficha (VISTA_PAGINA +
  VISTA_COMERCIO). Sin filtro de municipio cuentan las páginas vistas; con filtro de municipio, las vistas atribuidas
  (ficha, evento o guía), porque VISTA_PAGINA no lleva municipio.
- **Intervalo de los informes**: como máximo 366 días contando ambos extremos. Antes se aceptaban 367.
