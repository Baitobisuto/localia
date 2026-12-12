# n8n: paso de vista previa a producción

Procedimiento para el propietario. **Nada de esto se ha ejecutado desde el repositorio**: no se ha tocado la instancia de n8n, sus
flujos importados ni sus credenciales, ni ningún flujo o credencial de IAZUM. Se usa la **misma instancia de n8n** (no se crea otra).

Punto de partida (validado por el propietario): los tres flujos están importados en el n8n de vista previa con credencial de ámbito
restringido; la ingesta programada se ejecutó completa (11 fuentes, 84 candidatos, sin errores, sin publicación automática) y los
endpoints de informe respondieron bien.

## 1. Diferencias entre lo importado y los JSON actuales del repositorio

Cambios mínimos hechos tras la revisión de la fase final (**no probados en n8n**). Ninguno cambia endpoints, ámbitos, horarios ni la
selección de fuentes por frecuencia, así que **reimportar es opcional**: los flujos ya importados siguen siendo válidos.

| Flujo | Cambio | Motivo |
|---|---|---|
| Ingesta programada | `Agregar resultados`: textos «Candidatos nuevos pendientes de revisión», «Elementos leídos», «Duplicados ignorados», aviso explícito de que los candidatos no son eventos publicados y hora indicada como de Madrid | Que el resumen no pueda leerse como «eventos nuevos» |
| Ingesta programada | `Agregar resultados` lanza un error si **todas** las fuentes ejecutadas fallan | Antes una credencial revocada o un backend caído daban una ejecución «correcta» llena de errores |
| Resumen fin de semana | `numeroEventos` ya no cuenta los cancelados; nuevos `numeroCancelados` y `numeroAplazados`; instrucciones que recuerdan que `candidatosPendientes` no se anuncian | El texto del backend omite los cancelados pero el recuento los incluía, y no marca los aplazados |
| Resumen fin de semana | Nuevo nodo `Marcar ejecución como fallida` (Stop and Error) tras `Error al obtener el informe` | El fallo quedaba como ejecución correcta |
| Informe de calidad | Fechas de «última ejecución» en hora de Madrid (antes ISO en UTC), fecha del informe y error lanzado si no se obtiene el informe | Exactitud horaria y fallo visible |

## 2. Cambios mínimos exactos para producción

| # | Qué | Vista previa (hoy) | Producción |
|---|---|---|---|
| 1 | URL base del backend | `PROXIMOLAR_API_URL` = backend de vista previa | `PROXIMOLAR_API_URL=http://backend:8080/api` (red interna del homelab, sin barra final). **Nunca** `https://api.proximolar.es` |
| 2 | Credencial de ejecución | token de vista previa con `EJECUTAR` | credencial nueva **creada en el panel de producción** (`/admin/ingesta/credenciales`), nombre p. ej. `n8n produccion ingesta`, solo `EJECUTAR` |
| 3 | Credencial de informes | token de vista previa con `LEER_INFORMES` (o la misma que la de ejecución) | credencial nueva en producción, p. ej. `n8n produccion informes`, solo `LEER_INFORMES`. Nunca `CANDIDATOS` |
| 4 | Credenciales en n8n (Header Auth) | `ProxiMolar ingesta`, `ProxiMolar ingesta (informes)` | **Editar el valor** de esas mismas credenciales (`Authorization` = `Bearer <token nuevo>`), o crear `… (producción)` y seleccionarlas en los nodos HTTP |
| 5 | Revocación | — | Revocar en el panel **de vista previa** las credenciales de vista previa una vez comprobado producción |
| 6 | Fuentes | 11 con ingesta habilitada en vista previa | Si la base de datos de producción es otra, sus fuentes llegan con la ingesta **deshabilitada** (V16): habilitar a mano en `/admin/ingesta/fuentes` solo las que se quieran, mejor de pocas en pocas |
| 7 | Horario | Ingesta diaria 06:30, resumen jueves 18:00, calidad lunes 08:00 | Ingesta 06:30, 12:30 y 18:30 desde la expansión a la Sierra Norte (`--horario-n8n`, ver `n8n/README.md`); informes sin cambios |
| 8 | Zona horaria | `settings.timezone = Europe/Madrid` en cada flujo | Igual; comprobar también `GENERIC_TIMEZONE=Europe/Madrid` en la instancia |
| 9 | Acceso a `$env` | `N8N_BLOCK_ENV_ACCESS_IN_NODE=false` | Igual |
| 10 | Activación | `active: false` | Activar a mano tras la prueba (§4), primero los informes y después la ingesta |
| 11 | Email del informe de calidad | nodo desactivado | Sigue **desactivado**. Activarlo es una decisión aparte del propietario (solo a su propia dirección, con su SMTP) |
| 12 | Publicación automática | `INGESTA_PUBLICACION_AUTOMATICA=false` en el backend | Sigue `false`. n8n no la controla |

