# Flujos de n8n para la ingesta de eventos de ProxiMolar

Esta carpeta contiene tres flujos de n8n exportados en JSON que orquestan la API de ingesta del backend (`/api/ingesta/**`):

| Fichero | Disparo (Europe/Madrid) | Qué hace | Ámbito necesario |
|---|---|---|---|
| [`ingesta-programada.json`](ingesta-programada.json) | Diario 06:30 | Lista las fuentes, elige las que tocan según su frecuencia, las ejecuta una a una y deja un resumen para revisión | `EJECUTAR` |
| [`resumen-fin-de-semana.json`](resumen-fin-de-semana.json) | Jueves 18:00 | Obtiene el informe de fin de semana y deja `textoSugerido` como borrador | `LEER_INFORMES` |
| [`informe-calidad.json`](informe-calidad.json) | Lunes 08:00 | Obtiene el informe de calidad y lo formatea como texto (email opcional, **desactivado**) | `LEER_INFORMES` |

> **Estado.** Según el propietario, la versión anterior de estos tres flujos está importada en su n8n de vista previa con credencial de ámbito restringido: la ingesta programada se ejecutó completa (11 fuentes, 84 candidatos, sin errores ni publicación automática) y los dos informes respondieron bien. Los ajustes posteriores de esta carpeta (ver [`docs/N8N_PRODUCCION.md`](../docs/N8N_PRODUCCION.md) §1) **no se han probado en n8n**. Se entregan con `"active": false`. El paso a producción está en [`docs/N8N_PRODUCCION.md`](../docs/N8N_PRODUCCION.md).

## Reglas de negocio que estos flujos respetan

- **Los candidatos nunca se publican solos.** La ingesta solo crea *candidatos* pendientes de revisión en `/admin`. La publicación automática está desactivada por defecto en el backend (`INGESTA_PUBLICACION_AUTOMATICA=false`) y, aun activada, solo afecta a fuentes **verificadas, de confianza alta y marcadas a mano** por un administrador. Los flujos no cambian esa configuración ni aprueban nada.
- **El contenido externo es dato no fiable.** Títulos, descripciones y errores que vienen de las fuentes se muestran como texto; nunca se interpretan como instrucciones ni se reenvían a terceros.
- **robots.txt y lista cerrada de hosts.** La descarga la hace el backend (no n8n), que respeta `robots.txt` y solo accede a hosts de fuentes registradas. n8n no descarga páginas de terceros en estos flujos.
- **Sin credenciales de administrador.** La ingesta usa credenciales propias de ingesta con ámbitos restringidos; el backend rechaza sesiones de administrador en `/api/ingesta/**`.
- **Sin servicios de pago.** No se compran ni se contratan servicios. El único servicio externo posible es un SMTP que el propietario ya tenga, y el nodo de email viene desactivado.

## Qué NO hacen estos flujos

- No publican eventos, no aprueban candidatos ni cambian datos del catálogo.
- No envían mensajes, emails, notificaciones ni publicaciones en redes sociales a nadie (el único envío posible es el email opcional al administrador del informe de calidad, desactivado por defecto).
- No usan `POST /ingesta/candidatos` (ver «Extensión» más abajo).
- No llaman a la URL pública ni a servicios externos: solo a `PROXIMOLAR_API_URL`.
- No reintentan indefinidamente ni recorren bucles abiertos.

## 1. Requisitos en n8n

### Variables de entorno de la instancia de n8n

| Variable | Ejemplo | Uso |
|---|---|---|
| `PROXIMOLAR_API_URL` | `http://backend:8080/api` | Base de la API **en la red interna** del homelab, sin barra final |
| `GENERIC_TIMEZONE` | `Europe/Madrid` | Zona horaria por defecto de n8n (los flujos también la fijan en sus ajustes) |
| `N8N_BLOCK_ENV_ACCESS_IN_NODE` | `false` | Necesario para que las expresiones puedan leer `$env.PROXIMOLAR_API_URL`. En versiones recientes de n8n el valor por defecto es `true` |
| `PROXIMOLAR_EMAIL_ADMIN` | *(dirección del propietario)* | Solo si se activa el email opcional del informe de calidad |
| `PROXIMOLAR_EMAIL_REMITENTE` | *(remitente del SMTP propio)* | Solo si se activa el email opcional |

