# Manual de administración (paso a paso)

El panel está en `/admin` de la **instancia privada** (homelab, `ADMIN_HABILITADO=true`). En la web pública de Vercel responde 404.
Todas las acciones quedan registradas en la auditoría con tu usuario.

## 0. Primer acceso

1. En el servidor, crea tu usuario (no hay usuario ni contraseña por defecto):
   `docker exec -it proximolar-backend java -jar app.jar --crear-administrador=tu-usuario --nombre="Tu nombre"`
2. Copia la contraseña aleatoria que aparece **una sola vez**.
3. Entra en `/admin/acceso` con tu usuario y esa contraseña.
4. El panel te lleva a «Mi cuenta» para poner una contraseña nueva (mínimo 12 caracteres). Hasta hacerlo no podrás usar nada más.
5. Si olvidas la contraseña: `--restablecer-contrasena=tu-usuario` (genera otra aleatoria y cierra tus sesiones). Si tu conexión
   estaba bloqueada por intentos fallidos, el bloqueo no se levanta con esto: espera 15 minutos o entra desde otra conexión.

Seguridad de la sesión: caduca a las 12 horas o tras 2 horas sin actividad. Tras 5 intentos fallidos **desde una misma
conexión** esa conexión queda bloqueada 15 minutos para tu usuario (desde otra conexión puedes seguir entrando). Si alguien
prueba contraseñas desde muchas conexiones, cada una tiene un solo intento, pero la cuenta nunca se bloquea entera. «Cerrar sesión»
la revoca en el servidor.

## 1. Inicio

Muestra lo pendiente: solicitudes de negocios y publicidad, fotos subidas y candidatos de eventos.

## 2. Negocios (`/admin/comercios`)

**Crear**
1. «Añadir negocio». Rellena nombre, municipio, categoría, dirección y los contactos que tengas **comprobados** (lo que no sepas,
   vacío).
2. Añade al menos una **fuente** (tipo, URL y fecha de consulta). Sin fuente no se puede publicar un negocio real.
3. Marca «Verificado» solo si has revisado los datos básicos con la fuente; pide fecha de verificación.
4. «Publicado en la web» lo hace visible.

**Editar**: cambia los datos y guarda. Si cambias el slug (la URL), la antigua redirige sola a la nueva.

**Horario**: en la ficha, sección horario: franjas por día (puede haber dos al día) y horarios especiales (cierres o festivos por
fechas). Indica en la nota de horario de dónde sale.

**Fotos**
1. «Subir foto»: elige el archivo (JPG, PNG, WebP o AVIF, máx. 15 MB). El panel lo convierte a WebP, corrige la orientación y **borra
   los metadatos** (GPS incluidos).
2. Rellena texto alternativo, autoría, licencia o autorización. Solo fotos propias, cedidas por el negocio o con licencia libre.
3. La foto queda **pendiente**: revísala con «Vista previa» y pulsa «Aprobar» (o «Rechazar» con motivo). Solo las aprobadas se
   ven en la web.
4. Puedes reordenarlas, editar sus textos o retirarlas.

**Duplicados** (`/admin/comercios/duplicados`): parejas del mismo municipio con nombre normalizado
igual o el mismo teléfono. «Fusionar» mueve fuentes, fotos y solicitudes al negocio que se conserva (el horario solo si este no
tiene), manda el otro a la papelera y deja una redirección desde su URL.

**Papelera**: «Eliminar» lo oculta y lo manda a la papelera (se puede restaurar). El borrado definitivo solo está disponible para
fichas sin fuentes o de demostración, y pide escribir el slug para confirmar.

## 3. Solicitudes (`/admin/solicitudes`)

1. Filtra por tipo (negocio o publicidad), estado y motivo (alta, corrección, fotos, gestión por el titular, horario, menú).
2. Abre la solicitud. Los datos de contacto solo se ven aquí.
3. Cambia el estado (en revisión, aprobada, rechazada, archivada) y añade una nota interna.
4. Para un alta aprobada, crea el negocio con los datos comprobados y vincúlalo a la solicitud. Para fotos, descárgalas del enlace,
   comprueba los derechos y súbelas desde la ficha.

## 4. Municipios y categorías

- `/admin/municipios`: los 12 municipios del norte están **inactivos**. Actívalo solo cuando tenga contenido útil (negocios con
  fuente o eventos); edita su descripción e información turística con fuente.
- `/admin/categorias`: crea, ordena, renombra y desactiva categorías y subcategorías. Una categoría con negocios o subcategorías no se puede borrar: desactívala.

## 5. Agenda (`/admin/eventos`)

1. «Añadir evento»: municipio, categoría, título, fecha y hora de inicio (y de fin si se conoce), lugar, precio («no consta» si no
   lo sabes), organizador, enlaces oficiales, **fuente y fecha de consulta**.
2. Se guarda como borrador. Revisa y pulsa «Publicar» (pide la fuente).
3. Si se cancela, se aplaza o cambia de fecha: «Cambiar estado» con una nota. No lo borres: la página avisa a quien la tenga enlazada.
4. «Duplicar» sirve para eventos que se repiten (cambia la fecha).
5. «Despublicar» lo retira; «Eliminar» lo manda a la papelera.

## 6. Ingesta de eventos (`/admin/ingesta`)

**Candidatos** (pestaña principal). Un candidato **no es un evento**: es un dato sin comprobar que puede acabar en borrador.
1. Filtra por texto, estado, clasificación, información que falta (fecha, lugar, municipio) y municipio. En «Más filtros»:
   fuente, origen, rango de fechas del evento y calidad. Los filtros quedan en la URL y la lista se pagina de 25 en 25.