Notas:

- **`PROXIMOLAR_API_URL` es de toda la instancia.** Cambiarlo exige reiniciar n8n y afecta a todos los flujos de ProxiMolar a la vez
  (no a los de IAZUM, que no la usan; reinicia cuando no haya ejecuciones de IAZUM en curso). Si se necesita mantener a la vez flujos
  de vista previa y de producción, la alternativa sin tocar la instancia es, **solo en la copia de producción**, sustituir
  `{{ $env.PROXIMOLAR_API_URL }}` por la URL interna fija en los nodos HTTP (`Obtener fuentes`, `Ejecutar fuente`,
  `Obtener informe fin de semana`, `Obtener informe de calidad`). La URL no es un secreto; el token sigue solo en la credencial.
- **Red.** n8n debe llegar al backend por la red interna (hoy el `compose.yml` del homelab solo define la red `proximolar`). Si el
  contenedor de n8n no está en ella, conectarlo es un cambio de infraestructura del propietario. Antes de aplicar el bloqueo de
  `/api/ingesta*` en Caddy propuesto en `DESPLIEGUE.md` §4, comprueba que `PROXIMOLAR_API_URL` **no** apunta al dominio público: si lo
  hiciera, el bloqueo dejaría la ingesta sin acceso (síntoma: `404` en `Obtener fuentes`).
- **Mismo backend en vista previa y producción.** Si la «vista previa» ya era el backend de producción, los pasos 1 y 6 no cambian
  nada; aun así conviene rotar la credencial (pasos 2–5) para que la de pruebas deje de valer.
- **Ámbitos.** `EJECUTAR` podría publicar solo si alguien activa la publicación automática en el servidor y en la fuente; por eso la
  credencial de informes no debe tener `EJECUTAR` y ninguna debe tener `CANDIDATOS` mientras no exista ese flujo.

## 3. Reimportar sin pisar los flujos actuales (opcional)

Solo si se quieren los cambios del §1. **No** uses «Import from File» con un flujo existente abierto: sustituye su lienzo.

1. Exporta antes cada flujo actual (*⋯ → Download*) y guarda los JSON fuera de Git (llevan ids de credenciales, no tokens).
2. *Workflows → Create workflow* (flujo vacío nuevo) → *⋯ → Import from File* → elige el JSON del repositorio.
3. Renómbralo con un sufijo, p. ej. `ProxiMolar · Ingesta programada de eventos (repo 2026-12)`, y guárdalo **sin activar**.
4. En cada nodo HTTP selecciona la credencial Header Auth correcta (los JSON traen ids de relleno `REEMPLAZAR_ID_…`).
5. Compara con el flujo actual. Con los dos JSON exportados:
   ```bash
   jq -S '{nodes: [.nodes[] | {name, type, typeVersion, parameters}] | sort_by(.name), connections, settings}' actual.json > a.json
   jq -S '{nodes: [.nodes[] | {name, type, typeVersion, parameters}] | sort_by(.name), connections, settings}' copia.json > b.json
   diff a.json b.json
   ```
   Las únicas diferencias deben ser las del §1 (y lo que el propietario haya ajustado a mano en la instancia, que habría que conservar).
