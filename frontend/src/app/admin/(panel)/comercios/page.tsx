import Link from "next/link";
import { peticionAdmin } from "@/lib/api-admin";
import type { CategoriaAdmin, ComercioFila, MunicipioAdmin, Pagina } from "@/lib/tipos-admin";
import { Paginacion, leerPagina } from "@/components/admin/Paginacion";

export const metadata = { title: "Negocios" };
const ESTADOS = [["TODOS", "Todos (sin papelera)"], ["PUBLICADOS", "Publicados"], ["BORRADORES", "No publicados"], ["SIN_VERIFICAR", "Sin verificar"], ["PAPELERA", "Papelera"]] as const;
type Filtros = { pagina?: string; buscar?: string; municipioId?: string; categoriaId?: string; estado?: string };

// Listado de negocios con búsqueda y filtros conservados en la URL.
export default async function Comercios({ searchParams }: { searchParams: Promise<Filtros> }) {
  const p = await searchParams;
  const buscar = (p.buscar ?? "").slice(0, 120);
  const municipioId = /^\d{1,9}$/.test(p.municipioId ?? "") ? p.municipioId : undefined;
  const categoriaId = /^\d{1,9}$/.test(p.categoriaId ?? "") ? p.categoriaId : undefined;
  const estado = ESTADOS.some(([v]) => v === p.estado) ? p.estado! : "TODOS";
  const q = new URLSearchParams({ buscar, estado, pagina: String(leerPagina(p.pagina)), tamano: "25", ...(municipioId ? { municipioId } : {}), ...(categoriaId ? { categoriaId } : {}) });
  const [datos, municipios, categorias] = await Promise.all([
    peticionAdmin<Pagina<ComercioFila>>("GET", `/comercios?${q}`),
    peticionAdmin<MunicipioAdmin[]>("GET", "/municipios"), peticionAdmin<CategoriaAdmin[]>("GET", "/categorias")]);
  return <>
    <h1>Negocios</h1>
    <p className="admin-acciones"><Link className="button button-pequeno" href="/admin/comercios/nuevo">Añadir negocio</Link>
      <Link className="button button-outline button-pequeno" href="/admin/comercios/duplicados">Revisar posibles duplicados</Link></p>
    <form className="admin-filtros" role="search">
      <div className="admin-campo"><label htmlFor="buscar">Buscar</label><input id="buscar" name="buscar" defaultValue={buscar} maxLength={120} placeholder="Nombre, slug o teléfono"/></div>
      <div className="admin-campo"><label htmlFor="municipioId">Municipio</label><select id="municipioId" name="municipioId" defaultValue={municipioId ?? ""}>
        <option value="">Todos</option>{municipios.map(m => <option key={m.id} value={m.id}>{m.nombre}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="categoriaId">Categoría</label><select id="categoriaId" name="categoriaId" defaultValue={categoriaId ?? ""}>
        <option value="">Todas</option>{categorias.map(c => <option key={c.id} value={c.id}>{c.nombre}</option>)}</select></div>
      <div className="admin-campo"><label htmlFor="estado">Estado</label><select id="estado" name="estado" defaultValue={estado}>
        {ESTADOS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select></div>
      <button className="button button-pequeno">Filtrar</button>
    </form>
    <p className="admin-recuento">{datos.total} negocios.</p>
    {datos.elementos.length === 0 ? <p className="admin-vacio">No hay negocios con estos filtros.</p> :
      <div className="admin-tabla-envoltorio"><table className="admin-tabla admin-tabla-adaptable"><thead><tr><th scope="col">Nombre</th><th scope="col">Municipio</th><th scope="col">Categoría</th><th scope="col">Estado</th></tr></thead>
        <tbody>{datos.elementos.map(c => <tr key={c.id}>
          <td data-etiqueta="Nombre"><Link href={`/admin/comercios/${c.id}`} className="admin-enlace-fuerte">{c.nombre}</Link></td><td data-etiqueta="Municipio">{c.municipio}</td><td data-etiqueta="Categoría">{c.categoria}</td>
          <td data-etiqueta="Estado">{c.eliminadoEn ? <span className="admin-etiqueta admin-etiqueta-alerta">Papelera</span> :
            <span className={`admin-etiqueta ${c.activo ? "admin-etiqueta-ok" : "admin-etiqueta-neutra"}`}>{c.activo ? "Publicado" : "No publicado"}</span>}
            {c.verificado && <span className="admin-etiqueta admin-etiqueta-ok">Verificado</span>}
            {c.demo && <span className="admin-etiqueta admin-etiqueta-alerta">Demo</span>}
            {!c.conHorario && <span className="admin-etiqueta admin-etiqueta-neutra">Sin horario</span>}</td>
        </tr>)}</tbody></table></div>}
    <Paginacion pagina={datos.pagina} totalPaginas={datos.totalPaginas} ruta="/admin/comercios" parametros={{ buscar: buscar || undefined, municipioId, categoriaId, estado }}/>
  </>;
}