**Nunca uses la URL pública** (`https://api.proximolar.es/...`): la ingesta debe ir por la red interna. Si n8n y el backend no comparten red de Docker, hay que conectarlos a la misma red; no expongas `/api/ingesta` a Internet.

> **Aviso sobre Caddy.** La intención es que Caddy bloquee `/api/ingesta` en el host público, pero el `Caddyfile` del repositorio (revisado el 2026-12-10) hace `reverse_proxy backend:8080` en `api.proximolar.es` **sin ninguna regla que bloquee `/api/ingesta*`**. La API sigue exigiendo credencial Bearer, pero conviene añadir el bloqueo (p. ej. un `respond /api/ingesta* 404` antes del `reverse_proxy`) antes de crear credenciales de ingesta en producción. Este cambio no forma parte de esta entrega.

### Credenciales de ingesta (en el backend)

Un administrador las crea en el panel: `/admin/ingesta/credenciales`. El token solo se muestra una vez: cópialo directamente a n8n y no lo guardes en Git, en notas ni en los JSON.

Recomendación: **una credencial por flujo, con solo el ámbito que necesita**.

| Credencial en el backend | Ámbitos | Usada por |
|---|---|---|
| n8n ingesta programada | `EJECUTAR` | `ingesta-programada.json` |
| n8n informes | `LEER_INFORMES` | `resumen-fin-de-semana.json`, `informe-calidad.json` |

El ámbito `CANDIDATOS` solo hace falta si algún día se implementa la extensión de envío de lotes; no lo concedas mientras tanto.

### Credenciales en n8n (tipo «Header Auth»)

En n8n → *Credentials* → *Add credential* → **Header Auth**:

| Nombre en n8n | Name | Value |
|---|---|---|
| `ProxiMolar ingesta` | `Authorization` | `Bearer ` + token con ámbito `EJECUTAR` |
| `ProxiMolar ingesta (informes)` | `Authorization` | `Bearer ` + token con ámbito `LEER_INFORMES` |

Los JSON referencian estas credenciales por nombre con un id de relleno (`REEMPLAZAR_ID_CREDENCIAL_EJECUTAR`, `REEMPLAZAR_ID_CREDENCIAL_INFORMES`, `REEMPLAZAR_ID_CREDENCIAL_SMTP`). Tras importar, abre cada nodo HTTP y selecciona la credencial correcta en el desplegable; n8n guardará el id real. Si prefieres una sola credencial, selecciona la misma en todos los nodos (menos recomendable: más privilegios de los necesarios).

## 2. Importar

1. n8n → *Workflows* → *Import from File* (o pegar el JSON en el lienzo).
2. Importa los tres ficheros de esta carpeta.
3. En cada nodo HTTP (`Obtener fuentes`, `Ejecutar fuente`, `Obtener informe fin de semana`, `Obtener informe de calidad`) asigna la credencial Header Auth correspondiente.
4. Comprueba en *Workflow settings* que la zona horaria es `Europe/Madrid`.
5. Guarda. **No los actives todavía.**

## 3. Probar a mano («Execute workflow»)

Antes de probar, en el backend: al menos una fuente activa con **ingesta habilitada** por un administrador. Mejor empezar con una sola fuente de confianza.

1. Abre el flujo y pulsa **Execute workflow**. El Schedule Trigger se dispara una vez en modo manual.
2. Revisa cada nodo:
   - `Obtener fuentes`: lista de fuentes. Un `401` indica token incorrecto; `403`, ámbito insuficiente.
   - `Seleccionar fuentes que tocan hoy`: solo las fuentes cuya frecuencia lo requiere. Si sale vacío, el flujo termina ahí (normal si todas se ejecutaron recientemente).
   - `Ejecutar fuente` / `Normalizar resultado`: un resultado por fuente con `estado` `OK` o `ERROR`.
   - `Resumen para revisión` (si hubo errores o nuevos) o `Sin novedades`.