2. Cada ficha muestra los **datos extraídos** (fecha, municipio asignado, lugar, precio), los avisos en rojo (sin fecha, sin
   lugar, sin municipio, **incoherencia geográfica**) y, en el recuadro discontinuo morado, las **sugerencias** del
   clasificador (clasificación, categoría, municipio y fecha mencionada en el texto). Las sugerencias **nunca se aplican
   solas**; la «fecha en el texto» y la fecha de publicación del artículo no son la fecha del evento.
3. **Abre siempre el original** («Original ↗»). En «Revisar: evidencia, aprobar o rechazar» verás el enlace, la página de
   la fuente, la estrategia, la ejecución y el fragmento que motivó la sugerencia.
4. «Crear borrador»: confirma municipio, categoría y fecha (obligatoria si el candidato no la trae: compruébala en el
   original). Se crea un **borrador** en Agenda; complétalo y publícalo allí. O márcalo como rechazado o duplicado.
5. **Operaciones masivas**: marca candidatos pendientes (o «Marcar todos los pendientes de esta página»), elige la
   operación y pulsa «Aplicar a los marcados»; el navegador pide confirmación.
   - «Rechazar con motivo» (hasta 100): el motivo es obligatorio y se guarda en cada candidato.
   - «Aprobar como borrador» (hasta 25): exige marcar «Confirmo la aprobación». Solo crea borradores; los que no cumplan la
     validación (sin fecha, fecha pasada, sin municipio, no clasificados como próximo evento) se quedan pendientes y se
     listan con su motivo.
6. «Reclasificar los pendientes» (al final) recalcula sugerencias, avisos y calidad sin cambiar el estado ni los datos.

**Fuentes**
1. La lista separa la **extracción** (cómo se obtiene: RSS, HTML, API, iCal o manual) del **estado de ingesta** (si la
   ingesta programada la consulta). Filtra por texto, municipio, estrategia, ingesta, último resultado, verificación y
   confianza. Las **improductivas** (sin candidatos nuevos en sus últimas ejecuciones) llevan una marca a la izquierda.
2. Cada fila ofrece «Detalles», «Editar» y «Ejecutar…» (este último solo con la ingesta habilitada). Todo lleva a la ficha
   de la fuente: estado, salud, verificación, restricciones, estadísticas, «Ejecutar ahora» (con confirmación), historial de
   ejecuciones paginado y el formulario de edición.
3. Selección masiva: marca fuentes y elige «Habilitar la ingesta», «Deshabilitar la ingesta» o «Cambiar la frecuencia».
   Cada fuente se valida por separado (solo se habilita si está activa, verificada, no es manual, tiene feed y no tiene un
   riesgo de seguridad anotado); las que no cumplen se listan con su motivo y todo queda en la auditoría.
4. No marques «Permitir publicación automática»: además está desactivada en el servidor.
5. Si una fuente acumula errores, revisa la URL o desactiva su ingesta. «Añadir fuente» abre un formulario aparte.

**Ejecuciones**: historial filtrable por fuente. El origen se muestra como «Automatización (n8n)» o «Manual — nombre»; el
identificador técnico (nombre de la credencial o del usuario, nunca un token) está en «Detalles». Columnas: recibidos,
candidatos nuevos, duplicados, descartados (pasados o sin título), publicados automáticamente y duración.

**Credenciales** (para n8n)
1. «Nueva credencial»: un nombre por flujo y **solo** los ámbitos necesarios (ingesta diaria → «Ejecutar fuentes»; informes →
   «Leer informes»).
2. Copia el token que aparece **una sola vez** y pégalo en la credencial «Header Auth» de n8n (`Authorization: Bearer …`).
3. Si un token se filtra, «Revocar» lo corta al instante.

## 7. Analítica (`/admin/analitica`)

Elige fechas y municipio. Las cifras son un mínimo (ver `ANALITICA.md`). «Incluir tráfico de prueba» sirve para comprobar que la
medición funciona en pruebas; los informes normales no lo incluyen.

### Informe de un negocio (`/admin/analitica/comercios`)

1. Busca el negocio (o pulsa su nombre en «Negocios con más actividad», o «Ver su informe de actividad» en su ficha del panel).
2. Elige fechas (hasta un año) y con qué comparar: el periodo anterior de igual duración, las mismas fechas del año anterior o nada.
3. Lee los bloques: **vistas** de la ficha (no son personas), **intenciones de contacto** (pulsaciones en Llamar, WhatsApp, Cómo
   llegar o web, no contactos hechos), **veces compartida** e **impresiones** (solo si tuvo una posición promocionada).
4. «Descargar CSV» para una hoja de cálculo; «Imprimir o guardar como PDF» para entregarlo al negocio. No presentes nunca un
   informe con «Incluir tráfico de prueba» marcado, ni añadas cifras que no salgan en él.
5. Si sale «No hay actividad medida», díselo así: no significa que nadie lo haya visto (ver «Cómo leer este informe»).

## 8. Campañas (`/admin/campanas`)

1. «Nueva campaña»: nombre interno, tipo (Editorial, Promoción gratuita o Patrocinado), negocio **o** evento, ubicación (portada,
   municipio, categoría o agenda), ámbito, prioridad (más alta, antes) y fechas.
2. Marca «Activa» para que se vea; desmárcala para pausarla. Caduca sola al terminar la fecha de fin.
3. En público siempre sale con su etiqueta y nunca en «lo más visto».
4. La tabla muestra impresiones e interacciones medidas. No hay importes ni cobros.

## 9. Auditoría y cuenta

- `/admin/auditoria`: quién hizo qué y cuándo. Revísala de vez en cuando.
- `/admin/cuenta`: cambia tu contraseña.
