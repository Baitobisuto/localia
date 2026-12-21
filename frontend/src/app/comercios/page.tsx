import Link from "next/link";
import { MedirVista } from "@/components/Medicion";
import { buscarComercios, obtenerCategorias, obtenerMunicipios } from "@/lib/api";
import { crearMetadata } from "@/lib/seo";
import type { Filtros } from "@/lib/types";
import { TarjetaComercio } from "@/components/TarjetaComercio";
import { Icono } from "@/components/Icono";

export const dynamic = "force-dynamic";
type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

const CLAVES_FILTRO = ["buscar", "categoria", "municipio", "destacado"] as const;

// Indexa el directorio base y mantiene las combinaciones de filtros fuera del índice (noindex con canónica propia).
// Solo cuentan como filtro las claves que la página aplica: los parámetros de seguimiento o desconocidos (o=whatsapp,
// utm_*, gclid…) no cambian el contenido, así que conservan la canónica /comercios y la indexación del directorio.
export async function generateMetadata({ searchParams }: Props) {
  const parametros = await searchParams;
  const query = new URLSearchParams();

  for (const clave of Object.keys(parametros).filter(c => (CLAVES_FILTRO as readonly string[]).includes(c)).sort()) {
    const valor = parametros[clave];

    for (
      const entrada of Array.isArray(valor)
        ? valor
        : valor === undefined
          ? []
          : [valor]
    ) {
      if (entrada) query.append(clave, entrada);
    }
  }

  const tieneFiltros = query.size > 0;

  return crearMetadata(
    "Buscar negocios por nombre, categoría y municipio",
    "Busca en el directorio de ProxiMolar y combina filtros para encontrar un negocio. Consulta sus datos y contacta directamente.",
    tieneFiltros ? `/comercios?${query}` : "/comercios",
    !tieneFiltros
  );
}
// Lee filtros permitidos y distingue resultados vacíos de una solicitud inválida.
export default async function Comercios({ searchParams }: Props) {
  const parametros = await searchParams;
  const filtros: Filtros = {};
  let invalido = false;
  for (const clave of CLAVES_FILTRO) {
    const valor = parametros[clave];
    if (Array.isArray(valor)) { invalido = true; continue; }
    if (valor) filtros[clave] = valor;
  }
  if ((filtros.buscar?.length ?? 0) > 120) invalido = true;
  for (const clave of ["municipio", "categoria"] as const) {
    if (filtros[clave] && (filtros[clave].length > 120 || !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(filtros[clave]))) invalido = true;
  }
  for (const clave of ["destacado"] as const) {
    if (filtros[clave] && !["true", "false"].includes(filtros[clave])) invalido = true;
  }
  if (invalido) return <div className="container section empty-state"><h1>Revisa los filtros</h1><p>La búsqueda admite hasta 120 caracteres. Selecciona las opciones del directorio.</p><Link className="button" href="/comercios">Volver al directorio</Link></div>;
  const [comercios, categorias, municipios] = await Promise.all([buscarComercios(filtros), obtenerCategorias(), obtenerMunicipios()]);
  return <div className="container section directory">
    {(filtros.buscar || filtros.categoria || filtros.municipio) && <MedirVista tipo="BUSQUEDA" categoria={filtros.categoria} municipio={filtros.municipio}/>}
    <div className="breadcrumb"><Link href="/">Inicio</Link><span>/</span><span>Negocios</span></div>
    <span className="eyebrow">ENCUENTRA ESO QUE TIENES CERCA</span><h1>Buscar negocios locales</h1><p className="lead">Filtra por nombre, categoría y municipio, o explora la <Link href="/el-molar">guía de negocios de El Molar</Link>.</p>
    <nav className="chips" aria-label="Filtrar por categoría">
      <Link href="/comercios" className={!filtros.categoria ? "chip activo" : "chip"} aria-current={!filtros.categoria ? "page" : undefined}>Todas</Link>
      {categorias.map(c => <Link key={c.id} href={`/comercios?categoria=${c.slug}${filtros.municipio ? `&municipio=${filtros.municipio}` : ""}`} className={filtros.categoria === c.slug ? "chip activo" : "chip"} aria-current={filtros.categoria === c.slug ? "page" : undefined}><Icono nombre={c.icono ?? "store"} size={15}/>{c.nombre}</Link>)}
    </nav>
    <form action="/comercios" className="filter-form" role="search">
      <div className="filter-search"><label htmlFor="buscar">Nombre del negocio</label><div className="input-icon"><Icono nombre="search" size={18} /><input id="buscar" name="buscar" defaultValue={filtros.buscar} placeholder="Busca por nombre…" maxLength={120} /></div></div>
      <div><label htmlFor="categoria">Categoría</label><select id="categoria" name="categoria" defaultValue={filtros.categoria ?? ""}><option value="">Todas las categorías</option>{categorias.map(c => <option key={c.id} value={c.slug}>{c.nombre}</option>)}</select></div>
      <div><label htmlFor="municipio">Municipio</label><select id="municipio" name="municipio" defaultValue={filtros.municipio ?? ""}><option value="">Todos los municipios</option>{municipios.map(m => <option key={m.id} value={m.slug}>{m.nombre}</option>)}</select></div>
      <button className="button" type="submit">Buscar <Icono nombre="arrow" size={18} /></button>
      <div className="extra-filters"><label><input name="destacado" type="checkbox" value="true" defaultChecked={filtros.destacado === "true"} /> Solo destacados</label><Link href="/comercios">Limpiar filtros</Link></div>
    </form>
    <div className="results-heading"><h2>{comercios.length} {comercios.length === 1 ? "negocio encontrado" : "negocios encontrados"}</h2><span>Destacados primero</span></div>
    {comercios.some(c => c.demo) && <p className="demo-notice"><span>Demostración</span> Los ejemplos marcados como demo no representan negocios reales.</p>}
    {comercios.length ? <div className="business-grid">{comercios.map(c => <TarjetaComercio key={c.id} comercio={c} />)}</div> : <div className="empty-state"><Icono nombre="search" size={38} /><h2>No hemos encontrado negocios</h2><p>Prueba con otro nombre o amplía los filtros para seguir explorando.</p><Link href="/comercios" className="button">Ver todos los negocios</Link></div>}
  </div>;
}