6. Ejecuta la copia a mano (§4). Si va bien: **desactiva el flujo antiguo y después activa la copia**. Nunca dejes dos copias activas
   del mismo flujo: la ingesta se lanzaría dos veces (el backend responde `409` a la segunda y deduplica, pero ensucia el historial).
7. Conserva el flujo antiguo desactivado unas semanas como vuelta atrás; después archívalo.

Por línea de comandos (`n8n import:workflow --input=…`) los JSON del repositorio crean flujos nuevos porque **no llevan `id`**; no
importes así un JSON exportado de la instancia (lleva `id` y sobrescribiría el flujo existente).

## 4. Comprobaciones posteriores

1. Informes (solo lectura): *Execute workflow* en `Informe semanal de calidad` y `Resumen de fin de semana`. Esperado: ejecución
   correcta; `fuentesConIngesta` igual al número de fuentes habilitadas en producción; el resumen lista solo eventos **publicados**.
   Un `401` = token mal copiado; `403` = ámbito insuficiente; `404` en todas = URL base o bloqueo de Caddy.
2. Ingesta: con pocas fuentes habilitadas, *Execute workflow* fuera de la franja 06:25–07:30. En `/admin`: una ejecución por fuente
   en el historial, iniciada por `credencial:<nombre de producción>`, y candidatos en estado **pendiente**; `Publicados automáticamente: 0`.
3. En el panel de credenciales: `ultimoUso` reciente en las de producción y ninguno nuevo en las de vista previa tras revocarlas.
4. Activa informes y luego ingesta. Al día siguiente, revisa en *Executions* que la ejecución de las 06:30 (hora de Madrid) existe
   y es correcta; el lunes, que el informe de calidad no lista fuentes «Nunca se ha ejecutado».
5. Tras el cambio de hora (último domingo de marzo/octubre), comprueba que las ejecuciones siguen a la hora local prevista.

## 5. Vuelta atrás

- **Parar ya:** desactiva el interruptor *Active* de los flujos. Para cortar el acceso de inmediato, revoca la credencial en
  `/admin/ingesta/credenciales` (las peticiones pasan a `401`).
- **Flujo nuevo defectuoso:** desactiva la copia y reactiva el flujo antiguo (§3.7), o reimporta el JSON exportado en §3.1 en un
  flujo vacío.
- **Volver a vista previa:** restaura el valor anterior de `PROXIMOLAR_API_URL` (reinicio de n8n) y crea una credencial nueva en
  vista previa (las revocadas no se reactivan).
- **Candidatos no deseados:** se descartan en `/admin/ingesta`; nada se publicó porque la publicación automática está desactivada.
  Para dejar de leer una fuente, deshabilita su ingesta en `/admin/ingesta/fuentes`.

## 6. Pendiente en el backend (recomendado, no aplicado)

- `IngestaService.informeFinDeSemana()`: el `textoSugerido` incluye los eventos `APLAZADO` como planes del fin de semana sin
  indicarlo, y si todos los eventos están cancelados el texto queda sin líneas y sin la frase «No hay eventos publicados…».
  Conviene excluir o marcar los aplazados y tratar «todos cancelados» como lista vacía. Mientras tanto, el flujo expone
  `numeroAplazados` y `numeroCancelados` para revisarlo a mano.
- `informeCalidad()`: `fuentesConIngesta` cuenta también fuentes inactivas con ingesta habilitada, mientras que la lista de
  problemas solo mira las activas. Diferencia menor de recuento.
- Opcional: devolver en `FuenteIngestaDto` el intervalo mínimo entre ejecuciones según la frecuencia, para que la regla
  (hoy en el nodo `Seleccionar fuentes que tocan hoy`: diaria siempre, semanal > 6 días, mensual > 27, irregular > 2) viva en un solo sitio.
