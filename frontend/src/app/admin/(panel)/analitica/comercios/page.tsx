import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { ComercioFila, Pagina } from "@/lib/tipos-admin";

export const metadata = { title: "Informes de negocios" };

// Buscador de negocios para abrir su informe individual de actividad.
export default async function InformesNegocios({ searchParams }: { searchParams: Promise<{ buscar?: string }> }) {
  const buscar = ((await searchParams).buscar ?? "").slice(0, 120);
  const q = new URLSearchParams({ buscar, tamano: "50" });
  const pagina = await peticionAdmin<Pagina<ComercioFila>>("GET", `/comercios?${q}`);
  return <>
    <p><Link href="/admin/analitica">← Analítica general</Link></p>
    <h1>Informes de negocios</h1>
    <p>Elige un negocio para ver su informe de actividad, compararlo con otro periodo, descargarlo en CSV o imprimirlo para presentárselo.</p>
    <form className="admin-filtros" role="search">
      <div className="admin-campo"><label htmlFor="buscar">Buscar negocio</label><input id="buscar" name="buscar" defaultValue={buscar} maxLength={120}/></div>
      <button className="button">Buscar</button>
    </form>
    {pagina.elementos.length === 0 ? <p className="admin-vacio">No hay negocios que coincidan.</p> :
      <ul>{pagina.elementos.map(c => <li key={c.id}><Link href={`/admin/analitica/comercios/${c.id}`}>{c.nombre}</Link> <span className="admin-nota">· {c.categoria} · {c.municipio}{c.activo ? "" : " · no publicado"}</span></li>)}</ul>}
    {pagina.total > pagina.elementos.length && <p className="admin-nota">Se muestran {pagina.elementos.length} de {pagina.total}. Afina la búsqueda.</p>}
  </>;
}
