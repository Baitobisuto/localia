// Revisión editorial de eventos verificados por la API de administración, con el procedimiento del panel: reclasificar los
// candidatos pendientes, aprobar el candidato pendiente del mismo enlace (o crear el borrador), completar sus datos y publicar.
// Lo ejecuta scripts/desplegar-produccion.sh con el node de la imagen de n8n en un contenedor temporal de la red interna (el
// contenedor n8n no se usa); la sesión temporal llega por stdin y nunca aparece en la línea de órdenes. Entrada: {api, token,
// reclasificar, fechaConsulta, plan: [{datos, municipioId, categoriaId, eventoId, candidatoId}]}. Salida: una línea JSON por
// paso ({paso, ok, ...}); publicadoAhora marca los eventos que esta revisión ha publicado (el rollback archiva solo esos).
const leer = async () => { let s = ""; for await (const c of process.stdin) s += c; return JSON.parse(s); };

// Petición a la API de administración; devuelve {http, cuerpo} sin lanzar excepciones.
const peticion = async (d, metodo, ruta, cuerpo) => {
  const c = new AbortController(); const t = setTimeout(() => c.abort(), 150000);
  try {
    const r = await fetch(d.api + ruta, { method: metodo, signal: c.signal,
      headers: { Authorization: "Bearer " + d.token, "Content-Type": "application/json" }, body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo) });
    const texto = await r.text();
    let json = null; try { json = JSON.parse(texto); } catch (e) { /* respuesta sin JSON */ }
    return { http: r.status, cuerpo: json, texto: texto.slice(0, 500) };
  } catch (e) { return { http: 0, cuerpo: null, texto: String(e.message) }; } finally { clearTimeout(t); }
};

// Entrada completa del evento (EventoEntradaDto) con los datos verificados y la fecha de consulta de su fichero (o la
// general); de un evento existente conserva slug, imagen,
// coordenadas, accesibilidad y destacado, que no forman parte de la verificación.
const entrada = (p, fechaConsulta, previo) => ({
  municipioId: p.municipioId, categoriaId: p.categoriaId, titulo: p.datos.titulo, slug: previo ? previo.slug : null,
  resumen: p.datos.resumen, descripcion: p.datos.descripcion, fechaInicio: p.datos.fechaInicio, horaInicio: p.datos.horaInicio,
  fechaFin: p.datos.fechaFin, horaFin: p.datos.horaFin, lugar: p.datos.lugar, direccion: p.datos.direccion,
  latitud: previo ? previo.latitud : null, longitud: previo ? previo.longitud : null, gratuito: p.datos.gratuito, precio: p.datos.precio,
  organizador: p.datos.organizador, urlInformacion: p.datos.urlInformacion, urlEntradas: p.datos.urlEntradas,
  imagenUrl: previo ? previo.imagenUrl : null, imagenCredito: previo ? previo.imagenCredito : null, accesibilidad: previo ? previo.accesibilidad : null,
  fuenteNombre: p.datos.fuenteNombre, fuenteUrl: p.datos.fuenteUrl, fechaConsulta: p.datos.fechaConsulta || fechaConsulta, destacado: previo ? previo.destacado : false,
});

// Un evento creado por la ingesta y sin cambios de una persona se puede completar (eventoRevisado, de la auditoría, cubre
// las ediciones que no cambian actualizadoPor).
const automatico = e => (e.creadoPor || "").startsWith("credencial:") && (!e.actualizadoPor || e.actualizadoPor.startsWith("credencial:"));

// Completa el borrador o el evento existente y lo publica si aún no lo está.
const completarYPublicar = async (d, p, id, accion) => {
  const previo = await peticion(d, "GET", "/admin/eventos/" + id);
  if (previo.http !== 200) return { ok: false, accion, eventoId: id, error: "GET " + previo.http + " " + previo.texto };
  const put = await peticion(d, "PUT", "/admin/eventos/" + id, entrada(p, d.fechaConsulta, previo.cuerpo));
  if (put.http !== 200) return { ok: false, accion, eventoId: id, error: "PUT " + put.http + " " + put.texto };
  if (put.cuerpo.estadoPublicacion !== "PUBLICADO") {
    const pub = await peticion(d, "POST", "/admin/eventos/" + id + "/publicar");
    if (pub.http !== 200) return { ok: false, accion, eventoId: id, error: "publicar " + pub.http + " " + pub.texto };
    return { ok: true, accion, eventoId: id, publicadoAhora: true };
  }
  return { ok: true, accion, eventoId: id };
};