3. Comprueba en `/admin` que la ejecución aparece en el historial y que los candidatos están **pendientes**, no publicados.
4. Para los informes basta con *Execute workflow* y leer el nodo final.

Para repetir la prueba de la ingesta sin esperar, ten en cuenta que las fuentes recién ejecutadas no vuelven a «tocar» hasta pasado su intervalo; para forzar una ejecución usa la ejecución manual de administración (botón «Ejecutar ahora» en `/admin/ingesta/fuentes`, que llama a `POST /api/admin/fuentes/{id}/ejecutar`), no edites el código del flujo.

## 4. Activar

Solo después de una prueba manual correcta: abre el flujo y cambia el interruptor *Active*. Activa primero los informes (solo lectura) y después la ingesta programada. Para pararlos, desactiva el interruptor; para cortar el acceso de inmediato, revoca la credencial en `/admin`.

## 5. Detalle del flujo de ingesta programada

```
Cada día 06:30
  → Obtener fuentes (GET /ingesta/fuentes)
  → Seleccionar fuentes que tocan hoy (Code)
  → Fuentes una a una (Split In Batches, tamaño 1)
       ├─ loop → Ejecutar fuente (POST /ingesta/ejecuciones {fuenteId})
       │          → Normalizar resultado → Esperar 5 s → vuelve a «Fuentes una a una»
       └─ done → Agregar resultados → ¿Errores o nuevos?
                    ├─ sí → Resumen para revisión (Set, no envía nada)
                    └─ no → Sin novedades (NoOp)
```

Reglas de selección (días desde `ultimaEjecucion`):

| Frecuencia | Se ejecuta si |
|---|---|
| `DIARIA` | siempre |
| `SEMANAL` | `ultimaEjecucion` es `null` o han pasado más de 6 días |
| `MENSUAL` | `ultimaEjecucion` es `null` o han pasado más de 27 días |
| `IRREGULAR` | `ultimaEjecucion` es `null` o han pasado más de 2 días |

Además se omiten las fuentes con estrategia `MANUAL` (el backend las devuelve en la lista pero rechaza su ejecución con `409`) y cualquier frecuencia desconocida. Hay un tope de 40 fuentes por ejecución.

Gestión de errores:

- Todos los nodos HTTP tienen *Retry on fail* (3 intentos = 1 + 2 reintentos, 30 s entre intentos) y *continue on fail* (`onError: continueRegularOutput`), así que un fallo en una fuente no detiene las demás: queda registrado como `estado: "ERROR"` con su mensaje.
- Si falla `GET /ingesta/fuentes`, el nodo de selección lanza un error explícito y la ejecución aparece como fallida en *Executions*.
- Si **todas** las fuentes ejecutadas fallan (credencial revocada, ámbito insuficiente, backend caído), `Agregar resultados` lanza un error con el resumen y la ejecución aparece como fallida. Con fallos parciales la ejecución termina bien y el resumen lista las fuentes con error.
- En los dos flujos de informes, un fallo al obtener el informe también deja la ejecución como fallida (nodo `Marcar ejecución como fallida` en el resumen de fin de semana; error lanzado en `Preparar texto del informe` en el de calidad).
- `409` (ejecución ya en curso o ingesta no habilitada) se trata como error de esa fuente; no se insiste más allá de los reintentos.
- Sin bucles infinitos: el bucle recorre una lista finita (máximo 40 elementos) y cada vuelta consume una fuente; el flujo tiene además un tiempo máximo de ejecución de 1 hora.

## 6. Extensión documentada (no incluida): `POST /ingesta/candidatos`

Para fuentes que el backend no sabe leer, un flujo futuro de n8n podría estructurar los eventos y enviarlos en lotes:

