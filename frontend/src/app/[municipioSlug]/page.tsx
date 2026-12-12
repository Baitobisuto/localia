import Image from "next/image";
import { MedirVista } from "@/components/Medicion";
import { Promociones } from "@/components/Promociones";
import Link from "next/link";
import { notFound } from "next/navigation";
import { esGuiaEditorial, obtenerCatalogoLocal } from "@/lib/seo-local";
import { crearMetadata, crearSchemaListado } from "@/lib/seo";
import { obtenerEventos } from "@/lib/api";
import type { EventoResumen } from "@/lib/types";
import { MigasPan } from "@/components/MigasPan";
import { JsonLd } from "@/components/JsonLd";
import { TarjetaComercio } from "@/components/TarjetaComercio";
import { TarjetaEvento } from "@/components/TarjetaEvento";

export const dynamic = "force-dynamic";
type Props = { params: Promise<{ municipioSlug: string }> };

// Solo publica municipios con guía editorial declarada y negocios reales útiles; el resto es 404.
async function cargarMunicipio(params: Props["params"]) {
  const { municipioSlug } = await params;
  if (!esGuiaEditorial(municipioSlug)) notFound();
  const catalogo = await obtenerCatalogoLocal(municipioSlug);
  if (!catalogo.municipio || !catalogo.guia || !catalogo.comercios.length) notFound();
  return { ...catalogo, municipio: catalogo.municipio, guia: catalogo.guia };
}

// Distingue el índice municipal de la portada y del listado completo.
export async function generateMetadata({ params }: Props) {
  const { municipio } = await cargarMunicipio(params);
  return crearMetadata(`Guía de negocios y servicios de ${municipio.nombre}`, `Explora el directorio de ${municipio.nombre} por categorías: descubre negocios publicados, consulta sus fichas y encuentra cómo contactar.`, `/${municipio.slug}`);
}

// Ofrece categorías disponibles, próximos eventos publicados y una selección del catálogo con acceso al listado completo.
export default async function Municipio({ params }: Props) {
  const { municipio, guia, comercios, landings } = await cargarMunicipio(params);
  // La agenda es opcional: si falla, la guía se muestra igual.
  const eventos = await obtenerEventos("proximos", municipio.slug, "", false, 3).then(p => p.elementos).catch((): EventoResumen[] => []);
  const muestra = comercios.slice(0, 3);
  return <><div className="container section directory">
    <MedirVista tipo="VISTA_MUNICIPIO" municipio={municipio.slug}/>
    <MigasPan elementos={[{ nombre: "Inicio", ruta: "/" }, { nombre: municipio.nombre, ruta: `/${municipio.slug}` }]}/>
    <h1>Negocios y servicios en {municipio.nombre}</h1>
    {guia.parrafos.map((p, i) => <p key={i} className={i === 0 ? "lead" : undefined}>{p}</p>)}
    {guia.foto && <figure className="municipio-foto"><Image src={guia.foto.src} alt={guia.foto.alt} width={1280} height={722} sizes="(max-width: 900px) 100vw, 1200px" priority/>
      <figcaption>{guia.foto.pie}<a href={guia.foto.fuente} target="_blank" rel="noopener noreferrer">{guia.foto.credito}</a>, {guia.foto.licencia}.</figcaption></figure>}
    <p><Link className="text-link" href={`/${municipio.slug}/comercios`}>Ver los {comercios.length} negocios del directorio de {municipio.nombre}</Link></p>
    <p><Link className="text-link" href={`/${municipio.slug}/agenda`}>Qué hacer en {municipio.nombre}: planes y eventos</Link></p>
    {landings.length > 0 && <section className="section"><h2>Explorar por categoría</h2><nav className="category-grid" aria-label={`Categorías en ${municipio.nombre}`}>{landings.map(l => <Link className="category-item" key={l.ruta} href={l.ruta}>{l.titulo} en {municipio.nombre} ({l.comercios.length})</Link>)}</nav></section>}
    {eventos.length > 0 && <section className="section" aria-labelledby="eventos-titulo"><h2 id="eventos-titulo">Próximos planes en {municipio.nombre}</h2>
      <div className="agenda-lista">{eventos.map(e => <TarjetaEvento key={e.id} evento={e} mostrarMunicipio={false}/>)}</div></section>}
    <section className="section" aria-labelledby="utiles-titulo"><h2 id="utiles-titulo">Enlaces útiles</h2>
      <ul className="enlaces-utiles">
        <li><a className="text-link" href="https://www.cofm.es/es/buscador-de-farmacias/" target="_blank" rel="noopener noreferrer">Farmacias de guardia: buscador oficial del Colegio de Farmacéuticos de Madrid</a></li>
        {guia.enlaces.map(e => <li key={e.url}><a className="text-link" href={e.url} target="_blank" rel="noopener noreferrer">{e.texto}</a></li>)}
      </ul></section>
    <section className="section"><h2>Un punto de partida en {municipio.nombre}</h2><JsonLd datos={crearSchemaListado(muestra)}/><div className="business-grid">{muestra.map(c => <TarjetaComercio key={c.id} comercio={c}/>)}</div></section>
  </div><Promociones ubicacion="MUNICIPIO" municipio={municipio.slug}/></>;
}