// Procesa un evento del plan. Nunca toca un evento en el que haya actuado una persona (si ya está publicado cuenta como
// incorporado; si no, se deja para el panel); completa el publicado por la ingesta, aprueba el candidato pendiente del
// mismo enlace o crea el borrador, y lo publica. Dos entradas del fichero no pueden ir al mismo evento.
const procesar = async (d, p, usados, eventosUsados) => {
  if (p.eventoId) {
    if (eventosUsados.has(p.eventoId)) return { ok: false, accion: "existente", eventoId: p.eventoId, error: "otra entrada del fichero coincide con el mismo evento" };
    eventosUsados.add(p.eventoId);
    const e = await peticion(d, "GET", "/admin/eventos/" + p.eventoId);
    if (e.http !== 200) return { ok: false, accion: "existente", eventoId: p.eventoId, error: "GET " + e.http };
    if (p.eventoRevisado || !automatico(e.cuerpo)) {
      if (e.cuerpo.estadoPublicacion === "PUBLICADO") return { ok: true, accion: "omitido (ya publicado y revisado por una persona)", eventoId: p.eventoId };
      return { ok: false, accion: "existente", eventoId: p.eventoId, error: "coincide con un evento " + e.cuerpo.estadoPublicacion + " revisado por una persona: revísalo en el panel" };
    }
    return completarYPublicar(d, p, p.eventoId, e.cuerpo.estadoPublicacion === "PUBLICADO" ? "completado (publicado por la ingesta)" : "borrador existente publicado");
  }
  if (p.candidatoId && !usados.has(p.candidatoId)) {
    usados.add(p.candidatoId);
    const a = await peticion(d, "POST", "/admin/candidatos/" + p.candidatoId + "/aprobar",
      { municipioId: p.municipioId, categoriaId: p.categoriaId, fechaInicio: p.datos.fechaInicio });
    if (a.http === 200) return completarYPublicar(d, p, a.cuerpo.id, "candidato " + p.candidatoId + " aprobado");
    // Si el candidato no se puede aprobar tal cual (p. ej. fechas incompatibles), se crea el evento y el candidato queda
    // marcado como duplicado de él para que la ingesta no lo publique después.
    const r = await crear(d, p);
    if (r.ok) {
      const dup = await peticion(d, "PUT", "/admin/candidatos/" + p.candidatoId,
        { estado: "DUPLICADO", motivo: "Evento verificado e incorporado por revisión editorial", eventoId: r.eventoId });
      r.accion += "; candidato " + p.candidatoId + (dup.http === 200 ? " marcado como duplicado" : " sin marcar (" + dup.http + ")");
    }
    return r;
  }
  return crear(d, p);
};

// Crea el borrador con el procedimiento del panel y lo publica.
const crear = async (d, p) => {
  const c = await peticion(d, "POST", "/admin/eventos", entrada(p, d.fechaConsulta, null));
  if (c.http !== 200 && c.http !== 201) return { ok: false, accion: "crear", error: "POST " + c.http + " " + c.texto };
  const pub = await peticion(d, "POST", "/admin/eventos/" + c.cuerpo.id + "/publicar");
  if (pub.http !== 200) return { ok: false, accion: "crear", eventoId: c.cuerpo.id, error: "publicar " + pub.http + " " + pub.texto };
  return { ok: true, accion: "creado", eventoId: c.cuerpo.id, publicadoAhora: true };
};

(async () => {
  const d = await leer();
  if (d.reclasificar) {
    const r = await peticion(d, "POST", "/admin/candidatos/reclasificar");
    console.log(JSON.stringify({ paso: "reclasificar", ok: r.http === 200, http: r.http, resultado: r.cuerpo || r.texto }));
  }
  const usados = new Set(), eventosUsados = new Set();
  for (const p of d.plan || []) {
    let res;
    try { res = await procesar(d, p, usados, eventosUsados); } catch (e) { res = { ok: false, error: String(e.message) }; }
    console.log(JSON.stringify({ paso: "evento", municipio: p.datos.municipio, titulo: p.datos.titulo, fechaInicio: p.datos.fechaInicio, ...res }));
  }
})();