```json
{
  "fuenteId": 12,
  "candidatos": [
    { "idExterno": "...", "titulo": "...", "descripcion": "...", "fechaInicio": "AAAA-MM-DD", "horaInicio": "HH:mm",
      "fechaFin": "AAAA-MM-DD", "horaFin": "HH:mm", "lugar": "...", "direccion": "...", "gratuito": true,
      "precio": "...", "organizador": "...", "url": "https://..." }
  ]
}
```

- Máximo 200 candidatos por lote; `titulo` obligatorio; `url` solo `https`.
- Requiere una credencial distinta con ámbito `CANDIDATOS`.
- Los candidatos recibidos pasan por la misma limpieza y deduplicación que los descargados y quedan **pendientes de revisión**.
- Esa descarga la haría n8n, no el backend: habría que respetar igualmente `robots.txt`, las condiciones de uso de la fuente y no inventar datos (campos desconocidos → `null`). No se incluye por defecto por ese motivo.

## 7. Riesgos y limitaciones conocidos

- **No verificados en n8n real.** Las versiones de nodo usadas son supuestos (ver abajo); n8n puede pedir actualizar algún nodo al importar.
- **Espera entre reintentos.** Algunas versiones de n8n limitan *Wait Between Tries* a 5000 ms en la interfaz y/o en el motor; si es así, la espera efectiva será 5 s en lugar de 30 s. Compruébalo en el nodo tras importar.
- **Reintentar un POST de ejecución.** Si la primera petición expira por tiempo pero el backend la completa, el reintento puede recibir `409` (ejecución en curso) o lanzar una segunda ejecución si la primera ya terminó. No duplica candidatos (el backend deduplica), pero puede dejar dos ejecuciones en el historial.
- **Acceso a `$env`.** Si `N8N_BLOCK_ENV_ACCESS_IN_NODE` está a `true`, las URLs se resuelven vacías y las peticiones fallan.
- **Datos del resumen.** El resumen incluye nombres de fuentes y mensajes de error; no contiene datos personales, pero quien tenga acceso a n8n podrá leerlos en el historial de ejecuciones.
- **Ejecuciones solapadas.** n8n no impide que una ejecución manual («Execute workflow») coincida con la programada, ni que dos copias activas del mismo flujo se disparen a la vez. El backend lo frena por fuente (`409` si hay una ejecución `EN_CURSO` de menos de 10 minutos) y deduplica candidatos, pero el resumen mostrará esos `409` como errores. No pruebes a mano entre 06:25 y 07:30 y no tengas activas dos copias del mismo flujo.
- **Email opcional.** Si se activa, envía el informe solo a `PROXIMOLAR_EMAIL_ADMIN` usando el SMTP del propietario (credencial SMTP `SMTP administrador ProxiMolar` en n8n). No debe apuntarse a listas ni a terceros.

## Supuestos sobre versiones de nodos

| Nodo | Tipo | typeVersion |
|---|---|---|
| Schedule Trigger (expresión cron) | `n8n-nodes-base.scheduleTrigger` | 1.2 |
| HTTP Request | `n8n-nodes-base.httpRequest` | 4.2 |
| Loop Over Items / Split In Batches | `n8n-nodes-base.splitInBatches` | 3 (salida 0 = *done*, salida 1 = *loop*) |
| Wait | `n8n-nodes-base.wait` | 1.1 |
| Code | `n8n-nodes-base.code` | 2 |
| Edit Fields (Set) | `n8n-nodes-base.set` | 3.4 |
| If | `n8n-nodes-base.if` | 2 |
| No Operation | `n8n-nodes-base.noOp` | 1 |
| Stop and Error | `n8n-nodes-base.stopAndError` | 1 |
| Send Email | `n8n-nodes-base.emailSend` | 2.1 |

Los nodos HTTP llevan a la vez `onError: "continueRegularOutput"` (formato actual) y `continueOnFail: true` (formato antiguo) para que el comportamiento sea el mismo en versiones anteriores de n8n.
