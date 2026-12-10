import { peticionAdmin } from "@/lib/api-admin";
import type { EntradaAuditoria, Pagina } from "@/lib/tipos-admin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";

export const metadata = { title: "Auditoría" };

const fecha = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });

// Registro de cambios administrativos, más reciente primero, filtrable por entidad.
export default async function Auditoria({ searchParams }: { searchParams: Promise<{ pagina?: string; entidad?: string }> }) {
  const { pagina, entidad } = await searchParams;
  const filtro = entidad && /^[A-Z_]{1,40}$/.test(entidad) ? entidad : "";
  const datos = await peticionAdmin<Pagina<EntradaAuditoria>>("GET", `/auditoria?pagina=${leerPagina(pagina)}&tamano=50&entidad=${filtro}`);
  return <>
    <h1>Auditoría</h1>
    <p>{datos.total} acciones registradas{filtro && ` sobre ${filtro}`}.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">Todavía no hay acciones registradas.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Fecha</th><th>Usuario</th><th>Acción</th><th>Entidad</th><th>Detalle</th></tr></thead>
        <tbody>{datos.elementos.map(a => <tr key={a.id}><td>{fecha.format(new Date(a.creadaEn))}</td><td>{a.usuario}</td><td>{a.accion}</td>
          <td>{a.entidad}{a.entidadId != null && ` #${a.entidadId}`}</td><td>{a.detalle}</td></tr>)}</tbody></table></div>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/auditoria" parametros={{ entidad: filtro || undefined }}/>
  </>;
}
