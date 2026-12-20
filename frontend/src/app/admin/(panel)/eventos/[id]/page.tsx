import Link from "next/link";
import { notFound } from "next/navigation";
import { ErrorAdmin, peticionAdmin } from "@/lib/api-admin";
import type { CategoriaEventoAdmin, EventoAdmin, MunicipioAdmin } from "@/lib/tipos-admin";
import { FormularioAdmin } from "@/components/admin/FormularioAdmin";
import { CamposEvento } from "../CamposEvento";
import { accionEvento, actualizarEvento, cambiarEstadoEvento } from "../acciones";

export const metadata = { title: "Editar evento" };

// Edición de un evento: datos, publicación, estado (cancelación o nueva fecha) y ciclo de vida.
export default async function EditarEvento({ params, searchParams }: { params: Promise<{ id: string }>; searchParams: Promise<{ creado?: string }> }) {
  const { id: crudo } = await params;
  if (!/^\d{1,12}$/.test(crudo)) notFound();
  const id = Number(crudo);
  let e: EventoAdmin;
  try { e = await peticionAdmin<EventoAdmin>("GET", `/eventos/${id}`); }
  catch (error) { if (error instanceof ErrorAdmin && error.estado === 404) notFound(); throw error; }
  const [municipios, categorias] = await Promise.all([peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaEventoAdmin[]>("GET", "/eventos/categorias")]);
  const hoy = new Intl.DateTimeFormat("sv-SE", { timeZone: "Europe/Madrid" }).format(new Date());
  const { creado } = await searchParams;
  const publicado = e.estadoPublicacion === "PUBLICADO";
  return <>
    <p><Link href="/admin/eventos">← Agenda</Link></p>
    <h1>{e.titulo}</h1>
    {creado && <p className="admin-ok" role="status">Borrador guardado. Revisa los datos y la fuente antes de publicar.</p>}
    <p><span className={`admin-etiqueta ${publicado ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{e.estadoPublicacion.toLowerCase()}</span>
      {e.estadoEvento !== "PROGRAMADO" && <span className="admin-etiqueta admin-etiqueta-alerta">{e.estadoEvento.toLowerCase()}</span>}
      {e.terminado && <span className="admin-etiqueta admin-etiqueta-neutra">terminado</span>}
      <span className="admin-etiqueta admin-etiqueta-neutra">origen: {e.origen.toLowerCase()}</span>
      {publicado && <> · <a href={e.rutaPublica} target="_blank" rel="noopener">Ver en la web</a></>}</p>

    {e.eliminadoEn ? <section><h2>Papelera</h2>
      <FormularioAdmin accion={accionEvento.bind(null, id, "restaurar")} boton="Restaurar como borrador" className="admin-acciones"/></section> : <>
    <section aria-labelledby="t-publicacion"><h2 id="t-publicacion">Publicación</h2>
      {publicado ? <FormularioAdmin accion={accionEvento.bind(null, id, "despublicar")} boton="Retirar de la web" className="admin-acciones"/>
        : <FormularioAdmin accion={accionEvento.bind(null, id, "publicar")} boton="Publicar" className="admin-acciones"
          confirmar="¿Has comprobado fecha, hora, lugar y precio en la fuente?"/>}
      {e.estadoPublicacion !== "ARCHIVADO" && <FormularioAdmin accion={accionEvento.bind(null, id, "archivar")} boton="Archivar" className="admin-acciones"/>}
    </section>

    <section aria-labelledby="t-datos"><h2 id="t-datos">Datos</h2>
      {publicado && <p className="admin-nota">Publicado: para cambiar municipio o slug, retíralo primero de la web.</p>}
      <FormularioAdmin accion={actualizarEvento.bind(null, id)} boton="Guardar evento"><CamposEvento e={e} municipios={municipios} categorias={categorias} hoy={hoy}/></FormularioAdmin>
    </section>

    <section aria-labelledby="t-carrera"><h2 id="t-carrera">Carrera a pie</h2>
      <p><Link href={`/admin/eventos/${id}/carrera`}>Tipo, recorridos, inscripción, GPX y exclusión de /carreras</Link></p>
    </section>

    <section aria-labelledby="t-estado"><h2 id="t-estado">Cancelación, aplazamiento o nueva fecha</h2>
      <FormularioAdmin accion={cambiarEstadoEvento.bind(null, id)} boton="Cambiar estado">
        <div className="admin-rejilla">
          <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={e.estadoEvento}>
            <option value="PROGRAMADO">Programado</option><option value="CANCELADO">Cancelado</option><option value="APLAZADO">Aplazado (sin nueva fecha)</option>
            <option value="REPROGRAMADO">Nueva fecha</option></select></div>
          <div className="admin-campo"><label htmlFor="nota">Nota visible</label><input id="nota" name="nota" maxLength={300} defaultValue={e.notaEstado ?? ""} placeholder="p. ej. Por previsión de lluvia"/></div>
          <div className="admin-campo"><label htmlFor="nuevaFechaInicio">Nueva fecha de inicio</label><input id="nuevaFechaInicio" name="nuevaFechaInicio" type="date"/></div>
          <div className="admin-campo"><label htmlFor="nuevaHoraInicio">Nueva hora de inicio</label><input id="nuevaHoraInicio" name="nuevaHoraInicio" type="time"/></div>
          <div className="admin-campo"><label htmlFor="nuevaFechaFin">Nueva fecha de fin</label><input id="nuevaFechaFin" name="nuevaFechaFin" type="date"/></div>
          <div className="admin-campo"><label htmlFor="nuevaHoraFin">Nueva hora de fin</label><input id="nuevaHoraFin" name="nuevaHoraFin" type="time"/></div>
        </div>
        <small>Las nuevas fechas solo se usan con «Nueva fecha»; la anterior se conserva y se muestra en la web.</small>
      </FormularioAdmin>
    </section>

    <section aria-labelledby="t-otras"><h2 id="t-otras">Otras acciones</h2>
      <FormularioAdmin accion={accionEvento.bind(null, id, "duplicar")} boton="Duplicar como borrador" className="admin-acciones"/>
      <FormularioAdmin accion={accionEvento.bind(null, id, "papelera")} boton="Enviar a la papelera" peligro className="admin-acciones" confirmar="El evento dejará de publicarse. ¿Continuar?"/>
    </section></>}
    <p className="admin-nota">Creado por {e.creadoPor ?? "—"}{e.actualizadoPor && `; última acción de ${e.actualizadoPor}`}.</p>
  </>;
}
