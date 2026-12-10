import Link from "next/link";
import { notFound } from "next/navigation";
import { esGuiaEditorial, obtenerCatalogoLocal } from "@/lib/seo-local";
import { crearMetadata, crearSchemaListado } from "@/lib/seo";
import { MigasPan } from "@/components/MigasPan";
import { JsonLd } from "@/components/JsonLd";
import { TarjetaComercio } from "@/components/TarjetaComercio";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string }> };

// Evita publicar listados municipales vacíos o de municipios sin guía editorial revisada.
async function cargarListado(params: Props["params"]) {
  const { municipioSlug } = await params;
  if (!esGuiaEditorial(municipioSlug)) notFound();
  const catalogo = await obtenerCatalogoLocal(municipioSlug);
  if (!catalogo.municipio || !catalogo.comercios.length) notFound();
  return { ...catalogo, municipio: catalogo.municipio };
}

// Identifica el listado completo con una URL independiente del buscador con filtros.
export async function generateMetadata({ params }: Props) {
  const { municipio } = await cargarListado(params);
  return crearMetadata(`Comercios y servicios en ${municipio.nombre}`, `Consulta el listado de comercios y servicios de ${municipio.nombre} en ProxiMolar. Encuentra su actividad, dirección y datos de contacto en las fichas del directorio.`, `/${municipio.slug}/comercios`);
}

// Muestra todos los negocios reales con contenido útil y accesos a las categorías publicadas.
export default async function ComerciosMunicipales({ params }: Props) {
  const { municipio, comercios, landings } = await cargarListado(params);
  return <div className="container section directory">
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: municipio.nombre, ruta: `/${municipio.slug}` }, { nombre: "Comercios y servicios", ruta: `/${municipio.slug}/comercios` }]}/>
    <h1>Comercios y servicios en {municipio.nombre}</h1><p className="lead">Consulta los negocios de {municipio.nombre} publicados en el directorio. Cada ficha describe su actividad y muestra la ubicación o el contacto disponibles para que puedas seguir tu consulta directamente con el negocio.</p>
    <p><Link className="text-link" href={`/comercios?municipio=${municipio.slug}`}>Buscar por nombre y filtrar negocios de {municipio.nombre}</Link></p>
    {landings.length > 0 && <nav className="category-grid" aria-label="Categorías del directorio">{landings.map(l => <Link className="category-item" key={l.ruta} href={l.ruta}>{l.titulo}</Link>)}</nav>}
    <div className="results-heading"><h2>{comercios.length} negocios publicados</h2></div><JsonLd datos={crearSchemaListado(comercios)}/>
    <div className="business-grid">{comercios.map(c => <TarjetaComercio key={c.id} comercio={c}/>)}</div>
  </div>;
}
