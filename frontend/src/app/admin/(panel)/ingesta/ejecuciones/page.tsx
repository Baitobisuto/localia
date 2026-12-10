import { peticionAdmin } from "@/lib/api-admin";
import type { EjecucionAdmin, Pagina } from "@/lib/tipos-admin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { Subnavegacion } from "../Subnavegacion";

export const metadata = { title: "Ejecuciones de ingesta" };
const fechaHora = new Intl.DateTimeFormat("es-ES", { dateStyle: "short", timeStyle: "short", timeZone: "Europe/Madrid" });

// Historial de ejecuciones de ingesta, manuales o desde n8n, con sus contadores y errores.
export default async function Ejecuciones({ searchParams }: { searchParams: Promise<{ pagina?: string }> }) {
  const p = await searchParams;
  const datos = await peticionAdmin<Pagina<EjecucionAdmin>>("GET", `/ejecuciones-ingesta?pagina=${leerPagina(p.pagina)}&tamano=25`);
  return <>
    <h1>Ejecuciones de ingesta</h1>
    <Subnavegacion activa="/admin/ingesta/ejecuciones"/>
    {datos.elementos.length === 0 ? <p className="admin-vacio">Todavía no se ha ejecutado ninguna fuente.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla"><thead><tr><th>Inicio</th><th>Fuente</th><th>Por</th><th>Estado</th><th>Recibidos / nuevos / duplicados / descartados</th></tr></thead>
        <tbody>{datos.elementos.map(e => <tr key={e.id}>
          <td>{fechaHora.format(new Date(e.iniciadaEn))}</td><td>{e.fuente}</td><td>{e.iniciadaPor}</td>
          <td><span className={`admin-etiqueta ${e.estado === "OK" ? "admin-etiqueta-ok" : e.estado === "ERROR" ? "admin-etiqueta-alerta" : "admin-etiqueta-neutra"}`}>{e.estado.toLowerCase()}</span>
            {e.error && <><br/><small>{e.error}</small></>}</td>
          <td>{e.recibidos} / {e.nuevos} / {e.duplicados} / {e.descartados}{e.publicados > 0 && ` · ${e.publicados} publicados`}</td>
        </tr>)}</tbody></table></div>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/ingesta/ejecuciones" parametros={{}}/>
  </>;
}
