import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { EventoFila, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";

export const metadata = { title: "Agenda" };
const ESTADOS = [["PROXIMOS", "Próximos"], ["BORRADORES", "Borradores"], ["PUBLICADOS", "Publicados"], ["PASADOS", "Pasados"], ["TODOS", "Todos"], ["PAPELERA", "Papelera"]] as const;
const fecha = new Intl.DateTimeFormat("es-ES", { weekday: "short", day: "numeric", month: "short", year: "numeric", timeZone: "UTC" });
type Filtros = { pagina?: string; buscar?: string; municipioId?: string; estado?: string };

// Listado de eventos del panel con filtros por estado y municipio.
export default async function Eventos({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const buscar = (p.buscar ?? "").slice(0, 120);
  const municipioId = /^\d{1,9}$/.test(p.municipioId ?? "") ? p.municipioId : undefined;
  const estado = ESTADOS.some(([v]) => v === p.estado) ? p.estado! : "PROXIMOS";
  const q = new URLSearchParams({ buscar, estado, pagina: String(leerPagina(p.pagina)), tamano: "25", ...(municipioId ? { municipioId } : {}) });
  const [datos, municipios] = await Promise.all([peticionAdmin<Pagina<EventoFila>>("GET", `/eventos?${q}`), peticionAdmin<MunicipioAdmin[]>("GET", "/municipios")]);
  return <>
    <h1>Agenda</h1>
    <p className="admin-acciones"><Link className="button button-pequeno" href="/admin/eventos/nuevo">Añadir evento</Link></p>
    <form className="admin-filtros" role="search">
      <div className="admin-campo"><label htmlFor="buscar">Buscar</label><input id="buscar" name="buscar" defaultValue={buscar} maxLength={120}/></div>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={municipioId ?? ""}>
        <option value="">Todos</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={estado}>
        {ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <button className="button button-pequeno">Filtrar</button>
    </form>
    <p className="admin-recuento">{datos.total} eventos.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">No hay eventos con estos filtros.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable"><thead><tr><th scope="col">Fecha</th><th scope="col">Evento</th><th scope="col">Municipio</th><th scope="col">Estado</th></tr></thead>
        <tbody>{datos.elementos.map(e => <tr key={e.id}>
          <td data-etiqueta="Fecha" className="admin-nowrap">{fecha.format(new Date(`${e.fechaInicio}T12:00:00Z`))}{e.horaInicio && ` · ${e.horaInicio.slice(0, 5)}`}</td>
          <td data-etiqueta="Evento"><Link href={`/admin/eventos/${e.id}`} className="admin-enlace-fuerte">{e.titulo}</Link></td><td data-etiqueta="Municipio">{e.municipio}</td>
          <td data-etiqueta="Estado"><span className={`admin-etiqueta ${e.estadoPublicacion === "PUBLICADO" ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{e.estadoPublicacion.toLowerCase()}</span>
            {e.estadoEvento !== "PROGRAMADO" && <span className="admin-etiqueta admin-etiqueta-alerta">{e.estadoEvento.toLowerCase()}</span>}
            {!e.conFuente && <span className="admin-etiqueta admin-etiqueta-alerta">sin fuente</span>}
            {e.terminado && <span className="admin-etiqueta admin-etiqueta-neutra">terminado</span>}</td>
        </tr>)}</tbody></table></div>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/eventos" parametros={{ buscar: buscar || undefined, municipioId, estado }}/>
  </>;
}
