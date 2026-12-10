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
    <p className="admin-recuento">{datos.total} acciones registradas{filtro && ` sobre ${filtro}`}.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">Todavía no hay acciones registradas.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable"><thead><tr><th scope="col">Fecha</th><th scope="col">Usuario</th><th scope="col">Acción</th><th scope="col">Entidad</th><th scope="col">Detalle</th></tr></thead>
        <tbody>{datos.elementos.map(a => <tr key={a.id}><td data-etiqueta="Fecha" className="admin-nowrap">{fecha.format(new Date(a.creadaEn))}</td>
          <td data-etiqueta="Usuario">{a.usuario}</td><td data-etiqueta="Acción"><code>{a.accion}</code></td>
          <td data-etiqueta="Entidad">{a.entidad}{a.entidadId != null && ` #${a.entidadId}`}</td><td data-etiqueta="Detalle">{a.detalle}</td></tr>)}</tbody></table></div>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/auditoria" parametros={{ entidad: filtro || undefined }}/>
  </>;
}
