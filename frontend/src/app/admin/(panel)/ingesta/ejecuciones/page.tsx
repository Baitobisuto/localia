import { peticionAdmin } from "@/lib/api-admin";
import type { EjecucionAdmin, FuenteEventoAdmin, Pagina } from "@/lib/tipos-admin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";
import { Subnavegacion } from "../Subnavegacion";
import { TablaEjecuciones } from "../TablaEjecuciones";

export const metadata = { title: "Ejecuciones de ingesta" };

// Historial de ejecuciones de ingesta, manuales o automatizadas (n8n), con sus contadores de candidatos y filtro por fuente.
export default async function Ejecuciones({ searchParams }: { searchParams: Promise<{ pagina?: string; fuenteId?: string }> }) {
  const p = await searchParams;
  const fuenteId = /^\d{1,12}$/.test(p.fuenteId ?? "") ? p.fuenteId : undefined;
  const q = new URLSearchParams({ pagina: String(leerPagina(p.pagina)), tamano: "25", ...(fuenteId ? { fuenteId } : {}) });
  const [datos, fuentes] = await Promise.all([peticionAdmin<Pagina<EjecucionAdmin>>("GET", `/ejecuciones-ingesta?${q}`),
    peticionAdmin<FuenteEventoAdmin[]>("GET", "/fuentes")]);
  return <>
    <h1>Ejecuciones de ingesta</h1>
    <Subnavegacion activa="/admin/ingesta/ejecuciones"/>
    <p className="admin-nota">Cada ejecución descarga una fuente y registra <strong>candidatos</strong>, no eventos: nada se publica sin revisión
      (la publicación automática está desactivada por defecto). Descartados: pasados o sin título.</p>
    <form className="admin-filtros" role="search" aria-label="Filtrar ejecuciones">
      <div className="admin-campo"><label htmlFor="fuenteId">Fuente</label><select id="fuenteId" name="fuenteId" defaultValue={fuenteId ?? ""}>
        <option value="">Todas</option>{fuentes.map(f => <option key={f.id} value={f.id}>{f.nombre}</option>)}</select></div>
      <button className="button button-pequeno">Filtrar</button>
    </form>
    <p className="admin-recuento">{datos.total} ejecuciones.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">{fuenteId ? "Esta fuente todavía no se ha ejecutado." : "Todavía no se ha ejecutado ninguna fuente."}</p>
      : <TablaEjecuciones ejecuciones={datos.elementos}/>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/ingesta/ejecuciones" parametros={{ fuenteId }}/>
  </>;
}
